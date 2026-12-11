apply(plugin = "maven-publish")

group = providers.gradleProperty("vrccGroup").getOrElse("com.vr")
version = providers.gradleProperty("vrccVersion").getOrElse("2.0.0")

val moduleDescription = providers.gradleProperty("vrccDescription")
    .orElse(provider { project.description ?: "VRCountryCode" })

afterEvaluate {
    configure<PublishingExtension> {
        publications {
            register<MavenPublication>("release") {
                from(components["release"])
                artifactId = project.name
                pom {
                    name.set(project.name)
                    description.set(moduleDescription)
                    url.set("https://github.com/vivekkumar9798/VRCountryCode")
                    licenses {
                        license {
                            name.set("The Apache License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                    scm {
                        url.set("https://github.com/vivekkumar9798/VRCountryCode")
                    }
                }
            }
        }
    }
}
