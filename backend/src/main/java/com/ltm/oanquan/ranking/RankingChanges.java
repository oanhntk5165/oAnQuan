/**
 * Gom mức thay đổi rating và điểm hạng của hai người chơi sau trận để service kết quả
 * có thể truyền một giá trị thống nhất cho DAO và phần thông báo.
 */
package com.ltm.oanquan.ranking;

/** Cặp thay đổi ELO và điểm hạng cho hai vị trí người chơi 0 và 1. */
public record RankingChanges(
        int ratingDelta0,
        int ratingDelta1,
        int pointsDelta0,
        int pointsDelta1
) { }
