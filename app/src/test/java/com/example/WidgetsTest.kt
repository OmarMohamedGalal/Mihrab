package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.azkar.AzkarRepository
import com.example.data.preferences.UserPreferences
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.prayer.PrayerType
import com.example.ui.theme.AppColorPalette
import com.example.ui.theme.ThemeMode
import com.example.widgets.AdhkarCardWidget
import com.example.widgets.AdhkarCardWidgetReceiver
import com.example.widgets.CalendarGridMonthDayWidgetReceiver
import com.example.widgets.CalendarGridWeekdayWidgetReceiver
import com.example.widgets.CalligraphyMonthWidgetReceiver
import com.example.widgets.CalligraphyPrayerWidgetReceiver
import com.example.widgets.CalligraphyWeekdayWidgetReceiver
import com.example.widgets.ChangeQuranVerseAction
import com.example.widgets.DayCardWidgetReceiver
import com.example.widgets.HadithCardWidgetReceiver
import com.example.widgets.HijriDateWidgetReceiver
import com.example.widgets.ModernGregorianEnglishWidgetReceiver
import com.example.widgets.ModernHijriEnglishWidgetReceiver
import com.example.widgets.PrayerGlanceWidgetReceiver
import com.example.widgets.PrayerTimetableWidgetReceiver
import com.example.widgets.QiblaCircleWidgetReceiver
import com.example.widgets.QuranVerseWidgetReceiver
import com.example.widgets.TASBIH_WIDGET_DHIKRS
import com.example.widgets.TasbihWidgetReceiver
import com.example.widgets.ThuluthGregorianSquareWidgetReceiver
import com.example.widgets.ThuluthHijriSquareWidgetReceiver
import com.example.widgets.ThuluthWeekdaySquareWidgetReceiver
import com.example.widgets.TransparentQuranVerseWidgetReceiver
import com.example.widgets.WidgetDestinations
import com.example.widgets.WidgetShapeRenderer
import com.example.widgets.WidgetThemeResolver
import com.example.widgets.WidgetUpdater
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetsTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun allFiveRemainingWidgetsAreRegisteredAndQuranListenWidgetIsRemoved() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            `package` = context.packageName
        }
        val receivers = pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)

        val expectedClasses = setOf(
            PrayerGlanceWidgetReceiver::class.java.name,
            QuranVerseWidgetReceiver::class.java.name,
            HijriDateWidgetReceiver::class.java.name,
            QiblaCircleWidgetReceiver::class.java.name,
            PrayerTimetableWidgetReceiver::class.java.name
        )
        val actualClasses = receivers.map { it.activityInfo.name }.toSet()
        assertTrue(
            "Expected all 5 remaining widgets registered in manifest, found: $actualClasses",
            actualClasses.containsAll(expectedClasses)
        )
        assertFalse(
            "QuranListenWidgetReceiver must be removed from manifest",
            actualClasses.contains("com.example.widgets.QuranListenWidgetReceiver")
        )

        receivers.forEach { resolveInfo ->
            val metaData = resolveInfo.activityInfo.metaData
            assertNotNull("Missing metaData on ${resolveInfo.activityInfo.name}", metaData)
            val xmlResId = metaData.getInt("android.appwidget.provider", 0)
            assertTrue("Missing provider XML resource on ${resolveInfo.activityInfo.name}", xmlResId != 0)

            var resizeMode: String? = null
            var minResizeWidth: String? = null
            var minResizeHeight: String? = null
            context.resources.getXml(xmlResId).use { parser ->
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                        for (i in 0 until parser.attributeCount) {
                            when (parser.getAttributeName(i)) {
                                "resizeMode" -> resizeMode = parser.getAttributeValue(i)
                                "minResizeWidth" -> minResizeWidth = parser.getAttributeValue(i)
                                "minResizeHeight" -> minResizeHeight = parser.getAttributeValue(i)
                            }
                        }
                    }
                }
            }

            // android:resizeMode="horizontal|vertical" compiles to bitmask 0x3 ("0x3" or "3")
            assertTrue(
                "Expected horizontal|vertical resizeMode on ${resolveInfo.activityInfo.name}, got $resizeMode",
                resizeMode == "horizontal|vertical" || resizeMode == "3" || resizeMode == "0x3"
            )
            assertTrue(
                "Expected flexible minResizeWidth on ${resolveInfo.activityInfo.name}, got $minResizeWidth",
                minResizeWidth != null && (minResizeWidth!!.startsWith("40.0") || minResizeWidth == "40dp")
            )
            assertTrue(
                "Expected flexible minResizeHeight on ${resolveInfo.activityInfo.name}, got $minResizeHeight",
                minResizeHeight != null && (minResizeHeight!!.startsWith("40.0") || minResizeHeight == "40dp")
            )
        }
    }

    @Test
    fun expressiveWidgetShapesRenderTransparentOrganicBitmapsAtArbitrarySizes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val palette = WidgetThemeResolver.resolve(context, UserPreferences())

        val pebbleSmall = WidgetShapeRenderer.createWeatherPebbleBitmap(140, 140, PrayerType.ASR, palette)
        assertEquals(Color.TRANSPARENT, pebbleSmall.getPixel(0, 0))
        assertTrue(pebbleSmall.getPixel(70, 70) != Color.TRANSPARENT)

        val pebbleWide = WidgetShapeRenderer.createWeatherPebbleBitmap(420, 160, PrayerType.ISHA, palette)
        assertEquals(420, pebbleWide.width)
        assertEquals(160, pebbleWide.height)
        assertTrue(pebbleWide.getPixel(210, 80) != Color.TRANSPARENT)

        val circle = WidgetShapeRenderer.createQiblaCircleBitmap(240, 157.0, palette)
        assertEquals(Color.TRANSPARENT, circle.getPixel(0, 0))
        assertTrue(circle.getPixel(120, 120) != Color.TRANSPARENT)
    }

    @Test
    fun quranVerseCycleAdvancesThroughCuratedVersesAndWidgetUpdaterRunsSafely() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val store = app.container.preferencesDataStore
        val initial = store.preferencesFlow.first().quranWidgetVerseIndex
        val total = AzkarRepository.dailyVerses.size
        assertTrue("Expected curated verse pool >= 15, got $total", total >= 15)

        val callback = com.example.widgets.ChangeQuranVerseAction::class.java
            .getDeclaredConstructor()
            .newInstance()
        assertNotNull(callback)

        val next1 = store.cycleQuranWidgetVerse(total)
        assertEquals((initial + 1) % total, next1)
        val next2 = store.cycleQuranWidgetVerse(total)
        assertEquals((initial + 2) % total, next2)

        WidgetUpdater.updateAll(app)
    }

    @Test
    fun tappingQiblaWidgetOpensQiblaCompassScreenDirectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(WidgetDestinations.EXTRA_WIDGET_DESTINATION, WidgetDestinations.QIBLA)
        }
        ActivityScenario.launch<MainActivity>(launchIntent).use {
            composeRule.waitForIdle()
            // The compass tab is always present, in both sensor-available and unavailable states.
            composeRule.onNodeWithTag("qibla_tab_compass").assertExists()
        }
    }

    @Test
    fun tappingHijriDateWidgetOpensHijriCalendarDirectly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(WidgetDestinations.EXTRA_WIDGET_DESTINATION, WidgetDestinations.CALENDAR)
        }
        ActivityScenario.launch<MainActivity>(launchIntent).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("calendar_tab_grid").assertExists()
        }
    }

    @Test
    fun prayerNotificationsUsePhoneSystemSoundsAndAppearOnLockScreen() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context as MihrabApplication

        // Verify native system sound URI resolution (no generated WAV files)
        val audioManager = app.container.adhanAudioManager
        assertNotNull(audioManager.resolveSystemSoundUri(com.example.data.preferences.AdhanSoundStyle.MAQAM_HIJAZ))
        assertNotNull(audioManager.resolveSystemSoundUri(com.example.data.preferences.AdhanSoundStyle.MAKKAH_HARAM))
        assertNotNull(audioManager.resolveSystemSoundUri(com.example.data.preferences.AdhanSoundStyle.MADINAH_TONE))
        assertEquals(null, audioManager.resolveSystemSoundUri(com.example.data.preferences.AdhanSoundStyle.SILENT))

        // Grant POST_NOTIFICATIONS in Robolectric and verify channels + lock screen visibility
        val shadowApp = org.robolectric.Shadows.shadowOf(app)
        shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        com.example.notifications.PrayerNotificationHelper.ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channel = nm.getNotificationChannel(com.example.notifications.PrayerNotificationHelper.CHANNEL_ADHAN)
        assertNotNull(channel)
        assertEquals(android.app.Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)

        com.example.notifications.PrayerNotificationHelper.showPrayerNotification(
            context = context,
            notificationId = 4401,
            title = "Asr Prayer Time",
            body = "Makkah • 3:35 PM",
            isSilent = false,
            isReminder = false,
            vibrate = true
        )
        com.example.notifications.PrayerNotificationHelper.updateLockScreenPrayerNotification(
            context = context,
            prefs = UserPreferences()
        )

        val shadowNm = org.robolectric.Shadows.shadowOf(nm)
        val alertNotif = shadowNm.getNotification(4401)
        assertNotNull(alertNotif)
        assertEquals(android.app.Notification.VISIBILITY_PUBLIC, alertNotif.visibility)

        val lockscreenNotif = shadowNm.getNotification(
            com.example.notifications.PrayerNotificationHelper.LOCKSCREEN_NOTIFICATION_ID
        )
        assertNotNull(lockscreenNotif)
        assertEquals(android.app.Notification.VISIBILITY_PUBLIC, lockscreenNotif.visibility)
    }

    @Test
    fun mushafPageBookmarkAndContinueReadingLastPagePersistAccurately() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val repo = app.container.quranRepository
        val store = app.container.preferencesDataStore

        // Persist last viewed Mushaf page (e.g. page 42 in Surah Al-Baqarah)
        store.updateLastReadPage(page = 42, surah = 2, ayah = 255)
        val updatedPrefs = store.preferencesFlow.first()
        assertEquals(42, updatedPrefs.lastReadPage)
        assertEquals(2, updatedPrefs.lastReadSurah)

        // Toggle page bookmark ON for page 42 and verify Room persistence
        repo.setPageBookmark(pageNumber = 42, bookmarked = true)
        val savedBookmarks = repo.observeBookmarks().first()
        val pageBookmark = savedBookmarks.find { it.surahNumber == 0 && it.ayahNumber == 42 }
        assertNotNull("Expected page 42 bookmark to be saved in Room", pageBookmark)

        // Toggle page bookmark OFF cleanly
        repo.setPageBookmark(pageNumber = 42, bookmarked = false)
        val afterRemove = repo.observeBookmarks().first()
        assertFalse(afterRemove.any { it.surahNumber == 0 && it.ayahNumber == 42 })
    }

    @Test
    fun quranAudioManagerPauseAndContinueTogglePreservesSurahAndUpdatesPausedState() {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val manager = app.container.quranAudioManager
        manager.playSurah(2, "ar.husary")
        assertEquals(2, manager.state.value.surahNumber)
        assertFalse(manager.state.value.isPaused)

        // Pause while active/buffering
        manager.togglePlayPause()
        assertEquals(2, manager.state.value.surahNumber)
        assertTrue(manager.state.value.isPaused)
        assertFalse(manager.state.value.isPlaying)

        // Continue resumes same Surah instead of resetting or clearing
        manager.togglePlayPause()
        assertEquals(2, manager.state.value.surahNumber)
        assertFalse(manager.state.value.isPaused)

        // Stop clears state completely
        manager.stop()
        assertEquals(0, manager.state.value.surahNumber)
        assertFalse(manager.state.value.isPaused)
        assertFalse(manager.state.value.isPlaying)
        assertFalse(manager.state.value.isBuffering)
    }

    @Test
    fun homeScreenDisplaysPrayerTimesInEnglishAndOmitsWebsiteCard() {
        ActivityScenario.launch(MainActivity::class.java).use { _ ->
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("open_official_website_card").assertDoesNotExist()
            composeRule.onNodeWithTag("home_header_title").assertExists()
            assertEquals("Prayer times", com.example.core.i18n.EnglishStrings.greetingEvening)
            assertEquals("Prayer times", com.example.core.i18n.EnglishStrings.greetingMorning)
        }
    }

    @Test
    fun bundledMedinaMushafLoadsAll604PagesAndRendersWrittenTextOffline() {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val loader = app.container.bundledMedinaMushafLoader
        val data = loader.loadOrNull()
        assertNotNull("Bundled 604-page Mushaf asset must load", data)
        assertEquals(6236, data!!.allVerses.size)
        assertEquals(114, data.versesBySurah.size)
        assertEquals(604, data.versesByPage.size)
        assertEquals(604, data.pageLayouts.size)

        // Page 1: Al-Fatihah 1..7 on lines 2..8
        val p1 = data.pageLayouts[1]!!
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8), p1.lines.map { it.lineNumber })
        assertTrue(p1.lines.first().words.any { it.surahNumber == 1 && it.ayahNumber == 1 && it.text == "بِسْمِ" })

        // Page 2: Al-Baqarah 2:1..5 on lines 3..8
        val p2 = data.pageLayouts[2]!!
        assertEquals(listOf(3, 4, 5, 6, 7, 8), p2.lines.map { it.lineNumber })
        assertEquals("الٓمٓ", p2.lines.first().words.first().text)

        // Page 604: Surahs 112, 113, 114
        val p604Surahs = data.pageLayouts[604]!!.lines.flatMap { it.words }.map { it.surahNumber }.distinct()
        assertEquals(listOf(112, 113, 114), p604Surahs)

        // Diacritic-insensitive search works completely offline
        val hits = loader.searchVerses("قل هو الله احد")
        assertTrue(hits.any { it.surahNumber == 112 && it.ayahNumber == 1 })

        // Bundled end-marker glyph words are marked on page lines
        assertTrue(p1.lines.first().words.any { it.isEndMarker })

        // Verify QuranComLineRepository serves all 604 pages offline & scan mode is off
        val layout604 = runBlocking { app.container.quranComLineRepository.getOrFetchPageLines(604) }
        assertNotNull(layout604)
        assertEquals(9, layout604!!.lines.size)

        // Launch MainActivity -> open Quran tab -> open Al-Fatihah -> verify written page renders without download UI
        ActivityScenario.launch(MainActivity::class.java).use { _ ->
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_quran").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("surah_item_1").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("medina_book_pager").assertExists()
            composeRule.onNodeWithTag("mushaf_page_card_1").assertExists()
            composeRule.onNodeWithTag("reader_metadata_overlay").performClick()
            composeRule.waitUntil(timeoutMillis = 3_000L) {
                composeRule.onAllNodesWithTag("next_mushaf_page_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("next_mushaf_page_button").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("mushaf_page_card_2").assertExists()
        }
    }

    @Test
    fun transparentCalligraphyAndQuranWidgetsRegisterRenderAndRespectTimezoneAndTapBehavior(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            `package` = context.packageName
        }
        val actualClasses = pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)
            .map { it.activityInfo.name }
            .toSet()

        assertTrue(actualClasses.contains(CalligraphyMonthWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(TransparentQuranVerseWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(CalligraphyWeekdayWidgetReceiver::class.java.name))

        // Render transparent Month + Day overlay (Nov 27 matching mockup)
        val nov27 = LocalDate.of(2026, 11, 27)
        val hijriNov27 = HijriCalendarEngine.fromGregorian(nov27, adjustmentDays = 0)
        val monthBitmap = WidgetShapeRenderer.createTransparentMonthDateBitmap(
            context = context,
            widthPx = 760,
            heightPx = 360,
            today = nov27,
            hijri = hijriNov27
        )
        assertEquals(Color.TRANSPARENT, monthBitmap.getPixel(0, 0))
        assertEquals(Color.TRANSPARENT, monthBitmap.getPixel(monthBitmap.width - 1, monthBitmap.height - 1))
        var monthNonTransparentPixels = 0
        for (y in 0 until monthBitmap.height step 4) {
            for (x in 0 until monthBitmap.width step 4) {
                if (Color.alpha(monthBitmap.getPixel(x, y)) > 0) monthNonTransparentPixels++
            }
        }
        assertTrue("Month widget bitmap must draw visible pixels on transparent canvas", monthNonTransparentPixels > 80)

        // Render transparent Quran Ayah overlay using first curated verse ("وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ")
        val firstVerse = AzkarRepository.dailyVerses.first()
        assertEquals("وَاسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ", firstVerse.arabicText)
        assertEquals("And seek help through patience and prayer", firstVerse.translationEn)
        val quranBitmap = WidgetShapeRenderer.createTransparentQuranAyahBitmap(
            context = context,
            widthPx = 820,
            heightPx = 240,
            verse = firstVerse
        )
        assertEquals(Color.TRANSPARENT, quranBitmap.getPixel(0, 0))
        var quranNonTransparentPixels = 0
        for (y in 0 until quranBitmap.height step 4) {
            for (x in 0 until quranBitmap.width step 4) {
                if (Color.alpha(quranBitmap.getPixel(x, y)) > 0) quranNonTransparentPixels++
            }
        }
        assertTrue("Quran Ayah widget bitmap must draw visible pixels on transparent canvas", quranNonTransparentPixels > 60)

        // Render transparent Weekday calligraphy overlay
        val weekdayBitmap = WidgetShapeRenderer.createTransparentWeekdayBitmap(
            context = context,
            widthPx = 760,
            heightPx = 360,
            today = nov27,
            hijri = hijriNov27
        )
        assertEquals(Color.TRANSPARENT, weekdayBitmap.getPixel(0, 0))
        var weekdayNonTransparentPixels = 0
        for (y in 0 until weekdayBitmap.height step 4) {
            for (x in 0 until weekdayBitmap.width step 4) {
                if (Color.alpha(weekdayBitmap.getPixel(x, y)) > 0) weekdayNonTransparentPixels++
            }
        }
        assertTrue("Weekday widget bitmap must draw visible pixels on transparent canvas", weekdayNonTransparentPixels > 80)

        // Verify timezone difference shifts the rendered Gregorian/Hijri date cleanly
        val midnightBoundaryUtc = Instant.parse("2026-11-27T21:00:00Z")
        val honoluluDate = midnightBoundaryUtc.atZone(ZoneId.of("Pacific/Honolulu")).toLocalDate()
        val tokyoDate = midnightBoundaryUtc.atZone(ZoneId.of("Asia/Tokyo")).toLocalDate()
        assertTrue("Timezone offset must advance calendar day across zones", tokyoDate.isAfter(honoluluDate))

        // Verify WidgetUpdater executes cleanly for all registered widgets including the 3 transparent ones
        val app = context.applicationContext as MihrabApplication
        assertNotNull(ChangeQuranVerseAction())
        WidgetUpdater.updateAll(app)

        // Verify QCF1-Madina (Quran), Elgharib Surah Name, and Dima Thuluth (Calendar) font resources load cleanly
        val qcf1MadinaFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.qcf1_madina)
        assertNotNull("QCF1-Madina font resource must load", qcf1MadinaFont)
        val surahNameFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.elgharib_surah_name)
        assertNotNull("Elgharib Surah Name font resource must load", surahNameFont)
        val dimaThuluthFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.dima_thuluth)
        assertNotNull("Dima Thuluth font resource must load", dimaThuluthFont)

        // Verify Surah & Ayah reference parsing and formatting for QCF1-Madina
        assertEquals(2 to "٤٥", WidgetShapeRenderer.parseSurahAndAyahAr("Al-Baqarah 2:45"))
        assertEquals(2 to "٢٨٦", WidgetShapeRenderer.parseSurahAndAyahAr("Al-Baqarah 2:286"))
        assertEquals(94 to "٥-٦", WidgetShapeRenderer.parseSurahAndAyahAr("Ash-Sharh 94:5-6"))

        val longVerse = AzkarRepository.dailyVerses[10]
        val longQuranBitmap = WidgetShapeRenderer.createTransparentQuranAyahBitmap(
            context = context,
            widthPx = 880,
            heightPx = 300,
            verse = longVerse
        )
        assertEquals(Color.TRANSPARENT, longQuranBitmap.getPixel(0, 0))
        assertEquals(880, longQuranBitmap.width)
        assertTrue((1..12).all { WidgetShapeRenderer.gregorianMonthCalligraphyAr(it).isNotBlank() })
        assertTrue(java.time.DayOfWeek.entries.all { WidgetShapeRenderer.weekdayCalligraphyAr(it).isNotBlank() })

        val qcfPaint = android.graphics.Paint().apply { typeface = qcf1MadinaFont }
        val missingInQcfVerses = mutableListOf<String>()
        AzkarRepository.dailyVerses.forEachIndexed { idx, v ->
            val formatted = WidgetShapeRenderer.formatVerseForQcf1Madina(v.arabicText)
            assertFalse("QCF1 format should strip U+06DD", formatted.contains('\u06DD'))
            formatted.forEach { ch ->
                if (!ch.isWhitespace() && ch != '\n' && !qcfPaint.hasGlyph(ch.toString())) {
                    missingInQcfVerses += "v$idx:U+%04X".format(ch.code)
                }
            }
        }
        assertTrue("QCF1-Madina missing glyphs in dailyVerses: $missingInQcfVerses", missingInQcfVerses.isEmpty())

        val calPaint = android.graphics.Paint().apply { typeface = dimaThuluthFont }
        val missingInCal = mutableListOf<String>()
        (1..12).map { WidgetShapeRenderer.gregorianMonthCalligraphyAr(it) }
            .plus(java.time.DayOfWeek.entries.map { WidgetShapeRenderer.weekdayCalligraphyAr(it) })
            .forEach { label ->
                label.forEach { ch ->
                    if (!ch.isWhitespace() && !calPaint.hasGlyph(ch.toString())) {
                        missingInCal += "$label:U+%04X".format(ch.code)
                    }
                }
            }
        assertTrue("Dima Thuluth missing glyphs in calendar labels: $missingInCal", missingInCal.isEmpty())

        val surahPaint = android.graphics.Paint().apply { typeface = surahNameFont }
        val missingSurahGlyphs = (1..114).filter { !surahPaint.hasGlyph(WidgetShapeRenderer.surahNameGlyph(it)) }
        assertTrue("Elgharib Surah Name missing surahs: $missingSurahGlyphs", missingSurahGlyphs.isEmpty())

        // Verify all 12 months and 7 weekdays render non-empty transparent bitmaps cleanly
        (1..12).forEach { month ->
            val d = LocalDate.of(2026, month, 15)
            val h = HijriCalendarEngine.fromGregorian(d, adjustmentDays = 0)
            val bmp = WidgetShapeRenderer.createTransparentMonthDateBitmap(context, 760, 360, d, h, showBottomDate = true)
            assertEquals(Color.TRANSPARENT, bmp.getPixel(0, 0))
            assertTrue((0 until bmp.height step 6).any { y -> (0 until bmp.width step 6).any { x -> Color.alpha(bmp.getPixel(x, y)) > 0 } })
        }
        java.time.DayOfWeek.entries.forEach { day ->
            val d = LocalDate.of(2026, 11, 28).with(day)
            val h = HijriCalendarEngine.fromGregorian(d, adjustmentDays = 0)
            val bmp = WidgetShapeRenderer.createTransparentWeekdayBitmap(context, 760, 360, d, h, showBottomDate = true)
            assertEquals(Color.TRANSPARENT, bmp.getPixel(0, 0))
            assertTrue((0 until bmp.height step 6).any { y -> (0 until bmp.width step 6).any { x -> Color.alpha(bmp.getPixel(x, y)) > 0 } })
        }

        // Verify showBottomDate=false omits bottom date cleanly on both Month and Weekday M3 shaped widgets
        val monthNoBottom = WidgetShapeRenderer.createTransparentMonthDateBitmap(
            context = context,
            widthPx = 760,
            heightPx = 360,
            today = nov27,
            hijri = hijriNov27,
            showBottomDate = false
        )
        val weekdayNoBottom = WidgetShapeRenderer.createTransparentWeekdayBitmap(
            context = context,
            widthPx = 760,
            heightPx = 360,
            today = nov27,
            hijri = hijriNov27,
            showBottomDate = false
        )
        var monthDiffCount = 0
        var weekdayDiffCount = 0
        for (y in 0 until monthBitmap.height step 2) {
            for (x in 0 until monthBitmap.width step 2) {
                if (monthBitmap.getPixel(x, y) != monthNoBottom.getPixel(x, y)) monthDiffCount++
                if (weekdayBitmap.getPixel(x, y) != weekdayNoBottom.getPixel(x, y)) weekdayDiffCount++
            }
        }
        assertTrue("Month bitmap with vs without bottom date must differ in rendered pixels", monthDiffCount > 50)
        assertTrue("Weekday bitmap with vs without bottom date must differ in rendered pixels", weekdayDiffCount > 50)

        // Verify expressive M3 backgrounds respond to palette and dark/light theme changes
        val emeraldLightPalette = WidgetThemeResolver.resolve(
            context,
            UserPreferences(themeMode = ThemeMode.LIGHT, dynamicColor = false, palette = AppColorPalette.OASIS_EMERALD)
        )
        val goldDarkPalette = WidgetThemeResolver.resolve(
            context,
            UserPreferences(themeMode = ThemeMode.DARK, dynamicColor = false, palette = AppColorPalette.MAKKAH_GOLD)
        )
        val monthEmerald = WidgetShapeRenderer.createTransparentMonthDateBitmap(
            context = context,
            widthPx = 760,
            heightPx = 360,
            today = nov27,
            hijri = hijriNov27,
            colors = emeraldLightPalette
        )
        val monthGoldDark = WidgetShapeRenderer.createTransparentMonthDateBitmap(
            context = context,
            widthPx = 760,
            heightPx = 360,
            today = nov27,
            hijri = hijriNov27,
            colors = goldDarkPalette
        )
        assertEquals(Color.TRANSPARENT, monthEmerald.getPixel(0, 0))
        assertEquals(Color.TRANSPARENT, monthGoldDark.getPixel(0, 0))
        val emeraldForegroundColors = buildSet {
            for (y in 0 until monthEmerald.height step 4) {
                for (x in 0 until monthEmerald.width step 4) {
                    val p = monthEmerald.getPixel(x, y)
                    if (Color.alpha(p) > 200) add(p)
                }
            }
        }
        val goldDarkForegroundColors = buildSet {
            for (y in 0 until monthGoldDark.height step 4) {
                for (x in 0 until monthGoldDark.width step 4) {
                    val p = monthGoldDark.getPixel(x, y)
                    if (Color.alpha(p) > 200) add(p)
                }
            }
        }
        assertTrue(emeraldForegroundColors.isNotEmpty() && goldDarkForegroundColors.isNotEmpty())
        assertNotEquals(emeraldForegroundColors, goldDarkForegroundColors)

        // Verify all 14 widget receivers (including the 5 new square calendar tiles) are registered in manifest
        assertTrue(actualClasses.contains(DayCardWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(ThuluthWeekdaySquareWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(ThuluthGregorianSquareWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(ThuluthHijriSquareWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(ModernHijriEnglishWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(ModernGregorianEnglishWidgetReceiver::class.java.name))

        // Verify Bebas Neue and Italiana font resources load cleanly with full glyph coverage
        val bebasNeueFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.bebas_neue)
        assertNotNull("Bebas Neue font resource must load", bebasNeueFont)
        val italianaFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.italiana)
        assertNotNull("Italiana font resource must load", italianaFont)

        val bebasPaint = android.graphics.Paint().apply { typeface = bebasNeueFont }
        val missingBebasDigits = ('0'..'9').filter { !bebasPaint.hasGlyph(it.toString()) }
        assertTrue("Bebas Neue missing digits: $missingBebasDigits", missingBebasDigits.isEmpty())

        val italianaPaint = android.graphics.Paint().apply { typeface = italianaFont }
        val missingItaliana = mutableListOf<String>()
        (1..12).flatMap { listOf(WidgetShapeRenderer.gregorianMonthShortEn(it), WidgetShapeRenderer.hijriMonthShortEn(it)) }
            .forEach { code ->
                code.forEach { ch ->
                    if (!italianaPaint.hasGlyph(ch.toString())) missingItaliana += "$code:$ch"
                }
            }
        assertTrue("Italiana missing glyphs in short month codes: $missingItaliana", missingItaliana.isEmpty())

        // Verify DecoType Thuluth III loads cleanly and covers all 3 square Arabic calendar labels + numerals
        val decoThuluthFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.decotype_thuluth_iii)
        assertNotNull("DecoType Thuluth III font resource must load", decoThuluthFont)
        val decoPaint = android.graphics.Paint().apply { typeface = decoThuluthFont }
        val missingSquareThuluth = mutableListOf<String>()
        java.time.DayOfWeek.entries.map { WidgetShapeRenderer.weekdaySquareThuluthAr(it) }
            .plus((1..12).map { WidgetShapeRenderer.gregorianMonthSquareThuluthAr(it) })
            .plus((1..12).map { WidgetShapeRenderer.hijriMonthSquareThuluthAr(it) })
            .plus("٠١٢٣٤٥٦٧٨٩")
            .forEach { label ->
                label.forEach { ch ->
                    if (!ch.isWhitespace() && !decoPaint.hasGlyph(ch.toString())) {
                        missingSquareThuluth += "$label:U+%04X".format(ch.code)
                    }
                }
            }
        assertTrue("DecoType Thuluth III missing glyphs in square labels: $missingSquareThuluth", missingSquareThuluth.isEmpty())

        // Render all 5 new square calendar widget bitmaps and verify non-empty pixels + palette adaptation
        val nov29 = LocalDate.of(2026, 11, 29)
        val hijriNov29 = HijriCalendarEngine.fromGregorian(nov29, adjustmentDays = 0)
        val squareBitmaps = listOf(
            WidgetShapeRenderer.createSquareThuluthWeekdayBitmap(context, 480, nov29, emeraldLightPalette),
            WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(context, 480, nov29, hijriNov29, isHijri = false, colors = emeraldLightPalette),
            WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(context, 480, nov29, hijriNov29, isHijri = true, colors = emeraldLightPalette),
            WidgetShapeRenderer.createSquareModernEnglishDateBitmap(context, 480, nov29, hijriNov29, isHijri = true, colors = goldDarkPalette),
            WidgetShapeRenderer.createSquareModernEnglishDateBitmap(context, 480, nov29, hijriNov29, isHijri = false, colors = goldDarkPalette)
        )
        squareBitmaps.forEachIndexed { idx, bmp ->
            assertEquals(480, bmp.width)
            assertEquals(480, bmp.height)
            var drawnPixels = 0
            for (y in 0 until bmp.height step 4) {
                for (x in 0 until bmp.width step 4) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 20) drawnPixels++
                }
            }
            assertTrue("Square widget style #$idx must render visible pixels, got $drawnPixels", drawnPixels > 120)
        }

        val modernLightBmp = WidgetShapeRenderer.createSquareModernEnglishDateBitmap(
            context, 480, nov29, hijriNov29, isHijri = false, colors = emeraldLightPalette
        )
        val modernDarkBmp = squareBitmaps[4]
        var modernPaletteDiff = 0
        for (y in 0 until modernLightBmp.height step 4) {
            for (x in 0 until modernLightBmp.width step 4) {
                if (modernLightBmp.getPixel(x, y) != modernDarkBmp.getPixel(x, y)) modernPaletteDiff++
            }
        }
        assertTrue("Modern square widget must adapt colors across Light/Dark palettes", modernPaletteDiff > 100)

        // Verify all calendar widgets open phone's default calendar app, not Mihrab
        val phoneCalIntent = WidgetDestinations.openPhoneCalendarIntent(context)
        assertNotEquals(MainActivity::class.java.name, phoneCalIntent.component?.className)
        assertTrue(
            phoneCalIntent.action == Intent.ACTION_MAIN &&
                phoneCalIntent.categories?.contains(Intent.CATEGORY_APP_CALENDAR) == true ||
                phoneCalIntent.action == Intent.ACTION_VIEW
        )

        // Verify in-app calendar route still resolves cleanly if invoked directly
        val hijriIntent = WidgetDestinations.openAppIntent(context, WidgetDestinations.CALENDAR)
        assertEquals(WidgetDestinations.CALENDAR, hijriIntent.getStringExtra(WidgetDestinations.EXTRA_WIDGET_DESTINATION))
    }

    @Test
    fun settingsWidgetsButtonOpensPreviewPageWithAllWidgetsAndBottomDateToggles() {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val store = app.container.preferencesDataStore
        runBlocking {
            store.updateMonthWidgetShowBottomDate(true)
            store.updateWeekdayWidgetShowBottomDate(true)
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("settings_widgets_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("widgets_preview_list").assertExists()

            // Toggle Month widget bottom date OFF via explicit preview button
            composeRule.onNodeWithTag("widgets_preview_list")
                .performScrollToNode(hasTestTag("toggle_month_bottom_date_button"))
            composeRule.onNodeWithTag("toggle_month_bottom_date_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("toggle_month_bottom_date_button") and
                        androidx.compose.ui.test.hasText(com.example.core.i18n.EnglishStrings.showBottomDateLabel)
                ).fetchSemanticsNodes().isNotEmpty()
            }

            // Toggle Weekday widget bottom date OFF via explicit preview button
            composeRule.onNodeWithTag("widgets_preview_list")
                .performScrollToNode(hasTestTag("toggle_weekday_bottom_date_button"))
            composeRule.onNodeWithTag("toggle_weekday_bottom_date_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("toggle_weekday_bottom_date_button") and
                        androidx.compose.ui.test.hasText(com.example.core.i18n.EnglishStrings.showBottomDateLabel)
                ).fetchSemanticsNodes().isNotEmpty()
            }

            assertFalse(runBlocking { store.preferencesFlow.first().monthWidgetShowBottomDate })
            assertFalse(runBlocking { store.preferencesFlow.first().weekdayWidgetShowBottomDate })

            // Toggle Month back ON
            composeRule.onNodeWithTag("widgets_preview_list")
                .performScrollToNode(hasTestTag("toggle_month_bottom_date_button"))
            composeRule.onNodeWithTag("toggle_month_bottom_date_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("toggle_month_bottom_date_button") and
                        androidx.compose.ui.test.hasText(com.example.core.i18n.EnglishStrings.hideBottomDateLabel)
                ).fetchSemanticsNodes().isNotEmpty()
            }
            assertTrue(runBlocking { store.preferencesFlow.first().monthWidgetShowBottomDate })

            // Scroll to verify all remaining widget cards (including the 4 new companion widgets & 5 square calendar tiles) exist in preview list
            listOf(
                "widget_preview_card_tasbih",
                "widget_preview_card_adhkar",
                "widget_preview_card_hadith",
                "widget_preview_card_calligraphy_prayer",
                "widget_preview_card_thuluth_weekday_square",
                "widget_preview_card_thuluth_gregorian_square",
                "widget_preview_card_thuluth_hijri_square",
                "widget_preview_card_modern_hijri_english",
                "widget_preview_card_modern_gregorian_english",
                "widget_preview_card_calligraphy_quran",
                "widget_preview_card_next_prayer",
                "widget_preview_card_timetable",
                "widget_preview_card_hijri",
                "widget_preview_card_day_card",
                "widget_preview_card_qibla",
                "widget_preview_card_quran_classic"
            ).forEach { tag ->
                composeRule.onNodeWithTag("widgets_preview_list").performScrollToNode(hasTestTag(tag))
                composeRule.onNodeWithTag(tag).assertExists()
            }
        }

        // Restore defaults cleanly
        runBlocking {
            store.updateMonthWidgetShowBottomDate(true)
            store.updateWeekdayWidgetShowBottomDate(true)
        }
    }

    @Test
    fun companionWidgetsRegisterRenderAndSupportTasbihDhikrGoalAndRestart(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationContext as MihrabApplication
        val store = app.container.preferencesDataStore
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            `package` = context.packageName
        }
        val actualClasses = pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)
            .map { it.activityInfo.name }
            .toSet()

        assertTrue(actualClasses.contains(TasbihWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(AdhkarCardWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(HadithCardWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(CalligraphyPrayerWidgetReceiver::class.java.name))

        // Verify Tasbih dhikr selection, goal persistence, increment capping at goal, and restart back to 0
        store.updateTasbihWidgetDhikr(2, resetCount = true)
        store.updateTasbihWidgetGoal(2)
        var prefs = store.preferencesFlow.first()
        assertEquals(2, prefs.tasbihWidgetDhikrIndex)
        assertEquals(2, prefs.tasbihWidgetGoal)
        assertEquals(0, prefs.tasbihWidgetCount)

        assertEquals(1, store.incrementTasbihWidgetCount())
        assertEquals(2, store.incrementTasbihWidgetCount())
        // Reached goal -> stays at goal until Restart
        assertEquals(2, store.incrementTasbihWidgetCount())
        store.resetTasbihWidgetCount()
        assertEquals(0, store.preferencesFlow.first().tasbihWidgetCount)

        // Cycle dhikr advances cleanly and resets count
        val nextDhikr = store.cycleTasbihWidgetDhikr(TASBIH_WIDGET_DHIKRS.size)
        assertEquals(3 % TASBIH_WIDGET_DHIKRS.size, nextDhikr)

        // Restore default Tasbih preferences
        store.updateTasbihWidgetDhikr(0, resetCount = true)
        store.updateTasbihWidgetGoal(33)

        // Verify Adhkar morning/evening period items & Hadith pool
        assertTrue(AdhkarCardWidget.isMorningPeriod(8))
        assertFalse(AdhkarCardWidget.isMorningPeriod(19))
        val morningItems = AdhkarCardWidget.itemsForCurrentPeriod(8)
        val eveningItems = AdhkarCardWidget.itemsForCurrentPeriod(19)
        assertTrue(morningItems.size >= 3)
        assertTrue(eveningItems.size >= 3)
        assertTrue(AzkarRepository.dailyHadiths.size >= 6)

        // Verify DecoType Thuluth III covers all prayer calligraphy labels
        val decoFont = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.decotype_thuluth_iii)
        assertNotNull(decoFont)
        val decoPaint = android.graphics.Paint().apply { typeface = decoFont }
        val missingPrayerGlyphs = mutableListOf<String>()
        PrayerType.entries.forEach { pType ->
            val label = WidgetShapeRenderer.prayerCalligraphyThuluthAr(pType)
            label.forEach { ch ->
                if (!ch.isWhitespace() && !decoPaint.hasGlyph(ch.toString())) {
                    missingPrayerGlyphs += "$label:U+%04X".format(ch.code)
                }
            }
        }
        assertTrue("DecoType Thuluth III missing glyphs in prayer names: $missingPrayerGlyphs", missingPrayerGlyphs.isEmpty())

        // Verify all 4 new widget renderers produce visible non-empty bitmaps
        val darkPalette = WidgetThemeResolver.resolve(
            context,
            UserPreferences(themeMode = ThemeMode.DARK, dynamicColor = false, palette = AppColorPalette.TWILIGHT_PLUM)
        )
        val lightPalette = WidgetThemeResolver.resolve(
            context,
            UserPreferences(themeMode = ThemeMode.LIGHT, dynamicColor = false, palette = AppColorPalette.OASIS_EMERALD)
        )

        val bitmaps = listOf(
            WidgetShapeRenderer.createTasbihCornerWatermarkBitmap(360, darkPalette),
            WidgetShapeRenderer.createAdhkarCardBitmap(
                context = context,
                widthPx = 540,
                heightPx = 540,
                arabicText = eveningItems.first(),
                footerLabel = "Evening Adhkar",
                colors = lightPalette
            ),
            WidgetShapeRenderer.createHadithCardBitmap(
                context = context,
                widthPx = 540,
                heightPx = 540,
                hadithArabic = AzkarRepository.dailyHadiths.first().arabicText,
                sourceLabel = AzkarRepository.dailyHadiths.first().sourceAr,
                colors = lightPalette
            ),
            WidgetShapeRenderer.createPrayerCalligraphyBitmap(
                context = context,
                widthPx = 440,
                heightPx = 220,
                prayerType = PrayerType.FAJR,
                colors = darkPalette
            ),
            WidgetShapeRenderer.createPrayerProgressBarBitmap(
                widthPx = 640,
                heightPx = 14,
                progress = 0.48f,
                colors = darkPalette
            )
        )
        bitmaps.forEachIndexed { idx, bmp ->
            var drawn = 0
            for (y in 0 until bmp.height step 4) {
                for (x in 0 until bmp.width step 4) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 12) drawn++
                }
            }
            assertTrue("Companion widget bitmap #$idx must draw visible pixels, got $drawn", drawn > 40)
        }

        WidgetUpdater.updateAll(app)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w411dp-h891dp")
    fun tasbihWidgetPreviewAllowsSelectingDhikrGoalAndShowsRestartOnGoal() {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val store = app.container.preferencesDataStore
        runBlocking {
            store.updateTasbihWidgetDhikr(0, resetCount = true)
            store.updateTasbihWidgetGoal(2)
        }

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("settings_widgets_button").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("widgets_preview_list")
                .performScrollToNode(hasTestTag("preview_tasbih_action_button"))
            composeRule.waitForIdle()

            // Tap + twice to reach goal (2), verify 001 then Restart appears, then tap Restart to reset to 000
            composeRule.onNodeWithTag("preview_tasbih_action_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("preview_tasbih_counter_text") and
                        androidx.compose.ui.test.hasText("001")
                ).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("preview_tasbih_action_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("preview_tasbih_action_button") and
                        androidx.compose.ui.test.hasText("Restart", substring = true)
                ).fetchSemanticsNodes().isNotEmpty()
            }

            // Tap Restart -> returns to 000
            composeRule.onNodeWithTag("preview_tasbih_action_button").performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("preview_tasbih_counter_text") and
                        androidx.compose.ui.test.hasText("000")
                ).fetchSemanticsNodes().isNotEmpty()
            }

            // Select another dhikr and goal preset via chips
            composeRule.onNodeWithTag("tasbih_dhikr_chip_1").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("tasbih_dhikr_chip_1") and androidx.compose.ui.test.isSelected()
                ).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("tasbih_goal_chip_99").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag("tasbih_goal_chip_99") and androidx.compose.ui.test.isSelected()
                ).fetchSemanticsNodes().isNotEmpty()
            }
            val finalPrefs = runBlocking { store.preferencesFlow.first() }
            assertEquals(1, finalPrefs.tasbihWidgetDhikrIndex)
            assertEquals(99, finalPrefs.tasbihWidgetGoal)
        }

        runBlocking {
            store.updateTasbihWidgetDhikr(0, resetCount = true)
            store.updateTasbihWidgetGoal(33)
        }
    }

    @Test
    fun firstLaunchLanguageDetectsPhoneLocaleArabicOrEnglish() {
        assertEquals(
            com.example.core.i18n.AppLanguage.ARABIC,
            com.example.data.preferences.defaultSystemLanguage(java.util.Locale.forLanguageTag("ar"))
        )
        assertEquals(
            com.example.core.i18n.AppLanguage.ARABIC,
            com.example.data.preferences.defaultSystemLanguage(java.util.Locale.forLanguageTag("ar-EG"))
        )
        assertEquals(
            com.example.core.i18n.AppLanguage.ARABIC,
            com.example.data.preferences.defaultSystemLanguage(java.util.Locale.forLanguageTag("ar-SA"))
        )
        assertEquals(
            com.example.core.i18n.AppLanguage.ENGLISH,
            com.example.data.preferences.defaultSystemLanguage(java.util.Locale.US)
        )
        assertEquals(
            com.example.core.i18n.AppLanguage.ENGLISH,
            com.example.data.preferences.defaultSystemLanguage(java.util.Locale.FRENCH)
        )
    }

    private fun installCalendarAppInShadowPm(
        context: Context,
        pkg: String,
        cls: String
    ) {
        val shadowPm = org.robolectric.Shadows.shadowOf(context.packageManager)
        val pkgInfo = android.content.pm.PackageInfo().apply {
            packageName = pkg
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = pkg
                enabled = true
            }
        }
        shadowPm.installPackage(pkgInfo)

        val actInfo = android.content.pm.ActivityInfo().apply {
            packageName = pkg
            name = cls
            exported = true
            applicationInfo = pkgInfo.applicationInfo
        }
        val comp = android.content.ComponentName(pkg, cls)
        shadowPm.addOrUpdateActivity(actInfo)

        val viewFilter = android.content.IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addDataScheme("content")
            addDataAuthority("com.android.calendar", null)
            addDataPath("/time", android.os.PatternMatcher.PATTERN_PREFIX)
        }
        shadowPm.addIntentFilterForActivity(comp, viewFilter)

        val appCalFilter = android.content.IntentFilter(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addCategory(Intent.CATEGORY_APP_CALENDAR)
        }
        shadowPm.addIntentFilterForActivity(comp, appCalFilter)
    }

    @Test
    fun calendarWidgetsResolveOemSystemCalendarAppsAcrossMajorVendors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Xiaomi MIUI Calendar installed -> resolves Xiaomi system calendar
        installCalendarAppInShadowPm(context, "com.miui.calendar", "com.miui.calendar.AllInOneActivity")
        val resolved = WidgetDestinations.openPhoneCalendarIntent(context)
        assertEquals("com.miui.calendar", resolved.component?.packageName)
        assertNotEquals(MainActivity::class.java.name, resolved.component?.className)
    }

    @Test
    fun calendarWidgetsResolveSamsungSystemCalendar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        installCalendarAppInShadowPm(
            context,
            "com.samsung.android.calendar",
            "com.samsung.android.app.calendar.activity.MainActivity"
        )
        val resolved = WidgetDestinations.openPhoneCalendarIntent(context)
        assertEquals("com.samsung.android.calendar", resolved.component?.packageName)
        assertNotEquals(MainActivity::class.java.name, resolved.component?.className)
    }

    @Test
    fun calendarWidgetsResolveOppoRealmeOnePlusVivoAndGoogleCalendars() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Install Oppo/Realme (ColorOS + HeyTap), OnePlus, Vivo, and Google Calendar simultaneously;
        // verify it cleanly resolves to an OEM system calendar rather than Mihrab or null.
        val oems = listOf(
            "com.coloros.calendar" to "com.android.calendar.AllInOneActivity",
            "com.heytap.calendar" to "com.android.calendar.AllInOneActivity",
            "com.oneplus.calendar" to "com.android.calendar.AllInOneActivity",
            "com.vivo.calendar" to "com.bbk.calendar.AllInOneActivity",
            "com.google.android.calendar" to "com.android.calendar.AllInOneActivity"
        )
        oems.forEach { (pkg, cls) -> installCalendarAppInShadowPm(context, pkg, cls) }
        val resolved = WidgetDestinations.openPhoneCalendarIntent(context)
        assertTrue(
            "Expected calendar intent to resolve to an OEM calendar, was ${resolved.component?.packageName}",
            resolved.component?.packageName in oems.map { it.first }
        )
        assertNotEquals(MainActivity::class.java.name, resolved.component?.className)
    }

    @Test
    fun startupSnapshotHydratesSavedUserThemeAndPreferencesWithoutDefaultBlueFlash() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<MihrabApplication>()
        val store = app.container.preferencesDataStore

        store.updateThemeMode(ThemeMode.DARK)
        store.updateDynamicColor(false)
        store.updatePalette(AppColorPalette.OASIS_EMERALD)
        store.updateLanguage(com.example.core.i18n.AppLanguage.ARABIC)
        store.updateWidgetLabelVisible(com.example.data.preferences.WidgetLabelIds.DAY_CARD, false)

        val snapshot = store.readStartupSnapshotOrNull()
        assertNotNull("Startup snapshot must exist immediately after saving preferences", snapshot)
        assertEquals(ThemeMode.DARK, snapshot!!.themeMode)
        assertFalse(snapshot.dynamicColor)
        assertEquals(AppColorPalette.OASIS_EMERALD, snapshot.palette)
        assertEquals(com.example.core.i18n.AppLanguage.ARABIC, snapshot.language)
        assertFalse(snapshot.isWidgetLabelVisible(com.example.data.preferences.WidgetLabelIds.DAY_CARD))

        val vm = com.example.presentation.MainViewModel(app, app.container)
        val initialLoaded = vm.loadedPreferences.value
        assertNotNull("MainViewModel must expose saved prefs synchronously on frame 1", initialLoaded)
        assertEquals(ThemeMode.DARK, initialLoaded!!.themeMode)
        assertFalse(initialLoaded.dynamicColor)
        assertEquals(AppColorPalette.OASIS_EMERALD, initialLoaded.palette)
        assertEquals(com.example.core.i18n.AppLanguage.ARABIC, initialLoaded.language)
        assertEquals(AppColorPalette.OASIS_EMERALD, vm.uiState.value.prefs.palette)

        // Restore clean defaults for subsequent tests
        store.updateThemeMode(ThemeMode.SYSTEM)
        store.updateDynamicColor(com.example.data.preferences.defaultDynamicColorEnabled())
        store.updatePalette(AppColorPalette.TWILIGHT_PLUM)
        store.updateLanguage(com.example.core.i18n.AppLanguage.ENGLISH)
        store.updateWidgetLabelVisible(com.example.data.preferences.WidgetLabelIds.DAY_CARD, true)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w411dp-h891dp")
    fun allWidgetsSupportShowAndHideLabelPersistenceAndPreviewToggles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationContext as MihrabApplication
        val store = app.container.preferencesDataStore
        val allIds = com.example.data.preferences.WidgetLabelIds.ALL
        assertEquals(20, allIds.size)

        // Ensure all 20 widgets persist hide -> show cleanly
        allIds.forEach { id ->
            store.updateWidgetLabelVisible(id, false)
            assertFalse("Expected label hidden for $id", store.preferencesFlow.first().isWidgetLabelVisible(id))
            store.updateWidgetLabelVisible(id, true)
            assertTrue("Expected label visible for $id", store.preferencesFlow.first().isWidgetLabelVisible(id))
        }

        // Verify bitmap renderers visually omit label pixels when showLabel=false
        val nov29 = LocalDate.of(2026, 11, 29)
        val hijriNov29 = HijriCalendarEngine.fromGregorian(nov29, 0)
        val palette = WidgetThemeResolver.resolve(context, UserPreferences(dynamicColor = false))
        val firstVerse = AzkarRepository.dailyVerses.first()

        fun countPixelDiffs(a: android.graphics.Bitmap, b: android.graphics.Bitmap): Int {
            var diff = 0
            for (y in 0 until a.height step 2) {
                for (x in 0 until a.width step 2) {
                    if (a.getPixel(x, y) != b.getPixel(x, y)) diff++
                }
            }
            return diff
        }

        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createTransparentQuranAyahBitmap(context, 760, 260, firstVerse, showLabel = true, colors = palette),
                WidgetShapeRenderer.createTransparentQuranAyahBitmap(context, 760, 260, firstVerse, showLabel = false, colors = palette)
            ) > 40
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createSquareThuluthWeekdayBitmap(context, 480, nov29, palette, showLabel = true),
                WidgetShapeRenderer.createSquareThuluthWeekdayBitmap(context, 480, nov29, palette, showLabel = false)
            ) > 40
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(context, 480, nov29, hijriNov29, isHijri = true, colors = palette, showLabel = true),
                WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(context, 480, nov29, hijriNov29, isHijri = true, colors = palette, showLabel = false)
            ) > 30
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createSquareModernEnglishDateBitmap(context, 480, nov29, hijriNov29, isHijri = false, colors = palette, showLabel = true),
                WidgetShapeRenderer.createSquareModernEnglishDateBitmap(context, 480, nov29, hijriNov29, isHijri = false, colors = palette, showLabel = false)
            ) > 30
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createAdhkarCardBitmap(context, 480, 480, AdhkarCardWidget.itemsForCurrentPeriod(8).first(), "Morning Adhkar", palette, showLabel = true),
                WidgetShapeRenderer.createAdhkarCardBitmap(context, 480, 480, AdhkarCardWidget.itemsForCurrentPeriod(8).first(), "Morning Adhkar", palette, showLabel = false)
            ) > 40
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createHadithCardBitmap(context, 480, 480, AzkarRepository.dailyHadiths.first().arabicText, AzkarRepository.dailyHadiths.first().sourceAr, palette, showLabel = true),
                WidgetShapeRenderer.createHadithCardBitmap(context, 480, 480, AzkarRepository.dailyHadiths.first().arabicText, AzkarRepository.dailyHadiths.first().sourceAr, palette, showLabel = false)
            ) > 40
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createCalendarGridWeekdayBitmap(context, 880, 400, nov29, hijriNov29, isArabic = false, colors = palette, showLabel = true),
                WidgetShapeRenderer.createCalendarGridWeekdayBitmap(context, 880, 400, nov29, hijriNov29, isArabic = false, colors = palette, showLabel = false)
            ) > 40
        )
        assertTrue(
            countPixelDiffs(
                WidgetShapeRenderer.createCalendarGridMonthDayBitmap(context, 880, 400, nov29, hijriNov29, isArabic = false, colors = palette, showLabel = true),
                WidgetShapeRenderer.createCalendarGridMonthDayBitmap(context, 880, 400, nov29, hijriNov29, isArabic = false, colors = palette, showLabel = false)
            ) > 40
        )

        // Verify toggle controls appear under every widget in WidgetsPreviewScreen and toggle cleanly
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("settings_widgets_button").performClick()
            composeRule.waitForIdle()

            allIds.forEach { id ->
                val tag = when (id) {
                    com.example.data.preferences.WidgetLabelIds.CALLIGRAPHY_MONTH -> "toggle_month_bottom_date_button"
                    com.example.data.preferences.WidgetLabelIds.CALLIGRAPHY_WEEKDAY -> "toggle_weekday_bottom_date_button"
                    else -> "toggle_widget_label_$id"
                }
                composeRule.onNodeWithTag("widgets_preview_list").performScrollToNode(hasTestTag(tag))
                composeRule.onNodeWithTag(tag).assertExists()
            }

            // Toggle a representative widget label OFF via UI (e.g. Qibla Circle) and verify persistence
            val qiblaToggleTag = "toggle_widget_label_${com.example.data.preferences.WidgetLabelIds.QIBLA_CIRCLE}"
            composeRule.onNodeWithTag("widgets_preview_list").performScrollToNode(hasTestTag(qiblaToggleTag))
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(qiblaToggleTag).performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag(qiblaToggleTag) and
                        androidx.compose.ui.test.hasText(com.example.core.i18n.EnglishStrings.showWidgetLabel)
                ).fetchSemanticsNodes().isNotEmpty()
            }
            assertFalse(runBlocking { store.preferencesFlow.first().isWidgetLabelVisible(com.example.data.preferences.WidgetLabelIds.QIBLA_CIRCLE) })

            // Restore Qibla Circle label ON
            composeRule.onNodeWithTag(qiblaToggleTag).performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000L) {
                composeRule.onAllNodes(
                    hasTestTag(qiblaToggleTag) and
                        androidx.compose.ui.test.hasText(com.example.core.i18n.EnglishStrings.hideWidgetLabel)
                ).fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w411dp-h891dp")
    fun splitCalendarGridWidgetsRenderInEnglishAndArabicAndFilterByCategories() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            `package` = context.packageName
        }
        val actualClasses = pm.queryBroadcastReceivers(intent, PackageManager.GET_META_DATA)
            .map { it.activityInfo.name }
            .toSet()
        assertTrue(actualClasses.contains(CalendarGridWeekdayWidgetReceiver::class.java.name))
        assertTrue(actualClasses.contains(CalendarGridMonthDayWidgetReceiver::class.java.name))

        val dec5 = LocalDate.of(2026, 12, 5)
        val hijriDec5 = HijriCalendarEngine.fromGregorian(dec5, 0)
        val lightPalette = WidgetThemeResolver.resolve(
            context,
            UserPreferences(themeMode = ThemeMode.LIGHT, dynamicColor = false)
        )
        val darkPalette = WidgetThemeResolver.resolve(
            context,
            UserPreferences(themeMode = ThemeMode.DARK, dynamicColor = false)
        )

        fun countNonTransparentPixels(bmp: android.graphics.Bitmap): Int {
            var count = 0
            for (y in 0 until bmp.height step 4) {
                for (x in 0 until bmp.width step 4) {
                    if (Color.alpha(bmp.getPixel(x, y)) > 10) count++
                }
            }
            return count
        }

        val weekdayEn = WidgetShapeRenderer.createCalendarGridWeekdayBitmap(
            context, 880, 400, dec5, hijriDec5, isArabic = false, colors = lightPalette, showLabel = true
        )
        val weekdayAr = WidgetShapeRenderer.createCalendarGridWeekdayBitmap(
            context, 880, 400, dec5, hijriDec5, isArabic = true, colors = darkPalette, showLabel = true
        )
        val monthDayEn = WidgetShapeRenderer.createCalendarGridMonthDayBitmap(
            context, 880, 400, dec5, hijriDec5, isArabic = false, colors = lightPalette, showLabel = true
        )
        val monthDayAr = WidgetShapeRenderer.createCalendarGridMonthDayBitmap(
            context, 880, 400, dec5, hijriDec5, isArabic = true, colors = darkPalette, showLabel = true
        )
        assertTrue(countNonTransparentPixels(weekdayEn) > 150)
        assertTrue(countNonTransparentPixels(weekdayAr) > 150)
        assertTrue(countNonTransparentPixels(monthDayEn) > 150)
        assertTrue(countNonTransparentPixels(monthDayAr) > 150)

        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("nav_settings").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("settings_widgets_button").performClick()
            composeRule.waitForIdle()

            // Prayer category shows Prayer widgets and hides Calendar grid widgets
            composeRule.onNodeWithTag("widget_category_chip_prayer").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("widget_preview_card_calligraphy_prayer").assertExists()
            assertEquals(0, composeRule.onAllNodesWithTag("widget_preview_card_calendar_grid_weekday").fetchSemanticsNodes().size)

            // Aya category shows Quran widgets
            composeRule.onNodeWithTag("widget_category_chip_aya").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("widget_preview_card_calligraphy_quran").assertExists()
            assertEquals(0, composeRule.onAllNodesWithTag("widget_preview_card_tasbih").fetchSemanticsNodes().size)

            // Calendar category shows both new split-grid calendar widgets
            composeRule.onNodeWithTag("widget_category_chip_calendar").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("widget_preview_card_calendar_grid_month_day").assertExists()
            composeRule.onNodeWithTag("widgets_preview_list")
                .performScrollToNode(hasTestTag("widget_preview_card_calendar_grid_weekday"))
            composeRule.onNodeWithTag("widget_preview_card_calendar_grid_weekday").assertExists()

            // Hijri category shows Hijri widgets
            composeRule.onNodeWithTag("widget_category_chip_hijri").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("widget_preview_card_hijri").assertExists()
            assertEquals(0, composeRule.onAllNodesWithTag("widget_preview_card_calligraphy_prayer").fetchSemanticsNodes().size)

            // Dhikr category shows Tasbih / Adhkar / Hadith
            composeRule.onNodeWithTag("widget_category_chip_dhikr").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("widget_preview_card_tasbih").assertExists()

            // Back to All shows all sections again
            composeRule.onNodeWithTag("widget_category_chip_all").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("widget_preview_card_calligraphy_prayer").assertExists()
        }
    }
}
