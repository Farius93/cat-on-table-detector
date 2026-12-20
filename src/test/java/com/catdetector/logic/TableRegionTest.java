package com.catdetector.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableRegionTest {

    private final TableRegion table = TableRegion.parse("0.2,0.5,0.6,0.4");

    @Test
    void catWithPawsOnTableIsOnTable() {
        // body sticks out above the table, paws (bottom) are inside
        assertTrue(table.contains(new Box(0.4, 0.2, 0.2, 0.5)));
    }

    @Test
    void catOnFloorBelowTableIsNotOnTable() {
        assertFalse(table.contains(new Box(0.4, 0.8, 0.2, 0.15)));
    }

    @Test
    void catBesideTableIsNotOnTable() {
        assertFalse(table.contains(new Box(0.0, 0.5, 0.1, 0.3)));
    }

    @Test
    void parsesValues() {
        assertEquals(new TableRegion(0.2, 0.5, 0.6, 0.4), table);
    }

    @Test
    void rejectsRegionOutsideImage() {
        assertThrows(IllegalArgumentException.class, () -> TableRegion.parse("0.5,0.5,0.8,0.2"));
        assertThrows(IllegalArgumentException.class, () -> TableRegion.parse("0.5,0.5"));
    }
}
