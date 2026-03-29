package com.example.shiftsync.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shiftsync.*
import com.example.shiftsync.ui.theme.*
import com.example.shiftsync.ui.theme.LocalDimens
import java.text.SimpleDateFormat
import java.util.*

private enum class SummaryRange { WEEK, MONTH, YEAR }

@Composable
fun SummaryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val allEntries = remember { loadEntries(prefs) }

    var selectedRange by remember { mutableStateOf(SummaryRange.WEEK) }

    // Current reference calendar
    val now = remember { Calendar.getInstance() }

    // Filter entries based on selected range
    val filteredEntries = remember(selectedRange, allEntries) {
        val cal = Calendar.getInstance()
        allEntries.filter { entry ->
            cal.timeInMillis = entry.startedAtMillis
            when (selectedRange) {
                SummaryRange.WEEK -> {
                    val entryWeek = cal.get(Calendar.WEEK_OF_YEAR)
                    val entryYear = cal.get(Calendar.YEAR)
                    entryWeek == now.get(Calendar.WEEK_OF_YEAR) && entryYear == now.get(Calendar.YEAR)
                }
                SummaryRange.MONTH -> {
                    val entryMonth = cal.get(Calendar.MONTH)
                    val entryYear = cal.get(Calendar.YEAR)
                    entryMonth == now.get(Calendar.MONTH) && entryYear == now.get(Calendar.YEAR)
                }
                SummaryRange.YEAR -> {
                    cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
                }
            }
        }.sortedByDescending { it.startedAtMillis }
    }

    // Totals
    val totalMinutes = filteredEntries.sumOf { it.durationMinutes }
    val totalPay = filteredEntries.sumOf { it.estimatedPay }
    val totalShifts = filteredEntries.size

    // Range label
    val rangeLabel = remember(selectedRange) {
        when (selectedRange) {
            SummaryRange.WEEK -> {
                val weekStart = (now.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
                }
                val weekEnd = (weekStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_MONTH, 6)
                }
                val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
                "${fmt.format(weekStart.time)} – ${fmt.format(weekEnd.time)}, ${now.get(Calendar.YEAR)}"
            }
            SummaryRange.MONTH -> {
                SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.time)
            }
            SummaryRange.YEAR -> {
                now.get(Calendar.YEAR).toString()
            }
        }
    }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 4.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("Summary", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.weight(1f))
                // Placeholder for symmetry
                Spacer(Modifier.size(48.dp))
            }
        },
        bottomBar = { BottomNavBar(selected = 2) { onBack() } }
    ) { padding ->
        val dimens = LocalDimens.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = dimens.screenPadding)
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Range selector (Week / Month / Year) ──────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCard)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SummaryRange.entries.forEach { range ->
                        val isSelected = range == selectedRange
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) ShiftBlue else Color.Transparent)
                                .clickable { selectedRange = range }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (range) {
                                    SummaryRange.WEEK -> "Week"
                                    SummaryRange.MONTH -> "Month"
                                    SummaryRange.YEAR -> "Year"
                                },
                                color = if (isSelected) Color.White else TextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Range label
            Text(
                text = rangeLabel,
                color = TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            // ── Overview stats cards ──────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    label = "TOTAL HOURS",
                    value = formatDuration(totalMinutes),
                    icon = Icons.Default.AccessTime,
                    iconTint = ShiftBlue
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    label = "TOTAL PAY",
                    value = formatCurrency(totalPay),
                    icon = Icons.Default.AttachMoney,
                    iconTint = GreenAccent
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    label = "SHIFTS",
                    value = totalShifts.toString(),
                    icon = Icons.Default.DateRange,
                    iconTint = OrangeAccent
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Shift list header ─────────────────────────────────────
            Text(
                text = "SHIFT ENTRIES",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )

            Spacer(Modifier.height(10.dp))

            if (filteredEntries.isEmpty()) {
                // Empty state
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkCard)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.EventBusy,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "No shifts recorded for this period",
                            color = TextMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Group entries by date
                val dateFormatter = SimpleDateFormat("EEE, MMM d yyyy", Locale.getDefault())
                val groupedEntries = filteredEntries.groupBy { entry ->
                    val cal = Calendar.getInstance().apply { timeInMillis = entry.startedAtMillis }
                    // Normalize to date-only key
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.timeInMillis
                }.toSortedMap(compareByDescending { it })

                groupedEntries.forEach { (dateMillis, entries) ->
                    val dateLabel = dateFormatter.format(Date(dateMillis))
                    val dayTotalMinutes = entries.sumOf { it.durationMinutes }
                    val dayTotalPay = entries.sumOf { it.estimatedPay }

                    // Date header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            dateLabel.uppercase(),
                            color = ShiftBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            "${formatDuration(dayTotalMinutes)} • ${formatCurrency(dayTotalPay)}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Shift cards for this date
                    entries.forEach { entry ->
                        SummaryShiftCard(entry = entry)
                        Spacer(Modifier.height(6.dp))
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SummaryStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                label,
                color = TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SummaryShiftCard(entry: ShiftEntry) {
    val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
    val startTime = timeFormatter.format(Date(entry.startedAtMillis))
    val endMillis = entry.startedAtMillis + entry.durationMinutes * 60_000L
    val endTime = timeFormatter.format(Date(endMillis))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardAlt)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Accent bar
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        when (entry.shiftType) {
                            ShiftType.MORNING -> ShiftBlue
                            ShiftType.NIGHT -> Color(0xFF8B5CF6)
                            ShiftType.OVERTIME -> OrangeAccent
                        }
                    )
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "$startTime – $endTime",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "${entry.shiftType.label} • ${formatDuration(entry.durationMinutes)}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
                if (entry.unpaidBreakMinutes > 0) {
                    Text(
                        "Break: ${entry.unpaidBreakMinutes} min",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
            // Pay chip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GreenAccent.copy(alpha = 0.12f)
            ) {
                Text(
                    formatCurrency(entry.estimatedPay),
                    color = GreenAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}



