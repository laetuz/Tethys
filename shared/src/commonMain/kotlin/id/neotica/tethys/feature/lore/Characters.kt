package id.neotica.tethys.feature.lore

data class CharacterFrame(
    val id: String,
    val label: String,
    val art: String
)

data class LoreCharacter(
    val number: Int,
    val id: String,
    val name: String,
    val frames: List<CharacterFrame>
)

val loreCharacters: List<LoreCharacter> = listOf(
    LoreCharacter(
        number = 3,
        id = "punch",
        name = "PUNCH",
        frames = listOf(
            CharacterFrame(
                id = "snuggled",
                label = "SNUGGLED",
                art = """
                       .-----.
                     @(  o o  )@
                      (  \_/  )
                     /| .---. |\
                    ( |@(o.o)@| )
                     \| (   ) |/
                      (__| |__)
                """.trimIndent()
            ),
            CharacterFrame(
                id = "asleep",
                label = "ASLEEP",
                art = """
                       .-----.
                     @(  o o  )@
                      (  \_/  )
                     /| .---. |\
                    ( |@(-.-)@| )
                     \| (   ) |/
                      (__| |__)
                """.trimIndent()
            ),
            CharacterFrame(
                id = "clinging",
                label = "CLINGING",
                art = """
                       .---.
                     @( o o )@
                      ( \_/ )  .-.
                     /|     |@(o.o)@
                     \|_____|=( _ )
                      (_/ \_)  |_|
                """.trimIndent()
            ),
            CharacterFrame(
                id = "solo",
                label = "SOLO",
                art = """
                      .-.
                    @(o.o)@
                    /( _ )\
                     _| |_
                """.trimIndent()
            )
        )
    )
)
