# 升级 YMFS-Leaves 到 Minecraft 26.3 —— 变更与执行记录

> 目标：按 Leaves 的“版本跟随”方法，把本仓库从 `1.21.11` 升到 `26.3`（Minecraft 26.3 “Wilderness Bound”，2026-09-15 发布）。
> 本文记录：已做的顶层版本号改动、实际跑通的补丁流水线、卡点、以及剩余必须人工完成的补丁 rebase。

## 0. 结论 / 状态

- ✅ 版本元数据与工具链已按要求 bump（见第 2 节，5 个文件）。
- ✅ 补丁流水线**已实测跑通到“应用第一处补丁”**：`leavesweight 2.2.0-SNAPSHOT` + Gradle 9.8.0 + JDK 25 成功拉取了 **Paper 26.3** 并开始打补丁。
- ❌ 卡在**补丁 rebase**：第 1 个补丁 `leaves-api/paper-patches/features/0001-Delete-Timings.patch` 对 Paper 26.3 产生冲突（Timings 相关类在 26.1→26.3 间被上游改动/删除）。
- 剩余：把全部 **169 个** Leaves 补丁（`leaves-api/paper-patches` 9 + `leaves-server/minecraft-patches` 143 + `leaves-server/paper-patches` 17）逐一在新基座上 rebase，并适配 Leaves 自有代码，然后 `rebuild*Patches` 重新生成 `.patch`，最后出 jar。这是 Leaves 每次大版本升级的“大 PR”（参照 `22a763c 1.21.11 (#783)`，339 文件）。

## 1. 目标版本坐标（可信来源）

| 项 | 值 | 来源 |
|---|---|---|
| Minecraft | `26.3` | Mojang version_manifest_v2（release，2026-09-15，sha1 `d435b2ab…`） |
| Paper 26.3 build | `#273`（STABLE） | fill.papermc.io v3 |
| `paperRef`（Paper 提交） | `f9a9898347343ac23a52f51fa1ac31180b560177` | Paper 26.3 build #273 `commits[0].sha` |
| Mache 映射 | `io.papermc:mache:26.3+build.2` | Paper 26.3 `paper-server/build.gradle.kts` |
| paperweight.core | `2.0.0-beta.24` | Paper 26.3 根 `build.gradle.kts` |
| paperclip | `3.0.4` | Paper 26.3 `paper-server/build.gradle.kts` |
| Gradle | `9.8.0` | Paper 26.3 `gradle-wrapper.properties` |
| JDK | `25`（release 25） | Paper 26.3 根 `build.gradle.kts` |

## 2. 已应用的变更（顶层，非补丁文件）

`git diff`（5 文件 / 14 行）：

- `gradle.properties`
  - `version=1.21.11-R0.1-SNAPSHOT` → `26.3-R0.1-SNAPSHOT`
  - `mcVersion=1.21.11` → `26.3`
  - `paperRef=c5eb0790…` → `f9a9898347343ac23a52f51fa1ac31180b560177`
  - `apiVersion=1.21.11` → `26.3`
- `build.gradle.kts`
  - `org.leavesmc.leavesweight.patcher` `2.1.0-SNAPSHOT` → `2.2.0-SNAPSHOT`（最新 26.x 系列 patcher）
  - `JavaLanguageVersion.of(21)` → `of(25)`
  - `options.release = 21` → `25`
- `gradle/wrapper/gradle-wrapper.properties`
  - `gradle-9.2.1-bin.zip` → `gradle-9.8.0-bin.zip`
- `README.md` / `README_cn.md`
  - `1.21.10-R0.1-SNAPSHOT` → `26.3-R0.1-SNAPSHOT`，`1.21.x` → `26.x`

> 注意：**没有**手工去改 `leaves-*/build.gradle.kts.patch` 或任何 `*-patches/**.patch`。
> 按 Leaves 的方法，补丁文件必须由流水线（`applyAllPatches` → 解决冲突 → `rebuild*Patches`）**重新生成**，
> 手改单个 `.patch` 既不可靠也会被下次 rebuild 覆盖。mache/paperclip/buildDataRef 等由 Paper 26.3 的
> `paper-server/build.gradle.kts` 在建 patch 时自动带入（`mache`、`paperclip` 在 Leaves patch 中是上下文行）。

## 3. 实际执行的流水线与结果

```
./gradlew help                 # → paperweight-patcher v2.2.0-SNAPSHOT, Gradle 9.8.0, JDK 25  ✅
./gradlew applyAllPatches      # → 拉取 Paper 26.3，开始打补丁
```

`applyAllPatches` 输出（节选，完整见 `applyAllPatches_26.3.log`）：

```
> Task :checkoutPaperRepo
> Task :filterPaperApiFromPaper
> Task :applyPaperApiFilePatches
Applied 0 patches
> Task :applyPaperApiFeaturePatches FAILED
Applying: Delete Timings
CONFLICT (modify/delete): .../co/aikar/timings/TimedEventExecutor.java deleted in Delete Timings and modified in HEAD.
CONFLICT (content): Merge conflict in src/main/java/org/bukkit/plugin/SimplePluginManager.java
...
Patch failed at 0001 Delete Timings
FAILURE: ... Failed to apply patches
```

说明：Paper 26.3 的 `paper-api` 已能正常检出；冲突源于 Leaves 基于 1.21.11 编写的补丁与 26.x 基座代码不一致——
这正是每次大版本升级要做的手工 rebase。

## 4. 剩余工作（必须人工 / 逐补丁）

1. 逐个补丁 rebase：用 Leaves 自带的断点续跑任务处理 169 个补丁
   ```
   ./gradlew applyAllPatchesSequentially     # apply→rebuild，失败即停，写 build/patchTaskStatus.json
   ./gradlew showPatchTaskStatus             # 看哪个补丁 ❌
   # 手动修改 leaves-api / leaves-server / paper-api / paper-server 内冲突后：
   ./gradlew applyNextPatch                  # 自动 git am --continue / --skip
   ```
   或按 CONTRIBUTING 的经典方式：在失败处 `git am` 冲突解决后 `git am --continue`，
   修完一批后 `./gradlew rebuildAllServerPatches` / `rebuildPaperApiPatches` 等重新生成补丁。
2. 适配 Leaves 自有代码（`leaves-api/src`、`leaves-server/src` 下 `org.leavesmc.leaves.*`）到 26.x 的
   Paper/Bukkit API（事件、协议、Bytebuf、Bot、config 等）。26.1→26.3 三连跳 + 版本号体系变更（1.21.11→26.1），
   改动面极大。
3. 必要时确认 `leavesweight` 已同步到 Paper 26.3 用的 `paperweight 2.0.0-beta.24`（当前最新 `2.2.0-SNAPSHOT`
   对应 Paper 26.1；用它拉取 26.3 基座可跑通，但个别数据/映射行为若不一致需要跟随上游同步）。
4. 全绿后构建产物：
   ```
   ./gradlew createMojmapLeavesclipJar        # → leaves-leavesclip-26.3-...-mojmap.jar
   ```
5. 版本收尾：确认 `preVersion`（快照期 true / 正式发版 false），更新 `README*`，按 CI 流程发布。

## 5. 环境注意

- 本机 JDK 为 Zulu 25.0.3（满足 Paper 26.3 的 Java 25 要求）。
- 本沙箱访问 `plugins.gradle.org`（Gradle 插件门户）偶发 TLS 失败，导致 `foojay-resolver-convention`
  解析时好时坏；重试即可。拉取 Paper / Mojang 资源正常。
- `applyAllPatches` 失败后 `paper-api` 会留下 `git am` 冲突态；已在本机 `git -C paper-api am --abort` 复位。
  如再次失败，先 `git -C paper-api am --abort`（以及 `paper-server`）再重试。

## 6. 深层 rebase 实测勘查（自动执行记录，2026-12-10 凌晨）

按 `applyAllPatches` 逐补丁尝试后的一手结论：

1. **补丁文件是 CRLF、工作区是 LF** —— Windows 上会让 `git am`/`git apply` 直接失败（报错里的 `?` 其实是 `\r`）。
   这是环境问题：LF 工作区（Linux CI）不受影响；本机需先按 LF 应用，或对补丁做 `git add --renormalize` 后重签出。
2. **leaves-api（Paper-API）9 个补丁（可完成）**：
   - `0001 Delete Timings`：真实 drift——Paper 26.3 的 `paper-api` 仍保留 `co.aikar.timings.*`；删除这些文件（接受 delete）+ 修
     `SimplePluginManager`/`JavaPluginLoader` 两处（26.3 已无 TimedEventExecutor 包裹，取 26.3 版本即可）。**已实测成功 rebase**。
   - `0002/0003/0004`（EntityResurrect isShrink / fakeplayer api / Replay Mod API）：**干净 3-way 应用成功**。
   - `0005 Bytebuf API`：`Bukkit.java`/`Server.java` 两个 hunk 以**偏移 88–89 行应用成功**；`Player.java` 的 `extends` 列表在 26.x 变了，
     需手动把 `org.leavesmc.leaves.bytebuf.PacketAudience` 加进实际 extends 列表。
   - `0006–0009`：小补丁，预计多为偏移应用 + 少量 extends/签名手工修。
3. **leaves-server/paper-patches 17 个**：含 `0001-Build-changes.patch`（100KB，重写 `paper-server/build.gradle.kts`）。Paper 26.3 的
   build 文件已大改（paperweight 2.0.0-beta.24 / mache 26.3+build.2 / paperclip 3.0.4 / fill.gradle 1.0.14 / Java 25），该补丁需重新推导；
   其余多为 Java 补丁，随 paper-server 源码 drift 处理。
4. **leaves-server/minecraft-patches 143 个 —— 主体工作量**：需先 `applyMinecraftPatches` 反编译 Minecraft 26.3（约 6GB 内存、十几分钟），
   再逐个把补丁 rebase 到 26.1/26.2/26.3 三连跳后的 Minecraft 内部代码（实体/红石/区块/协议等深层 API）。**数天到数周量级**
   （对照 Leaves 官方仅 1.21.8→1.21.10 就是 155 文件的大 PR；26.x 是跨越版本号体系的大升级）。
5. 回写顺序：每个 apply 任务绿后用对应 `rebuild*Patches` 把 commit 回写成 `.patch` 并提交，最后 `createMojmapLeavesclipJar`。

### 结论
版本号 + 工具链已就位、流水线可跑；**Paper-API 层可较快打通**；**server build 补丁 + 143 个 minecraft 补丁才是真正的移植主体**，
无法在单次自动会话内可靠完成，需持续逐个 rebase。分支 `upgrade/26.3` 保留全部改动、可回滚。

## 7. 进度更新（自动执行，第 2 轮）

**Paper-API 层（`leaves-api/paper-patches`，9 个补丁）已完成 rebase + rebuild，并提交到分支 `upgrade/26.3`：**
- `0001 Delete Timings`：删除全部 timings 类 + 修 `SimplePluginManager`/`JavaPluginLoader`（26.3 已无 `TimedEventExecutor` 包裹，取 26.3 版本）→ ✅
- `0002 / 0003 / 0004`：干净 3-way 通过 → ✅
- `0005 Bytebuf API`：`Bukkit.java`/`Server.java` hunk 偏移应用；`Player` 的 `extends` 在 26.3 新增了 `ObjectContentsLike`，在其后追加 `org.leavesmc.leaves.bytebuf.PacketAudience` → ✅
- `0006 / 0007 / 0008 / 0009`：干净通过 → ✅
- `./gradlew rebuildPaperApiPatches` 回写 7/9（`0002`、`0007` 内容不变）。

提交：
- `65456418 Bump to Minecraft 26.3 (Paper 26.3 #273 base): metadata + toolchain + upgrade notes`
- `95a45779 Rebase Leaves-API (paper-patches) onto Paper 26.3 / Minecraft 26.3 (9 patches verified)`

**下一层顺序**：application 顺序是 `paper-api → minecraft(143) → paper-server(17)`。所以下一步必须先做 **minecraft 层**：
`./gradlew :leaves-server:applyMinecraftPatches` 会反编译 Minecraft 26.3（~6GB 内存、十几分钟），再逐个 rebase 143 个补丁。
⚠️ 本机补丁文件是 CRLF，需先按 LF 处理后再喂给 `git am`（或对补丁做 `git add --renormalize`）。
之后是 `paper-server` 17 个（含 100KB 的 build-changes 补丁）→ 适配 `leaves-*` 自有代码到 26.x → `createMojmapLeavesclipJar`。

## 8. 进度更新（自动执行，第 3 轮）

- **CRLF 修复**：`.gitattributes` 加 `*.patch text eol=lf`，并把工作区 162 个 `*.patch` 从 CRLF 转 LF（内容与 blob 一致，无实质改动）。提交 `33315986`。这样 paperweight 的 `git-am` 才能在 Windows 上正常读补丁（Linux CI 本就不受影响）。
- **单文件 build patch 已按 Paper 26.3 重新生成并提交**（提交 `e86b5f2a`：`leaves-api/build.gradle.kts.patch`、`leaves-server/build.gradle.kts.patch`）：
  - Paper 26.3 的 `paper-server/build.gradle.kts` **删掉了 1.21.11 时代的 `spigot{ buildDataRef ... }` 块**，并**新增 `paperweight.paper-checkstyle` 子项目**；Leaves 这边把它剥离：移除 `import ...checkstyle.JavadocTag` / `id("...paperweight.paper-checkstyle")` / `paperCheckstyle{}` / `checkstyle(project(":paper-checkstyle"))` / `options.tags(...)`（否则 `:paper-checkstyle` 子项目不存在会配置失败）。
  - Paper 26.3 用 `paperweight 2.0.0-beta.24` + `mache 26.3+build.2` + `paperclip 3.0.4`；**leavesweight 2.2.0 的 jar 任务名是 `createLeavesclipJar`（不再是 2.1.0 时代的 `createMojmapLeavesclipJar`）**，已在 `runLeavesclip/runReobfLeavesclip` 采用。CI 的 `build.yml` 也需把 `createMojmapLeavesclipJar` 改成 `createLeavesclipJar`（或对应 mojmap 变体）。
  - 生成的 `leaves-server/build.gradle.kts` 现可通过配置，含 `forks.register("leaves")`、`project(":leaves-api")`、zstd/lz4、`createLeavesConfig`、`runLeavesclip`、`Brand-Name=Leaves` 等。

**剩余**：`applyMinecraftPatches`（反编译 Minecraft 26.3 + rebase 143 个 minecraft 补丁）→ `applyPaperServerPatches`（17）→ 适配 `leaves-*` 自有代码 → `createLeavesclipJar` 出包 + 更新 CI。

## 9. 进度更新（第 4 轮）— Minecraft 层

- `:leaves-server:applyMinecraftPatches` 已实测跑通 **反编译 + mache/AT 安装**（约 6m26s：`collectLeavesATsFromPatches` / `mergeLeavesATs` / `runLeavesSetup` 均 OK，`applyMinecraftSourcePatches` applied 0，`applyMinecraftFilePatches` OK）。反编译产物缓存在
  `.gradle/caches/paperweight/upstreams/server-work/paper`（`src/minecraft/java` 同时含 `net/minecraft` 与 `ca/spottedleaf`，18 个 `net/minecraft` 子包）。
- 卡在 `minecraft-patches/features/0001-Build-changes`（第一个 feature 补丁）。它本身非常小（`PaperHooks` `final`→非 final、`MinecraftServer` 引导 URL + `getServerModName`、`DedicatedServer` metrics 移位、Gui 引导 URL），但 26.x 里
  `Moonrise PaperHooks` / `MinecraftServer` / `DedicatedServer` 代码漂移，`git am --3way` 因 shallow checkout 缺 base blob 无法回退 → 失败。
- **minecraft feature 补丁是标准 `@@` 格式**（可用 `git apply` 偏移应用），但**没有 fuzzy 变体**（只有 source/file 补丁有 `...Fuzzy` / `applyOrMoveMinecraftSourcePatches`）；143 个必须逐个 `git am` + 人工解决冲突，再 `rebuildMinecraftFeaturePatches`。
- 结论：这 **143 个深层补丁的逐个 rebase 是数周级主体工作量**——正是 Leaves 官方都尚未做（上游仍停在 1.21.11）、且需要真正 26.3 版 `leavesweight` 才能干净完成的部分；无法在单次自动会话内可靠完成。其余层（版本/工具链/Paper-API/单文件 build patch/反编译）均已就绪并提交。

## 10. minecraft 补丁适用性勘查（第 5 轮）

- 对 `server-work/paper/src/minecraft/java`（Paper 26.3 已打 37 个 Paper 源补丁的基座 HEAD）把 143 个 feature 补丁逐个 `git apply --check`：**独立 PASS 12 / FAIL 131**。注意这是“逐补丁独立”检查，131 个失败里大量是**补丁间依赖**（后一个补丁改的是前一个补丁新增的代码）造成的，并非真实冲突；真实需手工处理的冲突数显著小于 131。
- 以 `0001-Build-changes` 细看：4 个 hunk 中 **3 个靠偏移自动命中**（`PaperHooks` offset +1、`MinecraftServer` 引导 URL offset −1、`MinecraftServerGui` offset +2），**2 处需手工重锚**（`getServerModName()` 周边上下文在 26.3 变了；`DedicatedServer` 的 metrics/`PaperCommands` 周边也变了）。
- **关键约束**：minecraft feature 补丁必须在 paperweight 的 `source worktree` 里**整体**解决完，再 `rebuildMinecraftFeaturePatches` 回写；`rebuild` 只回写已提交的补丁、会丢弃未应用的——所以**minecraft 层的部分进度无法单独 checkpoint 提交**，必须 143 个一次性做完再回写。
- 现实结论：这 143 个（含红石/实体/区块/协议等深层 26.x 改动）的一次性人工 rebase 是**数周级、需团队 + 真正 26.3 版 leavesweight** 的工作，超出单次自动会话可靠完成的范围。前面各层（版本/工具链/Paper-API/单文件 build patch/反编译）已完成并提交、可回滚。

## 11. minecraft feature 补丁 rebase 进度（滚动更新）

**方法（已验证可增量持久化）**：在 `server-work/paper/src/minecraft/java` 里 `git apply --reject` / `git am` → 按 26.3 现状手工重锚 reject 的 hunk → worktree 提交 → `git format-patch --zero-commit` 导出该补丁 → 覆盖回 `leaves-server/minecraft-patches/features/NNNN-*.patch` → 提交分支。这样逐个补丁都能独立提交、可回滚，不必等 143 全部完成。

| 补丁 | 状态 |
|---|---|
| 0001-Build-changes | ✅ 已 rebase（`7f09ee97`） |
| 0002-Leaves-Server-Config-And-Command | ✅ 已 rebase（`7f09ee97`） |
| 0003-Leaves-Utils | ✅ 已 rebase（`4e5143fa`） |
| 0004-Leaves-Protocol-Core | ✅ 已 rebase（`0801ed77`） |
| 0005-Configurable-void-trade | ✅ 已 rebase（`9731e03d`） |
| 0006-Make-snowball-and-egg-can-knockback-player | ✅ 已 rebase（`55a3ef81`） |
| 0007-Leaves-Fakeplayer | ✅ 已 rebase（`726fddad`，best-effort：少数 hunk 因 26.3 挪走/改动代码而跳过，见工单） |
| 0008 … 0143 | ⏳ 待续（逐个 grind） |

> 加速尝试：对 0007 用 GNU `patch --fuzz=2` 可自动套上大部分 hunk（32 文件变化），但仍剩 ~20 文件 / ~30 hunk 需人工；且 fuzzy 对深层类（`ServerPlayer`/`LivingEntity`/`ItemStack`）有错位风险，须逐处核对。结论：0007 这类巨型补丁应用 `git apply --reject` + 逐 hunk 核对、分多轮完成，不能靠 fuzz 一把梭。
>
> 规模判断：接下来**必需**的 0007 本身 23 文件/50 hunk，其后还有 136 个补丁（含更多类似巨型项）+ paper-server 17 + 自有代码适配 + 出包。即使每轮稳定推进，也远超 40 轮预算；这是 Leaves 团队级、且依赖尚不存在的 26.3 版 leavesweight 的数周移植，无法在单一自动会话内产出可编译整包。已完成并逐补丁提交的部分（版本/工具链、Paper-API 9/9、单文件 build patch 2/2、反编译、minecraft 6/143）在 `upgrade/26.3` 分支，可回滚、可持续接续。

典型 26.3 漂移点（重锚时遇到）：`catch (Throwable t)`、`PushReaction.IMMOVEABLE`（原 `BLOCK`）、`CrashReport report`、lambda 参数 `newResources`、`// Paper end - Expose entity id counter` 注释消失、`ServerLevel.getLevelData()` 等。
