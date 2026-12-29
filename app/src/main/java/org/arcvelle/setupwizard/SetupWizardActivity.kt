/*
 * SPDX-FileCopyrightText: 2016 The CyanogenMod Project
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard

import android.content.Intent
import android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import org.arcvelle.setupwizard.util.SetupWizardUtils
import org.arcvelle.setupwizard.wizardmanager.WizardManager

class SetupWizardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (LOGV) {
            Log.v(TAG, "onCreate savedInstanceState=$savedInstanceState")
        }
        val wizard = application as SetupWizardApp
        if (!wizard.shouldSetUp()) {
            SetupWizardUtils.disableHome(this)
            finish()
            return
        }

        val googleSetup = SetupWizardUtils.googleWizard(this)
        if (googleSetup != null && runCatching { startActivity(googleSetup) }.isSuccess) {
            SetupWizardUtils.disableHome(this)
            SetupWizardUtils.enableStatusBar()
            finish()
            return
        }
        wizard.startLocalSetup()
        SetupWizardUtils.enableComponent(this, WizardManager::class.java)
        SetupWizardUtils.enableGesturalNavigation(this)
        val scriptUri =
            when {
                SetupWizardUtils.isOwner() -> R.string.arcvelle_wizard_script_uri
                SetupWizardUtils.isManagedProfile(this) ->
                    R.string.arcvelle_wizard_script_managed_profile_uri
                else -> R.string.arcvelle_wizard_script_user_uri
            }
        val wizardBundle = Bundle().apply { putString(EXTRA_SCRIPT_URI, getString(scriptUri)) }
        val intent =
            Intent(ACTION_LOAD).apply {
                putExtra(EXTRA_WIZARD_BUNDLE, wizardBundle)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or FLAG_GRANT_READ_URI_PERMISSION
                setPackage(packageName)
            }
        startActivity(intent)
        finish()
    }

    companion object {
        private const val TAG = "SetupWizardActivity"
    }
}
