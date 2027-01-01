package com.lowbottgames.costsplitter.ui.share

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

private const val Width = 1190
private const val Height = 1684
private const val Margin = 80

internal suspend fun summaryPdf(text: String, measurer: TextMeasurer): ByteArray {
    val pages = mutableListOf<ByteArray>()
    val image = ImageBitmap(Width, Height)
    val canvas = Canvas(image)
    val background = Paint().apply { color = Color.White }
    val pixels = IntArray(Width * Height)
    var top = Margin

    suspend fun finishPage() {
        image.readPixels(pixels)
        pages += withContext(Dispatchers.Default) { encodeGrayscale(pixels) }
        top = Margin
        canvas.drawRect(0f, 0f, Width.toFloat(), Height.toFloat(), background)
        yield()
    }

    canvas.drawRect(0f, 0f, Width.toFloat(), Height.toFloat(), background)
    for ((index, line) in text.lineSequence().withIndex()) {
        if (line.isBlank()) {
            top += 18
            continue
        }
        val layout = measurer.measure(
            text = line,
            style = if (index == 0) {
                TextStyle(fontSize = 36.sp, fontWeight = FontWeight.Bold)
            } else TextStyle(fontSize = 23.sp),
            density = Density(1f),
            constraints = Constraints(maxWidth = Width - 2 * Margin)
        )
        for (i in 0 until layout.lineCount) {
            val start = layout.getLineTop(i)
            val height = (layout.getLineBottom(i) - start).toInt() + 1
            if (top + height > Height - Margin) finishPage()
            canvas.save()
            canvas.clipRect(0f, top.toFloat(), Width.toFloat(), (top + height).toFloat())
            canvas.translate(Margin.toFloat(), top - start)
            layout.multiParagraph.paint(canvas, Color.Black)
            canvas.restore()
            top += height
        }
        top += 7
    }
    finishPage()
    return pdfDocument(pages)
}

private fun encodeGrayscale(pixels: IntArray): ByteArray {
    val data = ByteArray(pixels.size * 2 + 1)
    var offset = 0
    var i = 0
    while (i < pixels.size) {
        val gray = pixels[i].toByte()
        var count = 1
        while (count < 128 && i + count < pixels.size && pixels[i + count].toByte() == gray) count++
        data[offset++] = if (count == 1) 0 else (257 - count).toByte()
        data[offset++] = gray
        i += count
    }
    data[offset++] = 128.toByte()
    return data.copyOf(offset)
}

internal fun pdfDocument(pages: List<ByteArray>): ByteArray {
    val parts = mutableListOf<ByteArray>()
    val offsets = mutableListOf<Int>()
    var length = 0
    fun add(bytes: ByteArray) {
        parts += bytes
        length += bytes.size
    }
    fun write(text: String) = add(text.encodeToByteArray())
    fun obj(body: String, data: ByteArray? = null) {
        offsets += length
        write("${offsets.size} 0 obj\n<< $body")
        if (data == null) {
            write(" >>\n")
        } else {
            write(" /Length ${data.size} >>\nstream\n")
            add(data)
            write("\nendstream\n")
        }
        write("endobj\n")
    }
    write("%PDF-1.4\n")
    obj("/Type /Catalog /Pages 2 0 R")
    val kids = pages.indices.joinToString(" ") { "${3 + 3 * it} 0 R" }
    obj("/Type /Pages /Count ${pages.size} /Kids [$kids]")
    pages.forEachIndexed { index, page ->
        val id = 3 + 3 * index
        obj(
            "/Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents ${id + 1} 0 R " +
                "/Resources << /XObject << /Im ${id + 2} 0 R >> >>"
        )
        obj("", "q 595 0 0 842 0 0 cm /Im Do Q".encodeToByteArray())
        obj(
            "/Type /XObject /Subtype /Image /Width $Width /Height $Height /ColorSpace /DeviceGray " +
                "/BitsPerComponent 8 /Filter /RunLengthDecode",
            page
        )
    }
    val start = length
    write("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
    offsets.forEach { write("${it.toString().padStart(10, '0')} 00000 n \n") }
    write("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$start\n%%EOF\n")
    val file = ByteArray(length)
    var position = 0
    parts.forEach {
        it.copyInto(file, position)
        position += it.size
    }
    return file
}
