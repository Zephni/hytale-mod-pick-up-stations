package dev.pickupstations;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.modules.block.BlockEntity;
import java.util.HashSet;
import java.util.Set;

/**
 * Decides which workstations can be picked up: any placeable block that declares Hytale's
 * {@link BenchBlock} component, so modded benches with their own id prefix work too.
 *
 * <p>Server owners configure this in the plugin's {@code StationSupport.json}:
 * {@code BenchPrefixOnly: true} restores the 1.0 rule (only {@code Bench_*} items), and
 * {@code BlockedIds} lists item or block ids that must never be picked up.
 */
final class StationRules {
    static final BuilderCodec<StationRules> CODEC = BuilderCodec
            .builder(StationRules.class, StationRules::new)
            .append(new KeyedCodec<>("BenchPrefixOnly", Codec.BOOLEAN),
                    (rules, value) -> rules.benchPrefixOnly = value, rules -> rules.benchPrefixOnly).add()
            .append(new KeyedCodec<>("BlockedIds", Codec.STRING_ARRAY),
                    (rules, value) -> rules.blockedIds = value == null ? new String[0] : value,
                    rules -> rules.blockedIds).add()
            .build();

    private static volatile StationRules current = new StationRules();

    private boolean benchPrefixOnly;
    private String[] blockedIds = new String[0];
    private transient Set<String> blocked;

    StationRules() {
    }

    StationRules(boolean benchPrefixOnly, String... blockedIds) {
        this.benchPrefixOnly = benchPrefixOnly;
        this.blockedIds = blockedIds;
    }

    static StationRules current() {
        return current;
    }

    static void use(StationRules rules) {
        current = rules == null ? new StationRules() : rules;
    }

    boolean isBlocked(String id) {
        if (id == null) {
            return false;
        }
        var set = blocked;
        if (set == null) {
            set = new HashSet<>();
            for (var extra : blockedIds) {
                if (extra != null && !extra.isBlank()) {
                    set.add(extra.trim());
                }
            }
            blocked = set;
        }
        return set.contains(id);
    }

    boolean isPickupStation(BlockType blockType) {
        var item = blockType == null ? null : blockType.getItem();
        if (item == null || !BlockEntity.declaresComponent(blockType, BenchBlock.getComponentType())) {
            return false;
        }
        if (benchPrefixOnly && !item.getId().startsWith("Bench_")) {
            return false;
        }
        return !isBlocked(item.getId()) && !isBlocked(blockType.getId());
    }
}
