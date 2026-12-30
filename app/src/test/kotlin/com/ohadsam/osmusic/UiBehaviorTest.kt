package com.ohadsam.osmusic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import com.ohadsam.osmusic.core.playlist.Selection
import com.ohadsam.osmusic.core.search.SearchEntry
import com.ohadsam.osmusic.ui.CrumbBar
import com.ohadsam.osmusic.ui.HistoryBlock
import com.ohadsam.osmusic.ui.NameDialog
import com.ohadsam.osmusic.ui.SearchTextField
import com.ohadsam.osmusic.ui.SelectionBar
import com.ohadsam.osmusic.core.library.Cleanup
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.ui.StorageActions
import com.ohadsam.osmusic.ui.StorageScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Behaviour of the reusable UI pieces (taps, state), run on the JVM in the normal build (Robolectric); strings are the English ones. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class UiBehaviorTest {
    @get:Rule val rule = createComposeRule()

    @Test fun peekButtonShowsNamesOnlyInIconsOnlyMode() {
        com.ohadsam.osmusic.ui.LiveLook.compact = false; com.ohadsam.osmusic.ui.LiveLook.peek = false
        rule.setContent { com.ohadsam.osmusic.ui.PeekButton() }
        rule.onAllNodesWithContentDescription("Show the button names for a moment").assertCountEquals(0)
        rule.runOnUiThread { com.ohadsam.osmusic.ui.LiveLook.compact = true }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Show the button names for a moment").performClick()
        rule.waitForIdle()
        assertTrue(com.ohadsam.osmusic.ui.LiveLook.peek && com.ohadsam.osmusic.ui.LiveLook.labels)
        rule.onNodeWithContentDescription("Show the button names for a moment").performClick()
        rule.waitForIdle()
        assertTrue(!com.ohadsam.osmusic.ui.LiveLook.peek)
        com.ohadsam.osmusic.ui.LiveLook.compact = false
    }

    @Test fun upNextListShowsTheNextSongsAndJumps() {
        val items = listOf(com.ohadsam.osmusic.player.PlayerController.QueueItem(1, "Second song", false, "yt:b", "Artist B"), com.ohadsam.osmusic.player.PlayerController.QueueItem(2, "Third song", false, "yt:c", "Artist C"))
        var jumped = -1
        rule.setContent { com.ohadsam.osmusic.ui.UpNextList(items) { jumped = it } }
        rule.onNodeWithText("Up next").assertExists()
        rule.onNodeWithText("Third song").performClick()
        assertEquals(2, jumped)
    }

    private fun qi(i: Int, title: String, cur: Boolean = false) = com.ohadsam.osmusic.player.PlayerController.QueueItem(i, title, cur, "yt:id$i", "Artist $i")

    @Test fun theQueueCanBeSearchedClearedAndCutFromASong() {
        var searched = 0; var cleared = 0; var from = -1; var moved = 0; var added: String? = null
        val q = listOf(qi(0, "Now song", true), qi(1, "Second song"), qi(2, "Third song"), qi(3, "Fourth song"))
        rule.setContent { com.ohadsam.osmusic.ui.UpNextPanel(q, listOf(Track("sssssssssss", "Suggested song", "S", 100)), false, 0, null,
            com.ohadsam.osmusic.ui.UpNextActions(search = { searched++ }, clearAll = { cleared++ }, clearFrom = { from = it }, move = { _, d -> moved = d }, addSuggestion = { added = it.id })) }
        rule.onNodeWithText("Up next (3)").assertExists()
        rule.onNodeWithText("Search a song to add to the queue", substring = true).performClick(); assertEquals(1, searched)
        rule.onNodeWithText("Add to queue", substring = true).performClick(); assertEquals("sssssssssss", added)       // the suggestion has its own labelled button
        rule.onAllNodesWithContentDescription("More options")[2].performClick()                                          // the third upcoming song
        rule.onNodeWithText("Play next", substring = true).performClick(); assertEquals(-2, moved)                       // moved up past the two before it
        rule.onAllNodesWithContentDescription("More options")[1].performClick()
        rule.onNodeWithText("Clear this song and all after it", substring = true).performClick(); assertEquals(2, from)
        rule.onNodeWithText("Clear the queue", substring = true).performClick()
        rule.onNodeWithText("The 3 songs that come next will be removed", substring = true).assertExists(); assertEquals(0, cleared)  // asks first
        rule.onNodeWithText("Clear", substring = false).performClick(); assertEquals(1, cleared)
    }

    @Test fun thePlayerCanBeShrunkToOneBarToMakeRoomForTheQueue() {
        val ps = com.ohadsam.osmusic.player.PlayerUi(title = "Big song title", artist = "Singer", state = com.ohadsam.osmusic.player.PlayState.PAUSED, mediaId = "yt:aaaaaaaaaaa")
        rule.setContent { com.ohadsam.osmusic.ui.NowPlayingScreen(ps, 1000, 100000, 1f, false, com.ohadsam.osmusic.ui.PlayerActions(), {}, liveGlow = false, showArt = false, upNextSlot = { androidx.compose.material3.Text("QUEUE HERE") }) }
        rule.onNodeWithContentDescription("position").assertExists()
        rule.onNodeWithText("Shrink", substring = true).performClick()
        rule.onAllNodesWithContentDescription("position").assertCountEquals(0)      // the big slider is gone
        rule.onNodeWithText("Big song title").assertExists(); rule.onNodeWithText("QUEUE HERE").assertExists()
        rule.onNodeWithText("Enlarge", substring = true).performClick(); rule.onNodeWithContentDescription("position").assertExists()
    }

    @Test fun upNextPanelListsOnlyWhatComesNextAndEachRowActs() {
        var jumped = -1; var removed = -1; var rolled = -1; var moved = 0
        val q = listOf(qi(0, "Played song"), qi(1, "Now song", true), qi(2, "Third song"), qi(3, "Fourth song"))
        rule.setContent { com.ohadsam.osmusic.ui.UpNextPanel(q, emptyList(), false, 2, null, com.ohadsam.osmusic.ui.UpNextActions(jump = { jumped = it }, remove = { removed = it }, reroll = { rolled = it }, move = { _, d -> moved += d })) }
        rule.onAllNodesWithText("Played song").assertCountEquals(0); rule.onAllNodesWithText("Now song").assertCountEquals(0)
        rule.onNodeWithText("Third song").performClick(); assertEquals(2, jumped)
        rule.onAllNodesWithContentDescription("Remove from the queue")[1].performClick(); assertEquals(3, removed)
        rule.onAllNodesWithContentDescription("More options")[0].performClick(); rule.onNodeWithText("Another song instead", substring = true).performClick(); assertEquals(2, rolled)
    }

    @Test fun upNextPanelSavesWhatPlayedThenAddsToTheSameList() {
        var saved = 0; var added = 0; var picked = 0
        val q = listOf(qi(0, "A"), qi(1, "B", true))
        val a = com.ohadsam.osmusic.ui.UpNextActions(save = { saved++ }, addNew = { added++ }, pickList = { picked++ })
        var name by mutableStateOf<String?>(null)
        rule.setContent { com.ohadsam.osmusic.ui.UpNextPanel(q, emptyList(), false, 2, name, a) }
        rule.onNodeWithText("Save what played as a playlist (2)", substring = true).performClick(); assertEquals(1, saved)
        name = "Cooking"; rule.waitForIdle()
        rule.onAllNodesWithText("Save what played", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Add new songs to", substring = true).performClick(); assertEquals(1, added)
        rule.onNodeWithText("Add to a playlist", substring = true).performClick(); assertEquals(1, picked)
    }

    @Test fun upNextPanelShowsSuggestedSongsAndAddsOneWithATap() {
        var got: Track? = null
        val sug = listOf(Track("sugaaaaaaaa", "Suggested one", "Band", 200), Track("sugbbbbbbbb", "Suggested two", "Band", 200))
        rule.setContent { com.ohadsam.osmusic.ui.UpNextPanel(listOf(qi(0, "Now", true)), sug, false, 1, null, com.ohadsam.osmusic.ui.UpNextActions(addSuggestion = { got = it })) }
        rule.onNodeWithText("Suggested for you").assertExists()
        rule.onAllNodesWithText("➕ Add to queue", substring = true)[1].performClick(); assertEquals("sugbbbbbbbb", got?.id)
    }

    @Test fun historyRowMenuOffersEverythingOneTapAway() {
        var played = 0; var next = 0; var removed = 0
        val e = com.ohadsam.osmusic.core.history.PlayEntry("aaaaaaaaaaa", "A played song", "Singer", System.currentTimeMillis())
        rule.setContent { com.ohadsam.osmusic.ui.HistoryScreen(com.ohadsam.osmusic.core.history.PlayLog(listOf(e)), emptyList(), { played++ }, {}, { removed++ }, {}, {}, {}, {}, onPlayNext = { next++ }) }
        rule.onNodeWithContentDescription("More").performClick()
        for (t in listOf("Play next", "Add to the queue", "Add to playlist", "Save to my library", "Remove from the history")) rule.onNodeWithText(t, substring = true).assertExists()
        rule.onNodeWithText("Play next", substring = true).performClick(); assertEquals(1, next)
        rule.onNodeWithContentDescription("More").performClick(); rule.onNodeWithText("Remove from the history", substring = true).performClick(); assertEquals(1, removed)
    }

    @Test fun upNextListIsEmptyWhenThereIsNothingNext() {
        rule.setContent { com.ohadsam.osmusic.ui.UpNextList(emptyList()) {} }
        rule.onAllNodesWithText("Up next").assertCountEquals(0)
    }

    @Test fun shelfRowShowsCardsAndTapsPlay() {
        var tapped = ""
        rule.setContent { com.ohadsam.osmusic.ui.ShelfRow(com.ohadsam.osmusic.ui.Shelf("Recently played", listOf(com.ohadsam.osmusic.ui.ShelfItem("First", "Artist") { tapped = "first" }, com.ohadsam.osmusic.ui.ShelfItem("Second", "") { tapped = "second" }))) }
        rule.onNodeWithText("Recently played").assertExists()
        rule.onNodeWithText("Second").performClick()
        assertEquals("second", tapped)
    }

    @Test fun emptyShelfDrawsNothing() {
        rule.setContent { com.ohadsam.osmusic.ui.ShelfRow(com.ohadsam.osmusic.ui.Shelf("Nothing yet", emptyList())) }
        rule.onAllNodesWithText("Nothing yet").assertCountEquals(0)
    }

    @Test fun artistPagePlaysTheSongsAndOffersMoreOnYouTube() {
        val songs = listOf(com.ohadsam.osmusic.core.library.SongEntry("a", "aaaaaaaaaaa", "First hit", "Naomi", 200, 0), com.ohadsam.osmusic.core.library.SongEntry("b", "bbbbbbbbbbb", "Second hit", "Naomi", 180, 0))
        var played = -1; var more = 0
        rule.setContent { com.ohadsam.osmusic.ui.ArtistScreen("Naomi", songs, emptyList(), false, { _, i -> played = i }, {}, { more++ }, {}, {}) }
        rule.onNodeWithText("2 songs").assertExists()
        rule.onNodeWithText("Second hit").performClick()
        assertEquals(1, played)
        rule.onNodeWithText("More on YouTube", substring = true).performClick()
        assertEquals(1, more)
    }

    @Test fun welcomeTourWalksThreeStepsAndFinishes() {
        var done = 0
        rule.setContent { com.ohadsam.osmusic.ui.WelcomeTour { done++ } }
        rule.onNodeWithText("Step 1 of 3").assertExists()
        rule.onNodeWithText("Next").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Step 2 of 3").assertExists()
        rule.onNodeWithText("Back").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Step 1 of 3").assertExists()
        rule.onNodeWithText("Next").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Next").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Step 3 of 3").assertExists()
        assertEquals(0, done)
        rule.onNodeWithText("Let's start").performClick()
        assertEquals(1, done)
    }

    @Test fun wordsScreenAsksFirstThenShowsOnlyTheWords() {
        var enabled = 0
        var state by mutableStateOf(com.ohadsam.osmusic.ui.WordsState.ASK)
        rule.setContent { com.ohadsam.osmusic.ui.WordsScreen("Hatikva", "Philharmonic", state, "line one\nline two", "Hatikva - Philharmonic", {}, { enabled++ }, {}, {}, {}) }
        rule.onNodeWithText("Find the words", substring = true).performClick()
        assertEquals(1, enabled)
        rule.onAllNodesWithText("Search again", substring = true).assertCountEquals(0)   // nothing to search before the person agrees
        rule.runOnUiThread { state = com.ohadsam.osmusic.ui.WordsState.FOUND }
        rule.waitForIdle()
        rule.onNodeWithText("line one\nline two").assertExists()
        rule.onNodeWithText("Search again", substring = true).assertExists()
    }

    @Test fun wordsScreenOffersASecondSearchWhenNothingIsFound() {
        var searched = 0; var web = 0
        rule.setContent { com.ohadsam.osmusic.ui.WordsScreen("Odd name", "", com.ohadsam.osmusic.ui.WordsState.NONE, "", "Odd name", {}, {}, { searched++ }, { web++ }, {}) }
        rule.onNodeWithText("Search again", substring = true).performClick()
        rule.onNodeWithText("Search the web", substring = true).performClick()
        assertEquals(1, searched); assertEquals(1, web)
    }

    @Test fun karaokeProgressDialogShowsPercentAndCancels() {
        var cancelled = 0
        rule.setContent { com.ohadsam.osmusic.ui.KaraokeProgressDialog("Hatikva", 42) { cancelled++ } }
        rule.onNodeWithText("Hatikva").assertExists()
        rule.onNodeWithText("42%").assertExists()
        rule.onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelled)
    }

    private fun songMenu(song: com.ohadsam.osmusic.core.library.SongEntry, onStudio: (() -> Unit)?) = rule.setContent {
        com.ohadsam.osmusic.ui.SongDialog(song, emptyList(), emptyList(), "en", { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, onStudio = onStudio)
    }

    @Test fun songMenuHasOneStudioButtonThatOpensTheStudio() {
        var opened = 0
        songMenu(com.ohadsam.osmusic.core.library.SongEntry("a", "aaaaaaaaaaa", "Saved song", "X", 200, 0, file = "file:///x/a.m4a"), { opened++ })
        rule.onNodeWithText("Go to the studio", substring = true).performScrollTo().performClick()
        assertEquals(1, opened)
        rule.onAllNodesWithText("Make a karaoke version", substring = true).assertCountEquals(0)
        rule.onAllNodesWithText("Edit the song", substring = false).assertCountEquals(0)
    }

    @Test fun permissionsListShowsTheMicrophoneRowWithItsReason() {
        var opened = 0
        rule.setContent { com.ohadsam.osmusic.ui.PermissionsSection(listOf(com.ohadsam.osmusic.ui.PermRow(com.ohadsam.osmusic.R.string.perm_mic, com.ohadsam.osmusic.R.string.perm_mic_why, com.ohadsam.osmusic.core.perm.PermState.ASK) { opened++ })) }
        rule.onNodeWithText("Microphone").assertExists()
        rule.onNodeWithText("recording your own voice", substring = true).assertExists()
        rule.onNodeWithText("Allow", substring = true).performClick(); assertEquals(1, opened)
    }

    @Test fun songEditorIsSplitIntoPartsShownOneAtATime() {
        songMenu(com.ohadsam.osmusic.core.library.SongEntry("a", "aaaaaaaaaaa", "Saved song", "X", 200, 0), null)
        val click = androidx.compose.ui.semantics.SemanticsActions.OnClick
        rule.onNodeWithText("Play next", substring = true).assertExists()   // the first part: actions
        rule.onAllNodesWithText("Speed", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Playback").performSemanticsAction(click)
        rule.onNodeWithText("Speed", substring = true).assertExists()
        rule.onAllNodesWithText("Play next", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Tags").performSemanticsAction(click)
        rule.onAllNodesWithText("Speed", substring = true).assertCountEquals(0)
    }

    @Test fun songMenuHasNoStudioButtonWithoutTheCallback() {
        songMenu(com.ohadsam.osmusic.core.library.SongEntry("a", "aaaaaaaaaaa", "Online song", "X", 200, 0), null)
        rule.onAllNodesWithText("Go to the studio", substring = true).assertCountEquals(0)
    }

    @Test fun studioShowsTheChosenSongAndOpensEachToolOnlyForUsableSongs() {
        var editor = 0; var remix = 0; var kara = 0
        val song = com.ohadsam.osmusic.core.library.SongEntry("a", "aaaaaaaaaaa", "Saved song", "X", 200, 0, file = "file:///x/a.m4a")
        rule.setContent { com.ohadsam.osmusic.ui.StudioScreen(song, listOf(song), {}, { editor++ }, { remix++ }, { kara++ }, {}) }
        rule.onNodeWithText("Saved song").assertExists()
        rule.onAllNodesWithText("Open").assertCountEquals(3)
        rule.onAllNodesWithText("Open")[0].performScrollTo().performClick(); rule.onAllNodesWithText("Open")[1].performScrollTo().performClick(); rule.onAllNodesWithText("Open")[2].performScrollTo().performClick()
        assertEquals(listOf(1, 1, 1), listOf(editor, remix, kara))
    }

    @Test fun studioFilmsCardOpensWithoutAnySongAndIsHiddenWithoutItsCallback() {
        var films = 0
        rule.setContent { com.ohadsam.osmusic.ui.StudioScreen(null, emptyList(), {}, {}, {}, null, {}, { films++ }) }
        rule.onNodeWithText("Films").assertExists()
        rule.onAllNodesWithText("Open")[2].performScrollTo().performClick()
        assertEquals(1, films)
    }

    @Test fun studioHasNoFilmsCardWithoutItsCallback() {
        rule.setContent { com.ohadsam.osmusic.ui.StudioScreen(null, emptyList(), {}, {}, {}, null, {}) }
        rule.onAllNodesWithText("Films").assertCountEquals(0)
    }

    @Test fun studioExplainsThatAnOnlineSongMustBeSavedFirst() {
        val online = com.ohadsam.osmusic.core.library.SongEntry("a", "aaaaaaaaaaa", "Online song", "X", 200, 0)
        rule.setContent { com.ohadsam.osmusic.ui.StudioScreen(online, listOf(online), {}, {}, {}, {}, {}) }
        rule.onNodeWithText("Save it to the phone first", substring = true).assertExists()
    }

    @Test fun waveformDescribesTheChosenPartForScreenReaders() {
        rule.setContent { com.ohadsam.osmusic.ui.WaveformView(FloatArray(100) { 0.5f }, 441000, 44100, 220500, 0, { _, _ -> }, { }) }
        rule.onNodeWithContentDescription("Picture of the sound", substring = true).assertExists()
    }

    @Test fun editTimeShowsMinutesSecondsAndTenths() {
        assertEquals("0:00.0", com.ohadsam.osmusic.ui.editTime(0)); assertEquals("1:23.4", com.ohadsam.osmusic.ui.editTime(44100L * 834 / 10))
    }

    @Test fun updatePromptOffersInstallOrLater() {
        var installed: String? = null; var later = 0; var done = 0
        val fake = object : com.ohadsam.osmusic.update.UpdateSource {
            override suspend fun check() = com.ohadsam.osmusic.update.Updater.Check.UpToDate
            override suspend fun downloadAndInstall(a: com.ohadsam.osmusic.update.Updater.Check.Available, onProgress: (Int) -> Unit, onVerifying: () -> Unit): String? { installed = a.version; return null }
            override fun canInstall() = true
        }
        val found = com.ohadsam.osmusic.update.Updater.Check.Available("9.9.9", "u", "s")
        rule.setContent { com.ohadsam.osmusic.ui.UpdatePrompt(fake, found, { later++ }, { done++ }) }
        rule.onNodeWithText("A new version is ready: 9.9.9").assertExists()
        rule.onNodeWithText("Later").performClick(); assertEquals(1, later)
        rule.onNodeWithText("Install now").performClick(); rule.waitForIdle()
        assertEquals("9.9.9", installed); assertEquals(1, done)
    }

    @Test fun playlistOffersSavingAllAndDeletingItsSongs() {
        var l = com.ohadsam.osmusic.core.library.Library().add(Track("aaaaaaaaaaa", "One", "A", 100), 0).add(Track("bbbbbbbbbbb", "Two", "B", 100), 0)
        l = com.ohadsam.osmusic.core.playlist.Playlists.create(l, "p1", "Mine", listOf("aaaaaaaaaaa", "bbbbbbbbbbb"), 0)
        var saved = 0; var withSongs = 0
        rule.setContent { com.ohadsam.osmusic.ui.PlaylistScreen(l, l.playlist("p1")!!, null, Selection(), {}, com.ohadsam.osmusic.ui.PlaylistActions(onDownloadAll = { saved++ }, onDeleteWithSongs = { withSongs++ })) }
        val click = androidx.compose.ui.semantics.SemanticsActions.OnClick
        rule.onNodeWithText("⬇ Save all 2 missing songs to the phone").performSemanticsAction(click); assertEquals(1, saved)
        rule.onNodeWithContentDescription("Playlist actions").performSemanticsAction(click)
        rule.onNodeWithText("Delete playlist").performSemanticsAction(click)
        rule.onNodeWithText("Delete the list only").assertExists()
        rule.onNodeWithText("Delete the list and those 2 songs").performSemanticsAction(click); assertEquals(1, withSongs)
    }

    @Test fun nowPlayingAndContinueCanBeClosedWithAnX() {
        var stopped = 0; var cleared = 0; var history = 0
        val click = androidx.compose.ui.semantics.SemanticsActions.OnClick
        rule.setContent {
            androidx.compose.foundation.layout.Column {
                com.ohadsam.osmusic.ui.MiniPlayer(com.ohadsam.osmusic.player.PlayerUi(), onToggle = {}, onStop = { stopped++ })
                com.ohadsam.osmusic.ui.HomeScreen(null, {}, resumeLabel = "Song", onClearResume = { cleared++ }, onClearHistory = { history++ })
            }
        }
        rule.onNodeWithContentDescription("Stop and close the player").performSemanticsAction(click); assertEquals(1, stopped)
        rule.onNodeWithContentDescription("Remove the Continue card").performSemanticsAction(click); assertEquals(1, cleared)
        rule.onNodeWithContentDescription("Clear history").performSemanticsAction(click)
        rule.onNodeWithText("Clear everything you played and searched?").assertExists()
        rule.onNodeWithText("Clear history").performSemanticsAction(click); assertEquals(1, history)
    }

    @Test fun searchShowsTheYearAndAMoreResultsButton() {
        var more = 0; var first = false
        val ms = java.time.LocalDate.of(2019, 5, 3).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
        rule.setContent {
            com.ohadsam.osmusic.ui.YouTubeScreen("q", {}, listOf(Track("aaaaaaaaaaa", "Old song", "Band", 100, uploadedMs = ms)), false, null, com.ohadsam.osmusic.player.PlayerUi(), emptySet(),
                com.ohadsam.osmusic.core.youtube.SearchSort.RELEVANCE, {}, "", {}, {}, { _, _ -> }, {}, {}, videosFirst = first, onVideosFirst = { first = it }, canMore = true, onMore = { more++ })
        }
        rule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("2019", substring = true)) // the search options are the first item of the list, so the rows may be below
        rule.onNodeWithText("2019", substring = true).assertExists()
        val click = androidx.compose.ui.semantics.SemanticsActions.OnClick
        rule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("Show more results")) // the last row of the list
        rule.onNodeWithText("Show more results").performSemanticsAction(click); rule.onNodeWithText("Show more results").performSemanticsAction(click); assertEquals(2, more) // the button stays after a press
        rule.onNodeWithText("🎬 Videos").performSemanticsAction(click); assertEquals(true, first)
    }

    @Test fun searchRowHasAQuickAddToQueueWhileSomethingPlays() {
        var queued = ""
        rule.setContent {
            com.ohadsam.osmusic.ui.YouTubeScreen("q", {}, listOf(Track("aaaaaaaaaaa", "Row song", "Band", 100)), false, null, com.ohadsam.osmusic.player.PlayerUi(), emptySet(),
                com.ohadsam.osmusic.core.youtube.SearchSort.RELEVANCE, {}, "", {}, {}, { _, _ -> }, {}, {}, canQueue = true, onQueue = { queued = it.title })
        }
        rule.onNode(androidx.compose.ui.test.hasScrollAction()).performScrollToNode(androidx.compose.ui.test.hasText("Row song"))
        rule.onNodeWithContentDescription("Add to queue").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals("Row song", queued)
    }

    @Test fun nextListsRowAddsAPlaylistToTheQueue() {
        var added = ""
        rule.setContent { com.ohadsam.osmusic.ui.NextListsRow(listOf(com.ohadsam.osmusic.core.queue.NextLists.Pick("p1", "Road trip", listOf("a", "b")))) { added = it.id } }
        rule.onNodeWithText("Keep the music going").assertExists()
        rule.onNodeWithText("Road trip", substring = true).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals("p1", added)
    }

    @Test fun autoNextSwitchTogglesAndShowsItsState() {
        var on by mutableStateOf(false)
        rule.setContent { com.ohadsam.osmusic.ui.AutoNextChip(on) { on = it } }
        val chip = rule.onNodeWithText("Pick the next song for me", substring = true)
        chip.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); assertTrue(on)
        chip.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); assertTrue(!on)
    }

    @Test fun pastedLinkShowsOneSongWithPlayQueueAndYearFilter() {
        var played = 0; var queued = 0; var year = 0; var pasted = 0; var minViews = 0L; var popular = false
        val click = androidx.compose.ui.semantics.SemanticsActions.OnClick
        fun ms(y: Int) = java.time.LocalDate.of(y, 6, 1).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
        val one = Track("aaaaaaaaaaa", "Linked song", "Band", 100, uploadedMs = ms(2019))
        val many = listOf(one, Track("bbbbbbbbbbb", "Other", "Band", 100, uploadedMs = ms(2021)))
        var res by mutableStateOf(listOf(one)); var q by mutableStateOf("https://youtu.be/aaaaaaaaaaa")
        rule.setContent {
            com.ohadsam.osmusic.ui.YouTubeScreen(q, {}, res, false, null, com.ohadsam.osmusic.player.PlayerUi(), emptySet(), com.ohadsam.osmusic.core.youtube.SearchSort.RELEVANCE, {}, "", {}, {}, { _, _ -> played++ }, {}, {},
                year = year, onYear = { year = it }, minViews = minViews, onMinViews = { minViews = it }, popularFirst = popular, onPopularFirst = { popular = it }, onPasteLink = { pasted++ }, onQueue = { queued++ })
        }
        rule.onNodeWithText("Linked song").assertExists()
        rule.onNodeWithText("▶ Play now").performSemanticsAction(click); assertEquals(1, played)
        rule.onNodeWithText("➕ Add to queue").performSemanticsAction(click); assertEquals(1, queued)
        rule.onNodeWithText("📋 Paste a YouTube link").performSemanticsAction(click); assertEquals(1, pasted)
        q = "songs"; res = many; rule.waitForIdle()
        rule.onNodeWithText("2021").performSemanticsAction(click); assertEquals(2021, year)
        rule.onNodeWithText("1M+").performSemanticsAction(click); assertEquals(1_000_000L, minViews)
        rule.onNodeWithText("🔥 Most popular first").performSemanticsAction(click); assertTrue(popular)
    }

    @Test fun selectionBarSelectsAndClearsAll() {
        val ids = listOf("a", "b", "c")
        var sel by mutableStateOf(Selection().start("a"))
        rule.setContent { SelectionBar(sel, ids, listOf("x" to "Do it"), { sel = it }) {} }
        rule.onNodeWithText("1 selected").assertExists()
        rule.onNodeWithText("Select all").performClick()
        rule.onNodeWithText("3 selected").assertExists()
        rule.onNodeWithText("Select all").assertIsNotEnabled()
        rule.onNodeWithText("Clear all").performClick()
        assertEquals(0, sel.count); assertTrue(sel.active)
        rule.onNodeWithContentDescription("Finish selecting").performClick()
        assertTrue(!sel.active)
    }

    @Test fun selectionActionOnlyWhenSomethingIsTicked() {
        var did = 0
        var sel by mutableStateOf(Selection().start("a").clearAll())
        rule.setContent { SelectionBar(sel, listOf("a"), listOf("x" to "Do it"), { sel = it }) { did++ } }
        rule.onNodeWithText("Do it").performClick(); assertEquals(0, did)
        sel = sel.toggle("a"); rule.waitForIdle()
        rule.onNodeWithText("Do it").performClick(); assertEquals(1, did)
    }

    @Test fun breadcrumbJumpsBackButNotOnTheLastOne() {
        val taps = ArrayList<Int>()
        rule.setContent { CrumbBar(listOf("Home", "Songs", "Versions"), { taps += it }) }
        rule.onNodeWithText("Songs").performClick(); rule.onNodeWithText("Home").performClick(); rule.onNodeWithText("Versions").performClick()
        assertEquals(listOf(1, 0), taps)
    }

    @Test fun historyChipsPickAndRemove() {
        var picked = ""; var removed = ""
        val recent = listOf(SearchEntry("queen", 2, 1, "yt"), SearchEntry("hanoch", 1, 1, "yt"))
        rule.setContent { HistoryBlock(recent, emptyList(), { picked = it }, { removed = it }, {}) }
        rule.onNodeWithText("queen").performClick(); assertEquals("queen", picked)
        rule.onAllNodesWithContentDescription("Remove this search", useUnmergedTree = true)[0].performClick(); assertEquals("queen", removed)
    }

    @Test fun nameDialogNeedsAName() {
        var got = ""; var closed = 0
        rule.setContent { NameDialog("New", "Name", "", "Create", { got = it }, { closed++ }) }
        rule.onNodeWithText("Create").performClick(); assertEquals("", got); assertEquals(0, closed)
        rule.onNodeWithText("Name").performTextInput("Road trip")
        rule.onNodeWithText("Create").performClick(); assertEquals("Road trip", got); assertEquals(1, closed)
    }

    @Test fun songMenuShowsEverydayActionsFirstAndTheRestOnRequest() {
        rule.setContent { com.ohadsam.osmusic.ui.TrackMenuDialog(Track("aaaaaaaaaaa", "Menu song", "Band", 100), false, emptyList(), {}, {}, {}, {}, {}, {}, {}) }
        rule.onNodeWithText("Add to queue", substring = true).assertExists()
        rule.onNodeWithText("Other versions of this song").assertDoesNotExist()
        rule.onNodeWithText("More options", substring = true).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithText("Other versions of this song").assertExists()
        rule.onNodeWithText("Fewer options", substring = true).assertExists()
    }

    @Test fun confirmDialogIsAnsweredWithCancel() {
        var ok = 0; var closed = 0
        rule.setContent { com.ohadsam.osmusic.ui.ConfirmDialog("Sure?", "Yes", { ok++ }, { closed++ }) }
        rule.onNodeWithText("Cancel").performClick(); assertEquals(0, ok); assertEquals(1, closed)
    }

    @Test fun storageCleanupNeverDeletesEverythingWithoutAsking() {
        val l = Cleanup.markSaved(Library().add(Track("aaaaaaaaaaa", "Old song", "A", 200), 0), "aaaaaaaaaaa", "file:///x", 4_000_000, 0)
        var del = ""; var arch = ""; var all = ""
        rule.setContent { StorageScreen(l, 100 * Cleanup.DAY, emptyMap(), StorageActions(onDeleteFile = { del = it }, onArchive = { arch = it }, onDeleteAll = { all = it })) }
        rule.onNodeWithText("Never played", substring = true).assertExists()
        rule.onNodeWithText("Delete the file only").performScrollTo().performClick(); assertEquals("aaaaaaaaaaa", del)
        rule.onNodeWithText("Move to the archive").performScrollTo().performClick(); assertEquals("aaaaaaaaaaa", arch)
        rule.onNodeWithText("Delete everything").performScrollTo().performClick()
        assertEquals("", all)
        rule.onNodeWithText("Delete the song completely", substring = true).assertExists()
    }

    @Test fun smartSearchHomeNeedsATopicAndOffersReadyMadeOnes() {
        var wizard = 0
        rule.setContent { com.ohadsam.osmusic.ui.SmartScreen(false, false, { _, _ -> }, emptyList(), { _, _ -> }, { _, _ -> }, { wizard++ }, {}) }
        rule.onNodeWithText("Find the best songs").assertIsNotEnabled()
        rule.onNodeWithText("Hanukkah").assertExists()
        rule.onNodeWithText("Playlist wizard").performClick(); assertEquals(1, wizard)
        rule.onNodeWithText("A subject, an artist or a band").performTextInput("Purim")
        rule.onNodeWithText("Find the best songs").assertIsEnabled()
    }

    @Test fun wizardBuildNeedsASubjectOrArtist() {
        rule.setContent { com.ohadsam.osmusic.ui.SmartScreen(false, true, { _, _ -> }, emptyList(), { _, _ -> }, { _, _ -> }, {}, {}) }
        rule.onNodeWithText("Build the playlist").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Artist or band (optional)").performTextInput("Queen")
        rule.onNodeWithText("Build the playlist").performScrollTo().assertIsEnabled()
    }

    @Test fun bedtimeDialogReturnsTheChosenPlan() {
        var got: com.ohadsam.osmusic.core.sleep.SleepPlan? = null
        rule.setContent { com.ohadsam.osmusic.ui.BedtimeDialog(com.ohadsam.osmusic.core.sleep.SleepPlan(30, 10, 0, true), false, { got = it }, {}, {}) }
        rule.onNodeWithText("The volume eases down over 10 min to Silence, and the music stops after 30 min.").assertExists()
        rule.onNodeWithText("60 min").performScrollTo().performClick()
        rule.onNodeWithText("25%").performScrollTo().performClick()
        rule.onNodeWithText("Keep playing quietly").performScrollTo().performClick()
        rule.onNodeWithText("Start").performClick()
        assertEquals(com.ohadsam.osmusic.core.sleep.SleepPlan(60, 10, 25, false), got)
    }

    @Test fun scheduleDialogSavesTheChosenPlay() {
        var saved: List<com.ohadsam.osmusic.core.schedule.Schedule> = emptyList()
        val sources = listOf(com.ohadsam.osmusic.ui.ScheduleSource("radio:a", "Station A"), com.ohadsam.osmusic.ui.ScheduleSource("mix:fav", "Favorites mix"))
        rule.setContent { com.ohadsam.osmusic.ui.ScheduleScreen(saved, sources, java.util.Locale.ENGLISH, com.ohadsam.osmusic.ui.ScheduleActions(onChange = { l, _ -> saved = l })) }
        rule.onNodeWithText("New schedule", substring = true).performClick()
        rule.onNodeWithText("Favorites mix").performScrollTo().performClick()
        rule.onNodeWithText("5 min").performScrollTo().performClick()
        rule.onNodeWithText("Save").performClick()
        assertEquals(1, saved.size)
        assertEquals("mix:fav", saved[0].source); assertEquals(5, saved[0].fadeInMin)
    }

    @Test fun restoreDialogShowsWhatIsInTheBackup() {
        var ok = false
        rule.setContent { com.ohadsam.osmusic.ui.RestoreDialog(com.ohadsam.osmusic.core.backup.BackupSummary(12, 3, 2, 1, 4), "1 Jan 2027", { ok = true }, {}) }
        rule.onNodeWithText("Backup from 1 Jan 2027: 12 songs, 3 playlists, 1 schedules.").assertExists()
        rule.onNodeWithText("Restore").performClick()
        assertEquals(true, ok)
    }

    @Test fun drivingModeButtonsWork() {
        var toggles = 0; var vol = -1f; var exited = false
        rule.setContent { com.ohadsam.osmusic.ui.DrivingScreen(com.ohadsam.osmusic.player.PlayerUi("yt:aaaaaaaaaaa", "Song", "", com.ohadsam.osmusic.player.PlayState.PLAYING, artist = "Artist", hasNext = true), 0.5f, com.ohadsam.osmusic.ui.PlayerActions(toggle = { toggles++ }, volume = { vol = it }), { exited = true }) }
        rule.onNodeWithText("Song").assertExists()
        rule.onNodeWithContentDescription("Pause").performClick(); assertEquals(1, toggles)
        rule.onNodeWithText("+  Louder").performClick(); assertEquals(true, kotlin.math.abs(vol - 0.65f) < 0.001f)
        rule.onNodeWithText("‹ Exit").performClick(); assertEquals(true, exited)
    }

    @Test fun drivingModeExtraButtonsAndSwitchesWork() {
        var back = 0; var fwd = 0; var shuf = 0; var save = 0; var awake = true; var dim = false
        rule.setContent { com.ohadsam.osmusic.ui.DrivingScreen(com.ohadsam.osmusic.player.PlayerUi("yt:aaaaaaaaaaa", "Song", "", com.ohadsam.osmusic.player.PlayState.PLAYING, artist = "Artist", hasNext = true), 0.5f,
            com.ohadsam.osmusic.ui.PlayerActions(back10 = { back++ }, forward30 = { fwd++ }, shuffle = { shuf++ }, save = { save++ }), {}, awake = awake, onAwake = { awake = it }, dim = dim, onDim = { dim = it }) }
        rule.onNodeWithText("⏪ 10").performClick(); rule.onNodeWithText("30 ⏩").performClick(); rule.onNodeWithContentDescription("Shuffle").performClick(); rule.onNodeWithContentDescription("Save to my library").performClick()
        assertEquals(listOf(1, 1, 1, 1), listOf(back, fwd, shuf, save))
        rule.onNodeWithContentDescription("Keep the screen on").performClick(); rule.onNodeWithContentDescription("Dim the screen").performClick()
        assertEquals(false, awake); assertEquals(true, dim)
    }

    @Test fun queueCanBeSavedAsAPlaylist() {
        var saved: String? = null
        rule.setContent { com.ohadsam.osmusic.ui.QueueDialog(com.ohadsam.osmusic.ui.PlayerActions(queue = { listOf(com.ohadsam.osmusic.player.PlayerController.QueueItem(0, "One", true, "yt:aaaaaaaaaaa")) }, queueSave = { saved = it }), {}) }
        rule.onNodeWithText("💾 Save the queue as a playlist").performClick()
        rule.onNodeWithText("Create").performClick()
        assertEquals("My queue", saved)
    }

    @Test fun globalSearchOffersYouTubeForWhatWasTyped() {
        var asked: String? = null
        rule.setContent { com.ohadsam.osmusic.ui.GlobalSearchScreen("queen", {}, emptyList(), emptyList(), {}, {}, onYouTube = { asked = it }) }
        rule.onNodeWithText("🔎 Search YouTube for “queen”").performClick()
        assertEquals("queen", asked)
    }

    @Test fun singAlongShowsTheCurrentLineBigAndOffersKaraokeWithoutLyrics() {
        val lines = listOf(com.ohadsam.osmusic.core.lyrics.LrcLine(0, "first line"), com.ohadsam.osmusic.core.lyrics.LrcLine(5000, "second line"))
        rule.setContent { com.ohadsam.osmusic.ui.SingAlongScreen("Song", "Artist", true, false, lines, 6000, {}, {}, {}) }
        rule.onNodeWithText("second line").assertExists()
    }

    @Test fun singAlongWithoutLyricsFindsKaraoke() {
        var asked = 0
        rule.setContent { com.ohadsam.osmusic.ui.SingAlongScreen("Song", "Artist", true, false, emptyList(), 0, {}, { asked++ }, {}) }
        rule.onNodeWithText("🎤 Find a karaoke version").performClick(); assertEquals(1, asked)
    }

    @Test fun easyHomeShowsSixBigButtonsAndHidesTheRest() {
        rule.setContent { com.ohadsam.osmusic.ui.HomeScreen(null, {}, easy = true) }
        rule.onNodeWithText("Driving").assertExists(); rule.onNodeWithText("Suggestions").assertExists()
        rule.onNodeWithText("Scheduled plays").assertDoesNotExist()
    }

    @Test fun aSuggestionCanBeSentAwayWithOneTapAndAMixLinkIsOpened() {
        val card = com.ohadsam.osmusic.core.suggest.FeedCard("t:x", com.ohadsam.osmusic.core.suggest.FeedKind.PLAYLIST, "x", "Rock", listOf("rock"))
        var gone: String? = null; var opened: String? = null
        rule.setContent { com.ohadsam.osmusic.ui.SuggestFeedScreen(listOf(card), false, emptyList(), {}, {}, { _, _ -> }, { _, _ -> }, {}, find = { _, _ -> listOf(Track("aaaaaaaaaaa", "One", "A", 100)) },
            onDismiss = { gone = it.id }, onMixLink = { opened = it }, clip = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDdQw4w9WgXcQ") }
        rule.waitForIdle()
        rule.onNodeWithText("✕ Not for me", substring = true).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals("t:x", gone)
        rule.onNodeWithText("Use the link I copied").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDdQw4w9WgXcQ", opened)
    }

    @Test fun aReadMixCanBeTickedAndMadeIntoAPlaylist() {
        val tr = listOf(Track("aaaaaaaaaaa", "One", "A", 100), Track("bbbbbbbbbbb", "Two", "B", 100))
        var made: Pair<String, List<Track>>? = null
        rule.setContent { com.ohadsam.osmusic.ui.MixImportScreen(com.ohadsam.osmusic.ui.MixState.Ready("My mix", tr), { _, _ -> }, { n, l -> made = n to l }, {}, {}) }
        rule.waitForIdle()
        rule.onNodeWithText("2 of 2 chosen").assertExists()
        rule.onNodeWithContentDescription("One").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithText("💾 Make a playlist (1)").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals("My mix", made?.first); assertEquals(listOf("bbbbbbbbbbb"), made?.second?.map { it.id })
    }

    @Test fun suggestionCanBeReviewedChosenAndExtended() {
        val songs = listOf(Track("aaaaaaaaaaa", "One", "A", 100), Track("bbbbbbbbbbb", "Two", "B", 100))
        var added: List<Track>? = null; var asked = 0
        val card = com.ohadsam.osmusic.core.suggest.FeedCard("t:x", com.ohadsam.osmusic.core.suggest.FeedKind.PLAYLIST, "x", "Rock", listOf("rock"))
        rule.setContent { com.ohadsam.osmusic.ui.SuggestFeedScreen(listOf(card), false, listOf(com.ohadsam.osmusic.core.playlist.Playlist("p1", "Mine", emptyList())), {}, {}, { _, l -> added = l }, { _, _ -> }, {},
            find = { _, _ -> asked++; if (asked == 1) songs else listOf(Track("ccccccccccc", "Three", "C", 100)) }) }
        rule.waitForIdle()
        rule.onNodeWithText("👁 View and choose songs").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithText("2 of 2 chosen").assertExists()
        rule.onNodeWithText("▾ Hide the buttons (more room for songs)").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithText("Add 2 chosen to a playlist").assertDoesNotExist()
        rule.onNodeWithText("▴ Show the buttons (2 chosen)").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithText("Add 2 chosen to a playlist").assertExists()
        rule.onNodeWithContentDescription("One").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)          // untick one
        rule.onNodeWithText("1 of 2 chosen").assertExists()
        rule.onNodeWithText("✨ Find more songs in the same style").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick); rule.waitForIdle()
        rule.onNodeWithText("2 of 3 chosen").assertExists()               // the new song arrives ticked
        rule.onNodeWithText("Add 2 chosen to a playlist").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        rule.onNodeWithText("🎵 Mine (0)").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        assertEquals(listOf("Two", "Three"), added?.map { it.title })
    }

    @Test fun bedtimeCancelOnlyWhenRunning() {
        rule.setContent { com.ohadsam.osmusic.ui.BedtimeDialog(com.ohadsam.osmusic.core.sleep.SleepPlan(), false, {}, {}, {}) }
        rule.onNodeWithText("Cancel timer").assertDoesNotExist()
    }

    @Test fun quickVolumeMutesAndRestores() {
        var v by mutableStateOf(0.8f)
        rule.setContent { com.ohadsam.osmusic.ui.QuickVolume(v) { v = it } }
        rule.onNodeWithText("🔇 Mute").performClick(); assertEquals(0f, v)
        rule.onNodeWithText("🔇 Unmute").performClick(); assertEquals(0.8f, v)
        rule.onNodeWithText("50%").performClick(); assertEquals(0.5f, v)
    }

    @Test fun searchBoxShowsAnXOnlyWithTextAndClearsIt() {
        var text by mutableStateOf("")
        rule.setContent { SearchTextField(text, { text = it }, "Search", onVoice = { text = it }) }
        rule.onAllNodesWithContentDescription("Clear the text").assertCountEquals(0)
        rule.onNodeWithText("Search").performTextInput("abc")
        rule.onNodeWithContentDescription("Clear the text").performClick()
        assertEquals("", text)
        rule.onNodeWithContentDescription("Say the song name").assertExists()
    }
}
