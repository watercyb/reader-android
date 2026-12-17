package com.blueberryjoy.reader.voicesetting.voicedialog

import android.annotation.SuppressLint
import android.speech.tts.Voice
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blueberryjoy.reader.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class VoiceRow(
    val index: Int,
    val voice: Voice,
    val locale: String,
    val language: String,
    val category: String
) {
    val title: String get() = "$locale: ${voice.name}"
}

@SuppressLint("LocalContextGetResourceValueCall")
@Composable
internal fun VoicePickerContent(
    voices: List<Voice>,
    selectedVoiceName: String,
    onSelected: (Int) -> Unit,
    onConfirm: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val rows = remember(voices) {
        voices.mapIndexed { index, voice ->
            val locale = voice.locale.toString()
            val category = locale.substringBefore('_')
            val language = context.getString(getLanguageNameRes(category))
            VoiceRow(index, voice, locale, language, category)
        }
    }
    val initiallySelected = rows.firstOrNull { it.voice.name == selectedVoiceName }
    var selectedIndex by remember(rows) { mutableIntStateOf(initiallySelected?.index ?: 0) }
    var expandedCategories by remember(rows) {
        mutableStateOf(initiallySelected?.let { setOf(it.category) } ?: emptySet())
    }
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString()
    val matching = rows.filter {
        query.isBlank() || it.locale.contains(query.trim(), ignoreCase = true) ||
            it.language.contains(query.trim(), ignoreCase = true)
    }
    val matchingCategories = matching.map { it.category }.toSet()
    val groupedRows = ArrayList<Pair<String, VoiceRow?>>()
    rows.asSequence().map { it.category }.distinct().forEach { category ->
        if (category in matchingCategories) {
            groupedRows.add(category to null)
            if (category in expandedCategories) {
                matching.filter { it.category == category }
                    .forEach { groupedRows.add(category to it) }
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(rows) {
        val selectedRowPosition = groupedRows.indexOfFirst { it.second?.index == selectedIndex }
        if (selectedRowPosition >= 0) listState.scrollToItem(selectedRowPosition)
    }

    Surface(shape = RoundedCornerShape(20.dp), color = colorResource(R.color.menu_background)) {
        val textColor = colorResource(R.color.primary_text)
        val hint = stringResource(R.string.voice_setting_title_search_voice)
        Column(Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp)) {
            Text(
                text = stringResource(R.string.title_voice_setting),
                style = MaterialTheme.typography.titleLarge.copy(color = textColor),
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                val inputTextColor = colorResource(R.color.primary_text)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BasicTextField(
                        state = searchState,
                        modifier = Modifier.fillMaxWidth(),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = inputTextColor),
                        cursorBrush = SolidColor(inputTextColor)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = 480.dp)
            ) {
                items(
                    groupedRows,
                    key = { (category, row) -> row?.let { "voice-${it.index}" } ?: "header-$category" }
                ) { (category, row) ->
                    if (row == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedCategories = if (category in expandedCategories) {
                                        expandedCategories - category
                                    } else {
                                        expandedCategories + category
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val firstVoice = rows.first { it.category == category }
                            Text(
                                "${firstVoice.language} (${matching.count { it.category == category }})",
                                fontWeight = FontWeight.Medium,
                                color = textColor
                            )
                            Canvas(
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(if (category in expandedCategories) 180f else 0f)
                            ) {
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                val strokeWidth = 2.dp.toPx()
                                drawLine(
                                    color = textColor,
                                    start = Offset(centerX - 5.dp.toPx(), centerY - 2.dp.toPx()),
                                    end = Offset(centerX, centerY + 3.dp.toPx()),
                                    strokeWidth = strokeWidth,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = textColor,
                                    start = Offset(centerX, centerY + 3.dp.toPx()),
                                    end = Offset(centerX + 5.dp.toPx(), centerY - 2.dp.toPx()),
                                    strokeWidth = strokeWidth,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIndex = row.index
                                    onSelected(selectedIndex)
                                }
                                .padding(vertical = 10.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(row.title, modifier = Modifier.weight(1f), color = textColor)
                            if (row.index == selectedIndex) {
                                Canvas(
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(18.dp)
                                ) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val outerRadius = size.minDimension / 2f
                                    val innerRadius = outerRadius * 0.42f
                                    val starPath = Path()
                                    for (pointIndex in 0 until 10) {
                                        val angle = -PI / 2 + pointIndex * PI / 5
                                        val radius = if (pointIndex % 2 == 0) outerRadius else innerRadius
                                        val point = Offset(
                                            center.x + cos(angle).toFloat() * radius,
                                            center.y + sin(angle).toFloat() * radius
                                        )
                                        if (pointIndex == 0) starPath.moveTo(point.x, point.y)
                                        else starPath.lineTo(point.x, point.y)
                                    }
                                    starPath.close()
                                    drawPath(starPath, color = textColor)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onConfirm,
                    enabled = rows.isNotEmpty(),
                    modifier = Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.button_ok), fontSize = 16.sp)
                }
            }
        }
    }
}

