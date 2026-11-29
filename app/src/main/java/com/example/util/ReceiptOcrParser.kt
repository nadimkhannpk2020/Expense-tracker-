package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.local.CategoryEntity
import com.example.data.model.PaymentMethod
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ScannedReceiptData(
    val merchantName: String,
    val totalAmount: Double,
    val taxAmount: Double,
    val dateMillis: Long,
    val paymentMethod: PaymentMethod,
    val recognizedItems: List<String>,
    val suggestedCategoryId: Long?,
    val suggestedCategoryName: String,
    val rawOcrText: String,
    val confidencePercent: Int
)

object ReceiptOcrParser {

    suspend fun scanImageUri(
        context: Context,
        uri: Uri,
        expenseCategories: List<CategoryEntity>
    ): Result<ScannedReceiptData> = runCatching {
        val inputImage = InputImage.fromFilePath(context, uri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val rawText = suspendCancellableCoroutine<String> { cont ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    cont.resume(visionText.text)
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }
        parseRawReceiptText(rawText, expenseCategories)
    }

    fun parseRawReceiptText(
        rawText: String,
        expenseCategories: List<CategoryEntity>
    ): ScannedReceiptData {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val lower = rawText.lowercase(Locale.getDefault())

        // 1. Merchant Name: first non-numeric meaningful line
        val merchantName = lines.firstOrNull { line ->
            line.length >= 3 &&
                !line.lowercase(Locale.getDefault()).startsWith("tax invoice") &&
                !line.lowercase(Locale.getDefault()).startsWith("receipt") &&
                !line.lowercase(Locale.getDefault()).startsWith("gstin") &&
                line.count { it.isLetter() } >= 3
        }?.take(48) ?: "Scanned Receipt"

        // 2. Total Amount: look for "Grand Total", "Net Total", "Total", "Amount Payable"
        val totalRegex = Regex(
            """(?:grand\s*total|net\s*total|total\s*amount|amount\s*payable|bill\s*total|total)\s*[:\-]?\s*(?:₹|rs\.?|inr)?\s*(\d{1,3}(?:,\d{2,3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""",
            RegexOption.IGNORE_CASE
        )
        val totalFromLabel = totalRegex.findAll(rawText)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .maxOrNull()

        val fallbackLargestAmount = Regex("""(?:₹|rs\.?)\s*(\d{1,3}(?:,\d{2,3})*(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
            .findAll(rawText)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .maxOrNull()
            ?: Regex("""\b(\d{1,6}\.\d{2})\b""")
                .findAll(rawText)
                .mapNotNull { it.groupValues[1].toDoubleOrNull() }
                .maxOrNull()
            ?: 0.0

        val totalAmount = totalFromLabel ?: fallbackLargestAmount

        // 3. Tax Amount (GST, CGST, SGST, IGST, VAT, Tax)
        val taxRegex = Regex(
            """(?:cgst|sgst|igst|gst|vat|tax)\s*(?:\(\d+%?\)|\d+%)?\s*[:\-]?\s*(?:₹|rs\.?)?\s*(\d+(?:,\d{2,3})*(?:\.\d{1,2})?)""",
            RegexOption.IGNORE_CASE
        )
        val taxValues = taxRegex.findAll(rawText)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it > 0.0 && (totalAmount == 0.0 || it < totalAmount) }
            .toList()
        val taxAmount = if (taxValues.isNotEmpty()) taxValues.sum() else 0.0

        // 4. Date extraction
        val dateMillis = extractReceiptDate(rawText) ?: System.currentTimeMillis()

        // 5. Payment method
        val paymentMethod = when {
            lower.contains("upi") || lower.contains("gpay") || lower.contains("paytm") || lower.contains("phonepe") -> PaymentMethod.UPI
            lower.contains("visa") || lower.contains("mastercard") || lower.contains("rupay") || lower.contains("card") -> PaymentMethod.CARD
            lower.contains("cash") -> PaymentMethod.CASH
            else -> PaymentMethod.UPI
        }

        // 6. Line items extraction (lines containing text + price, excluding totals/taxes)
        val skipWords = listOf("total", "subtotal", "tax", "gst", "cgst", "sgst", "round", "change", "cash", "balance", "invoice", "gstin")
        val itemRegex = Regex("""^([A-Za-z][A-Za-z0-9\s\(\)\.\-]{2,32})\s+.*?(?:₹|rs\.?)?\s*(\d+(?:\.\d{1,2})?)$""", RegexOption.IGNORE_CASE)
        val items = lines.mapNotNull { line ->
            val low = line.lowercase(Locale.getDefault())
            if (skipWords.any { low.contains(it) }) return@mapNotNull null
            val m = itemRegex.find(line)
            m?.groupValues?.getOrNull(1)?.trim()
        }.distinct().take(8)

        // 7. Category suggestion using VoiceExpenseParser keywords
        val parsedGuess = VoiceExpenseParser.parse("$merchantName ${items.joinToString(" ")}", expenseCategories)

        var confidence = 55
        if (merchantName != "Scanned Receipt") confidence += 15
        if (totalAmount > 0.0) confidence += 20
        if (items.isNotEmpty()) confidence += 6
        if (taxAmount > 0.0) confidence += 3

        return ScannedReceiptData(
            merchantName = merchantName,
            totalAmount = totalAmount,
            taxAmount = taxAmount,
            dateMillis = dateMillis,
            paymentMethod = paymentMethod,
            recognizedItems = items,
            suggestedCategoryId = parsedGuess.matchedCategoryId,
            suggestedCategoryName = parsedGuess.matchedCategoryName,
            rawOcrText = rawText,
            confidencePercent = confidence.coerceAtMost(99)
        )
    }

    private fun extractReceiptDate(text: String): Long? {
        val patterns = listOf(
            Regex("""\b(\d{2}/\d{2}/\d{4})\b""") to "dd/MM/yyyy",
            Regex("""\b(\d{2}-\d{2}-\d{4})\b""") to "dd-MM-yyyy",
            Regex("""\b(\d{4}-\d{2}-\d{2})\b""") to "yyyy-MM-dd",
            Regex("""\b(\d{1,2}\s+[A-Za-z]{3}\s+\d{4})\b""") to "dd MMM yyyy"
        )
        for ((regex, fmt) in patterns) {
            val found = regex.find(text)?.groupValues?.getOrNull(1) ?: continue
            runCatching {
                val sdf = SimpleDateFormat(fmt, Locale.ENGLISH).apply { isLenient = false }
                return sdf.parse(found)?.time
            }
        }
        return null
    }
}
