package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.AmiriFontFamily
import com.example.viewmodel.QuranUiState

@Composable
fun ReadingHighlightScreen(
    state: QuranUiState,
    onTapWord: (verseNumber: Int, wordIndex: Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val surah = state.currentSurah
    val showBismillahBanner = surah.id != 1 && surah.id != 9

    // Smooth auto-scroll so the currently reciting verse stays in view
    LaunchedEffect(surah.id, state.activeVerseNumber) {
        val headerOffset = if (showBismillahBanner) 2 else 1
        val targetIndex = (state.activeVerseNumber - 1 + headerOffset)
            .coerceIn(0, (surah.verses.size - 1 + headerOffset).coerceAtLeast(0))
        listState.animateScrollToItem(targetIndex)
    }

    Column(modifier = modifier.fillMaxSize()) {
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
                                fontFamily = AmiriFontFamily,
                                fontSize = 34.sp,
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
                            fontFamily = AmiriFontFamily,
                            fontSize = 30.sp,
                            lineHeight = 52.sp,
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
                    VerseHighlightCard(
                        verse = verse,
                        isVerseActive = isVerseActive,
                        activeWordStartIndex = if (isVerseActive) state.activeWordStartIndex else -1,
                        activeWordEndIndex = if (isVerseActive) state.activeWordEndIndex else -1,
                        onTapWord = { wordIndex -> onTapWord(verse.verseNumber, wordIndex) }
                    )
                }
            }
        }

        // Docked accessible quick player bar at bottom of reading view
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
                        imageVector = Icons.Rounded.SkipPrevious,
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
                        imageVector = Icons.Rounded.SkipNext,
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
    isVerseActive: Boolean,
    activeWordStartIndex: Int,
    activeWordEndIndex: Int,
    onTapWord: (wordIndex: Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val pillBg = if (isDark) ActiveWordPillBgDark else ActiveWordPillBgLight
    val pillText = if (isDark) ActiveWordPillTextDark else ActiveWordPillTextLight

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reading_verse_${verse.verseNumber}"),
        shape = MaterialTheme.shapes.large,
        color = if (isVerseActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isVerseActive) 2.dp else 1.dp,
            color = if (isVerseActive) {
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
            // RTL FlowRow renders words right-to-left with generous spacing and capsule highlight pill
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
                            .clickable { onTapWord(index) }
                            .testTag("verse_${verse.verseNumber}_word_$index"),
                        shape = RoundedCornerShape(50),
                        color = if (isWordActive) pillBg else Color.Transparent
                    ) {
                        Text(
                            text = word,
                            fontFamily = AmiriFontFamily,
                            fontSize = 31.sp,
                            lineHeight = 56.sp,
                            color = if (isWordActive) pillText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                // Verse end marker ornament
                Surface(
                    shape = CircleShape,
                    color = if (isVerseActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .padding(start = 4.dp)
                        .size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = toArabicIndicDigits(verse.verseNumber),
                            fontFamily = AmiriFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isVerseActive) {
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

private fun toArabicIndicDigits(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
