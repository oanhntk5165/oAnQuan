/**
 * Xử lý mất kết nối và quay lại trận: đánh dấu người chơi rời mạng, tạm dừng khi cần,
 * đặt hạn kết nối lại, khôi phục client vào đúng trận hoặc kết thúc khi quá hạn.
 */
package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Match;

import com.ltm.oanquan.model.Users;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Xử lý mất kết nối, thời gian chờ quay lại và khôi phục người chơi vào trận. */
final class ReconnectService {
    private final GameService game;
    ReconnectService(GameService game) { this.game = game; }

    void ngatKetNoi(ClientHandler client) {
        Users user = client.currentUser();
        if (user == null) return;
        synchronized (game.matchmakingLock) {
            game.matchmakingService.remove(user.getId());
        }
        String code = game.playerRooms.get(user.getId());
        if (code == null) return;
        Match room = game.rooms.get(code);
        if (room == null) return;
        synchronized (room) {
            int slot = game.matchService.viTriNguoiChoi(room, user.getId());
            if (slot < 0 || room.connections[slot] != client) return;
            if (room.state == null) {
                room.connections[slot] = null;
                game.playerRooms.remove(user.getId(), code);
                if (slot == 0) {
                    game.rooms.remove(code, room);
                    if (room.playerIds[1] != 0) game.playerRooms.remove(room.playerIds[1], code);
                    if (room.roomExpiryTask != null) room.roomExpiryTask.cancel(false);
                    emit(room.connections[1], "room_cancelled", Map.of("code", code));
                } else {
                    room.playerIds[1] = 0;
                    room.playerNames[1] = null;
                    room.ratings[1] = 0;
                    emit(room.connections[0], "room_player_left", Map.of("code", code,
                            "playerNames", List.of(room.playerNames[0])));
                }
                return;
            }
            if (room.state.isOver()) {
                room.connections[slot] = null;
                if (room.mode == Match.Mode.RANKED && room.completion != null) {
                    room.exited[slot] = true;
                    game.playerRooms.remove(user.getId(), code);
                    emit(room.connections[1 - slot], "rematch_unavailable",
                            Map.of("username", room.playerNames[slot]));
                    if (room.exited[0] && room.exited[1]) game.rooms.remove(code, room);
                }
                return;
            }
            if (game.turnTimeService.kiemTraHetGio(room)) return;
            room.connections[slot] = null;
            room.disconnected[slot] = true;
            game.turnTimeService.dungDongHo(room);
            if (!room.paused) {
                game.turnTimeService.capNhatThoiGianHienTai(room);
                if (room.remainingMs[room.state.turn()] == 0) {
                    game.turnTimeService.ketThua(room, room.state.turn(), "TIMEOUT");
                    return;
                }
                room.paused = true;
            }
            for (ClientHandler connection : room.connections) {
                emit(connection, "player_disconnected",
                        Map.of("username", room.playerNames[slot],
                                "reconnectGraceMs", game.disconnectGraceMs));
            }
            game.matchService.phatTrangThai(room, "state");
            room.disconnectTasks[slot] = game.scheduler.schedule(
                    () -> hetHanKetNoiLai(room, slot), game.disconnectGraceMs, TimeUnit.MILLISECONDS);
        }
    }

    private Match tranRankGanNhat(long userId) {
        Match latest = null;
        for (Match candidate : game.rooms.values()) {
            synchronized (candidate) {
                if (candidate.mode == Match.Mode.RANKED && candidate.state != null
                        && candidate.state.isOver() && candidate.completion != null
                        && game.matchService.viTriNguoiChoi(candidate, userId) >= 0
                        && (latest == null || candidate.completedAtMillis > latest.completedAtMillis)) {
                    latest = candidate;
                }
            }
        }
        return latest;
    }

    void hetHanKetNoiLai(Match room, int slot) {
        synchronized (room) {
            if (!room.disconnected[slot] || room.state == null || room.state.isOver()) return;
            try {
                game.turnTimeService.ketThua(room, slot, "DISCONNECT");
            } catch (RuntimeException e) {
                System.err.println("Could not save disconnect result: " + e.getMessage());
                room.disconnectTasks[slot] = game.scheduler.schedule(
                        () -> hetHanKetNoiLai(room, slot), 5, TimeUnit.SECONDS);
            }
        }
    }

    Map<String, Object> ketNoiLai(Users user, ClientHandler client, String rawCode) {
        Match room;
        if (rawCode == null || rawCode.isBlank()) {
            String code = game.playerRooms.get(user.getId());
            room = code == null ? null : game.rooms.get(code);
            if (room == null) room = tranRankGanNhat(user.getId());
            if (room == null) return Map.of("status", "NO_ACTIVE_MATCH");
        } else {
            room = game.rooms.get(chuanHoaMa(rawCode));
            if (room == null) throw new IllegalArgumentException("Không tìm thấy trận đấu đang diễn ra");
        }
        synchronized (room) {
            int slot = game.matchService.viTriNguoiChoi(room, user.getId());
            if (slot < 0 || room.state == null
                    || (room.state.isOver() && (room.mode != Match.Mode.RANKED || room.completion == null))) {
                throw new IllegalArgumentException("Không tìm thấy trận đấu đang diễn ra");
            }
            room.connections[slot] = client;
            game.playerRooms.put(user.getId(), room.code);
            if (room.state.isOver()) {
                game.matchService.phatTrangThai(room, "state");
                return Map.of("status", "MATCH_FINISHED", "matchId", room.matchId);
            }
            room.disconnected[slot] = false;
            if (room.disconnectTasks[slot] != null) room.disconnectTasks[slot].cancel(false);
            if (!room.disconnected[0] && (room.mode == Match.Mode.BOT || !room.disconnected[1])
                    && room.paused) {
                room.paused = false;
                game.turnTimeService.batDauDongHo(room);
            }
            int opponent = 1 - slot;
            emit(room.connections[opponent], "player_reconnected",
                    Map.of("username", room.playerNames[slot]));
            game.matchService.phatTrangThai(room, "state");
            return Map.of("status", "RECONNECTED", "matchId", room.matchId);
        }
    }

    void hetHanPhongCho(Match room) {
        synchronized (room) {
            if (game.rooms.get(room.code) != room || room.state != null) return;
            game.rooms.remove(room.code, room);
            for (int slot = 0; slot < room.playerIds.length; slot++) {
                if (room.playerIds[slot] != 0) game.playerRooms.remove(room.playerIds[slot], room.code);
                emit(room.connections[slot], "room_expired", Map.of("code", room.code));
            }
        }
    }

    private String chuanHoaMa(String code) {
        String normalized = code.strip().toUpperCase(java.util.Locale.ROOT);
        if (normalized.length() != 6) throw new IllegalArgumentException("Mã phòng phải có 6 ký tự");
        return normalized;
    }

    private void emit(ClientHandler client, String event, Object data) {
        if (client == null) return;
        try { client.sendEvent(event, data); }
        catch (IllegalStateException e) { System.err.println("Could not notify TCP client: " + e.getMessage()); }
    }

}
