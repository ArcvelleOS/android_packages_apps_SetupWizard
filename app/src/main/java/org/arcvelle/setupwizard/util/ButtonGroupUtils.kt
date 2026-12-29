/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.util

import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup

fun MaterialButtonToggleGroup.updateCheckedIcons(@DrawableRes iconResId: Int) {
    for (index in 0 until childCount) {
        val button = getChildAt(index) as? MaterialButton ?: continue
        if (button.id == checkedButtonId) {
            button.setIconResource(iconResId)
        } else {
            button.icon = null
        }
    }
}

/** Allow translated labels and the selected icon to share the available space. */
fun MaterialButtonToggleGroup.fitSetupChoices() {
    val config = resources.configuration
    val stacked = config.screenWidthDp < 360 || config.fontScale >= 1.3f
    if (stacked) orientation = LinearLayout.VERTICAL
    for (index in 0 until childCount) {
        val button = getChildAt(index) as? MaterialButton ?: continue
        button.setSingleLine(false)
        button.ellipsize = null
        if (stacked) {
            val params = button.layoutParams as LinearLayout.LayoutParams
            params.width = MATCH_PARENT
            params.weight = 0f
            button.layoutParams = params
        }
    }
}
