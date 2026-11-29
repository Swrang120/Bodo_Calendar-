package com.example

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.trusted.TrustedWebActivityIntentBuilder

/**
 * Opens the live Bodo Calendar site in a Trusted Web Activity when possible.
 * Every browser/service operation is guarded so a missing or misbehaving
 * Custom Tabs provider falls back to a normal browser instead of crashing.
 */
class MainActivity : ComponentActivity() {
    private var tabsConnection: CustomTabsServiceConnection? = null
    private var boundToTabsService = false
    private var navigationStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            launchCalendar()
        } catch (_: Exception) {
            openFallbackAndFinish()
        }
    }

    private fun launchCalendar() {
        val provider = try {
            CustomTabsClient.getPackageName(this, null)
        } catch (_: Exception) {
            null
        }

        if (provider.isNullOrBlank()) {
            openFallbackAndFinish()
            return
        }

        val connection = object : CustomTabsServiceConnection() {
            override fun onCustomTabsServiceConnected(
                name: ComponentName,
                client: CustomTabsClient
            ) {
                if (isFinishing || isDestroyed || navigationStarted) return

                try {
                    client.warmup(0L)
                    val session = client.newSession(null)

                    if (session != null) {
                        TrustedWebActivityIntentBuilder(CALENDAR_URL)
                            .build(session)
                            .launchTrustedWebActivity(this@MainActivity)
                        navigationStarted = true
                        finish()
                    } else {
                        openFallbackAndFinish()
                    }
                } catch (_: Exception) {
                    openFallbackAndFinish()
                }
            }

            override fun onServiceDisconnected(name: ComponentName) {
                boundToTabsService = false
                if (!navigationStarted && !isFinishing && !isDestroyed) {
                    openFallbackAndFinish()
                }
            }
        }

        tabsConnection = connection
        boundToTabsService = try {
            CustomTabsClient.bindCustomTabsService(this, provider, connection)
        } catch (_: Exception) {
            false
        }

        if (!boundToTabsService) {
            openFallbackAndFinish()
        }
    }

    private fun openFallbackAndFinish() {
        if (navigationStarted || isFinishing || isDestroyed) return

        navigationStarted = true
        var opened = false

        try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(this, CALENDAR_URL)
            opened = true
        } catch (_: Exception) {
            // Try the Android default browser below.
        }

        if (!opened) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, CALENDAR_URL))
                opened = true
            } catch (_: Exception) {
                Toast.makeText(
                    this,
                    "Please install or enable Chrome or another browser.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        finish()
    }

    override fun onDestroy() {
        if (boundToTabsService) {
            tabsConnection?.let { connection ->
                try {
                    unbindService(connection)
                } catch (_: IllegalArgumentException) {
                    // The service may already have disconnected.
                } catch (_: Exception) {
                    // Avoid a teardown crash if the provider misbehaves.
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
