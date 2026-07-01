package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.simulation.HistoryRecord
import kotlin.math.max

@Composable
fun StatsScreen(
    history: List<HistoryRecord>,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F1113))
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "ECOLOGICAL METRICS",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            letterSpacing = 1.sp
        )

        if (history.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E21)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Gathering data... Let the simulation run for a few seconds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        } else {
            // 1. Population Trend Chart Bento Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E21)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "POPULATION DYNAMICS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD0BCFF),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    PopulationChart(history = history, modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp))

                    Spacer(modifier = Modifier.height(12.dp))
                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFF4CAF50), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Herbivores", fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(24.dp))
                        Box(modifier = Modifier.size(8.dp).background(Color(0xFFF44336), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Predators", fontSize = 11.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Complexity Trend Chart Bento Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1E21)),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "BRAIN COMPLEXITY (SYNAPSES COUNT)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD0BCFF),
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    ComplexityChart(history = history, modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp))
                }
            }

            // 3. Current Overview Panel Bento Card
            val lastRecord = history.last()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1C1E21)
                ),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0x1AFFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatSummaryItem("Total Population", "${lastRecord.population}")
                    StatSummaryItem("Predators Active", "${lastRecord.predators}")
                    StatSummaryItem("Avg Connections", String.format("%.1f", lastRecord.avgBrainComplexity))
                }
            }
        }
    }
}

@Composable
fun StatSummaryItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
        )
    }
}

@Composable
fun PopulationChart(history: List<HistoryRecord>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val paddingLeft = 40f
        val paddingBottom = 40f
        val chartWidth = w - paddingLeft
        val chartHeight = h - paddingBottom

        // Find max population for scaling
        var maxPop = 0
        history.forEach {
            maxPop = maxOf(maxPop, it.population)
        }
        maxPop = max(40, maxPop) // safe lower bound

        // Draw grids with high-tech very faint lines
        val gridCount = 4
        for (i in 0..gridCount) {
            val y = chartHeight - (i.toFloat() / gridCount) * chartHeight
            drawLine(
                color = Color(0x12FFFFFF),
                start = Offset(paddingLeft, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        // Generate lines
        if (history.size > 1) {
            val stepX = chartWidth / (history.size - 1)
            val herbivorePath = Path()
            val predatorPath = Path()

            history.forEachIndexed { index, rec ->
                val x = paddingLeft + index * stepX
                
                // Herbivores count = population - predators
                val herbivores = max(0, rec.population - rec.predators)
                val yHerb = chartHeight - (herbivores.toFloat() / maxPop) * chartHeight
                val yPred = chartHeight - (rec.predators.toFloat() / maxPop) * chartHeight

                if (index == 0) {
                    herbivorePath.moveTo(x, yHerb)
                    predatorPath.moveTo(x, yPred)
                } else {
                    herbivorePath.lineTo(x, yHerb)
                    predatorPath.lineTo(x, yPred)
                }
            }

            // Draw Paths
            drawPath(
                path = herbivorePath,
                color = Color(0xFF4CAF50),
                style = Stroke(width = 4f)
            )

            drawPath(
                path = predatorPath,
                color = Color(0xFFF44336),
                style = Stroke(width = 4f)
            )
        }
    }
}

@Composable
fun ComplexityChart(history: List<HistoryRecord>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val paddingLeft = 40f
        val paddingBottom = 40f
        val chartWidth = w - paddingLeft
        val chartHeight = h - paddingBottom

        // Find max complexity for scaling
        var maxComplex = 0.0
        history.forEach {
            maxComplex = maxOf(maxComplex, it.avgBrainComplexity)
        }
        maxComplex = max(10.0, maxComplex) // safe lower bound

        // Draw grids
        val gridCount = 3
        for (i in 0..gridCount) {
            val y = chartHeight - (i.toFloat() / gridCount) * chartHeight
            drawLine(
                color = Color(0x12FFFFFF),
                start = Offset(paddingLeft, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        if (history.size > 1) {
            val stepX = chartWidth / (history.size - 1)
            val path = Path()

            history.forEachIndexed { index, rec ->
                val x = paddingLeft + index * stepX
                val y = chartHeight - (rec.avgBrainComplexity.toFloat() / maxComplex.toFloat()) * chartHeight

                if (index == 0) {
                    path.moveTo(x, y)
                } else {
                    path.lineTo(x, y)
                }
            }

            drawPath(
                path = path,
                color = Color(0xFF9C27B0),
                style = Stroke(width = 4f)
            )
        }
    }
}
