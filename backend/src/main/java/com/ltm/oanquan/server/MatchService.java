/* Xử lý tạo, tham gia, hủy phòng và các thao tác trong trận đấu. */

package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Match;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.engine.Move;
import com.ltm.oanquan.engine.MoveEvent;
import com.ltm.oanquan.engine.MoveResult;
import com.ltm.oanquan.engine.Rules;
import com.ltm.oanquan.game.service.MatchCompletion;
import com.ltm.oanquan.model.Users;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

final class MatchService {
    private final GameService game;
    MatchService(GameService game) { this.game = game; }

    Map<String, Object> resign(Users user, ClientHandler client) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireActivePlayer(room, user, client);
            if (game.turnTimeService.hasTimedOut(room)) return Map.of("status",
                    room.state.isOver() ? "FINISHED" : "TURN_SKIPPED", "reason", "TIMEOUT");
            if (!room.paused) game.turnTimeService.updateCurrentTime(room);
            GameState nextState = room.state.copy();
            nextState.forfeit(slot);
            MatchCompletion completion = createMatchCompletion(room, nextState, "RESIGN", room.usedMs);
            if (room.mode == Match.Mode.RANKED) game.matchDao.finishMatch(room.matchId, completion);
            room.state = nextState;
            completeRoomMatch(room, completion);
            broadcastMatchState(room, "state");
            return Map.of("status", "FINISHED", "reason", "RESIGN");
        }
    }

    private void ensureMatchUnpaused(Match room) {
        if (room.paused) throw new IllegalStateException("Trận đấu đang tạm dừng để chờ kết nối lại");
        if (room.turnClockPaused) throw new IllegalStateException("Chưa kết thúc hiệu ứng rải quân");
    }

    void ensurePlayerAvailable(Users user) {
        if (game.playerRooms.containsKey(user.getId())) {
            throw new IllegalStateException("Bạn đang ở trong phòng hoặc trận đấu khác");
        }
        if (game.matchmakingService.isQueued(user.getId())) {
            throw new IllegalStateException("Bạn đang ở hàng chờ ghép trận");
        }
    }

    Map<String, Object> createBotMatch(Users user, ClientHandler client, boolean userGoesFirst) {
        synchronized (game.matchmakingLock) {
            ensurePlayerAvailable(user);
            String code = generateRoomCode();
            Match room = new Match(code, Match.Mode.BOT, game.timeControlMs);
            room.playerIds[0] = user.getId();
            room.playerNames[0] = user.getUsername();
            room.ratings[0] = user.getRating();
            room.points[0] = user.getPoints();
            room.connections[0] = client;
            room.playerNames[1] = "Máy";
            room.state = GameState.initial(userGoesFirst ? 0 : 1);
            room.remainingMs[0] = game.timeControlMs;
            room.remainingMs[1] = game.timeControlMs;
            game.rooms.put(code, room);
            game.playerRooms.put(user.getId(), code);
            synchronized (room) {
                game.turnTimeService.startTurnClock(room);
                broadcastMatchState(room, "match_started");
            }
            return Map.of("code", code, "matchId", room.matchId, "mode", "BOT", "status", "STARTED");
        }
    }

    Map<String, Object> startRoomMatch(Users user, ClientHandler client, String rawCode) {
        String code = normalizeRoomCode(rawCode);
        Match room = game.rooms.get(code);
        if (room == null) throw new IllegalArgumentException("Phòng không còn tồn tại");
        synchronized (room) {
            if (game.rooms.get(code) != room || room.state != null) {
                throw new IllegalStateException("Phòng không ở trạng thái chờ");
            }
            if (room.playerIds[0] != user.getId() || room.connections[0] != client) {
                throw new IllegalStateException("Chỉ chủ phòng mới có thể bắt đầu");
            }
            if (room.playerIds[1] == 0) throw new IllegalStateException("Cần đủ hai người chơi để bắt đầu");
            if (room.mode == Match.Mode.RANKED) {
                room.matchId = game.matchDao.createMatchRecord(room.playerIds[0], room.playerIds[1],
                        room.mode.name(), room.timeControlMs);
            }
            room.state = GameState.initial();
            room.remainingMs[0] = room.timeControlMs;
            room.remainingMs[1] = room.timeControlMs;
            if (room.roomExpiryTask != null) room.roomExpiryTask.cancel(false);
            game.turnTimeService.startTurnClock(room);
            broadcastMatchState(room, "match_started");
            return Map.of("code", code, "matchId", room.matchId, "status", "STARTED");
        }
    }

    private String normalizeRoomCode(String code) {
        String normalized = code.strip().toUpperCase(Locale.ROOT);
        if (normalized.length() != 6) throw new IllegalArgumentException("Mã phòng phải có 6 ký tự");
        return normalized;
    }

    Map<String, Object> exitMatch(Users user, ClientHandler client) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireConnectedPlayer(room, user, client); 
            if (room.mode != Match.Mode.RANKED || room.completion == null) throw new IllegalStateException("Ván đấu chưa kết thúc");
            room.exited[slot] = true;
            game.playerRooms.remove(user.getId(), room.code);
            emit(room.connections[1 - slot], "rematch_unavailable", Map.of("username", room.playerNames[slot]));
            room.connections[slot] = null;
            if (room.exited[0] && room.exited[1]) game.rooms.remove(room.code, room);
            return Map.of("status", "EXITED");
        }
    }

    Map<String, Object> requestRematch(Users user, ClientHandler client) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireConnectedPlayer(room, user, client);
            if (room.mode != Match.Mode.RANKED || room.completion == null) throw new IllegalStateException("Ván đấu chưa kết thúc");
            if (room.exited[0] || room.exited[1]) throw new IllegalStateException("Không thể tái đấu vì người chơi đã rời phòng");
            room.rematchVotes[slot] = true;
            if (!room.rematchVotes[1 - slot]) {
                emit(room.connections[1 - slot], "rematch_requested", Map.of("username", room.playerNames[slot]));
                return Map.of("status", "WAITING");
            }
            room.matchId = game.matchDao.createMatchRecord(room.playerIds[0], room.playerIds[1], "RANKED", room.timeControlMs);
            room.state = GameState.initial();
            room.completion = null;
            room.completedAtMillis = 0;
            room.moveNo = 0;
            room.consecutivePasses = 0;
            room.totalPasses[0] = room.totalPasses[1] = 0;
            room.timeoutCounts[0] = room.timeoutCounts[1] = 0;
            room.usedMs[0] = room.usedMs[1] = 0;
            room.remainingMs[0] = room.remainingMs[1] = room.timeControlMs;
            room.rematchVotes[0] = room.rematchVotes[1] = false;
            room.turnClockPaused = false;
            game.turnTimeService.startTurnClock(room);
            broadcastMatchState(room, "match_started");
            return Map.of("status", "STARTED", "code", room.code, "matchId", room.matchId);
        }
    }

    private int requireConnectedPlayer(Match room, Users user, ClientHandler client) {
        int slot = findPlayerSlot(room, user.getId());
        if (slot < 0) throw new IllegalArgumentException("Bạn không thuộc trận đấu này");
        if (room.connections[slot] != client) throw new IllegalStateException("Kết nối chưa được gắn với trận đấu");
        return slot;
    }

    Map<String, Object> passTurn(Users user, ClientHandler client) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireActivePlayer(room, user, client);
            ensureMatchUnpaused(room);
            if (game.turnTimeService.hasTimedOut(room)) return Map.of("status",
                    room.state.isOver() ? "FINISHED" : "TURN_SKIPPED", "reason", "TIMEOUT");
            if (room.state.turn() != slot) throw new IllegalStateException("Chưa đến lượt của bạn");
            long now = System.nanoTime();
            int spent = room.mode == Match.Mode.BOT ? 0 : game.turnTimeService.timeUsed(room, slot, now);
            int nextConsecutive = room.consecutivePasses + 1;
            int nextTotal = room.totalPasses[slot] + 1;
            boolean lost = nextTotal >= 2;
            GameState nextState = room.state.copy();
            Move autoMove = null;
            MoveResult moveResult = null;
            if (lost) nextState.forfeit(slot);
            else {
                List<Move> legalMoves = Rules.legalMoves(nextState);
                if (legalMoves.isEmpty()) {
                    nextState.forfeit(slot);
                    lost = true;
                } else {
                    autoMove = legalMoves.get(GameService.RANDOM.nextInt(legalMoves.size()));
                    moveResult = Rules.play(nextState, autoMove);
                    lost = nextState.isOver();
                }
            }
            int[] nextRemaining = room.remainingMs.clone();
            int[] nextUsed = room.usedMs.clone();
            game.turnTimeService.applyTime(nextRemaining, nextUsed, slot, spent);
            int nextMoveNo = room.moveNo + 1;
            MatchCompletion completion = lost
                    ? createMatchCompletion(room, nextState, nextTotal >= 2 ? "PASS_LIMIT" : "NORMAL", nextUsed) : null;
            if (room.mode == Match.Mode.RANKED) {
                game.matchDao.saveMove(room.matchId, nextMoveNo, slot, autoMove == null ? "PASS" : "AUTO_MOVE",
                        autoMove == null ? null : autoMove.pit(), autoMove == null ? null : autoMove.dir(),
                        moveResult == null ? 0 : moveResult.gained(), spent, boardJson(nextState), completion);
            }
            room.state = nextState;
            room.remainingMs = nextRemaining;
            room.usedMs = nextUsed;
            room.totalPasses[slot] = nextTotal;
            room.consecutivePasses = nextConsecutive;
            room.moveNo = nextMoveNo;
            if (lost) completeRoomMatch(room, completion);
            else game.turnTimeService.startTurnClock(room, moveResult == null ? 0 : moveResult.events().size());
            broadcastMatchState(room, "state", moveResult == null ? List.of() : moveResult.events());
            return Map.of("status", lost ? "FINISHED" : "PASSED",
                    "consecutivePasses", room.consecutivePasses, "totalPasses", nextTotal);
        }
    }

    Map<String, Object> resumeBotMatch(Users user, ClientHandler client) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireConnectedPlayer(room, user, client);
            if (room.mode != Match.Mode.BOT || slot != 0) {
                throw new IllegalStateException("Chỉ có thể tiếp tục ván đấu với máy");
            }
            if (room.state == null || room.state.isOver()) {
                throw new IllegalStateException("Ván đấu đã kết thúc");
            }
            room.paused = false;
            game.turnTimeService.startTurnClock(room);
            return Map.of("status", "RUNNING");
        }
    }
    void emit(ClientHandler client, String event, Object data) {
        if (client == null) return;
        try {
            client.sendEvent(event, data);
        } catch (IllegalStateException e) {
            System.err.println("Could not notify TCP client: " + e.getMessage());
        }
    }

    Map<String, Object> playMove(Users user, ClientHandler client, int position, int direction) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireActivePlayer(room, user, client);
            ensureMatchUnpaused(room);
            if (game.turnTimeService.hasTimedOut(room)) return Map.of("status",
                    room.state.isOver() ? "FINISHED" : "TURN_SKIPPED", "reason", "TIMEOUT");
            if (room.state.turn() != slot) throw new IllegalStateException("Chưa đến lượt của bạn");

            long now = System.nanoTime();
            int spent = room.mode == Match.Mode.BOT ? 0 : game.turnTimeService.timeUsed(room, slot, now);
            GameState nextState = room.state.copy();
            MoveResult result = Rules.play(nextState, new Move(position, direction));
            int[] nextRemaining = room.remainingMs.clone();
            int[] nextUsed = room.usedMs.clone();
            game.turnTimeService.applyTime(nextRemaining, nextUsed, slot, spent);
            int nextMoveNo = room.moveNo + 1;
            MatchCompletion completion = nextState.isOver()
                    ? createMatchCompletion(room, nextState, "NORMAL", nextUsed) : null;
            if (room.mode == Match.Mode.RANKED) {
                game.matchDao.saveMove(room.matchId, nextMoveNo, slot, "MOVE", position, direction,
                        result.gained(), spent, boardJson(nextState), completion);
            }
            room.state = nextState;
            room.remainingMs = nextRemaining;
            room.usedMs = nextUsed;
            room.moveNo = nextMoveNo;
            room.consecutivePasses = 0;
            if (nextState.isOver()) completeRoomMatch(room, completion);
            else game.turnTimeService.startTurnClock(room, result.events().size());
            broadcastMatchState(room, "state", result.events());
            return Map.of("status", nextState.isOver() ? "FINISHED" : "MOVED",
                    "gained", result.gained());
        }
    }

    Map<String, Object> joinRoom(Users user, ClientHandler client, String rawCode) {
        String code = normalizeRoomCode(rawCode);
        Match room = game.rooms.get(code);
        if (room == null) throw new IllegalArgumentException("Không tìm thấy phòng");
        synchronized (game.matchmakingLock) {
            ensurePlayerAvailable(user);
            synchronized (room) {
                if (game.rooms.get(code) != room) throw new IllegalArgumentException("Phòng không còn tồn tại");
                if (room.state != null) throw new IllegalStateException("Phòng đã bắt đầu trận đấu");
                if (room.playerIds[0] == user.getId()) {
                    throw new IllegalArgumentException("Không thể tham gia phòng của chính mình");
                }
                if (room.playerIds[1] != 0) throw new IllegalStateException("Phòng đã đủ người chơi");
                room.playerIds[1] = user.getId();
                room.playerNames[1] = user.getUsername();
                room.ratings[1] = user.getRating();
                room.points[1] = user.getPoints();
                room.connections[1] = client;
                game.playerRooms.put(user.getId(), code);
                Map<String, Object> waiting = Map.of("code", code, "mode", room.mode.name(),
                        "playerNames", List.of(room.playerNames[0], room.playerNames[1]));
                emit(room.connections[0], "room_player_joined", waiting);
                emit(room.connections[1], "room_player_joined", waiting);
                return Map.of("code", code, "status", "WAITING",
                        "playerNames", List.of(room.playerNames[0], room.playerNames[1]),
                        "expiresInMs", Math.max(0, 60_000 - (System.currentTimeMillis() - room.createdAtMillis)));
            }
        }
    }

    Map<String, Object> pauseBotMatch(Users user, ClientHandler client) {
        Match room = requirePlayerRoom(user);
        synchronized (room) {
            int slot = requireConnectedPlayer(room, user, client);
            if (room.mode != Match.Mode.BOT || slot != 0) {
                throw new IllegalStateException("Chỉ có thể tạm dừng ván đấu với máy");
            }
            if (room.state == null || room.state.isOver()) {
                throw new IllegalStateException("Ván đấu đã kết thúc");
            }
            room.paused = true;
            game.turnTimeService.stopTurnClock(room);
            return Map.of("status", "PAUSED");
        }
    }

    String boardJson(GameState state) {
        return game.gameStateSerializer.serialize(state);
    }


    Map<String, Object> cancelRoom(Users user, String rawCode) {
        String code = normalizeRoomCode(rawCode);
        Match room = game.rooms.get(code);
        if (room == null) return Map.of("status", "NOT_FOUND");
        synchronized (room) {
            if (game.rooms.get(code) != room) return Map.of("status", "NOT_FOUND");
            if (room.state != null || room.playerIds[0] != user.getId()) {
                throw new IllegalStateException("Chỉ chủ phòng đang chờ mới có thể hủy phòng");
            }
            game.rooms.remove(code, room);
            for (long playerId : room.playerIds) {
                if (playerId != 0) game.playerRooms.remove(playerId, code);
            }
            if (room.roomExpiryTask != null) room.roomExpiryTask.cancel(false);
            emit(room.connections[1], "room_cancelled", Map.of("code", code));
            return Map.of("status", "CANCELLED");
        }
    }

    String generateRoomCode() {
        StringBuilder code = new StringBuilder(6);
        do {
            code.setLength(0);
            for (int i = 0; i < 6; i++) {
                code.append(GameService.ROOM_ALPHABET.charAt(GameService.RANDOM.nextInt(GameService.ROOM_ALPHABET.length())));
            }
        } while (game.rooms.containsKey(code.toString()));
        return code.toString();
    }

    Map<String, Object> listWaitingRooms() {
        List<Map<String, Object>> waitingRooms = new ArrayList<>();
        for (Match room : game.rooms.values()) {
            synchronized (room) {
                if ((room.mode == Match.Mode.FRIENDS || room.mode == Match.Mode.RANKED)
                        && room.state == null && room.playerIds[0] != 0) {
                    waitingRooms.add(Map.of(
                            "code", room.code,
                            "host", room.playerNames[0]));
                }
            }
        }
        waitingRooms.sort((first, second) ->
                ((String) first.get("code")).compareTo((String) second.get("code")));
        return Map.of("game.rooms", waitingRooms);
    }

    void broadcastMatchState(Match room, String event) {
        broadcastMatchState(room, event, List.of());
    }

    void broadcastMatchState(Match room, String event, List<MoveEvent> moveEvents) {
        if (room.state == null) return;
        int[] remaining = room.remainingMs.clone();
        if (!room.paused && !room.turnClockPaused && !room.state.isOver()) {
            int slot = room.state.turn();
            remaining[slot] = Math.max(0, remaining[slot]
                    - game.turnTimeService.timeUsed(room, slot, System.nanoTime()));
        }
        int[] dan = new int[GameState.PIT_COUNT];
        boolean[] quan = new boolean[GameState.PIT_COUNT];
        for (int pit = 0; pit < GameState.PIT_COUNT; pit++) {
            dan[pit] = room.state.seedsAt(pit);
            quan[pit] = room.state.hasMandarin(pit);
        }
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("code", room.code);
        state.put("matchId", room.matchId);
        state.put("mode", room.mode.name());
        state.put("dan", dan);
        state.put("quan", quan);
        state.put("scores", List.of(room.state.score(0), room.state.score(1)));
        state.put("turn", room.state.turn());
        state.put("remainingMs", remaining);
        state.put("timeUsedMs", room.usedMs.clone());
        state.put("playerNames", List.of(room.playerNames[0],
                room.playerNames[1] == null ? "Máy" : room.playerNames[1]));
        state.put("passCounts", List.of(room.totalPasses[0], room.totalPasses[1]));
        state.put("rematchVotes", List.of(room.rematchVotes[0], room.rematchVotes[1]));
        state.put("rematchUnavailable", room.exited[0] || room.exited[1]);
        state.put("timeoutCounts", List.of(room.timeoutCounts[0], room.timeoutCounts[1]));
        state.put("consecutivePasses", room.consecutivePasses);
        state.put("gameOver", room.state.isOver());
        state.put("moveEvents", moveEvents);
        if (room.state.isOver()) {
            state.put("result", room.state.outcome().name());
            state.put("endReason", room.completion.reason());
            state.put("ratingChange", List.of(
                    room.completion.ratingDelta0(), room.completion.ratingDelta1()));
        }
        for (ClientHandler connection : room.connections) {
            emit(connection, event, state);
            if (room.state.isOver()) {
                emit(connection, "match_ended", Map.of(
                        "matchId", room.matchId,
                        "mode", room.mode.name(),
                        "result", room.completion.result(),
                        "reason", room.completion.reason(),
                        "ratingChange", List.of(room.completion.ratingDelta0(),
                                room.completion.ratingDelta1())));
            }
        }
    }

    private Match requirePlayerRoom(Users user) {
        String code = game.playerRooms.get(user.getId());
        Match room = code == null ? null : game.rooms.get(code);
        if (room == null) throw new IllegalArgumentException("Bạn hiện không ở trong trận đấu");
        return room;
    }

    MatchCompletion createMatchCompletion(Match room, GameState state, String reason, int[] used) {
        return game.matchResultService.createCompletion(
                state,
                room.mode == Match.Mode.RANKED,
                room.ratings[0], room.ratings[1], room.points[0], room.points[1],
                used[0], used[1], reason);
    }

    Map<String, Object> createRoom(Users user, ClientHandler client) {
        synchronized (game.matchmakingLock) {
            ensurePlayerAvailable(user);
            String code = generateRoomCode();
            Match room = new Match(code, Match.Mode.RANKED, GameService.RANKED_TIME_CONTROL_MS);
            room.playerIds[0] = user.getId();
            room.playerNames[0] = user.getUsername();
            room.ratings[0] = user.getRating();
            room.points[0] = user.getPoints();
            room.connections[0] = client;
            game.rooms.put(code, room);
            game.playerRooms.put(user.getId(), code);
            room.roomExpiryTask = game.scheduler.schedule(() -> game.reconnectService.expireWaitingRoom(room), 1, TimeUnit.MINUTES);
            emit(client, "room_waiting", Map.of("code", code, "mode", "RANKED",
                    "playerNames", List.of(user.getUsername())));
            return Map.of("code", code, "mode", "RANKED", "status", "WAITING",
                    "playerNames", List.of(user.getUsername()), "expiresInMs", 60_000);
        }
    }

    Map<String, Object> requestMatchState(Users user, ClientHandler client, String rawCode) {
        Match room = game.rooms.get(normalizeRoomCode(rawCode));
        if (room == null) throw new IllegalArgumentException("Không tìm thấy trận đấu");
        synchronized (room) {
            requireActivePlayer(room, user, client);
            broadcastMatchState(room, "state");
            return Map.of("status", "SENT");
        }
    }

    private int requireActivePlayer(Match room, Users user, ClientHandler client) {
        int slot = findPlayerSlot(room, user.getId());
        if (slot < 0) throw new IllegalArgumentException("Bạn không thuộc trận đấu này");
        if (room.connections[slot] != client) {
            throw new IllegalStateException("Kết nối chưa được gắn với trận đấu; hãy gửi reconnect");
        }
        if (room.state == null || room.state.isOver()) {
            throw new IllegalStateException("Trận đấu chưa bắt đầu hoặc đã kết thúc");
        }
        return slot;
    }

    int findPlayerSlot(Match room, long userId) {
        if (room.playerIds[0] == userId) return 0;
        if (room.playerIds[1] == userId) return 1;
        return -1;
    }

    void completeRoomMatch(Match room, MatchCompletion completion) {
        game.turnTimeService.stopTurnClock(room);
        room.paused = false;
        room.completion = completion;
        room.completedAtMillis = System.currentTimeMillis();
        if (room.mode == Match.Mode.RANKED) {
            room.points[0] = Math.max(0, room.points[0] + completion.pointsDelta0());
            room.points[1] = Math.max(0, room.points[1] + completion.pointsDelta1());
            room.ratings[0] += completion.ratingDelta0();
            room.ratings[1] += completion.ratingDelta1();
        }
        for (int slot = 0; slot < 2; slot++) {
            if (room.disconnectTasks[slot] != null) room.disconnectTasks[slot].cancel(false);
            if (room.mode != Match.Mode.RANKED && room.playerIds[slot] != 0) game.playerRooms.remove(room.playerIds[slot], room.code);
        }
        if (room.mode != Match.Mode.RANKED) game.rooms.remove(room.code, room);
    }
}
