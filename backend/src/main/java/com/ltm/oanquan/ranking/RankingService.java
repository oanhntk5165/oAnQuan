/**
 * Tính thay đổi rating và điểm hạng dựa trên kết quả cùng dữ liệu trước trận; trả
 * chênh lệch cho dịch vụ kết quả để lưu vào lịch sử và cập nhật tài khoản.
 */
package com.ltm.oanquan.ranking;

import com.ltm.oanquan.engine.GameState;

/** Tính thay đổi rating và điểm hạng sau khi một trận xếp hạng kết thúc. */
public final class RankingService {

    private static final int ELO_K_FACTOR = 32;

    /** Tính ELO đối xứng và điểm theo bậc dựa trên kết quả trận đấu. */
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
                Ranking.thayDoiDiem(points0, outcome, 0),
                Ranking.thayDoiDiem(points1, outcome, 1)
        );
    }

}
