# MODULE CLIENT

> Là ứng dụng desktop độc lập đóng vai trò tầng giao diện và tương tác trực tiếp với người dùng, được xây dựng bằng Java Swing kết hợp giao diện FlatLaf. Tầng mạng của Client vận hành thông qua NetworkClient sử dụng TCP Socket với hai luồng nền chuyên biệt cho việc thiết lập kết nối và lắng nghe gói tin JSON bất đồng bộ từ Server, tách biệt hoàn toàn với luồng vẽ giao diện. Client chỉ lưu giữ trạng thái phiên làm việc tạm thời, không chứa logic trọng tài hay kết nối trực tiếp tới MySQL.

---

## 🎯 MỤC TIÊU

Client chịu trách nhiệm:
- Gửi yêu cầu đến server
- Hiển thị kết quả cho người dùng
- Cung cấp giao diện tương tác

---

## ⚙️ CÔNG NGHỆ SỬ DỤNG

| Thành phần | Công nghệ |
|------------|-----------|
| Ngôn ngữ |  Java |
| Thư viện chính | Java Swing, FlatLaf |
| Giao thức | TCP Socket, JSON (Jackson) |

## 🚀 HƯỚNG DẪN CHẠY

### Cài đặt
Từ thư mục `source/client`, sao chép file mẫu và điền thông tin kết nối:

```bat
copy src\main\resources\config.properties.example src\main\resources\config.properties
```

### Chạy chương trình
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

### Cấu hình (nếu cần)
- Server URL: `127.0.0.1:5000`
- Có thể thay đổi trong file `config.properties`

---

## 📦 CẤU TRÚC
```text
src/main/java/com/cardgame/client/
├── MainClient.java       # Điểm khởi chạy, thiết lập FlatLaf
├── controller/          # Điều phối một số thao tác giao diện
├── model/               # Trạng thái phiên và thông tin phòng
├── network/             # TCP Socket, đọc/gửi JSON
├── util/                # Tiện ích JSON
└── view/                 # Cửa sổ, màn hình, dialog và component Swing
```

---

## 📝 GHI CHÚ

- Đảm bảo server đã chạy trước khi khởi động client


