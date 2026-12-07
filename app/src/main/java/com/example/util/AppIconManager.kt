package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.model.AppIconStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object AppIconManager {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var pendingStyle: AppIconStyle? = null

    fun scheduleIconStyle(style: AppIconStyle) {
        pendingStyle = style
    }

    fun applyPendingIfNeeded(context: Context) {
        val style = pendingStyle ?: return
        pendingStyle = null
        val appContext = context.applicationContext
        ioScope.launch {
            applyIconStyleBlocking(appContext, style)
        }
    }

    suspend fun applyIconStyle(context: Context, selectedStyle: AppIconStyle) {
        pendingStyle = null
        withContext(Dispatchers.IO) {
            applyIconStyleBlocking(context.applicationContext, selectedStyle)
        }
    }

    private fun applyIconStyleBlocking(context: Context, selectedStyle: AppIconStyle) {
        val pm = context.packageManager
        val packageName = context.packageName

        // 1. Enable the target alias first so the app always has an active launcher entry
        val targetComponent = ComponentName(packageName, selectedStyle.aliasClassName)
        val currentTargetState = runCatching { pm.getComponentEnabledSetting(targetComponent) }
            .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        val alreadyEnabled = currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (selectedStyle == AppIconStyle.EMERALD &&
                currentTargetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

        if (!alreadyEnabled) {
            runCatching {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }

        // 2. Disable only the other aliases that are not already disabled
        AppIconStyle.entries.forEach { style ->
            if (style == selectedStyle) return@forEach
            val component = ComponentName(packageName, style.aliasClassName)
            val currentState = runCatching { pm.getComponentEnabledSetting(component) }
                .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
