package id.neotica.tethys.feature.tethys

fun moodPhrase(mood: SharkMood): String = when (mood) {
    SharkMood.HAPPY -> "drifting with the current"
    SharkMood.HUNGRY -> "hoping something small swims by"
    SharkMood.BORED -> "knocking on the glass"
    SharkMood.SLEEPY -> "half asleep, drifting"
    SharkMood.ANGRY -> "snapping at the water"
}
