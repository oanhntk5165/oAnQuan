/**
 * Mô tả một nước đi gồm ô dân được chọn và chiều rải (+1 hoặc -1) trên vòng 12 ô.
 * Bộ luật kiểm tra giá trị này rồi mới áp dụng nước đi lên trạng thái bàn cờ.
 */
package com.ltm.oanquan.engine;

/** Một nước đi: chọn ô dân `pit`, rải theo hướng `dir` (+1 hoặc -1). */
public record Move(int pit, int dir) { }
