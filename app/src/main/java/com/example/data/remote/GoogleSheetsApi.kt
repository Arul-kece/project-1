package com.example.data.remote

import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.net.URI
import java.util.concurrent.TimeUnit

object SheetsUrlValidator {
    private val ALLOWED_SCRIPT_HOSTS = setOf(
        "script.google.com",
        "script.googleusercontent.com"
    )

    fun validateAppsScriptUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("URL Google Apps Script tidak boleh kosong."))
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return Result.failure(IllegalArgumentException("Format URL tidak valid."))
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("URL wajib menggunakan HTTPS."))
        }
        val host = uri.host?.lowercase().orEmpty()
        if (host !in ALLOWED_SCRIPT_HOSTS) {
            return Result.failure(
                IllegalArgumentException("Host harus berupa script.google.com (Google Apps Script Web App).")
            )
        }
        if (!trimmed.contains("/macros/")) {
            return Result.failure(
                IllegalArgumentException("Pastikan memakai URL deployment Web App (/macros/s/.../exec).")
            )
        }
        return Result.success(trimmed)
    }

    fun validateSpreadsheetId(rawId: String): Result<String> {
        val trimmed = rawId.trim()
        val idRegex = Regex("^[a-zA-Z0-9-_]{20,80}$")
        return if (idRegex.matches(trimmed)) {
            Result.success(trimmed)
        } else {
            Result.failure(IllegalArgumentException("Format Spreadsheet ID tidak valid."))
        }
    }
}

@JsonClass(generateAdapter = true)
data class SheetsValueRange(
    val range: String? = null,
    val majorDimension: String = "ROWS",
    val values: List<List<String>>
)

@JsonClass(generateAdapter = true)
data class CreateSpreadsheetRequest(
    val properties: SpreadsheetProperties,
    val sheets: List<SheetDefinition>
)

@JsonClass(generateAdapter = true)
data class SpreadsheetProperties(
    val title: String
)

@JsonClass(generateAdapter = true)
data class SheetDefinition(
    val properties: SheetProperties
)

@JsonClass(generateAdapter = true)
data class SheetProperties(
    val title: String
)

@JsonClass(generateAdapter = true)
data class CreateSpreadsheetResponse(
    val spreadsheetId: String,
    val spreadsheetUrl: String? = null
)

interface GoogleSheetsService {
    @POST
    suspend fun postToAppsScript(
        @Url scriptUrl: String,
        @Body payload: RequestBody
    ): Response<ResponseBody>

    @POST("v4/spreadsheets/{spreadsheetId}/values/{range}:append")
    suspend fun appendValues(
        @Header("Authorization") bearerToken: String,
        @Path("spreadsheetId") spreadsheetId: String,
        @Path("range") range: String,
        @Query("valueInputOption") valueInputOption: String = "USER_ENTERED",
        @Body body: SheetsValueRange
    ): Response<ResponseBody>

    @POST("v4/spreadsheets")
    suspend fun createSpreadsheet(
        @Header("Authorization") bearerToken: String,
        @Body body: CreateSpreadsheetRequest
    ): Response<CreateSpreadsheetResponse>
}

object GoogleSheetsClientFactory {
    fun create(): GoogleSheetsService {
        // Security: Never attach body/header HTTP logging interceptor to protect OAuth tokens.
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        return Retrofit.Builder()
            .baseUrl("https://sheets.googleapis.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GoogleSheetsService::class.java)
    }
}

const val GOOGLE_APPS_SCRIPT_TEMPLATE = """function doPost(e) {
  try {
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var data = JSON.parse(e.postData.contents);
    var type = data.entityType || 'TRANSACTION';

    if (type === 'PING') {
      return ContentService.createTextOutput(JSON.stringify({ ok: true, message: 'Terhubung ke ' + ss.getName() }))
        .setMimeType(ContentService.MimeType.JSON);
    }

    if (type === 'TRANSACTION') {
      var sheet = getOrCreateSheet(ss, 'Transaksi', ['ID', 'Waktu', 'Tipe', 'Judul', 'Kategori', 'Nominal (Rp)', 'Rekening', 'Metode', 'Aksi']);
      sheet.appendRow([data.entityId, data.timestampIso, data.type, data.title, data.category, data.amount, data.account, data.paymentMethod, data.action]);
    } else if (type === 'AUTO_SPLIT') {
      var sheet = getOrCreateSheet(ss, 'AutoSplit', ['Waktu', 'Pos Anggaran', 'Persentase (%)', 'Rekening Tujuan', 'Nominal (Rp)']);
      (data.allocations || []).forEach(function(item) {
        sheet.appendRow([data.timestampIso, item.name, item.percentage, item.targetAccount, item.amount]);
      });
    } else if (type === 'INSTALLMENT' || type === 'INSTALLMENT_PAYMENT') {
      var sheet = getOrCreateSheet(ss, 'Cicilan', ['ID', 'Waktu', 'Nama Cicilan', 'Lembaga', 'Nominal (Rp)', 'Tenor Terbayar', 'Total Tenor', 'Status', 'Ref']);
      sheet.appendRow([data.entityId, data.timestampIso, data.name, data.institution || '-', data.amount, data.paidTenor || 0, data.totalTenor || 0, data.status || data.action, data.referenceCode || '-']);
    } else if (type === 'TARGET') {
      var sheet = getOrCreateSheet(ss, 'TargetKeuangan', ['Waktu', 'Nama Target', 'Terkumpul (Rp)', 'Target Total (Rp)', 'Estimasi']);
      sheet.appendRow([data.timestampIso, data.name, data.collectedAmount, data.targetAmount, data.estimatedCompletion]);
    } else if (type === 'RESET_ALL') {
      var sheet = getOrCreateSheet(ss, 'LogReset', ['Waktu', 'Keterangan']);
      sheet.appendRow([data.timestampIso, 'Reset semua angka ke Rp 0']);
    }

    return ContentService.createTextOutput(JSON.stringify({ ok: true }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService.createTextOutput(JSON.stringify({ ok: false, error: err.toString() }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}

function getOrCreateSheet(ss, name, headers) {
  var sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
  }
  return sheet;
}"""
