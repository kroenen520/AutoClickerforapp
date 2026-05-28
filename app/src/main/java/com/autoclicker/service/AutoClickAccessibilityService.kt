package com.autoclicker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.accessibilityservice.GestureDescription
import kotlin.math.roundToInt

/**
 * 无障碍服务 - 负责执行模拟点击
 */
class AutoClickAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AutoClickAccessibilityService? = null
            private set

        fun isServiceEnabled(): Boolean = instance != null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 不需要处理事件
    }

    override fun onInterrupt() {
        // 服务中断时的处理
    }

    /**
     * 在指定位置执行点击
     * @param x 点击的X坐标
     * @param y 点击的Y坐标
     * @return 是否成功发起点击手势
     */
    fun performClick(x: Float, y: Float): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return false
        }

        val path = Path()
        path.moveTo(x, y)

        val gestureBuilder = GestureDescription.Builder()
        gestureBuilder.addStroke(GestureDescription.StrokeDescription(path, 0, 100))

        val gesture = gestureBuilder.build()
        return dispatchGesture(gesture, null, null)
    }

    /**
     * 在指定位置附近执行随机偏移点击
     * @param centerX 中心X坐标
     * @param centerY 中心Y坐标
     * @param maxOffset 最大偏移量（像素）
     * @return 是否成功发起点击手势
     */
    fun performClickWithRandomOffset(centerX: Float, centerY: Float, maxOffset: Int = 15): Boolean {
        val random = java.util.Random()
        val offsetX = random.nextInt(maxOffset * 2) - maxOffset
        val offsetY = random.nextInt(maxOffset * 2) - maxOffset

        val clickX = centerX + offsetX
        val clickY = centerY + offsetY

        return performClick(clickX, clickY)
    }
}
