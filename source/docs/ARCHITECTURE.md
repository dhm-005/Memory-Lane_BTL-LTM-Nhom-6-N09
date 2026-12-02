# Kiến trúc hệ thống Memory Lane

## 1. Tổng quan

Memory Lane là ứng dụng game desktop theo mô hình Client–Server, viết bằng Java 17. Client dùng Swing và FlatLaf, trao đổi với Server qua TCP Socket bằng JSON theo từng dòng. Server xử lý các kết nối đồng thời, quản lý phòng và trận PvP, xác thực tài khoản, xử lý dữ liệu Solo và truy cập MySQL qua JDBC.

Client và Server là hai Maven project độc lập trong thư mục `source/`; mỗi bên có `pom.xml`, mã nguồn và dependency riêng. SQL khởi tạo database và tài liệu dùng chung cũng nằm trong `source/`.

```text
source/
├── client/      # Java Swing Client
├── server/      # Java TCP Server
├── database/    # schema.sql và insert.sql
└── docs/        # Tài liệu giao thức và kiến trúc
```

Luồng tổng quát:

```text
Client (Swing/FlatLaf)
    ⇄ TCP Socket: JSON theo dòng
Server (Java, đa luồng)
    ⇄ JDBC
MySQL (card_memory_game)
```

## 2. Client

Client được khởi chạy tại `com.cardgame.client.MainClient`. Lớp này thiết lập FlatLaf và mở giao diện Swing. Các nhóm mã nguồn chính:

- `view/`: cửa sổ, màn hình và dialog Swing như đăng nhập, lobby, phòng chờ, PvP, Solo, lịch sử và bảng xếp hạng.
- `controller/`: điều phối đăng nhập, phòng, PvP, Solo, dữ liệu và kết nối; các response handler xử lý message theo nhóm xác thực, phòng, game và dữ liệu.
- `model/`: trạng thái phiên và thông tin phòng phía Client.
- `network/NetworkClient`: mở Socket, gửi JSON theo dòng, đọc phản hồi bất đồng bộ và báo trạng thái kết nối.
- `view/ServerMessageHandler`: facade phân nhánh message Server gửi về tới các response handler trong `controller/`.

`MainFrame` giữ khung giao diện và trạng thái dùng chung; các method điều phối cũ được giữ làm wrapper gọi controller tương ứng. Giao diện được cập nhật bằng Swing; việc xử lý Solo ở Client bao gồm tạo/trình bày bàn và xác định các cặp thẻ.

## 3. Server

Server được khởi chạy tại `com.cardgame.server.MainServer`. Khi khởi động, Server nạp cấu hình, kiểm tra kết nối MySQL, tải dữ liệu thẻ và mở `TcpServer` trên cổng mặc định `5000`.

- `network/TcpServer`: nhận kết nối TCP và tạo một `ClientHandler` cho mỗi Client; giới hạn tối đa 200 kết nối đồng thời.
- `network/ClientHandler`: đọc từng dòng JSON, gọi `MessageDispatcher` và gửi phản hồi về đúng Socket.
- `network/MessageDispatcher`: định tuyến các lệnh tới `AuthService`, `RoomService`, `GameService`, `SoloService`, `HistoryService` và `CardService`.
- `network/ProtocolMessageType`: tập trung tên các loại message dùng trong giao thức; Client và Server duy trì bản riêng vì là hai Maven project độc lập.
- `service/`: chứa nghiệp vụ tài khoản, vòng đời phòng, PvP, Solo, dữ liệu và registry phòng. `RoomService` xử lý vòng đời và thao tác phòng; `PvPGameService` xử lý luật PvP, timer, timeout và settlement.
- `model/Room`: lưu trạng thái miền của phòng/trận và giữ các method cũ làm wrapper tương thích. `GameService` tiếp nhận lệnh gameplay, còn logic PvP được thực thi trong `PvPGameService`.
- `repository/`: truy vấn/cập nhật MySQL qua JDBC, gồm tài khoản, thẻ, kết quả trận và thành tích Solo. Repository lịch sử/xếp hạng trả DTO thuần; `HistoryService` và `SoloService` tạo JSON response cho Client.
- `config/DatabaseConfig`: đọc cấu hình database và cổng Server. Các thiết lập DB có thể lấy từ biến môi trường hoặc `db.properties`.

Các cập nhật trạng thái phòng/trận được phát cho Client liên quan qua các message TCP. Message lỗi được trả dưới dạng `ERROR`; khi cùng tài khoản đăng nhập trên kết nối mới, kết nối cũ nhận `SESSION_REPLACED`.

## 4. Hai chế độ chơi

### Solo

Client xử lý gameplay Solo, bao gồm thao tác lật thẻ và phát hiện ghép cặp; không gửi từng hành động Solo tới Server. Khi bắt đầu, Client gửi `SOLO_START`; khi hoàn tất một cấp độ, Client gửi `SOLO_LEVEL_COMPLETE`.

Server kiểm tra đăng nhập, trạng thái lượt Solo, cấp độ theo thứ tự từ 1 đến 5 và ngưỡng thời gian tối thiểu dựa trên cấp độ. Thời gian do Server đo được dùng làm thành tích chính thức; giá trị `timeMs` Client gửi lên bị bỏ qua. Mã hiện tại không xác minh rằng người chơi thực sự ghép đúng từng cặp. Server ghi thành tích và trả `SOLO_LEVEL_OK`; ở cấp 4 và 5, Server cũng xử lý phần thưởng bằng `SOLO_REWARD_OK`.

### PvP

Người chơi tạo hoặc tham gia phòng trong lobby, sẵn sàng rồi tham gia trận 1v1. `RoomService` quản lý vòng đời phòng; `GameService` nhận lệnh gameplay và chuyển tiếp tới `PvPGameService`. Service này kiểm tra lượt, xử lý lật thẻ/kỹ năng, timeout, đồng bộ điểm và tính kết quả dựa trên trạng thái được lưu trong `Room`.

Kết quả PvP được lưu cùng các cập nhật liên quan trong database thông qua Repository. Client hiển thị trạng thái và kết quả do Server gửi, không tự xác định kết quả trận PvP.

## 5. Giao thức và kết nối

Mỗi message là một JSON object UTF-8 trên một dòng, kết thúc bằng ký tự xuống dòng. Trường `type` chọn lệnh hoặc sự kiện; các trường còn lại mang dữ liệu đi kèm. Server đọc mỗi kết nối trong `ClientHandler` riêng và dispatch message tới service tương ứng.

Client thử kết nối lại mỗi 3 giây khi mất kết nối, nhưng không tự đăng nhập lại hoặc khôi phục trạng thái phòng/trận. Địa chỉ có thể cấu hình qua `cardgame.host`/`cardgame.port` hoặc `CARDGAME_HOST`/`CARDGAME_PORT`. Script `source/client/run-client.bat` mặc định dùng `127.0.0.1:5000`; giá trị fallback khi khởi chạy trực tiếp Client không truyền cấu hình là `10.199.133.152:5000`.

Danh sách message, trường dữ liệu và quy tắc xử lý được ghi tại [PROTOCOL.md](./PROTOCOL.md).

## 6. Database và cấu hình chạy

MySQL lưu thông tin tài khoản, coin/điểm, danh mục thẻ, kết quả trận và thành tích Solo. Các thao tác database đi qua các Repository phía Server bằng JDBC. Script tạo schema và dữ liệu mẫu nằm tại `source/database/schema.sql` và `source/database/insert.sql`; database mặc định có tên `card_memory_game`.

Server đọc `db.url`, `db.username`, `db.password` và `server.port` từ `source/server/src/main/resources/db.properties` khi file có sẵn. Các biến `CARDGAME_DB_URL`, `CARDGAME_DB_USER` và `CARDGAME_DB_PASSWORD` có thể ghi đè cấu hình kết nối database. File mẫu là `source/server/src/main/resources/db.properties.example`; cần đặt thông tin phù hợp với MySQL của môi trường và không chia sẻ file có mật khẩu thật.

Để chạy hệ thống, khởi tạo MySQL và các script SQL, cấu hình rồi khởi động Server trước, sau đó chạy Client. Cả hai module có thể chạy bằng các script `.bat` trong thư mục tương ứng hoặc bằng Maven. Server mặc định lắng nghe TCP port `5000`; giao thức này không phải HTTP/REST.
