package com.wonderplay.ui

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wonderplay.AppViewModel
import com.wonderplay.domain.Track

@Composable
internal fun HomeScreen(vm: AppViewModel, history: List<Track>, favorites: List<Track>, local: List<Track>, onSearch: () -> Unit,
    onImport: () -> Unit, onSettings: () -> Unit, onLibrary: (String) -> Unit, onMenu: (Track) -> Unit, currentId: String?) {
    val home by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.loadDiscovery() }
    RefreshFrame(home.refreshingHome,vm::refreshHome,Modifier.fillMaxSize().testTag("Home refresh")) {
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp + LocalOverlayBottom.current), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(start=Space.page,end=16.dp,top=12.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("YOUR DAILY SOUND",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("wonderPlay",style=MaterialTheme.typography.headlineLarge,modifier=Modifier.padding(top=6.dp))
                    }
                    WonderMark(Modifier.padding(end=10.dp).size(32.dp))
                    TactileIcon(Icons.Rounded.Settings,"Settings",onSettings)
                }
            }
            item {
                MusicPanel(Modifier.padding(horizontal=Space.page).fillMaxWidth().appear(),color=MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha=.12f),MaterialTheme.colorScheme.surfaceContainer))).padding(24.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GraphicEq,null,Modifier.size(18.dp),tint=MaterialTheme.colorScheme.primary)
                            Text("  A SPACE FOR YOUR SOUND",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
                        }
                        Text(if(history.isEmpty()) "Your world.\nYour soundtrack." else "Find your\nnext obsession.",style=MaterialTheme.typography.displaySmall,modifier=Modifier.padding(top=20.dp,bottom=12.dp))
                        Text("Old favorites. New discoveries. All yours.",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        PrimaryAction("Find your next listen",Icons.Rounded.NorthEast,Modifier.fillMaxWidth().padding(top=22.dp),onSearch)
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal=Space.page,vertical=4.dp).appear(60),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    HomeShortcut("Favorites","${favorites.size} saved",Icons.Rounded.Favorite,Modifier.weight(1f)) {onLibrary("favorites")}
                    HomeShortcut("Downloads","Offline listening",Icons.Rounded.Download,Modifier.weight(1f)) {onLibrary("downloads")}
                }
            }
            if(history.isNotEmpty()) item {
                val track=history.first()
                MusicPanel(Modifier.padding(horizontal=Space.page).fillMaxWidth().appear(100).springClick {vm.player.play(listOf(track))}) {
                    Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                        Artwork(track,Modifier.size(76.dp))
                        Column(Modifier.weight(1f).padding(horizontal=14.dp)) {
                            Text("PICK UP THE VIBE",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
                            Text(track.title,style=MaterialTheme.typography.titleMedium,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=6.dp))
                            Text(track.artist,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.PlayCircleFilled,null,Modifier.size(36.dp),tint=MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item {Spacer(Modifier.height(12.dp));SectionHeading(if(home.personalized) "In your orbit" else "Find your frequency",if(home.personalized) "Picked from the music you love" else "Fresh sounds worth a listen")}
            if(home.recommendationsLoading && home.recommendations.isEmpty()) item {LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal=Space.page))}
            if(home.recommendations.isNotEmpty()) item {ArtworkRail(home.recommendations,vm,onMenu)}
            home.recommendationsError?.let {message ->item {FailureState(message,{vm.loadDiscovery(true)})}}
            item {SectionHeading("Featured playlists","Curated by YouTube Music","Refresh",vm::loadFeatured)}
            if(home.featuredLoading && home.featured.isEmpty()) item {LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal=Space.page))}
            home.featuredError?.let {error ->item {FailureState(error,vm::loadFeatured)}}
            items(home.featured.chunked(2),key={"featured:"+it.first().id}) {row ->
                Row(Modifier.padding(horizontal=Space.page,vertical=3.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    row.forEach {list ->
                        MusicPanel(Modifier.weight(1f).appear(60).springClick {vm.openPlaylist(list)}) {
                            Column(Modifier.padding(12.dp)) {
                                Artwork(null,Modifier.fillMaxWidth().aspectRatio(1.15f),artwork=list.artworkUrl,seed=list.id)
                                Text(list.title,style=MaterialTheme.typography.titleSmall,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=12.dp))
                                Text(list.subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=4.dp,bottom=4.dp))
                            }
                        }
                    }
                    if(row.size==1) Spacer(Modifier.weight(1f))
                }
            }
            if(history.isNotEmpty()) {
                item {SectionHeading("Recently played",action="See all",onAction={onLibrary("history")})}
                item {ArtworkRail(history.take(12),vm,onMenu)}
            }
            if(favorites.isNotEmpty()) {
                item {SectionHeading("On repeat","The ones you keep coming back to","Favorites",{onLibrary("favorites")})}
                items(favorites.take(4),key={"favorite:${it.id}"}) {track ->TrackRow(track,{vm.player.play(favorites,favorites.indexOf(track))},{onMenu(track)},current=currentId==track.id,favorite=true)}
            }
            item {SectionHeading("On your device","Your collection, wherever you go")}
            item {MusicPanel(Modifier.padding(horizontal=Space.page).fillMaxWidth()) {ActionRow(Icons.Rounded.FolderOpen,"Bring your own music","Choose audio files",onImport)}}
            items(local.take(3),key={"local:${it.id}"}) {track ->TrackRow(track,{vm.player.play(local,local.indexOf(track))},{onMenu(track)},current=currentId==track.id)}
        }
    }
}

@Composable
private fun HomeShortcut(title:String,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier,onClick:()->Unit) {
    MusicPanel(modifier.springClick(onClick)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Box(Modifier.size(42.dp).background(MaterialTheme.colorScheme.primaryContainer,androidx.compose.foundation.shape.CircleShape),contentAlignment=Alignment.Center) {Icon(icon,null,Modifier.size(21.dp),tint=MaterialTheme.colorScheme.primary)}
            Text(title,style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(top=20.dp))
            Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp))
        }
    }
}

@Composable
private fun ArtworkRail(tracks: List<Track>, vm: AppViewModel, onMenu: (Track) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = Space.page, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(tracks, key = { it.id }) { track ->
            Column(Modifier.width(170.dp).appear(50).background(MaterialTheme.colorScheme.surfaceContainer,Shape.panel).padding(10.dp)) {
                Artwork(track, Modifier.size(150.dp).clip(Shape.artwork).springClick { vm.player.play(tracks, tracks.indexOf(track)) }, "Play ${track.title}")
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                    }
                    TactileIcon(Icons.Rounded.MoreHoriz, "Options for ${track.title}", { onMenu(track) })
                }
            }
        }
    }
}

@Composable
internal fun SearchScreen(vm: AppViewModel, query: String, tracks: List<Track>, searching: Boolean, error: String?, hasMore: Boolean,
    recent: List<String>, favorites: List<Track>, currentId: String?, onMenu: (Track) -> Unit, onExternalSearch: (String) -> Unit) {
    val searchUi by vm.ui.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) { vm.loadDiscovery() }
    Column {
        ScreenHeader("Explore", "A whole world of sound.")
        Row(Modifier.padding(horizontal = Space.page).padding(bottom = 8.dp).fillMaxWidth().heightIn(min = 56.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, Shape.control).padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            BasicTextField(value = query, onValueChange = vm::search, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); focusManager.clearFocus() }),
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 16.dp).focusRequester(focus).semantics { contentDescription = "Search music" },
                decorationBox = { inner -> Box { if (query.isEmpty()) Text("What do you want to hear?", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); inner() } })
            if (query.isNotEmpty()) TactileIcon(Icons.Rounded.Close, "Clear search", { vm.search(""); keyboard?.hide(); focusManager.clearFocus() })
            else Spacer(Modifier.width(16.dp))
        }
        if (searching) LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp).padding(horizontal = Space.page), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surface)
        else Spacer(Modifier.height(2.dp))
        RefreshFrame(searchUi.refreshingSearch,vm::refreshSearch,Modifier.weight(1f).testTag("Search refresh")) {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp + LocalOverlayBottom.current)) {
            if (query.isBlank()) {
                if (recent.isNotEmpty()) {
                    item { Spacer(Modifier.height(12.dp)); SectionHeading("Recent searches", action = "Clear", onAction = vm::clearSearches) }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = Space.page), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recent, key = { it }) { term ->
                                SuggestionChip(modifier = Modifier.widthIn(max = 220.dp), onClick = { keyboard?.hide(); focusManager.clearFocus(); vm.search(term) }, label = { Text(term, modifier=if(LocalReducedMotion.current) Modifier else Modifier.basicMarquee(iterations=Int.MAX_VALUE), maxLines = 1) }, shape = androidx.compose.foundation.shape.CircleShape)
                            }
                        }
                    }
                }
                item { SectionHeading("Charts & top songs", "Official YouTube Music playlists") }
                if(searchUi.chartsLoading && searchUi.charts.isEmpty()) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(Space.page)) }
                searchUi.chartsError?.let { message -> item { FailureState(message, { vm.loadDiscovery(true) }) } }
                items(searchUi.charts.chunked(2), key = { row -> "charts:" + row.first().id }) { row ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = Space.page, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { list ->
                            Surface(onClick = { keyboard?.hide(); focusManager.clearFocus(); vm.openPlaylist(list) }, modifier = Modifier.weight(1f), shape = Shape.artwork, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Column(Modifier.padding(12.dp)) {
                                    Artwork(Track("chart:${list.id}", list.title, "YouTube Music", artworkUrl = list.artworkUrl), Modifier.fillMaxWidth().aspectRatio(1.6f).clip(Shape.control), "Open ${list.title}")
                                    Text(list.title, Modifier.padding(top = 10.dp).heightIn(min = 40.dp).then(if(LocalReducedMotion.current) Modifier else Modifier.basicMarquee(iterations=Int.MAX_VALUE)), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        if(row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                item { Spacer(Modifier.height(16.dp)); SectionHeading(if(searchUi.personalized) "Made for your listening" else "Discover a new favorite",
                    if(searchUi.personalized) "Inspired by your recent plays and favorites" else "Listen to a few songs to make this yours") }
                if(searchUi.recommendationsLoading) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(Space.page)) }
                searchUi.recommendationsError?.let { message -> item { FailureState(message, { vm.loadDiscovery(true) }) } }
                items(searchUi.recommendations, key = { "recommendation:${it.id}" }) { track ->
                    TrackRow(track, { vm.player.play(searchUi.recommendations, searchUi.recommendations.indexOf(track)) }, { onMenu(track) }, current = track.id == currentId, favorite = favorites.any { it.id == track.id }, scrollingTitle = true)
                }
            } else {
                if (searchUi.searchCollections.isNotEmpty()) {
                    item { SectionHeading("Albums & official playlists") }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = Space.page, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(searchUi.searchCollections, key = { it.id }) { list ->
                                Column(Modifier.width(176.dp).background(MaterialTheme.colorScheme.surfaceContainer,Shape.panel).springClick { keyboard?.hide(); focusManager.clearFocus(); vm.openPlaylist(list) }.padding(10.dp)) {
                                    Artwork(Track("collection:${list.id}", list.title, list.subtitle, artworkUrl = list.artworkUrl), Modifier.size(156.dp).clip(Shape.artwork), "Open ${list.title}")
                                    Text(list.title, Modifier.padding(top = 8.dp).then(if(LocalReducedMotion.current) Modifier else Modifier.basicMarquee(iterations=Int.MAX_VALUE)), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(list.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (searchUi.collectionsLoading) item { Text("Finding albums and official playlists…", Modifier.padding(horizontal = Space.page, vertical = 12.dp), style = MaterialTheme.typography.bodySmall) }
                searchUi.collectionsError?.let { message -> item { FailureState(message, vm::retrySearch) } }
                if (tracks.isNotEmpty()) {
                    item { Text("${tracks.size}${if (hasMore) "+" else ""} TRACKS", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Space.page, vertical = 20.dp)) }
                    items(tracks, key = { it.id }) { track -> TrackRow(track,
                        { keyboard?.hide(); focusManager.clearFocus(); vm.player.play(listOf(track)) }, { keyboard?.hide(); onMenu(track) },
                        current = track.id == currentId, favorite = favorites.any { it.id == track.id }, scrollingTitle = true) }
                }
                if (error != null) item { FailureState(error, vm::retrySearch) }
                else if (!searching && !searchUi.collectionsLoading && tracks.isEmpty() && searchUi.searchCollections.isEmpty()) item { EmptyState("A different kind of discovery", "No playable tracks matched “${query.trim()}”. Try an artist, track title, or genre.", Icons.Rounded.SearchOff) }
                if (hasMore && !searching && error == null) item { Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { QuietAction("More tracks", Icons.Rounded.Add, onClick = vm::loadMore) } }
                item {
                    Column(Modifier.padding(horizontal = Space.page, vertical = 22.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Open the original service", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 20.dp))
                        Text("If a track is unavailable here, you can also search in YouTube Music.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
                        TextButton(onClick = { keyboard?.hide(); onExternalSearch(query) }, contentPadding = PaddingValues(0.dp)) {
                            Text("Open YouTube Music"); Spacer(Modifier.width(8.dp)); Icon(Icons.Rounded.OpenInNew, null, Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
    }
}
