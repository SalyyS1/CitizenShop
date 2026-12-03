# Tích hợp

[Trang chủ](index.md)

## Vault và PlayerPoints

- **Vault** (bắt buộc, kèm một plugin kinh tế) cung cấp chi phí và phần thưởng bằng tiền.
- **PlayerPoints** (tùy chọn) cung cấp chi phí và phần thưởng bằng điểm. Không có PlayerPoints thì giao dịch bằng điểm bị tắt và console báo `PlayerPoints not found! Point trading will be disabled.`

Tiền, điểm, túi đồ và kho ExtraStorage là các hệ thống riêng, không có giao dịch nguyên tử chung. Nếu một bước không xác nhận được, xem [Giao dịch chưa được xác nhận](xu-ly-su-co.md#giao-dịch-chưa-được-xác-nhận).

## MMOItems

Cần MMOItems và MythicLib. Khi có MMOItems, console báo `MMOItems found - MMOItems trade items follow the MMOItems config.`

- MMOItem trong giao dịch được so theo TYPE + ID, và được tạo theo cấu hình MMOItems hiện tại. Shop hiện bản xem trước, rồi tạo vật phẩm mới trước khi thu phí. Nếu không tạo được phần thưởng, plugin từ chối cả giao dịch và không trừ gì của người chơi.
- Trong trình chỉnh sửa, nút **Thêm từ MMOItems** mở danh sách loại, rồi danh sách vật phẩm, giống `/mi browse`. Click trái thêm vào Yêu cầu, click phải thêm vào Phần thưởng, giữ Shift để thêm cả stack, bấm lại cùng món để tăng số lượng.
- Click vào một MMOItem trong túi đồ khi đang sửa sẽ chép bản gốc sạch theo TYPE + ID.
- Ô lưu kiểu cũ có thể được gắn đúng MMOItem bằng **Soi nguyên liệu** (xem [Tạo giao dịch](tao-giao-dich.md#soi-nguyên-liệu)).

### Chuyển đồ cũ: `/ct convertmmo`

Dành cho danh mục cũ lưu bản sao của MMOItems như vật phẩm thường.

1. Chạy `/ct convertmmo` để xem trước. Plugin quét `trades.yml`, nhận món theo tên đã bỏ màu rồi tới lore, và liệt kê món sẽ chuyển, món trùng tên nhiều MMOItems (bị bỏ qua, cần sửa tay bằng menu) và món không có MMOItems cùng tên. Danh sách đầy đủ ghi trong console với tiền tố `[convertmmo]`. Lệnh này không thay đổi gì.
2. Kiểm tra danh sách, rồi chạy `/ct convertmmo confirm`. Plugin quét lại, sao lưu `trades.yml` thành `trades.yml.backup-...` trong cùng thư mục, rồi chuyển và lưu.

- Đồ không có tên riêng không bị đụng tới.
- `confirm` bị từ chối khi còn lỗi nạp dữ liệu; sửa lỗi trước (xem [Xử lý sự cố](xu-ly-su-co.md)).
- Lệnh báo lỗi nếu MMOItems chưa cài hoặc chưa bật.

## ExtraStorage

Hỗ trợ ExtraStorage 3.16.1 và 3.16.2. Khởi động lại server sau khi cài hoặc thay file JAR ExtraStorage. Plugin kết nối với ExtraStorage ở lần đầu shop cần tới kho của một người chơi (người có quyền dùng kho), không phải lúc khởi động. Khi đó console báo `ExtraStorage <phiên bản> hook enabled.` nếu thành công, hoặc `ExtraStorage hook unavailable; using inventory only: ...` nếu phiên bản đang cài không tương thích. Không có ExtraStorage tương thích thì shop chỉ dùng túi đồ.

### Cách hoạt động

- **Lấy nguyên liệu**: lấy từ thanh đồ nhanh và túi đồ trước, thiếu mới lấy từ kho đang bật của chính người chơi. Tooltip mũi tên cho biết sẽ lấy bao nhiêu từ kho. Đồ custom trong kho chỉ dùng được nếu ExtraStorage dựng lại được món đó và CitizenShop xác nhận khớp.
- **Cất phần thưởng**: phần thưởng thường đủ điều kiện được cất vào kho trước. Nếu bật `OnlyStoreWhenInvFull` trong ExtraStorage, phần thưởng vào túi trước và chỉ phần dư mới được cất. Phần thưởng có dữ liệu riêng (MMOItems, đồ có enchant và tương tự) không bao giờ được cất, vì ExtraStorage chỉ lưu mã và số lượng.
- Shop tôn trọng world bị chặn, danh sách đồ cấm và danh sách cho phép (nếu bật) của ExtraStorage. Không dùng kho của người khác, không tự thêm bộ lọc.

### Quyền và điều kiện (của ExtraStorage)

| Chức năng | Cần |
| --- | --- |
| Dùng kho trong shop | `exstorage.command.player.open` |
| Cất phần thưởng | Thêm `exstorage.storage.pickup`, `PickupToStorage` đang bật, món có trong bộ lọc của người chơi, kho còn chỗ. |

### Cài đặt

Trong `trade-settings.yml`, chạy `/ct reload` sau khi sửa:

| Khóa | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `trade.extra-storage.withdraw` | `true` | Lấy nguyên liệu từ kho sau túi đồ. |
| `trade.extra-storage.deposit` | `true` | Cất phần thưởng đủ điều kiện vào kho. |
| `trade.extra-storage.max-trades-per-click` | `128` | Giới hạn số lượt mỗi lần Shift + click khi kho đang dùng (1 đến 1024). |

Nếu `trade-settings.yml` bị lỗi lúc khởi động, plugin tạm tắt cả lấy nguyên liệu và cất phần thưởng qua kho cho tới khi bạn sửa file và chạy `/ct reload` thành công.

### Kiểm tra trong game

1. Cất một phần nguyên liệu vanilla (đã có trong bộ lọc) vào kho, giữ phần còn lại trong túi.
2. Mở shop, rê chuột lên mũi tên để xem số sẽ lấy từ kho.
3. Đổi thử, rồi so số dư ở cả túi đồ và kho.
4. Đổi một phần thưởng vanilla đã lọc và một phần thưởng custom; kiểm tra món custom vào túi và còn nguyên dữ liệu.
