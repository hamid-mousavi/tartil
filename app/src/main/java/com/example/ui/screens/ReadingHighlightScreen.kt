package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QuranVerse
import com.example.ui.theme.ActiveWordPillBgDark
import com.example.ui.theme.ActiveWordPillBgLight
import com.example.ui.theme.ActiveWordPillTextDark
import com.example.ui.theme.ActiveWordPillTextLight
import com.example.ui.theme.ActiveWordPillUnderlineDark
import com.example.ui.theme.ActiveWordPillUnderlineLight
import com.example.ui.theme.OnWarmAmberContainer
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.QuranUiState
import com.example.voice.VoiceSurahMatcher

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReadingHighlightScreen(
    state: QuranUiState,
    onNavigateHome: () -> Unit,
    onOpenSurahList: () -> Unit,
    onTapVerse: (verseNumber: Int) -> Unit,
    onTapWord: (verseNumber: Int, wordIndex: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onIncreaseFontSize: () -> Unit,
    onDecreaseFontSize: () -> Unit,
    onToggleSlowMode: () -> Unit,
    onToggleRepeatVerse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val surah = state.currentSurah
    val showBismillahBanner = surah.id != 1 && surah.id != 9
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val zoomBg = if (isDark) MaterialTheme.colorScheme.secondaryContainer else WarmAmberContainer
    val zoomTint = if (isDark) MaterialTheme.colorScheme.onSecondaryContainer else OnWarmAmberContainer

    var showPlaybackSheet by rememberSaveable { mutableStateOf(false) }

    // Keep screen awake during active Quran recitation
    DisposableEffect(view, state.isPlaying) {
        view.keepScreenOn = state.isPlaying
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(surah.id, state.activeVerseNumber) {
        val headerOffset = if (showBismillahBanner) 1 else 0
        val targetIndex = (state.activeVerseNumber - 1 + headerOffset)
            .coerceIn(0, (surah.verses.size - 1 + headerOffset).coerceAtLeast(0))
        listState.animateScrollToItem(targetIndex)
    }

    val shortSurahName = VoiceSurahMatcher.formatShortPersianName(surah.persianName)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Home button + Surah name▾ dropdown trigger + ZoomIn/ZoomOut buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNavigateHome()
                        },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics {
                                contentDescription = "بازگشت به صفحه خانه"
                            }
                            .testTag("reading_home_button"),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_button),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSurahList()
                        },
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .semantics {
                                contentDescription = "سوره $shortSurahName، برای انتخاب سوره دیگر لمس کنید"
                            }
                            .testTag("reading_surah_picker_button"),
                        shape = CircleShape,
                        color = Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سوره $shortSurahName",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = stringResource(R.string.open_surah_list_cd),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onIncreaseFontSize()
                        },
                        enabled = state.arabicFontSizeSp < 43.5f,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("reading_font_increase_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = zoomBg,
                            contentColor = zoomTint
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.font_increase_cd),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDecreaseFontSize()
                        },
                        enabled = state.arabicFontSizeSp > 26.5f,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("reading_font_decrease_button"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = zoomBg,
                            contentColor = zoomTint
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = stringResource(R.string.font_decrease_cd),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Framed Quran Text Surface
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (showBismillahBanner) {
                        item(key = "bismillah_reading_header") {
                            Text(
                                text = stringResource(R.string.bismillah),
                                fontFamily = ScheherazadeQuranFontFamily,
                                fontSize = (state.arabicFontSizeSp + 1f).coerceAtLeast(26f).sp,
                                lineHeight = (state.arabicFontSizeSp * 2.0f).sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }

                    itemsIndexed(
                        items = surah.verses,
                        key = { _, verse -> "${surah.id}_${verse.verseNumber}" }
                    ) { _, verse ->
                        val isVerseActive = state.activeVerseNumber == verse.verseNumber
                        val isVerseRepeated = state.isRepeatVerseEnabled &&
                            state.repeatedVerseNumber == verse.verseNumber
                        VerseHighlightBlock(
                            verse = verse,
                            fontSizeSp = state.arabicFontSizeSp,
                            isVerseActive = isVerseActive,
                            isVerseRepeated = isVerseRepeated,
                            activeWordStartIndex = if (isVerseActive) state.activeWordStartIndex else -1,
                            activeWordEndIndex = if (isVerseActive) state.activeWordEndIndex else -1,
                            onTapVerse = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTapVerse(verse.verseNumber)
                            },
                            onTapWord = { wordIndex ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTapWord(verse.verseNumber, wordIndex)
                            }
                        )
                    }
                }
            }

            // Bottom icon-only control row: Previous, Play/Pause (bigger center), Next, gap, Playback Settings
            val hasAnyPlaybackSettingActive = state.isSlowModeEnabled || state.isRepeatVerseEnabled
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Playback cluster centered-right in RTL
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Previous Surah (points right in RTL: ▶|)
                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousSurah()
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("reading_prev_surah_button"),
                        shape = MaterialTheme.shapes.large,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.prev_surah),
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    // Larger center Play / Pause
                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlayPause()
                        },
                        modifier = Modifier
                            .width(88.dp)
                            .height(68.dp)
                            .testTag("reading_play_pause_button"),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        when {
                            state.isBuffering -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 3.dp
                                )
                            }
                            state.isPlaying -> {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = stringResource(R.string.pause_cd),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.play_cd),
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }
                    }

                    // Next Surah (points left in RTL: |◀)
                    FilledIconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextSurah()
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("reading_next_surah_button"),
                        shape = MaterialTheme.shapes.large,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.next_surah),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Separate Playback Settings button with active state indicator dot
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showPlaybackSheet = true
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .semantics {
                                contentDescription = if (hasAnyPlaybackSettingActive) {
                                    "تنظیم پخش، حالت ویژه روشن است"
                                } else {
                                    "تنظیم پخش"
                                }
                            }
                            .testTag("reading_playback_settings_button"),
                        shape = MaterialTheme.shapes.large,
                        color = if (hasAnyPlaybackSettingActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (hasAnyPlaybackSettingActive) 2.dp else 1.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.playback_settings_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    if (hasAnyPlaybackSettingActive) {
                        Surface(
                            modifier = Modifier
                                .offset(x = (-4).dp, y = 4.dp)
                                .size(14.dp)
                                .testTag("playback_settings_active_badge"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
                        ) {}
                    }
                }
            }
        }
    }

    if (showPlaybackSheet) {
        PlaybackSettingsSheet(
            isSlowModeEnabled = state.isSlowModeEnabled,
            isRepeatVerseEnabled = state.isRepeatVerseEnabled,
            repeatedVerseNumber = state.repeatedVerseNumber,
            onToggleSlowMode = onToggleSlowMode,
            onToggleRepeatVerse = onToggleRepeatVerse,
            onDismiss = { showPlaybackSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseHighlightBlock(
    verse: QuranVerse,
    fontSizeSp: Float,
    isVerseActive: Boolean,
    isVerseRepeated: Boolean,
    activeWordStartIndex: Int,
    activeWordEndIndex: Int,
    onTapVerse: () -> Unit,
    onTapWord: (wordIndex: Int) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) ActiveWordPillBgDark else ActiveWordPillBgLight
    val pillText = if (isDark) ActiveWordPillTextDark else ActiveWordPillTextLight
    val underlineColor = if (isDark) ActiveWordPillUnderlineDark else ActiveWordPillUnderlineLight

    Surface(
        onClick = onTapVerse,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "آیه ${verse.verseNumber}، برای پخش لمس کنید: ${verse.arabicText}"
            }
            .testTag("reading_verse_${verse.verseNumber}"),
        shape = MaterialTheme.shapes.large,
        color = when {
            isVerseRepeated -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            isVerseActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        border = if (isVerseRepeated) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
        } else {
            null
        }
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            verse.words.forEachIndexed { index, word ->
                val isWordActive = index in activeWordStartIndex until activeWordEndIndex

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            onClickLabel = "پخش از کلمه $word"
                        ) { onTapWord(index) }
                        .then(
                            if (isWordActive) {
                                Modifier.drawBehind {
                                    val strokeWidth = 3.dp.toPx()
                                    drawLine(
                                        color = underlineColor,
                                        start = Offset(0f, size.height - strokeWidth / 2f),
                                        end = Offset(size.width, size.height - strokeWidth / 2f),
                                        strokeWidth = strokeWidth
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .testTag("verse_${verse.verseNumber}_word_$index"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isWordActive) pillBg else Color.Transparent
                ) {
                    Text(
                        text = word,
                        fontFamily = ScheherazadeQuranFontFamily,
                        fontSize = (fontSizeSp + 2f).sp,
                        lineHeight = ((fontSizeSp + 2f) * 1.9f).sp,
                        color = if (isWordActive) pillText else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "﴿${toArabicIndicDigits(verse.verseNumber)}﴾",
                fontFamily = ScheherazadeQuranFontFamily,
                fontSize = (fontSizeSp - 2f).coerceAtLeast(22f).sp,
                lineHeight = ((fontSizeSp + 2f) * 1.9f).sp,
                color = if (isVerseActive || isVerseRepeated) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlaybackSettingsSheet(
    isSlowModeEnabled: Boolean,
    isRepeatVerseEnabled: Boolean,
    repeatedVerseNumber: Int?,
    onToggleSlowMode: () -> Unit,
    onToggleRepeatVerse: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.playback_settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("playback_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_label),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Slow (Turtle) toggle button
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleSlowMode()
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .semantics {
                            contentDescription = if (isSlowModeEnabled) {
                                "پخش آهسته روشن است، برای خاموش کردن لمس کنید"
                            } else {
                                "پخش آهسته خاموش است، برای روشن کردن لمس کنید"
                            }
                        }
                        .testTag("sheet_slow_mode_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = if (isSlowModeEnabled) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    border = if (isSlowModeEnabled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_turtle),
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = stringResource(R.string.slow_mode_label),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Repeat Verse toggle button
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleRepeatVerse()
                    },
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .widthIn(min = 140.dp)
                        .heightIn(min = 96.dp)
                        .semantics {
                            contentDescription = if (isRepeatVerseEnabled) {
                                "تکرار آیه روشن است، برای خاموش کردن لمس کنید"
                            } else {
                                "تکرار آیه خاموش است، برای روشن کردن لمس کنید"
                            }
                        }
                        .testTag("sheet_repeat_verse_button"),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = if (isRepeatVerseEnabled) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    border = if (isRepeatVerseEnabled) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RepeatOne,
                            contentDescription = null,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = if (isRepeatVerseEnabled && repeatedVerseNumber != null) {
                                "${stringResource(R.string.repeat_mode_label)} ${toArabicIndicDigits(repeatedVerseNumber)}"
                            } else {
                                stringResource(R.string.repeat_mode_label)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun toArabicIndicDigits(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
