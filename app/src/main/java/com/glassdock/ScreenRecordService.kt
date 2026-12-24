package com.glassdock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.Environment
import android.widget.Toast
import java.io.File

class ScreenRecordService : Service() {
    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var output: File? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopRecording()
            ACTION_START -> startRecording(intent)
        }
        return START_NOT_STICKY
    }

    private fun startRecording(intent: Intent) {
        if (projection != null) return
        createChannel()
        startForeground(NOTIFICATION_ID, notification("GlassDock sedang merekam layar"))
        try {
            val code = intent.getIntExtra(EXTRA_RESULT_CODE, ActivityResult.RESULT_CANCELED)
            val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_DATA, Intent::class.java) else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_DATA)
            if (data == null || code != ActivityResult.RESULT_OK) { stopSelf(); return }
            val manager = getSystemService(MediaProjectionManager::class.java)
            projection = manager.getMediaProjection(code, data)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopRecording() }
            }, null)
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi
            output = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "GlassDock-${System.currentTimeMillis()}.mp4")
            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            recorder = mr
            mr.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            mr.setVideoSize(width - width % 2, height - height % 2)
            mr.setVideoFrameRate(30)
            mr.setVideoEncodingBitRate(5_000_000)
            mr.setOutputFile(output!!.absolutePath)
            mr.prepare()
            display = projection!!.createVirtualDisplay("GlassDockRecorder", width, height, density, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, mr.surface, null, null)
            mr.start()
            Toast.makeText(this, "Perekaman dimulai. Gunakan notifikasi untuk berhenti.", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Perekaman gagal: ${e.message}", Toast.LENGTH_LONG).show()
            stopRecording()
        }
    }

    private fun stopRecording() {
        try { recorder?.stop() } catch (_: Exception) { output?.delete() }
        runCatching { recorder?.reset(); recorder?.release() }
        recorder = null
        display?.release(); display = null
        val activeProjection = projection
        projection = null
        runCatching { activeProjection?.stop() }
        val file = output
        if (file != null && file.exists() && file.length() > 0) {
            Toast.makeText(this, "Video tersimpan: ${file.absolutePath}", Toast.LENGTH_LONG).show()
        }
        output = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "GlassDock Recorder", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(text: String): Notification {
        val stop = Intent(this, ScreenRecordService::class.java).setAction(ACTION_STOP)
        val pending = android.app.PendingIntent.getService(this, 1, stop, android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
        return if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("GlassDock Recorder").setContentText(text).setSmallIcon(android.R.drawable.presence_video_online)
            .addAction(Notification.Action.Builder(null, "Berhenti", pending).build()).setOngoing(true).build()
        else @Suppress("DEPRECATION") Notification.Builder(this).setContentTitle("GlassDock Recorder").setContentText(text).setSmallIcon(android.R.drawable.presence_video_online).setOngoing(true).build()
    }

    override fun onDestroy() {
        if (projection != null || recorder != null) stopRecording()
        super.onDestroy()
    }

    private object ActivityResult { const val RESULT_CANCELED = 0; const val RESULT_OK = -1 }
    companion object {
        const val ACTION_START = "com.glassdock.recorder.START"
        const val ACTION_STOP = "com.glassdock.recorder.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "result_data"
        private const val CHANNEL_ID = "glassdock_recording"
        private const val NOTIFICATION_ID = 7813
    }
}
