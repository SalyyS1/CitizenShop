# CitizenShop

NPC trading shops for Minecraft servers: give Citizens or FancyNpcs NPCs custom trades paid with items, money or points.

[Tiếng Việt](README.md) | **English** | [Admin wiki (Vietnamese)](https://salyys1.github.io/CitizenShop/)

## Features

- **NPC shops on Citizens and FancyNpcs**: use either plugin, or both at once.
- **Flexible costs and rewards**: items, Vault money and PlayerPoints points.
- **In-game editors**: create, edit, delete, reorder and renumber trades from menus, no YAML editing needed.
- **Bulk trading**: Shift-left-click trades as many times as the player can afford, within a safe limit.
- **Reliable item matching**: one fixed rule that tolerates added data (for example AdvancedEnchantments) and MMOItems gems or upgrades.
- **Integrations**: MMOItems (browser, links, conversion of old items) and ExtraStorage (pay from storage, deposit rewards).
- **Configurable layout**: trades per page, buttons and arrows in `gui.yml`.
- **Safe loading**: bad data is reported in game and locks saving instead of overwriting the original file.

## Requirements

| Component | Status | Notes |
| --- | --- | --- |
| Spigot or Paper server | Required | Built against Spigot API 1.21; the descriptor declares `api-version: 1.20`. See [Version compatibility](#version-compatibility). |
| Java | Required | The version your server needs. Building from source needs JDK 21. |
| [Vault](https://www.spigotmc.org/resources/vault.34315/) + an economy plugin | Required | Vault and an economy plugin (for example EssentialsX) are required; without either, the plugin disables itself. |
| [Citizens](https://www.spigotmc.org/resources/citizens.13811/) | Required: at least one NPC plugin | Citizens, FancyNpcs, or both. |
| [FancyNpcs](https://github.com/FancyInnovations/FancyPlugins) | Required: at least one NPC plugin | See [FancyNpcs](#fancynpcs). |
| [PlayerPoints](https://www.spigotmc.org/resources/playerpoints.80745/) | Optional | Point costs and rewards. |
| MMOItems + MythicLib | Optional | See [MMOItems](#mmoitems). |
| [ExtraStorage](https://github.com/HSGamer/ExtraStorage) 3.16.1 or 3.16.2 | Optional | See [ExtraStorage](#extrastorage). |

If neither Citizens nor FancyNpcs is enabled, CitizenShop disables itself and prints a message in the console.

## Installation

1. Install Vault, an economy plugin, and Citizens and/or FancyNpcs.
2. Put the CitizenShop JAR in the server's `plugins` folder.
3. Restart the server. CitizenShop creates its config files in `plugins/CitizenShop/`.
4. Optional: install PlayerPoints, MMOItems or ExtraStorage, then restart again.

## Quick start: your first trade

1. Create an NPC with Citizens or FancyNpcs.
2. Run `/ct` and choose the NPC from the selection menu.
3. Click **Thêm giao dịch mới** (add trade) to open the editor.
4. In the editor, left-click an item in your inventory to add it as a requirement, right-click to add it as a reward. Hold Shift to copy the whole stack. Use the money and points buttons for currency.
5. Click **Lưu giao dịch** (save). Players can now right-click the NPC to open its shop.

Menu labels come from `gui.yml` and are Vietnamese by default; you can rename them there.

## Usage

### Players

- Right-click an NPC that has trades to open its shop. Browse pages with the control panel.
- Left-click a reward slot to trade once.
- Shift-left-click to trade as many times as you can afford, up to 1,024 item reward entries per click (always at least one exchange). When ExtraStorage is active, its configured limit also applies.
- Hover the arrow to see the cost of one exchange and what is missing. If the catalog changes while the shop is open, check the refreshed offer before trading again.

### Admins

- `/ct` opens the NPC selection menu. It lists NPCs from both plugins: Citizens first by numeric ID, then FancyNpcs by name.
- Sneak + left-click an NPC that has trades to open its trade management menu directly (needs `citizenshop.admin`).
- In trade management: add trades, open one to edit, right-click to delete, reorder trade IDs, Shift-click to change a trade ID.
- In the editor: click a configured item in the top menu to set its amount, right-click it to remove it. **Soi nguyên liệu** tests an inventory item against one requirement, and for an old item lets you link that slot to the exact MMOItems template. **Tạo bậc tiếp theo** starts a new draft from a saved trade, using one of its rewards as an input.

When CitizenShop handles a click on an NPC that has trades, the NPC plugin's own click actions for that click do not run. This is the same for Citizens and FancyNpcs.

## Commands

All commands are player-only. Aliases: `/citizentrade`, `/ctrade`, `/citizenshop`.

| Command | Permission | Description |
| --- | --- | --- |
| `/ct` | `citizenshop.admin` | Open the NPC selection menu. |
| `/ct reload` | `citizenshop.reload` | Reload config files and trades. |
| `/ct status [page]` | `citizenshop.admin` or `citizenshop.reload` | Show data loading issues. |
| `/ct convertmmo` | `citizenshop.admin` | Preview converting old MMOItems copies into real MMOItems. |
| `/ct convertmmo confirm` | `citizenshop.admin` | Back up `trades.yml`, then convert. |
| `/ct help` | none | Show help. |

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `citizenshop.admin` | op | Manage trades, `/ct`, sneak + left-click shortcut, `/ct convertmmo`. |
| `citizenshop.reload` | op | `/ct reload`, independent of admin access. |
| `citizenshop.use` | everyone | Use NPC shops. |
| `citizentrade.admin` | op | Legacy alias, grants `citizenshop.admin`. |
| `citizentrade.reload` | false | Legacy alias, grants `citizenshop.reload`. |
| `citizentrade.use` | everyone | Legacy node. Denying either `citizenshop.use` or `citizentrade.use` blocks shop access. |

Admin and reload holders also receive data loading warnings on join.

## Configuration

Files live in `plugins/CitizenShop/`. Bundled defaults: [source/src/main/resources](source/src/main/resources).

| File | Purpose |
| --- | --- |
| `config.yml` | Messages and general settings. |
| `gui.yml` | Titles, items and layout of every menu. |
| `trade-settings.yml` | Matching debug and ExtraStorage settings. |
| `trades.yml` | Trade catalog, written by the in-game editor. |

Run `/ct reload` after editing. A failed reload keeps the current configuration and catalog running; use `/ct status` to find what to fix.

### Shop layout (`gui.yml`)

- `npc-shop.trade-rows`: one entry per trade on a page (`required` slots, `arrow` slot, clickable `reward` slot). Add or remove entries to change trades per page. The default uses all 6 rows.
- `npc-shop.control-panel.<button>.slot`: move a button, or set `-1` to hide it.
- `npc-shop.arrow-item.show-availability`: show one-exchange costs and shortages on the arrows (on by default).
- `npc-shop.remember-last-page`: `false` (default) always opens the shop on page 1.
- Settings missing from an older `gui.yml` use built-in defaults. If the layout is invalid, startup uses the whole bundled layout in memory; reload rejects it and keeps the current layout.

### Trade keys in `trades.yml`

| NPC plugin | Key | Example |
| --- | --- | --- |
| Citizens | Numeric NPC ID (unchanged from earlier versions) | `12` |
| FancyNpcs | `fancynpcs-<FancyNpcs NPC id>` | `fancynpcs-<id>` |

The FancyNpcs key uses the NPC's internal id, not its display name, so renaming a FancyNpcs NPC keeps its trades.

### Item matching

There is one fixed rule (the old `strict`/`basic`/`flexible`/`mmoitems` modes were removed):

- **MMOItems**: matched by TYPE + ID only. Gems, upgrades, stats and lore changes are ignored.
- **Other items**: everything on the shop item must be on the player item, exactly; the player item may only add things. That means the same material and CustomModelData, identical name including colors, every shop lore line with the same colors in the same order, shop enchantments at the same or higher level, not more damaged, and all hidden data (NBT) of the shop item with the same values. Only the anvil repair cost and attribute modifiers with amount 0 are ignored.
- A linked MMOItem requires the same TYPE + ID. A named old snapshot with lore can also accept its MMOItem when material and normalized name (color, case and Latin small capitals ignored) identify exactly one template. If several match, link the exact ID in the editor. A plain item can still pay for an old snapshot under the normal rule.

Set `trade.debug-nbt-matching: true` in `trade-settings.yml` to log comparison details to the console.

## Integrations

### Citizens

Existing Citizens shops keep working with their numeric IDs. Right-click opens the shop, sneak + left-click opens management for admins.

### FancyNpcs

Same interactions as Citizens. Trades are stored under `fancynpcs-<id>` (see [Trade keys](#trade-keys-in-tradesyml)).

FancyNpcs support was checked against the [FancyNpcs 2.12.1 API source](https://github.com/FancyInnovations/FancyPlugins/tree/23cdba171b66c7d7eae242f8c27bba6b75f884b1/plugins/fancynpcs-v2). It has not yet been tested on a real server, so test it on a staging server before production use. Folia is not supported.

### Vault and PlayerPoints

Vault provides money costs and rewards through your economy plugin. PlayerPoints, when installed, provides point costs and rewards. Neither shares an atomic transaction with the inventory or storage; see [Checkout could not be confirmed](#checkout-could-not-be-confirmed).

### MMOItems

- Linked MMOItems, and old snapshots with a unique template match, use the current MMOItems config. The shop shows a stable template preview and builds fresh items before charging. If a linked reward cannot be built, the whole exchange is refused with no charge.
- **Thêm từ MMOItems** in the editor opens a browser (types, then items, like `/mi browse`). Left-click adds a requirement, right-click a reward, Shift adds a full stack, clicking the same item again raises its amount.
- Clicking an MMOItem in your inventory while editing copies its clean base item by TYPE + ID.
- `/ct convertmmo` previews converting old trade items that are copies of MMOItems (matched by name without colors, then lore). `/ct convertmmo confirm` backs up `trades.yml` and converts. Items without a custom name are never touched. Confirm is refused while data loading issues exist.

### ExtraStorage

[ExtraStorage 3.16.1](https://github.com/HSGamer/ExtraStorage/tree/6b7b91506bf74e8e2d7425116fbc87b9d43d97d4) and [3.16.2](https://github.com/HSGamer/ExtraStorage/tree/bf78b382b0fdd23db739abb45927716e4b2e5f39) are supported. Restart the server after installing or replacing JARs. Without a compatible ExtraStorage, trades use the inventory only.

- **Withdraw**: costs come from the hotbar and main inventory first, then the player's own active storage. The arrow tooltip shows how much would come from storage. Stored custom items pay only if ExtraStorage can rebuild them and the CitizenShop matcher accepts them.
- **Deposit**: eligible plain rewards go to storage first. With ExtraStorage `OnlyStoreWhenInvFull`, they go to the inventory first and only the excess may go to storage. Rewards with custom data (MMOItems, enchanted items and similar) are never deposited, because ExtraStorage stores a key and a count, not the exact item.
- **Permissions**: storage use needs `exstorage.command.player.open`. Deposits also need `exstorage.storage.pickup`, `PickupToStorage` enabled, a matching filter and free space. World restrictions, the blacklist and the optional whitelist are respected. Partner storage is not used and filters are not added.

Settings in `trade-settings.yml` (run `/ct reload` after changing; `trades.yml` needs no change):

| Key | Default | Description |
| --- | --- | --- |
| `trade.extra-storage.withdraw` | `true` | Take costs from storage after the inventory. |
| `trade.extra-storage.deposit` | `true` | Deposit eligible rewards into storage. |
| `trade.extra-storage.max-trades-per-click` | `128` | Bulk trade limit while storage is active (1 to 1024). |

To check the hook in game: put part of a filtered vanilla cost in storage and keep the rest in your inventory, check the arrow's storage count, trade, and compare both balances. Then trade for a filtered vanilla reward and a custom reward, and check that the custom reward keeps its data.

## Troubleshooting

### Data loading warnings

- An invalid recipe (for example missing a cost or reward) is skipped at startup; valid recipes still load.
- If `trades.yml` cannot be read as a catalog, the plugin starts with no offers.
- In both cases, trade saves are locked so the original file is not overwritten.
- A bad `config.yml`, `gui.yml` or `trade-settings.yml` falls back to bundled defaults in memory. A bad `trade-settings.yml` also disables storage withdrawals and deposits until fixed.

Admins and reload holders get a warning on join. Run `/ct status [page]`, back up the reported file, fix the listed entry, then run `/ct reload`. A successful reload clears the warnings and unlocks saving; a failed reload keeps the current state.

### Checkout could not be confirmed

> [!WARNING]
> If checkout says the result could not be confirmed, do not retry or refund right away. Find the player's UUID, operation and amounts in the console, then compare economy, points, inventory and storage records before reconciling.

### Common issues

| Problem | Check |
| --- | --- |
| Plugin disables itself on startup | Vault and an economy plugin are installed, and Citizens or FancyNpcs is enabled. |
| NPC does not open a shop | The NPC has trades; its key in `trades.yml` is the Citizens ID or `fancynpcs-<id>`; the player has `citizenshop.use`. |
| Money trades fail | Vault and an economy plugin are running; check the console for economy errors. |
| Items do not match | Compare against [Item matching](#item-matching) (there is no mode to change) and enable `trade.debug-nbt-matching`. |
| Cannot save trades | Data loading issues lock saving; see `/ct status`. |

## Developer API

`getNpcTrades()` and `TradeDataManager.snapshotTrades()` return detached maps with read-only recipes. Editing either map alone does not change the live catalog. To change it:

1. Take a fresh `snapshotTrades()`.
2. Use `TradeDraft.copy(existing)` to edit a recipe, or `new TradeData()` for a new one, and replace the affected entries.
3. Call `commitTrades(snapshot)` on the server thread and check its boolean result.

```java
CitizenShop plugin = CitizenShop.getInstance();
Map<String, Map<String, TradeData>> npcTrades = plugin.getNpcTrades();

TradeManager tradeManager = plugin.getTradeManager();
boolean canAfford = tradeManager.canAffordTrade(player, tradeData);
boolean success = tradeManager.executeTrade(player, tradeData, times);
```

Catalog keys follow [Trade keys in `trades.yml`](#trade-keys-in-tradesyml).

## Build from source

Requires JDK 21 and Maven.

```bash
cd source
mvn package
```

The JAR is written to `source/target/`. Dependencies and versions: [source/pom.xml](source/pom.xml).

## Version compatibility

- **Build**: Spigot API 1.21 with JDK 21 ([source/pom.xml](source/pom.xml)). The bytecode targets Java 8, but that is not a claim that Java 8 servers are supported.
- **Server**: the [descriptor](source/src/main/resources/plugin.yml) declares `api-version: 1.20`, which is not a compatibility guarantee. Validate this build on your exact server and plugin versions before deploying.

## Authors

- **Fin12n**: author
- **SalyVn**: co-author

## License

[PolyForm Noncommercial License 1.0.0](LICENSE.md).

- You may use, modify and make your own versions of CitizenShop for noncommercial purposes.
- Commercial use is not allowed, including selling the plugin or modified versions.
- If you share copies, include the license and its `Required Notice` line.
