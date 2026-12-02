Báo cáo rà soát kiến trúc dự án Memory Lane
Tôi đã giải nén và kiểm kê toàn bộ gói ZIP: 74 file, gồm 57 file Java (52 file mã nguồn chính và 5 file kiểm thử), 2 file SQL, tài liệu, cấu hình Maven, script chạy và tài nguyên tĩnh. Phân tích dưới đây dựa trên nội dung thực tế của các file, không chỉ dựa vào tên thư mục.

Phạm vi thực hiện: chỉ phân tích và đề xuất tái cấu trúc. Tôi không sửa, xóa hay đổi tên bất kỳ file nào trong ZIP.
Kết luận tổng quát
Dự án đã có khung phân tầng, nhưng chưa đạt mức tách bạch đủ tốt để bảo trì và phân công độc lập cho 4 thành viên.
- Phía Server có đủ các nhóm network/, service/, repository/, model/, config/, util/. Tuy nhiên, model/Room.java đang chứa quá nhiều nghiệp vụ và phụ thuộc ngược vào tầng mạng, service và repository.
- Phía Client có view/, controller/, network/, model/, util/, nhưng hiện chỉ có một Controller riêng là LoginController.java. MainFrame.java đang kiêm điều phối ứng dụng, giữ trạng thái nhiều chức năng, xử lý Solo, hiển thị dữ liệu, kết nối và điều phối thông điệp.
- Tầng truy vấn dữ liệu đã có Repository, nhưng một số Repository đang trả về JSON phục vụ giao thức/UI thay vì dữ liệu thuần.
- Phân công 4 thành viên có thể áp dụng theo chức năng, nhưng một số file là điểm giao nhau bắt buộc, đặc biệt MainFrame.java, ServerMessageHandler.java, Room.java, GameRepository.java và schema.sql.
Hai điểm nóng cần ưu tiên xử lý
MainFrame.java
1.183 dòng

Một file đang ôm UI tổng thể, trạng thái tài khoản/phòng/trận, xử lý Solo, hiển thị lịch sử/bảng xếp hạng, kết nối mạng và điều phối thông điệp.

Room.java
910 dòng

Một lớp trong model/ đang quản lý cả vòng đời phòng, luật PvP, lượt chơi, thẻ kỹ năng, timeout, gửi JSON, gọi Repository và thanh toán kết quả trận.


Phần 1. Đánh giá kiến trúc và phân tách tầng
1.1. Đối chiếu với README.md và INSTRUCTION.md
Tiêu chí	Quy định/tài liệu mô tả	Thực tế trong ZIP	Đánh giá
Cấu trúc repository	Có README.md, INSTRUCTION.md, statics/, source/	Có đầy đủ các thư mục gốc này	Đạt về khung
Mã nguồn	Đặt trong source/, tách Client và Server	Có source/client/ và source/server/	Đạt
Cơ sở dữ liệu và tài liệu	README cần mô tả hướng dẫn, giao tiếp, build/run	Có source/database/ và source/docs/, nhưng README trỏ đến đường dẫn thiếu source/	Cần sửa
Tài nguyên tĩnh	INSTRUCTION.md yêu cầu logo.png, dataset_sample.csv, diagram.png	Có logo.png và diagram.png nhưng cả hai file đều 0 byte; không có dataset_sample.csv	Chưa đạt
Hình demo	README hiển thị statics/result.png	Không có file result.png	Thiếu
README từng module	Client/Server cần mô tả đúng công nghệ và cách chạy	Hai README vẫn là mẫu Node.js/Python, HTTP/8080, không đúng Java Swing/TCP/5000	Sai nội dung
Thông tin nhóm	README cần điền đầy đủ thành viên và đóng góp	Có 4 thành viên, nhưng email của thành viên 3–4 là giá trị mẫu và cột đóng góp còn ...	Chưa hoàn thiện

Có hai sai lệch về đường dẫn đáng sửa ngay trong README gốc:
- README yêu cầu chạy database/schema.sql và database/insert.sql, nhưng vị trí thực tế là source/database/schema.sql và source/database/insert.sql.
- README dẫn docs/PROTOCOL.md, nhưng file thực tế là source/docs/PROTOCOL.md. Tài liệu ARCHITECTURE.md cũng nằm trong source/docs/.
Có một xung đột về số lượng thành viên: README.md liệt kê 4 thành viên và yêu cầu hiện tại cũng phân công 4 vai trò, trong khi INSTRUCTION.md quy định tối đa 03 sinh viên. Đây là xung đột giữa cách tổ chức nhóm và quy định bài tập; cần xác nhận với giảng viên, không tự ý sửa INSTRUCTION.md vì file đó ghi rõ không được chỉnh sửa.
1.2. Dự án đã tách được 4 tầng chưa?
Tầng	Thành phần hiện có	Mức độ tách bạch	Nhận xét
1. UI/View	Client view/, components/, dialogs/	Có khung, chưa sạch	Các màn hình đã có file riêng, nhưng MainFrame giữ quá nhiều trạng thái và logic; nhiều thao tác UI gửi mạng trực tiếp.
2. Business Logic/Service	Server service/, một phần trong model/Room.java; logic Solo còn ở Client	Chưa đạt	GameService chủ yếu chuyển tiếp lệnh sang Room; Room mới là nơi chứa hầu hết luật PvP. Logic Solo phía Client tự tạo bàn, xác định cặp và tiến độ.
3. Network/Protocol/JSON	Client NetworkClient, Server TcpServer, ClientHandler, MessageDispatcher, hai Json	Có tương đối rõ	Luồng TCP được tách khỏi UI, nhưng ServerMessageHandler đặt trong view/ và trộn xử lý giao thức với cập nhật màn hình.
4. DAO/Database	Server repository/, DatabaseConfig, SQL	Có nhưng còn lẫn tầng	Repository thực hiện SQL đúng vai trò ở nhiều chỗ, nhưng GameRepository và SoloRecordRepository trả về JSON đã định dạng cho giao thức/UI.

Nhận định quan trọng: Không nên yêu cầu Client cũng phải có DAO. Client không truy cập MySQL trực tiếp; việc Repository chỉ nằm ở Server là hợp lý với kiến trúc Client–Server hiện tại. Điều cần khắc phục là ranh giới giữa View–Controller–Network ở Client và Model–Service–Repository ở Server.
1.3. Các điểm nóng và code smell
Mức độ	File/vị trí	Vấn đề thực tế	Hướng xử lý
Rất cao	client/view/MainFrame.java	God Class: tập trung state của PvP, Solo, phòng, tài khoản, bảng dữ liệu, kết nối và nhiều hàm cập nhật UI.	Giữ MainFrame làm lớp khung; chuyển điều phối từng chức năng sang các Controller trong client/controller/ hiện có.
Rất cao	server/model/Room.java	Model phụ thuộc ClientHandler, Json, RoomRegistry, RoomService, GameService, GameRepository, UserRepository, MainServer, CardService.	Tách nghiệp vụ phòng và trận sang RoomService/GameService hoặc một service mới trong service/; giữ Room làm trạng thái phòng và đối tượng miền.
Cao	client/view/ServerMessageHandler.java	Xử lý nhiều loại message: tài khoản, phòng, PvP, Solo, thống kê; vừa đọc JSON vừa điều khiển UI và gửi yêu cầu tiếp theo.	Giữ lớp hiện tại làm facade; chia handler theo nhóm chức năng trong client/controller/.
Cao	server/repository/GameRepository.java	Vừa truy vấn SQL, vừa tạo JSON cho lịch sử/xếp hạng, vừa định dạng kết quả.	Repository trả về dữ liệu/DTO; HistoryService ánh xạ thành JSON response. Giữ transaction thanh toán tại Repository.
Cao	server/repository/SoloRecordRepository.java	Trả ObjectNode/ArrayNode, định dạng nhãn thành tích trong lớp truy vấn.	Trả dữ liệu thuần; chuyển tạo message và định dạng hiển thị sang SoloService.
Trung bình	client/view/LoginPanel.java, RegisterPanel.java, WaitingPanel.java, LobbyPanel.java, MainFrame.java	Có các layout/helper class lặp lại được nhúng bên trong nhiều file.	Tách helper tái sử dụng vào client/view/components/ hiện có.
Trung bình	client/view/components/IconPainter.java	751 dòng với nhiều nhánh vẽ icon. Đây là file lớn nhưng có mức độ liên quan chức năng tương đối cao.	Có thể tách painter theo nhóm biểu tượng, giữ IconPainter làm facade. Không cần ưu tiên trước các God Class nghiệp vụ.
Trung bình	client/view/LobbyPanel.java	Ngoài sảnh chờ còn có nút lịch sử, bảng xếp hạng, bộ sưu tập, đổi mật khẩu và đăng xuất.	Giữ phần hiển thị sảnh; chuyển xử lý các hành động theo đúng Controller của thành viên phụ trách.
Trung bình	server/network/ClientHandler.java	Lớp kết nối TCP còn lưu trạng thái user, room và biến thời gian tiến trình Solo.	Tạm giữ để tránh phá luồng; về sau cân nhắc tách trạng thái phiên sang model riêng trong thư mục hiện có.
Trung bình	server/service/GameService.java	Đang là lớp chuyển tiếp phương thức gần như hoàn toàn sang Room.	Chuyển dần logic thật vào đây, giữ chữ ký phương thức cũ để tương thích.

Lưu ý về Room.java: một lớp Model có thể chứa hành vi miền như kiểm tra trạng thái hoặc chuyển trạng thái hợp lệ. Điều không phù hợp ở đây là Room trực tiếp tạo/gửi JSON, gọi Repository, đọc/điều chỉnh coin qua lớp khác, lên lịch timeout và điều phối nhiều service. Đó là dấu hiệu một lớp đang chịu trách nhiệm của nhiều tầng cùng lúc.
1.4. Một số sai lệch nghiệp vụ cần lưu ý khi tái cấu trúc
Solo chưa được kiểm tra hoàn toàn ở Server như tài liệu mô tả. MainFrame.java tạo bộ bài, xáo vị trí, xử lý thao tác lật và tự xác định đã tìm được đủ cặp hay chưa. Khi hoàn tất cấp độ, Client gửi SOLO_LEVEL_COMPLETE. SoloService kiểm tra:
- Người chơi đã gọi SOLO_START hay chưa.
- Cấp độ có theo đúng thứ tự từ 1 đến 5 hay không.
- Thời gian phía Server đã trôi qua có vượt ngưỡng tối thiểu hay không.
Nhưng Server không xác minh từng cặp thẻ thực tế đã được ghép đúng. Tham số thời gian Client gửi lên cũng bị bỏ qua. Vì vậy, tài liệu ARCHITECTURE.md đang mô tả mức kiểm soát Solo mạnh hơn phần code triển khai. Cần hoặc điều chỉnh tài liệu cho đúng, hoặc thiết kế lại cơ chế xác thực Solo nếu mục tiêu là chống giả mạo kết quả.

Dữ liệu mẫu Solo không khớp giới hạn game: SoloService chỉ chấp nhận cấp độ 1–5, trong khi source/database/insert.sql tạo dữ liệu best_level như 10, 15, 20. Các bản ghi đó không phản ánh giới hạn cấp độ hiện tại của game và có thể làm bảng xếp hạng hiển thị thành tích không hợp lệ.

Tài liệu giao thức có chỗ cũ so với code:
- source/docs/PROTOCOL.md nói Client chưa tự kết nối lại, nhưng MainFrame có reconnectTimer thử kết nối lại mỗi 3 giây.
- Client có nhánh xử lý SESSION_REPLACED, nhưng tài liệu giao thức cần phản ánh rõ message này.
- README gốc mô tả một số message nhưng chưa liệt kê đầy đủ các lệnh như CHANGE_PASSWORD, LOGOUT, BUY_SELECTION, SHIELD_RESPONSE, LEAVE_MATCH, SOLO_BEST, SOLO_LEADERBOARD.
Lưu ý cấu hình kết nối: run-client.bat đặt mặc định 127.0.0.1, nhưng giá trị fallback nằm trong MainFrame.connect() là 10.199.133.152. Vì vậy, chạy bằng script và chạy trực tiếp lệnh Maven trong README có thể kết nối tới hai địa chỉ khác nhau nếu không truyền cardgame.host.

Lưu ý bảo mật: ZIP chứa source/server/src/main/resources/db.properties với giá trị mật khẩu MySQL thực tế, không phải placeholder. Dù source/.gitignore đã có quy tắc loại file này, file vẫn đang nằm trong archive. Cần thay/thu hồi mật khẩu nếu file từng được đẩy lên kho chia sẻ, loại file cấu hình thật khỏi bản nộp và chỉ giữ db.properties.example. Không nên coi .gitignore là biện pháp xóa an toàn một file đã được Git theo dõi.

Phần 2. Bảng đối chiếu chi tiết và phương án tái cấu trúc
Tôi chia bảng thành các nhóm theo vị trí file để dễ giao việc. Đường dẫn được giữ nguyên như trong ZIP. Với các file giao thoa nhiều chức năng, tôi ghi rõ thành viên chính và thành viên phối hợp thay vì ép mỗi file chỉ thuộc về một người.
2.1. File gốc, tài liệu, SQL và tài nguyên tĩnh
Tên file & đường dẫn hiện tại	Thuộc phần việc của ai?	Chức năng đang đảm nhận	Vấn đề gặp phải	Đề xuất xử lý cụ thể
README.md	Dùng chung	Giới thiệu dự án, thành viên, công nghệ, cách chạy, giao thức và kết quả thực nghiệm.	Sai đường dẫn SQL và tài liệu do thiếu source/; thông tin thành viên chưa hoàn thiện; thiếu ảnh demo được tham chiếu; một số message chưa được liệt kê.	Giữ file. Sửa đường dẫn thành source/database/..., source/docs/...; hoàn thiện thông tin và đóng góp từng người; cập nhật giao thức theo code thực tế; bổ sung tài nguyên hoặc bỏ tham chiếu đến file không tồn tại.
INSTRUCTION.md	Dùng chung	Quy định cấu trúc và tiêu chí bài tập do giảng viên cung cấp.	Quy định nhóm tối đa 3 người, xung đột với README đang liệt kê 4 người.	Giữ nguyên tuyệt đối, không chỉnh sửa. Xác nhận lại số thành viên được phép với giảng viên.
source/.gitignore	Dùng chung	Bỏ qua thư mục build, IDE, file cấu hình database và log.	Có quy tắc bỏ qua db.properties, nhưng file cấu hình thật vẫn xuất hiện trong ZIP. .gitignore không tự bỏ một file đã được Git theo dõi.	Giữ file, kiểm tra trạng thái tracked/untracked của db.properties; loại file chứa mật khẩu khỏi repository/bản nộp; thay mật khẩu nếu đã từng chia sẻ.
source/database/schema.sql	Dùng chung: Người 1, 3, 4	Tạo các bảng users, cards, game_results, solo_records.	Cấu trúc tổng thể tương đối phù hợp Repository. Có lệnh ALTER TABLE users MODIFY password_hash... lặp lại ràng buộc đã khai báo khi tạo bảng.	Giữ file. Có thể rà lại tính cần thiết của ALTER TABLE; đối chiếu cột với các Repository và đảm bảo schema hỗ trợ đúng phiên bản game.
source/database/insert.sql	Dùng chung: Người 1, 3, 4	Nạp dữ liệu tài khoản, thẻ kỹ năng, lịch sử đấu và thành tích Solo mẫu.	Lệnh INSERT không có cơ chế chống trùng khóa khi chạy lại; dữ liệu best_level có giá trị lớn hơn cấp độ tối đa 5 của Solo hiện tại.	Giữ file. Chuẩn hóa dữ liệu mẫu theo giới hạn Solo; quyết định rõ script dùng một lần hay có thể chạy lại; nếu cần chạy lặp, bổ sung cách xử lý trùng dữ liệu.
source/docs/ARCHITECTURE.md	Dùng chung	Mô tả kiến trúc Client, Server, Service, Repository, Model và hai chế độ chơi.	Mô tả Server là nơi xử lý logic game khá đúng với PvP, nhưng phần Solo chưa khớp hoàn toàn vì Client đang thực hiện việc kiểm tra ghép cặp.	Giữ file. Cập nhật trách nhiệm thực tế của Solo; bổ sung ranh giới giữa Room, RoomService, GameService; mô tả rõ message handler nằm ở tầng điều phối phía Client.
source/docs/PROTOCOL.md	Dùng chung, Người 1 phụ trách chuẩn giao thức	Định nghĩa các message TCP JSON, payload và chiều trao đổi.	Có thông tin cũ về reconnect; chưa nêu đầy đủ SESSION_REPLACED; cần đồng bộ với các trường hợp xử lý trong ServerMessageHandler.	Giữ file. Rà soát mọi type ở MessageDispatcher, AuthService, RoomService, GameService, SoloService, HistoryService và ServerMessageHandler; bổ sung bảng message còn thiếu.
statics/diagram.png	Dùng chung	Sơ đồ kiến trúc theo README và hướng dẫn bài tập.	File tồn tại nhưng kích thước 0 byte, không có nội dung ảnh hợp lệ.	Giữ đúng tên và vị trí; tạo lại sơ đồ kiến trúc thực tế Client–TCP JSON–Server–JDBC–MySQL.
statics/logo.png	Dùng chung	Logo dự án theo cấu trúc mẫu.	File tồn tại nhưng kích thước 0 byte.	Giữ đúng tên và vị trí; bổ sung logo hợp lệ hoặc hỏi lại yêu cầu nếu logo không bắt buộc khi chấm.

2.2. Client – khởi tạo, model, network, controller và giao diện
Tên file & đường dẫn hiện tại	Thuộc phần việc của ai?	Chức năng đang đảm nhận	Vấn đề gặp phải	Đề xuất xử lý cụ thể
source/client/README.md	Dùng chung	Tài liệu hướng dẫn module Client.	Vẫn là template Node.js/Python, Axios/HTTP/WebSocket, localhost:8080; không đúng công nghệ đang triển khai.	Giữ file. Viết lại theo Java 17, Maven, Swing, FlatLaf, TCP Socket, JSON; hướng dẫn chạy bằng run-client.bat và cách cấu hình host/port.
source/client/pom.xml	Dùng chung	Quản lý dependency, compiler Java 17, đóng gói JAR và chạy Maven.	Không thấy vấn đề phân tầng. Tuy nhiên cần bảo đảm các thay đổi dependency sau này không làm lệch phiên bản Jackson giữa Client và Server.	Giữ file. Chỉ sửa khi có thay đổi dependency thực sự; không đưa logic nghiệp vụ vào cấu hình Maven.
source/client/run-client.bat	Dùng chung	Chạy JAR hoặc Maven; đặt mặc định host 127.0.0.1, port 5000.	Chức năng rõ. Tuy nhiên host mặc định của script khác host fallback trong MainFrame.connect().	Giữ file. Thống nhất giá trị mặc định với MainFrame; đảm bảo cách chạy JAR và Maven cùng đọc một cấu hình.
source/client/src/main/java/com/cardgame/client/MainClient.java	Dùng chung	Điểm khởi chạy Client, thiết lập FlatLaf và mở giao diện Swing trên EDT.	Đang đúng vai trò bootstrap, không có lý do phải đưa nghiệp vụ vào đây.	Giữ nguyên. Chỉ đảm bảo việc khởi tạo và gọi MainFrame.show() được duy trì.
source/client/src/main/java/com/cardgame/client/controller/LoginController.java	Người 1	Kiểm tra dữ liệu đăng nhập/đăng ký, gửi message đăng nhập và đăng ký, cập nhật trạng thái form.	Đây gần như là Controller duy nhất được tách riêng. Logic xác thực đầu vào còn xuất hiện ở các panel; Controller phụ thuộc trực tiếp MainFrame.	Giữ tên và vai trò. Để xử lý luồng đăng nhập/đăng ký tập trung tại đây; tránh lặp quy tắc validation trong Panel. Có thể giữ cách gọi MainFrame hiện tại ở giai đoạn đầu để tránh phá luồng.
source/client/src/main/java/com/cardgame/client/model/RoomInfo.java	Người 2	Lưu thông tin phòng, trạng thái, số người, dữ liệu hiển thị phòng.	Model có phương thức displayText() mang trách nhiệm định dạng giao diện. Đây là logic nhỏ nhưng không thuần dữ liệu.	Giữ class và các trường hiện có. Có thể chuyển displayText() sang renderer/Panel của Lobby; không cần tạo package mới.
source/client/src/main/java/com/cardgame/client/model/Session.java	Dùng chung: Người 1 và 2	Lưu trạng thái phiên người chơi, tài khoản, thông tin phòng và dữ liệu phiên liên quan.	Model dùng chung cho xác thực và phòng chơi, nhưng không có vấn đề nghiêm trọng về phân tầng.	Giữ nguyên. Thống nhất thành viên nào chịu trách nhiệm cập nhật từng nhóm trường; không để mỗi Panel tự quản lý một bản trạng thái tài khoản/phòng riêng.
source/client/src/main/java/com/cardgame/client/network/NetworkClient.java	Dùng chung; Người 1 quản lý chuẩn giao tiếp	Kết nối TCP, đọc message từ Server, gửi JSON theo từng dòng và xử lý trạng thái kết nối.	Đúng vị trí tầng network. Tuy nhiên điều phối reconnect lại nằm ở MainFrame, message type chưa được quản lý tập trung.	Giữ class và API hiện tại. Có thể thêm file ProtocolMessageType.java trong client/network/ để chuẩn hóa tên message; cân nhắc tách phần reconnect khỏi MainFrame sang ClientConnectionController.java trong client/controller/.
source/client/src/main/java/com/cardgame/client/util/Json.java	Dùng chung	Hỗ trợ tạo, đọc và gửi dữ liệu JSON.	Có bản tương ứng ở Server, nhưng hai Maven project độc lập nên việc trùng tên class là hợp lý.	Giữ nguyên ở Client. Không cố chuyển sang package mới hoặc tạo Maven module dùng chung khi chưa cần.
source/client/src/main/java/com/cardgame/client/view/DataPagePanel.java	Người 4	Tạo giao diện bảng dữ liệu cho lịch sử đấu, bảng xếp hạng và bộ sưu tập thẻ.	Tương đối đúng nhiệm vụ View. Một phần dữ liệu, bảng và cách cập nhật đang bị MainFrame giữ thay vì được điều phối rõ ràng.	Giữ file. Chỉ tập trung dựng bảng và hiển thị; chuyển logic yêu cầu/cập nhật dữ liệu sang Controller của nhóm thống kê.
source/client/src/main/java/com/cardgame/client/view/LobbyPanel.java	Người 2; phối hợp Người 1 và 4	Màn hình sảnh chờ, hiển thị danh sách phòng và các nút tạo/tham gia phòng; có thêm điều hướng lịch sử, xếp hạng, bộ sưu tập, đổi mật khẩu và đăng xuất.	Trộn nhiều nhóm trách nhiệm. Một số thao tác gửi mạng trực tiếp; có layout helper nhúng bên trong.	Giữ file và giao diện. Tách phần lệnh phòng sang RoomController.java trong client/controller/; các nút lịch sử/xếp hạng gọi Controller của Người 4; đổi mật khẩu/đăng xuất gọi luồng của Người 1. Chuyển helper layout dùng chung sang view/components/.
source/client/src/main/java/com/cardgame/client/view/LoginPanel.java	Người 1	Hiển thị form đăng nhập, nhận input, thông báo lỗi và điều hướng đăng ký.	Chứa validation và một số helper layout có phần trùng với RegisterPanel.	Giữ Panel làm View. Chuyển validation về LoginController; tách layout dùng chung sang client/view/components/ thay vì giữ class lồng bên trong.
source/client/src/main/java/com/cardgame/client/view/MainFrame.java	Dùng chung cả 4 thành viên	Khởi tạo các trang, giữ trạng thái ứng dụng, hiển thị UI, xử lý Solo, một phần điều phối PvP, bảng dữ liệu, kết nối và nhận message.	God Class lớn nhất Client, 1.183 dòng. Thành viên nào cũng phải sửa file này nên dễ xung đột Git và khó phân công khi vấn đáp.	Giữ class MainFrame, tên package và vai trò khung chính. Chuyển từng phần sang Controller trong thư mục client/controller/ hiện có: RoomController.java, PvpGameController.java, SoloGameController.java, DataPageController.java, ClientConnectionController.java. Giữ các phương thức cũ làm wrapper trong giai đoạn chuyển tiếp.
source/client/src/main/java/com/cardgame/client/view/PvPGamePanel.java	Người 3	Hiển thị bàn thẻ PvP, trạng thái, các thẻ và thao tác lật/sử dụng thẻ/rời trận.	Đã tách được View theo chức năng, nhưng một số listener gọi trực tiếp MainFrame.send().	Giữ file. Duy trì nhiệm vụ hiển thị; chuyển điều phối hành động PvP sang PvpGameController.java, hạn chế để Panel trực tiếp tạo message mạng.
source/client/src/main/java/com/cardgame/client/view/RegisterPanel.java	Người 1	Giao diện đăng ký tài khoản, nhận input, kiểm tra dữ liệu và gọi Controller.	Validation và helper giao diện lặp với LoginPanel; file dài 441 dòng chủ yếu do layout và component.	Giữ file. Tập trung xử lý hiển thị; tái sử dụng Controller và helper UI từ LoginPanel; không tách thành package mới.
source/client/src/main/java/com/cardgame/client/view/ServerMessageHandler.java	Dùng chung cả 4; chia theo nhóm message	Nhận message Server và xử lý đăng nhập, phòng, PvP, Solo, thống kê, cập nhật UI hoặc gửi message tiếp theo.	404 dòng, sai vị trí trách nhiệm: lớp xử lý message/protocol đặt trong view/; switch xử lý nhiều nghiệp vụ khác nhau và gọi trực tiếp MainFrame.	Giữ class hiện tại làm facade và giữ handle(MainFrame, ObjectNode) để tránh phá API. Chia các nhánh sang AuthResponseHandler.java, RoomResponseHandler.java, GameResponseHandler.java, DataResponseHandler.java trong client/controller/.
source/client/src/main/java/com/cardgame/client/view/SoloGamePanel.java	Người 3	Hiển thị giao diện chơi Solo và bàn thẻ.	View tương đối gọn, nhưng logic tạo bộ bài và kiểm tra ghép cặp hiện nằm trong MainFrame, không nằm trong lớp điều phối Solo.	Giữ file. Chuyển logic tạo bàn, ghép cặp, tiến độ và timer sang SoloGameController.java; Panel chỉ cập nhật hiển thị theo state.
source/client/src/main/java/com/cardgame/client/view/UiTheme.java	Dùng chung	Quản lý màu sắc, font/style và tên biểu tượng.	Đúng vai trò tiện ích giao diện.	Giữ nguyên. Tránh đưa logic game hoặc xử lý mạng vào đây.
source/client/src/main/java/com/cardgame/client/view/WaitingPanel.java	Người 2	Giao diện phòng chờ, thông tin người chơi, sẵn sàng/chưa sẵn sàng/rời phòng.	Chứa listener gửi lệnh trực tiếp và nhiều helper layout lồng bên trong.	Giữ Panel. Điều hướng thao tác qua RoomController.java; chuyển Holder, InlineCenterFitLayout, InlineElevatedCard nếu cần tái sử dụng sang view/components/.

2.3. Client – component và dialog
Tên file & đường dẫn hiện tại	Thuộc phần việc của ai?	Chức năng đang đảm nhận	Vấn đề gặp phải	Đề xuất xử lý cụ thể
source/client/src/main/java/com/cardgame/client/view/components/CardTile.java	Người 3	Component thẻ bài Swing, tự vẽ mặt thẻ, trạng thái úp/mở/khóa và hiệu ứng hover.	Khá tập trung vào hiển thị; không nên để component này quyết định luật chơi.	Giữ nguyên. Controller quyết định trạng thái thẻ; component chỉ nhận trạng thái và vẽ.
source/client/src/main/java/com/cardgame/client/view/components/IconPainter.java	Dùng chung, Người 3 phối hợp	Vẽ các biểu tượng thẻ, biểu tượng chức năng và icon giao diện.	751 dòng, nhiều nhánh vẽ. Đây là file lớn nhưng khá tập trung về chức năng đồ họa, không phải God Class nghiệp vụ.	Có thể giữ nguyên trước mắt. Khi cần giảm độ dài, tách thành các painter theo nhóm biểu tượng trong cùng components/; giữ IconPainter làm facade để không phải sửa toàn bộ nơi gọi.
source/client/src/main/java/com/cardgame/client/view/components/RoundedPanel.java	Dùng chung	Panel có góc bo và cách vẽ nền/viền riêng.	Không có vấn đề phân tầng đáng kể.	Giữ nguyên.
source/client/src/main/java/com/cardgame/client/view/components/VectorIcon.java	Dùng chung	Component icon vector, sử dụng IconPainter để hiển thị biểu tượng.	Không có vấn đề lớn; phụ thuộc trực tiếp vào painter là hợp lý.	Giữ nguyên.
source/client/src/main/java/com/cardgame/client/view/dialogs/CardPurchaseDialog.java	Người 3	Hộp thoại chọn/mua thẻ trước trận, có lựa chọn và thời gian chờ.	UI có thể đang đảm nhận một số hành vi điều phối mua thẻ và callback gửi lựa chọn.	Giữ file. Dialog thu thập lựa chọn; GameController/PvpGameController chịu trách nhiệm xử lý nghiệp vụ và gửi message.
source/client/src/main/java/com/cardgame/client/view/dialogs/CardUseDialog.java	Người 3	Hộp thoại xác nhận sử dụng thẻ và chọn phản hồi khiên/đối phó.	Cần đảm bảo Dialog chỉ thu thập quyết định, không tự quyết định hiệu lực lá bài.	Giữ file. Luật hiệu lực thẻ do Server quyết định; Dialog chỉ nhận lựa chọn và trả kết quả.
source/client/src/main/java/com/cardgame/client/view/dialogs/ChangePasswordDialog.java	Người 1	Giao diện đổi mật khẩu và thu thập mật khẩu cũ/mới.	Tương đối đúng nhiệm vụ; không nên tự gửi TCP hoặc truy vấn DB.	Giữ file. Để Controller gọi CHANGE_PASSWORD; Server AuthService xác thực và cập nhật qua UserRepository.
source/client/src/main/java/com/cardgame/client/view/dialogs/MatchCancelledDialog.java	Người 4; phối hợp Người 3	Hiển thị kết quả/hủy trận và thông tin liên quan.	Có thể bị nhầm với logic kết thúc trận; quyết định hủy vẫn phải thuộc Server.	Giữ file. Người 3 xử lý sự kiện game; Người 4 phụ trách trình bày kết quả.
source/client/src/main/java/com/cardgame/client/view/dialogs/MatchResultDialog.java	Người 4; phối hợp Người 3	Hiển thị kết quả thắng/thua, điểm và thông tin trận.	Không nên tính kết quả hoặc tiền thưởng tại Dialog.	Giữ file. Chỉ nhận dữ liệu từ message Server; phần tính kết quả thuộc Server.
source/client/src/main/java/com/cardgame/client/view/dialogs/OrderChoiceDialog.java	Người 3	Dialog chọn thứ tự đi trước/sau.	Chức năng khá đơn nhất.	Giữ nguyên. Chuyển lựa chọn lên Controller và Server xác nhận thứ tự.
source/client/src/main/java/com/cardgame/client/view/dialogs/RpsDialog.java	Người 3	Dialog chọn kéo/búa/bao khi khởi đầu trận.	Chức năng khá đơn nhất.	Giữ nguyên. Không đưa luật phân thắng bại vào Dialog; Server quyết định kết quả.
source/client/src/main/java/com/cardgame/client/view/dialogs/SoloResultDialog.java	Người 4; phối hợp Người 3	Hiển thị kết quả cấp độ/lượt chơi Solo.	Cần tránh để Dialog tự coi kết quả Client phát hiện là kết quả hợp lệ cuối cùng.	Giữ file. Chỉ hiển thị cấp độ/thời gian/phần thưởng sau khi nhận xác nhận từ Server; Người 3 xử lý tiến trình game, Người 4 phụ trách phần kết quả.

2.4. Server – khởi tạo, model và network
Tên file & đường dẫn hiện tại	Thuộc phần việc của ai?	Chức năng đang đảm nhận	Vấn đề gặp phải	Đề xuất xử lý cụ thể
source/server/README.md	Dùng chung	Tài liệu hướng dẫn module Server.	Là template Python/Node.js, Flask/Express, HTTP/8080; hoàn toàn không khớp Java TCP Server.	Giữ file. Viết lại theo Java 17, Maven, TCP Socket, MySQL JDBC, port 5000; mô tả db.properties và thứ tự chạy DB → Server → Client.
source/server/pom.xml	Dùng chung	Dependency Jackson, MySQL Connector/J, JUnit và cấu hình build.	Khai báo junit-jupiter-api nhưng chưa thấy junit-jupiter-engine; dùng bản milestone 5.13.0-M3. Có rủi ro bộ test không thực sự được thực thi nếu thiếu engine phù hợp.	Giữ file. Kiểm tra Maven Surefire và test discovery; cân nhắc dùng dependency JUnit Jupiter ổn định có engine đầy đủ. Không khẳng định mvn test chạy thành công chỉ từ việc thấy có file test.
source/server/run-server.bat	Người 1, phối hợp dùng chung	Khởi chạy Server, kiểm tra/copy file cấu hình mẫu khi cần và chạy JAR hoặc Maven.	Đúng vai trò vận hành. Việc tự tạo cấu hình mẫu không thay thế việc người dùng nhập thông tin MySQL thật.	Giữ file. Đảm bảo thông báo rõ khi cấu hình DB chưa hợp lệ; không ghi mật khẩu thật vào script.
source/server/src/main/java/com/cardgame/server/MainServer.java	Dùng chung; Người 1 phụ trách bootstrap Server	Khởi động DatabaseConfig, tải CardService, mở TCP Server; đồng thời có các hàm tiện ích error, balance, adjustCoins, adjustPoints.	Bootstrap đang bị trộn với các hàm tiện ích tạo response và truy vấn/cập nhật dữ liệu người dùng.	Giữ class và main(). Có thể chuyển hàm tạo lỗi sang ResponseFactory.java trong server/util/ hoặc server/network/; chuyển phần truy vấn/cập nhật về Service/Repository. Giữ các hàm cũ làm wrapper trong giai đoạn đầu.
source/server/src/main/java/com/cardgame/server/config/DatabaseConfig.java	Người 1, dùng chung hạ tầng	Đọc cấu hình MySQL từ properties/environment và tạo kết nối JDBC.	Đúng tầng config. Vấn đề hiện tại nằm ở việc file cấu hình thật có trong archive, không phải ở class này.	Giữ nguyên. Duy trì việc đọc cấu hình từ môi trường hoặc file ngoài; không hardcode thông tin đăng nhập trong class.
source/server/src/main/java/com/cardgame/server/model/Card.java	Người 3	Biểu diễn thẻ kỹ năng: mã, loại, tên, mô tả, giá.	Model tương đối thuần dữ liệu.	Giữ nguyên.
source/server/src/main/java/com/cardgame/server/model/GameResult.java	Người 3 và 4	Biểu diễn kết quả trận đấu trước khi lưu.	Là đối tượng giao điểm giữa gameplay và lịch sử/thống kê.	Giữ nguyên. Người 3 chịu trách nhiệm tạo kết quả đúng luật; Người 4 sử dụng dữ liệu kết quả để hiển thị và thống kê.
source/server/src/main/java/com/cardgame/server/model/Match.java	Người 3	Biểu diễn trạng thái bàn đấu, thẻ, điểm/trạng thái ghép cặp và dữ liệu trận.	Có một số hành vi thuần nghiệp vụ như kiểm tra beats() và tạo cặp ngẫu nhiên; đây vẫn có thể là hành vi miền hợp lý.	Giữ nguyên trước mắt. Chỉ chuyển các tác vụ có liên quan TCP, DB hoặc điều phối service ra ngoài; không cần biến Model thành một class chỉ có getter/setter nếu hành vi vẫn thuần miền.
source/server/src/main/java/com/cardgame/server/model/Room.java	Người 2 và 3	Quản lý vòng đời phòng, người chơi, sẵn sàng, RPS, mua thẻ, lật thẻ, lượt đấu, hiệu ứng thẻ, timeout, kết thúc và hủy trận.	God Class 910 dòng. Sai trách nhiệm trong model/: gọi network, tạo JSON, sử dụng Service/Repository, cập nhật coin/điểm, quản lý timer và toàn bộ luật PvP.	Giữ class Room và tên package. Giữ dữ liệu trạng thái phòng và thao tác chuyển trạng thái cần thiết. Chuyển vòng đời phòng sang RoomService.java; chuyển các thao tác RPS, mua thẻ, lật bài, hiệu ứng, lượt và kết thúc trận sang GameService.java hoặc PvPGameService.java mới trong service/. Giữ các method cũ dạng wrapper trong giai đoạn chuyển đổi.
source/server/src/main/java/com/cardgame/server/model/User.java	Người 1; Người 4 sử dụng dữ liệu điểm/xếp hạng	Biểu diễn dữ liệu tài khoản người chơi.	Đúng vai trò Model. Có thể được dùng bởi cả xác thực và thống kê.	Giữ nguyên.
source/server/src/main/java/com/cardgame/server/network/ClientHandler.java	Dùng chung; Người 1, 2, 3 phối hợp	Đại diện một kết nối TCP, đọc message, gửi response, lưu user/room và thông tin phiên liên quan.	Có trạng thái phiên và một phần trạng thái tiến trình Solo đặt trong lớp xử lý Socket. disconnect() cũng trực tiếp gọi xử lý rời phòng.	Giữ class và API trong lần refactor đầu. Sau khi tách Room xong, cân nhắc đưa thông tin phiên người dùng và tiến trình Solo vào đối tượng session trong server/model/; ClientHandler tập trung đọc/ghi kết nối.
source/server/src/main/java/com/cardgame/server/network/MessageDispatcher.java	Dùng chung; phân nhánh theo từng người	Định tuyến message đến AuthService, RoomService, GameService, SoloService, HistoryService và các nhóm xử lý khác.	Vị trí và trách nhiệm tổng thể đúng. Không phải file quá dài ở hiện tại.	Giữ nguyên trước mắt. Đây là điểm vào của giao thức; nếu số loại message tăng đáng kể thì mới cân nhắc tách dispatcher theo nhóm chức năng trong cùng package network/.
source/server/src/main/java/com/cardgame/server/network/OnlineUsers.java	Người 1, dùng chung hạ tầng	Lưu thông tin người dùng đang online theo ID và kết nối.	Là registry hạ tầng; cần tránh để nhiều nơi thao tác trực tiếp trên cấu trúc dữ liệu nội bộ.	Giữ class. Khi cần, bổ sung các phương thức thao tác có kiểm soát thay cho việc cho bên ngoài sửa Map trực tiếp.
source/server/src/main/java/com/cardgame/server/network/TcpServer.java	Dùng chung; Người 1 phụ trách server socket	Mở ServerSocket, nhận kết nối và khởi tạo ClientHandler cho từng Client.	Đúng tầng network, trách nhiệm đơn nhất.	Giữ nguyên.

2.5. Server – Repository, Service, tiện ích và cấu hình dữ liệu
Tên file & đường dẫn hiện tại	Thuộc phần việc của ai?	Chức năng đang đảm nhận	Vấn đề gặp phải	Đề xuất xử lý cụ thể
source/server/src/main/java/com/cardgame/server/repository/CardRepository.java	Người 3	Truy vấn danh mục thẻ từ MySQL và ánh xạ thành các đối tượng Card.	Khá đúng trách nhiệm Repository.	Giữ nguyên.
source/server/src/main/java/com/cardgame/server/repository/GameRepository.java	Người 3 và 4	Truy vấn lịch sử đấu, bảng xếp hạng và lưu kết quả trận với transaction cập nhật tài khoản.	Repository vừa truy vấn SQL, vừa tạo ArrayNode JSON, đặt tên trường phục vụ Client và định dạng nhãn kết quả.	Giữ settle(GameResult) và transaction SQL tại đây vì đây là trách nhiệm lưu trữ nguyên tử. Tách phần định dạng lịch sử/xếp hạng sang HistoryService; Repository trả dữ liệu/DTO như MatchHistoryEntry.java, LeaderboardEntry.java trong model/.
source/server/src/main/java/com/cardgame/server/repository/SoloRecordRepository.java	Người 4; phối hợp Người 3	Đọc thành tích Solo tốt nhất, lưu tiến trình và truy vấn bảng xếp hạng Solo.	Trả ObjectNode/ArrayNode trực tiếp và định dạng chuỗi hiển thị ngay trong Repository.	Giữ SQL và thao tác lưu. Chuyển tạo JSON response, định dạng cấp độ/thời gian và nhãn hoàn thành sang SoloService; Repository nên trả dữ liệu thuần.
source/server/src/main/java/com/cardgame/server/repository/UserRepository.java	Người 1; Người 3/4 sử dụng nghiệp vụ coin và điểm	Tạo/tìm tài khoản, cập nhật mật khẩu, truy vấn/cập nhật coin và điểm xếp hạng.	Phần JDBC phù hợp vai trò. Vấn đề chủ yếu là nhiều nghiệp vụ khác nhau đang gọi trực tiếp Repository, đặc biệt từ Room.	Giữ file và các method truy vấn. Bảo đảm AuthService chịu trách nhiệm nghiệp vụ tài khoản; GameService điều phối nghiệp vụ thắng thua; Repository chỉ thực hiện lưu trữ.
source/server/src/main/java/com/cardgame/server/service/AuthService.java	Người 1	Đăng ký, đăng nhập, đổi mật khẩu, đăng xuất; phối hợp UserRepository, PasswordHasher, OnlineUsers.	Đã tách nghiệp vụ tài khoản khá rõ, nhưng Service trực tiếp tạo JSON response và gửi cho Client.	Giữ class. Có thể chuẩn hóa phần tạo response bằng tiện ích dùng chung, nhưng không cần tách riêng nếu chưa có nhu cầu lớn; tập trung giữ tất cả luật xác thực ở đây.
source/server/src/main/java/com/cardgame/server/service/CardService.java	Người 3	Tải danh mục thẻ, quản lý dữ liệu thẻ và cung cấp thông tin thẻ/bộ sưu tập cho Client.	Kết hợp tải dữ liệu, dữ liệu fallback hardcode và chuyển đối tượng thẻ thành JSON. Có nguy cơ dữ liệu fallback và insert.sql không đồng bộ.	Giữ class. Chuẩn hóa dữ liệu nguồn; xác định rõ fallback dùng khi nào; nếu cần thì chuyển ánh xạ response sang lớp tạo message trong service/ hoặc network/ hiện có.
source/server/src/main/java/com/cardgame/server/service/GameService.java	Người 3	Nhận các lệnh RPS, chọn lượt, mua thẻ, lật bài, dùng thẻ, bỏ qua lượt, trả lời khiên và rời trận.	Hiện chủ yếu lấy Room rồi gọi ngược các phương thức tương ứng; luật thật vẫn nằm trong Room.	Giữ class và các phương thức hiện tại. Từng bước chuyển logic từ Room vào đây hoặc một PvPGameService.java mới trong service/; không đổi tên các method mà MessageDispatcher đang gọi.
source/server/src/main/java/com/cardgame/server/service/HistoryService.java	Người 4	Nhận yêu cầu lịch sử và bảng xếp hạng rồi gửi kết quả cho Client.	Tầng Service đúng vị trí nhưng phụ thuộc JSON có sẵn do Repository tạo.	Giữ class. Chuyển sang nhận dữ liệu thuần từ Repository và xây dựng JSON response ở Service.
source/server/src/main/java/com/cardgame/server/service/RoomRegistry.java	Người 2	Quản lý danh sách phòng đang tồn tại trong bộ nhớ.	Đặt trong service/ nhưng bản chất là registry trạng thái; đây không phải lỗi nghiêm trọng.	Giữ package để tránh phá code. Làm rõ đây là kho trạng thái phòng trong bộ nhớ; hạn chế truy cập Map trực tiếp ngoài registry.
source/server/src/main/java/com/cardgame/server/service/RoomService.java	Người 2	Liệt kê phòng, tạo phòng, tham gia, kiểm tra điều kiện, sẵn sàng và rời phòng.	Đúng trách nhiệm phần lớn. Một số logic vòng đời phòng còn nằm trong Room, nên trách nhiệm vẫn chưa tập trung.	Giữ file. Chuyển dần quy trình create/join/leave/ready và xử lý phòng chờ ra đây; không đưa logic lật thẻ hay hiệu ứng thẻ vào RoomService.
source/server/src/main/java/com/cardgame/server/service/SoloService.java	Người 3 và 4	Kiểm tra tiến trình Solo, thời gian Server, phần thưởng, lưu thành tích và bảng xếp hạng.	Trộn nghiệp vụ tiến trình game, lưu record và response JSON. Ngoài ra, Server chưa xác minh từng cặp bài đã ghép đúng.	Giữ class. Người 3 phụ trách xác thực tiến trình/chính sách cấp độ; Người 4 phối hợp phần lưu thành tích và bảng xếp hạng. Tách response formatting khỏi Repository. Làm rõ giới hạn xác minh Solo trong tài liệu.
source/server/src/main/java/com/cardgame/server/util/Json.java	Dùng chung	Tạo và đọc các đối tượng JSON, tiện ích gửi/nhận thông điệp.	Đúng vai trò tiện ích. Việc tồn tại một bản riêng phía Client là phù hợp vì hai project Maven tách biệt.	Giữ nguyên.
source/server/src/main/java/com/cardgame/server/util/PasswordHasher.java	Người 1	Băm và kiểm tra mật khẩu; hỗ trợ định dạng hash hiện tại và nâng cấp hash cũ.	Đúng vai trò. Cần giữ thuật toán và định dạng hash tương thích với dữ liệu mẫu.	Giữ nguyên. Không chuyển xử lý mật khẩu vào Repository hoặc View.
source/server/src/main/resources/db.properties	Người 1; quản trị cấu hình dùng chung	Cấu hình kết nối MySQL và thông tin cổng Server.	Có mật khẩu thực tế trong file nằm trong ZIP. Đây là vấn đề bảo mật, không chỉ là code smell.	Không đưa file cấu hình thật vào bản nộp/repository. Xóa khỏi gói chia sẻ, giữ file mẫu, thay mật khẩu nếu đã từng bị lộ; xác minh lịch sử Git nếu cần.
source/server/src/main/resources/db.properties.example	Người 1, dùng chung	File mẫu để cấu hình kết nối MySQL.	Đúng vai trò.	Giữ nguyên. Đảm bảo giá trị mẫu là placeholder, không chứa credential thật.

2.6. Server – các file kiểm thử
Tên file & đường dẫn hiện tại	Thuộc phần việc của ai?	Chức năng đang đảm nhận	Vấn đề gặp phải	Đề xuất xử lý cụ thể
source/server/src/test/java/com/cardgame/server/network/ConcurrentConnectionTest.java	Người 1 và dùng chung	Kiểm tra nhiều Client kết nối, đăng ký/đăng nhập và gửi yêu cầu đồng thời.	Phụ thuộc Server và MySQL thật; việc chạy test không hoàn toàn độc lập với môi trường.	Giữ test. Người 1 kiểm thử kết nối và xác thực; cần mô tả điều kiện DB trước khi chạy.
source/server/src/test/java/com/cardgame/server/network/MultipleMatchTest.java	Người 3 và dùng chung	Kiểm tra nhiều trận PvP chạy song song.	Là test tích hợp, phụ thuộc luồng phòng, trận và cơ sở dữ liệu.	Giữ test. Người 3 chịu trách nhiệm bảo đảm luật trận và trạng thái không bị chia sẻ sai giữa các phòng.
source/server/src/test/java/com/cardgame/server/network/MultipleRoomTest.java	Người 2	Kiểm tra tạo và tham gia nhiều phòng cùng lúc.	Phụ thuộc Server đang chạy và dữ liệu MySQL phù hợp.	Giữ test. Người 2 sử dụng để kiểm tra tạo phòng, tham gia và cách ly trạng thái.
source/server/src/test/java/com/cardgame/server/network/RoomIsolationTest.java	Người 2 và 3	Kiểm tra sự kiện phòng A không bị gửi nhầm sang phòng B.	Test quan trọng cho cả quản lý phòng và đồng bộ trận.	Giữ test. Người 2 kiểm tra broadcast/lifecycle phòng; Người 3 kiểm tra các sự kiện gameplay không rò rỉ.
source/server/src/test/java/com/cardgame/server/network/TestClientSocket.java	Dùng chung	Bộ hỗ trợ test: kết nối TCP, gửi JSON, đăng ký/đăng nhập và quản lý socket test.	Đang đặt cạnh các test network, đúng vị trí; nhưng helper khởi chạy Server và phụ thuộc cấu hình DB.	Giữ file. Có thể tái sử dụng cho các test khác; bảo đảm test có cơ chế đóng socket và không để server test/port tồn tại ngoài ý muốn.


3. Danh sách file mới được đề xuất
Các file dưới đây là đề xuất tạo thêm, chưa được tạo trong ZIP. Tất cả đều nằm trong thư mục/package hiện có, không yêu cầu tạo package mới hoặc đổi tên class cũ.
3.1. Client – thêm trong client/controller/
File đề xuất	Mục đích	Thành viên
RoomController.java	Điều phối tạo phòng, tham gia, rời phòng, sẵn sàng và cập nhật danh sách phòng.	Người 2
PvpGameController.java	Điều phối thao tác bàn PvP, lật thẻ, sử dụng thẻ và cập nhật trạng thái tương tác.	Người 3
SoloGameController.java	Chuyển logic tạo bàn Solo, xáo bài, kiểm tra cặp, timer và tiến độ ra khỏi MainFrame.	Người 3
DataPageController.java	Điều phối yêu cầu lịch sử, bảng xếp hạng và bộ sưu tập; cập nhật DataPagePanel.	Người 4
ClientConnectionController.java	Quản lý luồng kết nối/reconnect và trạng thái kết nối ở tầng điều phối Client.	Dùng chung
AuthResponseHandler.java	Nhận và xử lý các phản hồi đăng nhập/đăng ký/đổi mật khẩu/đăng xuất.	Người 1
RoomResponseHandler.java	Xử lý các phản hồi về phòng và sảnh chờ.	Người 2
GameResponseHandler.java	Xử lý các message khởi đầu trận, lật bài, lượt chơi và hiệu ứng thẻ.	Người 3
DataResponseHandler.java	Xử lý lịch sử, bảng xếp hạng và dữ liệu bộ sưu tập.	Người 4

ServerMessageHandler.java vẫn giữ nguyên tên và phương thức công khai hiện có, làm nhiệm vụ nhận message rồi chuyển sang các handler tương ứng. Đây là cách chuyển đổi ít rủi ro hơn việc xóa file cũ và viết lại toàn bộ nơi gọi.
3.2. Client – thêm trong client/view/components/
File đề xuất	Mục đích
WrapLayout.java	Dùng chung layout tự xuống dòng, thay cho các class InlineWrapLayout đang nằm trong Panel.
CenterFitLayout.java	Dùng chung layout căn giữa và co giãn, thay cho các helper nhúng trong Login/Register/Waiting.
WrappedLabel.java	Dùng chung JLabel hỗ trợ xuống dòng, thay cho helper tương ứng trong MainFrame và các Panel.
ScrollableFitPanel.java	Chứa logic trang co giãn/hiển thị thanh cuộn đang nằm trong InlineFitPage của MainFrame.

Không nhất thiết tạo cả bốn file nếu có helper nào chỉ được dùng đúng một nơi. Mục đích là tránh mỗi người tự viết một phiên bản layout gần giống nhau.
3.3. Server – thêm trong server/service/ và server/model/
File đề xuất	Vị trí	Mục đích
PvPGameService.java	server/service/	Nhận phần logic PvP hiện đang nằm trong Room: lật bài, kiểm tra lượt, hiệu ứng thẻ, timeout và kết thúc trận.
MatchHistoryEntry.java	server/model/	DTO dữ liệu lịch sử trận đấu trả từ Repository cho Service.
LeaderboardEntry.java	server/model/	DTO dữ liệu xếp hạng PvP.
SoloRecordEntry.java	server/model/	DTO dữ liệu thành tích Solo/bảng xếp hạng Solo.

Nếu muốn giảm số file mới, có thể chuyển logic vào GameService.java hiện có thay vì tạo PvPGameService.java. Tôi nghiêng về phương án giữ GameService làm API điều phối hiện tại và tách PvPGameService chỉ khi phần logic được chuyển ra quá lớn.
3.4. Network – chuẩn hóa giao thức
Có thể thêm ProtocolMessageType.java trong các thư mục client/network/ và server/network/ để tránh nhiều chuỗi message bị viết rải rác.

Ví dụ các nhóm hằng số:
- Authentication: LOGIN, REGISTER, CHANGE_PASSWORD, LOGOUT.
- Room: CREATE_ROOM, JOIN_ROOM, LEAVE_ROOM, READY, UNREADY.
- Gameplay: FLIP, USE_CARD, SKIP_CARD, SHIELD_RESPONSE.
- History/statistics: HISTORY, LEADERBOARD, SOLO_LEADERBOARD, CARD_COLLECTION.
Do Client và Server là hai Maven project độc lập, hai file định nghĩa hằng số riêng là chấp nhận được. Cần bảo đảm nội dung hai bên tương thích với PROTOCOL.md.

4. Phân công file theo 4 thành viên sau khi tái cấu trúc
Đây là phương án phân công đề xuất dựa trên code hiện tại, chưa phải phân công bắt buộc.
Thành viên	Nhóm file chính nên sở hữu	Phần cần phối hợp
Người 1 – Tài khoản	LoginPanel, RegisterPanel, LoginController, ChangePasswordDialog, NetworkClient (phần giao thức chung), AuthService, UserRepository, PasswordHasher, User, OnlineUsers, phần AuthResponseHandler.	MainFrame, ServerMessageHandler, MessageDispatcher, ClientHandler, DatabaseConfig, schema.sql.
Người 2 – Phòng chơi	LobbyPanel, WaitingPanel, RoomInfo, RoomController, RoomService, RoomRegistry, phần quản lý phòng trong Room, RoomResponseHandler.	MainFrame, ServerMessageHandler, ClientHandler, RoomIsolationTest, MultipleRoomTest.
Người 3 – Gameplay	PvPGamePanel, SoloGamePanel, CardTile, CardPurchaseDialog, CardUseDialog, RpsDialog, OrderChoiceDialog, PvpGameController, SoloGameController, Card, Match, CardRepository, CardService, GameService, phần gameplay của Room.	GameResult, GameRepository, SoloService, ClientHandler, schema.sql, MultipleMatchTest.
Người 4 – Kết quả/Thống kê	DataPagePanel, MatchResultDialog, MatchCancelledDialog, SoloResultDialog, DataPageController, HistoryService, GameRepository (lịch sử/xếp hạng), SoloRecordRepository, GameResult (khai thác dữ liệu kết quả), DataResponseHandler.	MainFrame, ServerMessageHandler, SoloService, UserRepository, schema.sql, insert.sql.

Các file không nên giao độc quyền cho một người:
- MainFrame.java: là lớp tích hợp UI và điều phối ứng dụng. Không nên để một thành viên duy nhất gánh toàn bộ nội dung. Mỗi người chỉ nên thay đổi phần đã tách ra, còn MainFrame giữ vai trò kết nối các màn hình.
- ServerMessageHandler.java: mỗi thành viên sở hữu handler của nhóm message mình phụ trách; một người quản lý facade và tích hợp.
- Room.java: Người 2 phụ trách vòng đời phòng; Người 3 phụ trách trạng thái và luật trận. Không để hai người sửa cùng một khối logic mà không phân định method.
- GameRepository.java: Người 3 phụ trách lưu kết quả trận và transaction phục vụ gameplay; Người 4 phụ trách dữ liệu lịch sử và bảng xếp hạng.
- schema.sql và insert.sql: thay đổi của mỗi người phải được thống nhất vì các bảng liên hệ với nhau.

5. Thứ tự refactor khuyến nghị
Không nên tách đồng thời tất cả file lớn. Với dự án đang cần giữ luồng chạy và tránh xung đột giữa thành viên, thứ tự nên là:
Ưu tiên	Công việc	File trọng tâm	Mục tiêu
P0 – Bắt buộc	Loại credential thật khỏi ZIP/repository; kiểm tra và thay mật khẩu DB nếu đã chia sẻ.	db.properties, .gitignore	Xử lý rủi ro bảo mật trước khi tiếp tục chia sẻ code.
P0 – Bắt buộc	Sửa hướng dẫn chạy, đường dẫn và tài liệu mẫu Client/Server.	README.md, các README module, PROTOCOL.md	Người kiểm tra có thể chạy đúng theo hướng dẫn.
P1 – Rất cao	Tách logic khỏi MainFrame.	MainFrame.java, thư mục client/controller/	Giảm xung đột Git, giúp 4 thành viên làm việc độc lập.
P1 – Rất cao	Tách nghiệp vụ PvP khỏi Room.	Room.java, GameService.java, RoomService.java	Khôi phục ranh giới Model–Service.
P1 – Cao	Tách message handler theo chức năng.	ServerMessageHandler.java	Phân công rõ message của từng người.
P2 – Cao	Tách dữ liệu SQL khỏi JSON response.	GameRepository.java, SoloRecordRepository.java, các DTO mới	Làm rõ Repository–Service và dễ giải thích luồng dữ liệu.
P2 – Trung bình	Tách helper giao diện trùng lặp.	LoginPanel, RegisterPanel, WaitingPanel, LobbyPanel, MainFrame	Giảm code lặp, dễ bảo trì UI.
P3 – Sau cùng	Chuẩn hóa tên message, kiểm thử và dữ liệu mẫu.	ProtocolMessageType, PROTOCOL.md, pom.xml, insert.sql, test	Giảm lỗi do lệch giao thức và xác nhận hành vi sau khi tách.

Nguyên tắc quan trọng trong từng lần chuyển đổi: giữ lại class, package và các method cũ ở bước đầu; chuyển phần triển khai sang class mới; để method cũ gọi lại class mới nếu cần. Chỉ xóa wrapper khi toàn bộ nơi gọi đã được chuyển và test xác nhận không còn phụ thuộc. Cách này hạn chế phá luồng đang chạy và giảm xung đột giữa các thành viên.
6. Kết luận và tiêu chí duyệt phương án
Theo tôi, bạn không cần thay toàn bộ kiến trúc hoặc chuyển sang mô hình nhiều module phức tạp hơn. Cây thư mục hiện tại đủ để triển khai việc tách tầng. Vấn đề chính là một số class đang vượt quá trách nhiệm ban đầu của chúng.

Nên duyệt trước 4 quyết định sau:
1. MainFrame vẫn tồn tại và giữ vai trò khung giao diện, nhưng không còn chứa logic nghiệp vụ Solo, PvP, thống kê và reconnect.
2. Room vẫn tồn tại như đối tượng quản lý trạng thái phòng, nhưng không trực tiếp gửi JSON, gọi SQL hoặc giữ toàn bộ xử lý gameplay.
3. ServerMessageHandler vẫn tồn tại làm điểm nhận message, nhưng chuyển xử lý từng nhóm chức năng sang handler riêng trong client/controller/.
4. Repository trả về dữ liệu, Service quyết định nghiệp vụ và tạo phản hồi, thay vì Repository trực tiếp tạo JSON dành cho Client.
Một điểm tôi muốn nhấn mạnh: độ dài file không phải tiêu chí duy nhất để quyết định tách. IconPainter.java dài 751 dòng nhưng tập trung vào vẽ biểu tượng; ngược lại, Room.java ngắn hơn MainFrame nhưng có mức độ phụ thuộc chéo cao hơn nhiều. Vì mục tiêu của bạn là dễ bảo trì và vấn đáp, nên nên ưu tiên tách theo trách nhiệm và luồng xử lý, không phải cứ file trên 300 dòng là chia nhỏ.

Tôi chưa chạy bộ mvn test trong báo cáo này. Các test hiện tại là test tích hợp có phụ thuộc MySQL, cấu hình db.properties và port mạng; trước khi dùng kết quả test để xác nhận refactor, cần kiểm tra môi trường và cấu hình JUnit trong server/pom.xml.

Đề xuất chốt: ưu tiên duyệt phương án tách MainFrame, Room và ServerMessageHandler trước. Đây là ba điểm ảnh hưởng lớn nhất đến khả năng phân chia công việc của cả nhóm; các file còn lại có thể được giữ ổn định trong đợt refactor đầu tiên.