/**
 * Bộ luật cho ván chơi local trên cùng thiết bị. Mỗi thao tác nhận trạng thái hiện tại
 * và trả trạng thái mới, không sửa trực tiếp state React; danh sách sự kiện mô tả
 * thứ tự nhặt, rải, ăn hoặc bù quân để giao diện phát hoạt ảnh.
 */
const PIT_COUNT = 12; // tổng số ô trên bàn cờ
const INITIAL_DAN = 5; // ô dân có 5 quân
const QUAN_VALUE = 10; // ô quan có 1 quan = 10 quân
const REFILL_COST = 5; // số sỏi dải khi các ô đân của người chơi hết

// xác định ô tiếp theo khi rải quân
const nextPit = (pit, direction) => (pit + direction + PIT_COUNT) % PIT_COUNT;
// check ô quan
const isQuanPit = (pit) => pit === 0 || pit === 6;
// check ô trống
const isEmpty = (state, pit) => state.dan[pit] === 0 && !state.quan[pit];
// xác định ô đầu tiên thuộc về người chơi
const firstPit = (player) => (player === 0 ? 1 : 7); 

// kết thúc trò chơi
function finish(state, loser = null) {
  // lưu trạng thái trò chơi
  const next = { ...state, dan: [...state.dan], quan: [...state.quan], scores: [...state.scores], gameOver: true };
  // thu lại các quân dân còn lại của mỗi người chơi 
  for (let player = 0; player < 2; player += 1) {
    for (let pit = firstPit(player); pit < firstPit(player) + 5; pit += 1) {
      next.scores[player] += next.dan[pit];
      next.dan[pit] = 0;
    }
  }
  // xác định kết quả 
  next.winner = loser === null
    ? (next.scores[0] === next.scores[1] ? -1 : next.scores[0] > next.scores[1] ? 0 : 1)
    : 1 - loser;
  return next;
}

// chuẩn bị lượt chơi
function prepareTurn(state) {
  // xác định ô đầu tiên của người chơi
  const start = firstPit(state.turn);
  // số quân trong 5 ô dân (còn ít nhất 1 ô có quân thì tiếp tục) 
  if (Array.from({ length: 5 }, (_, i) => state.dan[start + i]).some((count) => count > 0)) return state;
  // kiểm tra điểm số
  if (state.scores[state.turn] < REFILL_COST) return finish(state, state.turn);
  // đủ điểm để rải quân thì trừ 5 điểm để dải quân
  const next = { ...state, dan: [...state.dan], scores: [...state.scores] };
  next.scores[next.turn] -= REFILL_COST;
  // mỗi ô sẽ nhận thêm 1 quân
  for (let pit = start; pit < start + 5; pit += 1) next.dan[pit] = 1;
  next.moveEvents = [...(next.moveEvents ?? []), { type: "REFILL", pit: -1, value: next.turn }];
  return next;
}

// Tạo board local từ tên, người đi trước và tỉ số loạt; trả về trạng thái ván mới.
export function createLocalGame(playerNames, startingPlayer = 0, series = [0, 0, 0]) {
  // khởi tạo số quân dân
  const dan = Array(PIT_COUNT).fill(INITIAL_DAN);
  dan[0] = 0;
  dan[6] = 0;
  return {
    mode: "LOCAL",  
    local: true, // chơi cùng thiết bị
    playerNames, 
    startingPlayer, 
    dan, // mảng lưu số quân trong ô dân
    quan: Array.from({ length: PIT_COUNT }, (_, pit) => isQuanPit(pit)), // mảng xác định ô có quân quan
    scores: [0, 0], 
    turn: startingPlayer, 
    gameOver: false, 
    passCounts: [0, 0], // số lần bỏ lượt
    moveEvents: [], 
    series: [...series],
  };
}

// Nước đi nhận state, vị trí ô và hướng; trả board mới, không sửa state React đầu vào.
export function playLocalMove(state, pit, direction) {
  // kiểm tra nước đi hợp lệ
  if (state.gameOver || 
    ![1, -1].includes(direction)|| 
    pit < firstPit(state.turn) || 
    pit >= firstPit(state.turn) + 5 || 
    state.dan[pit] < 1) 
  return state;
  
  const next = { ...state, dan: [...state.dan], quan: [...state.quan], scores: [...state.scores], passCounts: [...state.passCounts], moveEvents: [] };
  
  // nhặt quân của ô được chọn
  let position = pit;
  let hand = next.dan[position];
  next.dan[position] = 0;
  const moveEvents = [{ type: "PICKUP", pit: position, value: hand }];

  let gained = 0;
  let loops = 0;

  // rải quân
  while (hand > 0 && loops++ < 1000) {
    while (hand > 0) {
      position = nextPit(position, direction);
      next.dan[position] += 1;
      hand -= 1;
      moveEvents.push({ type: "SOW", pit: position, value: 1 });
    }
    // kiểm tra ô nằm sau ô vừa rải quân cuối cùng
    const following = nextPit(position, direction);
    // ô tiếp theo có quân (nhặt và tiếp tục rải)
    if (!isQuanPit(following) && next.dan[following] > 0) {
      position = following;
      hand = next.dan[position];
      next.dan[position] = 0;
      moveEvents.push({ type: "PICKUP", pit: position, value: hand });
      continue;
    }
    // ô tiếp theo là ô quan, có quân thì dừng
    if (isQuanPit(following) && !isEmpty(next, following)) break;
    // ăn quân khi ô tiếp theo là ô trống
    let cursor = following;
    while (isEmpty(next, cursor)) {
      const target = nextPit(cursor, direction);
      if (isEmpty(next, target)) break;
      // tính số quân được ăn
      const captured = next.dan[target] + (next.quan[target] ? QUAN_VALUE : 0);
      // cập nhật điểm và xoá quân trong ô đã ăn
      gained += captured;
      next.dan[target] = 0;
      next.quan[target] = false;

      moveEvents.push({ type: "CAPTURE", pit: target, value: captured });
      
      // khi cả 2 ô quan đều trống thì dừng
      if (isEmpty(next, 0) && isEmpty(next, 6)) break;
      cursor = nextPit(target, direction);
    }
    break;
  }

  // cập nhật điểm số
  if (hand > 0) next.dan[position] += hand;
  next.scores[next.turn] += gained;
  next.moveEvents = moveEvents;

  // nếu 2 ô quan trống thì kết thúc
  if (isEmpty(next, 0) && isEmpty(next, 6)) return finish(next);
  // chuyển lượt cho người chơi còn lại
  next.turn = 1 - next.turn;
  return prepareTurn(next);
}

// Bỏ lượt tăng bộ đếm, chọn nước tự động và kết thúc ván khi lặp lần thứ hai.
export function passLocalTurn(state) {
  if (state.gameOver) return state;
  const next = { ...state, passCounts: [...state.passCounts], moveEvents: [] };
  // đến số lần bỏ lượt
  next.passCounts[state.turn] += 1;
  // nếu bỏ lượt 2 lần trở lên thì thua
  if (next.passCounts[state.turn] >= 2) return finish(next, state.turn);

  const start = firstPit(state.turn);
  // lấy danh sách các ô dân còn quân
  const legalPits = Array.from({ length: 5 }, (_, offset) => start + offset).filter((pit) => next.dan[pit] > 0);
  // nếu không có ô hợp lệ thì kết thúc
  if (!legalPits.length) return finish(next, state.turn);
  // chọn một ô và hướng ngẫu nhiên để đi thay cho người chơi
  const pit = legalPits[Math.floor(Math.random() * legalPits.length)];
  return playLocalMove(next, pit, Math.random() < 0.5 ? -1 : 1);
}

// Hết giờ tự chọn nước hợp lệ; không còn ô có quân thì kết thúc ván.
export function timeoutLocalTurn(state) {
  if (state.gameOver) return state;
  const start = firstPit(state.turn);
  // lấy danh sách cacsoo dân còn quân
  const legalPits = Array.from({ length: 5 }, (_, offset) => start + offset).filter((pit) => state.dan[pit] > 0);
  // nếu ô không hợp lệ thì kết thúc
  if (!legalPits.length) return finish(state, state.turn);
  // chọn ô và hướng đi ngẫu nhiên và tự động thực hiện nước đi
  const pit = legalPits[Math.floor(Math.random() * legalPits.length)];
  const direction = Math.random() < 0.5 ? -1 : 1;
  // Hết giờ thì máy đi thay, nhưng việc đó không xóa số lần người chơi đã bỏ lượt.
  return playLocalMove(state, pit, direction);
}
