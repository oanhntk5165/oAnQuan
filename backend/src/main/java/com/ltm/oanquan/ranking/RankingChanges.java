/* Lưu mức thay đổi rating và điểm hạng của người chơi. */

package com.ltm.oanquan.ranking;


public record RankingChanges(
        int ratingDelta0,
        int ratingDelta1,
        int pointsDelta0,
        int pointsDelta1
) { }
