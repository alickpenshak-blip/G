package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neat.NodeType
import com.example.simulation.Creature
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspectorPanel(
    creature: Creature,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(440.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1C1E21)
        ),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
        elevation = CardDefaults.cardElevation(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color(creature.getColorHex()), CircleShape)
                                .border(1.dp, Color.White, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (creature.genome.isPredator) "PREDATOR NEURAL ENGINE" else "HERBIVORE NEURAL ENGINE",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color(0xFFD0BCFF).copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "Gen ${creature.genome.generation}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD0BCFF),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "STATUS: ${creature.lastAction.uppercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD0BCFF)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.background(Color(0xFF2C2E31), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Panel", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Split stats & Neural network graph
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Left Column: Statistics
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatRow("Age State", "${creature.age.toInt()} / ${creature.genome.maxLifespan.toInt()}")
                    StatRow("Offspring", "${creature.childrenCount}")
                    StatRow("Velocity", String.format("%.2f m/s", creature.getSpeed()))
                    StatRow("Scale Size", String.format("%.1f x", creature.genome.baseSize))

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "VITAL SYSTEMS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 0.5.sp
                    )

                    NeedProgress("Energy level", (creature.energy / 100.0).toFloat(), Color(0xFF4CAF50))
                    NeedProgress("Hydration level", (creature.water / 100.0).toFloat(), Color(0xFF2196F3))
                    NeedProgress("Health integrity", (creature.health / 100.0).toFloat(), Color(0xFFE91E63))
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Right Column: Neural Network visualizer card
                Card(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0A0A0A)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0x1AFFFFFF))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "NEURAL MAP CONNECTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD0BCFF),
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        BrainNetworkCanvas(creature = creature, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun NeedProgress(label: String, progress: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 9.sp, color = Color(0xFF94A3B8))
            Text(String.format("%d%%", (progress * 100).toInt()), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = color,
            trackColor = Color(0x1AFFFFFF)
        )
    }
}

/**
 * Custom Canvas drawing the NEAT Neural Network in Real-Time with active node values.
 */
@Composable
fun BrainNetworkCanvas(creature: Creature, modifier: Modifier = Modifier) {
    val nodePositions = remember(creature.id, creature.genome.nodes.size) {
        mutableMapOf<Int, Offset>()
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val genome = creature.genome
        val inputs = genome.nodes.filter { it.value.type == NodeType.INPUT }.keys.toList().sorted()
        val outputs = genome.nodes.filter { it.value.type == NodeType.OUTPUT }.keys.toList().sorted()
        val hiddens = genome.nodes.filter { it.value.type == NodeType.HIDDEN }.keys.toList().sorted()

        // Inputs on Left
        inputs.forEachIndexed { index, id ->
            val py = if (inputs.size <= 1) h / 2f else h * 0.1f + (index.toFloat() / (inputs.size - 1)) * h * 0.8f
            nodePositions[id] = Offset(w * 0.15f, py)
        }

        // Outputs on Right
        outputs.forEachIndexed { index, id ->
            val py = if (outputs.size <= 1) h / 2f else h * 0.15f + (index.toFloat() / (outputs.size - 1)) * h * 0.7f
            nodePositions[id] = Offset(w * 0.85f, py)
        }

        // Hidden in the Middle
        if (hiddens.isNotEmpty()) {
            hiddens.forEachIndexed { index, id ->
                val angle = index * (2 * PI) / hiddens.size
                val rx = w * 0.22f
                val ry = h * 0.22f
                val px = w * 0.5f + rx * cos(angle).toFloat()
                val py = h * 0.5f + ry * sin(angle).toFloat()
                nodePositions[id] = Offset(px, py)
            }
        }

        // Connections
        for (conn in genome.connections) {
            if (!conn.enabled) continue
            val start = nodePositions[conn.fromNode] ?: continue
            val end = nodePositions[conn.toNode] ?: continue

            val connColor = if (conn.weight >= 0) {
                Color(0xFF4CAF50).copy(alpha = 0.6f)
            } else {
                Color(0xFFF44336).copy(alpha = 0.6f)
            }

            val strokeWidth = (kotlin.math.abs(conn.weight).toFloat() * 1.5f).coerceIn(1f, 5f)

            drawLine(
                color = connColor,
                start = start,
                end = end,
                strokeWidth = strokeWidth
            )
        }

        // Draw nodes with a glowing modern border
        nodePositions.forEach { (id, offset) ->
            val nodeGene = genome.nodes[id] ?: return@forEach
            val nodeColor = when (nodeGene.type) {
                NodeType.INPUT -> Color(0xFF2196F3)
                NodeType.OUTPUT -> Color(0xFFFF9800)
                NodeType.HIDDEN -> Color(0xFF9C27B0)
            }

            drawCircle(
                color = nodeColor,
                radius = 6.dp.toPx(),
                center = offset
            )

            drawCircle(
                color = Color.White,
                radius = 6.dp.toPx(),
                center = offset,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
