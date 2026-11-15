package dev.pickupstations;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.ComponentRegistryProxy;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

final class StationPickupSettings implements Component<EntityStore> {
    static final BuilderCodec<StationPickupSettings> CODEC = BuilderCodec
            .builder(StationPickupSettings.class, StationPickupSettings::new)
            .append(new KeyedCodec<>("CarryInHands", Codec.BOOLEAN),
                    (settings, value) -> settings.carryInHands = value, settings -> settings.carryInHands).add()
            .append(new KeyedCodec<>("SecondaryAction", Codec.BOOLEAN),
                    (settings, value) -> settings.secondaryAction = value, settings -> settings.secondaryAction).add()
            .build();
    private static final StationPickupSettings DEFAULT = new StationPickupSettings();
    private static ComponentType<EntityStore, StationPickupSettings> componentType;
    private boolean carryInHands = true;
    private boolean secondaryAction;

    StationPickupSettings() {
    }

    StationPickupSettings(boolean carryInHands, boolean secondaryAction) {
        this.carryInHands = carryInHands;
        this.secondaryAction = secondaryAction;
    }

    static void register(ComponentRegistryProxy<EntityStore> registry) {
        componentType = registry.registerComponent(StationPickupSettings.class, "PickUpStationsSettings", CODEC);
    }

    static ComponentType<EntityStore, StationPickupSettings> getComponentType() {
        return componentType;
    }

    static StationPickupSettings get(ComponentAccessor<EntityStore> accessor, Ref<EntityStore> ref) {
        var settings = accessor.getComponent(ref, componentType);
        return settings == null ? DEFAULT : settings;
    }

    boolean carryInHands() {
        return carryInHands;
    }

    boolean secondaryAction() {
        return secondaryAction;
    }

    InteractionType interactionType() {
        return secondaryAction ? InteractionType.Secondary : InteractionType.Use;
    }

    @Override
    public StationPickupSettings clone() {
        return new StationPickupSettings(carryInHands, secondaryAction);
    }
}
