package com.bootscreen.nerdtube.data

object SearchQueryBuilder {
    private val tokenPattern = Regex("[\\p{L}\\p{N}_]+")
    fun build(input: String): String = tokenPattern.findAll(input)
        .map { it.value }.filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }.take(12)
        .joinToString(" AND ") { "\"$it\"*" }
}
