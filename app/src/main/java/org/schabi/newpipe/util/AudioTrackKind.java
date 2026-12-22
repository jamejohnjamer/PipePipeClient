package org.schabi.newpipe.util;

import androidx.annotation.Nullable;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.Locale;

/**
 * Tells original / dubbed / descriptive audio tracks apart from the stream URL itself.
 * YouTube marks them in the "xtags" query parameter, e.g. xtags=acont%3Doriginal%3Alang%3Den-US
 * (decoded: acont=original:lang=en-US). This does not depend on the (translated) display name.
 * Pure Java so it can be unit tested.
 */
public final class AudioTrackKind {
    public enum Kind { ORIGINAL, DUBBED, DESCRIPTIVE, UNKNOWN }

    private AudioTrackKind() { }

    public static Kind fromUrl(@Nullable final String url) {
        if (url == null) {
            return Kind.UNKNOWN;
        }
        final int q = url.indexOf("xtags=");
        if (q < 0) {
            return Kind.UNKNOWN;
        }
        int end = url.indexOf('&', q);
        if (end < 0) {
            end = url.length();
        }
        String value = url.substring(q + "xtags=".length(), end);
        try {
            value = URLDecoder.decode(value, "UTF-8");
        } catch (final UnsupportedEncodingException | IllegalArgumentException e) {
            return Kind.UNKNOWN;
        }
        for (final String part : value.split(":")) {
            if (part.startsWith("acont=")) {
                final String v = part.substring("acont=".length()).toLowerCase(Locale.ROOT);
                if (v.equals("original")) {
                    return Kind.ORIGINAL;
                }
                if (v.startsWith("dubbed")) {
                    return Kind.DUBBED;
                }
                if (v.startsWith("descriptive")) {
                    return Kind.DESCRIPTIVE;
                }
                return Kind.UNKNOWN;
            }
        }
        return Kind.UNKNOWN;
    }
}
