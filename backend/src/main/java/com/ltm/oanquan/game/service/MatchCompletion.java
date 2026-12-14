/* Lưu thông tin kết quả và thay đổi xếp hạng khi trận đấu kết thúc. */

package com.ltm.oanquan.game.service;


public record MatchCompletion(
        int score0,
        int score1,
        int time0Ms,
        int time1Ms,
        String result,
        String reason,
        int ratingDelta0,
        int ratingDelta1,
        int pointsDelta0,
        int pointsDelta1
) { }
