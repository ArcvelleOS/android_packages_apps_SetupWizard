/*
 * SPDX-FileCopyrightText: ArcvelleOS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.google

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import com.google.android.setupcompat.util.WizardManagerHelper
import org.arcvelle.setupwizard.EXTRA_WIZARD_BUNDLE
import org.arcvelle.setupwizard.util.SetupWizardUtils
import org.arcvelle.setupwizard.util.SetupWizardUtils.GMS_SUW_PACKAGE
import org.arcvelle.setupwizard.util.SetupWizardUtils.PIXEL_SUW_PACKAGE

/**
 * The two steps that Google's wizard leaves to the system. It stays in charge of everything else,
 * most of all of accounts, restore and factory reset protection.
 */
internal object GoogleWizard {
    const val ACTION_PRE_SETUP = "com.android.setupwizard.OEM_PRE_SETUP"
    const val ACTION_POST_SETUP = "com.android.setupwizard.OEM_POST_SETUP"

    private const val TAG = "GoogleWizard"

    /** Whether Google's wizard, and not another app, asked for this step. */
    fun isCaller(activity: Activity, action: String): Boolean {
        val caller = activity.launchedFromPackage
        if (activity.intent.action != action) return false
        if (caller != GMS_SUW_PACKAGE && caller != PIXEL_SUW_PACKAGE) return false
        return runCatching {
            activity.packageManager.getApplicationInfo(caller, 0).isSystemApp()
        }.getOrDefault(false)
    }

    /** Extra users, managed phones, televisions and reminders after setup skip our pages. */
    fun wantsPages(activity: Activity): Boolean {
        val intent = activity.intent
        return WizardManagerHelper.isInitialSetupWizard(intent) &&
            !WizardManagerHelper.isDeferredSetupWizard(intent) &&
            !WizardManagerHelper.isPreDeferredSetupWizard(intent) &&
            !WizardManagerHelper.isPortalSetupWizard(intent) &&
            !WizardManagerHelper.isUserSetupComplete(activity) &&
            SetupWizardUtils.isOwner() &&
            !SetupWizardUtils.hasLeanback(activity) &&
            activity.getSystemService(DevicePolicyManager::class.java)?.isDeviceManaged != true
    }

    /** Hands over to the next step of Google's script, whatever happened in this one. */
    fun resume(activity: Activity, next: ActivityResultLauncher<Intent>) {
        activity.setResult(Activity.RESULT_OK)
        if (activity.intent.hasExtra(EXTRA_WIZARD_BUNDLE)) {
            runCatching {
                val forward = WizardManagerHelper.getNextIntent(activity.intent, Activity.RESULT_OK)
                next.launch(forward.setPackage(GMS_SUW_PACKAGE))
            }.onFailure { Log.w(TAG, "Could not resume Google setup", it) }
        }
        activity.finish()
    }
}
