package org.quang1807.citizenstrade.gui;

import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.quang1807.citizenstrade.gui.TradeEditor.Session;
import org.quang1807.citizenstrade.gui.TradeEditor.ToolMenu;
import org.quang1807.citizenstrade.hooks.MMOItemsHook;
import org.quang1807.citizenstrade.models.TradeDraft;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

final class TradeEditorTools {
    private static final int PER_PAGE = 45;
    private final TradeEditor editor;

    TradeEditorTools(TradeEditor editor) { this.editor = editor; }

    static final class SampleMenu extends ToolMenu {
        final int index;

        SampleMenu(Session session, int index) {
            super(session);
            this.index = index;
        }
    }

    void inspectRequirements(Player player, Session session, int page) {
        if (session.draft.getRequiredItems().stream().noneMatch(TradeEditor::present)) {
            player.sendMessage(editor.message("editor-no-requirements"));
            return;
        }
        choose(player, session, "inspect", "&2Soi nguyên liệu · Chọn ô", session.draft.getRequiredItems(), page,
                index -> showSample(player, session, index, null), false,
                () -> editor.show(player, session));
    }

    void showSample(Player player, Session session, int index, ItemStack sample) {
        ItemStack required = session.draft.getRequiredItems().get(index);
        String requiredId = identity(required);
        String sampleId = identity(sample);
        SampleMenu menu = new SampleMenu(session, index);
        setup(menu, "sample", "&2Soi nguyên liệu · Chọn đồ trong túi");
        menu.inventory.setItem(11, required.clone());
        if (sample != null) menu.inventory.setItem(15, sample.clone());

        String reason = sample == null ? null : editor.plugin().getTradeManager().explainItemMismatch(required, sample);
        String status = sample == null ? "&eBấm một món trong túi để thử" : reason == null ? "&aKhớp loại vật phẩm" : "&cVật phẩm bị từ chối";
        menu.inventory.setItem(4, icon(Material.PAPER, "&eYêu cầu · " + required.getType(), "&7Số lượng: " + required.getAmount(),
                "&7TYPE + ID: " + (requiredId == null ? "Chưa gắn · dùng quy tắc đối chiếu" : requiredId)));
        if (sample != null) menu.inventory.setItem(8, icon(Material.PAPER, "&eMón thử · " + sample.getType(), "&7Số lượng: " + sample.getAmount(),
                "&7TYPE + ID: " + (sampleId == null ? "Không có" : sampleId)));
        menu.inventory.setItem(13, icon(reason == null ? Material.BOOK : Material.BARRIER, status,
                sample == null ? "&7Có thể bấm liên tiếp nhiều món." : reason == null
                        ? (sample.getAmount() < required.getAmount() ? "&eStack này chưa đủ số lượng yêu cầu." : "&7Stack này đủ cho ô đã chọn.")
                        : "&7" + translateMismatch(reason)));

        ItemStack linked = requiredId == null ? linkedTemplate(sampleId, required.getAmount()) : null;
        if (linked != null) {
            menu.button(31, icon(Material.NAME_TAG, "&aGắn ô này với MMOItem đang thử",
                    "&7Trước: " + TradeEditor.itemName(required) + " &7x" + required.getAmount(),
                    "&7Sau: " + TradeEditor.itemName(linked) + " &7x" + linked.getAmount(),
                    "&7" + sampleId, "&eBấm Lưu trong editor để áp dụng."), click -> {
                ItemStack refreshed = linkedTemplate(sampleId, required.getAmount());
                if (refreshed == null) {
                    player.sendMessage(editor.message("editor-template-unavailable"));
                    showSample(player, session, index, sample);
                    return;
                }
                session.draft.getRequiredItems().set(index, refreshed);
                editor.show(player, session);
            });
        } else if (sample != null && requiredId == null) {
            menu.inventory.setItem(31, icon(Material.GRAY_DYE, "&7Có thể gắn bằng mẫu có TYPE + ID và template còn tồn tại"));
        }
        menu.button(45, icon(Material.ARROW, "&eChọn ô yêu cầu khác"),
                click -> inspectRequirements(player, session, index / PER_PAGE));
        menu.button(53, icon(Material.EMERALD, "&aVề màn sửa giao dịch"), click -> editor.show(player, session));
        player.openInventory(menu.inventory);
    }

    private String identity(ItemStack item) {
        return item == null ? null : editor.plugin().getTradeManager().itemIdentity(item);
    }

    private static ItemStack linkedTemplate(String identity, int amount) {
        if (identity == null) return null;
        String[] id = identity.split(":", 2);
        ItemStack template = MMOItemsHook.createPreview(id[0], id[1], null);
        if (template == null) return null;
        template.setAmount(amount);
        return template;
    }

    void startNextTier(Player player, Session session) {
        if (!TradeDraft.sameContents(session.draft, session.baseline)) {
            ToolMenu menu = new ToolMenu(session);
            setup(menu, "unsaved", "&2Công thức nguồn đang sửa");
            menu.button(22, icon(Material.EMERALD, "&aLưu công thức nguồn rồi tiếp tục"), click -> {
                if (editor.save(player, session)) startNextTier(player, session);
            });
            menu.button(45, icon(Material.ARROW, "&eQuay lại sửa"), click -> editor.show(player, session));
            player.openInventory(menu.inventory);
            return;
        }
        List<ItemStack> rewards = session.baseline.getRewardItems();
        long rewardCount = rewards.stream().filter(TradeEditor::present).count();
        if (rewardCount == 0) {
            editor.show(player, session);
            return;
        }
        if (rewardCount == 1) {
            for (int i = 0; i < rewards.size(); i++) {
                if (TradeEditor.present(rewards.get(i))) { chooseInput(player, session, i, 0); return; }
            }
        }
        chooseReward(player, session, 0);
    }

    private void chooseReward(Player player, Session session, int page) {
        choose(player, session, "next-reward", "&2Bậc mới · Chọn thưởng làm đầu vào", session.baseline.getRewardItems(),
                page, index -> chooseInput(player, session, index, 0), false, () -> editor.show(player, session));
    }

    private void chooseInput(Player player, Session session, int reward, int page) {
        List<ItemStack> inputs = session.baseline.getRequiredItems();
        if (inputs.size() == 1) {
            confirmTier(player, session, reward, 0, () -> editor.show(player, session));
            return;
        }
        boolean canAppend = inputs.size() < session.layout.itemSlots(false).size();
        choose(player, session, "next-input", "&2Bậc mới · Chọn ô cần thay", inputs, page,
                index -> confirmTier(player, session, reward, index, () -> chooseInput(player, session, reward, page)),
                canAppend, () -> chooseReward(player, session, reward / PER_PAGE));
    }

    private void confirmTier(Player player, Session session, int reward, int replacement, Runnable back) {
        List<ItemStack> inputs = session.baseline.getRequiredItems();
        ItemStack from = replacement < inputs.size() ? inputs.get(replacement) : null;
        ItemStack to = session.baseline.getRewardItems().get(reward);
        ToolMenu menu = new ToolMenu(session);
        setup(menu, "next-confirm", "&2Bậc mới · Xem trước");
        if (TradeEditor.present(from)) menu.inventory.setItem(11, from.clone());
        menu.inventory.setItem(15, to.clone());
        NPC npc = TradeEditor.npc(session.npcId);
        menu.inventory.setItem(13, icon(Material.ARROW, "&eNPC " + (npc == null ? session.npcId : npc.getName()),
                "&7Trước: " + (TradeEditor.present(from) ? describe(from) : "ô mới"),
                "&7Sau: " + describe(to), "&7Các nguyên liệu phụ, tiền và điểm yêu cầu được giữ."));
        menu.button(31, icon(Material.EMERALD, "&aTạo bản nháp bậc mới"), click -> {
            session.draft = TradeDraft.nextTier(session.baseline, reward, replacement);
            session.nextTier = true;
            editor.show(player, session);
        });
        menu.button(45, icon(Material.ARROW, "&eQuay lại"), click -> back.run());
        player.openInventory(menu.inventory);
    }

    private void choose(Player player, Session session, String key, String title, List<ItemStack> items,
                        int page, IntConsumer action, boolean canAppend, Runnable back) {
        ToolMenu menu = new ToolMenu(session);
        setup(menu, key, title);
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < items.size(); i++) {
            int index = page * PER_PAGE + i;
            if (TradeEditor.present(items.get(index))) menu.button(i, items.get(index).clone(), click -> action.accept(index));
        }
        if (page > 0) menu.button(48, icon(Material.ARROW, "&eTrang trước"),
                click -> choose(player, session, key, title, items, page - 1, action, canAppend, back));
        if ((page + 1) * PER_PAGE < items.size()) menu.button(50, icon(Material.ARROW, "&eTrang sau"),
                click -> choose(player, session, key, title, items, page + 1, action, canAppend, back));
        if (canAppend) menu.button(53, icon(Material.EMERALD, "&aThêm ô mới"), click -> action.accept(items.size()));
        menu.button(45, icon(Material.ARROW, "&eQuay lại"), click -> back.run());
        player.openInventory(menu.inventory);
    }

    private void setup(ToolMenu menu, String key, String fallbackTitle) {
        String title = editor.config().getString("trade-editor-tools." + key + "-title", fallbackTitle);
        menu.inventory = Bukkit.createInventory(menu, 54, editor.color(title));
    }

    private ItemStack icon(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(editor.color(name));
        meta.setLore(Arrays.stream(lore).map(editor::color).collect(java.util.stream.Collectors.toList()));
        item.setItemMeta(meta);
        return item;
    }

    private static String describe(ItemStack item) { return TradeEditor.itemName(item) + " &7x" + item.getAmount(); }

    static String translateMismatch(String reason) {
        if (reason.startsWith("MMOItems differ: ")) return "Sai TYPE + ID." + reason.substring("MMOItems differ: ".length())
                .replace("shop=", " Yêu cầu ").replace(" player=", " · Mẫu ").replace("<not an MMOItem>", "không có ID");
        if (reason.startsWith("ambiguous legacy")) return "Ô cũ khớp nhiều template. Hãy chọn và gắn đúng TYPE + ID.";
        if (reason.startsWith("material differs: ")) return "Sai chất liệu." + reason.substring("material differs: ".length())
                .replace("shop=", " Yêu cầu ").replace(" player=", " · Mẫu ");
        if (reason.startsWith("name differs: ")) return "Tên hoặc màu tên khác.";
        if (reason.startsWith("lore line")) return "Thiếu dòng lore, sai màu hoặc sai thứ tự lore.";
        if (reason.startsWith("CustomModelData")) return "CustomModelData khác.";
        if (reason.contains("enchant")) return "Phù phép khác hoặc cấp quá thấp.";
        if (reason.contains("damaged")) return "Món thử có độ bền thấp hơn yêu cầu.";
        if (reason.contains("no data")) return "Món thử thiếu dữ liệu vật phẩm.";
        return "Dữ liệu vật phẩm không khớp. " + ChatColor.stripColor(reason);
    }
}
