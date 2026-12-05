package com.example.widgets

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.CalendarContract
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.ColorInt
import androidx.annotation.FontRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionStartActivity
import com.example.MainActivity
import com.example.R
import com.example.data.azkar.DailyVerseItem
import com.example.data.preferences.UserPreferences
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.calendar.HijriDate
import com.example.domain.prayer.PrayerType
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.max
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.EmeraldBackgroundDark
import com.example.ui.theme.EmeraldBackgroundLight
import com.example.ui.theme.EmeraldPrimaryContainerDark
import com.example.ui.theme.EmeraldPrimaryContainerLight
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.EmeraldPrimaryLight
import com.example.ui.theme.GoldBackgroundDark
import com.example.ui.theme.GoldBackgroundLight
import com.example.ui.theme.GoldPrimaryContainerDark
import com.example.ui.theme.GoldPrimaryContainerLight
import com.example.ui.theme.GoldPrimaryDark
import com.example.ui.theme.GoldPrimaryLight
import com.example.ui.theme.PlumBackgroundDark
import com.example.ui.theme.PlumBackgroundLight
import com.example.ui.theme.PlumOnPrimaryContainerDark
import com.example.ui.theme.PlumOnPrimaryContainerLight
import com.example.ui.theme.PlumPrimaryContainerDark
import com.example.ui.theme.PlumPrimaryContainerLight
import com.example.ui.theme.PlumPrimaryDark
import com.example.ui.theme.PlumPrimaryLight
import com.example.ui.theme.PlumSecondaryContainerDark
import com.example.ui.theme.PlumSecondaryContainerLight
import com.example.ui.theme.PlumSurfaceContainerHighDark
import com.example.ui.theme.PlumSurfaceContainerHighLight
import com.example.ui.theme.ThemeMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

object WidgetDestinations {
    const val EXTRA_WIDGET_DESTINATION = "extra_widget_destination"
    const val PRAYER = "prayer"
    const val QIBLA = "qibla"
    const val CALENDAR = "calendar"

    fun openAppIntent(context: Context, destination: String): Intent =
        Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_WIDGET_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    fun openAppAction(context: Context, destination: String): Action {
        return actionStartActivity(openAppIntent(context, destination))
    }

    private val OEM_CALENDAR_PACKAGES = listOf(
        "com.miui.calendar",
        "com.xiaomi.calendar",
        "com.samsung.android.calendar",
        "com.coloros.calendar",
        "com.heytap.calendar",
        "com.oppo.calendar",
        "com.oplus.calendar",
        "com.oneplus.calendar",
        "com.bbk.calendar",
        "com.vivo.calendar",
        "com.huawei.calendar",
        "com.hihonor.calendar",
        "com.google.android.calendar",
        "com.android.calendar",
        "com.motorola.calendar",
        "com.asus.calendar",
        "com.sonymobile.calendar"
    )

    private fun isValidExternalTarget(context: Context, info: ResolveInfo?): Boolean {
        val ai = info?.activityInfo ?: return false
        val pkg = ai.packageName ?: return false
        if (pkg == context.packageName || pkg == "android") return false
        val cls = ai.name.orEmpty()
        if (cls.contains("ResolverActivity", ignoreCase = true) ||
            cls.contains("ChooserActivity", ignoreCase = true)
        ) {
            return false
        }
        return ai.exported
    }

    private fun pickPreferredCalendarResolve(
        context: Context,
        candidates: List<ResolveInfo>
    ): ResolveInfo? {
        val valid = candidates.filter { isValidExternalTarget(context, it) }
        if (valid.isEmpty()) return null
        return valid.firstOrNull { it.activityInfo.packageName in OEM_CALENDAR_PACKAGES }
            ?: valid.first()
    }

    fun openPhoneCalendarIntent(context: Context): Intent {
        val pm = context.packageManager
        val timeUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .build()

        // 1. Respect the phone's user-chosen default calendar for CalendarContract time view
        val viewIntent = Intent(Intent.ACTION_VIEW, timeUri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val defaultView = runCatching {
            pm.resolveActivity(viewIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        if (isValidExternalTarget(context, defaultView)) {
            val ai = defaultView!!.activityInfo
            return Intent(Intent.ACTION_VIEW, timeUri).apply {
                component = ComponentName(ai.packageName, ai.name)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        // 2. Respect the phone's user-chosen default calendar for APP_CALENDAR category
        val appCalIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val defaultAppCal = runCatching {
            pm.resolveActivity(appCalIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        if (isValidExternalTarget(context, defaultAppCal)) {
            val ai = defaultAppCal!!.activityInfo
            val launcherComponent = runCatching {
                pm.getLaunchIntentForPackage(ai.packageName)?.component
            }.getOrNull() ?: ComponentName(ai.packageName, ai.name)
            return Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                component = launcherComponent
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        // 3. Query all installed calendar handlers without requiring CATEGORY_DEFAULT (handles MIUI / ColorOS)
        val queriedAppCal = runCatching {
            pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                0
            )
        }.getOrDefault(emptyList())
        pickPreferredCalendarResolve(context, queriedAppCal)?.let { resolved ->
            val ai = resolved.activityInfo
            val launcherComponent = runCatching {
                pm.getLaunchIntentForPackage(ai.packageName)?.component
            }.getOrNull() ?: ComponentName(ai.packageName, ai.name)
            return Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                component = launcherComponent
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        val queriedView = runCatching {
            pm.queryIntentActivities(Intent(Intent.ACTION_VIEW, timeUri), 0)
        }.getOrDefault(emptyList())
        pickPreferredCalendarResolve(context, queriedView)?.let { resolved ->
            val ai = resolved.activityInfo
            return Intent(Intent.ACTION_VIEW, timeUri).apply {
                component = ComponentName(ai.packageName, ai.name)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        // 4. Direct OEM system calendar package launcher lookup (Xiaomi, Samsung, Oppo, Realme, OnePlus, Vivo, Huawei, Google, AOSP)
        for (pkg in OEM_CALENDAR_PACKAGES) {
            val launchIntent = runCatching { pm.getLaunchIntentForPackage(pkg) }.getOrNull()
            val comp = launchIntent?.component
            if (comp != null && pkg != context.packageName) {
                return Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    addCategory(Intent.CATEGORY_APP_CALENDAR)
                    component = comp
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }
        }

        // 5. Generic system fallback
        return viewIntent
    }

    fun openPhoneCalendarAction(context: Context): Action {
        return actionStartActivity(openPhoneCalendarIntent(context))
    }

    fun openPhoneCalendar(context: Context): Boolean {
        return runCatching {
            context.startActivity(openPhoneCalendarIntent(context))
            true
        }.getOrElse {
            runCatching {
                val selector = Intent.makeMainSelectorActivity(
                    Intent.ACTION_MAIN,
                    Intent.CATEGORY_APP_CALENDAR
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(selector)
                true
            }.getOrDefault(false)
        }
    }
}

data class ResolvedWidgetPalette(
    @ColorInt val primary: Int,
    @ColorInt val onPrimary: Int,
    @ColorInt val primaryContainer: Int,
    @ColorInt val onPrimaryContainer: Int,
    @ColorInt val secondaryContainer: Int,
    @ColorInt val surfaceContainer: Int,
    @ColorInt val onSurfaceVariant: Int,
    @ColorInt val sunGold: Int,
    @ColorInt val sunHighlight: Int,
    val isDark: Boolean
) {
    val primaryColor: Color get() = Color(primary)
    val onPrimaryColor: Color get() = Color(onPrimary)
    val primaryContainerColor: Color get() = Color(primaryContainer)
    val onPrimaryContainerColor: Color get() = Color(onPrimaryContainer)
    val secondaryContainerColor: Color get() = Color(secondaryContainer)
    val surfaceContainerColor: Color get() = Color(surfaceContainer)
    val onSurfaceVariantColor: Color get() = Color(onSurfaceVariant)
}

object WidgetThemeResolver {
    fun resolve(context: Context, prefs: UserPreferences): ResolvedWidgetPalette {
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (prefs.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> systemDark
        }

        if (prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return if (isDark) {
                ResolvedWidgetPalette(
                    primary = ContextCompat.getColor(context, android.R.color.system_accent1_200),
                    onPrimary = ContextCompat.getColor(context, android.R.color.system_accent1_800),
                    primaryContainer = ContextCompat.getColor(context, android.R.color.system_accent1_700),
                    onPrimaryContainer = ContextCompat.getColor(context, android.R.color.system_accent1_50),
                    secondaryContainer = ContextCompat.getColor(context, android.R.color.system_accent2_700),
                    surfaceContainer = if (prefs.amoledDark) Color(0xFF0C0C0F).toArgb()
                    else ContextCompat.getColor(context, android.R.color.system_neutral1_900),
                    onSurfaceVariant = ContextCompat.getColor(context, android.R.color.system_neutral2_200),
                    sunGold = Color(0xFFFFCA28).toArgb(),
                    sunHighlight = Color(0xFFFFF3C4).toArgb(),
                    isDark = true
                )
            } else {
                ResolvedWidgetPalette(
                    primary = ContextCompat.getColor(context, android.R.color.system_accent1_600),
                    onPrimary = ContextCompat.getColor(context, android.R.color.system_neutral1_0),
                    primaryContainer = ContextCompat.getColor(context, android.R.color.system_accent1_100),
                    onPrimaryContainer = ContextCompat.getColor(context, android.R.color.system_accent1_900),
                    secondaryContainer = ContextCompat.getColor(context, android.R.color.system_accent2_100),
                    surfaceContainer = ContextCompat.getColor(context, android.R.color.system_neutral1_50),
                    onSurfaceVariant = ContextCompat.getColor(context, android.R.color.system_neutral2_700),
                    sunGold = Color(0xFFF6B700).toArgb(),
                    sunHighlight = Color(0xFFFFF6D6).toArgb(),
                    isDark = false
                )
            }
        }

        return when (prefs.palette) {
            AppColorPalette.OASIS_EMERALD -> if (isDark) {
                ResolvedWidgetPalette(
                    primary = EmeraldPrimaryDark.toArgb(),
                    onPrimary = Color(0xFF00382A).toArgb(),
                    primaryContainer = EmeraldPrimaryContainerDark.toArgb(),
                    onPrimaryContainer = Color(0xFFA2F2D6).toArgb(),
                    secondaryContainer = Color(0xFF1E3A30).toArgb(),
                    surfaceContainer = if (prefs.amoledDark) Color.Black.toArgb() else EmeraldBackgroundDark.toArgb(),
                    onSurfaceVariant = Color(0xFFB7CCC3).toArgb(),
                    sunGold = Color(0xFFFFCA28).toArgb(),
                    sunHighlight = Color(0xFFFFF1C1).toArgb(),
                    isDark = true
                )
            } else {
                ResolvedWidgetPalette(
                    primary = EmeraldPrimaryLight.toArgb(),
                    onPrimary = Color.White.toArgb(),
                    primaryContainer = EmeraldPrimaryContainerLight.toArgb(),
                    onPrimaryContainer = Color(0xFF002117).toArgb(),
                    secondaryContainer = Color(0xFFDDEEE6).toArgb(),
                    surfaceContainer = EmeraldBackgroundLight.toArgb(),
                    onSurfaceVariant = Color(0xFF3E524A).toArgb(),
                    sunGold = Color(0xFFF6B700).toArgb(),
                    sunHighlight = Color(0xFFFFF4CC).toArgb(),
                    isDark = false
                )
            }

            AppColorPalette.MAKKAH_GOLD -> if (isDark) {
                ResolvedWidgetPalette(
                    primary = GoldPrimaryDark.toArgb(),
                    onPrimary = Color(0xFF422C00).toArgb(),
                    primaryContainer = GoldPrimaryContainerDark.toArgb(),
                    onPrimaryContainer = Color(0xFFFFDF9F).toArgb(),
                    secondaryContainer = Color(0xFF3B2F18).toArgb(),
                    surfaceContainer = if (prefs.amoledDark) Color.Black.toArgb() else GoldBackgroundDark.toArgb(),
                    onSurfaceVariant = Color(0xFFD5C7AE).toArgb(),
                    sunGold = Color(0xFFFFCA28).toArgb(),
                    sunHighlight = Color(0xFFFFF1C1).toArgb(),
                    isDark = true
                )
            } else {
                ResolvedWidgetPalette(
                    primary = GoldPrimaryLight.toArgb(),
                    onPrimary = Color.White.toArgb(),
                    primaryContainer = GoldPrimaryContainerLight.toArgb(),
                    onPrimaryContainer = Color(0xFF271900).toArgb(),
                    secondaryContainer = Color(0xFFF5E6C8).toArgb(),
                    surfaceContainer = GoldBackgroundLight.toArgb(),
                    onSurfaceVariant = Color(0xFF564A36).toArgb(),
                    sunGold = Color(0xFFF6B700).toArgb(),
                    sunHighlight = Color(0xFFFFF4CC).toArgb(),
                    isDark = false
                )
            }

            AppColorPalette.TWILIGHT_PLUM -> if (isDark) {
                ResolvedWidgetPalette(
                    primary = PlumPrimaryDark.toArgb(),
                    onPrimary = Color(0xFF331478).toArgb(),
                    primaryContainer = PlumPrimaryContainerDark.toArgb(),
                    onPrimaryContainer = PlumOnPrimaryContainerDark.toArgb(),
                    secondaryContainer = PlumSecondaryContainerDark.toArgb(),
                    surfaceContainer = if (prefs.amoledDark) Color.Black.toArgb() else PlumSurfaceContainerHighDark.toArgb(),
                    onSurfaceVariant = Color(0xFFCCC2D8).toArgb(),
                    sunGold = Color(0xFFFFCA28).toArgb(),
                    sunHighlight = Color(0xFFFFF1C1).toArgb(),
                    isDark = true
                )
            } else {
                ResolvedWidgetPalette(
                    primary = PlumPrimaryLight.toArgb(),
                    onPrimary = Color.White.toArgb(),
                    primaryContainer = PlumPrimaryContainerLight.toArgb(),
                    onPrimaryContainer = PlumOnPrimaryContainerLight.toArgb(),
                    secondaryContainer = PlumSecondaryContainerLight.toArgb(),
                    surfaceContainer = PlumSurfaceContainerHighLight.toArgb(),
                    onSurfaceVariant = Color(0xFF494554).toArgb(),
                    sunGold = Color(0xFFF6B700).toArgb(),
                    sunHighlight = Color(0xFFFFF4CC).toArgb(),
                    isDark = false
                )
            }
        }
    }
}

object WidgetShapeRenderer {

    /**
     * Generates the Material 3 Expressive asymmetric tilted Weather Pebble / Blob shape
     * with a two-tone prayer sun/crescent emblem in the lower-left corner.
     */
    fun createWeatherPebbleBitmap(
        widthPx: Int,
        heightPx: Int,
        prayerType: PrayerType,
        colors: ResolvedWidgetPalette,
        includeEmblem: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(120, 900)
        val h = heightPx.coerceIn(120, 900)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = w / 2f
        val cy = h / 2f
        val rx = w * 0.485f
        val ry = h * 0.475f

        // Smooth organic pebble contour (subtle 2-lobe & 3-lobe asymmetry matching M3 Expressive weather pill)
        val pebblePath = Path()
        val steps = 128
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val radialMod = 1f +
                0.055f * cos(2.0 * (theta - 0.65)).toFloat() +
                0.032f * sin(3.0 * (theta + 0.35)).toFloat()
            val x = cx + rx * radialMod * cos(theta).toFloat()
            val y = cy + ry * radialMod * sin(theta).toFloat()
            if (i == 0) pebblePath.moveTo(x, y) else pebblePath.lineTo(x, y)
        }
        pebblePath.close()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primaryContainer
            style = Paint.Style.FILL
        }
        canvas.drawPath(pebblePath, bgPaint)

        // Subtle inner highlight ring
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            alpha = 40
            style = Paint.Style.STROKE
            strokeWidth = (min(w, h) * 0.012f).coerceAtLeast(1.5f)
        }
        canvas.drawPath(pebblePath, strokePaint)

        if (includeEmblem) {
            val emblemR = min(w, h) * 0.145f
            val ex = w * 0.27f
            val ey = h * 0.68f
            val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.sunGold
                style = Paint.Style.FILL
            }
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.sunHighlight
                alpha = 215
                style = Paint.Style.FILL
            }

            when (prayerType) {
                PrayerType.ISHA, PrayerType.FAJR -> {
                    // Crescent moon + small soft mist/glow
                    canvas.drawCircle(ex, ey, emblemR, sunPaint)
                    val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = colors.primaryContainer
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(ex + emblemR * 0.38f, ey - emblemR * 0.22f, emblemR * 0.85f, cutout)
                    if (prayerType == PrayerType.FAJR) {
                        canvas.drawOval(
                            RectF(ex - emblemR * 0.4f, ey + emblemR * 0.35f, ex + emblemR * 1.15f, ey + emblemR * 1.05f),
                            cloudPaint
                        )
                    }
                }
                else -> {
                    // Two-tone Weather-style Sun + translucent mist/cloud overlapping!
                    canvas.drawCircle(ex, ey, emblemR, sunPaint)
                    canvas.drawCircle(ex + emblemR * 0.42f, ey + emblemR * 0.42f, emblemR * 0.62f, cloudPaint)
                }
            }
        }

        return bitmap
    }

    /**
     * Generates the Material 3 Expressive Circle Qibla Compass bitmap inspired by the
     * expressive circular clock widget, showing bold N/E/S/W labels, bearing needle, and Kaaba badge.
     */
    fun createQiblaCircleBitmap(
        sizePx: Int,
        qiblaBearingDeg: Double,
        colors: ResolvedWidgetPalette
    ): Bitmap {
        val s = sizePx.coerceIn(140, 720)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = s / 2f
        val cy = s / 2f
        val radius = s * 0.47f

        // Base circular background
        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primaryContainer
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, circlePaint)

        // Inner subtle compass track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            alpha = 45
            style = Paint.Style.STROKE
            strokeWidth = s * 0.018f
        }
        canvas.drawCircle(cx, cy, radius * 0.86f, trackPaint)

        // Cardinal letters matching the oversized clock numeral feel
        val cardinalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            alpha = 140
            textSize = s * 0.135f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = cardinalPaint.fontMetrics
        val textOffsetY = -(fm.ascent + fm.descent) / 2f
        val rimDist = radius * 0.72f
        canvas.drawText("N", cx, cy - rimDist + textOffsetY, cardinalPaint)
        canvas.drawText("E", cx + rimDist, cy + textOffsetY, cardinalPaint)
        canvas.drawText("S", cx, cy + rimDist + textOffsetY, cardinalPaint)
        canvas.drawText("W", cx - rimDist, cy + textOffsetY, cardinalPaint)

        // Rotated Qibla bearing pointer needle
        canvas.save()
        canvas.rotate(qiblaBearingDeg.toFloat(), cx, cy)

        val needlePath = Path().apply {
            moveTo(cx, cy - radius * 0.64f)
            lineTo(cx + s * 0.055f, cy - radius * 0.14f)
            lineTo(cx - s * 0.055f, cy - radius * 0.14f)
            close()
        }
        val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            style = Paint.Style.FILL
        }
        canvas.drawPath(needlePath, needlePaint)

        // Kaaba gold square tip at the Qibla azimuth
        val kaabaSize = s * 0.075f
        val kaabaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.sunGold
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(
                cx - kaabaSize / 2f,
                cy - radius * 0.73f,
                cx + kaabaSize / 2f,
                cy - radius * 0.73f + kaabaSize
            ),
            kaabaSize * 0.25f,
            kaabaSize * 0.25f,
            kaabaPaint
        )
        canvas.restore()

        // Center hub circle
        val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, s * 0.045f, hubPaint)

        return bitmap
    }

    private val typefaceCache = java.util.concurrent.ConcurrentHashMap<Int, Typeface>()

    private fun loadTypeface(context: Context, @FontRes fontRes: Int, fallbackStyle: Int = Typeface.NORMAL): Typeface {
        typefaceCache[fontRes]?.let { return it }
        val loaded = runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
        if (loaded != null) {
            typefaceCache.putIfAbsent(fontRes, loaded)
            return loaded
        }
        return Typeface.create(Typeface.DEFAULT, fallbackStyle)
    }

    internal fun gregorianMonthPlainAr(month: Int): String = when (month) {
        1 -> "يناير"
        2 -> "فبراير"
        3 -> "مارس"
        4 -> "أبريل"
        5 -> "مايو"
        6 -> "يونيو"
        7 -> "يوليو"
        8 -> "أغسطس"
        9 -> "سبتمبر"
        10 -> "أكتوبر"
        11 -> "نوفمبر"
        12 -> "ديسمبر"
        else -> ""
    }

    internal fun toArabicIndicDigits(value: String): String = buildString {
        value.forEach { ch ->
            if (ch in '0'..'9') append(('٠'.code + (ch - '0')).toChar()) else append(ch)
        }
    }

    private fun gregorianMonthCalligraphyTemplate(month: Int): String = when (month) {
        1 -> "يَ|نَايِر"
        2 -> "فِبْ|رَايِر"
        3 -> "مَ|ارِس"
        4 -> "أَبْ|رِيل"
        5 -> "مَ|ايُو"
        6 -> "يُونْ|يُو"
        7 -> "يُولْ|يُو"
        8 -> "أَغُسْ|طُس"
        9 -> "سِبْتَمْ|بِر"
        10 -> "أُكْ|تُوبَر"
        11 -> "نُوفَ|مْبِر"
        else -> "دِيسَ|مْبِر"
    }

    internal fun gregorianMonthCalligraphyAr(month: Int): String =
        gregorianMonthCalligraphyTemplate(month).replace("|", "\u0640".repeat(10))

    internal fun weekdayPlainAr(day: DayOfWeek): String = when (day) {
        DayOfWeek.SATURDAY -> "السبت"
        DayOfWeek.SUNDAY -> "الأحد"
        DayOfWeek.MONDAY -> "الاثنين"
        DayOfWeek.TUESDAY -> "الثلاثاء"
        DayOfWeek.WEDNESDAY -> "الأربعاء"
        DayOfWeek.THURSDAY -> "الخميس"
        DayOfWeek.FRIDAY -> "الجمعة"
    }

    private fun weekdayCalligraphyTemplate(day: DayOfWeek): String = when (day) {
        DayOfWeek.SATURDAY -> "السَّ|بْت"
        DayOfWeek.SUNDAY -> "الأَحَ|د"
        DayOfWeek.MONDAY -> "الاثْ|نَيْن"
        DayOfWeek.TUESDAY -> "الثُّ|لَاثَاء"
        DayOfWeek.WEDNESDAY -> "الأَرْبِ|عَاء"
        DayOfWeek.THURSDAY -> "الخَمِ|يس"
        DayOfWeek.FRIDAY -> "الجُمُ|عَة"
    }

    internal fun weekdayCalligraphyAr(day: DayOfWeek): String =
        weekdayCalligraphyTemplate(day).replace("|", "\u0640".repeat(10))

    private fun fitCalligraphyTextAndSize(
        template: String,
        paint: TextPaint,
        targetWidth: Float,
        maxHeight: Float,
        initialSize: Float
    ): Pair<String, Rect> {
        var size = initialSize
        val minProbe = template.replace("|", "\u0640\u0640")
        paint.textSize = size
        val probeBounds = Rect()
        paint.getTextBounds(minProbe, 0, minProbe.length, probeBounds)

        if (probeBounds.height() > maxHeight && probeBounds.height() > 0) {
            size *= (maxHeight / probeBounds.height().toFloat())
            paint.textSize = size
            paint.getTextBounds(minProbe, 0, minProbe.length, probeBounds)
        }

        val minW = max(paint.measureText(minProbe), probeBounds.width().toFloat())
        if (minW > targetWidth && minW > 0f) {
            size *= (targetWidth / minW)
            paint.textSize = size
        }

        // Expand horizontal Kashida sweep so short and long Arabic words fill ~88-90% width uniformly
        var bestText = minProbe
        val bestBounds = Rect()
        paint.getTextBounds(bestText, 0, bestText.length, bestBounds)

        for (k in 2..48) {
            val candidate = template.replace("|", "\u0640".repeat(k))
            val b = Rect()
            paint.getTextBounds(candidate, 0, candidate.length, b)
            val wMeasured = max(paint.measureText(candidate), b.width().toFloat())
            if (wMeasured > targetWidth) break
            bestText = candidate
            bestBounds.set(b)
            if (wMeasured >= targetWidth * 0.96f) break
        }

        if (bestBounds.height() > maxHeight && bestBounds.height() > 0) {
            size *= (maxHeight / bestBounds.height().toFloat())
            paint.textSize = size
            paint.getTextBounds(bestText, 0, bestText.length, bestBounds)
        }

        return bestText to bestBounds
    }

    internal fun normalizeVerseForThuluth(raw: String): String {
        return raw
            .replace('\u0671', 'ا') // Alif Wasla -> standard Alif
            .replace("\u0640\u064E\u0654\u0627", "آ")
            .replace("\u0640\u0654\u0627", "آ")
            .replace("\u0627\u0653", "آ")
            .replace("\u0649\u0670\u0653", "ى")
            .replace("\u0649\u0653", "ي")
            .replace("\u0649\u0670", "ى")
            .replace("\u0648\u064E\u0670\u062A", "\u0648\u064E\u0627\u062A")
            .replace("\u0648\u0670\u062A", "\u0648\u064E\u0627\u062A")
            .replace("\u0648\u0670\u0629", "\u0627\u0629")
            .replace("\u0640\u0670", "ا")
            .replace("\u0650\u0649", "\u0650\u064A")
            .replace("\u0670", "")
            .replace("\u0653", "")
            .replace("\u0654", "")
            .replace("\u06DF", "")
            .replace("\u06E5", "")
            .replace("\u06D6", "")
            .replace("\u06D7", "")
            .replace("\u06DA", "")
            .replace(Regex("\\s*\u06DD\\s*"), "\n")
            .trim()
    }

    internal fun formatVerseForQcf1Madina(raw: String): String {
        return raw
            .replace(Regex("\\s*\u06DD\\s*"), "\n")
            .trim()
            .lines()
            .joinToString("\n") { line ->
                line.trim().replace(Regex(" +"), "  ")
            }
    }

    internal fun parseSurahAndAyahAr(referenceEn: String): Pair<Int, String> {
        val match = Regex("(\\d+):(\\d+(?:-\\d+)?)").find(referenceEn)
        val surahNum = match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 114) ?: 1
        val ayahRaw = match?.groupValues?.getOrNull(2).orEmpty()
        val ayahAr = buildString {
            ayahRaw.forEach { ch ->
                if (ch in '0'..'9') append(('٠'.code + (ch - '0')).toChar())
                else append(ch)
            }
        }
        return surahNum to ayahAr
    }

    internal fun surahNameGlyph(surahNumber: Int): String {
        val clamped = surahNumber.coerceIn(1, 114)
        return String(charArrayOf((0xF100 + clamped - 1).toChar()))
    }

    private fun drawAyahRosette(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        ayahNumberAr: String,
        numeralTypeface: Typeface,
        paint: Paint
    ) {
        val outerRing = Paint(paint).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.0f, radius * 0.11f)
        }
        val innerRing = Paint(paint).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(0.75f, radius * 0.065f)
        }
        val lobes = 8
        val petalPath = Path()
        val steps = 64
        for (i in 0..steps) {
            val a = (2.0 * PI * i) / steps
            val r = radius * (1.0f + 0.12f * cos(lobes * a).toFloat())
            val px = centerX + r * cos(a).toFloat()
            val py = centerY + r * sin(a).toFloat()
            if (i == 0) petalPath.moveTo(px, py) else petalPath.lineTo(px, py)
        }
        petalPath.close()
        canvas.drawPath(petalPath, outerRing)
        canvas.drawCircle(centerX, centerY, radius * 0.76f, innerRing)

        if (ayahNumberAr.isNotEmpty()) {
            val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(numeralTypeface, Typeface.BOLD)
                color = paint.color
                textAlign = Paint.Align.CENTER
                textSize = when {
                    ayahNumberAr.length >= 4 -> radius * 0.62f
                    ayahNumberAr.length == 3 -> radius * 0.74f
                    else -> radius * 0.88f
                }
            }
            val bounds = Rect()
            numPaint.getTextBounds(ayahNumberAr, 0, ayahNumberAr.length, bounds)
            val baselineY = centerY - (bounds.top + bounds.bottom) * 0.5f
            canvas.drawText(ayahNumberAr, centerX, baselineY, numPaint)
        }
    }

    private fun drawOrnateQuranBracket(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        height: Float,
        openRightSide: Boolean,
        paint: Paint
    ) {
        val dir = if (openRightSide) 1f else -1f
        val halfH = height * 0.5f
        val curveW = height * 0.28f

        // Outer scalloped crescent bracket matching Mushaf / reference Thuluth brackets (﴿ ﴾)
        val outer = Path().apply {
            moveTo(centerX - dir * curveW * 0.20f, centerY - halfH)
            cubicTo(
                centerX + dir * curveW * 0.74f, centerY - halfH * 0.62f,
                centerX + dir * curveW * 0.74f, centerY + halfH * 0.62f,
                centerX - dir * curveW * 0.20f, centerY + halfH
            )
        }
        val inner = Path().apply {
            moveTo(centerX - dir * curveW * 0.34f, centerY - halfH * 0.80f)
            cubicTo(
                centerX + dir * curveW * 0.30f, centerY - halfH * 0.40f,
                centerX + dir * curveW * 0.30f, centerY + halfH * 0.40f,
                centerX - dir * curveW * 0.34f, centerY + halfH * 0.80f
            )
        }

        val outerStroke = Paint(paint).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.4f, height * 0.044f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val innerStroke = Paint(paint).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.1f, height * 0.032f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(outer, outerStroke)
        canvas.drawPath(inner, innerStroke)

        // Delicate 3-point floral finial along outer spine
        val crestX = centerX + dir * curveW * 0.44f
        val petalFill = Paint(paint).apply {
            style = Paint.Style.FILL
        }
        val midLobe = Path().apply {
            moveTo(crestX, centerY - halfH * 0.14f)
            lineTo(crestX + dir * curveW * 0.44f, centerY)
            lineTo(crestX, centerY + halfH * 0.14f)
            close()
        }
        canvas.drawPath(midLobe, petalFill)

        listOf(-0.36f, 0.36f).forEach { yFactor ->
            val py = centerY + halfH * yFactor
            val px = centerX + dir * curveW * 0.32f
            canvas.drawCircle(px + dir * curveW * 0.14f, py, max(1.2f, height * 0.034f), petalFill)
        }
    }

    private fun colorWithAlpha(@ColorInt baseColor: Int, alphaByte: Int): Int =
        (baseColor and 0x00FFFFFF) or ((alphaByte.coerceIn(0, 255)) shl 24)

    /**
     * Widget 1: Foreground layer for M3 rounded-rectangle Month card showing faded Arabic-Indic
     * day-of-month stacked behind wide sweeping Dima Thuluth month calligraphy (shadow-free)
     * and optional bottom date.
     */
    fun createTransparentMonthDateBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        today: LocalDate,
        hijri: HijriDate,
        showBottomDate: Boolean = true,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences())
    ): Bitmap {
        val w = widthPx.coerceIn(320, 1280)
        val h = heightPx.coerceIn(140, 720)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val calliTypeface = loadTypeface(context, R.font.dima_thuluth)
        val subTypeface = loadTypeface(context, R.font.noto_sans_arabic)

        val dayDigits = toArabicIndicDigits("${today.dayOfMonth}")
        val hijriMonth = HijriCalendarEngine.monthName(hijri.month, true)
        val hijriDayAr = toArabicIndicDigits("${hijri.day}")
        val hijriYearAr = toArabicIndicDigits("${hijri.year}")
        val subText = "${weekdayPlainAr(today.dayOfWeek)}، $hijriDayAr $hijriMonth $hijriYearAr"

        val calliPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val maxCalliW = w * 0.90f
        val maxCalliH = h * 0.66f
        val template = gregorianMonthCalligraphyTemplate(today.monthValue)
        val (monthText, calliBounds) = fitCalligraphyTextAndSize(
            template = template,
            paint = calliPaint,
            targetWidth = maxCalliW,
            maxHeight = maxCalliH,
            initialSize = h * 0.56f
        )
        val calliSize = calliPaint.textSize

        // Measure exact horizontal Kashida bar vertical & horizontal center
        val kashidaBounds = Rect()
        val kashidaProbe = "\u0640\u0640\u0640"
        calliPaint.getTextBounds(kashidaProbe, 0, kashidaProbe.length, kashidaBounds)
        val kashidaW = calliPaint.measureText("\u0640")
        val prefixPart = template.substringBefore("|")
        val suffixPart = template.substringAfter("|")
        val prefixW = (calliPaint.measureText("$prefixPart\u0640") - kashidaW).coerceAtLeast(0f)
        val suffixW = (calliPaint.measureText("\u0640$suffixPart") - kashidaW).coerceAtLeast(0f)

        // Small, crisp bottom date line (no shadow)
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = subTypeface
            color = colors.primary
            textAlign = Paint.Align.CENTER
        }
        var subSize = min(h * 0.088f, calliSize * 0.24f).coerceAtLeast(13f)
        subPaint.textSize = subSize
        val maxSubW = w * 0.84f
        val measuredSubW = subPaint.measureText(subText)
        if (measuredSubW > maxSubW && measuredSubW > 0f) {
            subSize *= (maxSubW / measuredSubW)
            subPaint.textSize = subSize
        }

        val subBounds = Rect()
        subPaint.getTextBounds(subText, 0, subText.length, subBounds)

        val gapPx = max(6f, h * 0.048f)
        val calliH = calliBounds.height().toFloat().coerceAtLeast(calliSize * 0.64f)
        val subH = if (showBottomDate) subBounds.height().toFloat().coerceAtLeast(subSize) else 0f
        val totalStackH = if (showBottomDate) calliH + gapPx + subH else calliH

        val cx = w * 0.5f
        val stackTopY = ((h - totalStackH) * 0.50f).coerceIn(
            h * 0.06f,
            (h - totalStackH - h * 0.06f).coerceAtLeast(h * 0.06f)
        )
        val calliBaselineY = stackTopY - calliBounds.top
        val calliVisualBottom = calliBaselineY + calliBounds.bottom

        // Anchor Arabic-Indic day numerals directly over the open Kashida span,
        // sitting cleanly below the top diacritics and fading smoothly into the bar.
        val openSpanW = (calliBounds.width().toFloat() - prefixW - suffixW).coerceAtLeast(w * 0.18f)
        val kashidaCenterX = (cx + (suffixW - prefixW) * 0.5f).coerceIn(w * 0.36f, w * 0.64f)
        val kashidaBottomY = calliBaselineY + kashidaBounds.bottom.toFloat()
        val digitsTopY = stackTopY + calliH * 0.14f
        val digitsBottomY = kashidaBottomY.coerceAtLeast(digitsTopY + h * 0.19f)
        val targetDigitsH = (digitsBottomY - digitsTopY).coerceAtLeast(h * 0.21f)

        val digitsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
            textSize = targetDigitsH * 1.45f
        }
        val digitsBounds = Rect()
        digitsPaint.getTextBounds(dayDigits, 0, dayDigits.length, digitsBounds)
        if (digitsBounds.height() > 0) {
            digitsPaint.textSize *= (targetDigitsH / digitsBounds.height().toFloat())
            digitsPaint.getTextBounds(dayDigits, 0, dayDigits.length, digitsBounds)
        }
        val maxDigitsW = min(w * 0.25f, openSpanW * 0.78f)
        if (digitsBounds.width() > maxDigitsW && digitsBounds.width() > 0) {
            digitsPaint.textSize *= (maxDigitsW / digitsBounds.width().toFloat())
            digitsPaint.getTextBounds(dayDigits, 0, dayDigits.length, digitsBounds)
        }

        val actualDigitsBottomY = digitsBottomY
        val actualDigitsTopY = actualDigitsBottomY - digitsBounds.height().toFloat()
        val digitsBaselineY = actualDigitsBottomY - digitsBounds.bottom
        digitsPaint.shader = LinearGradient(
            0f,
            actualDigitsTopY,
            0f,
            actualDigitsBottomY,
            intArrayOf(
                colorWithAlpha(colors.primary, 0xB4),
                colorWithAlpha(colors.primary, 0x76),
                colorWithAlpha(colors.primary, 0x24),
                colorWithAlpha(colors.primary, 0x00)
            ),
            floatArrayOf(0f, 0.45f, 0.85f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawText(dayDigits, kashidaCenterX, digitsBaselineY, digitsPaint)

        canvas.drawText(monthText, cx, calliBaselineY, calliPaint)

        if (showBottomDate) {
            val subBaselineY = (calliVisualBottom + gapPx - subBounds.top).coerceAtMost(h - h * 0.05f)
            canvas.drawText(subText, cx, subBaselineY, subPaint)
        }

        return bitmap
    }

    /**
     * Widget 2: Foreground layer for M3 rounded-rectangle Quran Ayah card with QCF1-Madina Quran Ayah,
     * ornate brackets anchored at the exact start and end of the Ayah, plus calligraphic
     * Surah name & ornate Ayah rosette inside a high-contrast M3 tonal pill below.
     */
    fun createTransparentQuranAyahBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        verse: DailyVerseItem,
        showLabel: Boolean = true,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences())
    ): Bitmap {
        val w = widthPx.coerceIn(320, 1280)
        val h = heightPx.coerceIn(110, 640)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val quranTypeface = loadTypeface(context, R.font.qcf1_madina)
        val surahTypeface = loadTypeface(context, R.font.elgharib_surah_name)
        val numeralTypeface = loadTypeface(context, R.font.noto_sans_arabic)

        val arText = formatVerseForQcf1Madina(verse.arabicText)
        val (surahNumber, ayahAr) = parseSurahAndAyahAr(verse.referenceEn)
        val surahGlyph = surahNameGlyph(surahNumber)

        val arPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = quranTypeface
            color = colors.onPrimaryContainer
            style = Paint.Style.FILL
        }
        val surahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = surahTypeface
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
        }

        var arFontSize = (h * (if (showLabel) 0.30f else 0.34f)).coerceAtLeast(20f)
        var arLayout: StaticLayout
        var surahBounds: Rect
        var gapPx: Float
        var rosetteR: Float
        var rosetteGap: Float
        val maxArCanvasW = (w * 0.74f).toInt().coerceAtLeast(140)
        val maxContentH = h * 0.84f

        var attempts = 0
        while (true) {
            arPaint.textSize = arFontSize
            val hasExplicitNewline = arText.contains('\n')
            val singleLineW = if (hasExplicitNewline) Float.MAX_VALUE else arPaint.measureText(arText)
            val targetArW = if (singleLineW <= w * 0.74f) {
                (singleLineW + 12f).toInt().coerceAtMost(maxArCanvasW)
            } else {
                maxArCanvasW
            }

            arLayout = StaticLayout.Builder.obtain(arText, 0, arText.length, arPaint, targetArW.coerceAtLeast(100))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.08f)
                .build()

            val targetSurahH = (arFontSize * 0.56f).coerceIn(17f, h * 0.16f)
            surahPaint.textSize = targetSurahH
            surahBounds = Rect()
            surahPaint.getTextBounds(surahGlyph, 0, surahGlyph.length, surahBounds)
            if (surahBounds.height() > 0) {
                surahPaint.textSize *= (targetSurahH / surahBounds.height().toFloat())
                surahPaint.getTextBounds(surahGlyph, 0, surahGlyph.length, surahBounds)
            }

            rosetteR = (surahBounds.height().toFloat().coerceAtLeast(16f) * 0.40f).coerceAtLeast(9f)
            rosetteGap = max(6f, rosetteR * 0.55f)
            gapPx = if (showLabel) max(6f, h * 0.055f) else 0f

            val footerH = if (showLabel) {
                max(surahBounds.height().toFloat(), rosetteR * 2.2f) + max(10f, h * 0.055f)
            } else {
                0f
            }
            val totalH = arLayout.height.toFloat() + gapPx + footerH
            val bracketSpace = arFontSize * 1.25f
            val fitsHorizontally = (0 until arLayout.lineCount).all { lineIdx ->
                (arLayout.getLineRight(lineIdx) - arLayout.getLineLeft(lineIdx)) + bracketSpace * 2f <= w * 0.92f
            }

            if ((totalH <= maxContentH && arLayout.lineCount <= 2 && fitsHorizontally) ||
                arFontSize <= 14f ||
                attempts >= 12
            ) {
                if (totalH > maxContentH && arFontSize > 13f && attempts < 18) {
                    arFontSize *= 0.88f
                    attempts++
                    continue
                }
                break
            }
            arFontSize *= if (arLayout.lineCount > 2) 0.84f else 0.90f
            attempts++
        }

        val arHeight = arLayout.height.toFloat()
        val pillPadV = max(5f, h * 0.028f)
        val footerH = if (showLabel) {
            max(surahBounds.height().toFloat(), rosetteR * 2.2f) + pillPadV * 2f
        } else {
            0f
        }
        val totalH = arHeight + gapPx + footerH
        val topY = ((h - totalH) * 0.5f).coerceAtLeast(h * 0.06f)
        val cx = w * 0.5f
        val arOffsetX = cx - arLayout.width * 0.5f

        canvas.save()
        canvas.translate(arOffsetX, topY)
        arLayout.draw(canvas)
        canvas.restore()

        val arFm = arPaint.fontMetrics
        val opticalCenterOffset = (arFm.ascent + arFm.descent) * 0.34f
        val bracketH = (arFontSize * 1.18f).coerceAtLeast(24f)
        val bracketPad = arFontSize * 0.52f

        val firstLine = 0
        val lastLine = (arLayout.lineCount - 1).coerceAtLeast(0)
        val startRightX = (arOffsetX + arLayout.getLineRight(firstLine) + bracketPad)
            .coerceAtMost(w * 0.95f - bracketH * 0.35f)
        val startCenterY = topY + arLayout.getLineBaseline(firstLine).toFloat() + opticalCenterOffset

        val endLeftX = (arOffsetX + arLayout.getLineLeft(lastLine) - bracketPad * 1.12f)
            .coerceAtLeast(w * 0.05f + bracketH * 0.35f)
        val endCenterY = topY + arLayout.getLineBaseline(lastLine).toFloat() + opticalCenterOffset

        drawOrnateQuranBracket(canvas, startRightX, startCenterY, bracketH, openRightSide = true, paint = arPaint)
        drawOrnateQuranBracket(canvas, endLeftX, endCenterY, bracketH, openRightSide = false, paint = arPaint)

        if (showLabel) {
            // Centered M3 tonal pill containing calligraphic Surah name + Ayah rosette medallion
            val footerCenterY = topY + arHeight + gapPx + footerH * 0.5f
            val surahW = max(surahPaint.measureText(surahGlyph), surahBounds.width().toFloat())
            val rosetteD = rosetteR * 2f
            val groupW = rosetteD + rosetteGap + surahW
            val pillPadH = max(14f, rosetteR * 1.2f)
            val pillRect = RectF(
                cx - groupW * 0.5f - pillPadH,
                footerCenterY - footerH * 0.5f,
                cx + groupW * 0.5f + pillPadH,
                footerCenterY + footerH * 0.5f
            )
            val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.primaryContainer
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(pillRect, footerH * 0.5f, footerH * 0.5f, pillBgPaint)

            val groupLeft = cx - groupW * 0.5f
            val rosetteCenterX = groupLeft + rosetteR
            val surahCenterX = groupLeft + rosetteD + rosetteGap + surahW * 0.5f
            val surahBaselineY = footerCenterY - (surahBounds.top + surahBounds.bottom) * 0.5f

            drawAyahRosette(
                canvas = canvas,
                centerX = rosetteCenterX,
                centerY = footerCenterY,
                radius = rosetteR,
                ayahNumberAr = ayahAr,
                numeralTypeface = numeralTypeface,
                paint = surahPaint
            )
            canvas.drawText(surahGlyph, surahCenterX, surahBaselineY, surahPaint)
        }

        return bitmap
    }

    /**
     * Widget 3: Foreground layer for M3 rounded-rectangle Weekday card showing wide sweeping Dima Thuluth
     * Arabic weekday calligraphy (shadow-free) + optional small Gregorian • Hijri date line below.
     */
    fun createTransparentWeekdayBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        today: LocalDate,
        hijri: HijriDate,
        showBottomDate: Boolean = true,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences())
    ): Bitmap {
        val w = widthPx.coerceIn(320, 1280)
        val h = heightPx.coerceIn(140, 720)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val calliTypeface = loadTypeface(context, R.font.dima_thuluth)
        val subTypeface = loadTypeface(context, R.font.noto_sans_arabic)

        val monthPlain = gregorianMonthPlainAr(today.monthValue)
        val hijriMonth = HijriCalendarEngine.monthName(hijri.month, true)
        val subText = "${today.dayOfMonth} $monthPlain  •  ${hijri.day} $hijriMonth"

        val calliPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val maxCalliW = w * 0.90f
        val maxCalliH = h * 0.66f
        val (weekdayText, calliBounds) = fitCalligraphyTextAndSize(
            template = weekdayCalligraphyTemplate(today.dayOfWeek),
            paint = calliPaint,
            targetWidth = maxCalliW,
            maxHeight = maxCalliH,
            initialSize = h * 0.60f
        )
        val calliSize = calliPaint.textSize

        // Small, crisp bottom date line (no shadow)
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = subTypeface
            color = colors.primary
            textAlign = Paint.Align.CENTER
        }
        var subSize = min(h * 0.090f, calliSize * 0.25f).coerceAtLeast(13f)
        subPaint.textSize = subSize
        val maxSubW = w * 0.84f
        val measuredSubW = subPaint.measureText(subText)
        if (measuredSubW > maxSubW && measuredSubW > 0f) {
            subSize *= (maxSubW / measuredSubW)
            subPaint.textSize = subSize
        }

        val subBounds = Rect()
        subPaint.getTextBounds(subText, 0, subText.length, subBounds)

        val gapPx = max(8f, h * 0.062f)
        val calliH = calliBounds.height().toFloat().coerceAtLeast(calliSize * 0.64f)
        val subH = if (showBottomDate) subBounds.height().toFloat().coerceAtLeast(subSize) else 0f
        val totalStackH = if (showBottomDate) calliH + gapPx + subH else calliH

        val cx = w * 0.5f
        val stackTopY = ((h - totalStackH) * 0.50f).coerceIn(
            h * 0.06f,
            (h - totalStackH - h * 0.06f).coerceAtLeast(h * 0.06f)
        )
        val calliBaselineY = stackTopY - calliBounds.top
        val calliVisualBottom = calliBaselineY + calliBounds.bottom

        canvas.drawText(weekdayText, cx, calliBaselineY, calliPaint)

        if (showBottomDate) {
            val subBaselineY = (calliVisualBottom + gapPx - subBounds.top).coerceAtMost(h - h * 0.06f)
            canvas.drawText(subText, cx, subBaselineY, subPaint)
        }

        return bitmap
    }

    internal fun weekdaySquareThuluthAr(day: DayOfWeek): String = when (day) {
        DayOfWeek.SATURDAY -> "السَّبْتُ"
        DayOfWeek.SUNDAY -> "الأَحَدُ"
        DayOfWeek.MONDAY -> "الاثْنَيْنُ"
        DayOfWeek.TUESDAY -> "الثُّلَاثَاءُ"
        DayOfWeek.WEDNESDAY -> "الأَرْبِعَاءُ"
        DayOfWeek.THURSDAY -> "الخَمِيسُ"
        DayOfWeek.FRIDAY -> "الجُمُعَةُ"
    }

    internal fun gregorianMonthSquareThuluthAr(month: Int): String = when (month) {
        1 -> "يَنَايِر"
        2 -> "فِبْرَايِر"
        3 -> "مَارِس"
        4 -> "أَبْرِيل"
        5 -> "مَايُو"
        6 -> "يُونْيُو"
        7 -> "يُولْيُو"
        8 -> "أَغُسْطُس"
        9 -> "سِبْتَمْبِر"
        10 -> "أُكْتُوبَر"
        11 -> "نُوفَمْبِر"
        else -> "دِيسَمْبِر"
    }

    internal fun hijriMonthSquareThuluthAr(month: Int): String = when (month) {
        1 -> "مُحَرَّم"
        2 -> "صَفَر"
        3 -> "رَبِيع أَوَّل"
        4 -> "رَبِيع آخِر"
        5 -> "جُمَادَى أُولَى"
        6 -> "جُمَادَى آخِرَة"
        7 -> "رَجَب"
        8 -> "شَعْبَان"
        9 -> "رَمَضَان"
        10 -> "شَوَّال"
        11 -> "ذُو القَعْدَة"
        else -> "ذُو الحِجَّة"
    }

    internal fun gregorianMonthShortEn(month: Int): String = when (month) {
        1 -> "JAN"
        2 -> "FEB"
        3 -> "MAR"
        4 -> "APR"
        5 -> "MAY"
        6 -> "JUN"
        7 -> "JUL"
        8 -> "AUG"
        9 -> "SEP"
        10 -> "OCT"
        11 -> "NOV"
        else -> "DEC"
    }

    internal fun hijriMonthShortEn(month: Int): String = when (month) {
        1 -> "MUH"
        2 -> "SAF"
        3 -> "RB1"
        4 -> "RB2"
        5 -> "JM1"
        6 -> "JM2"
        7 -> "RAJ"
        8 -> "SHA"
        9 -> "RAM"
        10 -> "SHW"
        11 -> "DQD"
        else -> "DHJ"
    }

    private fun fitSingleLineBounds(
        text: String,
        paint: TextPaint,
        maxWidth: Float,
        maxHeight: Float,
        initialSize: Float
    ): Rect {
        var size = initialSize.coerceAtLeast(14f)
        paint.textSize = size
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)

        if (bounds.height() > maxHeight && bounds.height() > 0) {
            size *= (maxHeight / bounds.height().toFloat())
            paint.textSize = size
            paint.getTextBounds(text, 0, text.length, bounds)
        }
        val measuredW = max(paint.measureText(text), bounds.width().toFloat())
        if (measuredW > maxWidth && measuredW > 0f) {
            size *= (maxWidth / measuredW)
            paint.textSize = size
            paint.getTextBounds(text, 0, text.length, bounds)
        }
        // Grow up slightly if text is much smaller than both bounds (e.g. short words like "رجب" or "الأحد")
        val afterW = max(paint.measureText(text), bounds.width().toFloat())
        val afterH = bounds.height().toFloat()
        if (afterW > 0f && afterH > 0f) {
            val scaleUp = min(maxWidth / afterW, maxHeight / afterH)
            if (scaleUp > 1.02f) {
                paint.textSize = size * scaleUp
                paint.getTextBounds(text, 0, text.length, bounds)
            }
        }
        return bounds
    }

    /**
     * Square Style 1: Compact Dima Thuluth Arabic weekday centered above clean day + month line (e.g. "الأَحَدُ" / "29 نوفمبر").
     */
    fun createSquareThuluthWeekdayBitmap(
        context: Context,
        sizePx: Int,
        today: LocalDate,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val s = sizePx.coerceIn(200, 900)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val calliTypeface = loadTypeface(context, R.font.decotype_thuluth_iii)
        val subTypeface = loadTypeface(context, R.font.noto_sans_arabic)

        val weekdayText = weekdaySquareThuluthAr(today.dayOfWeek)
        val subText = "${today.dayOfMonth} ${gregorianMonthPlainAr(today.monthValue)}"

        val calliPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val calliBounds = fitSingleLineBounds(
            text = weekdayText,
            paint = calliPaint,
            maxWidth = s * 0.78f,
            maxHeight = s * 0.39f,
            initialSize = s * 0.38f
        )

        val cx = s * 0.5f
        val calliH = calliBounds.height().toFloat().coerceAtLeast(s * 0.24f)

        if (showLabel) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = subTypeface
                color = colorWithAlpha(colors.onPrimaryContainer, 0xEA)
                textAlign = Paint.Align.CENTER
                style = Paint.Style.FILL
            }
            val subBounds = fitSingleLineBounds(
                text = subText,
                paint = subPaint,
                maxWidth = s * 0.58f,
                maxHeight = s * 0.092f,
                initialSize = s * 0.098f
            )

            val gapPx = s * 0.088f
            val subH = subBounds.height().toFloat().coerceAtLeast(s * 0.06f)
            val totalH = calliH + gapPx + subH

            val stackTop = (s - totalH) * 0.5f
            val calliBaselineY = stackTop - calliBounds.top
            val calliVisualBottom = calliBaselineY + calliBounds.bottom
            val subBaselineY = calliVisualBottom + gapPx - subBounds.top

            canvas.drawText(weekdayText, cx, calliBaselineY, calliPaint)
            canvas.drawText(subText, cx, subBaselineY, subPaint)
        } else {
            val calliBaselineY = s * 0.5f - (calliBounds.top + calliBounds.bottom) * 0.5f
            canvas.drawText(weekdayText, cx, calliBaselineY, calliPaint)
        }
        return bitmap
    }

    /**
     * Square Styles 2 & 3: Oversized faded Arabic-Indic day numeral in Dima Thuluth behind
     * crisp centered Gregorian or Hijri month calligraphy in Dima Thuluth.
     */
    fun createSquareThuluthMonthDayBitmap(
        context: Context,
        sizePx: Int,
        today: LocalDate,
        hijri: HijriDate,
        isHijri: Boolean,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val s = sizePx.coerceIn(200, 900)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val calliTypeface = loadTypeface(context, R.font.decotype_thuluth_iii)
        val subTypeface = loadTypeface(context, R.font.noto_sans_arabic)
        val dayDigits = toArabicIndicDigits(if (isHijri) "${hijri.day}" else "${today.dayOfMonth}")
        val monthText = if (isHijri) {
            hijriMonthSquareThuluthAr(hijri.month)
        } else {
            gregorianMonthSquareThuluthAr(today.monthValue)
        }

        val cx = s * 0.5f
        val cy = if (showLabel) s * 0.455f else s * 0.5f

        // Oversized faded background day numeral (~74% card height, rising above & fading below month calligraphy)
        val digitsPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
            textScaleX = 0.96f
        }
        val digitsBounds = fitSingleLineBounds(
            text = dayDigits,
            paint = digitsPaint,
            maxWidth = s * 0.88f,
            maxHeight = s * (if (showLabel) 0.66f else 0.74f),
            initialSize = s * 0.74f
        )
        val digitsBaselineY = cy - (digitsBounds.top + digitsBounds.bottom) * 0.5f
        val digitsTopY = digitsBaselineY + digitsBounds.top
        val digitsBottomY = digitsBaselineY + digitsBounds.bottom
        val fadeBase = colors.onPrimaryContainer
        digitsPaint.shader = LinearGradient(
            0f,
            digitsTopY,
            0f,
            digitsBottomY,
            intArrayOf(
                colorWithAlpha(fadeBase, 0x5E),
                colorWithAlpha(fadeBase, 0x44),
                colorWithAlpha(fadeBase, 0x18),
                colorWithAlpha(fadeBase, 0x00)
            ),
            floatArrayOf(0f, 0.48f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawText(dayDigits, cx, digitsBaselineY, digitsPaint)

        // Crisp foreground Dima Thuluth month name centered across the middle
        val monthPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val monthBounds = fitSingleLineBounds(
            text = monthText,
            paint = monthPaint,
            maxWidth = s * 0.84f,
            maxHeight = s * 0.42f,
            initialSize = s * 0.38f
        )
        val monthBaselineY = cy - (monthBounds.top + monthBounds.bottom) * 0.5f
        canvas.drawText(monthText, cx, monthBaselineY, monthPaint)

        if (showLabel) {
            val caption = if (isHijri) {
                "${weekdayPlainAr(today.dayOfWeek)} • ${toArabicIndicDigits("${hijri.year}")} هـ"
            } else {
                "${weekdayPlainAr(today.dayOfWeek)} • ${toArabicIndicDigits("${today.year}")}"
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = subTypeface
                color = colorWithAlpha(colors.primary, 0xE6)
                textAlign = Paint.Align.CENTER
                style = Paint.Style.FILL
            }
            val subBounds = fitSingleLineBounds(
                text = caption,
                paint = subPaint,
                maxWidth = s * 0.78f,
                maxHeight = s * 0.085f,
                initialSize = s * 0.088f
            )
            val subBaselineY = s * 0.875f - (subBounds.top + subBounds.bottom) * 0.5f
            canvas.drawText(caption, cx, subBaselineY, subPaint)
        }

        return bitmap
    }

    /**
     * Square Styles 4 & 5: Oversized tall condensed Bebas Neue day numeral fading downward behind
     * wide-spaced high-contrast Italiana serif 3-letter month/Hijri code (e.g. "19 / J M 2", "29 / N O V").
     */
    fun createSquareModernEnglishDateBitmap(
        context: Context,
        sizePx: Int,
        today: LocalDate,
        hijri: HijriDate,
        isHijri: Boolean,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val s = sizePx.coerceIn(200, 900)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val numTypeface = loadTypeface(context, R.font.bebas_neue, Typeface.BOLD)
        val serifTypeface = loadTypeface(context, R.font.italiana, Typeface.NORMAL)

        val dayText = String.format(java.util.Locale.ENGLISH, "%02d", if (isHijri) hijri.day else today.dayOfMonth)
        val monthCode = if (isHijri) {
            hijriMonthShortEn(hijri.month)
        } else {
            gregorianMonthShortEn(today.monthValue)
        }

        val cx = s * 0.5f
        val cy = if (showLabel) s * 0.46f else s * 0.5f

        // Giant Bebas Neue background numeral (~88% height, fading gracefully to bottom)
        val numPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = numTypeface
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val numBounds = fitSingleLineBounds(
            text = dayText,
            paint = numPaint,
            maxWidth = s * 0.90f,
            maxHeight = s * (if (showLabel) 0.78f else 0.88f),
            initialSize = s * 0.92f
        )
        val numBaselineY = cy - (numBounds.top + numBounds.bottom) * 0.5f
        val numTopY = numBaselineY + numBounds.top
        val numBottomY = numBaselineY + numBounds.bottom
        val numBaseColor = if (colors.isDark) colors.onSurfaceVariant else colors.primary
        numPaint.shader = LinearGradient(
            0f,
            numTopY,
            0f,
            numBottomY,
            intArrayOf(
                colorWithAlpha(numBaseColor, 0x6A),
                colorWithAlpha(numBaseColor, 0x4C),
                colorWithAlpha(numBaseColor, 0x1A),
                colorWithAlpha(numBaseColor, 0x03)
            ),
            floatArrayOf(0f, 0.48f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawText(dayText, cx, numBaselineY, numPaint)

        // Wide-spaced Italiana serif 3-char month code centered dead-middle with subtle vertical sheen
        val serifPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifTypeface
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val probeBounds = fitSingleLineBounds(
            text = "M",
            paint = serifPaint,
            maxWidth = s * 0.25f,
            maxHeight = s * 0.19f,
            initialSize = s * 0.24f
        )
        val letterBaselineY = cy - (probeBounds.top + probeBounds.bottom) * 0.5f
        val letterTopY = letterBaselineY + probeBounds.top
        val letterBottomY = letterBaselineY + probeBounds.bottom
        serifPaint.shader = LinearGradient(
            0f,
            letterTopY,
            0f,
            letterBottomY,
            intArrayOf(
                colorWithAlpha(colors.onPrimaryContainer, 0xFF),
                colorWithAlpha(colors.onPrimaryContainer, 0xF2),
                colorWithAlpha(colors.onPrimaryContainer, 0xD4)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )

        val chars = monthCode.toList()
        if (chars.size == 3) {
            val baseSize = serifPaint.textSize
            val glyphStrs = chars.map { it.toString() }
            val glyphBounds = glyphStrs.map { ch ->
                val r = Rect()
                serifPaint.textSize = if (ch[0].isDigit()) baseSize * 1.14f else baseSize
                serifPaint.getTextBounds(ch, 0, 1, r)
                r
            }
            val widths = glyphBounds.map { it.width().toFloat().coerceAtLeast(s * 0.08f) }
            val targetSpan = s * 0.72f
            val totalGlyphW = widths.sum()
            val gap = ((targetSpan - totalGlyphW) / 2f).coerceAtLeast(s * 0.07f)
            val actualSpan = totalGlyphW + gap * 2f
            var cursorX = cx - actualSpan * 0.5f

            glyphStrs.forEachIndexed { idx, ch ->
                serifPaint.textSize = if (ch[0].isDigit()) baseSize * 1.14f else baseSize
                val r = glyphBounds[idx]
                val glyphCenterX = cursorX + widths[idx] * 0.5f
                val glyphBaselineY = cy - (r.top + r.bottom) * 0.5f
                canvas.drawText(ch, glyphCenterX, glyphBaselineY, serifPaint)
                cursorX += widths[idx] + gap
            }
        } else {
            canvas.drawText(monthCode, cx, letterBaselineY, serifPaint)
        }

        if (showLabel) {
            val caption = if (isHijri) {
                "${HijriCalendarEngine.monthName(hijri.month, false).uppercase(java.util.Locale.ENGLISH)} • ${hijri.year} AH"
            } else {
                "${today.dayOfWeek.name.take(3)} • ${today.year}"
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                color = colorWithAlpha(colors.onSurfaceVariant, 0xD8)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.14f
            }
            val subBounds = fitSingleLineBounds(
                text = caption,
                paint = subPaint,
                maxWidth = s * 0.78f,
                maxHeight = s * 0.070f,
                initialSize = s * 0.068f
            )
            val subBaselineY = s * 0.885f - (subBounds.top + subBounds.bottom) * 0.5f
            canvas.drawText(caption, cx, subBaselineY, subPaint)
        }

        return bitmap
    }

    /**
     * Subtle top-left 8-point Rub el Hizb geometric watermark for the Tasbih M3 card.
     */
    fun createTasbihCornerWatermarkBitmap(
        sizePx: Int,
        colors: ResolvedWidgetPalette
    ): Bitmap {
        val s = sizePx.coerceIn(140, 640)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorWithAlpha(colors.onPrimaryContainer, if (colors.isDark) 0x16 else 0x14)
            style = Paint.Style.STROKE
            strokeWidth = s * 0.042f
            strokeJoin = Paint.Join.ROUND
        }
        val cx = s * 0.14f
        val cy = s * 0.14f
        val half = s * 0.25f

        canvas.save()
        canvas.translate(cx, cy)
        canvas.drawRect(-half, -half, half, half, strokePaint)
        canvas.rotate(45f)
        canvas.drawRect(-half, -half, half, half, strokePaint)
        val innerHalf = half * 0.56f
        val innerPaint = Paint(strokePaint).apply { strokeWidth = s * 0.024f }
        canvas.drawRect(-innerHalf, -innerHalf, innerHalf, innerHalf, innerPaint)
        canvas.rotate(-45f)
        canvas.drawRect(-innerHalf, -innerHalf, innerHalf, innerHalf, innerPaint)
        canvas.restore()

        return bitmap
    }

    /**
     * Morning / Evening Adhkar square card foreground: delicate geometric Islamic vertical border
     * strip along the left edge, centered classical Amiri Arabic dhikr, and framed footer label.
     */
    fun createAdhkarCardBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        arabicText: String,
        footerLabel: String,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(220, 900)
        val h = heightPx.coerceIn(220, 900)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Left geometric Islamic vertical border ribbon
        val stripW = w * 0.175f
        val tileSize = stripW
        val tileCount = ((h / tileSize).toInt() + 2).coerceAtLeast(4)
        val geoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorWithAlpha(colors.primary, if (colors.isDark) 0x3A else 0x30)
            style = Paint.Style.STROKE
            strokeWidth = max(1.8f, w * 0.0065f)
            strokeJoin = Paint.Join.MITER
        }
        val geoFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorWithAlpha(colors.primary, if (colors.isDark) 0x1A else 0x16)
            style = Paint.Style.FILL
        }
        canvas.save()
        canvas.clipRect(0f, 0f, stripW, h.toFloat())
        canvas.drawRect(0f, 0f, stripW, h.toFloat(), geoFill)
        for (row in 0 until tileCount) {
            val tcx = stripW * 0.5f
            val tcy = row * tileSize + tileSize * 0.5f
            val r = tileSize * 0.36f
            canvas.save()
            canvas.translate(tcx, tcy)
            canvas.drawRect(-r, -r, r, r, geoPaint)
            canvas.rotate(45f)
            canvas.drawRect(-r, -r, r, r, geoPaint)
            canvas.drawCircle(0f, 0f, r * 0.34f, geoPaint)
            canvas.restore()
            canvas.drawLine(0f, row * tileSize, stripW, row * tileSize, geoPaint)
        }
        canvas.drawLine(stripW - geoPaint.strokeWidth * 0.5f, 0f, stripW - geoPaint.strokeWidth * 0.5f, h.toFloat(), geoPaint)
        canvas.restore()

        val arabicTypeface = loadTypeface(context, R.font.amiri)
        val footerTypeface = loadTypeface(context, R.font.noto_sans_arabic)

        val contentLeft = stripW + w * 0.055f
        val contentRight = w - w * 0.06f
        val contentW = (contentRight - contentLeft).toInt().coerceAtLeast(100)
        val contentCenterX = (contentLeft + contentRight) * 0.5f

        val footerY = h * 0.875f
        val maxBodyH = if (showLabel) h * 0.67f else h * 0.78f
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = arabicTypeface
            color = colors.onPrimaryContainer
            style = Paint.Style.FILL
        }
        var fontSize = (h * (if (showLabel) 0.112f else 0.120f)).coerceAtLeast(16f)
        var layout: StaticLayout
        var attempts = 0
        while (true) {
            bodyPaint.textSize = fontSize
            layout = StaticLayout.Builder.obtain(arabicText, 0, arabicText.length, bodyPaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.24f)
                .build()
            if ((layout.height <= maxBodyH && layout.lineCount <= 6) || fontSize <= 13f || attempts >= 14) {
                break
            }
            fontSize *= 0.89f
            attempts++
        }

        val bodyTop = if (showLabel) {
            ((footerY - h * 0.09f) - layout.height).coerceAtLeast(h * 0.08f) * 0.5f + h * 0.04f
        } else {
            ((h - layout.height) * 0.5f).coerceAtLeast(h * 0.08f)
        }
        canvas.save()
        canvas.translate(contentLeft, bodyTop)
        layout.draw(canvas)
        canvas.restore()

        if (showLabel) {
            drawFramedCardFooter(
                canvas = canvas,
                centerX = contentCenterX,
                centerY = footerY,
                maxWidth = contentW.toFloat(),
                label = footerLabel,
                textSize = (h * 0.052f).coerceIn(13f, 30f),
                typeface = footerTypeface,
                color = colorWithAlpha(colors.onSurfaceVariant, 0xCC)
            )
        }

        return bitmap
    }

    /**
     * Daily Hadith square card foreground: centered classical Arabic hadith in Amiri script
     * with clean horizontal-rule source attribution below.
     */
    fun createHadithCardBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        hadithArabic: String,
        sourceLabel: String,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(220, 900)
        val h = heightPx.coerceIn(220, 900)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val arabicTypeface = loadTypeface(context, R.font.amiri)
        val footerTypeface = loadTypeface(context, R.font.noto_sans_arabic)

        val contentPadX = w * 0.095f
        val contentW = (w - contentPadX * 2f).toInt().coerceAtLeast(110)
        val cx = w * 0.5f
        val footerY = h * 0.845f
        val maxBodyH = if (showLabel) h * 0.60f else h * 0.76f

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = arabicTypeface
            color = colors.onPrimaryContainer
            style = Paint.Style.FILL
        }
        var fontSize = (h * (if (showLabel) 0.118f else 0.126f)).coerceAtLeast(16f)
        var layout: StaticLayout
        var attempts = 0
        while (true) {
            bodyPaint.textSize = fontSize
            layout = StaticLayout.Builder.obtain(hadithArabic, 0, hadithArabic.length, bodyPaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setIncludePad(false)
                .setLineSpacing(0f, 1.28f)
                .build()
            if ((layout.height <= maxBodyH && layout.lineCount <= 5) || fontSize <= 13f || attempts >= 14) {
                break
            }
            fontSize *= 0.89f
            attempts++
        }

        val bodyTop = if (showLabel) {
            val bodyAreaBottom = footerY - h * 0.08f
            ((bodyAreaBottom - layout.height) * 0.54f).coerceAtLeast(h * 0.08f)
        } else {
            ((h - layout.height) * 0.5f).coerceAtLeast(h * 0.08f)
        }
        canvas.save()
        canvas.translate(contentPadX, bodyTop)
        layout.draw(canvas)
        canvas.restore()

        if (showLabel) {
            drawFramedCardFooter(
                canvas = canvas,
                centerX = cx,
                centerY = footerY,
                maxWidth = contentW.toFloat(),
                label = sourceLabel,
                textSize = (h * 0.056f).coerceIn(13f, 32f),
                typeface = footerTypeface,
                color = colorWithAlpha(colors.onSurfaceVariant, 0xCC)
            )
        }

        return bitmap
    }

    private fun drawFramedCardFooter(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        label: String,
        textSize: Float,
        typeface: Typeface,
        color: Int
    ) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.color = color
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        paint.getTextBounds(label, 0, label.length, bounds)
        val textW = max(paint.measureText(label), bounds.width().toFloat())
        if (textW > maxWidth * 0.72f && textW > 0f) {
            paint.textSize *= (maxWidth * 0.72f / textW)
            paint.getTextBounds(label, 0, label.length, bounds)
        }
        val finalW = max(paint.measureText(label), bounds.width().toFloat())
        val baselineY = centerY - (bounds.top + bounds.bottom) * 0.5f
        canvas.drawText(label, centerX, baselineY, paint)

        val dashLen = min(maxWidth * 0.11f, ((maxWidth - finalW) * 0.34f)).coerceAtLeast(10f)
        val dashGap = max(10f, textSize * 0.65f)
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = colorWithAlpha(color, 0x90)
            strokeWidth = max(1.6f, textSize * 0.09f)
            strokeCap = Paint.Cap.ROUND
        }
        val leftEnd = centerX - finalW * 0.5f - dashGap
        val rightStart = centerX + finalW * 0.5f + dashGap
        canvas.drawLine(leftEnd - dashLen, centerY, leftEnd, centerY, rulePaint)
        canvas.drawLine(rightStart, centerY, rightStart + dashLen, centerY, rulePaint)
    }

    internal fun prayerCalligraphyThuluthAr(type: PrayerType): String = when (type) {
        PrayerType.FAJR -> "الفَجْر"
        PrayerType.SUNRISE -> "الشُّرُوق"
        PrayerType.DHUHR -> "الظُّهْر"
        PrayerType.ASR -> "العَصْر"
        PrayerType.MAGHRIB -> "المَغْرِب"
        PrayerType.ISHA -> "العِشَاء"
    }

    /**
     * Sweeping DecoType Thuluth III Arabic calligraphy of the next prayer name
     * for the top-right quadrant of the Calligraphy Prayer Strip widget.
     */
    fun createPrayerCalligraphyBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        prayerType: PrayerType,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences())
    ): Bitmap {
        val w = widthPx.coerceIn(180, 900)
        val h = heightPx.coerceIn(90, 480)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val calliTypeface = loadTypeface(context, R.font.decotype_thuluth_iii)
        val label = prayerCalligraphyThuluthAr(prayerType)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = calliTypeface
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val bounds = fitSingleLineBounds(
            text = label,
            paint = paint,
            maxWidth = w * 0.90f,
            maxHeight = h * 0.84f,
            initialSize = h * 0.72f
        )
        val baselineY = h * 0.5f - (bounds.top + bounds.bottom) * 0.5f
        canvas.drawText(label, w * 0.5f, baselineY, paint)
        return bitmap
    }

    /**
     * Sleek Material 3 horizontal progress bar for elapsed time between previous and next prayer.
     */
    fun createPrayerProgressBarBitmap(
        widthPx: Int,
        heightPx: Int,
        progress: Float,
        colors: ResolvedWidgetPalette
    ): Bitmap {
        val w = widthPx.coerceIn(120, 1000)
        val h = heightPx.coerceIn(8, 40)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = h * 0.5f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primaryContainer
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, trackPaint)

        val clamped = progress.coerceIn(0.04f, 1f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, max(h.toFloat(), w * clamped), h.toFloat()),
            radius,
            radius,
            fillPaint
        )
        return bitmap
    }

    private fun loadWeightedTypeface(
        context: Context,
        @FontRes fontRes: Int,
        weight: Int
    ): Typeface {
        val base = loadTypeface(context, fontRes)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(base, weight.coerceIn(100, 900), false)
        } else {
            Typeface.create(base, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun gregorianMonthTitleEn(month: Int): String = when (month) {
        1 -> "Jan"
        2 -> "Feb"
        3 -> "Mar"
        4 -> "Apr"
        5 -> "May"
        6 -> "Jun"
        7 -> "Jul"
        8 -> "Aug"
        9 -> "Sep"
        10 -> "Oct"
        11 -> "Nov"
        else -> "Dec"
    }

    private fun weekdayTitleEn(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Monday"
        DayOfWeek.TUESDAY -> "Tuesday"
        DayOfWeek.WEDNESDAY -> "Wednesday"
        DayOfWeek.THURSDAY -> "Thursday"
        DayOfWeek.FRIDAY -> "Friday"
        DayOfWeek.SATURDAY -> "Saturday"
        DayOfWeek.SUNDAY -> "Sunday"
    }

    private fun compactHijriMonthEn(month: Int): String = when (month) {
        1 -> "Muharram"
        2 -> "Safar"
        3 -> "Rabi' I"
        4 -> "Rabi' II"
        5 -> "Jumada I"
        6 -> "Jumada II"
        7 -> "Rajab"
        8 -> "Sha'ban"
        9 -> "Ramadan"
        10 -> "Shawwal"
        11 -> "Dhu al-Qi'dah"
        else -> "Dhu al-Hijjah"
    }

    private fun drawSplitCalendarDividerAndMonthGrid(
        context: Context,
        canvas: Canvas,
        w: Int,
        h: Int,
        today: LocalDate,
        isArabic: Boolean,
        colors: ResolvedWidgetPalette
    ) {
        // 1. Vertical dotted divider matching reference style (~41.5% X)
        val dividerX = w * 0.415f
        val divTop = h * 0.10f
        val divBottom = h * 0.90f
        val dashW = max(2.4f, w * 0.0055f)
        val dashH = max(3.6f, h * 0.022f)
        val dashStep = dashH * 2.0f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorWithAlpha(colors.onSurfaceVariant, 0x56)
            style = Paint.Style.FILL
        }
        var dy = divTop
        while (dy + dashH <= divBottom) {
            canvas.drawRoundRect(
                RectF(dividerX - dashW * 0.5f, dy, dividerX + dashW * 0.5f, dy + dashH),
                dashW * 0.4f,
                dashW * 0.4f,
                divPaint
            )
            dy += dashStep
        }

        // 2. Right-side 7-column monthly calendar grid (M T W T F S S)
        val gridLeft = w * 0.445f
        val gridRight = w * 0.962f
        val gridTop = h * 0.095f
        val gridBottom = h * 0.915f
        val colW = (gridRight - gridLeft) / 7f

        val firstOfMonth = today.withDayOfMonth(1)
        val firstCol = firstOfMonth.dayOfWeek.value - 1 // Monday=0 .. Sunday=6
        val daysInMonth = today.lengthOfMonth()
        val totalWeeks = ((firstCol + daysInMonth - 1) / 7) + 1
        val totalRows = 1 + totalWeeks // 1 header row + 4..6 week rows
        val rowH = (gridBottom - gridTop) / totalRows.toFloat()

        val gridFontRes = if (isArabic) R.font.noto_sans_arabic else R.font.roboto_flex
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = loadWeightedTypeface(context, gridFontRes, 700)
            textAlign = Paint.Align.CENTER
            textSize = min(rowH * 0.48f, colW * 0.44f).coerceIn(12f, 34f)
        }
        val dayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = loadWeightedTypeface(context, gridFontRes, 700)
            textAlign = Paint.Align.CENTER
            textSize = min(rowH * 0.50f, colW * 0.45f).coerceIn(12f, 34f)
        }
        val todayPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.primary
            style = Paint.Style.FILL
        }

        val headers = if (isArabic) {
            listOf("ن", "ث", "ر", "خ", "ج", "س", "ح")
        } else {
            listOf("M", "T", "W", "T", "F", "S", "S")
        }
        val headerBounds = Rect()
        val headerCenterY = gridTop + rowH * 0.5f
        headers.forEachIndexed { col, label ->
            val isWeekendCol = if (isArabic) (col == 4 || col == 5) else (col == 5 || col == 6)
            headerPaint.color = if (isWeekendCol) {
                colorWithAlpha(colors.onSurfaceVariant, 0x8C)
            } else {
                colors.onPrimaryContainer
            }
            headerPaint.getTextBounds(label, 0, label.length, headerBounds)
            val cx = gridLeft + col * colW + colW * 0.5f
            val baselineY = headerCenterY - (headerBounds.top + headerBounds.bottom) * 0.5f
            canvas.drawText(label, cx, baselineY, headerPaint)
        }

        val dayBounds = Rect()
        val pillW = min(colW * 0.86f, rowH * 1.18f)
        val pillH = min(rowH * 0.78f, pillW * 0.76f)
        val pillRadius = pillH * 0.5f

        for (day in 1..daysInMonth) {
            val offset = firstCol + day - 1
            val col = offset % 7
            val row = 1 + (offset / 7)
            val cx = gridLeft + col * colW + colW * 0.5f
            val cy = gridTop + row * rowH + rowH * 0.5f
            val isToday = day == today.dayOfMonth
            val isWeekendCol = if (isArabic) (col == 4 || col == 5) else (col == 5 || col == 6)

            if (isToday) {
                canvas.drawRoundRect(
                    RectF(cx - pillW * 0.5f, cy - pillH * 0.5f, cx + pillW * 0.5f, cy + pillH * 0.5f),
                    pillRadius,
                    pillRadius,
                    todayPillPaint
                )
            }

            dayPaint.color = when {
                isToday -> colors.onPrimary
                isWeekendCol -> colorWithAlpha(colors.onSurfaceVariant, 0x7A)
                else -> colors.onPrimaryContainer
            }

            val dayLabel = if (isArabic) toArabicIndicDigits("$day") else "$day"
            dayPaint.getTextBounds(dayLabel, 0, dayLabel.length, dayBounds)
            val baselineY = cy - (dayBounds.top + dayBounds.bottom) * 0.5f
            canvas.drawText(dayLabel, cx, baselineY, dayPaint)
        }
    }

    /**
     * Split Calendar Widget 1: Left pane shows Weekday spotlight + Gregorian & Hijri labels below,
     * right pane shows the 7-column monthly calendar grid matching the app's Arabic/English fonts.
     */
    fun createCalendarGridWeekdayBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        today: LocalDate,
        hijri: HijriDate,
        isArabic: Boolean,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(360, 1280)
        val h = heightPx.coerceIn(160, 680)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val leftCx = w * 0.215f
        val leftMaxW = w * 0.35f

        val heroFontRes = if (isArabic) R.font.noto_sans_arabic else R.font.bricolage_grotesque
        val subFontRes = if (isArabic) R.font.noto_sans_arabic else R.font.roboto_flex

        val weekdayText = if (isArabic) weekdayPlainAr(today.dayOfWeek) else weekdayTitleEn(today.dayOfWeek)
        val weekdayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = loadWeightedTypeface(context, heroFontRes, 800)
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
        }
        val weekdayBounds = fitSingleLineBounds(
            text = weekdayText,
            paint = weekdayPaint,
            maxWidth = leftMaxW,
            maxHeight = h * (if (showLabel) 0.25f else 0.34f),
            initialSize = h * 0.24f
        )

        if (showLabel) {
            val gregorianLine = if (isArabic) {
                "${toArabicIndicDigits("${today.dayOfMonth}")} ${gregorianMonthPlainAr(today.monthValue)} ${toArabicIndicDigits("${today.year}")}"
            } else {
                "${today.dayOfMonth} ${gregorianMonthTitleEn(today.monthValue)} ${today.year}"
            }
            val hijriLine = if (isArabic) {
                "${toArabicIndicDigits("${hijri.day}")} ${HijriCalendarEngine.monthName(hijri.month, true)} ${toArabicIndicDigits("${hijri.year}")}"
            } else {
                "${hijri.day} ${compactHijriMonthEn(hijri.month)} ${hijri.year}"
            }

            val gregPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = loadWeightedTypeface(context, subFontRes, 600)
                color = colors.onSurfaceVariant
                textAlign = Paint.Align.CENTER
            }
            val gregBounds = fitSingleLineBounds(
                text = gregorianLine,
                paint = gregPaint,
                maxWidth = leftMaxW,
                maxHeight = h * 0.11f,
                initialSize = h * 0.105f
            )

            val hijriPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = loadWeightedTypeface(context, subFontRes, 700)
                color = colors.primary
                textAlign = Paint.Align.CENTER
            }
            val hijriBounds = fitSingleLineBounds(
                text = hijriLine,
                paint = hijriPaint,
                maxWidth = leftMaxW,
                maxHeight = h * 0.11f,
                initialSize = h * 0.105f
            )

            val heroH = weekdayBounds.height().toFloat().coerceAtLeast(h * 0.15f)
            val gregH = gregBounds.height().toFloat().coerceAtLeast(h * 0.06f)
            val hijriH = hijriBounds.height().toFloat().coerceAtLeast(h * 0.06f)
            val gap1 = h * 0.085f
            val gap2 = h * 0.045f
            val totalH = heroH + gap1 + gregH + gap2 + hijriH
            val topY = (h - totalH) * 0.5f

            val weekdayBaselineY = topY - weekdayBounds.top
            val gregTopY = topY + heroH + gap1
            val gregBaselineY = gregTopY - gregBounds.top
            val hijriTopY = gregTopY + gregH + gap2
            val hijriBaselineY = hijriTopY - hijriBounds.top

            canvas.drawText(weekdayText, leftCx, weekdayBaselineY, weekdayPaint)
            canvas.drawText(gregorianLine, leftCx, gregBaselineY, gregPaint)
            canvas.drawText(hijriLine, leftCx, hijriBaselineY, hijriPaint)
        } else {
            val weekdayBaselineY = h * 0.5f - (weekdayBounds.top + weekdayBounds.bottom) * 0.5f
            canvas.drawText(weekdayText, leftCx, weekdayBaselineY, weekdayPaint)
        }

        drawSplitCalendarDividerAndMonthGrid(
            context = context,
            canvas = canvas,
            w = w,
            h = h,
            today = today,
            isArabic = isArabic,
            colors = colors
        )
        return bitmap
    }

    /**
     * Split Calendar Widget 2: Left pane shows accent Month header + bold Day Number spotlight
     * matching the reference card, with Weekday & Hijri labels underneath, and right pane
     * shows the 7-column monthly calendar grid in the app's Arabic/English fonts.
     */
    fun createCalendarGridMonthDayBitmap(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        today: LocalDate,
        hijri: HijriDate,
        isArabic: Boolean,
        colors: ResolvedWidgetPalette = WidgetThemeResolver.resolve(context, UserPreferences()),
        showLabel: Boolean = true
    ): Bitmap {
        val w = widthPx.coerceIn(360, 1280)
        val h = heightPx.coerceIn(160, 680)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val leftCx = w * 0.215f
        val leftMaxW = w * 0.35f

        val heroFontRes = if (isArabic) R.font.noto_sans_arabic else R.font.bricolage_grotesque
        val subFontRes = if (isArabic) R.font.noto_sans_arabic else R.font.roboto_flex

        val monthText = if (isArabic) {
            gregorianMonthPlainAr(today.monthValue)
        } else {
            gregorianMonthShortEn(today.monthValue)
        }
        val dayNumberText = if (isArabic) {
            toArabicIndicDigits("${today.dayOfMonth}")
        } else {
            "${today.dayOfMonth}"
        }

        val monthPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = loadWeightedTypeface(context, heroFontRes, 700)
            color = colors.primary
            textAlign = Paint.Align.CENTER
        }
        val monthBounds = fitSingleLineBounds(
            text = monthText,
            paint = monthPaint,
            maxWidth = leftMaxW * 0.80f,
            maxHeight = h * 0.145f,
            initialSize = h * 0.145f
        )

        val dayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = loadWeightedTypeface(context, heroFontRes, 800)
            color = colors.onPrimaryContainer
            textAlign = Paint.Align.CENTER
        }
        val dayBounds = fitSingleLineBounds(
            text = dayNumberText,
            paint = dayPaint,
            maxWidth = leftMaxW * 0.85f,
            maxHeight = h * (if (showLabel) 0.36f else 0.48f),
            initialSize = h * (if (showLabel) 0.42f else 0.54f)
        )

        val monthH = monthBounds.height().toFloat().coerceAtLeast(h * 0.08f)
        val dayH = dayBounds.height().toFloat().coerceAtLeast(h * 0.24f)
        val gapMonthDay = h * 0.045f

        if (showLabel) {
            val weekdayLine = if (isArabic) weekdayPlainAr(today.dayOfWeek) else weekdayTitleEn(today.dayOfWeek)
            val hijriLine = if (isArabic) {
                "${toArabicIndicDigits("${hijri.day}")} ${HijriCalendarEngine.monthName(hijri.month, true)} ${toArabicIndicDigits("${hijri.year}")}"
            } else {
                "${hijri.day} ${compactHijriMonthEn(hijri.month)} ${hijri.year}"
            }

            val weekdayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = loadWeightedTypeface(context, subFontRes, 600)
                color = colors.onSurfaceVariant
                textAlign = Paint.Align.CENTER
            }
            val weekdayBounds = fitSingleLineBounds(
                text = weekdayLine,
                paint = weekdayPaint,
                maxWidth = leftMaxW,
                maxHeight = h * 0.10f,
                initialSize = h * 0.095f
            )

            val hijriPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = loadWeightedTypeface(context, subFontRes, 700)
                color = colors.primary
                textAlign = Paint.Align.CENTER
            }
            val hijriBounds = fitSingleLineBounds(
                text = hijriLine,
                paint = hijriPaint,
                maxWidth = leftMaxW,
                maxHeight = h * 0.10f,
                initialSize = h * 0.095f
            )

            val weekdayH = weekdayBounds.height().toFloat().coerceAtLeast(h * 0.055f)
            val hijriH = hijriBounds.height().toFloat().coerceAtLeast(h * 0.055f)
            val gapDaySub = h * 0.06f
            val gapSub = h * 0.035f
            val totalH = monthH + gapMonthDay + dayH + gapDaySub + weekdayH + gapSub + hijriH
            val topY = (h - totalH) * 0.5f

            val monthBaselineY = topY - monthBounds.top
            val dayTopY = topY + monthH + gapMonthDay
            val dayBaselineY = dayTopY - dayBounds.top
            val weekdayTopY = dayTopY + dayH + gapDaySub
            val weekdayBaselineY = weekdayTopY - weekdayBounds.top
            val hijriTopY = weekdayTopY + weekdayH + gapSub
            val hijriBaselineY = hijriTopY - hijriBounds.top

            canvas.drawText(monthText, leftCx, monthBaselineY, monthPaint)
            canvas.drawText(dayNumberText, leftCx, dayBaselineY, dayPaint)
            canvas.drawText(weekdayLine, leftCx, weekdayBaselineY, weekdayPaint)
            canvas.drawText(hijriLine, leftCx, hijriBaselineY, hijriPaint)
        } else {
            val totalH = monthH + gapMonthDay + dayH
            val topY = (h - totalH) * 0.5f
            val monthBaselineY = topY - monthBounds.top
            val dayTopY = topY + monthH + gapMonthDay
            val dayBaselineY = dayTopY - dayBounds.top

            canvas.drawText(monthText, leftCx, monthBaselineY, monthPaint)
            canvas.drawText(dayNumberText, leftCx, dayBaselineY, dayPaint)
        }

        drawSplitCalendarDividerAndMonthGrid(
            context = context,
            canvas = canvas,
            w = w,
            h = h,
            today = today,
            isArabic = isArabic,
            colors = colors
        )
        return bitmap
    }
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        runCatching {
            val w = PrayerGlanceWidget()
            manager.getGlanceIds(PrayerGlanceWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = QuranVerseWidget()
            manager.getGlanceIds(QuranVerseWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = HijriDateWidget()
            manager.getGlanceIds(HijriDateWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = DayCardWidget()
            manager.getGlanceIds(DayCardWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = QiblaCircleWidget()
            manager.getGlanceIds(QiblaCircleWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = PrayerTimetableWidget()
            manager.getGlanceIds(PrayerTimetableWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = CalligraphyMonthWidget()
            manager.getGlanceIds(CalligraphyMonthWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = TransparentQuranVerseWidget()
            manager.getGlanceIds(TransparentQuranVerseWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = CalligraphyWeekdayWidget()
            manager.getGlanceIds(CalligraphyWeekdayWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = ThuluthWeekdaySquareWidget()
            manager.getGlanceIds(ThuluthWeekdaySquareWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = ThuluthGregorianSquareWidget()
            manager.getGlanceIds(ThuluthGregorianSquareWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = ThuluthHijriSquareWidget()
            manager.getGlanceIds(ThuluthHijriSquareWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = ModernHijriEnglishWidget()
            manager.getGlanceIds(ModernHijriEnglishWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = ModernGregorianEnglishWidget()
            manager.getGlanceIds(ModernGregorianEnglishWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = TasbihWidget()
            manager.getGlanceIds(TasbihWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = AdhkarCardWidget()
            manager.getGlanceIds(AdhkarCardWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = HadithCardWidget()
            manager.getGlanceIds(HadithCardWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = CalligraphyPrayerWidget()
            manager.getGlanceIds(CalligraphyPrayerWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = CalendarGridWeekdayWidget()
            manager.getGlanceIds(CalendarGridWeekdayWidget::class.java).forEach { w.update(context, it) }
        }
        runCatching {
            val w = CalendarGridMonthDayWidget()
            manager.getGlanceIds(CalendarGridMonthDayWidget::class.java).forEach { w.update(context, it) }
        }
    }
}
