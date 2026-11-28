package br.efg.smartlauncher

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import br.efg.engine.GestureEdge
import br.efg.engine.GestureNavigation
import br.efg.engine.NavigationAction
import kotlin.math.abs
import kotlin.math.roundToInt

class GestureService : AccessibilityService(), SharedPreferences.OnSharedPreferenceChangeListener {
    private val prefs by lazy { getSharedPreferences("organizer_v1", MODE_PRIVATE) }
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val handles = mutableListOf<View>()
    private var registered = false
    private var pending: NavigationAction? = null
    private var pendingAt = 0L
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) clearHandles() else sync()
        }
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()
    private fun isHome(): Boolean = if (Build.VERSION.SDK_INT >= 29) {
        getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
    } else {
        packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName == packageName
    }
    private fun allowed(): Boolean {
        if (!prefs.getBoolean("gestures_enabled", false) || !isHome()) return false
        if (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false) return false
        if (getSystemService(PowerManager::class.java)?.isInteractive != true) return false
        return resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE ||
            !prefs.getBoolean("gestures_pause_landscape", true)
    }
    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs.registerOnSharedPreferenceChangeListener(this)
        if (!registered) {
            val filter = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_SCREEN_ON) }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(screenReceiver, filter)
            registered = true
        }
        sync()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { sync() }
    override fun onInterrupt() { clearHandles() }
    override fun onConfigurationChanged(newConfig: Configuration) { super.onConfigurationChanged(newConfig); clearHandles(); sync() }
    override fun onSharedPreferenceChanged(prefs: SharedPreferences?, key: String?) { if (key?.startsWith("gestures_") == true) sync() }
    private fun clearHandles() {
        handles.forEach { runCatching { wm.removeViewImmediate(it) } }
        handles.clear()
        pending = null
    }
    private fun sync() {
        if (!allowed()) { if (handles.isNotEmpty()) clearHandles(); return }
        if (handles.isNotEmpty()) return
        try {
            addHandle(GestureEdge.LEFT)
            addHandle(GestureEdge.RIGHT)
            addHandle(GestureEdge.BOTTOM)
        } catch (_: Exception) {
            clearHandles()
            prefs.edit().putBoolean("gestures_enabled", false).apply()
            Toast.makeText(this, "Gestos EFG indisponíveis; use a navegação do sistema.", Toast.LENGTH_LONG).show()
        }
    }
    private fun addHandle(edge: GestureEdge) {
        val bottom = edge == GestureEdge.BOTTOM
        val handle = View(this).apply {
            background = GradientDrawable().apply { setColor(Color.argb(165, 45, 180, 133)); cornerRadius = dp(8).toFloat() }
            contentDescription = if (bottom) "Gestos EFG: início e recentes" else "Gestos EFG: voltar"
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val params = WindowManager.LayoutParams(
            dp(if (bottom) 112 else 12), dp(if (bottom) 14 else 100),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = when (edge) {
                GestureEdge.LEFT -> Gravity.LEFT or Gravity.CENTER_VERTICAL
                GestureEdge.RIGHT -> Gravity.RIGHT or Gravity.CENTER_VERTICAL
                GestureEdge.BOTTOM -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            if (bottom) y = dp(30)
            title = "EFG navigation handle"
        }
        var x = 0f; var y = 0f; var lastX = 0f; var lastY = 0f; var movedAt = 0L; var tracking = false
        val density = resources.displayMetrics.density
        handle.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    tracking = allowed()
                    x = event.rawX; y = event.rawY; lastX = x; lastY = y; movedAt = event.eventTime
                    tracking
                }
                MotionEvent.ACTION_MOVE -> {
                    if (tracking && (abs(event.rawX - lastX) >= dp(5) || abs(event.rawY - lastY) >= dp(5))) {
                        lastX = event.rawX; lastY = event.rawY; movedAt = event.eventTime
                    }
                    true
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> { tracking = false; true }
                MotionEvent.ACTION_UP -> {
                    if (tracking && allowed()) {
                        if (abs(event.rawX-lastX) >= dp(5) || abs(event.rawY-lastY) >= dp(5)) movedAt = event.eventTime
                        val action = GestureNavigation.recognize(edge, (event.rawX-x)/density, (event.rawY-y)/density, event.eventTime-movedAt)
                        if (action != null) navigate(action)
                    }
                    tracking = false
                    view.performClick()
                    true
                }
                else -> true
            }
        }
        wm.addView(handle, params)
        handles.add(handle)
    }
    private fun navigate(action: NavigationAction) {
        val now = SystemClock.elapsedRealtime()
        if (prefs.getBoolean("gestures_confirm", false) && (pending != action || now-pendingAt > 1600)) {
            pending = action; pendingAt = now
            Toast.makeText(this, "Repita o gesto para confirmar", Toast.LENGTH_SHORT).show()
            return
        }
        pending = null
        val id = when(action) {
            NavigationAction.BACK -> GLOBAL_ACTION_BACK
            NavigationAction.HOME -> GLOBAL_ACTION_HOME
            NavigationAction.RECENTS -> GLOBAL_ACTION_RECENTS
        }
        if (!performGlobalAction(id)) Toast.makeText(this, "Ação indisponível no sistema", Toast.LENGTH_SHORT).show()
    }
    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(this)
        if (registered) { unregisterReceiver(screenReceiver); registered = false }
        clearHandles()
        super.onDestroy()
    }
}
