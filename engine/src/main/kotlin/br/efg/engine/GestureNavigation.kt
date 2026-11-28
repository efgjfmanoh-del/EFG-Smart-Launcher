package br.efg.engine

import kotlin.math.abs

enum class GestureEdge { LEFT, RIGHT, BOTTOM }
enum class NavigationAction { BACK, HOME, RECENTS }
object GestureNavigation {
    // Distances in dp, pause in ms after the last significant movement.
    fun recognize(edge: GestureEdge, dx: Float, dy: Float, pauseMs: Long): NavigationAction? {
        val vertical = -dy
        return when (edge) {
            GestureEdge.LEFT -> if (dx >= 48f && dx > abs(dy) * 1.4f) NavigationAction.BACK else null
            GestureEdge.RIGHT -> if (-dx >= 48f && -dx > abs(dy) * 1.4f) NavigationAction.BACK else null
            GestureEdge.BOTTOM -> if (vertical >= 56f && vertical > abs(dx) * 1.4f) {
                if (pauseMs >= 350L) NavigationAction.RECENTS else NavigationAction.HOME
            } else null
        }
    }
}
