# CitizenShop Wiki

CitizenShop là plugin cửa hàng trao đổi qua NPC cho server Minecraft. Bạn gắn giao dịch cho NPC Citizens hoặc FancyNpcs; người chơi click phải vào NPC để đổi vật phẩm, tiền (Vault) hoặc điểm (PlayerPoints). Mọi giao dịch được tạo và sửa trong game bằng menu.

Wiki này dành cho quản trị viên server. Thông tin cho nhà phát triển (API, build từ mã nguồn) nằm trong [README trên GitHub](https://github.com/SalyyS1/CitizenShop/blob/main/README.md).

## Yêu cầu

| Thành phần | Bắt buộc? | Ghi chú |
| --- | --- | --- |
| Server Spigot hoặc Paper | Có | Plugin khai báo `api-version: 1.20`. Hãy thử trên đúng phiên bản server của bạn trước khi dùng chính thức. |
| Vault và một plugin kinh tế | Có | Thiếu Vault hoặc không tìm thấy plugin kinh tế thì CitizenShop tự tắt. |
| Citizens hoặc FancyNpcs | Có, ít nhất một | Có thể dùng cả hai cùng lúc. Xem [NPC](npc.md). |
| PlayerPoints | Không | Dùng cho chi phí và phần thưởng bằng điểm. |
| MMOItems và MythicLib | Không | Xem [Tích hợp](tich-hop.md#mmoitems). |
| ExtraStorage 3.16.1 hoặc 3.16.2 | Không | Xem [Tích hợp](tich-hop.md#extrastorage). |

Folia không được hỗ trợ.

## Các trang

- [Cài đặt và nâng cấp](cai-dat.md)
- [Tạo và quản lý giao dịch](tao-giao-dich.md)
- [NPC: Citizens và FancyNpcs](npc.md)
- [Lệnh và quyền](lenh-quyen.md)
- [Cấu hình](cau-hinh.md)
- [Tích hợp: Vault, PlayerPoints, MMOItems, ExtraStorage](tich-hop.md)
- [Xử lý sự cố](xu-ly-su-co.md)

## Tác giả

- **Fin12n**: tác giả
- **SalyVn**: đồng tác giả

## Giấy phép

CitizenShop dùng [PolyForm Noncommercial License 1.0.0](https://github.com/SalyyS1/CitizenShop/blob/main/LICENSE.md): được dùng và sửa cho mục đích phi thương mại, không được dùng cho mục đích thương mại (kể cả bán plugin hoặc bản đã sửa).
