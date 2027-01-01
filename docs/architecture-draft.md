# Bản nháp thuyết minh kiến trúc

> Nội dung này là bản nháp cho báo cáo, không thay đổi báo cáo gốc. Giỏ hàng, đơn hàng và lịch sử đơn được thể hiện như các điểm tích hợp Salespoint, không phải chức năng đã hoàn thành trong phạm vi hiện tại.

## Salespoint Catalog

Danh mục sử dụng `AccessoryCatalog`, kế thừa `Catalog<Accessory>` của Salespoint. `Accessory` kế thừa `Product`, bổ sung mã duy nhất, thương hiệu, loại phụ kiện, thời hạn bảo hành, các loại xe tương thích, cờ dùng chung, trạng thái kinh doanh và ngưỡng cảnh báo. `VehicleType` là entity riêng; quan hệ nhiều-nhiều cho phép một phụ kiện tương thích với nhiều loại xe. `AccessoryService` thực hiện tra cứu theo mã/tên, lọc theo xe, tạo/cập nhật/ngừng bán và khởi tạo bản ghi tồn kho bằng `UniqueInventory`.

Giá được lưu bằng `MonetaryAmount` theo VND và phải lớn hơn 0. Mã được chuẩn hóa chữ hoa; bảo hành và ngưỡng cảnh báo không được âm. Không có đăng ký khách hàng.

## Salespoint Inventory và nhập hàng

Tồn kho được giữ trong `UniqueInventory<UniqueInventoryItem>` của Salespoint. `InventoryService.importStock` kiểm tra số lượng dương, tra cứu phụ kiện, cộng lượng hàng qua `UniqueInventoryItem.increaseQuantity`, rồi lưu `StockImport` gồm phụ kiện, lượng nhập, thời điểm nghiệp vụ và tài khoản nhân viên. Hai thao tác nằm trong cùng transaction để tránh phiếu nhập không khớp tồn.

`InventoryController` cung cấp màn hình xem tồn và nhập hàng. Quyền nhập được kiểm tra phía máy chủ; chỉ `MANAGER` được POST `/stock/import`. Nhân viên bán hàng chỉ xem. Bộ dữ liệu khởi tạo dùng `InitialStockDataInitializer` để ghi tồn ban đầu thành phiếu nhập mẫu.

## User Accounts

`StaffAccountDataInitializer` tạo hai tài khoản mẫu bằng `UserAccountManagement`: `manager` với role `MANAGER`, và `sales` với role `SALES_STAFF`. API tạo tài khoản Salespoint nhận `UnencryptedPassword` và lưu password đã mã hóa. Cấu hình Spring Security yêu cầu đăng nhập cho các route nghiệp vụ; `@PreAuthorize` giới hạn các thao tác ghi. Không có endpoint đăng ký công khai.

## LowStockListener (Observer)

`LowStockListener` lắng nghe `OrderEvents.OrderCompleted` bằng `@TransactionalEventListener(phase = AFTER_COMMIT)`. Trong transaction đọc mới, listener lấy các dòng hàng của đơn, tìm phụ kiện và lượng còn trong `UniqueInventory`, rồi so với ngưỡng riêng của phụ kiện. Khi `tồn <= ngưỡng`, listener phát log cảnh báo mức `WARN`; sản phẩm hoặc bản ghi tồn không tìm thấy được ghi log rõ ràng. Listener chỉ đọc, không trừ hoặc cộng tồn.

Việc giảm kho thuộc listener nội bộ `InventoryOrderEventListener` của Salespoint khi đơn hoàn tất. Kiểm thử phát `OrderCompleted` trong transaction và xác nhận lượng tồn đã bị Salespoint trừ trước khi ứng dụng ghi cảnh báo. Chưa có controller/service bán hàng trong phạm vi này để phát sinh đơn từ giao diện.

## 6.1. Tài khoản và phân quyền

Hệ thống có hai role nghiệp vụ: Quản lý và Nhân viên bán hàng. Người dùng đăng nhập qua Spring Security form login; mọi request nghiệp vụ cần xác thực. Cả hai role được xem catalog và tồn kho; chỉ Quản lý được sửa catalog hoặc nhập hàng. Phân quyền được đặt trên controller/server, không dựa vào việc ẩn nút trong giao diện. Mật khẩu mẫu được mã hóa bởi tích hợp Salespoint khi tạo tài khoản.

## 6.2. Quản lý phụ kiện và kho

Quản lý tra cứu phụ kiện theo mã/tên và lọc theo loại xe; có thể thêm, sửa hoặc ngừng bán. Phụ kiện có mã duy nhất, giá dương, bảo hành và ngưỡng tồn không âm. Quản lý lập phiếu nhập với số lượng nguyên dương; transaction cập nhật `UniqueInventory` và lưu `StockImport` đồng thời. Màn hình kho hiển thị lượng còn, ngưỡng cảnh báo và lịch sử phiếu nhập.

Khi Salespoint phát sự kiện hoàn tất đơn, `LowStockListener` đọc lượng tồn mới sau khi Salespoint đã xử lý kho. Nếu lượng tồn không vượt ngưỡng của phụ kiện, hệ thống ghi cảnh báo. Listener không thực hiện nghiệp vụ bán hàng thay cho module Salespoint.

## Chương 7. Kiểm thử và đánh giá

Các kiểm thử tích hợp bao phủ quyền đăng nhập/ghi, dữ liệu catalog, số lượng nhập bằng 0 hoặc âm, tồn sau nhập, việc lưu phiếu nhập và cảnh báo khi phát sự kiện hoàn tất đơn. Kiểm thử listener xác nhận tồn được trừ đúng một lần bởi xử lý kho của Salespoint; ứng dụng chỉ đọc kết quả và phát cảnh báo. Chạy kiểm thử bằng `.\mvnw.cmd test`; chỉ ghi kết quả trong báo cáo khi có log chạy thực tế tương ứng.

Các chức năng giỏ hàng, thanh toán, đơn hàng và lịch sử đơn chưa được triển khai trong nhánh này. Salespoint `Cart`, `CartItem`, `Order`, `OrderLine` và `OrderManagement` được nêu trong sơ đồ như các lớp tích hợp dự kiến; không có lớp `SaleOrder` tự viết trong code hiện tại.
