package com.neural.trigger

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import kotlin.random.Random

class SwipeAccessibilityService : AccessibilityService() {

    companion object {
        var instance: SwipeAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun performHumanSwipe(targetX: Float, targetY: Float) {
        val prefs = getSharedPreferences("NeuralPrefs", MODE_PRIVATE)
        val baseOffset = prefs.getInt("offset", 150).toFloat()
        
        // 1. Human Jitter (इंसानी कंपन)
        val randomOffset = baseOffset + Random.nextInt(-4, 5)
        val randomX = targetX + Random.nextInt(-2, 3)
        
        val path = Path()
        val startY = targetY + (randomOffset / 2)
        val endY = targetY - (randomOffset / 2)
        
        // 2. Curved Swipe (घुमावदार स्वाइप - इंसानों की तरह)
        path.moveTo(randomX, startY)
        val controlX = randomX + Random.nextInt(-15, 15) 
        val controlY = (startY + endY) / 2
        path.quadTo(controlX, controlY, randomX, endY)

        // 3. Random Duration (स्पीड बदलती रहेगी)
        val randomDuration = Random.nextLong(45, 65)

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, randomDuration))
            .build()
            
        dispatchGesture(gesture, null, null)
    }
}
