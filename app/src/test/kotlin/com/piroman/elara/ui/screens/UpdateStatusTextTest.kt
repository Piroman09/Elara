package com.piroman.elara.ui.screens

import com.piroman.elara.data.update.GitHubRelease
import com.piroman.elara.data.update.UpdateState
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateStatusTextTest {

    private val release = GitHubRelease(
        tagName = "v1.20.1",
        versionName = "1.20.1",
        title = "Elara v1.20.1",
        notes = "",
        htmlUrl = "",
        assetName = "Elara-v1.20.1.apk",
        assetUrl = "https://example.test/Elara-v1.20.1.apk",
        assetSizeBytes = 1234L,
        assetSha256 = null
    )

    @Test
    fun `status copy matches every update state`() {
        assertEquals("Update checks run automatically.", updateStatusText(UpdateState.Idle))
        assertEquals("Checking for updates…", updateStatusText(UpdateState.Checking))
        assertEquals("You're on the latest version.", updateStatusText(UpdateState.UpToDate))
        assertEquals("Updates paused — Data Saver is on.", updateStatusText(UpdateState.Paused))
        assertEquals(
            "Downloading Elara 1.20.1… 0%",
            updateStatusText(UpdateState.Downloading(release, 0f))
        )
        assertEquals(
            "Downloading Elara 1.20.1… 29%",
            updateStatusText(UpdateState.Downloading(release, 0.29f))
        )
        assertEquals(
            "Downloading Elara 1.20.1… 100%",
            updateStatusText(UpdateState.Downloading(release, 1f))
        )
        assertEquals(
            "Elara 1.20.1 is ready to install.",
            updateStatusText(UpdateState.ReadyToInstall(release, "/tmp/Elara-1.20.1.apk"))
        )
        assertEquals(
            "Download failed.",
            updateStatusText(UpdateState.Failed("Download failed."))
        )
    }
}
