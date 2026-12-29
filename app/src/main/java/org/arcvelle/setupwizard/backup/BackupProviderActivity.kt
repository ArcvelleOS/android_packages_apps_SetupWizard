/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.backup

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import com.google.android.setupcompat.util.ResultCodes.RESULT_ACTIVITY_NOT_FOUND
import org.arcvelle.setupwizard.R
import org.arcvelle.setupwizard.SetupWizardApp
import org.arcvelle.setupwizard.base.BaseSetupWizardActivity

open class BackupProviderActivity : BaseSetupWizardActivity() {
    override val layoutResId = R.layout.backup_provider
    override val titleResId = R.string.backup_provider_title
    override val iconResId = R.drawable.ic_restore
    private var launching = false

    internal open fun readChoice(app: SetupWizardApp) = BackupDefaults.choice(app)

    protected open fun complete(result: Int) = finishAction(result)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (isFinishing) return
        setDescriptionText(getString(R.string.backup_provider_summary))
        requireViewById<View>(R.id.backup_local).setOnClickListener { open(false) }
        setNextAllowed(true)
    }

    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        launching = false
        val available = readChoice(application as SetupWizardApp) ?: run {
            complete(RESULT_ACTIVITY_NOT_FOUND)
            return
        }
        requireViewById<TextView>(R.id.backup_google).apply {
            visibility = if (available.cloudAvailable) View.VISIBLE else View.GONE
            if (available.cloud != null) {
                setText(R.string.backup_provider_google)
                setOnClickListener { open(true) }
            } else {
                setText(R.string.backup_provider_google_later)
                setOnClickListener(null)
                isClickable = false
            }
        }
    }

    private fun open(cloud: Boolean) {
        if (launching || isFinishing) return
        val options = readChoice(application as SetupWizardApp)
        val target = if (cloud) options?.cloud else options?.local
        launching = true
        if (target == null || runCatching { startActivity(target) }.isFailure) {
            launching = false
            Toast.makeText(this, R.string.backup_provider_failed, Toast.LENGTH_LONG).show()
        }
    }

    override fun onNextPressed() {
        if (!launching && !isFinishing) complete(RESULT_OK)
    }
}
