package br.efg.engine
import kotlin.test.*
class GestureNavigationTest {
    @Test fun edges() {
        assertEquals(NavigationAction.BACK, GestureNavigation.recognize(GestureEdge.LEFT, 60f, 5f, 0))
        assertEquals(NavigationAction.BACK, GestureNavigation.recognize(GestureEdge.RIGHT, -60f, 5f, 0))
        assertNull(GestureNavigation.recognize(GestureEdge.LEFT, -60f, 0f, 0))
        assertNull(GestureNavigation.recognize(GestureEdge.RIGHT, -60f, 80f, 0))
    }
    @Test fun bottom() {
        assertEquals(NavigationAction.HOME, GestureNavigation.recognize(GestureEdge.BOTTOM, 0f, -70f, 349))
        assertEquals(NavigationAction.RECENTS, GestureNavigation.recognize(GestureEdge.BOTTOM, 0f, -70f, 350))
        assertNull(GestureNavigation.recognize(GestureEdge.BOTTOM, 0f, -20f, 500))
        assertNull(GestureNavigation.recognize(GestureEdge.BOTTOM, 80f, -70f, 500))
    }
}
