# Ô Ăn Quan

Ứng dụng chơi Ô Ăn Quan trực tuyến và tại chỗ, gồm giao diện React, backend Spring Boot, MySQL và hai loại kết nối: WebSocket dành cho web và TCP JSON Lines dành cho client dòng lệnh.

## Công nghệ

- Frontend: React 18, Vite 8
- Backend: Java 17, Spring Boot 3.4.5
- Cơ sở dữ liệu: MySQL 8 và JDBC
- Giao thức: WebSocket bằng Spring và TCP JSON Lines
- Tài liệu API: các action JSON được định tuyến qua `ClientHandler`

## Cấu trúc dự án

```text
oAnQuan/
├── backend/
│   ├── database/
│   │   ├── schema.sql             # Tạo/cập nhật database và các bảng
│   ├── src/main/java/com/ltm/oanquan/
│   │   ├── common/                # Lỗi nghiệp vụ và băm mật khẩu
│   │   ├── dao/                   # JDBC/MySQL
│   │   ├── engine/                # Trạng thái bàn cờ và luật chơi
│   │   ├── game/service/          # Serialize, lưu kết quả trận
│   │   ├── model/                 # Đối tượng người dùng, trận và tin nhắn
│   │   ├── ranking/               # Elo, cấp độ và thống kê ranking
│   │   ├── server/                # Xác thực, matchmaking, GameService và transport
│   │   └── OAnQuanApplication.java
│   ├── src/test/java/com/ltm/oanquan/
│   ├── pom.xml
│   └── mvnw.cmd                   # Maven Wrapper cho Windows
└── frontend/
    ├── public/                    # Ảnh, favicon và tài nguyên tĩnh
    ├── src/
    │   ├── app/                   # App chính và các trang
    │   ├── config/                # Cấu hình WebSocket
    │   ├── features/              # Auth, lobby, chat và màn hình game
    │   ├── shared/                # Thành phần dùng chung
    │   ├── styles/                # CSS chia theo màn hình
    │   └── websocket/             # Kết nối và action WebSocket
    ├── index.html
    └── package.json
```

### Vai trò các nhóm backend

- `common`: định nghĩa lỗi nghiệp vụ và thuật toán băm mật khẩu PBKDF2.
- `dao`: mở kết nối và truy vấn MySQL cho tài khoản, trận đấu, nước đi và chat.
- `engine`: chứa `GameState`, `Rules`, `Move` và logic rải dân, ăn quan/dân, kết thúc trận.
- `game/service`: chuyển trạng thái engine thành JSON và lưu kết quả, rating, điểm.
- `ranking`: tính Elo, thay đổi rating/điểm và cấp/bậc người chơi.
- `server`: điều phối giao thức, session, lobby, matchmaking, trận đấu, chat và kết nối TCP/WebSocket.

### Vai trò các nhóm frontend

- `app/App.jsx`: điều phối xác thực, điều hướng trang, chế độ local và màn hình game.
- `app/pages`: trang hướng dẫn, lịch sử, bảng xếp hạng và hồ sơ.
- `features/auth`: giao diện đăng ký/đăng nhập.
- `features/Lobby.jsx`: chọn chế độ chơi, phòng và ghép trận.
- `features/game`: bàn cờ, dialog kết quả, animation, timer và logic cục bộ.
- `features/CommunityChat.jsx`: lịch sử, gửi và nhận chat cộng đồng.
- `websocket/useGameClient.js`: duy trì WebSocket, session, queue và state trận.
- `styles`: giao diện chia theo theme, lobby, game, profile, chat và responsive.

## Yêu cầu

- JDK 17 trở lên
- MySQL 8 trở lên
- Node.js và npm
- Maven được tải tự động lần đầu qua Maven Wrapper

Kiểm tra nhanh:

```powershell
java -version
mysql --version
node --version
npm --version
```

## Chuẩn bị MySQL

### 1. Tạo hoặc nâng cấp database

Chạy file schema bằng MySQL Workbench hoặc terminal:

```powershell
cmd /c "mysql -u root -p < backend\database\schema.sql"
```

File `schema.sql` tạo database `oanquan` và các bảng:

| Bảng | Chức năng |
|---|---|
| `users` | Tài khoản, điểm, rating và thời điểm tạo |
| `community_messages` | Tin nhắn chat cộng đồng |
| `matches` | Thông tin/trạng thái kết thúc của trận |
| `match_moves` | Mỗi nước đi, bỏ lượt hoặc timeout và trạng thái bàn sau nước |
| `schema_metadata` | Thông tin phiên bản/schema |

Schema còn kiểm tra và bổ sung các cột/cột enum cần thiết cho database cũ. Nên sao lưu database trước khi chạy trên dữ liệu thật.

### 2. Cấu hình tài khoản backend

Có thể dùng tài khoản MySQL đang có. Nếu muốn tài khoản riêng, ví dụ:

```sql
CREATE USER IF NOT EXISTS 'oanquan_app'@'localhost'
IDENTIFIED BY 'mat_khau_moi';
GRANT ALL PRIVILEGES ON oanquan.* TO 'oanquan_app'@'localhost';
FLUSH PRIVILEGES;
```

Backend đọc cấu hình theo thứ tự:

1. `application.properties` trong classpath
2. `backend/src/main/resources/application.properties` nếu file đó tồn tại
3. Ba biến môi trường ghi đè: `OANQUAN_DB_URL`, `OANQUAN_DB_USER`, `OANQUAN_DB_PASSWORD`

Không commit mật khẩu vào repository. Trên Windows PowerShell:

```powershell
cd d:\HaiThanh\oAnQuan\oAnQuan\backend

$env:OANQUAN_DB_URL="jdbc:mysql://localhost:3306/oanquan?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:OANQUAN_DB_USER="oanquan_app"
$env:OANQUAN_DB_PASSWORD="mat_khau_moi"
```

Để dùng tài khoản MySQL hiện tại, thay `OANQUAN_DB_USER` bằng tài khoản thực tế và `OANQUAN_DB_PASSWORD` bằng mật khẩu đang dùng. Tài khoản cần quyền tạo bảng chat cộng đồng khi tính năng này được truy cập lần đầu.

## Chạy backend

```powershell
cd d:\HaiThanh\oAnQuan\oAnQuan\backend
.\mvnw.cmd spring-boot:run
```

Backend mặc định mở:

| Dịch vụ | Cổng mặc định | Cấu hình |
|---|---:|---|
| WebSocket/Spring | 8080 | `SERVER_PORT` |
| TCP JSON Lines | 5050 | `oanquan.tcp.port` hoặc `OANQUAN_TCP_PORT` |

Ví dụ thay cổng khi khởi động:

```powershell
$env:SERVER_PORT="8081"
$env:OANQUAN_TCP_PORT="5051"
.\mvnw.cmd spring-boot:run
```

Hai tham số thời gian dùng giá trị `oanquan.*`:

```text
oanquan.time-ms=20000
oanquan.reconnect-grace-ms=45000
```

Có thể truyền qua đối số chương trình:

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.arguments="--oanquan.time-ms=30000 --oanquan.reconnect-grace-ms=60000"
```

Giữ cửa sổ backend mở. Khởi động lại backend sẽ xóa session/token, phòng chờ và trận đang chạy trong bộ nhớ.

## Chạy frontend

Mở terminal khác:

```powershell
cd d:\HaiThanh\oAnQuan\oAnQuan\frontend
npm install
npm run dev
```

Mở URL do Vite hiển thị, thường là `http://localhost:5173`.

Frontend mặc định tạo URL:

```text
ws://<hostname hiện tại>:8080
```

Hoặc dùng `wss://` khi trang đang chạy qua HTTPS. Muốn trỏ tới backend cố định, tạo `.env.local`:

```text
VITE_WS_URL=ws://localhost:8080
```

Khởi động lại Vite sau khi đổi file môi trường.

## Chú thích giao diện: đọc lần một là hiểu luồng

Giao diện React được ghép tại `frontend/src/app/App.jsx`. Khi đọc mã giao diện, có thể theo sáu khu vực chính sau:

### 1. Màn hình đăng nhập và đăng ký

- `frontend/src/features/auth/AuthScreen.jsx` là form đầu tiên người dùng nhìn thấy khi chưa đăng nhập.
- `formMode` quyết định form đang ở chế độ `login` hoặc `register`.
- Hai ô nhập liệu tương ứng tên người chơi và mật khẩu; nút có icon mắt bật/tắt hiển thị mật khẩu.
- Khi WebSocket chưa kết nối, form bị vô hiệu hóa để tránh gửi yêu cầu không có máy chủ nhận.
- `onAuthenticate` thực hiện đăng ký hoặc đăng nhập thông qua `useGameClient`.
- Sau khi đăng ký thành công, form tự chuyển từ đăng ký sang đăng nhập.

### 2. Thanh menu và điều hướng

- Sau khi đăng nhập, `App.jsx` hiển thị thanh menu ở `AppChrome.jsx`.
- Người dùng chuyển giữa Trang chủ, Hồ sơ, Lịch sử, Bảng xếp hạng và Hướng dẫn bằng `activePage`.
- `signOut()` gọi đăng xuất server và đưa người dùng về màn hình đăng nhập.
- `hasActiveGame` là trạng thái kết hợp giữa trận mạng và trận tại máy:
  - Nếu `true`, giao diện hiển thị bàn cờ thay cho menu.
  - Nếu `false`, giao diện hiển thị Lobby hoặc trang nội dung tương ứng.

### 3. Sảnh chọn chế độ

- `frontend/src/features/Lobby.jsx` chứa ba lựa chọn: Chơi với máy, Chơi 2 người và Đấu hạng.
- `selected` lưu chế độ người dùng vừa chọn; nút “Chơi ngay” đọc giá trị này để gọi hành động phù hợp.
- Chế độ máy: gửi action `create_bot` để server tạo trận luyện với bot.
- Chế độ hai người: mở form nhập tên hai người và chọn người đi trước. Trận này được chạy cục bộ bởi `features/game/logic/localGame.js`, không gửi trận lên server.
- Chế độ đấu hạng: mở popup online. Card bên trái hiển thị hồ sơ hiện tại; card bên phải có tìm đối thủ, tạo phòng và nhập mã phòng.
- Khi tìm đối thủ, frontend có bộ đếm 30 giây; hết thời gian sẽ gửi `cancel_matchmaking`.
- Mã phòng có thời gian chờ 60 giây. Khi hết giờ, frontend đóng popup phòng chờ và quay lại sảnh.

### 4. Bàn cờ và điều khiển ván đấu

- `frontend/src/features/game/components/GameScreen.jsx` là màn hình tổng, ghép header, người chơi, bàn cờ, ô quan, ô dân và popup.
- `GameBoard.jsx` chịu trách nhiệm render từng ô và số dân.
- `playerSlot` xác định người dùng đang ở phía nào của bàn:
  - Trận bot: người chơi là slot 0.
  - Trận local: slot có thể đổi theo lượt hiển thị.
  - Trận mạng: slot được suy ra bằng tên người đăng nhập trong `board.playerNames`.
- `topPits` và `bottomPits` xác định các ô dân hiển thị ở hàng trên/hàng dưới.
- `sendMove` gửi `position` và `direction` bằng action `move`.
- `gameStatus` quyết định nhãn trạng thái như “Lượt của bạn”, “Đối thủ đang đi”, “Máy đang rải quân” hoặc “Ván đấu đã kết thúc”.
- Các hook trong `features/game/hooks/` chia riêng timer, animation, tương tác ô và điều khiển bot để component chính không xử lý mọi logic cùng lúc.
- Nút thoát, tạm dừng, hướng dẫn và xác nhận đầu hàng là dialog; khi mở dialog, phần bàn cờ cần dừng thời gian để người dùng không bị mất lượt ngoài ý muốn.

### 5. Trang kết quả và đặt lại trận

- `MatchResult.jsx` hiển thị thắng/thua/hòa và thống kê sau trận.
- Với bot, nút chơi lại gọi `create_bot` để tạo ván mới.
- Với local, nút chơi lại khởi tạo state local mới với cùng tên người chơi và chuỗi điểm.
- Với trận mạng, `rematch` gửi action `rematch`; người chơi còn lại có thể nhận lời mời đặt lại trận.
- Nút thoát gọi `exit_match` và đưa người dùng về lobby.

### 6. Chat cộng đồng

- `frontend/src/features/CommunityChat.jsx` chỉ hiện ngoài trận và ngoài bảng thiết lập lobby.
- Nút `Chat cộng đồng` là launcher. Khi mở, giao diện tải `community_history`.
- `unread` bật nếu có tin nhắn mới trong khi cửa sổ chat đang đóng hoặc đang xem trang khác.
- Khi cuộn lên đầu, `loadOlder()` gửi `before` bằng ID tin đầu tiên để tải trang tin cũ hơn.
- `send()` kiểm tra tin không rỗng, không quá 500 ký tự và kiểm tra trạng thái kết nối trước khi gọi `community_send`.
- Tin mới được gộp theo ID để tránh hiển thị trùng khi vừa nhận event vừa tải lịch sử.

### 7. Kết nối WebSocket và state giao diện

- `frontend/src/config/config.js` chọn `VITE_WS_URL`; nếu không đặt, tự tạo URL theo hostname trang hiện tại và cổng `8080`.
- `frontend/src/websocket/useGameClient.js` là cầu nối duy nhất giữa giao diện và backend.
- Các action từ UI thường đi qua `game.act(action, fields)`; hàm này gắn token, gửi JSON và chờ kết quả đồng bộ.
- Server có thể phát event bất đồng bộ như `state`, `match_started`, `community_message`, `room_waiting` và `player_disconnected`.
- Khi socket mất kết nối, `connectionIssue` được hiển thị ở form đăng nhập hoặc popup tương ứng; frontend tự thử kết nối lại.
- Sau reconnect, frontend khôi phục session/token rồi gửi `profile` và `reconnect` nếu đang có mã trận.

### 8. CSS và kích thước màn hình

- `main.jsx` import từng nhóm CSS trong `frontend/src/styles/` thay vì dùng một file CSS lớn.
- Nhóm CSS gợi ý tên component:
  - `theme.css`: màu, biến chung, reset và khung app.
  - `auth.css`, `profile.css`, `lobby.css`, `game.css`, `play.css`: từng màn hình.
  - `community-chat.css`: cửa sổ chat cộng đồng.
  - `ingame-dialogs.css`, `results.css`: popup và kết quả trận.
  - `local-setup.css`: form chơi hai người cùng máy.
  - `responsive.css`: bố cục khi đổi kích thước/cỡ điện thoại.

## Build và kiểm thử

Backend:

```powershell
cd d:\HaiThanh\oAnQuan\oAnQuan\backend
.\mvnw.cmd test
.\mvnw.cmd package
java -jar target\oanquan-1.0.jar
```

Frontend:

```powershell
cd d:\HaiThanh\oAnQuan\oAnQuan\frontend
npm run build
npm run preview
```

## Luồng xác thực

1. Người dùng mở frontend; `useGameClient` kết nối WebSocket và gửi action.
2. `register` kiểm tra tên 3–20 ký tự và mật khẩu 6–64 ký tự.
3. `login` xác thực mật khẩu, tạo token nằm trong bộ nhớ backend và trả hồ sơ.
4. Token được frontend lưu trong `sessionStorage` để tự khôi phục sau reload.
5. `logout` thu hồi session kết nối; frontend xóa session cục bộ.

Các action: `register`, `login`, `profile`, `logout`, `online_count`.

## Luồng hồ sơ và thống kê

- `profile`: thông tin người dùng, điểm, rating, cấp và tier.
- `match_stats`: tổng kết tỷ lệ/thống kê theo chế độ.
- `history`: danh sách trận đã kết thúc.
- `match_detail`: metadata trận, nước đi và trạng thái sau mỗi nước; chỉ chủ thể tham gia mới xem được.
- `leaderboard`: bảng xếp hạng theo rating/điểm.

Các action được gọi trên trang Hồ sơ, Lịch sử và Bảng xếp hạng.

## Luồng chọn chế độ

### Chơi hai người cùng máy

1. Lobby gọi màn hình chọn tên và người bắt đầu.
2. `localGame.js` tạo `GameState` hoàn toàn ở frontend.
3. Nước đi, bỏ lượt, timeout và kết quả được xử lý cục bộ.
4. Không tạo tài khoản, không lưu trận database và không gửi action mạng.

### Chơi với bot

1. Gửi `create_bot` với `goFirst` chỉ định lượt đi.
2. Backend tạo trận bot và gửi event `match_started`/`state`.
3. Frontend gửi `move` hoặc `pass` như trận mạng.
4. Backend bot thực hiện nước đi tự động sau một khoảng delay.
5. `pause_bot` và `resume_bot` tạm dừng/tiếp tục trận bot.

### Phòng bạn bè

1. Gửi `create_room` để nhận mã phòng 6 ký tự.
2. Người khác gửi `join_room` kèm mã.
3. Chủ phòng gửi `start_room` để bắt đầu.
4. Có thể xem danh sách phòng bằng `list_rooms` và hủy bằng `cancel_room`.

### Ghép trận xếp hạng

1. Gửi `find_match` để vào hàng đợi.
2. `cancel_matchmaking` bỏ hàng đợi.
3. Backend ghép hai người, tạo trận và phát `match_found`/`match_started`.
4. Kết thúc trận cập nhật điểm Elo và điểm tích lũy.

## Luồng thực hiện nước đi

Yêu cầu `move` gồm:

```json
{"action":"move","position":1,"direction":1,"token":"..."}
```

- `position`: chỉ số ô 0–11.
- `direction`: `1` để rải thuận chiều, `-1` để rải ngược chiều.
- `token`: cần khi kết nối mới muốn xác thực bằng token thay vì session trên socket.

Backend kiểm tra:

1. Người gọi có phải người đang đến lượt hay không.
2. Ô rải có thuộc bên người chơi hay không.
3. Luật rải dân, ăn dân/quan và chuyển lượt.
4. Bàn sau nước đi, điểm, người thắng và kết thúc trận nếu có.

Sau mỗi trạng thái quan trọng, backend phát event `state` tới cả hai người chơi.

## Bỏ lượt và timeout

- `pass`: người chủ động bỏ lượt. Backend tự chọn một nước hợp lệ.
- Lần chủ động bỏ lượt thứ hai sẽ xử thua với lý do `PASS_LIMIT`.
- Timeout tự thực hiện nước hợp lệ và không được tính là bỏ lượt chủ động.
- `resign`: đầu hàng và kết thúc trận ngay.
- `exit_match`: thoát trận đã kết thúc hoặc giao diện kết quả.

Các lý do kết thúc gồm `NORMAL`, `TIMEOUT`, `RESIGN`, `DISCONNECT` và `PASS_LIMIT`.

## Luồng reconnect

1. Kết nối socket ngắt làm backend đánh dấu người chơi mất kết nối.
2. Đồng hồ trận tạm dừng trong grace period mặc định 45 giây.
3. Backend phát `player_disconnected` cho trận còn lại.
4. Khi socket kết nối lại, frontend đăng nhập lại bằng session/token rồi gửi:

```json
{"action":"reconnect","code":"MA_TRAN","token":"..."}
```

5. Backend gắn client vào trận cũ và phát lại `state`, đồng hồ tiếp tục.
6. Hết grace period mà chưa reconnect: xử thua do ngắt kết nối.

## Luồng chat cộng đồng

- `community_history`: tải tối đa 50 tin cũ–mới. Có thể truyền `before` để tải trang tin cũ hơn.
- `community_send`: lưu tin vào MySQL và phát `community_message` tới kết nối đã đăng nhập.
- Mỗi tài khoản tối đa một tin mỗi giây ở một tiến trình backend.
- Giao diện chat cộng đồng chỉ hiển thị ngoài trận và các trang menu; không xuất hiện trong trận bot/trực tuyến/cùng máy.

## Giao thức tổng quát

Mỗi frame WebSocket hoặc mỗi dòng TCP là một JSON object.

Thành công:

```json
{"type":"ok","data":{"status":"..."}}
```

Lỗi:

```json
{"type":"error","message":"Thông báo lỗi"}
```

Sự kiện:

```json
{"type":"event","event":"state","data":{}}
```

### Nhóm action chính

| Nhóm | Action |
|---|---|
| Tài khoản | `register`, `login`, `profile`, `logout`, `online_count` |
| Hồ sơ/trận | `leaderboard`, `history`, `match_stats`, `match_detail` |
| Phòng | `create_room`, `join_room`, `start_room`, `list_rooms`, `cancel_room` |
| Ghép trận | `find_match`, `cancel_matchmaking` |
| Bot | `create_bot`, `pause_bot`, `resume_bot` |
| Trận đấu | `move`, `pass`, `resign`, `rematch`, `exit_match`, `state`, `reconnect` |
| Chat cộng đồng | `community_send`, `community_history` |

Các event frontend thường xử lý gồm `state`, `match_started`, `match_found`, `match_ended`, `room_waiting`, `room_player_joined`, `room_expired`, `player_disconnected`, `player_reconnected`, `rematch_requested` và `community_message`.

### Ví dụ TCP

Kết nối tới `localhost:5050`, gửi từng dòng JSON:

```json
{"action":"register","username":"player1","password":"password123"}
{"action":"login","username":"player1","password":"password123"}
{"action":"find_match","token":"TOKEN"}
```

## Lỗi thường gặp

- **Access denied cho user MySQL:** kiểm tra `OANQUAN_DB_USER`, `OANQUAN_DB_PASSWORD` và quyền trên database `oanquan`.
- **Communications link failure:** đảm bảo MySQL đang chạy, URL đúng host/cổng và tài khoản cho phép kết nối local.
- **Unknown database/Table:** chạy lại `backend/database/schema.sql` và kiểm tra database đang cấu hình.
- **Không thể bind cổng:** đổi `SERVER_PORT` hoặc `OANQUAN_TCP_PORT` khi cổng 8080/5050 đang được ứng dụng khác dùng.
- **Frontend không kết nối được:** kiểm tra backend đã chạy, `VITE_WS_URL` đúng và firewall cho phép cổng WebSocket.
- **Không gửi được chat cộng đồng:** kiểm tra tài khoản backend có quyền `CREATE TABLE` và bảng `users` đã được tạo.
- **Session/token mất:** khởi động lại backend sẽ xóa session trong bộ nhớ; đăng nhập lại từ frontend.

## Sự kiện trận đấu và chat

Sự kiện chính gồm `room_waiting`, `matchmaking_queued`, `match_found`, `match_started`, `state`, `chat`, `player_disconnected`, `player_reconnected` và `match_ended`. Payload `state` có bàn 12 ô (`dan`, `quan`), điểm, người đến lượt, thời gian còn lại, số lần bỏ lượt, mã trận và kết quả nếu đã kết thúc. `match_detail` trả metadata cùng danh sách nước đi và trạng thái bàn sau mỗi nước.

### Chat cộng đồng

Chat dùng cùng kết nối WebSocket của ứng dụng, độc lập với chat trong trận.

- `community_history`: yêu cầu đăng nhập; trả `messages` (tối đa 50 tin cũ đến mới), `hasMore`. Truyền `before` bằng ID đầu trang để lấy trang cũ hơn.
- `community_send`: yêu cầu đăng nhập; nhận `content`, trả tin đã lưu. Server tự lấy ID/tên người gửi từ phiên đăng nhập.
- Sự kiện `community_message`: phát đến các kết nối đã đăng nhập sau khi ghi MySQL thành công. Các ID tin nhắn được truyền dưới dạng chuỗi để không mất độ chính xác trong JavaScript.
- Nội dung không được rỗng, tối đa 500 đơn vị UTF-16 (cùng cách đếm `maxLength` trên frontend); mỗi tài khoản gửi tối đa 1 tin/giây, kể cả mở nhiều kết nối trên cùng backend.

DAO tạo bảng `community_messages` khi chat được truy cập lần đầu, vì vậy tài khoản MySQL cần quyền tạo bảng. Bảng `users` phải được tạo trước. `username` lưu tên người gửi tại thời điểm gửi tin.

Thời gian lưu dưới dạng Unix milliseconds và truyền ISO UTC. Giao diện hiển thị giờ địa phương. Lịch sử chưa có cơ chế tự xóa; giới hạn tần suất hiện nằm trong bộ nhớ của một tiến trình backend và đặt lại khi khởi động lại.

Sau khi cập nhật mã, khởi động lại backend và frontend. Kiểm tra với hai tài khoản: gửi tin, đóng/mở chat, tải lại trang, ngắt/kết nối lại mạng và cuộn lên qua 50 tin. Chat cộng đồng không xuất hiện trong trận bot, hai người hoặc đấu hạng, cũng như khi đang mở bảng thiết lập chế độ chơi.

## Ghi chú triển khai

- Phòng, token và trận đang chạy chỉ lưu trong bộ nhớ; khởi động lại server sẽ kết thúc các phiên này. Lịch sử trận đã hoàn tất vẫn lưu trong MySQL.
- Ghép trận hiện ghép hai người đang chờ theo thứ tự vào hàng; rating dùng để cập nhật kết quả và xếp hạng, chưa giới hạn khoảng rating khi ghép.
- Số người trực tuyến đếm tài khoản đã đăng nhập có kết nối TCP/WebSocket đang mở; nhiều kết nối của cùng tài khoản chỉ tính một người.
- Chỉ người tham gia trận xem được chi tiết và chat của trận đó.
- TCP và WebSocket không tự mã hóa dữ liệu; chỉ triển khai qua mạng tin cậy hoặc đặt sau lớp TLS khi truy cập qua Internet.
- Backend cung cấp WebSocket qua Spring Boot cho frontend React; TCP JSON Lines vẫn được giữ cho client cũ.
