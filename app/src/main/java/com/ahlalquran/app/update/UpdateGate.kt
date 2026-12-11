package com.ahlalquran.app.update

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ahlalquran.app.Brand
import com.ahlalquran.app.Cairo

/** Wraps the app. Popup (soft) or blocking full screen (force) when an update is pending. */
@Composable
fun UpdateGate(vm: UpdateViewModel, content: @Composable () -> Unit) {
    val s by vm.state.collectAsState()
    val release = s.release
    if (release == null || s.phase == Phase.IDLE) {
        content()
        return
    }
    if (s.force) {
        BackHandler {}
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { UpdateBody(vm, s, release) }
        }
        return
    }
    content()
    val busy = s.phase == Phase.DOWNLOADING
    Dialog(onDismissRequest = { if (!busy) vm.later() }, properties = DialogProperties(dismissOnClickOutside = false)) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                UpdateBody(vm, s, release)
            }
        }
    }
}

@Composable
private fun UpdateBody(vm: UpdateViewModel, s: UpdateState, release: ReleaseInfo) {
    val busy = s.phase == Phase.DOWNLOADING
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Line(if (s.force) "لازم تحدّث التطبيق" else "في تحديث جديد", Brand.Green, 23, FontWeight.ExtraBold)
        Box(Modifier.background(Color(0xFFF5ECCB), CircleShape).padding(horizontal = 14.dp, vertical = 3.dp)) {
            Line("إصدار ${release.versionName}", Color(0xFF7A5F0E), 14, FontWeight.Bold)
        }
        if (release.notes.isNotBlank()) {
            // What changed: written in plain words in the commit message, shown as is.
            Column(Modifier.fillMaxWidth().background(Brand.Cream, RoundedCornerShape(14.dp)).padding(14.dp)) {
                Text("الجديد في التحديث:", color = Brand.Ink, fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(release.notes, color = Brand.Ink, fontFamily = Cairo, fontSize = 15.sp)
            }
        }
        when (s.phase) {
            Phase.DOWNLOADING -> {
                val p = (s.progress ?: 0f).coerceIn(0f, 1f)
                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().height(10.dp), color = Brand.Green)
                Line(if (s.progress == null) "بينزل…" else "بينزل ${(p * 100).toInt()}%", Brand.Muted, 14)
            }
            Phase.FAILED -> Line("التحديث ما نزلش. اتأكد من النت وجرّب تاني", Brand.Red, 15, FontWeight.Bold)
            Phase.READY -> Line("التحديث نزل، دوس تثبيت", Brand.Muted, 15)
            else -> Unit
        }
        val label = when (s.phase) {
            Phase.DOWNLOADING -> "لحظة…"
            Phase.FAILED -> "جرّب تاني"
            Phase.READY -> "تثبيت"
            else -> "حدّث دلوقتي"
        }
        Button(onClick = vm::startUpdate, enabled = !busy, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
            Text(label, fontFamily = Cairo, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        if (!s.force && !busy) TextButton(onClick = vm::later) { Line("بعدين", Brand.Green, 16, FontWeight.Bold) }
    }
}

@Composable
private fun Line(text: String, color: Color, size: Int, weight: FontWeight = FontWeight.Normal) =
    Text(text, color = color, fontSize = size.sp, fontWeight = weight, fontFamily = Cairo, textAlign = TextAlign.Center)
