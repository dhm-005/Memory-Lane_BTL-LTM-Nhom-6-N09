# MODULE SERVER

> Là thành phần trung tâm chịu trách nhiệm quản lý kết nối mạng, duy trì trạng thái trò chơi và lưu trữ dữ liệu. Server mở cổng lắng nghe qua ServerSocket (TCP Socket), giới hạn tối đa 200 kết nối đồng thời thông qua cơ chế Semaphore và cấp phát một luồng ClientHandler riêng biệt cho từng phiên làm việc. Bên trong, hệ thống tổ chức phân tầng rõ ràng từ tiếp nhận và định tuyến gói tin JSON theo từng dòng, xử lý nghiệp vụ trên bộ nhớ (xác thực, điều phối phòng chờ, đồng bộ lượt PvP, tính điểm Solo) cho đến tầng truy xuất cơ sở dữ liệu MySQL thông qua JDBC.

---

## 🎯 MỤC TIÊU

Server chịu trách nhiệm:
- Tiếp nhận yêu cầu từ client
- Xử lý dữ liệu/tính toán
- Trả kết quả cho client

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ |
|------------|-----------|
| Ngôn ngữ | Java |
| Framework | Java Core |
| Database | MySQL |

---

## 🚀 HƯỚNG DẪN CHẠY

### Cài đặt
Từ thư mục `source/server`, sao chép file mẫu và điền thông tin kết nối:

```bat
copy src\main\resources\db.properties.example src\main\resources\db.properties
```

### Khởi động server
Khởi động MySQL trước, sau đó chạy từ thư mục `source/server`.

Trên Windows:

```bat
run-server.bat
```

Script dùng JAR nếu đã có; nếu chưa, nó chạy ứng dụng bằng Maven. Chạy trực tiếp bằng Maven:

```bash
mvn compile exec:java -Dexec.mainClass=com.cardgame.server.MainServer
```

Đóng gói JAR:

```bash
mvn package
```

Server chạy tại địa chỉ '127.0.0.1:5000', lắng nghe TCP trên cổng `5000` theo mặc định.

---

## 🔗 GIAO TIẾP
Client và Server giao tiếp qua **TCP Socket**, mỗi thông điệp là một chuỗi **JSON Object** trên một dòng độc lập (kết thúc bằng `\n`). Trường `type` xác định loại hành động/sự kiện.

| Nhóm chức năng | Message `type` (Client → Server) | Message `type` (Server → Client) |
|----------------|--------------------------------|---------------------------------|
| Tài khoản | `REGISTER`, `LOGIN`, `CHANGE_PASSWORD`, `LOGOUT` | `LOGIN_OK`, `PASSWORD_CHANGED`, `LOGOUT_OK`, `SESSION_REPLACED`, `ERROR` |
| Phòng chờ | `LIST_ROOMS`, `CREATE_ROOM`, `JOIN_ROOM`, `READY`, `UNREADY`, `LEAVE_ROOM` | `ROOMS`, `LOBBY_UPDATE`, `ROOM_JOINED`, `ROOM_STATE`, `ROOM_CANCELLED`, `ROOM_LEFT` |
| Chuẩn bị trận PvP | `RPS_CHOICE`, `CHOOSE_ORDER`, `BUY_SELECTION`, `BUY_CONFIRM` | `RPS_START`, `RPS_WAIT`, `RPS_TIE`, `RPS_RESULT`, `ORDER_SELECTED`, `CARD_OFFERS`, `BUY_CONFIRMED`, `COINS_UPDATED`, `GAME_START`, `PRIVATE_CARDS` |
| Trong trận PvP | `FLIP`, `USE_CARD`, `SKIP_CARD`, `SHIELD_RESPONSE`, `LEAVE_MATCH` | `CARD_FLIP`, `ROUND_RESULT`, `BOARD_RESET`, `TURN_CHANGED`, `CARD_PROMPT`, `CARD_USED`, `CARD_EFFECT`, `SHIELD_PROMPT`, `SHIELD_BLOCKED`, `PRIVATE_REVEAL`, `CARD_FAILED`, `BONUS_ATTEMPT`, `LUCKY_PAIR`, `BOARD_SHUFFLED`, `TURN_SKIPPED`, `TURN_TIMEOUT`, `GAME_OVER`, `MATCH_CANCELLED` |
| Chơi đơn (Solo) | `SOLO_START`, `SOLO_BEST`, `SOLO_LEVEL_COMPLETE` | `SOLO_BEST`, `SOLO_LEVEL_OK`, `SOLO_REWARD_OK`, `SOLO_LEADERBOARD`, `ERROR` |
| Thống kê và dữ liệu | `HISTORY`, `LEADERBOARD`, `SOLO_LEADERBOARD`, `CARD_COLLECTION` | `HISTORY`, `LEADERBOARD`, `SOLO_LEADERBOARD`, `CARD_COLLECTION`, `ERROR` |

---

## 📦 CẤU TRÚC
```text
src/main/java/com/cardgame/server/
├── MainServer.java  # Khởi tạo cấu hình DB, dữ liệu thẻ và TCP server
├── config/          # Cấu hình JDBC/MySQL
├── model/           # User, Room, Match, Card và kết quả
├── network/         # TCP server, kết nối Client, điều phối message
├── repository/      # Truy vấn MySQL qua JDBC
├── service/         # Xác thực, phòng, game, Solo và dữ liệu
└── util/            # JSON và băm mật khẩu
```

---

## 🧪 TEST
```bash
# Test Server bằng maven
mvn test
```

---

## 📝 GHI CHÚ

- Port mặc định: **5000**
- Có thể thay đổi trong file "db.properties"
