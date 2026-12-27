package com.music.bitchord.data.model

/** Preserve shelf state when a separately loaded section is inserted above it. */
fun homeShelfKeys(shelves: List<HomeShelf>): List<String> {
    val occurrences = mutableMapOf<String, Int>()
    return shelves.map { shelf ->
        val occurrence = occurrences.getOrDefault(shelf.title, 0)
        occurrences[shelf.title] = occurrence + 1
        "home-shelf:${shelf.title.length}:${shelf.title}:$occurrence"
    }
}
