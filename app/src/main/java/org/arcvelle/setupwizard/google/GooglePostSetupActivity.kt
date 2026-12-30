/*
 * SPDX-FileCopyrightText: ArcvelleOS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.google

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import com.google.android.setupcompat.util.WizardManagerHelper
import com.google.android.setupdesign.util.ThemeHelper
import org.arcvelle.setupwizard.EXTRA_USE_EXPRESSIVE_STYLE
import org.arcvelle.setupwizard.SetupWizardApp
import org.arcvelle.setupwizard.backup.BackupDefaults
import org.arcvelle.setupwizard.backup.BackupProviderActivity
import org.arcvelle.setupwizard.base.BaseSetupWizardActivity
import org.arcvelle.setupwizard.settings.NavigationSettingsActivity
import org.arcvelle.setupwizard.settings.ThemeSettingsActivity
import org.arcvelle.setupwizard.util.SetupWizardUtils

/** Shows our pages one after another near the end of Google's wizard, then returns to it. */
class GooglePostSetupActivity : ComponentActivity() {
    private val next = registerForActivityResult(StartActivityForResult()) {}
    private val page = registerForActivityResult(StartActivityForResult()) { result ->
        // A page that crashed also reports "canceled", and must not come up again.
        val back = result.data?.getBooleanExtra(EXTRA_BACK, false) == true
        show(if (back) step - 1 else step + 1)
    }
    private lateinit var pages: List<Class<out Activity>>
    private var step = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!GoogleWizard.isCaller(this, GoogleWizard.ACTION_POST_SETUP)) {
            finish()
            return
        }
        // Our pages are final for this setup, even if the wizard is resumed.
        if (!GoogleWizard.wantsPages(this) || SetupWizardUtils.getPrefs(this).getBoolean(HANDLED, false)) {
            GoogleWizard.resume(this, next)
            return
        }
        pages = listOfNotNull(
            // Only on vanilla builds, where Google's own restore may have nothing to offer.
            BackupProviderActivity::class.java
                .takeIf { BackupDefaults.canChoose(application as SetupWizardApp) },
            ThemeSettingsActivity::class.java,
            NavigationSettingsActivity::class.java,
        )
        step = savedInstanceState?.getInt(STEP) ?: 0
        if (savedInstanceState == null) show(0)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STEP, step)
    }

    private fun show(index: Int) {
        step = index
        when {
            index < 0 -> {
                // Google's wizard goes back to its previous page.
                setResult(RESULT_CANCELED, Intent().putExtra(EXTRA_BACK, true))
                finish()
            }

            index >= pages.size -> {
                SetupWizardUtils.handleNavigationOption()
                SetupWizardUtils.getPrefs(this).edit().putBoolean(HANDLED, true).apply()
                GoogleWizard.resume(this, next)
            }

            else -> runCatching {
                page.launch(
                    Intent(this, pages[index])
                        .putExtra(BaseSetupWizardActivity.EXTRA_HOSTED, true)
                        .putExtra(WizardManagerHelper.EXTRA_IS_FIRST_RUN, true)
                        .putExtra(WizardManagerHelper.EXTRA_IS_SETUP_FLOW, true)
                        .putExtra(WizardManagerHelper.EXTRA_THEME, ThemeHelper.THEME_GLIF_EXPRESSIVE)
                        .putExtra(EXTRA_USE_EXPRESSIVE_STYLE, true)
                )
            }.onFailure {
                Log.w(TAG, "Skipping ${pages[index].simpleName}", it)
                show(index + 1)
            }
        }
    }

    private companion object {
        const val TAG = "GooglePostSetup"
        const val STEP = "step"
        const val EXTRA_BACK = "onBackPressed"
        const val HANDLED = "google_setup_backup_handled"
    }
}
