package com.jamesgarapati.supermarketoffers

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast

/**
 * Opens a website in the user's own browser. Where the browser supports Custom Tabs
 * (Chrome, Samsung Internet, Firefox, Edge…), it opens as an in-app browser tab with
 * the app's colour; otherwise as a normal browser page. The app itself never embeds
 * third-party websites.
 *
 * Built from the public Custom Tabs intent extras, so no extra library is needed.
 */
object Browser {
    private const val EXTRA_SESSION = "android.support.customtabs.extra.SESSION"
    private const val EXTRA_TOOLBAR_COLOR = "android.support.customtabs.extra.TOOLBAR_COLOR"
    private const val EXTRA_TITLE_VISIBILITY = "android.support.customtabs.extra.TITLE_VISIBILITY"
    private const val EXTRA_SHARE_STATE = "androidx.browser.customtabs.extra.SHARE_STATE"

    fun open(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            // A (null) session binder marks this as a Custom Tabs request.
            putExtras(Bundle().apply { putBinder(EXTRA_SESSION, null) })
            putExtra(EXTRA_TOOLBAR_COLOR, context.getColor(R.color.brand))
            putExtra(EXTRA_TITLE_VISIBILITY, 1) // show page title
            putExtra(EXTRA_SHARE_STATE, 1) // share button on
        }
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }
}
