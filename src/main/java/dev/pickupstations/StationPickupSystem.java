package dev.pickupstations;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.RootDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent;
import com.hypixel.hytale.server.core.event.events.ecs.BreakBlockEvent;
import com.hypixel.hytale.server.core.event.events.ecs.UseBlockEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockEntity;
import com.hypixel.hytale.server.core.modules.block.BlockCarriedEvent;
import com.hypixel.hytale.server.core.modules.interaction.BlockHarvestUtils;
import com.hypixel.hytale.server.core.modules.interaction.event.InteractionChainStartEvent;
import com.hypixel.hytale.server.core.modules.interaction.components.CarriedBlock;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerInput;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.SetBlockSettings;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockComponentSection;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.FillerBlockUtil;
import com.hypixel.hytale.server.core.util.TargetUtil;
import java.util.Set;
import org.joml.Vector3i;
import org.joml.Vector3dc;

final class StationPickupSystem extends EntityEventSystem<EntityStore, InteractionChainStartEvent> {
    static final String NO_SPACE_MESSAGE = "Make room in your hotbar or inventory first.";
    static final double PICKUP_RANGE = 5.0;
    static final int PICKUP_BLOCK_FLAGS = SetBlockSettings.NO_DROP_ITEMS | SetBlockSettings.NO_FIRE_ON_BREAK
            | SetBlockSettings.NO_SEND_PARTICLES | SetBlockSettings.NO_SEND_AUDIO;

    StationPickupSystem() {
        super(InteractionChainStartEvent.class);
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(PlayerRef.getComponentType(), MovementStatesComponent.getComponentType());
    }

    @Override
    public Set<Dependency<EntityStore>> getDependencies() {
        return RootDependency.lastSet();
    }

    @Override
    public void handle(int index, ArchetypeChunk<EntityStore> chunk, Store<EntityStore> store,
                       CommandBuffer<EntityStore> commands, InteractionChainStartEvent event) {
        if (event.isCancelled()) {
            return;
        }
        var playerRef = chunk.getReferenceTo(index);
        var player = chunk.getComponent(index, PlayerRef.getComponentType());
        var carried = commands.getComponent(playerRef, CarriedBlock.getComponentType());
        var settings = StationPickupSettings.get(commands, playerRef);
        var movement = chunk.getComponent(index, MovementStatesComponent.getComponentType());
        boolean crouching = StationPickupInput.isCrouching(movement,
                commands.getComponent(playerRef, PlayerInput.getComponentType()));
        if (carried != null) {
            if (StationCarrySystem.isCarryingStation(carried)
                    && StationCarrySystem.blocksInteraction(event.getType(), event.getRootInteractionId(),
                            crouching)) {
                reject(event, player, "Put down the station before using your hands or picking up other items.");
            }
            return;
        }
        if (!isPickupGesture(event.getType(), crouching, settings)) {
            return;
        }
        var data = event.getChain().getChainData();
        var target = data != null && data.blockPosition != null
                ? pickupTarget(data.blockPosition, TargetUtil.getLook(playerRef, commands).getPosition())
                : TargetUtil.getTargetBlock(playerRef, PICKUP_RANGE, commands);
        if (target == null) {
            return;
        }
        var world = store.getExternalData().getWorld();
        var chunks = world.getChunkStore();
        var blocks = chunks.getStore();
        var position = new Vector3i(target);
        var sectionRef = chunks.getChunkSectionReferenceAtBlock(position.x, position.y, position.z);
        if (sectionRef == null || !sectionRef.isValid()) {
            reject(event, player, "That station is not loaded. Try again in a moment.");
            return;
        }
        var section = blocks.getComponent(sectionRef, BlockSection.getComponentType());
        var blockType = BlockType.getAssetMap().getAsset(section.get(position.x, position.y, position.z));
        if (!isPickupStation(blockType)) {
            return;
        }
        event.setCancelled(true);
        commands.run(next -> pickup(next, playerRef, event, position));
    }

    private static void pickup(Store<EntityStore> commands, Ref<EntityStore> playerRef,
                               InteractionChainStartEvent event, Vector3i position) {
        if (!playerRef.isValid()) {
            return;
        }
        var player = commands.getComponent(playerRef, PlayerRef.getComponentType());
        if (commands.getComponent(playerRef, CarriedBlock.getComponentType()) != null) {
            reject(event, player, "Put down the station before picking up another station.");
            return;
        }
        var settings = StationPickupSettings.get(commands, playerRef);
        var world = commands.getExternalData().getWorld();
        var chunks = world.getChunkStore();
        var blocks = chunks.getStore();
        var sectionRef = chunks.getChunkSectionReferenceAtBlock(position.x, position.y, position.z);
        if (sectionRef == null || !sectionRef.isValid()) {
            reject(event, player, "That station is not loaded. Try again in a moment.");
            return;
        }
        var section = blocks.getComponent(sectionRef, BlockSection.getComponentType());
        var blockType = BlockType.getAssetMap().getAsset(section.get(position.x, position.y, position.z));
        if (!isPickupStation(blockType)) {
            reject(event, player, "The station changed during pickup. Please try again.");
            return;
        }
        int filler = section.getFiller(position.x, position.y, position.z);
        position.sub(FillerBlockUtil.unpackX(filler), FillerBlockUtil.unpackY(filler),
                FillerBlockUtil.unpackZ(filler));
        sectionRef = chunks.getChunkSectionReferenceAtBlock(position.x, position.y, position.z);
        if (sectionRef == null || !sectionRef.isValid()) {
            reject(event, player, "That station is not loaded. Try again in a moment.");
            return;
        }
        section = blocks.getComponent(sectionRef, BlockSection.getComponentType());
        var components = blocks.getComponent(sectionRef, BlockComponentSection.getComponentType());
        if (components == null) {
            reject(event, player, "That station has no loaded block data.");
            return;
        }
        int blockIndex = ChunkUtil.indexBlock(position.x, position.y, position.z);
        var blockRef = components.getBlockReference(blockIndex);
        var storedHolder = components.getBlockHolder(blockIndex);
        var liveBench = blockRef != null && blockRef.isValid()
                ? blocks.getComponent(blockRef, BenchBlock.getComponentType())
                : storedHolder == null ? null : storedHolder.getComponent(BenchBlock.getComponentType());
        if (liveBench == null) {
            reject(event, player, "That station has no loaded workstation data.");
            return;
        }
        if (!liveBench.getWindows().isEmpty()) {
            reject(event, player, "Close the station before picking it up.");
            return;
        }
        if (!world.getGameplayConfig().getWorldConfig().isBlockBreakingAllowed(blockType)) {
            reject(event, player, "Picking up stations is not allowed in this world.");
            return;
        }

        var useEvent = BlockEventCompat.usePre(chunks, InteractionType.Use, event.getContext(),
                new Vector3i(position), blockType);
        commands.invoke(playerRef, useEvent);
        if (useEvent.isCancelled()) {
            reject(event, player, "You cannot pick up that station here.");
            return;
        }
        int originalBlock = section.get(position.x, position.y, position.z);
        int rotation = section.getRotationIndex(position.x, position.y, position.z);
        var breakEvent = BlockEventCompat.breakBlock(chunks, event.getContext().getHeldItem(),
                new Vector3i(position), blockType);
        commands.invoke(playerRef, breakEvent);
        if (breakEvent.isCancelled() || !position.equals(breakEvent.getTargetBlock())) {
            reject(event, player, "You cannot pick up that station here.");
            return;
        }

        if (section.get(position.x, position.y, position.z) != originalBlock
                || !java.util.Objects.equals(blockRef, components.getBlockReference(blockIndex))
                || storedHolder != components.getBlockHolder(blockIndex)
                || !liveBench.getWindows().isEmpty()
                || commands.getComponent(playerRef, CarriedBlock.getComponentType()) != null) {
            reject(event, player, "The station changed during pickup. Please try again.");
            return;
        }
        Holder<ChunkStore> snapshot = blockRef != null && blockRef.isValid()
                ? blocks.copyEntity(blockRef) : components.copyBlockHolder(blockIndex);
        if (snapshot == null || snapshot.getComponent(BenchBlock.getComponentType()) == null) {
            reject(event, player, "The station data changed during pickup. Please try again.");
            return;
        }
        ItemContainer inventory = null;
        ItemStack packed = null;
        short slot = -1;
        if (settings.carryInHands()) {
            blocks.invoke(snapshot, new BlockCarriedEvent(playerRef));
            commands.addComponent(playerRef, CarriedBlock.getComponentType(),
                    new CarriedBlock(blockType.getId(), snapshot, null));
        } else {
            packed = pack(blockType.getId(), snapshot);
            if (packed == null) {
                reject(event, player, "That station cannot be converted into an item.");
                return;
            }
            inventory = InventoryComponent.getCombined(commands, playerRef, InventoryComponent.HOTBAR_FIRST);
            slot = findEmptySlot(inventory, packed);
            if (slot < 0) {
                reject(event, player, NO_SPACE_MESSAGE);
                return;
            }
            if (!inventory.setItemStackForSlot(slot, packed).succeeded()) {
                reject(event, player, "The station could not be added to your inventory.");
                return;
            }
        }

        event.setCancelled(true);
        Holder<ChunkStore> detached = null;
        try {
            detached = BlockEntity.takeBlockEntity(blocks, components, position.x, position.y, position.z);
            BlockHarvestUtils.performBlockBreak(playerRef, event.getContext().getHeldItem(), position,
                    PICKUP_BLOCK_FLAGS, sectionRef, commands, blocks);
        } finally {
            if (section.get(position.x, position.y, position.z) == originalBlock) {
                if (detached != null) {
                    BlockEntity.setBlockEntity(blocks, sectionRef, components,
                            position.x, position.y, position.z, blockType, rotation, detached);
                }
                if (settings.carryInHands()) {
                    commands.tryRemoveComponent(playerRef, CarriedBlock.getComponentType());
                } else if (!inventory.removeItemStackFromSlot(slot, packed, 1).succeeded()) {
                    throw new IllegalStateException("Could not roll back station pickup inventory transaction");
                }
            }
        }
        if (section.get(position.x, position.y, position.z) == originalBlock) {
            reject(event, player, "The station could not be removed. Nothing was picked up.");
            return;
        }
        if (settings.carryInHands()) {
            StationCarrySystem.guardPickups(commands, playerRef);
            player.sendMessage(Message.raw(
                    "Carrying station. Release crouch and use Secondary to place it before picking up anything else."));
        } else {
            player.sendMessage(Message.raw("Station picked up with its stored state. Place it like a normal block."));
        }
    }

    static boolean isPickupStation(BlockType blockType) {
        var item = blockType == null ? null : blockType.getItem();
        return item != null && item.getId().startsWith("Bench_")
                && BlockEntity.declaresComponent(blockType, BenchBlock.getComponentType());
    }

    static boolean isPickupGesture(InteractionType type, boolean crouching, StationPickupSettings settings) {
        return type == settings.interactionType() && crouching;
    }

    static Vector3i pickupTarget(BlockPosition target, Vector3dc eye) {
        double dx = Math.max(Math.max(target.x - eye.x(), eye.x() - (target.x + 1.0)), 0.0);
        double dy = Math.max(Math.max(target.y - eye.y(), eye.y() - (target.y + 1.0)), 0.0);
        double dz = Math.max(Math.max(target.z - eye.z(), eye.z() - (target.z + 1.0)), 0.0);
        return dx * dx + dy * dy + dz * dz <= PICKUP_RANGE * PICKUP_RANGE
                ? new Vector3i(target.x, target.y, target.z) : null;
    }

    static ItemStack pack(String blockId, Holder<ChunkStore> holder) {
        var stack = new CarriedBlock(blockId, holder, null).toItemStack();
        return stack;
    }

    static short findEmptySlot(ItemContainer inventory, ItemStack stack) {
        for (short slot = 0; slot < inventory.getCapacity(); slot++) {
            if (ItemStack.isEmpty(inventory.getItemStack(slot))
                    && inventory.canAddItemStackToSlot(slot, stack, true, true)) {
                return slot;
            }
        }
        return -1;
    }

    private static void reject(InteractionChainStartEvent event, PlayerRef player, String message) {
        event.setCancelled(true);
        player.sendMessage(Message.raw(message));
    }
}
