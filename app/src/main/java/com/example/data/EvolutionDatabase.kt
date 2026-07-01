package com.example.data

import android.content.Context
import androidx.room.*
import com.example.neat.ConnectionGene
import com.example.neat.Genome
import com.example.neat.NodeGene
import com.example.neat.NodeType
import com.example.simulation.Climate
import com.example.simulation.Creature
import com.example.simulation.Food
import com.example.simulation.Obstacle
import com.example.simulation.Pond
import com.example.simulation.World
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_simulations")
data class SavedSimulation(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val timestamp: Long = System.currentTimeMillis(),
    val tickCount: Long,
    val generation: Int,
    val creatureCount: Int,
    val climate: String,
    val worldStateJson: String
)

@Dao
interface SavedSimulationDao {
    @Query("SELECT * FROM saved_simulations ORDER BY timestamp DESC")
    fun getAllSimulations(): Flow<List<SavedSimulation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSimulation(sim: SavedSimulation)

    @Delete
    suspend fun deleteSimulation(sim: SavedSimulation)
}

@Database(entities = [SavedSimulation::class], version = 1, exportSchema = false)
abstract class EvolutionDatabase : RoomDatabase() {
    abstract fun savedSimulationDao(): SavedSimulationDao

    companion object {
        @Volatile
        private var INSTANCE: EvolutionDatabase? = null

        fun getDatabase(context: Context): EvolutionDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    EvolutionDatabase::class.java,
                    "evolution_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

/**
 * A highly robust, custom light JSON serializer to avoid complex reflection or KSP build mismatches.
 * We can serialize the core state (Creatures, Foods, Obstacles, Ponds) manually or using basic Moshi.
 * Let's implement a clean Moshi-based converter.
 */
object WorldSerializer {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Helper data classes to pack the world data
    data class WorldDataPack(
        val width: Float,
        val height: Float,
        val tickCount: Long,
        val currentGeneration: Int,
        val climate: String,
        val foods: List<FoodPack>,
        val ponds: List<PondPack>,
        val obstacles: List<ObstaclePack>,
        val creatures: List<CreaturePack>
    )

    data class FoodPack(val x: Float, val y: Float)
    data class PondPack(val x: Float, val y: Float, val radius: Float)
    data class ObstaclePack(val x: Float, val y: Float, val radius: Float)

    data class CreaturePack(
        val x: Float,
        val y: Float,
        val angle: Double,
        val energy: Double,
        val water: Double,
        val health: Double,
        val age: Double,
        val childrenCount: Int,
        // Genome
        val isPredator: Boolean,
        val baseSpeed: Double,
        val baseSize: Double,
        val colorR: Float,
        val colorG: Float,
        val colorB: Float,
        val maxLifespan: Double,
        val mateEnergyThreshold: Double,
        val generation: Int,
        val nodeGenes: List<NodeGenePack>,
        val connectionGenes: List<ConnectionGenePack>
    )

    data class NodeGenePack(val id: Int, val type: String, val bias: Double)
    data class ConnectionGenePack(val fromNode: Int, val toNode: Int, val weight: Double, val enabled: Boolean, val innovation: Int)

    fun serialize(world: World): String {
        val adapter = moshi.adapter(WorldDataPack::class.java)

        val foodPacks = world.foods.map { FoodPack(it.x, it.y) }
        val pondPacks = world.ponds.map { PondPack(it.x, it.y, it.radius) }
        val obstaclePacks = world.obstacles.map { ObstaclePack(it.x, it.y, it.radius) }

        val creaturePacks = world.creatures.map { c ->
            val nodePacks = c.genome.nodes.map { (_, n) ->
                NodeGenePack(n.id, n.type.name, n.bias)
            }
            val connPacks = c.genome.connections.map {
                ConnectionGenePack(it.fromNode, it.toNode, it.weight, it.enabled, it.innovation)
            }
            CreaturePack(
                x = c.x,
                y = c.y,
                angle = c.angle,
                energy = c.energy,
                water = c.water,
                health = c.health,
                age = c.age,
                childrenCount = c.childrenCount,
                isPredator = c.genome.isPredator,
                baseSpeed = c.genome.baseSpeed,
                baseSize = c.genome.baseSize,
                colorR = c.genome.colorR,
                colorG = c.genome.colorG,
                colorB = c.genome.colorB,
                maxLifespan = c.genome.maxLifespan,
                mateEnergyThreshold = c.genome.mateEnergyThreshold,
                generation = c.genome.generation,
                nodeGenes = nodePacks,
                connectionGenes = connPacks
            )
        }

        val pack = WorldDataPack(
            width = world.width,
            height = world.height,
            tickCount = world.tickCount,
            currentGeneration = world.currentGeneration,
            climate = world.climate.name,
            foods = foodPacks,
            ponds = pondPacks,
            obstacles = obstaclePacks,
            creatures = creaturePacks
        )

        return adapter.toJson(pack)
    }

    fun deserialize(json: String): World? {
        return try {
            val adapter = moshi.adapter(WorldDataPack::class.java)
            val pack = adapter.fromJson(json) ?: return null

            val world = World(pack.width, pack.height)
            world.tickCount = pack.tickCount
            world.currentGeneration = pack.currentGeneration
            world.climate = Climate.valueOf(pack.climate)

            world.foods.clear()
            pack.foods.forEach { world.foods.add(Food(x = it.x, y = it.y)) }

            world.ponds.clear()
            pack.ponds.forEach { world.ponds.add(Pond(x = it.x, y = it.y, radius = it.radius)) }

            world.obstacles.clear()
            pack.obstacles.forEach { world.obstacles.add(Obstacle(x = it.x, y = it.y, radius = it.radius)) }

            world.creatures.clear()
            pack.creatures.forEach { cp ->
                val nodes = cp.nodeGenes.associate { n ->
                    n.id to NodeGene(n.id, NodeType.valueOf(n.type), n.bias)
                }.toMutableMap()

                val conns = cp.connectionGenes.map { c ->
                    ConnectionGene(c.fromNode, c.toNode, c.weight, c.enabled, c.innovation)
                }.toMutableList()

                val genome = Genome(
                    nodes = nodes,
                    connections = conns,
                    baseSpeed = cp.baseSpeed,
                    baseSize = cp.baseSize,
                    colorR = cp.colorR,
                    colorG = cp.colorG,
                    colorB = cp.colorB,
                    maxLifespan = cp.maxLifespan,
                    mateEnergyThreshold = cp.mateEnergyThreshold,
                    isPredator = cp.isPredator,
                    generation = cp.generation
                )

                val creature = Creature(
                    x = cp.x,
                    y = cp.y,
                    angle = cp.angle,
                    genome = genome,
                    energy = cp.energy,
                    water = cp.water,
                    health = cp.health,
                    age = cp.age,
                    childrenCount = cp.childrenCount
                )
                world.creatures.add(creature)
            }
            world
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
