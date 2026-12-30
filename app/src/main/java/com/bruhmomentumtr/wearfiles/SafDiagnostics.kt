package com.bruhmomentumtr.wearfiles

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

data class IntentHandlerInfo(
    val packageName: String,
    val activityName: String,
    val priority: Int,
    val isSystemApp: Boolean,
    val isSelf: Boolean
)

data class SafIntentDiagnostic(
    val label: String,
    val action: String,
    val resolvedWinner: IntentHandlerInfo?,
    val allHandlers: List<IntentHandlerInfo>
) {
    val isWearFilesWinning: Boolean
        get() = resolvedWinner?.isSelf == true

    val blockingPackage: String?
        get() = resolvedWinner?.takeIf { !it.isSelf && it.packageName != "android" }?.packageName
}

object SafDiagnostics {

    fun inspectAll(context: Context): List<SafIntentDiagnostic> {
        val ownPkg = context.packageName
        val pm = context.packageManager

        val probes = listOf(
            "OPEN_DOCUMENT" to Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            },
            "OPEN_DOCUMENT_TREE" to Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),
            "CREATE_DOCUMENT" to Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
            },
            "GET_CONTENT" to Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
        )

        return probes.map { (label, intent) ->
            val winner = resolveDefault(pm, intent)?.toHandlerInfo(ownPkg)
            val all = queryAll(pm, intent).map { it.toHandlerInfo(ownPkg) }
            SafIntentDiagnostic(
                label = label,
                action = intent.action ?: label,
                resolvedWinner = winner,
                allHandlers = all
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveDefault(pm: PackageManager, intent: Intent): ResolveInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
    }

    @Suppress("DEPRECATION")
    private fun queryAll(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
    }

    private fun ResolveInfo.toHandlerInfo(ownPackage: String): IntentHandlerInfo {
        val pkg = activityInfo?.packageName ?: "unknown"
        val cls = activityInfo?.name ?: ""
        val flags = activityInfo?.applicationInfo?.flags ?: 0
        val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        return IntentHandlerInfo(
            packageName = pkg,
            activityName = cls,
            priority = priority,
            isSystemApp = isSystem,
            isSelf = pkg == ownPackage
        )
    }
}
