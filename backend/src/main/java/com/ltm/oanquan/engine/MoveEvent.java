/* Biểu diễn sự kiện xảy ra trong một nước đi. */

package com.ltm.oanquan.engine;


public record MoveEvent(Type type, int pit, int value) {

    public enum Type { PICKUP, SOW, CAPTURE, REFILL }

    static MoveEvent pickup(int pit, int count) { return new MoveEvent(Type.PICKUP, pit, count); }
    static MoveEvent sow(int pit)               { return new MoveEvent(Type.SOW, pit, 1); }
    static MoveEvent capture(int pit, int value){ return new MoveEvent(Type.CAPTURE, pit, value); }
    static MoveEvent refill(int player)         { return new MoveEvent(Type.REFILL, -1, player); }
}
