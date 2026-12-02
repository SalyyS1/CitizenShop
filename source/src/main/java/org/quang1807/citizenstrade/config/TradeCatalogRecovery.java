package org.quang1807.citizenstrade.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Isolates Bukkit conversion errors when the raw YAML catalog still has unambiguous entries. */
final class TradeCatalogRecovery {
    private TradeCatalogRecovery() {}

    static void validateCatalogShape(Object raw) throws IOException {
        if (!(raw instanceof Map) || !((Map<?, ?>) raw).containsKey("trades")) return;
        Map<?, ?> catalog = requireMapping(((Map<?, ?>) raw).get("trades"), "trades");
        for (Map.Entry<?, ?> npc : catalog.entrySet()) {
            String npcPath = "trades." + npc.getKey();
            for (Map.Entry<?, ?> trade : requireMapping(npc.getValue(), npcPath).entrySet()) {
                validateRecipeShape(trade.getValue(), npcPath + "." + trade.getKey());
            }
        }
    }

    private static void validateRecipeShape(Object raw, String path) throws IOException {
        for (Map.Entry<?, ?> field : requireMapping(raw, path).entrySet()) {
            String key = String.valueOf(field.getKey());
            Object value = field.getValue();
            switch (key) {
                case "requiredItems":
                case "rewardItems":
                    if (!(value instanceof List)) throw invalid(path + "." + key, "a list of Bukkit item stacks");
                    break;
                case "requiredMoney":
                case "rewardMoney":
                case "requiredPoints":
                case "rewardPoints":
                    if (!(value instanceof Number)) throw invalid(path + "." + key, "a number");
                    break;
                default:
                    throw new IOException("trades.yml: unknown recipe field " + path + "." + key);
            }
        }
    }

    private static Map<?, ?> requireMapping(Object value, String path) throws IOException {
        if (value instanceof Map && !((Map<?, ?>) value).containsKey("==")) return (Map<?, ?>) value;
        throw invalid(path, "a mapping");
    }

    private static IOException invalid(String path, String expected) {
        return new IOException("trades.yml: " + path + " must be " + expected);
    }

    static YamlConfiguration recover(byte[] bytes, List<String> issues) throws IOException {
        Object raw = StrictYaml.readRaw(bytes);
        if (!(raw instanceof Map) || !(((Map<?, ?>) raw).get("trades") instanceof Map)) {
            throw new IOException("trades.yml: trades must be a mapping");
        }
        Map<?, ?> npcs = (Map<?, ?>) ((Map<?, ?>) raw).get("trades");
        Yaml dumper = new Yaml();
        YamlConfiguration recovered = new YamlConfiguration();
        ConfigurationSection catalog = recovered.createSection("trades");
        forEachValidKey(npcs, "trades", issues, (npcId, recipes) -> {
            String npcPath = "trades." + npcId;
            if (!(recipes instanceof Map)) {
                issues.add("trades.yml: " + npcPath + " must be a mapping");
                return;
            }
            ConfigurationSection npc = catalog.createSection(npcId);
            forEachValidKey((Map<?, ?>) recipes, npcPath, issues, (tradeId, recipe) -> {
                String path = npcPath + "." + tradeId;
                try {
                    validateRecipeShape(recipe, path);
                } catch (IOException e) {
                    issues.add(e.getMessage());
                    return;
                }
                try {
                    byte[] yaml = dumper.dump(recipe).getBytes(StandardCharsets.UTF_8);
                    YamlConfiguration parsed = StrictYaml.parse("trades.yml", yaml);
                    npc.createSection(tradeId, parsed.getValues(false));
                } catch (IOException | RuntimeException e) {
                    // The isolated snippet does not have the original file's line positions.
                    issues.add("trades.yml: " + path + " contains invalid YAML data or an unreadable item");
                }
            });
        });
        return recovered;
    }

    private static void forEachValidKey(Map<?, ?> map, String path, List<String> issues,
                                       BiConsumer<String, Object> action) {
        Map<String, Integer> counts = new HashMap<>();
        for (Object key : map.keySet()) {
            if (validKey(key)) counts.merge(key.toString(), 1, Integer::sum);
        }
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object key = entry.getKey();
            if (!validKey(key)) {
                issues.add("trades.yml: " + path + " contains an invalid identifier");
            } else if (counts.get(key.toString()) > 1) {
                issues.add("trades.yml: " + path + "." + key + " has ambiguous identifiers");
                counts.put(key.toString(), 0);
            } else if (counts.get(key.toString()) == 1) {
                action.accept(key.toString(), entry.getValue());
            }
        }
    }

    private static boolean validKey(Object key) {
        return (key instanceof String || key instanceof Integer || key instanceof Long)
                && !key.toString().trim().isEmpty() && !"==".equals(key) && key.toString().indexOf('.') < 0;
    }
}
