package com.example.ui.career

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CareerCharacterEntity
import com.example.data.RouteCatalog
import com.example.data.RouteRecord
import com.example.engine3d.RockPhotoStyles
import com.example.engine3d.WaterFeature
import com.example.model.CareerCatalog
import com.example.model.CareerCharacter
import com.example.model.CharacterSkills
import com.example.model.CragArea
import com.example.model.MuscleGroup
import com.example.model.SkillType
import com.example.ui.theme.CarabinerGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.GripExcellent
import com.example.ui.theme.GripModerate
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateDeep
import com.example.ui.theme.SlateSurface
import kotlin.math.roundToInt

/**
 * Free Outdoor Climbing Home Screen ("Vertical GRIP v0.2").
 * Top carousel: 4 characters with live skill bars & tappable Kraft (5 muscles) / Gewicht (kg breakdown).
 * Bottom carousel: 10 outdoor crags with rock preview, nature highlight badge, UIAA range & /8 progress.
 */
@Composable
fun CareerHubScreen(
    selectedCharacterId: String,
    careerEntities: Map<String, CareerCharacterEntity>,
    routeRecords: Map<String, RouteRecord>,
    trainingBanner: String?,
    onSelectCharacter: (String) -> Unit,
    onOpenCrag: (String) -> Unit,
    onOpenTrainingLobby: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val characters = CareerCatalog.characters
    val crags = RouteCatalog.crags
    val activeChar = CareerCatalog.characterById(selectedCharacterId)
    val activeSkills = careerEntities[selectedCharacterId]?.toSkills() ?: activeChar.baseSkills
    val gradeRec = remember(activeChar, activeSkills) {
        CareerCatalog.recommendGrades(activeSkills, activeChar.strengthFactor)
    }

    var expandedMuscleCharId by remember { mutableStateOf<String?>(null) }
    var expandedWeightCharId by remember { mutableStateOf<String?>(null) }

    val charListState = rememberLazyListState()
    val cragListState = rememberLazyListState()

    val backdropBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0C151F),
                SlateDeep,
                Color(0xFF0B1218)
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Top Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(SafetyOrange, CarabinerGold))
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terrain,
                        contentDescription = null,
                        tint = SlateDeep,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Vertical GRIP",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp
                            ),
                            color = ChalkWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CarabinerGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CarabinerGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "v0.2",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = CarabinerGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Freies Outdoor-Klettern · ${gradeRec.optimalRange}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SandMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenTrainingLobby,
                    modifier = Modifier.testTag("open_training_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = "Training",
                        tint = CarabinerGold
                    )
                }
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("open_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                        contentDescription = "Steuerung & Hilfe",
                        tint = ChalkWhite
                    )
                }
            }
        }

        // 2. Dismissable Training / Detraining Banner
        if (trainingBanner != null) {
            item {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GripExcellent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, GripExcellent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_status_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Text(
                                text = trainingBanner,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = GripExcellent,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissBanner,
                                modifier = Modifier.testTag("dismiss_banner_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Hinweis schließen",
                                    tint = GripExcellent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Top Carousel: Kletterer wählen
        item {
            SectionHeader(
                title = "KLETTERER",
                subtitle = "Seitlich wischen · Kraft & Gewicht antippen für Details"
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                state = charListState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(characters, key = { it.id }) { charDef ->
                    val skills = careerEntities[charDef.id]?.toSkills() ?: charDef.baseSkills
                    val isSelected = charDef.id == selectedCharacterId
                    CharacterCarouselCard(
                        character = charDef,
                        skills = skills,
                        isSelected = isSelected,
                        showMuscles = expandedMuscleCharId == charDef.id,
                        showWeight = expandedWeightCharId == charDef.id,
                        onSelect = { onSelectCharacter(charDef.id) },
                        onToggleMuscles = {
                            onSelectCharacter(charDef.id)
                            expandedMuscleCharId = if (expandedMuscleCharId == charDef.id) null else charDef.id
                            if (expandedMuscleCharId != null) expandedWeightCharId = null
                        },
                        onToggleWeight = {
                            onSelectCharacter(charDef.id)
                            expandedWeightCharId = if (expandedWeightCharId == charDef.id) null else charDef.id
                            if (expandedWeightCharId != null) expandedMuscleCharId = null
                        }
                    )
                }
            }
        }

        // 4. Bottom Carousel: Kletterplätze wählen
        item {
            Spacer(modifier = Modifier.height(4.dp))
            SectionHeader(
                title = "KLETTERPLÄTZE",
                subtitle = "10 Naturfelsen · Antippen für 3D-Felsansicht & Routenwahl"
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                state = cragListState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(crags, key = { it.id }) { crag ->
                    val completed = crag.routes.count { (routeRecords[it.id]?.completedCount ?: 0) > 0 }
                    CragCarouselCard(
                        crag = crag,
                        completedCount = completed,
                        activeEffSkill = activeSkills.effectiveAverage(activeChar.strengthFactor).roundToInt(),
                        onClick = { onOpenCrag(crag.id) }
                    )
                }
            }
        }

        // 5. Compact Recommendation Summary Pill for Active Climber
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "AKTUELLES NIVEAU · ${activeChar.name.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color(activeChar.appearance.accentHex)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GradePill(label = "Komfort", value = gradeRec.comfortRange, color = GripExcellent, modifier = Modifier.weight(1f))
                        GradePill(label = "Optimal", value = gradeRec.optimalRange, color = CarabinerGold, modifier = Modifier.weight(1f))
                        GradePill(label = "Limit", value = gradeRec.challengeRange, color = SafetyOrange, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            ),
            color = ChalkWhite
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = SandMuted
        )
    }
}

@Composable
private fun GradePill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.38f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SandMuted)
            Text(
                text = value.removePrefix("UIAA "),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CharacterCarouselCard(
    character: CareerCharacter,
    skills: CharacterSkills,
    isSelected: Boolean,
    showMuscles: Boolean,
    showWeight: Boolean,
    onSelect: () -> Unit,
    onToggleMuscles: () -> Unit,
    onToggleWeight: () -> Unit
) {
    val accent = Color(character.appearance.accentHex)
    val borderWidth by animateDpAsState(if (isSelected) 2.dp else 1.dp, label = "char_border")
    val weightKg = skills.bodyWeightKg(character.baseBodyKg, character.heightScale)
    val muscleKg = skills.muscleMassKg(character.heightScale)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) SlateCard else SlateSurface.copy(alpha = 0.88f),
        border = BorderStroke(borderWidth, if (isSelected) accent else SlateBorder),
        tonalElevation = if (isSelected) 6.dp else 1.dp,
        modifier = Modifier
            .width(308.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onSelect)
            .testTag("character_card_${character.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            // Identity Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                CharacterAvatarBadge(character = character, accent = accent)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = accent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = character.sex.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = accent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "${character.heightCm} cm · ${"%.1f".format(weightKg)} kg · ${character.archetype}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SandMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = accent,
                        modifier = Modifier.size(10.dp)
                    ) {}
                }
            }

            Text(
                text = character.bio,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = ChalkWhite.copy(alpha = 0.80f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Tappable Kraft & Gewicht Quick Pills (min 48dp touch height!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (showMuscles) accent.copy(alpha = 0.22f) else SlateDeep.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, if (showMuscles) accent else SlateBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleMuscles)
                        .testTag("toggle_muscles_${character.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Column {
                            Text("Kraft", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SandMuted)
                            Text(
                                "${skills.muscleAverage.roundToInt()} / 100",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ChalkWhite
                            )
                        }
                        Icon(
                            imageVector = if (showMuscles) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Muskelgruppen anzeigen",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (showWeight) CarabinerGold.copy(alpha = 0.18f) else SlateDeep.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, if (showWeight) CarabinerGold else SlateBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleWeight)
                        .testTag("toggle_weight_${character.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MonitorWeight,
                                contentDescription = null,
                                tint = CarabinerGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Column {
                                Text("Gewicht", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SandMuted)
                                Text(
                                    "${"%.1f".format(weightKg)} kg",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ChalkWhite
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showWeight) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Gewichtsdetails anzeigen",
                            tint = CarabinerGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Expandable 5 Muscle Groups Breakdown
            AnimatedVisibility(visible = showMuscles) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateDeep.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        MuscleGroup.entries.forEach { group ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = group.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = SandMuted
                                )
                                Text(
                                    text = "${skills.getMuscle(group).roundToInt()}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Weight Breakdown (Basis / Muskeln / Fettpolster)
            AnimatedVisibility(visible = showWeight) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateDeep.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, CarabinerGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        WeightPartColumn("Basis", "${"%.1f".format(character.baseBodyKg)} kg", ChalkWhite)
                        WeightPartColumn("Muskeln", "${"%.1f".format(muscleKg)} kg", GripExcellent)
                        WeightPartColumn("Fettpolster", "${"%.1f".format(skills.fatKg)} kg", GripModerate)
                    }
                }
            }

            // Compact 7 Active Skills Grid (displayed max always 100)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SkillBarRow(SkillType.AUSDAUER.displayName, skills.ausdauer, Color(0xFF3FA6C4))
                SkillBarRow(SkillType.KRAFT.displayName, skills.muscleAverage, accent)
                SkillBarRow(SkillType.GELENKIGKEIT.displayName, skills.gelenkigkeit, Color(0xFFBA7AE8))
                SkillBarRow(SkillType.BALANCE.displayName, skills.balance, CarabinerGold)
                SkillBarRow(SkillType.GRIFFKRAFT.displayName, skills.griffkraft, SafetyOrange)
                SkillBarRow(SkillType.KONZENTRATION.displayName, skills.konzentration, GripExcellent)
                SkillBarRow(SkillType.MUT.displayName, skills.mut, Color(0xFFE86A6A))
            }
        }
    }
}

@Composable
private fun WeightPartColumn(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = SandMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun CharacterAvatarBadge(character: CareerCharacter, accent: Color) {
    val ap = character.appearance
    val skinColor = Color(ap.skinR, ap.skinG, ap.skinB)
    val hairColor = Color(ap.hairR, ap.hairG, ap.hairB)
    val shirtColor = Color(ap.shirtR, ap.shirtG, ap.shirtB)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(hairColor.copy(alpha = 0.85f), shirtColor.copy(alpha = 0.85f)))
            )
            .padding(3.dp)
            .clip(CircleShape)
            .background(skinColor)
    ) {
        Text(
            text = character.name.take(2).uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color(0xFF1A1412)
        )
    }
}

@Composable
private fun SkillBarRow(label: String, value: Float, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = SandMuted,
            modifier = Modifier.width(88.dp),
            maxLines = 1
        )
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = ChalkWhite.copy(alpha = 0.12f),
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${value.roundToInt()}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = ChalkWhite,
            modifier = Modifier.width(26.dp)
        )
    }
}

@Composable
private fun CragCarouselCard(
    crag: CragArea,
    completedCount: Int,
    activeEffSkill: Int,
    onClick: () -> Unit
) {
    val photoStyle = remember(crag.id) { RockPhotoStyles.forCragId(crag.id) }
    val nature = remember(crag.id) { RockPhotoStyles.natureForCragId(crag.id) }
    val totalRoutes = crag.routes.size
    val minRec = crag.routes.minOfOrNull { it.recommendedSkill } ?: 0
    val maxRec = crag.routes.maxOfOrNull { it.recommendedSkill } ?: 100
    val fitColor = when {
        activeEffSkill in (minRec - 6)..(maxRec + 8) -> GripExcellent
        activeEffSkill < minRec - 6 -> SafetyOrange
        else -> CarabinerGold
    }
    val hasWaterIcon = nature.waterFeature != WaterFeature.NONE || nature.hasWaterfall

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateBorder),
        tonalElevation = 4.dp,
        modifier = Modifier
            .width(276.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("crag_card_${crag.id}")
    ) {
        Column {
            // Rock Photo Banner with atmospheric overlay & nature badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            ) {
                Image(
                    painter = painterResource(photoStyle.primaryResId),
                    contentDescription = crag.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    SlateCard.copy(alpha = 0.90f)
                                )
                            )
                        )
                )
                // Nature highlight badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SlateDeep.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (hasWaterIcon) Icons.Filled.Water else Icons.Filled.Landscape,
                            contentDescription = null,
                            tint = Color(0xFF7AD7F0),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = nature.highlightBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ChalkWhite
                        )
                    }
                }
                // UIAA grade range badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = fitColor.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "UIAA ${crag.gradeRange}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = SlateDeep,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                // Crag title overlay at bottom of banner
                Text(
                    text = crag.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Crag details + progress footer
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = crag.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = SandMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (completedCount == totalRoutes) GripExcellent.copy(alpha = 0.20f) else SlateDeep
                    ) {
                        Text(
                            text = "$completedCount / $totalRoutes Routen",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = if (completedCount == totalRoutes) GripExcellent else ChalkWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Fels ansehen",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SafetyOrange
                        )
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Fels öffnen",
                            tint = SafetyOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
