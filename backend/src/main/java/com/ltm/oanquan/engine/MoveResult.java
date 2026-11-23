/**
 * Kết quả sau khi áp dụng một nước đi: các diễn biến, số điểm vừa ăn và trạng thái
 * ván đấu. Server dùng kết quả này để lưu lịch sử và gửi bàn cờ mới cho client.
 */
package com.ltm.oanquan.engine;

import java.util.List;

/** Kết quả một nước đi: các sự kiện, điểm ăn được trong nước này, và ván đã kết thúc chưa. */
public record MoveResult(List<MoveEvent> events, int gained, boolean gameOver) { }
