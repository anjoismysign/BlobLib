package io.github.anjoismysign.bloblib.storage.cache;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Encodes a loaded {@link YamlConfiguration} to bytes and back, for the asset cache.
 * <p>
 * Assets only hold primitives, collections and maps, so only those are encoded,
 * each kept as the type Bukkit's YAML loader produces: sections, the plain maps
 * found inside lists, lists, strings, booleans, {@code Integer}, {@code Long},
 * {@code BigInteger} and {@code Double}. A configuration holding anything else
 * (such as a serialized Bukkit object) is not cached and is parsed every time.
 * Comments are not kept, since assets are only read.
 */
public final class ConfigCodec {
    /**
     * Bump whenever the encoding changes.
     */
    public static final int VERSION = 1;

    private static final byte NULL = 0;
    private static final byte SECTION = 1;
    private static final byte MAP = 2;
    private static final byte LIST = 3;
    private static final byte STRING = 4;
    private static final byte INTEGER = 5;
    private static final byte LONG = 6;
    private static final byte DOUBLE = 7;
    private static final byte FALSE = 8;
    private static final byte TRUE = 9;
    private static final byte BIG_INTEGER = 10;

    private ConfigCodec() {
    }

    /**
     * @param configuration a loaded configuration
     * @return the encoded configuration
     * @throws UnsupportedOperationException if it holds a value that is not a
     *                                       primitive, collection or map
     */
    public static byte @NotNull [] encode(@NotNull YamlConfiguration configuration) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            write(output, configuration, Collections.newSetFromMap(new IdentityHashMap<>()));
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
        return bytes.toByteArray();
    }

    /**
     * @param payload an encoded configuration
     * @return the configuration
     * @throws IOException if the payload is corrupt
     */
    @NotNull
    public static YamlConfiguration decode(byte @NotNull [] payload) throws IOException {
        YamlConfiguration configuration = new YamlConfiguration();
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload))) {
            if (input.readByte() != SECTION)
                throw new IOException("The root of an encoded configuration must be a section");
            fill(input, configuration);
            if (input.available() > 0)
                throw new IOException("Trailing bytes after the configuration");
        } catch (RuntimeException exception) {
            throw new IOException(exception);
        }
        return configuration;
    }

    private static void write(@NotNull DataOutputStream output,
                              @Nullable Object value,
                              @NotNull Set<Object> path) throws IOException {
        if (value == null) {
            output.writeByte(NULL);
            return;
        }
        if (value instanceof ConfigurationSection
                || value instanceof Map<?, ?>
                || value instanceof List<?>) {
            if (!path.add(value))
                throw new UnsupportedOperationException("Recursive values cannot be cached");
            writeContainer(output, value, path);
            path.remove(value);
            return;
        }
        switch (value) {
            case String string -> {
                output.writeByte(STRING);
                writeString(output, string);
            }
            case Integer number -> {
                output.writeByte(INTEGER);
                output.writeInt(number);
            }
            case Long number -> {
                output.writeByte(LONG);
                output.writeLong(number);
            }
            case Double number -> {
                output.writeByte(DOUBLE);
                output.writeDouble(number);
            }
            case Boolean bool -> output.writeByte(bool ? TRUE : FALSE);
            case BigInteger number -> {
                output.writeByte(BIG_INTEGER);
                writeString(output, number.toString());
            }
            default -> throw new UnsupportedOperationException("Cannot cache " + value.getClass().getName());
        }
    }

    private static void writeContainer(@NotNull DataOutputStream output,
                                       @NotNull Object value,
                                       @NotNull Set<Object> path) throws IOException {
        switch (value) {
            case ConfigurationSection section -> {
                Set<String> keys = section.getKeys(false);
                output.writeByte(SECTION);
                output.writeInt(keys.size());
                for (String key : keys) {
                    writeString(output, key);
                    write(output, section.get(key), path);
                }
            }
            case Map<?, ?> map -> {
                output.writeByte(MAP);
                writeMap(output, map, path);
            }
            case List<?> list -> {
                output.writeByte(LIST);
                output.writeInt(list.size());
                for (Object element : list) {
                    write(output, element, path);
                }
            }
            default -> throw new UnsupportedOperationException("Cannot cache " + value.getClass().getName());
        }
    }

    private static void writeMap(@NotNull DataOutputStream output,
                                 @NotNull Map<?, ?> map,
                                 @NotNull Set<Object> path) throws IOException {
        output.writeInt(map.size());
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            write(output, entry.getKey(), path);
            write(output, entry.getValue(), path);
        }
    }

    private static void fill(@NotNull DataInputStream input,
                             @NotNull ConfigurationSection section) throws IOException {
        int size = size(input);
        for (int i = 0; i < size; i++) {
            String key = readString(input);
            byte kind = input.readByte();
            if (kind == SECTION)
                fill(input, section.createSection(key));
            else
                section.set(key, read(input, kind));
        }
    }

    @Nullable
    private static Object read(@NotNull DataInputStream input,
                               byte kind) throws IOException {
        return switch (kind) {
            case NULL -> null;
            case MAP -> readMap(input);
            case LIST -> {
                int size = size(input);
                List<Object> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(read(input, input.readByte()));
                }
                yield list;
            }
            case STRING -> readString(input);
            case INTEGER -> input.readInt();
            case LONG -> input.readLong();
            case DOUBLE -> input.readDouble();
            case FALSE -> false;
            case TRUE -> true;
            case BIG_INTEGER -> new BigInteger(readString(input));
            case SECTION -> throw new IOException("A section can only be the value of a section");
            default -> throw new IOException("Unknown value kind " + kind);
        };
    }

    @NotNull
    private static Map<Object, Object> readMap(@NotNull DataInputStream input) throws IOException {
        int size = size(input);
        Map<Object, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            Object key = read(input, input.readByte());
            map.put(key, read(input, input.readByte()));
        }
        return map;
    }

    private static void writeString(@NotNull DataOutputStream output,
                                    @NotNull String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        output.writeInt(bytes.length);
        output.write(bytes);
    }

    @NotNull
    private static String readString(@NotNull DataInputStream input) throws IOException {
        byte[] bytes = new byte[size(input)];
        input.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static int size(@NotNull DataInputStream input) throws IOException {
        int size = input.readInt();
        if (size < 0 || size > input.available())
            throw new IOException("Invalid size " + size);
        return size;
    }
}
