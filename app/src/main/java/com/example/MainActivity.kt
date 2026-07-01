package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SimulationScreen
import com.example.ui.SimulationViewModel
import com.example.ui.StatsScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainContainer()
            }
        }
    }
}

@Composable
fun BentoHeader(onSettingsClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Evo-Island",
                style = MaterialTheme.typography.titleLarge,
                color = Color(0xFFF1F5F9),
                fontWeight = FontWeight.Medium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF4ADE80), CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SIMULATION ACTIVE",
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .size(44.dp)
                .background(Color(0xFF1C1E21), CircleShape)
                .border(1.dp, Color(0x1AFFFFFF), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = Color(0xFFF1F5F9),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BentoBottomBar(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    Surface(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = Color(0xFF1C1E21),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
        tonalElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tab 1: Oasis / Island Sandbox
            val tab1Selected = selectedTab == 0
            val tab1Color = if (tab1Selected) Color(0xFFD0BCFF) else Color(0xFF94A3B8)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTabSelected(0) }
                    .padding(vertical = 4.dp, horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Pets,
                    contentDescription = "Oasis",
                    tint = tab1Color,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "OASIS",
                    fontSize = 9.sp,
                    color = tab1Color,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }

            // Central Interactive Play indicator
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFFD0BCFF), RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Active",
                    tint = Color(0xFF381E72),
                    modifier = Modifier.size(24.dp)
                )
            }

            // Tab 2: Evolution Stats / Data Dashboard
            val tab2Selected = selectedTab == 1
            val tab2Color = if (tab2Selected) Color(0xFFD0BCFF) else Color(0xFF94A3B8)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTabSelected(1) }
                    .padding(vertical = 4.dp, horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = "Data",
                    tint = tab2Color,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "DATA",
                    fontSize = 9.sp,
                    color = tab2Color,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun MainContainer() {
    val viewModel: SimulationViewModel = viewModel()
    val worldState by viewModel.worldState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0F1113),
        bottomBar = {
            BentoBottomBar(selectedTab = selectedTab, onTabSelected = { selectedTab = it })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            var showInfoDialog by remember { mutableStateOf(false) }
            BentoHeader(onSettingsClick = { showInfoDialog = true })

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                if (selectedTab == 0) {
                    SimulationScreen(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    StatsScreen(
                        history = worldState.history,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (showInfoDialog) {
                AlertDialog(
                    onDismissRequest = { showInfoDialog = false },
                    title = { Text("Evo-Island Sandbox Info") },
                    text = {
                        Text("Welcome to Evo-Island, an offline-first genetic simulation powered by a real-time NEAT Neural Network engine.\n\nUse the God Panel to spawn resources and stress agents, and watch real-time evolution unfold before your eyes in a high-performance, modular Bento UI.")
                    },
                    confirmButton = {
                        Button(onClick = { showInfoDialog = false }) {
                            Text("Acknowledge")
                        }
                    }
                )
            }
        }
    }
}
