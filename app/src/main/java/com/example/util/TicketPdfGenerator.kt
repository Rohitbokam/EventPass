package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.EventEntity
import com.example.data.model.GuestTicketEntity
import java.io.File
import java.io.FileOutputStream

object TicketPdfGenerator {

    /**
     * Creates a high-definition, clean editorial PDF document for the guest pass.
     * All surrounding framing boxes and nested border boxes are completely removed
     * for a clean, typography-focused editorial layout.
     */
    fun generateTicketPdf(
        context: Context,
        guest: GuestTicketEntity,
        event: EventEntity
    ): File? {
        return try {
            val pdfDir = File(context.cacheDir, "tickets")
            if (!pdfDir.exists()) {
                pdfDir.mkdirs()
            }

            val safeGuestName = guest.guestName.replace(Regex("[^a-zA-Z0-9]"), "_")
            val safeEventTitle = event.title.replace(Regex("[^a-zA-Z0-9]"), "_").take(20)
            val pdfFile = File(pdfDir, "MorseTicket_${safeGuestName}_${safeEventTitle}.pdf")

            val document = PdfDocument()

            // Page dimensions: 600 x 920 points
            val pageWidth = 600
            val pageHeight = 920
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Pure White Background
            val bgPaint = Paint().apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

            val startX = 48f
            val endX = pageWidth - 48f

            // 1. Editorial Header (No background boxes)
            val categoryPaint = Paint().apply {
                color = Color.rgb(113, 113, 122)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.15f
                isAntiAlias = true
            }
            canvas.drawText("EVENTPASS • OFFICIAL ADMISSION", startX, 60f, categoryPaint)

            // Event Title
            val titlePaint = Paint().apply {
                color = Color.rgb(24, 24, 27)
                textSize = 28f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val displayTitle = if (event.title.length > 36) event.title.take(34) + "..." else event.title
            canvas.drawText(displayTitle, startX, 100f, titlePaint)

            // Venue Subtitle
            val venuePaint = Paint().apply {
                color = Color.rgb(113, 113, 122)
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                isAntiAlias = true
            }
            val displayVenue = if (event.venue.length > 46) event.venue.take(44) + "..." else event.venue
            canvas.drawText(displayVenue, startX, 126f, venuePaint)

            // Clean Divider Line
            val dividerPaint = Paint().apply {
                color = Color.rgb(228, 228, 231)
                strokeWidth = 1.5f
                isAntiAlias = true
            }
            canvas.drawLine(startX, 150f, endX, 150f, dividerPaint)

            // 2. Guest & Schedule Information (Clean text, no boxes)
            val labelPaint = Paint().apply {
                color = Color.rgb(113, 113, 122)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.12f
                isAntiAlias = true
            }
            val valuePaint = Paint().apply {
                color = Color.rgb(24, 24, 27)
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }

            // Attendee Name
            canvas.drawText("ATTENDEE GUEST", startX, 186f, labelPaint)
            val guestNamePaint = Paint().apply {
                color = Color.rgb(24, 24, 27)
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
            }
            canvas.drawText(guest.guestName, startX, 222f, guestNamePaint)

            // Date & Time
            canvas.drawText("DATE & TIME", startX, 268f, labelPaint)
            canvas.drawText("${event.date} • ${event.time}", startX, 292f, valuePaint)

            // Venue
            canvas.drawText("LOCATION", startX, 336f, labelPaint)
            canvas.drawText(event.venue, startX, 360f, valuePaint)

            // Status
            canvas.drawText("ADMISSION STATUS", startX, 404f, labelPaint)
            val statusColor = if (guest.isVerified) Color.rgb(16, 185, 129) else Color.rgb(24, 24, 27)
            val statusPaint = Paint().apply {
                color = statusColor
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
                isAntiAlias = true
            }
            canvas.drawText(if (guest.isVerified) "CHECKED IN • VERIFIED ✓" else "VALID FOR SINGLE ADMISSION", startX, 428f, statusPaint)

            // Dashed Perforation Line
            val dashedPaint = Paint().apply {
                color = Color.rgb(212, 212, 216)
                strokeWidth = 1.5f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(8f, 8f), 0f)
                isAntiAlias = true
            }
            canvas.drawLine(startX, 470f, endX, 470f, dashedPaint)

            // 3. Morse Code & Optical QR Code (Unboxed)
            val morseDisplay = MorseCodeHelper.textToMorseDisplay(guest.qrToken.take(14))
            val morseBitmap = MorseCodeHelper.generateMorseBitmap(
                morseContent = morseDisplay,
                tokenLabel = guest.qrToken,
                width = 520,
                height = 200
            )

            val morseLeft = (pageWidth - 520f) / 2f
            val morseTop = 500f
            canvas.drawBitmap(morseBitmap, morseLeft, morseTop, null)

            // 4. Token Typography and Instructions (Unboxed)
            val morseTextPaint = Paint().apply {
                color = Color.rgb(24, 24, 27)
                textSize = 17f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText(morseDisplay, 300f, morseTop + 240f, morseTextPaint)

            val tokenPaint = Paint().apply {
                color = Color.rgb(113, 113, 122)
                textSize = 13f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.12f
                isAntiAlias = true
            }
            canvas.drawText("TOKEN: ${guest.qrToken.uppercase()} • TICKET #${guest.id.toString().padStart(5, '0')}", 300f, morseTop + 268f, tokenPaint)

            // Footer note
            val footerTextPaint = Paint().apply {
                color = Color.rgb(161, 161, 170)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            canvas.drawText("Present this ticket at the venue entrance for optical scanner verification.", 300f, morseTop + 312f, footerTextPaint)
            canvas.drawText("Verifiable Single-Use Admission Pass • Generated by EventPass", 300f, morseTop + 330f, footerTextPaint)

            document.finishPage(page)

            val fos = FileOutputStream(pdfFile)
            document.writeTo(fos)
            fos.flush()
            fos.close()
            document.close()

            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Generates clean LaTeX document ticket code without boxes.
     */
    fun generateLatexTicketCode(guest: GuestTicketEntity, event: EventEntity): String {
        val safeTitle = event.title.replace("&", "\\&").replace("_", "\\_")
        val safeGuest = guest.guestName.replace("&", "\\&").replace("_", "\\_")
        val safeVenue = event.venue.replace("&", "\\&").replace("_", "\\_")
        val safeDate = event.date.replace("&", "\\&").replace("_", "\\_")
        val safeTime = event.time.replace("&", "\\&").replace("_", "\\_")
        val token = guest.qrToken
        val morseCode = MorseCodeHelper.textToMorseDisplay(token.take(14))

        return """
\documentclass[12pt]{article}
\usepackage[a5paper,landscape,margin=1.2cm]{geometry}
\usepackage{tikz}
\usepackage{xcolor}

\definecolor{ticketdark}{HTML}{18181B}
\definecolor{ticketgray}{HTML}{71717A}

\begin{document}
\pagestyle{empty}

\begin{tikzpicture}[remember picture,overlay]
  % Clean Header
  \node[ticketgray, font=\scriptsize\bfseries, anchor=west] at (1.5,-1.2) {EVENTPASS $\bullet$ OFFICIAL ADMISSION};
  \node[ticketdark, font=\huge\bfseries, anchor=west] at (1.5,-2.2) {$safeTitle};
  \node[ticketgray, font=\small, anchor=west] at (1.5,-3.0) {$safeVenue};

  % Divider
  \draw[dashed, line width=1pt, draw=ticketgray] (1.5,-3.8) -- (19.0,-3.8);

  % Attendee Details
  \node[ticketgray, font=\scriptsize\bfseries, anchor=west] at (1.5,-4.8) {ATTENDEE GUEST};
  \node[ticketdark, font=\LARGE\bfseries, anchor=west] at (1.5,-5.8) {$safeGuest};

  \node[ticketgray, font=\scriptsize\bfseries, anchor=west] at (1.5,-7.0) {DATE \& TIME};
  \node[ticketdark, font=\normalsize\bfseries, anchor=west] at (1.5,-7.8) {$safeDate \quad \bullet \quad $safeTime};

  \node[ticketgray, font=\scriptsize\bfseries, anchor=west] at (1.5,-9.0) {VENUE LOCATION};
  \node[ticketdark, font=\normalsize\bfseries, anchor=west] at (1.5,-9.8) {$safeVenue};

  % Morse Code Stub
  \node[ticketgray, font=\scriptsize\bfseries, anchor=center] at (15.5,-4.8) {MORSE PASS STUB};
  \node[ticketdark, font=\Large\ttfamily\bfseries, anchor=center] at (15.5,-6.6) {$morseCode};
  \node[ticketdark, font=\footnotesize\ttfamily\bfseries, anchor=center] at (15.5,-8.4) {TOKEN: $token};
  \node[ticketgray, font=\tiny, anchor=center] at (15.5,-10.0) {Single-Use Entry $\bullet$ Optical Morse Scan};
\end{tikzpicture}

\end{document}
""".trimIndent()
    }

    fun shareTicketPdf(
        context: Context,
        guest: GuestTicketEntity,
        event: EventEntity
    ) {
        shareTicketPdfViaDriveOrApps(context, guest, event)
    }

    fun shareTicketPdfViaDriveOrApps(
        context: Context,
        guest: GuestTicketEntity,
        event: EventEntity
    ) {
        val pdfFile = generateTicketPdf(context, guest, event)
        if (pdfFile == null || !pdfFile.exists()) {
            Toast.makeText(context, "Could not generate Morse Ticket PDF", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val fileUri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, fileUri)
                putExtra(Intent.EXTRA_SUBJECT, "Morse Admission Pass: ${event.title} - ${guest.guestName}")
                putExtra(
                    Intent.EXTRA_TEXT,
                    """
                    Morse Code Admission Pass for ${guest.guestName}
                    Event: ${event.title}
                    Date: ${event.date}
                    Time: ${event.time}
                    Venue: ${event.venue}
                    Token: ${guest.qrToken}
                    """.trimIndent()
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(shareIntent, "Share Morse Ticket Pass (Save to Google Drive)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Sharing failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
