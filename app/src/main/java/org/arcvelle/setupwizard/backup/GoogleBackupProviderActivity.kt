/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.backup

import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import com.google.android.setupcompat.util.ResultCodes.RESULT_ACTIVITY_NOT_FOUND
import com.google.android.setupcompat.util.WizardManagerHelper
import org.arcvelle.setupwizard.EXTRA_WIZARD_BUNDLE
import org.arcvelle.setupwizard.SetupWizardApp
import org.arcvelle.setupwizard.util.SetupWizardUtils
import org.arcvelle.setupwizard.util.SetupWizardUtils.GMS_SUW_PACKAGE

/** One OEM step in the system Google wizard. Never start or finish Arcvelle's setup. */
class GoogleBackupProviderActivity : BackupProviderActivity() {
    private val next = registerForActivityResult(StartActivityForResult()) {}
    private val fromWizard by lazy {
        intent.action == "com.android.setupwizard.OEM_POST_SETUP" &&
            launchedFromPackage == GMS_SUW_PACKAGE &&
            runCatching { packageManager.getApplicationInfo(GMS_SUW_PACKAGE, 0).isSystemApp() }
                .getOrDefault(false)
    }

    // Only the Google wizard can interpret its script and decide which step follows.
    override fun isLastStep() = false

    internal override fun readChoice(app: SetupWizardApp): BackupDefaults.Choice? {
        if (!fromWizard || !app.shouldSetUp() || !SetupWizardUtils.isOwner()) return null
        if (
            !WizardManagerHelper.isInitialSetupWizard(intent) ||
            WizardManagerHelper.isDeferredSetupWizard(intent) ||
            WizardManagerHelper.isPreDeferredSetupWizard(intent) ||
            WizardManagerHelper.isPortalSetupWizard(intent) ||
            SetupWizardUtils.hasLeanback(app) ||
            SetupWizardUtils.getPrefs(app).getBoolean(HANDLED, false)
        ) {
            return null
        }
        return BackupDefaults.choice(app)
    }

    override fun complete(result: Int) {
        if (!fromWizard) {
            finish()
            return
        }
        // Both Skip and Next are final for this setup, even if the wizard is resumed.
        if (result != RESULT_ACTIVITY_NOT_FOUND) {
            SetupWizardUtils.getPrefs(this).edit().putBoolean(HANDLED, true).apply()
        }
        setResult(RESULT_OK)
        if (intent.hasExtra(EXTRA_WIZARD_BUNDLE)) {
            runCatching {
                val forward = WizardManagerHelper.getNextIntent(intent, RESULT_OK)
                next.launch(forward.setPackage(GMS_SUW_PACKAGE))
            }.onFailure { Log.w("BackupProvider", "Could not resume Google setup", it) }
        }
        finish()
    }

    private companion object {
        const val HANDLED = "google_setup_backup_handled"
    }
}
