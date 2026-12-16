package io.github.anjoismysign.bloblib.resourcepack;

import io.github.anjoismysign.bloblib.BlobLib;
import io.github.anjoismysign.bloblib.manager.BlobLibConfigManager;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Soft dependency on LibreArmors:
 * <ul>
 *     <li>The .bbmodel files in plugins/BlobLib/pack/armors, each with an optional
 *     {@code <model>.yml} next to it, are built by LibreArmors as 3D armor sets,
 *     as if they were in plugins/LibreArmors/models.</li>
 *     <li>The resource pack LibreArmors generates on every build is merged into
 *     plugins/BlobLib/generated/resourcepack.zip, so server admins only need to
 *     send BlobLib's resource pack.</li>
 * </ul>
 * BlobLib loads before LibreArmors, so both apply to LibreArmors' first build.
 * <p>
 * This class does not touch LibreArmors' classes, so it is safe to load without it:
 * only {@link LibreArmorsHook} does.
 */
public enum LibreArmorsSupport {
    INSTANCE;

    public static final String PLUGIN_NAME = "LibreArmors";

    private volatile boolean hooked;
    // whether LibreArmors' last build read armors out of BlobLib's folder
    private volatile boolean contributed;
    @Nullable
    private volatile ExternalPack pack;

    /**
     * @return The folder server admins place LibreArmors' .bbmodel files in.
     */
    @NotNull
    public Path armorsDirectory() {
        return PackIndex.INSTANCE.directory().resolve("armors");
    }

    /**
     * Hooks into LibreArmors if it is on the server.
     */
    public void load(@NotNull BlobLib plugin) {
        if (hooked || Bukkit.getPluginManager().getPlugin(PLUGIN_NAME) == null)
            return;
        try {
            LibreArmorsHook.subscribe(plugin, this::modelFolders, this::accept);
            hooked = true;
            plugin.getLogger().info("Hooked into LibreArmors: it builds the armors in plugins/BlobLib/pack/armors" +
                    " and its resource pack is merged into BlobLib's");
        } catch (LinkageError | RuntimeException | IOException exception) {
            plugin.getLogger().warning("Could not hook into LibreArmors: " + exception);
        }
    }

    /**
     * Called by '/bloblib reload': has LibreArmors rebuild its pack if BlobLib's
     * armors may have changed.
     */
    public void reload() {
        if (!hooked)
            return;
        if (!contributed && !hasModels())
            return;
        try {
            LibreArmorsHook.reload();
        } catch (LinkageError | RuntimeException exception) {
            BlobLib.getInstance().getLogger().warning("Could not have LibreArmors rebuild its pack: " + exception);
        }
    }

    @NotNull
    private List<File> modelFolders() {
        contributed = hasModels();
        return List.of(armorsDirectory().toFile());
    }

    private boolean hasModels() {
        Path directory = armorsDirectory();
        if (!Files.isDirectory(directory))
            return false;
        try (Stream<Path> stream = Files.list(directory)) {
            return stream.anyMatch(file -> file.getFileName().toString().toLowerCase().endsWith(".bbmodel"));
        } catch (IOException exception) {
            return false;
        }
    }

    /**
     * Called with LibreArmors' resource pack after each of its builds.
     */
    private void accept(@NotNull ExternalPack pack) {
        BlobLib plugin = BlobLib.getInstance();
        this.pack = pack;
        // on startup, LibreArmors builds before the first tick, where BlobLib builds anyway
        if (!plugin.isEnabled() || !plugin.isLoaded())
            return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (BlobLibConfigManager.getInstance().isMergeLibreArmorsPack())
                plugin.buildResourcePack();
        });
    }

    /**
     * @return The resource pack LibreArmors built last, or null if it has not yet.
     */
    @Nullable
    public ExternalPack pack() {
        return pack;
    }
}
