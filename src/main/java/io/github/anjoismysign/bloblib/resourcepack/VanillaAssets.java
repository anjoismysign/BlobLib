package io.github.anjoismysign.bloblib.resourcepack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.anjoismysign.bloblib.BlobLib;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.logging.Logger;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * The vanilla client assets the generated resource pack needs, which the server
 * jar does not ship: the item definitions (assets/minecraft/items) that players
 * without the resource pack fall back to, and the client's version.json.
 * <p>
 * They are extracted from the client jar of the running version, downloaded from
 * Mojang once and cached in plugins/BlobLib/cache/vanilla/&lt;version&gt;.
 * Nothing of it is redistributed by BlobLib.
 */
public final class VanillaAssets {
    private static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final String ITEMS = "assets/minecraft/items/";
    private static final String COMPLETE = ".complete";

    private VanillaAssets() {
    }

    @NotNull
    private static Path directory(@NotNull String version) {
        return BlobLib.getInstance().getDataFolder().toPath()
                .resolve("cache").resolve("vanilla").resolve(version);
    }

    /**
     * Makes sure the vanilla assets of the running version are cached, downloading
     * them if they are not. Blocks while downloading.
     *
     * @return The directory holding 'items/' and 'version.json', or null if they
     * could not be downloaded.
     */
    @Nullable
    public static Path ensure() {
        String version = Bukkit.getMinecraftVersion();
        Path directory = directory(version);
        if (Files.exists(directory.resolve(COMPLETE)))
            return directory;
        Logger logger = BlobLib.getInstance().getLogger();
        logger.info("Downloading the vanilla item definitions of " + version + " for the resource pack, this only happens once per version...");
        try {
            download(version, directory);
            return directory;
        } catch (IOException | InterruptedException exception) {
            if (exception instanceof InterruptedException)
                Thread.currentThread().interrupt();
            logger.warning("Could not download the vanilla item definitions of " + version + ": " + exception.getMessage() +
                    ". Players without the resource pack will see the plain model of the vanilla item, " +
                    "items such as bows, shields or dyed armor will not animate or tint for them");
            return null;
        }
    }

    private static void download(@NotNull String version,
                                 @NotNull Path directory) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JsonObject manifest = getJson(client, MANIFEST);
        @Nullable String versionUrl = null;
        for (JsonElement element : manifest.getAsJsonArray("versions")) {
            JsonObject entry = element.getAsJsonObject();
            if (version.equals(entry.get("id").getAsString())) {
                versionUrl = entry.get("url").getAsString();
                break;
            }
        }
        if (versionUrl == null)
            throw new IOException("version '" + version + "' is not in Mojang's version manifest");
        JsonObject clientDownload = getJson(client, versionUrl)
                .getAsJsonObject("downloads")
                .getAsJsonObject("client");
        String jarUrl = clientDownload.get("url").getAsString();
        String sha1 = clientDownload.get("sha1").getAsString();

        Path temporary = directory.resolveSibling(version + ".tmp");
        deleteRecursively(temporary);
        Files.createDirectories(temporary.resolve("items"));
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-1");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
        HttpResponse<InputStream> response = client.send(request(jarUrl), HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() != 200)
            throw new IOException("client jar download answered " + response.statusCode());
        try (DigestInputStream digestStream = new DigestInputStream(response.body(), digest);
             ZipInputStream zip = new ZipInputStream(digestStream)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (entry.isDirectory())
                    continue;
                if (name.equals("version.json")) {
                    Files.copy(zip, temporary.resolve("version.json"));
                } else if (name.startsWith(ITEMS) && name.endsWith(".json") && name.indexOf('/', ITEMS.length()) < 0) {
                    Files.copy(zip, temporary.resolve("items").resolve(name.substring(ITEMS.length())));
                }
            }
            // the central directory is not read by ZipInputStream, but is part of the checksum
            digestStream.transferTo(java.io.OutputStream.nullOutputStream());
        }
        String actual = HexFormat.of().formatHex(digest.digest());
        if (!actual.equalsIgnoreCase(sha1)) {
            deleteRecursively(temporary);
            throw new IOException("client jar checksum mismatch");
        }
        Files.writeString(temporary.resolve(COMPLETE), sha1);
        deleteRecursively(directory);
        Files.createDirectories(directory.getParent());
        Files.move(temporary, directory, StandardCopyOption.ATOMIC_MOVE);
    }

    @NotNull
    private static HttpRequest request(@NotNull String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(5))
                .header("User-Agent", "BlobLib")
                .GET()
                .build();
    }

    @NotNull
    private static JsonObject getJson(@NotNull HttpClient client,
                                      @NotNull String url) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(request(url), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200)
            throw new IOException(url + " answered " + response.statusCode());
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private static void deleteRecursively(@NotNull Path path) throws IOException {
        if (!Files.exists(path))
            return;
        try (Stream<Path> stream = Files.walk(path)) {
            for (Path file : stream.sorted(Comparator.reverseOrder()).toList())
                Files.delete(file);
        }
    }

    /**
     * Reads the vanilla item definition of an item.
     *
     * @param vanilla The directory returned by {@link #ensure()}, or null.
     * @param path    The path of the item model, such as 'diamond_sword'.
     * @return The item definition, or a plain one pointing at minecraft:item/&lt;path&gt;
     * if it is not available.
     */
    @NotNull
    public static JsonObject itemDefinition(@Nullable Path vanilla,
                                            @NotNull String path) {
        if (vanilla != null) {
            Path file = vanilla.resolve("items").resolve(path + ".json");
            if (Files.isRegularFile(file)) {
                try {
                    return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                } catch (IOException | RuntimeException exception) {
                    BlobLib.getInstance().getLogger().warning("Could not read " + file + ": " + exception.getMessage());
                }
            }
        }
        JsonObject model = new JsonObject();
        model.addProperty("type", "minecraft:model");
        model.addProperty("model", "minecraft:item/" + path);
        JsonObject definition = new JsonObject();
        definition.add("model", model);
        return definition;
    }

    /**
     * The resource pack format of the running version.
     *
     * @param major The major version.
     * @param minor The minor version.
     */
    public record PackFormat(int major, int minor) {
    }

    /**
     * Reads the resource pack format of the running version, from the server's
     * version.json, or from the cached client's one.
     *
     * @param vanilla The directory returned by {@link #ensure()}, or null.
     * @return The pack format, or null if it could not be read.
     */
    @Nullable
    public static PackFormat packFormat(@Nullable Path vanilla) {
        try (InputStream server = Bukkit.getServer().getClass().getClassLoader().getResourceAsStream("version.json")) {
            if (server != null) {
                @Nullable PackFormat format = packFormat(JsonParser.parseReader(
                        new InputStreamReader(server, StandardCharsets.UTF_8)).getAsJsonObject());
                if (format != null)
                    return format;
            }
        } catch (IOException | RuntimeException ignored) {
        }
        if (vanilla == null)
            return null;
        Path file = vanilla.resolve("version.json");
        if (!Files.isRegularFile(file))
            return null;
        try {
            return packFormat(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
        } catch (IOException | RuntimeException exception) {
            return null;
        }
    }

    @Nullable
    private static PackFormat packFormat(@NotNull JsonObject version) {
        @Nullable JsonElement element = version.get("pack_version");
        if (element == null)
            return null;
        if (element.isJsonPrimitive())
            return new PackFormat(element.getAsInt(), 0);
        JsonObject object = element.getAsJsonObject();
        if (object.has("resource_major"))
            return new PackFormat(object.get("resource_major").getAsInt(),
                    object.has("resource_minor") ? object.get("resource_minor").getAsInt() : 0);
        if (object.has("resource"))
            return new PackFormat(object.get("resource").getAsInt(), 0);
        return null;
    }
}
