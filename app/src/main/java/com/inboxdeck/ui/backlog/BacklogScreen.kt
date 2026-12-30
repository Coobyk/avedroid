package com.inboxdeck.ui.backlog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inboxdeck.ui.AppViewModel
import com.inboxdeck.ui.theme.LocalThemeStrings
import kotlinx.coroutines.delay

@Composable
fun BacklogScreen(vm: AppViewModel) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val backlogSize = inbox.threads.size
    var stage by remember { mutableIntStateOf(0) }
    var cleared by remember { mutableIntStateOf(0) }

    LaunchedEffect(stage) {
        if (stage == 1) {
            for (i in 1..backlogSize) {
                delay(15L)
                cleared = i
            }
            delay(400)
            stage = 2
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (stage) {
            0 -> {
                Spacer(Modifier.height(40.dp))
                Text("$backlogSize", fontSize = 64.sp, fontWeight = FontWeight.SemiBold)
                Text("older emails", fontSize = 20.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Backlog is separate from your Stack.\nEmails in your Stack won't be changed.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(28.dp))
                Text(LocalThemeStrings.current.backlogTitle, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(14.dp))
                Step(1, "Review important emails", LocalThemeStrings.current.backlogStep1)
                Step(2, "Skim the rest in groups", "Promotions, newsletters, receipts, and other less important emails")
                Step(3, "Clear your backlog safely", "Emails will be marked read and stay in your Gmail inbox")
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { stage = 1 },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(50),
                ) { Text("Continue", fontSize = 16.sp) }
                Spacer(Modifier.height(16.dp))
            }
            1 -> {
                Spacer(Modifier.height(80.dp))
                Text(LocalThemeStrings.current.backlogClearing, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text("$cleared emails are being marked read", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                LinearProgressIndicator(
                    progress = { if (backlogSize == 0) 1f else cleared.toFloat() / backlogSize },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> {
                Spacer(Modifier.height(80.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .padding(20.dp),
                ) {
                    Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 30.sp)
                }
                Spacer(Modifier.height(12.dp))
                Text(LocalThemeStrings.current.backlogDone, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("$cleared emails marked read", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(160.dp))
            }
        }
    }
}

@Composable
private fun Step(number: Int, title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Text("$number.", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 10.dp))
            Column {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
