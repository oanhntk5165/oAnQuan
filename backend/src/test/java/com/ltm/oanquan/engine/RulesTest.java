/* Kiểm thử luật chơi và các tình huống nước đi. */

package com.ltm.oanquan.engine;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;


class RulesTest {

    
    private static GameState base() {
        return GameState.empty().withMandarin(0, true).withMandarin(6, true);
    }

    private static boolean has(MoveResult r, MoveEvent.Type t) {
        return r.events().stream().anyMatch(e -> e.type() == t);
    }

    @Test
    void initialBoard() {
        GameState s = GameState.initial();
        assertEquals(70, s.totalValue());
        assertEquals(5, s.seedsAt(1));
        assertEquals(5, s.seedsAt(11));
        assertTrue(s.hasMandarin(0));
        assertTrue(s.hasMandarin(6));
        assertEquals(10, Rules.legalMoves(s).size());
    }

    @Test
    void initialBoardCanStartWithPlayerOne() {
        GameState s = GameState.initial(1);
        assertEquals(1, s.turn());
        assertEquals(70, s.totalValue());
        assertThrows(IllegalArgumentException.class, () -> GameState.initial(2));
    }

    @Test
    void sowThenStopOnTwoEmptyPits() {
        GameState s = base().withSeeds(1, 2).withSeeds(7, 5);
        MoveResult r = Rules.play(s, new Move(1, 1));
        assertEquals(0, r.gained());
        assertEquals(0, s.seedsAt(1));
        assertEquals(1, s.seedsAt(2));
        assertEquals(1, s.seedsAt(3));
        assertEquals(1, s.turn());
        assertFalse(s.isOver());
    }

    @Test
    void captureAfterEmptyPit() {
        GameState s = base().withSeeds(1, 1).withSeeds(4, 4).withSeeds(5, 1).withSeeds(7, 3);
        MoveResult r = Rules.play(s, new Move(1, 1));
        assertEquals(4, r.gained());
        assertEquals(4, s.score(0));
        assertEquals(0, s.seedsAt(4));
        assertEquals(1, s.seedsAt(2));
        assertEquals(1, s.seedsAt(5));
        assertTrue(has(r, MoveEvent.Type.CAPTURE));
    }

    @Test
    void relaySowing() {
        GameState s = base().withSeeds(1, 1).withSeeds(3, 2).withSeeds(7, 3);
        MoveResult r = Rules.play(s, new Move(1, 1));
        assertEquals(0, r.gained());
        assertEquals(1, s.seedsAt(2));
        assertEquals(0, s.seedsAt(3));
        assertEquals(1, s.seedsAt(4));
        assertEquals(1, s.seedsAt(5));
        assertTrue(s.hasMandarin(6));          
    }

    @Test
    void captureMandarinPit() {
        GameState s = base().withSeeds(3, 1).withSeeds(7, 3);
        MoveResult r = Rules.play(s, new Move(3, 1));
        assertEquals(10, r.gained());
        assertFalse(s.hasMandarin(6));
        assertFalse(s.isOver());           
    }

    @Test
    void refillWhenAllOwnPitsEmpty() {
        GameState s = base().withSeeds(1, 1).withScore(1, 7);
        MoveResult r = Rules.play(s, new Move(1, 1));
        assertTrue(has(r, MoveEvent.Type.REFILL));
        assertEquals(2, s.score(1));
        for (int i = 7; i <= 11; i++) assertEquals(1, s.seedsAt(i));
    }

    @Test
    void loseWhenCannotRefill() {
        GameState s = base().withSeeds(1, 1).withScore(1, 3);
        MoveResult r = Rules.play(s, new Move(1, 1));
        assertTrue(r.gameOver());
        assertEquals(GameState.Outcome.P0_WIN, s.outcome());
    }

    @Test
    void gameEndsWhenBothMandarinPitsAreEmpty() {
        GameState s = GameState.empty().withMandarin(6, true)
                .withSeeds(2, 2).withSeeds(3, 1).withSeeds(8, 3);
        MoveResult r = Rules.play(s, new Move(3, 1));
        assertTrue(r.gameOver());
        assertEquals(13, s.score(0));      
        assertEquals(3, s.score(1));
        assertEquals(GameState.Outcome.P0_WIN, s.outcome());
    }

    @Test
    void sowingWrapsAroundBoard() {
        GameState s = base().withTurn(1).withSeeds(11, 2);
        Rules.play(s, new Move(11, 1));
        assertEquals(1, s.seedsAt(0));
        assertEquals(1, s.seedsAt(1));
        assertTrue(s.hasMandarin(0));
    }

    @Test
    void sowingInNegativeDirection() {
        GameState s = base().withTurn(1).withSeeds(7, 3);
        Rules.play(s, new Move(7, -1));
        assertEquals(1, s.seedsAt(6));
        assertEquals(1, s.seedsAt(5));
        assertEquals(1, s.seedsAt(4));
        assertTrue(s.hasMandarin(6));
    }

    @Test
    void invalidMovesAreRejected() {
        GameState s = GameState.initial();
        assertThrows(IllegalArgumentException.class, () -> Rules.play(s, new Move(7, 1)));
        assertThrows(IllegalArgumentException.class, () -> Rules.play(s, new Move(0, 1)));
        assertThrows(IllegalArgumentException.class, () -> Rules.play(s, new Move(1, 0)));
        GameState e = base().withSeeds(2, 1);
        assertThrows(IllegalArgumentException.class, () -> Rules.play(e, new Move(1, 1)));
    }

    @Test
    void passChangesTurnAndForfeitEndsWithoutChangingBoard() {
        GameState s = GameState.initial();
        int total = s.totalValue();
        s.passTurn();
        assertEquals(1, s.turn());
        s.forfeit(1);
        assertTrue(s.isOver());
        assertEquals(GameState.Outcome.P0_WIN, s.outcome());
        assertEquals(total, s.totalValue());
        assertThrows(IllegalStateException.class, s::passTurn);
    }

    @Test
    void equalScoresProduceDrawOutcome() {
        GameState s = base().withScore(0, 10).withScore(1, 10);
        s.finish(-1);
        assertTrue(s.isOver());
        assertEquals(GameState.Outcome.DRAW, s.outcome());
    }

    
    @Test
    void randomGamesConserveTotalValue() {
        Random rnd = new Random(42);
        for (int g = 0; g < 200; g++) {
            GameState s = GameState.initial();
            int moves = 0;
            while (!s.isOver() && moves < 500) {
                List<Move> legal = Rules.legalMoves(s);
                assertFalse(legal.isEmpty());
                Rules.play(s, legal.get(rnd.nextInt(legal.size())));
                assertEquals(70, s.totalValue());
                moves++;
            }
        }
    }
}
