# Cài đặt và nâng cấp

[Trang chủ](index.md)

## Cài mới

1. Cài Vault, một plugin kinh tế (ví dụ EssentialsX), và Citizens và/hoặc FancyNpcs.
2. Đặt file JAR CitizenShop vào thư mục `plugins` của server.
3. Khởi động lại server.
4. Tùy chọn: cài PlayerPoints, MMOItems (kèm MythicLib) hoặc ExtraStorage, rồi khởi động lại.

## Lần khởi động đầu tiên

Khi khởi động, CitizenShop kiểm tra theo thứ tự và tự tắt nếu thiếu một mục, kèm dòng báo lỗi trong console:

| Kiểm tra | Dòng console khi lỗi |
| --- | --- |
| Vault đang bật | `Vault is not enabled! Plugin disabled.` |
| Citizens hoặc FancyNpcs đang bật và tương thích | `Neither Citizens nor FancyNpcs is enabled and compatible! Plugin disabled.` |
| Có plugin kinh tế qua Vault | `Economy system not found! Plugin disabled.` |

Thiếu PlayerPoints chỉ là cảnh báo: `PlayerPoints not found! Point trading will be disabled.`

Khi khởi động thành công, console in `NPC plugins: ...` với danh sách plugin NPC đang dùng, và `CitizenShop has been enabled!`.

## Thư mục dữ liệu

Các file nằm trong `plugins/CitizenShop/`:

| File | Nội dung | Ai sửa |
| --- | --- | --- |
| `config.yml` | Thông báo gửi cho người chơi | Bạn |
| `gui.yml` | Tiêu đề, vật phẩm và bố cục các menu | Bạn |
| `trade-settings.yml` | Debug khớp vật phẩm và cài đặt ExtraStorage | Bạn |
| `trades.yml` | Danh mục giao dịch | Trình chỉnh sửa trong game |
| `trades.yml.backup-...` | Bản sao lưu do `/ct convertmmo confirm` tạo | Plugin |

- Ba file cấu hình được tạo từ bản mặc định nếu chưa có. Plugin không bao giờ ghi đè file đã tồn tại.
- `trades.yml` được tạo rỗng nếu chưa có.
- Nên tạo và sửa giao dịch bằng menu trong game (xem [Tạo giao dịch](tao-giao-dich.md)) thay vì sửa tay `trades.yml`.

Bản mặc định của các file cấu hình: [source/src/main/resources](https://github.com/SalyyS1/CitizenShop/tree/main/source/src/main/resources).

## Nâng cấp

1. Sao lưu thư mục `plugins/CitizenShop/`.
2. Thay file JAR cũ bằng file mới (chỉ để một file JAR CitizenShop trong `plugins`).
3. Khởi động lại server.

File cấu hình cũ được giữ nguyên. Khóa nào mới có trong bản mới mà file của bạn chưa có thì plugin dùng giá trị mặc định; muốn chỉnh khóa đó, chép nó từ bản mặc định vào file của bạn rồi chạy `/ct reload`.

Giao dịch Citizens từ các bản trước vẫn dùng được: khóa trong `trades.yml` vẫn là ID số của NPC.

Nếu sau khi khởi động có cảnh báo nạp dữ liệu, xem [Xử lý sự cố](xu-ly-su-co.md).
