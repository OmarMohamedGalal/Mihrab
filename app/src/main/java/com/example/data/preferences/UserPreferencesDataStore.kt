package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import com.example.domain.prayer.AsrMethod
import com.example.domain.prayer.CalculationMethod
import com.example.domain.prayer.HighLatitudeRule
import com.example.domain.prayer.PrayerOffsets
import com.example.domain.prayer.PrayerType
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.io.File
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mihrab_prefs")

object WidgetLabelIds {
    const val TASBIH = "tasbih"
    const val ADHKAR = "adhkar"
    const val HADITH = "hadith"
    const val CALLIGRAPHY_PRAYER = "calligraphy_prayer"
    const val CALLIGRAPHY_MONTH = "calligraphy_month"
    const val CALLIGRAPHY_WEEKDAY = "calligraphy_weekday"
    const val THULUTH_WEEKDAY_SQUARE = "thuluth_weekday_square"
    const val THULUTH_GREGORIAN_SQUARE = "thuluth_gregorian_square"
    const val THULUTH_HIJRI_SQUARE = "thuluth_hijri_square"
    const val MODERN_HIJRI_ENGLISH = "modern_hijri_english"
    const val MODERN_GREGORIAN_ENGLISH = "modern_gregorian_english"
    const val CALLIGRAPHY_QURAN = "calligraphy_quran"
    const val NEXT_PRAYER = "next_prayer"
    const val TIMETABLE = "timetable"
    const val HIJRI_DATE = "hijri_date"
    const val DAY_CARD = "day_card"
    const val QIBLA_CIRCLE = "qibla_circle"
    const val QURAN_CLASSIC = "quran_classic"
    const val CALENDAR_GRID_WEEKDAY = "calendar_grid_weekday"
    const val CALENDAR_GRID_MONTH_DAY = "calendar_grid_month_day"

    val ALL: List<String> = listOf(
        TASBIH,
        ADHKAR,
        HADITH,
        CALLIGRAPHY_PRAYER,
        CALLIGRAPHY_MONTH,
        CALLIGRAPHY_WEEKDAY,
        THULUTH_WEEKDAY_SQUARE,
        THULUTH_GREGORIAN_SQUARE,
        THULUTH_HIJRI_SQUARE,
        MODERN_HIJRI_ENGLISH,
        MODERN_GREGORIAN_ENGLISH,
        CALLIGRAPHY_QURAN,
        NEXT_PRAYER,
        TIMETABLE,
        HIJRI_DATE,
        DAY_CARD,
        QIBLA_CIRCLE,
        QURAN_CLASSIC,
        CALENDAR_GRID_WEEKDAY,
        CALENDAR_GRID_MONTH_DAY
    )
}

fun defaultSystemLanguage(locale: Locale = Locale.getDefault()): AppLanguage {
    val lang = locale.language.orEmpty()
    return if (lang.equals("ar", ignoreCase = true) || lang.startsWith("ar", ignoreCase = true)) {
        AppLanguage.ARABIC
    } else {
        AppLanguage.ENGLISH
    }
}

fun resolveContextLocale(context: Context): Locale {
    return runCatching {
        val locales = context.resources.configuration.locales
        if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }.getOrElse { Locale.getDefault() }
}

enum class AdhanSoundStyle(val displayNameEn: String, val displayNameAr: String) {
    MAQAM_HIJAZ("Default Phone Notification Sound", "نغمة إشعارات الهاتف الافتراضية"),
    MAKKAH_HARAM("Phone Alarm Sound", "نغمة منبه الهاتف"),
    MADINAH_TONE("Phone Ringtone Sound", "نغمة رنين الهاتف"),
    SILENT("Silent Notification Only", "إشعار صامت فقط")
}

fun defaultDynamicColorEnabled(sdkInt: Int = android.os.Build.VERSION.SDK_INT): Boolean =
    sdkInt >= android.os.Build.VERSION_CODES.S

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = defaultDynamicColorEnabled(),
    val amoledDark: Boolean = false,
    val palette: AppColorPalette = AppColorPalette.TWILIGHT_PLUM,
    val language: AppLanguage = defaultSystemLanguage(),
    val calculationMethod: CalculationMethod = CalculationMethod.MWL,
    val asrMethod: AsrMethod = AsrMethod.STANDARD,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_NIGHT,
    val offsets: PrayerOffsets = PrayerOffsets(),
    val use24Hour: Boolean = false,
    val hijriOffsetDays: Int = 0,
    val latitude: Double = 21.422487,
    val longitude: Double = 39.826206,
    val cityName: String = "Makkah",
    val countryName: String = "Saudi Arabia",
    val timezoneId: String = "Asia/Riyadh",
    val isGpsLocation: Boolean = false,
    val hasExplicitLocation: Boolean = false,
    val notifyFajr: Boolean = true,
    val notifyDhuhr: Boolean = true,
    val notifyAsr: Boolean = true,
    val notifyMaghrib: Boolean = true,
    val notifyIsha: Boolean = true,
    val adhanStyle: AdhanSoundStyle = AdhanSoundStyle.MAQAM_HIJAZ,
    val vibrationEnabled: Boolean = true,
    val reminderMinutesBefore: Int = 10,
    val quranFontSizeSp: Float = 28f,
    val quranNightMode: Boolean = false,
    val showTranslation: Boolean = true,
    val quranMushafMode: Boolean = true,
    val quranSimpleScript: Boolean = false,
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val lastReadPage: Int = 1,
    val selectedReciterId: String = "ar.husary",
    val tasbeehDailyGoal: Int = 100,
    val quranWidgetVerseIndex: Int = 0,
    val monthWidgetShowBottomDate: Boolean = true,
    val weekdayWidgetShowBottomDate: Boolean = true,
    val hiddenWidgetLabels: Set<String> = emptySet(),
    val tasbihWidgetDhikrIndex: Int = 0,
    val tasbihWidgetGoal: Int = 33,
    val tasbihWidgetCount: Int = 0,
    val adhkarWidgetIndex: Int = 0,
    val hadithWidgetIndex: Int = 0
) {
    fun isPrayerNotificationEnabled(type: PrayerType): Boolean = when (type) {
        PrayerType.FAJR -> notifyFajr
        PrayerType.DHUHR -> notifyDhuhr
        PrayerType.ASR -> notifyAsr
        PrayerType.MAGHRIB -> notifyMaghrib
        PrayerType.ISHA -> notifyIsha
        PrayerType.SUNRISE -> false
    }

    fun isWidgetLabelVisible(widgetId: String): Boolean = when (widgetId) {
        WidgetLabelIds.CALLIGRAPHY_MONTH ->
            monthWidgetShowBottomDate && !hiddenWidgetLabels.contains(widgetId)
        WidgetLabelIds.CALLIGRAPHY_WEEKDAY ->
            weekdayWidgetShowBottomDate && !hiddenWidgetLabels.contains(widgetId)
        else -> !hiddenWidgetLabels.contains(widgetId)
    }
}

class UserPreferencesDataStore(private val context: Context) {

    private val snapshotPrefs by lazy {
        context.getSharedPreferences("mihrab_startup_snapshot", Context.MODE_PRIVATE)
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AMOLED_DARK = booleanPreferencesKey("amoled_dark")
        val PALETTE = stringPreferencesKey("palette")
        val LANGUAGE = stringPreferencesKey("language")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_METHOD = stringPreferencesKey("asr_method")
        val HIGH_LAT = stringPreferencesKey("high_lat")
        val OFFSET_FAJR = intPreferencesKey("offset_fajr")
        val OFFSET_SUNRISE = intPreferencesKey("offset_sunrise")
        val OFFSET_DHUHR = intPreferencesKey("offset_dhuhr")
        val OFFSET_ASR = intPreferencesKey("offset_asr")
        val OFFSET_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFFSET_ISHA = intPreferencesKey("offset_isha")
        val USE_24H = booleanPreferencesKey("use_24h")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val LAT = doublePreferencesKey("lat")
        val LON = doublePreferencesKey("lon")
        val CITY = stringPreferencesKey("city")
        val COUNTRY = stringPreferencesKey("country")
        val TIMEZONE = stringPreferencesKey("timezone")
        val IS_GPS = booleanPreferencesKey("is_gps")
        val HAS_EXPLICIT_LOC = booleanPreferencesKey("has_explicit_loc")
        val NOTIFY_FAJR = booleanPreferencesKey("notify_fajr")
        val NOTIFY_DHUHR = booleanPreferencesKey("notify_dhuhr")
        val NOTIFY_ASR = booleanPreferencesKey("notify_asr")
        val NOTIFY_MAGHRIB = booleanPreferencesKey("notify_maghrib")
        val NOTIFY_ISHA = booleanPreferencesKey("notify_isha")
        val ADHAN_STYLE = stringPreferencesKey("adhan_style")
        val VIBRATION = booleanPreferencesKey("vibration")
        val REMINDER_MIN = intPreferencesKey("reminder_min")
        val QURAN_FONT = floatPreferencesKey("quran_font")
        val QURAN_NIGHT = booleanPreferencesKey("quran_night")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
        val QURAN_MUSHAF_MODE = booleanPreferencesKey("quran_mushaf_mode")
        val QURAN_SIMPLE_SCRIPT = booleanPreferencesKey("quran_simple_script")
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_PAGE = intPreferencesKey("last_read_page")
        val RECITER = stringPreferencesKey("reciter")
        val TASBEEH_GOAL = intPreferencesKey("tasbeeh_goal")
        val QURAN_WIDGET_VERSE_INDEX = intPreferencesKey("quran_widget_verse_index")
        val MONTH_WIDGET_SHOW_BOTTOM_DATE = booleanPreferencesKey("month_widget_show_bottom_date")
        val WEEKDAY_WIDGET_SHOW_BOTTOM_DATE = booleanPreferencesKey("weekday_widget_show_bottom_date")
        val HIDDEN_WIDGET_LABELS = stringSetPreferencesKey("hidden_widget_labels")
        val TASBIH_WIDGET_DHIKR_INDEX = intPreferencesKey("tasbih_widget_dhikr_index")
        val TASBIH_WIDGET_GOAL = intPreferencesKey("tasbih_widget_goal")
        val TASBIH_WIDGET_COUNT = intPreferencesKey("tasbih_widget_count")
        val ADHKAR_WIDGET_INDEX = intPreferencesKey("adhkar_widget_index")
        val HADITH_WIDGET_INDEX = intPreferencesKey("hadith_widget_index")
    }

    private fun mapPreferences(p: Preferences): UserPreferences {
        val monthBottom = p[Keys.MONTH_WIDGET_SHOW_BOTTOM_DATE] ?: true
        val weekdayBottom = p[Keys.WEEKDAY_WIDGET_SHOW_BOTTOM_DATE] ?: true
        val hiddenLabels = (p[Keys.HIDDEN_WIDGET_LABELS] ?: emptySet()).toMutableSet().apply {
            if (!monthBottom) add(WidgetLabelIds.CALLIGRAPHY_MONTH)
            if (!weekdayBottom) add(WidgetLabelIds.CALLIGRAPHY_WEEKDAY)
        }.toSet()

        return UserPreferences(
            themeMode = enumOrDefault(p[Keys.THEME_MODE], ThemeMode.SYSTEM),
            dynamicColor = p[Keys.DYNAMIC_COLOR] ?: defaultDynamicColorEnabled(),
            amoledDark = p[Keys.AMOLED_DARK] ?: false,
            palette = enumOrDefault(p[Keys.PALETTE], AppColorPalette.TWILIGHT_PLUM),
            language = enumOrDefault(p[Keys.LANGUAGE], defaultSystemLanguage(resolveContextLocale(context))),
            calculationMethod = enumOrDefault(p[Keys.CALC_METHOD], CalculationMethod.MWL),
            asrMethod = enumOrDefault(p[Keys.ASR_METHOD], AsrMethod.STANDARD),
            highLatitudeRule = enumOrDefault(p[Keys.HIGH_LAT], HighLatitudeRule.MIDDLE_OF_NIGHT),
            offsets = PrayerOffsets(
                fajr = p[Keys.OFFSET_FAJR] ?: 0,
                sunrise = p[Keys.OFFSET_SUNRISE] ?: 0,
                dhuhr = p[Keys.OFFSET_DHUHR] ?: 0,
                asr = p[Keys.OFFSET_ASR] ?: 0,
                maghrib = p[Keys.OFFSET_MAGHRIB] ?: 0,
                isha = p[Keys.OFFSET_ISHA] ?: 0
            ),
            use24Hour = p[Keys.USE_24H] ?: false,
            hijriOffsetDays = p[Keys.HIJRI_OFFSET] ?: 0,
            latitude = p[Keys.LAT] ?: 21.422487,
            longitude = p[Keys.LON] ?: 39.826206,
            cityName = p[Keys.CITY] ?: "Makkah",
            countryName = p[Keys.COUNTRY] ?: "Saudi Arabia",
            timezoneId = p[Keys.TIMEZONE] ?: "Asia/Riyadh",
            isGpsLocation = p[Keys.IS_GPS] ?: false,
            hasExplicitLocation = p[Keys.HAS_EXPLICIT_LOC] ?: false,
            notifyFajr = p[Keys.NOTIFY_FAJR] ?: true,
            notifyDhuhr = p[Keys.NOTIFY_DHUHR] ?: true,
            notifyAsr = p[Keys.NOTIFY_ASR] ?: true,
            notifyMaghrib = p[Keys.NOTIFY_MAGHRIB] ?: true,
            notifyIsha = p[Keys.NOTIFY_ISHA] ?: true,
            adhanStyle = enumOrDefault(p[Keys.ADHAN_STYLE], AdhanSoundStyle.MAQAM_HIJAZ),
            vibrationEnabled = p[Keys.VIBRATION] ?: true,
            reminderMinutesBefore = p[Keys.REMINDER_MIN] ?: 10,
            quranFontSizeSp = p[Keys.QURAN_FONT] ?: 28f,
            quranNightMode = p[Keys.QURAN_NIGHT] ?: false,
            showTranslation = p[Keys.SHOW_TRANSLATION] ?: true,
            quranMushafMode = p[Keys.QURAN_MUSHAF_MODE] ?: true,
            quranSimpleScript = p[Keys.QURAN_SIMPLE_SCRIPT] ?: false,
            lastReadSurah = p[Keys.LAST_SURAH] ?: 1,
            lastReadAyah = p[Keys.LAST_AYAH] ?: 1,
            lastReadPage = (p[Keys.LAST_PAGE] ?: 1).coerceIn(1, 604),
            selectedReciterId = p[Keys.RECITER] ?: "ar.husary",
            tasbeehDailyGoal = p[Keys.TASBEEH_GOAL] ?: 100,
            quranWidgetVerseIndex = p[Keys.QURAN_WIDGET_VERSE_INDEX] ?: 0,
            monthWidgetShowBottomDate = monthBottom,
            weekdayWidgetShowBottomDate = weekdayBottom,
            hiddenWidgetLabels = hiddenLabels,
            tasbihWidgetDhikrIndex = (p[Keys.TASBIH_WIDGET_DHIKR_INDEX] ?: 0).coerceAtLeast(0),
            tasbihWidgetGoal = (p[Keys.TASBIH_WIDGET_GOAL] ?: 33).coerceIn(1, 10000),
            tasbihWidgetCount = (p[Keys.TASBIH_WIDGET_COUNT] ?: 0).coerceAtLeast(0),
            adhkarWidgetIndex = (p[Keys.ADHKAR_WIDGET_INDEX] ?: 0).coerceAtLeast(0),
            hadithWidgetIndex = (p[Keys.HADITH_WIDGET_INDEX] ?: 0).coerceAtLeast(0)
        )
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .map { p -> mapPreferences(p) }
        .onEach { prefs -> writeStartupSnapshot(prefs) }

    fun hasLegacyDataStoreFile(): Boolean =
        runCatching { File(context.filesDir, "datastore/mihrab_prefs.preferences_pb").exists() }
            .getOrDefault(false)

    fun readStartupSnapshotOrNull(): UserPreferences? = runCatching {
        val sp = snapshotPrefs
        if (!sp.getBoolean("initialized", false)) return null
        val defaultLang = defaultSystemLanguage(resolveContextLocale(context))
        val monthBottom = sp.getBoolean("month_bottom_date", true)
        val weekdayBottom = sp.getBoolean("weekday_bottom_date", true)
        val hidden = (sp.getStringSet("hidden_widget_labels", emptySet()) ?: emptySet())
            .toMutableSet()
            .apply {
                if (!monthBottom) add(WidgetLabelIds.CALLIGRAPHY_MONTH)
                if (!weekdayBottom) add(WidgetLabelIds.CALLIGRAPHY_WEEKDAY)
            }
            .toSet()

        UserPreferences(
            themeMode = enumOrDefault(sp.getString("theme_mode", null), ThemeMode.SYSTEM),
            dynamicColor = sp.getBoolean("dynamic_color", defaultDynamicColorEnabled()),
            amoledDark = sp.getBoolean("amoled_dark", false),
            palette = enumOrDefault(sp.getString("palette", null), AppColorPalette.TWILIGHT_PLUM),
            language = enumOrDefault(sp.getString("language", null), defaultLang),
            calculationMethod = enumOrDefault(sp.getString("calc_method", null), CalculationMethod.MWL),
            asrMethod = enumOrDefault(sp.getString("asr_method", null), AsrMethod.STANDARD),
            highLatitudeRule = enumOrDefault(sp.getString("high_lat", null), HighLatitudeRule.MIDDLE_OF_NIGHT),
            offsets = PrayerOffsets(
                fajr = sp.getInt("offset_fajr", 0),
                sunrise = sp.getInt("offset_sunrise", 0),
                dhuhr = sp.getInt("offset_dhuhr", 0),
                asr = sp.getInt("offset_asr", 0),
                maghrib = sp.getInt("offset_maghrib", 0),
                isha = sp.getInt("offset_isha", 0)
            ),
            use24Hour = sp.getBoolean("use_24h", false),
            hijriOffsetDays = sp.getInt("hijri_offset", 0),
            latitude = java.lang.Double.longBitsToDouble(
                sp.getLong("lat_bits", java.lang.Double.doubleToRawLongBits(21.422487))
            ),
            longitude = java.lang.Double.longBitsToDouble(
                sp.getLong("lon_bits", java.lang.Double.doubleToRawLongBits(39.826206))
            ),
            cityName = sp.getString("city", null) ?: "Makkah",
            countryName = sp.getString("country", null) ?: "Saudi Arabia",
            timezoneId = sp.getString("timezone", null) ?: "Asia/Riyadh",
            isGpsLocation = sp.getBoolean("is_gps", false),
            hasExplicitLocation = sp.getBoolean("has_explicit_loc", false),
            notifyFajr = sp.getBoolean("notify_fajr", true),
            notifyDhuhr = sp.getBoolean("notify_dhuhr", true),
            notifyAsr = sp.getBoolean("notify_asr", true),
            notifyMaghrib = sp.getBoolean("notify_maghrib", true),
            notifyIsha = sp.getBoolean("notify_isha", true),
            adhanStyle = enumOrDefault(sp.getString("adhan_style", null), AdhanSoundStyle.MAQAM_HIJAZ),
            vibrationEnabled = sp.getBoolean("vibration", true),
            reminderMinutesBefore = sp.getInt("reminder_min", 10),
            quranFontSizeSp = sp.getFloat("quran_font", 28f),
            quranNightMode = sp.getBoolean("quran_night", false),
            showTranslation = sp.getBoolean("show_translation", true),
            quranMushafMode = sp.getBoolean("quran_mushaf_mode", true),
            quranSimpleScript = sp.getBoolean("quran_simple_script", false),
            lastReadSurah = sp.getInt("last_surah", 1),
            lastReadAyah = sp.getInt("last_ayah", 1),
            lastReadPage = sp.getInt("last_read_page", 1).coerceIn(1, 604),
            selectedReciterId = sp.getString("reciter", null) ?: "ar.husary",
            tasbeehDailyGoal = sp.getInt("tasbeeh_goal", 100),
            quranWidgetVerseIndex = sp.getInt("quran_widget_verse_index", 0),
            monthWidgetShowBottomDate = monthBottom,
            weekdayWidgetShowBottomDate = weekdayBottom,
            hiddenWidgetLabels = hidden,
            tasbihWidgetDhikrIndex = sp.getInt("tasbih_widget_dhikr_index", 0).coerceAtLeast(0),
            tasbihWidgetGoal = sp.getInt("tasbih_widget_goal", 33).coerceIn(1, 10000),
            tasbihWidgetCount = sp.getInt("tasbih_widget_count", 0).coerceAtLeast(0),
            adhkarWidgetIndex = sp.getInt("adhkar_widget_index", 0).coerceAtLeast(0),
            hadithWidgetIndex = sp.getInt("hadith_widget_index", 0).coerceAtLeast(0)
        )
    }.getOrNull()

    private fun writeStartupSnapshot(prefs: UserPreferences) {
        runCatching {
            snapshotPrefs.edit()
                .putBoolean("initialized", true)
                .putString("theme_mode", prefs.themeMode.name)
                .putBoolean("dynamic_color", prefs.dynamicColor)
                .putBoolean("amoled_dark", prefs.amoledDark)
                .putString("palette", prefs.palette.name)
                .putString("language", prefs.language.name)
                .putString("calc_method", prefs.calculationMethod.name)
                .putString("asr_method", prefs.asrMethod.name)
                .putString("high_lat", prefs.highLatitudeRule.name)
                .putInt("offset_fajr", prefs.offsets.fajr)
                .putInt("offset_sunrise", prefs.offsets.sunrise)
                .putInt("offset_dhuhr", prefs.offsets.dhuhr)
                .putInt("offset_asr", prefs.offsets.asr)
                .putInt("offset_maghrib", prefs.offsets.maghrib)
                .putInt("offset_isha", prefs.offsets.isha)
                .putBoolean("use_24h", prefs.use24Hour)
                .putInt("hijri_offset", prefs.hijriOffsetDays)
                .putLong("lat_bits", java.lang.Double.doubleToRawLongBits(prefs.latitude))
                .putLong("lon_bits", java.lang.Double.doubleToRawLongBits(prefs.longitude))
                .putString("city", prefs.cityName)
                .putString("country", prefs.countryName)
                .putString("timezone", prefs.timezoneId)
                .putBoolean("is_gps", prefs.isGpsLocation)
                .putBoolean("has_explicit_loc", prefs.hasExplicitLocation)
                .putBoolean("notify_fajr", prefs.notifyFajr)
                .putBoolean("notify_dhuhr", prefs.notifyDhuhr)
                .putBoolean("notify_asr", prefs.notifyAsr)
                .putBoolean("notify_maghrib", prefs.notifyMaghrib)
                .putBoolean("notify_isha", prefs.notifyIsha)
                .putString("adhan_style", prefs.adhanStyle.name)
                .putBoolean("vibration", prefs.vibrationEnabled)
                .putInt("reminder_min", prefs.reminderMinutesBefore)
                .putFloat("quran_font", prefs.quranFontSizeSp)
                .putBoolean("quran_night", prefs.quranNightMode)
                .putBoolean("show_translation", prefs.showTranslation)
                .putBoolean("quran_mushaf_mode", prefs.quranMushafMode)
                .putBoolean("quran_simple_script", prefs.quranSimpleScript)
                .putInt("last_surah", prefs.lastReadSurah)
                .putInt("last_ayah", prefs.lastReadAyah)
                .putInt("last_read_page", prefs.lastReadPage)
                .putString("reciter", prefs.selectedReciterId)
                .putInt("tasbeeh_goal", prefs.tasbeehDailyGoal)
                .putInt("quran_widget_verse_index", prefs.quranWidgetVerseIndex)
                .putBoolean("month_bottom_date", prefs.monthWidgetShowBottomDate)
                .putBoolean("weekday_bottom_date", prefs.weekdayWidgetShowBottomDate)
                .putStringSet("hidden_widget_labels", prefs.hiddenWidgetLabels.toSet())
                .putInt("tasbih_widget_dhikr_index", prefs.tasbihWidgetDhikrIndex)
                .putInt("tasbih_widget_goal", prefs.tasbihWidgetGoal)
                .putInt("tasbih_widget_count", prefs.tasbihWidgetCount)
                .putInt("adhkar_widget_index", prefs.adhkarWidgetIndex)
                .putInt("hadith_widget_index", prefs.hadithWidgetIndex)
                .apply()
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) = edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun updateDynamicColor(enabled: Boolean) = edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun updateAmoledDark(enabled: Boolean) = edit { it[Keys.AMOLED_DARK] = enabled }
    suspend fun updatePalette(palette: AppColorPalette) = edit { it[Keys.PALETTE] = palette.name }
    suspend fun updateLanguage(language: AppLanguage) = edit { it[Keys.LANGUAGE] = language.name }
    suspend fun updateCalculationMethod(method: CalculationMethod) = edit { it[Keys.CALC_METHOD] = method.name }
    suspend fun updateAsrMethod(method: AsrMethod) = edit { it[Keys.ASR_METHOD] = method.name }
    suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) = edit { it[Keys.HIGH_LAT] = rule.name }
    suspend fun updateUse24Hour(use24h: Boolean) = edit { it[Keys.USE_24H] = use24h }
    suspend fun updateHijriOffset(days: Int) = edit { it[Keys.HIJRI_OFFSET] = days.coerceIn(-2, 2) }
    suspend fun updateAdhanStyle(style: AdhanSoundStyle) = edit { it[Keys.ADHAN_STYLE] = style.name }
    suspend fun updateVibration(enabled: Boolean) = edit { it[Keys.VIBRATION] = enabled }
    suspend fun updateReminderMinutes(minutes: Int) = edit { it[Keys.REMINDER_MIN] = minutes.coerceIn(0, 45) }
    suspend fun updateQuranFontSize(sizeSp: Float) = edit { it[Keys.QURAN_FONT] = sizeSp.coerceIn(20f, 44f) }
    suspend fun updateQuranNightMode(enabled: Boolean) = edit { it[Keys.QURAN_NIGHT] = enabled }
    suspend fun updateShowTranslation(show: Boolean) = edit { it[Keys.SHOW_TRANSLATION] = show }
    suspend fun updateQuranMushafMode(enabled: Boolean) = edit { it[Keys.QURAN_MUSHAF_MODE] = enabled }
    suspend fun updateQuranSimpleScript(simple: Boolean) = edit { it[Keys.QURAN_SIMPLE_SCRIPT] = simple }
    suspend fun updateReciter(reciterId: String) = edit { it[Keys.RECITER] = reciterId }
    suspend fun updateTasbeehGoal(goal: Int) = edit { it[Keys.TASBEEH_GOAL] = goal.coerceIn(10, 5000) }

    suspend fun cycleQuranWidgetVerse(verseCount: Int): Int {
        var nextIdx = 0
        edit { prefs ->
            val current = prefs[Keys.QURAN_WIDGET_VERSE_INDEX] ?: 0
            nextIdx = if (verseCount > 0) (current + 1) % verseCount else 0
            prefs[Keys.QURAN_WIDGET_VERSE_INDEX] = nextIdx
        }
        return nextIdx
    }

    suspend fun updateMonthWidgetShowBottomDate(show: Boolean) = edit { prefs ->
        prefs[Keys.MONTH_WIDGET_SHOW_BOTTOM_DATE] = show
        val updatedHidden = (prefs[Keys.HIDDEN_WIDGET_LABELS] ?: emptySet()).toMutableSet()
        if (show) updatedHidden.remove(WidgetLabelIds.CALLIGRAPHY_MONTH) else updatedHidden.add(WidgetLabelIds.CALLIGRAPHY_MONTH)
        prefs[Keys.HIDDEN_WIDGET_LABELS] = updatedHidden
    }

    suspend fun updateWeekdayWidgetShowBottomDate(show: Boolean) = edit { prefs ->
        prefs[Keys.WEEKDAY_WIDGET_SHOW_BOTTOM_DATE] = show
        val updatedHidden = (prefs[Keys.HIDDEN_WIDGET_LABELS] ?: emptySet()).toMutableSet()
        if (show) updatedHidden.remove(WidgetLabelIds.CALLIGRAPHY_WEEKDAY) else updatedHidden.add(WidgetLabelIds.CALLIGRAPHY_WEEKDAY)
        prefs[Keys.HIDDEN_WIDGET_LABELS] = updatedHidden
    }

    suspend fun updateWidgetLabelVisible(widgetId: String, visible: Boolean) = edit { prefs ->
        val updatedHidden = (prefs[Keys.HIDDEN_WIDGET_LABELS] ?: emptySet()).toMutableSet()
        if (visible) updatedHidden.remove(widgetId) else updatedHidden.add(widgetId)
        prefs[Keys.HIDDEN_WIDGET_LABELS] = updatedHidden
        when (widgetId) {
            WidgetLabelIds.CALLIGRAPHY_MONTH -> prefs[Keys.MONTH_WIDGET_SHOW_BOTTOM_DATE] = visible
            WidgetLabelIds.CALLIGRAPHY_WEEKDAY -> prefs[Keys.WEEKDAY_WIDGET_SHOW_BOTTOM_DATE] = visible
        }
    }

    suspend fun toggleMonthWidgetBottomDate(): Boolean {
        var nextValue = true
        edit { prefs ->
            val current = prefs[Keys.MONTH_WIDGET_SHOW_BOTTOM_DATE] ?: true
            nextValue = !current
            prefs[Keys.MONTH_WIDGET_SHOW_BOTTOM_DATE] = nextValue
            val updatedHidden = (prefs[Keys.HIDDEN_WIDGET_LABELS] ?: emptySet()).toMutableSet()
            if (nextValue) updatedHidden.remove(WidgetLabelIds.CALLIGRAPHY_MONTH) else updatedHidden.add(WidgetLabelIds.CALLIGRAPHY_MONTH)
            prefs[Keys.HIDDEN_WIDGET_LABELS] = updatedHidden
        }
        return nextValue
    }

    suspend fun toggleWeekdayWidgetBottomDate(): Boolean {
        var nextValue = true
        edit { prefs ->
            val current = prefs[Keys.WEEKDAY_WIDGET_SHOW_BOTTOM_DATE] ?: true
            nextValue = !current
            prefs[Keys.WEEKDAY_WIDGET_SHOW_BOTTOM_DATE] = nextValue
            val updatedHidden = (prefs[Keys.HIDDEN_WIDGET_LABELS] ?: emptySet()).toMutableSet()
            if (nextValue) updatedHidden.remove(WidgetLabelIds.CALLIGRAPHY_WEEKDAY) else updatedHidden.add(WidgetLabelIds.CALLIGRAPHY_WEEKDAY)
            prefs[Keys.HIDDEN_WIDGET_LABELS] = updatedHidden
        }
        return nextValue
    }

    suspend fun updateTasbihWidgetDhikr(index: Int, resetCount: Boolean = true) = edit { prefs ->
        prefs[Keys.TASBIH_WIDGET_DHIKR_INDEX] = index.coerceAtLeast(0)
        if (resetCount) prefs[Keys.TASBIH_WIDGET_COUNT] = 0
    }

    suspend fun updateTasbihWidgetGoal(goal: Int) = edit { prefs ->
        val safeGoal = goal.coerceIn(1, 10000)
        prefs[Keys.TASBIH_WIDGET_GOAL] = safeGoal
        val current = prefs[Keys.TASBIH_WIDGET_COUNT] ?: 0
        if (current > safeGoal) {
            prefs[Keys.TASBIH_WIDGET_COUNT] = 0
        }
    }

    suspend fun incrementTasbihWidgetCount(): Int {
        var updated = 0
        edit { prefs ->
            val goal = (prefs[Keys.TASBIH_WIDGET_GOAL] ?: 33).coerceIn(1, 10000)
            val current = (prefs[Keys.TASBIH_WIDGET_COUNT] ?: 0).coerceAtLeast(0)
            updated = if (current < goal) current + 1 else goal
            prefs[Keys.TASBIH_WIDGET_COUNT] = updated
        }
        return updated
    }

    suspend fun resetTasbihWidgetCount() = edit { prefs ->
        prefs[Keys.TASBIH_WIDGET_COUNT] = 0
    }

    suspend fun cycleTasbihWidgetDhikr(total: Int): Int {
        var nextIdx = 0
        edit { prefs ->
            val current = (prefs[Keys.TASBIH_WIDGET_DHIKR_INDEX] ?: 0).coerceAtLeast(0)
            nextIdx = if (total > 0) (current + 1) % total else 0
            prefs[Keys.TASBIH_WIDGET_DHIKR_INDEX] = nextIdx
            prefs[Keys.TASBIH_WIDGET_COUNT] = 0
        }
        return nextIdx
    }

    suspend fun cycleAdhkarWidgetIndex(total: Int): Int {
        var nextIdx = 0
        edit { prefs ->
            val current = (prefs[Keys.ADHKAR_WIDGET_INDEX] ?: 0).coerceAtLeast(0)
            nextIdx = if (total > 0) (current + 1) % total else 0
            prefs[Keys.ADHKAR_WIDGET_INDEX] = nextIdx
        }
        return nextIdx
    }

    suspend fun cycleHadithWidgetIndex(total: Int): Int {
        var nextIdx = 0
        edit { prefs ->
            val current = (prefs[Keys.HADITH_WIDGET_INDEX] ?: 0).coerceAtLeast(0)
            nextIdx = if (total > 0) (current + 1) % total else 0
            prefs[Keys.HADITH_WIDGET_INDEX] = nextIdx
        }
        return nextIdx
    }

    suspend fun updateLastRead(surah: Int, ayah: Int) = edit {
        val targetSurah = surah.coerceIn(1, 114)
        val targetAyah = ayah.coerceAtLeast(1)
        if (it[Keys.LAST_SURAH] != targetSurah || it[Keys.LAST_AYAH] != targetAyah) {
            it[Keys.LAST_SURAH] = targetSurah
            it[Keys.LAST_AYAH] = targetAyah
        }
    }

    suspend fun updateLastReadPage(page: Int, surah: Int, ayah: Int = 1) = edit {
        val targetPage = page.coerceIn(1, 604)
        val targetSurah = surah.coerceIn(1, 114)
        val targetAyah = ayah.coerceAtLeast(1)
        if (
            it[Keys.LAST_PAGE] != targetPage ||
            it[Keys.LAST_SURAH] != targetSurah ||
            it[Keys.LAST_AYAH] != targetAyah
        ) {
            it[Keys.LAST_PAGE] = targetPage
            it[Keys.LAST_SURAH] = targetSurah
            it[Keys.LAST_AYAH] = targetAyah
        }
    }

    suspend fun updateOffset(type: PrayerType, minutes: Int) = edit {
        val clamped = minutes.coerceIn(-30, 30)
        when (type) {
            PrayerType.FAJR -> it[Keys.OFFSET_FAJR] = clamped
            PrayerType.SUNRISE -> it[Keys.OFFSET_SUNRISE] = clamped
            PrayerType.DHUHR -> it[Keys.OFFSET_DHUHR] = clamped
            PrayerType.ASR -> it[Keys.OFFSET_ASR] = clamped
            PrayerType.MAGHRIB -> it[Keys.OFFSET_MAGHRIB] = clamped
            PrayerType.ISHA -> it[Keys.OFFSET_ISHA] = clamped
        }
    }

    suspend fun updatePrayerNotification(type: PrayerType, enabled: Boolean) = edit {
        when (type) {
            PrayerType.FAJR -> it[Keys.NOTIFY_FAJR] = enabled
            PrayerType.DHUHR -> it[Keys.NOTIFY_DHUHR] = enabled
            PrayerType.ASR -> it[Keys.NOTIFY_ASR] = enabled
            PrayerType.MAGHRIB -> it[Keys.NOTIFY_MAGHRIB] = enabled
            PrayerType.ISHA -> it[Keys.NOTIFY_ISHA] = enabled
            PrayerType.SUNRISE -> Unit
        }
    }

    suspend fun updateLocation(
        latitude: Double,
        longitude: Double,
        cityName: String,
        countryName: String,
        timezoneId: String,
        isGps: Boolean
    ) = edit {
        it[Keys.LAT] = latitude
        it[Keys.LON] = longitude
        it[Keys.CITY] = cityName
        it[Keys.COUNTRY] = countryName
        it[Keys.TIMEZONE] = timezoneId
        it[Keys.IS_GPS] = isGps
        it[Keys.HAS_EXPLICIT_LOC] = true
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        val committed = context.dataStore.edit(block)
        writeStartupSnapshot(mapPreferences(committed))
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        return raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
    }
}
