package com.example.neat

import kotlin.math.tanh
import kotlin.random.Random

enum class NodeType {
    INPUT, HIDDEN, OUTPUT
}

data class NodeGene(
    val id: Int,
    val type: NodeType,
    var bias: Double = 0.0
) {
    fun copy(): NodeGene = NodeGene(id, type, bias)
}

data class ConnectionGene(
    val fromNode: Int,
    val toNode: Int,
    var weight: Double,
    var enabled: Boolean = true,
    val innovation: Int
) {
    fun copy(): ConnectionGene = ConnectionGene(fromNode, toNode, weight, enabled, innovation)
}

class Genome(
    val nodes: MutableMap<Int, NodeGene> = mutableMapOf(),
    val connections: MutableList<ConnectionGene> = mutableListOf(),
    // Physical traits that can also evolve
    var baseSpeed: Double = 3.0,          // 1.5 to 6.0
    var baseSize: Double = 12.0,          // 6.0 to 24.0
    var colorR: Float = 0.2f,             // 0.0 to 1.0
    var colorG: Float = 0.6f,             // 0.0 to 1.0
    var colorB: Float = 0.9f,             // 0.0 to 1.0
    var maxLifespan: Double = 1200.0,     // 600 to 2400 ticks
    var mateEnergyThreshold: Double = 60.0,// 40 to 80 energy
    var isPredator: Boolean = false,      // Herbivore vs Predator
    var generation: Int = 0
) {
    companion object {
        private var innovationCounter = 0
        fun nextInnovation() = innovationCounter++

        fun createMinimal(inputSize: Int, outputSize: Int, isPredator: Boolean = false): Genome {
            val genome = Genome(isPredator = isPredator)
            // Inputs: IDs 0..inputSize-1
            for (i in 0 until inputSize) {
                genome.nodes[i] = NodeGene(i, NodeType.INPUT)
            }
            // Outputs: IDs inputSize..inputSize+outputSize-1
            for (o in 0 until outputSize) {
                val id = inputSize + o
                genome.nodes[id] = NodeGene(id, NodeType.OUTPUT, bias = Random.nextDouble(-0.5, 0.5))
            }
            // Fully connect inputs to outputs initially
            for (i in 0 until inputSize) {
                for (o in 0 until outputSize) {
                    val outId = inputSize + o
                    genome.connections.add(
                        ConnectionGene(
                            fromNode = i,
                            toNode = outId,
                            weight = Random.nextDouble(-1.5, 1.5),
                            enabled = true,
                            innovation = nextInnovation()
                        )
                    )
                }
            }

            // Diversify physical traits based on herbivore vs predator
            if (isPredator) {
                genome.colorR = Random.nextFloat() * 0.4f + 0.6f // Reddish
                genome.colorG = Random.nextFloat() * 0.2f
                genome.colorB = Random.nextFloat() * 0.2f
                genome.baseSpeed = Random.nextDouble(3.5, 5.0)
                genome.baseSize = Random.nextDouble(14.0, 20.0)
            } else {
                genome.colorR = Random.nextFloat() * 0.3f
                genome.colorG = Random.nextFloat() * 0.5f + 0.4f // Greenish/Bluish
                genome.colorB = Random.nextFloat() * 0.5f + 0.4f
                genome.baseSpeed = Random.nextDouble(2.0, 4.0)
                genome.baseSize = Random.nextDouble(10.0, 15.0)
            }

            return genome
        }
    }

    fun copy(): Genome {
        val copyNodes = mutableMapOf<Int, NodeGene>()
        nodes.forEach { (id, node) -> copyNodes[id] = node.copy() }
        val copyConns = connections.map { it.copy() }.toMutableList()
        return Genome(
            nodes = copyNodes,
            connections = copyConns,
            baseSpeed = baseSpeed,
            baseSize = baseSize,
            colorR = colorR,
            colorG = colorG,
            colorB = colorB,
            maxLifespan = maxLifespan,
            mateEnergyThreshold = mateEnergyThreshold,
            isPredator = isPredator,
            generation = generation
        )
    }

    /**
     * Evaluate the network using 2 passes to propagate signals through hidden neurons.
     */
    fun evaluate(inputs: DoubleArray): DoubleArray {
        // Initialize node activations
        val activations = mutableMapOf<Int, Double>()
        
        // Load input values (ensure input node IDs map exactly to indices)
        nodes.forEach { (id, node) ->
            if (node.type == NodeType.INPUT) {
                if (id < inputs.size) {
                    activations[id] = inputs[id]
                } else {
                    activations[id] = 1.0 // Bias default
                }
            } else {
                activations[id] = 0.0
            }
        }

        // We run 2 passes to allow signal flow through hidden nodes
        val nextActivations = mutableMapOf<Int, Double>()
        for (pass in 0..1) {
            nextActivations.clear()
            // Keep inputs fixed
            nodes.forEach { (id, node) ->
                if (node.type == NodeType.INPUT) {
                    nextActivations[id] = activations[id] ?: 0.0
                }
            }

            // Propagate signals
            for (conn in connections) {
                if (conn.enabled) {
                    val valFrom = activations[conn.fromNode] ?: 0.0
                    val currentVal = nextActivations[conn.toNode] ?: 0.0
                    nextActivations[conn.toNode] = currentVal + (valFrom * conn.weight)
                }
            }

            // Apply activation function (tanh for hidden and output nodes)
            nodes.forEach { (id, node) ->
                if (node.type != NodeType.INPUT) {
                    val sum = (nextActivations[id] ?: 0.0) + node.bias
                    activations[id] = tanh(sum)
                }
            }
        }

        // Gather outputs
        val inputSize = nodes.values.count { it.type == NodeType.INPUT }
        val outputSize = nodes.values.count { it.type == NodeType.OUTPUT }
        val outputs = DoubleArray(outputSize)
        for (o in 0 until outputSize) {
            val outId = inputSize + o
            outputs[o] = activations[outId] ?: 0.0
        }
        return outputs
    }

    /**
     * Mutation method for both structure and physical traits.
     */
    fun mutate(rate: Double = 0.15) {
        val jRandom = java.util.Random()
        // 1. Mutate weights (most common)
        for (conn in connections) {
            if (Random.nextDouble() < 0.8) {
                if (Random.nextDouble() < 0.1) {
                    // Total random assignment
                    conn.weight = Random.nextDouble(-2.0, 2.0)
                } else {
                    // Small adjustment
                    conn.weight += jRandom.nextGaussian() * 0.3
                    conn.weight = conn.weight.coerceIn(-3.0, 3.0)
                }
            }
        }

        // 2. Mutate biases
        nodes.forEach { (_, node) ->
            if (node.type != NodeType.INPUT && Random.nextDouble() < 0.3) {
                node.bias += jRandom.nextGaussian() * 0.2
                node.bias = node.bias.coerceIn(-2.0, 2.0)
            }
        }

        // 3. Mutate: Add connection (small chance)
        if (Random.nextDouble() < rate * 0.5) {
            mutateAddConnection()
        }

        // 4. Mutate: Add node (split connection)
        if (Random.nextDouble() < rate * 0.2) {
            mutateAddNode()
        }

        // 5. Mutate body traits
        if (Random.nextDouble() < 0.3) {
            baseSpeed += jRandom.nextGaussian() * 0.2
            baseSpeed = baseSpeed.coerceIn(1.5, 6.0)
        }
        if (Random.nextDouble() < 0.3) {
            baseSize += jRandom.nextGaussian() * 0.5
            baseSize = baseSize.coerceIn(6.0, 24.0)
        }
        if (Random.nextDouble() < 0.2) {
            maxLifespan += jRandom.nextGaussian() * 100.0
            maxLifespan = maxLifespan.coerceIn(600.0, 2400.0)
        }
        if (Random.nextDouble() < 0.2) {
            mateEnergyThreshold += jRandom.nextGaussian() * 5.0
            mateEnergyThreshold = mateEnergyThreshold.coerceIn(40.0, 80.0)
        }

        // Color mutations (gives species distinct visual hues over generations!)
        if (Random.nextDouble() < 0.4) {
            if (isPredator) {
                colorR = (colorR + jRandom.nextGaussian().toFloat() * 0.05f).coerceIn(0.6f, 1.0f)
                colorG = (colorG + jRandom.nextGaussian().toFloat() * 0.05f).coerceIn(0.0f, 0.3f)
                colorB = (colorB + jRandom.nextGaussian().toFloat() * 0.05f).coerceIn(0.0f, 0.3f)
            } else {
                colorR = (colorR + jRandom.nextGaussian().toFloat() * 0.05f).coerceIn(0.0f, 0.5f)
                colorG = (colorG + jRandom.nextGaussian().toFloat() * 0.05f).coerceIn(0.3f, 1.0f)
                colorB = (colorB + jRandom.nextGaussian().toFloat() * 0.05f).coerceIn(0.3f, 1.0f)
            }
        }
    }

    private fun mutateAddConnection() {
        // Choose two nodes randomly
        val nodeKeys = nodes.keys.toList()
        if (nodeKeys.size < 2) return
        val node1Id = nodeKeys[Random.nextInt(nodeKeys.size)]
        val node2Id = nodeKeys[Random.nextInt(nodeKeys.size)]

        if (node1Id == node2Id) return

        val node1 = nodes[node1Id]!!
        val node2 = nodes[node2Id]!!

        // Prevent inputs from being output targets, or connections within inputs
        if (node2.type == NodeType.INPUT) return
        if (node1.type == NodeType.OUTPUT && node2.type == NodeType.OUTPUT) return

        // Check if connection already exists
        val exists = connections.any { (it.fromNode == node1Id && it.toNode == node2Id) || (it.fromNode == node2Id && it.toNode == node1Id) }
        if (!exists) {
            connections.add(
                ConnectionGene(
                    fromNode = node1Id,
                    toNode = node2Id,
                    weight = Random.nextDouble(-1.5, 1.5),
                    enabled = true,
                    innovation = nextInnovation()
                )
            )
        }
    }

    private fun mutateAddNode() {
        if (connections.isEmpty()) return

        // Choose an active connection to split
        val activeConnections = connections.filter { it.enabled }
        if (activeConnections.isEmpty()) return

        val connToSplit = activeConnections[Random.nextInt(activeConnections.size)]
        connToSplit.enabled = false

        // Create new hidden node
        val newId = nodes.keys.maxOrNull()!! + 1
        nodes[newId] = NodeGene(newId, NodeType.HIDDEN, bias = Random.nextDouble(-0.2, 0.2))

        // Create connections: fromNode -> newId (weight 1.0) and newId -> toNode (original weight)
        connections.add(
            ConnectionGene(
                fromNode = connToSplit.fromNode,
                toNode = newId,
                weight = 1.0,
                enabled = true,
                innovation = nextInnovation()
            )
        )
        connections.add(
            ConnectionGene(
                fromNode = newId,
                toNode = connToSplit.toNode,
                weight = connToSplit.weight,
                enabled = true,
                innovation = nextInnovation()
            )
        )
    }

    /**
     * Crossover between this genome and another.
     */
    fun crossover(other: Genome): Genome {
        val child = Genome(isPredator = this.isPredator)

        // Inherit nodes (combine and take mostly from more fit/random)
        val allNodeIds = (this.nodes.keys + other.nodes.keys).toSet()
        for (id in allNodeIds) {
            val nodeFromThis = this.nodes[id]
            val nodeFromOther = other.nodes[id]
            if (nodeFromThis != null && nodeFromOther != null) {
                child.nodes[id] = if (Random.nextBoolean()) nodeFromThis.copy() else nodeFromOther.copy()
            } else if (nodeFromThis != null) {
                child.nodes[id] = nodeFromThis.copy()
            } else if (nodeFromOther != null) {
                child.nodes[id] = nodeFromOther.copy()
            }
        }

        // Crossover connections by innovation number
        val connMapThis = this.connections.associateBy { it.innovation }
        val connMapOther = other.connections.associateBy { it.innovation }
        val allInnovations = (connMapThis.keys + connMapOther.keys).toSet()

        for (innov in allInnovations) {
            val gene1 = connMapThis[innov]
            val gene2 = connMapOther[innov]

            if (gene1 != null && gene2 != null) {
                val inherited = if (Random.nextBoolean()) gene1.copy() else gene2.copy()
                // If either is disabled, there's a 25% chance of keeping it disabled
                if (!gene1.enabled || !gene2.enabled) {
                    if (Random.nextDouble() < 0.25) {
                        inherited.enabled = false
                    }
                }
                child.connections.add(inherited)
            } else if (gene1 != null) {
                child.connections.add(gene1.copy())
            } else if (gene2 != null) {
                // If we assume equal fitness, or just inherit disjoint/excess genes randomly
                if (Random.nextBoolean()) {
                    child.connections.add(gene2.copy())
                }
            }
        }

        // Crossover physical traits
        val mix = Random.nextDouble()
        child.baseSpeed = this.baseSpeed * mix + other.baseSpeed * (1.0 - mix)
        child.baseSize = this.baseSize * mix + other.baseSize * (1.0 - mix)
        child.maxLifespan = this.maxLifespan * mix + other.maxLifespan * (1.0 - mix)
        child.mateEnergyThreshold = this.mateEnergyThreshold * mix + other.mateEnergyThreshold * (1.0 - mix)

        // Colors
        child.colorR = (this.colorR * mix + other.colorR * (1.0 - mix)).toFloat().coerceIn(0f, 1f)
        child.colorG = (this.colorG * mix + other.colorG * (1.0 - mix)).toFloat().coerceIn(0f, 1f)
        child.colorB = (this.colorB * mix + other.colorB * (1.0 - mix)).toFloat().coerceIn(0f, 1f)

        child.generation = maxOf(this.generation, other.generation) + 1

        return child
    }
}
