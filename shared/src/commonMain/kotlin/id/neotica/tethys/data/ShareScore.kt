package id.neotica.tethys.data

data class ScoreShare(
    val title: String,
    val scoreLabel: String,
    val scoreValue: String,
    val bestLabel: String? = null,
    val bestValue: String? = null,
    val detail: String? = null,
    val stats: List<Pair<String, String>> = emptyList()
) {
    fun shareText(): String = buildString {
        append(title)
        append(" — ")
        append(scoreLabel)
        append(' ')
        append(scoreValue)
        if (bestLabel != null && bestValue != null) {
            append(" · ")
            append(bestLabel)
            append(' ')
            append(bestValue)
        }
        if (!detail.isNullOrBlank()) {
            append(" · ")
            append(detail)
        }
        append("\nPlayed on Tethys")
    }
}
