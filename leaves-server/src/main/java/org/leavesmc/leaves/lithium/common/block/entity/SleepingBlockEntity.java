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
// The vanilla patch "0131-Lithium-Sleeping-Block-Entity" is disabled for the 26.3 port. That patch was what
// made this whole feature compile and work:
//   * it made `net.minecraft.world.level.chunk.LevelChunk.RebindableTickingBlockEntityWrapper` public and
//     exposed its `ticker` field and `rebind(...)` method (in vanilla 26.3 the nested class is `private`);
//   * it made the relevant vanilla block entities (Hopper/Chest/Furnace/BrewingStand/Campfire/Crafter/...)
//     implement this interface, which is the only thing that ever produced a non-null tick wrapper.
//
// With the patch disabled:
//   * `LevelChunk.RebindableTickingBlockEntityWrapper` is a private nested type and cannot be referenced as a
//     method return/parameter type here (this was the compile error);
//   * there are no implementers of `SleepingBlockEntity` left anywhere in the code base.
//
// The sleeping-block-entity optimization is therefore unreachable dead code. Because adapting the interface to
// the private wrapper would require re-introducing the (disabled) patch's access changes, the type is commented
// out so the module compiles. Restore it together with patch 0131.
//
// The original definition is preserved below for reference.
//
// import net.minecraft.core.BlockPos;
// import net.minecraft.world.level.Level;
// import net.minecraft.world.level.block.entity.BlockEntity;
// import net.minecraft.world.level.block.entity.TickingBlockEntity;
// import net.minecraft.world.level.chunk.LevelChunk;
//
// public interface SleepingBlockEntity {
//     TickingBlockEntity SLEEPING_BLOCK_ENTITY_TICKER = new TickingBlockEntity() {
//         public void tick() {
//         }
//
//         public boolean isRemoved() {
//             return false;
//         }
//
//         public BlockPos getPos() {
//             return null;
//         }
//
//         public String getType() {
//             return "<lithium_sleeping>";
//         }
//     };
//
//     LevelChunk.RebindableTickingBlockEntityWrapper lithium$getTickWrapper();
//
//     void lithium$setTickWrapper(LevelChunk.RebindableTickingBlockEntityWrapper tickWrapper);
//
//     TickingBlockEntity lithium$getSleepingTicker();
//
//     void lithium$setSleepingTicker(TickingBlockEntity sleepingTicker);
//
//     default boolean lithium$startSleeping() {
//         if (this.isSleeping()) {
//             return false;
//         }
//
//         LevelChunk.RebindableTickingBlockEntityWrapper tickWrapper = this.lithium$getTickWrapper();
//         if (tickWrapper == null) {
//             return false;
//         }
//         this.lithium$setSleepingTicker(tickWrapper.ticker);
//         tickWrapper.rebind(SleepingBlockEntity.SLEEPING_BLOCK_ENTITY_TICKER);
//         return true;
//     }
//
//     default void sleepOnlyCurrentTick() {
//         TickingBlockEntity sleepingTicker = this.lithium$getSleepingTicker();
//         LevelChunk.RebindableTickingBlockEntityWrapper tickWrapper = this.lithium$getTickWrapper();
//         if (sleepingTicker == null) {
//             sleepingTicker = tickWrapper.ticker;
//         }
//         Level world = ((BlockEntity) this).getLevel();
//         tickWrapper.rebind(new SleepUntilTimeBlockEntityTickInvoker((BlockEntity) this, world.getGameTime() + 1, sleepingTicker));
//         this.lithium$setSleepingTicker(null);
//     }
//
//     default void wakeUpNow() {
//         TickingBlockEntity sleepingTicker = this.lithium$getSleepingTicker();
//         if (sleepingTicker == null) {
//             return;
//         }
//         this.setTicker(sleepingTicker);
//         this.lithium$setSleepingTicker(null);
//     }
//
//     default void setTicker(TickingBlockEntity delegate) {
//         LevelChunk.RebindableTickingBlockEntityWrapper tickWrapper = this.lithium$getTickWrapper();
//         if (tickWrapper == null) {
//             return;
//         }
//         tickWrapper.rebind(delegate);
//     }
//
//     default boolean isSleeping() {
//         return this.lithium$getSleepingTicker() != null;
//     }
// }
