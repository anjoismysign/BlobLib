package io.github.anjoismysign.bloblib.resourcepack;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.manager.BlobLibConfigManager;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Serves plugins/BlobLib/generated/resourcepack.zip over HTTP from the Minecraft
 * server itself and sends it to every player that joins, so the server admin does
 * not need to host the resource pack nor set its SHA-1 anywhere.
 * <p>
 * Enabled through 'Resource-Pack-Server.Enabled' in config.yml (false by default).
 * The pack is served at http://&lt;host&gt;:&lt;port&gt;/&lt;sha1&gt;.zip, so a new
 * build is a new URL and clients never use a stale cached copy.
 */
public enum ResourcePackServer implements Listener {
    INSTANCE;

    // the same id for every build, so a new build replaces the old one in the client
    private static final UUID PACK_ID = UUID.nameUUIDFromBytes("BlobLib:resourcepack".getBytes(StandardCharsets.UTF_8));

    private record Pack(byte @NotNull [] bytes, @NotNull String sha1) {
    }

    private record Settings(int port, @NotNull String bind, @NotNull String host,
                            boolean required, @NotNull String prompt) {
    }

    @Nullable
    private HttpServer server;
    @Nullable
    private ExecutorService executor;
    @Nullable
    private Settings settings;
    @Nullable
    private volatile Pack pack;
    private boolean listening;

    /**
     * Starts, restarts or stops the server according to config.yml. Called on enable
     * and on every reload, from the main thread.
     */
    public void reload() {
        BlobLibConfigManager config = BlobLibConfigManager.getInstance();
        if (!config.isServeResourcePack()) {
            stop();
            return;
        }
        Settings settings = new Settings(config.getResourcePackServerPort(),
                config.getResourcePackServerBind(),
                config.getResourcePackServerHost(),
                config.isResourcePackRequired(),
                config.getResourcePackPrompt());
        if (server != null && settings.equals(this.settings))
            return;
        stop();
        Logger logger = BlobLib.getInstance().getLogger();
        try {
            InetSocketAddress address = settings.bind().isEmpty()
                    ? new InetSocketAddress(settings.port())
                    : new InetSocketAddress(settings.bind(), settings.port());
            HttpServer server = HttpServer.create(address, 0);
            ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
                Thread thread = new Thread(runnable, "BlobLib-ResourcePackServer");
                thread.setDaemon(true);
                return thread;
            });
            server.createContext("/", this::handle);
            server.setExecutor(executor);
            server.start();
            this.server = server;
            this.executor = executor;
            this.settings = settings;
        } catch (IOException | RuntimeException exception) {
            logger.severe("Could not start the resource pack server on port " + settings.port() + ": " + exception +
                    ". Is the port free and open? Set 'Resource-Pack-Server.Port' in config.yml to another one");
            return;
        }
        if (!listening) {
            Bukkit.getPluginManager().registerEvents(this, BlobLib.getInstance());
            listening = true;
        }
        logger.info("Serving the resource pack on port " + settings.port());
        // the zip from the last run is served until the first build finishes
        if (pack == null)
            load(ResourcePackGenerator.INSTANCE.zip());
    }

    /**
     * Stops the server, if it runs. Players keep the resource pack they have.
     */
    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        settings = null;
        pack = null;
        if (listening) {
            HandlerList.unregisterAll(this);
            listening = false;
        }
    }

    /**
     * Serves the result of a build, sending it to the players online if it changed.
     * Called from the main thread.
     */
    public void update(@NotNull ResourcePackGenerator.Result result) {
        if (server == null || result.failed())
            return;
        if (result.zip() == null || result.sha1() == null) {
            pack = null;
            return;
        }
        @Nullable Pack previous = pack;
        if (previous != null && previous.sha1().equals(result.sha1()))
            return;
        if (!load(result.zip()))
            return;
        Bukkit.getOnlinePlayers().forEach(this::send);
    }

    private boolean load(@NotNull Path zip) {
        if (!Files.isRegularFile(zip))
            return false;
        try {
            byte[] bytes = Files.readAllBytes(zip);
            pack = new Pack(bytes, ResourcePackGenerator.sha1(bytes));
            return true;
        } catch (IOException exception) {
            BlobLib.getInstance().getLogger().severe("Could not read " + zip + " to serve it: " + exception);
            return false;
        }
    }

    private void send(@NotNull Player player) {
        @Nullable Pack pack = this.pack;
        @Nullable Settings settings = this.settings;
        if (pack == null || settings == null)
            return;
        String host = settings.host();
        if (host.isEmpty()) {
            // the address the player typed reaches this machine, so it reaches the pack too
            @Nullable InetSocketAddress virtualHost = player.getVirtualHost();
            host = virtualHost != null ? virtualHost.getHostString() : Bukkit.getIp();
            if (host.isEmpty())
                host = "localhost";
        }
        if (host.contains(":") && !host.startsWith("["))
            host = "[" + host + "]";
        URI uri = URI.create("http://" + host + ":" + settings.port() + "/" + pack.sha1() + ".zip");
        ResourcePackRequest.Builder request = ResourcePackRequest.resourcePackRequest()
                .packs(ResourcePackInfo.resourcePackInfo(PACK_ID, uri, pack.sha1()))
                .replace(false)
                .required(settings.required());
        if (!settings.prompt().isEmpty())
            request.prompt(LegacyComponentSerializer.legacyAmpersand().deserialize(settings.prompt()));
        player.sendResourcePacks(request.build());
    }

    private void handle(@NotNull HttpExchange exchange) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            if (!method.equals("GET") && !method.equals("HEAD")) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            @Nullable Pack pack = this.pack;
            String path = exchange.getRequestURI().getPath();
            if (pack == null || !path.equals("/" + pack.sha1() + ".zip")) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            exchange.getResponseHeaders().set("Content-Type", "application/zip");
            if (method.equals("HEAD")) {
                exchange.getResponseHeaders().set("Content-Length", String.valueOf(pack.bytes().length));
                exchange.sendResponseHeaders(200, -1);
                return;
            }
            exchange.sendResponseHeaders(200, pack.bytes().length);
            try (OutputStream body = exchange.getResponseBody()) {
                body.write(pack.bytes());
            }
        }
    }

    @EventHandler
    public void onJoin(@NotNull PlayerJoinEvent event) {
        send(event.getPlayer());
    }

    @EventHandler
    public void onStatus(@NotNull PlayerResourcePackStatusEvent event) {
        @Nullable Settings settings = this.settings;
        if (settings == null || !settings.required() || !Objects.equals(event.getID(), PACK_ID))
            return;
        PlayerResourcePackStatusEvent.Status status = event.getStatus();
        if (status == PlayerResourcePackStatusEvent.Status.DECLINED ||
                status == PlayerResourcePackStatusEvent.Status.FAILED_DOWNLOAD ||
                status == PlayerResourcePackStatusEvent.Status.INVALID_URL ||
                status == PlayerResourcePackStatusEvent.Status.FAILED_RELOAD)
            event.getPlayer().kick(Component.translatable("multiplayer.requiredTexturePrompt.disconnect"));
    }
}
