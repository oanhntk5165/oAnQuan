/**
 * Quản lý đồng hồ lượt, xử lý hết giờ và lên lịch nước đi của bot. Mỗi lần đổi lượt,
 * tạm dừng hoặc kết thúc trận phải hủy bộ hẹn giờ cũ để tránh xử lý nhầm trạng thái.
 */
package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Match;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.engine.Move;
import com.ltm.oanquan.engine.MoveResult;
import com.ltm.oanquan.engine.Rules;
import com.ltm.oanquan.game.service.MatchCompletion;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Quản lý đồng hồ lượt, xử lý hết giờ và lên lịch cho bot thực hiện nước đi. */
final class TurnTimeService {
    private final GameService game;
    TurnTimeService(GameService game) { this.game = game; }

    void dungDongHo(Match room) {
        if (room.clockTask != null) room.clockTask.cancel(false);
        room.clockTask = null;
    }

    void xuLyHetGio(Match room, int slot) {
        long now = System.nanoTime();
        int spent = thoiGianDaDung(room, slot, now);
        int[] nextRemaining = room.remainingMs.clone();
        int[] nextUsed = room.usedMs.clone();
        apDungThoiGian(nextRemaining, nextUsed, slot, spent);
        GameState nextState = room.state.copy();
        int nextMoveNo = room.moveNo + 1;
        int timeoutCount = room.timeoutCounts[slot] + 1;
        boolean lost = false;
        MatchCompletion completion = null;
        Move autoMove = null;
        MoveResult moveResult = null;
        List<Move> legalMoves = Rules.legalMoves(nextState);
        if (timeoutCount >= 2 || legalMoves.isEmpty()) {
            nextState.forfeit(slot);
            lost = true;
            completion = game.matchService.ketQua(room, nextState, "TIMEOUT", nextUsed);
        } else {
            autoMove = legalMoves.get(GameService.RANDOM.nextInt(legalMoves.size()));
            moveResult = Rules.play(nextState, autoMove);
            if (nextState.isOver()) completion = game.matchService.ketQua(room, nextState, "NORMAL", nextUsed);
            lost = nextState.isOver();
        }
        if (room.mode == Match.Mode.RANKED) {
            game.matchDao.ghiNuoc(room.matchId, nextMoveNo, slot, autoMove == null ? "TIMEOUT" : "AUTO_MOVE",
                    autoMove == null ? null : autoMove.pit(), autoMove == null ? null : autoMove.dir(),
                    moveResult == null ? 0 : moveResult.gained(), spent, game.matchService.boardJson(nextState), completion);
        }
        room.state = nextState;
        room.remainingMs = nextRemaining;
        room.usedMs = nextUsed;
        room.moveNo = nextMoveNo;
        room.timeoutCounts[slot] = timeoutCount;
        room.consecutivePasses = 0;
        if (lost) {
            room.completion = completion;
            game.matchService.ketThucTrongPhong(room, completion);
        } else {
            batDauDongHo(room);
        }
        game.matchService.phatTrangThai(room, "state", moveResult == null ? List.of() : moveResult.events());
    }

    void batDauDongHo(Match room) {
        batDauDongHo(room, 0);
    }

    void batDauDongHo(Match room, int previousMoveEventCount) {
        dungDongHo(room);
        if (room.state == null || room.state.isOver() || room.paused) return;
        int slot = room.state.turn();
        if (room.mode == Match.Mode.BOT) {
            if (slot == 1) {
                long animationDurationMs = previousMoveEventCount == 0 ? 0
                        : (long) previousMoveEventCount * GameService.ANIMATION_STEP_DELAY_MS + GameService.ANIMATION_END_DELAY_MS;
                room.clockTask = game.scheduler.schedule(() -> nuocBot(room),
                        animationDurationMs + GameService.TURN_NOTICE_DELAY_MS, TimeUnit.MILLISECONDS);
            }
            return;
        }
        room.turnClockPaused = previousMoveEventCount > 0;
        if (room.turnClockPaused) {
            long animationDurationMs = (long) previousMoveEventCount * GameService.ANIMATION_STEP_DELAY_MS
                    + GameService.ANIMATION_END_DELAY_MS;
            room.clockTask = game.scheduler.schedule(
                    () -> batDauDongHoSauHieuUng(room),
                    animationDurationMs + GameService.TURN_NOTICE_DELAY_MS,
                    TimeUnit.MILLISECONDS);
            return;
        }
        room.turnStartedNanos = System.nanoTime();
        long remaining = room.remainingMs[slot];
        room.clockTask = game.scheduler.schedule(() -> hetGio(room), remaining, TimeUnit.MILLISECONDS);
    }

    void ketThua(Match room, int loser, String reason) {
        dungDongHo(room);
        if (!room.paused) capNhatThoiGianHienTai(room);
        GameState nextState = room.state.copy();
        nextState.forfeit(loser);
        MatchCompletion completion = game.matchService.ketQua(room, nextState, reason, room.usedMs);
        if (room.mode == Match.Mode.RANKED) game.matchDao.ketThucVan(room.matchId, completion);
        room.state = nextState;
        game.matchService.ketThucTrongPhong(room, completion);
        if (room.mode == Match.Mode.RANKED && "DISCONNECT".equals(reason)) {
            room.exited[loser] = true;
            game.playerRooms.remove(room.playerIds[loser], room.code);
            game.matchService.emit(room.connections[1 - loser], "rematch_unavailable",
                    Map.of("username", room.playerNames[loser]));
        }
        game.matchService.phatTrangThai(room, "state");
    }

    private void nuocBot(Match room) {
        synchronized (room) {
            if (room.state == null || room.state.isOver() || room.paused
                    || room.mode != Match.Mode.BOT || room.state.turn() != 1) return;
            List<Move> moves = Rules.legalMoves(room.state);
            if (moves.isEmpty()) {
                try {
                    ketThua(room, 1, "NORMAL");
                } catch (RuntimeException e) {
                    System.err.println("Could not complete bot match: " + e.getMessage());
                }
                return;
            }
            Move move = moves.get(GameService.RANDOM.nextInt(moves.size()));
            GameState nextState = room.state.copy();
            MoveResult result = Rules.play(nextState, move);
            int nextMoveNo = room.moveNo + 1;
            MatchCompletion completion = nextState.isOver()
                    ? game.matchService.ketQua(room, nextState, "NORMAL", room.usedMs) : null;
            room.state = nextState;
            room.moveNo = nextMoveNo;
            room.consecutivePasses = 0;
            if (nextState.isOver()) game.matchService.ketThucTrongPhong(room, completion);
            else batDauDongHo(room);
            game.matchService.phatTrangThai(room, "state", result.events());
        }
    }

    int thoiGianDaDung(Match room, int slot, long now) {
        if (room.mode == Match.Mode.BOT || room.turnClockPaused) return 0;
        long elapsed = TimeUnit.NANOSECONDS.toMillis(Math.max(0, now - room.turnStartedNanos));
        return (int) Math.min(room.remainingMs[slot], elapsed);
    }

    boolean kiemTraHetGio(Match room) {
        if (room.mode == Match.Mode.BOT || room.paused || room.turnClockPaused) return false;
        int slot = room.state.turn();
        if (room.remainingMs[slot] - thoiGianDaDung(room, slot, System.nanoTime()) > 0) return false;
        xuLyHetGio(room, slot);
        return true;
    }

    void capNhatThoiGianHienTai(Match room) {
        int slot = room.state.turn();
        int spent = thoiGianDaDung(room, slot, System.nanoTime());
        apDungThoiGian(room.remainingMs, room.usedMs, slot, spent);
        room.turnStartedNanos = System.nanoTime();
    }

    void hetGio(Match room) {
        synchronized (room) {
            if (room.state == null || room.state.isOver() || room.paused) return;
            try {
                if (!kiemTraHetGio(room)) {
                    int slot = room.state.turn();
                    int remaining = room.remainingMs[slot] - thoiGianDaDung(room, slot, System.nanoTime());
                    room.clockTask = game.scheduler.schedule(
                            () -> hetGio(room), Math.max(1, remaining), TimeUnit.MILLISECONDS);
                }
            } catch (RuntimeException e) {
                System.err.println("Could not save timeout result: " + e.getMessage());
                room.clockTask = game.scheduler.schedule(() -> hetGio(room), 5, TimeUnit.SECONDS);
            }
        }
    }

    void batDauDongHoSauHieuUng(Match room) {
        synchronized (room) {
            if (room.state == null || room.state.isOver() || room.paused) return;
            room.turnClockPaused = false;
            room.turnStartedNanos = System.nanoTime();
            int slot = room.state.turn();
            long remaining = room.remainingMs[slot];
            room.clockTask = game.scheduler.schedule(() -> hetGio(room), remaining, TimeUnit.MILLISECONDS);
        }
    }

    void apDungThoiGian(int[] remaining, int[] used, int slot, int spent) {
        remaining[slot] = game.timeControlMs;
        used[slot] += spent;
    }
}
