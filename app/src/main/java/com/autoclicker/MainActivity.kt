package com.autoclicker

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.autoclicker.service.AutoClickAccessibilityService
import com.autoclicker.service.FloatingWindowService

/**
 * 主Activity - 处理权限请求和启动服务
 */
class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var btnOverlayPermission: Button
    private lateinit var btnAccessibilityPermission: Button
    private lateinit var btnStartService: Button
    private lateinit var btnStopService: Button

    private val OVERLAY_PERMISSION_REQUEST_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        initViews()
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun initViews() {
        tvStatus = findViewById(R.id.tv_status)
        btnOverlayPermission = findViewById(R.id.btn_overlay_permission)
        btnAccessibilityPermission = findViewById(R.id.btn_accessibility_permission)
        btnStartService = findViewById(R.id.btn_start_service)
        btnStopService = findViewById(R.id.btn_stop_service)

        btnOverlayPermission.setOnClickListener {
            requestOverlayPermission()
        }

        btnAccessibilityPermission.setOnClickListener {
            openAccessibilitySettings()
        }

        btnStartService.setOnClickListener {
            startFloatingWindowService()
        }

        btnStopService.setOnClickListener {
            stopFloatingWindowService()
        }
    }

    private fun updateStatus() {
        val hasOverlay = hasOverlayPermission()
        val hasAccessibility = isAccessibilityServiceEnabled()
        val isServiceRunning = FloatingWindowService.instance != null

        val statusBuilder = StringBuilder()
        statusBuilder.append("悬浮窗权限: ${if (hasOverlay) "✓ 已授予" else "✗ 未授予"}\n")
        statusBuilder.append("无障碍服务: ${if (hasAccessibility) "✓ 已开启" else "✗ 未开启"}\n")
        statusBuilder.append("服务状态: ${if (isServiceRunning) "运行中" else "未启动"}")
        
        tvStatus.text = statusBuilder.toString()

        // 更新按钮状态
        btnOverlayPermission.isEnabled = !hasOverlay
        btnStartService.isEnabled = hasOverlay && hasAccessibility && !isServiceRunning
        btnStopService.isEnabled = isServiceRunning

        // 如果权限都已授予且服务未启动，自动启动
        if (hasOverlay && hasAccessibility && !isServiceRunning) {
            btnStartService.visibility = android.view.View.VISIBLE
        }
    }

    private fun hasOverlayPermission(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun requestOverlayPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, OVERLAY_PERMISSION_REQUEST_CODE)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == OVERLAY_PERMISSION_REQUEST_CODE) {
            if (hasOverlayPermission()) {
                Toast.makeText(this, "悬浮窗权限已授予", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "悬浮窗权限被拒绝", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        return AutoClickAccessibilityService.isServiceEnabled()
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
        Toast.makeText(this, "请在列表中找到「自动点击器」并开启", Toast.LENGTH_LONG).show()
    }

    private fun startFloatingWindowService() {
        if (!hasOverlayPermission()) {
            Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
            return
        }

        if (!isAccessibilityServiceEnabled()) {
            Toast.makeText(this, "请先开启无障碍服务", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, FloatingWindowService::class.java).apply {
            action = FloatingWindowService.ACTION_START
        }
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        
        Toast.makeText(this, "服务已启动，请点击悬浮球开始", Toast.LENGTH_SHORT).show()
        updateStatus()
    }

    private fun stopFloatingWindowService() {
        val intent = Intent(this, FloatingWindowService::class.java).apply {
            action = FloatingWindowService.ACTION_STOP
        }
        startService(intent)
        Toast.makeText(this, "服务已停止", Toast.LENGTH_SHORT).show()
        updateStatus()
    }
}
