package com.rimtzg.seniorlauncher

import android.app.admin.DeviceAdminReceiver as AndroidDeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings

/**
 * Receptor MDM (Device Owner) que aplica políticas de protección, fijación del launcher HOME
 * y lista blanca de Modo Kiosco (LockTask) según las Secciones 5.2 y 6.1 de la especificación.
 */
class DeviceAdminReceiver : AndroidDeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        applyDefaultPolicies(context)
    }

    companion object {

        fun getComponentName(context: Context): ComponentName =
            ComponentName(context, com.rimtzg.seniorlauncher.DeviceAdminReceiver::class.java)

        fun isDeviceOwner(context: Context): Boolean {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            return dpm.isDeviceOwnerApp(context.packageName)
        }

        fun applyDefaultPolicies(context: Context) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = getComponentName(context)

            if (!dpm.isDeviceOwnerApp(context.packageName)) return

            // Fijar este launcher como HOME persistente
            val filter = IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            dpm.addPersistentPreferredActivity(
                admin,
                filter,
                ComponentName(context, MainActivity::class.java)
            )

            // Restricciones base para evitar cambios accidentales
            dpm.addUserRestriction(admin, UserManager.DISALLOW_FACTORY_RESET)
            dpm.addUserRestriction(admin, UserManager.DISALLOW_SAFE_BOOT)
            dpm.addUserRestriction(admin, UserManager.DISALLOW_CONFIG_WIFI)

            // Impedir desinstalación accidental de apps críticas
            dpm.setUninstallBlocked(admin, context.packageName, true)
            dpm.setUninstallBlocked(admin, "com.whatsapp", true)

            // Aplicar blindaje de conectividad y lista blanca de LockTask
            applyExtendedPolicies(context, dpm, admin)
        }

        fun applyExtendedPolicies(
            context: Context,
            dpm: DevicePolicyManager,
            admin: ComponentName
        ) {
            if (!dpm.isDeviceOwnerApp(context.packageName)) return

            // Blindaje de conectividad y ubicación (Sección 6.1)
            dpm.addUserRestriction(admin, UserManager.DISALLOW_CONFIG_LOCATION)
            dpm.addUserRestriction(admin, UserManager.DISALLOW_AIRPLANE_MODE)
            dpm.addUserRestriction(admin, UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS)

            // Mantener Wi-Fi siempre activo e impedir que se apague
            @Suppress("DEPRECATION")
            runCatching { dpm.setGlobalSetting(admin, Settings.Global.WIFI_ON, "1") }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                dpm.addUserRestriction(admin, UserManager.DISALLOW_CHANGE_WIFI_STATE)
            }

            // Lista blanca para Modo Kiosco (LockTask), incluyendo paquetes OEM resueltos
            val allowedPackages = buildSet {
                add(context.packageName)
                add("com.whatsapp")
                add("com.android.dialer")
                add("com.google.android.dialer")
                add("com.android.camera2")
                resolvePackageForIntent(context, Intent(Intent.ACTION_DIAL))?.let { add(it) }
                resolvePackageForIntent(
                    context,
                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                )?.let { add(it) }
            }.toTypedArray()

            dpm.setLockTaskPackages(admin, allowedPackages)
            dpm.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_HOME)
            dpm.setStatusBarDisabled(admin, true)
        }

        fun setStatusBarHidden(context: Context, hidden: Boolean) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            if (!dpm.isDeviceOwnerApp(context.packageName)) return
            dpm.setStatusBarDisabled(getComponentName(context), hidden)
        }

        fun setScreenBrightness(context: Context, level255: Int) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            if (!dpm.isDeviceOwnerApp(context.packageName)) return
            val admin = getComponentName(context)
            runCatching {
                dpm.setSystemSetting(admin, Settings.System.SCREEN_BRIGHTNESS_MODE, "0")
                dpm.setSystemSetting(
                    admin,
                    Settings.System.SCREEN_BRIGHTNESS,
                    level255.coerceIn(0, 255).toString()
                )
            }
        }

        /**
         * Suspende o reactiva aplicaciones no autorizadas para evitar que se abran desde
         * notificaciones o enlaces externos.
         */
        fun suspendPackages(
            context: Context,
            blockedPackages: Array<String>,
            suspended: Boolean
        ) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = getComponentName(context)
            if (!dpm.isDeviceOwnerApp(context.packageName)) return
            dpm.setPackagesSuspended(admin, blockedPackages, suspended)
        }

        private fun resolvePackageForIntent(context: Context, intent: Intent): String? {
            val resolved = context.packageManager.resolveActivity(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            return resolved?.activityInfo?.packageName
        }
    }
}
