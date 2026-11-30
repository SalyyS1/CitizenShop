package org.quang1807.citizenstrade.hooks;

import org.bukkit.Material;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Resolves old shop snapshots against template names, independently of random item rolls. */
final class LegacyMmoItemIndex {
    private static final Pattern COLORS = Pattern.compile(
            "(?i)(?:[§&][0-9a-fk-orx]|&#[0-9a-f]{6}|</?#[0-9a-f]{6}>|\\{#[0-9a-f]{6}\\})");
    private static final Pattern SPACES = Pattern.compile("[\\p{Z}\\s]+");
    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘꞯʀꜱᴛᴜᴠᴡxʏᴢ";
    private final Map<Material, Map<String, List<String[]>>> byMaterial = new EnumMap<>(Material.class);

    void add(Material material, String name, String type, String id) {
        if (material == null) return;
        String normalized = normalize(name);
        if (!normalized.isEmpty()) {
            byMaterial.computeIfAbsent(material, key -> new HashMap<>())
                    .computeIfAbsent(normalized, key -> new ArrayList<>())
                    .add(new String[]{type, id});
        }
    }

    List<String[]> find(Material material, String name) {
        return byMaterial.getOrDefault(material, Collections.emptyMap())
                .getOrDefault(normalize(name), Collections.emptyList());
    }

    static String normalize(String name) {
        if (name == null) return "";
        String plain = COLORS.matcher(name).replaceAll("");
        plain = Normalizer.normalize(plain, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        StringBuilder normalized = new StringBuilder(plain.length());
        for (int i = 0; i < plain.length(); i++) {
            char character = plain.charAt(i);
            int smallCap = SMALL_CAPS.indexOf(character);
            normalized.append(smallCap < 0 ? character : (char) ('a' + smallCap));
        }
        return SPACES.matcher(Normalizer.normalize(normalized, Normalizer.Form.NFC)).replaceAll(" ").trim();
    }
}
