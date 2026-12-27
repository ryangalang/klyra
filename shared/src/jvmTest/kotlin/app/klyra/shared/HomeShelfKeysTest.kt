package app.klyra.shared

import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.homeShelfKeys
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeShelfKeysTest {
    private fun shelf(title: String) = HomeShelf(title = title, items = emptyList())

    @Test fun insertingRecentsPreservesExistingShelfIdentities() {
        val shelves = listOf(shelf("Quick picks"), shelf("Listen again"))
        assertEquals(homeShelfKeys(shelves), homeShelfKeys(listOf(shelf("Recents")) + shelves).drop(1))
    }

    @Test fun repeatedAndAmbiguousTitlesStillHaveUniqueKeys() {
        val shelves = listOf(shelf("Mix"), shelf("Mix"), shelf("Mix:1"), shelf(""), shelf(""))
        assertEquals(shelves.size, homeShelfKeys(shelves).toSet().size)
        assertEquals(homeShelfKeys(shelves), homeShelfKeys(shelves + shelf("New releases")).dropLast(1))
    }
}
