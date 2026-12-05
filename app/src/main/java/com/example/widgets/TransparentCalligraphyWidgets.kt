package com.example.widgets

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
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
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.unit.ColorProvider
import com.example.MihrabApplication
import com.example.data.azkar.AzkarRepository
import com.example.data.preferences.WidgetLabelIds
import com.example.domain.calendar.HijriCalendarEngine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Widget 1: M3 Expressive organic pebble card showing faded day-of-month stacked behind
 * Dima Thuluth Arabic month calligraphy (shadow-free) with optional date line below.
 * Tapping opens the phone's default Calendar app; bottom date visibility is controlled in Settings -> Widgets.
 */
class CalligraphyMonthWidget : GlanceAppWidget() {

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
            val scale = context.resources.displayMetrics.density.coerceIn(2.0f, 3.2f)
            val widthDp = size.width.value.takeIf { it > 1f } ?: 260f
            val heightDp = size.height.value.takeIf { it > 1f } ?: 120f
            val widthPx = (widthDp * scale).roundToInt()
            val heightPx = (heightDp * scale).roundToInt()

            val bitmap = WidgetShapeRenderer.createTransparentMonthDateBitmap(
                context = context,
                widthPx = widthPx,
                heightPx = heightPx,
                today = today,
                hijri = hijri,
                showBottomDate = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_MONTH),
                colors = palette
            )
            val contentDesc = "${today.dayOfMonth} ${WidgetShapeRenderer.gregorianMonthPlainAr(today.monthValue)}, " +
                "${hijri.day} ${HijriCalendarEngine.monthName(hijri.month, true)} ${hijri.year}"

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.primaryContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(clickAction)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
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

class CalligraphyMonthWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalligraphyMonthWidget()
}

/**
 * Widget 2: M3 Expressive scalloped pillow card with ornate Quran brackets around QCF1-Madina
 * Arabic Ayah + calligraphic Surah name & Ayah rosette pill underneath.
 * Tapping cycles to the next Quran Ayah (does not open app).
 */
class TransparentQuranVerseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val glancePrefs = currentState<Preferences>()
            val verses = AzkarRepository.dailyVerses
            val rawIndex = glancePrefs[GLANCE_VERSE_INDEX_KEY] ?: prefs.quranWidgetVerseIndex
            val index = ((rawIndex % verses.size) + verses.size) % verses.size
            val verse = verses[index]
            val palette = WidgetThemeResolver.resolve(context, prefs)

            val size = LocalSize.current
            val scale = context.resources.displayMetrics.density.coerceIn(2.0f, 3.2f)
            val widthDp = size.width.value.takeIf { it > 1f } ?: 300f
            val heightDp = size.height.value.takeIf { it > 1f } ?: 88f
            val widthPx = (widthDp * scale).roundToInt()
            val heightPx = (heightDp * scale).roundToInt()

            val bitmap = WidgetShapeRenderer.createTransparentQuranAyahBitmap(
                context = context,
                widthPx = widthPx,
                heightPx = heightPx,
                verse = verse,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_QURAN),
                colors = palette
            )
            val tapAction = actionRunCallback<ChangeQuranVerseAction>()

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.surfaceContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(tapAction)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = "${verse.arabicText} — ${verse.referenceAr}",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

class TransparentQuranVerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TransparentQuranVerseWidget()
}

/**
 * Widget 3: M3 Expressive layered squircle card showing Dima Thuluth Arabic weekday calligraphy
 * (shadow-free) with optional Gregorian • Hijri date line directly below.
 * Tapping opens the phone's default Calendar app; bottom date visibility is controlled in Settings -> Widgets.
 */
class CalligraphyWeekdayWidget : GlanceAppWidget() {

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
            val scale = context.resources.displayMetrics.density.coerceIn(2.0f, 3.2f)
            val widthDp = size.width.value.takeIf { it > 1f } ?: 260f
            val heightDp = size.height.value.takeIf { it > 1f } ?: 120f
            val widthPx = (widthDp * scale).roundToInt()
            val heightPx = (heightDp * scale).roundToInt()

            val bitmap = WidgetShapeRenderer.createTransparentWeekdayBitmap(
                context = context,
                widthPx = widthPx,
                heightPx = heightPx,
                today = today,
                hijri = hijri,
                showBottomDate = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_WEEKDAY),
                colors = palette
            )
            val contentDesc = "${WidgetShapeRenderer.weekdayPlainAr(today.dayOfWeek)} — " +
                "${today.dayOfMonth} ${WidgetShapeRenderer.gregorianMonthPlainAr(today.monthValue)}, " +
                "${hijri.day} ${HijriCalendarEngine.monthName(hijri.month, true)}"

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.primaryContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(clickAction)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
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

class CalligraphyWeekdayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalligraphyWeekdayWidget()
}
