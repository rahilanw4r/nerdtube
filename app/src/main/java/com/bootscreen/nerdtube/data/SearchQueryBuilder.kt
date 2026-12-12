package com.bootscreen.nerdtube.data

object SearchQueryBuilder {
    private val tokenPattern = Regex("[\\p{L}\\p{N}_]+")
    private val ftsOperators = setOf("and", "or", "not", "near")

    fun build(input: String): String = tokenPattern.findAll(input)
        .map { it.value.lowercase() }
        .filter { it.isNotBlank() && it.lowercase() !in ftsOperators }
        .distinctBy { it.lowercase() }
        .take(12)
        .joinToString(" AND ") { "\"$it\"*" }
}
