# CitizenShop

A comprehensive trading system plugin for Minecraft servers that integrates with Citizens NPCs to create custom trading interfaces.

*[Scroll down for Vietnamese version | Kéo xuống để xem phiên bản tiếng Việt](#phiên-bản-tiếng-việt)*

## Features

- **NPC-based Trading**: Create custom trades for Citizens NPCs
- **Multi-currency Support**: Support for economy (money) and PlayerPoints
- **Advanced Item Matching**: NBT-tolerant item matching (MMOItems gems/upgrades, AdvancedEnchantments)
- **GUI Management**: User-friendly interfaces for both players and administrators
- **Bulk Trading**: Shift-click to trade multiple times at once
- **Trade Management**: Easy-to-use admin interface for managing NPC trades
- **Pagination**: Support for multiple trades per NPC with paginated displays

## Dependencies

**Required:**
- [Citizens](https://www.spigotmc.org/resources/citizens.13811/) - For NPC functionality
- [Vault](https://www.spigotmc.org/resources/vault.34315/) - For economy integration

**Optional:**
- [PlayerPoints](https://www.spigotmc.org/resources/playerpoints.80745/) - For point-based trading

## Installation

1. Download and install the required dependencies (Citizens and Vault)
2. Place the CitizenShop.jar file in your server's `plugins` directory
3. Restart your server
4. The plugin will generate default configuration files

## Configuration Files

### Main Configuration (`config.yml`)
Contains all plugin messages and general settings.

### GUI Configuration (`gui.yml`)
Defines the appearance and layout of all GUI interfaces including:
- NPC selection GUI
- Trade management GUI
- Shop GUI
- Trade editing GUI

### Trade Settings (`trade-settings.yml`)
Contains trade-specific configurations:
- `trade.debug-nbt-matching`: Enable debug logging for item matching

### Trades Data (`trades.yml`)
Automatically generated file that stores all NPC trade configurations.

## Commands

- `/ct` - Open the NPC selection GUI (requires `citizenshop.admin` permission)
- `/ct reload` - Reload plugin configuration (requires `citizenshop.reload` permission)
- `/ct status [page]` - Show data loading issues in game (requires admin or reload permission)
- `/ct help` - Display help information

## Permissions

- `citizenshop.admin` - Manage trades (operators by default; legacy grant: `citizentrade.admin`).
- `citizenshop.reload` - Reload configuration and trades independently of admin access (operators by default; legacy grant: `citizentrade.reload`). A failed reload keeps the previous live configuration and catalog. Use `/ct status` to find the file and entry to fix.
- `citizenshop.use` - Use NPC shops (allowed by default). Denying either this node or `citizentrade.use` blocks access.

## Usage

### For Administrators

Sneak and left-click a Citizens NPC with existing trades to open its trade management menu directly. This shortcut requires `citizenshop.admin` (legacy alias: `citizentrade.admin`).

1. Use `/ct` to open the NPC selection GUI
2. Click on an NPC to manage its trades
3. Use the "Add Trade" button to create new trades
4. Configure trade requirements (items, money, points) and rewards
5. Save trades using the save button

After opening a trade, use **Soi nguyên liệu** to test an item from your inventory against one requirement. For a legacy item, you can link that slot to the exact MMOItems template and save. Use **Tạo bậc tiếp theo** to start a draft from a saved trade, choose a previous reward as an input, then choose new rewards.

In the editor, left-click an inventory item to copy it into requirements, or right-click to copy it into rewards. Hold Shift to copy the stack amount. Click a configured item in the top menu to set its amount, or right-click it to remove it from the draft. Click **Lưu** to publish.

### Trade Management Features

- **Add Trades**: Create new trades for NPCs
- **Edit Trades**: Modify existing trade configurations
- **Delete Trades**: Remove trades (right-click on trade items)
- **Reorder Trades**: Reorganize trade IDs for better organization
- **Change Trade IDs**: Shift+click to modify trade identifiers

### For Players

1. Right-click on configured NPCs to open their shop
2. Browse available trades using pagination
3. Left-click a reward slot to trade once. Shift-left-click to trade as many times as you can afford, within the batch limit: 1,024 item reward entries per click (at least one exchange), and the configured limit when [ExtraStorage](#liên-kết-extrastorage) is active.
4. Hover the arrow to see costs and shortages for one exchange. If the catalog changes while the shop is open, check the refreshed offer before trading again.

## Item Matching

There is one fixed matching rule (the old `strict`/`basic`/`flexible`/`mmoitems` modes were removed):
- **MMOItems**: matched by TYPE + ID only. Gems, upgrades, stats and lore changes are ignored.
- **Other items**: everything on the shop item must be on the player item, exactly; the player item may only add things (for example AdvancedEnchantments lines and data). That means same material and CustomModelData, identical name including colors, every shop lore line present with colors in the same order, shop enchantments at the same or higher level, not more damaged, and all hidden data (NBT) of the shop item present with the same values. Only the anvil repair cost is ignored.
- Linked MMOItems require the same TYPE + ID. A named old trade snapshot with lore can also accept its MMOItem when material and normalized name identify exactly one template. Color, case and Latin small capitals are ignored for this lookup. If several templates match, link the exact ID in the trade editor. A plain item can still pay for an old snapshot under the normal item rules. Attribute modifiers with amount 0 are ignored.

## MMOItems Integration

- Linked MMOItems and old snapshots with a unique template match use the current MMOItems config.
  The shop displays a stable template preview and builds fresh gameplay items before charging. If a known reward link cannot be built, the whole exchange is refused without charge.
- In the trade edit GUI, the "Add from MMOItems" button opens a browser (types, then items, like
  `/mi browse`). Left click adds to required items, right click to rewards, shift adds a full
  stack, and clicking the same item again raises its amount.
- Clicking an MMOItem in your inventory while editing copies its clean base item by TYPE + ID.
- `/ct convertmmo` previews converting old trade items that are copies of MMOItems (matched by
  name without colors, then lore) into real MMOItems. `/ct convertmmo confirm` backs up `trades.yml`
  and converts. Items with no custom name are never touched.

## Shop Layout (`gui.yml`)

- `npc-shop.trade-rows`: one entry per trade on a page (`required` slots, `arrow` slot, clickable
  `reward` slot). Add or remove entries to change trades per page. The default uses all 6 rows.
- `npc-shop.control-panel.<button>.slot`: move a button, or `-1` to hide it.
- `npc-shop.arrow-item.show-availability`: shows one-exchange costs and shortages on visible arrows by default.
- `npc-shop.remember-last-page`: `false` (default) always opens the shop on page 1.
- Settings missing from an older `gui.yml` fall back to the plugin's built-in defaults. If the layout is invalid, startup uses the entire bundled layout in memory; reload rejects the invalid layout and keeps the current one.

## API Usage

The plugin provides several managers that can be accessed for integration:

`getNpcTrades()` and `TradeDataManager.snapshotTrades()` return detached maps with read-only recipe values. To edit the catalog, take a fresh `snapshotTrades()`, use `TradeDraft.copy(existing)` to edit a recipe (or `new TradeData()` for a new one), and replace the affected entries. Call `commitTrades(snapshot)` on the server thread and check its boolean result. Editing either map alone does not update the live catalog.

```java
CitizenShop plugin = CitizenShop.getInstance();


Map<String, Map<String, TradeData>> npcTrades = plugin.getNpcTrades();


TradeManager tradeManager = plugin.getTradeManager();
boolean canAfford = tradeManager.canAffordTrade(player, tradeData);


boolean success = tradeManager.executeTrade(player, tradeData, times);
```

## File Structure

```
plugins/CitizenShop/
├── config.yml          # Main configuration
├── gui.yml             # GUI layouts and appearance
├── trade-settings.yml  # Trade behavior settings
└── trades.yml          # Trade data (auto-generated)
```

## Troubleshooting

### Data loading warnings

At startup, CitizenShop skips invalid recipes and loads valid ones. If it cannot read `trades.yml` as a catalog, it starts with no offers. Trade saves are locked in both cases. Invalid configuration files use bundled defaults in memory; a bad `trade-settings.yml` disables storage deposits and withdrawals.

Players with admin or reload permission receive a warning on join. Run `/ct status [page]`, back up and correct the reported file, then run `/ct reload`. A successful reload unlocks trade saves. A failed reload keeps the current state.

### Common Issues

**NPCs not showing trades:**
- Ensure the NPC has trades configured
- Check that Citizens is properly installed
- Verify NPC IDs match in the trades.yml file

**Economy not working:**
- Confirm Vault is installed and running
- Ensure an economy plugin (like EssentialsX) is present
- Check server logs for economy setup errors

**Items not matching:**
- Compare the items using the fixed matching rule above; there is no NBT matching mode to change.
- Enable debug logging to see matching details
- Verify item configurations in trade editor

### Debug Information

Enable debug mode in `trade-settings.yml`:
```yaml
trade:
  debug-nbt-matching: true
```

This will log detailed information about item matching attempts.

## Developer Information

**Author:** Fin12n<br>
**Website:** [fin12n.github.io](https://fin12n.github.io)

## Version Compatibility

- **Build:** [Spigot API 1.21, Citizens 2.0.33-SNAPSHOT and VaultAPI 1.7](source/pom.xml); use JDK 21 for this build. Java 8 bytecode targeting is not a Java 8 server support claim.
- **Server:** [The descriptor declares API 1.20](source/src/main/resources/plugin.yml), which is not a compatibility guarantee. The archived runtime check used **3.1.4** on Paper 1.21.4. This revision still needs in-server validation with the exact server and provider versions before deployment.

## License

This plugin is provided as-is for educational and server use. Please respect the developer's work and do not redistribute without permission.

---

# Phiên bản tiếng Việt

# CitizenShop

Plugin hệ thống giao dịch toàn diện cho server Minecraft, tích hợp với Citizens NPC để tạo giao diện giao dịch tùy chỉnh.

## Tính năng

- **Giao dịch dựa trên NPC**: Tạo giao dịch tùy chỉnh cho Citizens NPC
- **Hỗ trợ đa loại tiền tệ**: Hỗ trợ hệ thống kinh tế (tiền) và PlayerPoints
- **Khớp vật phẩm nâng cao**: Hệ thống khớp NBT linh hoạt cho yêu cầu vật phẩm
- **Quản lý GUI**: Giao diện thân thiện cho cả người chơi và quản trị viên
- **Giao dịch số lượng lớn**: Shift-click để giao dịch nhiều lần cùng lúc
- **Quản lý giao dịch**: Giao diện admin dễ sử dụng để quản lý giao dịch NPC
- **Phân trang**: Hỗ trợ nhiều giao dịch cho mỗi NPC với hiển thị phân trang

## Phụ thuộc

**Bắt buộc:**
- [Citizens](https://www.spigotmc.org/resources/citizens.13811/) - Cho chức năng NPC
- [Vault](https://www.spigotmc.org/resources/vault.34315/) - Cho tích hợp kinh tế

**Tùy chọn:**
- [PlayerPoints](https://www.spigotmc.org/resources/playerpoints.80745/) - Cho giao dịch bằng điểm

## Cài đặt

1. Tải và cài đặt các plugin phụ thuộc bắt buộc (Citizens và Vault)
2. Đặt file CitizenShop.jar vào thư mục `plugins` của server
3. Khởi động lại server
4. Plugin sẽ tự động tạo các file cấu hình mặc định

## File cấu hình

### Cấu hình chính (`config.yml`)
Chứa tất cả thông báo và cài đặt chung của plugin.

### Cấu hình GUI (`gui.yml`)
Định nghĩa giao diện và bố cục của tất cả GUI bao gồm:
- GUI chọn NPC
- GUI quản lý giao dịch
- GUI cửa hàng
- GUI chỉnh sửa giao dịch

### Cài đặt giao dịch (`trade-settings.yml`)
Chứa cấu hình đặc biệt cho giao dịch:
- `trade.debug-nbt-matching`: Bật debug logging cho việc khớp vật phẩm

### Dữ liệu giao dịch (`trades.yml`)
File tự động tạo lưu trữ tất cả cấu hình giao dịch NPC.

## Lệnh

- `/ct` - Mở GUI chọn NPC (cần quyền `citizenshop.admin`)
- `/ct reload` - Tải lại cấu hình plugin (cần quyền `citizenshop.reload`)
- `/ct status [trang]` - Xem lỗi nạp dữ liệu trong game (cần quyền admin hoặc reload)
- `/ct help` - Hiển thị thông tin trợ giúp

## Quyền hạn

- `citizenshop.admin` - Quản lý giao dịch (mặc định cho OP; tên quyền cũ `citizentrade.admin` vẫn cấp được quyền).
- `citizenshop.reload` - Tải lại cấu hình và dữ liệu, độc lập với quyền quản lý (mặc định cho OP; tên quyền cũ `citizentrade.reload`). Nếu tải lại lỗi, plugin giữ nguyên cấu hình và danh mục đang chạy. Dùng `/ct status` để xem file và mục cần sửa.
- `citizenshop.use` - Sử dụng cửa hàng NPC (mặc định cho phép). Từ chối quyền này hoặc `citizentrade.use` đều chặn truy cập.

## Sử dụng

### Cho quản trị viên

Giữ Shift và click trái trực tiếp vào NPC Citizens đã có trade để mở menu quản lý của NPC đó. Phím tắt yêu cầu quyền `citizenshop.admin` (tên cũ: `citizentrade.admin`).

1. Sử dụng `/ct` để mở GUI chọn NPC
2. Click vào NPC để quản lý giao dịch của nó
3. Sử dụng nút "Thêm giao dịch" để tạo giao dịch mới
4. Cấu hình yêu cầu giao dịch (vật phẩm, tiền, điểm) và phần thưởng
5. Lưu giao dịch bằng nút save

Trong màn sửa, bấm **Soi nguyên liệu**, chọn ô yêu cầu rồi chọn một món trong túi để xem kết quả. Có thể dùng mẫu MMOItems để gắn đúng template cho ô cũ. Bấm **Tạo bậc tiếp theo** để chọn một phần thưởng của công thức đã lưu làm nguyên liệu cho bậc mới.

Bấm trái vào đồ trong túi để chép vào Yêu cầu, bấm phải để chép vào Phần thưởng. Giữ Shift để lấy số lượng cả stack. Trên ô công thức, bấm trái để chỉnh số lượng và bấm phải để xóa ô. Bấm **Lưu** để áp dụng.

### Tính năng quản lý giao dịch

- **Thêm giao dịch**: Tạo giao dịch mới cho NPC
- **Chỉnh sửa giao dịch**: Sửa đổi cấu hình giao dịch hiện có
- **Xóa giao dịch**: Xóa giao dịch (click chuột phải vào vật phẩm giao dịch)
- **Sắp xếp lại giao dịch**: Tổ chức lại ID giao dịch để quản lý tốt hơn
- **Thay đổi ID giao dịch**: Shift+click để sửa đổi định danh giao dịch

### Cho người chơi

1. Click chuột phải vào NPC đã cấu hình để mở cửa hàng
2. Duyệt các giao dịch có sẵn bằng phân trang
3. Click trái vào ô phần thưởng để đổi một lượt. Giữ Shift và click trái để đổi nhiều nhất có thể trong giới hạn: 1.024 mục phần thưởng vật phẩm mỗi lần bấm (tối thiểu một lượt), đồng thời áp dụng giới hạn cấu hình nếu ExtraStorage đang hoạt động.
4. Rê chuột lên mũi tên để xem chi phí cho một lượt và món còn thiếu. Nếu danh mục thay đổi trong khi shop đang mở, xem lại công thức mới trước khi đổi.

## Liên kết MMOItems

- Shop dùng cấu hình MMOItems hiện tại cho vật phẩm đã gắn TYPE + ID và bản lưu cũ khớp duy nhất
  một template theo chất liệu và tên đã bỏ màu, không phân biệt hoa thường hay chữ Latin dạng small caps.
  Shop hiển thị bản xem trước ổn định và tạo vật phẩm thật trước khi thu phí. Nếu không tạo được phần thưởng đã liên kết, plugin từ chối toàn bộ giao dịch và không trừ chi phí.
- Nếu trùng nhiều template, gắn chính xác TYPE + ID bằng nút **Thêm từ MMOItems**. Bản lưu cũ vẫn
  nhận vật phẩm khớp theo quy tắc thông thường.
- Trong GUI chỉnh sửa giao dịch có nút "Thêm từ MMOItems": mở danh sách loại, rồi danh sách đồ,
  giống `/mi browse`. Chuột trái thêm vào Yêu cầu, chuột phải thêm vào Phần thưởng, giữ Shift để
  thêm nguyên stack, bấm lại cùng món để tăng số lượng.
- Bấm MMOItem trong túi khi đang sửa trade để chép bản gốc theo TYPE + ID.
- `/ct convertmmo`: xem trước việc chuyển đồ cũ (bản sao của MMOItems) thành MMOItems thật, nhận
  theo tên bỏ màu rồi tới lore. `/ct convertmmo confirm`: sao lưu `trades.yml` rồi chuyển. Đồ không
  có tên riêng thì không bị đụng tới.

## Liên kết ExtraStorage

[ExtraStorage 3.16.1](https://github.com/HSGamer/ExtraStorage/tree/6b7b91506bf74e8e2d7425116fbc87b9d43d97d4) và [3.16.2](https://github.com/HSGamer/ExtraStorage/tree/bf78b382b0fdd23db739abb45927716e4b2e5f39) đều được hỗ trợ dưới dạng tích hợp tùy chọn. Khởi động lại server sau khi cài hoặc thay file JAR. Nếu không có ExtraStorage tương thích, NPC vẫn đổi đồ từ túi như trước.

- NPC lấy nguyên liệu khớp trong túi và thanh đồ nhanh trước, thiếu mới lấy từ kho đang bật của chính người chơi. Rê chuột lên mũi tên để xem mỗi nguyên liệu sẽ lấy bao nhiêu từ kho. Đồ custom trong kho chỉ dùng được nếu ExtraStorage dựng lại đúng món và CitizenShop xác nhận khớp.
- Người chơi cần quyền `exstorage.command.player.open`. Để tự cất thưởng, cần thêm `exstorage.storage.pickup`, bật `PickupToStorage` trong ExtraStorage, có món tương ứng trong bộ lọc của kho và còn chỗ. Shop tôn trọng world bị chặn, danh sách đồ cấm và danh sách đồ cho phép nếu bật. Không lấy từ kho đối tác, không tự thêm bộ lọc.
- Thưởng vanilla đủ điều kiện sẽ vào kho trước. Nếu bật `OnlyStoreWhenInvFull` trong ExtraStorage, phần thưởng vào túi trước rồi chỉ phần dư mới thử cất kho. Phần không cất được đi theo cách nhận đồ và rơi đồ khi đầy túi như trước. CitizenShop không bỏ MMOItems, đồ enchant hay đồ có dữ liệu riêng vào kho, vì ExtraStorage chỉ lưu mã và số lượng, không lưu nguyên món.
- Trong `plugins/CitizenShop/trade-settings.yml`, có thể bật/tắt riêng `trade.extra-storage.withdraw` (lấy đồ) và `trade.extra-storage.deposit` (cất thưởng). Cả hai mặc định bật. `trade.extra-storage.max-trades-per-click` mặc định 128 lượt mỗi lần Shift-click khi dùng kho, chỉnh được từ 1 đến 1024. Sửa cấu hình xong dùng `/ct reload`; không cần đổi `trades.yml`.

Cách kiểm tra: cất một phần nguyên liệu vanilla vào kho, giữ phần còn lại trong túi, rồi mở shop xem mũi tên và đổi thử. Sau đó đổi một món thưởng vanilla đã có trong bộ lọc và một món custom để kiểm tra kho, túi và dữ liệu món custom.

## Bố cục shop (`gui.yml`)

- `npc-shop.trade-rows`: mỗi dòng là 1 giao dịch trên một trang (ô `required`, ô `arrow`, ô
  `reward` để bấm đổi). Thêm/bớt dòng để đổi số giao dịch mỗi trang. Mặc định dùng cả 6 hàng.
- `npc-shop.control-panel.<nút>.slot`: dời nút, đặt `-1` để ẩn.
- `npc-shop.arrow-item.show-availability`: mặc định hiện số đang có, số cần và số thiếu trên mũi tên.
- `npc-shop.remember-last-page`: `false` (mặc định) là luôn mở shop ở trang 1.
- Mục nào thiếu trong `gui.yml` cũ vẫn dùng giá trị mặc định. Nếu bố cục sai, ví dụ hai ô đang dùng trùng nhau, khi khởi động plugin dùng toàn bộ bố cục mặc định trong RAM. Nếu tải lại lỗi, plugin giữ nguyên bố cục đang chạy.

## Khớp vật phẩm

Chỉ còn một quy tắc khớp cố định (đã bỏ các chế độ `strict`/`basic`/`flexible`/`mmoitems`):
- **MMOItems**: chỉ so TYPE + ID. Bỏ qua ngọc, nâng cấp, chỉ số và lore bị thay đổi.
- **Vật phẩm khác**: mọi thứ trên vật phẩm shop phải có y hệt trên đồ người chơi, đồ người chơi chỉ được có thêm (ví dụ dòng và dữ liệu của AdvancedEnchantments). Tức là cùng material và CustomModelData, tên giống y cả màu, đủ các dòng lore của shop đúng màu và đúng thứ tự, enchant của shop với cấp bằng hoặc cao hơn, không hư hơn món shop, và toàn bộ dữ liệu ẩn (NBT) của món shop phải có với cùng giá trị. Chỉ bỏ qua chi phí sửa đe.
- Ô đã gắn MMOItem yêu cầu đúng TYPE + ID. Ô lưu kiểu cũ có thể nhận MMOItem nếu xác định được duy nhất một template theo quy tắc trên.

## Sử dụng API

Plugin cung cấp nhiều manager có thể truy cập để tích hợp:

`getNpcTrades()` và `TradeDataManager.snapshotTrades()` trả về các map tách biệt chứa công thức chỉ đọc. Muốn đổi danh mục, lấy `snapshotTrades()` mới, dùng `TradeDraft.copy(existing)` để sửa công thức (hoặc `new TradeData()` để tạo mới), rồi thay các mục tương ứng. Gọi `commitTrades(snapshot)` trên luồng chính và kiểm tra kết quả boolean. Chỉ sửa map trả về không làm đổi danh mục đang chạy.

```java
CitizenShop plugin = CitizenShop.getInstance();


Map<String, Map<String, TradeData>> npcTrades = plugin.getNpcTrades();


TradeManager tradeManager = plugin.getTradeManager();
boolean canAfford = tradeManager.canAffordTrade(player, tradeData);


boolean success = tradeManager.executeTrade(player, tradeData, times);
```

## Cấu trúc file

```
plugins/CitizenShop/
├── config.yml          # Cấu hình chính
├── gui.yml             # Bố cục và giao diện GUI
├── trade-settings.yml  # Cài đặt hành vi giao dịch
└── trades.yml          # Dữ liệu giao dịch (tự động tạo)
```

## Khắc phục sự cố

### Cảnh báo nạp dữ liệu

Khi khởi động, CitizenShop bỏ qua công thức không hợp lệ và nạp các công thức còn lại. Nếu không đọc được cả danh mục `trades.yml`, plugin vẫn khởi động nhưng shop chưa có giao dịch. Cả hai trường hợp đều tạm khóa lưu danh mục để giữ nguyên file gốc. File cấu hình lỗi dùng giá trị mặc định trong RAM; nếu lỗi ở `trade-settings.yml`, plugin tạm ngừng lấy đồ và cất thưởng qua ExtraStorage.

Người có quyền admin hoặc reload nhận cảnh báo khi vào game. Dùng `/ct status [trang]` để xem file và mục bị lỗi, sao lưu file, sửa mục đó rồi chạy `/ct reload`. Tải lại thành công sẽ xóa cảnh báo và mở lại chức năng lưu. Tải lại thất bại giữ nguyên trạng thái đang chạy.

### Vấn đề thường gặp

> [!WARNING]
> Nếu kết quả giao dịch chưa được xác nhận, đừng thử lại hoặc hoàn tiền ngay. Xem UUID người chơi, thao tác và số lượng trong console, rồi đối chiếu số dư, túi đồ và kho trước khi xử lý. Vault và PlayerPoints không hỗ trợ giao dịch nguyên tử chung với túi đồ hoặc kho.

**NPC không hiển thị giao dịch:**
- Đảm bảo NPC đã cấu hình giao dịch
- Kiểm tra Citizens đã cài đặt đúng cách
- Xác minh ID NPC khớp trong file trades.yml

**Hệ thống kinh tế không hoạt động:**
- Xác nhận Vault đã cài đặt và chạy
- Đảm bảo có plugin kinh tế (như EssentialsX)
- Kiểm tra log server để xem lỗi thiết lập kinh tế

**Vật phẩm không khớp:**
- Đối chiếu vật phẩm theo quy tắc cố định ở trên; không còn tùy chọn chế độ so NBT.
- Bật debug logging để xem chi tiết khớp
- Xác minh cấu hình vật phẩm trong trình chỉnh sửa giao dịch

### Thông tin debug

Bật chế độ debug trong `trade-settings.yml`:
```yaml
trade:
  debug-nbt-matching: true
```

Điều này sẽ ghi log thông tin chi tiết về các nỗ lực khớp vật phẩm.

## Thông tin nhà phát triển

**Tác giả:** Fin12n<br>
**Website:** [fin12n.github.io](https://fin12n.github.io)

## Tương thích phiên bản

- **Build:** [Spigot API 1.21, Citizens 2.0.33-SNAPSHOT và VaultAPI 1.7](source/pom.xml); dùng JDK 21 để build. Bytecode đích Java 8 không có nghĩa plugin chạy trên server Java 8.
- **Server:** [Descriptor khai báo API 1.20](source/src/main/resources/plugin.yml), không phải cam kết tương thích. Nghiệm thu đã lưu chỉ áp dụng cho bản **3.1.4** trên Paper 1.21.4. Cần kiểm thử bản này với đúng phiên bản server và các plugin tích hợp trước khi triển khai.

## Giấy phép

- Nâng cấp phát triển tính năng mới: 20k/ lần
- Sửa lỗi: 10k/lần
- Bán hàng: 20% của giá trị plugins (Giá plugins được niêm yết bởi tomy067)
