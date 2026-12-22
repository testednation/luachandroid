package com.example.integration

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.calendar.CityLocation
import com.example.calendar.DayDetails
import com.example.calendar.ShabbatTimes
import com.example.calendar.ZmanimEngine
import com.example.ui.theme.CoverColorway
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a crisp archival stationery Shabbat & Parasha Share Card PNG to app cache
 * and launches a native Android ACTION_SEND share sheet via FileProvider (zero storage permissions).
 */
object ShareCardGenerator {

    private data class CardPalette(
        val bgHex: String,
        val cardHex: String,
        val primaryHex: String,
        val goldHex: String,
        val textHex: String,
        val mutedHex: String
    )

    fun buildShabbatShareIntent(
        context: Context,
        shabbat: ShabbatTimes,
        todayDetails: DayDetails,
        location: CityLocation,
        colorway: CoverColorway
    ): Result<Intent> {
        return runCatching {
            val width = 1080
            val height = 1350
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val (bgHex, cardHex, primaryHex, goldHex, textHex, mutedHex) = when (colorway) {
                CoverColorway.ENCHANTED_FOREST -> CardPalette("#F8F6F0", "#FFFFFF", "#2B4A3E", "#A2792B", "#1A221E", "#5A635C")
                CoverColorway.WILD_ROSE -> CardPalette("#FAF5F1", "#FFFFFF", "#86484B", "#966B3B", "#261E1D", "#685A56")
                CoverColorway.MIDNIGHT_STARLIGHT -> CardPalette("#0D1520", "#152234", "#E5BA69", "#E5BA69", "#F2ECE1", "#B6AEA0")
                CoverColorway.NATURAL_PEARL -> CardPalette("#FAF8F4", "#FFFFFF", "#173B66", "#B37D1E", "#1D2129", "#5C564C")
            }

            // Archival paper background
            canvas.drawColor(Color.parseColor(bgHex))

            // Outer hairline archival border frame
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(goldHex)
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 36f, 36f, borderPaint)

            val innerCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(cardHex)
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(84f, 84f, width - 84f, height - 84f), 28f, 28f, innerCardPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(goldHex)
                textSize = 30f
                letterSpacing = 0.18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val serifTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(primaryHex)
                textSize = 86f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val hebrewPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(goldHex)
                textSize = 60f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(mutedHex)
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            val timeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(mutedHex)
                textSize = 30f
                letterSpacing = 0.12f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val timeValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(textHex)
                textSize = 72f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(goldHex)
                alpha = 90
                strokeWidth = 2f
            }

            val cx = width / 2f

            // Top crest
            canvas.drawText("SHABBAT SHALOM  •  שַׁבָּת שָׁלוֹם", cx, 195f, labelPaint)
            canvas.drawLine(220f, 235f, width - 220f, 235f, rulePaint)

            // Parasha title
            val parashaEnglish = shabbat.parasha?.let { "Parashat ${it.englishName}" } ?: "Shabbat Kodesh"
            val parashaHebrew = shabbat.parasha?.hebrewName ?: "שבת קודש"
            canvas.drawText(parashaEnglish, cx, 365f, serifTitlePaint)
            canvas.drawText(parashaHebrew, cx, 450f, hebrewPaint)

            // Dates & location
            canvas.drawText(
                "${shabbat.fridayDate.formatMedium()} – ${shabbat.shabbatDate.formatMedium()}",
                cx,
                535f,
                subtitlePaint
            )
            canvas.drawText(
                "${location.displayName()}  •  ${todayDetails.hebrewDate.formatEnglish()}",
                cx,
                590f,
                subtitlePaint
            )

            canvas.drawLine(180f, 655f, width - 180f, 655f, rulePaint)

            // Candle Lighting block
            val candlesText = ZmanimEngine.formatTime(shabbat.candleLightingMillis, location.timeZoneId)
            val havdalahText = ZmanimEngine.formatTime(shabbat.havdalahMillis, location.timeZoneId)

            canvas.drawText("CANDLE LIGHTING  •  הדלקת נרות", cx, 755f, timeLabelPaint)
            canvas.drawText(candlesText, cx, 845f, timeValuePaint)

            canvas.drawLine(300f, 905f, width - 300f, 905f, rulePaint)

            // Havdalah block
            canvas.drawText("SHABBAT ENDS (HAVDALAH)  •  צאת שבת", cx, 995f, timeLabelPaint)
            canvas.drawText(havdalahText, cx, 1085f, timeValuePaint)

            // Footer
            canvas.drawLine(220f, 1165f, width - 220f, 1165f, rulePaint)
            canvas.drawText("LUACH JEWISH CALENDAR & PLANNER", cx, 1225f, labelPaint)

            val shareDir = File(context.cacheDir, "share_cards").apply { mkdirs() }
            val outFile = File(shareDir, "luach_shabbat_card.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareText = "Shabbat Shalom! $parashaEnglish in ${location.name} — Candles: $candlesText, Havdalah: $havdalahText."
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}
