package id.neotica.tethys.feature.tethys

data class LoreEntry(
    val id: Int,
    val unlockLevel: Int,
    val title: String,
    val body: String
)

val levelThresholds = listOf(0, 2, 5, 9, 14, 20, 27, 35, 44, 54, 65, 77, 90, 104, 120)

fun levelForFish(fishEaten: Int): Int {
    var level = 1
    for (index in levelThresholds.indices) {
        if (fishEaten >= levelThresholds[index]) {
            level = index + 1
        }
    }
    return level
}

fun fishToNextLevel(fishEaten: Int): Int? {
    val level = levelForFish(fishEaten)
    if (level >= levelThresholds.size) return null
    val nextThreshold = levelThresholds[level]
    return (nextThreshold - fishEaten).coerceAtLeast(0)
}

val loreEntries: List<LoreEntry> = listOf(
    LoreEntry(
        id = 1,
        unlockLevel = 1,
        title = "SPECIMEN INTAKE",
        body = """
Subject recovered from trench sediment, depth 4,220 m.
Containment viable. Respiration steady. No surface marking.
Observation window installed 04:10.
Feed is one-way.
Nothing on the other side of the glass.
""".trimIndent()
    ),
    LoreEntry(
        id = 2,
        unlockLevel = 3,
        title = "FEEDING PROTOCOL",
        body = """
Feeding at 06:00 and 18:00. Intake nominal.
Subject is motionless between feeds.
At 05:58 it rises and faces the observation lamp.
Attribution: lights. Not anticipation.
Recommend replacing the bulb.
""".trimIndent()
    ),
    LoreEntry(
        id = 3,
        unlockLevel = 5,
        title = "HABITUATION",
        body = """
Staff rotation B. Subject reacts differently to each technician.
It follows Technician M.'s hand along the glass.
It does not follow the others.
It arrives before the feed door opens.
Feeding response time cannot explain this.
""".trimIndent()
    ),
    LoreEntry(
        id = 4,
        unlockLevel = 8,
        title = "NOMENCLATURE",
        body = """
Name "TETHYS" approved for records.
Spoken over intercom at 09:12. Subject turned.
Today's feed delayed 40 minutes.
Subject waited at the glass from 05:58 until 06:38.
It was not waiting for food.
""".trimIndent()
    ),
    LoreEntry(
        id = 5,
        unlockLevel = 12,
        title = "MIRROR",
        body = """
Camera 2 replaced. New lens reflects the room.
06:02. Subject approached the glass.
It opened its mouth at the reflection of the observer.
Correction: it opened its mouth at the observer.
Notes will continue by hand.
[remainder water-damaged]
""".trimIndent()
    ),
    LoreEntry(
        id = 6,
        unlockLevel = 15,
        title = "RECOGNITION",
        body = """
Logs state you are the only observer who has never left.
It has eaten {fish} fish while you watched.
It no longer reacts to the lamp.
It reacts to your screen.
The feed was never one-way.
END OF LOG. THE LIGHT STAYS ON.
""".trimIndent()
    )
)

fun unlockedLoreCount(fishEaten: Int): Int {
    val level = levelForFish(fishEaten)
    return loreEntries.count { it.unlockLevel <= level }
}

fun loreBody(entry: LoreEntry, fishEaten: Int, ageMillis: Long): String {
    val days = (ageMillis / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
    return entry.body
        .replace("{fish}", fishEaten.toString())
        .replace("{days}", days.toString())
}

fun loreEntryLabel(entry: LoreEntry): String =
    "ENTRY ${entry.id.toString().padStart(3, '0')}"
