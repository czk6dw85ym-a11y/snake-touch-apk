package com.example

import com.example.model.Direction
import com.example.model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun directionOppositeLogic_isCorrect() {
        assertTrue(Direction.UP.isOpposite(Direction.DOWN))
        assertTrue(Direction.DOWN.isOpposite(Direction.UP))
        assertTrue(Direction.LEFT.isOpposite(Direction.RIGHT))
        assertTrue(Direction.RIGHT.isOpposite(Direction.LEFT))

        assertFalse(Direction.UP.isOpposite(Direction.LEFT))
        assertFalse(Direction.UP.isOpposite(Direction.RIGHT))
    }

    @Test
    fun directionTurnLogic_isCorrect() {
        assertEquals(Direction.LEFT, Direction.UP.turnLeft())
        assertEquals(Direction.RIGHT, Direction.UP.turnRight())
        assertEquals(Direction.DOWN, Direction.LEFT.turnLeft())
        assertEquals(Direction.UP, Direction.LEFT.turnRight())
    }

    @Test
    fun positionOffset_isCorrect() {
        val start = Position(5, 5)
        val next = Position(start.x + Direction.RIGHT.dx, start.y + Direction.RIGHT.dy)
        assertEquals(Position(6, 5), next)
    }
}
