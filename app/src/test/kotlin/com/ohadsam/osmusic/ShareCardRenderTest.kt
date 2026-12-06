package com.ohadsam.osmusic

import androidx.test.core.app.ApplicationProvider
import com.ohadsam.osmusic.core.share.ShareCard
import com.ohadsam.osmusic.share.ShareCardRender
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The share picture draws at the planned size without network or a song picture and does not throw (pixels are not checked: Robolectric's canvas does not paint). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class ShareCardRenderTest {
    @Test fun drawsTheCardAtTheSetSizeWithoutAnArt() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val b = ShareCardRender.draw(ctx, null, "A fairly long song title for the card to wrap and cut", "Some Artist", "mochi", "key")
        assertEquals(ShareCard.WIDTH, b.width); assertEquals(ShareCard.HEIGHT, b.height)
    }
}
