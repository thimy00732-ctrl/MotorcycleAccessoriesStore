# Quản lý cửa hàng phụ kiện xe máy

Ứng dụng Spring Boot + Salespoint, giao diện Thymeleaf tiếng Việt. Phạm vi đã triển khai trong bản này gồm đăng nhập/phân quyền, quản lý phụ kiện và loại xe, xem tồn kho, nhập hàng, lưu phiếu nhập, và listener cảnh báo tồn thấp. Giỏ hàng, bán hàng và lịch sử đơn thuộc phần việc riêng; các lớp Salespoint liên quan chỉ xuất hiện trong sơ đồ để mô tả điểm tích hợp, chưa có luồng giao diện tương ứng.

## Yêu cầu

- JDK 25.
- Git và kết nối Internet để Maven Wrapper tải các dependency lần đầu.
- Không cần cài Maven riêng; repository có Maven Wrapper.

## Chạy ứng dụng

Từ thư mục gốc của repository, trên Windows:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Mở <http://localhost:8080>. Đăng nhập tại `/login`. Cơ sở dữ liệu mặc định là H2 nhúng; cấu hình lưu dữ liệu dạng file có sẵn dưới dạng chú thích trong `src/main/resources/application.properties` (`jdbc:h2:./db/phukienxemay`). Bỏ chú thích các dòng cấu hình đó nếu cần lưu dữ liệu qua lần chạy; không chia sẻ thông tin tài khoản mẫu trên môi trường thật.

## Tài khoản mẫu

| Tên đăng nhập | Mật khẩu ban đầu | Vai trò |
| --- | --- | --- |
| `manager` | `manager123` | Quản lý (`MANAGER`) |
| `sales` | `sales123` | Nhân viên bán hàng (`SALES_STAFF`) |

Salespoint mã hóa mật khẩu khi tạo `UserAccount`. Tài khoản mẫu được tạo nếu chưa tồn tại; đổi mật khẩu trước khi triển khai hoặc dùng dữ liệu thật.

## Dữ liệu mẫu

- Loại xe: xe tay ga (`SCOOTER`), xe số (`UNDERBONE`), xe côn tay (`MANUAL_CLUTCH`), xe máy điện (`ELECTRIC`).
- Phụ kiện và tồn khởi tạo: `HELMET-001` (15), `GLOVE-001` (10), `LOCK-001` (5), `PHONE-001` (8).
- Tồn ban đầu được ghi thành các phiếu nhập mẫu. Bộ dữ liệu được tạo khi khởi động nếu catalog chưa có phụ kiện.

## Phân quyền và thao tác

- Cả hai vai trò đăng nhập, tra cứu/lọc phụ kiện tại `/products` và xem tồn/lịch sử nhập tại `/stock`.
- Chỉ Quản lý thêm, sửa, ngừng bán phụ kiện và ghi nhận nhập hàng tại `/stock`.
- Số lượng nhập phải là số nguyên dương. Ghi nhận phiếu nhập và tăng tồn được thực hiện trong cùng transaction.
- `LowStockListener` nhận `OrderCompleted` sau khi transaction hoàn tất, đọc tồn đã được Salespoint cập nhật rồi ghi cảnh báo `WARN` khi tồn nhỏ hơn hoặc bằng ngưỡng của phụ kiện. Listener không tự trừ tồn. Hiện chưa có luồng bán hàng trong giao diện để phát sinh sự kiện này; listener được kiểm thử bằng sự kiện giả lập.

## Kiểm thử

Chạy toàn bộ kiểm thử bằng `.\mvnw.cmd test` (hoặc lệnh ở phần Chạy ứng dụng). Không có ảnh chụp hoặc kết quả kiểm thử giả định nào được đính kèm.

## Sơ đồ và bản nháp

- [Use Case tổng quát](use-case.uxf)
- [Analysis Class](analysis-class.uxf)
- [Sequence nhập hàng](sequence-stock-import.uxf)
- [Design Class — Observer](design-class-observer.uxf)
- [ERD](erd.uxf)
- [Bản nháp thuyết minh](architecture-draft.md)
