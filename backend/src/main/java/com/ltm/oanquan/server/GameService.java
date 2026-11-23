/**
 * Điểm điều phối các dịch vụ trận phía server. Lớp nối ghép trận, trận đang chạy,
 * bộ đếm lượt và kết nối lại; các thao tác cụ thể được chuyển tới service chuyên trách.
 */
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

/** Lớp mặt tiền chuyển yêu cầu tới service phòng, ghép trận, đồng hồ lượt và kết nối lại. */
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

    Map<String, Object> taoPhong(Users user, ClientHandler client) { return matchService.taoPhong(user, client); }
    Map<String, Object> phongDangCho() { return matchService.phongDangCho(); }
    Map<String, Object> thamGiaPhong(Users user, ClientHandler client, String code) { return matchService.thamGiaPhong(user, client, code); }
    Map<String, Object> batDauPhong(Users user, ClientHandler client, String code) { return matchService.batDauPhong(user, client, code); }
    Map<String, Object> taoTranBot(Users user, ClientHandler client, boolean userGoesFirst) { return matchService.taoTranBot(user, client, userGoesFirst); }
    Map<String, Object> tamDungTranBot(Users user, ClientHandler client) { return matchService.tamDungTranBot(user, client); }
    Map<String, Object> tiepTucTranBot(Users user, ClientHandler client) { return matchService.tiepTucTranBot(user, client); }
    Map<String, Object> timTran(Users user, ClientHandler client) { return matchmakingService.timTran(user, client); }
    Map<String, Object> huyTimTran(Users user) { return matchmakingService.huyTimTran(user); }
    Map<String, Object> diChuyen(Users user, ClientHandler client, int position, int direction) { return matchService.diChuyen(user, client, position, direction); }
    Map<String, Object> boLuot(Users user, ClientHandler client) { return matchService.boLuot(user, client); }
    Map<String, Object> taiDau(Users user, ClientHandler client) { return matchService.taiDau(user, client); }
    Map<String, Object> thoatTran(Users user, ClientHandler client) { return matchService.thoatTran(user, client); }
    Map<String, Object> dauHang(Users user, ClientHandler client) { return matchService.dauHang(user, client); }
    Map<String, Object> trangThai(Users user, ClientHandler client, String code) { return matchService.trangThai(user, client, code); }
    Map<String, Object> ketNoiLai(Users user, ClientHandler client, String code) { return reconnectService.ketNoiLai(user, client, code); }
    Map<String, Object> huyPhong(Users user, String code) { return matchService.huyPhong(user, code); }
    void ngatKetNoi(ClientHandler client) { reconnectService.ngatKetNoi(client); }

    // Giữ các điểm gọi tương thích cho những phần kiểm tra truy cập bằng reflection.
    void batDauDongHo(Match room) { turnTimeService.batDauDongHo(room); }
    void batDauDongHo(Match room, int previousMoveEventCount) { turnTimeService.batDauDongHo(room, previousMoveEventCount); }
    int thoiGianDaDung(Match room, int slot, long now) { return turnTimeService.thoiGianDaDung(room, slot, now); }
    private void xuLyHetGio(Match room, int slot) { turnTimeService.xuLyHetGio(room, slot); }
    private void hetHanKetNoiLai(Match room, int slot) { reconnectService.hetHanKetNoiLai(room, slot); }
    private void hetHanPhongCho(Match room) { reconnectService.hetHanPhongCho(room); }

    @Override
    public void close() { scheduler.shutdownNow(); }



}
