/**
 * Bản tóm tắt bất biến của trận đã kết thúc: điểm, thời gian, kết quả và thay đổi
 * xếp hạng của hai người chơi. DAO và server cùng dùng một dữ liệu kết quả thống nhất.
 */
package com.ltm.oanquan.game.service;

/**
 * Bản chụp bất biến của kết quả sau khi ván kết thúc. Hậu tố 0/1 tương ứng vị trí
 * người chơi trong engine; DAO ánh xạ chúng sang cột player1/player2 trong database.
 */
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
