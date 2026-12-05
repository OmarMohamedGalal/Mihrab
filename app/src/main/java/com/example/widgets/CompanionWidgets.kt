package com.example.widgets

import android.content.Context
import android.os.SystemClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MihrabApplication
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ArabicStrings
import com.example.core.i18n.EnglishStrings
import com.example.data.azkar.AzkarCategory
import com.example.data.azkar.AzkarItem
import com.example.data.azkar.AzkarRepository
import com.example.data.preferences.WidgetLabelIds
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.domain.prayer.PrayerType
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TasbihWidgetDhikr(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val suggestedGoal: Int
)

val TASBIH_WIDGET_DHIKRS: List<TasbihWidgetDhikr> = listOf(
    TasbihWidgetDhikr("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah", 33),
    TasbihWidgetDhikr("alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", 33),
    TasbihWidgetDhikr("allahuakbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", 34),
    TasbihWidgetDhikr("astaghfirullah", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", 100),
    TasbihWidgetDhikr("tahlil", "لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", 100),
    TasbihWidgetDhikr("subhanallahi_wabihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdihi", 100),
    TasbihWidgetDhikr("salawat", "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ", "Salawat", 100)
)

val TASBIH_WIDGET_GOALS: List<Int> = listOf(33, 34, 99, 100, 300, 1000)

internal val GLANCE_TASBIH_DHIKR_KEY = intPreferencesKey("glance_tasbih_dhikr_index")
internal val GLANCE_TASBIH_GOAL_KEY = intPreferencesKey("glance_tasbih_goal")
internal val GLANCE_TASBIH_COUNT_KEY = intPreferencesKey("glance_tasbih_count")
internal val GLANCE_ADHKAR_INDEX_KEY = intPreferencesKey("glance_adhkar_index")
internal val GLANCE_HADITH_INDEX_KEY = intPreferencesKey("glance_hadith_index")

// ---------------------------------------------------------------------------
// 1. Tasbih Counter Widget (2x2 Square, M3, Dhikr + Goal + Restart on Goal)
// ---------------------------------------------------------------------------

class IncrementTasbihWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as MihrabApplication
        app.container.preferencesDataStore.incrementTasbihWidgetCount()
        TasbihWidget.updateAllInstances(context)
    }
}

class ResetTasbihWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as MihrabApplication
        app.container.preferencesDataStore.resetTasbihWidgetCount()
        TasbihWidget.updateAllInstances(context)
    }
}

class CycleTasbihWidgetDhikrAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as MihrabApplication
        app.container.preferencesDataStore.cycleTasbihWidgetDhikr(TASBIH_WIDGET_DHIKRS.size)
        TasbihWidget.updateAllInstances(context)
    }
}

class TasbihWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val glanceState = currentState<Preferences>()
            val dhikrIndex = ((glanceState[GLANCE_TASBIH_DHIKR_KEY] ?: prefs.tasbihWidgetDhikrIndex) %
                TASBIH_WIDGET_DHIKRS.size + TASBIH_WIDGET_DHIKRS.size) % TASBIH_WIDGET_DHIKRS.size
            val goal = (glanceState[GLANCE_TASBIH_GOAL_KEY] ?: prefs.tasbihWidgetGoal).coerceIn(1, 10000)
            val count = (glanceState[GLANCE_TASBIH_COUNT_KEY] ?: prefs.tasbihWidgetCount).coerceAtLeast(0)
            val dhikr = TASBIH_WIDGET_DHIKRS[dhikrIndex]
            val isArabic = prefs.language == AppLanguage.ARABIC
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val isCompact = size.width < 145.dp || size.height < 145.dp
            val goalReached = count >= goal
            val counterText = String.format(Locale.ENGLISH, "%03d", count)
            val showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.TASBIH)
            val watermark = WidgetShapeRenderer.createTasbihCornerWatermarkBitmap(360, palette)

            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.surfaceContainerColor))
                        .cornerRadius(28.dp)
                ) {
                    Image(
                        provider = ImageProvider(watermark),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius(28.dp)
                    )

                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = if (isCompact) 10.dp else 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showLabel) {
                            Column(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .clickable(actionRunCallback<CycleTasbihWidgetDhikrAction>())
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isArabic) dhikr.labelAr else dhikr.labelEn,
                                    style = TextStyle(
                                        color = ColorProvider(palette.onSurfaceVariantColor),
                                        fontSize = if (isCompact) 12.sp else 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                                Text(
                                    text = if (goalReached) "✓ $count / $goal" else "$count / $goal",
                                    style = TextStyle(
                                        color = ColorProvider(if (goalReached) palette.primaryColor else palette.onSurfaceVariantColor),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.defaultWeight())

                        Text(
                            text = counterText,
                            style = TextStyle(
                                color = ColorProvider(if (goalReached) palette.primaryColor else palette.onPrimaryContainerColor),
                                fontSize = if (isCompact) 34.sp else 42.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1
                        )

                        Spacer(modifier = GlanceModifier.defaultWeight())

                        if (goalReached) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(if (isCompact) 38.dp else 44.dp)
                                    .background(ColorProvider(palette.primaryColor))
                                    .cornerRadius(16.dp)
                                    .clickable(actionRunCallback<ResetTasbihWidgetAction>())
                            ) {
                                Text(
                                    text = if (isArabic) "↻  إعادة" else "↻  Restart",
                                    style = TextStyle(
                                        color = ColorProvider(palette.onPrimaryColor),
                                        fontSize = if (isCompact) 13.sp else 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(if (isCompact) 38.dp else 44.dp)
                                    .background(ColorProvider(palette.primaryContainerColor))
                                    .cornerRadius(16.dp)
                                    .clickable(actionRunCallback<IncrementTasbihWidgetAction>())
                            ) {
                                Text(
                                    text = "+",
                                    style = TextStyle(
                                        color = ColorProvider(palette.onPrimaryContainerColor),
                                        fontSize = if (isCompact) 24.sp else 28.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        suspend fun updateAllInstances(context: Context) {
            val app = context.applicationContext as MihrabApplication
            val prefs = app.container.preferencesDataStore.preferencesFlow.first()
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(TasbihWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { state ->
                    state.toMutablePreferences().apply {
                        this[GLANCE_TASBIH_DHIKR_KEY] = prefs.tasbihWidgetDhikrIndex
                        this[GLANCE_TASBIH_GOAL_KEY] = prefs.tasbihWidgetGoal
                        this[GLANCE_TASBIH_COUNT_KEY] = prefs.tasbihWidgetCount
                    }
                }
            }
            if (ids.isNotEmpty()) {
                TasbihWidget().updateAll(context)
            }
        }
    }
}

class TasbihWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasbihWidget()
}

// ---------------------------------------------------------------------------
// 2. Morning & Evening Adhkar Card Widget (2x2 Square, Left Geometric Ribbon)
// ---------------------------------------------------------------------------

class CycleAdhkarWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as MihrabApplication
        val total = AdhkarCardWidget.itemsForCurrentPeriod().size
        app.container.preferencesDataStore.cycleAdhkarWidgetIndex(total)
        AdhkarCardWidget.updateAllInstances(context)
    }
}

class AdhkarCardWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val glanceState = currentState<Preferences>()
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val hour = ZonedDateTime.now(zoneId).hour
            val morning = isMorningPeriod(hour)
            val items = itemsForCurrentPeriod(hour)
            val rawIdx = glanceState[GLANCE_ADHKAR_INDEX_KEY] ?: prefs.adhkarWidgetIndex
            val safeIdx = ((rawIdx % items.size) + items.size) % items.size
            val dhikrText = items[safeIdx]
            val isArabic = prefs.language == AppLanguage.ARABIC
            val footer = footerLabel(morning, isArabic)
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val aspect = (size.width.value / size.height.value.coerceAtLeast(1f)).coerceIn(0.65f, 1.8f)
            val bitmapH = 540
            val bitmapW = (bitmapH * aspect).toInt().coerceIn(360, 880)
            val bitmap = WidgetShapeRenderer.createAdhkarCardBitmap(
                context = context,
                widthPx = bitmapW,
                heightPx = bitmapH,
                arabicText = dhikrText,
                footerLabel = footer,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.ADHKAR)
            )

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.surfaceContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(actionRunCallback<CycleAdhkarWidgetAction>())
                ) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = footer,
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius(28.dp)
                    )
                }
            }
        }
    }

    companion object {
        private val FEATURED_TAHLIL =
            "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ."

        fun isMorningPeriod(hour: Int = LocalTime.now().hour): Boolean = hour in 4..14

        fun footerLabel(isMorning: Boolean, isArabic: Boolean): String = when {
            isMorning && isArabic -> "أذكار الصباح"
            isMorning -> "Morning Adhkar"
            isArabic -> "أذكار المساء"
            else -> "Evening Adhkar"
        }

        fun itemsForCurrentPeriod(hour: Int = LocalTime.now().hour): List<String> {
            val category = if (isMorningPeriod(hour)) AzkarCategory.MORNING else AzkarCategory.EVENING
            val conciseFromRepo = AzkarRepository.azkarItems
                .asSequence()
                .filter { it.category == category }
                .map { it.arabicText.trim() }
                .filter { it.length in 24..185 && !it.contains('\n') }
                .distinct()
                .toList()
            return buildList {
                add(FEATURED_TAHLIL)
                conciseFromRepo.forEach { text ->
                    if (text != FEATURED_TAHLIL && !text.startsWith("لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ")) {
                        add(text)
                    }
                }
            }
        }

        suspend fun updateAllInstances(context: Context) {
            val app = context.applicationContext as MihrabApplication
            val prefs = app.container.preferencesDataStore.preferencesFlow.first()
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(AdhkarCardWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { state ->
                    state.toMutablePreferences().apply {
                        this[GLANCE_ADHKAR_INDEX_KEY] = prefs.adhkarWidgetIndex
                    }
                }
            }
            if (ids.isNotEmpty()) {
                AdhkarCardWidget().updateAll(context)
            }
        }
    }
}

class AdhkarCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AdhkarCardWidget()
}

// ---------------------------------------------------------------------------
// 3. Daily Hadith Card Widget (2x2 Square, Classical Amiri + Framed Source)
// ---------------------------------------------------------------------------

class CycleHadithWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as MihrabApplication
        app.container.preferencesDataStore.cycleHadithWidgetIndex(AzkarRepository.dailyHadiths.size)
        HadithCardWidget.updateAllInstances(context)
    }
}

class HadithCardWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val glanceState = currentState<Preferences>()
            val hadiths = AzkarRepository.dailyHadiths
            val rawIdx = glanceState[GLANCE_HADITH_INDEX_KEY] ?: prefs.hadithWidgetIndex
            val safeIdx = ((rawIdx % hadiths.size) + hadiths.size) % hadiths.size
            val hadith = hadiths[safeIdx]
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val aspect = (size.width.value / size.height.value.coerceAtLeast(1f)).coerceIn(0.65f, 1.8f)
            val bitmapH = 540
            val bitmapW = (bitmapH * aspect).toInt().coerceIn(360, 880)
            val bitmap = WidgetShapeRenderer.createHadithCardBitmap(
                context = context,
                widthPx = bitmapW,
                heightPx = bitmapH,
                hadithArabic = hadith.arabicText,
                sourceLabel = hadith.sourceAr,
                colors = palette,
                showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.HADITH)
            )

            GlanceTheme {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(palette.surfaceContainerColor))
                        .cornerRadius(28.dp)
                        .clickable(actionRunCallback<CycleHadithWidgetAction>())
                ) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = hadith.sourceAr,
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius(28.dp)
                    )
                }
            }
        }
    }

    companion object {
        suspend fun updateAllInstances(context: Context) {
            val app = context.applicationContext as MihrabApplication
            val prefs = app.container.preferencesDataStore.preferencesFlow.first()
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(HadithCardWidget::class.java)
            ids.forEach { glanceId ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { state ->
                    state.toMutablePreferences().apply {
                        this[GLANCE_HADITH_INDEX_KEY] = prefs.hadithWidgetIndex
                    }
                }
            }
            if (ids.isNotEmpty()) {
                HadithCardWidget().updateAll(context)
            }
        }
    }
}

class HadithCardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HadithCardWidget()
}

// ---------------------------------------------------------------------------
// 4. Calligraphy Prayer Strip Widget (4x2 Wide, DecoType Thuluth III + Progress)
// ---------------------------------------------------------------------------

private data class CalligraphyStripPrayerCell(
    val type: PrayerType,
    val label: String,
    val timeText: String,
    val isNext: Boolean
)

class CalligraphyPrayerWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MihrabApplication
        val prefsFlow = app.container.preferencesDataStore.preferencesFlow
        val initialPrefs = prefsFlow.first()
        val clickAction = WidgetDestinations.openAppAction(context, WidgetDestinations.PRAYER)

        provideContent {
            val prefs by prefsFlow.collectAsState(initial = initialPrefs)
            val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
            val now = ZonedDateTime.now(zoneId)
            val today = LocalDate.now(zoneId)
            val params = PrayerTimeCalculator.Params(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod,
                highLatitudeRule = prefs.highLatitudeRule,
                offsets = prefs.offsets,
                hijriAdjustmentDays = prefs.hijriOffsetDays
            )
            val todayTimes = PrayerTimeCalculator.calculate(today, zoneId, params)
            val tomorrowTimes = PrayerTimeCalculator.calculate(today.plusDays(1), zoneId, params)
            val yesterdayTimes = PrayerTimeCalculator.calculate(today.minusDays(1), zoneId, params)
            val next = PrayerTimeCalculator.resolveNextPrayer(now, todayTimes, tomorrowTimes, yesterdayTimes)

            val isArabic = prefs.language == AppLanguage.ARABIC
            val strings = if (isArabic) ArabicStrings else EnglishStrings
            val palette = WidgetThemeResolver.resolve(context, prefs)
            val size = LocalSize.current
            val remainingMillis = next.remaining.toMillis().coerceAtLeast(1000L)

            val timePattern = if (prefs.use24Hour) "HH:mm" else "hh:mm"
            val timeFormatter = DateTimeFormatter.ofPattern(timePattern, Locale.ENGLISH)
            val nextTimeShort = timeFormatter.format(next.nextTime)

            val prayers = todayTimes.obligatoryEntries.map { entry ->
                val isNext = entry.type == next.nextPrayer &&
                    entry.time.toLocalDate() == next.nextTime.toLocalDate()
                CalligraphyStripPrayerCell(
                    type = entry.type,
                    label = strings.prayerName(entry.type),
                    timeText = timeFormatter.format(entry.time),
                    isNext = isNext
                )
            }

            GlanceTheme {
                CalligraphyPrayerStripContent(
                    context = context,
                    size = size,
                    palette = palette,
                    cityName = prefs.cityName,
                    showLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_PRAYER),
                    nextPrayerType = next.nextPrayer,
                    nextTimeShort = nextTimeShort,
                    remainingMillis = remainingMillis,
                    progress = next.progress,
                    prayers = prayers,
                    clickAction = clickAction
                )
            }
        }
    }

    @Composable
    private fun CalligraphyPrayerStripContent(
        context: Context,
        size: DpSize,
        palette: ResolvedWidgetPalette,
        cityName: String,
        showLabel: Boolean,
        nextPrayerType: PrayerType,
        nextTimeShort: String,
        remainingMillis: Long,
        progress: Float,
        prayers: List<CalligraphyStripPrayerCell>,
        clickAction: Action
    ) {
        val isCompactH = size.height < 145.dp
        val isNarrow = size.width < 250.dp
        val countdownSp = when {
            isNarrow -> 19f
            isCompactH -> 23f
            else -> 27f
        }
        val chronometerViews = RemoteViews(context.packageName, R.layout.widget_countdown_chronometer).apply {
            setChronometerCountDown(R.id.widget_chronometer, true)
            setChronometer(
                R.id.widget_chronometer,
                SystemClock.elapsedRealtime() + remainingMillis,
                null,
                true
            )
            setTextColor(R.id.widget_chronometer, palette.onPrimaryContainer)
            setTextViewTextSize(R.id.widget_chronometer, TypedValue.COMPLEX_UNIT_SP, countdownSp)
        }
        val calligraphyBitmap = WidgetShapeRenderer.createPrayerCalligraphyBitmap(
            context = context,
            widthPx = 440,
            heightPx = 220,
            prayerType = nextPrayerType,
            colors = palette
        )
        val progressBitmap = WidgetShapeRenderer.createPrayerProgressBarBitmap(
            widthPx = 640,
            heightPx = 14,
            progress = progress,
            colors = palette
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(palette.surfaceContainerColor))
                .cornerRadius(28.dp)
                .clickable(clickAction)
                .padding(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = if (isCompactH) 10.dp else 14.dp)
        ) {
            // Child 1: Top Header Row (Left: city + countdown + next time | Right: Thuluth calligraphy)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    if (showLabel) {
                        Text(
                            text = "➤  $cityName",
                            style = TextStyle(
                                color = ColorProvider(palette.onSurfaceVariantColor),
                                fontSize = if (isNarrow) 11.sp else 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                    }
                    AndroidRemoteViews(remoteViews = chronometerViews)
                    Spacer(modifier = GlanceModifier.height(1.dp))
                    Text(
                        text = nextTimeShort,
                        style = TextStyle(
                            color = ColorProvider(palette.onSurfaceVariantColor),
                            fontSize = if (isNarrow) 12.sp else 14.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Image(
                    provider = ImageProvider(calligraphyBitmap),
                    contentDescription = WidgetShapeRenderer.prayerCalligraphyThuluthAr(nextPrayerType),
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier
                        .width(if (isNarrow) 108.dp else 142.dp)
                        .height(if (isCompactH) 56.dp else 70.dp)
                )
            }

            // Child 2: Flexible vertical space
            Spacer(modifier = GlanceModifier.defaultWeight())

            // Child 3: 5-Prayer Row with highlighted pill around active/next prayer time
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                prayers.forEach { item ->
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = item.label,
                            style = TextStyle(
                                color = ColorProvider(if (item.isNext) palette.primaryColor else palette.onSurfaceVariantColor),
                                fontSize = if (isNarrow) 9.5.sp else 11.sp,
                                fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = if (item.isNext) {
                                GlanceModifier
                                    .background(ColorProvider(palette.primaryContainerColor))
                                    .cornerRadius(14.dp)
                                    .padding(horizontal = if (isNarrow) 5.dp else 8.dp, vertical = 3.dp)
                            } else {
                                GlanceModifier.padding(horizontal = 2.dp, vertical = 3.dp)
                            }
                        ) {
                            Text(
                                text = item.timeText,
                                style = TextStyle(
                                    color = ColorProvider(palette.onPrimaryContainerColor),
                                    fontSize = if (isNarrow) 10.sp else 12.sp,
                                    fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Child 4: Gap above progress bar
            Spacer(modifier = GlanceModifier.height(if (isCompactH) 6.dp else 9.dp))

            // Child 5: Horizontal M3 elapsed progress bar
            Image(
                provider = ImageProvider(progressBitmap),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .cornerRadius(3.dp)
            )
        }
    }
}

class CalligraphyPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalligraphyPrayerWidget()
}
