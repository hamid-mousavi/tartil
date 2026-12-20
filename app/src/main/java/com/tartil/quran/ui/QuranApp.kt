package com.tartil.quran.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.util.UnstableApi
import com.tartil.quran.data.TimingRepository
import com.tartil.quran.playback.QuranPlayerController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val cream = Color(0xFFFFF9E8); private val green = Color(0xFF087F5B); private val ink = Color(0xFF19231F)
private data class Surah(val id: Int, val arabic: String, val fa: String)
private val surahs = listOf(Surah(1,"الْفَاتِحَة","حمد"), Surah(2,"الْبَقَرَة","بقره"), Surah(3,"آلِ عِمْرَان","آل‌عمران"), Surah(4,"النِّسَاء","نساء"), Surah(5,"الْمَائِدَة","مائده"))

@OptIn(UnstableApi::class)
@Composable fun QuranApp() {
    val context = LocalContext.current
    val player = remember { QuranPlayerController(context) }
    val timing = remember { runCatching { TimingRepository(context) }.getOrNull() }
    var surah by remember { mutableIntStateOf(1) }; var playing by remember { mutableStateOf(false) }; var position by remember { mutableLongStateOf(0L) }; var duration by remember { mutableLongStateOf(0L) }
    var activeWord by remember { mutableIntStateOf(-1) }; var showList by remember { mutableStateOf(false) }; var reader by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(player) { while (true) { position = player.position(); duration = player.duration(); playing = player.isPlaying(); activeWord = timing?.activeAt(position)?.wordStartIndex ?: -1; delay(40) } }
    MaterialTheme(colorScheme = lightColorScheme(primary=green, background=cream, surface=Color.White, onSurface=ink)) {
        Surface(Modifier.fillMaxSize(), color=cream) {
            Column(Modifier.fillMaxSize().padding(horizontal=20.dp, vertical=14.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.SpaceBetween) {
                    IconButton(onClick={showList=!showList}, modifier=Modifier.size(58.dp)){ Icon(Icons.Default.List,"سوره‌ها", tint=ink, modifier=Modifier.size(34.dp)) }
                    Text("قُرآن", fontSize=28.sp, fontWeight=FontWeight.Bold, color=ink)
                    IconButton(onClick={reader=!reader}, modifier=Modifier.size(58.dp)){ Icon(Icons.Default.MenuBook,"قرائت", tint=ink, modifier=Modifier.size(32.dp)) }
                }
                if (showList) {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) { items(surahs) { s -> Card(Modifier.fillMaxWidth().padding(vertical=6.dp).clickable { surah=s.id; showList=false; player.playSurah(s.id) }, shape=RoundedCornerShape(22.dp), colors=CardDefaults.cardColors(containerColor=Color.White)) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment=Alignment.CenterVertically) { Text("${s.id}", fontSize=25.sp, color=green, modifier=Modifier.width(52.dp)); Column { Text(s.arabic, fontSize=28.sp, fontWeight=FontWeight.Bold); Text(s.fa, fontSize=19.sp, color=Color.DarkGray) } } } } }
                } else {
                    Card(Modifier.fillMaxWidth().padding(top=8.dp), shape=RoundedCornerShape(24.dp), colors=CardDefaults.cardColors(containerColor=Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                            Text("قاری پیش‌فرض", fontSize=16.sp, color=Color.DarkGray)
                            Row(verticalAlignment=Alignment.CenterVertically) { Text("شیخ محمد الفقیه", fontSize=24.sp, fontWeight=FontWeight.Bold); Spacer(Modifier.width(12.dp)); Surface(color=Color(0xFFD8F3E5), shape=RoundedCornerShape(50)) { Text("آفلاین", Modifier.padding(horizontal=14.dp, vertical=7.dp), color=Color(0xFF075C3D), fontSize=16.sp, fontWeight=FontWeight.Bold) } }
                            TextButton(onClick={}) { Text("قاری آنلاین  ·  به‌زودی", fontSize=15.sp, color=Color.Gray) }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (reader) {
                        Card(Modifier.weight(1f).fillMaxWidth(), shape=RoundedCornerShape(24.dp), colors=CardDefaults.cardColors(containerColor=Color.White)) {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
                                Text("سوره ${surahs.getOrNull(surah-1)?.fa ?: ""}", fontSize=19.sp, color=green, fontWeight=FontWeight.Bold)
                                Spacer(Modifier.height(20.dp))
                                // Placeholder words intentionally avoid presenting unverified scripture as canonical text.
                                Text("متن آیات و تایمینگ معتبر را در assets/faqih.json و داده متنی پروژه قرار دهید", fontSize=23.sp, lineHeight=42.sp, textAlign=TextAlign.Center, color=ink)
                                Spacer(Modifier.height(16.dp))
                                if (activeWord >= 0) Surface(color=Color(0xFFFFD65A), shape=RoundedCornerShape(12.dp)) { Text("کلمه ${activeWord+1}", Modifier.padding(horizontal=14.dp, vertical=8.dp), fontSize=20.sp, fontWeight=FontWeight.Bold) }
                            }
                        }
                    } else Spacer(Modifier.weight(1f))
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                        IconButton(onClick={surah=(surah-2).coerceAtLeast(0)+1; player.playSurah(surah)}, modifier=Modifier.size(62.dp)){ Icon(Icons.Default.SkipPrevious,"سوره قبلی", tint=green, modifier=Modifier.size(42.dp)) }
                        Text("${surahs.getOrNull(surah-1)?.fa ?: "سوره $surah"}", fontSize=22.sp, fontWeight=FontWeight.Bold)
                        IconButton(onClick={surah=(surah%114)+1; player.playSurah(surah)}, modifier=Modifier.size(62.dp)){ Icon(Icons.Default.SkipNext,"سوره بعدی", tint=green, modifier=Modifier.size(42.dp)) }
                    }
                    Slider(value=if(duration>0) position.toFloat().coerceIn(0f,duration.toFloat()) else 0f, onValueChange={ position=it.toLong() }, onValueChangeFinished={player.seekTo(position)}, valueRange=0f..(duration.coerceAtLeast(1L).toFloat()), modifier=Modifier.fillMaxWidth().height(42.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween) { Text(timeLabel(position), fontSize=14.sp); Text(timeLabel(duration), fontSize=14.sp) }
                    Spacer(Modifier.height(8.dp))
                    FilledIconButton(onClick={ if (!playing) player.playSurah(surah, position) else player.playPause() }, modifier=Modifier.size(94.dp), colors=IconButtonDefaults.filledIconButtonColors(containerColor=green)) { Icon(if(playing) Icons.Default.Pause else Icons.Default.PlayArrow, if(playing) "توقف" else "پخش", modifier=Modifier.size(56.dp)) }
                }
            }
        }
    }
}
private fun timeLabel(ms: Long): String { val sec=(ms/1000).coerceAtLeast(0); return "%02d:%02d".format(sec/60,sec%60) }
