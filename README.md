# CitizenShop

Cửa hàng trao đổi qua NPC cho server Minecraft: gắn giao dịch tùy chỉnh cho NPC Citizens hoặc FancyNpcs, trả bằng vật phẩm, tiền hoặc điểm.

**Tiếng Việt** | [English](README-en.md) | [Wiki cho quản trị viên](https://salyys1.github.io/CitizenShop/)

## Tính năng

- **Shop NPC trên Citizens và FancyNpcs**: dùng một trong hai plugin, hoặc cả hai cùng lúc.
- **Chi phí và phần thưởng linh hoạt**: vật phẩm, tiền Vault và điểm PlayerPoints.
- **Chỉnh sửa trong game**: tạo, sửa, xóa, sắp xếp và đổi ID giao dịch bằng menu, không cần sửa YAML.
- **Đổi số lượng lớn**: Shift + click trái để đổi nhiều lượt nhất có thể, trong giới hạn an toàn.
- **Khớp vật phẩm ổn định**: một quy tắc cố định, chấp nhận dữ liệu thêm (ví dụ AdvancedEnchantments) và ngọc, nâng cấp của MMOItems.
- **Tích hợp**: MMOItems (trình duyệt, liên kết, chuyển đồ cũ) và ExtraStorage (trả bằng đồ trong kho, cất phần thưởng).
- **Bố cục tùy chỉnh**: số giao dịch mỗi trang, nút và mũi tên trong `gui.yml`.
- **Nạp dữ liệu an toàn**: dữ liệu lỗi được báo trong game và khóa chức năng lưu thay vì ghi đè file gốc.

## Yêu cầu

| Thành phần | Trạng thái | Ghi chú |
| --- | --- | --- |
| Server Spigot hoặc Paper | Bắt buộc | Build với Spigot API 1.21; descriptor khai báo `api-version: 1.20`. Xem [Tương thích phiên bản](#tương-thích-phiên-bản). |
| Java | Bắt buộc | Theo phiên bản server yêu cầu. Build từ mã nguồn cần JDK 21. |
| [Vault](https://www.spigotmc.org/resources/vault.34315/) + plugin kinh tế | Bắt buộc | Phải cài Vault và một plugin kinh tế (ví dụ EssentialsX); thiếu một trong hai, plugin tự tắt. |
| [Citizens](https://www.spigotmc.org/resources/citizens.13811/) | Bắt buộc: ít nhất một plugin NPC | Citizens, FancyNpcs, hoặc cả hai. |
| [FancyNpcs](https://github.com/FancyInnovations/FancyPlugins) | Bắt buộc: ít nhất một plugin NPC | Xem [FancyNpcs](#fancynpcs). |
| [PlayerPoints](https://www.spigotmc.org/resources/playerpoints.80745/) | Tùy chọn | Chi phí và phần thưởng bằng điểm. |
| MMOItems + MythicLib | Tùy chọn | Xem [MMOItems](#mmoitems). |
| [ExtraStorage](https://github.com/HSGamer/ExtraStorage) 3.16.1 hoặc 3.16.2 | Tùy chọn | Xem [ExtraStorage](#extrastorage). |

Nếu không bật Citizens lẫn FancyNpcs, CitizenShop tự tắt và in thông báo ra console.

## Cài đặt

1. Cài Vault, một plugin kinh tế, và Citizens và/hoặc FancyNpcs.
2. Đặt file JAR CitizenShop vào thư mục `plugins` của server.
3. Khởi động lại server. CitizenShop tạo các file cấu hình trong `plugins/CitizenShop/`.
4. Tùy chọn: cài PlayerPoints, MMOItems hoặc ExtraStorage, rồi khởi động lại.

## Bắt đầu nhanh: tạo giao dịch đầu tiên

1. Tạo NPC bằng Citizens hoặc FancyNpcs.
2. Chạy `/ct` và chọn NPC trong menu.
3. Bấm **Thêm giao dịch mới** để mở trình chỉnh sửa.
4. Bấm trái vào đồ trong túi để thêm vào Yêu cầu, bấm phải để thêm vào Phần thưởng. Giữ Shift để lấy cả stack. Dùng nút tiền và điểm cho tiền tệ.
5. Bấm **Lưu giao dịch**. Người chơi giờ có thể click phải vào NPC để mở shop.

Tên nút lấy từ `gui.yml`, có thể đổi trong file đó.

## Sử dụng

### Người chơi

- Click phải vào NPC đã có giao dịch để mở shop. Chuyển trang bằng thanh điều khiển.
- Click trái vào ô phần thưởng để đổi một lượt.
- Shift + click trái để đổi nhiều nhất có thể, tối đa 1.024 mục phần thưởng vật phẩm mỗi lần bấm (luôn ít nhất một lượt). Khi ExtraStorage đang hoạt động, giới hạn cấu hình của nó cũng được áp dụng.
- Rê chuột lên mũi tên để xem chi phí cho một lượt và món còn thiếu. Nếu danh mục thay đổi khi shop đang mở, xem lại công thức mới trước khi đổi tiếp.

### Quản trị viên

- `/ct` mở menu chọn NPC. Menu liệt kê NPC của cả hai plugin: Citizens trước theo ID số, sau đó FancyNpcs theo tên.
- Shift + click trái vào NPC đã có giao dịch để mở thẳng menu quản lý (cần `citizenshop.admin`).
- Trong menu quản lý: thêm giao dịch, mở để sửa, click phải để xóa, sắp xếp lại ID, Shift + click để đổi ID giao dịch.
- Trong trình chỉnh sửa: bấm trái vào ô công thức để chỉnh số lượng, bấm phải để xóa ô. **Soi nguyên liệu** thử một món trong túi với một ô yêu cầu; với đồ kiểu cũ, có thể gắn ô đó vào đúng template MMOItems. **Tạo bậc tiếp theo** tạo bản nháp mới từ công thức đã lưu, dùng một phần thưởng của nó làm nguyên liệu.

Khi CitizenShop xử lý một cú click vào NPC đã có giao dịch, các hành động click riêng của plugin NPC cho cú click đó sẽ không chạy. Áp dụng như nhau cho Citizens và FancyNpcs.

## Lệnh

Mọi lệnh chỉ dùng được trong game. Tên khác: `/citizentrade`, `/ctrade`, `/citizenshop`.

| Lệnh | Quyền | Mô tả |
| --- | --- | --- |
| `/ct` | `citizenshop.admin` | Mở menu chọn NPC. |
| `/ct reload` | `citizenshop.reload` | Tải lại file cấu hình và giao dịch. |
| `/ct status [trang]` | `citizenshop.admin` hoặc `citizenshop.reload` | Xem lỗi nạp dữ liệu. |
| `/ct convertmmo` | `citizenshop.admin` | Xem trước việc chuyển bản sao MMOItems cũ thành MMOItems thật. |
| `/ct convertmmo confirm` | `citizenshop.admin` | Sao lưu `trades.yml` rồi chuyển. |
| `/ct help` | không cần | Hiển thị trợ giúp. |

## Quyền

| Quyền | Mặc định | Mô tả |
| --- | --- | --- |
| `citizenshop.admin` | op | Quản lý giao dịch, `/ct`, phím tắt Shift + click trái, `/ct convertmmo`. |
| `citizenshop.reload` | op | `/ct reload`, độc lập với quyền quản lý. |
| `citizenshop.use` | mọi người | Dùng shop NPC. |
| `citizentrade.admin` | op | Tên cũ, cấp `citizenshop.admin`. |
| `citizentrade.reload` | false | Tên cũ, cấp `citizenshop.reload`. |
| `citizentrade.use` | mọi người | Quyền cũ. Từ chối `citizenshop.use` hoặc `citizentrade.use` đều chặn truy cập shop. |

Người có quyền admin hoặc reload cũng nhận cảnh báo nạp dữ liệu khi vào game.

## Cấu hình

Các file nằm trong `plugins/CitizenShop/`. Bản mặc định: [source/src/main/resources](source/src/main/resources).

| File | Mục đích |
| --- | --- |
| `config.yml` | Thông báo và cài đặt chung. |
| `gui.yml` | Tiêu đề, vật phẩm và bố cục của mọi menu. |
| `trade-settings.yml` | Debug khớp vật phẩm và cài đặt ExtraStorage. |
| `trades.yml` | Danh mục giao dịch, do trình chỉnh sửa trong game ghi. |

Chạy `/ct reload` sau khi sửa. Nếu tải lại lỗi, plugin giữ nguyên cấu hình và danh mục đang chạy; dùng `/ct status` để xem cần sửa gì.

### Bố cục shop (`gui.yml`)

- `npc-shop.trade-rows`: mỗi mục là một giao dịch trên một trang (ô `required`, ô `arrow`, ô `reward` để bấm đổi). Thêm hoặc bớt mục để đổi số giao dịch mỗi trang. Mặc định dùng cả 6 hàng.
- `npc-shop.control-panel.<nút>.slot`: dời nút, hoặc đặt `-1` để ẩn.
- `npc-shop.arrow-item.show-availability`: hiện chi phí một lượt và số còn thiếu trên mũi tên (mặc định bật).
- `npc-shop.remember-last-page`: `false` (mặc định) là luôn mở shop ở trang 1.
- Mục nào thiếu trong `gui.yml` cũ sẽ dùng giá trị mặc định. Nếu bố cục sai, khi khởi động plugin dùng toàn bộ bố cục mặc định trong RAM; khi tải lại, plugin từ chối bố cục sai và giữ bố cục đang chạy.

### Khóa giao dịch trong `trades.yml`

| Plugin NPC | Khóa | Ví dụ |
| --- | --- | --- |
| Citizens | ID số của NPC (giữ nguyên như các bản trước) | `12` |
| FancyNpcs | `fancynpcs-<id NPC FancyNpcs>` | `fancynpcs-<id>` |

Khóa FancyNpcs dùng id nội bộ của NPC, không phải tên hiển thị, nên đổi tên NPC FancyNpcs vẫn giữ nguyên giao dịch.

### Khớp vật phẩm

Chỉ có một quy tắc cố định (đã bỏ các chế độ `strict`/`basic`/`flexible`/`mmoitems`):

- **MMOItems**: chỉ so TYPE + ID. Bỏ qua ngọc, nâng cấp, chỉ số và lore bị thay đổi.
- **Vật phẩm khác**: mọi thứ trên món shop phải có y hệt trên đồ người chơi; đồ người chơi chỉ được có thêm. Tức là cùng material và CustomModelData, tên giống y cả màu, đủ các dòng lore của shop đúng màu và đúng thứ tự, enchant của shop với cấp bằng hoặc cao hơn, không hư hơn món shop, và toàn bộ dữ liệu ẩn (NBT) của món shop với cùng giá trị. Chỉ bỏ qua chi phí sửa đe và attribute modifier có giá trị 0.
- Ô đã gắn MMOItem yêu cầu đúng TYPE + ID. Ô lưu kiểu cũ có tên và lore cũng nhận MMOItem nếu material và tên đã chuẩn hóa (bỏ màu, không phân biệt hoa thường và chữ Latin small caps) xác định đúng một template. Nếu trùng nhiều template, gắn chính xác ID trong trình chỉnh sửa. Đồ thường vẫn trả được cho ô kiểu cũ theo quy tắc thông thường.

Đặt `trade.debug-nbt-matching: true` trong `trade-settings.yml` để ghi chi tiết so khớp ra console.

## Tích hợp

### Citizens

Shop Citizens hiện có vẫn chạy với ID số. Click phải mở shop, Shift + click trái mở menu quản lý cho admin.

### FancyNpcs

Thao tác giống Citizens. Giao dịch lưu dưới khóa `fancynpcs-<id>` (xem [Khóa giao dịch](#khóa-giao-dịch-trong-tradesyml)).

Hỗ trợ FancyNpcs được đối chiếu với [mã nguồn API FancyNpcs 2.12.1](https://github.com/FancyInnovations/FancyPlugins/tree/23cdba171b66c7d7eae242f8c27bba6b75f884b1/plugins/fancynpcs-v2). Chưa được kiểm thử trên server thật, nên hãy thử trên server thử nghiệm trước khi dùng chính thức. Không hỗ trợ Folia.

### Vault và PlayerPoints

Vault cung cấp chi phí và phần thưởng bằng tiền qua plugin kinh tế. PlayerPoints, nếu có cài, cung cấp chi phí và phần thưởng bằng điểm. Cả hai không có giao dịch nguyên tử chung với túi đồ hoặc kho; xem [Giao dịch chưa được xác nhận](#giao-dịch-chưa-được-xác-nhận).

### MMOItems

- MMOItem đã gắn, và bản lưu cũ khớp duy nhất một template, dùng cấu hình MMOItems hiện tại. Shop hiện bản xem trước ổn định và tạo vật phẩm mới trước khi thu phí. Nếu không tạo được phần thưởng đã gắn, plugin từ chối toàn bộ giao dịch và không trừ gì.
- Nút **Thêm từ MMOItems** trong trình chỉnh sửa mở danh sách loại, rồi danh sách đồ, giống `/mi browse`. Click trái thêm vào Yêu cầu, click phải thêm vào Phần thưởng, giữ Shift để thêm cả stack, bấm lại cùng món để tăng số lượng.
- Bấm vào MMOItem trong túi khi đang sửa để chép bản gốc sạch theo TYPE + ID.
- `/ct convertmmo` xem trước việc chuyển đồ cũ là bản sao của MMOItems (nhận theo tên bỏ màu, rồi tới lore) thành MMOItems thật. `/ct convertmmo confirm` sao lưu `trades.yml` rồi chuyển. Đồ không có tên riêng không bị đụng tới. Lệnh confirm bị từ chối khi còn lỗi nạp dữ liệu.

### ExtraStorage

[ExtraStorage 3.16.1](https://github.com/HSGamer/ExtraStorage/tree/6b7b91506bf74e8e2d7425116fbc87b9d43d97d4) và [3.16.2](https://github.com/HSGamer/ExtraStorage/tree/bf78b382b0fdd23db739abb45927716e4b2e5f39) được hỗ trợ. Khởi động lại server sau khi cài hoặc thay file JAR. Nếu không có ExtraStorage tương thích, shop chỉ dùng túi đồ.

- **Lấy đồ**: nguyên liệu lấy từ thanh đồ nhanh và túi trước, thiếu mới lấy từ kho đang bật của chính người chơi. Tooltip mũi tên cho biết sẽ lấy bao nhiêu từ kho. Đồ custom trong kho chỉ dùng được nếu ExtraStorage dựng lại được món đó và CitizenShop xác nhận khớp.
- **Cất thưởng**: phần thưởng thường đủ điều kiện vào kho trước. Nếu bật `OnlyStoreWhenInvFull` trong ExtraStorage, phần thưởng vào túi trước và chỉ phần dư mới thử cất kho. Phần thưởng có dữ liệu riêng (MMOItems, đồ enchant và tương tự) không bao giờ được cất, vì ExtraStorage chỉ lưu mã và số lượng, không lưu nguyên món.
- **Quyền**: dùng kho cần `exstorage.command.player.open`. Cất thưởng cần thêm `exstorage.storage.pickup`, bật `PickupToStorage`, có món trong bộ lọc và còn chỗ. Shop tôn trọng world bị chặn, danh sách đồ cấm và danh sách cho phép nếu bật. Không dùng kho đối tác, không tự thêm bộ lọc.

Cài đặt trong `trade-settings.yml` (chạy `/ct reload` sau khi sửa; không cần đổi `trades.yml`):

| Khóa | Mặc định | Mô tả |
| --- | --- | --- |
| `trade.extra-storage.withdraw` | `true` | Lấy nguyên liệu từ kho sau túi đồ. |
| `trade.extra-storage.deposit` | `true` | Cất phần thưởng đủ điều kiện vào kho. |
| `trade.extra-storage.max-trades-per-click` | `128` | Giới hạn đổi số lượng lớn khi dùng kho (1 đến 1024). |

Cách kiểm tra trong game: cất một phần nguyên liệu vanilla đã lọc vào kho, giữ phần còn lại trong túi, xem số lấy từ kho trên mũi tên, đổi thử rồi so cả hai số dư. Sau đó đổi một phần thưởng vanilla đã lọc và một phần thưởng custom, kiểm tra món custom còn nguyên dữ liệu.

## Khắc phục sự cố

### Cảnh báo nạp dữ liệu

- Công thức không hợp lệ (ví dụ thiếu chi phí hoặc phần thưởng) bị bỏ qua khi khởi động; các công thức hợp lệ vẫn được nạp.
- Nếu không đọc được `trades.yml` như một danh mục, plugin khởi động nhưng chưa có giao dịch.
- Cả hai trường hợp đều khóa lưu giao dịch để không ghi đè file gốc.
- `config.yml`, `gui.yml` hoặc `trade-settings.yml` lỗi sẽ dùng giá trị mặc định trong RAM. Nếu lỗi ở `trade-settings.yml`, plugin cũng tạm ngừng lấy đồ và cất thưởng qua kho cho tới khi sửa xong.

Người có quyền admin hoặc reload nhận cảnh báo khi vào game. Chạy `/ct status [trang]`, sao lưu file được báo, sửa mục bị lỗi, rồi chạy `/ct reload`. Tải lại thành công sẽ xóa cảnh báo và mở lại chức năng lưu; tải lại thất bại giữ nguyên trạng thái đang chạy.

### Giao dịch chưa được xác nhận

> [!WARNING]
> Nếu thông báo kết quả giao dịch chưa được xác nhận, đừng thử lại hoặc hoàn tiền ngay. Xem UUID người chơi, thao tác và số lượng trong console, rồi đối chiếu số dư tiền, điểm, túi đồ và kho trước khi xử lý.

### Vấn đề thường gặp

| Vấn đề | Cần kiểm tra |
| --- | --- |
| Plugin tự tắt khi khởi động | Đã cài Vault và plugin kinh tế, và đã bật Citizens hoặc FancyNpcs. |
| NPC không mở shop | NPC đã có giao dịch; khóa trong `trades.yml` là ID Citizens hoặc `fancynpcs-<id>`; người chơi có `citizenshop.use`. |
| Giao dịch bằng tiền lỗi | Vault và plugin kinh tế đang chạy; xem lỗi kinh tế trong console. |
| Vật phẩm không khớp | Đối chiếu [Khớp vật phẩm](#khớp-vật-phẩm) (không có chế độ để đổi) và bật `trade.debug-nbt-matching`. |
| Không lưu được giao dịch | Lỗi nạp dữ liệu đang khóa lưu; xem `/ct status`. |

## API cho nhà phát triển

`getNpcTrades()` và `TradeDataManager.snapshotTrades()` trả về map tách biệt chứa công thức chỉ đọc. Chỉ sửa các map này không làm đổi danh mục đang chạy. Để thay đổi:

1. Lấy một `snapshotTrades()` mới.
2. Dùng `TradeDraft.copy(existing)` để sửa công thức, hoặc `new TradeData()` để tạo mới, rồi thay các mục tương ứng.
3. Gọi `commitTrades(snapshot)` trên luồng chính của server và kiểm tra kết quả boolean.

```java
CitizenShop plugin = CitizenShop.getInstance();
Map<String, Map<String, TradeData>> npcTrades = plugin.getNpcTrades();

TradeManager tradeManager = plugin.getTradeManager();
boolean canAfford = tradeManager.canAffordTrade(player, tradeData);
boolean success = tradeManager.executeTrade(player, tradeData, times);
```

Khóa danh mục theo [Khóa giao dịch trong `trades.yml`](#khóa-giao-dịch-trong-tradesyml).

## Build từ mã nguồn

Cần JDK 21 và Maven.

```bash
cd source
mvn package
```

File JAR nằm trong `source/target/`. Thư viện và phiên bản: [source/pom.xml](source/pom.xml).

## Tương thích phiên bản

- **Build**: Spigot API 1.21 với JDK 21 ([source/pom.xml](source/pom.xml)). Bytecode nhắm Java 8, nhưng điều đó không có nghĩa plugin hỗ trợ server Java 8.
- **Server**: [descriptor](source/src/main/resources/plugin.yml) khai báo `api-version: 1.20`, không phải cam kết tương thích. Hãy kiểm thử bản build này với đúng phiên bản server và plugin của bạn trước khi triển khai.

## Tác giả

- **Fin12n**: tác giả
- **SalyVn**: đồng tác giả

## Giấy phép

[PolyForm Noncommercial License 1.0.0](LICENSE.md).

- Được dùng, sửa và tạo phiên bản riêng của CitizenShop cho mục đích phi thương mại.
- Không được dùng cho mục đích thương mại, bao gồm bán plugin hoặc bản đã sửa đổi.
- Khi chia sẻ bản sao, kèm theo giấy phép và dòng `Required Notice` của nó.
