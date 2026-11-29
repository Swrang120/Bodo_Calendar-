package com.example

import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession
import androidx.browser.trusted.TrustedWebActivityIntentBuilder

/**
 * Launches the canonical Bodo Calendar website in a Trusted Web Activity.
 *
 * TWA uses the installed browser's web runtime, so the APK and website share
 * the same HTML/CSS/JavaScript UI and browser-based Supabase auth session.
 * Full-screen TWA mode is enabled only after Digital Asset Links verification.
 */
class MainActivity : ComponentActivity() {
    private var tabsConnection: CustomTabsServiceConnection? = null
    private var boundToTabsService = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchCalendar()
    }

    private fun launchCalendar() {
        val provider = CustomTabsClient.getPackageName(this, null)
        if (provider.isNullOrBlank()) {
            launchBrowserFallback()
            finish()
            return
        }

        val connection = object : CustomTabsServiceConnection() {
            override fun onCustomTabsServiceConnected(
                name: ComponentName,
                client: CustomTabsClient
            ) {
                client.warmup(0L)
                val session: CustomTabsSession? = client.newSession(null)

                if (session == null) {
                    launchBrowserFallback()
                } else {
                    try {
                        TrustedWebActivityIntentBuilder(CALENDAR_URL)
                            .build(session)
                            .launchTrustedWebActivity(this@MainActivity)
                    } catch (error: Exception) {
                        Toast.makeText(
                            this@MainActivity,
                            "Opening Bodo Calendar in browser mode.",
                            Toast.LENGTH_SHORT
                        ).show()
                        launchBrowserFallback()
                    }
                }
                finish()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                boundToTabsService = false
            }
        }

        tabsConnection = connection
        boundToTabsService = CustomTabsClient.bindCustomTabsService(
            this,
            provider,
            connection
        )

        if (!boundToTabsService) {
            launchBrowserFallback()
            finish()
        }
    }

    private fun launchBrowserFallback() {
        try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(this, CALENDAR_URL)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Please install or enable a browser to open Bodo Calendar.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onDestroy() {
        if (boundToTabsService) {
            tabsConnection?.let {
                try {
                    unbindService(it)
                } catch (_: IllegalArgumentException) {
                    // The service may already have disconnected.
                }
            }
        }
        tabsConnection = null
        boundToTabsService = false
        super.onDestroy()
    }

    private companion object {
        val CALENDAR_URL: Uri = Uri.parse("https://bodo-calendar-2027.web.app/")
    }
}
