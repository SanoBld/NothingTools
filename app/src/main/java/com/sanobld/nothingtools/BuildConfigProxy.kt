package com.sanobld.nothingtools

import android.content.Context

/** App version read from the package (no BuildConfig needed). */
object BuildConfigProxy {
    fun versionName(ctx: Context): String =
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
}
