buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0")
        classpath("org.ow2.asm:asm:9.11.1")
    }
}

import kotlin.metadata.Visibility
import kotlin.metadata.jvm.JvmMetadataVersion
import kotlin.metadata.jvm.KotlinClassMetadata
import kotlin.metadata.jvm.Metadata
import kotlin.metadata.jvm.fieldSignature
import kotlin.metadata.jvm.getterSignature
import kotlin.metadata.jvm.setterSignature
import kotlin.metadata.jvm.signature
import kotlin.metadata.visibility
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import java.util.zip.ZipFile

abstract class VrccApiTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val classesJar: RegularFileProperty

    @get:Internal
    abstract val apiFile: RegularFileProperty

    @get:Input
    abstract val moduleName: Property<String>

    protected fun currentApi(): String = ApiReader.read(classesJar.get().asFile)

    private object ApiReader {

        private const val ASM = Opcodes.ASM9

        private class Member(val access: Int, val name: String, val descriptor: String)

        private class ClassInfo(val name: String, val access: Int, val superName: String?, val interfaces: List<String>) {
            val methods = mutableListOf<Member>()
            val fields = mutableListOf<Member>()
            var metadata: Metadata? = null
            var effectiveAccess: Int = access
        }

        fun read(jar: java.io.File): String {
            val classes = ZipFile(jar).use { zip ->
                zip.entries().asSequence()
                    .filter { it.name.endsWith(".class") }
                    .map { entry -> parse(zip.getInputStream(entry).readBytes()) }
                    .toList()
            }.associateBy { it.name }
            return classes.values
                .filter { isPublicClass(it, classes) }
                .sortedBy { it.name }
                .joinToString("\n\n", postfix = "\n") { render(it) }
                .let { if (it.isBlank()) "" else it }
        }

        private fun parse(bytes: ByteArray): ClassInfo {
            lateinit var info: ClassInfo
            ClassReader(bytes).accept(object : ClassVisitor(ASM) {
                override fun visit(version: Int, access: Int, name: String, signature: String?, superName: String?, interfaces: Array<out String>?) {
                    info = ClassInfo(name, access, superName, interfaces?.toList().orEmpty())
                }

                override fun visitInnerClass(name: String, outerName: String?, innerName: String?, access: Int) {
                    if (name == info.name) info.effectiveAccess = access
                }

                override fun visitAnnotation(descriptor: String, visible: Boolean): AnnotationVisitor? {
                    if (descriptor != "Lkotlin/Metadata;") return null
                    return MetadataVisitor { info.metadata = it }
                }

                override fun visitField(access: Int, name: String, descriptor: String, signature: String?, value: Any?): FieldVisitor? {
                    info.fields += Member(access, name, descriptor)
                    return null
                }

                override fun visitMethod(access: Int, name: String, descriptor: String, signature: String?, exceptions: Array<out String>?): MethodVisitor? {
                    info.methods += Member(access, name, descriptor)
                    return null
                }
            }, ClassReader.SKIP_CODE or ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
            return info
        }

        private class MetadataVisitor(private val onDone: (Metadata) -> Unit) : AnnotationVisitor(ASM) {
            private var kind = 1
            private var metadataVersion = intArrayOf()
            private var data1 = arrayOf<String>()
            private var data2 = arrayOf<String>()
            private var extraString = ""
            private var packageName = ""
            private var extraInt = 0

            override fun visit(name: String, value: Any) {
                when (name) {
                    "k" -> kind = value as Int
                    "mv" -> metadataVersion = value as IntArray
                    "xs" -> extraString = value as String
                    "pn" -> packageName = value as String
                    "xi" -> extraInt = value as Int
                }
            }

            override fun visitArray(name: String): AnnotationVisitor = object : AnnotationVisitor(ASM) {
                val values = mutableListOf<String>()
                override fun visit(n: String?, value: Any) {
                    values += value as String
                }

                override fun visitEnd() {
                    when (name) {
                        "d1" -> data1 = values.toTypedArray()
                        "d2" -> data2 = values.toTypedArray()
                    }
                }
            }

            override fun visitEnd() {
                onDone(Metadata(kind, metadataVersion, data1, data2, extraString, packageName, extraInt))
            }
        }

        private fun isPublic(access: Int) = access and (Opcodes.ACC_PUBLIC or Opcodes.ACC_PROTECTED) != 0

        private fun isPublicVisibility(visibility: Visibility) =
            visibility == Visibility.PUBLIC || visibility == Visibility.PROTECTED

        private fun isPublicClass(info: ClassInfo, all: Map<String, ClassInfo>): Boolean {
            val simple = info.name.substringAfterLast('/')
            if (info.name.contains("/databinding/")) return false
            if (simple == "R" || simple.startsWith("R$") || simple == "BuildConfig") return false
            if (simple.startsWith("ComposableSingletons")) return false
            if (info.access and Opcodes.ACC_SYNTHETIC != 0) return false
            if (!isPublic(info.effectiveAccess) || !isPublic(info.access)) return false
            val kotlinClass = info.metadata?.let { runCatching { KotlinClassMetadata.readLenient(it) }.getOrNull() }
            if (kotlinClass is KotlinClassMetadata.Class && !isPublicVisibility(kotlinClass.kmClass.visibility)) return false
            if (kotlinClass is KotlinClassMetadata.SyntheticClass) return false
            if (info.name.contains('$')) {
                val outer = all[info.name.substringBeforeLast('$')]
                if (outer != null && !isPublicClass(outer, all)) return false
            }
            return true
        }

        private fun hiddenSignatures(info: ClassInfo): Set<String> {
            val metadata = info.metadata ?: return emptySet()
            val hidden = mutableSetOf<String>()
            fun hideFunctions(functions: List<kotlin.metadata.KmFunction>) = functions
                .filterNot { isPublicVisibility(it.visibility) }
                .forEach { function -> function.signature?.let { hidden += it.toString() } }

            fun hideProperties(properties: List<kotlin.metadata.KmProperty>) = properties.forEach { property ->
                property.fieldSignature?.let { if (!isPublicVisibility(property.visibility)) hidden += it.toString() }
                if (!isPublicVisibility(property.visibility)) {
                    property.getterSignature?.let { hidden += it.toString() }
                    property.setterSignature?.let { hidden += it.toString() }
                } else {
                    if (property.setter?.visibility?.let(::isPublicVisibility) == false) {
                        property.setterSignature?.let { hidden += it.toString() }
                    }
                }
            }
            when (val kotlin = runCatching { KotlinClassMetadata.readLenient(metadata) }.getOrNull()) {
                is KotlinClassMetadata.Class -> {
                    hideFunctions(kotlin.kmClass.functions)
                    hideProperties(kotlin.kmClass.properties)
                    kotlin.kmClass.constructors
                        .filterNot { isPublicVisibility(it.visibility) }
                        .forEach { constructor -> constructor.signature?.let { hidden += it.toString() } }
                }
                is KotlinClassMetadata.FileFacade -> {
                    hideFunctions(kotlin.kmPackage.functions)
                    hideProperties(kotlin.kmPackage.properties)
                }
                is KotlinClassMetadata.MultiFileClassPart -> {
                    hideFunctions(kotlin.kmPackage.functions)
                    hideProperties(kotlin.kmPackage.properties)
                }
                else -> Unit
            }
            return hidden
        }

        private fun render(info: ClassInfo): String {
            val hidden = hiddenSignatures(info)
            val keyword = when {
                info.access and Opcodes.ACC_ANNOTATION != 0 -> "annotation class"
                info.access and Opcodes.ACC_INTERFACE != 0 -> "interface"
                info.access and Opcodes.ACC_ENUM != 0 -> "enum class"
                else -> "class"
            }
            val header = buildString {
                append(modifiers(info.access and Opcodes.ACC_INTERFACE.inv() and Opcodes.ACC_ANNOTATION.inv()))
                append(keyword).append(' ').append(info.name.replace('/', '.'))
                val supers = listOfNotNull(info.superName?.takeUnless { it == "java/lang/Object" || it == "java/lang/Enum" }) + info.interfaces
                if (supers.isNotEmpty()) append(" : ").append(supers.joinToString(", ") { it.replace('/', '.') })
            }
            val fields = info.fields
                .filter { isPublic(it.access) && it.access and Opcodes.ACC_SYNTHETIC == 0 }
                .filterNot { it.name.contains('$') }
                .filterNot { "${it.name}:${it.descriptor}" in hidden }
                .map { "${modifiers(it.access)}field ${it.name} ${it.descriptor}" }
            val methods = info.methods
                .filter { isPublic(it.access) && it.access and (Opcodes.ACC_SYNTHETIC or Opcodes.ACC_BRIDGE) == 0 }
                .filterNot { "${it.name}${it.descriptor}" in hidden }
                .filterNot { it.name.contains("\$lambda") }
                .map { "${modifiers(it.access)}fun ${it.name} ${it.descriptor}" }
            return (listOf("$header {") + (fields + methods).sorted().map { "  $it" } + "}").joinToString("\n")
        }

        private fun modifiers(access: Int) = buildString {
            if (access and Opcodes.ACC_PUBLIC != 0) append("public ")
            if (access and Opcodes.ACC_PROTECTED != 0) append("protected ")
            if (access and Opcodes.ACC_STATIC != 0) append("static ")
            if (access and Opcodes.ACC_ABSTRACT != 0) append("abstract ")
            if (access and Opcodes.ACC_FINAL != 0) append("final ")
        }
    }
}

abstract class VrccApiDumpTask : VrccApiTask() {

    @get:OutputFile
    val output get() = apiFile

    @TaskAction
    fun dump() {
        val target = apiFile.get().asFile
        target.parentFile.mkdirs()
        target.writeText(currentApi())
    }
}

abstract class VrccApiCheckTask : VrccApiTask() {

    @get:InputFile
    @get:Optional
    @get:PathSensitive(PathSensitivity.NONE)
    val reference get() = apiFile

    @TaskAction
    fun check() {
        val file = apiFile.get().asFile
        if (!file.exists()) throw GradleException("Missing api/${file.name}. Run ./gradlew apiDump and commit the result.")
        val expected = file.readText().trimEnd().lines()
        val actual = currentApi().trimEnd().lines()
        if (expected == actual) return
        val removed = expected.filterNot { it in actual }.filterNot { it.isBlank() || it == "}" }.take(25)
        val added = actual.filterNot { it in expected }.filterNot { it.isBlank() || it == "}" }.take(25)
        throw GradleException(
            buildString {
                appendLine("Public API of ${moduleName.get()} changed.")
                if (removed.isNotEmpty()) appendLine("Removed or changed:\n" + removed.joinToString("\n") { "- ${it.trim()}" })
                if (added.isNotEmpty()) appendLine("Added:\n" + added.joinToString("\n") { "+ ${it.trim()}" })
                append("If this change is intended, run ./gradlew apiDump and commit the api files.")
            },
        )
    }
}

val vrccClassesJar = layout.buildDirectory.file(
    "intermediates/compile_library_classes_jar/release/bundleLibCompileToJarRelease/classes.jar",
)
val vrccApiFile = layout.projectDirectory.file("api/${project.name}.api")

val apiDump = tasks.register<VrccApiDumpTask>("apiDump") {
    group = "verification"
    description = "Writes the public API of this module to api/${project.name}.api"
    dependsOn("bundleLibCompileToJarRelease")
    classesJar.set(vrccClassesJar)
    apiFile.set(vrccApiFile)
    moduleName.set(project.name)
}

val apiCheck = tasks.register<VrccApiCheckTask>("apiCheck") {
    group = "verification"
    description = "Fails if the public API differs from api/${project.name}.api"
    dependsOn("bundleLibCompileToJarRelease")
    classesJar.set(vrccClassesJar)
    apiFile.set(vrccApiFile)
    moduleName.set(project.name)
}

tasks.named("check") { dependsOn(apiCheck) }
