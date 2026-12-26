# AGENTS.md

本文件是 NoellesRoles / Wathe / HarpyModLoader 扩展职业开发的本地协作说明。后续接到“新增职业、修职业机制、联动 Wathe/Harpy/其他扩展”的任务时，先按这里的路径和流程读源码，再决定修改范围。

## 固定项目路径

| 项目 | 路径 | 用途 |
| --- | --- | --- |
| NoellesRoles 当前开发仓库 | `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1` | 当前主要修改目标，新增职业通常落在这里。 |
| 职业需求 txt | `D:\哈比快车最新源码\noellesroles\txt要求\新职业` | 历史职业需求、后续简化提示词模板。 |
| Wathe | `D:\哈比快车最新源码\wathe\Wathe - 副本1` | 类狼人杀玩法本体，提供角色、游戏流程、商店、任务、回放、托盘、经济等公开 API。 |
| HarpyModLoader | `D:\哈比快车最新源码\harpymodloader\HarpyModLoader1` | 扩展职业加载、角色分配、强制角色、权重、扩展词条。 |
| kinssaba | `D:\哈比快车最新源码\kinswathe\kinssaba` | 其他扩展职业参考；含 KinsWatheRoles、商店、经济、词条、Noelles 联动。 |
| StarryExpress | `D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2`，源码在 `...\src` | 仅作为指南书 / 图鉴和装饰 Mod 使用；指南书读取 NoellesRoles 的职业与词条资料，构建应在父目录执行。 |

旧 txt 里出现的 spark、桌面旧路径等只作为历史语境；除非用户重新要求，否则以后以本文件上面的路径为准。

## 先读哪些源码

### Wathe / Harpy 基础

- `wathe/src/main/java/dev/doctor4t/wathe/api/Role.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/WatheRoles.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/Faction.java`
- `wathe/src/main/java/dev/doctor4t/wathe/game/GameConstants.java`
- `wathe/src/main/java/dev/doctor4t/wathe/cca/GameWorldComponent.java`
- `wathe/src/main/java/dev/doctor4t/wathe/cca/PlayerStaminaComponent.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/stamina/PlayerStaminaApi.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/mood/PlayerMoodTypeApi.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/mood/PlayerMoodReductionApi.java`：任务自然掉心情、普通扣值和强制改值来源。
- `wathe/src/main/java/dev/doctor4t/wathe/api/round/RoundEndFactionApi.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/PlayerParticipationApi.java`：临时控制者的有效职业、胜负席位、商店、心情 tick、相机和任务收益归属。
- `wathe/src/main/java/dev/doctor4t/wathe/api/death/DeathContext.java`：分阶段死亡上下文及代理死亡标记。
- `wathe/src/main/java/dev/doctor4t/wathe/api/event/GameEvents.java`：包括结算快照读取前与停局/大厅重置前的收尾时序。
- `wathe/src/main/java/dev/doctor4t/wathe/cca/PlayerLifeStateComponent.java`：特殊存活授权、验尸死亡与本局正式死亡标记。
- `wathe/src/main/java/dev/doctor4t/wathe/api/movement/PlayerMovementApi.java`
- `wathe/src/main/java/dev/doctor4t/wathe/api/client/tooltip/ItemTooltipApi.java`
- `wathe/README_ITEM_TOOLTIP_API.md`
- `wathe/src/main/java/dev/doctor4t/wathe/command/SetMoodCommand.java`
- `wathe/src/main/java/dev/doctor4t/wathe/command/MoodStaminaPenaltyCommand.java`
- `wathe/src/main/java/dev/doctor4t/wathe/mixin/PlayerEntityMixin.java`
- `wathe/src/main/java/dev/doctor4t/wathe/mixin/LivingEntityMixin.java`
- `harpymodloader/src/main/java/org/agmas/harpymodloader/Harpymodloader.java`
- `harpymodloader/src/main/java/org/agmas/harpymodloader/modded_murder/ModdedMurderGameMode.java`

当前 Wathe 已经支持显式阵营注册：

- `WatheRoles.registerCivilianRole(role)`
- `WatheRoles.registerVigilanteRole(role)`
- `WatheRoles.registerKillerRole(role)`
- `WatheRoles.registerNeutralRole(role)`

新增职业优先用显式阵营注册，不要只依赖 `isInnocent/canUseKiller` 推断。Harpy 的扩展分配按 `role.getFaction()` 划分平民、义警、杀手、中立池；`Harpymodloader.setRoleMaximum(role/id, max)` 控制最大生成数。

### NoellesRoles 入口与注册拆分

- `src/main/java/org/agmas/noellesroles/Noellesroles.java`：Fabric 主入口，只调用 `NoellesRolesBootstrap.init()`；不要再把职业、事件、packet、经济、回放等注册塞回这里。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesBootstrap.java`：总启动编排器，负责维护初始化顺序。
- `src/main/java/org/agmas/noellesroles/registry/NoellesRolesCore.java`：`MOD_ID`、日志器和 `Identifier` 工具方法。
- `src/main/java/org/agmas/noellesroles/registry/NoellesRoleIds.java`：职业和词条的稳定 id。
- `src/main/java/org/agmas/noellesroles/registry/NoellesRoleRegistry.java`：Wathe `Role` 实例和显式阵营注册。
- `src/main/java/org/agmas/noellesroles/registry/NoellesModifierRegistry.java`：Harpy 词条注册。
- `src/main/java/org/agmas/noellesroles/registry/NoellesNeutralRoleCategories.java`：把 NoellesRoles 的杀手中立、普通中立、独立中立职业注册到 Harpy 公共分类 API；不再维护本地可变分组集合。
- `src/main/java/org/agmas/noellesroles/registry/NoellesDeathReasons.java`：专属死亡原因 id。
- `src/main/java/org/agmas/noellesroles/registry/NoellesEventIds.java`：回放事件、托盘/床效果和护盾来源 id。
- `src/main/java/org/agmas/noellesroles/registry/NoellesFramingShopEntries.java`：伪装商店共享条目。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesPayloadTypes.java`：payload codec 注册。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesPacketReceivers.java`：服务端 packet receiver 注册和能力分发。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesEventBootstrap.java`：事件监听、server tick、回合清理、Harpy 禁用职业配置同步。
- `src/main/java/org/agmas/noellesroles/combat/NoellesRolesCombatBootstrap.java`：Wathe 枪械、匕首与手雷 API 接入总引导，只调用各职业/词条/物品自己的 handler。
- `src/main/java/org/agmas/noellesroles/pickup/NoellesItemPickupHandlers.java`：Wathe `ItemPickupApi` 的掉落物拾取聚合注册器，只调用各职业/词条自己的拾取 handler。
- `src/main/java/org/agmas/noellesroles/death/NoellesRolesDeathBootstrap.java`：`AllowPlayerDeath` 保护链和 Wathe `DeathApi` 分阶段击杀流程接入总引导。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesMovementBootstrap.java`：体力与移动速度修正总引导。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesMoodTypeBootstrap.java`：有效心情类型转换聚合入口，魔法少女与后续职业规则按职业/词条拆 handler。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesMoodReductionBootstrap.java`：心情扣减规则聚合入口，只调用各职业或词条的 handler。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesRoundEndBootstrap.java`：结算阵营迁移聚合入口，当前为空，具体规则按职业/词条拆 handler。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesEconomyBootstrap.java`：金币 HUD、任务收入、被动收入和经济词条接入。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesReplayBootstrap.java`：回放 formatter 注册。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesPsychoBootstrap.java`：疯魔 API 接入分发器，只调用各职业自己的 `*PsychoHandler.init()`。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesMoodTaskBootstrap.java`：Wathe 心情任务 API 接入分发器，只调用各职业 / 词条自己的 `*MoodTaskHandler.init()`。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesBlackoutBootstrap.java`：Wathe 停电 API 接入分发器，只放分组规则和各职业 `*BlackoutHandler.init()` 调用。
- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRoleLimitsBootstrap.java`：Harpy 静态角色上限初始化；人数相关动态上限在 `NoellesRolesEventBootstrap`。
- `src/main/java/org/agmas/noellesroles/roles/hacker/HackerRoleAssignmentRules.java`：Harpy 职业分配 API 接入，阻止 Hacker / Mimic 同局随机生成。
- `src/main/java/org/agmas/noellesroles/roles/initiate/InitiateRoleAssignmentRules.java`：Harpy 阶段回调接入，补齐第二名初学者。
- `src/main/java/org/agmas/noellesroles/modifiers/lovers/LoversModifierAssignmentRules.java`：Harpy 词条公告前回调接入，消费强制恋人配对。
- `src/main/java/org/agmas/noellesroles/modifiers/dual_personality/DualPersonalityModifierAssignmentRules.java`：Harpy 词条分配生命周期接入，刷新双重人格上限并消费强制配对。
- `src/main/java/org/agmas/noellesroles/NoellesRolesComponents.java`
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperWorldComponent.java`：时停者世界级快照历史、回溯播放游标、保护名单。
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperRiftHandler.java`：时间狭缝入口、动态失效检测、以及排除狭缝玩家后的胜利收束判断。
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperSnapshots.java`：时停者回溯的玩家 / 世界组件快照白名单和恢复逻辑；新增运行态组件后必须检查这里。
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperWorldStateSnapshot.java`：时停者回溯覆盖的门、火等可控世界状态。
- `src/main/java/org/agmas/noellesroles/roles/medium/MediumManager.java`：灵媒申请、过渡、身体接管、掉线/死亡/停局收尾的服务端状态机。
- `src/main/java/org/agmas/noellesroles/roles/medium/MediumBody.java`：灵媒身体库存、心情、毒、体力、物品冷却、完整镇静和受安抚剩余时间的快照和转移。
- `src/main/java/org/agmas/noellesroles/roles/medium/MediumRules.java`：原身份权限暂停、Wathe 临时参与规则、任务过滤和代理死亡接入。
- `src/main/java/org/agmas/noellesroles/roles/medium/MediumRewind.java`：灵媒会话的 TimekeeperSnapshotParticipant / RewindListener，保证双方作为同一历史状态恢复；快照 participant id 和 listener id 必须不同，因为 Wathe 对所有扩展回溯注册共用一个唯一 ID 空间。
- `src/main/java/org/agmas/noellesroles/roles/medium/MediumReplay.java`：灵媒申请、接受、接管和解除事件的回放格式化注册。
- `src/main/java/org/agmas/noellesroles/roles/medium/MediumConstants.java`：灵媒冷却、过渡、HUD 和传输限制；新增玩法数值需附中文常量注释。
- `src/client/java/org/agmas/noellesroles/client/roles/medium/MediumClient.java`：灵媒阶段、参赛名单和接管外观的客户端缓存与输入规则。
- `src/client/java/org/agmas/noellesroles/client/roles/medium/MediumStatusHud.java`、`src/client/java/org/agmas/noellesroles/client/ui/roles/medium/MediumInventoryButtons.java`：灵媒状态 HUD 与背包头像选择。
- `src/main/java/org/agmas/noellesroles/ModItems.java`
- `src/main/java/org/agmas/noellesroles/NoellesRolesShops.java`
- `src/main/java/org/agmas/noellesroles/shop/NoellesRolesShopBootstrap.java`
- `src/main/java/org/agmas/noellesroles/roleassign/NoellesRolesRoleAssignedBootstrap.java`
- `src/main/java/org/agmas/noellesroles/record/NoellesRolesReplayFormatters.java`
- `src/client/java/org/agmas/noellesroles/client/NoellesrolesClient.java`：Fabric 客户端主入口，只负责调用客户端职责 bootstrap，不保存职业状态，也不直接承载物品、网络、tick 或渲染注册细节。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientRoleBootstrap.java`：职业 / 词条客户端 HUD、雾效和客户端按键初始化聚合入口。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientItemBootstrap.java`：物品颜色、Tooltip、动态 Tooltip 和模型谓词注册入口。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientTickBootstrap.java`：客户端每 tick 调度入口，只调用各职业和机制自己的 tick provider。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientNetworkingBootstrap.java`：客户端 S2C receiver 注册入口。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientResetHandler.java`：JOIN / DISCONNECT 客户端临时状态清理入口。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientEntityRendererBootstrap.java`：实体渲染器注册入口。
- `src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientParticleBootstrap.java`：客户端粒子工厂、床粒子和托盘粒子注册入口。
- `src/client/java/org/agmas/noellesroles/client/bed/NoellesRolesBedParticles.java`：床粒子聚合入口，只调用各职业的床粒子 handler。
- `src/client/java/org/agmas/noellesroles/client/input/NoellesClientKeybindings.java`：公共能力键注册和读取 API；外部扩展不得再访问 `NoellesrolesClient.abilityBind`。
- `src/client/java/org/agmas/noellesroles/client/input/NoellesAbilityInputHandler.java`：公共 G 能力键分发器；具体目标解析放到对应职业包。
- `src/client/java/org/agmas/noellesroles/client/input/NoellesClientPreAttackHandlers.java`：狙击枪、怀表的客户端左键预攻击接管入口；扩展手雷由 Wathe `GrenadeApi` 统一处理。
- `src/client/java/org/agmas/noellesroles/client/input/NoellesClientInputBootstrap.java`：Wathe `ClientInputApi` 聚合入口，只调用各职业/词条自己的 `*InputRules.register()`。
- `src/main/java/org/agmas/noellesroles/reset/NoellesRolesResetBootstrap.java`：玩家与世界回合清理聚合入口，只调用各职业 `*ResetHandler.init()` 和词条回合清理 handler。
- `src/client/java/org/agmas/noellesroles/client/appearance/NoellesAppearanceClientState.java`：本地原始皮肤缓存；该缓存是纯客户端显示状态，不加入时停快照。
- `src/client/java/org/agmas/noellesroles/client/appearance/roles/insane_observer/InsaneObserverClientState.java`：疯狂观察者随机伪装映射和刷新计时；属于纯客户端缓存，不加入时停快照。
- `src/client/java/org/agmas/noellesroles/client/roles/<role>/*AbilityInputHandler.java`：职业能力键的目标解析、按下边沿和职业专属输入状态。
- `src/client/java/org/agmas/noellesroles/client/roles/<role>/*FogHandler.java`：按职业拆分的客户端雾效 provider，例如杰森的 `JasonAbilityFogHandler`。
- `src/client/java/org/agmas/noellesroles/client/hud/NoellesHudHandlers.java`：通用屏幕 HUD 总注册入口，只调用各职业自己的 `register()`。
- `src/client/java/org/agmas/noellesroles/client/hud/NoellesHudSupport.java`：Wathe `HudOverlayApi` 的存活职业过滤、右下角文字和玩家名兜底辅助。
- `src/client/java/org/agmas/noellesroles/client/movement/NoellesClientMovementBootstrap.java`：客户端移动表现总注册入口。
- `src/client/java/org/agmas/noellesroles/client/roles/<role>/*StatusHud.java`：各职业自己的普通屏幕 HUD provider。
- `src/client/java/org/agmas/noellesroles/client/hud/modifiers/<modifier>/*Hud.java`：各词条自己的固定屏幕 HUD provider。
- `src/client/java/org/agmas/noellesroles/client/inventory/NoellesInventoryButtons.java`：背包按钮总注册入口，只调用各职业自己的 `register()`。
- `src/client/java/org/agmas/noellesroles/client/inventory/NoellesInventoryButtonSupport.java`：背包按钮的 Wathe API 接入、分页、在线玩家和头像列表共享工具。
- `src/client/java/org/agmas/noellesroles/client/ui/roles/<role>/*InventoryButtons.java`：各职业自己的背包按钮 provider。
- `src/client/java/org/agmas/noellesroles/client/ui/modifiers/<modifier>/*InventoryButtons.java`：词条自己的背包按钮 provider。
- `src/main/owned-resources/roles/<role>/`：职业专属的模型、纹理、HUD、皮肤、声音、粒子和着色器资源根。
- `src/main/owned-resources/modifiers/<modifier>/`：词条专属资源根。
- `src/main/owned-resources/shared/<system>/`：真正的跨职业共享机制资源根，例如 `shared/framing`。
- `resource-sources/`：不进入 jar 的 `.bbmodel`、编辑用音频和已无运行时引用但需要保留的历史资源。
- `src/main/resources/fabric.mod.json`
- `src/main/resources/noellesroles.mixins.json`
- `src/client/resources/noellesroles.client.mixins.json`
- `src/main/resources/assets/noellesroles/lang/zh_cn.json`
- `src/main/resources/assets/noellesroles/lang/en_us.json`

### 客户端入口与职责拆分

客户端入口已经完成职责拆分。`NoellesrolesClient` 只做初始化编排，后续新增客户端功能必须先判断归属，再放入对应包：

- 职业状态、能力输入、音乐、相机和职业专属效果：`client/roles/<role>/`。
- 词条客户端状态和 UI：`client/modifiers/<modifier>/` 或 `client/hud/modifiers/<modifier>/`。
- 通用按键、左键预攻击、能力键分发：`client/input/`。
- 物品颜色、Tooltip、模型谓词和物品输入：`client/items/`，注册清单由 `NoellesClientItemBootstrap` 编排。
- 客户端 tick、网络包、连接清理、粒子、实体渲染和疯魔背景音：`client/bootstrap/` 下对应的职责类；床粒子由 `client/bed/` 聚合，具体 provider 按职业放入 `client/roles/<role>/`。
- 皮肤、伪装和疯狂观察者随机映射缓存：`client/appearance/`，不得重新放回 `NoellesrolesClient`。

职责 bootstrap 只负责注册顺序或调度，具体职业判定、目标解析、状态机和清理逻辑必须留在职业 / 词条自己的类里。外部扩展如果需要读取公共能力键，应使用：

```java
NoellesClientKeybindings.getAbilityBind()
```

`NoellesrolesClient.abilityBind`、`NoellesrolesClient.targetBody`、`NoellesrolesClient.LOCAL_PLAYER_ORIGINAL_SKIN_TEXTURES` 和 `NoellesrolesClient.SHUFFLED_PLAYER_ENTRIES_CACHE` 已移除，不能作为跨模组 API 继续使用。修改 NoellesRoles 客户端 API 后，必须重新构建 NoellesRoles，并将最新非 sources jar 复制到依赖扩展的 `libs` 后再编译扩展。

### 资源所有权与目录拆分

NoellesRoles 的职业 / 词条运行时资源在源码中按所有者拆分，不得重新堆回 `src/main/resources/assets/noellesroles/models/item`、`textures/item`、`textures/gui/sprites/hud`、`sounds` 等公共目录。

- 职业资源放 `src/main/owned-resources/roles/<role_id>/`，词条资源放 `src/main/owned-resources/modifiers/<modifier_id>/`。所有者目录内从 `assets/...` 或 `data/...` 开始保留完整 Minecraft 资源结构。
- 归属按资源的“主要设计职业”判定。其它职业能偷取、复制、回放或临时获得该物品，不会改变它的资源所有者。
- 只有资源本身就是多职业共同机制时才放 `shared/<system_id>`；不得因为不确定归属就全部放入 `shared/common`。
- `build.gradle` 会把每个 `<scope>/<owner>` 目录注册为独立资源根，所以最终 jar 中仍使用原有 `assets/noellesroles/...` 路径。不要为了整理目录修改物品 id、声音事件 id、粒子 id 或职业 id。
- 构建已设置 `DuplicatesStrategy.FAIL`。如果两个所有者输出同一资源路径，应先确定唯一所有者或提取到 `shared`，不要放宽重复策略。
- `lang/*.json`、`sounds.json`、`icon.png`、`assets/minecraft/font/default.json`、`data` 标签以及 Fabric / Mixin 清单属于全局入口，继续留在 `src/main/resources`。
- `.png.mcmeta` 必须和 PNG 同目录迁移。声音事件 id 与 `sounds.json` 里的 OGG 路径是两个层级，迁移后必须同时校验，不能只看 Java `SoundEvent`。
- `.bbmodel`、中间音频、原始美术文件和已无引用的历史资源放 `resource-sources/`。该目录不是资源根，不会进入 jar。
- 资源迁移或新增完成后，至少要验证 JSON 可解析、模型 parent / override / texture 引用、`sounds.json` OGG 路径、粒子纹理、字体图片、着色器文件以及最终 jar 条目。

### 当前仓库里的优先参考职业

- 服务员：`roles/waiter`，参考任务交互、托盘效果、被动透视、静态商店、回放。
- 追忆者：`roles/rememberer`，参考右键交互、冷却组件、成书、狙击枪、HUD、准星、心情 HUD。
- 风灵师：`roles/winder`，参考背包选人界面、能力键、标记、HUD、商店。
- 接线员：`roles/operator`，参考双人选择、语音/聊天桥接、持续状态、回放。
- 魔术师：`roles/magician`，参考复杂状态机、播放实体、动作记录、强制清理、回放。
- 时停者：`roles/timekeeper`，参考新货币、物品多状态、商店保护、全局快照、时间回溯、时间狭缝、语音/聊天隔离；新增 CCA 运行态组件时重点参考 `TimekeeperSnapshots`，新增独立胜利或阻拦普通结算的规则时重点检查 `TimekeeperRiftHandler`。
- 灵媒：`roles/medium`，参考 Wathe `PlayerParticipationApi` 的有效身份与单一胜负席位、`DeathContext.markProxyDeath()` 代理死亡、结算/停局收尾和成对时间回溯；附身期间的身体状态由管理器与 `MediumRewind` participant 一起处理。

### Wathe 公共 API 优先于新 mixin

能用公开 API 时优先用 API，少写对内部类的 mixin：

- 商店：`ShopApi.registerRoleShop`、`ShopApi.registerShopModifier`
- 金币 HUD / 被动收入：`EconomyApi`
- 心情任务注册、指定发放、发放前拦截、完成拦截：`MoodTaskApi`
- 心情任务点透视：`MoodTaskPointApi`
- 任务收入和任务完成后效果：`TaskCompletionApi`
- 回放：`GameRecordManager` + `ReplayRegistry`
- 本能透视：`InstinctApi`
- 心情 HUD：`MoodHudApi`，逐帧样式和图集定位见 [心情 HUD 与动画资源](#心情-hud-与动画资源)。
- 通用屏幕 HUD：`HudOverlayApi`、`HudOverlayContext`、`HudOverlayLayer`、`HudOverlayLayout`
- 客户端最终雾效 / Iris 兼容：`FogOverrideApi`
- 准心图标 / 准心下方小进度条：`CrosshairHudApi`
- 准心名字 / 实体名牌 / 准心额外 HUD：`RoleNameHudApi`
- 尸体死因/身份/阵营/凶手快照与动态附加行：`PlayerBodyInfoApi`、`PlayerBodyHudApi`
- 玩家 / 尸体隐藏、不可选中、不可交互和不可攻击：`TargetVisibilityApi`
- 手持物品隐藏：`HeldItemInvisibilityApi`。像教授试剂这样不绑职业且要使用 Wathe 手持提示的物品，用 `registerHiddenItem(item)`。
- 低心情幻觉手持物：`PsychosisItemApi`；当前由 `client/mood/NoellesPsychosisHandlers` 预留空注册入口，后续职业/词条按 provider 与 priority 接入。
- 疯魔模式：`PsychoModeApi`、`PsychoModeProfile`、`PsychoShieldContext`、`PsychoShieldResult`，客户端皮肤/音乐用 `PsychoModeClientApi`
- 疯魔加时、增加护盾、最低冷却与临时暂停：使用 Wathe `PsychoModeApi.addRemainingTicks`、`addArmourLayers`、`ensureMinimumCooldown`、`pause/resume` 和 `PsychoModeState`；有独立购买图标的 profile 必须登记 `cooldownItem`。完整说明见 Wathe `README_PSYCHO_MODE_API.md`。
- 停电机制：`BlackoutApi`、`BlackoutDuration`、`BlackoutEffectResult`；恢复供电、改停电时长、分配停电夜视/失明都走这里，不要 mixin `WorldBlackoutComponent` ticks。
- 门组事务：`DoorApi`、`DoorApi.RepairMode`、`DoorApi.OperationResult`；撬门、锁门和修门必须整组提交，不要直接组合门实体 setter。完整说明见 Wathe `README_DOOR_API.md`。
- 玩家物理碰撞：`PlayerCollisionApi`、`PlayerCollisionMode`；硬阻挡、原版推挤可穿过、完全无碰撞无推挤都走这里，不要再 mixin `Entity#collidesWith`、`EntityView#getEntityCollisions` 或推挤方法。
- 客户端输入与最终动作：`ClientInputApi`；KeyBinding、键盘、鼠标、滚轮、攻击、使用、选取方块和挖掘都走这里，不要再 mixin 原版输入类或 `MinecraftClient` 动作方法。
- 玩家体力：`PlayerStaminaApi`、`PlayerStaminaComponent`
- 玩家移动速度：`PlayerMovementApi`
- 枪击、目标覆写、左轮反火、枪械冷却：`GunShotApi`、`GunShotContext`、`GunTargetContext`、`RevolverPenaltyContext`
- 匕首目标与服务端命中：`KnifeAttackApi`、`KnifeTargetContext`、`KnifeStabContext`
- 匕首蓄力和命中音效使用 Wathe 的 `KnifeAttackApi.registerSoundRule(...)`。静语者的接入放在 `roles/muzzler/MuzzlerKnifeSoundHandler`，由 `NoellesRolesCombatBootstrap` 注册。`PREPARE` 两端查询，`STAB` 服务端查询。静音只省去播放，扩展的代理刺击默认反馈也需查询该 API。
- 静语文字走 `MuzzlerCommunicationHandler` 定向转给非存活观察者。使用 Wathe 的 `DebugIdentityCommunication.tryBroadcast(...)` 保留调试显示名，需向有资格的收件人发原签名消息时沿用原版过滤。
- 匕首冷却：`KnifeCooldownApi`、`KnifeCooldownContext`
- 自定义球棒：`BatAttackApi.registerBat(...)`，由 Wathe 统一处理资格、蓄力、命中、准心与声音。扩展逻辑放职业的 `*BatHandler`，由 `NoellesRolesCombatBootstrap` 注册。
- 扩展手雷模式与爆炸：`GrenadeApi`、`GrenadeExplosionContext`、`GrenadeExplosionResult`
- 普通掉落物拾取：`ItemPickupApi`、`ItemPickupContext`、`ItemPickupResult`
- 客户端武器目标选择：`WeaponTargetingApi`
- 击杀/死亡分阶段流程、默认击杀奖励、尸体生成回调：`DeathApi`、`DeathContext`、`BodySpawnContext`
- 背包按钮：`InventoryButtonApi`、`InventoryScreenType`、`InventoryButtonContext`、`InventoryPageState`、`InventoryPageSwitchWidget`
- 胜利规则：`VictoryApi`
- 尸体外观：`BodyAppearanceApi`
- 托盘/床效果：`TrayEffectRegistry`、`BedEffectRegistry`
- 死亡保护链：`AllowPlayerDeath`，Noelles 侧还要看 `NoellesRolesDeathBootstrap` 和 `CommonForcedDeathHandler`

Harpy 分配规则也优先走公开 API，不要再 mixin `ModdedMurderGameMode#findAndAssignPlayers` 或 `assignModifiers`：

- 职业互斥 / 单向排斥：`RoleAssignmentApi.registerMutualExclusion(...)`、`registerOneWayExclusion(...)`。
- 职业绑定生成或阶段补位：`registerBeforePhaseHandler(...)`、`registerAfterPhaseHandler(...)`，补最终职业用 `RoleAssignmentPhaseContext.assignRole(...)`。
- 词条与职业绑定 / 排斥：`ModifierAssignmentApi.registerModifierRequiresRole(...)`、`registerModifierExcludesRole(...)`。
- 同玩家词条互斥：`registerModifierMutualExclusion(...)`、`registerModifierOneWayExclusion(...)`。
- 强制恋人、强制双重人格、动态词条上限：用 `registerBeforeAssignmentHandler(...)` / `registerBeforeAnnouncementHandler(...)` / `registerAfterAssignmentHandler(...)` 替代词条分配 mixin。

NoellesRoles 接入格式必须按职业或词条拆文件：`roles/<role>/<RoleName>RoleAssignmentRules`、`modifiers/<modifier>/<ModifierName>ModifierAssignmentRules`，再由 `NoellesRolesBootstrap.init()` 调用。不要把多个职业/词条的 Harpy 规则塞进一个公共大类。

### 门组 API 接入

- Wathe 双门由两个独立方块实体组成，但扩展必须通过 `DoorApi` 作为一个门组处理。禁止分别写 `setBlasted`、`setJammed`、`setCloseCountdown`，也禁止对两侧逐个 `toggle()`。
- 撬门统一调用 `DoorApi.pryOpen(...)`，最终状态必须是整组打开且永久损坏。彩虹斧和迈尔斯撞门已经接入该入口。
- 临时锁门调用 `DoorApi.jamClosed(...)`，它会强制关闭整组并统一刷新锁定时间；永久撬开状态优先，不能被临时锁门覆盖。
- NoellesRoles 工具箱和巫妖修复使用 `DoorApi.repair(..., RepairMode.CLOSE)`，修复后整组关闭。kinssaba 扳手有意使用 `OPEN_THEN_AUTOCLOSE`，修复后整组打开并恢复 Wathe 默认自动关门倒计时，不要把这两类表现合并。
- 巫妖范围扫描仍可按门扇计入 HUD/回放，但执行前必须用 `DoorApi.getGroupMembers(...)` 去重；同一双门组不能在一次技能中先修复又锁上。
- 客户端只返回交互反馈，门状态、冷却、音效和回放在服务端结算。完整说明和回归清单见 Wathe `README_DOOR_API.md`。

### 玩家体力与移动接入

Wathe 已经公开了玩家体力和移动速度。NoellesRoles 侧如果要改这些数值，优先走公开 API，不要再 shadow `forwardSpeed` / `sidewaysSpeed`，也不要再把逻辑塞进 `travel()`、`jump()` 或 `getMovementSpeed()` 的大 mixin。

- 体力读写用 `PlayerStaminaApi` / `PlayerStaminaComponent`；如果要清空、回满、增减体力或调整上限，统一从这里走。
- 有限体力免消耗使用 `PlayerStaminaApi.registerConsumptionRule(...)` 返回 `PASS/CONSUME/SKIP`；正常能力成本用 `consumeStamina(..., CUSTOM)`，强制惩罚才用不受规则影响的 `drainStamina/clearStamina/setStamina`。免消耗不等于无限上限，也不解除低心情禁跑或 0 体力移动限制。
- 速度叠加用 `PlayerMovementApi.registerSpeedModifier(...)`；它支持 `ADD`、`MULTIPLY`、`OVERRIDE` 和 `PASS`，适合职业 / 词条按优先级叠加加速和减速。
- 原版固定 `0.2` 的疾跑起跳水平冲量由 Wathe `PlayerMovementApi.resolveExtraSprintJumpSpeed(...)` 和 `/wathe:extrajumpspeed` 统一管理，默认 `0.0`；NoellesRoles 不要为普通跑跳加成新增 `LivingEntity#jump()` mixin。原版该冲量不乘速度/缓慢药水倍率。
- 中等和低落心情体力惩罚默认都关闭，开关在 `GameWorldComponent`，测试指令是 `/wathe:setMood` 和 `/wathe:moodStaminaPenalty`。
- 低落惩罚开启时，`mood <= DEPRESSIVE_MOOD_THRESHOLD` 会禁跑，体力归零后不能自主水平移动和跳跃，但外力位移仍保留。
- 中等惩罚开启时，`mood < MID_MOOD_THRESHOLD` 只在疾跑时扣体力；如果只开中等惩罚，低落心情也沿用中等规则。
- 如果某个职业 / 词条真的需要特殊移动分支，就按职业或词条拆到 `roles/<role>/<RoleName>MovementHandler` 或 `modifiers/<modifier>/*MovementHandler`，再由 `NoellesRolesMovementBootstrap` 聚合注册。
- 纯消耗规则可命名 `*StaminaHandler` 并继续由 MovementBootstrap 聚合。厨师疯魔只允许 `CookStaminaHandler` 跳过消耗，启动时回满一次；禁止恢复巨大体力上限、每 tick fill 或在 CookPlayerComponent 保存上限备份。

### 真实心情扣减保护

- 用 `PlayerMoodReductionApi.registerRule(id, priority, rule)` 注册保护规则。将生效条件放在各职业或词条的 handler，由 `NoellesRolesMoodReductionBootstrap` 在通用初始化调用。
- 自然掉心情两端共用规则。猎魔人的 `DemonHunterMoodProtectionHandler` 直接读取同步的猎魔时刻状态，结束时自动恢复普通扣减规则。
- 厨师疯魔、镇静试剂、天使安抚只跳过 `TASK_DRAIN`，不清零职业掉速，也不另写 Wathe 保护倒计时。镇静仅向本人及有权读取该玩家心情的观察者同步计时，不同步施加者。
- 灵媒交接时转移整份镇静状态（自然衰减、左轮冷却、过量判定）与安抚剩余时间；镜像不复制这些效果，回溯仍走已有的玩家组件和会话快照。
- 已经判定成立的枪械误伤使用 `setMoodWithCause(..., GUN_FRIENDLY_FIRE_PENALTY)`，与 Wathe 管理员调试指令一样可穿透保护。普通技能直接扣减继续调用 `setMood(float)`。

### 动态心情类型与结算阵营

- 玩家当前心情类型读取 `PlayerMoodTypeApi.resolveMoodType(player)`，不要用 `role.getMoodType()` 判断运行时状态，也不要改共享 Role。
- resolver 在两端执行，只能读取已同步职业、Harpy 词条或 CCA 状态；不得依赖服务端 Map，不得在 resolver 内发任务、写组件、发包或调用会再次解析类型的 `getMood/isLowerThanMid`。FAKE 会归一心情为 1，再转 REAL 从满值开始；现有任务保留。HUD 用 `MoodHudContext.effectiveMoodType()`。
- 具体心情转换放 `roles/<role>/*MoodTypeHandler` 或 `modifiers/<modifier>/*MoodTypeHandler`，由 `NoellesRolesMoodTypeBootstrap` 聚合。魔法少女在绝境逢生期间通过同步职业组件改为假心情。
- 结算栏目迁移放 `roles/<role>/*RoundEndHandler` 或 `modifiers/<modifier>/*RoundEndHandler`，由 `NoellesRolesRoundEndBootstrap` 聚合。`RoundEndFactionApi` 在服务端快照阶段执行，保留真实职业名/颜色/死亡状态，不新增结算渲染 mixin。
- 迁移同时改变普通阵营 didWin、音效与回放 is_winner；不改变局内职业阵营、杀手功能、商店、分配池或结束条件。CustomVictory/额外赢家优先。词条规则不能要求玩家仍存活，确保死亡成员仍迁移。
- 新增真实转换状态时检查 Harpy 词条同步、回合清理、死亡时序和时停者快照；如果只读取已有同步词条，无需再建一份玩家 CCA 或静态 UUID 缓存。

### 疯魔 API 接入

NoellesRoles 里的疯魔相关改动必须按职业拆分，不要把所有规则塞到一个公共大类：

- 聚合入口只放 `bootstrap/NoellesRolesPsychoBootstrap.java`，它只负责调用 `roles/<role>/<RoleName>PsychoHandler.init()`。
- 新职业需要自己的疯魔形态时，在对应 `roles/<role>/` 包里注册 `PsychoModeProfile`；持续时间、护盾层数、授予物品、锁栏物品、球棒/近战命中声音、护盾声音、背景音乐、皮肤、结束回放名称和护盾回放名称都写进 profile。
- 服务端启动疯魔用 `PsychoModeApi.start(player, profileId)`，提前结束或回合清理用 `PsychoModeApi.stop(player, recordReplay)`；不要直接写 `PlayerPsychoComponent#psychoTicks`、`armour` 或手动增减 `psychosActive`。
- 增加疯魔剩余时间必须用 `PsychoModeApi.addRemainingTicks`，动态增加疯魔护盾必须用 `PsychoModeApi.addArmourLayers`；两个入口都会校验当前 profile 并同步组件。高优先级特殊时刻暂时让位时使用 `pause/resume`；暂停不是结束，不应记录结束回放或清理该轮职业历史。
- 跨职业强制疯魔冷却使用 profile 的 `cooldownItem` 配合 `ensureMinimumCooldown`，已有更长冷却不得缩短。修改 Wathe 疯魔 API 后先构建 Wathe、复制非 sources jar 到本工程 `libs`，再编译 NoellesRoles。
- 需要清理全部疯魔类型的购买图标冷却时使用 `PsychoModeApi.clearRegisteredProfileCooldowns(player)`；该入口会遍历所有已注册 profile 的 `cooldownItem`，不得只清 `WatheItems.PSYCHO_MODE`，也不得在 NoellesRoles 中硬编码其它扩展图标。
- 判断状态用 `PsychoModeApi.isActive(...)`、`getRemainingTicks(...)`、`getArmour(...)`；只有 `TimekeeperSnapshots` 这种组件快照白名单才应直接引用 Wathe 的 CCA key。
- 疯魔护盾的穿透/强制抵挡用 `PsychoModeApi.registerShieldRule(...)`，不要再 mixin `PlayerPsychoComponent#getArmour()`。
- 静音或自定义音乐用 profile 的 `hitSound(null)`、`backgroundSound(sound, false/true)`；客户端新增音乐时再调用 `PsychoModeClientApi.registerBackgroundAmbience(...)`。
- 普通疯魔由 `NoellesClientPsychoBootstrap` 统一登记。只有需要独立让位条件的循环音才参照 `FriskClient.registerMusic`，使用 `dev.doctor4t.wathe.api.client.sound.BackgroundAmbienceApi.register(sound, condition, fadeTicks)`。条件只读当前世界同步状态，显式检查优先曲与活跃 profile。同曲不要走两个入口，也不要直接构造 Ratatouille 的 `BackgroundAmbience`。
- 首次进世界短促叠音的已知原因是 Ratatouille 1.4.3 在实例为空时跳过条件。先核对编译用 `libs` 和副本的 Wathe 非 sources JAR 哈希。每组冷启动用新 JVM，在进世界前监听声音 ID，验证加载及前 100 个可操作 tick 内没有不符合条件的请求。再测激活、多人同曲、Wizard / Exploiter 压制和亡命对 Frisk 的让位。不要以全局静音或削减职业音量掩盖误播。
- 疯魔皮肤采用“profile 默认皮肤 + 客户端 visual provider 按优先级覆盖”。职业需要特殊皮肤时，先在 profile 给默认值；临时状态覆盖再放客户端 provider。
- 疯魔 Mood 显示采用 Wathe `MoodHudApi.registerPsychoStyle(...)`。职业要自定义完整/破损图标、跑马文本、文本颜色或倒计时条颜色时返回自己的 `PsychoMoodHudStyle`；Wathe 会按当前护盾是否大于 0 切换 body / hitBody，0 护盾 profile 从启动开始就应显示破损态。颜色 provider 可返回 `0xRRGGBB` 或 `0xAARRGGBB`。
- 已被 Wathe API 覆盖的 mixin 不要重新加回：Jester 触发疯魔、BountyHunter 锁槽/防丢弃、Muzzler 静音、Rememberer 狙击穿盾都应走各职业 handler。
- 标记球棒由 `VecnaMarkBatHandler` 注册 Wathe `BatAttackApi`。颠倒疯魔 profile 只负责授予、锁定和回收该球棒。新增同类武器继续走该接口，避免重新包装 `PlayerEntity#attack`。
- 维克那被确认死亡或通过 `GameEvents.ON_ASSIGNED_ROLE_CHANGED` 离开正式职业时，只撤销该玩家施加的颠倒标记。在线目标立即同步，离线目标重连时校验对局与施加批次。死亡批次接入时停快照，转职批次沿用正式职业表的边界，主动本能生效时被动描边让位。

### 停电 API 接入

- 统一使用 Wathe `BlackoutApi`，不要再写 `WorldBlackoutComponentAccessor` 或客户端监听停电音效计时黑幕。
- `NoellesRolesBlackoutBootstrap` 当前按 Harpy `NeutralRoleCategoryApi` 注册两个分类规则：杀手中立获得停电夜视，独立中立获得停电失明。
- 工程师恢复供电调用 `BlackoutApi.restorePower(world)`；这个入口会恢复灯光、同步 Wathe 黑幕并清理 Wathe 自己发放的停电药水。
- 后续具体职业或词条需要特殊停电规则时，按 `roles/<role>/<RoleName>BlackoutHandler` 或 `modifiers/<modifier>/*BlackoutHandler` 拆文件，再由 bootstrap 调用 `init()`。
- 时停者快照恢复 `wathe:blackout` 世界组件即可；Wathe 组件 NBT 已包含 ticks、总时长、恢复事件标记、黑幕不透明度和药水开关，不要再额外 accessor 私有字段。

### 特殊时刻与亡命时刻让位

后续新增或修改特殊时刻、最终阶段或全场事件时，只要涉及全场音乐、阶段物品、冷却、移动属性、护盾或其它持续强化，就要检查与亡命时刻和绝境逢生并发的表现。普通时刻的服务端让位顺序为 **亡命时刻 > 影子小丑第四阶段 > 执照恶棍时刻**。新增时刻按既有亡命时刻的服务端规则让位，具体需求可以另行规定。

- 向亡命时刻进行服务端让位时，负责该玩法的 handler 同步暂停该时刻新增的物品、冷却、属性和其他实际机制。
- 绝境逢生拥有最高的客户端时刻音乐优先级，各职业的服务端效果继续按自身状态运行。音乐接入、结束和结算淡出见[绝境逢生的音乐协调](#绝境逢生的音乐协调)。
- 暂停时只撤销“该特殊时刻新增”的部分，不要破坏进入时刻之前已有的职业阶段和基础机制。例如影子小丑为亡命徒让位时，只暂停第四阶段谢幕音乐、第四阶段临时补给和 4 秒左轮，不影响第三阶段誓言、本能、外观和独立胜利规则。
- 世界状态必须区分“从未进入”“正在生效”“已进入但被更高优先级时刻暂停”。不能把暂停直接写成结束，否则亡命徒死亡后无法恢复原时刻，也可能重复记录进入回放。
- 暂停后的恢复仍属于同一次特殊时刻，默认不重复记录“进入时刻”回放；只有首次进入记录开始事件，职业真正死亡或时刻真正终止时才记录结束事件。若用户要求不同回放语义，再按需求调整。
- 亡命时刻开始后应立即执行暂停，不能只依赖下一次普通 tick；存在多名调试亡命徒时，必须等最后一名活跃亡命徒结束后才能恢复低优先级时刻。
- 当前跨职业协调入口是 `roles/outlaw/OutlawMomentPriorityHandler.java`。新增需要向亡命徒让位的时刻时，在对应职业包内实现自己的 `pause/resume/reconcile`，再由该协调器只负责编排优先级；不要把各职业的具体回收逻辑塞进亡命徒管理器。
- 特殊时刻临时发放的物品必须带来源专属数据组件标记。暂停或结束时只回收带该标记的副本，并同时检查在线玩家背包和地面掉落实体；不要按物品类型宽泛删除，以免误删商店购买品、前置阶段已有物品或其它职业给予的同类物品。暂停期间玩家重新上线时也要继续执行回收兜底。
- 客户端全场音乐以同步的服务端世界状态为准。优先曲目开始时，当前播放的低优先级曲目应立即让位。优先权释放后，由各控制器按同步状态恢复仍符合播放条件的曲目。死亡、自然结束和结算的淡出时机按各时刻规则处理。
- 特殊时刻如果以“某阵营已经死亡”为触发条件，必须使用 `Role#getFaction()` / `Faction` 的显式阵营语义，不要用 `isInnocent()` 或 `canUseKiller()` 代替阵营。判断“已经死亡”时还要排除 `TimekeeperPlayerComponent#isInTimeRift()` 玩家，因为时间狭缝会让死者临时满足 `GameFunctions.isPlayerAliveAndSurvival(...)`。
- 特殊时刻的开始、暂停和恢复状态属于局内时间线时，必须进入 `TimekeeperSnapshots`；回溯完成后还要执行一次优先级 `reconcile`，确保组件、临时物品、冷却与客户端音乐和最终历史帧一致。
- 至少测试以下组合：低优先级时刻先开始后亡命徒复活、亡命徒先存在后低优先级触发条件成立、亡命徒死亡后恢复、暂停期间低优先级职业死亡、多个亡命徒依次死亡、暂停期间掉线重连、时停者回溯到时刻开始前/开始后/暂停期间。

## 新职业开发流程

1. 先把用户需求拆成字段：职业名、英文 id、阵营、职业色、欢迎公告、技能、交互方式、冷却、商店、物品、HUD/UI、回放、死亡/胜利、兼容要求、是否要求先出方案。
2. 用 `rg` 搜本仓库已有相似实现；跨项目参考时只复制思路，不直接复制映射名。`noellesroles/harpy/kinssaba` 多为 Yarn 命名，`starryexpress` 的指南书代码使用 Mojang 官方命名。
3. 判断是否需要改 Wathe 或 Harpy。只要能在 NoellesRoles 侧通过 API 或窄 mixin 解决，就优先不动 Wathe/Harpy。玩家体力和移动速度修正优先走 `PlayerStaminaApi` / `PlayerMovementApi`，不要再自己 shadow `forwardSpeed` / `sidewaysSpeed`。
4. 如果用户要求“先分析方案”，先给方案，不改文件。否则按需求直接实现。
5. 所有玩法数值除职业 RGB 以外，放到该职业 `*Constants` 类里；冷却统一用 `GameConstants.getInTicks(min, sec)` 或明确 tick 常量。这里也包括体力、速度和心情惩罚值。
6. 关键代码写详细中文注释，尤其是：为什么要这么接入 API、为什么要在服务端/客户端判断、为什么要同步组件、为什么要这样处理回合结束/玩家死亡/掉线。
7. 每个新增职业优先拆成独立包：`roles/<role_id>/` 放服务端逻辑、组件、常量、商店、能力处理；客户端对应放到 `client/roles/<role_id>/`、`client/ui/roles/<role_id>/`、`client/instinct/roles/<role_id>/` 等。普通屏幕 HUD 放到 `client/roles/<role_id>/<RoleName>StatusHud.java`；词条固定 HUD 放到 `client/hud/modifiers/<modifier>/<ModifierName>Hud.java`；背包按钮放到 `client/ui/roles/<role_id>/<RoleName>InventoryButtons.java`，不要新增 HUD / screen mixin。
8. 新增模型、纹理、HUD、皮肤、声音、粒子或着色器时，必须放入 `src/main/owned-resources/roles|modifiers|shared/<owner>/` 对应资源根，不得重新堆入公共 `src/main/resources/assets/noellesroles` 目录。美术源文件与历史备份放 `resource-sources/`，并在编译后检查最终 jar 资源路径。
9. 只要新增或改动 CCA 组件、世界组件、实体运行态、全局 Map/管理器状态，就必须评估时停者回溯：外部扩展用 `TimekeeperSnapshotApi` 注册应回滚的玩家/世界组件或 participant；不应回滚的配置/缓存/播放机械要在代码或方案里写明排除原因。
10. 只要新增或改动 `VictoryApi` 胜利规则，尤其是独立阵营胜利、共胜、或活着时返回 `KEEP_RUNNING` 阻拦普通杀手/乘客结算的职业/词条，就必须评估时间狭缝：把“排除狭缝玩家后仍真正存活且仍应阻拦结算”的条件补进 `TimekeeperRiftHandler`，避免死者处于特殊存活旁观时继续卡住胜利。
11. 只要新增或改动带全场音乐、临时物品、特殊冷却或持续强化的“特殊时刻 / 最终阶段”，必须检查是否需要向亡命徒的亡命时刻让位，并按“服务端机制暂停与回收、客户端音乐停止、状态可恢复、恢复不重复回放、时停快照收束”完整实现，不能只处理音频。
12. 只要新增或改动 Harpy 开局生成限制、同局互斥、绑定生成、词条与职业绑定/排斥，按 `*RoleAssignmentRules` / `*ModifierAssignmentRules` 拆小类并接 Harpy assignment API，不要新增分配 mixin。
13. 新增功能完成后按“注册点检查清单”逐项核对，再编译。

## 注册点检查清单

新增职业通常需要检查这些位置：

- `Noellesroles.java`：只作为 Fabric 主入口，通常不改；除非新增的是全局启动编排入口，否则不要把注册逻辑写回这里。
- `NoellesRoleIds.java`：新增职业 / 词条的稳定 `Identifier`。
- `NoellesRoleRegistry.java`：新增 `Role` 实例，并用 `WatheRoles.registerCivilianRole/registerVigilanteRole/registerKillerRole/registerNeutralRole` 显式登记阵营。
- `NoellesModifierRegistry.java`：新增或调整 Harpy 词条。
- `NoellesNeutralRoleCategories.java`：新增或调整 NoellesRoles 职业的中立细分类注册；共享查询统一使用 Harpy `NeutralRoleCategoryApi`。
- `NoellesDeathReasons.java`：新增死亡原因 id。
- `NoellesEventIds.java`：新增回放事件、托盘/床效果、护盾来源等稳定事件 id。
- `NoellesRolesBootstrap.java`：新增全局初始化器时，在这里按顺序调用。
- `NoellesRolesPayloadTypes.java`：新增自定义 payload codec。
- `NoellesRolesPacketReceivers.java`：新增服务端 packet receiver 或能力分发分支。
- `NoellesRolesEventBootstrap.java`：新增事件监听、server tick、回合结束清理、人数动态角色上限、Harpy 禁用列表同步。
- `NoellesRolesEconomyBootstrap.java`：新增金币 HUD、任务收入、被动收入或经济词条规则。
- `NoellesRolesReplayBootstrap.java`：新增回放 formatter 注册。
- `NoellesRolesPsychoBootstrap.java`：新增疯魔 profile、护盾规则、声音/皮肤规则时，在这里调用对应职业 `*PsychoHandler.init()`；具体逻辑仍留在 `roles/<role>/`。
- `NoellesPlayerCollisionHandlers.java`：新增玩家碰撞规则时，在这里调用对应职业 / 词条的 `*PlayerCollisionHandler.init()`；具体逻辑放在 `roles/<role>/` 或 `modifiers/<modifier>/`。
- `NoellesRolesCombatBootstrap.java`：新增枪械、匕首或手雷规则时，在这里调用对应职业/词条/物品 handler 的 `init()`。
- `NoellesItemPickupHandlers.java`：新增掉落物拾取规则时，在这里调用对应职业/词条 `*ItemPickupHandler.init()`；具体判定不得写进聚合类。
- `NoellesRolesDeathBootstrap.java`：新增死亡保护、反噬、击杀奖励、确认死亡后清理或尸体生成回调时，在这里按阶段接入对应 handler。
- `NoellesRolesMovementBootstrap.java`：新增体力、速度加成 / 减速 / 覆盖规则时，在这里按职业 / 词条接入对应 handler。
- `NoellesRolesMoodTypeBootstrap.java`：新增 REAL/FAKE/NONE 动态转换时，只调用各所有者的 `*MoodTypeHandler.init()`。
- `NoellesRolesRoundEndBootstrap.java`：新增结算栏目迁移时，只调用各所有者的 `*RoundEndHandler.init()`。
- `NoellesRoleLimitsBootstrap.java`：新增 Harpy 静态最大生成数。
- `roles/<role>/<RoleName>RoleAssignmentRules.java`：新增 Harpy 职业分配互斥、单向排斥、绑定生成或阶段补位规则。
- `modifiers/<modifier>/<ModifierName>ModifierAssignmentRules.java`：新增 Harpy 词条分配规则、词条与职业绑定/排斥、词条公告前强制配对或动态上限。
- `NoellesRolesComponents.java`：需要持久/同步状态时注册 CCA 组件。
- `fabric.mod.json`：新增 CCA 组件 id。
- `TimekeeperSnapshots.java`：维护内置 CCA 运行态清单；外部扩展不得直接修改内部清单，应通过 `TimekeeperSnapshotApi` 注册组件或 participant。
- `TimekeeperRiftHandler.java`：新增或改动独立胜利、共胜、`KEEP_RUNNING` 阻拦普通结算的职业/词条后，检查时间狭缝提前收束逻辑是否需要加入该规则；所有死亡敏感扫描还要排除 `isInTimeRift()`。
- `roles/kidnapper/KidnapperDeathCleanupHandler.java`：绑匪或被控制目标确认死亡后的控制关系清理。
- `roles/muzzler/MuzzlerDeathHandler.java`：玩家确认死亡后的胶带状态清理。
- `TimekeeperWorldStateSnapshot.java`：新增门、火、放置物、机关等可控世界状态时，评估是否需要纳入时停者回溯；不要做整张地图方块级回滚。
- `OutlawMomentPriorityHandler.java`：新增或修改全场音乐、最终阶段、特殊时刻时，检查它是否需要向亡命时刻让位；具体暂停、临时物品回收、冷却撤销和恢复逻辑仍放在对应职业自己的 manager/handler 中。
- `NoellesRolesRoleAssignedBootstrap.java`：职业分配后发初始物品、重置状态、设置开局冷却。
- `NoellesRolesShopBootstrap.java`：注册静态/动态职业商店，或 ShopModifier。
- `NoellesRolesShops.java`：购买特殊图标、即时能力物品、随机物品时的交付逻辑。
- `ModItems.java`：新增物品、数据组件、默认冷却。
- `NoellesrolesClient.java`：只负责调用客户端职责 bootstrap，不再直接注册客户端按键、Tooltip、model predicate、实体渲染或网络包。
- `NoellesClientKeybindings.java`：公共能力键注册；外部扩展读取能力键必须调用 `getAbilityBind()`。
- `NoellesClientItemBootstrap.java`：物品颜色、Tooltip、动态 Tooltip 和模型谓词注册。
- `NoellesClientTickBootstrap.java`：客户端每 tick provider 调度。
- `NoellesClientNetworkingBootstrap.java`：客户端网络 receiver 注册。
- `NoellesClientResetHandler.java`：JOIN / DISCONNECT 状态清理。
- `NoellesClientEntityRendererBootstrap.java`：实体渲染器注册。
- `NoellesClientParticleBootstrap.java`：粒子和托盘粒子注册。
- `NoellesClientRoleBootstrap.java`：职业 HUD、Mood HUD、Fog 和职业客户端初始化聚合。
- `client/roles/<role>/*FogHandler.java`：职业专属雾效 provider；在 `NoellesClientRoleBootstrap` 注册，不新增 WorldRenderer 雾效 mixin。
- `NoellesClientMovementBootstrap.java`：新增客户端移动提示、表现或本地状态时，在这里按职业 / 词条聚合调用。
- `NoellesHudHandlers.java`：新增普通屏幕 HUD provider 后，在这里调用该职业/词条 HUD 类的 `register()`。
- `NoellesInventoryButtons.java`：新增背包按钮 provider 后，在这里调用该职业 `*InventoryButtons.register()`。
- `NoellesInstinctHandlers.java` / `NoellesAppearanceHandlers.java` / `NoellesHeldItemVisibilityHandlers.java`：本能、外观、手持隐藏注册。
- `client/mood/NoellesPsychosisHandlers.java`：低心情幻觉手持物/手臂姿势 provider 的客户端聚合注册入口。
- `noellesroles.mixins.json` / `noellesroles.client.mixins.json`：服务端和客户端 mixin 分开注册，环境要正确。
- `zh_cn.json` / `en_us.json`：职业名、欢迎公告、物品名、tooltip、HUD、actionbar、回放、死亡原因。
- `src/main/owned-resources/roles|modifiers|shared/<owner>/assets/...`：物品模型、纹理、HUD、皮肤、声音、粒子与着色器；所有者边界和最终 jar 路径都要检查。
- `resource-sources/`：`.bbmodel`、编辑用音频与已无运行时引用的历史备份；确认不会被 Gradle 打包。
- `NoellesRolesReplayFormatters.java`：格式化器使用 `Text.translatable`，回放数据里存稳定 id/uuid/必要显示名，避免玩家掉线后显示未知。

## 角色注册规则

推荐格式：

```java
// NoellesRoleIds.java
public static final Identifier SOME_ROLE_ID = NoellesRolesCore.id("some_role");

// NoellesRoleRegistry.java
public static final Role SOME_ROLE = WatheRoles.registerCivilianRole(new Role(
        NoellesRoleIds.SOME_ROLE_ID,
        SomeRoleConstants.ROLE_COLOR,
        true,
        false,
        Role.MoodType.REAL,
        WatheRoles.CIVILIAN.getMaxSprintTime(),
        false
));
```

不要再把 `Identifier`、`Role` 或兼容导出字段加回 `Noellesroles.java`。其他扩展需要读取 NoellesRoles 职业时，应使用 `org.agmas.noellesroles.registry.NoellesRoleRegistry`；需要判断中立细分类时，应使用 Harpy `NeutralRoleCategoryApi`，不要反射 NoellesRoles 的内部注册入口。

新增中立职业时，除 `WatheRoles.registerNeutralRole(...)` 外，还必须在 `NoellesNeutralRoleCategories` 登记为杀手中立、普通中立或独立中立。杀手中立的“杀手本能显示职业色”和单向“杀手同伙”由 Harpy 公共分类能力统一提供；Hacker、Executioner、Killer Queen 这类双向识别例外仍在各自职业 handler 内注册，禁止把双向资格扩散给整个杀手中立分类。

常见阵营语义：

- 平民好人：`registerCivilianRole`，通常 `isInnocent=true`、`canUseKiller=false`、`MoodType.REAL`。
- 义警：`registerVigilanteRole`，需要替换原版义警位，不要混进普通平民池。
- 杀手：`registerKillerRole` 或旧七参构造中 `canUseKiller=true`，通常 `MoodType.FAKE`、`canSeeTime=true`。
- 中立：`registerNeutralRole`，不要让中立靠 `false,false` 被误归类后缺少结算/欢迎文本。

Harpy 会在 `refreshRoles()` 中自动给非特殊职业生成 announcement；Noelles 侧仍要补：

- `announcement.role.noellesroles.<id>`
- `announcement.goals.noellesroles.<id>`

## 组件和同步

需要跨 tick、跨客户端显示、死亡/回合重置的状态，优先建 CCA 组件：

- 玩家状态：`ComponentRegistry.getOrCreate(Identifier.of(MOD_ID, "<id>"), XxxPlayerComponent.class)`
- 世界状态：在 `registerWorldComponentFactories`
- 只给本人看的状态：`shouldSyncWith` 限制为本人。
- 所有人可见的被动透视/标记：`shouldSyncWith` 可以同步给所有人，再由客户端 handler 判断观看者身份。
- Wathe 私有玩家组件若只有少数职业需要观察，使用 `PlayerComponentSyncApi.registerObserverRule(...)` 注册窄范围收件人；毒药观察规则按职业放在 `roles/<role>/<RoleName>PoisonSyncHandler`，`NoellesPoisonSyncHandler` 只聚合注册与统一刷新，禁止把职业判断堆回聚合类或将 `PlayerPoisonComponent` 恢复成全员同步。
- 重置入口：`ResetPlayerEvent`、职业分配 handler、回合结束 `GameEvents.ON_FINISH_FINALIZE`。

时停者回溯会按 `TimekeeperSnapshots` 的快照白名单恢复组件 NBT。新增组件时按下面规则处理：

- NoellesRoles 内置组件继续由 `TimekeeperSnapshots` 的内置清单维护；外部玩家组件必须通过 `TimekeeperSnapshotApi.registerPlayerComponent(...)` 注册。
- 外部世界组件必须通过 `TimekeeperSnapshotApi.registerWorldComponent(...)` 注册；不要直接修改 `TimekeeperSnapshots` 的内部清单。
- 组件的 `writeToNbt` / `readFromNbt` 必须覆盖所有应回滚字段；恢复后需要客户端立刻刷新的组件必须能正确 `sync`。
- 配置、常量缓存、纯客户端显示缓存、以及 `TimekeeperWorldComponent` 这类“正在执行回溯”的播放机械通常不应进入快照；排除时要写清楚原因。
- 如果状态存在于 CCA 之外，例如静态 Map、延迟任务队列、播放实体、自定义非物品实体、语音连接或方块实体，不能只加组件白名单；要补对应的快照恢复、重建或回合清理。
- 新组件开发完成后至少测试一次：组件状态改变后发动时停者回溯，确认该状态回到 30 秒前；购买回溯保护的玩家则不应被回滚。
- 回溯期间禁止把快照恢复造成的自然结束/重新开始写入新回放：所有事件最终经过 `GameRecordManager.addEvent(...)`，应沿用 `MagicianReplayRecordMixin` 的统一回溯抑制入口，避免 Noisemaker、Sedative、Psycho 等效果反复刷屏或堆积事件。

### 时停回溯公开扩展 API

时停回溯对外公开的稳定入口位于：

- `src/main/java/org/agmas/noellesroles/api/timekeeper/TimekeeperSnapshotApi.java`
- `src/main/java/org/agmas/noellesroles/api/timekeeper/TimekeeperSnapshotParticipant.java`
- `src/main/java/org/agmas/noellesroles/api/timekeeper/TimekeeperRewindListener.java`

外部职业初始化时按以下规则接入：

- 普通玩家运行态使用 `registerPlayerComponent(id, key)`。
- 普通世界运行态使用 `registerWorldComponent(id, key)`。
- 伪装、名字、模型、目标等必须逐历史帧可见的状态，才把第三个 `syncOnIntermediateFrame` 参数设为 `true`；冷却、计数、金币和普通服务端状态保持默认最终帧同步。
- 静态 Map、延迟任务、自定义实体索引和其它非 CCA 状态使用 `registerParticipant(...)`，由扩展自己实现 NBT 捕获、恢复和未来实体清理。
- 外部管理器缓存、暂停逻辑和最终历史帧收束使用 `registerRewindListener(...)`；回溯开始时暂停会推进未来时间线的逻辑，完成时重建缓存，重置时清除本轮状态。
- 所有注册必须在首张历史快照生成前完成；历史采样开始后继续注册会被拒绝，防止历史帧字段不一致。
- `readFromNbt`、participant 恢复和 reconcile 不得把快照恢复误判成新的击杀、奖励、任务完成、职业变化或回放事件。
- 外部 server tick 在 `TimekeeperSnapshotApi.isRewinding(world)` 为 true 时必须暂停未来时间线逻辑；受保护玩家通过 `isProtectedFromCurrentRewind(world, uuid)` 判断，不应被扩展 participant 强行覆盖。

## 网络带宽与同步规范

NoellesRoles 的网络优化以“状态变化才同步、收件人尽量收窄、客户端能本地推导就不逐 tick 广播”为默认原则。此前扩展环境在 20 人以上挂机时出现持续高发送带宽，主要原因不是语音聊天，而是 CCA 世界组件/玩家组件每 tick 全量同步，以及时间回溯中每个历史帧重复同步大量组件、背包和状态效果。后续新增职业或机制必须把网络开销当作和 TPS、内存一样的设计约束。

### 已完成的基础优化

- Harpy `WorldModifierComponent` 已取消每 tick 全量广播；词条只在整轮分配结束、单独增删或清理时同步。
- NoellesRoles 的配置组件、召回者、秃鹫、尸体死因、浇油和部分职业倒计时已改为变化边界或低频同步。
- 只给本人使用的能力冷却/位置组件应通过 `shouldSyncWith` 限制收件人，不能默认向实体追踪范围内所有玩家发送。
- 时停者回溯中间帧仍在服务端完整恢复，但客户端只接收必要的变形/伪装视觉状态；背包、药水、物品冷却、金币和普通职业组件延迟到最终历史帧统一刷新。
- 时停回溯中间帧同步现在由每个内置或外部组件注册条目的 `syncOnIntermediateFrame` 决定；外部扩展只有在伪装、名字、模型或攻击目标确实需要逐帧显示时才把该参数设为 `true`。

### 新增组件和机制时的强制检查

1. 先判断状态是服务端裁定、本人 HUD、全员可见外观，还是只在事件边界显示；不要因为客户端“方便读取”就每 tick 同步完整 NBT。
2. 玩家组件默认实现 `shouldSyncWith`，只在确实需要他人观察时扩大收件人范围；全员同步必须在注释中写明观察者需求。
3. 倒计时优先同步“开始/结束/每秒校准”，客户端本地递减或插值；只有会改变模型、名字、伪装或攻击目标的状态才考虑中间帧同步。
4. 世界组件不得在 `ServerTickingComponent#serverTick` 中无条件 `KEY.sync(world)`。配置、词条表、配对表和全局标记应在值变化后批量同步一次。
5. 服务端粒子、声音和实体位置更新要估算收件人数；避免在每 tick 对每个粒子采样点调用广播接口。可本地渲染的效果优先发送开始/结束/参数包，暂时不能客户端化时也要设置粒子预算和刷新间隔。
6. C2S/S2C 包只传客户端必需字段，布尔值使用 bit mask，角度/坐标按需要量化；输入包要有变化检测或心跳间隔，不能无条件重复发送完整状态。
7. 时停回溯新增玩家/世界组件时，必须同时决定：服务端中间帧是否恢复、客户端中间帧是否同步、最终帧是否统一刷新。配置、缓存和纯服务端状态不要加入中间帧同步白名单。
8. 不要在组件 setter 已经同步后，调用方又无条件再次 `sync()`；一次状态变化尽量只产生一个组件包。

### 网络回归检查

新增职业/机制至少检查以下项目：

- 19~26 名玩家开局后静置 1~2 分钟，确认没有与状态变化无关的持续发送。
- 激活能力前后分别记录服务器发送 Mbps、接收 Mbps、TPS 和自定义包数量。
- 触发时停回溯，分别检查中间帧和最终帧的带宽；确认变形/伪装显示仍正确，背包/金币/冷却在最终帧恢复。
- 检查玩家加入、退出、死亡、旁观、断线重连和回合结束时是否会补发一次必要状态，而不是重新开启全量 tick 同步。
- 如果新增组件无法证明同步频率和收件人范围合理，不应直接合入；先补充测量或设计说明。

## 胜利规则与时间狭缝

时间狭缝会把刚死亡的玩家临时拉成 Wathe 的“特殊存活旁观”，所以他们在狭缝倒计时结束前仍可能被 `GameFunctions.isPlayerAliveAndSurvival(...)` 和 `VictoryApi` 当作存活玩家。这个机制是为了允许 30 秒内的时间回溯复活死者，但它也会影响阵营结算。

新增或修改以下规则时，必须同步检查 `TimekeeperRiftHandler`：

- 独立职业 / 独立词条的自定义胜利。
- 普通阵营胜利时追加赢家的共胜规则。
- 活着时返回 `VictoryApi.VictoryResult.keepRunning()`，用于阻拦普通杀手 / 乘客结算的规则。

处理原则：如果排除当前处于时间狭缝的玩家后，游戏已经只剩一个可获胜阵营，狭缝玩家应立即 `finishTimeRift()` 转回普通死亡旁观和死亡语音频道，让 Wathe 正常结算；如果排除狭缝后仍有真正存活的独立阻拦者，则继续保留狭缝。后续新增这类职业时，要把“非狭缝存活阻拦条件”补进 `TimekeeperRiftHandler`，并测试“阻拦者正常存活”和“阻拦者死亡进入狭缝”两种局面。

### 灵媒代理身份、替死与结算

灵媒通过 Wathe `PlayerParticipationApi` 临时把附身灵魂的有效职业解析为平民，并从独立胜负席位中排除灵魂；灵媒本人代表唯一存活席位。禁止为附身临时调用 `GameWorldComponent.addRole(...)` 改写原角色表，结算职业要使用 Wathe 原始角色映射。

附身灵魂被确认致死时，灵媒 `MediumRules` 在 Wathe `DeathApi` 的死亡阶段标记 `DeathContext.markProxyDeath()`。Wathe 会保留这笔死亡记录，但不会生成代理尸体、掉落当前借用库存、发放默认杀手奖励或增加平民死亡加时；`confirmedDeath()` 返回 false。DeathApi 的其它 handler 仍会执行，所以任何职业击杀奖励/招募必须检查代理标记，避免把“死者玩家结束代理生命”当成真实职业淘汰。灵媒本人死亡不可标记为代理死亡，仍走正常狭缝。

结算需在 Wathe `GameEvents.BEFORE_ROUND_END_SNAPSHOT` 里解除会话，让灵魂以真实职业和死亡状态写入结算快照；`BEFORE_GAME_STOP` 还需处理直接停局、管理员结束等不一定走普通胜利入口的清理路径。时序清理必须幂等，不能等 RoundEndData 生成后再解除。

### 时间狭缝与死亡/复活状态

时间狭缝使用 `PlayerLifeStateApi` 给 spectator 增加 alive override，因此狭缝玩家同时满足 `GameFunctions.isPlayerAliveAndSurvival(...)`，但玩法上已经死亡；此时 `GameFunctions.isPlayerSpectatingOrCreative(...)` 也不会返回普通旁观结果。凡是“真实存活”“死亡后清理”“可交互目标”“奖励归属”的机制，都必须在 Wathe 判断之外显式排除 `TimekeeperPlayerComponent#isInTimeRift()`，不要把狭缝玩家当作普通活人。

- 绑匪控制必须在控制者或目标进入狭缝、普通旁观/创造或死亡时立即结束；控制者死亡时还要清理全场指向该 UUID 的控制关系。绑匪控制奖励必须在真实死亡阶段读取控制关系，不能放在 `beforeAttempt` 入口重复发放。
- 胶带/静语状态属于被贴玩家的死亡相关运行态。玩家确认死亡后必须清掉 `silenced`、贴带者 UUID、室外计时和撕带计数；窒息 tick 不得对普通死亡旁观或狭缝玩家再次调用 `killPlayer()`。完整撕带也要清理全部状态，而不是只设置 `silenced=false`。
- 列车长、绑匪等击杀额外奖励必须使用 `DeathApi` 的确认死亡阶段（`confirmedDeath()`，或等价的 `afterMarkedDead` 阶段），并检查攻击者是当前真实存活玩家；禁止在 `beforeAttempt` 按死亡请求次数发钱，否则胶带残留、环境伤害和递归死亡会造成重复金币。
- 死灵法师或其它正常复活流程必须先清除 `inTimeRift` 和 `PlayerLifeStateApi` alive override，再切换到 Adventure；不能只切换游戏模式，否则下一 tick 的狭缝维护会把复活者重新切回 spectator。时间回溯复活应继续使用专用的回溯出口，不要和正常复活出口混用。
- `OutlawPlayerComponent`、`OutlawWorldComponent` 等亡命徒状态属于时间线运行态，必须纳入 `TimekeeperSnapshots`，并在回溯结束后执行角色表、世界 active 集合、亡命倒计时、临时物品和时刻优先级的 `reconcile`。复活位置选择、初始护盾人数等存活扫描必须排除狭缝玩家。
- 活跃亡命徒存在期间，杰森“无恶不在”必须立即强制退出并禁止再次发动；只有当前没有活跃亡命徒后才解除该限制。亡命徒开始、死亡、回溯恢复都要同步处理音效、失明、隐身、碰撞和客户端状态，不能只停止音乐。
- 新增或修改死亡相关 CCA/世界组件时，要同时检查时间狭缝快照：死亡后的快照应保存清理后的状态，回溯到死亡前才恢复历史状态；不要在回溯期间无条件永久清除组件。

推荐回归测试：绑匪死亡后目标立即解除控制；胶带窒息列车长只奖励一次且复活后无胶带；狭缝玩家被死灵法师复活后为正常 Adventure；亡命徒被杀后回溯可恢复亡命倒计时和时刻；活跃亡命徒存在时杰森无法重新发动无恶不在。

## 枪击与死亡 API

枪击接管、左轮反火、客户端目标覆写、左轮冷却修正优先接 Wathe `GunShotApi`；匕首目标/命中接 `KnifeAttackApi`，冷却接 `KnifeCooldownApi`；手雷模式/爆炸接 `GrenadeApi`。不要再新增 `GunShootPayload`、`RevolverItem`、`DerringerItem`、`KnifeItem`、`KnifeStabPayload.Receiver`、`GrenadeThrowModePayload.Receiver` 或 `GrenadeEntity#onCollision` mixin。NoellesRoles 侧按职业/词条/物品拆 handler，然后只在 `NoellesRolesCombatBootstrap` 里调用 `init()`。

- `KnifeTargetContext.Purpose.VISIBLE` 用于准心，`ATTACK` 用于真实发包；服务端仍由 `KnifeStabContext` 权威校验后的 handler 完成非玩家实体结算。
- 假手雷 handler 必须同时排除玩家伤害、播放体和职业召唤物附加伤害；无声手雷只移除声音，不得丢失粒子、真实物品回放或范围伤害。
- `GrenadeExplosionContext` 的 handler 不自行调用 `super.onCollision(...)` 或 `discard()`，Wathe 会在处理链结束后统一销毁实体。

普通掉落物拾取优先接 Wathe `ItemPickupApi`，不要再注入 `ItemEntity#onPlayerCollision`。`PASS` 回退 Wathe 默认枪械规则，`DENY` 取消拾取，`ALLOW` 只跳过 Wathe 限制并返回原版拾取流程。Jason 重伤、Killer Queen 招募等强制禁拾使用高于仇杀客 ALLOW 的 priority。

客户端武器在准备发送命中包时统一使用 Wathe `dev.doctor4t.wathe.api.combat.WeaponTargetingApi`，不要在 NoellesRoles 里重新组合 `ProjectileUtil`、`GameFunctions.isPlayerAliveAndSurvival(...)` 和 `TargetVisibilityApi`：

- 准心、HUD、玩家名和锁定提示使用 `WeaponTargetingApi.getVisibleAlivePlayerTarget(player, range)`。
- 普通近战或物品真实命中使用 `WeaponTargetingApi.getAttackableAlivePlayerTarget(player, range)`。
- 枪械准心使用 `WeaponTargetingApi.resolveVisibleGunTarget(player, stack, range)`。
- 枪械真实发包使用 `WeaponTargetingApi.resolveAttackableGunTarget(player, stack, range)`。
- 只有 `WeaponTargetingApi.isSameEntityTarget(visibleTarget, attackTarget)` 为真时，准心才应显示“当前可以命中”。
- 服务端收到目标 id 后复核扩张碰撞箱距离、遮挡和攻击权限。普通枪及悦灵、播放体可用 `GunShotContext.hasValidGeometry(...)`；独立近战或能力包用 `WeaponTargetingApi.hasClearPathToTarget(..., STANDARD)`。

两种用途共用实形遮挡。台阶、栏杆、玻璃板和关门按射线实际命中部位拦截。枪械用 `FIREARM` 穿过树叶，匕首、球棒、吹矢、斧头和平底锅用 `STANDARD`。胆小鬼的偏移射线用 `GunTargetContext.purpose()` 分别读取预览和实击权限。主手、存活、冷却与职业资格继续由各自的服务端处理器校验。

- 魔术师代理的普通枪击和匕首均在直射及近距离容错中使用对应遮挡策略。追忆者狙击枪保留独立的贯穿弹道，准心高亮能透过树叶并由实体墙面截断。迈尔斯屠刀通过公开额外跳过条件保留 Wathe 门特例。
- 皮卡丘准心和服务端施放共用 `PikachuAbility.aim(...)`。直击与 0.7 格溅射使用 `STANDARD`，实体遮挡面拦住直击时保留落雷效果，树叶后的玩家不能被伪造成直击或溅射命中。

猎刀和其它 `UseAction.SPEAR` 蓄力刺杀在命中后不再调用 `swingHand(...)`，避免收刀后追加一次普通挥手；普通猎刀、命中悦灵和灵术师附身代用路径必须保持一致。其它左键攻击或明确以挥手表达动作的武器不受此规则影响。

击杀奖励、重复死亡保护、致死确认前转化、确认死亡后清理、心情重置前处理、尸体生成回调优先接 Wathe `DeathApi`，不要再新增 `GameFunctions.killPlayer(...)` mixin。NoellesRoles 侧按职业或词条拆 handler，例如 `roles/timekeeper/TimekeeperDeathHandler`、`modifiers/dual_personality/DualPersonalityDeathHandler`、`roles/bounty_hunter/BountyHunterDeathHandler`，然后只在 `NoellesRolesDeathBootstrap` 里注册。通用尸体死因和职业已经由 Wathe 自动写入，不得重新增加 `CoronerBodySpawnHandler` 或私有死因组件。

死亡优先级以 Wathe `DeathApi` 常量为准：重复死亡吞噬最高，其次是特殊存活保护、死亡流程状态、回放上下文、致死确认前拦截、普通逻辑、确认死亡后的奖励/二段机制、最终清理。priority 越大越先执行；同 priority 后注册的规则先执行。新增 handler 时必须在中文注释里说明它选用该阶段和 priority 的原因，避免反火、免死、赏金、时间狭缝和双重人格转化互相抢顺序。

Wathe 新增的 `DeathContext.markProxyDeath()` 只表示本次确认死亡发生在代理实体上，不等于新增一个真实职业死亡：`confirmedDeath()` 将返回 false，Wathe 默认尸体、代理库存掉落、击杀奖励和平民死亡加时会跳过，但其余 `DeathApi` handler 仍然执行。代理玩法的职业死亡 handler 必须主动排除此标记，不能把 Wathe 有正常 death record 误解为真实击杀奖励也应照发。灵媒用 `PlayerParticipationApi` 保留原职业结算身份，同时把代理控制者从额外胜负席位排除。

Wathe 的 `GameEvents.BEFORE_ROUND_END_SNAPSHOT` 和 `BEFORE_GAME_STOP` 是不同边界：前者在 Wathe 读取最终 `RoundEndData` 前执行，后者在切换 STOPPING / 大厅重置前执行。灵媒在两处调用同一个幂等解除逻辑；其它临时控制/双玩家背包借用机制也要分别考虑最终结算标记与非标准停局清理。

### 灵媒附身接入约束

- 接受申请时必须确认目标具有 Wathe 本局正式死亡标记 `PlayerLifeStateComponent.isRoundDead()`，且不在时间狭缝；不要把管理员临时 spectator 当死者。
- Wathe `PlayerLifeStateComponent` 的本局正式死亡标记已由 `TimekeeperSnapshots` 捕获与恢复；修改生命状态字段时同步检查该快照，不要只更新灵媒会话 participant。
- 有效职业只通过 Wathe `PlayerParticipationApi` 解析，真实角色表不能改写；结算前解除附身，并让原始灵魂显示原职业/死亡标记，灵媒恢复自己的存活模式。
- 当前操作者单侧推进任务和心情；镜像方的 Wathe mood tick 必须暂停，任务发放/完成要通过 `MoodTaskApi` 拦截，完成收益与任务回放只归灵媒一次。
- 附身会话的灵魂与灵媒属于同一快照事务。回溯保护资格应联动；历史帧只允许成对恢复或保留，不能从一个时间点恢复模式、从另一个时间点恢复同一份借用背包。新邀请在回溯开始时失效。
- 代理死者的 `DeathApi` 清理要在时间狭缝确认器之前标出 `isProxyDeath()`，否则灵媒替死会错误地再次进入狭缝。灵媒本人死亡仍走正常时间狭缝流程。
- 会话清理必须幂等并覆盖灵魂/灵媒各自掉线、致死、主动解除、回合结束和回溯 reset；语音频道恢复要区分接管者死亡旁观和存活灵媒。
- 回归至少覆盖游戏在附身中结束、双方分别受保护的回溯、普通死亡狭缝、代理击杀收益抑制、聊天与语音双向隔离、原职业和词条暂停/恢复。

## 商店和经济

优先走 Wathe `ShopApi`：

- 完全替换职业商店：`ShopApi.registerRoleShop(role, provider)`。
- 只改默认杀手商店少数条目：`ShopApi.registerShopModifier(id, priority, handler)`。
- 购买时不要重复扣钱、播放音效、写购买回放；provider 的 `purchase` 只负责“是否真的交付成功”，公共结算由 Wathe `PlayerShopComponent` 处理。
- 普通给予类商品使用 `new ShopEntry(...)`、`giveToInventory(...)` 或 `directToHotbar(...)`；购买即生效且不交付显示物品的商品必须使用 `ShopEntry.action(...)`。
- `/wathe:shopCooldownBypass <true|false>` 默认关闭；开启后只有普通给予类商品可以在显示物品冷却期间购买，即时 `ACTION` 商品仍然受冷却限制。
- NoellesRoles 的自定义 provider 必须调用 `ShopApi.isPurchaseCooldownBlocked(...)`，不要自行组合 `ItemCooldownManager#isCoolingDown` 与 Wathe 世界开关。旧式集中交付商品如果条目暂时不能直接改成 `action(...)`，必须在 `NoellesRolesShops` 的即时商品识别中登记。
- 需要金币 HUD 的非杀手职业，注册 `EconomyApi.registerBalanceHudRole(role)`。
- 需要普通被动收入，注册 `EconomyApi.registerPassiveIncomeRole(role)`。
- 任务金币走 `TaskCompletionApi.registerTaskIncomeProvider`；需要“任务完成后的特殊效果”走 `TaskCompletionApi.AFTER_TASK_COMPLETE`。
- 需要“任务完成但跳过 Wathe 默认收入”的窄场景，例如服务员帮别人完成任务，用 `TaskCompletionApi.registerTaskIncomeRule(...)`，不要再 mixin `TaskCompletionApi`。
- 需要阻止任务完成确认的职业状态，例如灵术师附身，用 `MoodTaskApi.registerCompletionRule(...)`，不要再 mixin `PlayerMoodComponent#completeTask(...)`。
- Wathe 固定心情阈值模式仍只按原有阈值自动补到最多 3 个任务；动态任务槽位高于 3 时，不会扩展固定阈值补槽，额外槽位只供 Wathe 随机事件模式和扩展主动发放使用。
- Wathe 随机事件模式的首个自动任务仍使用 `TIME_TO_FIRST_TASK`，后续事件使用 `MoodTaskApi.AssignmentSource.INTERNAL_RANDOM_EVENT`；需要区分首个冷却、随机事件和低心情补槽时必须按 `AssignmentSource` 判断。
- 需要阻止 Wathe 自动刷任务、随机事件、低心情补槽、外部随机发放或指定发放时，用 `MoodTaskApi.registerAssignmentRule(...)` 并按 `AssignmentSource` 判断来源；不要在 server tick 里等任务出现后再 `removeTask`，否则客户端 HUD 会看到任务闪现。
- 新增 Noelles 自定义心情任务时，按职业或词条拆到 `roles/<role>/<RoleName>MoodTaskHandler` 或 `modifiers/<modifier>/*MoodTaskHandler`，再由 `NoellesRolesMoodTaskBootstrap` 聚合调用；不要塞进总入口或经济 bootstrap。

## 客户端与 mixin

- 普通物品描述和原版物品冷却读秒统一通过 Wathe `ItemTooltipApi.registerItem(...)` / `registerItems(...)` 注册，不要新增扩展自己的 `ItemTooltipCallback`。
- 普通屏幕 HUD 放 `src/client/java/org/agmas/noellesroles/client/roles/<role>/*StatusHud.java`，通过 `NoellesHudHandlers` 注册到 Wathe `HudOverlayApi`，不要注册到 `noellesroles.client.mixins.json`。
- 职业专属雾效放 `src/client/java/org/agmas/noellesroles/client/roles/<role>/*FogHandler.java`，通过 Wathe `FogOverrideApi` 在 `NoellesClientRoleBootstrap` 注册；不要在 NoellesRoles 再直接注入 `WorldRenderer.render` 覆盖雾距。
- 准心图标、武器锁定和准心下方小进度条放 `src/client/java/org/agmas/noellesroles/client/roles/<role>/*Crosshair.java`，通过 `NoellesCrosshairHandlers` 注册到 Wathe `CrosshairHudApi`，目标射线使用 `WeaponTargetingApi` 的 visible 入口，不要 mixin `CrosshairRenderer`。
- 准心玩家名字、实体名牌和普通目标提示通过 Wathe `RoleNameHudApi` 注册；尸体固定五行和尸体职业操作提示必须通过 `PlayerBodyHudApi` 注册。
- 背包玩家选择界面不再写 `LimitedInventoryScreen` / `LimitedHandledScreen` mixin，优先接 Wathe `InventoryButtonApi`。
- 枪击、左轮反火、匕首目标/命中/冷却、手雷爆炸、掉落物拾取、击杀奖励和尸体生成回调不再写通用流程 mixin，优先接 Wathe `GunShotApi` / `KnifeAttackApi` / `KnifeCooldownApi` / `GrenadeApi` / `ItemPickupApi` / `WeaponTargetingApi` / `DeathApi`。
- 相机、输入控制、手臂动作、物品渲染等尚无公开 API 的客户端钩子才放 `src/client/java` 并注册到 `noellesroles.client.mixins.json`。
- 服务端逻辑、死亡链、物品行为、任务处理放 `src/main/java`，并注册到 `noellesroles.mixins.json`。
- mixin 条件必须尽量窄：判断玩家存活、当前职业、手持物品、世界是否 client/server、是否对局中。

### 心情 HUD 与动画资源

- 入口为 [NoellesClientRoleBootstrap](src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientRoleBootstrap.java)。按职业在 `src/client/java/org/agmas/noellesroles/client/roles/<role>/*MoodHud.java` 注册。当前示例见 [README 的心情 HUD](README.md#心情-hud-与动画接入)。
- 颜色交给 `barColor(int)`、`barColor(context -> rgb)` 或 `hsvMoodBar()`，空间渐变参考 `ConvenerMoodHud` 的 `barGradient(...)`。保持浮点条尾和 Wathe 的淡出，避免用旧整数宽度回调画新条或用 `hasMoodTasks()` 硬关条。自定义箭头继续通过 Wathe 的样式注册。
- 星界使者在 `StarstruckMoodHud#renderSparkles` 区分普通和能力星芒，通过 `overlay(...)` 混合相邻帧。仇杀客用 `ExecutionerMoodHud` 检测转职、按单调时间播放七帧一次，播放窗口为一秒。
- 动画声明集中在 [`shared/mood_hud` 的 GUI 图集文件](src/main/owned-resources/shared/mood_hud/assets/minecraft/atlases/gui.json)，原 PNG 和 `.png.mcmeta` 留在各自职业资源根。用 `unstitch` 输出 **14×17** 的 `frame_N`，再调用 `drawIconSprite(...)`。调整资源时核对三个帧表的裁切和打包后的 `assets/minecraft/atlases/gui.json`，避免恢复长纹理的即时裁切。
- 自定义疯魔通过 `registerPsychoStyle` 提供完整面具、破损面具、眼睛和文字/条色。眼睛继续作为独立的透明精灵，位移、残影和护盾状态由 Wathe 处理。
- 联编先更新 `libs` 中 Wathe 非 sources JAR。正常 HUD 实测要核对成对安装包与哈希，在整合包存档副本看星芒两态和转职画面。脱离正常绘制链的帧格或仅检查帧序不足以验证画面比例。

### 物品 Tooltip API

- 当前注册入口是 `NoellesClientItemBootstrap#register()`；普通物品用 `ItemTooltipApi.registerItems(...)` 批量登记，`.tooltip` 翻译中的 `\n` 由 Wathe 统一拆行。具体物品 Tooltip 和模型清单不要重新写回 `NoellesrolesClient`。
- 冷却读秒由 Wathe 读取当前 `ItemCooldownManager.Entry.endTick - tick`。禁止再从 `GameConstants.ITEM_COOLDOWNS` 取固定总时长并乘 `getCooldownProgress()`，否则枪械 modifier、多来源冷却和临时冷却会错误。
- `GameConstants.ITEM_COOLDOWNS` 仍是服务端默认玩法数值；“保留默认冷却表”和“tooltip 不读取默认总时长”是两个不同职责。
- 额外动态文本用 `ItemTooltipApi.registerAppender(...)`。疯魔法杖是普通动态数值示例；时停者怀表是不走原版物品冷却、读取职业同步组件的例外示例。
- 已删除 `NoellesRolesItemToolTip`，并删除强盗、刺客、制毒师、弹簧陷阱的纯 tooltip 冷却组件，以及赏金手枪、梦者注剂、绑匪迷药、追猎者猎刀、狙击枪的显示来源字段。不要重新引入这些状态。
- tooltip 只负责客户端显示。服务端物品 use、枪击、购买和能力 packet 必须继续独立校验真实冷却与玩家状态。

### 客户端雾效与 Iris 兼容

NoellesRoles 只消费 Wathe 的雾效 API，不复制 Wathe 的 RenderSystem / Iris 兼容实现：

- Wathe API：`dev.doctor4t.wathe.api.client.fog.FogOverrideApi`
- 职业 provider：`src/client/java/org/agmas/noellesroles/client/roles/<role>/<RoleName>FogHandler.java`
- 客户端注册入口：`src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientRoleBootstrap.java`

provider 只描述当前职业状态下的目标雾距，基础雾值由 Wathe 先计算并通过 `FogOverrideApi.FogContext` 提供。进入 / 退出状态需要平滑过渡时，使用组件状态和 `context.tickDelta()` 插值；过渡时间、start/end、优先级必须放在对应职业 `*Constants`。

Iris 兼容边界：

- 不要在 NoellesRoles 直接引用 Iris 私有类或把 Iris 写进 NoellesRoles 的必需依赖。
- 不要重新添加已经删除的 `JasonAbilityWorldRendererMixin` 这类职业直接雾效 mixin；Iris shaderpack 会通过 Wathe 的最终 RenderSystem 雾状态读取雾距。
- 世界渲染结束后的 GUI 阶段由 Wathe 统一调用原版 `BackgroundRenderer.clearFog()` 切换到无雾状态；不要把世界基础雾值继续留给聊天、tab 或 HUD，否则 1.21.1 文字 shader 会受到白天/夜晚 `FogColor` 影响而异常变色。
- provider 必须同时判断有效职业、局内存活状态和观察者类型，避免上一局同步残留影响旁观 / 创造调试视角。
- 如果改动 Wathe 的 `FogOverrideApi`，必须先编译 Wathe、复制新 jar 到当前工程 `libs`，再编译 NoellesRoles。

## HUD 接入

Wathe API 定义在 `D:\哈比快车最新源码\wathe\Wathe - 副本1\src\main\java\dev\doctor4t\wathe\api\client\hud`、`D:\哈比快车最新源码\wathe\Wathe - 副本1\src\main\java\dev\doctor4t\wathe\api\client\gui\RoleNameHudApi.java` 和 `D:\哈比快车最新源码\wathe\Wathe - 副本1\src\main\java\dev\doctor4t\wathe\api\client\gui\CrosshairHudApi.java`。NoellesRoles 只是调用这些 API，当前工程自己的接入代码在 `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\src\client\java\org\agmas\noellesroles\client\hud`、`client/crosshair` 和各职业 `client/roles/<role>` 包里。

尸体 HUD 另由 Wathe `PlayerBodyHudApi` 统一排版。验尸官/盗墓者、医师、秃鹫只注册逐行权限和
`OBFUSCATE`，不得自行读取死因或固定坐标绘制；所有存活职业都不得开放 `NAME`。尸体操作提示使用
`registerAdditionalLines(...)`。Noelles 只用 `BodyConsumedComponent` 保存秃鹫吞噬状态，组件 ID 为兼容旧存档
继续沿用 `noellesroles:body_death_reason`，但不得重新添加 deathReason/playerRole 字段。

人工伪尸体在 spawn 前调用 `PlayerBodyInfoApi.initializeSynthetic(...)`，凶手留空为未知；Harpy 会按
`modifierSourceUuid` 对应玩家本局词条数量和伪造职业资格生成随机假词条。时停者进入时间狭缝时设置
`PlayerLifeStateApi.setForensicallyDead(true)`，所有退出/复活/回溯路径必须清除；双重人格等其它特殊存活
spectator 不得设置该标记。

- 新职业普通右下角状态新建 `src/client/java/org/agmas/noellesroles/client/roles/<role>/<RoleName>StatusHud.java`。
- 新词条固定屏幕 HUD 新建 `src/client/java/org/agmas/noellesroles/client/hud/modifiers/<modifier>/<ModifierName>Hud.java`。
- 在 `NoellesHudHandlers.register()` 里调用该类的 `register()`，不要把职业/词条状态判定塞回总类。
- 新职业准心图标新建 `src/client/java/org/agmas/noellesroles/client/roles/<role>/<RoleName>Crosshair.java`，在 `NoellesCrosshairHandlers.register()` 里调用该类的 `register()`。
- 职业独占 HUD 优先用 `NoellesHudSupport.registerAliveRole("roles/<role>/status", NoellesRoleRegistry.MY_ROLE, renderer)`。这个 helper 会同时检查职业和 Wathe 的 `GameFunctions.isPlayerAliveAndSurvival(...)`，死亡、旁观、创造和非局内状态不会继续显示 HUD。
- 不是职业独占、但仍只应给活人看的 HUD，例如被附体者、被绑架者、开局安全、停电提示、狙击镜遮罩，用 `HudOverlayApi.register(...)`，并在 provider 内显式判断 `context.aliveAndSurvival()`。
- 常规状态文字用 `HudOverlayLayer.MAIN_HUD`；需要尽早盖画面的提示用 `BEFORE_HUD`；狙击镜这类最终遮罩用 `AFTER_HUD`，需要保留快捷栏时调用 `context.renderHotbar()`。
- 准心目标旁边的信息、尸体死因/身份提示和魔术师播放体名字使用 `RoleNameHudApi`；非玩家实体名牌用 `registerEntityName(...)`，不要写 `RoleNameRenderer` mixin。
- 替换 3x3 准心、武器命中高亮或准心下方 10x7 ready/progress 图标使用 `CrosshairHudApi.registerProvider(...)`；只追加默认准心后的短进度条使用 `registerOverlay(...)`。准心只是客户端提示，服务端仍要重新校验职业、存活、冷却、距离和目标合法性。
- 隐藏玩家或玩家尸体、让其不可被准心选中 / 不可被职业道具交互时，优先在对应职业包注册 `TargetVisibilityApi` 规则，并在 `visibility/NoellesTargetVisibilityHandlers` 中调用。不要再新增 `PlayerBodyEntityRenderer`、`LivingEntity#canHit`、`RoleNameRenderer` 或 `CrosshairRenderer` 的隐藏类 mixin。
- 改变玩家之间的物理碰撞时，优先在对应职业或词条包注册 Wathe `PlayerCollisionApi` 规则，并在 `collision/NoellesPlayerCollisionHandlers` 中调用。`SOLID` 是 Wathe/spark 式实体墙，只在已经重叠时保留原版轻微推挤用于解卡；`VANILLA_PUSH` 是 FEATHER 这类原版推挤可穿过，`NO_COLLISION` 是灵术师脱体本体这类完全无碰撞无推挤。
- 已被 API 替代的 `*HudMixin`、`*ScreenMixin` 和旧 RoleNameRenderer mixin 不要重新加回 `noellesroles.client.mixins.json`。

## 背包按钮接入

Wathe API 定义在 `D:\哈比快车最新源码\wathe\Wathe - 副本1\src\main\java\dev\doctor4t\wathe\api\client\inventory`。NoellesRoles 只是调用这些 API，当前工程自己的接入代码在 `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\src\client\java\org\agmas\noellesroles\client\inventory` 和各职业 `client/ui/roles/<role>` 包里，路径不要混写。

- 新职业背包按钮新建 `src/client/java/org/agmas/noellesroles/client/ui/roles/<role>/<RoleName>InventoryButtons.java`。
- 新词条背包按钮新建 `src/client/java/org/agmas/noellesroles/client/ui/modifiers/<modifier>/<ModifierName>InventoryButtons.java`。
- 在 `NoellesInventoryButtons.register()` 里调用该类的 `register()`，不要把职业按钮逻辑塞回总类。
- 职业按钮通常用 `NoellesInventoryButtonSupport.registerLimited("role_id", Factory::create)`，只挂到 Wathe `InventoryScreenType.LIMITED`。
- 玩家头像分页用 `NoellesInventoryButtonSupport.PagedExtension` 或 `PagedButtons`，不要复制一套分页坐标。
- 动态增删列表用同一个 group 重建，参考 `client/ui/roles/convener/ConvenerInventoryButtons.java`。
- 变形怪这类点击后要隐藏头像和翻页按钮的职业，覆写 `selectionVisible(...)`，让翻页按钮和头像共用同一条件。
- 文本输入阶段要禁止 E 键关闭背包时，实现 `allowInventoryKeyClose(...)` 返回 `false`；关闭时在 `close(...)` 清理静态输入状态。
- 已被 API 替代的 `*ScreenMixin` / `*DoNotClose` 不要重新加回 `noellesroles.client.mixins.json`。

## 回放和语言

- 需要判断本次实际击杀归因时读取 Wathe `DeathContext.attributedKillerUuid()`。延迟伤害通过 `DeathContext.ATTRIBUTED_KILLER_KEY` 携带离线来源，代理攻击可在前置阶段调用 `attributeKillerTo(uuid)`。毒发 UUID 由 Wathe 的毒发入口传递，`replay_actor` 保留展示语义。
- 侦探在时间狭缝授予特殊存活前记录已确认的击杀。世界击杀史、玩家勘察标记及限时描边都随时停快照恢复。尸体与凶手的匹配只用于服务端，客户端只收自己的描边结果。
- 先知查询用 Wathe `ShopEntry.action` 即时购买，显示期间由服务端按有效阵营实时统计。使用 Wathe 存活口径和胜负席位，并额外排除时间狭缝。四个图标只作商店和回放展示。

新增回放一般分两步：

1. 记录：`GameRecordManager.recordGlobalEvent(...)` 或 `GameRecordManager.event(GameRecordTypes.GLOBAL_EVENT)...record()`，必要时把 item id、target uuid、离线显示名、任务 key 等放进 extra。
2. 格式化：`ReplayRegistry.registerGlobalEventFormatter(EVENT_ID, NoellesRolesReplayFormatters::formatXxx)`。

格式化器里优先用 `Text.translatable("replay.global.noellesroles.xxx", ...)`，物品名用 `ItemStack#getName()` 或 `Text.translatable(item.getTranslationKey())`，不要把中文/英文字符串硬编码进回放数据，除非是为了玩家掉线兜底缓存。

时停者回溯后的职业显示修正必须使用 Wathe `GameRecordManager.recordRoleCorrection(world, playerUuid, oldRole, newRole)`。该接口为 `ROLE_CHANGED` 记录增加 `rewind_role_restore=true` 和回溯终点 tick；Wathe `ReplayGenerator` 会隐藏 correction 本身，并把它作为职业时间线屏障，避免被回溯废弃的未来转职事件再次覆盖后续职业显示。

NoellesRoles 侧的约束：

- 先恢复职业自己的运行态组件和 `GameWorldComponent` 映射，再记录 correction；
- correction 只用于回放缓存，不调用 `ModdedRoleAssigned`，不重新发放物品/任务，不重置阶段进度；
- 只对明确需要修复且当前职业符合预期的玩家调用，不覆盖其它特殊转职；
- 正常时间线转职仍走 `GameWorldComponent.addRole(...)` / `GameRecordManager.recordRoleChange(...)`；
- 回溯期间暂停会随机换目标、转狂信、补发任务或写回放的职业 tick，避免历史帧被当成新事件。

## 编译和 jar 传递顺序

只改 NoellesRoles 时：

```powershell
cd "D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1"
.\gradlew.bat build
```

如果改了 Wathe：

1. 编译 Wathe：

```powershell
cd "D:\哈比快车最新源码\wathe\Wathe - 副本1"
.\gradlew.bat build
```

2. 把 `build\libs\wathe-*.jar` 复制到这些项目的 `libs`：

- `D:\哈比快车最新源码\harpymodloader\HarpyModLoader1\libs`
- `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\libs`
- `D:\哈比快车最新源码\kinswathe\kinssaba\libs`
- `D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2\libs`

3. 如果 Wathe 改动影响 Harpy API 或分配逻辑，编译 Harpy：

```powershell
cd "D:\哈比快车最新源码\harpymodloader\HarpyModLoader1"
.\gradlew.bat build
```

再把 `harpymodloader-*.jar` 复制到 NoellesRoles 和其他扩展的 `libs`。

4. 编译 NoellesRoles，并在其他扩展依赖 Noelles 新 API 时把 `noellesroles-*.jar` 复制到 kinssaba、StarryExpress 的 `libs`。

5. 编译扩展联调：

```powershell
cd "D:\哈比快车最新源码\kinswathe\kinssaba"
.\gradlew.bat build

cd "D:\哈比快车最新源码\starryexpress\StarryExpress1.3.2"
.\gradlew.bat build
```

StarryExpress 当前只构建指南书和装饰内容。其源码路径虽然位于 `src`，但构建目录仍是父目录 `StarryExpress1.3.2`。

## 后续新职业提示词模板

后续用户不需要重复项目路径，可以直接写：

```text
请按 AGENTS.md 的流程，在 NoellesRoles 中实现/分析新职业。
职业：中文名 / english_id / 阵营
颜色：RGB(...)
欢迎公告：
技能机制：
交互方式：
数值常量：
商店/经济：
新增物品/实体/资源：
HUD/UI/准星/本能/心情图标：普通屏幕 HUD 优先走 `HudOverlayApi`，准心图标优先走 `CrosshairHudApi`，准心名字/目标文字优先走 `RoleNameHudApi`
时停者回溯快照：新增 CCA / 世界 / 实体运行态是否需要加入 `TimekeeperSnapshots`
时间狭缝胜利收束：独立胜利 / 共胜 / KEEP_RUNNING 阻拦规则是否需要加入 `TimekeeperRiftHandler`
回放/死亡/胜利：
参考职业：
是否先给方案：
编译要求：
```

如果是修 bug，写“请按 AGENTS.md 先定位相关源码，再修复：现象、复现步骤、期望结果、是否只改 NoellesRoles、编译要求”即可。

## 托盘接口更新（Wathe 1.3.3）

托盘效果实现 `TrayEffectHandler#replayDisplay` 后即可使用 Wathe 的通用白色 `[效果名]` 回放，不再注册专用 tray placement/take/consume formatter。取物数量通过 `TrayTakeRegistry` 注册：服务员最多 2 份，酒保鸡尾酒与厨师普通食物最多 3 份，均按背包加主手同类总数计算。托盘粒子必须使用 `TrayParticleRegistry.registerProvider`，不要再新增 `BeveragePlateBlockEntity` 或 `FoodPlatterBlock` mixin。
客户端粒子由 `client/tray/NoellesRolesTrayParticles` 聚合，具体实现按职业放在 `client/roles/bartender`、`client/roles/coward`、`client/roles/bomber` 的独立 handler 中；新增效果应放入对应职业类，`NoellesrolesClient` 只负责调用聚合入口 `init()`。

## 床粒子接口更新（Wathe 1.3.3）

床效果服务端逻辑继续使用 `BedEffectRegistry`；客户端粒子必须使用 Wathe 的 `BedParticleRegistry.registerProvider`，不要再新增 `TrimmedBedBlockEntity` 床粒子 Mixin。床粒子 provider 由 `client/bed/NoellesRolesBedParticles` 聚合，具体实现按职业拆分到 `client/roles/<role>/<RoleName>BedParticleHandler`。

炸弹客定时炸弹床粒子由 `BomberBedParticleHandler` 注册，保留原 `TimedBombBedViewMixin` 的杀手可见性和稀疏黑烟刷新行为；旧 Mixin 已从 `noellesroles.client.mixins.json` 移除。`NoellesClientParticleBootstrap` 统一调用床粒子和托盘粒子两个聚合入口，`NoellesrolesClient` 不直接承载职业粒子逻辑。

## 输入与 Reset 组织规则

- 客户端输入统一由 `NoellesClientInputBootstrap` 聚合；具体规则放 `client/roles/<role>/*InputRules` 或 `client/modifiers/<modifier>/*InputRules`。
- 按键残留使用 Wathe `ClientInputApi.clearPressQueue/releaseKey` 清理；真实绑定物理状态使用 `isPhysicallyPressed`，不得新增 KeyBinding accessor mixin。
- `ClientInputApi` 只负责客户端体验；攻击、物品使用和自定义 C2S packet 必须保留服务端校验。
- 玩家级硬重置使用 Harpy `ResetPlayerEvent`，按职业放 `roles/<role>/*ResetHandler`；世界级开局前清理使用 Wathe `GameEvents.ON_BEGIN_INITIALIZE`。
- 不得重新新增 `*ReseterMixin`、`RoundModifierStateResetMixin`，也不要直接注入 `GameFunctions.resetPlayer/initializeGame/finalizeGame`。
- `NoellesRolesEventBootstrap` 不得重新集中注册职业 `ResetPlayerEvent` 或维护 `registerRoundCleanup` 大块；玩家组件、世界组件和职业实体清理必须放回对应职业/词条 `*ResetHandler`，再由 `NoellesRolesResetBootstrap` 聚合。

### 准心动态附加行规则

- 准心关系信息统一使用 Wathe `RoleNameHudApi.registerAdditionalLine(...)`。
- `ObserverRoleDetailsHudHandler` 的职业与词条必须保持同一行组合格式：`职业[词条][词条]`；不要误拆成多行职业详情。
- 附加关系行由 Wathe 自动排在名字和“杀手同伙”之后；需要排在名字上方的提示使用 `Placement.ABOVE_NAME`。
- provider 只返回文字、24 位 RGB、缩放和位置，不得直接操作矩阵或写固定 Y 坐标。
- 所有观察者信息必须使用 `GameFunctions.isPlayerSpectatingOrCreative(viewer)`，特殊存活授权玩家不属于观察者。
- 赏金猎人目标是受限同步数据：只向普通非存活观察者发送，观察者恢复存活或目标职业变化时必须清理客户端缓存。
- 新增或迁移准心 HUD 时按职业/词条拆 handler，并在对应客户端 bootstrap 注册；不要重新使用旧固定坐标 `registerExtraHud`。

### 灵媒姿态交接和观察者身份覆盖

- `roles/medium/MediumBodyPose` 保存完整头身方向及物理姿态，切相机前由 `MediumManager.lock` 镜像方向，实际接管/回归使用统一交接数据。Wathe 会先切死亡旁观再调用 afterMarkedDead，因此致死姿态在 `MediumRules` 的 beforeAttempt 捕获。
- `MediumSession.lastBodyPose` 与 `soulBodyColor` 是会话运行态，`MediumRewind` 捕获与恢复该字段。`client/roles/medium/MediumPoseClientHandler` 负责交接帧和短暂追踪等待，并使用会话 UUID 校验。网络注册分别进入现有 payload、networking 和 tick bootstrap。 受保护配对沿用当前姿态和保存色。
- `MediumObserverDisplayHandler` 通过 Wathe `ObserverRoleDisplayApi` 统一返回灵媒职业与资料 UUID，Harpy 从该 UUID 读取词条，关系行通过 `RoleNameHudApi.registerAdditionalLine` 排版。观看资格使用 `isPlayerSpectatingOrCreative`。
- `OVERRIDE_OBSERVER_ROLE_DISPLAY`、`PRESERVE_SOUL_BODY_ROLE_COLOR` 默认开启。相关优先级、缩放、姿态标记位和等待时间集中在 `MediumConstants`，每项保留中文注释。
- 原尸体显示色采用接受召唤前的真实分配职业色。`MediumBodyColorComponent` 保存机制专属 RGB，组件 id 为 `noellesroles:medium_body_color`，同时登记 CCA 和 fabric.mod.json。Wathe 的验尸快照独立保存死亡时职业。
- 尸体快照已覆盖完整实体 NBT，所以显示色随实体恢复；`MediumRewind` 最终收束补发组件，包括显式未保存标记的清除状态。人工伪尸体使用原有伪造资料。
- 修改 Wathe 显示 API 后先构建 Wathe，再替换 Harpy/Noelles 的 libs，构建 Harpy 并传递其 jar，最后构建 Noelles 与相关下游扩展。


## 魔法少女、绝境逢生与 Wathe 接口

- `noellesroles:wizard` 使用义警位。魔杖模式保存于物品数据，五项冷却保存于 `WizardPlayerComponent`，`TimekeeperAbility` 的物品冷却清除入口一并重置它们。数值集中在 `WizardConstants`，`WizardMode` 给服务端结算和动态说明提供同一份费用、冷却配置。绝境阶段使用 0 点施法费用，复活保留已有余额。测试余额走 `/noellesroles addmano <玩家> <魔力值数字>`。
- `WizardInventoryButtons` 经 `NoellesInventoryButtonSupport.registerLimited(...)` 注册到 Wathe 对局背包。客户端按钮和服务端快捷切换都调用 `WizardSpells.canSelectInventoryMode(...)`，仅接受活跃对局里正常存活且未被招募的魔法少女。手持魔杖的创造调试走 `canUse(...)` 和 `canCast(...)`，旁观由这两个入口排除。
- `WizardDeathHandler` 在确认死亡阶段检查胜负参与资格、显式阵营、时间狭缝和招募关系，排除坠落列车和代理死亡。假死通过 Wathe `DeathContext.requireBody()` 生成真实死亡快照，通过 `retainItemOnDeath(...)` 保留魔杖和已有左轮。`PlayerParticipationApi.canChangeCamera` 锁定旁观镜头，`TargetVisibilityApi` 允许尸体渲染和选中，同时封锁交互和攻击。等待复活时的普通胜负延迟与 `TimekeeperRiftHandler` 协同。
- `WizardMoment.revive(...)` 负责恢复正常存活状态、移除假死尸体并在复活位置发放 Wathe `CROWBAR`，背包满时走 `offerOrDrop(...)`。成功复活时清空所有魔杖模式的剩余冷却，并与复活阶段统一同步。之后施法按各模式的绝境冷却计时。`WizardMoodTypeHandler` 和 `WizardMovementHandler` 分别接入运行时假心情、移速倍率和体力免消耗。绝境无敌的列车坠落例外在 `WizardDeathHandler` 处理。
- `TimekeeperSnapshots` 捕获魔法少女的玩家与世界组件，尸体封锁随尸体 NBT 恢复。`WizardMoment` 的回溯监听恢复受保护玩家的运行态，重新绑定尸体镜头并同步特效与音乐。永久发放的复活撬棍随背包或地面掉落快照处理。
- 魔法攻击用 `GunShotApi.shouldApplyInnocentRevolverPenalty(...)` 复用左轮误伤判定，在确认死亡后结算扣除心情。魔法驱魔通过 `PsychoModeApi.stop(...)` 结束范围内非无辜玩家的疯魔。杰森无恶不在及魔法驱魔通过各自的 `*BlindnessSprintHandler` 接入 `BlindnessSprintApi`，疾跑许可只匹配已同步且仍实际生效的对应失明实例。
- Wathe 新接口变更后先构建 Wathe 并同步非 sources jar，再构建直接依赖工程。

### 绝境逢生的音乐协调

- `WizardMoment` 在假死等待 2 秒后进入 `MUSIC` 阶段，通过 `WizardWorldComponent` 同步当前世界的播放状态。音乐在 `MUSIC` 和 `REVIVED` 两阶段持续。回溯结束时 `reconcileMusic(...)` 按恢复后的阶段重建播放者集合，客户端以 `hasMusic()` 为统一播放依据。
- `WizardMusicController` 在 `MASTER` 频道循环播放 `wizard.ogg`。亡命徒、影子小丑第四阶段、执照恶棍、杀手皇后、迈尔斯和杰森的曲目控制器查询 `supersedes(...)`，在绝境播放期间停止或跳过相应时刻曲。Wathe 已登记的疯魔背景音乐通过 `PsychoModeClientApi.registerBackgroundSuppression(...)` 让位。新增全场时刻曲时应检查该入口，同时让各自的服务端玩法状态独立推进。
- 正常结算时，`WizardResetHandler` 在 `BEFORE_ROUND_END_SNAPSHOT` 先确认仍存活的已复活魔法少女持有播放权，再清理职业运行态。开启的 `roundEndMusic` 临时标记让客户端在 `STOPPING` 保留当前循环，并随 Wathe 的 `MASTER` 渐弱。黑场时由 `WizardMusicController` 停止循环，`ON_FINISH_FINALIZE` 释放播放权。`ON_BEGIN_INITIALIZE` 清理可能残留的标记。该标记属于结算过渡，位于回溯快照范围之外。直接停局走 `BEFORE_GAME_STOP`，清理当前播放状态。
- 回归时覆盖绝境与亡命时刻或 Wathe 疯魔重叠、真死后其他曲目的恢复、活到结算后的渐弱与黑场停止、手动停局，以及回溯到假死等待前后的音乐和尸镜重建。

## Wathe 门碰撞与体力倍率接入

- Wathe 门、原版类型门、活板门和栅栏门的按玩家放行统一接 `DoorCollisionApi.registerRule(...)`，使用 `Context.type()` 控制门类型。教授只允许 `WATHE`（含金属薄板门、驾驶舱门），杰森允许所有门类。规则须在两端注册并读取已同步的玩家状态，门组状态和锁定仍走 `DoorApi`。
- 修改正常体力消耗量走 `PlayerStaminaApi.registerConsumptionMultiplier(...)`，优先读 `StaminaConsumptionCause` 过滤疾跑、低心情行走或其他能力成本。旧免耗规则先执行，倍率之间累乘，强制扣值保留原值。教授强化的倍率和持续时间都放在 `ProfessorConstants`。
- 在 `AllowPlayerDeath` 中消耗护盾并实际挡下一次伤害后，应使用 Wathe `DeathApi.markShieldAbsorbed(victim)`。免疫、替死与其他死亡转化不标记。教授强化通过 `DeathContext.blockedByShield()` 识别一段被挡伤害，并在现有死亡清理后追加一次相同死因的伤害。
- 更新接口后先构建 Wathe，将新非 sources jar 替换 NoellesRoles `libs` 的同版本依赖，再编译 NoellesRoles；下游 StarryExpress 使用相同的 Wathe 和 NoellesRoles jar。

## Frisk 宽恕机制和球棒调试

- Wathe 新增 `BatAttackApi.HitMode.DEBUG_CUSTOM`。非致死球棒可参照 `roles/frisk/FriskForgiveBatHandler`，普通存活者使用 `CUSTOM`，只有 `isPlayerSpectatingOrCreative` 且非原版旁观的玩家可免蓄力调用自定义命中。两端都保留目标和遮挡校验，不能用 `DEBUG_LETHAL` 调试宽恕。先构建 Wathe 并覆盖四个工程 libs 中的非 sources jar。
- `FriskDeathHandler` 早于普通护盾消费标记。魔术师本人按代理 owner 或 magician_owner 归因，replay_actor 只用于显示。转职由 `FriskConversionHandler` 批量预选并调用分配事件，余额最后覆盖。清理特殊能力时只回收来源明确的临时物品。
- `FriskRewind.Frame` 只在最终帧静默纠正跨过宽恕的正式职业，配合 Wathe recordRoleCorrection 修正回放。勿重发开局物品、心情与金币。参赛名单按局维护，不进回溯。魔术师播放上下文仅在服务端内存里捕获。
- 宽恕时刻是亡命优先规则的例外。亡命时刻和绝境逢生只压制宽恕曲，保留宽恕所有服务端效果。回归应包含皮套反制、同刻多次挡伤、坠车救援、成对转职、回溯跨越转职与回合主动停止。
