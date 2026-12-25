package com.jarvis.assistant.tools

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import com.jarvis.assistant.service.JarvisAccessibilityService
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class InspectedElement(
    val id: Int,
    val label: String,
    val bounds: Rect,
    val editable: Boolean,
    val clickable: Boolean,
    val node: AccessibilityNodeInfo
)

data class ScreenSnapshot(
    val packageName: String,
    val elements: List<InspectedElement>,
    val signature: String
)

class ScreenInspector {

    @Volatile
    private var latestSnapshot: ScreenSnapshot? = null

    fun inspect(): Result<ScreenSnapshot> {
        val service = JarvisAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Turn on JARVIS Phone Control in Settings."))
        val root = service.rootInActiveWindow
            ?: return Result.failure(IllegalStateException("No active screen available."))
        val pkg = root.packageName?.toString().orEmpty()
        if (BlockedApps.isBlocked(pkg)) {
            return Result.failure(
                SecurityException("Banking, payment, wallet, authenticator, and password apps are blocked.")
            )
        }

        val collected = mutableListOf<InspectedElement>()
        walk(root, collected, maxNodes = 90)
        val sig = "$pkg|${collected.take(15).joinToString(",") { it.label }}"
        val snapshot = ScreenSnapshot(pkg, collected, sig)
        latestSnapshot = snapshot
        return Result.success(snapshot)
    }

    private fun walk(node: AccessibilityNodeInfo?, out: MutableList<InspectedElement>, maxNodes: Int) {
        if (node == null || out.size >= maxNodes) return
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val rawText = node.text?.toString()?.trim()
            ?.ifEmpty { node.contentDescription?.toString()?.trim() }
            ?.ifEmpty { node.hintText?.toString()?.trim() }
            .orEmpty()

        val interesting = (node.isClickable || node.isEditable) && rawText.isNotEmpty() && !rect.isEmpty
        if (interesting && !node.isPassword) {
            out += InspectedElement(
                id = out.size + 1,
                label = rawText.take(80),
                bounds = rect,
                editable = node.isEditable,
                clickable = node.isClickable,
                node = node
            )
        }
        for (i in 0 until node.childCount) {
            walk(node.getChild(i), out, maxNodes)
            if (out.size >= maxNodes) break
        }
    }

    suspend fun tapLabel(label: String, longPress: Boolean = false): Result<String> {
        val service = JarvisAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Turn on Phone Control in Settings."))
        val snap = latestSnapshot
            ?: return Result.failure(IllegalStateException("Screen changed. Call inspect_screen first."))
        val target = snap.elements.firstOrNull { it.label.equals(label, ignoreCase = true) }
            ?: snap.elements.firstOrNull { it.label.contains(label, ignoreCase = true) }
            ?: return Result.failure(IllegalStateException("Element \"$label\" is not on this screen."))

        val x = target.bounds.centerX().toFloat()
        val y = target.bounds.centerY().toFloat()
        val ok = dispatchTap(service, x, y, if (longPress) 700L else 60L)
        return if (ok) Result.success("Tapped \"${target.label}\"")
        else Result.failure(IllegalStateException("Could not tap \"${target.label}\"."))
    }

    fun typeText(label: String, text: String): Result<String> {
        val snap = latestSnapshot
            ?: return Result.failure(IllegalStateException("Call inspect_screen first."))
        val target = snap.elements.firstOrNull { it.editable && it.label.contains(label, ignoreCase = true) }
            ?: return Result.failure(IllegalStateException("Editable field \"$label\" not found."))
        if (target.node.isPassword) {
            return Result.failure(SecurityException("Never type passwords, PINs, card numbers, or security codes."))
        }
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = target.node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return if (ok) Result.success("Typed into \"${target.label}\"")
        else Result.failure(IllegalStateException("Could not type into \"${target.label}\"."))
    }

    suspend fun scroll(direction: String, distance: Float = 0.6f): Result<String> {
        val service = JarvisAccessibilityService.instance
            ?: return Result.failure(IllegalStateException("Turn on Phone Control in Settings."))
        val dm = service.resources.displayMetrics
        val cx = dm.widthPixels / 2f
        val cy = dm.heightPixels / 2f
        val dy = dm.heightPixels * distance.coerceIn(0.2f, 0.85f) / 2f
        val dx = dm.widthPixels * distance.coerceIn(0.2f, 0.85f) / 2f
        val (sx, sy, ex, ey) = when (direction.lowercase()) {
            "down" -> listOf(cx, cy + dy, cx, cy - dy)
            "up" -> listOf(cx, cy - dy, cx, cy + dy)
            "left" -> listOf(cx + dx, cy, cx - dx, cy)
            "right" -> listOf(cx - dx, cy, cx + dx, cy)
            else -> return Result.failure(IllegalArgumentException("Unknown direction: $direction"))
        }
        val path = Path().apply {
            moveTo(sx, sy)
            lineTo(ex, ey)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 320))
            .build()
        val ok = suspendCancellableCoroutine<Boolean> { cont ->
            service.dispatchGesture(gesture, object : android.accessibilityservice.AccessibilityService.GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(true)
                }
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(false)
                }
            }, null)
        }
        return if (ok) Result.success("Scrolled $direction")
        else Result.failure(IllegalStateException("Could not scroll $direction."))
    }

    private suspend fun dispatchTap(
        service: JarvisAccessibilityService,
        x: Float,
        y: Float,
        durationMs: Long
    ): Boolean = suspendCancellableCoroutine { cont ->
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        service.dispatchGesture(gesture, object : android.accessibilityservice.AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                if (cont.isActive) cont.resume(true)
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (cont.isActive) cont.resume(false)
            }
        }, null)
    }
}
