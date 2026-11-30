package org.quang1807.citizenstrade.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.representer.Representer;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

final class StrictYaml {
    private StrictYaml() {}

    static byte[] readIfPresent(File file) throws IOException {
        try {
            return Files.readAllBytes(file.toPath());
        } catch (NoSuchFileException e) {
            return null;
        }
    }

    static YamlConfiguration parse(String source, byte[] bytes) throws IOException {
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            LoaderOptions loader = new LoaderOptions();
            loader.setAllowDuplicateKeys(false);
            loader.setCodePointLimit(Integer.MAX_VALUE);
            DumperOptions dumper = new DumperOptions();
            // Bukkit performs ItemStack deserialization. Preflight catches ambiguous or null keys
            // and explicit nulls that Bukkit would otherwise silently interpret as omitted.
            Object raw = new Yaml(new SafeConstructor(loader), new Representer(dumper), dumper, loader).load(text);
            if (raw instanceof Map) {
                validateMapping((Map<?, ?>) raw, "", source, Collections.newSetFromMap(new IdentityHashMap<>()));
            }
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(text);
            return yaml;
        } catch (CharacterCodingException | InvalidConfigurationException | RuntimeException e) {
            throw new IOException("Invalid YAML in " + source + ": " + e.getMessage(), e);
        }
    }

    private static void validateMapping(Map<?, ?> map, String path, String source, Set<Map<?, ?>> parents)
            throws IOException {
        if (!parents.add(map)) throw new IOException(source + ": recursive mapping at " + path);
        Set<String> keys = new HashSet<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object rawKey = entry.getKey();
            String key = String.valueOf(rawKey);
            String next = path.isEmpty() ? key : path + "." + key;
            // Bukkit converts section keys to strings and treats dots as path separators.
            if (!(rawKey instanceof String || rawKey instanceof Integer || rawKey instanceof Long)
                    || key.trim().isEmpty() || key.indexOf('.') >= 0 || !keys.add(key)) {
                throw new IOException(source + ": invalid or duplicate key " + next);
            }
            Object value = entry.getValue();
            if (value == null) throw new IOException(source + ": null at " + next + "; omit the key for defaults");
            if (value instanceof Map) validateMapping((Map<?, ?>) value, next, source, parents);
        }
        parents.remove(map);
    }
}
