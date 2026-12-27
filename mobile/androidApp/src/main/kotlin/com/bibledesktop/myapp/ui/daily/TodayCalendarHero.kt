package com.bibledesktop.myapp.ui.daily

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.bibledesktop.myapp.R
import com.bibledesktop.myapp.ui.setup.localized
import com.bibledesktop.myapp.ui.theme.LightBlue
import com.bibledesktop.myapp.ui.theme.Navy
import com.bibledesktop.myapp.ui.theme.ReadingSerif
import com.bibledesktop.myapp.ui.theme.readingFont
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

internal fun slavonicClockNumber(value: Int): String {
    if (value == 0) return "—"
    require(value in 1..59)
    val units = " авгдєѕзиѳ"
    val tens = " іклмн"
    val ten = value / 10
    val unit = value % 10
    val glyphs = when {
        value in 11..19 -> "${units[unit]}і"
        unit == 0 -> "${tens[ten]}"
        ten == 0 -> "${units[unit]}"
        else -> "${tens[ten]}${units[unit]}"
    }
    return "$glyphs҃"
}

@Composable
internal fun TodayCalendarHero(date: LocalDate, oldStyleDate: String?, language: String) {
    var time by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            time = LocalTime.now()
        }
    }
    val locale = Locale.forLanguageTag(language)
    val civil = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale))
    val old = oldStyleDate?.let { runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofPattern("d MMMM", locale)) }.getOrNull() }
    Card(
        modifier = Modifier.fillMaxWidth().testTag("today-calendar-hero"),
        colors = CardDefaults.cardColors(containerColor = Navy),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (old == null) civil else "$civil ($old)", color = androidx.compose.ui.graphics.Color.White,
                fontFamily = ReadingSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(localized(R.string.today_clock, language), color = LightBlue, fontSize = 12.sp)
                Text(listOf(time.hour, time.minute, time.second).joinToString(" : ") { slavonicClockNumber(it) },
                    color = androidx.compose.ui.graphics.Color.White, fontFamily = readingFont("cu"), fontSize = 28.sp,
                    modifier = Modifier.testTag("today-slavonic-clock"))
                Text(time.format(DateTimeFormatter.ofPattern("HH:mm:ss")), color = LightBlue, fontSize = 12.sp)
            }
            Text(localized(R.string.today_quote, language), color = androidx.compose.ui.graphics.Color.White,
                fontFamily = ReadingSerif, fontSize = 16.sp, lineHeight = 23.sp)
        }
    }
}
