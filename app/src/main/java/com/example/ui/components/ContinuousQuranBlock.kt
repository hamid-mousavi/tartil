package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuranVerse
import com.example.ui.theme.ActiveWordPillBgDark
import com.example.ui.theme.ActiveWordPillBgLight
import com.example.ui.theme.ActiveWordPillTextDark
import com.example.ui.theme.ActiveWordPillTextLight
import com.example.ui.theme.ActiveWordPillUnderlineDark
import com.example.ui.theme.ActiveWordPillUnderlineLight
import com.example.ui.theme.ScheherazadeQuranFontFamily
import kotlin.math.max

data class ContinuousQuranChunk(
    val chunkIndex: Int,
    val verses: List<QuranVerse>
)

/**
 * Splits consecutive verses into ~90-word flowing blocks so long surahs remain smooth
 * in LazyColumn while visually reading like continuous Mushaf pages.
 */
fun buildContinuousQuranChunks(
    verses: List<QuranVerse>,
    targetWordsPerChunk: Int = 90
): List<ContinuousQuranChunk> {
    if (verses.isEmpty()) return emptyList()
    val chunks = mutableListOf<ContinuousQuranChunk>()
    val current = mutableListOf<QuranVerse>()
    var wordCount = 0

    for (verse in verses) {
        val verseWords = verse.words.size.coerceAtLeast(1)
        if (current.isNotEmpty() && wordCount + verseWords > targetWordsPerChunk) {
            chunks.add(ContinuousQuranChunk(chunkIndex = chunks.size, verses = current.toList()))
            current.clear()
            wordCount = 0
        }
        current.add(verse)
        wordCount += verseWords
    }
    if (current.isNotEmpty()) {
        chunks.add(ContinuousQuranChunk(chunkIndex = chunks.size, verses = current.toList()))
    }
    return chunks
}

/**
 * Computes the effective horizontal gap for a wrapped line of Quran words.
 * - Leaves the last line and very sparse lines (fewer than 3 items) at [baseGapPx].
 * - Distributes extra horizontal space evenly across gaps up to [maxExtraGapPerSpacePx]
 *   so lines align cleanly on both edges without creating wide word rivers.
 */
internal fun computeJustifiedGapPx(
    lineItemCount: Int,
    lineContentWidthPx: Int,
    maxWidthPx: Int,
    baseGapPx: Int,
    maxExtraGapPerSpacePx: Int,
    isLastLine: Boolean
): Float {
    if (isLastLine || lineItemCount < 3) return baseGapPx.toFloat()
    val gapCount = lineItemCount - 1
    val naturalWidth = lineContentWidthPx + baseGapPx * gapCount
    val leftover = maxWidthPx - naturalWidth
    if (leftover <= 0) return baseGapPx.toFloat()
    val extraPerGap = (leftover.toFloat() / gapCount).coerceAtMost(maxExtraGapPerSpacePx.toFloat())
    return baseGapPx + extraPerGap
}

/**
 * Computes the LazyColumn scroll offset inside the target continuous Quran chunk so the
 * active word/line stays comfortably visible as recitation advances.
 * Returns null when the active line is already inside the comfortable viewport band
 * or cannot be scrolled further in the requested direction.
 */
internal fun computeContinuousScrollTarget(
    viewportStartOffset: Int,
    viewportEndOffset: Int,
    beforeContentPadding: Int,
    afterContentPadding: Int,
    chunkItemOffset: Int?,
    targetTopInChunkPx: Int,
    targetHeightPx: Int,
    canScrollForward: Boolean,
    topAnchorFraction: Float = 0.20f,
    bottomTriggerFraction: Float = 0.65f
): Int? {
    val visibleHeight = (viewportEndOffset - viewportStartOffset) - beforeContentPadding - afterContentPadding
    if (visibleHeight <= 0) return null

    val desiredOffset = (targetTopInChunkPx - (visibleHeight * topAnchorFraction).toInt()).coerceAtLeast(0)

    if (chunkItemOffset == null) {
        return desiredOffset
    }

    val currentOffsetInChunk = -chunkItemOffset
    val targetViewportTop = chunkItemOffset + targetTopInChunkPx
    val targetViewportBottom = targetViewportTop + targetHeightPx
    val bottomTriggerPx = (visibleHeight * bottomTriggerFraction).toInt()

    val isAboveTop = targetViewportTop < 0
    val isBelowComfortZone = targetViewportBottom > bottomTriggerPx

    if (!isAboveTop && !isBelowComfortZone) {
        return null
    }
    if (desiredOffset == currentOffsetInChunk) {
        return null
    }
    if (desiredOffset > currentOffsetInChunk && !canScrollForward) {
        return null
    }
    return desiredOffset
}

@Composable
fun JustifiedQuranFlowLayout(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 4.dp,
    maxExtraGapPerSpace: Dp = 10.dp,
    verticalSpacing: Dp = 10.dp,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val maxWidth = constraints.maxWidth
        val baseGapPx = horizontalSpacing.roundToPx()
        val maxExtraGapPx = maxExtraGapPerSpace.roundToPx()
        val vGapPx = verticalSpacing.roundToPx()

        val itemConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(itemConstraints) }

        val lines = mutableListOf<List<Placeable>>()
        val lineWidths = mutableListOf<Int>()
        val lineHeights = mutableListOf<Int>()

        var currentLine = mutableListOf<Placeable>()
        var currentContentWidth = 0
        var currentHeight = 0

        for (placeable in placeables) {
            val projectedWidth = if (currentLine.isEmpty()) {
                placeable.width
            } else {
                currentContentWidth + baseGapPx + placeable.width
            }
            if (currentLine.isNotEmpty() && projectedWidth > maxWidth) {
                lines.add(currentLine)
                lineWidths.add(currentLine.sumOf { it.width })
                lineHeights.add(currentHeight)
                currentLine = mutableListOf(placeable)
                currentContentWidth = placeable.width
                currentHeight = placeable.height
            } else {
                currentLine.add(placeable)
                currentContentWidth = projectedWidth
                currentHeight = max(currentHeight, placeable.height)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
            lineWidths.add(currentLine.sumOf { it.width })
            lineHeights.add(currentHeight)
        }

        val totalHeight = if (lines.isEmpty()) {
            0
        } else {
            lineHeights.sum() + vGapPx * (lines.size - 1)
        }.coerceIn(constraints.minHeight, constraints.maxHeight)

        layout(maxWidth, totalHeight) {
            var y = 0
            lines.forEachIndexed { lineIdx, line ->
                val lineHeight = lineHeights[lineIdx]
                val isLastLine = lineIdx == lines.lastIndex
                val gap = computeJustifiedGapPx(
                    lineItemCount = line.size,
                    lineContentWidthPx = lineWidths[lineIdx],
                    maxWidthPx = maxWidth,
                    baseGapPx = baseGapPx,
                    maxExtraGapPerSpacePx = maxExtraGapPx,
                    isLastLine = isLastLine
                )

                var cursor = 0f
                for (placeable in line) {
                    val itemY = y + (lineHeight - placeable.height) / 2
                    placeable.placeRelative(
                        x = cursor.toInt(),
                        y = itemY
                    )
                    cursor += placeable.width + gap
                }
                y += lineHeight + vGapPx
            }
        }
    }
}

@Composable
fun ContinuousQuranFlowBlock(
    chunk: ContinuousQuranChunk,
    fontSizeSp: Float,
    activeVerseNumber: Int,
    isRepeatVerseEnabled: Boolean,
    repeatedVerseNumber: Int?,
    isTouchLocked: Boolean,
    activeWordStartIndex: Int,
    activeWordEndIndex: Int,
    onTapVerse: (verseNumber: Int) -> Unit,
    onTapWord: (verseNumber: Int, wordIndex: Int) -> Unit,
    onActivePositionChanged: (chunkIndex: Int, verseNumber: Int, topPx: Int, heightPx: Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) ActiveWordPillBgDark else ActiveWordPillBgLight
    val pillText = if (isDark) ActiveWordPillTextDark else ActiveWordPillTextLight
    val underlineColor = if (isDark) ActiveWordPillUnderlineDark else ActiveWordPillUnderlineLight
    val activeVerseBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    val repeatVerseBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.36f)

    JustifiedQuranFlowLayout(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalSpacing = 3.dp,
        maxExtraGapPerSpace = 10.dp,
        verticalSpacing = 10.dp
    ) {
        chunk.verses.forEach { verse ->
            val isVerseActive = activeVerseNumber == verse.verseNumber
            val isVerseRepeated = isRepeatVerseEnabled && repeatedVerseNumber == verse.verseNumber
            val verseBg = when {
                isVerseRepeated -> repeatVerseBg
                isVerseActive -> activeVerseBg
                else -> Color.Transparent
            }

            val trackedWordIndex = if (activeWordStartIndex in verse.words.indices) {
                activeWordStartIndex
            } else {
                0
            }

            verse.words.forEachIndexed { index, word ->
                val isWordActive = isVerseActive && index in activeWordStartIndex until activeWordEndIndex
                val isScrollTarget = isVerseActive && index == trackedWordIndex
                val wordBg = if (isWordActive) pillBg else verseBg

                Text(
                    text = word,
                    fontFamily = ScheherazadeQuranFontFamily,
                    fontSize = (fontSizeSp + 2f).sp,
                    lineHeight = ((fontSizeSp + 2f) * 1.9f).sp,
                    color = if (isWordActive) pillText else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .then(
                            if (isScrollTarget) {
                                Modifier.onGloballyPositioned { coords ->
                                    onActivePositionChanged(
                                        chunk.chunkIndex,
                                        verse.verseNumber,
                                        coords.positionInParent().y.toInt(),
                                        coords.size.height
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                        .clip(RoundedCornerShape(8.dp))
                        .background(wordBg)
                        .clickable(
                            enabled = !isTouchLocked,
                            onClickLabel = "پخش از کلمه $word"
                        ) { onTapWord(verse.verseNumber, index) }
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
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .testTag("verse_${verse.verseNumber}_word_$index")
                )
            }

            val isMarkerScrollTarget = isVerseActive && verse.words.isEmpty()
            Text(
                text = "﴿${toArabicIndicDigitsContinuous(verse.verseNumber)}﴾",
                fontFamily = ScheherazadeQuranFontFamily,
                fontSize = (fontSizeSp - 2f).coerceAtLeast(22f).sp,
                lineHeight = ((fontSizeSp + 2f) * 1.9f).sp,
                color = if (isVerseActive || isVerseRepeated) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .then(
                        if (isMarkerScrollTarget) {
                            Modifier.onGloballyPositioned { coords ->
                                onActivePositionChanged(
                                    chunk.chunkIndex,
                                    verse.verseNumber,
                                    coords.positionInParent().y.toInt(),
                                    coords.size.height
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(verseBg)
                    .clickable(
                        enabled = !isTouchLocked,
                        onClickLabel = "پخش آیه ${verse.verseNumber}"
                    ) { onTapVerse(verse.verseNumber) }
                    .semantics {
                        contentDescription = "آیه ${verse.verseNumber}، برای پخش لمس کنید"
                    }
                    .padding(horizontal = 3.dp, vertical = 2.dp)
                    .testTag("reading_verse_marker_${verse.verseNumber}")
            )
        }
    }
}

private fun toArabicIndicDigitsContinuous(number: Int): String {
    val digits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch in '0'..'9') digits[ch - '0'] else ch
    }.joinToString("")
}
