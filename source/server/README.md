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

| Endpoint | Method | Input | Output |
|----------|--------|-------|--------|
| `/health` | GET | — | `{"status":"ok"}` |
| `/api/...` | POST | `{...}` | `{...}` |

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
