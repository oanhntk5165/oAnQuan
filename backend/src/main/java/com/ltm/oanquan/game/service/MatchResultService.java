/**
 * Điều phối nghiệp vụ sau trận: xác định thắng/hòa/thua, tính thay đổi rating và
 * điểm hạng, rồi tạo dữ liệu để lưu lịch sử và thông báo người chơi.
 */
package com.ltm.oanquan.game.service;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.ranking.RankingService;
import com.ltm.oanquan.ranking.RankingChanges;

/**
 * Chuyển trạng thái engine đã kết thúc thành dữ liệu kết quả để lưu trữ. Trận xếp
 * hạng được tính thay đổi rating và điểm; trận local/bot không thay đổi các giá trị này.
 */
public final class MatchResultService {

    private final RankingService rankingService;

    /** Nhận bộ quy tắc tính mức thay đổi rating và điểm hạng sau trận. */
    public MatchResultService(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /**
     * Tạo kết quả cuối cùng dựa trên thắng thua của engine và thời gian đã dùng.
     * Trạng thái phải kết thúc trước vì {@link GameState#outcome()} không nhận ván đang chơi.
     */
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
