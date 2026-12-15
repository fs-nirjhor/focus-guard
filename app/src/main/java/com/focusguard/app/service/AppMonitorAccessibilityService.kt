package com.focusguard.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.focusguard.app.TimeLimitOverlayActivity

/**
 * Watches which app is in the foreground (via window-state-changed events —
 * no screen content is ever read, canRetrieveWindowContent is false).
 *
 * BLOCK mode: if the foreground app is on the watch list and has no active
 * time grant, asks how many minutes/seconds the user wants.
 *
 * STAY_IN mode ("class" use case): if the foreground app is NOT the chosen
 * app, fires a reminder to come back, repeating per the session's interval.
 */
class AppMonitorAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == packageName) return // ignore our own app
        if (!FocusTimerService.isSessionActive(this)) return

        when (FocusTimerService.activeSessionMode(this)) {
            "STAY_IN" -> handleStayIn(pkg)
            else -> handleBlock(pkg)
        }
    }

    private fun handleBlock(pkg: String) {
        if (!FocusTimerService.isTargetPackage(this, pkg)) return
        if (FocusTimerService.hasActiveGrant(this, pkg)) return // already timed-in

        val intent = Intent(this, TimeLimitOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(TimeLimitOverlayActivity.EXTRA_PACKAGE, pkg)
        }
        startActivity(intent)
    }

    private fun handleStayIn(currentPkg: String) {
        val isAllowed = FocusTimerService.isTargetPackage(this, currentPkg)
        if (isAllowed) {
            FocusTimerService.clearWanderState(this)
            return
        }

        val intervalMinutes = FocusTimerService.activeReminderIntervalMinutes(this)
        val repeat = FocusTimerService.activeRepeatReminder(this)
        val alreadyAlertedOnce = FocusTimerService.hasWanderAlerted(this)
        if (alreadyAlertedOnce && !repeat) return
        if (!FocusTimerService.shouldAlertForWander(this, intervalMinutes)) return

        val targetLabel = FocusTimerService.activeTargetAppLabel(this)
        AlertFirer.fire(
            this, FocusTimerService.activeAlertTypes(this),
            "Stay focused", "Go back to $targetLabel to stay focused.",
            STAY_IN_NOTIF_ID
        )
        FocusTimerService.markWanderAlerted(this)
    }

    override fun onInterrupt() {}

    companion object {
        private const val STAY_IN_NOTIF_ID = 2001
    }
}
