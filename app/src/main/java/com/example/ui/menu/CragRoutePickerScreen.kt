package com.example.ui.menu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RouteRecord
import com.example.engine3d.CragRouteMarkerPos
import com.example.engine3d.RenderOverlayState
import com.example.engine3d.RockPhotoStyles
import com.example.engine3d.RockSurfaceField
import com.example.model.CharacterVisualProfile
import com.example.model.CragArea
import com.example.model.PhysicsSnapshot
import com.example.ui.formatClimbTime
import com.example.ui.game.ClimbingGLView
import com.example.ui.theme.CarabinerGold
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.GripExcellent
import com.example.ui.theme.GripModerate
import com.example.ui.theme.GripOverhang
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SandMuted
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDeep
import com.example.ui.theme.SlateSurface
import kotlin.math.roundToInt

/**
 * Interactive 3D Crag Route Picker.
 * Lets the player inspect the real 3D cliff and nature scenery, pan/tilt/zoom along the rock wall,
 * tap UIAA route marker pills directly on the rock face, and launch the selected route.
 */
@Composable
fun CragRoutePickerScreen(
    crag: CragArea,
    surfaceField: RockSurfaceField,
    snapshot: PhysicsSnapshot,
    characterVisual: CharacterVisualProfile?,
    selectedRouteId: String?,
    routeRecords: Map<String, RouteRecord>,
    cragPanX: Float,
    cragZoom: Float,
    orbitPitchDeg: Float,
    activeEffSkill: Int,
    onPanCrag: (deltaX: Float, deltaPitchDeg: Float) -> Unit,
    onZoomCrag: (factor: Float) -> Unit,
    onSelectRoute: (String) -> Unit,
    onStartRoute: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var markerPositions by remember { mutableStateOf<List<CragRouteMarkerPos>>(emptyList()) }
    val nature = remember(crag.id) { RockPhotoStyles.natureForCragId(crag.id) }
    val selectedRoute = remember(crag, selectedRouteId) {
        crag.routes.firstOrNull { it.id == selectedRouteId } ?: crag.routes.first()
    }
    val selectedIdx = crag.routes.indexOfFirst { it.id == selectedRoute.id }.coerceAtLeast(0)
    val selectedRecord = routeRecords[selectedRoute.id]

    val overlayState = RenderOverlayState(
        snapshot = snapshot,
        showHeatmap = false,
        brushActive = false,
        orbitYawDeg = 0f,
        orbitPitchDeg = orbitPitchDeg,
        characterVisual = characterVisual,
        cragBrowseMode = true,
        cragPanX = cragPanX,
        cragZoom = cragZoom,
        cragSelectedRouteId = selectedRoute.id,
        cragRoutes = crag.routes
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val markerHalfPx = with(density) { 24.dp.toPx() }

        // 1. Live 3D Cliff & Scenery
        ClimbingGLView(
            surfaceField = surfaceField,
            overlayState = overlayState,
            onPhysicsStep = { snapshot },
            onOrbitDrag = { deltaYawDeg, deltaPitchDeg ->
                onPanCrag(-deltaYawDeg * 0.08f, deltaPitchDeg * 0.35f)
            },
            onResetOrbit = { onSelectRoute(selectedRoute.id) },
            onCragMarkersProjected = { projected -> markerPositions = projected },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Projected Interactive 48x48 dp UIAA Route Markers on the Rock Face
        val routeById = remember(crag) { crag.routes.associateBy { it.id } }
        markerPositions.forEach { marker ->
            if (!marker.visible) return@forEach
            val route = routeById[marker.routeId] ?: return@forEach
            val isSelected = route.id == selectedRoute.id
            val isClimbed = (routeRecords[route.id]?.completedCount ?: 0) > 0
            val diffDelta = route.recommendedSkill - activeEffSkill
            val badgeColor = when {
                diffDelta <= 6 -> GripExcellent
                diffDelta <= 22 -> CarabinerGold
                else -> GripOverhang
            }
            val clampedX = marker.screenX.coerceIn(markerHalfPx + 8f, (maxWidthPx - markerHalfPx - 8f).coerceAtLeast(markerHalfPx))
            val clampedY = marker.screenY.coerceIn(markerHalfPx + 140f, (maxHeightPx - markerHalfPx - 240f).coerceAtLeast(markerHalfPx + 140f))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (clampedX - markerHalfPx).roundToInt(),
                            (clampedY - markerHalfPx).roundToInt()
                        )
                    }
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelectRoute(route.id) }
                    .testTag("crag_marker_${route.id}")
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) CarabinerGold else SlateDeep.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.5.dp,
                        color = if (isSelected) ChalkWhite else badgeColor
                    ),
                    shadowElevation = if (isSelected) 8.dp else 3.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = route.grade,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            ),
                            color = if (isSelected) SlateDeep else badgeColor
                        )
                        if (isClimbed) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Begangen",
                                tint = if (isSelected) SlateDeep else GripExcellent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Top Control Bar (Back, Crag Name & Nature Badge, Zoom -/+)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SlateDeep.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("crag_picker_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Zurück",
                        tint = ChalkWhite
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = crag.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ChalkWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Water,
                            contentDescription = null,
                            tint = Color(0xFF7AD7F0),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${nature.highlightBadge} · Wischen zum Schwenken",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = SandMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { onZoomCrag(0.82f) },
                    modifier = Modifier.testTag("crag_zoom_out_button")
                ) {
                    Icon(Icons.Filled.Remove, "Rauszoomen", tint = ChalkWhite)
                }
                IconButton(
                    onClick = { onZoomCrag(1.22f) },
                    modifier = Modifier.testTag("crag_zoom_in_button")
                ) {
                    Icon(Icons.Filled.Add, "Reinzoomen", tint = ChalkWhite)
                }
            }
        }

        // 4. Bottom Floating Route Card + Start Button
        val diffDelta = selectedRoute.recommendedSkill - activeEffSkill
        val fitLabel = when {
            diffDelta <= -8 -> "Komfort"
            diffDelta <= 10 -> "Passend"
            diffDelta <= 22 -> "Fordernd"
            else -> "Sehr schwer"
        }
        val fitColor = when {
            diffDelta <= 6 -> GripExcellent
            diffDelta <= 22 -> GripModerate
            else -> GripOverhang
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SlateSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SlateBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("selected_route_card")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            val prev = if (selectedIdx > 0) crag.routes[selectedIdx - 1] else crag.routes.last()
                            onSelectRoute(prev.id)
                        },
                        modifier = Modifier.testTag("prev_route_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Vorherige Route", tint = ChalkWhite)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = fitColor
                            ) {
                                Text(
                                    text = "UIAA ${selectedRoute.grade}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SlateDeep,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${selectedIdx + 1}/${crag.routes.size} · $fitLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = fitColor
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = selectedRoute.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ChalkWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            val next = if (selectedIdx < crag.routes.lastIndex) crag.routes[selectedIdx + 1] else crag.routes.first()
                            onSelectRoute(next.id)
                        },
                        modifier = Modifier.testTag("next_route_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Nächste Route", tint = ChalkWhite)
                    }
                }

                // Route stats strip
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateDeep.copy(alpha = 0.85f))
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                ) {
                    RouteMetaStat("Höhe", "${selectedRoute.heightMeters.roundToInt()} m")
                    RouteMetaStat("Überhang", "${selectedRoute.overhangPercent}%")
                    RouteMetaStat("Empf. Skill", "${selectedRoute.recommendedSkill}")
                    RouteMetaStat(
                        "Bestzeit",
                        if (selectedRecord?.bestTimeMs != null) {
                            formatClimbTime(selectedRecord.bestTimeMs)
                        } else {
                            "Unbegangen"
                        }
                    )
                }

                Button(
                    onClick = { onStartRoute(selectedRoute.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyOrange,
                        contentColor = ChalkWhite
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_selected_route_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Klettern",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteMetaStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ChalkWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = SandMuted
        )
    }
}
