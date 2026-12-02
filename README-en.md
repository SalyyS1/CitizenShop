# CitizenShop

A comprehensive trading system plugin for Minecraft servers that integrates with Citizens NPCs to create custom trading interfaces.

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
3. Left-click a reward slot to trade once. Shift-left-click to trade as many times as you can afford, within the batch limit: 1,024 item reward entries per click (at least one exchange), and the configured limit when ExtraStorage is active.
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

## ExtraStorage Integration

[ExtraStorage 3.16.1](https://github.com/HSGamer/ExtraStorage/tree/6b7b91506bf74e8e2d7425116fbc87b9d43d97d4) and [3.16.2](https://github.com/HSGamer/ExtraStorage/tree/bf78b382b0fdd23db739abb45927716e4b2e5f39) are supported as optional integrations. Restart the server after installing or replacing plugin JARs. Without a compatible ExtraStorage, trades use the player's inventory as usual.

- Trades take matching items from the hotbar and main inventory first, then from the player's own active storage. The arrow tooltip shows how many units per requirement would come from storage. Stored custom items can pay only if ExtraStorage can reconstruct them and the usual CitizenShop matcher accepts them.
- To use storage, the player needs `exstorage.command.player.open`. Automatic reward deposits also require `exstorage.storage.pickup`, `PickupToStorage` enabled in ExtraStorage, an eligible player filter, and space. The hook respects ExtraStorage's world restrictions, item blacklist and optional whitelist for incoming items. It does not use partner storage or add filters.
- Eligible plain rewards go to storage first. With ExtraStorage's `OnlyStoreWhenInvFull` enabled, they go to the inventory first and only the excess may go to storage. Unstored units follow the usual inventory and overflow rules. Rewards with custom data, including MMOItems and enchanted rewards, are never deposited by CitizenShop: ExtraStorage stores a key and count, not the exact item.
- In `plugins/CitizenShop/trade-settings.yml`, `trade.extra-storage.withdraw` and `trade.extra-storage.deposit` are independently enabled by default. `trade.extra-storage.max-trades-per-click` defaults to 128 and supports 1 to 1024 when storage is active. Run `/ct reload` after changing these settings. No change to `trades.yml` is required.

To check the hook in game, put a filtered vanilla cost in storage and keep part of the cost in your inventory. Open the NPC shop, check the arrow's storage count, then trade and check both balances. Trade for a filtered vanilla reward, then for a custom reward, and check that the custom reward retains its data.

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

If a recipe is missing a cost or reward or fails other validation, startup skips that recipe and loads the valid ones. If `trades.yml` cannot be read as a catalog, CitizenShop starts with no offers. In both cases, trade saves are locked so the original file is not lost. Bad `config.yml`, `gui.yml`, or `trade-settings.yml` files use bundled defaults in memory; an invalid `trade-settings.yml` also disables storage deposits and withdrawals until repaired.

Players with admin or reload permission receive a warning on join. Run `/ct status [page]`, back up the reported file, correct the listed entry, then run `/ct reload`. A successful reload clears the warnings and unlocks trade saves. A failed reload leaves the current state intact.

### Common Issues

> [!WARNING]
> If checkout says the result could not be confirmed, do not retry or reimburse immediately. Review the console for the player's UUID, operation and amounts, then compare the economy, points, inventory and storage records before reconciling. Vault and PlayerPoints do not share an atomic transaction with the inventory or storage.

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

- Upgrade: 20k VND/once
- Resell: i took 20% for 1 plugin selled
