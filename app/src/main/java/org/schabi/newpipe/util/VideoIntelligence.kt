package org.schabi.newpipe.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import org.schabi.newpipe.R
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.util.external_communication.ShareUtils

/**
 * "Video Intelligence" shortcut: builds the analysis prompt (res/raw/video_intelligence_prompt.txt) for a
 * video, copies it to the clipboard and opens the share sheet, so one tap sends the link + prompt to Gemini,
 * ChatGPT or any AI app you choose. Dinny itself does no AI work, stores no API key and makes no network
 * request for this: it only uses what it already knows about the video.
 * Edit the prompt by changing the text file; {LANG} is the output language.
 */
object VideoIntelligence {
    private const val DEFAULT_LANGUAGE = "English"

    @JvmStatic
    fun launch(
        context: Context,
        url: String?,
        title: String?,
        channel: String?,
        published: String?
    ) {
        if (url.isNullOrBlank()) return
        try {
            val template = context.resources.openRawResource(R.raw.video_intelligence_prompt)
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val prompt = template
                .replace("{URL}", url)
                .replace("{TITLE}", title?.takeIf { it.isNotBlank() } ?: "Not available")
                .replace("{CHANNEL}", channel?.takeIf { it.isNotBlank() } ?: "Not available")
                .replace("{PUBLISHED}", published?.takeIf { it.isNotBlank() } ?: "Not available")
                .replace("{LANG}", DEFAULT_LANGUAGE)

            ShareUtils.copyToClipboard(context, prompt)
            Toast.makeText(
                context,
                "Prompt copied. Pick Gemini/ChatGPT; if it does not fill in, just paste.",
                Toast.LENGTH_LONG
            ).show()

            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Video Intelligence")
                putExtra(Intent.EXTRA_TEXT, prompt)
            }
            val chooser = Intent.createChooser(send, "Analyse this video with...")
            if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not start Video Intelligence", Toast.LENGTH_LONG).show()
        }
    }

    @JvmStatic
    fun launchFromInfo(context: Context, info: StreamInfo) = launch(
        context, info.url, info.name, info.uploaderName,
        info.uploadDate?.offsetDateTime()?.toLocalDate()?.toString() ?: info.textualUploadDate
    )

    @JvmStatic
    fun launchFromItem(context: Context, item: StreamInfoItem) = launch(
        context, item.url, item.name, item.uploaderName,
        item.uploadDate?.offsetDateTime()?.toLocalDate()?.toString() ?: item.textualUploadDate
    )
}
