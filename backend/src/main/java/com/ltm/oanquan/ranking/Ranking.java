/* Định nghĩa bậc hạng và quy tắc thay đổi điểm xếp hạng. */

package com.ltm.oanquan.ranking;

import com.ltm.oanquan.engine.GameState;


public final class Ranking {

    public static final int DIEM_MOI_CAP = 10;
    public static final int DIEM_MOI_BAC = 100;

    private static final String[] TEN_BAC =
            {"Đồng", "Bạc", "Vàng", "Bạch kim", "Kim cương", "Cao thủ"};
    private static final int[] DIEM_THANG = {4, 4, 3, 3, 2, 2};
    private static final int[] DIEM_HOA = {1, 1, 0, 0, 0, -1};
    private static final int[] DIEM_THUA = {-1, -2, -2, -3, -3, -4};

    private Ranking() { }

    
    public static int levelForPoints(int points) {
        int normalized = Math.max(0, points);
        if (normalized >= DIEM_MOI_BAC * TEN_BAC.length) return 10;
        return (normalized % DIEM_MOI_BAC) / DIEM_MOI_CAP + 1;
    }

    
    public static int tier(int points) {
        return Math.min(Math.max(0, points) / DIEM_MOI_BAC, TEN_BAC.length - 1);
    }

    public static String tierName(int tier) {
        return TEN_BAC[Math.max(0, Math.min(tier, TEN_BAC.length - 1))];
    }

    
    public static int changePoints(int points, GameState.Outcome outcome, int player) {
        if (player < 0 || player > 1) {
            throw new IllegalArgumentException("Người chơi không hợp lệ");
        }
        int tier = tier(points);
        int delta;
        if (outcome == GameState.Outcome.DRAW) {
            delta = DIEM_HOA[tier];
        } else {
            boolean won = player == 0
                    ? outcome == GameState.Outcome.P0_WIN
                    : outcome == GameState.Outcome.P1_WIN;
            delta = won ? DIEM_THANG[tier] : DIEM_THUA[tier];
        }
        return Math.max(-Math.max(0, points), delta);
    }
}
