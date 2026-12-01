package io.github.anjoismysign.bloblib.manager;

import io.github.anjoismysign.bloblib.content.ContentWarningListener;
import io.github.anjoismysign.bloblib.listener.DisplayUnriding;
import io.github.anjoismysign.bloblib.listener.ItemConsumeUpdateInventory;
import io.github.anjoismysign.bloblib.listener.ProjectileDamage;
import io.github.anjoismysign.bloblib.listener.TranslatableAreaWand;
import io.github.anjoismysign.bloblib.storage.centralization.AssetCentralizationListener;

public class BlobLibListenerManager {
    private static BlobLibListenerManager instance;

    public static BlobLibListenerManager getInstance(BlobLibConfigManager configManager) {
        if (instance == null) {
            if (configManager == null)
                throw new NullPointerException("injected dependency is null");
            BlobLibListenerManager.instance = new BlobLibListenerManager(configManager);
        }
        return instance;
    }

    public static BlobLibListenerManager getInstance() {
        return getInstance(null);
    }

    private final DisplayUnriding displayUnriding;
    private final ItemConsumeUpdateInventory itemConsumeUpdateInventory;
    private final ContentWarningListener contentWarning;
    private final TranslatableAreaWand areaWand;
    private final AssetCentralizationListener assetCentralization;

    private BlobLibListenerManager(BlobLibConfigManager configManager) {
        this.displayUnriding = new DisplayUnriding(configManager);
        this.itemConsumeUpdateInventory = new ItemConsumeUpdateInventory(configManager);
        this.contentWarning = new ContentWarningListener();
        this.areaWand = new TranslatableAreaWand();
        this.assetCentralization = new AssetCentralizationListener();

        new ProjectileDamage();
    }

    public void reload() {
        displayUnriding.reload();
        itemConsumeUpdateInventory.reload();
        contentWarning.reload();
        assetCentralization.reload();
    }

    public TranslatableAreaWand getAreaWand() {
        return areaWand;
    }
}