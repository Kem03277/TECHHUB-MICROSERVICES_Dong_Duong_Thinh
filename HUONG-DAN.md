# TechHub • User API cho nhánh Thinh

## Chạy riêng trên Windows

1. Giải nén vào thư mục mới. Mở thư mục chứa pom.xml và Run-Local.ps1. Cần JDK 21 đầy đủ, MySQL đang chạy và mạng để tải Maven lần đầu.
2. Trong MySQL Workbench chạy lệnh dưới đây. Nếu đã có dữ liệu quan trọng hãy sao lưu hoặc thử trên database riêng trước vì Hibernate tự cập nhật bảng. Không cần chạy lại script INSERT mẫu.

~~~sql
CREATE DATABASE IF NOT EXISTS techhub_user CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
~~~

3. Mở PowerShell ở thư mục gốc. Kiểm tra java -version và javac -version. Chạy từng lệnh.

~~~powershell
.\user-service\mvnw.cmd -f .\user-service\pom.xml clean test
.\Run-Local.ps1
~~~

Nếu Windows chặn script, mở file bằng trình soạn thảo, đọc rồi chạy nội dung trong PowerShell từ thư mục gốc (bỏ dòng Set-Location). Mặc định MySQL localhost cổng 3306, user root. Có thể đặt $env:SPRING_DATASOURCE_USERNAME và $env:SPRING_DATASOURCE_URL trước khi chạy. Script hỏi mật khẩu MySQL, host SMTP, email gửi và mật khẩu ứng dụng SMTP. Dùng máy chủ hỗ trợ STARTTLS cổng 587, ví dụ smtp.gmail.com nếu tài khoản hỗ trợ mật khẩu ứng dụng. Không gửi bí mật cho người khác hoặc commit chúng. Script tạo JWT_SECRET ngẫu nhiên nếu chưa đặt, chỉ nghe localhost và tắt Eureka. Dừng bằng Ctrl+C.

## Test bằng Postman

Import TechHub.postman_collection.json. Mở Variables của collection, dùng giá trị local, không đồng bộ mật khẩu và JWT lên workspace chung. Không chạy cả collection liên tục vì phải lấy OTP và đổi tài khoản.

- Điền email thật và password từ 12 đến 128 ký tự. Gửi 01, lấy mã 6 số trong email điền vào otp, gửi 02 rồi 03. Đăng nhập tự lưu token và id. Hai user mẫu cũ không có mật khẩu nên cần đăng ký bằng email mới.
- Gửi 04–06. PUT profile thay cả tên và điện thoại. Không cho đổi email hoặc quyền qua profile. GET theo ID chỉ cho chính chủ hoặc ADMIN.
- Dùng email khác đăng ký tài khoản quản trị qua 01 và 02, sau đó thay email trong SQL dưới đây bằng email vừa xác thực. Kiểm tra đúng một dòng cập nhật. Đăng nhập 03 với tài khoản này để lưu adminToken. Giữ id của USER cần thử.

~~~sql
UPDATE techhub_user.users SET admin=1, token_version=token_version+1
WHERE email='admin@example.org' AND password_hash IS NOT NULL;
~~~

- Gửi 07–11. Danh sách và tìm kiếm dùng page từ 0, size từ 1 đến 100. q tìm theo tên, email hoặc điện thoại. Kết quả có content, page, size, totalElements, totalPages. Không khóa ADMIN. Sau 10, thử 04 với token cũ phải nhận 401. Sau 11 đăng nhập USER lại.
- 12 logout tất cả thiết bị. Đăng nhập lại trước 13, nhập currentPassword qua biến password và đặt newPassword. Sau 13 cập nhật password rồi đăng nhập lại. Khi quên mật khẩu dùng 14, điền otp mới và newPassword rồi 15. Mã RESET không dùng cho SIGNUP. Reset không mở khóa.
- 400 dữ liệu hoặc OTP sai, 401 đăng nhập hoặc token không hợp lệ, 403 thiếu quyền hoặc sai mật khẩu hiện tại, 404 không tìm thấy, 409 email trùng, 429 chờ một phút, 503 kiểm tra SMTP. 204 thành công không có nội dung. 202 yêu cầu gửi mã đã được chấp nhận.
- JWT Bearer 15 phút. Mật khẩu băm PBKDF2. OTP một lần, hết hạn sau 5 phút hoặc 5 lần sai. Giới hạn gửi 1 lần/email/phút và 20 lần/IP/phút, đăng nhập 10 lần/email/phút và 60 lần/IP/phút. Bộ nhớ giới hạn và OTP chỉ dành cho một instance, khởi động lại sẽ mất. Dùng kho chung khi chạy nhiều instance. Sau gateway, giới hạn IP có thể dùng chung cho nhiều người.
- Kiểm thử tự động dùng H2 và mail giả. Trước triển khai thật cần thử MySQL, SMTP, HTTPS, quản lý khóa dùng chung an toàn và rà soát phiên bản dependency.

## Ghép bài nhóm

Chép user-service (bỏ target) vào nhánh Thinh sau khi sao lưu thay đổi riêng. Dùng pom.xml gốc đi kèm nếu nhánh thiếu file này. Khi ghép main giữ pom.xml gốc đủ module của main. Gateway đã có đường dẫn /api/users/**. Khi chạy nhóm cần bật Eureka và cấu hình địa chỉ mạng phù hợp thay vì dùng script local.

Order-service trên main đang gọi GET /api/users/{id} không gửi JWT. Chưa sửa module đó trong nhánh này. Nếu dùng Spring MVC đồng bộ, có thể thêm tham số @RequestHeader("Authorization") String authorization vào phương thức getUserById của UserClient rồi truyền Bearer từ request đặt hàng vào tham số đó. Chỉ chuyển token tới user-service đáng tin cậy. Kiểm tra đơn thuộc đúng người đăng nhập, xử lý 401/403 từ Feign và thử lại luồng đặt hàng. Không mở công khai API chi tiết để né lỗi quyền.
