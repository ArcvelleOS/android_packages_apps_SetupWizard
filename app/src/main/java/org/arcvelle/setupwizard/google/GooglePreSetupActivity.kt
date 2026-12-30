/*
 * SPDX-FileCopyrightText: ArcvelleOS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.google

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import com.google.android.setupcompat.util.SystemBarHelper
import org.arcvelle.setupwizard.R
import org.arcvelle.setupwizard.base.BaseSetupWizardActivity
import org.arcvelle.setupwizard.util.SetupWizardUtils

/**
 * Welcomes the user before Google's wizard. This runs before the storage is unlocked and before
 * factory reset protection is checked: store nothing, and open nothing but the next step.
 */
class GooglePreSetupActivity : BaseSetupWizardActivity() {
    private val next = registerForActivityResult(StartActivityForResult()) {}

    override val layoutResId = R.layout.google_pre_setup
    override val installFooterBar = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!GoogleWizard.isCaller(this, GoogleWizard.ACTION_PRE_SETUP)) {
            finish()
            return
        }
        if (!GoogleWizard.wantsPages(this)) {
            GoogleWizard.resume(this, next)
            return
        }
        SystemBarHelper.setBackButtonVisible(window, false)
        template.setBackButtonVisible(false)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = Unit
            },
        )
        requireViewById<TextView>(R.id.welcome_title).text =
            getString(R.string.setup_welcome_message, getString(R.string.os_name))
        requireViewById<View>(R.id.start).setOnClickListener { GoogleWizard.resume(this, next) }
        if (savedInstanceState == null) {
            SetupWizardUtils.openBrandMark(requireViewById(R.id.brand_logo))
        }
    }
}
