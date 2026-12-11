package com.example.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Shader
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.NotePdfApp
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.BanglaStrings
import com.example.core.i18n.EnglishStrings
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.entity.DocumentEntity
import com.example.data.local.entity.DocumentOrigin
import com.example.data.preferences.PresetSlateThemes
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.SlateButtonShape
import com.example.data.preferences.SlateDockStyle
import com.example.data.preferences.SlateSoundHapticProfile
import com.example.data.preferences.SlateSurfaceStyle
import com.example.data.preferences.SlateThemePreset
import com.example.data.preferences.SlateToolIconStyle
import com.example.data.preferences.SlateUiFont
import com.example.model.HighlighterMode
import com.example.model.PenStyle
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.PdfRenderCache
import com.example.ui.components.DockEdge
import com.example.ui.components.SharedDockBarContent
import com.example.ui.components.SharedDockPrefs
import com.example.ui.components.SharedToolOptionsPopup
import com.example.ui.theme.AppIcons
import com.example.ui.theme.DesignThemeSpec
import com.example.ui.theme.LocalDesignTheme
import com.example.ui.theme.LocalSlateTheme
import com.example.ui.theme.LocalThemeCustomization
import com.example.ui.theme.ResolvedSlateTheme
import com.example.ui.theme.ThemeCustomizationSpec
import com.example.ui.theme.buildDynamicColorScheme
import com.example.ui.theme.buildNotePdfTypography
import com.example.ui.theme.designThemeSpecFor
import com.example.ui.theme.resolveSlateTheme
import com.example.viewmodel.EditorTool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * F23 Desktop Overlay & Floating Toolbar.
 * Renders the unified Compose SharedDockBarContent & SharedToolOptionsPopup inside
 * WindowManager ComposeView windows, with 4-edge drag-snap, orientation flip + persistence,
 * synchronous outside-tap submenu dismissal on the first canvas stroke, and smooth vector ink.
 */
class OverlayDrawService : Service() {

    enum class OverlayTool {
        PEN, HIGHLIGHTER, ERASER, LASER
    }

    private class OverlayServiceLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            viewModelStore.clear()
        }
    }

    private var windowManager: WindowManager? = null
    private var canvasView: OverlayCanvasView? = null
    private var canvasParams: WindowManager.LayoutParams? = null
    private var toolbarHost: FrameLayout? = null
    private var toolbarParams: WindowManager.LayoutParams? = null
    private var subMenuView: ComposeView? = null
    private var subMenuParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayServiceLifecycleOwner? = null

    private lateinit var overlayPrefs: SharedPreferences

    private var passThroughMode: Boolean by mutableStateOf(false)
    private var activeTool: OverlayTool by mutableStateOf(OverlayTool.PEN)
    private var expandedTool: OverlayTool? by mutableStateOf(null)

    private var penColors: List<Int> by mutableStateOf(SettingsRepository.DefaultPenQuickPalette)
    private var hlColors: List<Int> by mutableStateOf(SettingsRepository.DefaultHighlighterQuickPalette)
    private var laserColors: List<Int> by mutableStateOf(SettingsRepository.DefaultLaserQuickPalette)

    private var penStyle: PenStyle by mutableStateOf(PenStyle.BALLPOINT)
    private var penColor: Int by mutableIntStateOf(SettingsRepository.DefaultPenQuickPalette[1])
    private var penWidth: Float by mutableFloatStateOf(6f)
    private var penOpacity: Float by mutableFloatStateOf(1.0f)

    private var hlMode: HighlighterMode by mutableStateOf(HighlighterMode.FREEHAND)
    private var hlColor: Int by mutableIntStateOf(SettingsRepository.DefaultHighlighterQuickPalette[0])
    private var hlWidth: Float by mutableFloatStateOf(24f)
    private var hlOpacity: Float by mutableFloatStateOf(0.42f)
    private var hlWaveAmp: Float by mutableFloatStateOf(1.0f)

    private var eraserIsArea: Boolean by mutableStateOf(false)
    private var eraserSize: Float by mutableFloatStateOf(28f)

    private var laserColor: Int by mutableIntStateOf(SettingsRepository.DefaultLaserQuickPalette[0])
    private var laserWidth: Float by mutableFloatStateOf(8f)
    private var laserFadeSec: Float by mutableFloatStateOf(1.5f)
    private var laserPointOnly: Boolean by mutableStateOf(false)
    private var laserBlink: Boolean by mutableStateOf(true)

    private var canUndoState: Boolean by mutableStateOf(false)
    private var canRedoState: Boolean by mutableStateOf(false)

    private var dockEdge: DockEdge by mutableStateOf(DockEdge.RIGHT)
    private var dockOffsetFrac: Float by mutableFloatStateOf(0.22f)
    private var isHorizontalDock: Boolean by mutableStateOf(false)

    private var themeAccent: Int by mutableIntStateOf(0xFF2563EB.toInt())
    private var themePresetId: String by mutableStateOf(PresetSlateThemes.first().id)
    private var themeIsDark: Boolean by mutableStateOf(false)
    private var themeHighContrast: Boolean by mutableStateOf(false)

    private var appLanguage: AppLanguage by mutableStateOf(AppLanguage.ENGLISH)
    private var uiFont: SlateUiFont by mutableStateOf(SlateUiFont.SYSTEM_BENGALI)
    private var fontScale: Float by mutableFloatStateOf(1.0f)
    private var surfaceStyle: SlateSurfaceStyle by mutableStateOf(SlateSurfaceStyle.FROSTED_GLASS)
    private var dockStyle: SlateDockStyle by mutableStateOf(SlateDockStyle.FLOATING_PILL)
    private var glassOpacity: Float by mutableFloatStateOf(0.84f)
    private var buttonShape: SlateButtonShape by mutableStateOf(SlateButtonShape.SMOOTH_ROUND)
    private var soundHaptic: SlateSoundHapticProfile by mutableStateOf(SlateSoundHapticProfile.CRISP_TAP)
    private var toolIconStyle: SlateToolIconStyle by mutableStateOf(SlateToolIconStyle.REALISTIC_STUDIO)
    private var dockRadiusDp: Float by mutableFloatStateOf(22f)
    private var borderWidthDp: Float by mutableFloatStateOf(1.2f)
    private var cornerScale: Float by mutableFloatStateOf(1.0f)

    private var isEdgePeeked: Boolean by mutableStateOf(false)

    @Volatile
    private var captureInProgress: Boolean = false

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var applySnappedDockPositionAction: (() -> Unit)? = null
    private var updateCanvasTouchableAction: (() -> Unit)? = null
    private var dismissSubMenuAction: (() -> Unit)? = null

    @Volatile
    private var suppressPrefReload: Boolean = false

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (suppressPrefReload) return@OnSharedPreferenceChangeListener
        if (key == "pen_colors_csv" ||
            key == "hl_colors_csv" ||
            key == "laser_colors_csv" ||
            key == "theme_accent_argb" ||
            key == "theme_preset_id" ||
            key == "theme_is_dark" ||
            key == "theme_high_contrast" ||
            key == "app_language" ||
            key == "ui_font" ||
            key == "font_scale" ||
            key == "surface_style" ||
            key == "dock_style" ||
            key == "glass_opacity" ||
            key == "button_shape" ||
            key == "sound_haptic" ||
            key == "tool_icon_style" ||
            key == "dock_radius_dp" ||
            key == "border_width_dp" ||
            key == "corner_scale"
        ) {
            loadPalettesFromPrefs()
            loadThemeAndLanguageFromPrefs()
            if (key == "app_language") {
                ensureForegroundNotification(useMediaProjection = false)
            }
        }
    }

    private var prefsRegistered = false

    private fun overlayStrings(): AppStrings =
        if (appLanguage == AppLanguage.BANGLA) BanglaStrings else EnglishStrings

    private fun ensureForegroundNotification(useMediaProjection: Boolean = false) {
        val strings = overlayStrings()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Screen Annotation Overlay",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        setShowBadge(false)
                        description = "Keeps floating drawing toolbar active over other apps"
                    }
                )
            }
        }
        val openIntent = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, OverlayDrawService::class.java).apply { action = ACTION_STOP_OVERLAY },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(strings.overlayServiceActiveTitle)
            .setContentText(strings.overlayServiceActiveSubtitle)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openIntent)
            .addAction(0, strings.overlayStopAction, stopIntent)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val fgsType = if (useMediaProjection) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            startForeground(NOTIF_ID, notif, fgsType)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && useMediaProjection) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        overlayPrefs = getSharedPreferences(SettingsRepository.OVERLAY_PREFS_NAME, Context.MODE_PRIVATE)
        loadFromPrefs()
        ensureForegroundNotification(useMediaProjection = false)
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        if (!prefsRegistered) {
            overlayPrefs.registerOnSharedPreferenceChangeListener(prefListener)
            prefsRegistered = true
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        lifecycleOwner = OverlayServiceLifecycleOwner().also { it.onCreate() }
        attachOverlayViews()
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!::overlayPrefs.isInitialized) {
            overlayPrefs = getSharedPreferences(SettingsRepository.OVERLAY_PREFS_NAME, Context.MODE_PRIVATE)
        }
        loadFromPrefs()
        ensureForegroundNotification(useMediaProjection = false)
        if (intent?.action == ACTION_STOP_OVERLAY) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_SCREEN_CAPTURE_RESULT) {
            val resultCode = intent.getIntExtra(EXTRA_CAPTURE_RESULT_CODE, android.app.Activity.RESULT_CANCELED)
            val data = IntentCompat.getParcelableExtra(intent, EXTRA_CAPTURE_DATA, Intent::class.java)
            handleScreenCaptureResult(resultCode, data)
            return START_STICKY
        }
        if (intent?.action == ACTION_SCREEN_CAPTURE_DENIED) {
            handleScreenCaptureDenied()
            return START_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!prefsRegistered) {
            overlayPrefs.registerOnSharedPreferenceChangeListener(prefListener)
            prefsRegistered = true
        }
        if (windowManager == null) {
            windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        }
        if (lifecycleOwner == null) {
            lifecycleOwner = OverlayServiceLifecycleOwner().also { it.onCreate() }
        }
        if (canvasView == null || toolbarHost == null) {
            passThroughMode = false
            isEdgePeeked = false
            attachOverlayViews()
        } else {
            passThroughMode = false
            isEdgePeeked = false
            syncCanvasState()
            updateCanvasTouchableAction?.invoke()
            toolbarHost?.post { applySnappedDockPositionAction?.invoke() }
        }
        isRunning = true
        return START_STICKY
    }

    private fun OverlayTool.toEditorTool(): EditorTool = when (this) {
        OverlayTool.PEN -> EditorTool.PEN
        OverlayTool.HIGHLIGHTER -> EditorTool.HIGHLIGHTER
        OverlayTool.ERASER -> EditorTool.ERASER
        OverlayTool.LASER -> EditorTool.LASER_POINTER
    }

    private fun EditorTool.toOverlayToolOrNull(): OverlayTool? = when (this) {
        EditorTool.PEN -> OverlayTool.PEN
        EditorTool.HIGHLIGHTER -> OverlayTool.HIGHLIGHTER
        EditorTool.ERASER, EditorTool.ERASER_STROKE, EditorTool.ERASER_PIXEL -> OverlayTool.ERASER
        EditorTool.LASER_POINTER -> OverlayTool.LASER
        else -> null
    }

    private fun loadPalettesFromPrefs() {
        val parsedPen = SettingsRepository.parseColorCsv(overlayPrefs.getString("pen_colors_csv", "") ?: "")
        if (parsedPen.isNotEmpty()) penColors = parsedPen

        val parsedHl = SettingsRepository.parseColorCsv(overlayPrefs.getString("hl_colors_csv", "") ?: "")
        if (parsedHl.isNotEmpty()) hlColors = parsedHl

        val parsedLaser = SettingsRepository.parseColorCsv(overlayPrefs.getString("laser_colors_csv", "") ?: "")
        if (parsedLaser.isNotEmpty()) laserColors = parsedLaser
    }

    private fun loadThemeAndLanguageFromPrefs() {
        themeAccent = overlayPrefs.getInt("theme_accent_argb", 0xFF2563EB.toInt())
        themePresetId = overlayPrefs.getString("theme_preset_id", PresetSlateThemes.first().id)
            ?: PresetSlateThemes.first().id
        themeIsDark = overlayPrefs.getBoolean("theme_is_dark", false)
        themeHighContrast = overlayPrefs.getBoolean("theme_high_contrast", false)
        appLanguage = runCatching {
            AppLanguage.valueOf(overlayPrefs.getString("app_language", AppLanguage.ENGLISH.name) ?: AppLanguage.ENGLISH.name)
        }.getOrDefault(AppLanguage.ENGLISH)
        uiFont = runCatching {
            SlateUiFont.valueOf(overlayPrefs.getString("ui_font", SlateUiFont.SYSTEM_BENGALI.name) ?: SlateUiFont.SYSTEM_BENGALI.name)
        }.getOrDefault(SlateUiFont.SYSTEM_BENGALI)
        fontScale = overlayPrefs.getFloat("font_scale", 1.0f).coerceIn(0.8f, 1.4f)
        surfaceStyle = runCatching {
            SlateSurfaceStyle.valueOf(overlayPrefs.getString("surface_style", SlateSurfaceStyle.FROSTED_GLASS.name) ?: SlateSurfaceStyle.FROSTED_GLASS.name)
        }.getOrDefault(SlateSurfaceStyle.FROSTED_GLASS)
        dockStyle = runCatching {
            SlateDockStyle.valueOf(overlayPrefs.getString("dock_style", SlateDockStyle.FLOATING_PILL.name) ?: SlateDockStyle.FLOATING_PILL.name)
        }.getOrDefault(SlateDockStyle.FLOATING_PILL)
        glassOpacity = overlayPrefs.getFloat("glass_opacity", 0.84f).coerceIn(0.35f, 1.0f)
        buttonShape = runCatching {
            SlateButtonShape.valueOf(overlayPrefs.getString("button_shape", SlateButtonShape.SMOOTH_ROUND.name) ?: SlateButtonShape.SMOOTH_ROUND.name)
        }.getOrDefault(SlateButtonShape.SMOOTH_ROUND)
        soundHaptic = runCatching {
            SlateSoundHapticProfile.valueOf(overlayPrefs.getString("sound_haptic", SlateSoundHapticProfile.CRISP_TAP.name) ?: SlateSoundHapticProfile.CRISP_TAP.name)
        }.getOrDefault(SlateSoundHapticProfile.CRISP_TAP)
        toolIconStyle = runCatching {
            SlateToolIconStyle.valueOf(overlayPrefs.getString("tool_icon_style", SlateToolIconStyle.REALISTIC_STUDIO.name) ?: SlateToolIconStyle.REALISTIC_STUDIO.name)
        }.getOrDefault(SlateToolIconStyle.REALISTIC_STUDIO)
        dockRadiusDp = overlayPrefs.getFloat("dock_radius_dp", 22f).coerceIn(6f, 32f)
        borderWidthDp = overlayPrefs.getFloat("border_width_dp", 1.2f).coerceIn(0f, 3.5f)
        cornerScale = overlayPrefs.getFloat("corner_scale", 1.0f).coerceIn(0.4f, 1.6f)
    }

    private fun loadFromPrefs() {
        loadPalettesFromPrefs()

        penStyle = runCatching {
            PenStyle.valueOf(overlayPrefs.getString("pen_style", PenStyle.BALLPOINT.name) ?: PenStyle.BALLPOINT.name)
        }.getOrDefault(PenStyle.BALLPOINT)
        penColor = overlayPrefs.getInt("pen_color", penColors.firstOrNull() ?: 0xFF1D4ED8.toInt())
        penWidth = overlayPrefs.getFloat("pen_width", 6f).coerceIn(0.25f, 28f)
        penOpacity = overlayPrefs.getFloat("pen_opacity", 1f).coerceIn(0.1f, 1f)

        hlMode = runCatching {
            HighlighterMode.valueOf(overlayPrefs.getString("hl_mode", HighlighterMode.FREEHAND.name) ?: HighlighterMode.FREEHAND.name)
        }.getOrDefault(HighlighterMode.FREEHAND)
        hlColor = overlayPrefs.getInt("hl_color", hlColors.firstOrNull() ?: 0xFFFDE047.toInt())
        hlWidth = overlayPrefs.getFloat("hl_width", 24f).coerceIn(6f, 48f)
        hlOpacity = overlayPrefs.getFloat("hl_opacity", 0.42f).coerceIn(0.10f, 0.90f)
        hlWaveAmp = overlayPrefs.getFloat("hl_wave_amp", 1.0f).coerceIn(0.4f, 2.5f)

        eraserIsArea = overlayPrefs.getBoolean("eraser_is_pixel", false)
        eraserSize = overlayPrefs.getFloat("eraser_size", 28f).coerceIn(3f, 60f)

        laserColor = overlayPrefs.getInt("laser_color", laserColors.firstOrNull() ?: 0xFFEF4444.toInt())
        laserWidth = overlayPrefs.getFloat("laser_width", 8f).coerceIn(2f, 20f)
        laserFadeSec = overlayPrefs.getFloat("laser_fade", 1.5f).coerceIn(0.5f, 4.5f)
        laserPointOnly = overlayPrefs.getBoolean("laser_point_only", false)
        laserBlink = overlayPrefs.getBoolean("laser_blink", true)
        loadThemeAndLanguageFromPrefs()

        val dockPref = SharedDockPrefs.load(this)
        dockEdge = dockPref.edge
        dockOffsetFrac = dockPref.offsetFrac
        isHorizontalDock = dockPref.isHorizontal
    }

    private fun persistToolPrefs() {
        suppressPrefReload = true
        try {
            overlayPrefs.edit()
                .putString("pen_style", penStyle.name)
                .putInt("pen_color", penColor)
                .putFloat("pen_width", penWidth)
                .putFloat("pen_opacity", penOpacity)
                .putString("hl_mode", hlMode.name)
                .putInt("hl_color", hlColor)
                .putFloat("hl_width", hlWidth)
                .putFloat("hl_opacity", hlOpacity)
                .putFloat("hl_wave_amp", hlWaveAmp)
                .putBoolean("eraser_is_pixel", eraserIsArea)
                .putFloat("eraser_size", eraserSize)
                .putInt("laser_color", laserColor)
                .putFloat("laser_width", laserWidth)
                .putFloat("laser_fade", laserFadeSec)
                .putBoolean("laser_point_only", laserPointOnly)
                .putBoolean("laser_blink", laserBlink)
                .apply()
        } finally {
            suppressPrefReload = false
        }
    }

    private fun syncCanvasState() {
        val cView = canvasView ?: return
        cView.currentTool = activeTool
        cView.penStyle = penStyle
        cView.penColor = penColor
        cView.penWidth = penWidth
        cView.penOpacity = penOpacity
        cView.hlMode = hlMode
        cView.hlColor = hlColor
        cView.hlWidth = hlWidth
        cView.hlAlpha = (hlOpacity * 255f).roundToInt().coerceIn(25, 230)
        cView.hlWaveAmp = hlWaveAmp
        cView.eraserIsArea = eraserIsArea
        cView.eraserRadiusPx = (eraserSize * resources.displayMetrics.density * 0.75f).coerceIn(10f, 120f)
        cView.laserColor = laserColor
        cView.laserWidth = laserWidth
        cView.laserFadeSec = laserFadeSec
        cView.laserPointOnly = laserPointOnly
        cView.laserBlink = laserBlink
    }

    private fun usableScreenBounds(wm: WindowManager): android.graphics.Rect {
        val dp = resources.displayMetrics.density
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = wm.currentWindowMetrics
            val b = android.graphics.Rect(metrics.bounds)
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            return android.graphics.Rect(
                b.left + insets.left,
                b.top + insets.top,
                b.right - insets.right,
                b.bottom - insets.bottom
            )
        }
        val m = resources.displayMetrics
        val topInset = runCatching {
            val id = resources.getIdentifier("status_bar_height", "dimen", "android")
            if (id > 0) resources.getDimensionPixelSize(id) else (24 * dp).toInt()
        }.getOrDefault((24 * dp).toInt())
        val botInset = (24 * dp).toInt()
        return android.graphics.Rect(0, topInset, m.widthPixels, (m.heightPixels - botInset).coerceAtLeast(topInset + 200))
    }

    private fun attachLifecycleOwners(view: View) {
        val owner = lifecycleOwner ?: return
        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeViewModelStoreOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)
    }

    private fun activeOverlayPreset(): SlateThemePreset =
        PresetSlateThemes.find { it.id == themePresetId } ?: PresetSlateThemes.first()

    private fun overlayResolvedSlateTheme(): ResolvedSlateTheme =
        resolveSlateTheme(
            preset = activeOverlayPreset(),
            isDark = themeIsDark,
            highContrast = themeHighContrast
        )

    private fun overlayDesignThemeSpec(): DesignThemeSpec =
        designThemeSpecFor(
            preset = activeOverlayPreset(),
            cornerScale = cornerScale,
            dockStyle = dockStyle,
            surfaceStyle = surfaceStyle,
            explicitBorderWidthDp = borderWidthDp,
            explicitDockRadiusDp = dockRadiusDp
        )

    private fun overlayCustomizationSpec(): ThemeCustomizationSpec =
        ThemeCustomizationSpec(
            toolIconStyle = toolIconStyle,
            uiFont = uiFont,
            surfaceStyle = surfaceStyle,
            dockStyle = dockStyle,
            soundHaptic = soundHaptic,
            cornerScale = cornerScale,
            glassOpacity = glassOpacity,
            buttonShape = buttonShape,
            borderWidthDp = borderWidthDp,
            dockRadiusDp = dockRadiusDp
        )

    private fun overlayTypography() =
        buildNotePdfTypography(
            fontScale = fontScale,
            headingMono = activeOverlayPreset().headingMono,
            uiFont = uiFont
        )

    private fun overlayThemeColorScheme(): androidx.compose.material3.ColorScheme =
        buildDynamicColorScheme(
            preset = activeOverlayPreset(),
            isDark = themeIsDark,
            highContrast = themeHighContrast
        )

    private fun launchOneTapScreenCapture() {
        if (captureInProgress) return
        captureInProgress = true
        dismissSubMenuAction?.invoke()
        toolbarHost?.visibility = View.INVISIBLE
        canvasView?.visibility = View.INVISIBLE
        mainHandler.postDelayed({
            val captureIntent = Intent(this, OverlayScreenCaptureActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            val started = runCatching { startActivity(captureIntent) }.isSuccess
            if (!started) {
                handleScreenCaptureDenied()
            }
        }, 120L)
    }

    private fun restoreViewsAfterCapture() {
        toolbarHost?.visibility = View.VISIBLE
        canvasView?.visibility = View.VISIBLE
        captureInProgress = false
    }

    private fun handleScreenCaptureDenied() {
        val cView = canvasView
        if (cView != null && cView.canUndo()) {
            val dm = resources.displayMetrics
            val w = (cView.width.takeIf { it > 0 } ?: dm.widthPixels).coerceAtLeast(360)
            val h = (cView.height.takeIf { it > 0 } ?: dm.heightPixels).coerceAtLeast(360)
            val sheetBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheetBmp)
            canvas.drawColor(if (themeIsDark) 0xFF0F172A.toInt() else Color.WHITE)
            cView.draw(canvas)
            restoreViewsAfterCapture()
            saveCapturedBitmapToSlate(sheetBmp)
        } else {
            restoreViewsAfterCapture()
        }
    }

    private fun handleScreenCaptureResult(resultCode: Int, data: Intent?) {
        if (resultCode != android.app.Activity.RESULT_OK || data == null) {
            handleScreenCaptureDenied()
            return
        }
        ensureForegroundNotification(useMediaProjection = true)
        mainHandler.postDelayed({
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            val projection: MediaProjection? = runCatching { mgr?.getMediaProjection(resultCode, data) }.getOrNull()
            if (projection == null) {
                ensureForegroundNotification(useMediaProjection = false)
                handleScreenCaptureDenied()
                return@postDelayed
            }
            val dm = resources.displayMetrics
            val width = (canvasView?.width?.takeIf { it > 0 } ?: dm.widthPixels).coerceAtLeast(360)
            val height = (canvasView?.height?.takeIf { it > 0 } ?: dm.heightPixels).coerceAtLeast(360)
            val densityDpi = dm.densityDpi.coerceAtLeast(160)
            val bgThread = HandlerThread("SlateOverlayCapture").apply { start() }
            val bgHandler = Handler(bgThread.looper)
            val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            var virtualDisplay: VirtualDisplay? = null
            var captured = false

            fun cleanupProjection() {
                runCatching { virtualDisplay?.release() }
                runCatching { imageReader.close() }
                runCatching { projection.stop() }
                runCatching { bgThread.quitSafely() }
            }

            imageReader.setOnImageAvailableListener({ reader ->
                if (captured) return@setOnImageAvailableListener
                val image = runCatching { reader.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                captured = true
                var screenBmp: Bitmap? = null
                try {
                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width
                    val paddedWidth = width + rowPadding / pixelStride
                    val tempBmp = Bitmap.createBitmap(paddedWidth, height, Bitmap.Config.ARGB_8888)
                    tempBmp.copyPixelsFromBuffer(buffer)
                    screenBmp = Bitmap.createBitmap(tempBmp, 0, 0, width, height).copy(Bitmap.Config.ARGB_8888, true)
                    if (tempBmp !== screenBmp) tempBmp.recycle()
                } catch (_: Throwable) {
                    screenBmp = null
                } finally {
                    runCatching { image.close() }
                    cleanupProjection()
                }
                mainHandler.post {
                    ensureForegroundNotification(useMediaProjection = false)
                    val baseBmp = screenBmp ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                        eraseColor(if (themeIsDark) 0xFF0F172A.toInt() else Color.WHITE)
                    }
                    val canvas = Canvas(baseBmp)
                    canvasView?.draw(canvas)
                    restoreViewsAfterCapture()
                    saveCapturedBitmapToSlate(baseBmp)
                }
            }, bgHandler)

            virtualDisplay = runCatching {
                projection.createVirtualDisplay(
                    "SlateScreenCapture",
                    width,
                    height,
                    densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    imageReader.surface,
                    null,
                    bgHandler
                )
            }.getOrNull()

            if (virtualDisplay == null) {
                cleanupProjection()
                ensureForegroundNotification(useMediaProjection = false)
                handleScreenCaptureDenied()
                return@postDelayed
            }

            mainHandler.postDelayed({
                if (!captured) {
                    captured = true
                    cleanupProjection()
                    ensureForegroundNotification(useMediaProjection = false)
                    handleScreenCaptureDenied()
                }
            }, 1500L)
        }, 140L)
    }

    private fun saveCapturedBitmapToSlate(bmp: Bitmap) {
        val strings = overlayStrings()
        val app = applicationContext as? NotePdfApp
        if (app == null) {
            bmp.recycle()
            return
        }
        serviceScope.launch {
            val savedDoc = withContext(Dispatchers.IO) {
                try {
                    val id = UUID.randomUUID().toString()
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val name = "Capture_$stamp.pdf"
                    val outFile = File(app.repository.documentsDir, "$id.pdf")
                    if (!PdfDocumentEngine.createPdfFromBitmaps(listOf(bmp), outFile)) {
                        outFile.delete()
                        return@withContext null
                    }
                    val thumbPath = PdfDocumentEngine.generateAnnotatedThumbnail(
                        this@OverlayDrawService,
                        outFile,
                        PdfRenderCache(this@OverlayDrawService),
                        emptyList(),
                        File(app.repository.thumbsDir, "$id.png")
                    )
                    val doc = DocumentEntity(
                        id = id,
                        name = name,
                        folderId = null,
                        filePath = outFile.absolutePath,
                        thumbPath = thumbPath,
                        pageCount = 1,
                        sizeBytes = outFile.length(),
                        originType = DocumentOrigin.WORKSPACE.name,
                        canWriteBack = true,
                        lastSavedAt = System.currentTimeMillis(),
                        lastSavedHash = PdfDocumentEngine.sha256Hex(outFile)
                    )
                    app.repository.insertDocument(doc)
                    doc
                } catch (_: Throwable) {
                    null
                } finally {
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            if (savedDoc != null) {
                Toast.makeText(this@OverlayDrawService, strings.overlayCaptureSavedMsg, Toast.LENGTH_SHORT).show()
                postCaptureSavedNotification(savedDoc, strings)
            }
        }
    }

    private fun postCaptureSavedNotification(doc: DocumentEntity, strings: AppStrings) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val openDocIntent = Intent(this, MainActivity::class.java).apply {
            action = "com.aistudio.notepdf.ACTION_OPEN_DOC"
            putExtra("doc_id", doc.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            doc.id.hashCode(),
            openDocIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(doc.name)
            .setContentText(strings.overlayCaptureSavedMsg)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPi)
            .addAction(0, strings.overlayOpenInSlate, openPi)
            .build()
        runCatching { nm.notify(CAPTURE_NOTIF_ID, notif) }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachOverlayViews() {
        val wm = windowManager ?: return
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val cParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val drawCanvas = OverlayCanvasView(this)
        canvasView = drawCanvas
        canvasParams = cParams
        syncCanvasState()
        val addedCanvas = runCatching { wm.addView(drawCanvas, cParams) }.isSuccess
        if (!addedCanvas) {
            canvasView = null
            stopSelf()
            return
        }

        val dp = resources.displayMetrics.density
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop.toFloat()

        val tParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        fun updateCanvasTouchable() {
            cParams.flags = if (passThroughMode) {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            } else {
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            }
            runCatching { wm.updateViewLayout(drawCanvas, cParams) }
        }

        fun repositionSubMenu() {
            val sm = subMenuView ?: return
            val sp = subMenuParams ?: return
            val host = toolbarHost ?: return
            val boundsNow = usableScreenBounds(wm)
            sm.measure(
                View.MeasureSpec.makeMeasureSpec((256 * dp).toInt(), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(boundsNow.height(), View.MeasureSpec.AT_MOST)
            )
            val subW = sm.measuredWidth.coerceAtLeast((220 * dp).toInt())
            val subH = sm.measuredHeight.coerceAtLeast((110 * dp).toInt())
            val estVertW = (44 * dp).toInt()
            val estVertH = (360 * dp).toInt()
            val barW = host.width.takeIf { it > 0 } ?: if (isHorizontalDock) estVertH else estVertW
            val barH = host.height.takeIf { it > 0 } ?: if (isHorizontalDock) estVertW else estVertH
            val gap = (8 * dp).toInt()
            val margin = (8 * dp).toInt()
            val targetX: Int
            val targetY: Int
            if (isHorizontalDock) {
                val dockCenterY = tParams.y + barH / 2
                targetX = tParams.x + (barW - subW) / 2
                targetY = if (dockCenterY > boundsNow.centerY()) {
                    tParams.y - subH - gap
                } else {
                    tParams.y + barH + gap
                }
            } else {
                val dockCenterX = tParams.x + barW / 2
                targetX = if (dockCenterX > boundsNow.centerX()) {
                    tParams.x - subW - gap
                } else {
                    tParams.x + barW + gap
                }
                targetY = tParams.y + (barH - subH) / 2
            }
            val minX = boundsNow.left + margin
            val maxX = (boundsNow.right - subW - margin).coerceAtLeast(minX)
            val minY = boundsNow.top + margin
            val maxY = (boundsNow.bottom - subH - margin).coerceAtLeast(minY)
            sp.x = targetX.coerceIn(minX, maxX)
            sp.y = targetY.coerceIn(minY, maxY)
            runCatching { wm.updateViewLayout(sm, sp) }
        }

        fun dismissSubMenu() {
            expandedTool = null
            subMenuView?.let { runCatching { wm.removeView(it) } }
            subMenuView = null
            subMenuParams = null
        }

        fun applySnappedDockPosition() {
            val host = toolbarHost ?: return
            val boundsNow = usableScreenBounds(wm)
            val margin = if (isEdgePeeked) 0 else (10 * dp).toInt()
            host.measure(
                View.MeasureSpec.makeMeasureSpec(boundsNow.width(), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(boundsNow.height(), View.MeasureSpec.AT_MOST)
            )
            val minDim = if (isEdgePeeked) (26 * dp).toInt() else (44 * dp).toInt()
            val w = (host.measuredWidth.takeIf { it > 0 } ?: host.width).coerceAtLeast(minDim)
            val h = (host.measuredHeight.takeIf { it > 0 } ?: host.height).coerceAtLeast(minDim)
            val minX = boundsNow.left + margin
            val maxX = (boundsNow.right - w - margin).coerceAtLeast(minX)
            val minY = boundsNow.top + margin
            val maxY = (boundsNow.bottom - h - margin).coerceAtLeast(minY)
            val frac = dockOffsetFrac.coerceIn(0f, 1f)
            tParams.x = when (dockEdge) {
                DockEdge.LEFT -> if (isEdgePeeked) boundsNow.left else minX
                DockEdge.RIGHT -> if (isEdgePeeked) (boundsNow.right - w).coerceAtLeast(boundsNow.left) else maxX
                DockEdge.TOP, DockEdge.BOTTOM -> (minX + ((maxX - minX) * frac).roundToInt()).coerceIn(minX, maxX)
            }
            tParams.y = when (dockEdge) {
                DockEdge.TOP -> if (isEdgePeeked) boundsNow.top else minY
                DockEdge.BOTTOM -> if (isEdgePeeked) (boundsNow.bottom - h).coerceAtLeast(boundsNow.top) else maxY
                DockEdge.LEFT, DockEdge.RIGHT -> (minY + ((maxY - minY) * frac).roundToInt()).coerceIn(minY, maxY)
            }
            runCatching { wm.updateViewLayout(host, tParams) }
            repositionSubMenu()
        }

        applySnappedDockPositionAction = ::applySnappedDockPosition
        updateCanvasTouchableAction = ::updateCanvasTouchable
        dismissSubMenuAction = ::dismissSubMenu

        fun clampDockCenterAfterFlip() {
            val host = toolbarHost ?: return
            val boundsNow = usableScreenBounds(wm)
            val margin = (10 * dp).toInt()
            val prevW = host.width.takeIf { it > 0 } ?: (44 * dp).toInt()
            val prevH = host.height.takeIf { it > 0 } ?: (44 * dp).toInt()
            val cx = tParams.x + prevW * 0.5f
            val cy = tParams.y + prevH * 0.5f
            host.post {
                val bNow = usableScreenBounds(wm)
                val newW = host.width.coerceAtLeast((44 * dp).toInt())
                val newH = host.height.coerceAtLeast((44 * dp).toInt())
                val minX = bNow.left + margin
                val maxX = (bNow.right - newW - margin).coerceAtLeast(minX)
                val minY = bNow.top + margin
                val maxY = (bNow.bottom - newH - margin).coerceAtLeast(minY)
                tParams.x = (cx - newW * 0.5f).roundToInt().coerceIn(minX, maxX)
                tParams.y = (cy - newH * 0.5f).roundToInt().coerceIn(minY, maxY)
                runCatching { wm.updateViewLayout(host, tParams) }
                repositionSubMenu()
            }
        }

        fun ensureSubMenuAttached() {
            val tool = expandedTool
            if (tool == null) {
                dismissSubMenu()
                return
            }
            val existing = subMenuView
            if (existing != null) {
                existing.post { repositionSubMenu() }
                return
            }
            val sParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val subCompose = ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                attachLifecycleOwners(this)
                setContent {
                    val activePopupTool = expandedTool?.toEditorTool() ?: return@setContent
                    val activeColorVal = when (activePopupTool) {
                        EditorTool.HIGHLIGHTER -> hlColor
                        EditorTool.LASER_POINTER -> laserColor
                        else -> penColor
                    }
                    val activeWidthVal = if (activePopupTool == EditorTool.HIGHLIGHTER) hlWidth else penWidth
                    val activeOpacityVal = if (activePopupTool == EditorTool.HIGHLIGHTER) hlOpacity else penOpacity
                    val overlaySlateTheme = overlayResolvedSlateTheme()
                    val overlayDesignSpec = overlayDesignThemeSpec()
                    val overlayCustomSpec = overlayCustomizationSpec()
                    CompositionLocalProvider(
                        LocalAppStrings provides overlayStrings(),
                        LocalSlateTheme provides overlaySlateTheme,
                        LocalDesignTheme provides overlayDesignSpec,
                        LocalThemeCustomization provides overlayCustomSpec,
                        LocalContentColor provides overlaySlateTheme.text
                    ) {
                        MaterialTheme(
                            colorScheme = overlayThemeColorScheme(),
                            typography = overlayTypography()
                        ) {
                            SharedToolOptionsPopup(
                                tool = activePopupTool,
                                activeColor = activeColorVal,
                                strokeWidth = activeWidthVal,
                                opacity = activeOpacityVal,
                                penStyle = penStyle,
                                highlighterMode = hlMode,
                                hlWaveAmplitude = hlWaveAmp,
                                eraserIsPixel = eraserIsArea,
                                eraserSize = eraserSize,
                                laserColorArgb = laserColor,
                                laserWidth = laserWidth,
                                laserFadeSec = laserFadeSec,
                                laserPointOnly = laserPointOnly,
                                laserBlink = laserBlink,
                                canUndo = canUndoState,
                                canRedo = canRedoState,
                                penPaletteColors = penColors,
                                highlighterPaletteColors = hlColors,
                                laserPaletteColors = laserColors,
                                onSelectPenStyle = { st ->
                                    penStyle = st
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onSelectHighlighterMode = { hm ->
                                    val wasWave = hlMode == HighlighterMode.SQUIGGLY || hlMode == HighlighterMode.WAVE_UNDERLINE
                                    val isWave = hm == HighlighterMode.SQUIGGLY || hm == HighlighterMode.WAVE_UNDERLINE
                                    hlMode = hm
                                    persistToolPrefs()
                                    syncCanvasState()
                                    if (wasWave != isWave) {
                                        subMenuView?.post { repositionSubMenu() }
                                    }
                                },
                                onHlWaveAmplitudeChange = { amp ->
                                    hlWaveAmp = amp.coerceIn(0.4f, 2.5f)
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onSelectColor = { col ->
                                    if (activePopupTool == EditorTool.HIGHLIGHTER) {
                                        hlColor = col
                                    } else {
                                        penColor = col
                                    }
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onStrokeWidthChange = { w ->
                                    if (activePopupTool == EditorTool.HIGHLIGHTER) {
                                        hlWidth = w.coerceIn(6f, 48f)
                                    } else {
                                        penWidth = w.coerceIn(0.25f, 28f)
                                    }
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onOpacityChange = { op ->
                                    if (activePopupTool == EditorTool.HIGHLIGHTER) {
                                        hlOpacity = op.coerceIn(0.10f, 0.90f)
                                    } else {
                                        penOpacity = op.coerceIn(0.10f, 1.0f)
                                    }
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onSetEraserPixel = { isPx ->
                                    eraserIsArea = isPx
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onEraserSizeChange = { sz ->
                                    eraserSize = sz.coerceIn(3f, 60f)
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onSelectLaserColor = { col ->
                                    laserColor = col
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onLaserConfigChange = { col, w, fade, ptOnly, blink ->
                                    laserColor = col
                                    laserWidth = w.coerceIn(2f, 20f)
                                    laserFadeSec = fade.coerceIn(0.5f, 4.5f)
                                    laserPointOnly = ptOnly
                                    laserBlink = blink
                                    persistToolPrefs()
                                    syncCanvasState()
                                },
                                onUndo = { canvasView?.undo() },
                                onRedo = { canvasView?.redo() },
                                onClearAll = { canvasView?.clearAllStrokes() },
                                onClosePopup = { dismissSubMenu() }
                            )
                        }
                    }
                }
            }
            subMenuView = subCompose
            subMenuParams = sParams
            runCatching { wm.addView(subCompose, sParams) }
            subCompose.post { repositionSubMenu() }
        }

        drawCanvas.onHistoryChanged = {
            canUndoState = drawCanvas.canUndo()
            canRedoState = drawCanvas.canRedo()
        }
        // Item 14: dismiss open submenu synchronously on ACTION_DOWN of first canvas stroke
        drawCanvas.onTouchDownCanvas = {
            if (expandedTool != null) {
                dismissSubMenu()
            }
        }

        val dragHost = object : FrameLayout(this) {
            private var dragStartX = 0
            private var dragStartY = 0
            private var touchDownRawX = 0f
            private var touchDownRawY = 0f
            private var isDraggingDock = false

            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        dragStartX = tParams.x
                        dragStartY = tParams.y
                        touchDownRawX = ev.rawX
                        touchDownRawY = ev.rawY
                        isDraggingDock = false
                        return false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.rawX - touchDownRawX
                        val dy = ev.rawY - touchDownRawY
                        if (!isDraggingDock && hypot(dx, dy) > touchSlop) {
                            isDraggingDock = true
                            return true
                        }
                        return isDraggingDock
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val wasDragging = isDraggingDock
                        isDraggingDock = false
                        return wasDragging
                    }
                }
                return false
            }

            @SuppressLint("ClickableViewAccessibility")
            override fun onTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        dragStartX = tParams.x
                        dragStartY = tParams.y
                        touchDownRawX = ev.rawX
                        touchDownRawY = ev.rawY
                        isDraggingDock = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.rawX - touchDownRawX
                        val dy = ev.rawY - touchDownRawY
                        if (!isDraggingDock && hypot(dx, dy) > touchSlop) {
                            isDraggingDock = true
                        }
                        if (isDraggingDock) {
                            val boundsNow = usableScreenBounds(wm)
                            val margin = (10 * dp).toInt()
                            val barW = width.coerceAtLeast((44 * dp).toInt())
                            val barH = height.coerceAtLeast((44 * dp).toInt())
                            val minX = boundsNow.left + margin
                            val maxX = (boundsNow.right - barW - margin).coerceAtLeast(minX)
                            val minY = boundsNow.top + margin
                            val maxY = (boundsNow.bottom - barH - margin).coerceAtLeast(minY)
                            tParams.x = (dragStartX + dx.roundToInt()).coerceIn(minX, maxX)
                            tParams.y = (dragStartY + dy.roundToInt()).coerceIn(minY, maxY)
                            runCatching { wm.updateViewLayout(this, tParams) }
                            repositionSubMenu()
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (isDraggingDock) {
                            val boundsNow = usableScreenBounds(wm)
                            val margin = (10 * dp).toInt()
                            val barW = width.coerceAtLeast((44 * dp).toInt())
                            val barH = height.coerceAtLeast((44 * dp).toInt())
                            val cx = tParams.x + barW * 0.5f
                            val cy = tParams.y + barH * 0.5f
                            val dLeft = (cx - (boundsNow.left + margin)).coerceAtLeast(0f)
                            val dRight = ((boundsNow.right - margin) - cx).coerceAtLeast(0f)
                            val dTop = (cy - (boundsNow.top + margin)).coerceAtLeast(0f)
                            val dBottom = ((boundsNow.bottom - margin) - cy).coerceAtLeast(0f)
                            val minEdge = minOf(dTop, dBottom, dLeft, dRight)
                            val newEdge = when (minEdge) {
                                dTop -> DockEdge.TOP
                                dBottom -> DockEdge.BOTTOM
                                dLeft -> DockEdge.LEFT
                                else -> DockEdge.RIGHT
                            }
                            val targetHoriz = (newEdge == DockEdge.TOP || newEdge == DockEdge.BOTTOM)
                            val estW = if (targetHoriz != isHorizontalDock) barH else barW
                            val estH = if (targetHoriz != isHorizontalDock) barW else barH
                            val minX = boundsNow.left + margin
                            val maxX = (boundsNow.right - estW - margin).coerceAtLeast(minX)
                            val minY = boundsNow.top + margin
                            val maxY = (boundsNow.bottom - estH - margin).coerceAtLeast(minY)
                            val newFrac = when (newEdge) {
                                DockEdge.TOP, DockEdge.BOTTOM -> {
                                    val span = (maxX - minX).coerceAtLeast(1)
                                    ((cx - estW * 0.5f - minX) / span.toFloat()).coerceIn(0f, 1f)
                                }
                                DockEdge.LEFT, DockEdge.RIGHT -> {
                                    val span = (maxY - minY).coerceAtLeast(1)
                                    ((cy - estH * 0.5f - minY) / span.toFloat()).coerceIn(0f, 1f)
                                }
                            }
                            dockEdge = newEdge
                            dockOffsetFrac = newFrac
                            isHorizontalDock = targetHoriz
                            SharedDockPrefs.save(this@OverlayDrawService, newEdge, newFrac, targetHoriz)
                            this.post { applySnappedDockPosition() }
                        }
                        isDraggingDock = false
                        return true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        isDraggingDock = false
                        return true
                    }
                }
                return super.onTouchEvent(ev)
            }
        }

        attachLifecycleOwners(dragHost)

        val dockCompose = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            attachLifecycleOwners(this)
            setContent {
                val activeEditorTool = activeTool.toEditorTool()
                val activeColorArgb = when (activeTool) {
                    OverlayTool.HIGHLIGHTER -> hlColor
                    OverlayTool.LASER -> laserColor
                    else -> penColor
                }
                val screenWidthDp = (resources.displayMetrics.widthPixels / dp).toInt()
                val screenHeightDp = (resources.displayMetrics.heightPixels / dp).toInt()
                val buttonSizeDp = if (isHorizontalDock && screenWidthDp < 460) {
                    23.dp
                } else if (!isHorizontalDock && screenHeightDp < 520) {
                    24.dp
                } else {
                    30.dp
                }
                val spacingDp = if (buttonSizeDp < 26.dp) 1.5.dp else 3.dp
                val contentPaddingDp = if (buttonSizeDp < 26.dp) 4.dp else 6.dp

                val overlaySlateTheme = overlayResolvedSlateTheme()
                val overlayDesignSpec = overlayDesignThemeSpec()
                val overlayCustomSpec = overlayCustomizationSpec()
                val strings = overlayStrings()
                CompositionLocalProvider(
                    LocalAppStrings provides strings,
                    LocalSlateTheme provides overlaySlateTheme,
                    LocalDesignTheme provides overlayDesignSpec,
                    LocalThemeCustomization provides overlayCustomSpec,
                    LocalContentColor provides overlaySlateTheme.text
                ) {
                    MaterialTheme(
                        colorScheme = overlayThemeColorScheme(),
                        typography = overlayTypography()
                    ) {
                        if (isEdgePeeked) {
                            val peekShape = when (dockEdge) {
                                DockEdge.LEFT -> RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                                DockEdge.RIGHT -> RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                                DockEdge.TOP -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                                DockEdge.BOTTOM -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                            }
                            val peekArrow = when (dockEdge) {
                                DockEdge.LEFT -> AppIcons.KeyboardArrowRight
                                DockEdge.RIGHT -> AppIcons.KeyboardArrowLeft
                                DockEdge.TOP -> AppIcons.ExpandMore
                                DockEdge.BOTTOM -> AppIcons.ArrowUpward
                            }
                            Surface(
                                onClick = {
                                    isEdgePeeked = false
                                    passThroughMode = false
                                    updateCanvasTouchable()
                                    toolbarHost?.post { applySnappedDockPosition() }
                                },
                                shape = peekShape,
                                color = overlaySlateTheme.solidDockBg.copy(alpha = glassOpacity.coerceAtLeast(0.82f)),
                                contentColor = overlaySlateTheme.text,
                                border = BorderStroke(1.2.dp, overlaySlateTheme.accent),
                                shadowElevation = 8.dp
                            ) {
                                val verticalEdge = dockEdge == DockEdge.LEFT || dockEdge == DockEdge.RIGHT
                                if (verticalEdge) {
                                    androidx.compose.foundation.layout.Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(overlaySlateTheme.accent)
                                        )
                                        Icon(
                                            imageVector = peekArrow,
                                            contentDescription = strings.overlayEdgePeekTapHint,
                                            tint = overlaySlateTheme.text,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(overlaySlateTheme.accent)
                                        )
                                        Icon(
                                            imageVector = peekArrow,
                                            contentDescription = strings.overlayEdgePeekTapHint,
                                            tint = overlaySlateTheme.text,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(overlayDesignSpec.toolbarRadiusDp),
                                color = overlaySlateTheme.solidDockBg.copy(alpha = glassOpacity.coerceIn(0.60f, 1.0f)),
                                contentColor = overlaySlateTheme.text,
                                border = BorderStroke(borderWidthDp.coerceAtLeast(0.8f).dp, overlaySlateTheme.dockBorder),
                                shadowElevation = 10.dp
                            ) {
                                SharedDockBarContent(
                                    isHorizontal = isHorizontalDock,
                                    activeTool = activeEditorTool,
                                    editingEnabled = !passThroughMode,
                                    showPageArrows = false,
                                    activeColor = activeColorArgb,
                                    penColorArgb = penColor,
                                    highlighterColorArgb = hlColor,
                                    penStyle = penStyle,
                                    eraserIsPixel = eraserIsArea,
                                    laserColorArgb = laserColor,
                                    canUndo = canUndoState,
                                    canRedo = canRedoState,
                                    expandedTool = expandedTool?.toEditorTool(),
                                    onToggleOrientation = {
                                        val nextHoriz = !isHorizontalDock
                                        isHorizontalDock = nextHoriz
                                        SharedDockPrefs.save(this@OverlayDrawService, dockEdge, dockOffsetFrac, nextHoriz)
                                        clampDockCenterAfterFlip()
                                    },
                                    onSelectOrToggleTool = { clickedEditorTool ->
                                        val clickedOverlay = clickedEditorTool.toOverlayToolOrNull() ?: return@SharedDockBarContent
                                        val sameActive = !passThroughMode && activeTool == clickedOverlay
                                        passThroughMode = false
                                        isEdgePeeked = false
                                        activeTool = clickedOverlay
                                        updateCanvasTouchable()
                                        syncCanvasState()
                                        if (sameActive && expandedTool == clickedOverlay) {
                                            dismissSubMenu()
                                        } else {
                                            expandedTool = clickedOverlay
                                            ensureSubMenuAttached()
                                        }
                                    },
                                    onUndo = {
                                        canvasView?.undo()
                                    },
                                    onRedo = {
                                        canvasView?.redo()
                                    },
                                    onClear = {
                                        dismissSubMenu()
                                        canvasView?.clearAllStrokes()
                                    },
                                    onCapture = {
                                        launchOneTapScreenCapture()
                                    },
                                    onToggleEditing = {
                                        val enablingPassThrough = !passThroughMode
                                        passThroughMode = enablingPassThrough
                                        isEdgePeeked = enablingPassThrough
                                        if (passThroughMode) dismissSubMenu()
                                        updateCanvasTouchable()
                                        toolbarHost?.post { applySnappedDockPosition() }
                                    },
                                    onClose = {
                                        dismissSubMenu()
                                        val backIntent = Intent(this@OverlayDrawService, MainActivity::class.java).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                        }
                                        runCatching { startActivity(backIntent) }
                                        stopSelf()
                                    },
                                    buttonSizeDp = buttonSizeDp,
                                    spacingDp = spacingDp,
                                    contentPaddingDp = contentPaddingDp
                                )
                            }
                        }
                    }
                }
            }
        }

        dragHost.addView(
            dockCompose,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        toolbarHost = dragHost
        toolbarParams = tParams

        val initialBounds = usableScreenBounds(wm)
        val initialMargin = (10 * dp).toInt()
        val estBarW = if (isHorizontalDock) (340 * dp).toInt() else (44 * dp).toInt()
        val estBarH = if (isHorizontalDock) (44 * dp).toInt() else (340 * dp).toInt()
        val initMinX = initialBounds.left + initialMargin
        val initMaxX = (initialBounds.right - estBarW - initialMargin).coerceAtLeast(initMinX)
        val initMinY = initialBounds.top + initialMargin
        val initMaxY = (initialBounds.bottom - estBarH - initialMargin).coerceAtLeast(initMinY)
        tParams.x = when (dockEdge) {
            DockEdge.LEFT -> initMinX
            DockEdge.RIGHT -> initMaxX
            DockEdge.TOP, DockEdge.BOTTOM -> (initMinX + ((initMaxX - initMinX) * dockOffsetFrac).roundToInt()).coerceIn(initMinX, initMaxX)
        }
        tParams.y = when (dockEdge) {
            DockEdge.TOP -> initMinY
            DockEdge.BOTTOM -> initMaxY
            DockEdge.LEFT, DockEdge.RIGHT -> (initMinY + ((initMaxY - initMinY) * dockOffsetFrac).roundToInt()).coerceIn(initMinY, initMaxY)
        }

        dragHost.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
            if ((r - l) != (or - ol) || (b - t) != (ob - ot)) {
                dragHost.post { applySnappedDockPosition() }
            }
        }
        val addedToolbar = runCatching { wm.addView(dragHost, tParams) }.isSuccess
        if (!addedToolbar) {
            toolbarHost = null
            stopSelf()
            return
        }
        dragHost.post { applySnappedDockPosition() }
    }

    override fun onDestroy() {
        isRunning = false
        serviceScope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        if (prefsRegistered && ::overlayPrefs.isInitialized) {
            runCatching { overlayPrefs.unregisterOnSharedPreferenceChangeListener(prefListener) }
            prefsRegistered = false
        }
        val wm = windowManager
        runCatching { subMenuView?.let { wm?.removeView(it) } }
        runCatching { canvasView?.let { wm?.removeView(it) } }
        runCatching { toolbarHost?.let { wm?.removeView(it) } }
        subMenuView = null
        canvasView = null
        toolbarHost = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        super.onDestroy()
    }

    data class OverlayPolyline(
        val points: MutableList<Pair<Float, Float>>,
        val color: Int,
        val width: Float,
        val alpha: Int = 255,
        val isHighlighter: Boolean = false,
        val penStyle: PenStyle = PenStyle.BALLPOINT,
        val hlMode: HighlighterMode = HighlighterMode.FREEHAND,
        val hlWaveAmp: Float = 1.0f
    )

    private data class LaserTrailPoint(
        val x: Float,
        val y: Float,
        val timestampMs: Long
    )

    private class OverlayCanvasView(context: Context) : View(context) {
        private val strokes = mutableListOf<OverlayPolyline>()
        private val redoStack = mutableListOf<OverlayPolyline>()
        private var currentStroke: OverlayPolyline? = null

        private val laserPoints = mutableListOf<LaserTrailPoint>()
        private var currentLaserTip: Pair<Float, Float>? = null

        var onHistoryChanged: (() -> Unit)? = null
        var onTouchDownCanvas: (() -> Unit)? = null

        var currentTool: OverlayTool = OverlayTool.PEN
        var penStyle: PenStyle = PenStyle.BALLPOINT
        var penColor: Int = 0xFF1D4ED8.toInt()
        var penWidth: Float = 6f
        var penOpacity: Float = 1.0f
        var hlMode: HighlighterMode = HighlighterMode.FREEHAND
        var hlColor: Int = 0xFFFDE047.toInt()
        var hlWidth: Float = 24f
        var hlAlpha: Int = 108
        var hlWaveAmp: Float = 1.0f
        var eraserIsArea: Boolean = false
        var eraserRadiusPx: Float = 28f
        var laserColor: Int = 0xFFEF4444.toInt()
        var laserWidth: Float = 8f
        var laserFadeSec: Float = 1.5f
        var laserPointOnly: Boolean = false
        var laserBlink: Boolean = true

        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val laserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        private val laserDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        fun canUndo(): Boolean = strokes.isNotEmpty()
        fun canRedo(): Boolean = redoStack.isNotEmpty()

        fun undo() {
            if (strokes.isNotEmpty()) {
                redoStack.add(strokes.removeAt(strokes.lastIndex))
                onHistoryChanged?.invoke()
                invalidate()
            }
        }

        fun redo() {
            if (redoStack.isNotEmpty()) {
                strokes.add(redoStack.removeAt(redoStack.lastIndex))
                onHistoryChanged?.invoke()
                invalidate()
            }
        }

        fun clearAllStrokes() {
            strokes.clear()
            redoStack.clear()
            currentStroke = null
            laserPoints.clear()
            currentLaserTip = null
            onHistoryChanged?.invoke()
            invalidate()
        }

        private fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
            val dx = x2 - x1
            val dy = y2 - y1
            val l2 = dx * dx + dy * dy
            if (l2 < 1e-4f) return hypot(px - x1, py - y1)
            val t = (((px - x1) * dx + (py - y1) * dy) / l2).coerceIn(0f, 1f)
            return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                onTouchDownCanvas?.invoke()
            }
            val x = event.x
            val y = event.y
            when (currentTool) {
                OverlayTool.ERASER -> {
                    if (event.actionMasked == MotionEvent.ACTION_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE) {
                        val scale = (width.coerceAtLeast(420) / 420f)
                        val scaledRadius = (eraserRadiusPx * scale).coerceAtLeast(8f)
                        var changed = false
                        val samples = (0 until event.historySize).map { h -> event.getHistoricalX(h) to event.getHistoricalY(h) } + (x to y)
                        for ((sx, sy) in samples) {
                            if (eraserIsArea) {
                                val updated = eraseCircleFromPolylines(strokes, sx, sy, scaledRadius, scale)
                                if (updated !== strokes) {
                                    strokes.clear()
                                    strokes.addAll(updated)
                                    changed = true
                                }
                            } else {
                                val removed = strokes.removeAll { st ->
                                    val hitR = max(14f, scaledRadius) + (st.width * scale) * 0.5f
                                    if (st.points.size <= 1) {
                                        st.points.any { (px, py) -> hypot(px - sx, py - sy) <= hitR }
                                    } else {
                                        (0 until st.points.lastIndex).any { idx ->
                                            val a = st.points[idx]
                                            val b = st.points[idx + 1]
                                            pointToSegmentDist(sx, sy, a.first, a.second, b.first, b.second) <= hitR
                                        }
                                    }
                                }
                                if (removed) changed = true
                            }
                        }
                        if (changed) {
                            onHistoryChanged?.invoke()
                            invalidate()
                        }
                    }
                    return true
                }

                OverlayTool.LASER -> {
                    val now = SystemClock.uptimeMillis()
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            currentLaserTip = x to y
                            if (!laserPointOnly) {
                                val hCount = event.historySize
                                for (h in 0 until hCount) {
                                    val hx = event.getHistoricalX(h)
                                    val hy = event.getHistoricalY(h)
                                    val last = laserPoints.lastOrNull()
                                    if (last == null || hypot(hx - last.x, hy - last.y) >= 3f) {
                                        laserPoints.add(LaserTrailPoint(hx, hy, now))
                                    }
                                }
                                val last = laserPoints.lastOrNull()
                                if (last == null || hypot(x - last.x, y - last.y) >= 2f) {
                                    laserPoints.add(LaserTrailPoint(x, y, now))
                                }
                                while (laserPoints.size > 160) laserPoints.removeAt(0)
                            }
                            postInvalidateOnAnimation()
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            currentLaserTip = null
                            postInvalidateOnAnimation()
                        }
                    }
                    return true
                }

                OverlayTool.PEN, OverlayTool.HIGHLIGHTER -> {
                    val isHl = currentTool == OverlayTool.HIGHLIGHTER
                    val isLinearHl = isHl && (
                        hlMode == HighlighterMode.STRAIGHT ||
                            hlMode == HighlighterMode.UNDERLINE ||
                            hlMode == HighlighterMode.STRIKEOUT ||
                            hlMode == HighlighterMode.SQUIGGLY ||
                            hlMode == HighlighterMode.WAVE_UNDERLINE ||
                            hlMode == HighlighterMode.TEXT_HIGHLIGHT
                        )
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            currentStroke = OverlayPolyline(
                                points = mutableListOf(x to y),
                                color = if (isHl) hlColor else penColor,
                                width = if (isHl) hlWidth else penWidth,
                                alpha = if (isHl) hlAlpha else (penOpacity * 255f).roundToInt().coerceIn(25, 255),
                                isHighlighter = isHl,
                                penStyle = penStyle,
                                hlMode = hlMode,
                                hlWaveAmp = hlWaveAmp
                            )
                            invalidate()
                        }
                        MotionEvent.ACTION_MOVE -> {
                            currentStroke?.let { st ->
                                if (isLinearHl && st.points.isNotEmpty()) {
                                    val firstY = st.points.first().second
                                    if (st.points.size == 1) st.points.add(x to firstY)
                                    else st.points[st.points.lastIndex] = x to firstY
                                } else {
                                    for (h in 0 until event.historySize) {
                                        st.points.add(event.getHistoricalX(h) to event.getHistoricalY(h))
                                    }
                                    st.points.add(x to y)
                                }
                            }
                            invalidate()
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            currentStroke?.let {
                                if (it.points.isNotEmpty()) {
                                    strokes.add(it)
                                    redoStack.clear()
                                    onHistoryChanged?.invoke()
                                }
                            }
                            currentStroke = null
                            invalidate()
                        }
                    }
                    return true
                }
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val scale = (width.coerceAtLeast(420) / 420f)
            val all = if (currentStroke != null) strokes + currentStroke!! else strokes
            strokePaint.strokeJoin = Paint.Join.ROUND
            for (st in all) {
                if (st.points.isEmpty()) continue
                val pxW = (st.width * scale).coerceAtLeast(0.25f)
                if (st.isHighlighter) {
                    val waveStrokeW = (pxW * 0.28f).coerceIn(2f, 20f)
                    strokePaint.pathEffect = null
                    strokePaint.strokeCap = Paint.Cap.ROUND
                    strokePaint.strokeJoin = Paint.Join.ROUND
                    strokePaint.color = st.color
                    strokePaint.alpha = st.alpha
                    when (st.hlMode) {
                        HighlighterMode.UNDERLINE, HighlighterMode.STRIKEOUT -> {
                            if (st.points.size >= 2) {
                                strokePaint.strokeWidth = waveStrokeW
                                val y = st.points.first().second
                                canvas.drawLine(st.points.first().first, y, st.points.last().first, y, strokePaint)
                            }
                        }
                        HighlighterMode.SQUIGGLY -> {
                            if (st.points.size >= 2) {
                                val minX = min(st.points.first().first, st.points.last().first)
                                val maxX = max(st.points.first().first, st.points.last().first)
                                val y = st.points.first().second
                                val zigStep = (waveStrokeW * 2.2f).coerceIn(5f, 22f)
                                val zigAmp = (waveStrokeW * 0.42f * st.hlWaveAmp.coerceIn(0.4f, 2.5f)).coerceIn(1.5f, 10.0f)
                                val wp = Path().apply {
                                    moveTo(minX, y)
                                    var cx = minX
                                    var up = true
                                    while (cx < maxX) {
                                        cx += zigStep
                                        lineTo(cx.coerceAtMost(maxX), y + if (up) -zigAmp else zigAmp)
                                        up = !up
                                    }
                                }
                                strokePaint.strokeWidth = waveStrokeW
                                canvas.drawPath(wp, strokePaint)
                            }
                        }
                        HighlighterMode.WAVE_UNDERLINE -> {
                            if (st.points.size >= 2) {
                                val minX = min(st.points.first().first, st.points.last().first)
                                val maxX = max(st.points.first().first, st.points.last().first)
                                val y = st.points.first().second
                                val span = (maxX - minX).coerceAtLeast(1f)
                                val amp = (waveStrokeW * 0.42f * st.hlWaveAmp.coerceIn(0.4f, 2.5f)).coerceIn(1.5f, 10.0f)
                                val wavelength = (waveStrokeW * 4.5f).coerceIn(12f, 48f)
                                val stepCount = (span / 3f).roundToInt().coerceIn(8, 300)
                                val wp = Path().apply {
                                    moveTo(minX, y)
                                    for (i in 1..stepCount) {
                                        val px = minX + span * (i / stepCount.toFloat())
                                        val py = y + sin(((px - minX) / wavelength) * 2.0 * PI).toFloat() * amp
                                        lineTo(px, py)
                                    }
                                }
                                strokePaint.strokeWidth = waveStrokeW
                                canvas.drawPath(wp, strokePaint)
                            }
                        }
                        else -> {
                            val drawW = pxW.coerceAtLeast(10f)
                            if (st.points.size == 1) {
                                dotPaint.color = st.color
                                dotPaint.alpha = st.alpha
                                canvas.drawCircle(st.points[0].first, st.points[0].second, drawW * 0.5f, dotPaint)
                            } else {
                                strokePaint.strokeWidth = drawW
                                val path = buildSmoothAndroidPath(st.points)
                                canvas.drawPath(path, strokePaint)
                            }
                        }
                    }
                } else {
                    strokePaint.pathEffect = null
                    strokePaint.shader = null
                    strokePaint.colorFilter = null
                    strokePaint.color = st.color
                    strokePaint.strokeJoin = Paint.Join.ROUND
                    if (st.points.size == 1) {
                        val pt = st.points[0]
                        dotPaint.color = st.color
                        dotPaint.shader = null
                        dotPaint.colorFilter = null
                        when (st.penStyle) {
                            PenStyle.PENCIL -> {
                                dotPaint.alpha = (st.alpha * 0.70f).roundToInt().coerceIn(25, 225)
                                canvas.drawCircle(pt.first, pt.second, (pxW * 0.92f).coerceAtLeast(0.5f) * 0.5f, dotPaint)
                            }
                            PenStyle.MARKER -> {
                                dotPaint.alpha = (st.alpha * 0.62f).roundToInt().coerceIn(25, 220)
                                val half = (pxW * 2.12f).coerceAtLeast(0.5f) * 0.5f
                                canvas.drawRoundRect(
                                    pt.first - half,
                                    pt.second - half,
                                    pt.first + half,
                                    pt.second + half,
                                    half * 0.24f,
                                    half * 0.24f,
                                    dotPaint
                                )
                            }
                            PenStyle.HARD_TIPPED -> {
                                dotPaint.alpha = st.alpha
                                canvas.drawCircle(pt.first, pt.second, (pxW * 1.24f).coerceAtLeast(0.5f) * 0.5f, dotPaint)
                            }
                            PenStyle.FOUNTAIN, PenStyle.BRUSH, PenStyle.CALLIGRAPHY -> {
                                dotPaint.alpha = st.alpha
                                canvas.drawCircle(pt.first, pt.second, (pxW * 1.0f).coerceAtLeast(0.5f) * 0.5f, dotPaint)
                            }
                            PenStyle.BALLPOINT -> {
                                dotPaint.alpha = (st.alpha * 0.93f).roundToInt().coerceIn(0, 255)
                                canvas.drawCircle(pt.first, pt.second, (pxW * 0.78f).coerceAtLeast(0.5f) * 0.5f, dotPaint)
                            }
                        }
                    } else {
                        val smoothPts = subdivideOverlayPoints(st.points)
                        when (st.penStyle) {
                            PenStyle.PENCIL -> {
                                val path = buildSmoothAndroidPath(st.points)
                                if (pxW < 1.6f) {
                                    strokePaint.shader = null
                                    strokePaint.colorFilter = null
                                    strokePaint.color = st.color
                                    strokePaint.alpha = (st.alpha * 0.22f).roundToInt().coerceIn(10, 120)
                                    strokePaint.strokeWidth = (pxW * 0.62f).coerceAtLeast(0.25f)
                                    strokePaint.strokeCap = Paint.Cap.ROUND
                                    canvas.drawPath(path, strokePaint)
                                }

                                val toothShader = overlayPencilGrainShader()
                                val m = android.graphics.Matrix().apply {
                                    val sc = scale.coerceIn(0.6f, 2.5f)
                                    setScale(sc, sc)
                                }
                                toothShader.setLocalMatrix(m)
                                strokePaint.shader = toothShader
                                strokePaint.colorFilter = PorterDuffColorFilter(st.color or (0xFF shl 24), PorterDuff.Mode.SRC_IN)
                                strokePaint.alpha = (st.alpha * 0.90f).roundToInt().coerceIn(24, 245)
                                strokePaint.strokeWidth = (pxW * 1.14f).coerceAtLeast(0.35f)
                                strokePaint.strokeCap = Paint.Cap.ROUND
                                canvas.drawPath(path, strokePaint)
                            }
                            PenStyle.MARKER -> {
                                val path = buildSmoothAndroidPath(st.points)
                                strokePaint.alpha = (st.alpha * 0.62f).roundToInt().coerceIn(25, 220)
                                strokePaint.strokeWidth = (pxW * 2.12f).coerceAtLeast(0.45f)
                                strokePaint.strokeCap = Paint.Cap.SQUARE
                                strokePaint.strokeJoin = Paint.Join.BEVEL
                                canvas.drawPath(path, strokePaint)
                            }
                            PenStyle.HARD_TIPPED -> {
                                val path = buildSmoothAndroidPath(st.points)
                                strokePaint.alpha = st.alpha
                                strokePaint.strokeWidth = (pxW * 1.24f).coerceAtLeast(0.35f)
                                strokePaint.strokeCap = Paint.Cap.ROUND
                                canvas.drawPath(path, strokePaint)
                            }
                            PenStyle.CALLIGRAPHY -> {
                                dotPaint.color = st.color
                                dotPaint.alpha = st.alpha
                                val angleRad = Math.toRadians(-42.0).toFloat()
                                val majorR = (pxW * 0.88f).coerceAtLeast(0.50f)
                                val minorR = (pxW * 0.14f).coerceAtLeast(0.14f)
                                drawSweptOverlayEllipses(canvas, smoothPts, majorR, minorR, angleRad, dotPaint)
                            }
                            PenStyle.FOUNTAIN, PenStyle.BRUSH -> {
                                dotPaint.color = st.color
                                dotPaint.alpha = if (st.penStyle == PenStyle.BRUSH) {
                                    (st.alpha * 0.92f).roundToInt().coerceIn(20, 255)
                                } else st.alpha
                                val isBrush = st.penStyle == PenStyle.BRUSH
                                val radii = computeOverlayVariableRadii(smoothPts, pxW, isBrush)
                                drawSweptOverlayCapsules(canvas, smoothPts, radii, dotPaint)
                            }
                            PenStyle.BALLPOINT -> {
                                val path = buildSmoothAndroidPath(st.points)
                                strokePaint.alpha = (st.alpha * 0.93f).roundToInt().coerceIn(0, 255)
                                strokePaint.strokeWidth = (pxW * 0.78f).coerceAtLeast(0.25f)
                                strokePaint.strokeCap = Paint.Cap.ROUND
                                canvas.drawPath(path, strokePaint)
                            }
                        }
                    }
                }
            }

            // Smooth Catmull-Rom Bezier Laser Trail & 60fps Sine-Wave Blinking Tip (#13)
            val scaledLaserW = (laserWidth * scale).coerceAtLeast(3f)
            val now = SystemClock.uptimeMillis()
            val fadeMs = (laserFadeSec * 1000f).coerceIn(500f, 4500f)
            laserPoints.removeAll { (now - it.timestampMs) > fadeMs }
            val sineWave = 0.5f + 0.5f * sin(((now % 900L) / 900.0) * 2.0 * PI).toFloat()
            val blinkPulse = if (laserBlink) (0.35f + 0.65f * sineWave) else 1f

            if (!laserPointOnly && laserPoints.size >= 2) {
                val newestAge = (now - laserPoints.last().timestampMs).coerceAtLeast(0L).toFloat()
                val life = (1f - newestAge / fadeMs).coerceIn(0f, 1f)
                val alphaFactor = (life * if (laserBlink) blinkPulse else 1f).coerceIn(0f, 1f)
                if (alphaFactor > 0.02f) {
                    val smoothTrail = Path().apply {
                        moveTo(laserPoints[0].x, laserPoints[0].y)
                        var i = 1
                        while (i < laserPoints.size) {
                            val p0 = laserPoints[(i - 2).coerceAtLeast(0)]
                            val p1 = laserPoints[i - 1]
                            val p2 = laserPoints[i]
                            val p3 = laserPoints[(i + 1).coerceAtMost(laserPoints.lastIndex)]
                            if (hypot(p2.x - p1.x, p2.y - p1.y) > 220f) {
                                moveTo(p2.x, p2.y)
                            } else {
                                val c1x = p1.x + (p2.x - p0.x) / 6f
                                val c1y = p1.y + (p2.y - p0.y) / 6f
                                val c2x = p2.x - (p3.x - p1.x) / 6f
                                val c2y = p2.y - (p3.y - p1.y) / 6f
                                cubicTo(c1x, c1y, c2x, c2y, p2.x, p2.y)
                            }
                            i++
                        }
                    }
                    laserPaint.color = laserColor
                    laserPaint.alpha = (alphaFactor * 125f).roundToInt().coerceIn(0, 255)
                    laserPaint.strokeWidth = scaledLaserW * 2.15f
                    canvas.drawPath(smoothTrail, laserPaint)

                    laserPaint.color = Color.WHITE
                    laserPaint.alpha = (alphaFactor * 240f).roundToInt().coerceIn(0, 255)
                    laserPaint.strokeWidth = (scaledLaserW * 0.72f).coerceAtLeast(2f)
                    canvas.drawPath(smoothTrail, laserPaint)
                }
            }

            currentLaserTip?.let { (tx, ty) ->
                laserDotPaint.color = laserColor
                laserDotPaint.alpha = (115f * blinkPulse).roundToInt().coerceIn(20, 255)
                canvas.drawCircle(tx, ty, scaledLaserW * 1.95f, laserDotPaint)

                laserDotPaint.color = laserColor
                laserDotPaint.alpha = (235f * blinkPulse).roundToInt().coerceIn(40, 255)
                canvas.drawCircle(tx, ty, scaledLaserW * 1.05f, laserDotPaint)

                laserDotPaint.color = Color.WHITE
                laserDotPaint.alpha = 255
                canvas.drawCircle(tx, ty, (scaledLaserW * 0.48f).coerceAtLeast(2.5f), laserDotPaint)
            }

            if (laserPoints.isNotEmpty() || currentLaserTip != null) {
                postInvalidateOnAnimation()
            }
        }

        private var cachedGrainShader: BitmapShader? = null

        private fun hash2dGrain(x: Int, y: Int, salt: Int): Float {
            var h = (x * 374761393) xor (y * 668265263) xor salt
            h = (h xor (h ushr 13)) * 1274126177
            h = h xor (h ushr 16)
            return (h and 0xFF) / 255f
        }

        private fun periodicGrainNoise(x: Int, y: Int, tileSize: Int, periodCells: Int, salt: Int): Float {
            val fx = (x.toFloat() / tileSize) * periodCells
            val fy = (y.toFloat() / tileSize) * periodCells
            val x0 = kotlin.math.floor(fx).toInt()
            val y0 = kotlin.math.floor(fy).toInt()
            val tx = fx - x0
            val ty = fy - y0
            val ux = tx * tx * (3f - 2f * tx)
            val uy = ty * ty * (3f - 2f * ty)
            val gx0 = ((x0 % periodCells) + periodCells) % periodCells
            val gy0 = ((y0 % periodCells) + periodCells) % periodCells
            val gx1 = (gx0 + 1) % periodCells
            val gy1 = (gy0 + 1) % periodCells
            val v00 = hash2dGrain(gx0, gy0, salt)
            val v10 = hash2dGrain(gx1, gy0, salt)
            val v01 = hash2dGrain(gx0, gy1, salt)
            val v11 = hash2dGrain(gx1, gy1, salt)
            val a = v00 + (v10 - v00) * ux
            val b = v01 + (v11 - v01) * ux
            return a + (b - a) * uy
        }

        private fun overlayPencilGrainShader(): BitmapShader {
            cachedGrainShader?.let { return it }
            val sz = 128
            val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(sz * sz)
            val salt = 0x51A7E1
            for (y in 0 until sz) {
                for (x in 0 until sz) {
                    val hill = periodicGrainNoise(x, y, sz, 24, salt)
                    val fiber = periodicGrainNoise(x, y, sz, 56, salt xor 0x9E3779B)
                    val grain = hash2dGrain(x, y, salt xor 0x7F4A7C1)
                    val tooth = hill * 0.46f + fiber * 0.34f + grain * 0.20f
                    val norm = ((tooth - 0.30f) / 0.43f).coerceIn(0f, 1f)
                    val curved = norm * norm * (3f - 2f * norm)
                    val a = (curved * 252f).roundToInt().coerceIn(0, 255)
                    pixels[y * sz + x] = (a shl 24) or 0x00FFFFFF
                }
            }
            bmp.setPixels(pixels, 0, sz, 0, 0, sz, sz)
            return BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).also { cachedGrainShader = it }
        }

        private fun subdivideOverlayPoints(pts: List<Pair<Float, Float>>, stepsPerSeg: Int = 5): List<Pair<Float, Float>> {
            if (pts.size < 3 || stepsPerSeg <= 1) return pts
            val out = ArrayList<Pair<Float, Float>>(pts.size * stepsPerSeg + 4)
            var prevMid = pts[0]
            out.add(prevMid)
            for (i in 1 until pts.size - 1) {
                val ctrl = pts[i]
                val next = pts[i + 1]
                val endMid = ((ctrl.first + next.first) * 0.5f) to ((ctrl.second + next.second) * 0.5f)
                for (s in 1..stepsPerSeg) {
                    val t = s.toFloat() / stepsPerSeg.toFloat()
                    val u = 1f - t
                    out.add(
                        (u * u * prevMid.first + 2f * u * t * ctrl.first + t * t * endMid.first) to
                            (u * u * prevMid.second + 2f * u * t * ctrl.second + t * t * endMid.second)
                    )
                }
                prevMid = endMid
            }
            val endPt = pts.last()
            val tailSteps = (stepsPerSeg / 2).coerceAtLeast(2)
            for (s in 1..tailSteps) {
                val t = s.toFloat() / tailSteps.toFloat()
                out.add(
                    (prevMid.first + (endPt.first - prevMid.first) * t) to
                        (prevMid.second + (endPt.second - prevMid.second) * t)
                )
            }
            return out
        }

        private fun computeOverlayVariableRadii(pts: List<Pair<Float, Float>>, pxW: Float, isBrush: Boolean): FloatArray {
            val n = pts.size
            val raw = FloatArray(n)
            val arc = FloatArray(n)
            var totalLen = 0f
            for (i in 1 until n) {
                totalLen += hypot(pts[i].first - pts[i - 1].first, pts[i].second - pts[i - 1].second)
                arc[i] = totalLen
            }
            val safeLen = totalLen.coerceAtLeast(1f)
            val taperDist = min(safeLen * 0.22f, pxW * (if (isBrush) 3.2f else 2.2f)).coerceAtLeast(1f)
            for (i in 0 until n) {
                val pPrev = pts[(i - 2).coerceAtLeast(0)]
                val pNext = pts[(i + 2).coerceAtMost(n - 1)]
                val span = ((i + 2).coerceAtMost(n - 1) - (i - 2).coerceAtLeast(0)).coerceAtLeast(1)
                val stepPx = hypot(pNext.first - pPrev.first, pNext.second - pPrev.second) / span.toFloat()
                val speedNorm = (stepPx / (pxW.coerceAtLeast(2f) * 1.4f)).coerceIn(0f, 1f)
                val edgeDist = min(arc[i], totalLen - arc[i])
                val factor = if (isBrush) {
                    val endTaper = (0.18f + 0.82f * sin((edgeDist / taperDist).coerceIn(0f, 1f) * PI * 0.5).toFloat())
                    ((1.48f - 0.58f * speedNorm) * endTaper).coerceIn(0.18f, 1.68f)
                } else {
                    val dySign = 0.94f + ((pNext.second - pPrev.second) / hypot(pNext.first - pPrev.first, pNext.second - pPrev.second).coerceAtLeast(1e-3f)) * 0.36f
                    val endTaper = (0.52f + 0.48f * (edgeDist / taperDist).coerceIn(0f, 1f))
                    ((1.08f - 0.34f * speedNorm) * dySign * endTaper).coerceIn(0.45f, 1.42f)
                }
                raw[i] = (pxW * factor * 0.5f).coerceAtLeast(0.25f)
            }
            if (n >= 3) {
                val buf = raw.copyOf()
                repeat(4) {
                    for (i in 1 until n - 1) {
                        buf[i] = 0.25f * raw[i - 1] + 0.50f * raw[i] + 0.25f * raw[i + 1]
                    }
                    System.arraycopy(buf, 0, raw, 0, n)
                }
            }
            return raw
        }

        private fun drawSweptOverlayCapsules(canvas: Canvas, pts: List<Pair<Float, Float>>, radii: FloatArray, paint: Paint) {
            val n = pts.size
            if (n == 0) return
            if (n == 1) {
                canvas.drawCircle(pts[0].first, pts[0].second, radii[0].coerceAtLeast(0.22f), paint)
                return
            }
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            val envelope = Path().apply { fillType = Path.FillType.WINDING }
            val r0 = radii[0].coerceAtLeast(0.20f)
            envelope.addCircle(pts[0].first, pts[0].second, r0, Path.Direction.CW)
            minX = min(minX, pts[0].first - r0)
            minY = min(minY, pts[0].second - r0)
            maxX = max(maxX, pts[0].first + r0)
            maxY = max(maxY, pts[0].second + r0)

            for (i in 0 until n - 1) {
                val x1 = pts[i].first; val y1 = pts[i].second
                val r1 = radii[i].coerceAtLeast(0.20f)
                val x2 = pts[i + 1].first; val y2 = pts[i + 1].second
                val r2 = radii[i + 1].coerceAtLeast(0.20f)
                val dx = x2 - x1
                val dy = y2 - y1
                val d = hypot(dx, dy)
                if (d > abs(r1 - r2) + 0.02f) {
                    val baseAngle = atan2(dy.toDouble(), dx.toDouble())
                    val alpha = acos(((r1 - r2) / d).coerceIn(-0.999f, 0.999f).toDouble())
                    val aMinus = baseAngle - alpha
                    val aPlus = baseAngle + alpha
                    envelope.moveTo((x1 + r1 * cos(aMinus)).toFloat(), (y1 + r1 * sin(aMinus)).toFloat())
                    envelope.lineTo((x2 + r2 * cos(aMinus)).toFloat(), (y2 + r2 * sin(aMinus)).toFloat())
                    envelope.lineTo((x2 + r2 * cos(aPlus)).toFloat(), (y2 + r2 * sin(aPlus)).toFloat())
                    envelope.lineTo((x1 + r1 * cos(aPlus)).toFloat(), (y1 + r1 * sin(aPlus)).toFloat())
                    envelope.close()
                }
                envelope.addCircle(x2, y2, r2, Path.Direction.CW)
                minX = min(minX, x2 - r2)
                minY = min(minY, y2 - r2)
                maxX = max(maxX, x2 + r2)
                maxY = max(maxY, y2 + r2)
            }
            val origAlpha = paint.alpha
            val useLayer = origAlpha < 252
            if (useLayer) {
                canvas.saveLayerAlpha(minX - 4f, minY - 4f, maxX + 4f, maxY + 4f, origAlpha)
                paint.alpha = 255
            }
            paint.style = Paint.Style.FILL
            canvas.drawPath(envelope, paint)
            if (useLayer) {
                canvas.restore()
                paint.alpha = origAlpha
            }
        }

        private fun drawSweptOverlayEllipses(
            canvas: Canvas,
            pts: List<Pair<Float, Float>>,
            majorR: Float,
            minorR: Float,
            angleRad: Float,
            paint: Paint
        ) {
            val n = pts.size
            if (n == 0) return
            val cosA = cos(angleRad)
            val sinA = sin(angleRad)
            val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
            if (n == 1) {
                canvas.save()
                canvas.translate(pts[0].first, pts[0].second)
                canvas.rotate(angleDeg)
                canvas.drawOval(-majorR, -minorR, majorR, minorR, paint)
                canvas.restore()
                return
            }
            fun support(nx: Float, ny: Float): Pair<Float, Float> {
                val kx = majorR * (nx * cosA + ny * sinA)
                val ky = minorR * (-nx * sinA + ny * cosA)
                val len = hypot(kx, ky).coerceAtLeast(1e-5f)
                val lx = majorR * (kx / len)
                val ly = minorR * (ky / len)
                return (lx * cosA - ly * sinA) to (lx * sinA + ly * cosA)
            }
            val ovalTemplate = Path().apply {
                addOval(-majorR, -minorR, majorR, minorR, Path.Direction.CW)
                transform(android.graphics.Matrix().apply { setRotate(angleDeg) })
            }
            val hull = Path().apply { fillType = Path.FillType.WINDING }
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            hull.addPath(ovalTemplate, pts[0].first, pts[0].second)
            minX = min(minX, pts[0].first - majorR)
            minY = min(minY, pts[0].second - majorR)
            maxX = max(maxX, pts[0].first + majorR)
            maxY = max(maxY, pts[0].second + majorR)
            for (i in 0 until n - 1) {
                val x0 = pts[i].first; val y0 = pts[i].second
                val x1 = pts[i + 1].first; val y1 = pts[i + 1].second
                val dx = x1 - x0; val dy = y1 - y0
                val len = hypot(dx, dy)
                if (len > 1e-4f) {
                    val (px, py) = support(-dy / len, dx / len)
                    hull.moveTo(x0 - px, y0 - py)
                    hull.lineTo(x1 - px, y1 - py)
                    hull.lineTo(x1 + px, y1 + py)
                    hull.lineTo(x0 + px, y0 + py)
                    hull.close()
                }
                hull.addPath(ovalTemplate, x1, y1)
                minX = min(minX, x1 - majorR)
                minY = min(minY, y1 - majorR)
                maxX = max(maxX, x1 + majorR)
                maxY = max(maxY, y1 + majorR)
            }
            val origAlpha = paint.alpha
            val useLayer = origAlpha < 252
            if (useLayer) {
                canvas.saveLayerAlpha(minX - 4f, minY - 4f, maxX + 4f, maxY + 4f, origAlpha)
                paint.alpha = 255
            }
            paint.style = Paint.Style.FILL
            canvas.drawPath(hull, paint)
            if (useLayer) {
                canvas.restore()
                paint.alpha = origAlpha
            }
        }

        private fun buildSmoothAndroidPath(pts: List<Pair<Float, Float>>): Path {
            return Path().apply {
                moveTo(pts[0].first, pts[0].second)
                if (pts.size == 1) {
                    lineTo(pts[0].first + 0.1f, pts[0].second + 0.1f)
                } else {
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val cur = pts[i]
                        quadTo(
                            prev.first,
                            prev.second,
                            (prev.first + cur.first) / 2f,
                            (prev.second + cur.second) / 2f
                        )
                    }
                    lineTo(pts.last().first, pts.last().second)
                }
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "notepdf_overlay_channel"
        private const val NOTIF_ID = 4109
        private const val CAPTURE_NOTIF_ID = 4110
        private const val ACTION_STOP_OVERLAY = "com.example.overlay.STOP_OVERLAY"
        const val ACTION_SCREEN_CAPTURE_RESULT = "com.example.overlay.SCREEN_CAPTURE_RESULT"
        const val ACTION_SCREEN_CAPTURE_DENIED = "com.example.overlay.SCREEN_CAPTURE_DENIED"
        const val EXTRA_CAPTURE_RESULT_CODE = "extra_capture_result_code"
        const val EXTRA_CAPTURE_DATA = "extra_capture_data"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun startOverlay(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, OverlayDrawService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopOverlay(context: Context) {
            context.stopService(Intent(context, OverlayDrawService::class.java))
        }

        /**
         * Pure-Kotlin geometric area eraser for overlay polylines: splits strokes cleanly
         * at circle entry/exit points and drops tiny sub-fragments (< 6px) so zero dot specks remain.
         */
        fun eraseCircleFromPolylines(
            strokes: List<OverlayPolyline>,
            cx: Float,
            cy: Float,
            radiusPx: Float,
            strokeScale: Float = 1f
        ): List<OverlayPolyline> {
            var anyChanged = false
            val out = mutableListOf<OverlayPolyline>()

            fun lerpPt(a: Pair<Float, Float>, b: Pair<Float, Float>, t: Float): Pair<Float, Float> =
                (a.first + (b.first - a.first) * t) to (a.second + (b.second - a.second) * t)

            fun polylineLength(pts: List<Pair<Float, Float>>): Float {
                var sum = 0f
                for (i in 0 until pts.size - 1) {
                    sum += hypot(pts[i + 1].first - pts[i].first, pts[i + 1].second - pts[i].second)
                }
                return sum
            }

            for (st in strokes) {
                val pts = st.points
                if (pts.size < 2) {
                    val insideSingle = pts.firstOrNull()?.let { hypot(it.first - cx, it.second - cy) <= radiusPx } ?: false
                    if (insideSingle) anyChanged = true else out.add(st)
                    continue
                }

                val effR = radiusPx + (st.width * strokeScale) * 0.35f
                val r2 = effR * effR
                fun inside(x: Float, y: Float): Boolean {
                    val dx = x - cx
                    val dy = y - cy
                    return dx * dx + dy * dy <= r2
                }

                var strokeChanged = false
                val segments = mutableListOf<MutableList<Pair<Float, Float>>>()
                var curSeg = mutableListOf<Pair<Float, Float>>()

                if (!inside(pts[0].first, pts[0].second)) {
                    curSeg.add(pts[0])
                } else {
                    strokeChanged = true
                }

                for (i in 0 until pts.size - 1) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val dx = p1.first - p0.first
                    val dy = p1.second - p0.second
                    val fx = p0.first - cx
                    val fy = p0.second - cy
                    val a = dx * dx + dy * dy
                    val b = 2f * (fx * dx + fy * dy)
                    val c = fx * fx + fy * fy - r2

                    if (a < 1e-4f) {
                        if (inside(p1.first, p1.second)) {
                            strokeChanged = true
                            if (curSeg.size >= 2) segments.add(curSeg)
                            curSeg = mutableListOf()
                        } else if (curSeg.isEmpty() || abs(curSeg.last().first - p1.first) > 0.01f || abs(curSeg.last().second - p1.second) > 0.01f) {
                            curSeg.add(p1)
                        }
                        continue
                    }

                    val disc = b * b - 4f * a * c
                    if (disc <= 0f) {
                        if (inside(p0.first, p0.second) && inside(p1.first, p1.second)) {
                            strokeChanged = true
                            if (curSeg.size >= 2) segments.add(curSeg)
                            curSeg = mutableListOf()
                        } else {
                            if (curSeg.isEmpty()) curSeg.add(p0)
                            curSeg.add(p1)
                        }
                    } else {
                        val sq = sqrt(disc)
                        val tEnter = ((-b - sq) / (2f * a)).coerceIn(0f, 1f)
                        val tExit = ((-b + sq) / (2f * a)).coerceIn(0f, 1f)
                        val p0In = inside(p0.first, p0.second)
                        val p1In = inside(p1.first, p1.second)
                        if (tExit <= 0f || tEnter >= 1f) {
                            if (curSeg.isEmpty()) curSeg.add(p0)
                            curSeg.add(p1)
                        } else if (p0In && p1In) {
                            strokeChanged = true
                            if (curSeg.size >= 2) segments.add(curSeg)
                            curSeg = mutableListOf()
                        } else if (!p0In && p1In) {
                            strokeChanged = true
                            curSeg.add(lerpPt(p0, p1, tEnter))
                            if (curSeg.size >= 2) segments.add(curSeg)
                            curSeg = mutableListOf()
                        } else if (p0In && !p1In) {
                            strokeChanged = true
                            if (curSeg.size >= 2) segments.add(curSeg)
                            curSeg = mutableListOf(lerpPt(p0, p1, tExit), p1)
                        } else {
                            strokeChanged = true
                            val entryPt = lerpPt(p0, p1, tEnter)
                            val exitPt = lerpPt(p0, p1, tExit)
                            curSeg.add(entryPt)
                            if (curSeg.size >= 2) segments.add(curSeg)
                            curSeg = mutableListOf(exitPt, p1)
                        }
                    }
                }

                if (curSeg.size >= 2) segments.add(curSeg)
                val cleanSegments = segments.filter { seg -> seg.size >= 2 && polylineLength(seg) >= 6f }
                if (!strokeChanged) {
                    out.add(st)
                } else {
                    anyChanged = true
                    cleanSegments.forEach { seg ->
                        out.add(st.copy(points = seg))
                    }
                }
            }

            return if (anyChanged) out else strokes
        }
    }
}
