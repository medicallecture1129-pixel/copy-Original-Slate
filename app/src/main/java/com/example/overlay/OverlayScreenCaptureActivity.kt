package com.example.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.core.content.ContextCompat

/**
 * Transparent trampoline activity whose sole job is to host the system
 * MediaProjection consent dialog. [OverlayDrawService] (a Service) cannot
 * call startActivityForResult, so it launches this Activity, which requests
 * the screen-capture permission and forwards the result back to the service
 * via a foreground-service Intent.
 */
class OverlayScreenCaptureActivity : Activity() {

    private var dispatchedResult = false

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mgr == null) {
            notifyDenied()
            finish()
            return
        }
        runCatching {
            startActivityForResult(mgr.createScreenCaptureIntent(), REQ_CAPTURE)
        }.onFailure {
            notifyDenied()
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CAPTURE) {
            dispatchedResult = true
            if (resultCode == RESULT_OK && data != null) {
                val svcIntent = Intent(this, OverlayDrawService::class.java).apply {
                    action = ACTION_SCREEN_CAPTURE_RESULT
                    putExtra(EXTRA_CAPTURE_RESULT_CODE, resultCode)
                    putExtra(EXTRA_CAPTURE_DATA, data)
                }
                ContextCompat.startForegroundService(this, svcIntent)
            } else {
                notifyDenied()
            }
            finish()
            overridePendingTransition(0, 0)
        }
    }

    override fun onDestroy() {
        if (!dispatchedResult && isFinishing) {
            notifyDenied()
        }
        super.onDestroy()
    }

    private fun notifyDenied() {
        dispatchedResult = true
        val svcIntent = Intent(this, OverlayDrawService::class.java).apply {
            action = ACTION_SCREEN_CAPTURE_DENIED
        }
        runCatching { ContextCompat.startForegroundService(this, svcIntent) }
    }

    companion object {
        private const val REQ_CAPTURE = 7104
        const val ACTION_SCREEN_CAPTURE_RESULT = "com.example.action.SCREEN_CAPTURE_RESULT"
        const val ACTION_SCREEN_CAPTURE_DENIED = "com.example.action.SCREEN_CAPTURE_DENIED"
        const val EXTRA_CAPTURE_RESULT_CODE = "extra_capture_result_code"
        const val EXTRA_CAPTURE_DATA = "extra_capture_data"
    }
}
