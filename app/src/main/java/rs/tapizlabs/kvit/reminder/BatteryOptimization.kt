package rs.tapizlabs.kvit.reminder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * Helper for the battery-optimization exemption that OEM skins (MIUI/HyperOS,
 * etc.) require before they'll let background reminders fire reliably.
 */
object BatteryOptimization {

    /** True when the app is already exempt (or the concept doesn't apply). */
    fun isIgnoringOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * Opens the system dialog asking the user to exempt the app. Uses the
     * direct request intent; falls back to the battery-optimization settings
     * list if the device blocks the direct prompt.
     */
    fun requestExemption(context: Context) {
        if (isIgnoringOptimizations(context)) return
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(direct) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
}
