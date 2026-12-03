# Cấu hình

[Trang chủ](index.md)

Các file nằm trong `plugins/CitizenShop/`. Bản mặc định đầy đủ, kèm chú thích: [source/src/main/resources](https://github.com/SalyyS1/CitizenShop/tree/main/source/src/main/resources). Trang này chỉ giải thích các khóa quan trọng; giá trị mặc định chính xác luôn là bản trong file mặc định.

## Quy tắc chung

- Mã màu dùng ký tự `&` (ví dụ `&a`, `&l`).
- Khóa nào bị thiếu trong file của bạn thì plugin dùng giá trị mặc định.
- Giá trị sai kiểu (ví dụ chữ ở chỗ cần số, danh sách ở chỗ cần chuỗi) là lỗi nạp dữ liệu. Xem [Xử lý sự cố](xu-ly-su-co.md).

## config.yml

Chứa các thông báo gửi cho người chơi, nằm dưới `messages:`. Sửa nội dung trong dấu ngoặc kép; giữ nguyên các biến trong ngoặc nhọn như `{amount}`, `{count}`, `{name}` để plugin điền số liệu.

Một số thông báo nên biết:

| Khóa | Khi nào hiện |
| --- | --- |
| `no-permission` | Thiếu quyền dùng lệnh hoặc shop. |
| `unknown-command` | Gõ lệnh con không tồn tại. Nội dung mặc định nhắc `/ct help`. File `config.yml` tạo từ bản cũ có thể vẫn ghi `/cs`; sửa lại thành `/ct help`. |
| `trade-settlement-failed` | Kết quả giao dịch chưa được xác nhận. Xem [Xử lý sự cố](xu-ly-su-co.md#giao-dịch-chưa-được-xác-nhận). |
| `data-issues-warning` | Admin vào game khi đang có lỗi nạp dữ liệu. |

Nội dung của `/ct help` không lấy từ `config.yml`. Nếu `config.yml` cũ của bạn còn các khóa `help-*`, `debug-*` hoặc `error-loading-npcs`, có thể xóa đi vì plugin không dùng đến; để lại cũng không gây lỗi.

## gui.yml

Tiêu đề, vật phẩm, tên nút và vị trí ô của mọi menu. Mỗi menu là một mục cấp cao:

| Mục | Menu |
| --- | --- |
| `npc-shop` | Shop người chơi thấy khi click phải vào NPC |
| `npc-selection` | Menu chọn NPC (`/ct`) |
| `npc-trade-management` | Menu quản lý giao dịch của một NPC |
| `trade-edit` | Trình chỉnh sửa giao dịch |
| `mmoitems-browser` | Trình duyệt MMOItems trong trình chỉnh sửa |

### Bố cục shop (`npc-shop`)

| Khóa | Ý nghĩa |
| --- | --- |
| `title`, `size` | Tiêu đề và kích thước menu. `size` là bội số của 9, từ 9 tới 54. |
| `trade-rows` | Mỗi mục là một giao dịch trên một trang: `required` (các ô hiện chi phí), `arrow` (ô mũi tên, `-1` để ẩn), `reward` (ô người chơi bấm để đổi). Thêm hoặc bớt mục để đổi số giao dịch mỗi trang. Mặc định có 6 mục. |
| `arrow-item.show-availability` | `true` (mặc định): mũi tên hiện chi phí một lượt và số còn thiếu. |
| `remember-last-page` | Mặc định cho người chơi chưa bấm nút **Giữ trang**: `false` (mặc định) là luôn mở trang 1, `true` là nhớ trang cũ. |
| `control-panel.<nút>.slot` | Vị trí các nút `prev-page`, `next-page`, `page-info`, `player-info`, `help`, `remember-page-toggle`, `close`. Đặt `-1` để ẩn nút. |
| `decorative.background` | Kính nền; chỉ để trang trí, bấm vào không có tác dụng. |

Mặc định nút **Giữ trang** (`remember-page-toggle`) dùng chung ô với nút **Trang Trước**: chỉ hiện ở trang 1, sang trang khác thì nhường chỗ cho nút Trang Trước.

### Quy tắc vị trí ô

- Ô hợp lệ là 0 đến 53. Ô nằm ngoài kích thước menu sẽ không hiện.
- Ô giao dịch và ô nút điều khiển không được trùng nhau. Bố cục trùng ô là lỗi.
- Nếu bố cục sai: lúc khởi động, plugin dùng toàn bộ `gui.yml` mặc định trong RAM và báo lỗi; lúc `/ct reload`, plugin từ chối và giữ bố cục đang chạy.

## trade-settings.yml

| Khóa | Mặc định | Ý nghĩa |
| --- | --- | --- |
| `trade.debug-nbt-matching` | `false` | Ghi chi tiết so khớp vật phẩm ra console. Chỉ bật khi cần tìm lỗi. |
| `trade.extra-storage.withdraw` | `true` | Lấy nguyên liệu từ kho ExtraStorage sau túi đồ. |
| `trade.extra-storage.deposit` | `true` | Cất phần thưởng đủ điều kiện vào kho ExtraStorage. |
| `trade.extra-storage.max-trades-per-click` | `128` | Số lượt tối đa mỗi lần Shift + click khi kho đang dùng. Giá trị ngoài khoảng 1 đến 1024 bị kẹp về khoảng đó. |

Chi tiết ExtraStorage: [Tích hợp](tich-hop.md#extrastorage).

## trades.yml

Danh mục giao dịch, do trình chỉnh sửa trong game ghi. Không cần sửa tay. Khóa cấp cao là NPC (xem [NPC](npc.md#khóa-giao-dịch-trong-tradesyml)), bên trong là ID giao dịch.

## Tải lại

`/ct reload` (quyền `citizenshop.reload`) đọc lại cả bốn file cùng lúc:

- Thành công: áp dụng cấu hình và danh mục mới, xóa cảnh báo nạp dữ liệu cũ, mở lại chức năng lưu giao dịch.
- Thất bại (file sai cú pháp, sai kiểu, bố cục sai, hoặc thiếu file): không thay đổi gì, cấu hình và danh mục đang chạy được giữ nguyên. Chạy `/ct status` để xem lỗi.
- Khi tải lại thành công, mọi menu CitizenShop đang mở bị đóng và bản nháp chưa lưu trong trình chỉnh sửa bị bỏ. Hãy lưu giao dịch trước khi tải lại.

Nếu bạn xóa một file cấu hình, `/ct reload` sẽ thất bại; khởi động lại server để plugin tạo lại file mặc định.
