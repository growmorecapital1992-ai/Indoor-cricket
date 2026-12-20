package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.FileProvider
import com.example.engine.StatsEngine
import com.example.model.AggregatedPlayerStats
import com.example.model.BowlingStyle
import com.example.model.MatchRecord
import com.example.model.MvpEntry
import com.example.model.Player
import com.example.model.SeriesDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object PhotoStorage {
    fun createTempCameraUri(context: Context): Pair<File, Uri> {
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    suspend fun compressAndSaveUri(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(sourceUri) ?: return@runCatching null
            val rawBitmap = input.use { BitmapFactory.decodeStream(it) } ?: return@runCatching null
            saveCompressedBitmap(context, rawBitmap)
        }.getOrNull()
    }

    suspend fun compressExistingFile(context: Context, file: File): String? = withContext(Dispatchers.IO) {
        runCatching {
            val rawBitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            val saved = saveCompressedBitmap(context, rawBitmap)
            if (file.absolutePath != saved) file.delete()
            saved
        }.getOrNull()
    }

    private fun saveCompressedBitmap(context: Context, bitmap: Bitmap): String {
        val maxSide = 512
        val scale = maxSide.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap

        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val outFile = File(dir, "player_${UUID.randomUUID()}.jpg")
        FileOutputStream(outFile).use { fos ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
        }
        if (finalBitmap !== bitmap) finalBitmap.recycle()
        return outFile.absolutePath
    }
}

class SoundEffectsManager(private val context: Context) {
    private val toneGen: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 45)
    }.getOrNull()

    fun playBatTap(muted: Boolean) {
        vibrate(18)
        if (!muted) runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 45) }
    }

    fun playExtra(muted: Boolean) {
        vibrate(25)
        if (!muted) runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 80) }
    }

    fun playBoundary(muted: Boolean) {
        vibrate(45)
        if (!muted) runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 140) }
    }

    fun playWicket(muted: Boolean) {
        vibrate(85)
        if (!muted) runCatching { toneGen?.startTone(ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE, 220) }
    }

    fun playMilestone(muted: Boolean) {
        vibrate(95)
        if (!muted) runCatching { toneGen?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260) }
    }

    private fun vibrate(ms: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        }
    }

    fun release() {
        runCatching { toneGen?.release() }
    }
}

object PosterExporter {

    suspend fun shareMatchPoster(
        context: Context,
        match: MatchRecord,
        series: SeriesDefinition?,
        players: Map<String, Player>,
        inn0: StatsEngine.InningsSummary,
        inn1: StatsEngine.InningsSummary,
        mvp: MvpEntry?
    ) = withContext(Dispatchers.IO) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        // Stadium background gradient
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.parseColor("#0B111A"), Color.parseColor("#131D2B"), Color.parseColor("#0A0F16")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val gold = Color.parseColor(series?.trophy?.accentHex ?: "#F5C451")
        val white = Color.parseColor("#F4F7FB")
        val muted = Color.parseColor("#96A5BA")
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#16202E") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }

        // Accent top bar
        c.drawRect(0f, 0f, w.toFloat(), 18f, Paint().apply { color = gold })

        // Header
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText((series?.name ?: "INDOOR CRICKET").uppercase(), w / 2f, 110f, labelPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(match.title, w / 2f, 200f, titlePaint)

        // Score cards
        val cardA = RectF(70f, 260f, w - 70f, 560f)
        c.drawRoundRect(cardA, 32f, 32f, cardFill)
        c.drawRoundRect(cardA, 32f, 32f, borderPaint)

        val sideAName = match.battingTeamFor(0).joinToString(" & ") { players[it]?.name ?: "Player" }
        val sideBName = match.battingTeamFor(1).joinToString(" & ") { players[it]?.name ?: "Player" }

        val rowLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val scoreBig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            textSize = 68f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        c.drawText("1ST INNINGS • $sideAName", 115f, 355f, rowLabel)
        c.drawText("${inn0.runs}/${inn0.wickets}", w - 115f, 365f, scoreBig)
        val oversPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 28f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.RIGHT
        }
        c.drawText("${inn0.oversText} ov • RR ${inn0.runRateText}", w - 115f, 405f, oversPaint)

        c.drawLine(115f, 430f, w - 115f, 430f, Paint().apply { color = Color.parseColor("#243347"); strokeWidth = 2f })

        c.drawText("2ND INNINGS • $sideBName", 115f, 495f, rowLabel)
        c.drawText("${inn1.runs}/${inn1.wickets}", w - 115f, 505f, scoreBig)
        c.drawText("${inn1.oversText} ov • RR ${inn1.runRateText}", w - 115f, 540f, oversPaint)

        // Result banner
        val resultBanner = RectF(70f, 600f, w - 70f, 710f)
        c.drawRoundRect(resultBanner, 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
        val resultText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0A0F16")
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(match.summaryText.ifBlank { "Match Complete" }, w / 2f, 670f, resultText)

        // MVP Card
        if (mvp != null) {
            val mvpPlayer = players[mvp.playerId]
            val mvpRect = RectF(70f, 760f, w - 70f, 1080f)
            c.drawRoundRect(mvpRect, 32f, 32f, cardFill)
            labelPaint.textAlign = Paint.Align.LEFT
            c.drawText("PLAYER OF THE MATCH", 120f, 835f, labelPaint)
            val mvpName = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = white
                textSize = 68f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            c.drawText(mvpPlayer?.name ?: "MVP", 120f, 920f, mvpName)
            val mvpStats = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#27D17F")
                textSize = 40f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            c.drawText(
                "${mvp.runs} (${mvp.ballsFaced})   •   ${mvp.wickets}/${mvp.runsConceded}",
                120f,
                995f,
                mvpStats
            )
            val ptsText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                textSize = 30f
                typeface = Typeface.MONOSPACE
            }
            c.drawText("MVP RATING: ${String.format(java.util.Locale.US, "%.1f", mvp.points)} PTS", 120f, 1045f, ptsText)
        }

        // Footer
        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("INDOOR CRICKET SCORECARD & SERIES BUILDER", w / 2f, 1280f, footer)

        saveAndShare(context, bmp, "match_${match.id}.png", "Share Match Poster")
    }

    suspend fun sharePlayerCardPoster(
        context: Context,
        player: Player,
        stats: AggregatedPlayerStats,
        scopeTitle: String
    ) = withContext(Dispatchers.IO) {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val accent = Color.parseColor(player.avatarColorHex)

        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#0B111A"), Color.parseColor("#182436"), Color.parseColor("#0A0F16")),
                null,
                Shader.TileMode.CLAMP
            )
        })
        c.drawRoundRect(
            RectF(56f, 56f, w - 56f, h - 56f), 44f, 44f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
        )
        val tier = (player.manualTierOverride ?: stats.autoTier).label.uppercase()
        c.drawText(
            "$tier  •  ${scopeTitle.uppercase()}",
            w / 2f, 150f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
        c.drawText(
            player.name.uppercase(),
            w / 2f, 265f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F4F7FB")
                textSize = 96f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
        c.drawText(
            "${player.battingHand.label.uppercase()} BAT  |  ${player.primaryBowling.label.uppercase()} BOWL",
            w / 2f, 330f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A7B5C8")
                textSize = 32f
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
            }
        )

        val grid = listOf(
            "MATCHES" to "${stats.batting.matches}",
            "RUNS" to "${stats.batting.runs}",
            "HIGHEST" to stats.batting.highestScoreText,
            "STRIKE RATE" to stats.batting.strikeRateText,
            "WICKETS" to "${stats.bowling.wickets}",
            "ECONOMY" to stats.bowling.economyText
        )
        grid.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val x = 110f + col * 450f
            val y = 440f + row * 195f
            c.drawRoundRect(
                RectF(x, y, x + 410f, y + 160f), 24f, 24f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#131C28") }
            )
            c.drawText(label, x + 36f, y + 54f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8A9BB2")
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            })
            c.drawText(value, x + 36f, y + 124f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F4F7FB")
                textSize = 60f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            })
        }

        val fast = stats.bowling.byStyle[BowlingStyle.FAST]
        val spin = stats.bowling.byStyle[BowlingStyle.SPIN]
        c.drawRoundRect(
            RectF(110f, 1055f, w - 110f, 1215f), 24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#131C28") }
        )
        val splitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F4F7FB")
            textSize = 32f
            typeface = Typeface.MONOSPACE
        }
        c.drawText("FAST: ${fast?.oversText ?: "0.0"} ov | ${fast?.wickets ?: 0}W | Ec ${String.format(java.util.Locale.US, "%.1f", fast?.economy ?: 0.0)}", 150f, 1120f, splitPaint)
        c.drawText("SPIN: ${spin?.oversText ?: "0.0"} ov | ${spin?.wickets ?: 0}W | Ec ${String.format(java.util.Locale.US, "%.1f", spin?.economy ?: 0.0)}", 150f, 1175f, splitPaint)

        saveAndShare(context, bmp, "card_${player.id}.png", "Share Player Card")
    }

    private fun saveAndShare(context: Context, bmp: Bitmap, fileName: String, title: String) {
        val dir = File(context.cacheDir, "posters").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
