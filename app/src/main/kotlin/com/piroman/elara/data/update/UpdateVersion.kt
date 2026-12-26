package com.piroman.elara.data.update

fun isNewerVersion(candidate: String, current: String): Boolean {
    val a = parseVersion(stripV(candidate)) ?: return false
    val b = parseVersion(stripV(current)) ?: return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val left = a.getOrElse(i) { 0 }
        val right = b.getOrElse(i) { 0 }
        if (left != right) return left > right
    }
    return false
}

private fun stripV(version: String): String =
    if (version.startsWith("v") || version.startsWith("V")) version.substring(1) else version

private fun parseVersion(version: String): List<Int>? {
    if (version.isEmpty()) return null
    return version.split('.').map { part ->
        if (part.isEmpty() || part.any { it !in '0'..'9' }) return null
        part.toIntOrNull() ?: return null
    }
}
