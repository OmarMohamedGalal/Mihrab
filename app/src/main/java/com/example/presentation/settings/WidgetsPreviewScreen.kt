package com.example.presentation.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.core.i18n.LocalStrings
import com.example.core.util.FormattingUtils
import com.example.data.azkar.AzkarRepository
import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.prayer.PrayerType
import com.example.presentation.MainUiState
import com.example.presentation.MainViewModel
import com.example.ui.theme.NotoSansArabicFamily
import com.example.ui.theme.RobotoMonoFamily
import com.example.widgets.CalligraphyMonthWidgetReceiver
import com.example.widgets.CalligraphyWeekdayWidgetReceiver
import com.example.widgets.DayCardWidgetReceiver
import com.example.widgets.HijriDateWidgetReceiver
import com.example.widgets.PrayerGlanceWidgetReceiver
import com.example.widgets.PrayerTimetableWidgetReceiver
import com.example.widgets.QiblaCircleWidgetReceiver
import com.example.widgets.QuranVerseWidgetReceiver
import com.example.widgets.ResolvedWidgetPalette
import com.example.widgets.TransparentQuranVerseWidgetReceiver
import com.example.widgets.WidgetShapeRenderer
import com.example.widgets.WidgetThemeResolver
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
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

                // 1. Calligraphy Month Widget (M3 Organic Pebble + Bottom Date button)
                item {
                    val monthBitmap = remember(
                        today,
                        hijri,
                        prefs.monthWidgetShowBottomDate,
                        palette
                    ) {
                        WidgetShapeRenderer.createTransparentMonthDateBitmap(
                            context = context,
                            widthPx = 760,
                            heightPx = 350,
                            today = today,
                            hijri = hijri,
                            showBottomDate = prefs.monthWidgetShowBottomDate,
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
                        controls = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (prefs.monthWidgetShowBottomDate) {
                                        strings.bottomDateShownStatus
                                    } else {
                                        strings.bottomDateHiddenStatus
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.setMonthWidgetShowBottomDate(!prefs.monthWidgetShowBottomDate)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("toggle_month_bottom_date_button")
                                ) {
                                    Icon(
                                        imageVector = if (prefs.monthWidgetShowBottomDate) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (prefs.monthWidgetShowBottomDate) {
                                            strings.hideBottomDateLabel
                                        } else {
                                            strings.showBottomDateLabel
                                        }
                                    )
                                }
                            }
                        }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(palette.primaryContainerColor)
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
                    val weekdayBitmap = remember(
                        today,
                        hijri,
                        prefs.weekdayWidgetShowBottomDate,
                        palette
                    ) {
                        WidgetShapeRenderer.createTransparentWeekdayBitmap(
                            context = context,
                            widthPx = 760,
                            heightPx = 350,
                            today = today,
                            hijri = hijri,
                            showBottomDate = prefs.weekdayWidgetShowBottomDate,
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
                        controls = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (prefs.weekdayWidgetShowBottomDate) {
                                        strings.bottomDateShownStatus
                                    } else {
                                        strings.bottomDateHiddenStatus
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.setWeekdayWidgetShowBottomDate(!prefs.weekdayWidgetShowBottomDate)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.testTag("toggle_weekday_bottom_date_button")
                                ) {
                                    Icon(
                                        imageVector = if (prefs.weekdayWidgetShowBottomDate) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (prefs.weekdayWidgetShowBottomDate) {
                                            strings.hideBottomDateLabel
                                        } else {
                                            strings.showBottomDateLabel
                                        }
                                    )
                                }
                            }
                        }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .background(palette.primaryContainerColor)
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

                // 3. Calligraphy Quran Ayah Widget (M3 Scallop Pillow + Next Ayah button)
                item {
                    val ayahBitmap = remember(currentVerse, palette) {
                        WidgetShapeRenderer.createTransparentQuranAyahBitmap(
                            context = context,
                            widthPx = 860,
                            heightPx = 280,
                            verse = currentVerse,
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

                // 4. Next Prayer Widget
                item {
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
                        addToHomeLabel = strings.addToHomeScreenLabel
                    ) {
                        NextPrayerPreviewBox(uiState = uiState, palette = palette)
                    }
                }

                // 5. Prayer Timetable Widget
                item {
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
                        addToHomeLabel = strings.addToHomeScreenLabel
                    ) {
                        PrayerTimetablePreviewBox(uiState = uiState, palette = palette)
                    }
                }

                // 6. Hijri Date Widget (opens Mihrab Hijri Calendar)
                item {
                    WidgetPreviewCard(
                        title = if (isArabic) "التاريخ الهجري" else "Hijri Date",
                        subtitle = if (isArabic) {
                            "بطاقة التاريخ الهجري والميلادي والمناسبات الإسلامية"
                        } else {
                            "Hijri & Gregorian date card with upcoming Islamic occasion"
                        },
                        icon = Icons.Filled.CalendarMonth,
                        actionBadge = strings.opensHijriCalendarLabel,
                        cardTestTag = "widget_preview_card_hijri",
                        stageBrush = stageBrush,
                        onAddToHome = if (canPinWidget) {
                            { requestPin(HijriDateWidgetReceiver::class.java) }
                        } else null,
                        addToHomeLabel = strings.addToHomeScreenLabel
                    ) {
                        HijriDatePreviewBox(uiState = uiState, palette = palette)
                    }
                }

                // 7. Day Card Widget (opens Phone Calendar)
                item {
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
                        addToHomeLabel = strings.addToHomeScreenLabel
                    ) {
                        DayCardPreviewBox(uiState = uiState, palette = palette)
                    }
                }

                // 8. Qibla Circle Widget
                item {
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
                        addToHomeLabel = strings.addToHomeScreenLabel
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

                // 9. Daily Quran Verse Classic Card Widget
                item {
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
                            isArabic = isArabic,
                            palette = palette
                        )
                    }
                }
            }
        }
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
    controls: (@Composable () -> Unit)? = null,
    previewContent: @Composable () -> Unit
) {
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
                            imageVector = Icons.Filled.OpenInNew,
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
        }
    }
}

@Composable
private fun NextPrayerPreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette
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

    val compactTimePattern = if (prefs.use24Hour) "HH:mm" else "h:mm"
    val compactFormatter = DateTimeFormatter.ofPattern(
        compactTimePattern,
        if (isArabic) Locale.forLanguageTag("ar") else Locale.ENGLISH
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surfaceContainerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = nextName,
            color = palette.primaryColor,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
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
    palette: ResolvedWidgetPalette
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
    palette: ResolvedWidgetPalette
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

@Composable
private fun DayCardPreviewBox(
    uiState: MainUiState,
    palette: ResolvedWidgetPalette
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

@Composable
private fun DailyQuranVersePreviewBox(
    verseArabic: String,
    verseTranslationEn: String,
    reference: String,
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
