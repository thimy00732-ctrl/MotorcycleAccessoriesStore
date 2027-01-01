# Bản nháp thuyết minh kiến trúc

> Nội dung này là bản nháp cho báo cáo, không thay đổi báo cáo gốc. Giỏ hàng, đơn hàng và lịch sử đơn được thể hiện như các điểm tích hợp Salespoint, không phải chức năng đã hoàn thành trong phạm vi hiện tại.

## Salespoint Catalog

Danh mục sử dụng `AccessoryCatalog`, kế thừa `Catalog<Accessory>` của Salespoint. `Accessory` kế thừa `Product`, bổ sung mã duy nhất, thương hiệu, loại phụ kiện, thời hạn bảo hành, các loại xe tương thích, cờ dùng chung, trạng thái kinh doanh và ngưỡng cảnh báo. `VehicleType` là entity riêng; quan hệ nhiều-nhiều cho phép một phụ kiện tương thích với nhiều loại xe. `AccessoryService` thực hiện tra cứu theo mã/tên, lọc theo xe, tạo/cập nhật/ngừng bán và khởi tạo bản ghi tồn kho bằng `UniqueInventory`.

Giá được lưu bằng `MonetaryAmount` theo VND và phải lớn hơn 0. Mã được chuẩn hóa chữ hoa; bảo hành và ngưỡng cảnh báo không được âm. Không có đăng ký khách hàng.

## Salespoint Inventory và nhập hàng

Tồn kho được giữ trong `UniqueInventory<UniqueInventoryItem>` của Salespoint. Theo EX-05, `InventoryService.importStock` xác thực toàn bộ danh sách dòng trước, sau đó cộng tồn từng phụ kiện qua `UniqueInventoryItem.increaseQuantity` và lưu các dòng `StockImport` có chung mã phiếu trong cùng transaction. Nếu lưu phiếu hoặc cập nhật tồn lỗi, transaction rollback toàn bộ. Mỗi dòng lưu sản phẩm, số lượng và snapshot tồn sau nhập; dữ liệu cũ chưa có snapshot được hiển thị là chưa có dữ liệu, không suy ra từ tồn hiện tại.

`InventoryController` cung cấp màn hình xem tồn, lập phiếu nhiều dòng, lịch sử `/stock/imports` và chi tiết `/stock/imports/{code}`. Chỉ `MANAGER` được nhập kho hoặc xem lịch sử/chi tiết; mọi route này có kiểm tra quyền phía máy chủ. Danh sách được nhóm theo mã phiếu, xếp mới nhất trước; mã không tồn tại trả 404. `LegacyStockImportDataInitializer` gán mã riêng cho các dòng cũ chưa có mã, nhưng không tạo snapshot lịch sử giả. Bộ dữ liệu khởi tạo tiếp tục dùng `InitialStockDataInitializer`.

## User Accounts

`StaffAccountDataInitializer` tạo hai tài khoản mẫu bằng `UserAccountManagement`: `manager` với role `MANAGER`, và `sales` với role `SALES_STAFF`. API tạo tài khoản Salespoint nhận `UnencryptedPassword` và lưu password đã mã hóa. Cấu hình Spring Security yêu cầu đăng nhập cho các route nghiệp vụ; `@PreAuthorize` giới hạn các thao tác ghi. Không có endpoint đăng ký công khai.

## LowStockListener (Observer)

`LowStockListener` lắng nghe `OrderEvents.OrderCompleted` bằng `@TransactionalEventListener(phase = AFTER_COMMIT)`. Trong transaction đọc mới, listener lấy các dòng hàng của đơn, tìm phụ kiện và lượng còn trong `UniqueInventory`, rồi so với ngưỡng riêng của phụ kiện. Khi `tồn <= ngưỡng`, listener phát log cảnh báo mức `WARN`; sản phẩm hoặc bản ghi tồn không tìm thấy được ghi log rõ ràng. Listener chỉ đọc, không trừ hoặc cộng tồn.

Việc giảm kho thuộc listener nội bộ `InventoryOrderEventListener` của Salespoint khi đơn hoàn tất. Kiểm thử phát `OrderCompleted` trong transaction và xác nhận lượng tồn đã bị Salespoint trừ trước khi ứng dụng ghi cảnh báo. Chưa có controller/service bán hàng trong phạm vi này để phát sinh đơn từ giao diện.

## Tra cứu bảo hành

`WarrantyRecordListener` nhận `OrderCompleted` trước khi transaction commit và lưu `WarrantyRecord` cho mỗi phụ kiện trong đơn khi trạng thái đơn là `COMPLETED` (bỏ qua event do hủy đơn). Bản ghi chụp mã, tên, số tháng bảo hành và ngày bắt đầu tại thời điểm hoàn tất; ngày hết hạn được tính từ snapshot này, không dựa trên thời hạn catalog có thể đã thay đổi. `WarrantyRecordService` tìm theo mã/tên hiện tại hoặc snapshot đã bán. Sản phẩm chưa có giao dịch vẫn có thể được tìm thấy nhưng chỉ hiển thị thời hạn catalog và thông báo chưa có dữ liệu bán hàng; không tạo ngày bán giả định. Hai role nhân viên dùng giao diện `/warranty`.

## Thống kê sản phẩm bán chạy

`BestSellingProductService` đọc các đơn bằng `OrderManagement.findBy(OrderStatus.COMPLETED)`, cộng `OrderLine.getQuantity()` theo mã định danh sản phẩm và sắp xếp giảm dần; các sản phẩm bằng số lượng cùng thứ hạng. Báo cáo chỉ hiển thị sản phẩm đã phát sinh bán. Vì Salespoint lưu ngày tạo đơn nhưng không lưu thời điểm hoàn tất riêng, `/statistics/best-selling` hiển thị toàn bộ thời gian, không giả định ngày tạo là ngày hoàn tất. Chỉ `MANAGER` được phép xem; số liệu chỉ xuất hiện khi module bán hàng tạo các đơn hoàn tất có chi tiết.

## 6.1. Tài khoản và phân quyền

Hệ thống có hai role nghiệp vụ: Quản lý và Nhân viên bán hàng. Người dùng đăng nhập qua Spring Security form login; mọi request nghiệp vụ cần xác thực. Cả hai role được xem catalog và tồn kho; chỉ Quản lý được sửa catalog hoặc nhập hàng. Phân quyền được đặt trên controller/server, không dựa vào việc ẩn nút trong giao diện. Mật khẩu mẫu được mã hóa bởi tích hợp Salespoint khi tạo tài khoản.

## 6.2. Quản lý phụ kiện và kho

Quản lý tra cứu phụ kiện theo mã/tên và lọc theo loại xe; có thể thêm, sửa hoặc ngừng bán. Phụ kiện có mã duy nhất, giá dương, bảo hành và ngưỡng tồn không âm. Với EX-05, Quản lý lập phiếu nhập có một hoặc nhiều dòng; phiếu rỗng, sản phẩm không có trong catalog và số lượng không dương bị từ chối. `/stock` hiển thị tồn hiện tại và ngưỡng cảnh báo; lịch sử/chi tiết phiếu chỉ dành cho Quản lý. Tồn sau nhập trên chi tiết chỉ lấy từ snapshot được ghi tại lúc nhập.

Khi Salespoint phát sự kiện hoàn tất đơn, `LowStockListener` đọc lượng tồn mới sau khi Salespoint đã xử lý kho. Nếu lượng tồn không vượt ngưỡng của phụ kiện, hệ thống ghi cảnh báo. Listener không thực hiện nghiệp vụ bán hàng thay cho module Salespoint.

## Chương 7. Kiểm thử và đánh giá

Các kiểm thử tích hợp bao phủ quyền đăng nhập/ghi, dữ liệu catalog, số lượng nhập bằng 0 hoặc âm, tồn sau nhập, việc lưu phiếu nhập và cảnh báo khi phát sự kiện hoàn tất đơn. Kiểm thử listener xác nhận tồn được trừ đúng một lần bởi xử lý kho của Salespoint; ứng dụng chỉ đọc kết quả và phát cảnh báo. Chạy kiểm thử bằng `.\mvnw.cmd test`; chỉ ghi kết quả trong báo cáo khi có log chạy thực tế tương ứng.

Các chức năng giỏ hàng, thanh toán và lịch sử đơn chưa được triển khai trong nhánh này. Tra cứu bảo hành phụ thuộc sự kiện `OrderCompleted` do Salespoint phát ra khi đơn hoàn tất; bản ghi bảo hành dùng `WarrantyRecord` riêng, không thay thế `Order` hay `OrderLine`. Thống kê bán chạy đọc `Order` và `OrderLine` hiện có, không triển khai checkout. Salespoint `Cart`, `CartItem`, `Order`, `OrderLine` và `OrderManagement` là các điểm tích hợp; không có lớp `SaleOrder` tự viết trong code hiện tại.
