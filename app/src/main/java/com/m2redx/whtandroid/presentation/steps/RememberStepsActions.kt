package com.m2redx.whtandroid.presentation.steps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.health.connect.HealthConnectManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import com.m2redx.whtandroid.data.steps.ReadStepsPermission

/** @param onAnswer called with whether the steps may be read, after the user was asked. */
@Composable
internal fun rememberStepsActions(onAnswer: (Boolean) -> Unit): StepsActions {
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        onAnswer(ReadStepsPermission in it)
    }
    return remember(context, request) {
        StepsActions(
            onAllowClick = { request.launch(setOf(ReadStepsPermission)) },
            onSettingsClick = { context.open(context.stepsPermissionIntent()) },
            onInstallClick = {
                context.open(Intent(Intent.ACTION_VIEW, INSTALL_LINK.toUri()).setPackage("com.android.vending"))
            },
        )
    }
}

/** From Android 14 the page of this app can be opened. Before that, Health Connect only opens its first page. */
private fun Context.stepsPermissionIntent(): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        Intent(HealthConnectManager.ACTION_MANAGE_HEALTH_PERMISSIONS).putExtra(Intent.EXTRA_PACKAGE_NAME, packageName)
    } else {
        Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)
    }

private fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w("StepsActions", "Nothing can open $intent", e)
    }
}

/** Returns to this app through Health Connect's own introduction. */
private const val INSTALL_LINK =
    "market://details?id=com.google.android.apps.healthdata&url=healthconnect%3A%2F%2Fonboarding"
