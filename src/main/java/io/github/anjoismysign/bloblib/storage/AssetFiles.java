package io.github.anjoismysign.bloblib.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import io.github.anjoismysign.bloblib.storage.cache.AssetCache;
import io.github.anjoismysign.bloblib.storage.cache.ConfigCodec;
import io.github.anjoismysign.holoworld.cache.FileCache;
import io.github.anjoismysign.holoworld.format.AssetFormat;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/**
 * Reads and writes data asset files as Bukkit configurations, in YAML or JSON.
 * <p>
 * A JSON file is read with Gson instead of the YAML parser, which is faster, and
 * builds the same configuration its YAML counterpart would: nested objects become
 * sections, whole numbers become {@code Integer} (or {@code Long}), decimals become
 * {@code Double}, and objects holding a {@code "=="} key are deserialized as
 * {@link ConfigurationSerializable}s, as Bukkit's YAML loader does.
 */
public final class AssetFiles {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private AssetFiles() {
    }

    /**
     * @return whether {@code file} is a {@code .json} file
     */
    public static boolean isJson(@NotNull File file) {
        return AssetFormat.of(file) == AssetFormat.JSON;
    }

    /**
     * Gets the file a default asset file is actually stored in. A {@code .yml}
     * file that does not exist while its {@code .json} sibling does (because the
     * assets were converted to JSON) resolves to the {@code .json} file, so it
     * is updated in place instead of being created again as YAML.
     *
     * @param file the file, usually a {@code .yml} one
     * @return {@code file}, or its existing {@code .json} sibling
     */
    @NotNull
    public static File existing(@NotNull File file) {
        if (file.exists() || AssetFormat.of(file) != AssetFormat.YAML)
            return file;
        File json = new File(file.getParentFile(), AssetFormat.identifier(file) + AssetFormat.JSON.extension());
        return json.isFile() ? json : file;
    }

    /**
     * Loads a YAML or JSON asset file. Like {@link YamlConfiguration#loadConfiguration(File)},
     * an unreadable file is logged and loads as an empty configuration.
     *
     * @param file the file
     * @return the configuration
     */
    @NotNull
    public static YamlConfiguration load(@NotNull File file) {
        try {
            return read(file);
        } catch (Exception exception) {
            Bukkit.getLogger().log(Level.SEVERE, "Cannot load " + file, exception);
            return new YamlConfiguration();
        }
    }

    /**
     * Loads a YAML or JSON asset file to read assets from it, from the
     * {@link AssetCache} when the file did not change since it was cached.
     * The configuration has no comments, so do not save it back.
     *
     * @param file the file
     * @return the configuration
     * @see #load(File)
     */
    @NotNull
    public static YamlConfiguration loadCached(@NotNull File file) {
        @Nullable FileCache cache = AssetCache.INSTANCE.assets();
        @Nullable FileCache.Stamp stamp = cache == null ? null : FileCache.stamp(file);
        if (stamp == null)
            return load(file);
        byte @Nullable [] payload = cache.get(file, stamp);
        if (payload != null) {
            try {
                return ConfigCodec.decode(payload);
            } catch (IOException ignored) {
                // corrupt entry: parse the file again, which replaces it
            }
        }
        YamlConfiguration configuration;
        try {
            configuration = read(file);
        } catch (Exception exception) {
            Bukkit.getLogger().log(Level.SEVERE, "Cannot load " + file, exception);
            return new YamlConfiguration();
        }
        try {
            cache.put(file, stamp, ConfigCodec.encode(configuration));
        } catch (UnsupportedOperationException ignored) {
            // holds a value that is not a primitive, collection or map: not cached
        }
        return configuration;
    }

    @NotNull
    private static YamlConfiguration read(@NotNull File file) throws Exception {
        YamlConfiguration configuration = new YamlConfiguration();
        if (!file.isFile())
            return configuration;
        if (!isJson(file)) {
            configuration.load(file);
            return configuration;
        }
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            JsonReader jsonReader = new JsonReader(reader);
            if (jsonReader.peek() == JsonToken.END_DOCUMENT)
                return configuration;
            Object root = read(jsonReader);
            if (root instanceof Map<?, ?> map)
                fill(configuration, map);
            else if (root != null)
                throw new IOException("the root of a JSON asset file must be an object");
        }
        return configuration;
    }

    /**
     * Saves a configuration as YAML or JSON, by the extension of {@code file}.
     *
     * @param configuration the configuration
     * @param file          the file
     * @throws IOException if the file cannot be written
     */
    public static void save(@NotNull YamlConfiguration configuration,
                            @NotNull File file) throws IOException {
        if (!isJson(file)) {
            configuration.save(file);
            return;
        }
        @Nullable File parent = file.getParentFile();
        if (parent != null)
            parent.mkdirs();
        Files.writeString(file.toPath(), toJson(configuration), StandardCharsets.UTF_8);
    }

    /**
     * @return the configuration as pretty-printed JSON
     */
    @NotNull
    public static String toJson(@NotNull ConfigurationSection section) {
        return GSON.toJson(json(section)) + System.lineSeparator();
    }

    @Nullable
    private static Object read(@NotNull JsonReader reader) throws IOException {
        switch (reader.peek()) {
            case BEGIN_OBJECT -> {
                Map<String, Object> map = new LinkedHashMap<>();
                reader.beginObject();
                while (reader.hasNext()) {
                    map.put(reader.nextName(), read(reader));
                }
                reader.endObject();
                return deserialize(map);
            }
            case BEGIN_ARRAY -> {
                List<Object> list = new ArrayList<>();
                reader.beginArray();
                while (reader.hasNext()) {
                    list.add(read(reader));
                }
                reader.endArray();
                return list;
            }
            case STRING -> {
                return reader.nextString();
            }
            case NUMBER -> {
                return number(reader.nextString());
            }
            case BOOLEAN -> {
                return reader.nextBoolean();
            }
            case NULL -> {
                reader.nextNull();
                return null;
            }
            default -> throw new IOException("Unexpected JSON token: " + reader.peek());
        }
    }

    /**
     * Types a JSON number the way the YAML loader types the same literal.
     */
    @NotNull
    private static Number number(@NotNull String literal) {
        if (literal.indexOf('.') >= 0 || literal.indexOf('e') >= 0 || literal.indexOf('E') >= 0)
            return Double.parseDouble(literal);
        BigInteger value = new BigInteger(literal);
        if (value.bitLength() < 32)
            return value.intValue();
        if (value.bitLength() < 64)
            return value.longValue();
        return value;
    }

    /**
     * Deserializes a map holding {@code "=="} into its {@link ConfigurationSerializable}.
     */
    @NotNull
    private static Object deserialize(@NotNull Map<String, Object> map) {
        if (!map.containsKey(ConfigurationSerialization.SERIALIZED_TYPE_KEY))
            return map;
        try {
            @Nullable ConfigurationSerializable deserialized = ConfigurationSerialization.deserializeObject(map);
            return deserialized == null ? map : deserialized;
        } catch (IllegalArgumentException exception) {
            return map;
        }
    }

    private static void fill(@NotNull ConfigurationSection section,
                             @NotNull Map<?, ?> map) {
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String key = String.valueOf(entry.getKey());
            Object value = entry.getValue();
            if (value instanceof Map<?, ?> child)
                fill(section.createSection(key), child);
            else
                section.set(key, value);
        }
    }

    @NotNull
    private static JsonElement json(@Nullable Object value) {
        if (value == null)
            return JsonNull.INSTANCE;
        if (value instanceof ConfigurationSection section) {
            JsonObject object = new JsonObject();
            for (String key : section.getKeys(false)) {
                object.add(key, json(section.get(key)));
            }
            return object;
        }
        if (value instanceof ConfigurationSerializable serializable) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put(ConfigurationSerialization.SERIALIZED_TYPE_KEY,
                    ConfigurationSerialization.getAlias(serializable.getClass()));
            map.putAll(serializable.serialize());
            return json(map);
        }
        if (value instanceof Map<?, ?> map) {
            JsonObject object = new JsonObject();
            map.forEach((key, child) -> object.add(String.valueOf(key), json(child)));
            return object;
        }
        if (value instanceof Collection<?> collection) {
            JsonArray array = new JsonArray();
            collection.forEach(child -> array.add(json(child)));
            return array;
        }
        if (value instanceof Object[] objects) {
            JsonArray array = new JsonArray();
            for (Object child : objects) {
                array.add(json(child));
            }
            return array;
        }
        if (value instanceof Boolean bool)
            return new JsonPrimitive(bool);
        if (value instanceof Double number && (number.isNaN() || number.isInfinite()))
            return new JsonPrimitive(number.toString());
        if (value instanceof Float number && (number.isNaN() || number.isInfinite()))
            return new JsonPrimitive(number.toString());
        if (value instanceof BigDecimal || value instanceof Number)
            return new JsonPrimitive((Number) value);
        return new JsonPrimitive(String.valueOf(value));
    }
}
