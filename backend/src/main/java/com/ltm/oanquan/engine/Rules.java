/* Thực hiện luật chơi Ô ăn quan và kiểm tra nước đi hợp lệ. */

package com.ltm.oanquan.engine;

import java.util.ArrayList;
import java.util.List;


public final class Rules {

    
    private static final int MAX_STEPS = 1000;

    private Rules() { }

    
    public static List<Move> legalMoves(GameState s) {
        List<Move> moves = new ArrayList<>();
        if (s.isOver()) return moves;
        int first = GameState.firstPitOf(s.turn());
        for (int pit = first; pit < first + 5; pit++) {
            if (s.seedsAt(pit) > 0) {
                moves.add(new Move(pit, 1));
                moves.add(new Move(pit, -1));
            }
        }
        return moves;
    }

    
    public static MoveResult play(GameState s, Move move) {
        if (s.isOver()) throw new IllegalStateException("Ván đấu đã kết thúc");
        int player = s.turn();
        int dir = move.dir();
        if (dir != 1 && dir != -1)
            throw new IllegalArgumentException("Hướng phải là +1 hoặc -1");
        if (GameState.ownerOf(move.pit()) != player)
            throw new IllegalArgumentException("Chỉ được chọn ô dân của mình");
        if (s.seedsAt(move.pit()) == 0)
            throw new IllegalArgumentException("Ô được chọn không có quân");

        List<MoveEvent> events = new ArrayList<>();
        int gained = 0;
        int pos = move.pit();
        int hand = s.takeSeeds(pos);
        events.add(MoveEvent.pickup(pos, hand));

        int steps = 0;
        while (steps++ < MAX_STEPS) {
            
            while (hand > 0) {
                pos = GameState.next(pos, dir);
                s.addSeeds(pos, 1);
                hand--;
                events.add(MoveEvent.sow(pos));
            }
            int nxt = GameState.next(pos, dir);

            
            if (!GameState.isMandarinPit(nxt) && s.seedsAt(nxt) > 0) {
                pos = nxt;
                hand = s.takeSeeds(pos);
                events.add(MoveEvent.pickup(pos, hand));
                continue;
            }
            
            if (GameState.isMandarinPit(nxt) && !s.isEmpty(nxt)) break;

            
            int cur = nxt;
            while (s.isEmpty(cur)) {
                int target = GameState.next(cur, dir);
                if (s.isEmpty(target)) break;           
                int value = s.capture(target);
                gained += value;
                events.add(MoveEvent.capture(target, value));
                if (s.mandarinPitsCleared()) break;         
                cur = GameState.next(target, dir);
            }
            break;
        }
        
        if (hand > 0) s.addSeeds(pos, hand);

        s.addScore(player, gained);

        if (s.mandarinPitsCleared()) {
            s.finish(-1);
        } else {
            s.setTurn(1 - player);
            prepareTurn(s, events);
        }
        return new MoveResult(events, gained, s.isOver());
    }

    
    private static void prepareTurn(GameState s, List<MoveEvent> events) {
        int p = s.turn();
        int first = GameState.firstPitOf(p);
        for (int i = first; i < first + 5; i++) {
            if (s.seedsAt(i) > 0) return;
        }
        if (s.score(p) >= GameState.REFILL_COST) {
            s.addScore(p, -GameState.REFILL_COST);
            for (int i = first; i < first + 5; i++) s.addSeeds(i, 1);
            events.add(MoveEvent.refill(p));
        } else {
            s.finish(p);
        }
    }
}
