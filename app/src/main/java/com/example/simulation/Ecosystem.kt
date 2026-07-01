package com.example.simulation

import com.example.neat.Genome
import com.example.neat.NodeType
import java.util.UUID
import kotlin.math.*
import kotlin.random.Random

enum class Climate {
    NORMAL, DROUGHT, FLOOD, ICE_AGE
}

data class Food(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    val energyValue: Double = 35.0
)

data class Pond(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    var radius: Float = 60f
)

data class Obstacle(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    var radius: Float = 40f
)

data class HistoryRecord(
    val generation: Int,
    val population: Int,
    val predators: Int,
    val avgAge: Double,
    val avgBrainComplexity: Double,
    val timestamp: Long = System.currentTimeMillis()
)

class Creature(
    val id: String = UUID.randomUUID().toString(),
    var x: Float,
    var y: Float,
    var angle: Double = Random.nextDouble(0.0, 2 * PI), // radians
    val genome: Genome,
    var energy: Double = 80.0,
    var water: Double = 80.0,
    var health: Double = 100.0,
    var age: Double = 0.0,
    var childrenCount: Int = 0,
    var dead: Boolean = false,
    var deathReason: String = "",
    var lastAction: String = "Idle",
    var callCooldown: Int = 0,
    var biteCooldown: Int = 0
) {
    // Current sensor inputs for visualization
    @Transient var lastInputs: DoubleArray = DoubleArray(13)
    @Transient var lastOutputs: DoubleArray = DoubleArray(5)

    fun getRadius(): Float {
        return genome.baseSize.toFloat()
    }

    fun getSpeed(): Double {
        return genome.baseSpeed
    }

    fun getColorHex(): Int {
        val r = (genome.colorR * 255).toInt().coerceIn(0, 255)
        val g = (genome.colorG * 255).toInt().coerceIn(0, 255)
        val b = (genome.colorB * 255).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

class World(
    val width: Float = 1200f,
    val height: Float = 1200f
) {
    val creatures = mutableListOf<Creature>()
    val foods = mutableListOf<Food>()
    val ponds = mutableListOf<Pond>()
    val obstacles = mutableListOf<Obstacle>()
    var climate = Climate.NORMAL
    var tickCount: Long = 0
    var currentGeneration = 0

    // Evolution Stats History
    val history = mutableListOf<HistoryRecord>()

    init {
        resetAndSeed()
    }

    fun resetAndSeed() {
        creatures.clear()
        foods.clear()
        ponds.clear()
        obstacles.clear()
        tickCount = 0
        currentGeneration = 0
        history.clear()

        // 1. Spawn Ponds (Water Sources)
        spawnInitialPonds()

        // 2. Spawn Obstacles
        spawnInitialObstacles()

        // 3. Spawn initial Herbivores
        for (i in 0 until 35) {
            val (rx, ry) = getRandomSafePosition(15f)
            val genome = Genome.createMinimal(inputSize = 13, outputSize = 5, isPredator = false)
            creatures.add(Creature(x = rx, y = ry, genome = genome))
        }

        // 4. Spawn initial Predators
        for (i in 0 until 6) {
            val (rx, ry) = getRandomSafePosition(20f)
            val genome = Genome.createMinimal(inputSize = 13, outputSize = 5, isPredator = true)
            creatures.add(Creature(x = rx, y = ry, genome = genome))
        }

        // 5. Spawn Foods
        spawnFoods(50)
    }

    private fun spawnInitialPonds() {
        ponds.add(Pond(x = width * 0.25f, y = height * 0.25f, radius = 70f))
        ponds.add(Pond(x = width * 0.75f, y = height * 0.30f, radius = 80f))
        ponds.add(Pond(x = width * 0.50f, y = height * 0.75f, radius = 95f))
    }

    private fun spawnInitialObstacles() {
        obstacles.add(Obstacle(x = width * 0.5f, y = height * 0.4f, radius = 45f))
        obstacles.add(Obstacle(x = width * 0.2f, y = height * 0.65f, radius = 40f))
        obstacles.add(Obstacle(x = width * 0.8f, y = height * 0.65f, radius = 35f))
        obstacles.add(Obstacle(x = width * 0.5f, y = height * 0.15f, radius = 30f))
    }

    fun spawnFoods(count: Int) {
        for (i in 0 until count) {
            val (rx, ry) = getRandomSafePosition(10f)
            foods.add(Food(x = rx, y = ry))
        }
    }

    private fun getRandomSafePosition(margin: Float): Pair<Float, Float> {
        var tries = 0
        while (tries < 100) {
            val rx = Random.nextFloat() * (width - 2 * margin) + margin
            val ry = Random.nextFloat() * (height - 2 * margin) + margin
            
            // Check obstacle collision
            var colliding = false
            for (obs in obstacles) {
                val dx = rx - obs.x
                val dy = ry - obs.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < obs.radius + margin + 10f) {
                    colliding = true
                    break
                }
            }
            if (!colliding) return Pair(rx, ry)
            tries++
        }
        return Pair(Random.nextFloat() * width, Random.nextFloat() * height)
    }

    fun addCustomFood(x: Float, y: Float) {
        foods.add(Food(x = x, y = y))
    }

    fun addCustomWater(x: Float, y: Float) {
        ponds.add(Pond(x = x, y = y, radius = Random.nextFloat() * 30f + 50f))
    }

    fun addCustomObstacle(x: Float, y: Float) {
        obstacles.add(Obstacle(x = x, y = y, radius = Random.nextFloat() * 20f + 25f))
    }

    fun spawnCreatureAt(x: Float, y: Float, isPredator: Boolean) {
        val genome = Genome.createMinimal(13, 5, isPredator)
        creatures.add(Creature(x = x, y = y, genome = genome))
    }

    fun triggerMeteorStrike(cx: Float, cy: Float) {
        // Explodes in a radius of 200f
        val radius = 220f
        
        // Kill creatures in area
        val killedCount = creatures.count { c ->
            val dist = sqrt((c.x - cx).pow(2) + (c.y - cy).pow(2))
            dist < radius
        }
        creatures.removeIf { c ->
            val dist = sqrt((c.x - cx).pow(2) + (c.y - cy).pow(2))
            if (dist < radius) {
                c.dead = true
                c.deathReason = "Meteor Strike"
                true
            } else false
        }

        // Destroy food & obstacle
        foods.removeIf { f ->
            val dist = sqrt((f.x - cx).pow(2) + (f.y - cy).pow(2))
            dist < radius
        }

        // Leave water crator
        ponds.add(Pond(x = cx, y = cy, radius = 90f))

        // Create evolutionary bottleneck check, seed a few random plants nearby
        spawnFoods(15)
    }

    fun triggerVolcanoEruption() {
        // Erupts in the center
        val cx = width / 2f
        val cy = height / 2f
        
        // Spawn stone obstacles in a ring
        for (i in 0 until 8) {
            val angle = i * (2 * PI) / 8
            val r = 180f
            val ox = cx + r * cos(angle).toFloat()
            val oy = cy + r * sin(angle).toFloat()
            obstacles.add(Obstacle(x = ox, y = oy, radius = 35f))
        }

        // Destroy some creatures near center
        creatures.removeIf { c ->
            val dist = sqrt((c.x - cx).pow(2) + (c.y - cy).pow(2))
            if (dist < 250f) {
                c.dead = true
                c.deathReason = "Volcanic Ash"
                true
            } else false
        }
    }

    fun step() {
        tickCount++

        // Weather impact values
        val hungerMultiplier = when (climate) {
            Climate.ICE_AGE -> 1.5
            Climate.DROUGHT -> 1.1
            else -> 1.0
        }

        val thirstMultiplier = when (climate) {
            Climate.DROUGHT -> 1.8
            Climate.ICE_AGE -> 0.8
            else -> 1.0
        }

        // 1. Food Regeneration
        val maxFood = when (climate) {
            Climate.DROUGHT -> 30
            Climate.FLOOD -> 75
            else -> 90
        }
        if (foods.size < maxFood && Random.nextDouble() < (if (climate == Climate.DROUGHT) 0.05 else 0.15)) {
            spawnFoods(1)
        }

        // 2. Drought dries ponds slowly
        if (climate == Climate.DROUGHT && ponds.isNotEmpty() && Random.nextDouble() < 0.005) {
            val p = ponds.random()
            p.radius -= 5f
            if (p.radius < 20f) {
                ponds.remove(p)
            }
        }

        // 3. Flood adds new ponds sometimes
        if (climate == Climate.FLOOD && ponds.size < 6 && Random.nextDouble() < 0.001) {
            val (rx, ry) = getRandomSafePosition(80f)
            ponds.add(Pond(x = rx, y = ry, radius = 50f))
        }

        val offspringsToSpawn = mutableListOf<Creature>()

        // 4. Update Creatures
        val iterator = creatures.iterator()
        while (iterator.hasNext()) {
            val c = iterator.next()
            c.age += 1.0

            // Constant metabolic cost (size and speed based!)
            val sizeCost = c.genome.baseSize / 12.0
            val speedCost = (c.genome.baseSpeed / 3.0).pow(2)
            val metabolism = 0.08 * sizeCost * speedCost * hungerMultiplier
            
            c.energy -= metabolism
            c.water -= 0.10 * thirstMultiplier

            // Call / Scream cooldown
            if (c.callCooldown > 0) c.callCooldown--
            if (c.biteCooldown > 0) c.biteCooldown--

            // Age impact
            if (c.age > c.genome.maxLifespan) {
                c.health -= 0.5
            }

            // Health management
            if (c.energy <= 0.0) {
                c.health -= 1.5
                c.energy = 0.0
            }
            if (c.water <= 0.0) {
                c.health -= 1.5
                c.water = 0.0
            }
            // Recover health if well fed
            if (c.energy > 50.0 && c.water > 50.0 && c.health < 100.0) {
                c.health += 0.2
                c.health = c.health.coerceAtMost(100.0)
            }

            // Check Death
            if (c.health <= 0.0) {
                c.dead = true
                c.deathReason = if (c.energy <= 0.0) "Starvation" else if (c.water <= 0.0) "Dehydration" else "Old Age"
                iterator.remove()
                continue
            }

            // Gather inputs
            val inputs = gatherSensors(c)
            c.lastInputs = inputs

            // Evaluate Neural Network
            val outputs = c.genome.evaluate(inputs)
            c.lastOutputs = outputs

            // Output actions
            val moveForward = outputs[0] // 0..1
            val turn = outputs[1]        // -1..1
            val tryBiteEat = outputs[2]  // 0..1
            val tryMate = outputs[3]     // 0..1
            val tryCall = outputs[4]     // 0..1

            // Turn & Rotate
            c.angle += turn * 0.15
            c.angle = (c.angle + 2 * PI) % (2 * PI)

            // Move
            val currentSpeed = c.getSpeed() * max(0.2, moveForward) * (if (climate == Climate.ICE_AGE) 0.7 else 1.0)
            val dx = currentSpeed * cos(c.angle)
            val dy = currentSpeed * sin(c.angle)

            // Check obstacle collisions
            var targetX = c.x + dx.toFloat()
            var targetY = c.y + dy.toFloat()
            var collision = false
            for (obs in obstacles) {
                val dist = sqrt((targetX - obs.x).pow(2) + (targetY - obs.y).pow(2))
                if (dist < obs.radius + c.getRadius()) {
                    collision = true
                    // Slither around obstacle or bounce
                    val normalX = (targetX - obs.x) / dist
                    val normalY = (targetY - obs.y) / dist
                    targetX = obs.x + (obs.radius + c.getRadius() + 1f) * normalX
                    targetY = obs.y + (obs.radius + c.getRadius() + 1f) * normalY
                    break
                }
            }

            // Keep in bounds
            c.x = targetX.coerceIn(c.getRadius(), width - c.getRadius())
            c.y = targetY.coerceIn(c.getRadius(), height - c.getRadius())

            c.lastAction = "Searching..."

            // EAT / DRINK / BITE action
            if (tryBiteEat > 0.4) {
                c.lastAction = "Biting/Eating"
                if (c.genome.isPredator) {
                    // Attack herbivores or other creatures
                    if (c.biteCooldown == 0) {
                        val victim = creatures.firstOrNull { other ->
                            other != c && !other.genome.isPredator && sqrt((other.x - c.x).pow(2) + (other.y - c.y).pow(2)) < (c.getRadius() + other.getRadius() + 25f)
                        }
                        if (victim != null) {
                            victim.health -= 35.0
                            c.energy = (c.energy + 40.0).coerceAtMost(100.0)
                            c.biteCooldown = 15
                            c.lastAction = "Hunt Success!"
                        }
                    }
                } else {
                    // Eat Food
                    val foodToEat = foods.firstOrNull { f ->
                        sqrt((f.x - c.x).pow(2) + (f.y - c.y).pow(2)) < (c.getRadius() + 25f)
                    }
                    if (foodToEat != null) {
                        foods.remove(foodToEat)
                        c.energy = (c.energy + foodToEat.energyValue).coerceAtMost(100.0)
                        c.lastAction = "Ate Plant"
                    }

                    // Drink Water if near pond
                    val nearPond = ponds.any { p ->
                        sqrt((p.x - c.x).pow(2) + (p.y - c.y).pow(2)) < (p.radius + c.getRadius() + 15f)
                    }
                    if (nearPond) {
                        c.water = (c.water + 45.0).coerceAtMost(100.0)
                        c.lastAction = "Drinking"
                    }
                }
            }

            // CALL action
            if (tryCall > 0.5 && c.callCooldown == 0) {
                c.callCooldown = 40
                c.lastAction = "Called Out"
            }

            // MATE/REPRODUCE action
            // To prevent instant population explosion, we require mate energy threshold, 
            // and partner to also be close and have energy.
            if (tryMate > 0.5 && c.energy > c.genome.mateEnergyThreshold) {
                c.lastAction = "Seeking Mate"
                // Find potential partner
                val partner = creatures.firstOrNull { other ->
                    other != c && other.genome.isPredator == c.genome.isPredator &&
                    other.energy > other.genome.mateEnergyThreshold &&
                    sqrt((other.x - c.x).pow(2) + (other.y - c.y).pow(2)) < (c.getRadius() + other.getRadius() + 35f)
                }

                if (partner != null) {
                    // Reproduce!
                    c.energy -= 30.0
                    partner.energy -= 30.0
                    c.childrenCount++
                    partner.childrenCount++

                    val childGenome = c.genome.crossover(partner.genome)
                    childGenome.mutate(rate = 0.2) // mutate offspring
                    
                    // Spawn offspring nearby with random safe offset
                    val rx = (c.x + Random.nextFloat() * 40f - 20f).coerceIn(10f, width - 10f)
                    val ry = (c.y + Random.nextFloat() * 40f - 20f).coerceIn(10f, height - 10f)
                    offspringsToSpawn.add(Creature(x = rx, y = ry, genome = childGenome))
                    c.lastAction = "Mated!"
                } else if (Random.nextDouble() < 0.005) {
                    // Asexual/mitosis fallback for survival if isolated but has high energy (rare)
                    if (c.energy > 90.0) {
                        c.energy -= 45.0
                        c.childrenCount++
                        val childGenome = c.genome.copy()
                        childGenome.mutate(rate = 0.25)
                        val rx = (c.x + Random.nextFloat() * 40f - 20f).coerceIn(10f, width - 10f)
                        val ry = (c.y + Random.nextFloat() * 40f - 20f).coerceIn(10f, height - 10f)
                        offspringsToSpawn.add(Creature(x = rx, y = ry, genome = childGenome))
                        c.lastAction = "Asexual Split"
                    }
                }
            }
        }

        creatures.addAll(offspringsToSpawn)

        // Make sure the species never goes fully extinct unless player wants
        if (creatures.count { !it.genome.isPredator } < 4) {
            // Spawn a few default herbivores to save ecosystem
            for (i in 0 until 5) {
                val (rx, ry) = getRandomSafePosition(15f)
                val genome = Genome.createMinimal(13, 5, isPredator = false)
                creatures.add(Creature(x = rx, y = ry, genome = genome))
            }
        }

        // Cap maximum population to prevent sluggishness (e.g. max 100 creatures)
        if (creatures.size > 90) {
            // Cull the oldest or least fit creatures to maintain balance
            creatures.sortBy { it.energy }
            while (creatures.size > 80) {
                creatures.removeAt(0)
            }
        }

        // 5. Update Max Generation & History
        val maxGen = creatures.maxOfOrNull { it.genome.generation } ?: 0
        if (maxGen > currentGeneration) {
            currentGeneration = maxGen
        }

        // Record history every 100 ticks
        if (tickCount % 100L == 0L) {
            val totalPredators = creatures.count { it.genome.isPredator }
            val avgAge = creatures.map { it.age }.average().let { if (it.isNaN()) 0.0 else it }
            val avgComplexity = creatures.map { it.genome.connections.size }.average().let { if (it.isNaN()) 0.0 else it }
            history.add(
                HistoryRecord(
                    generation = currentGeneration,
                    population = creatures.size,
                    predators = totalPredators,
                    avgAge = avgAge,
                    avgBrainComplexity = avgComplexity
                )
            )
            // Cap history size to 40 entries
            if (history.size > 40) {
                history.removeAt(0)
            }
        }
    }

    private fun gatherSensors(c: Creature): DoubleArray {
        val sensors = DoubleArray(13)

        // Internal states (0..1)
        sensors[0] = (100.0 - c.energy) / 100.0 // hunger
        sensors[1] = (100.0 - c.water) / 100.0  // thirst
        sensors[2] = c.age / c.genome.maxLifespan // age ratio
        sensors[3] = c.health / 100.0           // health

        // Closest Food
        var closestFood: Food? = null
        var minFoodDist = Double.MAX_VALUE
        for (f in foods) {
            val dist = sqrt((f.x - c.x).pow(2) + (f.y - c.y).pow(2)).toDouble()
            if (dist < minFoodDist) {
                minFoodDist = dist
                closestFood = f
            }
        }
        if (closestFood != null) {
            sensors[4] = 1.0 / (1.0 + minFoodDist / 200.0) // closer = higher
            val angleToFood = atan2((closestFood.y - c.y).toDouble(), (closestFood.x - c.x).toDouble())
            sensors[5] = normalizeAngle(angleToFood - c.angle) / PI // relative angle -1..1
        } else {
            sensors[4] = 0.0
            sensors[5] = 0.0
        }

        // Closest Water (Pond)
        var closestPond: Pond? = null
        var minPondDist = Double.MAX_VALUE
        for (p in ponds) {
            // Distance to the pond edge
            val dist = max(0.0, sqrt((p.x - c.x).pow(2) + (p.y - c.y).pow(2)).toDouble() - p.radius)
            if (dist < minPondDist) {
                minPondDist = dist
                closestPond = p
            }
        }
        if (closestPond != null) {
            sensors[6] = 1.0 / (1.0 + minPondDist / 200.0)
            val angleToPond = atan2((closestPond.y - c.y).toDouble(), (closestPond.x - c.x).toDouble())
            sensors[7] = normalizeAngle(angleToPond - c.angle) / PI
        } else {
            sensors[6] = 0.0
            sensors[7] = 0.0
        }

        // Closest Ally (friend) of same type
        var closestAlly: Creature? = null
        var minAllyDist = Double.MAX_VALUE
        for (other in creatures) {
            if (other == c || other.genome.isPredator != c.genome.isPredator) continue
            val dist = sqrt((other.x - c.x).pow(2) + (other.y - c.y).pow(2)).toDouble()
            if (dist < minAllyDist) {
                minAllyDist = dist
                closestAlly = other
            }
        }
        if (closestAlly != null) {
            sensors[8] = 1.0 / (1.0 + minAllyDist / 200.0)
            val angleToAlly = atan2((closestAlly.y - c.y).toDouble(), (closestAlly.x - c.x).toDouble())
            sensors[9] = normalizeAngle(angleToAlly - c.angle) / PI
        } else {
            sensors[8] = 0.0
            sensors[9] = 0.0
        }

        // Closest Threat (Predators if Herbivore, or Walls/Other obstacles)
        var closestThreat: Creature? = null
        var minThreatDist = Double.MAX_VALUE
        
        if (!c.genome.isPredator) {
            // Herbivore senses predators
            for (other in creatures) {
                if (!other.genome.isPredator) continue
                val dist = sqrt((other.x - c.x).pow(2) + (other.y - c.y).pow(2)).toDouble()
                if (dist < minThreatDist) {
                    minThreatDist = dist
                    closestThreat = other
                }
            }
        } else {
            // Predator senses competitors (other predators)
            for (other in creatures) {
                if (other == c || !other.genome.isPredator) continue
                val dist = sqrt((other.x - c.x).pow(2) + (other.y - c.y).pow(2)).toDouble()
                if (dist < minThreatDist) {
                    minThreatDist = dist
                    closestThreat = other
                }
            }
        }

        if (closestThreat != null) {
            sensors[10] = 1.0 / (1.0 + minThreatDist / 200.0)
            val angleToThreat = atan2((closestThreat.y - c.y).toDouble(), (closestThreat.x - c.x).toDouble())
            sensors[11] = normalizeAngle(angleToThreat - c.angle) / PI
        } else {
            // Threat of hitting wall
            val distToLeft = c.x.toDouble()
            val distToRight = (width - c.x).toDouble()
            val distToTop = c.y.toDouble()
            val distToBottom = (height - c.y).toDouble()
            val minDistToWall = minOf(distToLeft, distToRight, distToTop, distToBottom)
            
            sensors[10] = 1.0 / (1.0 + minDistToWall / 100.0)
            // Senses relative direction to center of island to stay safe
            val angleToCenter = atan2((height / 2f - c.y).toDouble(), (width / 2f - c.x).toDouble())
            sensors[11] = normalizeAngle(angleToCenter - c.angle) / PI
        }

        // Constant bias
        sensors[12] = 1.0

        return sensors
    }

    private fun normalizeAngle(angle: Double): Double {
        var a = angle
        while (a < -PI) a += 2 * PI
        while (a > PI) a -= 2 * PI
        return a
    }
}
