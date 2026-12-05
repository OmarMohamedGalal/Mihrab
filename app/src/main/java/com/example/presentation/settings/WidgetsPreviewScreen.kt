package com.example.presentation.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalStrings
import com.example.core.util.FormattingUtils
import com.example.data.azkar.AzkarRepository
import com.example.data.preferences.WidgetLabelIds
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.prayer.PrayerType
import com.example.presentation.MainUiState
import com.example.presentation.MainViewModel
import com.example.ui.theme.NotoSansArabicFamily
import com.example.ui.theme.RobotoMonoFamily
import com.example.widgets.AdhkarCardWidget
import com.example.widgets.AdhkarCardWidgetReceiver
import com.example.widgets.CalendarGridMonthDayWidgetReceiver
import com.example.widgets.CalendarGridWeekdayWidgetReceiver
import com.example.widgets.CalligraphyMonthWidgetReceiver
import com.example.widgets.CalligraphyPrayerWidgetReceiver
import com.example.widgets.CalligraphyWeekdayWidgetReceiver
import com.example.widgets.DayCardWidgetReceiver
import com.example.widgets.HadithCardWidgetReceiver
import com.example.widgets.HijriDateWidgetReceiver
import com.example.widgets.ModernGregorianEnglishWidgetReceiver
import com.example.widgets.ModernHijriEnglishWidgetReceiver
import com.example.widgets.PrayerGlanceWidgetReceiver
import com.example.widgets.PrayerTimetableWidgetReceiver
import com.example.widgets.QiblaCircleWidgetReceiver
import com.example.widgets.QuranVerseWidgetReceiver
import com.example.widgets.ResolvedWidgetPalette
import com.example.widgets.TASBIH_WIDGET_DHIKRS
import com.example.widgets.TASBIH_WIDGET_GOALS
import com.example.widgets.TasbihWidgetDhikr
import com.example.widgets.TasbihWidgetReceiver
import com.example.widgets.ThuluthGregorianSquareWidgetReceiver
import com.example.widgets.ThuluthHijriSquareWidgetReceiver
import com.example.widgets.ThuluthWeekdaySquareWidgetReceiver
import com.example.widgets.TransparentQuranVerseWidgetReceiver
import com.example.widgets.WidgetDestinations
import com.example.widgets.WidgetShapeRenderer
import com.example.widgets.WidgetThemeResolver
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class WidgetCategory(val testTag: String) {
    ALL("widget_category_chip_all"),
    PRAYER("widget_category_chip_prayer"),
    AYA("widget_category_chip_aya"),
    CALENDAR("widget_category_chip_calendar"),
    HIJRI("widget_category_chip_hijri"),
    DHIKR("widget_category_chip_dhikr");

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.widgetCategoryAll
        PRAYER -> strings.widgetCategoryPrayer
        AYA -> strings.widgetCategoryAya
        CALENDAR -> strings.widgetCategoryCalendar
        HIJRI -> strings.widgetCategoryHijri
        DHIKR -> strings.widgetCategoryDhikr
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsPreviewScreen(
    uiState: MainUiState,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val strings = LocalStrings.current
    val prefs = uiState.prefs
    val isArabic = strings.language == AppLanguage.ARABIC
    val palette = remember(
        prefs.themeMode,
        prefs.dynamicColor,
        prefs.amoledDark,
        prefs.palette
    ) {
        WidgetThemeResolver.resolve(context, prefs)
    }

    val today = uiState.now.toLocalDate()
    val hijri = uiState.hijriDate
    val verses = AzkarRepository.dailyVerses
    val verseIdx = ((prefs.quranWidgetVerseIndex % verses.size) + verses.size) % verses.size
    val currentVerse = verses[verseIdx]

    val canPinWidget = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            runCatching {
                AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
            }.getOrDefault(false)
    }

    fun requestPin(receiverClass: Class<*>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                AppWidgetManager.getInstance(context).requestPinAppWidget(
                    ComponentName(context, receiverClass),
                    null,
                    null
                )
            }
        }
    }

    val stageBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        )
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(strings.widgetsPreviewTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("widgets_preview_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        var selectedCategory by rememberSaveable { mutableStateOf(WidgetCategory.ALL) }
        val listState = rememberLazyListState()
        LaunchedEffect(selectedCategory) {
            listState.scrollToItem(0)
        }
        fun showsCategory(cat: WidgetCategory): Boolean =
            selectedCategory == WidgetCategory.ALL || selectedCategory == cat

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("widget_category_filter_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetCategory.entries.forEach { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Done,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(category.label(strings), maxLines = 1) },
                        modifier = Modifier.testTag(category.testTag)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("widgets_preview_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = strings.widgetsPreviewHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // ================== CATEGORY: PRAYER ==================
                if (showsCategory(WidgetCategory.PRAYER)) {
                    if (selectedCategory == WidgetCategory.ALL) {
                        item {
                            WidgetCategorySectionHeader(
                                title = strings.widgetCategoryPrayer,
                                icon = Icons.Filled.Mosque
                            )
                        }
                    }

                    // 0d. Calligraphy Prayer Strip Widget (4x2 wide with DecoType Thuluth III + Progress Bar)
                    item {
                        val showPrayerStripLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_PRAYER)
                        WidgetPreviewCard(
                            title = if (isArabic) "شريط الصلوات بالثلث" else "Calligraphy Prayer Strip",
                            subtitle = if (isArabic) {
                                "المدينة والعد التنازلي واسم الصلاة القادمة بخط الثلث مع الصلوات الخمس وشريط التقدم"
                            } else {
                                "City, live countdown, Thuluth prayer calligraphy, 5-prayer strip & progress bar"
                            },
                            icon = Icons.Filled.Mosque,
                            actionBadge = strings.opensPrayerTimesLabel,
                            cardTestTag = "widget_preview_card_calligraphy_prayer",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(CalligraphyPrayerWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showPrayerStripLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_PRAYER, !showPrayerStripLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.CALLIGRAPHY_PRAYER}"
                        ) {
                            CalligraphyPrayerPreviewBox(
                                uiState = uiState,
                                palette = palette,
                                showLabel = showPrayerStripLabel
                            )
                        }
                    }

                    // 4. Next Prayer Widget
                    item {
                        val showNextPrayerLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.NEXT_PRAYER)
                        WidgetPreviewCard(
                            title = if (isArabic) "الصلاة القادمة" else "Next Prayer",
                            subtitle = if (isArabic) {
                                "الصلاة القادمة مع العد التنازلي وجدول الصلوات"
                            } else {
                                "Next prayer spotlight with live countdown and 5-prayer bar"
                            },
                            icon = Icons.Filled.Mosque,
                            actionBadge = strings.opensPrayerTimesLabel,
                            cardTestTag = "widget_preview_card_next_prayer",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(PrayerGlanceWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showNextPrayerLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.NEXT_PRAYER, !showNextPrayerLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.NEXT_PRAYER}"
                        ) {
                            NextPrayerPreviewBox(
                                uiState = uiState,
                                palette = palette,
                                showLabel = showNextPrayerLabel
                            )
                        }
                    }

                    // 5. Prayer Timetable Widget
                    item {
                        val showTimetableLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.TIMETABLE)
                        WidgetPreviewCard(
                            title = if (isArabic) "جدول الصلوات" else "Prayer Timetable",
                            subtitle = if (isArabic) {
                                "مواقيت الصلوات الخمس لليوم في بطاقات متدرجة"
                            } else {
                                "Today's 5 obligatory prayers in M3 tonal pill rows"
                            },
                            icon = Icons.Filled.Schedule,
                            actionBadge = strings.opensPrayerTimesLabel,
                            cardTestTag = "widget_preview_card_timetable",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(PrayerTimetableWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showTimetableLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.TIMETABLE, !showTimetableLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.TIMETABLE}"
                        ) {
                            PrayerTimetablePreviewBox(
                                uiState = uiState,
                                palette = palette,
                                showLabel = showTimetableLabel
                            )
                        }
                    }

                    // 8. Qibla Circle Widget
                    item {
                        val showQiblaLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.QIBLA_CIRCLE)
                        val qiblaBitmap = remember(uiState.qiblaBearing, palette) {
                            WidgetShapeRenderer.createQiblaCircleBitmap(
                                sizePx = 360,
                                qiblaBearingDeg = uiState.qiblaBearing,
                                colors = palette
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "دائرة القبلة" else "Qibla Circle",
                            subtitle = if (isArabic) {
                                "بوصلة دائرية توضح زاوية القبلة نحو الكعبة المشرفة"
                            } else {
                                "Expressive circular compass dial showing Qibla bearing"
                            },
                            icon = Icons.Filled.Explore,
                            actionBadge = strings.opensQiblaCompassLabel,
                            cardTestTag = "widget_preview_card_qibla",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(QiblaCircleWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showQiblaLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.QIBLA_CIRCLE, !showQiblaLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.QIBLA_CIRCLE}"
                        ) {
                            val bearingDeg = uiState.qiblaBearing.roundToInt()
                            val titleText = if (isArabic) "القبلة" else "Qibla"
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(164.dp)
                            ) {
                                Image(
                                    bitmap = qiblaBitmap,
                                    contentDescription = "$titleText $bearingDeg°",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (showQiblaLabel) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.primaryColor,
                                        modifier = Modifier.padding(top = 34.dp)
                                    ) {
                                        Text(
                                            text = "$titleText $bearingDeg°",
                                            color = palette.onPrimaryColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ================== CATEGORY: AYA ==================
                if (showsCategory(WidgetCategory.AYA)) {
                    if (selectedCategory == WidgetCategory.ALL) {
                        item {
                            WidgetCategorySectionHeader(
                                title = strings.widgetCategoryAya,
                                icon = Icons.Filled.AutoStories
                            )
                        }
                    }

                    // 3. Calligraphy Quran Ayah Widget
                    item {
                        val showCalligraphyQuranLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_QURAN)
                        val ayahBitmap = remember(currentVerse, showCalligraphyQuranLabel, palette) {
                            WidgetShapeRenderer.createTransparentQuranAyahBitmap(
                                context = context,
                                widthPx = 860,
                                heightPx = 280,
                                verse = currentVerse,
                                showLabel = showCalligraphyQuranLabel,
                                colors = palette
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "آية بالخط القرآني" else "Calligraphy Quran Ayah",
                            subtitle = if (isArabic) {
                                "آية قرآنية برسم مصحف المدينة مع اسم السورة ورقم الآية"
                            } else {
                                "Material 3 card with Madina script ayah and Surah pill"
                            },
                            icon = Icons.Filled.AutoStories,
                            actionBadge = strings.tapCyclesVerseLabel,
                            cardTestTag = "widget_preview_card_calligraphy_quran",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(TransparentQuranVerseWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showCalligraphyQuranLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_QURAN, !showCalligraphyQuranLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.CALLIGRAPHY_QURAN}",
                            controls = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isArabic) currentVerse.referenceAr else currentVerse.referenceEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.cycleQuranWidgetVerse() },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("preview_next_ayah_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.nextVerseButtonLabel)
                                    }
                                }
                            }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { viewModel.cycleQuranWidgetVerse() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Image(
                                    bitmap = ayahBitmap,
                                    contentDescription = "Calligraphy Quran Ayah widget preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(860f / 280f)
                                )
                            }
                        }
                    }

                    // 9. Daily Quran Verse Classic Card Widget
                    item {
                        val showQuranClassicLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.QURAN_CLASSIC)
                        WidgetPreviewCard(
                            title = if (isArabic) "آية اليوم (بطاقة)" else "Daily Quran Verse",
                            subtitle = if (isArabic) {
                                "بطاقة آية يومية بخط واضح مع المرجع"
                            } else {
                                "Daily Quran verse card with translation and tap-to-cycle"
                            },
                            icon = Icons.Filled.AutoStories,
                            actionBadge = strings.tapCyclesVerseLabel,
                            cardTestTag = "widget_preview_card_quran_classic",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(QuranVerseWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showQuranClassicLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.QURAN_CLASSIC, !showQuranClassicLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.QURAN_CLASSIC}",
                            controls = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    FilledTonalButton(
                                        onClick = { viewModel.cycleQuranWidgetVerse() },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("preview_classic_next_ayah_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.nextVerseButtonLabel)
                                    }
                                }
                            }
                        ) {
                            DailyQuranVersePreviewBox(
                                verseArabic = currentVerse.arabicText,
                                verseTranslationEn = currentVerse.translationEn,
                                reference = if (isArabic) currentVerse.referenceAr else currentVerse.referenceEn,
                                showLabel = showQuranClassicLabel,
                                isArabic = isArabic,
                                palette = palette
                            )
                        }
                    }
                }

                // ================== CATEGORY: CALENDAR ==================
                if (showsCategory(WidgetCategory.CALENDAR)) {
                    if (selectedCategory == WidgetCategory.ALL) {
                        item {
                            WidgetCategorySectionHeader(
                                title = strings.widgetCategoryCalendar,
                                icon = Icons.Filled.CalendarViewMonth
                            )
                        }
                    }

                    // New Split Calendar Grid 1: Month + Day Number left, Weekday & Hijri below, Month Grid right
                    item {
                        val showCalMonthDayLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALENDAR_GRID_MONTH_DAY)
                        val calMonthDayBmp = remember(today, hijri, isArabic, showCalMonthDayLabel, palette) {
                            WidgetShapeRenderer.createCalendarGridMonthDayBitmap(
                                context = context,
                                widthPx = 880,
                                heightPx = 400,
                                today = today,
                                hijri = hijri,
                                isArabic = isArabic,
                                colors = palette,
                                showLabel = showCalMonthDayLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "تقويم الشهر ورقم اليوم" else "Calendar Month & Day Grid",
                            subtitle = if (isArabic) {
                                "الشهر ورقم اليوم مع اسم اليوم والتاريخ الهجري وجدول الشهر الكامل"
                            } else {
                                "Month & day spotlight with weekday & Hijri labels beside monthly grid"
                            },
                            icon = Icons.Filled.CalendarViewMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_calendar_grid_month_day",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(CalendarGridMonthDayWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showCalMonthDayLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.CALENDAR_GRID_MONTH_DAY, !showCalMonthDayLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.CALENDAR_GRID_MONTH_DAY}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = calMonthDayBmp,
                                    contentDescription = "Calendar Month & Day Grid widget preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(880f / 400f)
                                )
                            }
                        }
                    }

                    // New Split Calendar Grid 2: Weekday left, Hijri & Gregorian below, Month Grid right
                    item {
                        val showCalWeekdayLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALENDAR_GRID_WEEKDAY)
                        val calWeekdayBmp = remember(today, hijri, isArabic, showCalWeekdayLabel, palette) {
                            WidgetShapeRenderer.createCalendarGridWeekdayBitmap(
                                context = context,
                                widthPx = 880,
                                heightPx = 400,
                                today = today,
                                hijri = hijri,
                                isArabic = isArabic,
                                colors = palette,
                                showLabel = showCalWeekdayLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "تقويم الشهر واليوم" else "Calendar Weekday Grid",
                            subtitle = if (isArabic) {
                                "اسم اليوم مع التاريخ الهجري والميلادي وجدول الشهر الكامل"
                            } else {
                                "Weekday spotlight with Hijri & Gregorian dates beside monthly grid"
                            },
                            icon = Icons.Filled.CalendarViewMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_calendar_grid_weekday",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(CalendarGridWeekdayWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showCalWeekdayLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.CALENDAR_GRID_WEEKDAY, !showCalWeekdayLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.CALENDAR_GRID_WEEKDAY}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = calWeekdayBmp,
                                    contentDescription = "Calendar Weekday Grid widget preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(880f / 400f)
                                )
                            }
                        }
                    }

                    // 1. Calligraphy Month Widget (M3 Organic Pebble + Bottom Date button)
                    item {
                        val showMonthLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_MONTH)
                        val monthBitmap = remember(
                            today,
                            hijri,
                            showMonthLabel,
                            palette
                        ) {
                            WidgetShapeRenderer.createTransparentMonthDateBitmap(
                                context = context,
                                widthPx = 760,
                                heightPx = 350,
                                today = today,
                                hijri = hijri,
                                showBottomDate = showMonthLabel,
                                colors = palette
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "الشهر بالخط العربي" else "Calligraphy Month",
                            subtitle = if (isArabic) {
                                "الشهر بالخط العربي ورقم اليوم والتاريخ الهجري"
                            } else {
                                "Material 3 card with Dima Thuluth month calligraphy"
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_month",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(CalligraphyMonthWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showMonthLabel,
                            onToggleShowLabel = {
                                viewModel.setMonthWidgetShowBottomDate(!showMonthLabel)
                            },
                            labelToggleTestTag = "toggle_month_bottom_date_button",
                            labelShownStatus = strings.bottomDateShownStatus,
                            labelHiddenStatus = strings.bottomDateHiddenStatus,
                            showLabelActionText = strings.showBottomDateLabel,
                            hideLabelActionText = strings.hideBottomDateLabel
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.primaryContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Image(
                                    bitmap = monthBitmap,
                                    contentDescription = "Calligraphy Month widget preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(760f / 350f)
                                )
                            }
                        }
                    }

                    // 2. Calligraphy Weekday Widget (M3 Layered Squircle + Bottom Date button)
                    item {
                        val showWeekdayLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.CALLIGRAPHY_WEEKDAY)
                        val weekdayBitmap = remember(
                            today,
                            hijri,
                            showWeekdayLabel,
                            palette
                        ) {
                            WidgetShapeRenderer.createTransparentWeekdayBitmap(
                                context = context,
                                widthPx = 760,
                                heightPx = 350,
                                today = today,
                                hijri = hijri,
                                showBottomDate = showWeekdayLabel,
                                colors = palette
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "اليوم بالخط العربي" else "Calligraphy Weekday",
                            subtitle = if (isArabic) {
                                "اسم اليوم بالخط العربي والتاريخ الميلادي والهجري"
                            } else {
                                "Material 3 card with Arabic weekday calligraphy"
                            },
                            icon = Icons.Filled.Today,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_weekday",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(CalligraphyWeekdayWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showWeekdayLabel,
                            onToggleShowLabel = {
                                viewModel.setWeekdayWidgetShowBottomDate(!showWeekdayLabel)
                            },
                            labelToggleTestTag = "toggle_weekday_bottom_date_button",
                            labelShownStatus = strings.bottomDateShownStatus,
                            labelHiddenStatus = strings.bottomDateHiddenStatus,
                            showLabelActionText = strings.showBottomDateLabel,
                            hideLabelActionText = strings.hideBottomDateLabel
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.primaryContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Image(
                                    bitmap = weekdayBitmap,
                                    contentDescription = "Calligraphy Weekday widget preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(760f / 350f)
                                )
                            }
                        }
                    }

                    // 2b. Square Thuluth Weekday Tile
                    item {
                        val showSqWeekdayLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.THULUTH_WEEKDAY_SQUARE)
                        val sqWeekdayBmp = remember(today, showSqWeekdayLabel, palette) {
                            WidgetShapeRenderer.createSquareThuluthWeekdayBitmap(
                                context = context,
                                sizePx = 520,
                                today = today,
                                colors = palette,
                                showLabel = showSqWeekdayLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "مربع اليوم بالثلث" else "Thuluth Weekday Tile",
                            subtitle = if (isArabic) {
                                "اسم اليوم بخط DecoType Thuluth III مع التاريخ الميلادي"
                            } else {
                                "Square M3 tile with DecoType Thuluth III weekday & date"
                            },
                            icon = Icons.Filled.Today,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_thuluth_weekday_square",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(ThuluthWeekdaySquareWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showSqWeekdayLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.THULUTH_WEEKDAY_SQUARE, !showSqWeekdayLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.THULUTH_WEEKDAY_SQUARE}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(192.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.primaryContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = sqWeekdayBmp,
                                    contentDescription = "Thuluth Weekday Tile preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 2c. Square Thuluth Gregorian Month + Day Tile
                    item {
                        val showSqGregLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.THULUTH_GREGORIAN_SQUARE)
                        val sqGregBmp = remember(today, hijri, showSqGregLabel, palette) {
                            WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(
                                context = context,
                                sizePx = 520,
                                today = today,
                                hijri = hijri,
                                isHijri = false,
                                colors = palette,
                                showLabel = showSqGregLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "مربع الشهر الميلادي بالثلث" else "Thuluth Gregorian Tile",
                            subtitle = if (isArabic) {
                                "الشهر الميلادي بخط DecoType Thuluth III فوق رقم اليوم"
                            } else {
                                "Square M3 tile with DecoType Thuluth III Gregorian month & day"
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_thuluth_gregorian_square",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(ThuluthGregorianSquareWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showSqGregLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.THULUTH_GREGORIAN_SQUARE, !showSqGregLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.THULUTH_GREGORIAN_SQUARE}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(192.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.primaryContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = sqGregBmp,
                                    contentDescription = "Thuluth Gregorian Tile preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 2f. Square Modern English Gregorian Tile
                    item {
                        val showModernGregLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.MODERN_GREGORIAN_ENGLISH)
                        val sqModernGregBmp = remember(today, hijri, showModernGregLabel, palette) {
                            WidgetShapeRenderer.createSquareModernEnglishDateBitmap(
                                context = context,
                                sizePx = 520,
                                today = today,
                                hijri = hijri,
                                isHijri = false,
                                colors = palette,
                                showLabel = showModernGregLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "مربع الميلادي العصري" else "Modern Gregorian Tile",
                            subtitle = if (isArabic) {
                                "رقم اليوم الميلادي بخط عريض خلف رمز الشهر الإنجليزي الأنيق"
                            } else {
                                "Editorial M3 tile with condensed Gregorian day & spaced serif month"
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_modern_gregorian_english",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(ModernGregorianEnglishWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showModernGregLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.MODERN_GREGORIAN_ENGLISH, !showModernGregLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.MODERN_GREGORIAN_ENGLISH}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(192.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = sqModernGregBmp,
                                    contentDescription = "Modern Gregorian Tile preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 7. Day Card Widget (opens Phone Calendar)
                    item {
                        val showDayCardLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.DAY_CARD)
                        WidgetPreviewCard(
                            title = if (isArabic) "بطاقة اليوم" else "Day Card",
                            subtitle = if (isArabic) {
                                "اسم اليوم والتاريخ الميلادي الرقمي"
                            } else {
                                "Arabic weekday and numeric date — opens phone calendar"
                            },
                            icon = Icons.Filled.Today,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_day_card",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(DayCardWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showDayCardLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.DAY_CARD, !showDayCardLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.DAY_CARD}"
                        ) {
                            DayCardPreviewBox(
                                uiState = uiState,
                                palette = palette,
                                showLabel = showDayCardLabel,
                                onClick = { WidgetDestinations.openPhoneCalendar(context) }
                            )
                        }
                    }
                }

                // ================== CATEGORY: HIJRI ==================
                if (showsCategory(WidgetCategory.HIJRI)) {
                    if (selectedCategory == WidgetCategory.ALL) {
                        item {
                            WidgetCategorySectionHeader(
                                title = strings.widgetCategoryHijri,
                                icon = Icons.Filled.CalendarMonth
                            )
                        }
                    }

                    // 6. Hijri Date Widget (opens Phone Calendar)
                    item {
                        val showHijriLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.HIJRI_DATE)
                        WidgetPreviewCard(
                            title = if (isArabic) "التاريخ الهجري" else "Hijri Date",
                            subtitle = if (isArabic) {
                                "بطاقة التاريخ الهجري والميلادي والمناسبات الإسلامية"
                            } else {
                                "Hijri & Gregorian date card with upcoming Islamic occasion"
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_hijri",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(HijriDateWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showHijriLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.HIJRI_DATE, !showHijriLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.HIJRI_DATE}"
                        ) {
                            HijriDatePreviewBox(
                                uiState = uiState,
                                palette = palette,
                                showLabel = showHijriLabel,
                                onClick = { WidgetDestinations.openPhoneCalendar(context) }
                            )
                        }
                    }

                    // 2d. Square Thuluth Hijri Month + Day Tile
                    item {
                        val showSqHijriLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.THULUTH_HIJRI_SQUARE)
                        val sqHijriBmp = remember(today, hijri, showSqHijriLabel, palette) {
                            WidgetShapeRenderer.createSquareThuluthMonthDayBitmap(
                                context = context,
                                sizePx = 520,
                                today = today,
                                hijri = hijri,
                                isHijri = true,
                                colors = palette,
                                showLabel = showSqHijriLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "مربع الشهر الهجري بالثلث" else "Thuluth Hijri Tile",
                            subtitle = if (isArabic) {
                                "الشهر الهجري بخط DecoType Thuluth III فوق رقم اليوم"
                            } else {
                                "Square M3 tile with DecoType Thuluth III Hijri month & day"
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_thuluth_hijri_square",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(ThuluthHijriSquareWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showSqHijriLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.THULUTH_HIJRI_SQUARE, !showSqHijriLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.THULUTH_HIJRI_SQUARE}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(192.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.primaryContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = sqHijriBmp,
                                    contentDescription = "Thuluth Hijri Tile preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 2e. Square Modern English Hijri Tile
                    item {
                        val showModernHijriLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.MODERN_HIJRI_ENGLISH)
                        val sqModernHijriBmp = remember(today, hijri, showModernHijriLabel, palette) {
                            WidgetShapeRenderer.createSquareModernEnglishDateBitmap(
                                context = context,
                                sizePx = 520,
                                today = today,
                                hijri = hijri,
                                isHijri = true,
                                colors = palette,
                                showLabel = showModernHijriLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "مربع الهجري العصري" else "Modern Hijri Tile",
                            subtitle = if (isArabic) {
                                "رقم اليوم الهجري بخط عريض خلف رمز الشهر الإنجليزي الأنيق"
                            } else {
                                "Editorial M3 tile with condensed Hijri day & spaced serif code"
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionBadge = strings.opensPhoneCalendarLabel,
                            cardTestTag = "widget_preview_card_modern_hijri_english",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(ModernHijriEnglishWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showModernHijriLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.MODERN_HIJRI_ENGLISH, !showModernHijriLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.MODERN_HIJRI_ENGLISH}"
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(192.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { WidgetDestinations.openPhoneCalendar(context) }
                                    .padding(8.dp)
                            ) {
                                Image(
                                    bitmap = sqModernHijriBmp,
                                    contentDescription = "Modern Hijri Tile preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // ================== CATEGORY: DHIKR ==================
                if (showsCategory(WidgetCategory.DHIKR)) {
                    if (selectedCategory == WidgetCategory.ALL) {
                        item {
                            WidgetCategorySectionHeader(
                                title = strings.widgetCategoryDhikr,
                                icon = Icons.Filled.AutoAwesome
                            )
                        }
                    }

                    // 0a. Interactive Tasbih Counter Widget (with Dhikr selector, Goal selector, & Restart on Goal)
                    item {
                        val dhikrIdx = ((prefs.tasbihWidgetDhikrIndex % TASBIH_WIDGET_DHIKRS.size) +
                            TASBIH_WIDGET_DHIKRS.size) % TASBIH_WIDGET_DHIKRS.size
                        val selectedDhikr = TASBIH_WIDGET_DHIKRS[dhikrIdx]
                        val goal = prefs.tasbihWidgetGoal.coerceIn(1, 10000)
                        val count = prefs.tasbihWidgetCount.coerceAtLeast(0)

                        val showTasbihLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.TASBIH)

                        WidgetPreviewCard(
                            title = if (isArabic) "سبحة التسبيح" else "Tasbih Counter",
                            subtitle = if (isArabic) {
                                "اختر الذكر والهدف، ويظهر زر إعادة التشغيل تلقائياً عند بلوغ الهدف"
                            } else {
                                "Pick your dhikr and goal — switches to Restart automatically when reached"
                            },
                            icon = Icons.Filled.TouchApp,
                            actionBadge = if (isArabic) "تفاعلي على الشاشة الرئيسية" else "Interactive on home screen",
                            cardTestTag = "widget_preview_card_tasbih",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(TasbihWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showTasbihLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.TASBIH, !showTasbihLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.TASBIH}",
                            controls = {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "نوع الذكر" else "Dhikr type",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TASBIH_WIDGET_DHIKRS.forEachIndexed { idx, item ->
                                            FilterChip(
                                                selected = idx == dhikrIdx,
                                                onClick = { viewModel.setTasbihWidgetDhikr(idx) },
                                                label = {
                                                    Text(
                                                        text = if (isArabic) item.labelAr else item.labelEn,
                                                        maxLines = 1
                                                    )
                                                },
                                                modifier = Modifier.testTag("tasbih_dhikr_chip_$idx")
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (isArabic) "الهدف" else "Goal",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TASBIH_WIDGET_GOALS.forEach { presetGoal ->
                                            FilterChip(
                                                selected = presetGoal == goal,
                                                onClick = { viewModel.setTasbihWidgetGoal(presetGoal) },
                                                label = { Text("$presetGoal") },
                                                modifier = Modifier.testTag("tasbih_goal_chip_$presetGoal")
                                            )
                                        }
                                    }
                                }
                            }
                        ) {
                            TasbihWidgetPreviewBox(
                                dhikr = selectedDhikr,
                                count = count,
                                goal = goal,
                                showLabel = showTasbihLabel,
                                isArabic = isArabic,
                                palette = palette,
                                onIncrement = { viewModel.incrementTasbihWidget() },
                                onRestart = { viewModel.resetTasbihWidget() }
                            )
                        }
                    }

                    // 0b. Morning & Evening Adhkar Card Widget
                    item {
                        val hour = uiState.now.hour
                        val isMorning = AdhkarCardWidget.isMorningPeriod(hour)
                        val adhkarItems = remember(isMorning) { AdhkarCardWidget.itemsForCurrentPeriod(hour) }
                        val adhkarIdx = ((prefs.adhkarWidgetIndex % adhkarItems.size) + adhkarItems.size) % adhkarItems.size
                        val adhkarText = adhkarItems[adhkarIdx]
                        val footerLabel = AdhkarCardWidget.footerLabel(isMorning, isArabic)
                        val showAdhkarLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.ADHKAR)
                        val adhkarBitmap = remember(adhkarText, footerLabel, showAdhkarLabel, palette) {
                            WidgetShapeRenderer.createAdhkarCardBitmap(
                                context = context,
                                widthPx = 540,
                                heightPx = 540,
                                arabicText = adhkarText,
                                footerLabel = footerLabel,
                                colors = palette,
                                showLabel = showAdhkarLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "أذكار الصباح والمساء" else "Morning & Evening Adhkar",
                            subtitle = if (isArabic) {
                                "بطاقة أذكار بإطار هندسي تتبدل تلقائياً بين الصباح والمساء"
                            } else {
                                "Geometric M3 card that switches automatically between morning & evening"
                            },
                            icon = Icons.Filled.AutoAwesome,
                            actionBadge = if (isArabic) "اضغط للذكر التالي" else "Tap to cycle dhikr",
                            cardTestTag = "widget_preview_card_adhkar",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(AdhkarCardWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showAdhkarLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.ADHKAR, !showAdhkarLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.ADHKAR}",
                            controls = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = footerLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.cycleAdhkarWidget() },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("preview_next_adhkar_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isArabic) "الذكر التالي" else "Next Dhikr")
                                    }
                                }
                            }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(196.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { viewModel.cycleAdhkarWidget() }
                            ) {
                                Image(
                                    bitmap = adhkarBitmap,
                                    contentDescription = footerLabel,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 0c. Daily Hadith Card Widget
                    item {
                        val hadiths = AzkarRepository.dailyHadiths
                        val hadithIdx = ((prefs.hadithWidgetIndex % hadiths.size) + hadiths.size) % hadiths.size
                        val currentHadith = hadiths[hadithIdx]
                        val showHadithLabel = prefs.isWidgetLabelVisible(WidgetLabelIds.HADITH)
                        val hadithBitmap = remember(currentHadith, showHadithLabel, palette) {
                            WidgetShapeRenderer.createHadithCardBitmap(
                                context = context,
                                widthPx = 540,
                                heightPx = 540,
                                hadithArabic = currentHadith.arabicText,
                                sourceLabel = currentHadith.sourceAr,
                                colors = palette,
                                showLabel = showHadithLabel
                            ).asImageBitmap()
                        }
                        WidgetPreviewCard(
                            title = if (isArabic) "حديث يومي" else "Daily Hadith",
                            subtitle = if (isArabic) {
                                "أحاديث صحيحة بخط عربي أصيل مع تخريج الحديث"
                            } else {
                                "Authentic Sahih hadiths in classical Amiri script with source"
                            },
                            icon = Icons.Filled.FormatQuote,
                            actionBadge = if (isArabic) "اضغط للحديث التالي" else "Tap to cycle hadith",
                            cardTestTag = "widget_preview_card_hadith",
                            stageBrush = stageBrush,
                            onAddToHome = if (canPinWidget) {
                                { requestPin(HadithCardWidgetReceiver::class.java) }
                            } else null,
                            addToHomeLabel = strings.addToHomeScreenLabel,
                            showLabel = showHadithLabel,
                            onToggleShowLabel = {
                                viewModel.setWidgetLabelVisible(WidgetLabelIds.HADITH, !showHadithLabel)
                            },
                            labelToggleTestTag = "toggle_widget_label_${WidgetLabelIds.HADITH}",
                            controls = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isArabic) currentHadith.sourceAr else currentHadith.sourceEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.cycleHadithWidget() },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("preview_next_hadith_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (isArabic) "الحديث التالي" else "Next Hadith")
                                    }
                                }
                            }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(196.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(palette.surfaceContainerColor)
                                    .clickable { viewModel.cycleHadithWidget() }
                            ) {
                                Image(
                                    bitmap = hadithBitmap,
                                    contentDescription = currentHadith.sourceAr,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetCategorySectionHeader(
    title: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun WidgetPreviewCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    actionBadge: String,
    cardTestTag: String,
    stageBrush: Brush,
    onAddToHome: (() -> Unit)?,
    addToHomeLabel: String,
    showLabel: Boolean,
    onToggleShowLabel: () -> Unit,
    labelToggleTestTag: String,
    labelShownStatus: String? = null,
    labelHiddenStatus: String? = null,
    showLabelActionText: String? = null,
    hideLabelActionText: String? = null,
    controls: (@Composable () -> Unit)? = null,
    previewContent: @Composable () -> Unit
) {
    val strings = LocalStrings.current
    val resolvedShownStatus = labelShownStatus ?: strings.widgetLabelShownStatus
    val resolvedHiddenStatus = labelHiddenStatus ?: strings.widgetLabelHiddenStatus
    val resolvedShowAction = showLabelActionText ?: strings.showWidgetLabel
    val resolvedHideAction = hideLabelActionText ?: strings.hideWidgetLabel

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(stageBrush)
                    .padding(horizontal = 14.dp, vertical = 18.dp)
            ) {
                previewContent()
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AssistChip(
                    onClick = {},
                    enabled = false,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(actionBadge, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (onAddToHome != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onAddToHome,
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(addToHomeLabel)
                    }
                }
            }

            if (controls != null) {
                Spacer(modifier = Modifier.height(10.dp))
                controls()
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showLabel) resolvedShownStatus else resolvedHiddenStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                FilledTonalButton(
                    onClick = onToggleShowLabel,
                    shape = CircleShape,
                    modifier = Modifier.testTag(labelToggleTestTag)
                ) {
                    Icon(
                        imageVector = if (showLabel) {
                            Icons.Filled.VisibilityOff
                        } else {
                            Icons.Filled.Visibility
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showLabel) resolvedHideAction else resolvedShowAction)
                }
            }
        }
    }
}

@Composable
private fun NextPrayerPreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette,
    showLabel: Boolean
) {
    val strings = LocalStrings.current
    val prefs = uiState.prefs
    val isArabic = prefs.language == AppLanguage.ARABIC
    val next = uiState.nextPrayerInfo
    val nextName = strings.prayerName(next.nextPrayer)
    val nextTime = FormattingUtils.formatPrayerTime(next.nextTime, prefs.use24Hour, isArabic)
    val remainingSec = next.remaining.seconds.coerceAtLeast(0L)
    val hours = remainingSec / 3600L
    val mins = (remainingSec % 3600L) / 60L
    val secs = remainingSec % 60L
    val countdownText = String.format(Locale.ENGLISH, "%d:%02d:%02d", hours, mins, secs)

    val compactFormatter = remember(prefs.use24Hour, isArabic) {
        val compactTimePattern = if (prefs.use24Hour) "HH:mm" else "h:mm"
        DateTimeFormatter.ofPattern(
            compactTimePattern,
            if (isArabic) Locale.forLanguageTag("ar") else Locale.ENGLISH
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surfaceContainerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = nextName,
                color = palette.primaryColor,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            if (showLabel) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = prefs.cityName,
                    color = palette.onSurfaceVariantColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = nextTime,
                color = palette.onPrimaryContainerColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.primaryContainerColor)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = countdownText,
                    color = palette.onPrimaryContainerColor,
                    fontSize = 12.sp,
                    fontFamily = RobotoMonoFamily,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.primaryContainerColor)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            uiState.dailyPrayerTimes.obligatoryEntries.forEach { entry ->
                val isNext = entry.type == next.nextPrayer &&
                    entry.time.toLocalDate() == next.nextTime.toLocalDate()
                val cellBg = if (isNext) palette.primaryColor else palette.primaryContainerColor
                val labelColor = if (isNext) palette.onPrimaryColor else palette.onSurfaceVariantColor
                val timeColor = if (isNext) palette.onPrimaryColor else palette.onPrimaryContainerColor
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cellBg)
                        .padding(vertical = 5.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.prayerName(entry.type),
                        color = labelColor,
                        fontSize = 10.sp,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = compactFormatter.format(entry.time),
                        color = timeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerTimetablePreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette,
    showLabel: Boolean
) {
    val strings = LocalStrings.current
    val prefs = uiState.prefs
    val isArabic = prefs.language == AppLanguage.ARABIC
    val next = uiState.nextPrayerInfo
    val hijriLabel = uiState.hijriDate.formatted(isArabic)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(palette.surfaceContainerColor)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showLabel) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = prefs.cityName,
                    color = palette.onPrimaryContainerColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = hijriLabel,
                    color = palette.primaryColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        uiState.dailyPrayerTimes.obligatoryEntries.forEach { entry ->
            val isNext = entry.type == next.nextPrayer &&
                entry.time.toLocalDate() == next.nextTime.toLocalDate()
            val rowBg = if (isNext) palette.primaryColor else palette.primaryContainerColor
            val nameColor = if (isNext) palette.onPrimaryColor else palette.onPrimaryContainerColor
            val timeColor = if (isNext) palette.onPrimaryColor else palette.primaryColor

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(rowBg)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.prayerName(entry.type),
                    color = nameColor,
                    fontSize = 13.sp,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = FormattingUtils.formatPrayerTime(entry.time, prefs.use24Hour, isArabic),
                    color = timeColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HijriDatePreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    val prefs = uiState.prefs
    val isArabic = prefs.language == AppLanguage.ARABIC
    val today = uiState.now.toLocalDate()
    val hijri = uiState.hijriDate
    val monthName = HijriCalendarEngine.monthName(hijri.month, isArabic)
    val suffix = if (isArabic) "هـ" else "AH"
    val gregorianLabel = FormattingUtils.formatGregorianDate(today, isArabic)
    val upcomingOccasion = uiState.upcomingOccasions.firstOrNull()
    val occasionText = upcomingOccasion?.let {
        val title = if (isArabic) it.occasion.titleAr else it.occasion.titleEn
        if (isArabic) "$title بعد ${it.daysUntil} يوم" else "$title in ${it.daysUntil}d"
    }.orEmpty()

    Column(
        modifier = Modifier
            .widthIn(max = 260.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.primaryContainerColor)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(palette.primaryColor)
            ) {
                Text(
                    text = "${hijri.day}",
                    color = palette.onPrimaryColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = monthName,
                    color = palette.onPrimaryContainerColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "${hijri.year} $suffix",
                    color = palette.primaryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = gregorianLabel,
                color = palette.onSurfaceVariantColor,
                fontSize = 11.sp,
                maxLines = 1
            )
            if (occasionText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = occasionText,
                    color = palette.primaryColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DayCardPreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    val today = uiState.now.toLocalDate()
    val dayName = when (today.dayOfWeek) {
        DayOfWeek.SATURDAY -> "السبت"
        DayOfWeek.SUNDAY -> "الأحد"
        DayOfWeek.MONDAY -> "الاثنين"
        DayOfWeek.TUESDAY -> "الثلاثاء"
        DayOfWeek.WEDNESDAY -> "الأربعاء"
        DayOfWeek.THURSDAY -> "الخميس"
        DayOfWeek.FRIDAY -> "الجمعة"
    }
    val dateText = "%02d / %02d / %d".format(today.dayOfMonth, today.monthValue, today.year)

    Column(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.primaryContainerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dayName,
            color = palette.onPrimaryContainerColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            fontFamily = NotoSansArabicFamily,
            maxLines = 1
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateText,
                color = palette.primaryColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyQuranVersePreviewBox(
    verseArabic: String,
    verseTranslationEn: String,
    reference: String,
    showLabel: Boolean,
    isArabic: Boolean,
    palette: ResolvedWidgetPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surfaceContainerColor)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.primaryColor)
        ) {
            Text(
                text = "آية",
                color = palette.onPrimaryColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = NotoSansArabicFamily
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = verseArabic,
                color = palette.onPrimaryContainerColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                fontFamily = NotoSansArabicFamily,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            if (!isArabic) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = verseTranslationEn,
                    color = palette.onSurfaceVariantColor,
                    fontSize = 12.sp,
                    maxLines = 2
                )
            }
            if (showLabel) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isArabic) "$reference • اضغط للتغيير" else "$reference • Tap for next",
                    color = palette.primaryColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TasbihWidgetPreviewBox(
    dhikr: TasbihWidgetDhikr,
    count: Int,
    goal: Int,
    showLabel: Boolean,
    isArabic: Boolean,
    palette: ResolvedWidgetPalette,
    onIncrement: () -> Unit,
    onRestart: () -> Unit
) {
    val watermark = remember(palette) {
        WidgetShapeRenderer.createTasbihCornerWatermarkBitmap(360, palette).asImageBitmap()
    }
    val goalReached = count >= goal
    val counterText = String.format(Locale.ENGLISH, "%03d", count)

    Box(
        modifier = Modifier
            .size(196.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surfaceContainerColor)
    ) {
        Image(
            bitmap = watermark,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showLabel) {
                Text(
                    text = if (isArabic) dhikr.labelAr else dhikr.labelEn,
                    color = palette.onSurfaceVariantColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (goalReached) "✓ $count / $goal" else "$count / $goal",
                    color = if (goalReached) palette.primaryColor else palette.onSurfaceVariantColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = counterText,
                color = if (goalReached) palette.primaryColor else palette.onPrimaryContainerColor,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = RobotoMonoFamily,
                maxLines = 1,
                modifier = Modifier.testTag("preview_tasbih_counter_text")
            )

            Spacer(modifier = Modifier.weight(1f))

            Surface(
                onClick = if (goalReached) onRestart else onIncrement,
                shape = RoundedCornerShape(16.dp),
                color = if (goalReached) palette.primaryColor else palette.primaryContainerColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("preview_tasbih_action_button")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(
                        text = if (goalReached) {
                            if (isArabic) "↻  إعادة" else "↻  Restart"
                        } else {
                            "+"
                        },
                        color = if (goalReached) palette.onPrimaryColor else palette.onPrimaryContainerColor,
                        fontSize = if (goalReached) 15.sp else 28.sp,
                        fontWeight = if (goalReached) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CalligraphyPrayerPreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette,
    showLabel: Boolean
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val prefs = uiState.prefs
    val next = uiState.nextPrayerInfo
    val remainingSec = next.remaining.seconds.coerceAtLeast(0L)
    val hours = remainingSec / 3600L
    val mins = (remainingSec % 3600L) / 60L
    val secs = remainingSec % 60L
    val countdownText = String.format(Locale.ENGLISH, "%d:%02d:%02d", hours, mins, secs)

    val timeFormatter = remember(prefs.use24Hour) {
        DateTimeFormatter.ofPattern(if (prefs.use24Hour) "HH:mm" else "hh:mm", Locale.ENGLISH)
    }
    val nextTimeShort = timeFormatter.format(next.nextTime)

    val calligraphyBitmap = remember(next.nextPrayer, palette) {
        WidgetShapeRenderer.createPrayerCalligraphyBitmap(
            context = context,
            widthPx = 440,
            heightPx = 220,
            prayerType = next.nextPrayer,
            colors = palette
        ).asImageBitmap()
    }
    val progressBitmap = remember(next.progress, palette) {
        WidgetShapeRenderer.createPrayerProgressBarBitmap(
            widthPx = 640,
            heightPx = 14,
            progress = next.progress,
            colors = palette
        ).asImageBitmap()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surfaceContainerColor)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (showLabel) {
                    Text(
                        text = "➤  ${prefs.cityName}",
                        color = palette.onSurfaceVariantColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = countdownText,
                    color = palette.onPrimaryContainerColor,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RobotoMonoFamily,
                    maxLines = 1
                )
                Text(
                    text = nextTimeShort,
                    color = palette.onSurfaceVariantColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Image(
                bitmap = calligraphyBitmap,
                contentDescription = WidgetShapeRenderer.prayerCalligraphyThuluthAr(next.nextPrayer),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(136.dp)
                    .height(68.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            uiState.dailyPrayerTimes.obligatoryEntries.forEach { entry ->
                val isNext = entry.type == next.nextPrayer &&
                    entry.time.toLocalDate() == next.nextTime.toLocalDate()
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.prayerName(entry.type),
                        color = if (isNext) palette.primaryColor else palette.onSurfaceVariantColor,
                        fontSize = 11.sp,
                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = if (isNext) {
                            Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.primaryContainerColor)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        } else {
                            Modifier.padding(horizontal = 2.dp, vertical = 3.dp)
                        }
                    ) {
                        Text(
                            text = timeFormatter.format(entry.time),
                            color = palette.onPrimaryContainerColor,
                            fontSize = 12.sp,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Image(
            bitmap = progressBitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

