package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EvolutionDatabase
import com.example.data.SavedSimulation
import com.example.data.WorldSerializer
import com.example.simulation.Climate
import com.example.simulation.Creature
import com.example.simulation.World
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.math.pow

enum class GodTool {
    SELECT, SPAWN_FOOD, SPAWN_WATER, SPAWN_OBSTACLE, METEOR, SPAWN_HERBIVORE, SPAWN_PREDATOR
}

class SimulationViewModel(application: Application) : AndroidViewModel(application) {

    private val database = EvolutionDatabase.getDatabase(application)
    private val dao = database.savedSimulationDao()

    private var activeWorld = World(1200f, 1200f)

    private val _worldState = MutableStateFlow(activeWorld)
    val worldState: StateFlow<World> = _worldState.asStateFlow()

    private val _selectedCreature = MutableStateFlow<Creature?>(null)
    val selectedCreature: StateFlow<Creature?> = _selectedCreature.asStateFlow()

    private val _simulationSpeed = MutableStateFlow(1) // 0 = Paused, 1 = 1x, 2 = 2x, 4 = 4x
    val simulationSpeed: StateFlow<Int> = _simulationSpeed.asStateFlow()

    private val _activeTool = MutableStateFlow(GodTool.SELECT)
    val activeTool: StateFlow<GodTool> = _activeTool.asStateFlow()

    private val _savedSimulations = MutableStateFlow<List<SavedSimulation>>(emptyList())
    val savedSimulations: StateFlow<List<SavedSimulation>> = _savedSimulations.asStateFlow()

    // Trigger state to notify Compose that world ticked and should redraw
    private val _refreshTrigger = MutableStateFlow(0L)
    val refreshTrigger: StateFlow<Long> = _refreshTrigger.asStateFlow()

    private var simJob: Job? = null

    init {
        loadSavedSimulations()
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            while (isActive) {
                val speed = _simulationSpeed.value
                if (speed > 0) {
                    // Run "speed" iterations per frame
                    repeat(speed) {
                        activeWorld.step()
                    }
                    _refreshTrigger.value = activeWorld.tickCount
                    
                    // Keep the selected creature updated in real-time
                    val selected = _selectedCreature.value
                    if (selected != null) {
                        // Find the updated creature instance in the world
                        val current = activeWorld.creatures.find { it.id == selected.id }
                        if (current != null) {
                            _selectedCreature.value = current
                        } else {
                            // Selected creature died!
                            _selectedCreature.value = null
                        }
                    }
                }
                // Target ~30-40 frames per second for smooth physics
                delay(30)
            }
        }
    }

    private fun loadSavedSimulations() {
        viewModelScope.launch {
            dao.getAllSimulations().collect {
                _savedSimulations.value = it
            }
        }
    }

    fun selectCreature(creature: Creature?) {
        _selectedCreature.value = creature
    }

    fun setSimulationSpeed(speed: Int) {
        _simulationSpeed.value = speed
    }

    fun setActiveTool(tool: GodTool) {
        _activeTool.value = tool
    }

    fun changeClimate(climate: Climate) {
        activeWorld.climate = climate
        _worldState.value = activeWorld
        _refreshTrigger.value = activeWorld.tickCount
    }

    fun triggerVolcano() {
        activeWorld.triggerVolcanoEruption()
        _refreshTrigger.value = activeWorld.tickCount
    }

    fun resetSimulation() {
        activeWorld.resetAndSeed()
        _selectedCreature.value = null
        _worldState.value = activeWorld
        _refreshTrigger.value = 0L
    }

    fun handleCanvasClick(clickX: Float, clickY: Float) {
        when (_activeTool.value) {
            GodTool.SELECT -> {
                // Find creature under cursor
                val clicked = activeWorld.creatures.firstOrNull { c ->
                    val dist = sqrt((c.x - clickX).toDouble().pow(2) + (c.y - clickY).toDouble().pow(2))
                    dist < c.getRadius() + 30f // generous click margin
                }
                selectCreature(clicked)
            }
            GodTool.SPAWN_FOOD -> {
                activeWorld.addCustomFood(clickX, clickY)
            }
            GodTool.SPAWN_WATER -> {
                activeWorld.addCustomWater(clickX, clickY)
            }
            GodTool.SPAWN_OBSTACLE -> {
                activeWorld.addCustomObstacle(clickX, clickY)
            }
            GodTool.METEOR -> {
                activeWorld.triggerMeteorStrike(clickX, clickY)
            }
            GodTool.SPAWN_HERBIVORE -> {
                activeWorld.spawnCreatureAt(clickX, clickY, isPredator = false)
            }
            GodTool.SPAWN_PREDATOR -> {
                activeWorld.spawnCreatureAt(clickX, clickY, isPredator = true)
            }
        }
        _refreshTrigger.value = activeWorld.tickCount
    }

    fun saveSimulation(name: String) {
        viewModelScope.launch {
            val json = WorldSerializer.serialize(activeWorld)
            val sim = SavedSimulation(
                name = name.ifEmpty { "Simulation #${activeWorld.tickCount / 100}" },
                tickCount = activeWorld.tickCount,
                generation = activeWorld.currentGeneration,
                creatureCount = activeWorld.creatures.size,
                climate = activeWorld.climate.name,
                worldStateJson = json
            )
            dao.insertSimulation(sim)
        }
    }

    fun loadSimulation(savedSim: SavedSimulation) {
        val restored = WorldSerializer.deserialize(savedSim.worldStateJson)
        if (restored != null) {
            activeWorld = restored
            _selectedCreature.value = null
            _worldState.value = activeWorld
            _refreshTrigger.value = restored.tickCount
        }
    }

    fun deleteSimulation(savedSim: SavedSimulation) {
        viewModelScope.launch {
            dao.deleteSimulation(savedSim)
        }
    }
}
