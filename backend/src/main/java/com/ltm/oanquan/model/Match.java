package com.ltm.oanquan.model;

import com.ltm.oanquan.engine.GameState;
import com.ltm.oanquan.game.service.MatchCompletion;
import com.ltm.oanquan.server.ClientHandler;
import java.sql.Timestamp;
import java.util.concurrent.ScheduledFuture;

/**
 * Đại diện cho trận đấu ở hai thời điểm: đang diễn ra và đã được đọc từ lịch sử.
 * Các trường runtime thay đổi theo lượt, đồng hồ và kết nối; các trường lịch sử là
 * bản chụp bất biến được DAO tạo từ hàng trong bảng {@code matches}.
 */
public class Match {
    public enum Mode { ROOM, RANDOM, BOT, FRIENDS, RANKED }
    // Các trường lịch sử bất biến; MatchDao gán chúng khi đọc trận từ database.
    private final long id;
    private final long player1Id;
    private final Long player2Id;
    private final String storedMode;
    private final int storedTimeControlMs;
    private final Integer score1;
    private final Integer score2;
    private final Integer timeUsed1Ms;
    private final Integer timeUsed2Ms;
    private final String result;
    private final String endReason;
    private final int ratingChange1;
    private final int ratingChange2;
    private final int pointsChange1;
    private final int pointsChange2;
    private final Timestamp startedAt;
    private final Timestamp endedAt;

    // Các trường của trận đang chạy; server cập nhật chúng theo lượt và kết nối.
    public final String code;
    public final Mode mode;
    public final int timeControlMs;
    public final long createdAtMillis;
    public final long[] playerIds = new long[2];
    public final String[] playerNames = new String[2];
    public final int[] ratings = new int[2];
    public final int[] points = new int[2];
    public final ClientHandler[] connections = new ClientHandler[2];
    public int[] remainingMs = new int[2];
    public int[] usedMs = new int[2];
    public final int[] totalPasses = new int[2];
    public final int[] timeoutCounts = new int[2];
    public final boolean[] disconnected = new boolean[2];
    public final boolean[] rematchVotes = new boolean[2];
    public final boolean[] exited = new boolean[2];
    public final ScheduledFuture<?>[] disconnectTasks = new ScheduledFuture<?>[2];
    public GameState state;
    public long matchId;
    public int moveNo;
    public int consecutivePasses;
    public long turnStartedNanos;
    public boolean paused;
    public boolean turnClockPaused;
    public MatchCompletion completion;
    public long completedAtMillis;
    public ScheduledFuture<?> clockTask;
    public ScheduledFuture<?> roomExpiryTask;

    /** Tạo một trận đang chạy với mã, chế độ và thời gian mỗi lượt. */
    public Match(String code, Mode mode, int timeControlMs) {
        this.id = 0;
        this.player1Id = 0;
        this.player2Id = null;
        this.storedMode = mode.name();
        this.storedTimeControlMs = timeControlMs;
        this.score1 = null;
        this.score2 = null;
        this.timeUsed1Ms = null;
        this.timeUsed2Ms = null;
        this.result = null;
        this.endReason = null;
        this.ratingChange1 = 0;
        this.ratingChange2 = 0;
        this.pointsChange1 = 0;
        this.pointsChange2 = 0;
        this.startedAt = null;
        this.endedAt = null;
        this.code = code;
        this.mode = mode;
        this.timeControlMs = timeControlMs;
        this.createdAtMillis = System.currentTimeMillis();
    }

    /** Tạo bản chụp trận đã lưu để trả lịch sử và chi tiết từ database. */
    public Match(long id, long player1Id, Long player2Id, String mode, int timeControlMs,
                 Integer score1, Integer score2, Integer timeUsed1Ms, Integer timeUsed2Ms,
                 String result, String endReason, int ratingChange1, int ratingChange2,
                 int pointsChange1, int pointsChange2, Timestamp startedAt, Timestamp endedAt) {
        this.id = id;
        this.player1Id = player1Id;
        this.player2Id = player2Id;
        this.storedMode = mode;
        this.storedTimeControlMs = timeControlMs;
        this.score1 = score1;
        this.score2 = score2;
        this.timeUsed1Ms = timeUsed1Ms;
        this.timeUsed2Ms = timeUsed2Ms;
        this.result = result;
        this.endReason = endReason;
        this.ratingChange1 = ratingChange1;
        this.ratingChange2 = ratingChange2;
        this.pointsChange1 = pointsChange1;
        this.pointsChange2 = pointsChange2;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.code = null;
        this.mode = mode == null ? null : Mode.valueOf(mode);
        this.timeControlMs = timeControlMs;
        this.createdAtMillis = startedAt == null ? 0 : startedAt.getTime();
    }

    // Giữ các accessor dạng record để những chỗ gọi MatchDao không phải đổi cách đọc.
    public long id() { return id; }
    public long player1Id() { return player1Id; }
    public Long player2Id() { return player2Id; }
    public String mode() { return storedMode; }
    public int timeControlMs() { return storedTimeControlMs; }
    public Integer score1() { return score1; }
    public Integer score2() { return score2; }
    public Integer timeUsed1Ms() { return timeUsed1Ms; }
    public Integer timeUsed2Ms() { return timeUsed2Ms; }
    public String result() { return result; }
    public String endReason() { return endReason; }
    public int ratingChange1() { return ratingChange1; }
    public int ratingChange2() { return ratingChange2; }
    public int pointsChange1() { return pointsChange1; }
    public int pointsChange2() { return pointsChange2; }
    public Timestamp startedAt() { return startedAt; }
    public Timestamp endedAt() { return endedAt; }
}
