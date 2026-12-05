package com.example.widgets

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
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
import com.example.core.i18n.AppLanguage
import com.example.data.preferences.WidgetLabelIds
import com.example.domain.calendar.HijriCalendarEngine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Wide 4x2 split calendar grid widget (Left: Weekday spotlight + Gregorian & Hijri labels;
 * Right: 7-column monthly grid). Uses the app's bundled Bricolage Grotesque, Roboto Flex, and
 * Noto Sans Arabic fonts, and opens the phone's system Calendar app on tap.
 */
class CalendarGridWeekdayWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val isArabic = prefs.language == AppLanguage.ARABIC
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
            val palette = WidgetThemeResolver.resolve(context, prefs)

            val size = LocalSize.current
            val scale = context.resources.displayMetrics.density.coerceIn(2.0f, 3.2f)
            val widthDp = size.width.value.takeIf { it > 1f } ?: 320f
            val heightDp = size.height.value.takeIf { it > 1f } ?: 145f
            val widthPx = (widthDp * scale).roundToInt()
            val heightPx = (heightDp * scale).roundToInt()

            val bitmap = WidgetShapeRenderer.createCalendarGridWeekdayBitmap(
                context = context,
                widthPx = widthPx,
                heightPx = heightPx,
                today = today,
                hijri = hijri,
                isArabic = isArabic,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALENDAR_GRID_WEEKDAY)
            )
            val contentDesc = "${today.dayOfWeek}, ${today.dayOfMonth} " +
                "${WidgetShapeRenderer.gregorianMonthPlainAr(today.monthValue)}, ${hijri.formatted(isArabic)}"

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.surfaceContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(clickAction)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = contentDesc,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

class CalendarGridWeekdayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarGridWeekdayWidget()
}

/**
 * Wide 4x2 split calendar grid widget (Left: Accent Month + large Day Number + Weekday & Hijri
 * labels underneath; Right: 7-column monthly grid). Uses the app's bundled Bricolage Grotesque,
 * Roboto Flex, and Noto Sans Arabic fonts, and opens the phone's system Calendar app on tap.
 */
class CalendarGridMonthDayWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openPhoneCalendarAction(context)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val isArabic = prefs.language == AppLanguage.ARABIC
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val today = LocalDate.now(zoneId)
            val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
            val palette = WidgetThemeResolver.resolve(context, prefs)

            val size = LocalSize.current
            val scale = context.resources.displayMetrics.density.coerceIn(2.0f, 3.2f)
            val widthDp = size.width.value.takeIf { it > 1f } ?: 320f
            val heightDp = size.height.value.takeIf { it > 1f } ?: 145f
            val widthPx = (widthDp * scale).roundToInt()
            val heightPx = (heightDp * scale).roundToInt()

            val bitmap = WidgetShapeRenderer.createCalendarGridMonthDayBitmap(
                context = context,
                widthPx = widthPx,
                heightPx = heightPx,
                today = today,
                hijri = hijri,
                isArabic = isArabic,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALENDAR_GRID_MONTH_DAY)
            )
            val contentDesc = "${today.dayOfMonth} ${today.month}, ${today.dayOfWeek}, ${hijri.formatted(isArabic)}"

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.surfaceContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(clickAction)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = contentDesc,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

class CalendarGridMonthDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarGridMonthDayWidget()
}
