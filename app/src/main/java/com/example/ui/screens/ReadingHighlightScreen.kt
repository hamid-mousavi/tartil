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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.QuranVerse
import com.example.ui.theme.ActiveWordPillBgDark
import com.example.ui.theme.ActiveWordPillBgLight
import com.example.ui.theme.ActiveWordPillTextDark
import com.example.ui.theme.ActiveWordPillTextLight
import com.example.ui.theme.ScheherazadeQuranFontFamily
import com.example.viewmodel.QuranUiState

@Composable
fun ReadingHighlightScreen(
    state: QuranUiState,
    onTapWord: (verseNumber: Int, wordIndex: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onIncreaseFontSize: () -> Unit,
    onDecreaseFontSize: () -> Unit,
    onCyclePlaybackSpeed: () -> Unit,
    onToggleRepeatVerse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val surah = state.currentSurah
    val showBismillahBanner = surah.id != 1 && surah.id != 9

    LaunchedEffect(surah.id, state.activeVerseNumber) {
        val headerOffset = if (showBismillahBanner) 2 else 1
        val targetIndex = (state.activeVerseNumber - 1 + headerOffset)
            .coerceIn(0, (surah.verses.size - 1 + headerOffset).coerceAtLeast(0))
        listState.animateScrollToItem(targetIndex)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Single-row high-contrast accessibility bar (no nested menus)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onDecreaseFontSize,
                    enabled = state.arabicFontSizeSp > 26.5f,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reading_font_decrease_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "A-",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics {
                            contentDescription = "کوچک‌تر کردن اندازه خط قرآن"
                        }
                    )
                }

                FilledTonalButton(
                    onClick = onIncreaseFontSize,
                    enabled = state.arabicFontSizeSp < 43.5f,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reading_font_increase_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "A+",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics {
                            contentDescription = "بزرگ‌تر کردن اندازه خط قرآن"
                        }
                    )
                }

                FilledTonalButton(
                    onClick = onCyclePlaybackSpeed,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reading_speed_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatReadingSpeedPersian(state.playbackSpeed),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                val repeatActive = state.isRepeatVerseEnabled
                FilledTonalButton(
                    onClick = onToggleRepeatVerse,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reading_repeat_verse_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = if (repeatActive) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RepeatOne,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (repeatActive && state.repeatedVerseNumber != null) {
                            "${stringResource(R.string.repeat_verse_label)} ${toArabicIndicDigits(state.repeatedVerseNumber)}"
                        } else {
                            stringResource(R.string.repeat_verse_label)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "surah_reading_header") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = surah.arabicName,
                                fontFamily = ScheherazadeQuranFontFamily,
                                fontSize = 36.sp,
                                lineHeight = 60.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${surah.persianName} • ${state.selectedReciter.displayName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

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
                                .padding(vertical = 6.dp)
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
                    VerseHighlightCard(
                        verse = verse,
                        fontSizeSp = state.arabicFontSizeSp,
                        isVerseActive = isVerseActive,
                        isVerseRepeated = isVerseRepeated,
                        activeWordStartIndex = if (isVerseActive) state.activeWordStartIndex else -1,
                        activeWordEndIndex = if (isVerseActive) state.activeWordEndIndex else -1,
                        onTapWord = { wordIndex -> onTapWord(verse.verseNumber, wordIndex) }
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledIconButton(
                    onClick = onPreviousSurah,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("reading_prev_surah_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Icon(
                        // In RTL, Previous is on the right so the icon points right (▶|)
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.prev_surah),
                        modifier = Modifier.size(30.dp)
                    )
                }

                FilledIconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("reading_play_pause_button"),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    when {
                        state.isBuffering -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp
                            )
                        }
                        state.isPlaying -> {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = stringResource(R.string.pause_cd),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.play_cd),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                FilledIconButton(
                    onClick = onNextSurah,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("reading_next_surah_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Icon(
                        // In RTL, Next is on the left so the icon points left (|◀)
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.next_surah),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VerseHighlightCard(
    verse: QuranVerse,
    fontSizeSp: Float,
    isVerseActive: Boolean,
    isVerseRepeated: Boolean,
    activeWordStartIndex: Int,
    activeWordEndIndex: Int,
    onTapWord: (wordIndex: Int) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) ActiveWordPillBgDark else ActiveWordPillBgLight
    val pillText = if (isDark) ActiveWordPillTextDark else ActiveWordPillTextLight

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "آیه ${verse.verseNumber}: ${verse.arabicText}"
            }
            .testTag("reading_verse_${verse.verseNumber}"),
        shape = MaterialTheme.shapes.large,
        color = if (isVerseActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isVerseActive || isVerseRepeated) 2.dp else 1.dp,
            color = if (isVerseActive || isVerseRepeated) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                verse.words.forEachIndexed { index, word ->
                    val isWordActive = index in activeWordStartIndex until activeWordEndIndex

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                onClickLabel = "پخش از کلمه $word"
                            ) { onTapWord(index) }
                            .testTag("verse_${verse.verseNumber}_word_$index"),
                        shape = RoundedCornerShape(50),
                        color = if (isWordActive) pillBg else Color.Transparent
                    ) {
                        Text(
                            text = word,
                            fontFamily = ScheherazadeQuranFontFamily,
                            fontSize = (fontSizeSp + 2f).sp,
                            lineHeight = ((fontSizeSp + 2f) * 1.9f).sp,
                            color = if (isWordActive) pillText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isVerseActive || isVerseRepeated) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(start = 4.dp)
                        .size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = toArabicIndicDigits(verse.verseNumber),
                            fontFamily = ScheherazadeQuranFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isVerseActive || isVerseRepeated) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun formatReadingSpeedPersian(speed: Float): String = when {
    speed < 0.9f -> "۰.۸×"
    speed > 1.1f -> "۱.۲×"
    else -> "۱.۰×"
}

private fun toArabicIndicDigits(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
