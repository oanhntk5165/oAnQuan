/* Tính kết quả trận đấu và thay đổi điểm xếp hạng. */

package com.ltm.oanquan.game.service;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.ranking.RankingService;
import com.ltm.oanquan.ranking.RankingChanges;


public final class MatchResultService {

    private final RankingService rankingService;

    
    public MatchResultService(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    
    public MatchCompletion createCompletion(
            GameState state,
            boolean ranked,
            int rating0,
            int rating1,
            int points0,
            int points1,
            int usedMs0,
            int usedMs1,
            String reason
    ) {
        GameState.Outcome outcome = state.outcome();
        String result = switch (outcome) {
            case P0_WIN -> "P1_WIN";
            case P1_WIN -> "P2_WIN";
            case DRAW -> "DRAW";
        };

        RankingChanges changes = ranked
                ? rankingService.calculateChanges(rating0, rating1, points0, points1, outcome)
                : new RankingChanges(0, 0, 0, 0);

        return new MatchCompletion(
                state.score(0),
                state.score(1),
                usedMs0,
                usedMs1,
                result,
                reason,
                changes.ratingDelta0(),
                changes.ratingDelta1(),
                changes.pointsDelta0(),
                changes.pointsDelta1()
        );
    }
}
