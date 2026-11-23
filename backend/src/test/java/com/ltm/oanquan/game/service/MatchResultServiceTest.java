package com.ltm.oanquan.game.service;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.ranking.RankingService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Kiểm tra kết quả trận và phân biệt cập nhật ranked với mode không xếp hạng. */
class MatchResultServiceTest {

    private final MatchResultService matchResultService =
            new MatchResultService(new RankingService());

    @Test
    void rankedResultIncludesEloAndRankPointChanges() {
        GameState state = GameState.initial();
        state.forfeit(1);

        var result = matchResultService.createCompletion(
                state, true, 1000, 1000, 100, 100, 2500, 4000, "RESIGN");

        assertEquals("P1_WIN", result.result());
        assertEquals("RESIGN", result.reason());
        assertEquals(2500, result.time0Ms());
        assertEquals(4000, result.time1Ms());
        assertEquals(16, result.ratingDelta0());
        assertEquals(-16, result.ratingDelta1());
        assertEquals(4, result.pointsDelta0());
        assertEquals(-2, result.pointsDelta1());
    }

    @Test
    void nonRankedResultDoesNotChangeRatingsOrRankPoints() {
        GameState state = GameState.initial();
        state.forfeit(0);

        var result = matchResultService.createCompletion(
                state, false, 1200, 800, 200, 300, 0, 0, "NORMAL");

        assertEquals("P2_WIN", result.result());
        assertEquals(0, result.ratingDelta0());
        assertEquals(0, result.ratingDelta1());
        assertEquals(0, result.pointsDelta0());
        assertEquals(0, result.pointsDelta1());
    }
}
