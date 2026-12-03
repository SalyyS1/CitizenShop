# Tạo và quản lý giao dịch

[Trang chủ](index.md)

Mọi thao tác ở trang này cần quyền `citizenshop.admin`. Tên nút dưới đây là tên mặc định trong `gui.yml`; nếu bạn đã đổi tên hoặc vị trí nút trong file đó, menu sẽ khác tương ứng.

## Mở menu quản lý

Có hai cách:

- Gõ `/ct` để mở menu **Chọn NPC để chỉnh sửa**. Menu liệt kê mọi NPC của Citizens và FancyNpcs (Citizens trước theo ID số, sau đó FancyNpcs theo tên), kèm trạng thái đã cấu hình hay chưa và số giao dịch. Click trái vào một NPC để mở menu quản lý của NPC đó.
- Shift + click trái vào NPC **đã có giao dịch** để mở thẳng menu quản lý. NPC chưa có giao dịch thì phải đi qua `/ct`.

## Menu quản lý của một NPC

| Thao tác | Kết quả |
| --- | --- |
| Click **Thêm giao dịch mới** | Mở trình chỉnh sửa cho giao dịch mới. Lore của nút cho biết ID mới (số nguyên dương nhỏ nhất chưa dùng). |
| Click trái vào một giao dịch | Mở trình chỉnh sửa giao dịch đó. |
| Click phải vào một giao dịch | Xóa giao dịch ngay, không hỏi lại. |
| Shift + click trái vào một giao dịch | Đổi ID: nhập số nguyên dương mới trong chat, hoặc gõ `cancel`. ID đã tồn tại sẽ bị từ chối. |
| Click **Sắp xếp lại ID** | Đánh lại ID mọi giao dịch của NPC thành 1, 2, 3... theo thứ tự hiện tại. |
| Click **Quay lại** | Về menu chọn NPC. |

Thứ tự giao dịch trong shop đi theo ID, nên đổi ID là cách sắp xếp lại vị trí.

## Trình chỉnh sửa giao dịch

Bên trái là các ô **Yêu cầu** (chi phí), bên phải là các ô **Phần thưởng**. Mặc định mỗi bên có 9 ô vật phẩm.

### Thêm vật phẩm

- Click trái vào một món trong túi đồ của bạn: thêm 1 cái vào Yêu cầu.
- Click phải: thêm 1 cái vào Phần thưởng.
- Giữ Shift khi click: lấy số lượng của cả stack.
- Món trong túi không bị lấy đi; plugin chỉ chép bản sao.
- Hết ô trống ở bên đã chọn thì plugin báo và không thêm.

### Sửa ô vật phẩm đã thêm

- Click trái vào ô: nhập số lượng mới trong chat (từ 1 tới kích thước stack tối đa của món đó), hoặc gõ `cancel`.
- Click phải vào ô: xóa ô khỏi bản nháp.

### Tiền và điểm

Có bốn ô riêng: tiền yêu cầu, điểm yêu cầu, tiền thưởng, điểm thưởng.

- Click trái: nhập số trong chat, hoặc gõ `cancel`. Tiền nhận số thập phân không âm; điểm nhận số nguyên không âm.
- Click phải: xóa (đặt về 0).

Điểm cần PlayerPoints; xem [Tích hợp](tich-hop.md#vault-và-playerpoints).

### Thêm từ MMOItems

Nút **Thêm từ MMOItems** chỉ hiện khi server có MMOItems. Chi tiết ở [Tích hợp](tich-hop.md#mmoitems).

### Soi nguyên liệu

Dùng để kiểm tra một món của người chơi có được nhận cho một ô yêu cầu hay không.

1. Click **Soi nguyên liệu** (cần ít nhất một ô yêu cầu).
2. Chọn ô yêu cầu muốn thử.
3. Click trái vào món trong túi đồ của bạn. Menu cho biết món đó khớp hay bị từ chối, và lý do nếu bị từ chối. Có thể thử liên tiếp nhiều món.
4. Nếu ô yêu cầu là đồ lưu kiểu cũ (chưa gắn MMOItem) và món thử là MMOItem có template còn tồn tại, nút **Gắn ô này với MMOItem đang thử** sẽ hiện. Bấm để thay ô đó bằng đúng MMOItem, rồi bấm **Lưu giao dịch** để áp dụng.

### Tạo bậc tiếp theo

Dùng để tạo nhanh chuỗi nâng cấp (ví dụ: đổi A lấy B, rồi đổi B lấy C).

- Nút chỉ dùng được khi giao dịch đang sửa đã được lưu và có phần thưởng vật phẩm.
- Nếu bản nháp đang có thay đổi chưa lưu, plugin đề nghị lưu công thức nguồn trước.
- Chọn phần thưởng làm nguyên liệu mới, chọn ô yêu cầu cần thay (hoặc thêm ô mới nếu còn chỗ), xem trước, rồi bấm **Tạo bản nháp bậc mới**.
- Bản nháp mới giữ các nguyên liệu khác, tiền và điểm yêu cầu, nhưng bỏ trống phần thưởng. Bạn thêm phần thưởng rồi lưu; giao dịch mới nhận ID chưa dùng tiếp theo.

### Lưu

- Click **Lưu giao dịch** để ghi vào `trades.yml` và quay về menu quản lý.
- Giao dịch phải có ít nhất một yêu cầu (vật phẩm, tiền hoặc điểm) và ít nhất một phần thưởng.
- Nếu giao dịch đã bị người khác sửa, đổi ID hoặc xóa trong lúc bạn đang sửa, plugin từ chối lưu. Quay lại menu và mở bản mới nhất.
- Nếu lưu bị khóa do lỗi nạp dữ liệu, xem [Xử lý sự cố](xu-ly-su-co.md#khóa-lưu-giao-dịch).
- Bấm **Quay lại** hoặc đóng menu mà không lưu thì bản nháp bị bỏ.

## Người chơi giao dịch thế nào

- Click phải vào NPC đã có giao dịch để mở shop. Chuyển trang bằng các nút điều khiển.
- Click trái vào ô phần thưởng: đổi một lượt.
- Shift + click trái vào ô phần thưởng: đổi nhiều lượt nhất có thể. Mỗi lần bấm tạo tối đa 1.024 mục phần thưởng vật phẩm (ví dụ: giao dịch có 2 ô phần thưởng vật phẩm thì tối đa 512 lượt), luôn ít nhất một lượt. Khi ExtraStorage đang hoạt động, giới hạn `max-trades-per-click` của nó cũng áp dụng.
- Rê chuột lên mũi tên để xem chi phí cho một lượt và món còn thiếu (tắt được trong `gui.yml`).
- Nếu túi đồ đầy, phần thưởng vật phẩm còn dư rơi xuống đất cạnh người chơi.
- Nếu danh mục thay đổi khi shop đang mở, người chơi được báo xem lại trước khi đổi tiếp.
- Nút **Giữ trang** (mặc định chỉ hiện ở trang 1) cho từng người chơi chọn mở lại shop ở trang đang xem hay luôn về trang 1.

## Khớp vật phẩm

Plugin dùng một quy tắc cố định, không có chế độ để chọn:

- **MMOItems**: chỉ so TYPE + ID. Ngọc, nâng cấp, chỉ số và lore bị thay đổi được bỏ qua.
- **Vật phẩm khác**: mọi thứ trên món của shop phải có y hệt trên món của người chơi; món của người chơi chỉ được có thêm (ví dụ dòng lore của AdvancedEnchantments). Cụ thể: cùng material và CustomModelData, tên giống y cả màu, đủ các dòng lore của shop đúng màu và đúng thứ tự, enchant của shop với cấp bằng hoặc cao hơn, không hư hơn món của shop, và toàn bộ dữ liệu ẩn (NBT) của món shop với cùng giá trị. Chỉ bỏ qua chi phí sửa đe và attribute modifier có giá trị 0.
- Ô lưu kiểu cũ có tên và lore cũng nhận MMOItem nếu material và tên (bỏ màu, không phân biệt hoa thường) xác định đúng một template MMOItems. Nếu trùng nhiều template, hãy gắn đúng ID bằng **Soi nguyên liệu** hoặc thêm lại từ MMOItems.

Không chắc vì sao một món bị từ chối: dùng **Soi nguyên liệu**, hoặc bật `trade.debug-nbt-matching` (xem [Cấu hình](cau-hinh.md#trade-settingsyml)).
