package com.umarfarooq.quranbook

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BISMILLAH = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"
private val ChromeText = Color(0xFFEADFC8)

data class Palette(val name: String, val desk: Color, val paper: Color, val ink: Color, val accent: Color)

private val palettes = listOf(
    Palette("Paper", Color(0xFF3B2A1E), Color(0xFFFBF5E4), Color(0xFF2A2118), Color(0xFF9A6B2F)),
    Palette("Sepia", Color(0xFF2E2118), Color(0xFFEBD9B4), Color(0xFF3A2A18), Color(0xFF8A5A24)),
    Palette("Night", Color(0xFF0B0A09), Color(0xFF1A1713), Color(0xFFE6DCC6), Color(0xFFC9A25A)),
)

private fun parseKey(k: String): Pair<Int, Int> {
    val p = k.split(":")
    return (p.getOrNull(0)?.toIntOrNull() ?: 0) to (p.getOrNull(1)?.toIntOrNull() ?: 0)
}

@Composable
fun QuranBookApp(prefs: Prefs) {
    val ctx = LocalContext.current
    var tr by remember { mutableIntStateOf(prefs.translation) }
    var size by remember { mutableFloatStateOf(prefs.fontSize) }
    var themeIdx by remember { mutableIntStateOf(prefs.theme.coerceIn(0, palettes.lastIndex)) }
    var pos by remember { mutableStateOf(prefs.lastSurah to prefs.lastAyah) }
    var bookmarks by remember { mutableStateOf(prefs.bookmarks) }
    var surahs by remember { mutableStateOf<List<Surah>?>(null) }

    val file = if (tr == 2) "quran_ur.json" else "quran_en.json"
    LaunchedEffect(file) { surahs = withContext(Dispatchers.IO) { QuranRepo.load(ctx, file) } }

    val pal = palettes[themeIdx]
    Box(Modifier.fillMaxSize().background(pal.desk)) {
        val data = surahs
        if (data == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = pal.accent)
        } else {
            val showTr = tr != 0
            val pages = remember(data, showTr, size) { QuranRepo.paginate(data, showTr, size) }
            // A new key rebuilds the pager so it re-opens at the same ayah after re-pagination.
            key(data, showTr, size) {
                Book(
                    data = data, pages = pages, pal = pal, themeIdx = themeIdx, tr = tr, size = size,
                    pos = pos, bookmarks = bookmarks,
                    onPos = { s, a -> pos = s to a; prefs.lastSurah = s; prefs.lastAyah = a },
                    onBookmarks = { bookmarks = it; prefs.bookmarks = it },
                    onTr = { tr = it; prefs.translation = it },
                    onSize = { size = it; prefs.fontSize = it },
                    onTheme = { themeIdx = it; prefs.theme = it },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Book(
    data: List<Surah>, pages: List<BookPage>, pal: Palette, themeIdx: Int, tr: Int, size: Float,
    pos: Pair<Int, Int>, bookmarks: Set<String>,
    onPos: (Int, Int) -> Unit, onBookmarks: (Set<String>) -> Unit,
    onTr: (Int) -> Unit, onSize: (Float) -> Unit, onTheme: (Int) -> Unit,
) {
    val arabic = remember { FontFamily(Font(R.font.amiri_quran)) }
    val start = remember {
        pages.indexOfFirst { it.surah == pos.first - 1 && (pos.second - 1) in it.from until it.to }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = start) { pages.size }
    val scope = rememberCoroutineScope()
    var showIndex by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { p ->
            pages.getOrNull(p)?.let { onPos(it.surah + 1, it.from + 1) }
        }
    }

    val cur = pages[pagerState.currentPage.coerceIn(0, pages.lastIndex)]
    val curSurah = data[cur.surah]
    fun inPage(k: String): Boolean {
        val (s, a) = parseKey(k)
        return s == cur.surah + 1 && (a - 1) in cur.from until cur.to
    }
    val marked = bookmarks.any(::inPage)
    fun jumpTo(page: Int) = scope.launch { pagerState.scrollToPage(page.coerceAtLeast(0)) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        // ---- top bar ----
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            ChromeButton("☰") { showIndex = true }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("سورة ${curSurah.name}", fontFamily = arabic, fontSize = 22.sp, color = ChromeText)
                Text(
                    "${curSurah.translit} · ${curSurah.type.replaceFirstChar { it.uppercase() }}",
                    fontSize = 12.sp, color = ChromeText.copy(alpha = 0.7f),
                )
            }
            ChromeButton(if (marked) "★" else "☆") {
                onBookmarks(if (marked) bookmarks.filterNot(::inPage).toSet() else bookmarks + "${cur.surah + 1}:${cur.from + 1}")
            }
            ChromeButton("⚙") { showSettings = true }
        }

        // ---- the book ----
        // RTL pager: the spine is on the right and pages turn right-to-left like an Arabic book.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                beyondViewportPageCount = 1,
                key = { it },
            ) { p ->
                val shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp)
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            val f = ((pagerState.currentPage - p) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                            cameraDistance = 18f * density
                            transformOrigin = TransformOrigin(1f, 0.5f) // pivot on the spine
                            rotationY = f * 30f
                            val sc = 1f - abs(f) * 0.05f
                            scaleX = sc; scaleY = sc
                            alpha = 1f - abs(f) * 0.4f
                        }
                        .shadow(6.dp, shape)
                        .clip(shape)
                        .background(pal.paper),
                ) {
                    // gutter shading along the spine (right edge)
                    Box(
                        Modifier.align(Alignment.CenterStart).fillMaxHeight().width(30.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x33000000)))),
                    )
                    Box(
                        Modifier.fillMaxSize().padding(10.dp)
                            .border(1.dp, pal.accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        PageContent(pages[p], data, p + 1, pages.size, tr, size, pal, arabic)
                    }
                }
            }
        }

        // ---- bottom: page slider ----
        Column(Modifier.padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Slider(
                    value = pagerState.currentPage.toFloat(),
                    onValueChange = { scope.launch { pagerState.scrollToPage(it.roundToInt()) } },
                    valueRange = 0f..(pages.size - 1).coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = pal.accent, activeTrackColor = pal.accent,
                        inactiveTrackColor = ChromeText.copy(alpha = 0.25f),
                    ),
                )
            }
            Text("${pagerState.currentPage + 1} / ${pages.size}", fontSize = 12.sp, color = ChromeText.copy(alpha = 0.7f))
        }
    }

    // ---- index sheet ----
    if (showIndex) {
        ModalBottomSheet(onDismissRequest = { showIndex = false }, containerColor = pal.paper, contentColor = pal.ink) {
            var q by remember { mutableStateOf("") }
            Column(Modifier.fillMaxHeight(0.85f)) {
                OutlinedTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    placeholder = { Text("Search surah") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = pal.ink, unfocusedTextColor = pal.ink,
                        focusedBorderColor = pal.accent, unfocusedBorderColor = pal.accent.copy(alpha = 0.5f),
                        cursorColor = pal.accent,
                        focusedPlaceholderColor = pal.ink.copy(alpha = 0.5f),
                        unfocusedPlaceholderColor = pal.ink.copy(alpha = 0.5f),
                    ),
                )
                LazyColumn(Modifier.fillMaxWidth()) {
                    if (q.isBlank() && bookmarks.isNotEmpty()) {
                        item { SectionLabel("Bookmarks", pal) }
                        items(bookmarks.sortedWith(compareBy({ parseKey(it).first }, { parseKey(it).second }))) { k ->
                            val (s, a) = parseKey(k)
                            val sd = data.getOrNull(s - 1)
                            if (sd != null) {
                                IndexRow("★", "${sd.translit} · verse $a", sd.name, pal, arabic) {
                                    showIndex = false
                                    jumpTo(pages.indexOfFirst { it.surah == s - 1 && (a - 1) in it.from until it.to })
                                }
                            }
                        }
                        item { SectionLabel("Surahs", pal) }
                    }
                    items(data.filter {
                        q.isBlank() || it.translit.contains(q, true) || it.meaning.contains(q, true) ||
                            it.name.contains(q) || it.id.toString() == q.trim()
                    }) { s ->
                        IndexRow(s.id.toString(), "${s.translit} · ${s.meaning}", s.name, pal, arabic) {
                            showIndex = false
                            jumpTo(pages.indexOfFirst { it.surah == s.id - 1 && it.first })
                        }
                    }
                }
            }
        }
    }

    // ---- settings sheet ----
    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }, containerColor = pal.paper, contentColor = pal.ink) {
            var sz by remember { mutableFloatStateOf(size) }
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                SectionLabel("Translation", pal, 0.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Off", "English", "اردو").forEachIndexed { i, label ->
                        Chip(label, tr == i, pal) { onTr(i) }
                    }
                }
                SectionLabel("Text size", pal, 0.dp)
                Slider(
                    value = sz, onValueChange = { sz = it }, onValueChangeFinished = { onSize(sz) },
                    valueRange = 20f..42f,
                    colors = SliderDefaults.colors(
                        thumbColor = pal.accent, activeTrackColor = pal.accent,
                        inactiveTrackColor = pal.accent.copy(alpha = 0.25f),
                    ),
                )
                SectionLabel("Page colour", pal, 0.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palettes.forEachIndexed { i, p -> Chip(p.name, themeIdx == i, pal) { onTheme(i) } }
                }
            }
        }
    }
}

@Composable
private fun PageContent(
    bp: BookPage, data: List<Surah>, pageNo: Int, total: Int,
    tr: Int, size: Float, pal: Palette, arabic: FontFamily,
) {
    val s = data[bp.surah]
    val ayahs = s.ayahs.subList(bp.from, bp.to)
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 30.dp, top = 22.dp, bottom = 12.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (bp.first) {
                Column(
                    Modifier.fillMaxWidth().padding(bottom = 14.dp)
                        .border(1.dp, pal.accent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("سورة ${s.name}", fontFamily = arabic, fontSize = (size * 1.2f).sp, color = pal.ink)
                    Text("${s.translit} · ${s.meaning}", fontSize = 13.sp, color = pal.ink.copy(alpha = 0.75f))
                    Text(
                        "${s.type.replaceFirstChar { it.uppercase() }} · ${s.ayahs.size} verses",
                        fontSize = 12.sp, color = pal.accent,
                    )
                }
                if (s.id != 1 && s.id != 9) {
                    Text(
                        BISMILLAH, fontFamily = arabic, fontSize = (size * 1.05f).sp, color = pal.ink,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    )
                }
            }
            val body = buildAnnotatedString {
                ayahs.forEach {
                    append(it.ar)
                    withStyle(SpanStyle(color = pal.accent)) { append(" ﴿${arabicDigits(it.n)}﴾ ") }
                }
            }
            Text(
                body,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = arabic, fontSize = size.sp, lineHeight = (size * 1.9f).sp,
                    color = pal.ink, textAlign = TextAlign.Justify, textDirection = TextDirection.Rtl,
                ),
            )
            if (tr != 0) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = pal.accent.copy(alpha = 0.4f))
                val ts = trFontSize(size)
                val style = TextStyle(
                    fontSize = ts.sp, lineHeight = (ts * 1.5f).sp, color = pal.ink.copy(alpha = 0.9f),
                    textDirection = if (tr == 2) TextDirection.Rtl else TextDirection.Ltr,
                )
                ayahs.forEach {
                    Text("${it.n}. ${it.tr}", style = style, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
                }
            }
        }
        Text(
            "— $pageNo —", fontSize = 12.sp, color = pal.accent,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ChromeButton(symbol: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(symbol, fontSize = 22.sp, color = ChromeText)
    }
}

@Composable
private fun SectionLabel(text: String, pal: Palette, startPad: androidx.compose.ui.unit.Dp = 16.dp) {
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.accent,
        modifier = Modifier.padding(start = startPad, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun Chip(label: String, selected: Boolean, pal: Palette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Text(
        label, fontSize = 14.sp, color = if (selected) pal.paper else pal.ink,
        modifier = Modifier.clip(shape)
            .background(if (selected) pal.accent else Color.Transparent)
            .border(1.dp, pal.accent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun IndexRow(badge: String, title: String, arabicName: String, pal: Palette, arabic: FontFamily, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(badge, fontSize = 13.sp, color = pal.accent, modifier = Modifier.width(36.dp))
        Text(title, fontSize = 15.sp, color = pal.ink, modifier = Modifier.weight(1f))
        Text(arabicName, fontFamily = arabic, fontSize = 20.sp, color = pal.ink)
    }
}
