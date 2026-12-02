package org.quang1807.citizenstrade.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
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

    static Object readRaw(byte[] bytes) throws CharacterCodingException {
        return readRaw(decode(bytes));
    }

    private static String decode(byte[] bytes) throws CharacterCodingException {
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }

    private static Object readRaw(String text) {
        LoaderOptions loader = new LoaderOptions();
        loader.setAllowDuplicateKeys(false);
        loader.setCodePointLimit(Integer.MAX_VALUE);
        DumperOptions dumper = new DumperOptions();
        return new Yaml(new SafeConstructor(loader), new Representer(dumper), dumper, loader).load(text);
    }

    @FunctionalInterface
    interface RawValidator {
        void validate(Object raw) throws IOException;
    }

    static YamlConfiguration parse(String source, byte[] bytes) throws IOException {
        return parse(source, bytes, raw -> {});
    }

    static YamlConfiguration parse(String source, byte[] bytes, RawValidator validator) throws IOException {
        try {
            String text = decode(bytes);
            // Bukkit performs ItemStack deserialization. Preflight catches ambiguous or null keys
            // and explicit nulls that Bukkit would otherwise silently interpret as omitted.
            Object raw = readRaw(text);
            if (raw instanceof Map) {
                validateMapping((Map<?, ?>) raw, "", source, Collections.newSetFromMap(new IdentityHashMap<>()));
            }
            validator.validate(raw);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(text);
            return yaml;
        } catch (CharacterCodingException | InvalidConfigurationException | RuntimeException e) {
            throw new IOException("Invalid YAML in " + source + ": " + e.getMessage(), e);
        }
    }

    /** Reports the location of bad YAML without quoting potentially sensitive values or local paths. */
    static String describeFailure(String filename, Exception failure) {
        if (failure instanceof NoSuchFileException) return filename + ": file is missing";
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof MarkedYAMLException) {
                Mark mark = ((MarkedYAMLException) cause).getProblemMark();
                if (mark != null) return filename + ": invalid YAML at line " + (mark.getLine() + 1)
                        + ", column " + (mark.getColumn() + 1);
                break;
            }
        }
        String message = failure.getMessage();
        if (message != null && (message.startsWith(filename + ":") || message.startsWith(filename + "."))) {
            return cleanIssue(message);
        }
        return filename + ": could not read or validate file; see console";
    }

    static String cleanIssue(String message) {
        String oneLine = message.replaceAll("[\\p{Cntrl}\\p{Cf}\\p{Zl}\\p{Zp}§]", "?");
        return oneLine.length() <= 240 ? oneLine : oneLine.substring(0, 237) + "...";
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
