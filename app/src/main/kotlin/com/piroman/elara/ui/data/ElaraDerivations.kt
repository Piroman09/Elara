package com.piroman.elara.ui.data

import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.playlist.Playlist
import com.piroman.elara.data.repository.MusicRepository
import java.util.Base64
import java.util.Locale

/** One artist group derived from the Library pool. */
internal data class LibraryArtist(val name: String, val tracks: List<Track>)

/** One album group derived from the Library pool. */
internal data class LibraryAlbum(val title: String, val artist: String, val tracks: List<Track>)

/** Everything the Library screen renders, derived once from existing flows. */
internal data class LibraryData(
    val songs: List<Track>,
    val artists: List<LibraryArtist>,
    val albums: List<LibraryAlbum>
)

/** The representative album card on an Artist screen. */
internal data class AlbumCard(val title: String, val tracks: List<Track>)

internal enum class HomeRecentSource { PLAYED, QUICK_PICKS }

internal data class HomeRecent(
    val title: String,
    val tracks: List<Track>,
    val source: HomeRecentSource
)

internal enum class DownloadActionKind { DOWNLOAD, DOWNLOADING, RETRY, REMOVE }

internal data class DownloadActionUi(
    val kind: DownloadActionKind,
    val label: String,
    val fraction: Float?,
    val indeterminate: Boolean
)

/**
 * Pure UI-only derivations (spec §7). No Android, network, or persistence
 * dependencies so these rules are unit-testable.
 */
internal object ElaraDerivations {

    private const val UNKNOWN_ARTIST = "Unknown artist"
    private const val SINGLES = "Singles"

    fun libraryData(
        liked: List<Track>,
        downloaded: List<DownloadManager.Entry>,
        playlists: List<Playlist>
    ): LibraryData {
        val songs = (liked + downloaded.map { it.track } + playlists.flatMap { it.tracks })
            .distinctBy { it.id }

        val artistGroups = LinkedHashMap<String, MutableList<Track>>()
        for (track in songs) {
            val raw = track.artist.orEmpty().trim()
            val key = if (raw.isEmpty()) UNKNOWN_ARTIST.lowercase(Locale.ROOT) else raw.lowercase(Locale.ROOT)
            artistGroups.getOrPut(key) { mutableListOf() }.add(track)
        }
        val artists = artistGroups
            .map { (key, tracks) ->
                val display = if (key == UNKNOWN_ARTIST.lowercase(Locale.ROOT)) {
                    UNKNOWN_ARTIST
                } else {
                    tracks.first().artist.orEmpty().trim()
                }
                LibraryArtist(name = display, tracks = tracks)
            }
            .sortedBy { it.name.lowercase(Locale.ROOT) }

        return LibraryData(songs = songs, artists = artists, albums = albumGroups(songs))
    }

    private fun albumGroups(pool: List<Track>): List<LibraryAlbum> {
        val groups = LinkedHashMap<String, MutableList<Track>>()
        for (track in pool) {
            val raw = track.album.orEmpty().trim()
            val key = raw.lowercase(Locale.ROOT)
            groups.getOrPut(key) { mutableListOf() }.add(track)
        }
        return groups
            .map { (key, tracks) ->
                val display = if (key.isEmpty()) SINGLES else tracks.first().album.orEmpty().trim()
                LibraryAlbum(
                    title = display,
                    artist = normalizeArtistName(tracks.first().artist),
                    tracks = tracks
                )
            }
            .sortedBy { it.title.lowercase(Locale.ROOT) }
    }

    fun recentlyAddedTracks(
        downloaded: List<DownloadManager.Entry>,
        liked: List<Track>
    ): List<Track> =
        (downloaded.map { it.track } + liked.reversed()).distinctBy { it.id }

    fun homeRecent(recentlyPlayed: List<Track>, trending: List<Track>): HomeRecent =
        if (recentlyPlayed.isNotEmpty()) {
            HomeRecent("Recently Played", recentlyPlayed, HomeRecentSource.PLAYED)
        } else {
            HomeRecent("Quick Picks", trending, HomeRecentSource.QUICK_PICKS)
        }

    fun artistPool(
        mostPlayed: List<Track> = emptyList(),
        recentlyPlayed: List<Track> = emptyList(),
        liked: List<Track> = emptyList(),
        downloaded: List<DownloadManager.Entry> = emptyList(),
        playlists: List<Playlist> = emptyList(),
        trending: List<Track> = emptyList(),
        newSongs: List<Track> = emptyList(),
        youTubeTop: List<Track> = emptyList(),
        youTubeHipHop: List<Track> = emptyList(),
        searchResults: List<Track> = emptyList(),
        currentTrack: Track? = null,
        queue: List<Track> = emptyList(),
        seed: Track? = null
    ): List<Track> {
        // Spec §7.2 order: mostPlayed leads, then history/likes/downloads/
        // playlists/discovery, then the active queue; seed is appended if absent.
        val base = mostPlayed +
            recentlyPlayed +
            liked +
            downloaded.map { it.track } +
            playlists.flatMap { it.tracks } +
            trending +
            newSongs +
            youTubeTop +
            youTubeHipHop +
            searchResults +
            listOfNotNull(currentTrack) +
            queue
        return indexTrack(base.distinctBy { it.id }, seed)
    }

    fun artistTracks(pool: List<Track>, artistName: String): List<Track> {
        val target = normalizeArtistName(artistName)
        return pool.filter { normalizeArtistName(it.artist).equals(target, ignoreCase = true) }
    }

    fun albumCard(pool: List<Track>, artistName: String): AlbumCard? {
        val groups = LinkedHashMap<String, MutableList<Track>>()
        for (track in artistTracks(pool, artistName)) {
            val raw = track.album.orEmpty().trim()
            if (raw.isEmpty()) continue
            groups.getOrPut(raw.lowercase(Locale.ROOT)) { mutableListOf() }.add(track)
        }
        val best = groups.values.maxByOrNull { it.size } ?: return null
        return AlbumCard(title = best.first().album.orEmpty().trim(), tracks = best)
    }

    fun albumTracks(pool: List<Track>, artistName: String, albumName: String): List<Track> {
        val targetArtist = normalizeArtistName(artistName)
        val targetAlbum = albumName.trim()
        return artistTracks(pool, targetArtist)
            .filter { it.album.orEmpty().trim().equals(targetAlbum, ignoreCase = true) }
            .distinctBy { it.id }
    }

    /**
     * Resolves a Library → Albums row back to the exact grouped tracks. Library
     * groups by normalized album title across artists (and groups all blank
     * titles under "Singles"), so re-filtering by the first track's artist would
     * drop tracks. The seed id (the row's first track) uniquely identifies the
     * group even when a real album is literally named "Singles"; title/artist
     * matching is only a fallback if that track disappeared meanwhile.
     */
    fun libraryAlbumTracks(
        pool: List<Track>,
        albumTitle: String,
        artist: String,
        seedId: String?
    ): List<Track> {
        val groups = albumGroups(pool)
        val bySeed = seedId?.takeIf { it.isNotBlank() }?.let { id ->
            groups.firstOrNull { group -> group.tracks.any { it.id == id } }
        }
        val targetTitle = albumTitle.trim()
        val targetArtist = normalizeArtistName(artist)
        val selected = bySeed
            ?: groups.firstOrNull {
                it.title.equals(targetTitle, ignoreCase = true) &&
                    it.artist.equals(targetArtist, ignoreCase = true)
            }
            ?: groups.firstOrNull { it.title.equals(targetTitle, ignoreCase = true) }
        return selected?.tracks.orEmpty()
    }

    fun indexTrack(pool: List<Track>, seed: Track?): List<Track> =
        if (seed != null && pool.none { it.id == seed.id }) pool + seed else pool

    fun isSavedBrowseTitle(title: String, playlists: List<Playlist>): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return false
        return playlists.any { it.name.orEmpty().trim().equals(trimmed, ignoreCase = true) }
    }

    fun browseKindLabel(kind: MusicRepository.BrowseTile.Kind): String = when (kind) {
        MusicRepository.BrowseTile.Kind.PLAYLIST -> "Featured playlist"
        MusicRepository.BrowseTile.Kind.ALBUM -> "Featured album"
    }

    fun normalizeArtistName(raw: String?): String =
        raw?.trim().orEmpty().ifEmpty { UNKNOWN_ARTIST }

    fun normalizeAlbumTitle(raw: String?): String =
        raw?.trim().orEmpty().ifEmpty { SINGLES }

    fun downloadActionUi(state: DownloadManager.State?): DownloadActionUi = when (state) {
        null -> DownloadActionUi(DownloadActionKind.DOWNLOAD, "Download", null, false)
        is DownloadManager.State.Downloading -> {
            val fraction = DownloadProgressFormat.fraction(state.progress)
            val label = DownloadProgressFormat.label(state.progress)
                ?.let { "Downloading · $it" }
                ?: "Downloading"
            DownloadActionUi(
                kind = DownloadActionKind.DOWNLOADING,
                label = label,
                fraction = fraction,
                indeterminate = fraction == null
            )
        }
        is DownloadManager.State.Error ->
            DownloadActionUi(DownloadActionKind.RETRY, "Download failed · Retry", null, false)
        DownloadManager.State.Done ->
            DownloadActionUi(DownloadActionKind.REMOVE, "Remove download", null, false)
    }

    fun encodeRouteLabel(raw: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(raw.toByteArray(Charsets.UTF_8))

    fun decodeRouteLabel(encoded: String): String =
        runCatching {
            String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
        }.getOrDefault("")
}
