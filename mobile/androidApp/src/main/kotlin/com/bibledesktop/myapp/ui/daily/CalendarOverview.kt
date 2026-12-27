package com.bibledesktop.myapp.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bibledesktop.myapp.R
import com.bibledesktop.myapp.ui.setup.localized
import com.bibledesktop.myapp.ui.theme.*
import com.bibledesktop.shared.api.*
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Shared live month/day UI for the first launch and Today, without creating a profile. */
@Composable
internal fun CalendarOverview(
    language: String,
    client: BibleContentSource,
    modifier: Modifier = Modifier,
    detailed: Boolean = false,
    homeStyle: Boolean = false,
    initialDate: String? = null,
    onOpenDay: (String) -> Unit = {},
) {
    var selected by rememberSaveable(initialDate) { mutableStateOf(initialDate ?: LocalDate.now().toString()) }
    var monthIso by rememberSaveable(initialDate) { mutableStateOf(selected.take(7)) }
    var days by remember { mutableStateOf<List<CalendarGridDay>?>(null) }
    var day by remember { mutableStateOf<CalendarDay?>(null) }
    var reading by remember(selected){mutableStateOf<CalendarReading?>(null)}
    var monthError by remember { mutableStateOf(false) }
    var dayError by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var week by rememberSaveable { mutableStateOf(false) }
    var choosingMonth by rememberSaveable { mutableStateOf(false) }
    var openedHomeIcon by rememberSaveable { mutableStateOf<Long?>(null) }
    val month = YearMonth.parse(monthIso)
    val selectedDate = LocalDate.parse(selected)
    val dates = remember(selected, monthIso, week) { calendarPeriodDates(selectedDate, month, week) }
    val locale = Locale.forLanguageTag(language)
    LaunchedEffect(monthIso, if (week) selected else null, week, language, retry) {
        days = null
        monthError = false
        try {
            days = dates.filterNotNull().map { YearMonth.from(it) }.distinct()
                .filter { it.year in 1900..2100 }
                .flatMap { client.getCalendarMonth(it.year, it.monthValue, language) }
        }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { monthError = true }
    }
    LaunchedEffect(selected, language, retry) {
        day = null
        dayError = false
        try { day = client.getCalendarDay(selected, language) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { dayError = true }
    }
    Column(modifier.fillMaxWidth().testTag("calendar-overview"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (language == "en") Text(localized(R.string.calendar_corpus_ru, language), color = PrimaryBlue)
        if (detailed) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !week, onClick = { week = false; monthIso = selected.take(7) }, label = { Text(localized(R.string.calendar_month, language)) })
            FilterChip(selected = week, onClick = { week = true }, label = { Text(localized(R.string.calendar_week, language)) })
        }
        if (!homeStyle) Column(Modifier.fillMaxWidth().testTag("calendar-selected-date"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)), color = Ink,
                fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
            day?.let { value ->
                Text(localized(R.string.calendar_old_style, language, value.oldStyleDate), color = PrimaryBlue, fontSize = 16.sp, lineHeight = 24.sp)
            }
        }
        Card(modifier = Modifier.testTag("calendar-grid"), colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        selected = if (week) selectedDate.minusWeeks(1).toString() else month.minusMonths(1).atDay(1).toString()
                        monthIso = selected.take(7)
                    }, enabled = if (week) dates.first()!!.minusWeeks(1).year >= 1900 else month.year > 1900 || month.monthValue > 1) {
                        Icon(Icons.Outlined.ChevronLeft, localized(if (week) R.string.calendar_previous_week else R.string.calendar_previous_month, language))
                    }
                    TextButton(onClick = { choosingMonth = true }, modifier = Modifier.weight(1f).testTag("calendar-select-month")) {
                        Text(if (week) "${dates.first()!!.format(DateTimeFormatter.ofPattern("d MMM", locale))} – ${dates.last()!!.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))}" else month.atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                            fontWeight = FontWeight.Bold, color = Ink)
                        Icon(Icons.Outlined.ExpandMore, localized(R.string.calendar_choose_month, language), Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        selected = if (week) selectedDate.plusWeeks(1).toString() else month.plusMonths(1).atDay(1).toString()
                        monthIso = selected.take(7)
                    }, enabled = if (week) dates.last()!!.plusWeeks(1).year <= 2100 else month.year < 2100 || month.monthValue < 12) {
                        Icon(Icons.Outlined.ChevronRight, localized(if (week) R.string.calendar_next_week else R.string.calendar_next_month, language))
                    }
                    IconButton(onClick = { selected = LocalDate.now().toString(); monthIso = selected.take(7) }) {
                        Icon(Icons.Outlined.CalendarToday, localized(R.string.nav_today, language), tint = Navy)
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    (1..7).forEach { weekday ->
                        Box(Modifier.weight(1f).height(30.dp), contentAlignment = Alignment.Center) {
                            Text(java.time.DayOfWeek.of(weekday).getDisplayName(java.time.format.TextStyle.SHORT, locale), fontSize = 12.sp)
                        }
                    }
                }
                repeat(dates.size / 7) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(7) { column ->
                            val date = dates[row * 7 + column]?.toString()
                            val number = dates[row * 7 + column]?.dayOfMonth
                            val info = days?.firstOrNull { it.date == date }
                            val description = date?.let {
                                listOfNotNull(it, info?.foodLabel, info?.events?.firstOrNull()?.title).joinToString(". ")
                            }.orEmpty()
                            Box(Modifier.weight(1f).heightIn(min = if (homeStyle) 38.dp else 48.dp)
                                .padding(vertical = if (homeStyle) 1.dp else 2.dp)
                                .background(if (date == selected) LightBlue else Cream, RoundedCornerShape(8.dp))
                                .clickable(enabled = date != null && LocalDate.parse(date).year in 1900..2100) { selected = date!! }
                                .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
                                if (date != null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    val color = runCatching { Color(android.graphics.Color.parseColor(info?.dayStyle?.color)) }.getOrDefault(Ink)
                                    Text(number.toString(), color = color, fontWeight = if ((info?.dayStyle?.fontWeight ?: 400) >= 600) FontWeight.Bold else FontWeight.Normal)
                                    info?.events?.mapNotNull { it.typikonMark }?.distinctBy { it.svgSource }?.firstOrNull()?.let { mark ->
                                        val asset = bundledCalendarAsset(mark.svgSource)
                                        if (asset != null) CalendarImage(asset, mark.label, language, Modifier.size(18.dp))
                                        else Text(mark.label, fontSize = 10.sp)
                                    }
                                    if(!homeStyle && info!=null&&calendarHasFast(info.fastingColor))Icon(Icons.Outlined.Eco,info.foodLabel.ifBlank{localized(R.string.calendar_fasting,language)},Modifier.size(16.dp).testTag("calendar-fast-$date"),tint=Color(0xff426b43))
                                    if(!homeStyle) info?.oldStyleDate?.takeLast(2)?.toIntOrNull()?.let { Text(it.toString(), color = PrimaryBlue, fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                }
                if (days == null && !monthError) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (monthError) {
                    Text(localized(R.string.calendar_error, language), color = Ink)
                    TextButton(onClick = { retry++ }) { Text(localized(R.string.retry, language)) }
                }
            }
        }
        if (homeStyle) TodayCalendarHero(selectedDate, day?.oldStyleDate, language)
        day?.let { value ->
            if (homeStyle) {
                val icon = value.icons.firstOrNull { !it.imageUrl.isNullOrBlank() || !it.imagePreviewUrl.isNullOrBlank() }
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("today-icon-card"),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        icon?.let {
                            CalendarImage(calendarImageUrl(it.imagePreviewUrl ?: it.imageUrl), it.title, language,
                                Modifier.width(78.dp).height(110.dp).clickable { openedHomeIcon = it.id })
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            icon?.let { Text(it.title, color = Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                            value.events.take(3).forEach { Text(it.name, color = Ink, fontSize = 12.sp, lineHeight = 17.sp) }
                            TextButton(onClick = { onOpenDay(selected) }, modifier = Modifier.testTag("today-all-commemorations")) {
                                Text(localized(R.string.today_all_commemorations, language))
                            }
                        }
                    }
                }
                icon?.takeIf { it.id == openedHomeIcon }?.let { CalendarIconGallery(it, language) { openedHomeIcon = null } }
            }
            value.food?.let { food ->
                Row(Modifier.fillMaxWidth().background(LightBlue, RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    bundledCalendarAsset(food.imageUrl)?.let { CalendarImage(it, food.label, language, Modifier.size(36.dp).padding(end = 6.dp)) }
                    Column { Text(food.label, color = Navy); if (detailed) food.reason?.let { Text(it) } }
                }
            }
            if (!homeStyle && value.icons.isNotEmpty()) CalendarIcons(value.icons, language, detailed)
            if (detailed) {
                Text(value.liturgicalPeriod, color = Navy)
                Text(localized(R.string.calendar_events, language), fontWeight = FontWeight.Bold)
            }
            (if (homeStyle) emptyList() else if (detailed) value.events else value.events.take(3)).forEach { event ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    event.typikonMark?.let { mark ->
                        val asset = bundledCalendarAsset(mark.imageUrl)
                        if (asset != null) CalendarImage(asset, mark.label, language, Modifier.size(28.dp).padding(end = 4.dp))
                        else Text(mark.label)
                    }
                    Text(event.name, color = Ink, fontSize = 16.sp)
                }
            }
            if (homeStyle && value.readings.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(10.dp)) {
                        value.readings.take(2).forEach { item ->
                            TextButton(onClick = { reading = item }) { Text(calendarReadingTitle(item, language)) }
                        }
                    }
                }
            }
            if (detailed) {
                value.memorialMarkers.forEach { mark ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        bundledCalendarAsset(mark.imageUrl)?.let { CalendarImage(it, mark.label, language, Modifier.size(32.dp)) }
                        Text(mark.label)
                    }
                }
                value.fastingEvents.forEach { Text(it.name) }
                value.otherEvents.forEach { Text(it.name); it.description?.let { description -> Text(description) } }
                if (value.readings.isNotEmpty()) Text(localized(R.string.calendar_readings, language), fontWeight = FontWeight.Bold)
                value.readings.forEach { item->TextButton(onClick={reading=item},modifier=Modifier.testTag("calendar-reading-open-${item.id}")){Text(calendarReadingTitle(item,language))} }
                CalendarService(selected, language, client)
            }
        }
        if (day == null && !dayError) CircularProgressIndicator(Modifier.size(24.dp))
        if (dayError) {
            Text(localized(R.string.calendar_error, language), color = Ink)
            TextButton(onClick = { retry++ }) { Text(localized(R.string.retry, language)) }
        }
    }
    reading?.let{value->CalendarPassageDialog(language,value,client){reading=null}}
    if (choosingMonth) CalendarMonthPicker(language, month, onSelect = { value ->
        selected = value.atDay(1).toString(); monthIso = value.toString(); choosingMonth = false; week = false
    }, onClose = { choosingMonth = false })
}
