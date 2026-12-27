package org.telegram.messenger;

import org.junit.Test;
import java.util.Random;
import static org.junit.Assert.*;

public class SupergramConstellationTest {
    @Test public void allBoardsHaveAtMostThreeMoveSolution() {
        for (int initial = 0; initial < 7; initial++) {
            SupergramConstellation game = new SupergramConstellation(initial);
            for (int moves = 0; moves < 3 && !game.solved(); moves++) game.press(game.hint());
            assertTrue(game.solved());
            assertEquals(-1, game.hint());
            int n = game.turns();
            game.press(0);
            assertEquals(n, game.turns());
        }
    }

    @Test public void pressingLeftTogglesOnlyItsNeighbour() {
        SupergramConstellation game = new SupergramConstellation(0);
        game.press(0);
        assertTrue(game.lit(0));
        assertTrue(game.lit(1));
        assertFalse(game.lit(2));
        game.press(0);
        assertFalse(game.lit(0));
        assertEquals(2, game.turns());
    }

    @Test public void hintsDoNotCountAsMovesAndRandomBoardsStartUnsolved() {
        Random r = new Random(20);
        for (int i = 0; i < 100; i++) {
            SupergramConstellation game = SupergramConstellation.start(r);
            assertFalse(game.solved());
            int next = game.hint();
            assertEquals(next, game.hint());
            assertEquals(0, game.turns());
        }
    }

    @Test(expected = IllegalArgumentException.class) public void rejectsUnknownBeacon() {
        new SupergramConstellation(0).press(3);
    }
}
