package com.alvis.assistant.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.alvis.assistant.chat.ui.ChatUi
import com.alvis.assistant.chat.ui.ComposerMode
import com.alvis.assistant.chat.ui.ExchangeStatus

/**
 * Small ALVIS status island drawn above other apps.
 *
 * It is opt-in: the user enables it from the ALVIS toolbar and grants Android's
 * "display over other apps" permission. It only displays ChatUi state; it does
 * not capture input or expose controls from the overlay.
 */
internal class AlvisIslandOverlay(context: Context) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(WindowManager::class.java)
    private val prefs = appContext.getSharedPreferences("alvis_island", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var latest: ChatUi? = null
    private var enabled = prefs.getBoolean("enabled", false)
    private var permissionPending = false
    private var dismissed = false
    private var lastToken = ""
    private var lingerUntil = 0L

    fun toggle() {
        if (!Settings.canDrawOverlays(appContext)) {
            permissionPending = true
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${appContext.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            return
        }
        enabled = !enabled
        prefs.edit().putBoolean("enabled", enabled).apply()
        dismissed = false
        if (enabled) latest?.let(::render) else remove()
    }

    fun onResume() {
        if (permissionPending) {
            permissionPending = false
            if (Settings.canDrawOverlays(appContext)) {
                enabled = true
                prefs.edit().putBoolean("enabled", true).apply()
                latest?.let(::render)
            }
        } else if (enabled && !Settings.canDrawOverlays(appContext)) {
            enabled = false
            prefs.edit().putBoolean("enabled", false).apply()
            remove()
        }
    }

    fun update(ui: ChatUi) {
        latest = ui
        if (enabled && Settings.canDrawOverlays(appContext)) render(ui)
    }

    fun dispose() {
        main.removeCallbacksAndMessages(null)
        remove()
    }

    private fun render(ui: ChatUi) {
        if (!enabled || !Settings.canDrawOverlays(appContext)) {
            remove()
            return
        }
        val exchange = ui.exchanges.lastOrNull()
        val busy = ui.composer == ComposerMode.Busy
        val status = exchange?.status
        val response = when (status) {
            is ExchangeStatus.Done -> status.answer
            is ExchangeStatus.Failed -> status.reason
            is ExchangeStatus.Cancelled -> status.summary ?: "Stopped."
            else -> exchange?.deskReply?.takeIf(String::isNotBlank)
                ?: exchange?.draft?.takeIf(String::isNotBlank)
                ?: exchange?.line?.takeIf(String::isNotBlank)
        }
        val statusLabel = when (status) {
            is ExchangeStatus.Done -> "Complete"
            is ExchangeStatus.Failed -> "Couldn't finish"
            is ExchangeStatus.Cancelled -> "Stopped"
            is ExchangeStatus.NeedsInput -> "Needs your input"
            is ExchangeStatus.NeedsConfirmation -> "Approval needed"
            is ExchangeStatus.NeedsTakeover -> "Needs your attention"
            is ExchangeStatus.Paused -> "Paused"
            is ExchangeStatus.Queued -> "Queued"
            else -> if (busy) "Working" else "Ready"
        }
        val terminal = status is ExchangeStatus.Done ||
            status is ExchangeStatus.Failed || status is ExchangeStatus.Cancelled
        val token = "${statusLabel}|${exchange?.goal.orEmpty()}|${response.orEmpty()}|$busy"
        if (token != lastToken) {
            lastToken = token
            dismissed = false
            if (terminal && !busy) {
                lingerUntil = System.currentTimeMillis() + 10_000L
                main.removeCallbacks(collapse)
                main.postDelayed(collapse, 10_000L)
            }
        }
        if (dismissed) return

        val expanded = busy || status is ExchangeStatus.NeedsInput ||
            status is ExchangeStatus.NeedsConfirmation ||
            status is ExchangeStatus.NeedsTakeover ||
            System.currentTimeMillis() < lingerUntil
        val visibleStatusLabel = if (terminal && !busy && System.currentTimeMillis() >= lingerUntil) "Ready" else statusLabel
        val panel = ensureRoot()
        panel.removeAllViews()
        panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(dp(15), dp(11), dp(15), dp(11))
        panel.background = rounded(Color.BLACK, dp(25).toFloat(), Color.rgb(29, 112, 143))

        val heading = LinearLayout(appContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dot = View(appContext).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (busy) CYAN else Color.rgb(53, 216, 242))
            }
        }
        heading.addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)))
        heading.addView(TextView(appContext).apply {
            text = "  ALVIS"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            letterSpacing = .12f
        }, LinearLayout.LayoutParams(0, dp(22), 1f))
        heading.addView(TextView(appContext).apply {
            text = visibleStatusLabel.uppercase()
            setTextColor(if (busy) CYAN else Color.rgb(141, 224, 180))
            textSize = 9f
            letterSpacing = .08f
        })
        panel.addView(heading)

        val detail = when {
            busy -> response?.takeIf(String::isNotBlank) ?: "Searching for your answer…"
            expanded && response?.isNotBlank() == true -> response
            expanded && status is ExchangeStatus.NeedsInput -> "ALVIS is waiting for your reply."
            expanded && status is ExchangeStatus.NeedsConfirmation -> "Open ALVIS to review this request."
            expanded && status is ExchangeStatus.NeedsTakeover -> "ALVIS needs your attention."
            else -> "Ready · ALVIS is standing by"
        }
        panel.addView(TextView(appContext).apply {
            text = detail
            setTextColor(Color.rgb(220, 234, 245))
            textSize = if (expanded) 13f else 11f
            maxLines = if (expanded) 3 else 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(6), 0, 0)
        })
        if (expanded && busy) {
            panel.addView(LinearLayout(appContext).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(8), 0, 0)
                repeat(5) { index ->
                    addView(View(appContext).apply {
                        background = GradientDrawable().apply {
                            setColor(CYAN)
                            cornerRadius = dp(3).toFloat()
                        }
                    }, LinearLayout.LayoutParams(0, dp(3), 1f).apply {
                        if (index < 4) marginEnd = dp(4)
                    })
                }
            }, LinearLayout.LayoutParams(-1, dp(11)))
        }
        if (expanded) {
            panel.addView(TextView(appContext).apply {
                text = "Tap to open ALVIS  ·  Swipe up to dismiss"
                setTextColor(Color.rgb(139, 166, 185))
                textSize = 10f
                setPadding(0, dp(7), 0, 0)
            })
        } else {
            panel.addView(TextView(appContext).apply {
                text = "Tap to open"
                setTextColor(Color.rgb(139, 166, 185))
                textSize = 9f
                setPadding(0, dp(3), 0, 0)
            })
        }

        val width = dp(if (expanded) 316 else 252)
        val height = WindowManager.LayoutParams.WRAP_CONTENT
        val layout = params ?: WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(32)
        }.also { params = it }
        layout.width = width
        layout.height = height
        if (panel.parent == null) {
            runCatching { windowManager.addView(panel, layout) }
        } else {
            runCatching { windowManager.updateViewLayout(panel, layout) }
        }
    }

    private val collapse = Runnable { latest?.let(::render) }

    private fun ensureRoot(): LinearLayout {
        root?.let { return it }
        return LinearLayout(appContext).apply {
            orientation = LinearLayout.VERTICAL
            elevation = dp(12).toFloat()
            setOnTouchListener(object : View.OnTouchListener {
                private var downY = 0f
                override fun onTouch(view: View, event: MotionEvent): Boolean {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downY = event.rawY
                            return true
                        }
                        MotionEvent.ACTION_UP -> {
                            if (downY - event.rawY > dp(24)) {
                                dismissed = true
                                remove()
                            } else {
                                openAlvis()
                            }
                            return true
                        }
                    }
                    return true
                }
            })
            root = this
        }
    }

    private fun openAlvis() {
        val intent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (intent != null) appContext.startActivity(intent)
    }

    private fun remove() {
        root?.let { view -> runCatching { windowManager.removeView(view) } }
    }

    private fun rounded(fill: Int, radius: Float, stroke: Int) =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius
            setStroke(dp(1), stroke)
        }

    private fun dp(value: Int): Int =
        (value * appContext.resources.displayMetrics.density).toInt()

    private companion object {
        const val CYAN = 0xFF55C8FF.toInt()
    }
}
