package dev.pickupstations;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.util.Config;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

public final class PickUpStationsPlugin extends JavaPlugin {
    private final Config<StationRules> stationRules;

    public PickUpStationsPlugin(JavaPluginInit init) {
        super(init);
        stationRules = withConfig("StationSupport", StationRules.CODEC);
    }

    @Override
    protected void setup() {
        StationRules.use(stationRules.get());
        // Best effort: writes StationSupport.json with current values so server owners can find and edit it.
        stationRules.save();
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
