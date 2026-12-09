package com.example.bluehive.livetv

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.example.bluehive.BuildConfig
import com.example.bluehive.api.ApiClient
import com.example.bluehive.api.LiveSessionResponse
import com.example.bluehive.utilities.runCatchingCancellable
import com.example.bluehive.webview.exoplayer_resources.ExoPlayerConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The Sports & News home's stage picture: the channel the remote rests on plays
 * there, muted, once it has rested [DWELL_MS] (moving on before that costs no
 * data). One small player for the page, made on the first preview; its video
 * goes to whichever stage is focused (LiveHomeViews' PreviewVideo).
 *
 * THE COST IS DATA AND THE DECODER: it plays the lowest rung with a few seconds
 * of buffer, stops whenever the remote leaves the columns, and is stopped before
 * the full-screen player opens ([stop]) -- a Fire TV has one hardware decoder
 * to share, and the page's onStop also stops it.
 */
@Stable
@UnstableApi
internal class LivePreview(private val context: Context, private val scope: CoroutineScope) {

    /** The channel whose picture is on screen now (first frame seen); null while there is none. */
    var showing by mutableStateOf<String?>(null)
        private set
    /** The channel whose preview could not start (no session, or the player gave up): no "tuning" look for it. */
    var failed by mutableStateOf<String?>(null)
        private set

    private var player: ExoPlayer? = null
    private var wanted: String? = null
    private var job: Job? = null
    /** Sessions already asked for, by channel: browsing back over a channel reuses its answer. */
    private val sessions = HashMap<String, Pair<LiveSessionResponse, Long>>()

    private val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            showing = wanted
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.w(TAG, "preview $wanted: ${error.errorCodeName}")
            sessions.remove(wanted)
            showing = null
            failed = wanted
        }
    }

    /** The player, made on first use; the stage's PlayerView attaches to it. */
    fun player(): ExoPlayer = player ?: run {
        val selector = DefaultTrackSelector(context).apply {
            setParameters(buildUponParameters().setForceLowestBitrate(true).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true))
        }
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(BUFFER_MIN_MS, BUFFER_MAX_MS, BUFFER_START_MS, BUFFER_START_MS)
            .build()
        ExoPlayer.Builder(context, ExoPlayerConfig.renderersFactory(context))
            .setTrackSelector(selector)
            .setLoadControl(load)
            .build()
            .also {
                it.volume = 0f
                it.addListener(listener)
                player = it
            }
    }

    /**
     * Preview [id] (after the dwell), or nothing for null. Asking for the one already
     * wanted changes nothing. [warm] ("a,b", the channels above and below) has the
     * server ready their links, so moving on starts in ~0.1 s, not 0.4-2.5 s cold.
     */
    fun want(id: String?, warm: String? = null) {
        if (id == wanted) return
        wanted = id
        job?.cancel()
        player?.stop()
        showing = null
        failed = null
        if (id == null) return
        job = scope.launch {
            delay(DWELL_MS)
            val session = sessions[id]?.takeIf { SystemClock.elapsedRealtime() - it.second < SESSION_REUSE_MS }?.first
                ?: run {
                    val response = runCatchingCancellable {
                        ApiClient.bluehiveApi.startLiveSession(id, warm, preview = true)
                    }.getOrNull()
                    val answer = response?.body()?.takeIf { response.isSuccessful }
                    if (answer == null) {
                        Log.w(TAG, "preview $id: no session (HTTP ${response?.code() ?: "unreachable"})")
                        failed = id
                        return@launch
                    }
                    sessions[id] = answer to SystemClock.elapsedRealtime()
                    answer
                }
            val playlist = BuildConfig.API_BASE_URL.trimEnd('/') + session.playlist
            val sources = ChunkUnwrapDataSource.Factory(
                ExoPlayerConfig.dataSourceFactory(
                    ExoPlayerConfig.CHROME_USER_AGENT,
                    (session.headers ?: emptyMap()) + LiveTvData.testHeaders(),
                    context = context,
                ),
                relay = ChunkUnwrapDataSource.relayFor(Uri.parse(playlist)),
            )
            val p = player()
            p.setMediaSource(ExoPlayerConfig.hlsMediaSource(playlist, sources))
            p.prepare()
            p.playWhenReady = true
        }
    }

    /** Nothing playing, nothing wanted: the full-screen player is about to open, or the page has gone. */
    fun stop() = want(null)

    fun release() {
        stop()
        player?.release()
        player = null
    }

    companion object {
        private const val TAG = "LiveTV"
        /** How long the remote must rest on a channel before its preview starts (1 s until v787). */
        private const val DWELL_MS = 400L
        /** A channel's session is reused this long (its grant lasts hours; the player keeps 5 min too). */
        private const val SESSION_REUSE_MS = 5 * 60_000L

        /** The channels above and below [at] in [list] (not games), "a,b"; null when there are none. */
        fun neighbours(list: List<LiveTvData.Channel>, at: Int): String? =
            listOf(at - 1, at + 1).mapNotNull { list.getOrNull(it) }.filter { it.start == 0L }
                .joinToString(",") { it.id }.ifEmpty { null }
        private const val BUFFER_MIN_MS = 4_000
        private const val BUFFER_MAX_MS = 8_000
        private const val BUFFER_START_MS = 1_000
    }
}
