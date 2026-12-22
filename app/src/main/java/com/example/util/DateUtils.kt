package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val isoDateFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val isoMonthFormat get() = SimpleDateFormat("yyyy-MM", Locale.US)
    private val timeFormat get() = SimpleDateFormat("hh:mm a", Locale.US)
    private val displayDateFormat get() = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val displayDateTimeFormat get() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

    fun todayIso(): String = isoDateFormat.format(Date())

    fun currentMonthIso(): String = isoMonthFormat.format(Date())

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun currentTimeDisplay(): String = timeFormat.format(Date())

    fun formatIsoDate(epochMillis: Long): String = isoDateFormat.format(Date(epochMillis))

    fun formatIsoMonth(year: Int, monthOneBased: Int): String =
        String.format(Locale.US, "%04d-%02d", year, monthOneBased)

    fun parseIsoDateToMillis(isoDate: String): Long {
        return try {
            isoDateFormat.parse(isoDate)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatDisplayDate(isoDate: String, isBengali: Boolean): String {
        return try {
            val date = isoDateFormat.parse(isoDate) ?: return isoDate
            val raw = displayDateFormat.format(date)
            if (isBengali) localizeMonthNamesBn(toBengaliDigits(raw)) else raw
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatDisplayDateTime(epochMillis: Long, isBengali: Boolean): String {
        val raw = displayDateTimeFormat.format(Date(epochMillis))
        return if (isBengali) localizeMonthNamesBn(toBengaliDigits(raw)) else raw
    }

    fun formatMonthYear(yearMonthIso: String, isBengali: Boolean): String {
        return try {
            val parts = yearMonthIso.split("-")
            val year = parts[0].toInt()
            val month = parts[1].toInt()
            val name = monthName(month, isBengali)
            val yearText = if (isBengali) toBengaliDigits(year.toString()) else year.toString()
            "$name $yearText"
        } catch (_: Exception) {
            yearMonthIso
        }
    }

    fun monthName(monthOneBased: Int, isBengali: Boolean): String {
        val bn = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val en = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val idx = (monthOneBased - 1).coerceIn(0, 11)
        return if (isBengali) bn[idx] else en[idx]
    }

    fun monthShortName(monthOneBased: Int, isBengali: Boolean): String {
        val bn = listOf(
            "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
            "জুলা", "আগস্ট", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
        )
        val en = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val idx = (monthOneBased - 1).coerceIn(0, 11)
        return if (isBengali) bn[idx] else en[idx]
    }

    /**
     * Exact rule from prompt Section 8:
     * "যেদিন গ্রাহকের বিল গ্রহণ করা হবে, পরবর্তী মাসে সেই তারিখের ঠিক একদিন আগে নোটিফিকেশন দিতে হবে।"
     * Examples:
     * - 21 Dec -> 20 Jan
     * - 15 Dec -> 14 Jan
     * - 10 Jan -> 9 Feb
     */
    fun computeNextExpectedBillDate(collectionIsoDate: String): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = parseIsoDateToMillis(collectionIsoDate)
        cal.add(Calendar.MONTH, 1)
        return isoDateFormat.format(cal.time)
    }

    fun computeReminderDate(collectionIsoDate: String): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = parseIsoDateToMillis(collectionIsoDate)
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.DAY_OF_MONTH, -1)
        return isoDateFormat.format(cal.time)
    }

    fun computeReminderTriggerMillis(reminderIsoDate: String, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = parseIsoDateToMillis(reminderIsoDate)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun extractYearMonth(isoDate: String): String =
        if (isoDate.length >= 7) isoDate.substring(0, 7) else currentMonthIso()

    fun extractYear(isoDate: String): String =
        if (isoDate.length >= 4) isoDate.substring(0, 4) else currentYear().toString()

    fun shiftMonth(yearMonthIso: String, deltaMonths: Int): String {
        val parts = yearMonthIso.split("-")
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, parts.getOrNull(0)?.toIntOrNull() ?: currentYear())
        cal.set(Calendar.MONTH, (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return isoMonthFormat.format(cal.time)
    }

    fun shiftDate(isoDate: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = parseIsoDateToMillis(isoDate)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return isoDateFormat.format(cal.time)
    }

    fun toBengaliDigits(input: String): String {
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatNumber(value: Int, isBengali: Boolean): String {
        val formatted = String.format(Locale.US, "%,d", value)
        return if (isBengali) toBengaliDigits(formatted) else formatted
    }

    fun formatMoney(amount: Int, isBengali: Boolean): String {
        return "৳ ${formatNumber(amount, isBengali)}"
    }

    private fun localizeMonthNamesBn(text: String): String {
        return text
            .replace("Jan", "জানু")
            .replace("Feb", "ফেব্রু")
            .replace("Mar", "মার্চ")
            .replace("Apr", "এপ্রি")
            .replace("May", "মে")
            .replace("Jun", "জুন")
            .replace("Jul", "জুলা")
            .replace("Aug", "আগস্ট")
            .replace("Sep", "সেপ্টে")
            .replace("Oct", "অক্টো")
            .replace("Nov", "নভে")
            .replace("Dec", "ডিসে")
    }
}
