package com.example.domain.prayer

import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

enum class PrayerType(val isObligatory: Boolean) {
    FAJR(true),
    SUNRISE(false),
    DHUHR(true),
    ASR(true),
    MAGHRIB(true),
    ISHA(true);

    companion object {
        val obligatoryPrayers: List<PrayerType> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
    }
}

enum class CalculationMethod(
    val displayNameEn: String,
    val displayNameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int? = null,
    val maghribAngle: Double? = null,
    val maghribMinutesOffset: Int = 0,
    val dhuhrMinutesOffset: Int = 0,
    val sunriseMinutesOffset: Int = 0,
    val isRamadanExtendedIsha: Boolean = false
) {
    MWL(
        displayNameEn = "Muslim World League",
        displayNameAr = "رابطة العالم الإسلامي",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    UMM_AL_QURA(
        displayNameEn = "Umm Al-Qura University, Makkah",
        displayNameAr = "جامعة أم القرى - مكة المكرمة",
        fajrAngle = 18.5,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90,
        isRamadanExtendedIsha = true
    ),
    EGYPT(
        displayNameEn = "Egyptian General Authority of Survey",
        displayNameAr = "الهيئة المصرية العامة للمساحة",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    EGYPT_BIS(
        displayNameEn = "Egyptian General Authority (20° / 18°)",
        displayNameAr = "الهيئة المصرية العامة للمساحة (20° / 18°)",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    JORDAN(
        displayNameEn = "Ministry of Awqaf, Jordan",
        displayNameAr = "وزارة الأوقاف والشؤون والمقدسات - الأردن",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        maghribMinutesOffset = 5
    ),
    PALESTINE(
        displayNameEn = "Ministry of Awqaf, Palestine",
        displayNameAr = "وزارة الأوقاف والشؤون الدينية - فلسطين",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        maghribMinutesOffset = 3
    ),
    SYRIA(
        displayNameEn = "Ministry of Awqaf, Syria",
        displayNameAr = "وزارة الأوقاف - سوريا",
        fajrAngle = 18.5,
        ishaAngle = 17.5
    ),
    LEBANON(
        displayNameEn = "Dar Al-Fatwa, Lebanon",
        displayNameAr = "دار الفتوى - لبنان",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    IRAQ(
        displayNameEn = "Sunni Endowment, Iraq",
        displayNameAr = "ديوان الوقف السني - العراق",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    DUBAI(
        displayNameEn = "Dubai (UAE)",
        displayNameAr = "دائرة الشؤون الإسلامية - دبي",
        fajrAngle = 18.2,
        ishaAngle = 18.2,
        maghribMinutesOffset = 3,
        dhuhrMinutesOffset = 3,
        sunriseMinutesOffset = -3
    ),
    QATAR(
        displayNameEn = "Qatar",
        displayNameAr = "التقويم القطري",
        fajrAngle = 18.0,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90
    ),
    KUWAIT(
        displayNameEn = "Kuwait",
        displayNameAr = "وزارة الأوقاف - الكويت",
        fajrAngle = 18.0,
        ishaAngle = 17.5
    ),
    GULF(
        displayNameEn = "Gulf Region",
        displayNameAr = "منطقة الخليج العربي",
        fajrAngle = 19.5,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90
    ),
    OMAN(
        displayNameEn = "Ministry of Awqaf, Oman",
        displayNameAr = "وزارة الأوقاف والشؤون الدينية - عُمان",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        maghribMinutesOffset = 5,
        dhuhrMinutesOffset = 5
    ),
    BAHRAIN(
        displayNameEn = "Kingdom of Bahrain",
        displayNameAr = "مملكة البحرين",
        fajrAngle = 18.0,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 90
    ),
    MOROCCO(
        displayNameEn = "Ministry of Habous, Morocco",
        displayNameAr = "وزارة الأوقاف والشؤون الإسلامية - المغرب",
        fajrAngle = 19.0,
        ishaAngle = 17.0,
        maghribMinutesOffset = 5,
        dhuhrMinutesOffset = 5
    ),
    ALGERIA(
        displayNameEn = "Ministry of Religious Affairs, Algeria",
        displayNameAr = "وزارة الشؤون الدينية والأوقاف - الجزائر",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    TUNISIA(
        displayNameEn = "Ministry of Religious Affairs, Tunisia",
        displayNameAr = "وزارة الشؤون الدينية - تونس",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        maghribMinutesOffset = 2,
        dhuhrMinutesOffset = 7
    ),
    LIBYA(
        displayNameEn = "General Authority of Awqaf, Libya",
        displayNameAr = "الهيئة العامة للأوقاف - ليبيا",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    TURKEY(
        displayNameEn = "Turkey (Diyanet)",
        displayNameAr = "رئاسة الشؤون الدينية التركية (ديانت)",
        fajrAngle = 18.0,
        ishaAngle = 17.0,
        maghribMinutesOffset = 7,
        dhuhrMinutesOffset = 5
    ),
    KARACHI(
        displayNameEn = "Univ. of Islamic Sciences, Karachi",
        displayNameAr = "جامعة العلوم الإسلامية - كراتشي",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    SINGAPORE(
        displayNameEn = "Singapore (MUIS)",
        displayNameAr = "المجلس الديني الإسلامي - سنغافورة",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    MALAYSIA_JAKIM(
        displayNameEn = "Malaysia (JAKIM)",
        displayNameAr = "إدارة التنمية الإسلامية - ماليزيا (JAKIM)",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    INDONESIA_KEMENAG(
        displayNameEn = "Indonesia (KEMENAG)",
        displayNameAr = "وزارة الشؤون الدينية - إندونيسيا",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    ISNA(
        displayNameEn = "ISNA (North America)",
        displayNameAr = "الجمعية الإسلامية لأمريكا الشمالية (ISNA)",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    MOONSIGHTING(
        displayNameEn = "Moonsighting Committee",
        displayNameAr = "لجنة رؤية الهلال العالمية",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    LONDON_UNIFIED(
        displayNameEn = "London Unified Islamic Timetable",
        displayNameAr = "التوقيت الموحّد - لندن",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    UOIF(
        displayNameEn = "UOIF (France 12°)",
        displayNameAr = "اتحاد المنظمات الإسلامية - فرنسا (12°)",
        fajrAngle = 12.0,
        ishaAngle = 12.0
    ),
    FRANCE_15(
        displayNameEn = "France (15° Angle)",
        displayNameAr = "فرنسا (زاوية 15°)",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    FRANCE_18(
        displayNameEn = "France (18° Angle)",
        displayNameAr = "فرنسا (زاوية 18°)",
        fajrAngle = 18.0,
        ishaAngle = 18.0
    ),
    RUSSIA(
        displayNameEn = "Spiritual Admin. of Muslims of Russia",
        displayNameAr = "الإدارة الدينية لمسلمي روسيا",
        fajrAngle = 16.0,
        ishaAngle = 15.0
    ),
    PORTUGAL(
        displayNameEn = "Comunidade Islâmica de Lisboa (Portugal)",
        displayNameAr = "الجماعة الإسلامية - لشبونة (البرتغال)",
        fajrAngle = 18.0,
        ishaAngle = null,
        ishaMinutesAfterMaghrib = 77,
        maghribMinutesOffset = 3
    ),
    TEHRAN(
        displayNameEn = "Institute of Geophysics, Univ. of Tehran",
        displayNameAr = "معهد الجيوفيزياء - جامعة طهران",
        fajrAngle = 17.7,
        ishaAngle = 14.0,
        maghribAngle = 4.5
    ),
    JAFARI(
        displayNameEn = "Shia Ithna-Ashari (Jafari)",
        displayNameAr = "المذهب الجعفري (الاثنا عشرية)",
        fajrAngle = 16.0,
        ishaAngle = 14.0,
        maghribAngle = 4.0
    );

    fun summaryParameters(isArabic: Boolean): String {
        val fajrText = formatAngle(fajrAngle)
        val ishaPart = when {
            ishaAngle != null -> if (isArabic) "العشاء ${formatAngle(ishaAngle)}" else "Isha ${formatAngle(ishaAngle)}"
            isRamadanExtendedIsha -> if (isArabic) "العشاء ${ishaMinutesAfterMaghrib ?: 90}د (120د رمضان)" else "Isha ${ishaMinutesAfterMaghrib ?: 90}m (120m Ramadan)"
            else -> if (isArabic) "العشاء ${ishaMinutesAfterMaghrib ?: 90}د" else "Isha ${ishaMinutesAfterMaghrib ?: 90}m"
        }
        val maghribPart = when {
            maghribAngle != null -> if (isArabic) " • المغرب ${formatAngle(maghribAngle)}" else " • Maghrib ${formatAngle(maghribAngle)}"
            maghribMinutesOffset > 0 -> if (isArabic) " • المغرب +${maghribMinutesOffset}د" else " • Maghrib +${maghribMinutesOffset}m"
            else -> ""
        }
        val fajrPrefix = if (isArabic) "الفجر $fajrText" else "Fajr $fajrText"
        return "$fajrPrefix • $ishaPart$maghribPart"
    }

    private fun formatAngle(angle: Double): String {
        return if (angle % 1.0 == 0.0) "${angle.toInt()}°" else "${angle}°"
    }
}

enum class AsrMethod(val displayNameEn: String, val displayNameAr: String, val shadowFactor: Double) {
    STANDARD("Standard (Shafi'i, Maliki, Hanbali)", "الجمهور (الشافعي والمالكي والحنبلي)", 1.0),
    HANAFI("Hanafi", "الحنفي", 2.0)
}

enum class HighLatitudeRule(val displayNameEn: String, val displayNameAr: String) {
    MIDDLE_OF_NIGHT("Middle of the Night", "منتصف الليل"),
    ONE_SEVENTH("One-Seventh of the Night", "سُبع الليل"),
    ANGLE_BASED("Angle-Based", "حسب الزاوية"),
    NONE("None", "بدون تعديل")
}

data class PrayerOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun offsetFor(type: PrayerType): Int = when (type) {
        PrayerType.FAJR -> fajr
        PrayerType.SUNRISE -> sunrise
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }
}

data class PrayerEntry(
    val type: PrayerType,
    val time: ZonedDateTime
)

data class DailyPrayerTimes(
    val date: LocalDate,
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val dhuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime,
    val imsak: ZonedDateTime,
    val midnight: ZonedDateTime
) {
    fun timeFor(type: PrayerType): ZonedDateTime = when (type) {
        PrayerType.FAJR -> fajr
        PrayerType.SUNRISE -> sunrise
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }

    val allEntries: List<PrayerEntry>
        get() = listOf(
            PrayerEntry(PrayerType.FAJR, fajr),
            PrayerEntry(PrayerType.SUNRISE, sunrise),
            PrayerEntry(PrayerType.DHUHR, dhuhr),
            PrayerEntry(PrayerType.ASR, asr),
            PrayerEntry(PrayerType.MAGHRIB, maghrib),
            PrayerEntry(PrayerType.ISHA, isha)
        )

    val obligatoryEntries: List<PrayerEntry>
        get() = listOf(
            PrayerEntry(PrayerType.FAJR, fajr),
            PrayerEntry(PrayerType.DHUHR, dhuhr),
            PrayerEntry(PrayerType.ASR, asr),
            PrayerEntry(PrayerType.MAGHRIB, maghrib),
            PrayerEntry(PrayerType.ISHA, isha)
        )
}

data class NextPrayerInfo(
    val nextPrayer: PrayerType,
    val nextTime: ZonedDateTime,
    val previousPrayer: PrayerType,
    val previousTime: ZonedDateTime,
    val remaining: Duration,
    val progress: Float
)
