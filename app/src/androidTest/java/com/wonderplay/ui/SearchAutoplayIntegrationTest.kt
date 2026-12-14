package com.wonderplay.ui

import androidx.compose.runtime.*
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import com.wonderplay.AppViewModel
import com.wonderplay.MainActivity
import com.wonderplay.domain.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class SearchAutoplayIntegrationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun navigationStaysReachableWithLargeTextAndReducedMotion() {
        compose.runOnUiThread {
            compose.activity.setContent {
                val density=androidx.compose.ui.platform.LocalDensity.current
                var tab by remember {mutableStateOf("Home")}
                CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density,2f)) {
                    WonderTheme(AppSettings(reducedMotion=true)) {FloatingNavigation(tab,{tab=it})}
                }
            }
        }
        compose.onNodeWithContentDescription("Library").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Search").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Home").performClick().assertIsSelected()
    }

    @Test fun tappingSearchResultDoesNotQueueItsNeighboursButExplicitCollectionsDo() {
        lateinit var vm: AppViewModel
        val file = File(compose.activity.cacheDir, "search-queue.wav")
        val samples = 44100 * 30
        val bytes = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.put("RIFF".toByteArray()).putInt(36 + samples * 2).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(1).putInt(44100).putInt(88200)
            .putShort(2).putShort(16).put("data".toByteArray()).putInt(samples * 2)
        repeat(samples) { bytes.putShort(0) }
        file.writeBytes(bytes.array())
        val results = (0..2).map { Track("local:search-$it", "Search fixture $it", "Fixture artist", source="local", streamUrl=file.toURI().toString(), durationMs=30000) }
        compose.runOnUiThread {
            vm = ViewModelProvider(compose.activity)[AppViewModel::class.java]
            vm.player.clearQueue()
            compose.activity.setContent {
                WonderTheme(AppSettings(reducedMotion=true)) {
                    SearchScreen(vm,"fixture",results,false,null,false,emptyList(),emptyList(),null,{}, {})
                }
            }
        }
        try {
            compose.onNodeWithText("Search fixture 1").performClick()
            compose.waitUntil(5000) { vm.player.state.value.current?.id == results[1].id }
            assertEquals(listOf(results[1].id),vm.player.state.value.queue.map {it.id})
            compose.runOnUiThread {vm.player.play(results,1)}
            compose.waitUntil(5000) {vm.player.state.value.queue.size == 3}
            assertEquals(results.map {it.id},vm.player.state.value.queue.map {it.id})
            assertEquals(results[1].id,vm.player.state.value.current?.id)
        } finally {compose.runOnUiThread {vm.player.clearQueue()};file.delete()}
    }
}
