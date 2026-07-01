package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SavedSimulation
import com.example.simulation.Climate
import com.example.simulation.Creature
import com.example.simulation.World
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimulationScreen(
    viewModel: SimulationViewModel,
    modifier: Modifier = Modifier
) {
    val world by viewModel.worldState.collectAsState()
    val selectedCreature by viewModel.selectedCreature.collectAsState()
    val speed by viewModel.simulationSpeed.collectAsState()
    val activeTool by viewModel.activeTool.collectAsState()
    val savedSims by viewModel.savedSimulations.collectAsState()
    val tickTrigger by viewModel.refreshTrigger.collectAsState()

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var showPresetSheet by remember { mutableStateOf(false) }

    // Canvas panning and zoom state
    var scale by remember { mutableStateOf(1.0f) }
    var offset by remember { mutableStateOf(Offset(0f, 0f)) }

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0F1113))) {
        // Core Layout structured in Bento boxes
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Primary Bento View: The Island Sandbox
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.3f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E21)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    // Interactive Canvas Container mimicking console monitor
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A0A0A))
                            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(0.4f, 4.0f)
                                    offset += pan
                                }
                            }
                            .pointerInput(Unit) {
                                detectTapGesturesCustom { tapOffset ->
                                    val worldX = (tapOffset.x - offset.x) / scale
                                    val worldY = (tapOffset.y - offset.y) / scale
                                    viewModel.handleCanvasClick(worldX, worldY)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val trigger = tickTrigger
                            drawContext.transform.translate(offset.x, offset.y)
                            drawContext.transform.scale(scale, scale)

                            // Island Shore
                            val sandColor = when (world.climate) {
                                Climate.ICE_AGE -> Color(0xFFE0F7FA)
                                Climate.DROUGHT -> Color(0xFFFBE9E7)
                                else -> Color(0xFFFFF9C4)
                            }

                            drawRect(
                                color = sandColor,
                                topLeft = Offset(0f, 0f),
                                size = Size(world.width, world.height)
                            )

                            // Ponds
                            world.ponds.forEach { pond ->
                                val pondColor = when (world.climate) {
                                    Climate.ICE_AGE -> Color(0xFF80DEEA).copy(alpha = 0.8f)
                                    Climate.DROUGHT -> Color(0xFF00ACC1).copy(alpha = 0.5f)
                                    else -> Color(0xFF1E88E5).copy(alpha = 0.85f)
                                }
                                drawCircle(
                                    color = pondColor,
                                    radius = pond.radius,
                                    center = Offset(pond.x, pond.y)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.4f),
                                    radius = pond.radius,
                                    center = Offset(pond.x, pond.y),
                                    style = Stroke(width = 2f)
                                )
                            }

                            // Obstacles
                            world.obstacles.forEach { obs ->
                                drawCircle(
                                    color = Color(0xFF757575),
                                    radius = obs.radius,
                                    center = Offset(obs.x, obs.y)
                                )
                                drawLine(
                                    color = Color(0xFF424242),
                                    start = Offset(obs.x - obs.radius * 0.5f, obs.y - obs.radius * 0.3f),
                                    end = Offset(obs.x + obs.radius * 0.5f, obs.y + obs.radius * 0.3f),
                                    strokeWidth = 3f
                                )
                            }

                            // Food
                            world.foods.forEach { food ->
                                drawCircle(
                                    color = Color(0xFF4CAF50),
                                    radius = 7f,
                                    center = Offset(food.x, food.y)
                                )
                            }

                            // Creatures
                            world.creatures.forEach { c ->
                                val radius = c.getRadius()
                                val center = Offset(c.x, c.y)

                                if (selectedCreature?.id == c.id) {
                                    drawCircle(
                                        color = Color(0xFFFFEB3B).copy(alpha = 0.4f),
                                        radius = radius * 1.8f,
                                        center = center
                                    )
                                }

                                drawCircle(
                                    color = Color(c.getColorHex()),
                                    radius = radius,
                                    center = center
                                )

                                // Direction line
                                val dirX = (center.x + cos(c.angle) * radius * 1.2f).toFloat()
                                val dirY = (center.y + sin(c.angle) * radius * 1.2f).toFloat()
                                drawLine(
                                    color = Color.Black,
                                    start = center,
                                    end = Offset(dirX, dirY),
                                    strokeWidth = 3f
                                )

                                if (c.genome.isPredator) {
                                    drawCircle(
                                        color = Color.Red,
                                        radius = radius * 0.4f,
                                        center = center
                                    )
                                }
                            }
                        }

                        // Floating Sector Overlay
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .background(Color(0xFFE0F7FA), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SECTOR 7-A",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Bottom info bar of sandbox
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "GENERATION",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = String.format("%04d", world.currentGeneration),
                                    fontSize = 15.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Box(modifier = Modifier.size(width = 1.dp, height = 24.dp).background(Color(0x1AFFFFFF)))
                            Column {
                                Text(
                                    "POPULATION",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = world.creatures.size.toString(),
                                    fontSize = 15.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { scale = (scale + 0.2f).coerceAtMost(4f) },
                                modifier = Modifier.size(32.dp).background(Color(0xFF2C2E31), CircleShape),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Transparent)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { scale = (scale - 0.2f).coerceAtLeast(0.4f) },
                                modifier = Modifier.size(32.dp).background(Color(0xFF2C2E31), CircleShape),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Transparent)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    scale = 1.0f
                                    offset = Offset(0f, 0f)
                                },
                                modifier = Modifier.size(32.dp).background(Color(0xFF2C2E31), CircleShape),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Transparent)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Recenter", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // 2. Secondary Bento View: Ecosystem Presets & Speed Controls
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E21)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = { showPresetSheet = true },
                            label = { Text("Gene Pool & Saves", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD0BCFF)) },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null, tint = Color(0xFFD0BCFF), modifier = Modifier.size(12.dp)) },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color(0xFF2C2E31),
                                labelColor = Color(0xFFD0BCFF)
                            ),
                            border = BorderStroke(1.dp, Color(0x1AFFFFFF))
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { viewModel.resetSimulation() },
                                modifier = Modifier.size(32.dp).background(Color(0xFF8C1D18).copy(alpha = 0.15f), CircleShape),
                                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Transparent)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset Simulation", tint = Color(0xFFF2B8B5), modifier = Modifier.size(16.dp))
                            }

                            Button(
                                onClick = {
                                    val nextSpeed = when (speed) {
                                        0 -> 1
                                        1 -> 2
                                        2 -> 4
                                        else -> 0
                                    }
                                    viewModel.setSimulationSpeed(nextSpeed)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (speed == 0) Color(0xFF8C1D18) else Color(0xFF4F378B)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                val text = when (speed) {
                                    0 -> "PAUSED"
                                    1 -> "1x Speed"
                                    2 -> "2x Speed"
                                    else -> "4x Speed"
                                }
                                Text(text, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.White)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ClimateButtonCompact("Normal", world.climate == Climate.NORMAL) {
                                    viewModel.changeClimate(Climate.NORMAL)
                                }
                                ClimateButtonCompact("Drought", world.climate == Climate.DROUGHT) {
                                    viewModel.changeClimate(Climate.DROUGHT)
                                }
                                ClimateButtonCompact("Flood", world.climate == Climate.FLOOD) {
                                    viewModel.changeClimate(Climate.FLOOD)
                                }
                                ClimateButtonCompact("Ice Age", world.climate == Climate.ICE_AGE) {
                                    viewModel.changeClimate(Climate.ICE_AGE)
                                }
                            }
                        }

                        Box(modifier = Modifier.size(width = 1.dp, height = 20.dp).background(Color(0x1AFFFFFF)))

                        IconButton(
                            onClick = { viewModel.triggerVolcano() },
                            modifier = Modifier.size(32.dp).background(Color(0xFFFF5722).copy(alpha = 0.15f), CircleShape)
                        ) {
                            Icon(Icons.Default.Whatshot, "Volcano", tint = Color(0xFFFF5722), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 3. Tertiary Bento View: Environmental Stress / God Panel
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E21)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GOD PANEL (TAP TO SPAWN)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF94A3B8),
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "ACTIVE: ${activeTool.name}",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD0BCFF)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GodToolButton(Icons.Default.TouchApp, "Select", activeTool == GodTool.SELECT) {
                            viewModel.setActiveTool(GodTool.SELECT)
                        }
                        GodToolButton(Icons.Default.Eco, "Plant", activeTool == GodTool.SPAWN_FOOD) {
                            viewModel.setActiveTool(GodTool.SPAWN_FOOD)
                        }
                        GodToolButton(Icons.Default.WaterDrop, "Water", activeTool == GodTool.SPAWN_WATER) {
                            viewModel.setActiveTool(GodTool.SPAWN_WATER)
                        }
                        GodToolButton(Icons.Default.Terrain, "Obstacle", activeTool == GodTool.SPAWN_OBSTACLE) {
                            viewModel.setActiveTool(GodTool.SPAWN_OBSTACLE)
                        }
                        GodToolButton(Icons.Default.Star, "Meteor", activeTool == GodTool.METEOR) {
                            viewModel.setActiveTool(GodTool.METEOR)
                        }
                        GodToolButton(Icons.Default.Pets, "+Herb", activeTool == GodTool.SPAWN_HERBIVORE) {
                            viewModel.setActiveTool(GodTool.SPAWN_HERBIVORE)
                        }
                        GodToolButton(Icons.Default.FlashOn, "+Pred", activeTool == GodTool.SPAWN_PREDATOR) {
                            viewModel.setActiveTool(GodTool.SPAWN_PREDATOR)
                        }
                    }
                }
            }
        }

        // 4. Saved Presets Dialogue Sheet
        if (showPresetSheet) {
            AlertDialog(
                onDismissRequest = { showPresetSheet = false },
                title = { Text("Gene Pool & Save States") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                    ) {
                        Button(
                            onClick = {
                                showPresetSheet = false
                                showSaveDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Current Simulation State")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Saved Slots", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))

                        if (savedSims.isEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                                Text("No saves yet", color = Color.Gray)
                            }
                        } else {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(savedSims) { sim ->
                                    Card(
                                        modifier = Modifier
                                            .width(160.dp)
                                            .padding(vertical = 4.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(sim.name, fontWeight = FontWeight.Bold, maxLines = 1)
                                            Text("Gen ${sim.generation}", fontSize = 11.sp, color = Color.Gray)
                                            Text("Pop: ${sim.creatureCount}", fontSize = 11.sp, color = Color.Gray)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Button(
                                                    onClick = {
                                                        viewModel.loadSimulation(sim)
                                                        showPresetSheet = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("Load", fontSize = 10.sp)
                                                }
                                                IconButton(
                                                    onClick = { viewModel.deleteSimulation(sim) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, "Delete", tint = Color.Red, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPresetSheet = false }) { Text("Close") }
                }
            )
        }

        // 5. Save State dialog
        if (showSaveDialog) {
            AlertDialog(
                onDismissRequest = { showSaveDialog = false },
                title = { Text("Save Simulation") },
                text = {
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it },
                        label = { Text("Save Slot Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.saveSimulation(saveName)
                        showSaveDialog = false
                        saveName = ""
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
                }
            )
        }

        // 6. Inspector panel overlay at very bottom
        AnimatedVisibility(
            visible = selectedCreature != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            selectedCreature?.let {
                InspectorPanel(
                    creature = it,
                    onClose = { viewModel.selectCreature(null) }
                )
            }
        }
    }
}

@Composable
fun ClimateButtonCompact(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = if (selected) Color(0xFFD0BCFF) else Color(0xFF2C2E31),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) Color.Transparent else Color(0x1AFFFFFF)),
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color(0xFF381E72) else Color(0xFFF1F5F9),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun GodToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (selected) Color(0xFFD0BCFF) else Color(0xFF2C2E31),
                    CircleShape
                )
                .border(
                    1.dp,
                    if (selected) Color.Transparent else Color(0x1AFFFFFF),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) Color(0xFF381E72) else Color(0xFF94A3B8),
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color(0xFFD0BCFF) else Color(0xFF94A3B8)
        )
    }
}

/**
 * Custom pointer touch handler to get simple click position on canvas
 */
suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectTapGesturesCustom(
    onTap: (Offset) -> Unit
) {
    detectTapGestures(
        onTap = { offset ->
            onTap(offset)
        }
    )
}
