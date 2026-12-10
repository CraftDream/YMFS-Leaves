/*
 * This file is part of Lithium
 *
 * Lithium is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Lithium is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Lithium. If not, see <https://www.gnu.org/licenses/>.
 */

package org.leavesmc.leaves.lithium.common.block.entity;

// 26.3 migration note (Leaves):
//
// This record is part of the sleeping-block-entity optimization and depends on `SleepingBlockEntity`
// (it casts the sleeping block entity to it in tick() and calls setTicker(...)). `SleepingBlockEntity` is
// commented out because the vanilla patch "0131-Lithium-Sleeping-Block-Entity" is disabled for the 26.3 port,
// so this record has no valid cast target and is unreachable dead code. It is therefore commented out as well.
//
// Additionally, `BlockEntityType.getKey(BlockEntityType)` no longer exists in 26.3 (it used to be a static
// helper). When this file is restored together with patch 0131, the getType() body must be migrated to the
// registry lookup, e.g.:
//
//     return net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE
//             .getKey(this.sleepingBlockEntity.getType()).toString();
//
// (equivalently `this.sleepingBlockEntity.getType().builtInRegistryHolder().key().location().toString()`).
//
// The original definition is preserved below for reference.
//
// import net.minecraft.core.BlockPos;
// import net.minecraft.world.level.block.entity.BlockEntity;
// import net.minecraft.world.level.block.entity.BlockEntityType;
// import net.minecraft.world.level.block.entity.TickingBlockEntity;
//
// public record SleepUntilTimeBlockEntityTickInvoker(BlockEntity sleepingBlockEntity, long sleepUntilTickExclusive,
//                                                    TickingBlockEntity delegate) implements TickingBlockEntity {
//
//     @Override
//     public void tick() {
//         //noinspection ConstantConditions
//         long tickTime = this.sleepingBlockEntity.getLevel().getGameTime();
//         if (tickTime >= this.sleepUntilTickExclusive) {
//             ((SleepingBlockEntity) this.sleepingBlockEntity).setTicker(this.delegate);
//             this.delegate.tick();
//         }
//     }
//
//     @Override
//     public boolean isRemoved() {
//         return this.sleepingBlockEntity.isRemoved();
//     }
//
//     @Override
//     public BlockPos getPos() {
//         return this.sleepingBlockEntity.getBlockPos();
//     }
//
//     @Override
//     public String getType() {
//         //noinspection ConstantConditions
//         return BlockEntityType.getKey(this.sleepingBlockEntity.getType()).toString();
//     }
// }
