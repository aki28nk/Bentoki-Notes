package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.NoteDocument
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.contrastingMutedInk
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import androidx.compose.ui.graphics.toArgb

object ExportHelper {

    private const val PAGE_WIDTH = 1080
    private const val PAGE_HEIGHT = 1528 // A4 proportion

    suspend fun exportNoteAsPdf(context: Context, note: NoteDocument): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val safeName = note.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "bentoki_note" }
                val pdfFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.pdf")

                val document = PdfDocument()
                val totalPages = if (note.slidePagesEnabled) note.pageCount.coerceAtLeast(1) else 1

                for (pageIdx in 0 until totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIdx + 1).create()
                    val page = document.startPage(pageInfo)
                    drawNotePageToCanvas(context, page.canvas, note, pageIdx, totalPages)
                    document.finishPage(page)
                }

                FileOutputStream(pdfFile).use { document.writeTo(it) }
                document.close()
                Result.success(pdfFile)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun exportNoteAsPagedImages(context: Context, note: NoteDocument): Result<List<File>> =
        withContext(Dispatchers.IO) {
            try {
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val safeName = note.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "bentoki_note" }
                val totalPages = if (note.slidePagesEnabled) note.pageCount.coerceAtLeast(1) else 1
                val files = mutableListOf<File>()

                for (pageIdx in 0 until totalPages) {
                    val bmp = android.graphics.Bitmap.createBitmap(
                        PAGE_WIDTH,
                        PAGE_HEIGHT,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    val canvas = Canvas(bmp)
                    drawNotePageToCanvas(context, canvas, note, pageIdx, totalPages)
                    val imgFile = File(exportsDir, "${safeName}_page${pageIdx + 1}.png")
                    FileOutputStream(imgFile).use {
                        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, it)
                    }
                    bmp.recycle()
                    files.add(imgFile)
                }
                Result.success(files)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun exportInstalledApk(context: Context): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val sourceApk = File(context.applicationInfo.sourceDir)
                require(sourceApk.exists()) { "Installed APK source not found." }
                val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val destApk = File(exportsDir, "BentokiNotes-v${BuildConfig.VERSION_NAME}.apk")
                sourceApk.copyTo(destApk, overwrite = true)
                Result.success(destApk)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $title"))
    }

    fun shareMultipleImages(context: Context, files: List<File>, title: String) {
        if (files.isEmpty()) return
        if (files.size == 1) {
            shareFile(context, files.first(), "image/png", title)
            return
        }
        val uris = ArrayList(files.map {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
        })
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/png"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share $title Pages"))
    }

    private fun drawNotePageToCanvas(
        context: Context,
        canvas: Canvas,
        note: NoteDocument,
        pageIndex: Int,
        totalPages: Int
    ) {
        val bgColor = parseHexColor(note.colorTheme)
        val inkColor = bgColor.contrastingInk().toArgb()
        val mutedColor = bgColor.contrastingMutedInk().toArgb()

        // Background
        canvas.drawColor(bgColor.toArgb())

        val padding = 72f
        val contentWidth = (PAGE_WIDTH - padding * 2).toInt()
        var cursorY = 86f

        // Header brand mark
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val pageLabel = if (totalPages > 1) "MOONSHIP  •  PAGE ${pageIndex + 1}/$totalPages" else "MOONSHIP NOTES"
        canvas.drawText(pageLabel, padding, cursorY, brandPaint)
        cursorY += 68f

        // Title on page 0
        if (pageIndex == 0) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 68f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val titleLayout = StaticLayout.Builder.obtain(
                note.title.ifBlank { "Untitled Note" },
                0,
                note.title.ifBlank { "Untitled Note" }.length,
                titlePaint,
                contentWidth
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            canvas.save()
            canvas.translate(padding, cursorY)
            titleLayout.draw(canvas)
            canvas.restore()
            cursorY += titleLayout.height + 36f
        }

        // Checklist items on page 0
        if (pageIndex == 0 && note.checklistItems.isNotEmpty()) {
            val itemPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = 34f
            }
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            for (item in note.checklistItems) {
                if (cursorY > PAGE_HEIGHT - 140f) break
                canvas.drawCircle(padding + 18f, cursorY + 18f, 15f, ringPaint)
                if (item.done) {
                    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = inkColor
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(padding + 18f, cursorY + 18f, 8f, fill)
                    itemPaint.isStrikeThruText = true
                } else {
                    itemPaint.isStrikeThruText = false
                }
                canvas.drawText(item.text, padding + 52f, cursorY + 30f, itemPaint)
                cursorY += 58f
            }
            cursorY += 24f
        }

        // Blocks for this page
        val blocks = if (note.slidePagesEnabled) {
            note.blocks.filter { it.pageIndex == pageIndex }
        } else {
            note.blocks
        }

        for (block in blocks) {
            if (cursorY > PAGE_HEIGHT - 140f) break
            when (block.type) {
                "divider" -> {
                    val linePaint = Paint().apply {
                        color = mutedColor
                        strokeWidth = 2f
                        alpha = 110
                    }
                    canvas.drawLine(padding, cursorY + 16f, PAGE_WIDTH - padding, cursorY + 16f, linePaint)
                    cursorY += 40f
                }
                "image", "image_slide" -> {
                    val firstRef = block.imageRefs.firstOrNull()
                    if (firstRef != null) {
                        val bmp = ImageStorageHelper.loadBitmap(context, firstRef)
                        if (bmp != null) {
                            val ratio = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
                            val targetW = contentWidth.toFloat()
                            val targetH = (targetW * ratio).coerceAtMost(560f)
                            val dest = RectF(padding, cursorY, padding + targetW, cursorY + targetH)
                            canvas.drawBitmap(bmp, null, dest, null)
                            bmp.recycle()
                            cursorY += targetH + 28f
                        }
                    }
                }
                else -> {
                    val text = when (block.type) {
                        "voice" -> "🎙 Voice Transcript: ${block.transcript.ifBlank { block.text }}"
                        "reminder" -> "⏰ Reminder: ${block.reminderLabel.ifBlank { block.text }}"
                        "timer" -> "⏱ Timer: ${block.timerDurationSec / 60}m ${block.timerDurationSec % 60}s"
                        else -> block.text
                    }
                    if (text.isNotBlank()) {
                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = inkColor
                            textSize = (block.fontSize * 2.15f).coerceIn(26f, 52f)
                            typeface = Typeface.create(
                                when (block.fontStyle) {
                                    "serif" -> Typeface.SERIF
                                    "mono" -> Typeface.MONOSPACE
                                    else -> Typeface.SANS_SERIF
                                },
                                when {
                                    block.bold && block.italic -> Typeface.BOLD_ITALIC
                                    block.bold || block.type == "heading" -> Typeface.BOLD
                                    block.italic || block.type == "quote" -> Typeface.ITALIC
                                    else -> Typeface.NORMAL
                                }
                            )
                        }
                        val layout = StaticLayout.Builder.obtain(
                            text,
                            0,
                            text.length,
                            paint,
                            contentWidth
                        ).setLineSpacing(10f, 1.15f).build()
                        canvas.save()
                        canvas.translate(padding, cursorY)
                        layout.draw(canvas)
                        canvas.restore()
                        cursorY += layout.height + 28f
                    }
                }
            }
        }

        // Draw freehand strokes for this page
        val strokes = note.strokes.filter { !note.slidePagesEnabled || it.pageIndex == pageIndex }
        for (stroke in strokes) {
            if (stroke.points.size < 2 || stroke.tip == "eraser") continue
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = parseHexColor(stroke.colorHex).toArgb()
                alpha = (stroke.opacity.coerceIn(0.1, 1.0) * 255).toInt()
                strokeWidth = (stroke.widthPx * 2.0).toFloat()
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path()
            stroke.points.forEachIndexed { i, pt ->
                val px = (pt.x * PAGE_WIDTH).toFloat()
                val py = (pt.y * PAGE_HEIGHT).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            canvas.drawPath(path, paint)
        }
    }
}
