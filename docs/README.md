# Quản lý cửa hàng phụ kiện xe máy

Ứng dụng Spring Boot + Salespoint, giao diện Thymeleaf tiếng Việt. Phạm vi đã triển khai trong bản này gồm đăng nhập/phân quyền, quản lý phụ kiện và loại xe, xem tồn kho, nhập hàng, lưu phiếu nhập, cảnh báo tồn thấp, tra cứu bảo hành và thống kê sản phẩm bán chạy từ dữ liệu đơn Salespoint. Giỏ hàng, bán hàng và lịch sử đơn thuộc phần việc riêng; chưa có luồng giao diện bán hàng để phát sinh dữ liệu giao dịch.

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

Mở <http://localhost:8080>. Đăng nhập tại `/login`. Ứng dụng dùng H2 dạng file tại `db/phukienxemay.mv.db` (đường dẫn tương đối từ thư mục chạy). Hibernate/JPA dùng `spring.jpa.hibernate.ddl-auto=update` để tạo các bảng còn thiếu và giữ dữ liệu hiện có; không chạy file SQL tham khảo vào database ứng dụng. Test dùng database H2 trong bộ nhớ riêng, không ghi vào file này. Không chia sẻ thông tin tài khoản mẫu trên môi trường thật.

## Tài khoản mẫu

| Tên đăng nhập | Mật khẩu ban đầu | Vai trò |
| --- | --- | --- |
| `manager` | `manager123` | Quản lý (`MANAGER`) |
| `sales` | `sales123` | Nhân viên bán hàng (`SALES_STAFF`) |

Salespoint mã hóa mật khẩu khi tạo `UserAccount`. Hai tài khoản mẫu chỉ được tạo khi bảng tài khoản rỗng; đổi mật khẩu trước khi triển khai hoặc dùng dữ liệu thật.

## Dữ liệu mẫu

- Loại xe: xe tay ga (`SCOOTER`), xe số (`UNDERBONE`), xe côn tay (`MANUAL_CLUTCH`), xe máy điện (`ELECTRIC`).
- Phụ kiện và tồn khởi tạo: `HELMET-001` (15), `GLOVE-001` (10), `LOCK-001` (5), `PHONE-001` (8).
- Tồn ban đầu được ghi thành các phiếu nhập mẫu. Tài khoản mẫu chỉ tạo khi bảng tài khoản rỗng; loại xe chỉ thêm nếu mã chưa có; catalog phụ kiện chỉ tạo mẫu khi chưa có phụ kiện; phiếu nhập khởi tạo chỉ được ghi khi chưa có phiếu nào và đủ các phụ kiện mẫu.

## Phân quyền và thao tác

- Cả hai vai trò đăng nhập, tra cứu/lọc phụ kiện tại `/products`, xem tồn/lịch sử nhập tại `/stock` và tra cứu bảo hành tại `/warranty`.
- Tra cứu bảo hành nhận mã hoặc tên phụ kiện; dữ liệu ngày bắt đầu và ngày hết hạn chỉ hiển thị sau khi có sự kiện hoàn tất đơn lưu snapshot bảo hành. Sản phẩm chưa có giao dịch được báo chưa đủ dữ liệu, không suy diễn ngày bảo hành từ catalog.
- Chỉ Quản lý xem `/statistics/best-selling`; báo cáo cộng số lượng từ chi tiết các đơn Salespoint có trạng thái hoàn tất, không dùng tồn kho. Báo cáo bao quát toàn bộ thời gian vì Salespoint hiện không lưu thời điểm hoàn tất riêng; khi chưa có đơn phù hợp, trang báo không có dữ liệu. Chức năng cần luồng bán hàng tạo đơn trước khi có số liệu thực tế.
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
