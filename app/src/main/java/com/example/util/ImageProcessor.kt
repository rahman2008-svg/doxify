package com.example.util

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

object ImageProcessor {

    // Crop corners representing points on a bitmap
    data class CropCorner(val x: Float, val y: Float)

    /**
     * Warps a bitmap using 4-point perspective correction (using native setPolyToPoly).
     */
    fun warpPerspective(
        source: Bitmap,
        topLeft: CropCorner,
        topRight: CropCorner,
        bottomRight: CropCorner,
        bottomLeft: CropCorner
    ): Bitmap {
        // Calculate dynamic width and height based on the average distances of edges
        val widthTop = distance(topLeft, topRight)
        val widthBottom = distance(bottomLeft, bottomRight)
        val targetWidth = (widthTop + widthBottom) / 2f

        val heightLeft = distance(topLeft, bottomLeft)
        val heightRight = distance(topRight, bottomRight)
        val targetHeight = (heightLeft + heightRight) / 2f

        val destWidth = targetWidth.coerceAtLeast(100f)
        val destHeight = targetHeight.coerceAtLeast(100f)

        val destBitmap = Bitmap.createBitmap(destWidth.toInt(), destHeight.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(destBitmap)

        val srcPoints = floatArrayOf(
            topLeft.x, topLeft.y,
            topRight.x, topRight.y,
            bottomRight.x, bottomRight.y,
            bottomLeft.x, bottomLeft.y
        )

        val dstPoints = floatArrayOf(
            0f, 0f,
            destWidth, 0f,
            destWidth, destHeight,
            0f, destHeight
        )

        val matrix = Matrix()
        matrix.setPolyToPoly(srcPoints, 0, dstPoints, 0, 4)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, matrix, paint)

        return destBitmap
    }

    private fun distance(p1: CropCorner, p2: CropCorner): Float {
        val dx = p1.x - p2.x
        val dy = p1.y - p2.y
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    /**
     * Applies filters like Magic Color, Grayscale, B&W, or Lighten offline.
     */
    fun applyFilter(source: Bitmap, filterName: String): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, source.config ?: Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val colorMatrix = ColorMatrix()
        when (filterName) {
            "Magic Color" -> {
                // Boost contrast, saturation, and brightness for document clarity
                val contrast = 1.35f
                val brightness = 15f
                val saturation = 1.25f

                // Saturation matrix
                val satMatrix = ColorMatrix()
                satMatrix.setSaturation(saturation)

                // Contrast/brightness matrix
                val cm = floatArrayOf(
                    contrast, 0f, 0f, 0f, brightness,
                    0f, contrast, 0f, 0f, brightness,
                    0f, 0f, contrast, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
                val cbMatrix = ColorMatrix(cm)
                cbMatrix.postConcat(satMatrix)
                colorMatrix.set(cbMatrix)
            }
            "Grayscale" -> {
                colorMatrix.setSaturation(0f)
            }
            "B&W" -> {
                // High contrast binary-like thresholding to simulate photocopier
                val grayscale = ColorMatrix()
                grayscale.setSaturation(0f)

                // High-contrast matrix: very steep slope around mid-gray
                val contrast = 3.5f
                val translation = -230f // Pull background to white
                val cm = floatArrayOf(
                    contrast, 0f, 0f, 0f, translation,
                    0f, contrast, 0f, 0f, translation,
                    0f, 0f, contrast, 0f, translation,
                    0f, 0f, 0f, 1f, 0f
                )
                val contrastMatrix = ColorMatrix(cm)
                contrastMatrix.postConcat(grayscale)
                colorMatrix.set(contrastMatrix)
            }
            "Lighten" -> {
                // Enhance brightness slightly to clear shadows
                val brightness = 35f
                val cm = floatArrayOf(
                    1f, 0f, 0f, 0f, brightness,
                    0f, 1f, 0f, 0f, brightness,
                    0f, 0f, 1f, 0f, brightness,
                    0f, 0f, 0f, 1f, 0f
                )
                colorMatrix.set(cm)
            }
            else -> {
                // "Original" - No filter
                return source
            }
        }

        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    /**
     * Loads a bitmap from a file path.
     */
    fun loadBitmapFromFile(path: String): Bitmap? {
        return try {
            BitmapFactory.decodeFile(path)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Loads a bitmap from a Uri.
     */
    fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        var inputStream: InputStream? = null
        return try {
            inputStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            inputStream?.close()
        }
    }

    /**
     * Saves a bitmap to the app's internal files directory and returns its absolute path.
     */
    fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap, prefix: String = "scan"): String? {
        return try {
            val directory = File(context.filesDir, "scanned_docs")
            if (!directory.exists()) {
                directory.mkdirs()
            }
            val fileName = "${prefix}_${UUID.randomUUID()}.jpg"
            val file = File(directory, fileName)
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.flush()
            out.close()
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generates a high-quality PDF from a list of page image file paths.
     */
    fun generatePdf(context: Context, imagePaths: List<String>, pdfFileName: String): File? {
        if (imagePaths.isEmpty()) return null

        val pdfDocument = PdfDocument()

        try {
            for ((index, path) in imagePaths.withIndex()) {
                val bitmap = loadBitmapFromFile(path) ?: continue

                // We want standard A4 size (approx 595 x 842 points) or use the image size directly.
                // It is best to create page size matching image dimensions or bounded by standard dimensions.
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, index + 1).create()
                val page = pdfDocument.startPage(pageInfo)

                val canvas = page.canvas
                val paint = Paint()
                canvas.drawBitmap(bitmap, 0f, 0f, paint)

                pdfDocument.finishPage(page)
                bitmap.recycle()
            }

            // Save PDF to shared documents/cache directory
            val outputDir = File(context.cacheDir, "generated_pdfs")
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }

            val pdfFile = File(outputDir, if (pdfFileName.endsWith(".pdf")) pdfFileName else "$pdfFileName.pdf")
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            outputStream.close()

            return pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        } finally {
            pdfDocument.close()
        }
    }
}
