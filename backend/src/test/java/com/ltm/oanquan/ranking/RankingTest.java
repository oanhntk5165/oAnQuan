/* Kiểm thử quy tắc tính điểm và bậc xếp hạng. */

package com.ltm.oanquan.ranking;

import com.ltm.oanquan.engine.GameState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;


class RankingTest {

    @Test
    void rankFromPoints() {
        assertEquals(1, Ranking.levelForPoints(0));
        assertEquals(10, Ranking.levelForPoints(99));
        assertEquals(1, Ranking.levelForPoints(100));
        assertEquals(2, Ranking.levelForPoints(110));
        assertEquals(0, Ranking.tier(0));
        assertEquals(0, Ranking.tier(99));
        assertEquals(1, Ranking.tier(100));
        assertEquals(5, Ranking.tier(500));
        assertEquals("Bạc", Ranking.tierName(1));
        assertEquals("Cao thủ", Ranking.tierName(99));
        assertEquals(10, Ranking.levelForPoints(600));
    }

    @Test
    void pointsDeltaByRank() {
        int[] points = {1, 100, 200, 300, 400, 500};
        int[] wins = {4, 4, 3, 3, 2, 2};
        int[] draws = {1, 1, 0, 0, 0, -1};
        int[] losses = {-1, -2, -2, -3, -3, -4};
        for (int tier = 0; tier < points.length; tier++) {
            assertEquals(wins[tier], Ranking.changePoints(points[tier],
                    GameState.Outcome.P0_WIN, 0));
            assertEquals(draws[tier], Ranking.changePoints(points[tier],
                    GameState.Outcome.DRAW, 0));
            assertEquals(draws[tier], Ranking.changePoints(points[tier],
                    GameState.Outcome.DRAW, 1));
            assertEquals(losses[tier], Ranking.changePoints(points[tier],
                    GameState.Outcome.P1_WIN, 0));
        }
        assertEquals(0, Ranking.changePoints(0, GameState.Outcome.P1_WIN, 0));
        assertEquals(-1, Ranking.changePoints(1, GameState.Outcome.P1_WIN, 0));
        assertEquals(-1, Ranking.changePoints(501, GameState.Outcome.DRAW, 0));
        assertEquals(-4, Ranking.changePoints(501, GameState.Outcome.P1_WIN, 0));
    }
}
