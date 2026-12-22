package org.schabi.newpipe.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioTrackKindTest {
    private fun url(xtags: String?) =
        "https://rr1.googlevideo.com/videoplayback?id=abc&itag=140" + (xtags?.let { "&xtags=$it" } ?: "") + "&sig=x"

    @Test fun originalTrack() =
        assertEquals(AudioTrackKind.Kind.ORIGINAL, AudioTrackKind.fromUrl(url("acont%3Doriginal%3Alang%3Den-US")))

    @Test fun dubbedAndAutoDubbed() {
        assertEquals(AudioTrackKind.Kind.DUBBED, AudioTrackKind.fromUrl(url("acont%3Ddubbed%3Alang%3Dhi")))
        assertEquals(AudioTrackKind.Kind.DUBBED, AudioTrackKind.fromUrl(url("acont%3Ddubbed-auto%3Alang%3Des")))
    }

    @Test fun descriptive() =
        assertEquals(AudioTrackKind.Kind.DESCRIPTIVE, AudioTrackKind.fromUrl(url("acont%3Ddescriptive%3Alang%3Den")))

    @Test fun noTagsOrOddInputIsUnknown() {
        assertEquals(AudioTrackKind.Kind.UNKNOWN, AudioTrackKind.fromUrl(url(null)))
        assertEquals(AudioTrackKind.Kind.UNKNOWN, AudioTrackKind.fromUrl(null))
        assertEquals(AudioTrackKind.Kind.UNKNOWN, AudioTrackKind.fromUrl(url("%zz")))
        assertEquals(AudioTrackKind.Kind.UNKNOWN, AudioTrackKind.fromUrl(url("lang%3Den")))
    }
}
