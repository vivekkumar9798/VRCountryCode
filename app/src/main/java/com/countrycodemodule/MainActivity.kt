package com.countrycodemodule

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.countrycodemodule.databinding.ActivityMainBinding
import com.countrycodemodule.ui.compose.PhoneNumberInput
import com.countrycodemodule.ui.theme.DemoTheme
import com.google.android.material.color.DynamicColors
import com.google.android.material.snackbar.Snackbar
import com.vr.countrycode.model.PhoneNumberKind
import com.vr.countrycode.util.PhoneNumberHelper

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private var xmlNumber: String? = null
    private var composeNumber: String? = null

    private val isComposeMode: Boolean
        get() = binding.modeToggle.checkedButtonId == R.id.mode_compose_btn

    private val currentNumber: String?
        get() = if (isComposeMode) composeNumber else xmlNumber

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets()
        setupModeToggle()
        setupXmlInput()
        setupComposeInput()
        binding.continueBtn.setOnClickListener { submit() }
        updateContinueButton()
    }

    private fun applyInsets() {
        val padding = resources.getDimensionPixelSize(R.dimen.screen_padding)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            binding.toolbar.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            binding.scrollView.updatePadding(left = bars.left, right = bars.right)
            binding.bottomBar.updatePadding(
                left = bars.left + padding,
                right = bars.right + padding,
                bottom = maxOf(bars.bottom, ime.bottom) + padding / 2,
            )
            insets
        }
    }

    private fun setupModeToggle() {
        binding.modeToggle.addOnButtonCheckedListener { _, _, _ -> renderMode() }
        renderMode()
    }

    private fun renderMode() {
        binding.phoneInput.isVisible = !isComposeMode
        binding.composeView.isVisible = isComposeMode
        hideKeyboard()
        updateContinueButton()
    }

    private fun setupXmlInput() {
        binding.phoneInput.setOnPhoneNumberChangeListener { _, e164, _ ->
            xmlNumber = e164
            updateContinueButton()
        }
        binding.phoneInput.setOnDoneListener { _, _ -> submit() }
    }

    private fun setupComposeInput() {
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.composeView.setContent {
            DemoTheme {
                PhoneNumberInput(
                    onNumberChanged = {
                        composeNumber = it
                        updateContinueButton()
                    },
                    onDone = ::submit,
                )
            }
        }
    }

    private fun updateContinueButton() {
        if (::binding.isInitialized) binding.continueBtn.isEnabled = currentNumber != null
    }

    private fun submit() {
        val number = currentNumber ?: return
        hideKeyboard()
        val pretty = PhoneNumberHelper.formatInternational(this, number, null) ?: number
        val message = kindLabel(number)?.let { getString(R.string.code_sent_message_with_kind, pretty, it) }
            ?: getString(R.string.code_sent_message, pretty)
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
            .setAnchorView(binding.bottomBar)
            .show()
    }

    private fun kindLabel(e164: String): String? {
        val iso = PhoneNumberHelper.regionForNumber(this, e164) ?: return null
        val res = when (PhoneNumberHelper.validate(this, e164, iso).kind) {
            PhoneNumberKind.MOBILE -> R.string.kind_mobile
            PhoneNumberKind.FIXED_LINE_OR_MOBILE -> R.string.kind_fixed_line_or_mobile
            PhoneNumberKind.VOIP -> R.string.kind_voip
            PhoneNumberKind.PERSONAL_NUMBER -> R.string.kind_personal
            else -> return null
        }
        return getString(res)
    }

    private fun hideKeyboard() {
        WindowCompat.getInsetsController(window, binding.root).hide(WindowInsetsCompat.Type.ime())
        currentFocus?.clearFocus()
    }
}
