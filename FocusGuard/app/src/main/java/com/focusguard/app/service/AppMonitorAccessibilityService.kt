package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.focusguard.app.TimeLimitOverlayActivity
import com.focusguard.app.data.AccountManager

/**
 * Watches which app is in the foreground (via window-state-changed events —
 * no screen content is ever read, canRetrieveWindowContent is false).
 *
 * When the foreground app is on the user's own "targeted apps" list for the
 * active focus session, and there is no running timer already granting
 * access, it launches a dialog asking how many minutes the user wants.
 */
class AppMonitorAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == packageName) return // ignore our own app

        val username = AccountManager.currentUser(this) ?: return
        if (!FocusTimerService.isSessionActive(this)) return
        if (!FocusTimerService.isTargetPackage(this, pkg)) return
        if (FocusTimerService.hasActiveGrant(this, pkg)) return // already timed-in

        val intent = Intent(this, TimeLimitOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(TimeLimitOverlayActivity.EXTRA_PACKAGE, pkg)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {}
}
