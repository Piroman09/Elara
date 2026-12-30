package com.piroman.elara.ui.data

import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.playlist.Playlist
import com.piroman.elara.data.repository.MusicRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElaraDerivationsTest {

    private fun t(
        id: String,
        artist: String = "Artist",
        album: String = "Album",
        title: String = id
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumArt = "",
        audioUrl = "",
        duration = 180
    )

    private fun playlist(id: String, name: String, tracks: List<Track>) =
        Playlist(id = id, name = name, tracks = tracks)

    @Test
    fun libraryPoolDedupesAndOrders() {
        val liked = listOf(t("1", "Beta"), t("2", ""), t("3", "alpha"))
        val downloaded = listOf(
            DownloadManager.Entry(t("3", "alpha"), "/p"),
            DownloadManager.Entry(t("4", "Alpha"), "/p")
        )
        val playlists = listOf(playlist("p", "P", listOf(t("5", "beta"), t("2", ""))))

        val data = ElaraDerivations.libraryData(liked, downloaded, playlists)

        assertEquals(listOf("1", "2", "3", "4", "5"), data.songs.map { it.id })
        assertEquals(listOf("alpha", "Beta", "Unknown artist"), data.artists.map { it.name })
        val unknown = data.artists.last()
        assertEquals(listOf("2"), unknown.tracks.map { it.id })
    }

    @Test
    fun albumsUseSinglesFallbackAndGroup() {
        val liked = listOf(
            t("1", album = ""),
            t("2", album = "Night"),
            t("3", album = "night "),
            t("4", album = "Day")
        )

        val data = ElaraDerivations.libraryData(liked, emptyList(), emptyList())

        assertEquals(listOf("Day", "Night", "Singles"), data.albums.map { it.title })
        val night = data.albums.first { it.title == "Night" }
        assertEquals(listOf("2", "3"), night.tracks.map { it.id })
        assertEquals("Artist", night.artist)
    }

    @Test
    fun libraryAlbumTracksResolveWholeMergedAndSinglesGroups() {
        val pool = listOf(
            t("1", artist = "Alpha", album = "Night"),
            t("2", artist = "Beta", album = "night "),
            t("3", artist = "Gamma", album = ""),
            t("4", artist = "Delta", album = "   ")
        )
        val albums = ElaraDerivations.libraryData(pool, emptyList(), emptyList()).albums
        val night = albums.first { it.title == "Night" }
        val singles = albums.first { it.title == "Singles" }

        assertEquals(listOf("1", "2"), night.tracks.map { it.id })
        assertEquals(listOf("3", "4"), singles.tracks.map { it.id })
        assertEquals(
            listOf("1", "2"),
            ElaraDerivations.libraryAlbumTracks(pool, night.title, night.artist, "1").map { it.id }
        )
        assertEquals(
            listOf("3", "4"),
            ElaraDerivations.libraryAlbumTracks(pool, singles.title, singles.artist, "3").map { it.id }
        )
        // Fallback by title/artist when a seed vanished; blank-title group included.
        assertEquals(
            listOf("1", "2"),
            ElaraDerivations.libraryAlbumTracks(pool, " night ", "Alpha", null).map { it.id }
        )
        assertEquals(
            listOf("3", "4"),
            ElaraDerivations.libraryAlbumTracks(pool, "Singles", "Gamma", "missing").map { it.id }
        )
    }

    @Test
    fun recentlyAddedIsDownloadsThenReversedLikes() {
        val downloaded = listOf(
            DownloadManager.Entry(t("3"), "/3"),
            DownloadManager.Entry(t("4"), "/4")
        )
        val liked = listOf(t("1"), t("2"), t("3"))

        val recent = ElaraDerivations.recentlyAddedTracks(downloaded, liked)

        assertEquals(listOf("3", "4", "2", "1"), recent.map { it.id })
    }

    @Test
    fun homeFallsBackToQuickPicks() {
        val a = t("a")
        val b = t("b")

        val fallback = ElaraDerivations.homeRecent(emptyList(), listOf(a))
        assertEquals("Quick Picks", fallback.title)
        assertEquals(HomeRecentSource.QUICK_PICKS, fallback.source)
        assertEquals(listOf(a), fallback.tracks)

        val recent = ElaraDerivations.homeRecent(listOf(b), listOf(a))
        assertEquals("Recently Played", recent.title)
        assertEquals(HomeRecentSource.PLAYED, recent.source)
        assertEquals(listOf(b), recent.tracks)
    }

    @Test
    fun artistPoolPrefersOrderAndDedupes() {
        val a = t("a", artist = "X")
        val b = t("b", artist = "X")
        val seed = t("seed", artist = "X")

        val pool = ElaraDerivations.artistPool(
            mostPlayed = listOf(a),
            liked = listOf(a, b),
            downloaded = listOf(DownloadManager.Entry(a, "/p")),
            seed = seed
        )

        assertEquals(listOf("a", "b", "seed"), pool.map { it.id })

        val seedOnly = ElaraDerivations.artistPool(seed = t("s", artist = "Y"))
        assertTrue(seedOnly.any { it.id == "s" })
    }

    @Test
    fun albumCardPicksLargestTieEarliest() {
        val tracks = listOf(
            t("1", artist = "A", album = "One"),
            t("2", artist = "A", album = "One"),
            t("3", artist = "A", album = "Two"),
            t("4", artist = "A", album = "Two"),
            t("5", artist = "A", album = "")
        )

        val card = ElaraDerivations.albumCard(tracks, " a ")
        assertEquals("One", card?.title)
        assertEquals(listOf("1", "2"), card?.tracks?.map { it.id })
        assertNull(ElaraDerivations.albumCard(listOf(t("6", artist = "A", album = "")), "A"))
        assertEquals(listOf("1", "2"), ElaraDerivations.albumTracks(tracks, " a ", " ONE ").map { it.id })
        assertEquals(listOf("1", "2", "3", "4", "5"), ElaraDerivations.artistTracks(tracks, " a ").map { it.id })
    }

    @Test
    fun savedBrowseTitleMatchesTrimmedCaseInsensitive() {
        val playlists = listOf(playlist("p", "night drive", emptyList()))
        assertTrue(ElaraDerivations.isSavedBrowseTitle(" Night Drive ", playlists))
        assertFalse(ElaraDerivations.isSavedBrowseTitle("   ", playlists))
        assertFalse(ElaraDerivations.isSavedBrowseTitle("Other", playlists))
    }

    @Test
    fun routeLabelsRoundTripSpecialCharacters() {
        val input = "AC/DC & Co? 100% #1 🌙"
        val encoded = ElaraDerivations.encodeRouteLabel(input)

        for (c in charArrayOf('/', '?', '#', '&', '=', '+')) {
            assertFalse("encoded must not contain $c: $encoded", encoded.contains(c))
        }
        assertEquals(input, ElaraDerivations.decodeRouteLabel(encoded))
        assertEquals("", ElaraDerivations.decodeRouteLabel("not valid base64!!"))
    }

    @Test
    fun downloadActionUiCoversStateMatrix() {
        val track = t("1")

        val idle = ElaraDerivations.downloadActionUi(null)
        assertEquals(DownloadActionKind.DOWNLOAD, idle.kind)
        assertEquals("Download", idle.label)
        assertNull(idle.fraction)

        val active = ElaraDerivations.downloadActionUi(DownloadManager.State.Downloading(0.43f, track))
        assertEquals(DownloadActionKind.DOWNLOADING, active.kind)
        assertEquals("Downloading · 43%", active.label)
        assertEquals(0.43f, active.fraction!!, 0.0001f)
        assertFalse(active.indeterminate)

        val unknown = ElaraDerivations.downloadActionUi(DownloadManager.State.Downloading(-1f, track))
        assertEquals(DownloadActionKind.DOWNLOADING, unknown.kind)
        assertEquals("Downloading", unknown.label)
        assertNull(unknown.fraction)
        assertTrue(unknown.indeterminate)

        val nan = ElaraDerivations.downloadActionUi(DownloadManager.State.Downloading(Float.NaN, track))
        assertEquals("Downloading", nan.label)
        assertNull(nan.fraction)
        assertTrue(nan.indeterminate)

        val failed = ElaraDerivations.downloadActionUi(DownloadManager.State.Error("boom"))
        assertEquals(DownloadActionKind.RETRY, failed.kind)
        assertEquals("Download failed · Retry", failed.label)
        assertNull(failed.fraction)

        val done = ElaraDerivations.downloadActionUi(DownloadManager.State.Done)
        assertEquals(DownloadActionKind.REMOVE, done.kind)
        assertEquals("Remove download", done.label)
        assertNull(done.fraction)
    }

    @Test
    fun blankArtistAndAlbumNormalize() {
        assertEquals("Unknown artist", ElaraDerivations.normalizeArtistName(null))
        assertEquals("Unknown artist", ElaraDerivations.normalizeArtistName("   "))
        assertEquals("Artist", ElaraDerivations.normalizeArtistName(" Artist "))
        assertEquals("Singles", ElaraDerivations.normalizeAlbumTitle(""))
        assertEquals("Album", ElaraDerivations.normalizeAlbumTitle(" Album "))
        assertEquals("Featured playlist", ElaraDerivations.browseKindLabel(MusicRepository.BrowseTile.Kind.PLAYLIST))
        assertEquals("Featured album", ElaraDerivations.browseKindLabel(MusicRepository.BrowseTile.Kind.ALBUM))
    }
}
