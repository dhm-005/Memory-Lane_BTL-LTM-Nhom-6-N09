# Memory Lane Client

Client là ứng dụng desktop Java dùng để đăng nhập, tham gia phòng PvP, chơi Solo và xem dữ liệu người chơi. Giao diện được xây dựng bằng Swing với FlatLaf; Client kết nối tới Server bằng TCP Socket và trao đổi JSON theo từng dòng. Client không kết nối trực tiếp tới MySQL.

## Công nghệ

- Java 17
- Apache Maven
- Java Swing và FlatLaf
- TCP Socket, JSON (Jackson)

## Yêu cầu

- JDK 17 trở lên
- Apache Maven nếu chạy từ mã nguồn
- Server đang chạy và có thể truy cập qua TCP

## Chạy Client

Từ thư mục `source/client`, dùng script trên Windows:

```bat
run-client.bat
```

Script mặc định kết nối tới `127.0.0.1:5000`; nếu JAR chưa được đóng gói, script chạy ứng dụng bằng Maven. Có thể đặt địa chỉ Server qua biến môi trường trước khi chạy:

```bat
set CARDGAME_HOST=192.168.1.10
set CARDGAME_PORT=5000
run-client.bat
```

Hoặc chạy JAR đã đóng gói:

```bat
java -Dcardgame.host=192.168.1.10 -Dcardgame.port=5000 -jar target/cardgame-client-1.0.0.jar
```

Để đóng gói JAR từ thư mục `source/client`:

```bash
mvn package
```

Khi khởi chạy trực tiếp `MainClient` mà không truyền cấu hình, giá trị fallback hiện tại trong ứng dụng là `10.199.133.152:5000`. Nên chỉ định `cardgame.host`/`cardgame.port` hoặc dùng `run-client.bat` để kết nối đúng Server.

## Cấu trúc mã nguồn

```text
src/main/java/com/cardgame/client/
├── MainClient.java       # Điểm khởi chạy, thiết lập FlatLaf
├── controller/          # Điều phối một số thao tác giao diện
├── model/               # Trạng thái phiên và thông tin phòng
├── network/             # TCP Socket, đọc/gửi JSON
├── util/                # Tiện ích JSON
└── view/                 # Cửa sổ, màn hình, dialog và component Swing
```

`MainFrame` điều phối cửa sổ và một số luồng chức năng; `ServerMessageHandler` xử lý các message Server gửi về và cập nhật giao diện. Mã nguồn hiện tại cũng thực hiện luật ghép cặp của chế độ Solo ở Client; Server kiểm tra tiến trình và thời gian tối thiểu khi Client báo hoàn thành cấp độ, nhưng không xác minh từng lượt lật/ghép cặp.

## Giao thức

Các message được gửi dưới dạng một JSON object trên mỗi dòng TCP. Danh sách message và trường dữ liệu được mô tả trong [`../docs/PROTOCOL.md`](../docs/PROTOCOL.md).
