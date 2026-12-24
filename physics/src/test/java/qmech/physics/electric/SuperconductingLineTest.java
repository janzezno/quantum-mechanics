package qmech.physics.electric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SuperconductingLineTest {

    private static final SuperconductingLine NIOBIUM = new SuperconductingLine(SuperconductingLine.NIOBIUM_CRITICAL_TEMPERATURE, 256);

    @Test
    void niobiumSuperconductsOnlyBelowItsCriticalTemperature() {
        assertEquals(9.2, SuperconductingLine.NIOBIUM_CRITICAL_TEMPERATURE);
        assertTrue(NIOBIUM.superconductsAt(4));
        assertTrue(NIOBIUM.superconductsAt(9.19));
        assertFalse(NIOBIUM.superconductsAt(9.2));
        assertFalse(NIOBIUM.superconductsAt(288));
    }

    @Test
    void eachColdHeadKeepsItsShareOfTheRunCold() {
        assertTrue(NIOBIUM.superconducts(1, 1));
        assertTrue(NIOBIUM.superconducts(256, 1));
        assertFalse(NIOBIUM.superconducts(257, 1));
        assertTrue(NIOBIUM.superconducts(257, 2));
        assertTrue(NIOBIUM.superconducts(512, 2));
        assertFalse(NIOBIUM.superconducts(513, 2));
        assertTrue(NIOBIUM.superconducts(10, 5));
    }

    @Test
    void aRunWithoutColdHeadsIsWarm() {
        assertFalse(NIOBIUM.superconducts(1, 0));
    }

    @Test
    void coldHeadsNeededRoundUp() {
        assertEquals(0, NIOBIUM.coldHeadsNeeded(0));
        assertEquals(1, NIOBIUM.coldHeadsNeeded(1));
        assertEquals(1, NIOBIUM.coldHeadsNeeded(256));
        assertEquals(2, NIOBIUM.coldHeadsNeeded(257));
        assertEquals(4, NIOBIUM.coldHeadsNeeded(1000));
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SuperconductingLine(0, 256));
        assertThrows(IllegalArgumentException.class, () -> new SuperconductingLine(Double.NaN, 256));
        assertThrows(IllegalArgumentException.class, () -> new SuperconductingLine(Double.POSITIVE_INFINITY, 256));
        assertThrows(IllegalArgumentException.class, () -> new SuperconductingLine(9.2, 0));
        assertThrows(IllegalArgumentException.class, () -> NIOBIUM.coldHeadsNeeded(-1));
        assertThrows(IllegalArgumentException.class, () -> NIOBIUM.superconducts(10, -1));
        assertThrows(IllegalArgumentException.class, () -> NIOBIUM.superconductsAt(-1));
        assertThrows(IllegalArgumentException.class, () -> NIOBIUM.superconductsAt(Double.NaN));
    }
}
