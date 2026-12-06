package com.example.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.domain.TradingSession
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

val LocalPrivacyMode = compositionLocalOf { false }

object Formatters {
    const val DEFAULT_IDR_RATE = 16_000.0

    var displayCurrency: String by mutableStateOf("USD")
    var idrRate: Double by mutableStateOf(DEFAULT_IDR_RATE)
    var isPrivacyMode: Boolean by mutableStateOf(false)
    var sessionTimezone: String by mutableStateOf("LOCAL")

    private val currencyFmt = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat =
            NumberFormat.getNumberInstance(Locale.US).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }
    }

    private val idrFmt = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat =
            NumberFormat.getNumberInstance(Locale.US).apply {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
    }

    private val dateTimeFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yy · HH:mm", Locale.US)
    }

    private val shortDateFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd MMM yyyy", Locale.US)
    }

    private val monthYearFmt = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("MMMM yyyy", Locale.US)
    }

    private val calendarLocal = object : ThreadLocal<Calendar>() {
        override fun initialValue(): Calendar = Calendar.getInstance()
    }

    fun formatUsd(
        value: Double,
        showSign: Boolean = false,
        masked: Boolean = isPrivacyMode
    ): String {
        if (masked) {
            return when {
                value < 0.0 -> "-••••"
                showSign && value > 0.0 -> "+••••"
                else -> "••••••"
            }
        }
        val currency = displayCurrency
        val sign = when {
            value < 0 -> "-"
            value > 0 && showSign -> "+"
            else -> ""
        }
        return when (currency) {
            "USDT" -> {
                val absStr = currencyFmt.get()!!.format(abs(value))
                "$sign$absStr USDT"
            }
            "IDR" -> {
                val convertedAbs = round(abs(value) * idrRate)
                val effectiveSign = if (convertedAbs == 0.0) "" else sign
                val absStr = idrFmt.get()!!.format(convertedAbs)
                "${effectiveSign}Rp $absStr"
            }
            else -> {
                val absStr = currencyFmt.get()!!.format(abs(value))
                "$sign$$absStr"
            }
        }
    }

    fun formatCompactUsd(
        value: Double,
        masked: Boolean = isPrivacyMode
    ): String {
        if (masked) return "••••"
        val currency = displayCurrency
        val sign = if (value < 0) "-" else ""
        if (currency == "IDR") {
            val scaledAbs = abs(value) * idrRate
            val effectiveSign = if (round(scaledAbs) == 0.0) "" else sign
            val magnitude = when {
                scaledAbs >= 1_000_000.0 -> String.format(Locale.US, "%.1fM", scaledAbs / 1_000_000.0)
                scaledAbs >= 10_000.0 -> String.format(Locale.US, "%.0fK", scaledAbs / 1_000.0)
                scaledAbs >= 1_000.0 -> String.format(Locale.US, "%.1fK", scaledAbs / 1_000.0)
                else -> String.format(Locale.US, "%.0f", scaledAbs)
            }
            return "${effectiveSign}Rp$magnitude"
        }
        val absVal = abs(value)
        val magnitude = when {
            absVal >= 1_000_000 -> String.format(Locale.US, "%.1fM", absVal / 1_000_000.0)
            absVal >= 10_000 -> String.format(Locale.US, "%.1fk", absVal / 1_000.0)
            absVal >= 1_000 -> String.format(Locale.US, "%.2fk", absVal / 1_000.0)
            else -> String.format(Locale.US, "%.0f", absVal)
        }
        return when (currency) {
            "USDT" -> "$sign$magnitude USDT"
            else -> "$sign$$magnitude"
        }
    }

    fun formatCompactKpiMoney(
        usdAmount: Double,
        displayCurrency: String = this.displayCurrency,
        signed: Boolean = false,
        masked: Boolean = isPrivacyMode
    ): String {
        if (masked) {
            return when {
                usdAmount < 0.0 -> "-••••"
                signed && usdAmount > 0.0 -> "+••••"
                else -> "••••••"
            }
        }
        val sign = when {
            usdAmount < 0.0 -> "-"
            usdAmount > 0.0 && signed -> "+"
            else -> ""
        }
        if (displayCurrency == "IDR") {
            val idrAbs = abs(usdAmount * idrRate)
            return when {
                idrAbs >= 1_000_000_000.0 -> {
                    val v = floor((idrAbs / 1_000_000_000.0) * 10.0) / 10.0
                    val vComma = String.format(Locale.US, "%.1f", v).replace('.', ',')
                    "${sign}Rp $vComma B"
                }
                idrAbs >= 1_000_000.0 -> {
                    val v = floor((idrAbs / 1_000_000.0) * 10.0) / 10.0
                    val vComma = String.format(Locale.US, "%.1f", v).replace('.', ',')
                    "${sign}Rp $vComma M"
                }
                idrAbs >= 1_000.0 -> {
                    val v = floor((idrAbs / 1_000.0) * 10.0) / 10.0
                    val vComma = String.format(Locale.US, "%.1f", v).replace('.', ',')
                    "${sign}Rp $vComma K"
                }
                else -> {
                    val intVal = idrAbs.toInt()
                    val effectiveSign = if (intVal == 0) "" else sign
                    "${effectiveSign}Rp $intVal"
                }
            }
        }

        val absVal = abs(usdAmount)
        return when {
            absVal >= 1_000_000.0 -> {
                val mag = String.format(Locale.US, "%.1fM", absVal / 1_000_000.0)
                if (displayCurrency == "USDT") "$sign$mag USDT" else "$sign$$mag"
            }
            absVal >= 100_000.0 -> {
                val mag = String.format(Locale.US, "%.1fk", absVal / 1_000.0)
                if (displayCurrency == "USDT") "$sign$mag USDT" else "$sign$$mag"
            }
            else -> {
                val absStr = currencyFmt.get()!!.format(absVal)
                if (displayCurrency == "USDT") "$sign$absStr USDT" else "$sign$$absStr"
            }
        }
    }

    fun formatPercent(value: Double, showSign: Boolean = false): String {
        return if (showSign && value > 0) {
            String.format(Locale.US, "+%.2f%%", value)
        } else {
            String.format(Locale.US, "%.2f%%", value)
        }
    }

    fun formatR(value: Double): String {
        return if (value > 0) {
            String.format(Locale.US, "+%.2fR", value)
        } else {
            String.format(Locale.US, "%.2fR", value)
        }
    }

    fun formatPrice(value: Double): String {
        if (value == 0.0) return "0"
        val absVal = abs(value)
        return when {
            absVal >= 1000 -> String.format(Locale.US, "%.2f", value)
            absVal >= 1 -> String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
            absVal >= 0.01 -> String.format(Locale.US, "%.5f", value).trimEnd('0').trimEnd('.')
            else -> String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun formatQty(value: Double): String {
        val absVal = abs(value)
        return when {
            absVal >= 1000 -> String.format(Locale.US, "%.1f", value)
            absVal >= 1 -> String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
            else -> String.format(Locale.US, "%.5f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun formatDateTime(millis: Long): String {
        return dateTimeFmt.get()!!.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        return shortDateFmt.get()!!.format(Date(millis))
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = calendarLocal.get()!!.apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFmt.get()!!.format(cal.time)
    }

    fun localTimezoneShortLabel(
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        return when (timeZone.id) {
            "Asia/Jakarta", "Asia/Pontianak" -> "WIB"
            "Asia/Makassar" -> "WITA"
            "Asia/Jayapura" -> "WIT"
            else -> {
                val inDst = timeZone.inDaylightTime(Date(nowMillis))
                val shortName = timeZone.getDisplayName(inDst, TimeZone.SHORT, Locale.US).trim()
                val offsetMin = timeZone.getOffset(nowMillis) / 60_000
                when {
                    offsetMin == 420 && (shortName.startsWith("GMT") || shortName.startsWith("UTC")) -> "WIB"
                    shortName.isNotEmpty() && !shortName.startsWith("GMT") && shortName.length <= 6 -> shortName
                    else -> {
                        val sign = if (offsetMin >= 0) "+" else "-"
                        val absMin = abs(offsetMin)
                        val hrs = absMin / 60
                        val mins = absMin % 60
                        if (mins == 0) "UTC$sign$hrs" else String.format(Locale.US, "UTC%s%d:%02d", sign, hrs, mins)
                    }
                }
            }
        }
    }

    fun sessionTimezoneBadge(
        timezonePref: String = sessionTimezone,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        return if (timezonePref.equals("UTC", ignoreCase = true)) {
            "UTC"
        } else {
            localTimezoneShortLabel(timeZone, nowMillis)
        }
    }

    fun sessionTimezoneDisplayLabel(
        timezonePref: String = sessionTimezone,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        return if (timezonePref.equals("UTC", ignoreCase = true)) {
            "UTC"
        } else {
            "Local (${localTimezoneShortLabel(timeZone, nowMillis)})"
        }
    }

    fun formatSessionWindow(
        session: TradingSession,
        timezonePref: String = sessionTimezone,
        timeZone: TimeZone = TimeZone.getDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (timezonePref.equals("UTC", ignoreCase = true)) {
            return session.utcWindow
        }
        val offsetMinutes = timeZone.getOffset(nowMillis) / 60_000
        val startLocal = ((session.startUtcHour * 60 + offsetMinutes) % 1440 + 1440) % 1440
        val endLocal = ((session.endUtcHour * 60 + 59 + offsetMinutes) % 1440 + 1440) % 1440
        val startStr = String.format(Locale.US, "%02d:%02d", startLocal / 60, startLocal % 60)
        val endStr = String.format(Locale.US, "%02d:%02d", endLocal / 60, endLocal % 60)
        val badge = localTimezoneShortLabel(timeZone, nowMillis)
        return "$startStr–$endStr $badge"
    }
}
