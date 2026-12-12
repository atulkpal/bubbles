package com.ashwathai.bubbles

import org.junit.Assert.assertEquals
import org.junit.Test

class PopWordLeftTest {
    @Test fun staysWhereWantedWhenItFits() = assertEquals(300, popWordLeft(300, 200, 1080, 30))
    @Test fun pulledInFromTheRightEdge() = assertEquals(1080 - 400 - 30, popWordLeft(900, 400, 1080, 30))
    @Test fun pulledInFromTheLeftEdge() = assertEquals(30, popWordLeft(-60, 200, 1080, 30))
    @Test fun widerThanTheScreenIsCentred() = assertEquals(-10, popWordLeft(500, 1100, 1080, 30))
}
