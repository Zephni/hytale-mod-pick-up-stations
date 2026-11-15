package dev.pickupstations;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

public final class PickUpStationsPlugin extends JavaPlugin {
    public PickUpStationsPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        StationPickupSettings.register(getEntityStoreRegistry());
        getEntityStoreRegistry().registerSystem(new StationPickupSystem());
        getEntityStoreRegistry().registerSystem(new StationPickupHintSystem());
        getEntityStoreRegistry().registerSystem(new StationCarrySystem());
        getEntityStoreRegistry().registerSystem(new StationCarrySystem.InteractivePickupGuard());
        getEntityStoreRegistry().registerSystem(new StationCarrySystem.DropGuard());
        getCommandRegistry().registerCommand(new StationPickupSettingsCommand());
    }

    @Override
    protected void start() {
        StationCarrySystem.registerItems();
        StationPickupInput.register();
        StationCarrySystem.registerPreviews();
    }
}
