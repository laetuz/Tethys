package id.neotica.tethys.ui.screen.characters

import id.neotica.tethys.feature.tethys.FishSpecies
import id.neotica.tethys.utils.mirror

private val MINNOW_LEFT = """
⢀⡤⠤⠤⠴⠒⢺
⠈⠓⠒⠒⠒⠦⢼
""".trimIndent()

private val TUNA_LEFT = """
⠀⠀⢀⡤⠴⠺⡄⣠⠴⢺
⠀⢾⣉⠀⠀⠀⣉⣹⣹⢸
⠀⠀⠈⠉⠉⠭⠁⠉⠓⢾
""".trimIndent()

private val PUFFER_LEFT = """
⠀⣠⠖⠒⠲⣄⠀⠀
⠀⡇⠀⠀⠀⢸⢙⣿
⠀⠙⠦⠤⠴⠋⠀⠀
""".trimIndent()

private val PUFFER_INFLATED_LEFT = """
⠠⢈⡴⠒⠒⢮⡀⠀⠀
⠄⡏⠀⠀⠀⠀⢹⠠⣤
⠠⠳⣄⠀⠀⢠⠞⠀⠀
⠀⠈⠈⠙⠉⠉⠀⠀⠀
""".trimIndent()

private val MINNOW_RIGHT = MINNOW_LEFT.mirror()
private val TUNA_RIGHT = TUNA_LEFT.mirror()
private val PUFFER_RIGHT = PUFFER_LEFT.mirror()
private val PUFFER_INFLATED_RIGHT = PUFFER_INFLATED_LEFT.mirror()

private val ANGLER_LURE_ON_LEFT = """
⠀⠀⠴⠤⡀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⢀⣈⣢⣀⡀⠀⠀⢀⣠
⠀⠀⠘⡏⠀⠀⠀⠉⠓⠒⠋⢸
⠀⠀⢤⣇⠀⠀⠀⣀⡤⠤⣄⢸
⠀⠀⠀⠈⠉⠉⠉⠁⠀⠀⠈⠙
""".trimIndent()

private val ANGLER_LURE_OFF_LEFT = """
⠀⠀⠀⠤⡀⠀⠀⠀⠀⠀⠀⠀
⠀⠀⠀⢀⣈⣢⣀⡀⠀⠀⢀⣠
⠀⠀⠘⡏⠀⠀⠀⠉⠓⠒⠋⢸
⠀⠀⢤⣇⠀⠀⠀⣀⡤⠤⣄⢸
⠀⠀⠀⠈⠉⠉⠉⠁⠀⠀⠈⠙
""".trimIndent()

private val ANGLER_LURE_ON_RIGHT = ANGLER_LURE_ON_LEFT.mirror()
private val ANGLER_LURE_OFF_RIGHT = ANGLER_LURE_OFF_LEFT.mirror()

fun fishArt(
    species: FishSpecies,
    facingRight: Boolean,
    puffed: Boolean,
    lureOn: Boolean = false
): String =
    when (species) {
        FishSpecies.MINNOW -> if (facingRight) MINNOW_RIGHT else MINNOW_LEFT
        FishSpecies.TUNA -> if (facingRight) TUNA_RIGHT else TUNA_LEFT
        FishSpecies.PUFFER -> when {
            puffed && facingRight -> PUFFER_INFLATED_RIGHT
            puffed -> PUFFER_INFLATED_LEFT
            facingRight -> PUFFER_RIGHT
            else -> PUFFER_LEFT
        }
        FishSpecies.ANGLER -> when {
            lureOn && facingRight -> ANGLER_LURE_ON_RIGHT
            lureOn -> ANGLER_LURE_ON_LEFT
            facingRight -> ANGLER_LURE_OFF_RIGHT
            else -> ANGLER_LURE_OFF_LEFT
        }
    }
