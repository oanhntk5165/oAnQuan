/* Quản lý phòng, người chơi và điều phối các chức năng thi đấu online. */

package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Match;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ltm.oanquan.dao.MatchDao;
import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.game.service.MatchCompletion;
import com.ltm.oanquan.game.service.MatchResultService;
import com.ltm.oanquan.game.service.GameStateSerializer;
import com.ltm.oanquan.model.Users;
import com.ltm.oanquan.ranking.RankingService;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;

final class GameService implements AutoCloseable {
    static final String ROOM_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    static final SecureRandom RANDOM = new SecureRandom();
    static final int RANKED_TIME_CONTROL_MS = 20_000;
    static final int ANIMATION_STEP_DELAY_MS = 250;
    static final int ANIMATION_END_DELAY_MS = 120;
    static final int TURN_NOTICE_DELAY_MS = 2800;

    final MatchDao matchDao;
    final MatchResultService matchResultService;
    final GameStateSerializer gameStateSerializer;
    final int timeControlMs;
    final int disconnectGraceMs;
    final ConcurrentHashMap<String, Match> rooms = new ConcurrentHashMap<>();
    final ConcurrentHashMap<Long, String> playerRooms = new ConcurrentHashMap<>();
    final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    final Object matchmakingLock = new Object();
    final MatchmakingService matchmakingService = new MatchmakingService(matchmakingLock);
    final MatchService matchService;
    final TurnTimeService turnTimeService;
    final ReconnectService reconnectService;

    GameService(MatchDao matchDao, ObjectMapper json, int timeControlMs, int disconnectGraceMs) {
        this.matchDao = matchDao;
        this.matchResultService = new MatchResultService(new RankingService());
        this.gameStateSerializer = new GameStateSerializer(json);
        this.timeControlMs = timeControlMs;
        this.disconnectGraceMs = disconnectGraceMs;
        matchmakingService.attachGameService(this);
        this.matchService = new MatchService(this);
        this.turnTimeService = new TurnTimeService(this);
        this.reconnectService = new ReconnectService(this);
    }

    Map<String, Object> createRoom(Users user, ClientHandler client) { return matchService.createRoom(user, client); }
    Map<String, Object> listWaitingRooms() { return matchService.listWaitingRooms(); }
    Map<String, Object> joinRoom(Users user, ClientHandler client, String code) { return matchService.joinRoom(user, client, code); }
    Map<String, Object> startRoomMatch(Users user, ClientHandler client, String code) { return matchService.startRoomMatch(user, client, code); }
    Map<String, Object> createBotMatch(Users user, ClientHandler client, boolean userGoesFirst) { return matchService.createBotMatch(user, client, userGoesFirst); }
    Map<String, Object> pauseBotMatch(Users user, ClientHandler client) { return matchService.pauseBotMatch(user, client); }
    Map<String, Object> resumeBotMatch(Users user, ClientHandler client) { return matchService.resumeBotMatch(user, client); }
    Map<String, Object> findMatch(Users user, ClientHandler client) { return matchmakingService.findMatch(user, client); }
    Map<String, Object> cancelMatchmaking(Users user) { return matchmakingService.cancelMatchmaking(user); }
    Map<String, Object> playMove(Users user, ClientHandler client, int position, int direction) { return matchService.playMove(user, client, position, direction); }
    Map<String, Object> passTurn(Users user, ClientHandler client) { return matchService.passTurn(user, client); }
    Map<String, Object> requestRematch(Users user, ClientHandler client) { return matchService.requestRematch(user, client); }
    Map<String, Object> exitMatch(Users user, ClientHandler client) { return matchService.exitMatch(user, client); }
    Map<String, Object> resign(Users user, ClientHandler client) { return matchService.resign(user, client); }
    Map<String, Object> requestMatchState(Users user, ClientHandler client, String code) { return matchService.requestMatchState(user, client, code); }
    Map<String, Object> reconnect(Users user, ClientHandler client, String code) { return reconnectService.reconnect(user, client, code); }
    Map<String, Object> cancelRoom(Users user, String code) { return matchService.cancelRoom(user, code); }
    void handleDisconnect(ClientHandler client) { reconnectService.handleDisconnect(client); }

    void startTurnClock(Match room) { turnTimeService.startTurnClock(room); }
    void startTurnClock(Match room, int previousMoveEventCount) { turnTimeService.startTurnClock(room, previousMoveEventCount); }
    int timeUsed(Match room, int slot, long now) { return turnTimeService.timeUsed(room, slot, now); }
    private void handleTimeout(Match room, int slot) { turnTimeService.handleTimeout(room, slot); }
    private void expireReconnectGracePeriod(Match room, int slot) { reconnectService.expireReconnectGracePeriod(room, slot); }
    private void expireWaitingRoom(Match room) { reconnectService.expireWaitingRoom(room); }

    @Override
    public void close() { scheduler.shutdownNow(); }



}
