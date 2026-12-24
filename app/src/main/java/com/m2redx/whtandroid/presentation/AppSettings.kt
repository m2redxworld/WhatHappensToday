package com.m2redx.whtandroid.presentation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** The system's page about this app, where a refused permission can still be given. */
internal fun Context.openAppSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
