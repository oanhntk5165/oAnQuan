/* Tính mức thay đổi xếp hạng sau trận đấu. */

package com.ltm.oanquan.ranking;

import com.ltm.oanquan.engine.GameState;


public final class RankingService {

    private static final int ELO_K_FACTOR = 32;

    
    public RankingChanges calculateChanges(
            int rating0,
            int rating1,
            int points0,
            int points1,
            GameState.Outcome outcome
    ) {
        double expected0 = 1.0 / (1.0 + Math.pow(10.0, (rating1 - rating0) / 400.0));
        double actual0 = switch (outcome) {
            case P0_WIN -> 1.0;
            case P1_WIN -> 0.0;
            case DRAW -> 0.5;
        };
        int ratingDelta0 = (int) Math.round(ELO_K_FACTOR * (actual0 - expected0));
        return new RankingChanges(
                ratingDelta0,
                -ratingDelta0,
                Ranking.changePoints(points0, outcome, 0),
                Ranking.changePoints(points1, outcome, 1)
        );
    }

}
