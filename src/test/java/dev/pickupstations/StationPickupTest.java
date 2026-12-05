package dev.pickupstations;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.builtin.crafting.component.ProcessingBenchBlock;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockGathering;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockPlacementSettings;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.item.config.Item;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.inventory.container.filter.FilterActionType;
import com.hypixel.hytale.server.core.inventory.container.filter.SlotFilter;
import com.hypixel.hytale.server.core.modules.interaction.components.CarriedBlock;
import com.hypixel.hytale.server.core.modules.interaction.interaction.UnarmedInteractions;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeSet;
import org.bson.BsonDocument;
import org.bson.BsonString;

public final class StationPickupTest extends JavaPlugin {
    static final String UPGRADE_ITEM = "Wood_Softwood_Trunk";

    public StationPickupTest(JavaPluginInit init) {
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
        var nativeInteractions = Map.copyOf(Interaction.getAssetMap().getAssetMap());
        var nativeRoots = Map.copyOf(RootInteraction.getAssetMap().getAssetMap());
        var nativeBlocks = Map.copyOf(BlockType.getAssetMap().getAssetMap());
        var stationItems = new TreeSet<String>();
        for (var block : nativeBlocks.values()) {
            if (StationPickupSystem.isPickupStation(block)) {
                stationItems.add(block.getItem().getId());
            }
        }
        assert stationItems.contains("Bench_WorkBench") : "Workbench must be supported: " + stationItems;
        writeStationDump(nativeBlocks);
        for (var block : nativeBlocks.values()) {
            if (StationPickupSystem.isPickupStation(block)) {
                assert new StationRules(false).isPickupStation(block) : block.getId();
                assert !new StationRules(false, block.getItem().getId()).isPickupStation(block)
                        : "Server BlockedIds must be honoured: " + block.getId();
                assert new StationRules(true).isPickupStation(block) == block.getItem().getId().startsWith("Bench_")
                        : "BenchPrefixOnly must restore the 1.0 rule: " + block.getId();
            }
        }

        var originalBench = Item.getAssetMap().getAsset("Bench_WorkBench");
        StationCarrySystem.registerItems();
        assertNativeAssets(nativeInteractions, nativeRoots, nativeBlocks);
        var carryBench = Item.getAssetMap().getAsset(originalBench.getId());
        assert carryBench.getInteractions().equals(originalBench.getInteractions());
        assert carryBench.getIcon().equals(originalBench.getIcon());
        assert carryBench.getCarryInteractions().get(InteractionType.Secondary).equals(StationCarrySystem.PLACE_ROOT);
        assert carryBench.getCarryInteractions().get(InteractionType.Use).equals(StationPickupInput.ROOT);
        assert carryBench.getCarryInteractions().get(InteractionType.Primary).equals(StationPickupInput.ROOT);
        assert carryBench.getCarryInteractions().size() == 3;
        assert carryBench.getCarryHudInputBindings().get(InteractionType.Secondary)
                .equals("client.hud.inputBindings.place");
        assert carryBench.toPacket().carryInteractions.size() == 3;
        assert (StationPickupSystem.PICKUP_BLOCK_FLAGS
                & com.hypixel.hytale.server.core.universe.world.SetBlockSettings.NO_DROP_ITEMS) != 0;
        assert (StationPickupSystem.PICKUP_BLOCK_FLAGS
                & com.hypixel.hytale.server.core.universe.world.SetBlockSettings.NO_SEND_PARTICLES) != 0;
        assert (StationPickupSystem.PICKUP_BLOCK_FLAGS
                & com.hypixel.hytale.server.core.universe.world.SetBlockSettings.NO_SEND_AUDIO) != 0;

        var originalBindings = Map.copyOf(UnarmedInteractions.getAssetMap()
                .getAsset(UnarmedInteractions.DEFAULT_UNARMED_ID).getInteractions());
        StationPickupInput.register();
        assertNativeAssets(nativeInteractions, nativeRoots, nativeBlocks);
        StationCarrySystem.registerPreviews();
        assertNativeAssets(nativeInteractions, nativeRoots, nativeBlocks);
        int previews = assertStationPreviews(nativeBlocks);
        var bindings = UnarmedInteractions.getAssetMap()
                .getAsset(UnarmedInteractions.DEFAULT_UNARMED_ID).getInteractions();
        for (var entry : originalBindings.entrySet()) {
            assert bindings.get(entry.getKey()).equals(entry.getValue());
        }
        assert bindings.containsKey(InteractionType.Secondary);
        assert bindings.containsKey(InteractionType.Use);
        assert RootInteraction.getAssetMap().getAsset(StationPickupInput.ROOT) != null;
        assert RootInteraction.getAssetMap().getAsset(StationCarrySystem.PLACE_ROOT) != null;

        testSettings();
        testRemotePickupInput();
        testCarryPickupGuard();
        testUi();

        assert !StationPickupSystem.isPickupStation(null);
        assert !StationPickupHintSystem.shouldShow(null);
        for (var id : new String[]{"Furniture_Crude_Chest_Small", "Furniture_Crude_Chest_Large",
                "Furniture_Crude_Barrel"}) {
            var block = BlockType.getAssetMap().getAsset(id);
            assert !StationPickupSystem.isPickupStation(block) : id;
            assert !StationPickupHintSystem.shouldShow(block) : id;
        }

        var inventory = new SimpleItemContainer((short) 2);
        var packed = new ItemStack("Bench_WorkBench", 1)
                .withMetadata("BlockHolder", new BsonDocument("test", new BsonString("state")));
        assert StationPickupSystem.findEmptySlot(inventory, packed) == 0;
        assert inventory.setItemStackForSlot((short) 0, packed).succeeded();
        assert StationPickupSystem.findEmptySlot(inventory, packed) == 1;
        assert inventory.setItemStackForSlot((short) 1, packed).succeeded();
        assert StationPickupSystem.findEmptySlot(inventory, packed) == -1;
        assert inventory.getItemStack((short) 0).equals(packed);
        assert !StationPickupSystem.NO_SPACE_MESSAGE.isBlank();
        var filtered = new SimpleItemContainer((short) 2);
        filtered.setSlotFilter(FilterActionType.ADD, (short) 0, SlotFilter.DENY);
        assert StationPickupSystem.findEmptySlot(filtered, packed) == 1;
        filtered.setSlotFilter(FilterActionType.ADD, (short) 1, SlotFilter.DENY);
        assert StationPickupSystem.findEmptySlot(filtered, packed) == -1;

        int roundTrips = 0;
        for (var block : BlockType.getAssetMap().getAssetMap().values()) {
            if (!StationPickupSystem.isPickupStation(block) || block.getBlockEntity() == null) {
                continue;
            }
            var item = block.getItem();
            assert StationPickupHintSystem.shouldShow(block) : block.getId();
            var holder = block.getBlockEntity().clone();
            var bench = holder.getComponent(BenchBlock.getComponentType());
            assert bench != null : block.getId();
            boolean processing = holder.getComponent(ProcessingBenchBlock.getComponentType()) != null;
            var upgrades = new ItemStack[]{new ItemStack(UPGRADE_ITEM, 3)
                    .withMetadata("TestMarker", new BsonString("preserve me"))};
            bench.setTierLevel(2);
            bench.setUpgradeItems(upgrades);

            var stack = StationPickupSystem.pack(block.getId(), holder);
            assert stack != null : block.getId();
            assert stack.getQuantity() == 1;
            assert stack.getItemId().equals(item.getId()) : block.getId() + " -> " + stack.getItemId();
            assert BsonDocument.parse(stack.toPacket().metadata).containsKey(ItemStack.Metadata.BLOCK_HOLDER);
            var saved = BsonDocument.parse(ItemStack.CODEC.encode(stack, new ExtraInfo()).asDocument().toJson());
            var savedStack = ItemStack.CODEC.decode(saved, new ExtraInfo());
            assert savedStack.equals(stack) : block.getId();
            var restored = savedStack.getFromMetadataOrNull(ItemStack.Metadata.BLOCK_HOLDER,
                    ChunkStore.REGISTRY.getEntityCodec());
            assert restored != null : block.getId();
            assertBenchState(block.getId() + " inventory", restored.getComponent(BenchBlock.getComponentType()),
                    upgrades);
            assert !processing || restored.getComponent(ProcessingBenchBlock.getComponentType()) != null
                    : "Processing state lost: " + block.getId();

            var carriedHolder = EntityStore.REGISTRY.newHolder();
            carriedHolder.addComponent(CarriedBlock.getComponentType(), new CarriedBlock(block.getId(), holder, null));
            var savedCarry = BsonDocument.parse(EntityStore.REGISTRY.serialize(carriedHolder).toJson());
            var loadedCarry = EntityStore.REGISTRY.getEntityCodec().decode(savedCarry, new ExtraInfo())
                    .getComponent(CarriedBlock.getComponentType());
            assert StationCarrySystem.isCarryingStation(loadedCarry) : block.getId();
            assert loadedCarry.getBlockTypeKey().equals(block.getId());
            assert loadedCarry.getCarriedItemId().equals(item.getId()) : "Must display the original station";
            var carriedItem = Item.getAssetMap().getAsset(loadedCarry.getCarriedItemId());
            assert carriedItem.getCarryInteractions().get(InteractionType.Secondary)
                    .equals(StationCarrySystem.PLACE_ROOT) : block.getId();
            assertBenchState(block.getId() + " carried",
                    loadedCarry.getHolder().getComponent(BenchBlock.getComponentType()), upgrades);
            assert !processing || loadedCarry.getHolder().getComponent(ProcessingBenchBlock.getComponentType()) != null
                    : "Carried processing state lost: " + block.getId();
            roundTrips++;
        }
        assert roundTrips >= stationItems.size() : "Expected every station item to round trip, got " + roundTrips;

        var worldTrips = StationPlaceTest.run();

        String result = "PASS: supported stations " + stationItems + "; carry-by-default settings, "
                + "native carry placement controls, " + previews + " always-visible station previews, "
                + "quiet pickup flags, crouched repeat-pickup and wrong-action guards, configurable "
                + "crouch + Interact/Secondary, queued remote crouch/release input, click targets and "
                + "five-block range, saved personal settings, carry pickup guard, preserved controls, "
                + "full inventory, chest/barrel exclusion, " + roundTrips
                + " inventory/carried bench-state persistence round trips and " + worldTrips
                + " in-world pickup/place round trips preserving tier and upgrade items.";
        try {
            Files.writeString(Path.of(System.getProperty("pickupstations.testResult")), result);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        getLogger().atInfo().log(result);
    }

    static void assertBenchState(String label, BenchBlock bench, ItemStack[] upgrades) {
        assert bench != null : "Bench state lost: " + label;
        assert bench.getTierLevel() == 2 : "Tier lost: " + label + " = " + bench.getTierLevel();
        assert Arrays.equals(bench.getUpgradeItems(), upgrades)
                : "Upgrade items lost: " + label + " = " + Arrays.toString(bench.getUpgradeItems());
    }

    /** Acceptance matrix: every block declaring BenchBlock, written next to the result file. */
    private static void writeStationDump(Map<String, BlockType> blocks) {
        var dump = new StringBuilder("block\titem\tbenchPrefix\taccepted\n");
        for (var block : new java.util.TreeMap<>(blocks).values()) {
            if (!com.hypixel.hytale.server.core.modules.block.BlockEntity.declaresComponent(block,
                    com.hypixel.hytale.builtin.crafting.component.BenchBlock.getComponentType())) {
                continue;
            }
            var item = block.getItem();
            dump.append(block.getId()).append('\t').append(item == null ? "" : item.getId()).append('\t')
                    .append(item != null && item.getId().startsWith("Bench_")).append('\t')
                    .append(StationPickupSystem.isPickupStation(block)).append('\n');
        }
        try {
            Files.writeString(Path.of(System.getProperty("pickupstations.testResult"))
                    .resolveSibling("station-dump.tsv"), dump.toString());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void assertNativeAssets(Map<String, Interaction> interactions,
            Map<String, RootInteraction> roots, Map<String, BlockType> blocks) {
        for (var entry : interactions.entrySet()) {
            assert Interaction.getAssetMap().getAsset(entry.getKey()) == entry.getValue()
                    : "Native interaction changed: " + entry.getKey();
        }
        for (var entry : roots.entrySet()) {
            assert RootInteraction.getAssetMap().getAsset(entry.getKey()) == entry.getValue()
                    : "Native root changed: " + entry.getKey();
        }
        for (var entry : blocks.entrySet()) {
            var current = BlockType.getAssetMap().getAsset(entry.getKey());
            assert current != null : "Native block removed: " + entry.getKey();
            assert current.getItem() == entry.getValue().getItem()
                    : "Native block item changed: " + entry.getKey();
            var originalGathering = entry.getValue().getGathering();
            var currentGathering = current.getGathering();
            assert (originalGathering == null) == (currentGathering == null)
                    : "Native gathering removed: " + entry.getKey();
            if (originalGathering != null) {
                assert BlockGathering.CODEC.encode(originalGathering, new ExtraInfo())
                        .equals(BlockGathering.CODEC.encode(currentGathering, new ExtraInfo()))
                        : "Native gathering changed: " + entry.getKey();
            }
            var originalHolder = entry.getValue().getBlockEntity();
            var currentHolder = current.getBlockEntity();
            assert (originalHolder == null) == (currentHolder == null)
                    : "Native block entity removed: " + entry.getKey();
            if (originalHolder != null) {
                assert ChunkStore.REGISTRY.serialize(originalHolder).equals(ChunkStore.REGISTRY.serialize(currentHolder))
                        : "Native block entity changed: " + entry.getKey();
            }
        }
    }

    private static int assertStationPreviews(Map<String, BlockType> originals) {
        int checked = 0;
        var defaults = BlockPlacementSettings.CODEC.decode(new BsonDocument(), new ExtraInfo());
        for (var entry : originals.entrySet()) {
            var current = BlockType.getAssetMap().getAsset(entry.getKey());
            var originalPlacement = entry.getValue().getPlacementSettings();
            var currentPlacement = current.getPlacementSettings();
            if (StationPickupSystem.isPickupStation(entry.getValue())) {
                assert currentPlacement != null : "Missing station placement settings: " + entry.getKey();
                assert current.toPacket().placementSettings.previewVisibility
                        == com.hypixel.hytale.protocol.BlockPreviewVisibility.AlwaysVisible : entry.getKey();
                var before = BlockPlacementSettings.CODEC.encode(
                        originalPlacement == null ? defaults : originalPlacement, new ExtraInfo()).asDocument();
                var after = BlockPlacementSettings.CODEC.encode(currentPlacement, new ExtraInfo()).asDocument();
                before.remove("BlockPreviewVisibility");
                after.remove("BlockPreviewVisibility");
                assert before.equals(after) : "Station placement rules changed: " + entry.getKey();
                checked++;
            } else {
                assert currentPlacement == originalPlacement
                        : "Unrelated block preview changed: " + entry.getKey();
            }
        }
        assert checked > 0 : "No station previews checked";
        return checked;
    }

    private static void testUi() {
        assert hasSupportedUiEscapes("Text: \"Pick up station\";");
        assert hasSupportedUiEscapes("Text: \"Quoted: \\\"station\\\" and \\\\ path\";");
        assert !hasSupportedUiEscapes("Text: \"First\\nsecond\";");
        assert !hasSupportedUiEscapes("Text: \"First\\tsecond\";");
        assert !hasSupportedUiEscapes("\\");
        var hintAsset = CommonAssetRegistry.getByName("UI/Custom/" + StationPickupHintSystem.UI_PATH);
        assert hintAsset != null;
        var hintUi = new String(hintAsset.getBlob().join(), StandardCharsets.UTF_8);
        assert hintUi.contains("Label #PickupHint {");
        assert hintUi.contains("Anchor: (Width: 600, Height: 200);");
        assert hintUi.contains("Anchor: (Top: 180, Height: 24);");
        assert hintUi.contains("Text: \"" + StationPickupHintSystem.hintText(false, true, false) + "\";");
        assert StationPickupHintSystem.hintText(false, true, false).equals("Crouch + Interact to carry station");
        assert StationPickupHintSystem.hintText(true, true, false).equals("Crouch + Secondary to carry station");
        assert StationPickupHintSystem.hintText(false, false, false).equals("Crouch + Interact to pick up station");
        assert StationPickupHintSystem.hintText(true, false, false).equals("Crouch + Secondary to pick up station");
        for (boolean secondary : new boolean[]{false, true}) {
            for (boolean carry : new boolean[]{false, true}) {
                assert StationPickupHintSystem.hintText(secondary, carry, true)
                        .equals("Release crouch; use Secondary to place station");
            }
        }
        for (String path : new String[]{StationPickupHintSystem.UI_PATH, StationPickupSettingsCommand.UI_PATH}) {
            var asset = CommonAssetRegistry.getByName("UI/Custom/" + path);
            assert asset != null : path;
            var ui = new String(asset.getBlob().join(), StandardCharsets.UTF_8);
            assert hasSupportedUiEscapes(ui) : "Unsupported UI string escape in " + path;
        }
    }

    private static boolean hasSupportedUiEscapes(String ui) {
        for (int index = 0; index < ui.length(); index++) {
            if (ui.charAt(index) == '\\') {
                if (++index == ui.length()) {
                    return false;
                }
                char escaped = ui.charAt(index);
                if (escaped != '\\' && escaped != '"') {
                    return false;
                }
            }
        }
        return true;
    }

    private static void testSettings() {
        var defaults = new StationPickupSettings();
        assert defaults.carryInHands();
        assert !defaults.secondaryAction();
        assert defaults.interactionType() == InteractionType.Use;
        for (boolean carry : new boolean[]{false, true}) {
            for (boolean secondary : new boolean[]{false, true}) {
                var settings = new StationPickupSettings(carry, secondary);
                for (var type : InteractionType.values()) {
                    assert StationPickupSystem.isPickupGesture(type, true, settings)
                            == (type == settings.interactionType());
                    assert !StationPickupSystem.isPickupGesture(type, false, settings);
                }
                var player = EntityStore.REGISTRY.newHolder();
                player.addComponent(StationPickupSettings.getComponentType(), settings);
                var encoded = BsonDocument.parse(EntityStore.REGISTRY.serialize(player).toJson());
                var restored = EntityStore.REGISTRY.getEntityCodec().decode(encoded, new ExtraInfo());
                var saved = restored.getComponent(StationPickupSettings.getComponentType());
                assert saved.carryInHands() == carry;
                assert saved.secondaryAction() == secondary;
                assert saved.clone() != saved;
                assert saved.clone().interactionType() == saved.interactionType();
            }
        }
        assert !StationCarrySystem.isCarryingStation(null);
        assert !StationCarrySystem.isCarryingStation(new CarriedBlock());
        var cleared = new CarriedBlock("Bench_WorkBench", null, null);
        assert StationCarrySystem.isCarryingStation(cleared);
        cleared.clearItemBlockKey();
        assert !StationCarrySystem.isCarryingStation(cleared);
        assert !StationCarrySystem.isCarryingStation(new CarriedBlock("Furniture_Crude_Chest_Small", null, null));
    }

    private static void testRemotePickupInput() {
        var movement = new com.hypixel.hytale.server.core.entity.movement.MovementStatesComponent();
        var input = new com.hypixel.hytale.server.core.modules.entity.player.PlayerInput();
        var crouched = new com.hypixel.hytale.protocol.MovementStates();
        crouched.crouching = true;
        var standing = new com.hypixel.hytale.protocol.MovementStates();
        assert !StationPickupInput.isCrouching(movement, null);
        assert !StationPickupInput.isCrouching(movement, input);
        input.queue(new com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.SetMovementStates(crouched));
        input.queue(new com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.SetHead(
                new com.hypixel.hytale.protocol.Direction()));
        assert StationPickupInput.isCrouching(movement, input) : "Queued crouch must override stale standing state";
        for (boolean secondary : new boolean[]{false, true}) {
            var settings = new StationPickupSettings(true, secondary);
            assert StationPickupSystem.isPickupGesture(settings.interactionType(),
                    StationPickupInput.isCrouching(movement, input), settings);
            assert StationCarrySystem.blocksInteraction(InteractionType.Secondary, StationCarrySystem.PLACE_ROOT,
                    StationPickupInput.isCrouching(movement, input)) : "Queued crouch must not place a station";
        }
        assert !movement.getMovementStates().crouching : "Reading input must not apply movement early";
        assert input.getMovementUpdateQueue().size() == 2 : "Reading input must not consume native input";
        movement.setMovementStates(crouched);
        input.queue(new com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.SetMovementStates(standing));
        assert !StationPickupInput.isCrouching(movement, input) : "Latest queued release must win";
        assert !StationCarrySystem.blocksInteraction(InteractionType.Secondary, StationCarrySystem.PLACE_ROOT,
                StationPickupInput.isCrouching(movement, input));
        input.getMovementUpdateQueue().clear();
        assert StationPickupInput.isCrouching(movement, input) : "Processed state is used without queued updates";

        var target = new com.hypixel.hytale.protocol.BlockPosition(8, 64, 8);
        assert StationPickupSystem.pickupTarget(target, new org.joml.Vector3d(8.5, 65, 3))
                .equals(new org.joml.Vector3i(8, 64, 8));
        assert target.x == 8 && target.y == 64 && target.z == 8 : "Do not mutate the chain's target";
        assert StationPickupSystem.pickupTarget(target, new org.joml.Vector3d(8.5, 65, 2.999)) == null;
        assert StationPickupSystem.pickupTarget(target, new org.joml.Vector3d(14, 65, 8.5)) != null;
        assert StationPickupSystem.pickupTarget(target, new org.joml.Vector3d(14.001, 65, 8.5)) == null;
        assert StationPickupSystem.pickupTarget(target, new org.joml.Vector3d(Double.NaN, 65, 8)) == null;
    }

    private static void testCarryPickupGuard() {
        for (var type : new InteractionType[]{InteractionType.Use, InteractionType.Primary, InteractionType.Secondary}) {
            for (boolean crouching : new boolean[]{false, true}) {
                assert StationCarrySystem.blocksInteraction(type, "Open_Container", crouching);
                assert StationCarrySystem.blocksInteraction(type, StationPickupInput.ROOT, crouching);
                assert StationCarrySystem.blocksInteraction(type, "Root_Carry_Dropped_Block", crouching);
                assert StationCarrySystem.blocksInteraction(type, "Root_Throw_Carryable_Block", crouching);
                assert StationCarrySystem.blocksInteraction(type, StationCarrySystem.PLACE_ROOT, crouching)
                        == (crouching || type != InteractionType.Secondary);
            }
        }
        var original = new SimpleItemContainer((short) 3);
        var item = new ItemStack(UPGRADE_ITEM, 1);
        assert original.setItemStackForSlot((short) 0, item).succeeded();
        original.setSlotFilter(FilterActionType.ADD, (short) 2, SlotFilter.DENY);
        var carrying = new java.util.concurrent.atomic.AtomicBoolean(true);
        var guarded = new StationCarrySystem.GuardedInventory(original, carrying::get);
        assert guarded.addItemStack(item).getRemainder().equals(item);
        assert original.getItemStack((short) 0).equals(item) : "Must not merge ground loot while carrying";
        assert ItemStack.isEmpty(original.getItemStack((short) 1));
        assert !guarded.canAddItemStackToSlot((short) 1, item, true, true);
        carrying.set(false);
        assert ItemStack.isEmpty(guarded.addItemStack(item).getRemainder());
        assert original.getItemStack((short) 0).getQuantity() == 2;
        assert guarded.canAddItemStackToSlot((short) 1, item, true, true);
        assert !guarded.canAddItemStackToSlot((short) 2, item, true, true) : "Keep the original filters";
    }
}
