package org.schabi.newpipe.download;

import androidx.annotation.NonNull;

import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Only MP4 files that the app builds itself (DASH video-only + audio merged by Mp4FromDashMuxer) can
 * carry the uploader / publish date / title INSIDE the file without rewriting it. WebM video and
 * single-file (progressive) downloads cannot. Where an MP4 video-only stream exists for a
 * resolution, this hides the WebM entry and the progressive entry of that same resolution, so the
 * default choices always produce a tagged file. Resolutions that only exist as WebM (e.g. 4K) stay.
 */
final class DownloadFormatFilter {
    private DownloadFormatFilter() { }

    @NonNull
    static List<VideoStream> preferTaggable(@NonNull final List<VideoStream> in) {
        final Set<String> mp4MuxedResolutions = new HashSet<>();
        for (final VideoStream v : in) {
            if (v.isVideoOnly() && v.getFormat() == MediaFormat.MPEG_4 && v.getResolution() != null) {
                mp4MuxedResolutions.add(v.getResolution());
            }
        }
        if (mp4MuxedResolutions.isEmpty()) {
            return in;
        }

        final List<VideoStream> out = new ArrayList<>(in.size());
        for (final VideoStream v : in) {
            final boolean hasTaggableTwin = v.getResolution() != null
                    && mp4MuxedResolutions.contains(v.getResolution());
            final boolean taggable = v.isVideoOnly() && v.getFormat() == MediaFormat.MPEG_4;
            if (hasTaggableTwin && !taggable) {
                continue; // WebM or progressive twin of an MP4 that can be tagged
            }
            out.add(v);
        }
        return out.isEmpty() ? in : out;
    }
}
