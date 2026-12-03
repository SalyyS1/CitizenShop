# Lệnh và quyền

[Trang chủ](index.md)

## Lệnh

Lệnh chính là `/ct`. Tên khác: `/citizentrade`, `/ctrade`, `/citizenshop`.

Mọi lệnh chỉ dùng được trong game; chạy từ console sẽ nhận thông báo `only-players`.

| Lệnh | Quyền | Mô tả |
| --- | --- | --- |
| `/ct` | `citizenshop.admin` | Mở menu chọn NPC để quản lý giao dịch. |
| `/ct reload` | `citizenshop.reload` | Tải lại `config.yml`, `gui.yml`, `trade-settings.yml` và `trades.yml`. Xem [Cấu hình](cau-hinh.md#tải-lại). |
| `/ct status [trang]` | `citizenshop.admin` hoặc `citizenshop.reload` | Xem lỗi nạp dữ liệu và cách sửa. |
| `/ct convertmmo` | `citizenshop.admin` | Xem trước việc chuyển bản sao MMOItems cũ thành MMOItems thật. Không thay đổi gì. |
| `/ct convertmmo confirm` | `citizenshop.admin` | Sao lưu `trades.yml` rồi chuyển thật. Bị từ chối khi còn lỗi nạp dữ liệu. |
| `/ct help` | không cần | Hiện các lệnh mà bạn có quyền dùng. |

Lệnh con không tồn tại sẽ hiện thông báo `unknown-command` kèm trợ giúp.

## Quyền

| Quyền | Mặc định | Cho phép |
| --- | --- | --- |
| `citizenshop.admin` | op | `/ct`, menu quản lý, trình chỉnh sửa, Shift + click trái vào NPC, `/ct convertmmo`, `/ct status`. |
| `citizenshop.reload` | op | `/ct reload`, `/ct status`. Độc lập với quyền quản lý. |
| `citizenshop.use` | mọi người | Mở và dùng shop NPC. |
| `citizentrade.admin` | op | Tên cũ, cấp `citizenshop.admin`. |
| `citizentrade.reload` | false | Tên cũ, cấp `citizenshop.reload`. |
| `citizentrade.use` | mọi người | Tên cũ của quyền dùng shop. |

Ghi chú:

- Người chơi cần **cả** `citizenshop.use` và `citizentrade.use` để dùng shop. Cả hai mặc định đều bật, nên muốn chặn ai đó dùng shop thì đặt `false` cho một trong hai quyền.
- Người có `citizenshop.admin` hoặc `citizenshop.reload` nhận cảnh báo lỗi nạp dữ liệu khi vào game (nếu có lỗi).
- Quyền ExtraStorage (`exstorage.*`) do ExtraStorage quản lý; xem [Tích hợp](tich-hop.md#extrastorage).
