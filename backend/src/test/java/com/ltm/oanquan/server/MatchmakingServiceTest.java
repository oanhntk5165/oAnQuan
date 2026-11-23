package com.ltm.oanquan.server;

import com.ltm.oanquan.model.Users;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Kiểm tra chọn đối thủ theo bậc/rating và xóa người chơi khỏi hàng chờ. */
class MatchmakingServiceTest {

    @Test
    void selectsClosestRatingWithinTheSameRankTier() {
        MatchmakingService matchmaking = new MatchmakingService(new Object());
        Users far = new Users(1L, "far", null, 0, 1100);
        Users nearest = new Users(2L, "nearest", null, 0, 1020);
        Users differentTier = new Users(3L, "different-tier", null, 100, 900);
        Users seeking = new Users(4L, "seeking", null, 0, 1000);
        matchmaking.enqueue(far, null);
        matchmaking.enqueue(nearest, null);
        matchmaking.enqueue(differentTier, null);

        MatchmakingService.QueueEntry selected =
                matchmaking.takeClosest(seeking, ignored -> false);

        assertEquals(nearest.getId(), selected.user().getId());
        assertFalse(matchmaking.isQueued(nearest.getId()));
        assertEquals(far.getId(),
                matchmaking.takeClosest(seeking, ignored -> false).user().getId());
        assertNull(matchmaking.takeClosest(seeking, ignored -> false));
        Users seekingDifferentTier = new Users(5L, "seeking-different-tier", null, 100, 950);
        assertEquals(differentTier.getId(),
                matchmaking.takeClosest(seekingDifferentTier, ignored -> false).user().getId());
    }

    @Test
    void removesQueuedPlayerWhenTheirConnectionCloses() {
        MatchmakingService matchmaking = new MatchmakingService(new Object());
        Users queued = new Users(7L, "queued", null, 0, 1000);
        matchmaking.enqueue(queued, null);

        matchmaking.remove(queued.getId());

        assertFalse(matchmaking.isQueued(queued.getId()));
        assertNull(matchmaking.takeClosest(
                new Users(8L, "seeking", null, 0, 1000), ignored -> false));
    }
}
