# Quản lý cửa hàng phụ kiện xe máy

Ứng dụng Spring Boot + Salespoint với giao diện Thymeleaf tiếng Việt. README này mô tả các chức năng đã có trong code: đăng nhập/phân quyền nhân viên, quản lý phụ kiện và loại xe, quản lý tồn và nhập hàng, cảnh báo tồn thấp, tra cứu bảo hành, và báo cáo sản phẩm bán chạy dựa trên đơn Salespoint đã hoàn tất. Chức năng tạo giỏ hàng, lập đơn/checkout, thanh toán và xem lịch sử đơn chưa thuộc phần triển khai hiện tại; vì vậy các chức năng cần dữ liệu bán hàng chỉ có kết quả thực tế sau khi module bán hàng tạo đơn phù hợp.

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

## Chức năng đã hoàn thành

### Đăng nhập và phân quyền

- Đăng nhập/đăng xuất bằng tài khoản nhân viên; không có đăng ký khách hàng.
- Có hai vai trò: Quản lý (`MANAGER`) và Nhân viên bán hàng (`SALES_STAFF`). Mật khẩu được Salespoint mã hóa khi tạo tài khoản.
- Quyền được kiểm tra phía máy chủ: cả hai vai trò được tra cứu sản phẩm, xem tồn và tra cứu bảo hành; chỉ Quản lý được thay đổi catalog, nhập kho và mở báo cáo bán chạy.

### Quản lý phụ kiện và loại xe

- Tại `/products`, tra cứu theo mã hoặc tên và lọc theo loại xe tương thích.
- Thông tin phụ kiện gồm mã, tên, thương hiệu, loại phụ kiện, giá, thời hạn bảo hành, loại xe tương thích/dùng chung, trạng thái đang bán và ngưỡng cảnh báo tồn. Mã là duy nhất; giá phải lớn hơn 0; bảo hành và ngưỡng cảnh báo không âm.
- Quản lý có thể thêm, sửa hoặc ngừng bán phụ kiện. Phụ kiện gắn với một hoặc nhiều loại xe, hoặc được đánh dấu dùng chung. Dữ liệu loại xe mẫu gồm xe tay ga, xe số, xe côn tay và xe máy điện.

### Tồn kho và nhập hàng — EX-05

- Tại `/stock`, nhân viên xem tồn hiện tại và ngưỡng cảnh báo. Chỉ Quản lý được lập phiếu tại `/stock/import` hoặc mở `/stock/imports` và `/stock/imports/{code}`; quyền được kiểm tra phía máy chủ.
- Một phiếu có một hoặc nhiều dòng phụ kiện đã tồn tại. Phiếu rỗng, mã không hợp lệ và số lượng không phải số nguyên dương bị từ chối. Mã phiếu, thời gian nghiệp vụ, người lập từ tài khoản đăng nhập, sản phẩm và số lượng được lưu.
- `InventoryService` tăng tồn bằng `UniqueInventory` và lưu mọi dòng phiếu trong cùng transaction; nếu thao tác lưu thất bại, transaction rollback cả phiếu và tồn. Mỗi dòng lưu snapshot tồn sau khi nhập; dòng lịch sử cũ không có snapshot thì giao diện báo không có dữ liệu thay vì suy diễn tồn quá khứ.
- Lịch sử phiếu được nhóm theo mã, sắp xếp mới nhất trước; có trang chi tiết theo mã và trả về 404 khi không tìm thấy. Danh sách rỗng hiển thị “Chưa có phiếu nhập”.
- `LowStockListener` nhận `OrderCompleted` sau commit, đọc tồn đã được Salespoint xử lý rồi ghi cảnh báo `WARN` nếu tồn không vượt ngưỡng riêng của phụ kiện. Listener chỉ cảnh báo, không tự trừ kho.

### Tra cứu bảo hành — EX-04

- Cả Quản lý và Nhân viên tra cứu tại `/warranty` theo mã hoặc tên phụ kiện.
- Khi đơn hoàn tất, hệ thống lưu snapshot mã, tên, thời hạn bảo hành và ngày bắt đầu; ngày hết hạn được tính từ snapshot tại thời điểm đó, không lấy thời hạn catalog hiện tại để suy ngược.
- Nếu chưa có giao dịch/snapshot bán hàng, trang báo chưa đủ dữ liệu và không bịa ngày bán hoặc ngày hết hạn. Kết quả cần dữ liệu đơn do module bán hàng tạo.

### Thống kê sản phẩm bán chạy — EX-06

- Chỉ Quản lý xem `/statistics/best-selling`.
- Báo cáo đọc chi tiết `OrderLine` từ các đơn Salespoint có trạng thái `COMPLETED`, cộng số lượng theo sản phẩm và sắp xếp giảm dần. Sản phẩm đồng số lượng được cùng thứ hạng; sản phẩm chưa bán không xuất hiện.
- Báo cáo hiện tính toàn bộ thời gian: Salespoint có ngày tạo đơn nhưng không lưu thời điểm hoàn tất riêng để lọc chính xác theo ngày. Khi chưa có đơn hoàn tất phù hợp, trang báo không có dữ liệu. Chức năng này không thay thế màn hình bán hàng hoặc tạo dữ liệu giao dịch.

## Lưu trữ và dữ liệu mẫu

- H2 lưu dạng file tại `db/phukienxemay.mv.db`; JPA dùng `spring.jpa.hibernate.ddl-auto=update` để tạo/cập nhật bảng mà không xóa dữ liệu hiện có. Test dùng H2 trong bộ nhớ riêng.
- Tài khoản, loại xe, phụ kiện mẫu và tồn ban đầu chỉ được tạo theo điều kiện khởi tạo để tránh nhân bản khi khởi động lại ứng dụng. Tồn mẫu được lưu thành các phiếu nhập.

## Kiểm thử

Chạy toàn bộ kiểm thử bằng Maven Wrapper (`mvnw.cmd test` trên Windows). EX-05 được kiểm thử với phiếu nhiều dòng, dữ liệu không hợp lệ, quyền quản lý, lịch sử/chi tiết, snapshot tồn sau nhập và rollback transaction. Không có kết quả kiểm thử giả định nào được ghi trong tài liệu.

## Sơ đồ và bản nháp

- [Use Case tổng quát](use-case.uxf)
- [Analysis Class](analysis-class.uxf)
- [Sequence nhập hàng](sequence-stock-import.uxf)
- [Design Class — Observer](design-class-observer.uxf)
- [ERD](erd.uxf)
- [Bản nháp thuyết minh](architecture-draft.md)
