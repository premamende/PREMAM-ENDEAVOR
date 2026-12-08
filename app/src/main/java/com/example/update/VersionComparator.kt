package com.example.update

object VersionComparator {

    fun parseSegments(rawVersion: String): List<Int> {
        val cleaned = rawVersion.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()

        if (cleaned.isEmpty()) return listOf(0)

        return cleaned.split('.').map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun compareVersions(first: String, second: String): Int {
        val a = parseSegments(first)
        val b = parseSegments(second)
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val ai = a.getOrElse(i) { 0 }
            val bi = b.getOrElse(i) { 0 }
            if (ai != bi) return ai.compareTo(bi)
        }
        return 0
    }

    fun isNewerVersion(installedVersion: String, candidateVersion: String): Boolean {
        return compareVersions(candidateVersion, installedVersion) > 0
    }
}
