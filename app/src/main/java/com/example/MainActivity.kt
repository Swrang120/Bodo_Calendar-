package com.example

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent

/**
 * Minimal, synchronous launcher for the live Bodo Calendar website.
 *
 * Avoids Custom Tabs service binding and asynchronous TWA callbacks. Those
 * paths add startup/lifecycle failure points before the website is displayed.
 * A Custom Tab is attempted first; Android's default browser is the fallback.
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val opened = openCustomTab() || openDefaultBrowser()
        if (!opened) {
            Toast.makeText(
                this,
                "Please install or enable Chrome or another browser to use Bodo Calendar.",
                Toast.LENGTH_LONG
            ).show()
        }
        finish()
    }

    private fun openCustomTab(): Boolean {
        return try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(this, CALENDAR_URI)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun openDefaultBrowser(): Boolean {
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, CALENDAR_URI))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    private companion object {
        val CALENDAR_URI: Uri =
            Uri.parse("https://bodo-calendar-2027.web.app/")
    }
}
