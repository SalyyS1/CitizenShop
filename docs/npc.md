# NPC: Citizens và FancyNpcs

[Trang chủ](index.md)

CitizenShop cần ít nhất một trong hai plugin NPC: Citizens hoặc FancyNpcs. Có thể bật cả hai cùng lúc; menu `/ct` liệt kê NPC của cả hai (Citizens trước theo ID số, sau đó FancyNpcs theo tên).

## Thao tác với NPC

Áp dụng như nhau cho Citizens và FancyNpcs, và chỉ với NPC **đã có giao dịch**:

| Thao tác | Ai | Kết quả |
| --- | --- | --- |
| Click phải | Người chơi có `citizenshop.use` | Mở shop. |
| Shift + click trái | Người có `citizenshop.admin` | Mở menu quản lý giao dịch của NPC. |

NPC chưa có giao dịch không bị CitizenShop đụng tới; dùng `/ct` để thêm giao dịch đầu tiên cho NPC đó.

Khi CitizenShop xử lý một cú click vào NPC đã có giao dịch, plugin hủy sự kiện click đó, nên các hành động click riêng của plugin NPC (lệnh, tin nhắn gắn vào NPC) cho cú click đó sẽ không chạy. Nếu bạn cần hành động click riêng, đừng gắn giao dịch cho NPC đó.

## Khóa giao dịch trong `trades.yml`

| Plugin NPC | Khóa | Ví dụ |
| --- | --- | --- |
| Citizens | ID số của NPC (giống các bản trước) | `12` |
| FancyNpcs | `fancynpcs-<id NPC FancyNpcs>` | `fancynpcs-<id>` |

Khóa FancyNpcs dùng id nội bộ của NPC, không phải tên hiển thị, nên đổi tên NPC FancyNpcs vẫn giữ giao dịch.

## Citizens

Shop Citizens từ các bản trước vẫn chạy với ID số, không cần chuyển đổi.

## FancyNpcs

- Hỗ trợ FancyNpcs được đối chiếu với mã nguồn API FancyNpcs 2.12.1, **chưa được kiểm thử trên server thật**. Hãy thử trên server thử nghiệm trước khi dùng chính thức.
- Nếu phiên bản FancyNpcs đang cài có API không tương thích, console báo `FancyNpcs <phiên bản> has an unsupported API; FancyNpcs shops are disabled (...)`. Khi đó shop FancyNpcs tắt; nếu không có Citizens thì CitizenShop tự tắt.
- Folia không được hỗ trợ.
