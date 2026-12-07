package com.resilient.ioslauncher.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class EdgeGestureAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: EdgeGestureAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Reserved for One-Handed Edge Gesture triggers & custom transitions
    }

    override fun onInterrupt() {
        instance = null
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun triggerRecents() {
        performGlobalAction(GLOBAL_ACTION_RECENTS)
    }

    fun triggerBack() {
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun triggerLockScreen() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }
    }
}
