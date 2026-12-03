# Xử lý sự cố

[Trang chủ](index.md)

## Cảnh báo nạp dữ liệu

CitizenShop không ghi đè file bị lỗi. Khi đọc file thất bại, plugin vẫn chạy và báo lỗi thay vì mất dữ liệu:

| Trường hợp | Plugin làm gì |
| --- | --- |
| Một giao dịch trong `trades.yml` không hợp lệ (ví dụ thiếu chi phí hoặc phần thưởng) | Bỏ qua giao dịch đó khi khởi động, vẫn nạp các giao dịch hợp lệ, và khóa lưu. |
| Không đọc được `trades.yml` như một danh mục | Khởi động nhưng chưa có giao dịch nào, và khóa lưu. |
| `config.yml`, `gui.yml` hoặc `trade-settings.yml` lỗi | Dùng toàn bộ giá trị mặc định của file đó trong RAM. |
| `trade-settings.yml` lỗi | Như trên, và tạm tắt lấy nguyên liệu và cất phần thưởng qua ExtraStorage. |

Người có `citizenshop.admin` hoặc `citizenshop.reload` nhận cảnh báo khi vào game (thông báo `data-issues-warning`) cùng lỗi đầu tiên.

### Cách sửa

1. Chạy `/ct status` để xem danh sách lỗi. Nhiều lỗi thì xem tiếp bằng `/ct status 2`, `/ct status 3`...
2. Sao lưu file được báo trong `plugins/CitizenShop/`.
3. Sửa mục bị lỗi.
4. Chạy `/ct reload`.

Tải lại thành công sẽ xóa cảnh báo và mở lại chức năng lưu. Tải lại thất bại thì giữ nguyên trạng thái đang chạy, và `/ct status` hiện lỗi đang chặn việc tải lại.

### Khóa lưu giao dịch

Khi `trades.yml` có lỗi nạp, mọi thao tác ghi danh mục (lưu, xóa, đổi ID, sắp xếp lại, `/ct convertmmo confirm`) đều bị từ chối, kèm thông báo `data-issues-trades-read-only`. Đây là cố ý: nếu cho lưu, plugin sẽ ghi đè các giao dịch lỗi mà nó không đọc được. Sửa lỗi theo các bước trên để mở khóa.

Nếu lưu thất bại mà không có lỗi nạp (thông báo `editor-save-failed` hoặc `trade-change-save-failed`), plugin không ghi được file; kiểm tra quyền ghi thư mục và dung lượng ổ đĩa, xem chi tiết trong console.

## Giao dịch chưa được xác nhận

Người chơi có thể nhận thông báo `trade-settlement-failed` (mặc định: "Chưa xác nhận được kết quả giao dịch. Đừng thử lại; hãy liên hệ quản trị viên để đối soát."). Điều này xảy ra khi một bước thanh toán hoặc trao thưởng không xác nhận được, vì tiền, điểm, túi đồ và kho là các hệ thống riêng.

**Đừng cho người chơi thử lại và đừng hoàn tiền ngay.** Làm theo thứ tự:

1. Tìm dòng lỗi trong console dạng `Trade for <UUID> (<số lượt> exchanges): ...; reconcile before retrying` (hoặc dòng có `reconcile before reimbursing the player` với ExtraStorage). Dòng này cho biết người chơi, số lượt và bước bị lỗi.
2. Đối chiếu số dư tiền, điểm, túi đồ và kho ExtraStorage của người chơi với giao dịch đó.
3. Chỉ bù phần thực sự thiếu.

Thông báo `trade-extra-storage-pending` (chưa xác nhận được vật phẩm gửi vào kho) xử lý tương tự: kiểm tra console và kho của người chơi.

## Vấn đề thường gặp

| Vấn đề | Cần kiểm tra |
| --- | --- |
| Plugin tự tắt khi khởi động | Đọc dòng lỗi trong console. Cần Vault, một plugin kinh tế, và Citizens hoặc FancyNpcs đang bật. Xem [Cài đặt](cai-dat.md#lần-khởi-động-đầu-tiên). |
| Console báo `Could not load CitizenShop data; plugin disabled` | Đọc chi tiết lỗi đi kèm trong console. |
| NPC không mở shop | NPC đã có giao dịch chưa; khóa trong `trades.yml` là ID Citizens hoặc `fancynpcs-<id>`; người chơi có cả `citizenshop.use` và `citizentrade.use`. |
| NPC có giao dịch không chạy lệnh click của plugin NPC | Đúng thiết kế, xem [NPC](npc.md#thao-tác-với-npc). |
| Shift + click trái vào NPC không mở menu quản lý | Cần `citizenshop.admin` và NPC phải có giao dịch. NPC mới thì dùng `/ct`. |
| Shop FancyNpcs không hoạt động | Xem console có dòng `has an unsupported API` không. Xem [NPC](npc.md#fancynpcs). |
| Giao dịch bằng tiền lỗi | Vault và plugin kinh tế đang chạy; xem lỗi kinh tế trong console. |
| Giao dịch bằng điểm không có | PlayerPoints đã cài và bật chưa. |
| Vật phẩm của người chơi không được nhận | Dùng **Soi nguyên liệu** trong trình chỉnh sửa; đối chiếu [quy tắc khớp vật phẩm](tao-giao-dich.md#khớp-vật-phẩm); bật `trade.debug-nbt-matching` nếu cần. |
| Không lưu được giao dịch | Xem [Khóa lưu giao dịch](#khóa-lưu-giao-dịch) và `/ct status`. |
| Không lưu được vì "Trade đã được sửa..." | Giao dịch đã bị đổi ở nơi khác trong lúc bạn sửa. Quay lại menu và mở bản mới nhất. |
| Không dùng được kho ExtraStorage trong shop | Xem [ExtraStorage](tich-hop.md#extrastorage): phiên bản, quyền, cài đặt `withdraw`/`deposit`. |
| Menu báo bố cục không hợp lệ (`gui-invalid-layout`) | Console có dòng cảnh báo bắt đầu bằng `gui.yml` chỉ ra khóa bị lỗi. Đối chiếu [quy tắc vị trí ô](cau-hinh.md#quy-tắc-vị-trí-ô) và `/ct status`. |
