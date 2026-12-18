package com.example.bluehive.utilities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.bluehive.models.MediaItem
import java.time.LocalDate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The red tab on a new title's poster: a red tab hanging from the poster's top
 * edge with the label on the red and the detail in a full-height white block on
 * the right -- "NEW RELEASE | HD", "NEW SEASON | S3", "NEW EPISODE | S2 E5".
 *
 * The owner's pick 2026-11-21 (docs/mockups/new-content-bars, tab-taller "5,
 * split block" + tab-split-wider "3"): 1.5x the first tab's height so the words
 * and numbers read from the couch. NEW EPISODE runs the full poster width (its
 * label and "S23 E6" were squeezed at 84%); the others are 84% wide.
 *
 * Sizes are the mock-up's, in dp: tab 18 tall, label 8.6, number 10, bottom
 * corners 6.
 *
 * TV tabs match the New Episodes row (owner 2026-12-16): "NEW | SEASON 10 | EP 22"
 * (was "NEW EPISODE | S10 E22") and "NEW SEASON | SEASON 3", black words and red
 * numbers on the white block, the full poster width. A tab too long for its poster
 * shrinks just enough to fit; the rest keep the sizes above.
 */
@Composable
fun NewContentTab(label: String, detail: String?, modifier: Modifier = Modifier) {
    val font = AppTypography.passionRegular
    val tv = detail != null && SeasonEpisode.matchEntire(detail.trim()) != null
    val shown = if (tv && label == "NEW EPISODE") "NEW" else label
    val width = if (tv) 1f else 0.84f
    val labelStyle = TextStyle(color = Color.White, fontSize = 8.6.sp, fontFamily = font, letterSpacing = 0.15.sp)
    val detailStyle = TextStyle(color = NewRed, fontSize = 10.sp, fontFamily = font)
    val labelText = remember(shown) { AnnotatedString(shown) }
    val detailText = remember(detail, tv) {
        detail?.takeIf { it.isNotBlank() }?.let { if (tv) seasonEpisodeText(it) else AnnotatedString(it) }
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val avail = constraints.maxWidth * width
        val scale = remember(labelText, detailText, avail) {
            val pad = with(density) { (2.5.dp * 2 + 3.5.dp * 2).toPx() }
            val need = measurer.measure(labelText, labelStyle).size.width + pad +
                (detailText?.let { measurer.measure(it, detailStyle).size.width } ?: 0)
            if (avail <= 0f || need <= avail) 1f else (avail / need) * 0.97f
        }
        Row(
            modifier = Modifier
                .fillMaxWidth(width)
                .height(18.dp)
                .shadow(3.dp, TabShape, clip = false)
                .clip(TabShape)
                .background(NewRed),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).padding(horizontal = 2.5.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = labelText,
                    style = labelStyle.copy(fontSize = labelStyle.fontSize * scale),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (detailText != null) {
                Box(
                    Modifier.fillMaxHeight().background(Color.White).padding(horizontal = 3.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = detailText,
                        style = detailStyle.copy(fontSize = detailStyle.fontSize * scale),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * The New Episodes row's own cards (design 6.5, the owner's pick 2026-12-16,
 * docs/mockups/new-episodes-banners/banner-6-variations.html): two tags in the
 * poster's top-left corner, the MOVIE / PG-13 shape -- a red label and a white
 * "SEASON 25 | EP 8" (design 8.1, black words, red numbers).
 *
 * Red label (2026-12-16, mockup season-tag-states.html), see episodeTagLabel:
 * FINALE, NEW SHOW / NEW SEASON (episode 1, or a whole season out on one day;
 * white tag just "SEASON 8"),
 * TODAY, else NEW.
 *
 * TWO LINES ON EVERY CARD (v810, owner 2026-12-16, "to judge better"; v809 was one
 * line at 7.75sp): red label on top, white tag under it, Passion One 9.5sp in 16dp
 * tags (design 6.5's size). A white tag too wide for the poster shrinks both lines
 * just enough to fit; every other card keeps the full size.
 * The rest of the app keeps the hanging red tab (NewContentTab).
 */
@Composable
fun NewEpisodeTags(item: MediaItem, label: String, detail: String?, modifier: Modifier = Modifier) {
    val red = remember(item, label) { episodeTagLabel(item, label) }
    val white = remember(item, detail, red) {
        val s = item.newSeason
        when {
            s == null -> detail
            red == "NEW SEASON" || red == "NEW SHOW" -> "S$s"          // the season is the news
            else -> "S$s${item.newEpisode?.let { " E$it" } ?: ""}"
        }
    }
    val redText = remember(red) { AnnotatedString(red) }
    val whiteText = remember(white) { white?.takeIf { it.isNotBlank() }?.let { seasonEpisodeText(it) } }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.padding(start = 3.5.dp, top = 3.5.dp, end = 3.5.dp)) {
        val avail = constraints.maxWidth.toFloat()
        val scale = remember(redText, whiteText, avail) {
            val pad = with(density) { (TagPad * 2).toPx() }
            val widest = maxOf(
                measurer.measure(redText, TagStyle).size.width + pad,
                whiteText?.let { measurer.measure(it, TagStyle).size.width + pad } ?: 0f,
            )
            if (avail <= 0f || widest <= avail) 1f else (avail / widest) * 0.97f
        }
        Column(verticalArrangement = Arrangement.spacedBy(TagGap * scale)) {
            EpisodeTag(redText, NewRed, Color.White, scale)
            if (whiteText != null) EpisodeTag(whiteText, Color.White, NewRed, scale)
        }
    }
}

/**
 * Just the red label (TODAY, NEW, FINALE...), small, for Continue Watching's 58x33dp
 * thumbnails where the two tags would cover the picture (2026-12-16).
 */
@Composable
fun NewEpisodeLabel(item: MediaItem, modifier: Modifier = Modifier) {
    val label = item.newLabel ?: return
    val red = remember(item) { episodeTagLabel(item, label) }
    Box(modifier.padding(start = 2.dp, top = 2.dp)) {
        EpisodeTag(AnnotatedString(red), NewRed, Color.White, 0.62f)
    }
}

/**
 * FINALE (TMDB marks the episode the season finale) > NEW SHOW / NEW SEASON (the
 * FIRST episode of season 1 / season 2+, owner 2026-12-16: not "new season, season
 * 2 episode 3") > TODAY (out today on this TV's clock) > NEW. Servers before
 * 2026-12-16 send no new_kind: their NEW SEASON ("S3") still shows as NEW SEASON.
 */
private fun episodeTagLabel(item: MediaItem, label: String): String = when {
    item.newFinale == true -> "FINALE"
    item.newKind == "new_show" && (item.newEpisode == 1 || item.newWholeSeason == true) -> "NEW SHOW"
    item.newKind == "new_season" && (item.newEpisode == 1 || item.newWholeSeason == true) -> "NEW SEASON"
    item.newKind == null && label == "NEW SEASON" -> "NEW SEASON"
    item.newAirDate != null && item.newAirDate == LocalDate.now().toString() -> "TODAY"
    else -> "NEW"
}

@Composable
private fun EpisodeTag(text: AnnotatedString, fill: Color, ink: Color, scale: Float) {
    Box(
        Modifier
            .height(16.dp * scale)
            .clip(EpisodeTagShape)
            .background(fill)
            .border(1.dp, EpisodeTagEdge, EpisodeTagShape)
            .padding(horizontal = TagPad * scale),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TagStyle.copy(color = ink, fontSize = TagStyle.fontSize * scale),
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val TagPad = 4.75.dp
private val TagGap = 2.5.dp
private val TagStyle = TextStyle(fontSize = 9.5.sp, fontFamily = AppTypography.passionRegular)

/** "S10 E3" -> "SEASON 10 | EP 3", "S3" -> "SEASON 3": letters black, numbers red, grey bar. */
private fun seasonEpisodeText(detail: String): AnnotatedString {
    val m = SeasonEpisode.matchEntire(detail.trim()) ?: return AnnotatedString(detail)
    val letter = SpanStyle(color = EpisodeLetterInk)
    val number = SpanStyle(color = NewRed)
    return buildAnnotatedString {
        withStyle(letter) { append("SEASON ") }
        withStyle(number) { append(m.groupValues[1]) }
        val episode = m.groupValues[2]
        if (episode.isNotEmpty()) {
            withStyle(SpanStyle(color = EpisodeBarInk)) { append(" | ") }
            withStyle(letter) { append("EP ") }
            withStyle(number) { append(episode) }
        }
    }
}

private val SeasonEpisode = Regex("S(\\d+)(?:\\s*E(\\d+))?")
private val EpisodeLetterInk = Color(0xFF1E1E22)
private val EpisodeBarInk = Color(0xFF69696F)
private val EpisodeTagShape = RoundedCornerShape(3.5.dp)
private val EpisodeTagEdge = Color(0xFF111111)
private val NewRed = Color(0xFFD9232A)
private val TabShape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
