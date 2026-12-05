package com.example.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AppContainer
import com.example.core.i18n.AppLanguage
import com.example.data.cities.CityOption
import com.example.data.local.WeatherCacheEntity
import com.example.data.preferences.AdhanSoundStyle
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.defaultSystemLanguage
import com.example.data.preferences.resolveContextLocale
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.calendar.HijriDate
import com.example.domain.calendar.UpcomingOccasion
import com.example.domain.prayer.AsrMethod
import com.example.domain.prayer.CalculationMethod
import com.example.domain.prayer.DailyPrayerTimes
import com.example.domain.prayer.HighLatitudeRule
import com.example.domain.prayer.NextPrayerInfo
import com.example.domain.prayer.PrayerTimeCalculator
import com.example.domain.prayer.PrayerType
import com.example.domain.qibla.QiblaCalculator
import com.example.notifications.PrayerAlarmScheduler
import com.example.sensors.CompassSensorState
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.ThemeMode
import com.example.widgets.PrayerGlanceWidget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class MainUiState(
    val prefs: UserPreferences = UserPreferences(),
    val now: ZonedDateTime = ZonedDateTime.now(),
    val dailyPrayerTimes: DailyPrayerTimes,
    val nextPrayerInfo: NextPrayerInfo,
    val hijriDate: HijriDate,
    val isJumuah: Boolean,
    val daysUntilRamadan: Long,
    val upcomingOccasions: List<UpcomingOccasion>,
    val completedPrayersToday: Set<PrayerType> = emptySet(),
    val streakDays: Int = 0,
    val weather: WeatherCacheEntity? = null,
    val compassState: CompassSensorState = CompassSensorState(),
    val qiblaBearing: Double = 0.0,
    val distanceToKaabaKm: Double = 0.0,
    val isAdhanPlaying: Boolean = false,
    val isDetectingGps: Boolean = false,
    val gpsMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val app: Application,
    private val container: AppContainer
) : AndroidViewModel(app) {

    private val isDetectingGps = MutableStateFlow(false)
    private val gpsMessage = MutableStateFlow<String?>(null)
    val isDetectingGpsState: StateFlow<Boolean> = isDetectingGps
    val gpsMessageState: StateFlow<String?> = gpsMessage

    private data class DayCalculationKey(
        val date: LocalDate,
        val zoneId: ZoneId,
        val params: PrayerTimeCalculator.Params,
        val hijriOffsetDays: Int,
        val latitude: Double,
        val longitude: Double
    )

    private data class DayCalculationResult(
        val key: DayCalculationKey,
        val todayTimes: DailyPrayerTimes,
        val tomorrowTimes: DailyPrayerTimes,
        val yesterdayTimes: DailyPrayerTimes,
        val hijri: HijriDate,
        val isJumuah: Boolean,
        val daysRamadan: Long,
        val occasions: List<UpcomingOccasion>,
        val qiblaBearing: Double,
        val distanceKm: Double
    )

    @Volatile
    private var cachedDayCalculation: DayCalculationResult? = null

    private val tickerFlow = flow {
        while (true) {
            val nowMs = System.currentTimeMillis()
            emit(nowMs)
            val msUntilNextMinute = (60_000L - (nowMs % 60_000L)) + 40L
            delay(msUntilNextMinute.coerceIn(1_000L, 60_100L))
        }
    }

    private val prefsFlow = container.preferencesDataStore.preferencesFlow

    /**
     * Compass sensor stream is collected ONLY by screens that actually display live compass data
     * (Qibla & Settings sensor diagnostics) so magnetometer/accelerometer hardware stays off elsewhere.
     */
    val compassState: StateFlow<CompassSensorState> = prefsFlow
        .map { it.latitude to it.longitude }
        .distinctUntilChanged()
        .flatMapLatest { (lat, lon) ->
            container.qiblaSensorManager.observeCompass(lat, lon)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2000L),
            initialValue = CompassSensorState()
        )

    private val completedTodayFlow = prefsFlow
        .map { runCatching { ZoneId.of(it.timezoneId) }.getOrElse { ZoneId.systemDefault() } }
        .distinctUntilChanged()
        .flatMapLatest { zoneId ->
            container.prayerTrackerRepository.observeCompletedForDate(LocalDate.now(zoneId))
        }

    private val startupSnapshot: UserPreferences? =
        container.preferencesDataStore.readStartupSnapshotOrNull()
    private val requiresAsyncPrefsLoad: Boolean =
        startupSnapshot == null && container.preferencesDataStore.hasLegacyDataStoreFile()

    private val initialPrefs: UserPreferences = startupSnapshot ?: UserPreferences(
        language = defaultSystemLanguage(resolveContextLocale(app))
    )

    val loadedPreferences: StateFlow<UserPreferences?> = prefsFlow
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = if (requiresAsyncPrefsLoad) null else initialPrefs
        )

    val preferences: StateFlow<UserPreferences> = loadedPreferences
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = initialPrefs
        )

    private val initialState: MainUiState = buildUiState(
        prefs = initialPrefs,
        completedToday = emptySet(),
        streakDays = 0,
        weather = null,
        isAdhanPlaying = false,
        detectingGps = false,
        gpsMsg = null
    )

    val uiState: StateFlow<MainUiState> = combine(
        loadedPreferences.filterNotNull(),
        tickerFlow,
        completedTodayFlow.onStart { emit(emptySet()) },
        container.prayerTrackerRepository.observeStreakDays().onStart { emit(0) },
        container.weatherRepository.observeWeather().onStart { emit(null) },
        container.adhanAudioManager.isPlaying,
        isDetectingGps,
        gpsMessage
    ) { values ->
        val prefs = values[0] as UserPreferences
        val completed = values[2] as Set<PrayerType>
        val streak = values[3] as Int
        val weather = values[4] as WeatherCacheEntity?
        val adhanPlaying = values[5] as Boolean
        val detecting = values[6] as Boolean
        val gpsMsg = values[7] as String?

        buildUiState(
            prefs = prefs,
            completedToday = completed,
            streakDays = streak,
            weather = weather,
            isAdhanPlaying = adhanPlaying,
            detectingGps = detecting,
            gpsMsg = gpsMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = initialState
    )

    init {
        // Reschedule prayer alarms only when schedule/notification preferences actually change
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            prefsFlow
                .distinctUntilChanged { old, new ->
                    old.latitude == new.latitude &&
                        old.longitude == new.longitude &&
                        old.timezoneId == new.timezoneId &&
                        old.calculationMethod == new.calculationMethod &&
                        old.asrMethod == new.asrMethod &&
                        old.highLatitudeRule == new.highLatitudeRule &&
                        old.offsets == new.offsets &&
                        old.hijriOffsetDays == new.hijriOffsetDays &&
                        old.notifyFajr == new.notifyFajr &&
                        old.notifyDhuhr == new.notifyDhuhr &&
                        old.notifyAsr == new.notifyAsr &&
                        old.notifyMaghrib == new.notifyMaghrib &&
                        old.notifyIsha == new.notifyIsha &&
                        old.adhanStyle == new.adhanStyle &&
                        old.vibrationEnabled == new.vibrationEnabled &&
                        old.reminderMinutesBefore == new.reminderMinutesBefore &&
                        old.language == new.language &&
                        old.use24Hour == new.use24Hour &&
                        old.cityName == new.cityName
                }
                .collect { prefs ->
                    runCatching { PrayerAlarmScheduler.scheduleUpcomingPrayers(app, prefs) }
                }
        }

        // Refresh Glance widgets only when visual/calendar/prayer widget preferences change
        // (never triggered by Quran page turns, Tasbeeh counts, or reader settings)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            prefsFlow
                .distinctUntilChanged { old, new ->
                    old.themeMode == new.themeMode &&
                        old.dynamicColor == new.dynamicColor &&
                        old.amoledDark == new.amoledDark &&
                        old.palette == new.palette &&
                        old.language == new.language &&
                        old.use24Hour == new.use24Hour &&
                        old.hijriOffsetDays == new.hijriOffsetDays &&
                        old.latitude == new.latitude &&
                        old.longitude == new.longitude &&
                        old.cityName == new.cityName &&
                        old.timezoneId == new.timezoneId &&
                        old.calculationMethod == new.calculationMethod &&
                        old.asrMethod == new.asrMethod &&
                        old.highLatitudeRule == new.highLatitudeRule &&
                        old.offsets == new.offsets &&
                        old.quranWidgetVerseIndex == new.quranWidgetVerseIndex &&
                        old.monthWidgetShowBottomDate == new.monthWidgetShowBottomDate &&
                        old.weekdayWidgetShowBottomDate == new.weekdayWidgetShowBottomDate &&
                        old.hiddenWidgetLabels == new.hiddenWidgetLabels
                }
                .collect {
                    runCatching { PrayerGlanceWidget.updateAllWidgets(app) }
                }
        }

        // Refresh weather only when coordinates actually change
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            prefsFlow
                .map { it.latitude to it.longitude }
                .distinctUntilChanged()
                .collect { (lat, lon) ->
                    runCatching { container.weatherRepository.refreshWeatherIfNeeded(lat, lon) }
                }
        }
    }

    private fun resolveDayCalculation(
        today: LocalDate,
        zoneId: ZoneId,
        prefs: UserPreferences
    ): DayCalculationResult {
        val params = PrayerTimeCalculator.Params(
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            method = prefs.calculationMethod,
            asrMethod = prefs.asrMethod,
            highLatitudeRule = prefs.highLatitudeRule,
            offsets = prefs.offsets,
            hijriAdjustmentDays = prefs.hijriOffsetDays
        )
        val key = DayCalculationKey(
            date = today,
            zoneId = zoneId,
            params = params,
            hijriOffsetDays = prefs.hijriOffsetDays,
            latitude = prefs.latitude,
            longitude = prefs.longitude
        )
        cachedDayCalculation?.let { cached ->
            if (cached.key == key) return cached
        }
        val todayTimes = PrayerTimeCalculator.calculate(today, zoneId, params)
        val tomorrowTimes = PrayerTimeCalculator.calculate(today.plusDays(1), zoneId, params)
        val yesterdayTimes = PrayerTimeCalculator.calculate(today.minusDays(1), zoneId, params)
        val hijri = HijriCalendarEngine.fromGregorian(today, prefs.hijriOffsetDays)
        val isJumuah = HijriCalendarEngine.isJumuah(today)
        val daysRamadan = HijriCalendarEngine.daysUntilRamadan(today, prefs.hijriOffsetDays)
        val occasions = HijriCalendarEngine.upcomingOccasions(today, prefs.hijriOffsetDays)
        val qiblaBearing = QiblaCalculator.calculateQiblaBearing(prefs.latitude, prefs.longitude)
        val distanceKm = QiblaCalculator.distanceToKaabaKm(prefs.latitude, prefs.longitude)
        return DayCalculationResult(
            key = key,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            yesterdayTimes = yesterdayTimes,
            hijri = hijri,
            isJumuah = isJumuah,
            daysRamadan = daysRamadan,
            occasions = occasions,
            qiblaBearing = qiblaBearing,
            distanceKm = distanceKm
        ).also { cachedDayCalculation = it }
    }

    private fun buildUiState(
        prefs: UserPreferences,
        completedToday: Set<PrayerType>,
        streakDays: Int,
        weather: WeatherCacheEntity?,
        isAdhanPlaying: Boolean,
        detectingGps: Boolean,
        gpsMsg: String?
    ): MainUiState {
        val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
        val now = ZonedDateTime.now(zoneId)
        val today = now.toLocalDate()
        val dayCalc = resolveDayCalculation(today, zoneId, prefs)
        val next = PrayerTimeCalculator.resolveNextPrayer(
            now,
            dayCalc.todayTimes,
            dayCalc.tomorrowTimes,
            dayCalc.yesterdayTimes
        )

        return MainUiState(
            prefs = prefs,
            now = now,
            dailyPrayerTimes = dayCalc.todayTimes,
            nextPrayerInfo = next,
            hijriDate = dayCalc.hijri,
            isJumuah = dayCalc.isJumuah,
            daysUntilRamadan = dayCalc.daysRamadan,
            upcomingOccasions = dayCalc.occasions,
            completedPrayersToday = completedToday,
            streakDays = streakDays,
            weather = weather,
            qiblaBearing = dayCalc.qiblaBearing,
            distanceToKaabaKm = dayCalc.distanceKm,
            isAdhanPlaying = isAdhanPlaying,
            isDetectingGps = detectingGps,
            gpsMessage = gpsMsg
        )
    }

    fun calculateDayPrayers(date: LocalDate): DailyPrayerTimes {
        val prefs = uiState.value.prefs
        val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
        return PrayerTimeCalculator.calculate(
            date = date,
            zoneId = zoneId,
            params = PrayerTimeCalculator.Params(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod,
                highLatitudeRule = prefs.highLatitudeRule,
                offsets = prefs.offsets,
                hijriAdjustmentDays = prefs.hijriOffsetDays
            )
        )
    }

    fun calculateMonthPrayers(year: Int, month: Int): List<DailyPrayerTimes> {
        val prefs = uiState.value.prefs
        val zoneId = runCatching { ZoneId.of(prefs.timezoneId) }.getOrElse { ZoneId.systemDefault() }
        return PrayerTimeCalculator.calculateMonth(
            year = year,
            month = month,
            zoneId = zoneId,
            params = PrayerTimeCalculator.Params(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod,
                highLatitudeRule = prefs.highLatitudeRule,
                offsets = prefs.offsets,
                hijriAdjustmentDays = prefs.hijriOffsetDays
            )
        )
    }

    fun detectGpsLocation() {
        viewModelScope.launch {
            isDetectingGps.value = true
            gpsMessage.value = null
            val result = container.locationService.detectCurrentLocation()
            result.onSuccess { resolved ->
                container.preferencesDataStore.updateLocation(
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                    cityName = resolved.cityName,
                    countryName = resolved.countryName,
                    timezoneId = resolved.timezoneId,
                    isGps = true
                )
            }.onFailure { err ->
                gpsMessage.value = err.localizedMessage ?: "GPS unavailable"
            }
            isDetectingGps.value = false
        }
    }

    fun clearGpsMessage() {
        gpsMessage.value = null
    }

    fun selectCity(city: CityOption, applySuggestedMethod: Boolean = true) {
        viewModelScope.launch {
            val isAr = uiState.value.prefs.language == AppLanguage.ARABIC
            container.preferencesDataStore.updateLocation(
                latitude = city.latitude,
                longitude = city.longitude,
                cityName = if (isAr) city.nameAr else city.nameEn,
                countryName = if (isAr) city.countryAr else city.countryEn,
                timezoneId = city.timezoneId,
                isGps = false
            )
            if (applySuggestedMethod) {
                container.preferencesDataStore.updateCalculationMethod(city.suggestedMethod)
            }
        }
    }

    fun togglePrayerCompleted(type: PrayerType) {
        viewModelScope.launch {
            val today = uiState.value.now.toLocalDate()
            val alreadyDone = uiState.value.completedPrayersToday.contains(type)
            container.prayerTrackerRepository.togglePrayerCompleted(today, type, !alreadyDone)
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        container.preferencesDataStore.updateThemeMode(mode)
    }

    fun setAmoledDark(enabled: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateAmoledDark(enabled)
    }

    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateDynamicColor(enabled)
    }

    fun setPalette(palette: AppColorPalette) = viewModelScope.launch {
        container.preferencesDataStore.updatePalette(palette)
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        container.preferencesDataStore.updateLanguage(language)
    }

    fun setCalculationMethod(method: CalculationMethod) = viewModelScope.launch {
        container.preferencesDataStore.updateCalculationMethod(method)
    }

    fun setAsrMethod(method: AsrMethod) = viewModelScope.launch {
        container.preferencesDataStore.updateAsrMethod(method)
    }

    fun setHighLatitudeRule(rule: HighLatitudeRule) = viewModelScope.launch {
        container.preferencesDataStore.updateHighLatitudeRule(rule)
    }

    fun setOffset(type: PrayerType, minutes: Int) = viewModelScope.launch {
        container.preferencesDataStore.updateOffset(type, minutes)
    }

    fun setUse24Hour(use24h: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateUse24Hour(use24h)
    }

    fun setHijriOffset(days: Int) = viewModelScope.launch {
        container.preferencesDataStore.updateHijriOffset(days)
    }

    fun setPrayerNotification(type: PrayerType, enabled: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updatePrayerNotification(type, enabled)
    }

    fun setAdhanStyle(style: AdhanSoundStyle) = viewModelScope.launch {
        container.preferencesDataStore.updateAdhanStyle(style)
    }

    fun toggleAdhanPreview() {
        if (uiState.value.isAdhanPlaying) {
            container.adhanAudioManager.stop()
        } else {
            val prefs = uiState.value.prefs
            val style = prefs.adhanStyle
            val playStyle = if (style == AdhanSoundStyle.SILENT) AdhanSoundStyle.MAQAM_HIJAZ else style
            container.adhanAudioManager.play(playStyle)
            val isArabic = prefs.language == com.example.core.i18n.AppLanguage.ARABIC
            val nextInfo = uiState.value.nextPrayerInfo
            val nextName = (if (isArabic) com.example.core.i18n.ArabicStrings else com.example.core.i18n.EnglishStrings)
                .prayerName(nextInfo.nextPrayer)
            val nextTimeFormatted = com.example.core.util.FormattingUtils.formatPrayerTime(
                nextInfo.nextTime,
                prefs.use24Hour,
                isArabic
            )
            com.example.notifications.PrayerNotificationHelper.showPrayerNotification(
                context = app,
                notificationId = 9901,
                title = if (isArabic) "حان الآن موعد صلاة $nextName" else "$nextName Prayer Time",
                body = "${prefs.cityName} • $nextTimeFormatted",
                isSilent = style == AdhanSoundStyle.SILENT,
                isReminder = false,
                vibrate = prefs.vibrationEnabled,
                soundStyle = style
            )
            com.example.notifications.PrayerNotificationHelper.updateLockScreenPrayerNotification(app, prefs)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateVibration(enabled)
    }

    fun setReminderMinutes(minutes: Int) = viewModelScope.launch {
        container.preferencesDataStore.updateReminderMinutes(minutes)
    }

    fun setMonthWidgetShowBottomDate(show: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateMonthWidgetShowBottomDate(show)
        runCatching { com.example.widgets.WidgetUpdater.updateAll(app) }
    }

    fun setWeekdayWidgetShowBottomDate(show: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateWeekdayWidgetShowBottomDate(show)
        runCatching { com.example.widgets.WidgetUpdater.updateAll(app) }
    }

    fun setWidgetLabelVisible(widgetId: String, visible: Boolean) = viewModelScope.launch {
        container.preferencesDataStore.updateWidgetLabelVisible(widgetId, visible)
        runCatching { com.example.widgets.WidgetUpdater.updateAll(app) }
    }

    fun setTasbihWidgetDhikr(index: Int) = viewModelScope.launch {
        container.preferencesDataStore.updateTasbihWidgetDhikr(index, resetCount = true)
        runCatching { com.example.widgets.TasbihWidget.updateAllInstances(app) }
    }

    fun setTasbihWidgetGoal(goal: Int) = viewModelScope.launch {
        container.preferencesDataStore.updateTasbihWidgetGoal(goal)
        runCatching { com.example.widgets.TasbihWidget.updateAllInstances(app) }
    }

    fun incrementTasbihWidget() = viewModelScope.launch {
        container.preferencesDataStore.incrementTasbihWidgetCount()
        runCatching { com.example.widgets.TasbihWidget.updateAllInstances(app) }
    }

    fun resetTasbihWidget() = viewModelScope.launch {
        container.preferencesDataStore.resetTasbihWidgetCount()
        runCatching { com.example.widgets.TasbihWidget.updateAllInstances(app) }
    }

    fun cycleAdhkarWidget() = viewModelScope.launch {
        val total = com.example.widgets.AdhkarCardWidget.itemsForCurrentPeriod().size
        container.preferencesDataStore.cycleAdhkarWidgetIndex(total)
        runCatching { com.example.widgets.AdhkarCardWidget.updateAllInstances(app) }
    }

    fun cycleHadithWidget() = viewModelScope.launch {
        val total = com.example.data.azkar.AzkarRepository.dailyHadiths.size
        container.preferencesDataStore.cycleHadithWidgetIndex(total)
        runCatching { com.example.widgets.HadithCardWidget.updateAllInstances(app) }
    }

    fun cycleQuranWidgetVerse() = viewModelScope.launch {
        val total = com.example.data.azkar.AzkarRepository.dailyVerses.size
        val nextIndex = container.preferencesDataStore.cycleQuranWidgetVerse(total)
        runCatching {
            val manager = androidx.glance.appwidget.GlanceAppWidgetManager(app)
            manager.getGlanceIds(com.example.widgets.QuranVerseWidget::class.java).forEach { id ->
                androidx.glance.appwidget.state.updateAppWidgetState(
                    app,
                    androidx.glance.state.PreferencesGlanceStateDefinition,
                    id
                ) { state ->
                    state.toMutablePreferences().apply {
                        this[com.example.widgets.GLANCE_VERSE_INDEX_KEY] = nextIndex
                    }
                }
            }
            manager.getGlanceIds(com.example.widgets.TransparentQuranVerseWidget::class.java).forEach { id ->
                androidx.glance.appwidget.state.updateAppWidgetState(
                    app,
                    androidx.glance.state.PreferencesGlanceStateDefinition,
                    id
                ) { state ->
                    state.toMutablePreferences().apply {
                        this[com.example.widgets.GLANCE_VERSE_INDEX_KEY] = nextIndex
                    }
                }
            }
            com.example.widgets.WidgetUpdater.updateAll(app)
        }
    }

    class Factory(
        private val app: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app, container) as T
        }
    }
}
