package com.opentasker.core.actions

import android.app.Activity
import android.app.AlertDialog
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.opentasker.app.R
import com.opentasker.core.engine.ActionContext
import com.opentasker.core.engine.ActionResult
import java.io.File

/**
 * Record Audio, like Shortcuts: a small "Recording 0:12" sheet with Done and Cancel while the
 * microphone records to Recordings/ in the shortcut files. Recording runs only while that sheet
 * is on screen, so Android's while-in-use microphone rule is met without a foreground service.
 */
class RecordAudioAction : DeclaredAction(ActionCatalog.require("audio.record")) {
    override suspend fun run(ctx: ActionContext, args: Map<String, String>): ActionResult {
        val output = dialogOutput(args, "Recording") ?: return ActionResult.Failure("invalid output variable")
        val seconds = args["seconds"]?.trim()?.takeIf(String::isNotEmpty)?.let {
            it.toIntOrNull()?.takeIf { s -> s in 1..MAX_RECORD_SECONDS }
                ?: return ActionResult.Failure("seconds must be between 1 and $MAX_RECORD_SECONDS")
        } ?: 0
        val outcome = InteractiveDialogCoordinator.ask(ctx.app) {
            putExtra(InteractiveDialogCoordinator.EXTRA_KIND, InteractiveDialogCoordinator.KIND_AUDIO)
            putExtra(InteractiveDialogCoordinator.EXTRA_TITLE, args["prompt"].orEmpty().take(200))
            putExtra(AudioRecorderSheet.EXTRA_SECONDS, seconds)
        }
        val answer = (outcome as? InteractiveDialogCoordinator.Outcome.Answered)?.answer
        return when (answer) {
            is InteractiveDialogCoordinator.DialogAnswer.Accepted -> {
                ctx.variables.set(output, answer.text)
                ctx.logger("Record Audio: saved ${answer.text}")
                ActionResult.Success
            }
            is InteractiveDialogCoordinator.DialogAnswer.Failed -> ActionResult.Failure(answer.reason)
            else -> ActionResult.Failure(
                if (outcome is InteractiveDialogCoordinator.Outcome.Answered) "the recording was cancelled" else "the recorder could not be shown",
            )
        }
    }

    internal companion object {
        /** Below the 9-minute answer limit, so a recording always ends before the step times out. */
        const val MAX_RECORD_SECONDS = 8 * 60
    }
}

/** The recorder sheet the dialog activity shows; it reports the saved path or why it stopped. */
internal class AudioRecorderSheet(
    private val activity: Activity,
    private val title: String,
    private val maxSeconds: Int,
    private val onDone: (InteractiveDialogCoordinator.DialogAnswer) -> Unit,
) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var dialog: AlertDialog? = null
    private var started = 0L
    private var finished = false
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            val elapsed = ((System.currentTimeMillis() - started) / 1000).toInt()
            dialog?.setMessage(activity.getString(R.string.audio_record_elapsed, elapsed / 60, elapsed % 60))
            handler.postDelayed(this, 500)
        }
    }

    fun start() {
        val dir = File(activity.filesDir, "user_files/Recordings").apply { mkdirs() }
        val target = File(dir, "recording_${System.currentTimeMillis()}.m4a")
        val limit = if (maxSeconds > 0) maxSeconds else RecordAudioAction.MAX_RECORD_SECONDS
        val created = try {
            newRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setMaxDuration(limit * 1000)
                setOutputFile(target.path)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) finish(keep = true)
                }
                prepare()
                start()
            }
        } catch (e: Exception) {
            target.delete()
            onDone(InteractiveDialogCoordinator.DialogAnswer.Failed("the microphone could not be started (${e.javaClass.simpleName})"))
            return
        }
        recorder = created
        file = target
        started = System.currentTimeMillis()
        val night = (activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val theme = if (night) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        dialog = AlertDialog.Builder(activity, theme)
            .setTitle(title.ifBlank { activity.getString(R.string.audio_record_title) })
            .setMessage(activity.getString(R.string.audio_record_elapsed, 0, 0))
            .setCancelable(false)
            .setPositiveButton(R.string.audio_record_done) { _, _ -> finish(keep = true) }
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish(keep = false) }
            .create()
            .also { it.show() }
        handler.post(tick)
    }

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(activity) else MediaRecorder()

    /** Stops the microphone; keeps the file only when asked and when something was recorded. */
    fun finish(keep: Boolean) {
        if (finished) return
        finished = true
        handler.removeCallbacks(tick)
        val stoppedCleanly = recorder?.let { r ->
            runCatching { r.stop() }.isSuccess.also { r.release() }
        } ?: false
        recorder = null
        dialog?.setOnDismissListener(null)
        dialog?.dismiss()
        dialog = null
        val saved = file
        if (keep && stoppedCleanly && saved != null && saved.length() > 0) {
            onDone(InteractiveDialogCoordinator.DialogAnswer.Accepted("Recordings/${saved.name}"))
        } else {
            saved?.delete()
            onDone(
                if (keep) {
                    InteractiveDialogCoordinator.DialogAnswer.Failed("nothing was recorded")
                } else {
                    InteractiveDialogCoordinator.DialogAnswer.Dismissed
                },
            )
        }
    }

    companion object {
        const val EXTRA_SECONDS = "com.opentasker.dialog.AUDIO_SECONDS"
    }
}
