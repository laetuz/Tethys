package id.neotica.tethys.feature.tethys

enum class FishSpecies {
    MINNOW,
    TUNA,
    PUFFER,
    ANGLER
}

data class SpeciesProfile(
    val fontSizeSp: Float,
    val speedMin: Float,
    val speedMax: Float,
    val fleeAccel: Float,
    val seekRadius: Float,
    val eatRadius: Float,
    val schooling: Float
)

fun speciesProfile(species: FishSpecies): SpeciesProfile = when (species) {
    FishSpecies.MINNOW -> SpeciesProfile(
        fontSizeSp = 9f,
        speedMin = 0.7f,
        speedMax = 1.2f,
        fleeAccel = 0.12f,
        seekRadius = 180f,
        eatRadius = 16f,
        schooling = 1.0f
    )
    FishSpecies.TUNA -> SpeciesProfile(
        fontSizeSp = 8f,
        speedMin = 0.5f,
        speedMax = 0.9f,
        fleeAccel = 0.08f,
        seekRadius = 300f,
        eatRadius = 26f,
        schooling = 0.08f
    )
    FishSpecies.PUFFER -> SpeciesProfile(
        fontSizeSp = 9f,
        speedMin = 0.25f,
        speedMax = 0.45f,
        fleeAccel = 0.05f,
        seekRadius = 160f,
        eatRadius = 22f,
        schooling = 0.2f
    )
    FishSpecies.ANGLER -> SpeciesProfile(
        fontSizeSp = 10f,
        speedMin = 0.15f,
        speedMax = 0.3f,
        fleeAccel = 0.03f,
        seekRadius = 120f,
        eatRadius = 28f,
        schooling = 0f
    )
}

val fishSpawnSlots: List<FishSpecies> = buildList {
    repeat(6) { add(FishSpecies.MINNOW) }
    repeat(3) { add(FishSpecies.TUNA) }
    repeat(2) { add(FishSpecies.PUFFER) }
    add(FishSpecies.ANGLER)
}

val worldFishSpawnSlots: List<FishSpecies> = buildList {
    repeat(12) { add(FishSpecies.MINNOW) }
    repeat(6) { add(FishSpecies.TUNA) }
    repeat(4) { add(FishSpecies.PUFFER) }
    add(FishSpecies.ANGLER)
}
