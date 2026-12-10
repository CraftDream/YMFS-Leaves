package org.leavesmc.leaves.protocol.jade.util;

import com.google.common.collect.Lists;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.protocol.jade.tool.ShearsToolHandler;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

public class LootTableMineableCollector {

    // 26.3: LootPoolEntryContainer#condition 为 protected、NestedLootTable#value 为 private，
    // 本类不在同包内，暂用反射读取（更彻底的做法是在 minecraft 源上补 Leaves 可见性补丁）。
    private static final Field CONDITION_FIELD = findField(LootPoolEntryContainer.class, "condition");
    private static final Field NESTED_VALUE_FIELD = findField(NestedLootTable.class, "value");

    private final HolderGetter<LootTable> lootRegistry;
    private final ItemStack toolItem;

    public LootTableMineableCollector(HolderGetter<LootTable> lootRegistry, ItemStack toolItem) {
        this.lootRegistry = lootRegistry;
        this.toolItem = toolItem;
    }

    private static Field findField(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Optional<Holder<LootItemCondition>> getCondition(LootPoolEntryContainer entry) {
        try {
            return (Optional<Holder<LootItemCondition>>) CONDITION_FIELD.get(entry);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static HolderSet<LootTable> getNestedTables(NestedLootTable entry) {
        try {
            return (HolderSet<LootTable>) NESTED_VALUE_FIELD.get(entry);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static @NotNull List<Block> execute(HolderGetter<LootTable> lootRegistry, ItemStack toolItem) {
        LootTableMineableCollector collector = new LootTableMineableCollector(lootRegistry, toolItem);
        List<Block> list = Lists.newArrayList();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!ShearsToolHandler.getInstance().test(block.defaultBlockState()).isEmpty()) {
                continue;
            }

            if (block.getLootTable().isPresent()) {
                LootTable lootTable = lootRegistry.get(block.getLootTable().get()).map(Holder::value).orElse(null);
                if (collector.doLootTable(lootTable)) {
                    list.add(block);
                }
            }
        }
        return list;
    }

    public static boolean isCorrectConditions(@NotNull Optional<Holder<LootItemCondition>> optionalCondition, ItemStack toolItem) {
        if (optionalCondition.isEmpty()) {
            return false;
        }

        LootItemCondition condition = optionalCondition.get().value();
        if (condition instanceof MatchTool(Optional<ItemPredicate> predicate)) {
            ItemPredicate itemPredicate = predicate.orElse(null);
            return itemPredicate != null && itemPredicate.test(toolItem);
        } else if (condition instanceof AnyOfCondition anyOfCondition) {
            for (Holder<LootItemCondition> child : anyOfCondition.terms) {
                if (isCorrectConditions(Optional.of(child), toolItem)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean doLootTable(LootTable lootTable) {
        if (lootTable == null || lootTable == LootTable.EMPTY) {
            return false;
        }

        for (LootPool pool : lootTable.pools) {
            if (doLootPool(pool)) {
                return true;
            }
        }
        return false;
    }

    private boolean doLootPool(@NotNull LootPool lootPool) {
        for (LootPoolEntryContainer entry : lootPool.entries) {
            if (doLootPoolEntry(entry)) {
                return true;
            }
        }
        return false;
    }

    private boolean doLootPoolEntry(LootPoolEntryContainer entry) {
        if (entry instanceof AlternativesEntry alternativesEntry) {
            for (LootPoolEntryContainer child : alternativesEntry.children) {
                if (doLootPoolEntry(child)) {
                    return true;
                }
            }
        } else if (entry instanceof NestedLootTable nestedLootTable) {
            for (Holder<LootTable> nestedTable : getNestedTables(nestedLootTable)) {
                if (doLootTable(nestedTable.value())) {
                    return true;
                }
            }
            return false;
        } else {
            return isCorrectConditions(getCondition(entry), toolItem);
        }
        return false;
    }
}
