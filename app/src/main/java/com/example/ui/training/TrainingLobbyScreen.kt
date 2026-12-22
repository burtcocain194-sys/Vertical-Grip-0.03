package com.example.ui.training

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CharacterSkills
import com.example.ui.theme.CarabinerGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.GripExcellent
import com.example.ui.theme.GripModerate
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateDeep
import kotlin.math.roundToInt

@Composable
fun TrainingLobbyScreen(
    characterName: String,
    skills: CharacterSkills,
    banner: String?,
    onStartSlackline: () -> Unit,
    onStartReaction: () -> Unit,
    onStartTreadmill: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("training_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück", tint = ChalkWhite)
                }
                Column {
                    Text(
                        "TRAINING",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite
                    )
                    Text(
                        "$characterName · Optionale Minispiele",
                        style = MaterialTheme.typography.labelSmall,
                        color = SandMuted
                    )
                }
            }
        }

        if (banner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GripExcellent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, GripExcellent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = GripExcellent,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            TrainingCard(
                icon = Icons.Filled.Balance,
                accent = CarabinerGold,
                title = "Slackline",
                subtitle = "3D-Park · Füße anheben & das Ende erreichen",
                skillBadge = "BALANCE ${skills.balance.roundToInt()}",
                onClick = onStartSlackline,
                testTag = "training_slackline"
            )
        }
        item {
            TrainingCard(
                icon = Icons.Filled.Bolt,
                accent = GripModerate,
                title = "Reaktionsspiel",
                subtitle = "Aufleuchtende Griffe blitzschnell antippen",
                skillBadge = "KONZ. ${skills.konzentration.roundToInt()}",
                onClick = onStartReaction,
                testTag = "training_reaction"
            )
        }
        item {
            TrainingCard(
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                accent = Color(0xFF3FA6C4),
                title = "Laufband",
                subtitle = "Mit 2 Fingern direkt auf dem Band laufen · 140–170 bpm",
                skillBadge = "AUSDAUER ${skills.ausdauer.roundToInt()}",
                onClick = onStartTreadmill,
                testTag = "training_treadmill"
            )
        }
    }
}

@Composable
private fun TrainingCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    skillBadge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.20f))
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(shape = RoundedCornerShape(6.dp), color = accent.copy(alpha = 0.18f)) {
                    Text(
                        text = skillBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ChalkWhite)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SandMuted)
            }
            Icon(Icons.Filled.PlayArrow, "Start", tint = ChalkWhite)
        }
    }
}
