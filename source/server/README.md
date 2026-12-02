# Memory Lane Server

Server tiếp nhận các kết nối Client qua TCP Socket, định tuyến message JSON tới các dịch vụ xác thực, phòng chơi, gameplay, Solo và dữ liệu, đồng thời dùng JDBC để truy cập MySQL. Mỗi kết nối được xử lý bởi một `ClientHandler`; Server cho phép tối đa 200 kết nối đồng thời.

## Công nghệ

- Java 17
- Apache Maven
- TCP Socket đa luồng và JSON (Jackson)
- MySQL với JDBC (MySQL Connector/J)

## Yêu cầu

- JDK 17 trở lên
- Apache Maven nếu chạy từ mã nguồn
- MySQL Server

## Cấu hình MySQL

Từ thư mục `source/server`, sao chép file mẫu và điền thông tin kết nối:

```bat
copy src\main\resources\db.properties.example src\main\resources\db.properties
```

Trong `src/main/resources/db.properties`, cấu hình `db.url`, `db.username`, `db.password` và tùy chọn `server.port` (mặc định `5000`). Không đưa `db.properties` chứa mật khẩu thật lên Git.

Có thể thay thông tin kết nối DB bằng các biến môi trường `CARDGAME_DB_URL`, `CARDGAME_DB_USER` và `CARDGAME_DB_PASSWORD`. Các bảng và dữ liệu mẫu được định nghĩa tại `source/database/schema.sql` và `source/database/insert.sql`; tạo cơ sở dữ liệu `card_memory_game` và nạp các script trước khi chạy Server.

## Chạy Server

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

Server lắng nghe TCP trên cổng `5000` theo mặc định. Client phải được cấu hình cùng địa chỉ IP và cổng; đây không phải HTTP server và không cung cấp REST endpoint.

## Cấu trúc mã nguồn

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

`Room` hiện giữ phần lớn trạng thái phòng và logic PvP; `GameService` điều phối các lệnh gameplay tới phòng. Ở chế độ Solo, Server theo dõi cấp độ và thời gian, ghi nhận thành tích/phần thưởng, nhưng không nhận và xác minh từng thao tác lật thẻ.

Các message TCP JSON được mô tả trong [`../docs/PROTOCOL.md`](../docs/PROTOCOL.md).
