/* Quản lý hàng chờ và tìm đối thủ cùng bậc hạng có rating phù hợp. */

package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Match;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.model.Users;
import com.ltm.oanquan.ranking.Ranking;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.function.LongPredicate;


final class MatchmakingService {
    private final Object lock;
    private GameService game;
    private final Queue<QueueEntry> rankedQueue = new ArrayDeque<>();
    private final Map<Long, QueueEntry> queuedPlayers = new HashMap<>();

    MatchmakingService(Object lock) { this.lock = lock; }
    void attachGameService(GameService game) { this.game = game; }
    Map<String, Object> findMatch(Users user, ClientHandler client) { return findMatchCore(user, client); }
    Map<String, Object> cancelMatchmaking(Users user) { return cancelMatchmakingCore(user); }



    Map<String, Object> findMatchCore(Users user, ClientHandler client) {
        synchronized (game.matchmakingLock) { 
            game.matchService.ensurePlayerAvailable(user);
            if (isQueued(user.getId())) throw new IllegalStateException("Bạn đang ở hàng chờ ghép trận");
            QueueEntry opponent = takeClosest(user, playerId -> game.playerRooms.get(playerId) != null);
            if (opponent == null) {
                enqueue(user, client);
                emit(client, "matchmaking_queued", Map.of("mode", "RANKED"));
                return Map.of("status", "QUEUED", "mode", "RANKED");
            }
            try {
                String code = game.matchService.generateRoomCode();
                Match room = new Match(code, Match.Mode.RANKED, GameService.RANKED_TIME_CONTROL_MS);
                room.playerIds[0] = opponent.user().getId(); room.playerIds[1] = user.getId();
                room.playerNames[0] = opponent.user().getUsername(); room.playerNames[1] = user.getUsername();
                room.ratings[0] = opponent.user().getRating(); room.ratings[1] = user.getRating();
                room.points[0] = opponent.user().getPoints(); room.points[1] = user.getPoints();
                room.connections[0] = opponent.client(); room.connections[1] = client;
                room.matchId = game.matchDao.createMatchRecord(room.playerIds[0], room.playerIds[1], "RANKED", GameService.RANKED_TIME_CONTROL_MS);
                room.state = com.ltm.oanquan.engine.GameState.initial();
                room.remainingMs[0] = room.timeControlMs;
                room.remainingMs[1] = room.timeControlMs;
                game.rooms.put(code, room); game.playerRooms.put(room.playerIds[0], code); game.playerRooms.put(room.playerIds[1], code);
                synchronized (room) { 
                    game.turnTimeService.startTurnClock(room);
                    game.matchService.broadcastMatchState(room, "match_found");
                }
                return Map.of("status", "MATCHED", "code", code, "matchId", room.matchId);
            } catch (RuntimeException e) { restore(opponent); throw e; }
        }
    }

    Map<String, Object> cancelMatchmakingCore(Users user) {
        synchronized (game.matchmakingLock) {
            return Map.of("status", cancel(user.getId()) ? "CANCELLED" : "NOT_QUEUED");
        }
    }

    boolean isQueued(long playerId) { synchronized (lock) { return queuedPlayers.containsKey(playerId); } }
    QueueEntry takeClosest(Users user, LongPredicate playerHasRoom) { 
        synchronized (lock) {
            QueueEntry opponent = null; long closestRatingGap = Long.MAX_VALUE;
            for (var iterator = rankedQueue.iterator(); iterator.hasNext();) {
                QueueEntry next = iterator.next();
                if (playerHasRoom.test(next.user().getId())) { iterator.remove(); queuedPlayers.remove(next.user().getId(), next); continue; }
                long gap = Math.abs((long) next.user().getRating() - user.getRating());
                if (next.user().getId() != user.getId() && Ranking.tierName(Ranking.tier(next.user().getPoints())).equals(Ranking.tierName(Ranking.tier(user.getPoints()))) && gap < closestRatingGap) { opponent = next; closestRatingGap = gap; }
            }
            if (opponent != null) { rankedQueue.remove(opponent); queuedPlayers.remove(opponent.user().getId(), opponent); }
            return opponent;
        }
    }
    void enqueue(Users user, ClientHandler client) { synchronized (lock) { QueueEntry entry = new QueueEntry(user, client); rankedQueue.add(entry); queuedPlayers.put(user.getId(), entry); } }
    void restore(QueueEntry entry) { synchronized (lock) { rankedQueue.add(entry); queuedPlayers.put(entry.user().getId(), entry); } }
    boolean cancel(long playerId) { synchronized (lock) { QueueEntry entry = queuedPlayers.remove(playerId); if (entry == null) return false; rankedQueue.remove(entry); return true; } }
    void remove(long playerId) { synchronized (lock) { QueueEntry entry = queuedPlayers.remove(playerId); if (entry != null) rankedQueue.remove(entry); } }
    private void emit(ClientHandler client, String event, Object data) { if (client != null) { try { client.sendEvent(event, data); } catch (IllegalStateException e) { System.err.println("Could not notify TCP client: " + e.getMessage()); } } }
    record QueueEntry(Users user, ClientHandler client) { }
}
