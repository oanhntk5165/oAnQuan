/* Lưu và cập nhật trạng thái bàn chơi, lượt đi và điểm số. */

package com.ltm.oanquan.engine;



public final class GameState {

    public static final int PIT_COUNT = 12;
    public static final int DAN_PER_PIT = 5;
    public static final int QUAN_VALUE = 10;
    public static final int REFILL_COST = 5;

    public enum Outcome { P0_WIN, P1_WIN, DRAW }

    private final int[] dan = new int[PIT_COUNT];
    private final boolean[] quan = new boolean[PIT_COUNT];
    private final int[] scores = new int[2];
    private int turn;
    private boolean over;
    private int forfeitLoser = -1;   

    private GameState() { }

    
    public static GameState initial() {
        return initial(0);
    }

    
    public static GameState initial(int startingPlayer) {
        if (startingPlayer < 0 || startingPlayer > 1) {
            throw new IllegalArgumentException("Người đi trước không hợp lệ");
        }
        GameState s = new GameState();
        for (int i = 0; i < PIT_COUNT; i++) {
            if (isMandarinPit(i)) s.quan[i] = true;
            else s.dan[i] = DAN_PER_PIT;
        }
        s.turn = startingPlayer;
        return s;
    }

    
    public static GameState empty() { return new GameState(); }

    
    public static boolean isMandarinPit(int pit) { return pit == 0 || pit == 6; }

    public static int ownerOf(int pit) {
        if (pit >= 1 && pit <= 5) return 0;
        if (pit >= 7 && pit <= 11) return 1;
        return -1;
    }

    public static int firstPitOf(int player) { return player == 0 ? 1 : 7; }

    public static int next(int pit, int dir) { return Math.floorMod(pit + dir, PIT_COUNT); }

    
    public int seedsAt(int pit)        { return dan[pit]; }
    public boolean hasMandarin(int pit)  { return quan[pit]; }
    public boolean isEmpty(int pit)  { return dan[pit] == 0 && !quan[pit]; }
    public int valueAt(int pit)      { return dan[pit] + (quan[pit] ? QUAN_VALUE : 0); }
    public int score(int player)     { return scores[player]; }
    public int turn()                { return turn; }
    public boolean isOver()          { return over; }

    public void passTurn() {
        if (over) throw new IllegalStateException("Ván đấu đã kết thúc");
        turn = 1 - turn;
    }

    public void forfeit(int loser) {
        if (loser < 0 || loser > 1) throw new IllegalArgumentException("Người chơi không hợp lệ");
        if (over) throw new IllegalStateException("Ván đấu đã kết thúc");
        over = true;
        forfeitLoser = loser;
    }

    
    public int totalValue() {
        int t = scores[0] + scores[1];
        for (int i = 0; i < PIT_COUNT; i++) t += valueAt(i);
        return t;
    }

    public Outcome outcome() {
        if (!over) throw new IllegalStateException("Ván chưa kết thúc");
        if (forfeitLoser == 0) return Outcome.P1_WIN;
        if (forfeitLoser == 1) return Outcome.P0_WIN;
        if (scores[0] > scores[1]) return Outcome.P0_WIN;
        if (scores[1] > scores[0]) return Outcome.P1_WIN;
        return Outcome.DRAW;
    }

    public GameState copy() {
        GameState c = new GameState();
        System.arraycopy(dan, 0, c.dan, 0, PIT_COUNT);
        System.arraycopy(quan, 0, c.quan, 0, PIT_COUNT);
        System.arraycopy(scores, 0, c.scores, 0, 2);
        c.turn = turn;
        c.over = over;
        c.forfeitLoser = forfeitLoser;
        return c;
    }

    
    public GameState withSeeds(int pit, int n)       { dan[pit] = n; return this; }
    public GameState withMandarin(int pit, boolean q)  { quan[pit] = q; return this; }
    public GameState withScore(int player, int s)  { scores[player] = s; return this; }
    public GameState withTurn(int player)          { turn = player; return this; }

    
    int takeSeeds(int pit)           { int n = dan[pit]; dan[pit] = 0; return n; }
    void addSeeds(int pit, int n)    { dan[pit] += n; }
    void addScore(int player, int n) { scores[player] += n; }
    void setTurn(int player)       { turn = player; }

    int capture(int pit) {
        int v = valueAt(pit);
        dan[pit] = 0;
        quan[pit] = false;
        return v;
    }

    boolean mandarinPitsCleared() { return isEmpty(0) && isEmpty(6); }

    
    void finish(int loserByForfeit) {
        for (int p = 0; p < 2; p++) {
            int first = firstPitOf(p);
            for (int i = first; i < first + 5; i++) {
                scores[p] += dan[i];
                dan[i] = 0;
            }
        }
        over = true;
        forfeitLoser = loserByForfeit;
    }

    
    private String cell(int i) {
        return isMandarinPit(i)
                ? "<" + (quan[i] ? "Q" : "-") + String.format("%2d", dan[i]) + ">"
                : "[" + String.format("%3d", dan[i]) + "]";
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Điểm: P0=%d  P1=%d  | Lượt: P%d%s%n",
                scores[0], scores[1], turn, over ? " (ĐÃ KẾT THÚC)" : ""));
        sb.append("     ");
        for (int i = 11; i >= 7; i--) sb.append(String.format("  %d%s ", i, i >= 10 ? "" : " "));
        sb.append('\n').append("     ");
        for (int i = 11; i >= 7; i--) sb.append(cell(i));
        sb.append('\n').append(cell(0)).append(" ".repeat(25)).append(cell(6)).append('\n');
        sb.append("     ");
        for (int i = 1; i <= 5; i++) sb.append(cell(i));
        sb.append('\n').append("     ");
        for (int i = 1; i <= 5; i++) sb.append(String.format("  %d   ", i));
        sb.append('\n');
        return sb.toString();
    }
}
