package com.HyperX.MI.Na

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.HorizontalScrollView
import android.widget.ScrollView
import android.widget.TextView
import org.lsposed.hiddenapibypass.HiddenApiBypass
import androidx.core.app.NotificationCompat
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// 悬浮窗设置页（FloatingPlayerSettingsSheet，Compose ModalBottomSheet）所需
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.delay

/* ═══════════════════════════════════════════════════════════════════════
 * 对外契约（MainActivity 直接引用，签名保持不变）
 * ═══════════════════════════════════════════════════════════════════════ */

object FloatingPlayerPrefs {
    private const val PREF = "floating_player"

    /** 服务注册实时监听用（与各 setter 同一 prefs 文件实例）。 */
    fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getBoolean("enabled", false)
    fun setEnabled(ctx: Context, v: Boolean) =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("enabled", v).apply()

    // ── 悬浮窗设置页（FloatingPlayerSettingsSheet）持久化 ──
    // 球/面板透明度：百分比 0-100（球默认 80 = 0.8×255=204 防烧屏；面板默认 90 = 原 0xE6 底色）
    fun getBallAlpha(ctx: Context): Int = ctx.getSharedPreferences(PREF, 0).getInt("ball_alpha", 80)
    fun setBallAlpha(ctx: Context, v: Int) = ctx.getSharedPreferences(PREF, 0).edit().putInt("ball_alpha", v).apply()
    fun getPanelAlpha(ctx: Context): Int = ctx.getSharedPreferences(PREF, 0).getInt("panel_alpha", 90)
    fun setPanelAlpha(ctx: Context, v: Int) = ctx.getSharedPreferences(PREF, 0).edit().putInt("panel_alpha", v).apply()

    // 面板 / 音源弹窗共用底色：0=暗色(0xFF1A1B21) 1=白色 2=主题色（glassBackground 与 showSourceMenu 同源）
    fun getMenuBgColor(ctx: Context): Int = ctx.getSharedPreferences(PREF, 0).getInt("menu_bg_color", 0)
    fun setMenuBgColor(ctx: Context, v: Int) = ctx.getSharedPreferences(PREF, 0).edit().putInt("menu_bg_color", v).apply()

    // 自定义悬浮球图标（系统图片选择器返回的 content:// URI；null = 用应用图标）
    fun getBallIconUri(ctx: Context): String? = ctx.getSharedPreferences(PREF, 0).getString("ball_icon_uri", null)
    fun setBallIconUri(ctx: Context, uri: String?) = ctx.getSharedPreferences(PREF, 0).edit().putString("ball_icon_uri", uri).apply()

    // 「自定义」背景色（menu_bg_color=200 时生效；系统无公共取色器 API，由色板内建调色器生成）
    fun getCustomBgColor(ctx: Context): Int =
        ctx.getSharedPreferences(PREF, 0).getInt("menu_bg_custom", 0xFF7C4DFF.toInt())
    fun setCustomBgColor(ctx: Context, v: Int) = ctx.getSharedPreferences(PREF, 0).edit().putInt("menu_bg_custom", v).apply()
}

/* ── 面板/弹窗背景色令牌（menu_bg_color）────────────────────────────────
 * 0=暗色 1=白色 2=主题色（兼容旧档）；
 * 100..115 = M3 色板 16 预设（FP_PRESET_COLORS 下标 + 100），白/灰/黑三个主要色放最前；
 * 200 = 自定义（menu_bg_custom，内建调色器生成）；300 = 动态颜色（跟随壁纸主色）。
 */
private val FP_PRESET_COLORS = intArrayOf(
    0xFFFFFFFF.toInt(),  // 白
    0xFF9E9E9E.toInt(),  // 灰
    0xFF1A1B21.toInt(),  // 黑（与默认暗色底同值）
    0xFFF44336.toInt(),  // 红
    0xFFE91E63.toInt(),  // 粉
    0xFF9C27B0.toInt(),  // 紫
    0xFF673AB7.toInt(),  // 深紫
    0xFF3F51B5.toInt(),  // 靛
    0xFF2196F3.toInt(),  // 蓝
    0xFF03A9F4.toInt(),  // 浅蓝
    0xFF00BCD4.toInt(),  // 青
    0xFF4CAF50.toInt(),  // 绿
    0xFFFF9800.toInt(),  // 橙
    0xFFFF5722.toInt(),  // 深橙
    0xFF795548.toInt(),  // 棕
    0xFF607D8B.toInt()   // 蓝灰
)

/** 16 预设色名称（与 FP_PRESET_COLORS 同序），色板弹窗/设置行摘要用。 */
private val FP_PRESET_NAMES = arrayOf(
    "白色", "灰色", "黑色", "红色", "粉色", "紫色", "深紫", "靛蓝",
    "蓝色", "浅蓝", "青色", "绿色", "橙色", "深橙", "棕色", "蓝灰"
)

/**
 * 「面板/弹窗背景色」令牌 → ARGB（Compose 设置页与 FloatingPlayerService.themedBaseColor
 * 同一套映射，保证预览与实际悬浮窗同色）。
 */
private fun fpPanelBaseColor(menuBg: Int, customColor: Int, wallpaperColor: Int): Int = when (menuBg) {
    1 -> 0xFFFFFFFF.toInt()
    2 -> FloatingPlayerState.primaryColor
    200 -> customColor
    300 -> if (wallpaperColor != 0) wallpaperColor else FloatingPlayerState.primaryColor
    in 100..115 -> FP_PRESET_COLORS[menuBg - 100]
    else -> 0xFF1A1B21.toInt()
}

/** 背景色设置行摘要文案：当前所选底色的人类可读名称。 */
private fun fpColorLabel(menuBg: Int, customColor: Int): String = when (menuBg) {
    0 -> "暗色（默认）"
    1 -> "白色"
    2 -> "主题色"
    200 -> "自定义 #%06X".format(customColor and 0xFFFFFF)
    300 -> "动态颜色（跟随壁纸）"
    in 100..115 -> FP_PRESET_NAMES[menuBg - 100]
    else -> "暗色（默认）"
}

/** ViewModel 写、悬浮窗读的共享状态。 */
object FloatingPlayerState {
    @Volatile var currentSong: Song? = null
    @Volatile var isPlaying: Boolean = false
    @Volatile var positionMs: Long = 0
    @Volatile var durationMs: Long = 0
    @Volatile var isLooping: Boolean = false
    @Volatile var queue: List<Song> = emptyList()
    @Volatile var favorites: List<Song> = emptyList()
    @Volatile var history: List<Song> = emptyList()
    @Volatile var favoriteIds: Set<String> = emptySet()
    @Volatile var currentSourceList: List<Song> = emptyList()

    // 动态取色（App 主题变化时由 setContent 同步）
    @Volatile var primaryColor: Int = 0xFF4C6FFF.toInt()
    @Volatile var onPrimaryColor: Int = 0xFFFFFFFF.toInt()
    @Volatile var surfaceHiColor: Int = 0xFF272A34.toInt()
    @Volatile var onSurfaceColor: Int = 0xFFE3E1EC.toInt()
    @Volatile var onSurfaceVarColor: Int = 0xFFC6C5D0.toInt()
    @Volatile var isDarkTheme: Boolean = true
}

/* ═══════════════════════════════════════════════════════════════════════
 * WaveProgressView —— M3 Expressive 波浪进度条（经典 View 自绘版）
 *
 * 与 App 内控制台（迷你播放条）的 Compose 版 TadpoleWaveSlider 完全同参数：
 *   amplitude = 0.5（官方语义：1.0 = 撑满指示器高度的比例）
 *   → 峰值 = 0.5 × (视图高 − 笔触) / 2，控制台 24dp 高时约 5dp；
 *   wavelength = 40dp · waveSpeed = 26dp/s（相位按真实帧间隔推进，与刷新率无关）·
 *   笔触 4dp 圆头 · 轨道 = 平直线（primary@16%）· active 头部与轨道间 4dp 间隙 ·
 *   轨道末端主色 4dp 圆点（stop indicator，进度逼近时收缩）。
 * 手势：按下回调 onSeekStarted，拖动实时预览，抬起回调 onSeekFinished(0..1)。
 * ═══════════════════════════════════════════════════════════════════════ */

class WaveProgressView(context: Context) : View(context) {

    companion object {
        private const val WAVELENGTH_DP = 40f       // 波长 40dp（控制台 TadpoleWaveSlider 同款）
        private const val STROKE_DP = 4f            // 官方 M3 wavy 笔触（圆头）
        private const val TRACK_STROKE_DP = 4f      // 轨道线笔触（M3 TrackThickness）
        private const val AMPLITUDE = 0.5f          // 振幅比例 0.5（控制台 amplitude={0.5f}，1.0=撑满高度）
        private const val WAVE_SPEED_DP_PER_S = 26f // 波速 26dp/s（控制台 waveSpeed=26dp）
        private const val GAP_DP = 4f               // active 头部与轨道的间隙（M3 TrackActiveSpace）
        private const val STOP_DP = 4f              // 轨道末端圆点直径（控制台 stopSize=4dp）
        private const val SAMPLE_STEP_PX = 3f       // 波形折线采样步长
        private const val TRACK_FALLBACK_ALPHA = 0.16f  // 轨道色缺省透明度（控制台 inactiveColor primary@0.16）
        private const val MIN_DRAW_FRACTION = 0.003f
        private const val TWO_PI = (2.0 * Math.PI).toFloat()
    }

    /** active 波浪主色（悬浮面板构建时取 FloatingPlayerState.primaryColor 动态色）。 */
    var waveColor: Int = 0xFF4C6FFF.toInt()

    /** track 轨道色；null 时按 waveColor 派生淡轨道。 */
    var trackColor: Int? = null

    var onSeekStarted: (() -> Unit)? = null
    var onSeekFinished: ((Float) -> Unit)? = null

    var isDragging: Boolean = false
        private set

    private var progress = 0f
    private var dragProgress = 0f
    private var phase = 0f

    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = STROKE_DP * resources.displayMetrics.density
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = TRACK_STROKE_DP * resources.displayMetrics.density
    }
    private val stopPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    private var lastFrameNs = 0L

    private val frameLoop = object : Runnable {
        override fun run() {
            // 相位按真实帧间隔推进：26dp/s，与控制台 Compose waveSpeed 同速（任何刷新率下一致）
            val now = System.nanoTime()
            if (lastFrameNs != 0L) {
                phase += (now - lastFrameNs) / 1_000_000_000f *
                    WAVE_SPEED_DP_PER_S * resources.displayMetrics.density
            }
            lastFrameNs = now
            invalidate()
            postOnAnimation(this)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameNs = 0L
        postOnAnimation(frameLoop)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frameLoop)
        super.onDetachedFromWindow()
    }

    /** 非拖动状态下更新进度（0..1）。 */
    fun setProgress(fraction: Float) {
        if (isDragging) return
        progress = fraction.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        if (w <= 0) return
        val h = height.toFloat()
        if (h <= 0) return
        val dm = resources.displayMetrics.density
        val cy = h / 2f
        val strokeW = STROKE_DP * dm
        // 控制台 amplitude=0.5（官方语义 1.0=撑满高度）→ 峰值 = 0.5 × (高 − 笔触) / 2
        val amp = AMPLITUDE * (h - strokeW) / 2f
        val wl = WAVELENGTH_DP * dm
        val capW = strokeW / 2f
        val frac = if (isDragging) dragProgress else progress
        val sounding = frac > MIN_DRAW_FRACTION || isDragging
        val headX = frac * w

        // ① 轨道：平直线（M3 wavy 的 track 不随波动），透明度对齐控制台 inactiveColor primary@0.16
        trackPaint.color = trackColor ?: withAlpha(waveColor, TRACK_FALLBACK_ALPHA)
        val trackEndX = w - capW
        if (sounding) {
            // active 头部右侧留 M3 间隙（gap + 圆头让位）后再起轨道
            val gapPx = GAP_DP * dm + capW * 2f
            val trackStartX = (headX + gapPx).coerceAtLeast(capW)
            if (trackStartX < trackEndX) canvas.drawLine(trackStartX, cy, trackEndX, cy, trackPaint)
        } else {
            // progress=0：整条轨道（控制台同款：0 进度也有轨道和末端圆点）
            canvas.drawLine(capW, cy, trackEndX, cy, trackPaint)
        }

        // ② 末端圆点（M3 stop indicator：主色、直径 min(轨道笔触, stopSize)，进度逼近时收缩）
        var stopSize = min(TRACK_STROKE_DP, STOP_DP) * dm
        var stopX = w - stopSize
        if (sounding && headX > stopX) {
            stopSize = (stopSize - (headX - stopX)).coerceAtLeast(0f)
            stopX = headX
        }
        if (stopSize > 0f) {
            stopPaint.color = waveColor
            canvas.drawCircle(stopX + stopSize / 2f, cy, stopSize / 2f, stopPaint)
        }

        // ③ active 波浪：满幅正弦，相位随时间推进（与控制台同向：波形向起点移动）
        if (sounding) {
            wavePaint.color = waveColor
            drawWave(canvas, 0f, headX, cy, amp, wl)
        }
    }

    /** active 段：满幅正弦波浪（像素区间 fromX..toX，相位逐帧推进，与控制台同函数）。 */
    private fun drawWave(canvas: Canvas, fromX: Float, toX: Float, cy: Float, amp: Float, wl: Float) {
        path.rewind()
        var x = fromX
        path.moveTo(x, cy + amp * sin((x + phase) * TWO_PI / wl))
        while (x < toX) {
            x = min(x + SAMPLE_STEP_PX, toX)
            path.lineTo(x, cy + amp * sin((x + phase) * TWO_PI / wl))
        }
        canvas.drawPath(path, wavePaint)
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        ((alpha * 255f).toInt() shl 24) or (color and 0x00FFFFFF)

    private fun fractionAt(x: Float): Float = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDragging = true
                dragProgress = fractionAt(event.x)
                onSeekStarted?.invoke()
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                dragProgress = fractionAt(event.x)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                onSeekFinished?.invoke(dragProgress)
                performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean = super.performClick()
}

/* ═══════════════════════════════════════════════════════════════════════
 * CoverCache —— 悬浮窗列表封面缓存（问题 1）
 *
 * 三级缓存：内存 LruCache（64 张，进程内共享）→ 磁盘（cacheDir/fp_covers/<md5(songId)>.png，
 * 服务重启/进程重启后第二次打开面板不再全量走网络）→ 网络（3 线程受限池）。
 * 同一 URL 的并发请求合并为一次下载，完成后统一在主线程回填回调。
 * 下载后按 80dp 目标像素 inSampleSize 降采样（不再全尺寸解码大图），
 * 超时 3000ms → 1500ms，慢源快速失败不拖住整个面板。
 * ═══════════════════════════════════════════════════════════════════════ */
object CoverCache {
    val cache = android.util.LruCache<String, android.graphics.Bitmap>(64)

    /** 磁盘缓存目录名（cacheDir/fp_covers）。 */
    private const val DISK_DIR = "fp_covers"
    /** 连接/读取超时（问题 1：3000ms → 1500ms，封面加载快速失败）。 */
    private const val TIMEOUT_MS = 1500
    /** 降采样目标边长（dp）：40dp 行封面按 80dp 像素解码，清晰度足够且省内存。 */
    private const val TARGET_DP = 80f

    /** 服务 onCreate 注入 ApplicationContext：磁盘目录与 80dp→px 换算都依赖它。 */
    @Volatile private var appContext: android.content.Context? = null

    /** 降采样目标像素（init 前兜底 80dp@2x=160px）。 */
    @Volatile private var targetPx = 160

    fun init(context: android.content.Context) {
        appContext = context.applicationContext
        targetPx = (TARGET_DP * context.resources.displayMetrics.density)
            .roundToInt().coerceAtLeast(80)
    }

    /** 并发限制：3 线程足够喂饱 50 行封面，又不会挤占主线程渲染资源。 */
    private val executor = java.util.concurrent.Executors.newFixedThreadPool(3) { r ->
        Thread(r, "FP-Cover").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
    }
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val lock = Any()

    /** 下载中的 URL → 等结果的回调列表（同一 URL 只发一次请求）。 */
    private val inflight = HashMap<String, MutableList<(android.graphics.Bitmap?) -> Unit>>()

    /**
     * 命中内存缓存 → 立刻在调用线程回调并返回 true；
     * 未命中 → 入队（后台线程先查磁盘缓存、再走网络下载；回调在主线程）并返回 false。
     * bmp 可能为 null（下载失败）。diskKey = 磁盘缓存文件名键（song.id 的 MD5）。
     */
    fun get(
        url: String,
        diskKey: String = url,
        onLoaded: (android.graphics.Bitmap?) -> Unit
    ): Boolean {
        if (url.isBlank()) return false
        cache.get(url)?.let { onLoaded(it); return true }
        val start: Boolean
        synchronized(lock) {
            val list = inflight[url]
            if (list == null) {
                start = true
                inflight[url] = mutableListOf(onLoaded)
            } else {
                start = false
                list.add(onLoaded)
            }
        }
        if (start) {
            executor.execute {
                // 内存未命中 → 先查磁盘缓存，命中就不碰网络；未命中才下载并回写磁盘
                var bmp = loadFromDisk(diskKey)
                val fromNetwork = bmp == null
                if (bmp == null) bmp = download(url)
                if (bmp != null) {
                    cache.put(url, bmp)
                    if (fromNetwork) saveToDisk(diskKey, bmp)
                }
                val snapshot: List<(android.graphics.Bitmap?) -> Unit>
                synchronized(lock) { snapshot = (inflight.remove(url) ?: emptyList()).toList() }
                if (snapshot.isNotEmpty()) main.post { snapshot.forEach { it(bmp) } }
            }
        }
        return false
    }

    // ── 磁盘缓存（fp_covers/<md5(key)>.png）：只存降采样后的小图，读写都在后台线程 ──

    /** 磁盘缓存命中 → 解码返回；未命中 / IO 失败返回 null（调用方走网络下载）。 */
    private fun loadFromDisk(key: String): android.graphics.Bitmap? {
        val f = diskFile(key) ?: return null
        if (!f.isFile) return null
        return runCatching { android.graphics.BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    /** 下载成功后落盘：先写 .tmp 再原子改名，避免并发读到半截文件。 */
    private fun saveToDisk(key: String, bmp: android.graphics.Bitmap) {
        val f = diskFile(key) ?: return
        runCatching {
            val tmp = java.io.File(f.absolutePath + ".tmp")
            tmp.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            if (!tmp.renameTo(f)) tmp.delete()
        }
    }

    private fun diskFile(key: String): java.io.File? {
        val ctx = appContext ?: return null
        return try {
            val dir = java.io.File(ctx.cacheDir, DISK_DIR)
            if (!dir.exists() && !dir.mkdirs()) return null
            java.io.File(dir, md5(key) + ".png")
        } catch (_: Exception) {
            null
        }
    }

    private fun md5(s: String): String =
        java.security.MessageDigest.getInstance("MD5").digest(s.toByteArray())
            .joinToString("") { "%02x".format(it) }

    /** 下载 + 按 ~80dp 像素 inSampleSize 降采样（1.5s 超时 + UA；两趟连接：先量尺寸再解采样图，防大图撑爆内存）。 */
    private fun download(url: String): android.graphics.Bitmap? = runCatching {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(url)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        val t = targetPx
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= t || bounds.outHeight / (sample * 2) >= t) sample *= 2
        openStream(url)?.use {
            android.graphics.BitmapFactory.decodeStream(
                it, null,
                android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }
    }.getOrNull()

    private fun openStream(url: String): java.io.InputStream? = try {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        conn.setRequestProperty("User-Agent", "Mozilla/5.0")
        conn.inputStream
    } catch (_: Exception) {
        null
    }
}

/* ═══════════════════════════════════════════════════════════════════════
 * FloatingPlayerService —— 悬浮球播放器
 *
 * 完全复刻一代 blue Aurora 2.2.5 悬浮窗（main.lua L4719-4888）的暗色面板：
 *   ① 「正在播放」单行文本（12sp 居中，maxLines 2，8dp 圆角浅底；点它呼出音源菜单）
 *   ② 歌曲列表（140dp 高、无分隔线、10% 白底：单行「歌名 - 歌手」，点行直接切歌）
 *   ③ 进度条（primary 实色 + 16% track，可拖拽 seek：按下暂停刷新/拖动预览/抬起 seek，暂停中自动续播）
 *   ④ 时间行：已播（weight 1）· 循环 · 总时长（20dp 小图标）
 *   ⑤ 控制行：上一首 · 播放/暂停 · 下一首 同排居中（各 40dp 触控区）；顶部小白条（纯白 40×5dp）
 *      短按收起面板回球、长按 ≥500ms 退出悬浮球（关服务）、按住拖动移动面板。
 *      子 View 间距统一 2dp：液态玻璃下内容粘在一起不留空隙
 *
 * 视觉：280dp 宽、wrap_content、14dp 内边距、28dp 圆角（整体更圆润）；底色随「面板 / 弹窗背景色」设置
 * （默认 90% 暗色），文字色按底色亮度自动换深浅。
 * API 31+ 且设备开启跨窗口模糊时叠加 FLAG_BLUR_BEHIND 真穿透磨砂（attachRealBlur）。
 * ═══════════════════════════════════════════════════════════════════════ */

class FloatingPlayerService : Service() {

    companion object {
        // 独立通知 ID（8803）：此前与媒体通知共用 8802，本服务每次 startForeground（服务重启 /
        // START_STICKY / 设置页开关）都会用一条没有按钮的极简通知把 MainActivity 发的
        // 媒体通知（上一首/播放/下一首按钮）整个覆盖 → 「通知栏按钮有时消失」。
        // 悬浮歌词服务同理让出 8802（改用 8804），8802 现在只归媒体通知。
        const val NOTIF_ID = 8803

        // 尺寸（dp）
        private const val PANEL_W_DP = 280
        private const val BALL_SIZE_DP = 56

        // 一代面板锚点估高与偏移：球 ↔ 面板坐标换算保持一代同款
        private const val ANCHOR_PANEL_H_DP = 240
        private const val ANCHOR_OFFSET_DP = 24

        // 面板估高（clamp 用，实际高度为 wrap_content；一代紧凑布局 + 播放来源 chips 行）
        private const val PANEL_EST_H_DP = 322

        // 面板内边距（一代 blue Aurora 2.2.5 同款 14dp）
        private const val PANEL_PADDING_DP = 14

        private const val SCREEN_MARGIN_DP = 4
        private const val OPEN_ANIM_MS = 300L
        private const val PRESS_ANIM_MS = 100L
        private const val CLOSED_SCALE = 0.8f
        private const val PRESSED_SCALE = 0.9f
        private const val BLUR_RADIUS = 64
        private const val UI_TICK_MS = 500L     // 500ms 轮询：250ms 重绘太频繁，拖慢面板动画
        private const val MAX_LIST_ROWS = 50    // 主线程重建列表太重：超过 50 首只显示前 50 首
        private const val HANDLE_EXIT_PRESS_MS = 500L   // 小白条长按阈值：按住 ≥500ms 松开 = 退出悬浮球（短按 = 收起面板）

        // ── 面板配色（文字/浅底动态化）──
        // 底色不再硬编码：由设置页「面板 / 弹窗背景色」(menu_bg_color) 经 themedBaseColor() 映射；
        // 文字与浅底按底色亮度在 updatePanelTextColor() 里切换（亮底深字 / 暗底浅字）。
        // 根因修复：此前这些是 companion 常量、底色硬编码 0xFF14161E，设置页改了 prefs
        // 面板实际色值纹丝不动（用户以为「设置无效」的根因）。
        // 注意：8 位 hex 超 0x7FFFFFFF 会变 Long，必须 .toInt()（用 var 而非 const，const 不能带函数调用）
        private var FP_NOW_BG = 0x26FFFFFF.toInt()       // 「正在播放」底 15% 白（浅底自动切 8% 黑）
        private var FP_LIST_BG = 0x1AFFFFFF.toInt()      // 列表底 10% 白（浅底自动切 6% 黑）
        private var FP_TEXT = 0xFFF0F0F8.toInt()         // 主文字（浅底自动切深色）
        private var FP_TEXT_SUB = 0x99F0F0F8.toInt()     // 次文字 60%

        private const val TAG = "FloatingPlayer"
        private const val CHANNEL_ID = "minova_floating_player_quiet"
        /** 旧通道（IMPORTANCE_MIN，会在通知栏显示气泡）：ensureChannel 时删除迁移。 */
        private const val CHANNEL_ID_LEGACY = "minova_floating_player"

        // ── 面板位置记忆（问题 2）──
        // closePanel 时保存面板 lp.x/lp.y 到这里 + prefs("floating_player") 的 panel_x/panel_y，
        // openPanel 时有保存位置（非 0）就直接用，不再基于球位置偏移重算 → 关了再开还在上次位置。
        // 放 companion：进程内服务重建（START_STICKY 重启）立即可用；prefs 跨进程重启兜底。
        @Volatile var lastPanelX: Int = 0
        @Volatile var lastPanelY: Int = 0

        fun start(ctx: Context) {
            val intent = Intent(ctx, FloatingPlayerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(intent)
            else ctx.startService(intent)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, FloatingPlayerService::class.java))
        }
    }

    /** 音源 chip 的数据项。 */
    private class Source(val name: String, val songs: List<Song>)

    // ---------- 运行时状态 ----------

    private lateinit var wm: WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var ballView: FrameLayout? = null
    private var ballParams: WindowManager.LayoutParams? = null
    private var panelView: LinearLayout? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var panelOpen = false
    private var animating = false

    private val sources = mutableListOf<Source>()
    private var selectedSource = 0

    // 面板内需要动态刷新的控件
    private var curTimeView: TextView? = null
    private var totTimeView: TextView? = null
    private var waveView: WaveProgressView? = null
    private var listContainer: LinearLayout? = null
    private var listScrollView: ScrollView? = null
    private var savedScrollY: Int = 0
    private var nowPlaying: TextView? = null
    private var playPauseView: ImageView? = null
    private var prevIconView: ImageView? = null
    private var loopIconView: ImageView? = null
    private var nextIconView: ImageView? = null
    private var menuView: View? = null
    private var menuParams: WindowManager.LayoutParams? = null
    private var handleBarView: View? = null                  // 顶部小白条（底色切换时重着色）
    private var sourceChipsContainer: LinearLayout? = null   // 播放来源 chips 行容器
    private var lastSongIdShown: String? = null
    private var slowPollCount = 0
    private var lastPlaylistFp = ""
    private var activeSourceName: String = "当前队列"

    private var lastFingerprint = ""

    // ── 设置实时生效：监听 "floating_player" prefs 变化（设置页改值 → 主线程回调 → 立即刷新 UI）──
    // 此前球/面板只在创建时读一次 prefs，设置页改完必须重开才生效（用户以为「设置不生效」）。
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            "ball_alpha" -> updateBallAlpha()
            "panel_alpha" -> updatePanelAlpha()
            "menu_bg_color" -> updateMenuColor()
            "menu_bg_custom" -> updateMenuColor()   // 自定义色值变化（token 已是 200 时也实时刷新）
            "ball_icon_uri" -> updateBallIcon()
        }
    }

    /** attachRealBlur 成功后保存的模糊 Drawable；面板透明度变化时用它重建 LayerDrawable。 */
    private var realBlurDrawable: android.graphics.drawable.Drawable? = null

    // ---------- 工具 ----------

    private val density: Float get() = resources.displayMetrics.density

    private fun dip(v: Int): Int = (v * density).roundToInt()
    private fun dipF(v: Float): Float = v * density

    /** color 叠加百分比不透明度（0-100），避开 8 位 hex 超 Int 上限变 Long 的坑。 */
    private fun alphaOf(color: Int, percent: Int): Int =
        ((percent * 255 / 100) shl 24) or (color and 0x00FFFFFF)

    // 「面板 / 弹窗背景色」设置 → 面板与音源弹窗共用的底色映射。
    // 令牌见 FP_PRESET_COLORS 注释；旧档 0/1/2（暗色/白色/主题色）保持兼容。
    private fun themedBaseColor(): Int = when (val v = FloatingPlayerPrefs.getMenuBgColor(this)) {
        1 -> 0xFFFFFFFF.toInt()                       // 白色（旧档）
        2 -> FloatingPlayerState.primaryColor         // 主题色（旧档）
        200 -> FloatingPlayerPrefs.getCustomBgColor(this)
        300 -> dynamicWallpaperColor()
        in 100..115 -> FP_PRESET_COLORS[v - 100]
        else -> 0xFF1A1B21.toInt()                    // 暗色（默认 / 旧档 0）
    }

    /** 壁纸主色（动态颜色）：WallpaperColors 取不到时回落应用主题色。 */
    private fun dynamicWallpaperColor(): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return FloatingPlayerState.primaryColor
        return runCatching {
            val wc = android.app.WallpaperManager.getInstance(this)
                .getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)
            val argb = wc?.primaryColor?.toArgb() ?: 0
            if (argb != 0) argb else FloatingPlayerState.primaryColor
        }.getOrDefault(FloatingPlayerState.primaryColor)
    }

    /** 颜色感知亮度（0-255，与 updatePanelTextColor 同一公式）。 */
    private fun lumOf(color: Int): Int =
        ((color shr 16 and 0xFF) * 299 + (color shr 8 and 0xFF) * 587 + (color and 0xFF) * 114) / 1000

    /** 波浪主色：底色与主题色对比不足（主题色/相近预设底）时改用文字色，保证可见。 */
    private fun panelWaveColor(): Int {
        val base = themedBaseColor()
        val primary = FloatingPlayerState.primaryColor
        return if (base == primary || abs(lumOf(base) - lumOf(primary)) < 40) FP_TEXT else primary
    }

    /** 顶部小白条颜色：亮底用灰（白底上白条看不见），暗底用白。 */
    private fun handleBarColor(): Int =
        if (lumOf(themedBaseColor()) > 128) 0xFF6B6D78.toInt() else android.graphics.Color.WHITE

    /** 按面板底色亮度切换文字/浅底色：亮底（白 / 亮主题色）→ 深文字，暗底 → 浅文字。 */
    private fun updatePanelTextColor() {
        val base = themedBaseColor()
        val lum = ((base shr 16 and 0xFF) * 299 + (base shr 8 and 0xFF) * 587 + (base and 0xFF) * 114) / 1000
        if (lum > 128) {
            FP_TEXT = 0xFF17181D.toInt()
            FP_TEXT_SUB = alphaOf(0x17181D, 62)
            FP_NOW_BG = alphaOf(0x000000, 8)
            FP_LIST_BG = alphaOf(0x000000, 6)
        } else {
            FP_TEXT = 0xFFF0F0F8.toInt()
            FP_TEXT_SUB = 0x99F0F0F8.toInt()
            FP_NOW_BG = 0x26FFFFFF.toInt()
            FP_LIST_BG = 0x1AFFFFFF.toInt()
        }
    }

    private val mediumTypeface by lazy { Typeface.create("sans-serif-medium", Typeface.NORMAL) }

    private fun matchParentParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun TextView.style(sizeSp: Float, color: Int, medium: Boolean = false, singleLine: Boolean = false): TextView = apply {
        textSize = sizeSp
        setTextColor(color)
        includeFontPadding = false
        if (medium) typeface = mediumTypeface
        if (singleLine) {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
    }

    private fun roundBg(color: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply { cornerRadius = dipF(radiusDp.toFloat()); setColor(color) }

    /** 按压缩放反馈：按下轻微缩小 + 变透明，抬起弹性恢复；不消费事件，click 照常触发。 */
    @SuppressLint("ClickableViewAccessibility")
    private fun View.pressFeedback(scaleDown: Float = 0.9f) {
        setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN ->
                    v.animate().scaleX(scaleDown).scaleY(scaleDown).alpha(0.85f).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(140)
                        .setInterpolator(DecelerateInterpolator(1.5f)).start()
            }
            false
        }
    }

    private fun label(text: String, sizeSp: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            setTextColor(color)
            includeFontPadding = false
            paint.isFakeBoldText = bold
        }

    private fun setTextIfChanged(view: TextView?, text: String) {
        if (view != null && view.text.toString() != text) view.text = text
    }

    private fun fmt(ms: Long): String {
        if (ms <= 0) return "0:00"
        val totalSec = ms / 1000
        return "%d:%02d".format(totalSec / 60, totalSec % 60)
    }

    // ---------- 生命周期 ----------

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        // 封面三级缓存（问题 1）：注入 ApplicationContext（磁盘缓存目录 + 80dp 目标像素换算）
        CoverCache.init(this)
        // 面板位置记忆（问题 2）：服务重启后从 prefs 恢复上次面板位置
        FloatingPlayerPrefs.prefs(this).let { sp ->
            lastPanelX = sp.getInt("panel_x", 0)
            lastPanelY = sp.getInt("panel_y", 0)
        }
        if (!startForegroundSafely()) {
            stopSelf()
            return
        }
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels
        showBall((sw - dip(BALL_SIZE_DP)) / 2, (sh - dip(BALL_SIZE_DP)) / 2, fadeIn = false)
        // 设置页实时生效：监听悬浮窗 prefs（回调在主线程，与 UI 线程一致）
        FloatingPlayerPrefs.prefs(this).registerOnSharedPreferenceChangeListener(prefListener)
        mainHandler.post(uiTick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        // 面板位置记忆（问题 2）加固：服务被杀时面板若还开着，同样存档当前位置
        panelParams?.let { plp ->
            lastPanelX = plp.x
            lastPanelY = plp.y
            FloatingPlayerPrefs.prefs(this).edit()
                .putInt("panel_x", plp.x).putInt("panel_y", plp.y).apply()
        }
        FloatingPlayerPrefs.prefs(this).unregisterOnSharedPreferenceChangeListener(prefListener)
        dismissSourceMenu()
        mainHandler.removeCallbacks(uiTick)
        ballView?.let(::removeWindow)
        panelView?.let(::removeWindow)
        ballView = null; ballParams = null
        panelView = null; panelParams = null
        panelOpen = false
        super.onDestroy()
    }

    // ---------- 窗口边界（只有这里可能抛 RemoteException，唯一需要 try 的地方） ----------

    private fun addWindow(view: View, lp: WindowManager.LayoutParams): Boolean = try {
        wm.addView(view, lp)
        true
    } catch (e: Exception) {
        Log.e(TAG, "addWindow failed", e)
        false
    }

    private fun removeWindow(view: View) {
        try { wm.removeView(view) } catch (e: Exception) { Log.w(TAG, "removeView failed", e) }
    }

    private fun updateWindow(view: View, lp: WindowManager.LayoutParams) {
        try { wm.updateViewLayout(view, lp) } catch (e: Exception) { Log.w(TAG, "updateViewLayout failed", e) }
    }

    private fun windowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    /** 设备是否支持跨窗口模糊（决定面板 70% 真穿透 vs 92% 磨砂降级）。 */
    private fun blurSupported(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        return try {
            (wm.javaClass.getMethod("isCrossWindowBlurEnabled").invoke(wm) as Boolean).also {
                Log.i(TAG, "crossWindowBlurEnabled=$it")
            }
        } catch (e: Throwable) {
            Log.w(TAG, "isCrossWindowBlurEnabled reflection failed", e)
            false
        }
    }

    // ---------- 前台通知（独立 ID 8803，不覆盖 MainActivity 的媒体通知 8802） ----------
    // 通知中心不再显示本服务的独立气泡：MIN 优先级 + SECRET 可见性 + 通道 IMPORTANCE_MIN
    // （满足前台服务要求，但不出现在通知栏——通知中心只保留 8802 媒体通知一个气泡）

    private fun startForegroundSafely(): Boolean = try {
        val notification = NotificationCompat.Builder(this, ensureChannel())
            .setSmallIcon(R.drawable.ic_notif_play)
            .setContentTitle("悬浮播放器运行中")
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        true
    } catch (e: Exception) {
        Log.e(TAG, "startForeground failed", e)
        false
    }

    private fun ensureChannel(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            // 旧通道是 IMPORTANCE_MIN（会在通知栏显示气泡）→ 迁移到 IMPORTANCE_MIN 通道并删旧通道
            //（已建通道的重要性系统不允许下调，只能换新 ID 重建）
            if (mgr.getNotificationChannel(CHANNEL_ID_LEGACY) != null) {
                mgr.deleteNotificationChannel(CHANNEL_ID_LEGACY)
            }
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "悬浮播放器", NotificationManager.IMPORTANCE_MIN).apply {
                        setShowBadge(false)
                        enableVibration(false)
                    }
                )
            }
        }
        return CHANNEL_ID
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this, 2088, Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    // ---------- 悬浮球 ----------

    private fun showBall(x: Int, y: Int, fadeIn: Boolean) {
        if (ballView != null) return
        val lp = WindowManager.LayoutParams(
            dip(BALL_SIZE_DP), dip(BALL_SIZE_DP), windowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
        val ball = buildBallView(lp)
        if (!addWindow(ball, lp)) return
        ballView = ball
        ballParams = lp
        if (fadeIn) {
            ball.alpha = 0f
            ball.animate().alpha(1f).setDuration(OPEN_ANIM_MS).start()
        }
    }

    private fun removeBall() {
        ballView?.let(::removeWindow)
        ballView = null
    }

    // ---------- 设置实时生效（prefs 监听回调，均在主线程执行） ----------

    /** 球透明度：直接改球内 ImageView 的 imageAlpha，无需重建窗口。 */
    private fun updateBallAlpha() {
        ballView?.let { ball ->
            (ball.getChildAt(0) as? ImageView)?.imageAlpha =
                (FloatingPlayerPrefs.getBallAlpha(this) * 255 / 100).coerceIn(0, 255)
        }
    }

    /** 面板透明度：重建玻璃底。真模糊在线时用保存的模糊 Drawable + 新 scrim 组合。 */
    private fun updatePanelAlpha() {
        val panel = panelView ?: return
        val blur = realBlurDrawable
        panel.background = if (blur != null) {
            // 真模糊在线：scrim 透明度按 panel_alpha 比例映射（默认 90 → 70，
            // 与 attachRealBlur 的固定 scrim 完全一致），滑杆变化实时可感且不至于盖死模糊
            val scrimAlpha = (FloatingPlayerPrefs.getPanelAlpha(this) * 70 / 90).coerceIn(20, 100)
            LayerDrawable(
                arrayOf(
                    blur,
                    GradientDrawable().apply {
                        cornerRadius = dipF(28f)
                        setColor(alphaOf(themedBaseColor(), scrimAlpha))
                    }
                )
            )
        } else {
            glassBackground()
        }
    }

    /** 「面板 / 弹窗背景色」变化：重算文字/浅底 → 重建面板底 → 重着色现有控件 → 重建列表 → 菜单开着就重开。 */
    private fun updateMenuColor() {
        updatePanelTextColor()
        updatePanelAlpha()   // 面板底色（真模糊在线时同步换 scrim 颜色）
        handleBarView?.background = roundBg(handleBarColor(), 2)   // 小白条随底色深浅换色
        nowPlaying?.let {
            it.setTextColor(FP_TEXT)
            it.background = roundBg(FP_NOW_BG, 16)
        }
        curTimeView?.setTextColor(FP_TEXT_SUB)
        totTimeView?.setTextColor(FP_TEXT_SUB)
        prevIconView?.setColorFilter(FP_TEXT_SUB)
        loopIconView?.setColorFilter(FP_TEXT_SUB)
        nextIconView?.setColorFilter(FP_TEXT_SUB)
        playPauseView?.setColorFilter(FP_TEXT)
        listScrollView?.background = roundBg(FP_LIST_BG, 14)
        waveView?.let { w ->
            val wc = panelWaveColor()
            w.waveColor = wc
            w.trackColor = alphaOf(wc, 16)
        }
        rebuildSourceChips()   // chips 色是构建时写死的，随底色重建
        rebuildList()   // 列表行文字色是构建时写死的，必须重建
        if (menuView != null) { dismissSourceMenu(); showSourceMenu() }
    }

    /** 自定义图标：重新加载（URI 授权失效时回落应用图标）。 */
    private fun updateBallIcon() {
        // 图标类型可能改变（静态 ImageView ↔ GIF 动画视图），直接按原位置重建球窗口；
        // 球未显示（面板打开中）不重建 —— 下次 showBall/buildBallView 自然用到新图标
        if (ballView == null) return
        val lp = ballParams ?: return
        removeBall()
        showBall(lp.x, lp.y, fadeIn = false)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildBallView(lp: WindowManager.LayoutParams): FrameLayout {
        // 透明度 20-100（默认 80 = 0.8×255=204 防烧屏）+ 可选自定义图标；无背景（球不再画椭圆底）
        val ballAlpha = FloatingPlayerPrefs.getBallAlpha(this)
        val icon = createBallIconView((ballAlpha * 255 / 100).coerceIn(0, 255))
        return FrameLayout(this).apply {
            addView(icon, dip(BALL_SIZE_DP), dip(BALL_SIZE_DP))
            setOnTouchListener(
                WindowDragger(lp, pressScale = true, clampToScreen = true) { openPanel() }
            )
        }
    }

    /**
     * 悬浮球图标视图：自定义 URI 是 GIF → [GifBallView] 用 Movie 逐帧动画播放；
     * 自定义为静态图 → 原 BitmapFactory 采样路径；未设置 → 内置默认 GIF（res/raw/ball_default.gif，
     * 用户指定图标）动画播放，Movie 解析失败再回落静态首帧 PNG（res/drawable/ball_default）。
     */
    private fun createBallIconView(alpha: Int): View {
        val uriStr = FloatingPlayerPrefs.getBallIconUri(this)
        if (!uriStr.isNullOrBlank()) {
            // 自定义图标：GIF 头（GIF87a/GIF89a）→ Movie 动画播放；其余走静态解码
            val movie = runCatching {
                val bytes = contentResolver.openInputStream(android.net.Uri.parse(uriStr))?.use { it.readBytes() }
                if (bytes != null && isGifHeader(bytes)) decodeGifMovie(bytes) else null
            }.getOrNull()
            if (movie != null) return GifBallView(this, movie).apply { imageAlpha = alpha }
        } else {
            // 默认图标：用户指定的内置 GIF 动图（解析失败回落静态首帧 PNG）
            val movie = runCatching {
                resources.openRawResource(R.raw.ball_default).use { ins ->
                    val bytes = ins.readBytes()
                    if (isGifHeader(bytes)) decodeGifMovie(bytes) else null
                }
            }.getOrNull()
            if (movie != null) return GifBallView(this, movie).apply { imageAlpha = alpha }
            val defaultIcon = runCatching {
                androidx.core.content.ContextCompat.getDrawable(this@FloatingPlayerService, R.drawable.ball_default)
            }.getOrNull()
            return ImageView(this).apply {
                if (defaultIcon != null) setImageDrawable(defaultIcon) else setImageResource(R.mipmap.ic_launcher)
                imageAlpha = alpha
                scaleX = 0.85f
                scaleY = 0.85f
            }
        }
        // 自定义静态图（原采样解码路径）
        val customIcon = loadBallIcon(uriStr)
        return ImageView(this).apply {
            if (customIcon != null) setImageDrawable(customIcon) else setImageResource(R.mipmap.ic_launcher)
            imageAlpha = alpha
            scaleX = 0.85f        // 去背景后放大图标（原 0.7）
            scaleY = 0.85f
        }
    }

    private fun isGifHeader(bytes: ByteArray): Boolean =
        bytes.size >= 6 && bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()

    /** Movie 解析（API 34 起 @Deprecated，但全版本可用）；解析失败/尺寸非法返回 null。 */
    @Suppress("DEPRECATION")
    private fun decodeGifMovie(bytes: ByteArray): android.graphics.Movie? {
        val m = android.graphics.Movie.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return if (m.width() > 0 && m.height() > 0) m else null
    }

    /**
     * 自定义悬浮球图标（设置页保存的 content:// URI）→ Drawable。
     * 先按 bounds 依球尺寸 2 倍算采样再解码，避免用户选 4000px 大图撑爆内存；
     * 未设置 / URI 授权失效时返回 null，调用方回落应用图标。
     */
    private fun loadBallIcon(uriStr: String?): android.graphics.drawable.Drawable? {
        if (uriStr.isNullOrBlank()) return null
        return runCatching {
            val uri = android.net.Uri.parse(uriStr)
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val target = dip(BALL_SIZE_DP) * 2
            while (bounds.outWidth / (sample * 2) >= target || bounds.outHeight / (sample * 2) >= target) sample *= 2
            contentResolver.openInputStream(uri)?.use { ins ->
                android.graphics.BitmapFactory.decodeStream(
                    ins, null,
                    android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
                )
            }?.let { android.graphics.drawable.BitmapDrawable(resources, it) }
        }.getOrNull()
    }

    /**
     * 球 / 面板共用的窗口拖动手势。
     * 位移超过 2dp 视为拖动并同步窗口坐标；未拖动的抬起视为单击 → [onTap]。
     * 空白区域的手势由它消费（返回 true），子控件（按钮 / 列表 / 波浪条）不受影响。
     */
    @SuppressLint("ClickableViewAccessibility")
    private inner class WindowDragger(
        private val lp: WindowManager.LayoutParams,
        private val pressScale: Boolean,
        private val clampToScreen: Boolean,
        private val onTap: (() -> Unit)? = null,
    ) : View.OnTouchListener {

        private val thresholdPx = dip(2)
        private var downRawX = 0f
        private var downRawY = 0f
        private var startLpX = 0
        private var startLpY = 0
        private var moved = false

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startLpX = lp.x
                    startLpY = lp.y
                    moved = false
                    if (pressScale) {
                        view.animate().scaleX(PRESSED_SCALE).scaleY(PRESSED_SCALE).setDuration(PRESS_ANIM_MS).start()
                    }
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!moved) {
                        if (abs(dx) < thresholdPx && abs(dy) < thresholdPx) return true
                        moved = true
                    }
                    lp.x = startLpX + dx.toInt()
                    lp.y = startLpY + dy.toInt()
                    if (clampToScreen) {
                        val sw = resources.displayMetrics.widthPixels
                        val sh = resources.displayMetrics.heightPixels
                        lp.x = lp.x.coerceIn(0, (sw - dip(BALL_SIZE_DP)).coerceAtLeast(0))
                        lp.y = lp.y.coerceIn(0, (sh - dip(BALL_SIZE_DP)).coerceAtLeast(0))
                    }
                    updateWindow(view, lp)
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (pressScale) {
                        view.animate().scaleX(1f).scaleY(1f).setDuration(PRESS_ANIM_MS).start()
                    }
                    if (event.actionMasked == MotionEvent.ACTION_UP && !moved) onTap?.invoke()
                    return true
                }
            }
            return false
        }
    }

    // ---------- 音源数据 ----------

    /** 三个基础音源常驻（空列表给提示），歌单有歌才追加。 */
    private fun reloadSources() {
        val st = FloatingPlayerState
        sources.clear()
        sources.add(Source("当前队列", st.queue))
        sources.add(Source("收藏", st.favorites))
        sources.add(Source("历史播放", st.history))
        PlaylistStore.load(this)
            .filter { it.songs.isNotEmpty() }
            .forEach { playlist ->
                sources.add(
                    Source(
                        playlist.name,
                        playlist.songs.map {
                            Song(
                                id = it.id, name = it.name, artist = it.artist, album = it.album,
                                duration = it.duration, picUrl = it.picUrl, source = it.source
                            )
                        }
                    )
                )
            }
        if (selectedSource >= sources.size) selectedSource = 0
    }

    /**
     * 列表内容指纹：三个基础音源的**真实内容**（cap 50 首 id）+ 选中源 + 来源名。
     * 之前只比条数——同数量不同内容（换歌/重排/收藏替换）检测不到 → 面板拿着过期列表播放失败。
     */
    private fun sourcesContentFingerprint(): String {
        val st = FloatingPlayerState
        fun sig(l: List<Song>): String = l.take(MAX_LIST_ROWS).joinToString(",") { it.id } + "#" + l.size
        return sig(st.queue) + "|" + sig(st.favorites) + "|" + sig(st.history) + "|" + selectedSource + "|" + activeSourceName
    }

    /** 完整指纹 = 内容 + 当前歌（\u0001 分隔）。内容段变化 → 重建列表；只有歌变化 → 高亮过渡。 */
    private fun sourcesFingerprint(): String =
        sourcesContentFingerprint() + "\u0001" + (FloatingPlayerState.currentSong?.id ?: "")

    /** 歌单指纹（SharedPreferences JSON 解析有成本，调用方低频轮询）。 */
    private fun playlistFingerprint(): String =
        PlaylistStore.load(this).joinToString("|") { p ->
            p.id + ":" + p.songs.size + ":" + (p.songs.firstOrNull()?.id ?: "") + ":" + (p.songs.lastOrNull()?.id ?: "")
        }

    /** 重建列表后同步指纹，避免下个 500ms tick 因指纹差异再重建一次（重复播入场动画）。 */
    private fun markListFresh() {
        lastFingerprint = sourcesFingerprint()
        lastSongIdShown = FloatingPlayerState.currentSong?.id
    }

    // ---------- 面板开合 ----------

    private fun openPanel() {
        if (panelOpen || animating || ballView == null) return
        animating = true

        reloadSources()
        // 首点 bug 修复：FloatingPlayerState 的同步由 ViewModel init 末尾补了一次
        // syncFloatingPlayer()（此前只有切歌/收藏/历史变化才同步），App 启动后没播过歌
        // 直接开面板也有数据。这里仍兜底：所有音源为空时 rebuildList 显「请先在应用内
        // 播放一首歌」引导（无行可点），不会给出可点但点了必失败的假列表。
        val blp = ballParams ?: run {
            animating = false
            return
        }
        val (root, lp) = buildPanel(blp)
        // 面板位置记忆（问题 2）：有上次保存的位置（非 0）就直接用，
        // 不再基于球位置做偏移计算；clampPanel 兜底拉回屏幕内（旋转/分辨率变化）
        if (lastPanelX != 0 || lastPanelY != 0) {
            lp.x = lastPanelX
            lp.y = lastPanelY
            clampPanel(lp)
        }
        removeBall()

        if (!addWindow(root, lp)) {
            // 窗口令牌失效等极端情况：回滚为球
            showBall(blp.x, blp.y, fadeIn = false)
            animating = false
            return
        }
        panelView = root
        panelParams = lp
        panelOpen = true
        attachRealBlur(root)
        refreshPanel(force = true)
        if (savedScrollY > 0) listScrollView?.post { listScrollView?.scrollTo(0, savedScrollY) }

        root.scaleX = CLOSED_SCALE
        root.scaleY = CLOSED_SCALE
        root.alpha = 0f
        root.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(OPEN_ANIM_MS)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .withEndAction { animating = false }
            .start()
    }

    private fun closePanel() {
        if (!panelOpen || animating) return
        val panel = panelView ?: return
        animating = true
        panel.animate().scaleX(CLOSED_SCALE).scaleY(CLOSED_SCALE).alpha(0f).setDuration(OPEN_ANIM_MS)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .withEndAction {
                // Bug 加固：收尾链路任何一步异常都不能卡死 animating / 崩掉服务
                runCatching {
                    dismissSourceMenu()   // 音源菜单是独立窗口，面板收起时一并收掉
                    removeWindow(panel)
                    val plp = panelParams
                    panelView = null
                    panelParams = null
                    panelOpen = false
                savedScrollY = listScrollView?.scrollY ?: 0
                    lastFingerprint = ""
                    // 球回到面板原位附近（一代同款偏移）
                    if (plp != null) {
                        // 面板位置记忆（问题 2）：关面板时记下当前位置（内存 + prefs），
                        // 下次 openPanel 直接复用，不再基于球位置重算
                        lastPanelX = plp.x
                        lastPanelY = plp.y
                        FloatingPlayerPrefs.prefs(this@FloatingPlayerService).edit()
                            .putInt("panel_x", plp.x).putInt("panel_y", plp.y).apply()
                        showBall(
                            x = plp.x + (dip(PANEL_W_DP) - dip(BALL_SIZE_DP)) / 2,
                            y = plp.y + (dip(ANCHOR_PANEL_H_DP) - dip(BALL_SIZE_DP)) / 2 - dip(ANCHOR_OFFSET_DP),
                            fadeIn = true
                        )
                    }
                }.onFailure { Log.w(TAG, "closePanel endAction failed", it) }
                panelView = null
                panelParams = null
                panelOpen = false
                animating = false
            }
            .start()
    }

    // ---------- 面板构建 ----------

    /** 面板底：28dp 圆角（整体更圆润）+ 底色随「面板 / 弹窗背景色」设置 + panel_alpha 可调透明度（50-100，默认 90%）。 */
    private fun glassBackground(): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = dipF(28f)
            setColor(alphaOf(themedBaseColor(), FloatingPlayerPrefs.getPanelAlpha(this@FloatingPlayerService)))
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildPanel(blp: WindowManager.LayoutParams): Pair<LinearLayout, WindowManager.LayoutParams> {
        // 先按当前底色定文字/浅底色，再构建控件（否则首帧仍用旧配色）
        updatePanelTextColor()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBackground()
            // 顶部 padding 8dp（原 14dp 把小白条压得离面板顶太远），其余保持 14dp
            setPadding(dip(PANEL_PADDING_DP), dip(8), dip(PANEL_PADDING_DP), dip(PANEL_PADDING_DP))
        }

        // 小白条拖动器：挂窗参数就绪后才创建（与面板共用 lp；拖动=移动窗口，未移动抬起=收起面板）
        var handleDrag: WindowDragger? = null

        // ⓪ 顶部小白条（拖动手柄）：40dp 宽 5dp 高圆角 2dp，纯白（原 onSurfaceVariant 40% 偏灰
        //    不显眼），FrameLayout 内水平垂直居中。短按收起面板回球，长按 ≥500ms 直接退出悬浮球
        //    （关服务，球和面板一起消失）；外层包一层更高的点击热区，拖动仍由面板空白区域的
        //    WindowDragger 处理。
        // 小白条长按检测（恢复一代能力）：ACTION_DOWN 记时间，ACTION_UP 时按住 ≥500ms 且未拖动
        // → stopSelf 关闭整个悬浮窗；短按（<500ms）不拦截，仍由 WindowDragger 的 onTap 收起面板；
        // 拖动（位移超 2dp，与 WindowDragger 阈值一致）既不退出也不收起，只移动面板。
        var handleDownAt = 0L
        var handleDownRawX = 0f
        var handleDownRawY = 0f
        var handleDragMoved = false
        val handleWrap = FrameLayout(this).apply {
            isClickable = true
            contentDescription = "收起面板（短按收起，长按退出悬浮球，按住可拖动面板）"
            // 长按/拖动修复：此前只有 click（小白条自己消费事件，面板 WindowDragger 收不到，
            // 按住小白条拖不动面板）。ACTION_DOWN 先 requestDisallowInterceptTouchEvent(true)，
            // 再交给与面板同款 WindowDragger：拖动移动窗口，未移动抬起收起面板。
            // Bug 1（点小白条闪退）加固：全链路 try-catch + 引用全部判空，异常只记日志不崩服务。
            setOnTouchListener { v, ev ->
                try {
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            handleDownAt = android.os.SystemClock.uptimeMillis()
                            handleDownRawX = ev.rawX
                            handleDownRawY = ev.rawY
                            handleDragMoved = false
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (!handleDragMoved &&
                                (abs(ev.rawX - handleDownRawX) > dip(2) || abs(ev.rawY - handleDownRawY) > dip(2))
                            ) handleDragMoved = true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            // 长按小白条 = 退出悬浮球：设置开关同步置 false + stopSelf（球/面板一并消失）。
                            // 命中后不再把 UP 交给 WindowDragger，避免随后又触发一次「单击收起面板」。
                            if (ev.actionMasked == MotionEvent.ACTION_UP && !handleDragMoved &&
                                android.os.SystemClock.uptimeMillis() - handleDownAt >= HANDLE_EXIT_PRESS_MS
                            ) {
                                runCatching {
                                    FloatingPlayerPrefs.setEnabled(this@FloatingPlayerService, false)
                                    stopSelf()
                                }.onFailure { Log.w(TAG, "handle long-press exit failed", it) }
                                return@setOnTouchListener true
                            }
                        }
                    }
                    // Bug 1 根因修复：必须把**窗口根 View**（root）交给 WindowDragger。
                    // 之前传 v（handleWrap，面板根的子 View）→ 拖动小白条时
                    // updateWindow → wm.updateViewLayout 会把 WindowManager.LayoutParams
                    // 写进子 View.layoutParams，下一次 LinearLayout.measureVertical
                    // 强转 LinearLayout.LayoutParams 即 ClassCastException 闪退。
                    handleDrag?.onTouch(root, ev) ?: (ev.actionMasked == MotionEvent.ACTION_DOWN)
                } catch (e: Exception) {
                    Log.w(TAG, "handle touch failed", e)
                    false
                }
            }
            setOnClickListener { runCatching { closePanel() } }
        }
        // 小白条颜色：亮底（白色/浅色预设）用灰，暗底用白——白底上白条看不见
        val handleBar = View(this).apply {
            background = roundBg(handleBarColor(), 2)
        }
        handleBarView = handleBar
        handleWrap.addView(handleBar, FrameLayout.LayoutParams(dip(40), dip(5), Gravity.CENTER))
        root.addView(handleWrap, matchParentParams().apply { height = dip(14); bottomMargin = dip(2) })

        // ① 「正在播放」（一代：12sp 居中，maxLines 2，8dp 圆角浅底，bottomMargin 8dp）。
        //    点它呼出音源菜单（一代没有音源入口，这里是 MINova 多音源功能的唯一挂载点）。
        val now = TextView(this).apply {
            text = "当前未播放"
            style(12f, FP_TEXT)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
            background = roundBg(FP_NOW_BG, 16)
            setPadding(dip(10), dip(8), dip(10), dip(8))
            isClickable = true
            contentDescription = "选择播放来源"
            setOnClickListener { showSourceMenu() }
            pressFeedback(0.97f)
        }
        nowPlaying = now
        // 液态玻璃下内容要粘在一起：子 View 间距全部压到 2dp（原 8dp 有明显空隙）
        root.addView(now, matchParentParams().apply { bottomMargin = dip(2) })

        // ①.5 播放来源 chips（问题 12）：收藏/历史/歌单在面板内直接切换，不必经音源菜单；
        //    歌单多时横向滚动。点 chip 只切可见列表，点列表行才播放（浏览不被强制切歌）。
        val chipsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isHorizontalFadingEdgeEnabled = true
            setFadingEdgeLength(dip(24))
            clipToPadding = false
        }
        val chipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dip(2), dip(2), dip(2), dip(2))
        }
        sourceChipsContainer = chipsRow
        chipsScroll.addView(chipsRow)
        rebuildSourceChips()
        root.addView(chipsScroll, matchParentParams().apply { topMargin = dip(4); bottomMargin = dip(2) })

        // ② 歌曲列表（一代：120dp 高、无分隔线、padding 4dp、10% 白底；行内容见 rebuildList）
        val listScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            background = roundBg(FP_LIST_BG, 14)
            setPadding(dip(4), dip(4), dip(4), dip(4))
        }
        listScrollView = listScroll
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listContainer = list
        listScroll.addView(list)
        // 140dp（原 120dp）：压缩行间距后多余空间给列表，可见条目更多
        root.addView(listScroll, matchParentParams().apply { height = dip(140) })

        // ③ 进度条（M3 波浪条：与 App 内控制台 TadpoleWaveSlider 同参数——24dp 高、
        //    振幅 0.5/波长 40/流速 26、4dp 圆头笔触 + 16% 平直轨道 + 末端主色圆点；
        //    拖拽 = 按下暂停刷新 / 拖动实时预览 / 抬起 seek，暂停中自动续播）
        // 波浪主色：底色与主题色对比不足（主题色/相近预设底）时改用当前文字色保证可见
        val waveColorNow = panelWaveColor()
        val wave = WaveProgressView(this).apply {
            waveColor = waveColorNow
            trackColor = alphaOf(waveColorNow, 16)
            onSeekStarted = { PlayerControlBridge.onSeekStarted?.invoke() }
            onSeekFinished = { onWaveSeekFinished(it) }
        }
        waveView = wave
        root.addView(wave, matchParentParams().apply { topMargin = dip(2); height = dip(24) })

        // ④ 时间行：已播（weight 1）· 循环 · 总时长（循环并入时间行，控制行腾给 上一首/播放/下一首）
        val timeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val curTime = TextView(this).apply { style(10f, FP_TEXT_SUB) }
        val totTime = TextView(this).apply {
            style(10f, FP_TEXT_SUB)
            gravity = Gravity.END
        }
        curTimeView = curTime
        totTimeView = totTime
        timeRow.addView(curTime, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        loopIconView = iconButton(dip(20), R.drawable.ic_notif_loop, FP_TEXT_SUB, "循环") { PlayerControlBridge.onToggleLoop?.invoke() }
        timeRow.addView(
            loopIconView,
            LinearLayout.LayoutParams(dip(20), dip(20)).apply { marginEnd = dip(8) }
        )
        timeRow.addView(totTime, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(timeRow, matchParentParams().apply { topMargin = dip(2) })

        // Space（2dp —— 按钮行与时间行贴紧）
        root.addView(View(this), matchParentParams().apply { height = dip(2) })

        // ⑤ 控制行：上一首 · 播放/暂停 · 下一首 合并为一行居中（用户要求同排）。
        //    三个键统一 40dp 触控区 + 8dp 内边距 = 图标视觉 24dp，播放键居中主视觉；
        //    播放/暂停图标由 refreshPanel 实时切换（ic_fl_play / ic_fl_pause）。
        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        prevIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_fl_prev)
            setColorFilter(FP_TEXT_SUB)
            contentDescription = "上一首"
            isClickable = true
            setOnClickListener { PlayerControlBridge.onPrev?.invoke() }
            pressFeedback(0.85f)
            setPadding(dip(8), dip(8), dip(8), dip(8))
        }
        playPauseView = ImageView(this).apply {
            setImageResource(if (FloatingPlayerState.isPlaying) R.drawable.ic_fl_pause else R.drawable.ic_fl_play)
            setColorFilter(FP_TEXT)
            contentDescription = if (FloatingPlayerState.isPlaying) "暂停" else "播放"
            isClickable = true
            setOnClickListener { PlayerControlBridge.onToggle?.invoke() }
            pressFeedback(0.85f)
            setPadding(dip(8), dip(8), dip(8), dip(8))
        }
        nextIconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_fl_next)
            setColorFilter(FP_TEXT_SUB)
            contentDescription = "下一首"
            isClickable = true
            setOnClickListener { PlayerControlBridge.onNext?.invoke() }
            pressFeedback(0.85f)
            setPadding(dip(8), dip(8), dip(8), dip(8))
        }
        btnRow.addView(prevIconView, LinearLayout.LayoutParams(dip(40), dip(40)))
        btnRow.addView(
            playPauseView,
            LinearLayout.LayoutParams(dip(40), dip(40)).apply { marginStart = dip(14); marginEnd = dip(14) }
        )
        btnRow.addView(nextIconView, LinearLayout.LayoutParams(dip(40), dip(40)))
        root.addView(btnRow)

        // 窗口参数：无焦点 + （S+）背后模糊；模糊半径经反射写入（编译器解析不了该字段）
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        }
        val lp = WindowManager.LayoutParams(
            dip(PANEL_W_DP), ViewGroup.LayoutParams.WRAP_CONTENT, windowType(), flags, PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        // 一代同款锚点偏移：面板以球为锚水平居中、垂直上提
        lp.x = blp.x - (dip(PANEL_W_DP) - dip(BALL_SIZE_DP)) / 2
        lp.y = blp.y - (dip(ANCHOR_PANEL_H_DP) - dip(BALL_SIZE_DP)) / 2 + dip(ANCHOR_OFFSET_DP)
        clampPanel(lp)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                lp.javaClass.getField("backgroundBlurRadius").setInt(lp, BLUR_RADIUS)
            } catch (e: Exception) {
                Log.w(TAG, "backgroundBlurRadius reflection failed", e)
            }
        }
        // 整个面板可拖动（空白区域；列表/按钮/进度条各自消费自己的手势）
        root.setOnTouchListener(WindowDragger(lp, pressScale = false, clampToScreen = false))
        // 小白条拖动器（参数就绪后创建）：拖动小白条 = 拖动面板，轻点 = 收起
        handleDrag = WindowDragger(lp, pressScale = false, clampToScreen = false) { closePanel() }
        // Bug 1 加固：任何子 View 若被写入了 WindowManager.LayoutParams（历史遗留路径），
        // 强制归位为 LinearLayout.LayoutParams（保留 margin），杜绝 measure 强转闪退
        for (i in 0 until root.childCount) {
            val child = root.getChildAt(i)
            val clp = child.layoutParams
            if (clp !is LinearLayout.LayoutParams) {
                val fixed = LinearLayout.LayoutParams(clp.width, clp.height)
                if (clp is ViewGroup.MarginLayoutParams) {
                    fixed.setMargins(clp.leftMargin, clp.topMargin, clp.rightMargin, clp.bottomMargin)
                }
                child.layoutParams = fixed
            }
        }
        return root to lp
    }

    /** 时间行小图标按钮（上一首/循环/下一首，20dp）。 */
    private fun iconButton(sizePx: Int, iconRes: Int, tint: Int, contentDesc: String, onClick: () -> Unit): ImageView =
        ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(tint)
            contentDescription = contentDesc
            isClickable = true
            setOnClickListener { onClick() }
            pressFeedback(0.85f)
        }

    /**
     * 一代同款真模糊：ViewRootImpl.createBackgroundBlurDrawable()（隐藏 API，经 HiddenApiBypass 豁免）。
     * 这是 SystemUI 自用的背景模糊 Drawable——实时模糊窗口背后的内容，任何开启模糊的 ROM 均有效。
     * 必须在窗口 attach（拿到 ViewRootImpl）之后调用。失败时保留原磨砂底色降级。
     */
    private fun attachRealBlur(panel: LinearLayout) {
        realBlurDrawable = null   // 每次开面板重置：本次 attach 失败时 updatePanelAlpha 走纯玻璃底
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        panel.post {
            runCatching {
                // 豁免全部隐藏 API 限制（"" 前缀 = 全通配）
                HiddenApiBypass.addHiddenApiExemptions("")
                val viewRootImpl = View::class.java
                    .getDeclaredMethod("getViewRootImpl")
                    .invoke(panel) ?: return@runCatching
                val vriClass = Class.forName("android.view.ViewRootImpl")
                val blurDrawable = vriClass
                    .getDeclaredMethod("createBackgroundBlurDrawable")
                    .invoke(viewRootImpl) as? android.graphics.drawable.Drawable
                    ?: return@runCatching
                // 模糊半径 35 + 圆角 28dp（与面板圆角统一，整体更圆润）
                blurDrawable.javaClass
                    .getMethod("setBlurRadius", Int::class.javaPrimitiveType)
                    .invoke(blurDrawable, 35)
                blurDrawable.javaClass
                    .getMethod("setCornerRadius", Float::class.javaPrimitiveType)
                    .invoke(blurDrawable, dipF(28f))
                // 模糊作底层，暗色玻璃底叠上层：面板圆角/完整覆盖
                // 在任何 ROM 下都成立（部分 ROM 的 BlurDrawable 不支持圆角或渲染不出填充）
                // scrim 色值/透明度与 updatePanelAlpha 完全同源：底色随设置、透明度按 panel_alpha 映射
                val scrimAlpha = (FloatingPlayerPrefs.getPanelAlpha(this) * 70 / 90).coerceIn(20, 100)
                val scrim = GradientDrawable().apply {
                    cornerRadius = dipF(24f)                         // 与 blurDrawable 圆角一致
                    setColor(alphaOf(themedBaseColor(), scrimAlpha)) // 玻璃底随「面板 / 弹窗背景色」
                }
                panel.background = LayerDrawable(arrayOf(blurDrawable, scrim))
                realBlurDrawable = blurDrawable   // 设置页改面板透明度时用它重建 scrim
                Log.i(TAG, "createBackgroundBlurDrawable attached")
            }.onFailure { Log.w(TAG, "attachRealBlur failed", it) }
        }
    }

    private fun clampPanel(lp: WindowManager.LayoutParams) {
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels
        val minX = dip(SCREEN_MARGIN_DP)
        val maxX = (sw - dip(PANEL_W_DP) - dip(SCREEN_MARGIN_DP)).coerceAtLeast(minX)
        lp.x = lp.x.coerceIn(minX, maxX)
        val minY = dip(SCREEN_MARGIN_DP)
        val maxY = (sh - dip(PANEL_EST_H_DP)).coerceAtLeast(minY)
        lp.y = lp.y.coerceIn(minY, maxY)
    }

    // ---------- 音源选择菜单（点「正在播放」呼出） ----------

    private fun dismissSourceMenu() {
        runCatching { menuView?.let { wm.removeView(it) } }
        menuView = null
        menuParams = null
    }

    /**
     * 音源选择菜单 —— MD3 NavigationDrawer 形态（经典 View 模拟：WindowManager overlay
     * 不能用 Compose ModalNavigationDrawer）：
     *   宽度 = 面板宽的 80%；挂在面板左缘、整块盖在面板上（不是从锚点弹出的 Popup）；
     *   入场 = translationX 从 -面板宽 → 0，250ms DecelerateInterpolator（左侧滑入）；
     *   每行 56dp：左侧 24dp 图标（队列=queue_music 收藏=favorite 历史=history 歌单=loop）
     *   + 14sp 文字；选中行 icon/文字 primary 色 + 底色 primary 12%（MD3 active 指示块）。
     *   外部点击（ACTION_OUTSIDE）关闭；歌单多时抽屉内滚动（高度封顶 = 面板高）。
     * 底色 = 设置页「面板 / 弹窗背景色」（0=暗色 0xFF1A1B21 / 1=白色 / 2=主题色），与面板同源。
     */
    private fun showSourceMenu() {
        if (menuView != null) { dismissSourceMenu(); return }
        val panel = panelView ?: return
        reloadSources()
        val loc = IntArray(2)
        panel.getLocationOnScreen(loc)

        // 底色与面板同源（themedBaseColor：旧档/色板/自定义/动态颜色一套令牌）
        val base = themedBaseColor()
        val menuBg = alphaOf(base, 96)
        val lightBg = lumOf(base) > 128
        // MD3：选中态 icon/文字用 primary（底色与 primary 对比不足时用 onPrimary 保证可读），active 指示块 12%
        val primary = FloatingPlayerState.primaryColor
        val selColor = if (base == primary || abs(lumOf(base) - lumOf(primary)) < 40) {
            FloatingPlayerState.onPrimaryColor
        } else {
            primary
        }
        val unselColor = if (lightBg) 0xE614161E.toInt() else FloatingPlayerState.onSurfaceColor

        // 音源图标：队列 / 收藏 / 历史播放 / 歌单（其余歌单一律 loop）
        fun sourceIcon(idx: Int): Int = when (idx) {
            0 -> R.drawable.ic_notif_queue_music
            1 -> R.drawable.ic_notif_favorite
            2 -> R.drawable.ic_notif_history
            else -> R.drawable.ic_notif_loop
        }

        val menuW = dip(PANEL_W_DP) * 8 / 10   // 宽度 = 面板宽的 80%
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dip(8), dip(8), dip(8), dip(8))
        }
        sources.forEachIndexed { idx, src ->
            val active = idx == selectedSource
            // MD3 抽屉行：高 56dp，24dp 图标 + 14sp 文字；选中行叠 primary 12% 圆角指示块
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                if (active) background = roundBg(alphaOf(selColor, 12), 28)
                setPadding(dip(16), 0, dip(16), 0)
                isClickable = true
                contentDescription = "切换到「" + src.name + "」"
                setOnClickListener {
                    selectedSource = idx
                    activeSourceName = src.name
                    dismissSourceMenu()
                    rebuildSourceChips()   // chips 与菜单选中态保持一致
                    rebuildList()   // 切换音源后立即刷新列表（不等 500ms 轮询）
                    markListFresh() // 同步指纹：避免下个 tick 因 selectedSource/来源名变化再重建一次
                    playFromSource(src)
                }
                pressFeedback(0.97f)
            }
            row.addView(
                ImageView(this).apply {
                    setImageResource(sourceIcon(idx))
                    setColorFilter(if (active) selColor else unselColor)
                },
                LinearLayout.LayoutParams(dip(24), dip(24))
            )
            row.addView(
                TextView(this).apply {
                    text = src.name
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(if (active) selColor else unselColor)
                    if (active) typeface = mediumTypeface
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dip(16) }
            )
            col.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dip(56)))
        }

        // 套一层 ScrollView：歌单多时抽屉超高可滚动；圆角背景放 scroll 上（clipToOutline 裁切）
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            background = GradientDrawable().apply { cornerRadius = dipF(16f); setColor(menuBg) }
        }
        scroll.addView(col)

        // 挂窗前先测量：高度封顶面板高，位置盖在面板左缘
        scroll.measure(
            View.MeasureSpec.makeMeasureSpec(menuW, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.UNSPECIFIED
        )
        val menuH = min(scroll.measuredHeight, panel.height.coerceAtLeast(dip(200)))

        val lp = WindowManager.LayoutParams(
            menuW, menuH,
            windowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = loc[0]
        lp.y = loc[1]
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            runCatching { lp.javaClass.getField("backgroundBlurRadius").setInt(lp, 48) }
        }
        scroll.setOnTouchListener { _, ev ->
            if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) dismissSourceMenu()
            false
        }

        if (!addWindow(scroll, lp)) return
        menuView = scroll
        menuParams = lp
        // MD3 抽屉入场：从面板左侧滑出（translationX -面板宽 → 0，250ms DecelerateInterpolator）
        scroll.translationX = -dip(PANEL_W_DP).toFloat()
        scroll.animate().translationX(0f).setDuration(250)
            .setInterpolator(DecelerateInterpolator(1.6f)).start()
    }

    /**
     * 切换音源：把整列写入 currentSourceList 后**必过桥**（onPlaySong）。
     * 之前「当前歌已在列内」时只弹 toast 不过桥 → VM 的 _playQueue 仍是旧列表，
     * 「下一首」跳回旧列表 = 乱跳。现在桥实现检测到队列命中会走 playSong(song, q)：
     * 只换队列不重排；同一首歌播放中时 playSong 内部直接 return（不会叠音/重头播）。
     */
    private fun playFromSource(src: Source) {
        activeSourceName = src.name
        FloatingPlayerState.currentSourceList = src.songs
        FloatingPlayerState.currentSong?.let {
            nowPlaying?.text = "正在播放: " + it.name + " - " + it.artist.ifBlank { "未知歌手" }
        }
        val current = FloatingPlayerState.currentSong
        val target = if (current != null && src.songs.any { it.id == current.id }) current else src.songs.firstOrNull()
        if (target == null) {
            android.widget.Toast.makeText(this, "「" + src.name + "」还没有歌曲", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        PlayerControlBridge.onPlaySong?.invoke(target)   // 队列命中 → playSong(song, q)：换队不重排
        android.widget.Toast.makeText(this, "正在从「" + src.name + "」播放", android.widget.Toast.LENGTH_SHORT).show()
    }

    /**
     * 播放来源 chips（面板内直接切换 收藏/历史/歌单，不必经音源菜单）：
     * 选中 chip = 主题色 16% 底 + 主题色字（底色与主题色对比不足时用 onPrimary），
     * 未选中 = 「正在播放」同款浅底 + 次文字色。点 chip 只切换可见列表，
     * 点列表行才真正播放（浏览历史/收藏不被强制切歌）。
     */
    private fun rebuildSourceChips() {
        val container = sourceChipsContainer ?: return
        container.removeAllViews()
        val base = themedBaseColor()
        val primary = FloatingPlayerState.primaryColor
        val selColor = if (base == primary || abs(lumOf(base) - lumOf(primary)) < 40) {
            FloatingPlayerState.onPrimaryColor
        } else {
            primary
        }
        sources.forEachIndexed { idx, src ->
            val active = idx == selectedSource
            val chip = TextView(this).apply {
                text = src.name
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                setTextColor(if (active) selColor else FP_TEXT_SUB)
                includeFontPadding = false
                typeface = if (active) mediumTypeface else Typeface.DEFAULT
                background = roundBg(if (active) alphaOf(selColor, 16) else FP_NOW_BG, 14)
                setPadding(dip(10), dip(4), dip(10), dip(4))
                isClickable = true
                contentDescription = "切换播放来源：" + src.name
                setOnClickListener {
                    if (selectedSource != idx) {
                        selectedSource = idx
                        activeSourceName = src.name
                        rebuildSourceChips()
                        rebuildList()
                        markListFresh()
                    }
                }
            }
            container.addView(
                chip,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dip(6) }
            )
        }
    }

    // ---------- 面板内容 ----------

    /**
     * 重建歌曲列表（一代样式）：ArrayAdapter 单行观感的纯文本行「歌名 - 歌手」，
     * 无高亮底色、无收藏心、无封面缩略图、无入场动画；点行 → playFromPanel 并立即
     * 刷新「正在播放」文案（一代同款）。超过 50 首只显示前 50 首；
     * App 尚未播过歌（所有音源为空）时显示引导提示、无行可点。
     */
    private fun rebuildList() {
        val container = listContainer ?: return
        container.removeAllViews()
        val fullList = sources.getOrNull(selectedSource)?.songs.orEmpty()
        val songs = fullList.take(MAX_LIST_ROWS)
        if (sources.all { it.songs.isEmpty() }) {
            container.addView(
                label("请先在应用内播放一首歌", 12f, FP_TEXT_SUB).apply {
                    gravity = Gravity.CENTER
                    setPadding(dip(8), dip(24), dip(8), dip(24))
                }
            )
            lastSongIdShown = FloatingPlayerState.currentSong?.id
            return
        }
        if (songs.isEmpty()) {
            container.addView(
                label("这个来源还没有歌曲", 12f, FP_TEXT_SUB).apply {
                    setPadding(dip(8), dip(12), dip(8), dip(12))
                }
            )
            lastSongIdShown = FloatingPlayerState.currentSong?.id
            return
        }
        songs.forEach { song ->
            // 行布局：[封面 40dp] [歌名 + 歌手 纵向 weight1] [收藏心（如已收藏）]
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dip(4), dip(5), dip(4), dip(5))
                isClickable = true
                // 一代同款：点列表 → playMusic(entry) → 立即更新「正在播放」文本
                setOnClickListener {
                    playFromPanel(song)
                    nowPlaying?.text = "正在播放: " + song.name + " - " + song.artist.ifBlank { "未知歌手" }
                }
            }
            // 按压反馈：按下 alpha 0.6，松开恢复（等价一代 ListView 的原生按压态）
            row.setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> v.alpha = 0.6f
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.animate().alpha(1f).setDuration(120).start()
                }
                false
            }
            // 封面缩略图 40dp：圆角占位底 → 后台线程加载（loadListCover），回来后按 tag 校验再上屏
            val cover = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = roundBg(0x1A14161E, 8)   // 占位底（10% 深色，亮底面板也压得住）
                outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
                clipToOutline = true
            }
            row.addView(cover, LinearLayout.LayoutParams(dip(40), dip(40)))
            val nameView = TextView(this).apply {
                text = song.name
                // 问题 10：对齐 App 歌单/收藏列表——歌名加粗（App 行 17sp Bold，悬浮窗等比 13sp medium）
                style(13f, FP_TEXT, medium = true, singleLine = true)
            }
            val artistView = TextView(this).apply {
                text = song.artist.ifBlank { "未知歌手" }
                style(10.5f, FP_TEXT_SUB, singleLine = true)
            }
            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(nameView, matchParentParams())
                addView(artistView, matchParentParams())
            }
            row.addView(
                textCol,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dip(8) }
            )
            if (FloatingPlayerState.favoriteIds.contains(song.id)) {
                val heart = ImageView(this).apply {
                    setImageResource(R.drawable.ic_notif_favorite)
                    setColorFilter(FloatingPlayerState.primaryColor)
                }
                row.addView(
                    heart,
                    LinearLayout.LayoutParams(dip(14), dip(14)).apply { marginStart = dip(6) }
                )
            }
            loadListCover(cover, song)
            container.addView(row, matchParentParams())
        }

        // 超过上限时给个低调的截断提示
        if (fullList.size > songs.size) {
            container.addView(
                label("仅显示前 $MAX_LIST_ROWS 首", 10.5f, FP_TEXT_SUB).apply {
                    gravity = Gravity.CENTER
                    setPadding(dip(8), dip(2), dip(8), dip(4))
                }
            )
        }
        lastSongIdShown = FloatingPlayerState.currentSong?.id
    }

    // ── 列表封面加载（问题 1）：内存 LruCache → 磁盘缓存（fp_covers/<md5(songId)>.png）→ 受限并发下载 ──

    /**
     * 行封面加载：先查 CoverCache（内存命中直接上屏，列表秒显）；
     * 未命中进后台线程——先查磁盘缓存（键 = song.id 的 MD5，重启后二次打开不再全量走网络），
     * 再走 3 线程受限池下载；主线程回填时用 tag 校验「行还没被复用到别的歌」再 setImageBitmap。
     */
    private fun loadListCover(cover: ImageView, song: Song) {
        val url = song.picUrl
        cover.tag = url
        if (url.isBlank()) return
        CoverCache.get(url, song.id) { bitmap ->
            if (bitmap != null && cover.tag == url) cover.setImageBitmap(bitmap)
        }
    }

    /**
     * 选歌（首点 bug 修复）：
     * 把当前选中源的整列写入 FloatingPlayerState.currentSourceList 后**必过桥**（onPlaySong）。
     * 关键：列表拿不到（音源越界）时也兜底传 listOf(song) —— 保证桥实现永远拿到
     * 非空队列走 playSong(song, q)，绝不退回 playSong(song) 无队列路径
     * （无队列时 VM 的自动收编会拿搜索结果——可能为空——换掉队列，首点直接「没有找到歌源」）。
     */
    private fun playFromPanel(song: Song) {
        val songs = sources.getOrNull(selectedSource)?.songs.orEmpty().ifEmpty { listOf(song) }
        FloatingPlayerState.currentSourceList = songs
        PlayerControlBridge.onPlaySong?.invoke(song)
    }

    /** 波浪条拖完：seek 到目标位置；暂停中拖完自动续播（一代行为）。 */
    private fun onWaveSeekFinished(fraction: Float) {
        val duration = FloatingPlayerState.durationMs
        if (duration <= 0) return
        PlayerControlBridge.onSeekFinished?.invoke((duration * fraction).toLong())
        if (!FloatingPlayerState.isPlaying) PlayerControlBridge.onToggle?.invoke()
    }

    // ---------- 面板刷新 ----------

    private val uiTick = object : Runnable {
        override fun run() {
            if (panelOpen) refreshPanel(force = false)
            mainHandler.postDelayed(this, UI_TICK_MS)
        }
    }

    /**
     * 面板轻量刷新。列表**内容**指纹（真实 id 序列、选中源、来源名）变化时才重建歌曲列表
     * （先 reloadSources 从 FloatingPlayerState + 歌单重读，再 rebuildList）；
     * 只有当前歌变化时不整表重建（一代列表无高亮，不必动），只刷新文本。
     * 其余只改文本，避免打断滚动。
     */
    private fun refreshPanel(force: Boolean) {
        val st = FloatingPlayerState
        val song = st.currentSong

        val fp = sourcesFingerprint()
        if (force || fp != lastFingerprint) {
            val contentChanged = force || fp.substringBefore("\u0001") != lastFingerprint.substringBefore("\u0001")
            lastFingerprint = fp
            lastSongIdShown = song?.id
            if (contentChanged) {
                // 稳定性：强刷/内容变化 → 先重读音源（FloatingPlayerState + 歌单），再重建列表与 chips
                reloadSources()
                rebuildList()
                rebuildSourceChips()
            }
        }
        if (force) lastPlaylistFp = playlistFingerprint()

        // 歌单慢轮询（0.2Hz）：App 内增删歌单/歌曲也能在本轮被拉齐（JSON 解析有成本，不进每跳指纹）
        if (++slowPollCount % 10 == 0) {
            val pfp = playlistFingerprint()
            if (pfp != lastPlaylistFp) {
                lastPlaylistFp = pfp
                reloadSources()
                rebuildList()
                rebuildSourceChips()
                markListFresh()
            }
        }

        if (song != null) {
            setTextIfChanged(nowPlaying, "正在播放: " + song.name + " - " + song.artist.ifBlank { "未知歌手" })
        } else {
            setTextIfChanged(nowPlaying, "当前未播放")
        }

        val duration = if (st.durationMs > 0) st.durationMs else song?.duration ?: 0
        setTextIfChanged(curTimeView, fmt(st.positionMs))
        setTextIfChanged(totTimeView, fmt(duration))
        waveView?.setProgress(if (duration > 0) st.positionMs.toFloat() / duration else 0f)
        // 播放/暂停图标同步（原「播放/暂停」文字按钮 → ImageView 图标）
        playPauseView?.let {
            it.setImageResource(if (st.isPlaying) R.drawable.ic_fl_pause else R.drawable.ic_fl_play)
            it.contentDescription = if (st.isPlaying) "暂停" else "播放"
        }
    }
}

/* ═══════════════════════════════════════════════════════════════════════
 * GifBallView —— GIF 悬浮球视图（顶层类：悬浮窗服务与设置页预览共用）
 *
 * android.graphics.Movie 逐帧播放（项目无 coil-gif 依赖，Movie 全版本可用）。
 * postInvalidateOnAnimation 驱动下一帧；按 view 尺寸居中缩放绘制；imageAlpha 生效
 * （防烧屏映射不变）。visualScale：悬浮窗内用默认 0.85f（与静态图标同视觉尺寸）；
 * 设置页预览（FPBallPreview 经 AndroidView 实例化）传 1f 撑满预览盒。
 * ═══════════════════════════════════════════════════════════════════════ */
@Suppress("DEPRECATION")
class GifBallView(
    context: Context,
    private val movie: android.graphics.Movie,
    visualScale: Float = 0.85f
) : ImageView(context) {

    private val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    private var startedAt = 0L

    init {
        scaleX = visualScale
        scaleY = visualScale
    }

    override fun onDraw(canvas: Canvas) {
        val vw = width.toFloat()
        val vh = height.toFloat()
        val mw = movie.width().toFloat()
        val mh = movie.height().toFloat()
        if (vw <= 0f || vh <= 0f || mw <= 0f || mh <= 0f) return
        if (startedAt == 0L) startedAt = android.os.SystemClock.uptimeMillis()
        val dur = if (movie.duration() > 0) movie.duration() else 1000
        movie.setTime(((android.os.SystemClock.uptimeMillis() - startedAt) % dur).toInt())
        paint.alpha = imageAlpha
        val s = min(vw / mw, vh / mh)
        canvas.save()
        canvas.translate((vw - mw * s) / 2f, (vh - mh * s) / 2f)
        canvas.scale(s, s)
        movie.draw(canvas, 0f, 0f, paint)
        canvas.restore()
        postInvalidateOnAnimation()
    }

    override fun onDetachedFromWindow() {
        startedAt = 0L
        super.onDetachedFromWindow()
    }
}

/**
 * 解码悬浮球 GIF Movie（设置页预览 FPBallPreview 用，判定与悬浮窗 createBallIconView 同一套）：
 * uriStr 非空 → 读自定义图标字节流（GIF 头校验）；为空 → 读内置默认 GIF（res/raw/ball_default.gif）。
 * 非 GIF / 打开失败 / 解析失败 / 尺寸非法返回 null，由调用方回落静态图。
 */
@Suppress("DEPRECATION")
internal fun fpBallGifMovie(context: Context, uriStr: String?): android.graphics.Movie? =
    runCatching {
        val bytes = if (uriStr.isNullOrBlank()) {
            context.resources.openRawResource(R.raw.ball_default).use { it.readBytes() }
        } else {
            context.contentResolver.openInputStream(android.net.Uri.parse(uriStr))?.use { it.readBytes() }
        }
        if (bytes != null && bytes.size >= 3 &&
            bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()
        ) {
            android.graphics.Movie.decodeByteArray(bytes, 0, bytes.size)
                ?.takeIf { it.width() > 0 && it.height() > 0 }
        } else {
            null
        }
    }.getOrNull()

/* ═══════════════════════════════════════════════════════════════════════
 * FloatingPlayerSettingsSheet —— 悬浮窗设置页（Compose）
 *
 * 从 MainActivity 设置页「悬浮窗」SegClick 进入（showFloatPlayer = true）。
 * 1.3.7 视觉重构：
 *   ① 顶部实时预览（FPPanelPreview）——壁纸背景上放悬浮窗「完整复刻体」：
 *      小白条 + 歌名 + 静态波浪进度 + 播放圆钮 + 收起态悬浮球（FPBallPreview），
 *      底色 / 透明度 / 图标改动实时反映；
 *   ② 设置项改为 MD3 分离式列表（FPSettingsItem）：每项独立 12dp 圆角卡片、
 *      项与项之间 8dp 间距、左侧 40dp 居中图标 + 右侧控件（Switch / Slider / 色卡）；
 *   ③ 背景色改为 MD3 色板弹窗（FPColorPickerDialog）：16 预设色（白/灰/黑在前）+
 *      自定义（FPCustomColorDialog 内建调色器）+ 动态颜色（跟随桌面壁纸主色）+ 恢复默认，
 *      选中色块描边 + 对勾，弹窗关闭后色值生效；
 *   ④ 开关行 Switch 旋钮内带状态图标（✓/✗，与其他页面 LiquidSwitch 一致），无左侧悬浮图标；
 *   ⑤ 所有调整写入 SharedPreferences，由 FloatingPlayerService 的
 *      OnSharedPreferenceChangeListener 实时应用到悬浮窗——改完立刻可见。
 * ═══════════════════════════════════════════════════════════════════════ */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingPlayerSettingsSheet(
    backdrop: Backdrop? = null,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var fpEnabled by remember { mutableStateOf(FloatingPlayerPrefs.isEnabled(ctx)) }
    var needOverlayPerm by remember { mutableStateOf(false) }
    var ballAlpha by remember { mutableIntStateOf(FloatingPlayerPrefs.getBallAlpha(ctx)) }
    var panelAlpha by remember { mutableIntStateOf(FloatingPlayerPrefs.getPanelAlpha(ctx)) }
    var menuBg by remember { mutableIntStateOf(FloatingPlayerPrefs.getMenuBgColor(ctx)) }
    var customColor by remember { mutableIntStateOf(FloatingPlayerPrefs.getCustomBgColor(ctx)) }
    var showColorDialog by remember { mutableStateOf(false) }
    var iconUri by remember { mutableStateOf(FloatingPlayerPrefs.getBallIconUri(ctx)) }
    // 壁纸主色（动态颜色令牌 300 的样块色，与 FloatingPlayerService.dynamicWallpaperColor 同源）
    val wallpaperColor = remember {
        runCatching {
            android.app.WallpaperManager.getInstance(ctx)
                .getWallpaperColors(android.app.WallpaperManager.FLAG_SYSTEM)
                ?.primaryColor?.toArgb() ?: 0
        }.getOrDefault(0)
    }

    // 预览「实时」驱动：每秒 tick 一次，让复刻体重读 FloatingPlayerState（歌名/进度/播放态）
    var previewTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            previewTick++
        }
    }

    // 启用开关（合并自原设置页独立 SegSwitch）：权限不足 → 提示并跳转「显示在其他应用上层」
    val applyEnabled: (Boolean) -> Unit = { on ->
        if (on) {
            if (FloatingLyricsState.canOverlay(ctx)) {
                fpEnabled = true
                FloatingPlayerPrefs.setEnabled(ctx, true)
                FloatingPlayerService.start(ctx)
            } else {
                fpEnabled = false
                FloatingPlayerPrefs.setEnabled(ctx, false)
                needOverlayPerm = true
                runCatching {
                    ctx.startActivity(
                        android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:" + ctx.packageName)
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        } else {
            fpEnabled = false
            FloatingPlayerPrefs.setEnabled(ctx, false)
            FloatingPlayerService.stop(ctx)
        }
    }

    // 系统图片选择器（GetContent = ACTION_GET_CONTENT image/*，无需存储权限）；
    // 拿到 URI 后尽量持久化读权限，失败不影响（进程存活期内授权仍有效，失效时回落应用图标）。
    val pickIcon = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            iconUri = uri.toString()
            FloatingPlayerPrefs.setBallIconUri(ctx, uri.toString())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(top = 2.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ── 顶部实时预览（第一位）：壁纸背景 + 与 buildPanel 同参数的 1:1 面板复刻体 ──
            FPPanelPreview(
                panelAlpha = panelAlpha,
                menuBg = menuBg,
                customColor = customColor,
                wallpaperColor = wallpaperColor,
                tick = previewTick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // ── 标题 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 20.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "悬浮窗",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text("设置", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // ── 悬浮球图标（问题 3：紧跟预览放置，选完立即更新预览；预览无背景，仅圆角裁切图标）──
            FPBallIconCard(
                iconUri = iconUri,
                ballAlpha = ballAlpha,
                onPick = { pickIcon.launch("image/*") },
                onReset = {
                    iconUri = null
                    FloatingPlayerPrefs.setBallIconUri(ctx, null)
                },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            // ── 启用（无左侧悬浮图标；Switch 旋钮内 ✓/✗ 图标，与其他页面 LiquidSwitch 一致）──
            FPSettingsItem(
                icon = null,
                title = "启用悬浮窗",
                summary = "半透明悬浮球，点开即控制播放",
                onClick = { applyEnabled(!fpEnabled) },
                trailing = {
                    Switch(
                        checked = fpEnabled,
                        onCheckedChange = applyEnabled,
                        thumbContent = {
                            Icon(
                                imageVector = if (fpEnabled) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedIconColor = MaterialTheme.colorScheme.primary,
                            uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    )
                }
            )
            if (needOverlayPerm) {
                Text(
                    "需要「显示在其他应用上层」权限，已为你打开系统设置；授权后回到这里再打开开关",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 30.dp)
                )
            }

            // ── 透明度（两个独立滑杆卡片，改完实时生效）──
            FPSliderItem(
                icon = Icons.Rounded.Opacity,
                title = "悬浮球透明度",
                value = ballAlpha, range = 20..100,
                onChange = { ballAlpha = it; FloatingPlayerPrefs.setBallAlpha(ctx, it) }
            )
            FPSliderItem(
                icon = Icons.Rounded.Layers,
                title = "面板透明度",
                value = panelAlpha, range = 50..100,
                onChange = { panelAlpha = it; FloatingPlayerPrefs.setPanelAlpha(ctx, it) }
            )

            // ── 面板 / 弹窗背景色：点击行弹出色板弹窗（16 预设 + 自定义 + 动态 + 恢复默认）──
            FPSettingsItem(
                icon = Icons.Rounded.Palette,
                title = "面板 / 弹窗背景色",
                summary = fpColorLabel(menuBg, customColor),
                onClick = { showColorDialog = true },
                trailing = {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .border(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(fpPanelBaseColor(menuBg, customColor, wallpaperColor)))
                    )
                }
            )

            // ── 说明 ──
            Text(
                "所有调整实时生效：透明度、颜色、图标改完立即应用到悬浮窗，无需重开面板。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 30.dp, vertical = 4.dp)
            )
        }
    }

    if (showColorDialog) {
        FPColorPickerDialog(
            current = menuBg,
            customColor = customColor,
            wallpaperColor = wallpaperColor,
            onCustomPicked = { customColor = it },
            onSelect = { token ->
                // 问题 2：弹窗关闭后色值生效——确定/恢复默认才写 prefs（服务监听器实时应用到悬浮窗）
                menuBg = token
                if (token == 200) FloatingPlayerPrefs.setCustomBgColor(ctx, customColor)
                FloatingPlayerPrefs.setMenuBgColor(ctx, token)
                showColorDialog = false
            },
            onDismiss = { showColorDialog = false }
        )
    }
}

/**
 * MD3 分离式设置行：独立 12dp 圆角卡片（无横线分隔），左侧 40dp 居中图标 + 标题/描述 + 右侧控件。
 * （替换旧的 FPOptionCard 分组卡 + FPSwitchRow；状态图标 ✓/✗ 由 trailing 传入）
 */
@Composable
private fun FPSettingsItem(
    icon: ImageVector? = null,
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 图标固定 40dp 盒子内居中（问题 5）；icon = null 时整块不占位（问题 4：开关行无左侧悬浮图标）
            if (icon != null) {
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        icon, null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!summary.isNullOrBlank()) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/** MD3 滑杆行（独立卡片，无横线分隔）：40dp 居中图标 + 标题 + 右侧数值 + 5% 一格刻度滑杆。 */
@Composable
private fun FPSliderItem(
    icon: ImageVector,
    title: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(
                    icon, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                "$value%",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        // steps：5% 一格的刻度点（M3 轨道画出刻度点，拖动吸附到 5 的倍数）
        Slider(
            value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = { onChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = ((range.last - range.first) / 5) - 1,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp)
        )
        Row(modifier = Modifier.fillMaxWidth().padding(start = 52.dp, end = 4.dp)) {
            Text(
                "${range.first}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${range.last}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 悬浮球图标卡片（问题 3：紧贴顶部预览放置，选完立即更新预览）：
 * 左侧 = 收起态悬浮球实时预览（FPBallPreview），**无背景**（只保留 16dp 圆角裁切 +
 * 图标本身，不再垫底色色块），图标盒内居中；右侧 = 选择/恢复默认两个操作。
 */
@Composable
private fun FPBallIconCard(
    iconUri: String?,
    ballAlpha: Int,
    onPick: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 预览盒：无背景、无边框描边，仅 16dp 圆角裁切（与悬浮窗面板圆角一致），
            // 图标撑满预览区域（64dp，问题 3）
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                FPBallPreview(iconUri = iconUri, ballAlpha = ballAlpha, size = 64.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "悬浮球图标",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    if (iconUri != null) "已设置自定义图标" else "当前使用默认图标",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onPick,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("选择图标", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(4.dp))
                    TextButton(
                        onClick = onReset,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("恢复默认", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * 「面板 / 弹窗背景色」色板弹窗（问题 2：聚拢成 MD3 弹窗，不再平铺在设置页）：
 * 16 个预设色圆形色块（白/灰/黑三个主要色放最前，4 列 × 4 行）+「自定义」（内建调色器）
 * +「动态颜色」（跟随壁纸）+「恢复默认」按钮；选中色块 primary 描边 + 对勾；
 * 点「确定 / 恢复默认」关闭弹窗后色值才生效（写入 prefs，服务监听器实时应用）。
 */
@Composable
private fun FPColorPickerDialog(
    current: Int,
    customColor: Int,
    wallpaperColor: Int,
    onCustomPicked: (Int) -> Unit,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var picked by remember(current) { mutableIntStateOf(current) }
    var showCustom by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "面板 / 弹窗背景色",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // 16 预设（白/灰/黑在前）：4 列 × 4 行；token = 下标 + 100
                FP_PRESET_COLORS.indices.toList().chunked(4).forEach { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowIdx.forEach { i ->
                            val token = 100 + i
                            FPDialogSwatch(
                                color = Color(FP_PRESET_COLORS[i]),
                                selected = picked == token || (picked == 0 && i == 2),
                                onSelect = { picked = token }
                            )
                        }
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                // 「自定义」（内建调色器）与「动态颜色」（跟随壁纸）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FPDialogSwatch(
                        color = Color(customColor),
                        selected = picked == 200,
                        badge = Icons.Rounded.Colorize,
                        onSelect = { showCustom = true }
                    )
                    FPDialogSwatch(
                        color = Color(if (wallpaperColor != 0) wallpaperColor else FloatingPlayerState.primaryColor),
                        selected = picked == 300,
                        badge = Icons.Rounded.Wallpaper,
                        onSelect = { picked = 300 }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onSelect(0) }) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("恢复默认")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(onClick = { onSelect(picked) }) { Text("确定") }
                }
            }
        }
    }
    if (showCustom) {
        FPCustomColorDialog(
            initial = customColor,
            onConfirm = { argb ->
                onCustomPicked(argb)
                picked = 200
                showCustom = false
            },
            onDismiss = { showCustom = false }
        )
    }
}

/** 色板弹窗色块：40dp 圆形，选中态 primary 外圈描边 + 中心对勾；badge 用于「自定义/动态」标识。 */
@Composable
private fun FPDialogSwatch(
    color: Color,
    selected: Boolean,
    badge: ImageVector? = null,
    onSelect: () -> Unit
) {
    val ringColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "fpDialogRing"
    )
    val checkScale by animateFloatAsState(
        if (selected) 1f else 0f,
        label = "fpDialogCheck"
    )
    val onColor = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(
        modifier = Modifier
            .size(40.dp)
            .border(2.dp, ringColor, CircleShape)
            .border(
                1.dp,
                if (!selected && color.luminance() > 0.92f) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
                CircleShape
            )
            .padding(3.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onSelect),
        contentAlignment = Alignment.Center
    ) {
        if (badge != null && !selected) {
            Icon(
                badge, null,
                tint = onColor.copy(alpha = 0.9f),
                modifier = Modifier.size(15.dp)
            )
        }
        Icon(
            Icons.Rounded.Check, null,
            tint = onColor,
            modifier = Modifier
                .size(16.dp)
                .scale(checkScale)
        )
    }
}

/** 「自定义」内建调色器（系统无公共颜色选择器 API）：RGB 三通道滑杆 + 实时预览 + 十六进制值。 */
@Composable
private fun FPCustomColorDialog(
    initial: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var r by remember { mutableIntStateOf((initial shr 16) and 0xFF) }
    var g by remember { mutableIntStateOf((initial shr 8) and 0xFF) }
    var b by remember { mutableIntStateOf(initial and 0xFF) }
    val picked = Color(r / 255f, g / 255f, b / 255f)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "自定义颜色",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(picked),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "#%02X%02X%02X".format(r, g, b),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (picked.luminance() > 0.5f) Color.Black else Color.White
                    )
                }
                FPChannelSlider("红", r, Color(0xFFF44336)) { r = it }
                FPChannelSlider("绿", g, Color(0xFF4CAF50)) { g = it }
                FPChannelSlider("蓝", b, Color(0xFF2196F3)) { b = it }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(onClick = {
                        // 0xFF000000 超 Int 上限的坑：用移位拼 ARGB，不写 8 位 hex
                        onConfirm((255 shl 24) or (r shl 16) or (g shl 8) or b)
                    }) { Text("确定") }
                }
            }
        }
    }
}

@Composable
private fun FPChannelSlider(
    label: String,
    value: Int,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            modifier = Modifier.width(24.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.weight(1f)
        )
        Text(
            "$value",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
    }
}

/**
 * 顶部实时预览（悬浮窗 1:1 复刻体，问题 7）：与 FloatingPlayerService.buildPanel() 同参数渲染——
 * 280dp 宽 / 28dp 圆角 / 内边距 14·8·14 / 小白条 40×5（亮底灰·暗底白）/「正在播放」胶囊
 * （16dp 圆角、10·8 内边距）/ 播放来源 chips / 140dp 歌曲列表（封面+歌名+歌手+收藏心）/
 * 波浪进度条 / 时间行（已播·循环·总时长）/ 控制行（上一首·播放暂停·下一首，与实机一致）。
 * 底色 = 当前「面板/弹窗背景色」+ 面板透明度；文字色按底色亮度自动换深浅；
 * 歌名/进度/播放态每秒跟随真实播放（tick 驱动重组）。
 */
@Composable
private fun FPPanelPreview(
    panelAlpha: Int,
    menuBg: Int,
    customColor: Int,
    wallpaperColor: Int,
    tick: Int,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    // 壁纸：系统桌面壁纸位图（第三方读不到时用主题渐变兜底，不影响预览其余部分）
    val wallpaperBitmap = remember {
        runCatching {
            android.app.WallpaperManager.getInstance(ctx).fastDrawable
                as? android.graphics.drawable.BitmapDrawable
        }.getOrNull()?.bitmap
    }
    // tick 每秒自增驱动重组 → 重新读取下方 FloatingPlayerState（普通字段，非快照状态）

    val st = FloatingPlayerState
    val song = st.currentSong
    val title = song?.let { "正在播放: " + it.name + " - " + it.artist.ifBlank { "未知歌手" } } ?: "当前未播放"
    val duration = if (st.durationMs > 0) st.durationMs else song?.duration ?: 0L
    val frac = if (duration > 0) (st.positionMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val isPlaying = st.isPlaying

    // 底色解析（与 FloatingPlayerService.themedBaseColor 同一套令牌）
    // 注意：8 位 hex 超 0x7FFFFFFF 会变 Long，必须 .toInt()（fpPanelBaseColor 内已处理）
    val baseArgb = fpPanelBaseColor(menuBg, customColor, wallpaperColor)
    // 文字/浅底按底色亮度切换（与 updatePanelTextColor 同一公式）
    val lum = ((baseArgb shr 16 and 0xFF) * 299 + (baseArgb shr 8 and 0xFF) * 587 + (baseArgb and 0xFF) * 114) / 1000
    val onPanel = if (lum > 128) Color(0xFF17181D) else Color(0xFFF0F0F8)
    val onPanelSub = if (lum > 128) Color(0xFF17181D).copy(alpha = 0.62f) else Color(0xFFF0F0F8).copy(alpha = 0.6f)
    val chipBg = if (lum > 128) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.15f)
    val listBg = if (lum > 128) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.10f)
    val handleColor = if (lum > 128) Color(0xFF6B6D78) else Color.White
    // 波浪/chips 主色与 panelWaveColor 同规则：底色与主题色对比不足时改用文字色
    val primaryArgb = st.primaryColor
    val primaryLum = ((primaryArgb shr 16 and 0xFF) * 299 + (primaryArgb shr 8 and 0xFF) * 587 + (primaryArgb and 0xFF) * 114) / 1000
    val accentColor = if (baseArgb == primaryArgb || abs(lum - primaryLum) < 40) onPanel else Color(primaryArgb)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "实时预览",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(352.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            // 壁纸背景（让用户看到半透明面板的实际效果）
            if (wallpaperBitmap != null) {
                Image(
                    bitmap = wallpaperBitmap.asImageBitmap(),
                    contentDescription = "桌面壁纸",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.18f))
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                )
                            )
                        )
                )
            }
            // ── 悬浮窗复刻体（与 buildPanel 同参数）──
            FPPanelReplica(
                baseColor = Color(baseArgb),
                panelAlpha = panelAlpha,
                onPanel = onPanel,
                onPanelSub = onPanelSub,
                chipBg = chipBg,
                listBg = listBg,
                handleColor = handleColor,
                accentColor = accentColor,
                title = title,
                frac = frac,
                isPlaying = isPlaying,
                curMs = st.positionMs,
                totMs = duration
            )
        }
    }
}

/** 预览面板复刻体：控件/尺寸/配色与 FloatingPlayerService.buildPanel() 一一对应。 */
@Composable
private fun FPPanelReplica(
    baseColor: Color,
    panelAlpha: Int,
    onPanel: Color,
    onPanelSub: Color,
    chipBg: Color,
    listBg: Color,
    handleColor: Color,
    accentColor: Color,
    title: String,
    frac: Float,
    isPlaying: Boolean,
    curMs: Long,
    totMs: Long
) {
    Column(
        modifier = Modifier
            .width(280.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(baseColor.copy(alpha = (panelAlpha / 100f).coerceIn(0.2f, 1f)))
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp)
    ) {
        // ⓪ 小白条（handleWrap 14dp + 40×5 圆角条 + 2dp 下边距）
        Box(modifier = Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(2.5.dp))
                    .background(handleColor)
            )
        }
        Spacer(Modifier.height(2.dp))
        // ① 「正在播放」胶囊（16dp 圆角、10/8 内边距、2dp 下边距，12sp 居中——与 buildPanel 同圆润度）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(chipBg)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                title,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                color = onPanel,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        // ①.5 播放来源 chips（topMargin 4 / 容器 padding 2 / chip 10·4 内边距 / 圆角 14 / 间距 6）
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FPReplicaChip("当前队列", true, accentColor, chipBg, onPanelSub)
            FPReplicaChip("收藏", false, accentColor, chipBg, onPanelSub)
            FPReplicaChip("历史播放", false, accentColor, chipBg, onPanelSub)
        }
        Spacer(Modifier.height(2.dp))
        // ② 歌曲列表（140dp、14dp 圆角、10%/6% 浅底、4dp 内边距、行 = 封面 40 + 文字 + 收藏心）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(listBg)
                .padding(4.dp)
        ) {
            val src = FloatingPlayerState.currentSourceList
                .ifEmpty { FloatingPlayerState.queue }
                .take(3)
            if (src.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("请先在应用内播放一首歌", fontSize = 12.sp, color = onPanelSub)
                }
            } else {
                src.forEach { s ->
                    FPReplicaListRow(
                        song = s,
                        isFav = FloatingPlayerState.favoriteIds.contains(s.id),
                        onPanel = onPanel,
                        onPanelSub = onPanelSub,
                        accentColor = accentColor
                    )
                }
            }
        }
        // ③ 波浪进度条（topMargin 2、高 10：4dp 波浪实色 + 14% 轨道）
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor.copy(alpha = 0.14f))
            )
            if (frac > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor)
                )
            }
        }
        // ④ 时间行（topMargin 2：已播 weight1 · 循环 · 总时长——循环并入时间行，与 buildPanel 一致）
        Spacer(Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(fmtMs(curMs), fontSize = 10.sp, color = onPanelSub, modifier = Modifier.weight(1f))
            Image(
                painter = painterResource(R.drawable.ic_notif_loop),
                contentDescription = null,
                colorFilter = ColorFilter.tint(onPanelSub),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(fmtMs(totMs), fontSize = 10.sp, color = onPanelSub)
        }
        Spacer(Modifier.height(2.dp))
        // ⑤ 控制行：上一首 · 播放/暂停 · 下一首 同排居中（与 buildPanel 一致：40dp 热区 + 8dp 内边距 = 24dp 图标）
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.ic_fl_prev),
                contentDescription = null,
                colorFilter = ColorFilter.tint(onPanelSub),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(14.dp))
            Image(
                painter = painterResource(if (isPlaying) R.drawable.ic_fl_pause else R.drawable.ic_fl_play),
                contentDescription = if (isPlaying) "暂停" else "播放",
                colorFilter = ColorFilter.tint(onPanel),
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(14.dp))
            Image(
                painter = painterResource(R.drawable.ic_fl_next),
                contentDescription = null,
                colorFilter = ColorFilter.tint(onPanelSub),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** 预览来源 chip（与 rebuildSourceChips 同观感：10·4 内边距、14dp 圆角、10.5sp、间距 6dp）。 */
@Composable
private fun FPReplicaChip(
    text: String,
    active: Boolean,
    activeColor: Color,
    inactiveBg: Color,
    inactiveFg: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) activeColor.copy(alpha = 0.16f) else inactiveBg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            color = if (active) activeColor else inactiveFg
        )
    }
}

/** 预览列表行（与 rebuildList 同观感：封面 40dp 圆角 8、歌名 13sp 中粗、歌手 10.5sp、收藏心 14dp）。 */
@Composable
private fun FPReplicaListRow(
    song: Song,
    isFav: Boolean,
    onPanel: Color,
    onPanelSub: Color,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x1A14161E)),
            contentAlignment = Alignment.Center
        ) {
            if (song.picUrl.isNotBlank()) {
                AsyncImage(
                    model = song.picUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = onPanel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist.ifBlank { "未知歌手" },
                fontSize = 10.5.sp,
                color = onPanelSub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isFav) {
            Spacer(Modifier.width(6.dp))
            Image(
                painter = painterResource(R.drawable.ic_notif_favorite),
                contentDescription = null,
                colorFilter = ColorFilter.tint(accentColor),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/**
 * 悬浮球实时预览（收起态）：圆角 16dp 裁切、无边框描边、**无垫底层**（问题 3/4）——
 * 1.3.7 修复两处预览与桌面悬浮球不一致：
 *   ① 未设置自定义图标时显示**默认应用图标**（内置默认 GIF raw/ball_default.gif 的首帧
 *      drawable-nodpi/ball_default.png），不再用 ic_fl_play 播放图标（GIF 解析失败才回落该 PNG）；
 *   ② GIF 图标在预览里同样经 AndroidView + [GifBallView]（Movie 逐帧）**动画播放**，与桌面
 *      悬浮球同一实现：默认态播放内置 GIF，自定义 GIF URI 逐帧播放，自定义静态图仍走
 *      AsyncImage（coil）原路径。
 * 图标撑满传入 size；透明度与 FloatingPlayerService 的 buildBallView 同一套映射
 * （ball_alpha% → 0-255，经 Box alpha 统一作用于各分支）。
 */
@Composable
private fun FPBallPreview(
    iconUri: String?,
    ballAlpha: Int,
    size: Dp = 56.dp
) {
    val ctx = LocalContext.current
    val animAlpha by animateFloatAsState(
        targetValue = (ballAlpha / 100f).coerceIn(0.2f, 1f),
        animationSpec = tween(durationMillis = 160),
        label = "fpBallAlpha"
    )
    Crossfade(targetState = iconUri, label = "fpBallIcon") { uri ->
        Box(
            modifier = Modifier
                .size(size)
                .alpha(animAlpha),
            contentAlignment = Alignment.Center
        ) {
            if (uri == null) {
                // 默认预览：内置默认 GIF（raw/ball_default.gif）动画播放，解析失败回落静态首帧 PNG
                AndroidView(
                    factory = { c ->
                        val movie = fpBallGifMovie(c, null)
                        if (movie != null) {
                            GifBallView(c, movie, visualScale = 1f)
                        } else {
                            ImageView(c).apply { setImageResource(R.drawable.ball_default) }
                        }
                    },
                    modifier = Modifier
                        .size(size)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                // 自定义图标：GIF（GIF 头校验通过）→ GifBallView 动画播放（与桌面悬浮球同一实现）；
                // 静态图 / 解析失败 → AsyncImage 原路径，加载完成前什么都不显示（无 placeholder）
                val customMovie = remember(uri) { fpBallGifMovie(ctx, uri) }
                if (customMovie != null) {
                    AndroidView(
                        factory = { c -> GifBallView(c, customMovie, visualScale = 1f) },
                        modifier = Modifier
                            .size(size)
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    AsyncImage(
                        model = uri,
                        contentDescription = "悬浮球实时预览",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(size)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }
        }
    }
}

/** 预览时间格式（与服务端 fmt 同款 m:ss）。 */
private fun fmtMs(ms: Long): String {
    val s = ms.coerceAtLeast(0) / 1000
    return "%d:%02d".format(s / 60, s % 60)
}