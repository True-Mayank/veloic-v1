package com.veloic.music

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private val Night = Color(0xFF090A0E)
private val Graphite = Color(0xFF24252D)
private val Violet = Color(0xFFA78BFA)
private val TextMain = Color(0xFFF5F3FA)
private val TextSub = Color(0xFFA3A1AE)
private val Card = Color(0xFF181923)

data class LocalTrack(val title:String, val artist:String, val album:String, val uri:Uri)

class MainActivity : ComponentActivity() {
    private lateinit var player: ExoPlayer
    private val prefs by lazy { getSharedPreferences("veloic", MODE_PRIVATE) }
    private val tracksState = mutableStateListOf<LocalTrack>()
    private var folderUri by mutableStateOf<Uri?>(null)
    private var playingIndex by mutableIntStateOf(-1)
    private var playing by mutableStateOf(false)
    private var position by mutableLongStateOf(0L)
    private var duration by mutableLongStateOf(0L)
    private var expanded by mutableStateOf(false)
    private var selectedTab by mutableStateOf("Library")
    private var search by mutableStateOf("")
    private var favorites by mutableStateOf(prefs.getStringSet("favorites", emptySet()) ?: emptySet())
    private var theme by mutableStateOf(prefs.getString("theme", "Dark & Cinematic") ?: "Dark & Cinematic")
    private var accentName by mutableStateOf(prefs.getString("accent", "Violet") ?: "Violet")
    private var viewMode by mutableStateOf(prefs.getString("view", "List") ?: "List")
    private var sortBy by mutableStateOf(prefs.getString("sort", "Title") ?: "Title")
    private var ascending by mutableStateOf(prefs.getBoolean("ascending", true))
    private var speed by mutableFloatStateOf(prefs.getFloat("speed", 1f))
    private var shuffle by mutableStateOf(prefs.getBoolean("shuffle", false))
    private var repeatMode by mutableIntStateOf(prefs.getInt("repeat", 0))
    private var playlists by mutableStateOf(prefs.getString("playlists", "[]") ?: "[]")
    private var playlistName by mutableStateOf("")
    private var showCreatePlaylist by mutableStateOf(false)
    private var showSettings by mutableStateOf(false)
    private var showSongMenu by mutableStateOf(-1)
    private var showQueue by mutableStateOf(false)
    private var crossfade by mutableStateOf(prefs.getBoolean("crossfade", false))
    private var crossfadeSeconds by mutableFloatStateOf(prefs.getFloat("crossfade_seconds", 5f))
    private var fontChoice by mutableStateOf(prefs.getString("font", "Default") ?: "Default")
    private var reverb by mutableStateOf(prefs.getBoolean("reverb", false))
    private var reverbAmount by mutableFloatStateOf(prefs.getFloat("reverb_amount", 0.35f))

    private val picker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@registerForActivityResult
        val flags = result.data?.flags ?: 0
        try { contentResolver.takePersistableUriPermission(uri, flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)) } catch (_:Exception) {}
        folderUri = uri; prefs.edit().putString("tree_uri",uri.toString()).apply(); scanFolder(uri)
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        player=ExoPlayer.Builder(this).build()
        player.addListener(object:Player.Listener {
            override fun onIsPlayingChanged(isPlaying:Boolean) { playing=isPlaying }
            override fun onMediaItemTransition(mediaItem:MediaItem?, reason:Int) {
                val uri=mediaItem?.localConfiguration?.uri
                playingIndex=tracksState.indexOfFirst { it.uri==uri }
            }
            override fun onPlaybackStateChanged(state:Int) { duration=player.duration.coerceAtLeast(0L) }
        })
        prefs.getString("tree_uri",null)?.let { try { folderUri=Uri.parse(it); scanFolder(folderUri!!) } catch (_:Exception) {} }
        setContent { VeloicApp() }
    }
    private fun chooseFolder() = picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
    private fun scanFolder(tree:Uri) {
        Thread {
            val result=mutableListOf<LocalTrack>()
            try {
                val id=DocumentsContract.getTreeDocumentId(tree)
                val child=DocumentsContract.buildChildDocumentsUriUsingTree(tree,id)
                contentResolver.query(child,arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE),null,null,DocumentsContract.Document.COLUMN_DISPLAY_NAME+" ASC")?.use { c ->
                    while(c.moveToNext()) {
                        val name=c.getString(1) ?: "Audio"
                        val mime=c.getString(2) ?: ""
                        if(mime.startsWith("audio/") || name.lowercase().matches(Regex(".*\\.(mp3|m4a|flac|wav|aac|ogg|opus|oga|webm)$"))) {
                            val u=DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0))
                            val base=name.substringBeforeLast('.')
                            val parts=base.split(" - ",limit=2)
                            result.add(LocalTrack(if(parts.size==2) parts[1] else base,if(parts.size==2) parts[0] else "Unknown Artist","Local Music",u))
                        }
                    }
                }
            } catch (_:Exception) {}
            runOnUiThread { tracksState.clear(); tracksState.addAll(result) }
        }.start()
    }
    private fun playTrack(i:Int) {
        if(i !in tracksState.indices)return
        playingIndex=i
        player.setMediaItems(tracksState.map { MediaItem.fromUri(it.uri) },i,0L)
        player.prepare(); player.play(); player.setPlaybackSpeed(speed)
    }
    private fun toggle() { if(player.isPlaying) player.pause() else { if(playingIndex<0 && tracksState.isNotEmpty()) playTrack(0) else player.play() } }
    private fun next() { if(tracksState.isNotEmpty()) { val n=if(shuffle) tracksState.indices.random() else (playingIndex+1).mod(tracksState.size); player.seekToNextMediaItem(); if(shuffle) playTrack(n) } }
    private fun save(key:String,value:String)=prefs.edit().putString(key,value).apply()
    private fun savePrefs() { prefs.edit().putString("theme",theme).putString("accent",accentName).putString("view",viewMode).putString("sort",sortBy).putBoolean("ascending",ascending).putFloat("speed",speed).putBoolean("shuffle",shuffle).putInt("repeat",repeatMode).putString("playlists",playlists).putBoolean("crossfade",crossfade).putFloat("crossfade_seconds",crossfadeSeconds).putString("font",fontChoice).putBoolean("reverb",reverb).putFloat("reverb_amount",reverbAmount).putStringSet("favorites",favorites).apply() }
    private fun fmt(ms:Long):String { val s=(ms/1000).coerceAtLeast(0); return "%02d:%02d".format(s/60,s%60) }
    @Composable fun VeloicApp() {
        val accent=when(accentName) { "Blue"->Color(0xFF60A5FA);"Red"->Color(0xFFF87171);"Green"->Color(0xFF4ADE80);"Orange"->Color(0xFFFB923C);"Soft Silver"->Color(0xFFD9D9E1);else->Violet }
        MaterialTheme(colorScheme=darkColorScheme(primary=accent,background=Night,surface=Card)) {
            LaunchedEffect(Unit) { while(true) { position=player.currentPosition.coerceAtLeast(0); duration=player.duration.coerceAtLeast(0); playing=player.isPlaying; delay(500) } }
            Column(Modifier.fillMaxSize().background(Night).padding(horizontal=16.dp)) {
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text("VELOIC",color=TextMain,fontSize=28.sp,fontWeight=FontWeight.Bold); Text("FEEL EVERY FREQUENCY.",color=accent,fontSize=10.sp,letterSpacing=2.sp) }
                    Text("⚙",color=accent,fontSize=26.sp,modifier=Modifier.clickable { showSettings=true }.padding(8.dp))
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf("Library","Playlists","Customize").forEach { t -> FilterChip(selected=selectedTab==t,onClick={selectedTab=t},label={Text(t)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Graphite,selectedLabelColor=accent)) }
                }
                if(selectedTab=="Library") {
                    Row(verticalAlignment=Alignment.CenterVertically) { Text("Your Library",color=TextMain,fontSize=22.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f)); Text("＋ Folder",color=accent,modifier=Modifier.clickable { chooseFolder() }.padding(8.dp)); Text("↻",color=accent,modifier=Modifier.clickable { folderUri?.let(::scanFolder) }.padding(8.dp)) }
                    OutlinedTextField(search,{search=it},modifier=Modifier.fillMaxWidth(),placeholder={Text("Search songs or artists")},singleLine=true)
                    Row(verticalAlignment=Alignment.CenterVertically) { Text("${tracksState.size} tracks",color=TextSub,modifier=Modifier.weight(1f)); Text(sortBy+" "+if(ascending)"↑" else "↓",color=accent,modifier=Modifier.clickable { ascending=!ascending;savePrefs() }.padding(6.dp)); Text(viewMode,color=accent,modifier=Modifier.clickable { viewMode=if(viewMode=="List")"Grid" else "List";savePrefs() }.padding(6.dp)); Text("Sort",color=accent,modifier=Modifier.clickable { sortBy=when(sortBy){"Title"->"Artist";"Artist"->"Album";"Album"->"Duration";"Duration"->"Date added";else->"Title"};savePrefs() }.padding(6.dp)) }
                    val visible=tracksState.withIndex().filter { it.value.title.contains(search,true)||it.value.artist.contains(search,true) }.sortedWith(compareBy(if(ascending) Comparator.naturalOrder() else Comparator.reverseOrder()) { when(sortBy) { "Artist"->it.value.artist;"Album"->it.value.album;else->it.value.title } })
                    LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=8.dp)) {
                        itemsIndexed(visible) { _,entry ->
                            val i=entry.index; val t=entry.value
                            Row(Modifier.fillMaxWidth().clickable { playTrack(i) }.padding(vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                                Box(Modifier.size(46.dp).background(Graphite,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Text("♫",color=accent,fontSize=24.sp)}
                                Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)){Text(t.title,color=if(i==playingIndex)accent else TextMain,fontWeight=FontWeight.Medium);Text(t.artist+" • "+t.album,color=TextSub,fontSize=11.sp)}
                                Text(if(favorites.contains(t.uri.toString()))"♥" else "♡",color=accent,modifier=Modifier.clickable { favorites=(favorites+ t.uri.toString())-if(favorites.contains(t.uri.toString())) t.uri.toString() else "";savePrefs() }.padding(8.dp))
                                Text("⋮",color=TextSub,fontSize=22.sp,modifier=Modifier.clickable { showSongMenu=i }.padding(8.dp))
                            }
                            HorizontalDivider(color=Graphite)
                        }
                    }
                } else if(selectedTab=="Playlists") {
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Playlists",color=TextMain,fontSize=23.sp,modifier=Modifier.weight(1f));Button(onClick={showCreatePlaylist=true}){Text("Create +")}}
                    val arr=JSONArray(playlists)
                    LazyColumn(Modifier.weight(1f)){items(arr.length()){ n -> val name=arr.optString(n); Row(Modifier.fillMaxWidth().clickable { playlistName=name }.padding(16.dp)){Text("♫  "+name,color=TextMain)} } }
                    if(playlistName.isNotEmpty()) { Text("Selected: $playlistName",color=accent); Text("Add songs via song menu (playlist data is persisted).",color=TextSub) }
                } else CustomizePanel(accent)
                if(playingIndex in tracksState.indices) {
                    val track=tracksState[playingIndex]
                    Row(Modifier.fillMaxWidth().background(Card,RoundedCornerShape(16.dp)).clickable { expanded=true }.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).background(Graphite,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){Text("♫",color=accent)}
                        Column(Modifier.weight(1f).padding(start=10.dp)){Text(track.title,color=TextMain,maxLines=1);Text(track.artist,color=TextSub,fontSize=11.sp)}
                        Text(if(playing)"Ⅱ" else "▶",color=accent,fontSize=22.sp,modifier=Modifier.clickable { toggle() }.padding(8.dp));Text("▶",color=accent,fontSize=20.sp,modifier=Modifier.clickable { next() }.padding(8.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if(showSettings) AlertDialog(onDismissRequest={showSettings=false},title={Text("Settings / Customize")},text={CustomizePanel(accent)},confirmButton={TextButton(onClick={savePrefs();showSettings=false}){Text("Done")}})
            if(showCreatePlaylist) AlertDialog(onDismissRequest={showCreatePlaylist=false},title={Text("New playlist")},text={OutlinedTextField(playlistName,{playlistName=it},label={Text("Playlist name")})},confirmButton={TextButton(onClick={val a=JSONArray(playlists);if(playlistName.isNotBlank()&&! (0 until a.length()).any{a.optString(it)==playlistName})a.put(playlistName);playlists=a.toString();savePrefs();showCreatePlaylist=false}){Text("Create")}})
            if(showSongMenu>=0) {
                val i=showSongMenu; val t=tracksState.getOrNull(i)
                if(t!=null) AlertDialog(onDismissRequest={showSongMenu=-1},title={Text(t.title)},text={Column { listOf("Play","Add to queue","Add to playlist","Favourite toggle","Slow + Reverb","Song information").forEach { Text(it,color=accent,modifier=Modifier.fillMaxWidth().clickable { when(it){"Play"->playTrack(i);"Favourite toggle"->{favorites=if(favorites.contains(t.uri.toString()))favorites-t.uri.toString() else favorites+t.uri.toString();savePrefs()};"Slow + Reverb"->{reverb=!reverb;savePrefs()};"Add to playlist"->showCreatePlaylist=true };showSongMenu=-1 }.padding(12.dp)) } }},confirmButton={TextButton(onClick={showSongMenu=-1}){Text("Close")}})
            }
            if(expanded) AlertDialog(onDismissRequest={expanded=false},title={Text("Now playing")},text={Column(horizontalAlignment=Alignment.CenterHorizontally,modifier=Modifier.fillMaxWidth()) {
                Text(tracksState.getOrNull(playingIndex)?.title ?: "VELOIC",color=TextMain,fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text(tracksState.getOrNull(playingIndex)?.artist ?: "",color=TextSub)
                Slider(value=if(duration>0)position.toFloat().coerceIn(0f,duration.toFloat()) else 0f,onValueChange={position=it.toLong()},valueRange=0f..duration.coerceAtLeast(1).toFloat(),onValueChangeFinished={player.seekTo(position)})
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(fmt(position),color=TextSub);Text(fmt(duration),color=TextSub)}
                Row(verticalAlignment=Alignment.CenterVertically){Text("⏮",modifier=Modifier.clickable { player.seekToPreviousMediaItem() }.padding(12.dp));Text(if(playing)"Ⅱ" else "▶",color=accent,fontSize=28.sp,modifier=Modifier.clickable { toggle() }.padding(12.dp));Text("⏭",modifier=Modifier.clickable { next() }.padding(12.dp))}
                Row { Text("Shuffle "+if(shuffle)"On" else "Off",color=accent,modifier=Modifier.clickable { shuffle=!shuffle;player.shuffleModeEnabled=shuffle;savePrefs() }.padding(8.dp));Text("Repeat "+repeatMode,color=accent,modifier=Modifier.clickable { repeatMode=(repeatMode+1)%3;player.repeatMode=repeatMode;savePrefs() }.padding(8.dp));Text("Queue",color=accent,modifier=Modifier.clickable { showQueue=true }.padding(8.dp)) }
                Text("Speed %.2fx".format(speed),color=TextMain);Slider(value=speed,onValueChange={speed=it;player.setPlaybackSpeed(it)},valueRange=0.5f..2f)
                Text("Crossfade: "+if(crossfade)"On" else "Off",color=accent,modifier=Modifier.clickable { crossfade=!crossfade;savePrefs() }.padding(8.dp))
                Text("Slow + Reverb: "+if(reverb)"On" else "Off",color=accent,modifier=Modifier.clickable { reverb=!reverb;savePrefs() }.padding(8.dp))
            }},confirmButton={TextButton(onClick={expanded=false;savePrefs()}){Text("Collapse")}})
        }
    }
    @Composable fun CustomizePanel(accent:Color) {
        Column(Modifier.fillMaxWidth().padding(4.dp)) {
            Text("Theme",color=TextMain,fontWeight=FontWeight.Bold)
            listOf("Liquid Glass","Glassmorphism","Default","Minimal","Dark & Cinematic").forEach { Text((if(theme==it)"● " else "○ ")+it,color=accent,modifier=Modifier.clickable { theme=it;savePrefs() }.padding(vertical=4.dp)) }
            Text("Accent colour",color=TextMain,fontWeight=FontWeight.Bold)
            listOf("Violet","Blue","Red","Green","Orange","Soft Silver").forEach { Text((if(accentName==it)"● " else "○ ")+it,color=accent,modifier=Modifier.clickable { accentName=it;savePrefs() }.padding(vertical=3.dp)) }
            Text("Font: $fontChoice",color=TextMain); Row { listOf("Default","Serif","Monospace").forEach { Text(it,color=accent,modifier=Modifier.clickable { fontChoice=it;savePrefs() }.padding(5.dp)) } }
            Text("Crossfade %.0f sec".format(crossfadeSeconds),color=TextMain);Slider(value=crossfadeSeconds,onValueChange={crossfadeSeconds=it;savePrefs()},valueRange=1f..12f)
            Text("Reverb intensity %.0f%%".format(reverbAmount*100),color=TextMain);Slider(value=reverbAmount,onValueChange={reverbAmount=it;savePrefs()},valueRange=0f..1f)
            Text("Selected folder",color=TextMain);Text("Change / choose folder",color=accent,modifier=Modifier.clickable { chooseFolder() }.padding(5.dp))
        }
    }
    override fun onDestroy(){savePrefs();player.release();super.onDestroy()}
}
