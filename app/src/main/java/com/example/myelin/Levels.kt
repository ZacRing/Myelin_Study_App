package com.example.myelin

//a level you reach by studying more hours named after parts of the brain
data class Level(
    val number: Int,
    val name: String,
    val hoursNeeded: Int
)

//all the levels in order
val levelList = listOf(
    Level(1, "Neuron", 0),
    Level(2, "Dendrite", 1),
    Level(3, "Axon", 3),
    Level(4, "Synapse", 6),
    Level(5, "Myelin", 10),
    Level(6, "Cortex", 20),
    Level(7, "Genius", 40)
)

//finds your level from how many seconds you have studied
fun getLevel(totalSeconds: Int): Level {
    var current = levelList[0]
    for (level in levelList) {
        if (totalSeconds >= level.hoursNeeded * 3600) {
            current = level
        }
    }
    return current
}

//finds the level after yours or gives back the same one if you are at the top
fun getNextLevel(level: Level): Level {
    for (next in levelList) {
        if (next.number == level.number + 1) {
            return next
        }
    }
    return level
}
