package com.arav.ai.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Gives ARAV two real capabilities, both gated behind the user manually
 * enabling it in Settings > Accessibility > ARAV AI (Android does not allow
 * silently enabling this service - that's a deliberate OS security control,
 * not a limitation of this code):
 *
 *  1. Read the current screen's text so it can be handed to the AI for
 *     "what's on my screen" / "what does this say" style questions.
 *  2. Perform taps, scrolls and text entry so voice commands like
 *     "scroll down", "tap send", "type hello" actually do something.
 *
 * This is a singleton-style holder (serviceInstance) so CommandRouter can
 * reach the running service without a bound-service dance; standard pattern
 * for accessibility services used as automation backends (Tasker etc).
 */
class AravAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AravAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: ARAV reads the screen on-demand via
        // readScreenText(), not by continuously logging every event
        // (that would be invasive and is not needed for this feature set).
    }

    override fun onInterrupt() {}

    /** Flattened, readable text of everything currently visible on screen. */
    fun readScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val builder = StringBuilder()
        collectText(root, builder)
        return builder.toString().trim()
    }

    private fun collectText(node: AccessibilityNodeInfo, builder: StringBuilder) {
        node.text?.let { if (it.isNotBlank()) builder.append(it).append(". ") }
        node.contentDescription?.let { if (it.isNotBlank()) builder.append(it).append(". ") }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { collectText(it, builder) }
        }
    }

    /** Finds the first clickable node whose text/description matches, and taps it. */
    fun tapByLabel(label: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val target = findNodeByLabel(root, label.lowercase()) ?: return false
        return target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun findNodeByLabel(node: AccessibilityNodeInfo, label: String): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if ((text.contains(label) || desc.contains(label)) && node.isClickable) return node
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                findNodeByLabel(child, label)?.let { return it }
            }
        }
        return null
    }

    /** Types text into whichever field is currently focused for input. */
    fun typeIntoFocusedField(text: String): Boolean {
        val focused = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return false
        val args = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    /** Scroll gesture, direction = "up" or "down". */
    fun scroll(direction: String) {
        val displayMetrics = resources.displayMetrics
        val centerX = displayMetrics.widthPixels / 2f
        val startY = if (direction == "down") displayMetrics.heightPixels * 0.75f else displayMetrics.heightPixels * 0.25f
        val endY = if (direction == "down") displayMetrics.heightPixels * 0.25f else displayMetrics.heightPixels * 0.75f

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 300))
            .build()
        dispatchGesture(gesture, null, null)
    }

    fun goBack() = performGlobalAction(GLOBAL_ACTION_BACK)
    fun goHome() = performGlobalAction(GLOBAL_ACTION_HOME)
}
