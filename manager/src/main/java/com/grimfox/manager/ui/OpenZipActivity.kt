package com.grimfox.manager.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Receives a plugin zip opened from another app (VIEW) and hands it to [GrimfoxActivity] in
 * GrimFox's own task.
 *
 * GrimfoxActivity can't take the VIEW itself: apps like Telegram open files with
 * startActivityForResult, and Android then ignores singleTask (the result has to come back to
 * the caller's task), so a second GrimfoxActivity was created inside the sender's task. This one is
 * started there instead, invisible, and forwards with a plain startActivity in a new task,
 * passing on its read grant for the zip.
 */
class OpenZipActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val source = intent
        startActivity(
            Intent(source).apply {
                setClass(this@OpenZipActivity, GrimfoxActivity::class.java)
                // Replaces whatever the sender set (e.g. CLEAR_TOP), keeping only what we need.
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
        )
        finish()
    }
}
