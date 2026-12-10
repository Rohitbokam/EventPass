package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.EventEntity
import com.example.ui.viewmodel.GuestInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object GoogleFormHelper {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Generates a web URL or deep-link to create/open a Google Form for collecting guest registration.
     */
    fun createGoogleFormWebUrl(eventTitle: String): String {
        return "https://docs.google.com/forms/create"
    }

    /**
     * Generates a pre-formatted registration form share message that organizers can copy
     * or post to attendees.
     */
    fun formatFormInvitationText(event: EventEntity, formUrl: String): String {
        return buildString {
            append("EVENT REGISTRATION: ").append(event.title).append("\n\n")
            append("Please fill out this quick form to receive your official Morse Code Admission Pass:\n")
            append(formUrl).append("\n\n")
            append("Date: ").append(event.date).append("\n")
            append("Venue: ").append(event.venue).append("\n\n")
            append("Upon registration, your personalized digital pass will be dispatched automatically to your SMS/Email!\n\n")
            append("— Powered by EventPass")
        }
    }

    /**
     * Launches browser or Google Forms app to create a new form.
     */
    fun launchGoogleFormsCreator(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://docs.google.com/forms/u/0/create")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://forms.google.com")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    /**
     * Converts common Google Sheets & Google Forms URLs into a direct CSV export URL.
     */
    fun normalizeToCsvExportUrl(inputUrl: String): String {
        val trimmed = inputUrl.trim()
        if (trimmed.contains("tqx=out:csv") || trimmed.contains("export?format=csv") || trimmed.endsWith(".csv")) {
            return trimmed
        }

        // Example: https://docs.google.com/spreadsheets/d/1BxiMVs0XRA5nFMdKvBdBZjgmUUqptlbs74OgvE2upms/edit#gid=0
        val spreadsheetIdRegex = Regex("/spreadsheets/d/([a-zA-Z0-9_-]+)")
        val match = spreadsheetIdRegex.find(trimmed)
        if (match != null) {
            val id = match.groupValues[1]
            val gidMatch = Regex("[#&?]gid=([0-9]+)").find(trimmed)
            val gidParam = if (gidMatch != null) "&gid=${gidMatch.groupValues[1]}" else ""
            return "https://docs.google.com/spreadsheets/d/$id/export?format=csv$gidParam"
        }

        return trimmed
    }

    /**
     * Fetches live CSV data from a published Google Sheet or Google Form responses URL.
     */
    suspend fun fetchGoogleFormResponses(url: String): Result<SpreadsheetParseResult> = withContext(Dispatchers.IO) {
        try {
            val csvUrl = normalizeToCsvExportUrl(url)
            val request = Request.Builder()
                .url(csvUrl)
                .header("User-Agent", "Mozilla/5.0 (Android; Mobile) EventPass/2026")
                .build()

            val response = httpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${response.code}: Failed to download sheet responses."))
            }

            val body = response.body?.string()
            if (body.isNullOrBlank()) {
                return@withContext Result.failure(Exception("Downloaded Google Sheet was empty."))
            }

            val parsed = SpreadsheetParser.parseCsvText(body, "Google Form Sync")
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
