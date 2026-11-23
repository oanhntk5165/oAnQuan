/**
 * Các hàm thuần chuyển sự kiện của một nước đi thành trạng thái bàn cờ trung gian.
 * Hook hoạt ảnh dùng các kết quả này để lần lượt cập nhật giao diện mà không đổi
 * trạng thái trận chính nhận từ backend hoặc bộ luật local.
 */
export const ANIMATION_STEP_DELAY_MS = 250;
export const ANIMATION_END_DELAY_MS = 120;

export function copyBoardForAnimation(source, target) {
  return {
    ...target,
    dan: [...source.dan],
    quan: [...source.quan],
    scores: [...source.scores],
  };
}

export function applyMoveEvent(board, event, player) {
  if (event.type === "PICKUP") {
    board.dan[event.pit] = 0;
  } else if (event.type === "SOW") {
    board.dan[event.pit] += event.value;
  } else if (event.type === "CAPTURE") {
    board.dan[event.pit] = 0;
    board.quan[event.pit] = false;
    board.scores[player] += event.value;
  } else if (event.type === "REFILL") {
    const firstPit = event.value === 0 ? 1 : 7;
    board.scores[event.value] -= 5;
    for (let pit = firstPit; pit < firstPit + 5; pit += 1) board.dan[pit] = 1;
  }
}
