/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.settings

import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.View
import android.view.WindowManagerPolicyConstants.NAV_BAR_MODE_3BUTTON_OVERLAY
import android.view.WindowManagerPolicyConstants.NAV_BAR_MODE_GESTURAL_OVERLAY
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.materialswitch.MaterialSwitch
import org.arcvelle.setupwizard.NAVIGATION_OPTION_KEY
import org.arcvelle.setupwizard.R
import org.arcvelle.setupwizard.SetupWizardApp
import org.arcvelle.setupwizard.base.BaseSetupWizardActivity
import org.arcvelle.setupwizard.util.SetupWizardUtils
import org.arcvelle.setupwizard.util.fitSetupChoices
import org.arcvelle.setupwizard.util.updateCheckedIcons

class NavigationSettingsActivity : BaseSetupWizardActivity() {

    private var selection: String = NAV_BAR_MODE_GESTURAL_OVERLAY

    private lateinit var hideGesturalHint: MaterialSwitch
    private lateinit var hideGesturalHintCard: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setDescriptionText(getString(R.string.navigation_summary))

        val modeGroup = findViewById<MaterialButtonToggleGroup>(R.id.navigation_mode_group)
        modeGroup.fitSetupChoices()
        val navigationIllustration = findViewById<LottieAnimationView>(R.id.navigation_illustration)
        hideGesturalHint = findViewById(R.id.hide_navigation_hint)
        hideGesturalHintCard = findViewById(R.id.hide_navigation_hint_card)

        val hasGestures = SetupWizardUtils.isPackageInstalled(this, NAV_BAR_MODE_GESTURAL_OVERLAY)
        val hasButtons = SetupWizardUtils.isPackageInstalled(this, NAV_BAR_MODE_3BUTTON_OVERLAY)
        if (!hasGestures || !hasButtons) {
            val settings = SetupWizardApp.settingsBundle
            when {
                hasGestures -> settings.putString(NAVIGATION_OPTION_KEY, NAV_BAR_MODE_GESTURAL_OVERLAY)
                hasButtons -> settings.putString(NAVIGATION_OPTION_KEY, NAV_BAR_MODE_3BUTTON_OVERLAY)
                else -> settings.remove(NAVIGATION_OPTION_KEY)
            }
            finishAction(RESULT_OK)
            return
        }

        hideGesturalHint.isChecked =
            Settings.Secure.getInt(contentResolver, Settings.Secure.NAVIGATION_BAR_HINT, 0) == 1
        hideGesturalHintCard.setOnClickListener { hideGesturalHint.toggle() }
        modeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) {
                return@addOnButtonCheckedListener
            }
            when (checkedId) {
                R.id.mode_gesture -> {
                    selection = NAV_BAR_MODE_GESTURAL_OVERLAY
                    navigationIllustration.setAnimation(R.raw.lottie_system_nav_fully_gestural)
                    setHintRevealed(revealed = true)
                }

                R.id.mode_sw_keys -> {
                    selection = NAV_BAR_MODE_3BUTTON_OVERLAY
                    navigationIllustration.setAnimation(R.raw.lottie_system_nav_3_button)
                    setHintRevealed(revealed = false)
                }
            }
            modeGroup.updateCheckedIcons(R.drawable.ic_check)
            navigationIllustration.playAnimation()
        }

        if (SetupWizardApp.settingsBundle.getString(NAVIGATION_OPTION_KEY) ==
            NAV_BAR_MODE_3BUTTON_OVERLAY) {
            modeGroup.check(R.id.mode_sw_keys)
        }
        modeGroup.updateCheckedIcons(R.drawable.ic_check)

        setHintRevealed(selection == NAV_BAR_MODE_GESTURAL_OVERLAY)
    }

    private fun setHintRevealed(revealed: Boolean) {
        hideGesturalHintCard.visibility = if (revealed) View.VISIBLE else View.GONE
    }

    override fun onNextPressed() {
        SetupWizardApp.settingsBundle.putString(NAVIGATION_OPTION_KEY, selection)
        val hideHint = hideGesturalHint.isChecked
        Settings.Secure.putIntForUser(
            contentResolver,
            Settings.Secure.NAVIGATION_BAR_HINT,
            if (hideHint && selection == NAV_BAR_MODE_GESTURAL_OVERLAY) 1 else 0,
            UserHandle.USER_CURRENT,
        )
        super.onNextPressed()
    }

    override val layoutResId = R.layout.setup_navigation

    override val titleResId = R.string.setup_navigation

    override val iconResId = R.drawable.ic_navigation
}
