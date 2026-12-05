package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.unit.ColorProvider
import com.example.MihrabApplication
import com.example.data.preferences.WidgetLabelIds
import com.example.domain.calendar.HijriCalendarEngine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
private fun SquareCalendarWidgetCard(
    bitmap: Bitmap,
    contentDescription: String,
    backgroundColor: Color,
    clickAction: Action
) {
    GlanceTheme {
        Box(
            contentAlignment = Alignment.Center,
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(backgroundColor))
                .cornerRadius(28.dp)
                .clickable(clickAction)
                .padding(8.dp)
        ) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize()
            )
        }
    }
}

private fun resolveSquareBitmapPx(context: Context, widthDp: Float, heightDp: Float): Int {
    val scale = context.resources.displayMetrics.density.coerceIn(2.0f, 3.2f)
    val w = widthDp.takeIf { it > 1f } ?: 160f
    val h = heightDp.takeIf { it > 1f } ?: 160f
    return (min(w, h) * scale).roundToInt().coerceIn(260, 720)
}

/**
 * Square Calendar Style 1: Compact Dima Thuluth Arabic weekday with Gregorian day + month below.
 * Tapping opens the phone's default Calendar app.
 */
class ThuluthWeekdaySquareWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val sizePx = resolveSquareBitmapPx(context, size.width.value, size.height.value)

            val bitmap = WidgetShapeRenderer.createSquareThuluthWeekdayBitmap(
                context = context,
                sizePx = sizePx,
                today = today,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.THULUTH_WEEKDAY_SQUARE)
            )
            val desc = "${WidgetShapeRenderer.weekdayPlainAr(today.dayOfWeek)} " +
                "${today.dayOfMonth} ${WidgetShapeRenderer.gregorianMonthPlainAr(today.monthValue)}"

            SquareCalendarWidgetCard(
                bitmap = bitmap,
                contentDescription = desc,
                backgroundColor = palette.primaryContainerColor,
                clickAction = clickAction
            )
        }
    }
}

class ThuluthWeekdaySquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ThuluthWeekdaySquareWidget()
}

/**
 * Square Calendar Style 2: Oversized faded Arabic-Indic Gregorian day behind Dima Thuluth Gregorian month.
 * Tapping opens the phone's default Calendar app.
 */
class ThuluthGregorianSquareWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val sizePx = resolveSquareBitmapPx(context, size.width.value, size.height.value)

            val bitmap = WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(
                context = context,
                sizePx = sizePx,
                today = today,
                hijri = hijri,
                isHijri = false,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.THULUTH_GREGORIAN_SQUARE)
            )
            val desc = "${today.dayOfMonth} ${WidgetShapeRenderer.gregorianMonthPlainAr(today.monthValue)}"

            SquareCalendarWidgetCard(
                bitmap = bitmap,
                contentDescription = desc,
                backgroundColor = palette.primaryContainerColor,
                clickAction = clickAction
            )
        }
    }
}

class ThuluthGregorianSquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ThuluthGregorianSquareWidget()
}

/**
 * Square Calendar Style 3: Oversized faded Arabic-Indic Hijri day behind Dima Thuluth Hijri month.
 * Tapping opens the phone's default Calendar app.
 */
class ThuluthHijriSquareWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val sizePx = resolveSquareBitmapPx(context, size.width.value, size.height.value)

            val bitmap = WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(
                context = context,
                sizePx = sizePx,
                today = today,
                hijri = hijri,
                isHijri = true,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.THULUTH_HIJRI_SQUARE)
            )
            val desc = "${hijri.day} ${HijriCalendarEngine.monthName(hijri.month, true)}"

            SquareCalendarWidgetCard(
                bitmap = bitmap,
                contentDescription = desc,
                backgroundColor = palette.primaryContainerColor,
                clickAction = clickAction
            )
        }
    }
}

class ThuluthHijriSquareWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ThuluthHijriSquareWidget()
}

/**
 * Square Calendar Style 4: Oversized condensed Bebas Neue Hijri day behind wide-spaced Italiana 3-char Hijri code.
 * Tapping opens the phone's default Calendar app.
 */
class ModernHijriEnglishWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val sizePx = resolveSquareBitmapPx(context, size.width.value, size.height.value)

            val bitmap = WidgetShapeRenderer.createSquareModernEnglishDateBitmap(
                context = context,
                sizePx = sizePx,
                today = today,
                hijri = hijri,
                isHijri = true,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.MODERN_HIJRI_ENGLISH)
            )
            val desc = "${hijri.day} ${WidgetShapeRenderer.hijriMonthShortEn(hijri.month)}"

            SquareCalendarWidgetCard(
                bitmap = bitmap,
                contentDescription = desc,
                backgroundColor = palette.surfaceContainerColor,
                clickAction = clickAction
            )
        }
    }
}

class ModernHijriEnglishWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ModernHijriEnglishWidget()
}

/**
 * Square Calendar Style 5: Oversized condensed Bebas Neue Gregorian day behind wide-spaced Italiana 3-letter month.
 * Tapping opens the phone's default Calendar app.
 */
class ModernGregorianEnglishWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val sizePx = resolveSquareBitmapPx(context, size.width.value, size.height.value)

            val bitmap = WidgetShapeRenderer.createSquareModernEnglishDateBitmap(
                context = context,
                sizePx = sizePx,
                today = today,
                hijri = hijri,
                isHijri = false,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.MODERN_GREGORIAN_ENGLISH)
            )
            val desc = "${today.dayOfMonth} ${WidgetShapeRenderer.gregorianMonthShortEn(today.monthValue)}"

            SquareCalendarWidgetCard(
                bitmap = bitmap,
                contentDescription = desc,
                backgroundColor = palette.surfaceContainerColor,
                clickAction = clickAction
            )
        }
    }
}

class ModernGregorianEnglishWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ModernGregorianEnglishWidget()
}
