package io.github.l0gic0l.npptracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StatesTest {
    private val tiles = stateMap.flatten().filterNotNull()

    @Test fun everyStateIsOnTheMapOnce() {
        assertEquals(51, tiles.size)
        assertEquals(51, tiles.map { it.code }.toSet().size)
        assertTrue(stateMap.all { it.size == 11 })
    }

    private val reactors = CatalogParser.reactors(File("src/main/assets/reactors.json").readText())

    @Test fun everyReactorHasATile() {
        assertEquals(emptySet<String>(), reactors.map { it.state }.toSet() - tiles.map { it.code }.toSet())
    }

    /** The NRC names the nearest city, which is across the border for these. */
    @Test fun plantsNearABorderAreInTheirOwnState() {
        fun state(unit: String) = reactors.first { it.name == unit }.state
        assertEquals(listOf("SC", "MI", "NJ", "NJ"), listOf("Catawba 1", "Fermi 2", "Hope Creek 1", "Salem 2").map(::state))
    }
}
