/* Lưu kết quả nước đi, sự kiện, điểm thu được và trạng thái kết thúc. */

package com.ltm.oanquan.engine;

import java.util.List;


public record MoveResult(List<MoveEvent> events, int gained, boolean gameOver) { }
