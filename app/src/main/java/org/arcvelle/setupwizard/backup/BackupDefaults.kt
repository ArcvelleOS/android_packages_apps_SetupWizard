/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.arcvelle.setupwizard.backup

import android.app.admin.DevicePolicyManager
import android.app.backup.IBackupManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.ServiceManager
import android.os.UserManager
import org.arcvelle.setupwizard.SetupWizardApp
import org.arcvelle.setupwizard.util.SetupWizardUtils

/** Local archives are not Android backup transports. Never change cloud settings here. */
internal object BackupDefaults {
    private const val LOCAL = "com.android.appdatabackup"
    private const val GOOGLE = "com.google.android.gms/.backup.BackupTransportService"
    private const val RESTORE = "com.google.android.apps.restore/.transport.BackupTransportService"

    data class Choice(val local: Intent, val cloudAvailable: Boolean, val cloud: Intent?)

    private fun resolve(app: SetupWizardApp, intent: Intent, pkg: String): Intent? {
        val target = intent.resolveActivityInfo(app.packageManager,
            PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_SYSTEM_ONLY) ?: return null
        if (!target.enabled || !target.exported || target.packageName != pkg ||
            !target.applicationInfo.isSystemApp()) return null
        if (target.permission != null &&
            app.checkSelfPermission(target.permission) != PackageManager.PERMISSION_GRANTED) return null
        return Intent(intent).setClassName(pkg, target.name)
    }

    fun choice(app: SetupWizardApp): Choice? = runCatching {
        if (!app.shouldSetUp() || !SetupWizardUtils.isOwner() || SetupWizardUtils.hasLeanback(app) ||
            android.os.SystemProperties.get("ro.aospa.build.flavor") != "vanilla" ||
            !app.getSystemService(UserManager::class.java).isUserUnlocked ||
            app.getSystemService(DevicePolicyManager::class.java).isDeviceManaged) return null
        val local = resolve(app, Intent("android.settings.APP_DATA_BACKUP_SETTINGS")
            .setPackage(LOCAL).putExtra("open_backups", true), LOCAL) ?: return null
        val offline = Choice(local, false, null)
        runCatching {
            val manager = IBackupManager.Stub.asInterface(ServiceManager.getService(Context.BACKUP_SERVICE))
                ?: return offline
            if (!manager.isBackupServiceActive(app.userId)) return offline
            val current = manager.currentTransport
            val names = manager.listAllTransports().orEmpty().filter {
                ComponentName.unflattenFromString(it)?.flattenToShortString() in listOf(GOOGLE, RESTORE)
            }
            val name = names.firstOrNull { it == current } ?: names.firstOrNull() ?: return offline
            val target = runCatching { manager.getDataManagementIntent(name) }.getOrNull()
            val pkg = ComponentName.unflattenFromString(name)!!.packageName
            Choice(local, true, target?.let { resolve(app, it, pkg) })
        }.getOrDefault(offline)
    }.getOrNull()

    fun canChoose(app: SetupWizardApp) = choice(app) != null
}
