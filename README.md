# NoellesRoles 中文说明与开发文档

这是一个基于 Minecraft 1.21.1 Fabric 的 Wathe 扩展职业模组。
它不是独立玩法，而是依赖 Wathe + HarpyModLoader 的职业扩展层，给类狼人杀对局补充更多职业、词条、商店改写、回放文本和客户端表现。

本文档分两部分：
1. 给玩家和服主看的职业总览。
2. 给其他开发者看的注册流程和源码接入方式。

## 依赖与启动

- Minecraft 1.21.1
- Fabric Loader / Fabric API
- Wathe
- HarpyModLoader
- Cardinal Components API
- 语音桥接为可选项，当前源码里已经接了 `voicechat` 入口。

仓库里 `libs` 目录已经放了 Wathe 和 HarpyModLoader 的本地依赖；如果你本地的 Wathe 构建还要求额外训练/语音相关 jar，也要一起放进 `libs`。

## 源码地图

- Fabric 主入口：`src/main/java/org/agmas/noellesroles/Noellesroles.java`，现在只调用 `NoellesRolesBootstrap.init()`，不再承载职业、事件、packet、经济、回放等注册细节。
- 总启动编排：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesBootstrap.java`
- 模组基础标识：`src/main/java/org/agmas/noellesroles/registry/NoellesRolesCore.java`
- 职业 / 词条 id：`src/main/java/org/agmas/noellesroles/registry/NoellesRoleIds.java`
- 职业注册：`src/main/java/org/agmas/noellesroles/registry/NoellesRoleRegistry.java`
- 词条注册：`src/main/java/org/agmas/noellesroles/registry/NoellesModifierRegistry.java`
- 中立细分类注册：`src/main/java/org/agmas/noellesroles/registry/NoellesNeutralRoleCategories.java`，分类所有权与查询 API 位于 HarpyModLoader。
- 死亡原因 id：`src/main/java/org/agmas/noellesroles/registry/NoellesDeathReasons.java`
- 回放 / 托盘 / 床 / 护盾来源事件 id：`src/main/java/org/agmas/noellesroles/registry/NoellesEventIds.java`
- 伪装商店条目：`src/main/java/org/agmas/noellesroles/registry/NoellesFramingShopEntries.java`
- 组件注册：`src/main/java/org/agmas/noellesroles/NoellesRolesComponents.java`
- payload codec 注册：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesPayloadTypes.java`
- 服务端 packet 接收：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesPacketReceivers.java`
- 事件 / tick / 回合清理引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesEventBootstrap.java`
- 经济 / 任务收入引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesEconomyBootstrap.java`
- 停电机制引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesBlackoutBootstrap.java`
- 回放 formatter 注册引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesReplayBootstrap.java`
- Harpy 角色上限引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRoleLimitsBootstrap.java`
- 职业分配总引导：`src/main/java/org/agmas/noellesroles/roleassign/NoellesRolesRoleAssignedBootstrap.java`
- 枪械 / 匕首 / 手雷战斗 API 总引导：`src/main/java/org/agmas/noellesroles/combat/NoellesRolesCombatBootstrap.java`
- 掉落物拾取总引导：`src/main/java/org/agmas/noellesroles/pickup/NoellesItemPickupHandlers.java`
- 死亡保护 / 击杀流程总引导：`src/main/java/org/agmas/noellesroles/death/NoellesRolesDeathBootstrap.java`
- 体力与移动速度修正总引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesMovementBootstrap.java`
- Wathe 玩家组件选择性同步：`poison/NoellesPoisonSyncHandler` 只负责聚合与刷新，制毒师、医师、酒保分别在自己的 `roles/<role>/<RoleName>PoisonSyncHandler` 注册目标毒药观察规则，不恢复全员广播
- 毒药观察权限在通用服务端入口注册，职业分配结束后补发已有目标；不触发分配事件的 soft 转职、死亡和回溯由 Wathe 每秒检查权限变化，权限未变化不发包。该缓存只属于网络连接，不加入时停快照。详见 Wathe `README_PLAYER_COMPONENT_SYNC_API.md`。
- 动态心情类型总引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesMoodTypeBootstrap.java`，负责注册魔法少女复活后的假心情规则。
- 结算阵营迁移总引导：`src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesRoundEndBootstrap.java`（当前为空，预留职业/词条分类接入）
- 商店总引导：`src/main/java/org/agmas/noellesroles/shop/NoellesRolesShopBootstrap.java`
- 玩家碰撞总引导：`src/main/java/org/agmas/noellesroles/collision/NoellesPlayerCollisionHandlers.java`
- 物品：`src/main/java/org/agmas/noellesroles/item/`
- Wathe 战斗 API：`GunShotApi`、`KnifeAttackApi`、`KnifeCooldownApi`、`GrenadeApi`、`WeaponTargetingApi`
- 职业逻辑：`src/main/java/org/agmas/noellesroles/roles/<role>/`
- 客户端：`src/client/java/org/agmas/noellesroles/client/`
- 客户端 Fabric 主入口：`src/client/java/org/agmas/noellesroles/client/NoellesrolesClient.java`，只负责初始化编排。
- 客户端职责 bootstrap：`src/client/java/org/agmas/noellesroles/client/bootstrap/`
- 客户端按键和左键预攻击：`src/client/java/org/agmas/noellesroles/client/input/`
- 客户端物品显示与输入：`src/client/java/org/agmas/noellesroles/client/items/`
- 客户端外观缓存：`src/client/java/org/agmas/noellesroles/client/appearance/`
- 杰森客户端雾效 provider：`src/client/java/org/agmas/noellesroles/client/roles/jason/JasonAbilityFogHandler.java`
- 杰森无恶不在：每累计 5 秒给仍存活的平民/义警 25 金币；正常或附身状态的灵术师可看见杰森移动提示红粒子，灵魂出窍时改为直接看见杰森并以职业色被动透视。
- 黑客技能冷却清理通过 Wathe `PsychoModeApi.clearRegisteredProfileCooldowns` 覆盖所有已登记 `cooldownItem` 的疯魔 profile，不再只清原生 `PSYCHO_MODE` 图标。
- 通用 HUD 注册入口：`src/client/java/org/agmas/noellesroles/client/hud/NoellesHudHandlers.java`
- 通用 HUD 辅助：`src/client/java/org/agmas/noellesroles/client/hud/NoellesHudSupport.java`
- 低心情幻觉手持物预留注册：`src/client/java/org/agmas/noellesroles/client/mood/NoellesPsychosisHandlers.java`
- 客户端移动表现总引导：`src/client/java/org/agmas/noellesroles/client/movement/NoellesClientMovementBootstrap.java`
- 准心图标注册入口：`src/client/java/org/agmas/noellesroles/client/crosshair/NoellesCrosshairHandlers.java`
- 物品描述与冷却注册：`src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientItemBootstrap.java`，接入 Wathe `ItemTooltipApi`
- 职业状态 HUD：`src/client/java/org/agmas/noellesroles/client/roles/<role>/*StatusHud.java`
- 职业准心图标：`src/client/java/org/agmas/noellesroles/client/roles/<role>/*Crosshair.java`
- 词条固定 HUD：`src/client/java/org/agmas/noellesroles/client/hud/modifiers/<modifier>/*Hud.java`
- 背包按钮注册入口：`src/client/java/org/agmas/noellesroles/client/inventory/NoellesInventoryButtons.java`
- 背包按钮共享工具：`src/client/java/org/agmas/noellesroles/client/inventory/NoellesInventoryButtonSupport.java`
- 职业背包按钮：`src/client/java/org/agmas/noellesroles/client/ui/roles/<role>/*InventoryButtons.java`
- 词条背包按钮：`src/client/java/org/agmas/noellesroles/client/ui/modifiers/<modifier>/*InventoryButtons.java`
- 按所有者拆分的职业 / 词条 / 共享资源：`src/main/owned-resources/roles|modifiers|shared/<id>/`
- 不进入最终 jar 的美术源文件和历史资源：`resource-sources/`
- mixin：`src/main/java/org/agmas/noellesroles/mixin/` 和 `src/client/java/org/agmas/noellesroles/client/mixin/`

### 客户端入口与职责拆分

当前 `NoellesrolesClient.java` 只负责调用客户端职责模块，不再堆积职业逻辑、物品清单、网络 receiver、每帧 tick、实体渲染器或客户端临时状态。新增客户端功能应按下列边界放置：

- 职业能力、状态机、音乐、相机和职业专属视觉：`client/roles/<role>/`。
- 职业心情外观、疯魔图层和动画贴图定位见 [心情 HUD 与动画接入](#心情-hud-与动画接入)。
- 词条状态和固定 HUD：`client/modifiers/<modifier>/`、`client/hud/modifiers/<modifier>/`。
- 公共能力键、能力键分发和左键预攻击：`client/input/`。
- 物品颜色、Tooltip、动态 Tooltip、模型谓词和物品模式切换：`client/items/`。
- 客户端注册编排：`client/bootstrap/`，其中 `NoellesClientTickBootstrap` 只调度 tick，`NoellesClientResetHandler` 只负责 JOIN / DISCONNECT 清理。
- 原始皮肤、伪装和疯狂观察者随机映射缓存：`client/appearance/`；这些是纯客户端缓存，不加入时停者快照。

职业或物品的具体判定不能重新写回 bootstrap；bootstrap 只维护注册顺序和职责调用。外部扩展读取 NoellesRoles 公共能力键时使用：

```java
NoellesClientKeybindings.getAbilityBind()
```

旧的 `NoellesrolesClient.abilityBind`、`targetBody`、`LOCAL_PLAYER_ORIGINAL_SKIN_TEXTURES` 和 `SHUFFLED_PLAYER_ENTRIES_CACHE` 已移除。NoellesRoles 客户端 API 发生变化后，必须先构建 NoellesRoles，再将最新非 sources jar 复制到扩展的 `libs` 目录并重新编译扩展，避免运行时出现 `NoSuchFieldError` 或 `NoSuchMethodError`。

NoellesRoles 的职业或词条如果需要让本地观察者脑补目标手持指定/随机物品或手臂姿势，应使用 Wathe 的 `dev.doctor4t.wathe.api.client.mood.PsychosisItemApi`。当前 `NoellesPsychosisHandlers` 仅提供空注册入口，后续按职业/词条拆分 provider，并通过 priority 控制覆盖：高于 Wathe 默认 priority 0 的规则优先，低于或等于 0 的规则只在默认幻觉未处理时生效。该能力仅改变客户端视觉，不改变真实物品、服务端交互或攻击判定；特殊存活授权的 spectator/creative 仍会看到幻觉，普通死亡旁观则由 Wathe 自动清理。

## 物品描述与冷却 Tooltip

NoellesRoles 的普通物品已经统一接入 Wathe
`dev.doctor4t.wathe.api.client.tooltip.ItemTooltipApi`。`NoellesClientItemBootstrap#register()`
调用 `registerItems(...)` 批量登记物品；API 自动读取 `item.noellesroles.<path>.tooltip`，保留翻译中的
`\n` 多行说明，并在存在原版物品冷却时添加标准红色读秒。

读秒取当前客户端冷却条目的 `endTick - tick`，不再用 `GameConstants.ITEM_COOLDOWNS` 中的默认总时长
乘 `getCooldownProgress()`。因此赏金手枪的 30/15/45 秒、狙击枪的 30/2/4 秒、职业开局冷却、
`GunShotApi` 修正和猎刀临时冷却都会按本次真实时长显示。默认冷却表仍用于服务端施加玩法冷却，不能
删除，但不得再用它推算 tooltip。

疯魔法杖攻击速度和时停者怀表使用 `ItemTooltipApi.registerAppender(...)`：前者追加动态数值，后者
因为三种模式冷却不走原版 `ItemCooldownManager`，才读取 `TimekeeperPlayerComponent`。不要重新创建
`NoellesRolesItemToolTip`、扩展自己的全局 `ItemTooltipCallback`，也不要为了区分冷却来源恢复已经删除的
强盗、刺客、制毒师、弹簧陷阱 tooltip 组件或在其他职业组件中增加 `*CooldownSource` 字段。

## 资源目录与所有权规则

NoellesRoles 的职业与词条资源不再全部堆在 `src/main/resources/assets/noellesroles` 的公共目录中。源码里按“主要设计所有者”拆分：

```text
src/main/owned-resources/
├─ roles/<role_id>/
│  └─ assets/noellesroles/...
├─ modifiers/<modifier_id>/
│  └─ assets/noellesroles/...
└─ shared/<system_id>/
   └─ assets/noellesroles/...
```

例如追忆者的狙击枪、子弹、Mood HUD 和召回准心都在：

```text
src/main/owned-resources/roles/rememberer/assets/noellesroles/
```

`build.gradle` 会把每个 `<scope>/<owner>` 目录加为独立资源根。因此上面的模型在最终 jar 中仍是 `assets/noellesroles/models/item/sniper_rifle.json`，物品 id、模型 id、声音事件、粒子 id 和旧资源包覆盖路径不会因源码归档而改变。构建使用 `DuplicatesStrategy.FAIL`，两个所有者输出同一运行时路径时会直接报错，不会静默覆盖。

归属时按下列顺序判断：

1. 为某个职业设计的物品、HUD、皮肤、声音、粒子或着色器，放到 `roles/<role_id>`。其它职业能够偷取、复制或临时使用它，不会改变主要所有者。
2. 专属某个词条的资源放到 `modifiers/<modifier_id>`。
3. 本身就是多职业共同机制的资源才放到 `shared/<system_id>`，例如 `shared/framing`。
4. `lang/*.json`、`sounds.json`、`icon.png`、`assets/minecraft/font/default.json`、`data` 标签和 Fabric / Mixin 清单是全局入口，继续留在 `src/main/resources`。

`.png.mcmeta` 必须和对应 PNG 放在同一所有者的同一运行时目录中。`.bbmodel`、编辑用 MP3 和已无运行时引用但仍需保留的历史资源放在 `resource-sources/`；该目录不是 Gradle 资源根，不会进入 jar。

## 阵营规则

当前源码里角色注册仍然沿用 Wathe 的 `Role` 结构，但阵营已经可以显式声明。

`Role` 的核心构造参数是：
- `Identifier`
- `color`
- `isInnocent`
- `canUseKiller`
- `MoodType`
- `maxSprintTime`
- `canSeeTime`

推荐新职业直接使用：
- `WatheRoles.registerCivilianRole(...)`
- `WatheRoles.registerKillerRole(...)`
- `WatheRoles.registerNeutralRole(...)`
- `WatheRoles.registerVigilanteRole(...)`

不要再只靠 `isInnocent/canUseKiller` 去猜阵营。当前 HarpyModLoader 会优先按 `role.getFaction()` 分池和结算。

注意：
- `Faction.NEUTRAL` 是真正的中立阵营。
- 杀手中立、普通中立、独立中立只是 Harpy 扩展层细分类，不等于 Wathe 的真实 `Faction`。NoellesRoles 在 `NoellesNeutralRoleCategories` 注册职业，所有玩法通过 Harpy `NeutralRoleCategoryApi` 查询，不再导出本地集合。

当前注册关系：Vulture、Jester、Executioner、Dreamer、Hacker、Killer Queen 属于杀手中立；Amnesiac、Initiate 属于普通中立；Arsonist、Convener、Thief、Licensed Villain、Shadow Jester、Outlaw 属于独立中立。杀手中立默认由 Harpy 提供“存活杀手本能显示目标职业色”和单向“杀手同伙”；Mimic 仍是 NoellesRoles 自己的伪同伙特例，Hacker、Executioner、Killer Queen 的双向同伙资格也继续由各自 handler 维护。

## 职业总览

### 杀手阵营

- 造尸怪（`corpsemaker`）
- 潜行者（`stalker`）
- 附体师（`controller`）
- 炸弹客（`bomber`）
- 强盗（`robber`）
- 刺客（`assassin`）
- 变形怪（`morphling`）
- 魔术师（`magician`）
- 杰森（`jason`）
- 交换者（`swapper`）
- 幻灵（`phantom`）
- 洗脑师（`brainwasher`）
- 亡语杀手（`the_insane_damned_paranoid_killer`）

### 杀手侧中立

- 狂信者（`jester`）
- 仇杀客（`executioner`）
- 秃鹫（`vulture`）

### 平民阵营

- 典狱长（`conductor`，源码注释里也叫列车长）
- 记者（`awesome_binglus`）
- 工程师（`engineer`）
- 酒保（`bartender`）
- 风灵师（`winder`）
- 灵术师（`spiritualist`）
- 灵媒（`medium`）
- 接线员（`operator`）
- 大嗓门（`noisemaker`）
- 巫毒师（`voodoo`）
- 调查官（`trapper`）
- 演尸官（`coroner`）
- 回溯者（`recaller`）
- 先知（`prophet`）
- 圣母（`goddess`）
- 天使（`angel`）
- 胆小鬼（`coward`）
- 追忆者（`rememberer`）
- 时停者（`timekeeper`）
- 服务员（`waiter`）
- 模仿者（`mimic`）

### 义警阵营

- 更好的义警（`better_vigilante`）
- [魔法少女](#魔法少女绝境逢生与-wathe-接口)（`wizard`）

### 附加词条

- 小孩子（`tiny`）
- 变色龙（`chameleon`）
- 猜测者（`guesser`）
- 盗墓者（`graverobber`）
- 羽化者（`feather`）

## 职业机制与源码实现

### 杀手阵营

- 造尸怪：能伪造尸体、假身份和假死因；源码入口是 `CorpsemakerC2SPacket`、`CorpsemakerAbility` 和 `CorpsemakerRoleAssignedHandler`，尸体快照通过 Wathe `PlayerBodyInfoApi.initializeSynthetic(...)` 写入，回放继续使用 `NoellesEventIds.CORPSEMAKER_FORGED_BODY_EVENT`。
- 潜行者：三阶段成长，靠凝视攒能量，二阶段拿刀，三阶段进入处刑突进；核心状态都在 `StalkerPlayerComponent`，技能包在 `StalkerGazeC2SPacket` / `StalkerDashC2SPacket`，免死在 `StalkerDeathProtectionHandler`，商店动态切换在 `StalkerShopHandler`。
- 附体师：通过 `ControllerPossessC2SPacket` 选人，`ControllerPossessAbility` 交换位置并给目标隐身和缓落，`ControllerPlayerComponent` 负责附体计时、伪装目标和一次性护甲，`ControllerDeathProtectionHandler` 负责挡一次死，`ControllerDeathHandler` 在 DeathApi 流程里解除附体并结算目标连锁，客户端 mixin 负责输入与显示。
- 炸弹客：`TimedBombItem` 会把活动炸弹放到目标身上，`BomberPlayerComponent` 维护静默期、滴滴期、传递和爆炸，`BomberDeathHandler` 在真实死亡后补结算和清理，`NoellesRolesTrayEffects` 与 `NoellesRolesBedEffects` 支持把炸弹埋进托盘和床。
- 强盗：`RobberGunHandler` 通过 Wathe `GunShotApi` 完整接管强盗手枪开火，命中后按目标阵营决定保留、掉左轮或消失；`RobberShopHandler` 改写默认杀手商店，`RobberRoleAssignedHandler` 开局发强盗手枪和撬棍。
- 刺客：`BayonetItem` + `AssassinPlayerComponent` + `AssassinBayonetAttackMixin` / `AssassinBodySpawnHandler` 实现无声刺杀、击退和隐藏尸体；隐藏尸体通过 `AssassinTargetVisibilityHandler` 接入 Wathe `TargetVisibilityApi`；`AssassinGunHandler` 接管无声左轮，`AssassinGrenadeHandler` 通过 `GrenadeApi` 实现无声手雷，`AssassinShopHandler` 负责刺刀、冷却刷新和商店改写。
- 变形怪：`MorphlingMorphAbility` 和 `MorphlingPlayerComponent` 负责变形成任意存活玩家、变形时长和冷却，选人包复用统一的 `MorphC2SPacket`。
- 魔术师：先录一段玩家操作，再用播放实体重放；`MagicianPlayerComponent` 存录像，`MagicianPlaybackManager`、`MagicianPlaybackEntity`、`MagicianServerHooks` 执行回放；`MagicianGunHandler`、`MagicianKnifeHandler`、`MagicianGrenadeHandler` 分别通过 Wathe 枪/刀/手雷 API 处理目标与播放体命中，`MagicianPlaybackDeathHandler` 通过 `DeathApi` 改写播放体击杀归属，其余交互时间线才保留窄 mixin。
- 交换者：`SwapperC2SPacket` 加 `SwapperAbility` 先选两人，再按随机延迟交换位置，执行结果也会写回放。
- 幻灵：`PhantomAbility` 提供短时隐身，`PhantomPlayerComponent` 管倒计时，`PhantomConstants` 控制 35 秒隐身和 90 秒冷却。
- 洗脑师：`BrainwasherAbility` 能把目标平民洗成随机杀手角色，成功后清商店并广播；`BrainwasherRoleAssignedHandler` 只负责开局冷却初始化。
- 亡语杀手：默认被 `shitpostRoles` 关闭时自动禁用；源码上主要接语音聊天和疯狂观察视觉表现，核心入口是 `NoellesrolesVoiceChatPlugin`、`InsaneObserverAppearanceHandler` 和 `NoellesRolesConfig.insanePlayersSeeMorphs`。
- 杰森：核心状态由 `JasonWoundManager`、`JasonAbilityManager`、`JasonAbilityPlayerComponent` 和 `JasonPsychoHandler` 管理；投掷武器、倒地救治、油桶燃烧、杰森模式和“无恶不在”能力分别按职业包拆分。无恶不在的客户端雾效通过 `JasonAbilityFogHandler` 接入 Wathe `FogOverrideApi`，兼容 Sodium + Iris shaderpack。

### 杀手侧中立

- 狂信者：开局拿假匕首、假左轮和撬棍，`JesterRoleAssignedHandler` 只做发物品；`JesterDeathProtectionHandler` 保留 psycho 无敌窗口，`JesterGunTargetHandler` 和 `JesterItemPickupHandler` 分别负责假枪目标与掉落物禁拾。
- 仇杀客：`ExecutionerPlayerComponent` 负责目标，server tick 会在目标失效后重选；`ExecutionerDeathHandler` 通过 `DeathApi` 处理目标达成后的转职，`ExecutionerBackfireDeathHandler` 和 `ExecutionerGunPenaltyHandler` 处理误杀反噬和射击锁定。
- 秃鹫：`VultureRoleAssignedHandler` 会按当前人数算需要吞多少尸体，`VultureAbility` 吞尸后累计进度，达标后随机转成一个未禁用的杀手角色并发 200 金币，尸体状态记录在 `VulturePlayerComponent`。

### 平民阵营

- 典狱长：`ConductorRoleAssignedHandler` 开局发万能钥匙、开锁器和假左轮，`MasterKeyTrainDoorMixin`、`MasterKeySmallDoorMixin` 让钥匙能开火车上各种门，`ShouldDropOnDeath` 保证死亡掉落。
- 记者：`AwesomeBinglusRoleAssignedHandler` 直接发 12 张纸条和撬棍，这是一个默认关闭的搞笑职业。
- 工程师：`ToolboxItem` 负责修门，`CaptureDeviceItem` 负责定点拘束并生成报告，`PowerRestorationItem` 通过 Wathe `BlackoutApi.restorePower` 消除停电；`EngineerShopHandler` 把这三件东西接进商店。
- 酒保：`BartenderPlayerComponent` 追踪防御瓶充能和护甲，`BartenderDeathProtectionHandler` 把护甲当一次免死，`DefenseVialApplyMixin`、`PoisonToHealsMixin` 和 `CocktailItemMixin` 改酒和毒的处理。
- 风灵师：`WinderPlayerComponent` 记录已选目标和漂浮状态，`WinderAbility` 开关漂浮，`WinderTargetAbility` 负责选人，`WindMarkPlayerComponent` 负责风印记，`WinderShopHandler` 卖风弹和风印。
- 灵术师：`SpiritualistAbility` 一枚 G 键分出“出窍 / 附身 / 结束”几种行为，`SpiritualistPlayerComponent` 是主状态中心，`SpiritualistHostComponent` 保存被附身者状态，`SpiritualistManager` 负责控制输入、视角、回写背包、语音转发和结束冷却，`SpiritualistDeathProtectionHandler` 负责免死；脱体本体的玩家碰撞通过 Wathe `PlayerCollisionApi` 返回 `NO_COLLISION`，附身本体的不可见/不可选中/不可交互通过 `TargetVisibilityApi` 处理，只有原版投射物命中仍保留一个窄 mixin 兜底。
- 灵媒：`MediumManager` 驱动邀请、7 秒过渡、控制权交接和幂等解除；`MediumBody` 负责借用/归还背包、心情、毒、体力和物品冷却；`MediumRules` 通过 Wathe `PlayerParticipationApi` 将有效职业临时解析为平民，但保留原始职业供结算，并把任务收益归给灵媒；`MediumRewind` 原子保存附身会话并防止回溯只恢复一方；`MediumReplay` 登记申请、接受、接管、解除和替死回放。常量集中在 `MediumConstants`，客户端选人、HUD、外观与网络状态分别位于 `client/ui/roles/medium`、`client/roles/medium` 和 `packet/role/medium`。
- 接线员：`OperatorAbility`、`OperatorPlayerComponent` 和 `OperatorCommunicationManager` 负责把两个人接通或把某个人广播出去，持续时间、成功冷却和失败冷却都在 `OperatorConstants`。
- 大嗓门：`NoisemakerGlowC2SPacket` 点亮目标，`NoisemakerPlayerComponent` 管主动技能冷却，`NoisemakerGlowTargetComponent` 负责追踪发光结束并补回放事件，`NoisemakerBodySpawnHandler` 让自己死亡后的尸体也会发光。
- 巫毒师：`VoodooTargetAbility` 负责选人，`VoodooDeathHandler` 在 `DeathApi` 死亡流程里把目标一起杀掉；默认配置下只有“有击杀者的死亡”会触发，是否允许自然死亡触发由 `voodooNonKillerDeaths` 控制。
- 调查官：`RoleMineItem` 放角色检测器，`TrapperShopHandler` 只卖这个核心道具，客户端 HUD 和目标提示优先走 Wathe `HudOverlayApi` / `RoleNameHudApi`。
- 演尸官：`CoronerPlayerComponent` 保存伪装、尸体检查记录和金币，`CoronerMorphAbility` 负责变形目标，`CoronerExamineRewardMixin` 在靠近尸体时自动结算奖励，尸体死因和身份提示走 `RoleNameHudApi.registerExtraHud(...)`。
- 回溯者：`RecallerAbility` 先存点位，再花钱传送，`RecallerPlayerComponent` 和 `RecallerShopHandler` 负责位置、冷却和商店，末影珍珠投掷也会被记录进回放。
- 先知：`CrystalBallItem` 负责 0.1 秒标记目标，`ProphetAbility` 花 125 金揭露角色，`ProphetDeathProtectionHandler` 给被揭露者一层巫毒免疫，`ProphetShopHandler` 只卖水晶球。
- 圣母：`GoddessAbility` 把目标洗成随机平民角色，清空商店并发左轮，`GoddessRoleAssignedHandler` 只做分配时的冷却初始化。
- 天使：`AngelAbility` 在“安抚”和“守护”间切换，`AngelPlayerComponent` 保存守护目标和安抚粒子状态，`AngelDeathProtectionHandler` 会让守护目标死时天使代死，`AngelConstants` 控制 30 秒守护、90 秒安抚和 2 格贴身判定。
- 胆小鬼：`CowardPlayerComponent` 按周围危险调心情和感官反馈，`SedativePlayerComponent` 管镇静状态和过量死亡，`CowardShopHandler` 卖镇静试剂，`CowardGunCooldownHandler`、`CowardFovMixin`、`CowardCameraMixin` 和 `SedativeTrayViewMixin` 调整左轮冷却、视野和托盘行为。
- 追忆者：`RemembererInteractionHandler` 负责摸取回忆书，`RemembererPlayerComponent` 管回忆和狙击冷却，`RemembererSniperManager`、`SniperRifleItem`、`SniperRifleBulletItem` 实现狙击枪，`RemembererReplayBookBuilder` 负责把三分钟内的事件写成书。
- 时停者：`TimekeeperPlayerComponent` 保存光阴收入计时、怀表三模式冷却、回溯保护和时间狭缝状态；`TimekeeperWorldComponent` 每 4 tick 采样一次局内快照，保留 120 秒历史并按 30 秒深度倒放；`TimekeeperSnapshots` 负责恢复玩家运行态、背包、物品冷却、尸体、掉落物、门/火等可控状态，后续新增组件时必须同步检查它的快照清单。
- 服务员：`WaiterInteractionHandler` 判断玩家当前缺什么并递送，`WaiterShopHandler` 提供随机饮品、食物、药水、吧凳、钓鱼竿、唱片、篝火、烟熏炉、睡袋和书，`WaiterConstants` 里集中定义互动距离、价格和奖励。
- 模仿者：`MimicRoleAssignedHandler` 只发假匕首，但杀手侧会把它当同伙看；`MimicBackfireDeathHandler` 在无辜者被推下列车时反噬自己，`MimicCohortTargetHudHandler` 和 `MimicInstinctHandler` 负责杀手视角提示。

### 义警阵营

- 更好的义警：`BetterVigilanteRoleAssignedHandler` 只发一颗手雷，能否进入池由 `Harpymodloader.setRoleMaximum(BETTER_VIGILANTE, vigilanteSlots >= 4 ? 1 : 0)` 动态控制，默认还会被 `shitpostRoles` 关闭。
- 魔法少女的施法与绝境逢生由 `WizardSpells`、`WizardWorldComponent` 和 `WizardMoment` 处理，数值集中在 `WizardConstants`。

### 附加词条

- 小孩子：只允许给变形怪，靠 `EntityAttributes.GENERIC_SCALE` 缩小模型。
- 变色龙：走 `ChameleonPlayerComponent` 和客户端 mixin，重点是外观伪装。
- 猜测者：`GuessC2SPacket` + `GuesserAbility`，可以猜平民职业，猜错以后按配置走 `none / death / explode`，是否允许平民拿到它由 `allowCivillianGuessers` 决定。
- 盗墓者：当前主要是给尸体相关 HUD 和验尸视图开权限，尸体提示由演尸官/盗墓者共享的 `RoleNameHudApi` provider 判断权限。
- 羽化者：只要任意一方带这个词条，就通过 Wathe `PlayerCollisionApi` 返回 `VANILLA_PUSH`，不会吃 Wathe 的实体墙阻挡，但保留原版玩家轻微推挤。

## 通用系统

### Wathe 门组 API 接入

NoellesRoles 中会改变 Wathe 门状态的逻辑统一使用 `dev.doctor4t.wathe.api.door.DoorApi`。双门虽然有两个方块实体，但必须作为一个门组提交明确目标状态，不能再分别写 `blasted/jammed/closeCountdown` 或逐侧调用 `toggle()`。

- `ToolboxItem` 使用 `DoorApi.repair(..., RepairMode.CLOSE)`，点击任意一侧都会修复并关闭整组门。
- `LichAbility` 先按门组去重；任意一侧被撬坏时整组修复关闭，否则整组关闭并刷新 30 秒锁定。同一个双门组不会在一次技能中先修复又锁上。
- `ColorfulAxeItem` 和 `MyersPlayerComponent` 使用 `DoorApi.pryOpen`，双门两侧都会永久打开。
- kinssaba 扳手有意保留不同表现，使用 `RepairMode.OPEN_THEN_AUTOCLOSE`，修复后整组打开并恢复 Wathe 默认自动关门倒计时。
- 时停者仍按 Wathe 门方块实体 NBT 保存精确历史状态；所有新门状态入口必须保证快照捕获前双门已经一致。

门 API 的完整状态优先级、服务端边界和回归清单见 Wathe `README_DOOR_API.md`。

- `Noellesroles.java` 现在只是 Fabric entrypoint，唯一职责是调用 `NoellesRolesBootstrap.init()`。
- `NoellesRolesBootstrap.java` 负责维护初始化顺序，把配置、物品、实体、托盘/床效果、回放、商店、经济、事件和 packet 引导串起来。
- `NoellesRolesCore.java` 保存 `MOD_ID`、日志器和 `Identifier` 工具方法，避免再把入口类当公共常量仓库。
- `NoellesRoleIds.java` 保存所有职业 / 词条稳定 id；新增 id 先放这里。
- `NoellesRoleRegistry.java` 保存所有 `Role` 实例和 Wathe 显式阵营注册；新增职业不要再写进 `Noellesroles.java`。
- `NoellesModifierRegistry.java` 保存 Harpy 词条注册。
- `NoellesNeutralRoleCategories.java` 只负责把本模组职业登记进 Harpy 公共中立分类；跨系统共享查询使用 `NeutralRoleCategoryApi`。
- `NoellesDeathReasons.java` 保存 NoellesRoles 专属死亡原因 id。
- `NoellesEventIds.java` 保存回放事件、托盘/床效果和护盾来源 id。
- `NoellesRolesPayloadTypes.java` 负责注册自定义 payload codec。
- `NoellesRolesPacketReceivers.java` 负责注册服务端 packet receiver，并把旧的按职业能力分发逻辑集中在 packet 层。
- `NoellesRolesEventBootstrap.java` 负责事件监听、server tick、回合清理和 Harpy 禁用职业配置同步；其中人数相关动态上限包括 `Mimic`、`Vulture`、`Hacker`、`Drugmaker` 和 `Better Vigilante`。
- `HackerRoleAssignmentRules.java` 通过 Harpy `RoleAssignmentApi` 注册 Hacker / Mimic 同局互斥，不再使用 Harpy 分配方法 mixin。
- `InitiateRoleAssignmentRules.java` 通过 Harpy 阶段结束回调补齐第二名初学者，保留“随机只抽一个名额、成对落地”的旧玩法。
- `LoversModifierAssignmentRules.java` 和 `DualPersonalityModifierAssignmentRules.java` 通过 Harpy 词条公告前生命周期回调消费强制配对，并在公告显示前清理随机残留。
- `NoellesPlayerCollisionHandlers.java` 负责玩家碰撞 API 总入口，只调用各职业 / 词条自己的碰撞 handler；当前包含灵术师脱体本体和 FEATHER。
- `NoellesRoleLimitsBootstrap.java` 负责开服时的静态 Harpy 上限，例如 `Conductor`、`Executioner`、`Jester`、`Dreamer`、`Starstruck` 等默认最大生成数。
- `NoellesRolesComponents.java` 负责把所有 CCA component 和 world component 一次性注册进去。
- `TimekeeperWorldComponent.java` 负责时停者世界级快照历史、回溯游标、保护名单和回溯播放。
- `TimekeeperRiftHandler.java` 负责时间狭缝入口、动态失效检测，以及“狭缝玩家不应继续阻塞胜利结算”时的提前收束。
- `TimekeeperSnapshots.java` 负责把 Wathe / Noelles 的内置可回溯运行态写成快照并恢复；外部扩展应通过 `TimekeeperSnapshotApi` 注册玩家组件、世界组件或非 CCA participant，否则回溯时该组件会停留在“回溯前未来状态”。
- `NoellesRolesRoleAssignedBootstrap.java` 负责统一监听 `ModdedRoleAssigned`，先写通用能力冷却，再按固定顺序分发到各职业。
- `NoellesRolesCombatBootstrap.java` 负责统一接入 Wathe `GunShotApi`、`KnifeAttackApi`、`KnifeCooldownApi` 与 `GrenadeApi`，只调用各职业 / 词条 / 物品自己的 handler。
- `NoellesItemPickupHandlers.java` 负责统一调用 Wathe `ItemPickupApi` 的职业 / 词条拾取 handler，不承载具体职业判断。
- `NoellesRolesDeathBootstrap.java` 负责统一监听 `AllowPlayerDeath` 并接入 Wathe `DeathApi`，保持“先保命，再强制放行，再反噬”和“死亡阶段按优先级执行”的顺序。
- `NoellesRolesMovementBootstrap.java` 负责统一接入 Wathe `PlayerStaminaApi` / `PlayerMovementApi`，把各职业 / 词条的体力、加速、减速和覆盖规则聚合到一起。
- `NoellesRolesMoodTypeBootstrap.java` 只编排各职业 / 词条的 `*MoodTypeHandler.init()`；当前没有具体转换规则，不会改变现有职业。
- `NoellesRolesRoundEndBootstrap.java` 只编排各职业 / 词条的 `*RoundEndHandler.init()`；当前没有具体迁移规则，不会改变现有结算。
- `NoellesRolesShopBootstrap.java` 负责固定商店、动态商店和默认杀手商店改写。
- `NoellesRolesShops.java` 负责支付、物品交付、特殊道具瞬发结算和购买回填。
- `NoellesRolesEconomyBootstrap.java` 负责金币 HUD、任务收入、被动收入和经济类词条接入。
- `NoellesRolesBlackoutBootstrap.java` 负责接入 Wathe `BlackoutApi`，当前把杀手侧中立注册为停电夜视、独立中立注册为停电失明；后续具体职业特殊规则要拆到对应 `roles/<role>/*BlackoutHandler` 再由这里调用。
- `NoellesRolesTrayEffects.java` 和 `NoellesRolesBedEffects.java` 负责把炸弹、毒药、镇静等逻辑接进托盘和床。
- `NoellesRolesReplayBootstrap.java` 负责把 NoellesRoles 的事件 id 注册到 Wathe 回放系统。
- `NoellesRolesReplayFormatters.java` 负责把 NoellesRoles 的专属事件翻译成回放文本。
- `NoellesrolesVoiceChatPlugin.java` 负责语音聊天桥接，主要给接线员、附身和亡语杀手这类职业用。
- `JasonAbilityManager.java` 负责无恶不在服务端状态机、冷却、退出过渡、惊吓和回合清理；`JasonAbilityFogHandler.java` 负责客户端三类雾距和进入/退出过渡。
- `NoellesHudHandlers.java` 是客户端通用屏幕 HUD 总注册入口，只负责调用各职业 / 词条自己的 `register()` 和少量实体名牌 provider。
- `NoellesHudSupport.java` 负责复用 Wathe `HudOverlayApi` 的存活职业注册、右下角文字绘制和玩家名兜底。
- `NoellesClientMovementBootstrap.java` 负责客户端移动相关表现的聚合入口，当前主要给双重人格等需要本地提示的规则使用。
- `NoellesCrosshairHandlers.java` 是客户端准心图标总注册入口，只负责调用各职业自己的 `*Crosshair.register()`。
- `NoellesInventoryButtons.java` 是客户端背包按钮总注册入口，只负责调用各职业自己的 `*InventoryButtons.register()`。
- `NoellesInventoryButtonSupport.java` 负责复用 Wathe `InventoryButtonApi` 的注册、分页、在线玩家和头像列表辅助。
- `GameEvents.ON_FINISH_FINALIZE` 会在回合结束时清理交换者延迟交换、隐藏尸体、魔术师播放实体、飞斧、角色装置和捕捉装置，防止影响下一局。

## Wathe 心情任务 API 接入方式

NoellesRoles 的心情任务逻辑应优先使用 Wathe `MoodTaskApi`，不要直接 mixin `PlayerMoodComponent`。

- 新增任务定义用 `MoodTaskApi.registerTask(...)`，再由 `NoellesRolesMoodTaskBootstrap` 调用对应职业或词条自己的 `*MoodTaskHandler.init()`。
- 主动发放随机任务用 `assignRandomTask` / `assignRandomTasks`，指定任务用 `assignTask(player, taskId)`。
- Wathe 的固定心情阈值模式仍只会按原有心情档位自动补到最多 3 个任务；世界的动态槽位可以设置为高于 3，但高出的槽位只适用于 Wathe 随机事件模式和扩展主动发放。
- 随机事件模式的首个自动任务仍使用 `TIME_TO_FIRST_TASK`，之后的随机发放由 `INTERNAL_RANDOM_EVENT` 标识；扩展需要区分首个冷却、随机事件和低心情补槽时，应按 `AssignmentSource` 分支处理。
- 如果职业要阻止 Wathe 自动刷任务、随机事件、低心情补槽、外部随机发放或指定发放，用 `MoodTaskApi.registerAssignmentRule(...)`，并按 `AssignmentSource` 判断来源。
- 不要在 server tick 里等任务出现在 HUD 后再 `removeTask`。这种做法会让客户端看到任务闪现。影子小丑的第一阶段任务节奏见 `roles/shadow_jester/ShadowJesterTaskHandler.java`：它只允许自己 guard 包住的随机发放，其余发放在进入任务栏前就被拒绝。
- 任务完成后的收益和副作用用 `TaskCompletionApi.AFTER_TASK_COMPLETE`、任务收入 provider、任务收入规则或 `MoodTaskApi.registerCompletionRule(...)`。

## Harpy 分配 API 接入方式

NoellesRoles 现在不再通过 mixin Harpy 私有分配方法来做同局互斥、绑定生成或强制词条配对。相关逻辑统一走 `org.agmas.harpymodloader.api.assignment`，并按职业 / 词条拆到自己的小类里，再由 `NoellesRolesBootstrap.init()` 调用。

当前已经迁移的入口：

- `roles/hacker/HackerRoleAssignmentRules.java`：`RoleAssignmentApi.registerMutualExclusion(...)`，在 `CIVILIAN_REPLACEMENT` 阶段阻止 Hacker 和 Mimic 同局随机生成。
- `roles/initiate/InitiateRoleAssignmentRules.java`：`RoleAssignmentApi.registerAfterPhaseHandler(...)`，平民 / 中立替换阶段结束后，如果只出现 1 名初学者，就从另一名中立玩家中补第 2 名，并清理旧中立职业物品。
- `modifiers/lovers/LoversModifierAssignmentRules.java`：`ModifierAssignmentApi.registerBeforeAnnouncementHandler(...)`，在 Harpy 词条公告前消费 `/noellesroles setlovers` 的强制配对，清掉随机恋人残留后写入最终配对。
- `modifiers/dual_personality/DualPersonalityModifierAssignmentRules.java`：分配开始前刷新双重人格动态上限，公告前消费强制主 / 副人格配对。

新增同类规则时按这个格式放文件：

```text
src/main/java/org/agmas/noellesroles/roles/<role>/<RoleName>RoleAssignmentRules.java
src/main/java/org/agmas/noellesroles/modifiers/<modifier>/<ModifierName>ModifierAssignmentRules.java
```

职业规则常用 `RoleAssignmentApi.registerMutualExclusion(...)`、`registerOneWayExclusion(...)`、`registerBeforePhaseHandler(...)`、`registerAfterPhaseHandler(...)`。阶段回调里需要补职业时用 `RoleAssignmentPhaseContext.assignRole(...)`，不要自己拼 `gameWorldComponent.addRole(...) + ModdedRoleAssigned`。

词条规则常用 `ModifierAssignmentApi.registerModifierExcludesRole(...)`、`registerModifierRequiresRole(...)`、`registerModifierMutualExclusion(...)`、`registerModifierOneWayExclusion(...)`。如果要替代旧 `assignModifiers` 的 HEAD / 公告前 / TAIL mixin，用 `registerBeforeAssignmentHandler(...)`、`registerBeforeAnnouncementHandler(...)`、`registerAfterAssignmentHandler(...)`。

已经删除并不应加回的 Harpy 分配类 mixin 包括 Hacker / Mimic 排斥、初学者配对、强制恋人、强制双重人格。后续只有在 Harpy API 无法表达需求时才考虑新增窄 mixin，并且要先评估是否应该把 Harpy API 继续补强。

## 玩家体力与移动接入

Wathe 已经把玩家体力和移动速度公开化了。NoellesRoles 侧不需要再 shadow `PlayerEntity` 的 `forwardSpeed` / `sidewaysSpeed`，也不要再自己重写 `travel()`、`jump()` 或 `getMovementSpeed()`。

- 体力读写统一走 `PlayerStaminaApi` / `PlayerStaminaComponent`：清空、回满、增减当前体力、调整体力上限、判断是否还能疾跑 / 自主移动 / 跳跃，都从这里拿。
- 正常体力成本使用 `consumeStamina(player, amount, cause)`；需要免除疾跑、低心情走路或扩展能力成本时，用 `registerConsumptionRule(...)` 返回 `SKIP`。强制惩罚仍用 `drainStamina/clearStamina/setStamina`，这些入口不会被免消耗规则拦截。
- 速度叠加统一走 `PlayerMovementApi.registerSpeedModifier(...)`。它支持 `ADD`、`MULTIPLY`、`OVERRIDE` 和 `PASS`，扩展职业要做加速或减速就注册修正器，不要自己覆盖原版速度。
- Wathe 会通过 `PlayerMovementApi.resolveExtraSprintJumpSpeed(...)` 统一接管原版固定 `0.2` 的疾跑起跳水平冲量；全局默认值为 `0.0`，可用 `/wathe:extrajumpspeed <非负小数>` 调试。NoellesRoles 不应再为职业 mixin `LivingEntity#jump()` 来补普通跑跳加速；该原版冲量本身不受速度/缓慢药水倍率影响。
- 当前体力基础值、三档消耗、三档恢复、心情阈值和两个默认关闭的惩罚开关都在 Wathe `GameConstants` / `GameWorldComponent` 里，NoellesRoles 只读不复制。
- 中等心情惩罚开启后，`mood < MID_MOOD_THRESHOLD` 只在疾跑时扣体力；低落心情惩罚开启后，`mood <= DEPRESSIVE_MOOD_THRESHOLD` 会禁跑、走路耗体力，体力归零后无法自主水平移动和跳跃，但外力位移仍保留。
- 两个惩罚开关默认都关闭，测试时可用 `/wathe:setMood` 和 `/wathe:moodStaminaPenalty`。
- 如果某个职业或词条需要专属移动分支，按 `roles/<role>/<RoleName>MovementHandler.java` 或 `modifiers/<modifier>/*MovementHandler.java` 拆开，再由 `NoellesRolesMovementBootstrap` 聚合注册。
- 厨师疯魔的实现位于 `roles/cook/CookStaminaHandler.java`：成功启动时只回满一次，之后跳过 Wathe 正常体力消耗。不得重新引入巨大临时上限、每 tick 回满或在 `CookPlayerComponent` 保存体力上限备份。

## 真实心情扣减保护

`NoellesRolesMoodReductionBootstrap` 汇总各职业与词条的 Wathe `PlayerMoodReductionApi` 接入。
猎魔时刻的保护由 `DemonHunterMoodProtectionHandler` 注册，服务端与客户端预测都依据已同步的猎魔时刻状态。
期间可以免除任务自然掉心情与普通技能扣值，任务完成仍然恢复心情。
已成立的枪械误伤惩罚使用 `GUN_FRIENDLY_FIRE_PENALTY` 强制清空真实心情，管理员可用 `/wathe:setMood` 强制设置真实心情。
厨师疯魔、镇静试剂和天使安抚只跳过 `TASK_DRAIN`。期间仍可恢复心情或被普通技能扣值；保护结束后继续按当前掉速衰减。
天使本职的半速掉心情和其它真实倍率不变。

## 动态心情类型与结算阵营接入

Wathe 的 `PlayerMoodTypeApi` 负责按玩家转换 REAL、FAKE、NONE；`Role#getMoodType()` 只表示职业注册基础值。
NoellesRoles 的规则必须按所有者拆分：

```text
src/main/java/org/agmas/noellesroles/roles/<role>/<RoleName>MoodTypeHandler.java
src/main/java/org/agmas/noellesroles/modifiers/<modifier>/<ModifierName>MoodTypeHandler.java
```

再由 `NoellesRolesMoodTypeBootstrap` 调用各自 `init()`。resolver 同时用于服务端机制和客户端 HUD，
因此条件必须读取 Harpy `WorldModifierComponent` 等两端已同步状态；不得只依赖服务端静态 Map，
也不得在 resolver 内改组件、发任务或递归读取 `getMood()`。FAKE 会把底层心情归一为满值，转回 REAL 从满值开始；
已有任务保留。自定义 HUD 判断运行时类型时使用 `MoodHudContext.effectiveMoodType()`，不要读取职业基础类型。

Wathe 的 `RoundEndFactionApi` 只在服务端生成结算快照时迁移普通阵营栏目。NoellesRoles 文件格式为：

```text
src/main/java/org/agmas/noellesroles/roles/<role>/<RoleName>RoundEndHandler.java
src/main/java/org/agmas/noellesroles/modifiers/<modifier>/<ModifierName>RoundEndHandler.java
```

由 `NoellesRolesRoundEndBootstrap` 聚合。迁移同时改变普通阵营个人胜负、音效和回放结果，但不会改变实时职业、
杀手能力、商店、同伙关系、Harpy 分配池或 Murder 结束条件；需要完整阵营转换时应分别接入对应玩法 API。
规则判断应覆盖死者，不要以“当前仍存活”为迁移前提。独立胜利继续由 `VictoryApi/CustomVictory` 处理。
`WizardMoodTypeHandler` 根据同步的复活阶段为魔法少女启用假心情。`NoellesRolesRoundEndBootstrap` 目前预留给结算阵营迁移规则。

## 心情 HUD 与动画接入

职业样式集中在 `src/client/java/org/agmas/noellesroles/client/roles/<role>/*MoodHud.java`，由 [NoellesClientRoleBootstrap](src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientRoleBootstrap.java) 注册给 Wathe。Wathe 负责条宽、淡出、箭头、警告和疯魔残影的逐帧绘制，职业提供图标、配色与显示条件。

| 内容 | 源码与接入方式 |
| --- | --- |
| 真心情的颜色和阈值图标 | [追忆者](src/client/java/org/agmas/noellesroles/client/roles/rememberer/RemembererMoodHud.java)、[星界使者](src/client/java/org/agmas/noellesroles/client/roles/starstruck/StarstruckMoodHud.java)、`wizard/WizardMoodHud`、`demon_hunter/DemonHunterMoodHud` 和 `pikachu/PikachuMoodHud` 用 `barColor(context -> rgb)` 读取当前显示值。已有的默认或自定义箭头由 Wathe 播放。 |
| 固定色、随时间变色和空间渐变 | 固定色用 `barColor(int)`，机器人用 `hsvMoodBar()`，[梦者](src/client/java/org/agmas/noellesroles/client/roles/dreamer/DreamerMoodHud.java) 用动态 `barColor`，[召集者](src/client/java/org/agmas/noellesroles/client/roles/convener/ConvenerMoodHud.java) 用 `barGradient` 按条内位置取色。共同使用 Wathe 的浮点条宽与淡出。 |
| 星界使者星芒 | `StarstruckMoodHud#renderSparkles` 通过 `overlay(...)` 在图标与箭头之后绘制。能力可用时显示普通四帧星芒，每帧 **250 毫秒**；能力生效时切到另一套四帧，每帧 **100 毫秒**。相邻两帧按透明度连续混合。 |
| 仇杀客转职 | [ExecutionerMoodHud](src/client/java/org/agmas/noellesroles/client/roles/executioner/ExecutionerMoodHud.java) 在客户端 tick 识别转为杀手的边沿，用高优先级 `registerMoodProvider` 短期覆盖图标。渲染时钟推进七帧，在 **1 秒**内只播一次，条色取转职后的职业颜色。 |
| 自定义疯魔 | 例如 [VecnaMoodHud](src/client/java/org/agmas/noellesroles/client/roles/vecna/VecnaMoodHud.java) 按 profile 注册 `PsychoMoodHudStyle`，提供完整面具、破损面具、眼睛、文字和倒计时条色。Wathe 按当前护盾选择面具，并对各层计算抖动和残影。 |

### 动画图集与联调

[共享 GUI 图集声明](src/main/owned-resources/shared/mood_hud/assets/minecraft/atlases/gui.json) 通过 `unstitch` 从 [星界使者贴图](src/main/owned-resources/roles/starstruck/assets/noellesroles/textures/gui/sprites/hud/starstruck) 的两张 **14×68** 帧表，以及 [仇杀客贴图](src/main/owned-resources/roles/executioner/assets/noellesroles/textures/gui/sprites/hud/mood_executioner_burn.png) 的 **14×119** 帧表拆出 **14×17** 独立精灵。打包后声明位于 `assets/minecraft/atlases/gui.json`。源码保留各自的 PNG 与 `.png.mcmeta`，HUD 动画通过 `MoodHudContext.drawIconSprite(...)` 和 `frame_N` 精灵 ID 播放。

遇到条尾跳格，先核对职业是否从 Wathe 的颜色或渐变入口绘制。假心情需要在最后一项任务退出后回伸、淡出，沿用 `moodAlpha()`；职业逻辑要区分心情类型时用 `effectiveMoodType()`。遇到动画拉伸，核对实际 JAR、原帧表与图集声明，按普通 HUD 路径分别回归星芒两种状态和仇杀客转职。整合包存档副本中的回归确认了图集拆帧后的画面，关闭 ImmediatelyFast 的 HUD 批处理时旧包仍可复现拉伸。

调整 Wathe 样式 API 时先构建 Wathe，将非 sources JAR 同步至 `libs`，再编译 NoellesRoles。整合包实测使用同一批 Wathe 和 NoellesRoles JAR，完整依赖顺序见 [AGENTS.md 的编译说明](AGENTS.md#编译和-jar-传递顺序)。

## 时停者回溯快照接入

时停者的时间回溯不是整张地图方块级回滚，而是“可控运行态快照”。它会恢复玩家位置、生命、药水、背包、物品冷却、部分 Wathe/Noelles 组件、尸体、掉落物、门和火等状态。核心入口是：

- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperWorldComponent.java`
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperRiftHandler.java`
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperSnapshots.java`
- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperWorldStateSnapshot.java`

新增职业或词条只要新增了 CCA 组件，就必须判断这个组件是否属于局内运行态。如果它会影响冷却、目标、标记、伪装、任务进度、免死层数、语音/聊天状态、商店状态、转职状态、实体控制状态等玩法结果，就要加入 `TimekeeperSnapshots`：

- 外部玩家组件通过 `TimekeeperSnapshotApi.registerPlayerComponent(...)` 注册
- 外部世界组件通过 `TimekeeperSnapshotApi.registerWorldComponent(...)` 注册
- 组件的 `writeToNbt` / `readFromNbt` 必须完整覆盖可回溯字段
- 恢复后需要客户端立刻看到的状态，组件必须能被 `ComponentKey.sync(...)` 正确同步

如果组件只是配置、常量缓存、客户端临时显示缓存，或者像 `TimekeeperWorldComponent` 自己一样代表“正在回溯的播放机械”，不要盲目加入快照；这种例外要在代码注释里说明原因。若组件指向自定义实体、延迟任务、语音连接、全局 Map 或非 CCA 静态状态，单纯保存组件 NBT 可能不够，还要给对应实体/管理器补快照恢复或回合清理逻辑。

### 时停回溯公开扩展 API

时停回溯现在通过 `org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi` 对外公开。扩展职业不应直接修改 `TimekeeperSnapshots` 的内部白名单，而应在自己的模组初始化阶段登记需要回溯的状态。注册必须在本局第一张历史快照生成前完成；历史采样开始后再注册会抛出明确异常，避免旧历史帧缺少新字段。

普通职业状态优先使用 CCA 组件：

```java
TimekeeperSnapshotApi.registerPlayerComponent(
        Identifier.of("my_mod", "my_role"),
        MyRolePlayerComponent.KEY
);
TimekeeperSnapshotApi.registerWorldComponent(
        Identifier.of("my_mod", "my_role_world"),
        MyRoleWorldComponent.KEY
);
```

如果组件会改变伪装、玩家名字、模型或攻击目标，需要回溯中间帧就立刻同步给客户端，可以传入第三个参数 `true`；冷却、计数、金币和普通服务端状态应保持默认的最终帧同步：

```java
TimekeeperSnapshotApi.registerPlayerComponent(
        Identifier.of("my_mod", "my_role_disguise"),
        MyRoleDisguiseComponent.KEY,
        true
);
```

CCA 组件必须在 `writeToNbt` / `readFromNbt` 中覆盖全部可回溯字段，恢复时不要触发新的奖励、击杀、任务或回放事件。组件应由扩展自己的 CCA initializer 注册，NoellesRoles 不会把外部组件加入 `NoellesRolesComponents`。

静态 Map、延迟任务、自定义实体索引或其它非 CCA 状态使用 `TimekeeperSnapshotParticipant`：

```java
TimekeeperSnapshotApi.registerParticipant(new TimekeeperSnapshotParticipant() {
    @Override
    public Identifier id() {
        return Identifier.of("my_mod", "my_role_runtime");
    }

    @Override
    public NbtCompound captureWorldState(ServerWorld world, RegistryWrapper.WrapperLookup lookup) {
        return MyRoleRuntime.writeSnapshot(world, lookup);
    }

    @Override
    public void restoreWorldState(ServerWorld world, NbtCompound data,
                                  RegistryWrapper.WrapperLookup lookup,
                                  boolean syncClientState) {
        MyRoleRuntime.restoreSnapshot(world, data, lookup, syncClientState);
    }
});
```

参与者收到 `null` 数据时表示目标历史帧没有该状态，通常应清除当前未来时间线创建的实体、任务或标记。自定义实体的生成、删除和位置恢复仍由扩展自己负责，回溯引擎不会根据任意 NBT 猜测实体语义。

如果扩展还有不能直接写入快照的管理器缓存，应注册 `TimekeeperRewindListener`：

```java
TimekeeperSnapshotApi.registerRewindListener(
        Identifier.of("my_mod", "my_role_rewind"),
        0,
        new TimekeeperRewindListener() {
            @Override
            public void onRewindStarted(ServerWorld world, Set<UUID> protectedPlayers) {
                MyRoleRuntime.pauseFutureTasks(world);
            }

            @Override
            public void onRewindFinished(ServerWorld world) {
                MyRoleRuntime.reconcileAfterRewind(world);
            }

            @Override
            public void onRewindReset(ServerWorld world) {
                MyRoleRuntime.clearRoundState(world);
            }
        }
);
```

外部职业的 server tick 应在 `TimekeeperSnapshotApi.isRewinding(world)` 为 true 时暂停会继续推进未来时间线的逻辑；需要判断某名玩家是否参加本次倒放时使用 `isProtectedFromCurrentRewind(world, uuid)`。最终帧收束后，扩展应在 `onRewindFinished` 中重建静态缓存、实体引用、临时物品来源和职业阶段。

### 回溯期间的网络同步策略

时停回溯的服务端历史恢复和客户端网络刷新现在分层处理：

- 每个历史帧仍由服务端恢复玩家位置、生命、实体标记、职业运行态以及其它会影响玩法裁定的状态。
- 中间帧不再逐玩家广播完整背包、光标物品、药水、物品冷却、金币和普通职业组件，避免“历史帧数 × 玩家数 × 组件数”形成网络峰值。
- 变形和伪装相关状态保留中间帧同步，包括 Morphling、变形试剂标记、召集者伪装、亡语杀手尸体伪装和变形尸体来源；这样客户端仍能看到必要的外观/名字时间线。
- 到达最终历史帧后，统一刷新背包、药水、物品冷却、经济和普通 CCA 状态，并重新应用时停者发动回溯产生的光阴扣除、怀表冷却和怀表物品状态。
- 该策略不改变服务端回溯结果，只减少中间帧的客户端数据包；新增需要逐帧显示的外观状态时，必须经过 `TimekeeperSnapshots` 的中间帧白名单评估。

这次优化解决了多人真局中回溯瞬间发送带宽从正常水平暴涨到高峰的问题。后续新增职业或机制时，不要默认把所有组件都放进中间帧同步；只有客户端必须实时看到的外观、名字、目标或交互状态才应逐帧同步，其余状态应在最终帧统一刷新或按秒校准。

### 扩展职业网络开销约束

NoellesRoles 的职业机制优先遵循以下原则：

1. CCA 组件只在状态变化、开始/结束边界或低频校准时同步；禁止世界组件在每个 server tick 无条件 `sync()`。
2. 组件默认只同步给需要它的观察者；本人 HUD 使用的冷却、位置和选择目标要实现 `shouldSyncWith`，不要默认广播给所有追踪玩家。
3. 粒子和声音效果按效果实例、可见距离和刷新预算控制；暂时使用服务端粒子时，避免每个采样点每 tick 单独广播。
4. 自定义网络包只携带客户端渲染所需字段；输入、坐标、角度和倒计时应考虑变化检测、量化和心跳间隔。
5. 新增运行态组件必须同时检查 `TimekeeperSnapshotApi` 注册作用域、中间帧同步策略、玩家重置和最终帧刷新逻辑。
6. 开发验证至少包含多人挂机、能力激活、回溯、死亡/旁观、断线重连和回合结束场景，并记录发送/接收带宽和 TPS。

## 时间狭缝与胜利规则接入

时间狭缝会把刚死亡的玩家临时拉成 Wathe 的“特殊存活旁观”。这让 30 秒内的时间回溯可以把死者从历史快照里复活，但也意味着这些玩家在倒计时结束前会被 `GameFunctions.isPlayerAliveAndSurvival(...)` 和 `VictoryApi` 视为仍然存活。

因此，只要新增或修改了独立胜利、共胜、或“活着时阻拦普通杀手 / 乘客结算”的职业/词条，就必须同步检查：

- `src/main/java/org/agmas/noellesroles/roles/timekeeper/TimekeeperRiftHandler.java`
- 对应的 `*VictoryRule.java`

如果新规则会在 `VictoryApi` 中返回 `KEEP_RUNNING`，或者依赖“场上只剩自己/同阵营成员”触发独立胜利，就要把它的“非狭缝存活阻拦条件”补进 `TimekeeperRiftHandler`。否则最后一个杀手或独立阻拦者死亡后可能因为仍处于时间狭缝，被继续算作存活，导致普通阵营胜利延迟到 30 秒狭缝结束后才结算。

新增这类规则时至少测试两种情况：

- 目标职业/词条玩家正常存活时，仍能按自己的规则阻拦或触发独立胜利。
- 目标职业/词条玩家死亡并进入时间狭缝时，如果排除狭缝玩家后已经只剩一个可获胜阵营，狭缝应立即收束为真死亡，普通结算不应被拖住。

## 枪械、球棒、匕首、手雷与死亡 API 接入方式

侦探勘察读取 Wathe 尸体快照的凶手 UUID。玩家查验的染血状态来自本局实际击杀，读取 `DeathContext.attributedKillerUuid()`，并在时间狭缝的特殊存活授权发放前记录确认死亡。毒发即使施毒者离线也能归因，未发作的毒不参与其他死因。魔术师播放体、胶带致死与其他延迟伤害通过真实归因字段或前置接口登记来源，回放身份仍由 Wathe 的格式器处理。

侦探用独立冷却勘察尸体，玩家查验花费 50 金币并冷却 45 秒。染血时只会附带显示本人已勘察的匹配尸体。先知继承 Wathe 被动收入，可购买四阵营的短时实时人数查询。查询由服务端按有效职业与胜负席位统计，排除时间狭缝，仅向购买者同步。两职业的新运行态都接入时停快照，停局和结算时按职业清理。

NoellesRoles 的枪击、匕首目标/命中/冷却、手雷模式/爆炸、击杀流程和掉落物拾取已经迁移到 Wathe 公开 API。新增或维护同类机制时，默认不要再 mixin `GunShootPayload`、`RevolverItem`、`DerringerItem`、`KnifeItem`、`KnifeStabPayload.Receiver`、`GrenadeThrowModePayload.Receiver`、`GrenadeEntity#onCollision`、`ItemEntity#onPlayerCollision` 或 `GameFunctions.killPlayer(...)`。

Wathe 侧公开入口：

- `dev.doctor4t.wathe.api.combat.GunShotApi`
- `dev.doctor4t.wathe.api.combat.GunShotContext`
- `dev.doctor4t.wathe.api.combat.BatAttackApi`
- `dev.doctor4t.wathe.api.combat.KnifeAttackApi`
- `dev.doctor4t.wathe.api.combat.KnifeStabContext`
- `dev.doctor4t.wathe.api.combat.GrenadeApi`
- `dev.doctor4t.wathe.api.combat.GrenadeExplosionContext`
- `dev.doctor4t.wathe.api.combat.WeaponTargetingApi`
- `dev.doctor4t.wathe.api.combat.RevolverPenaltyContext`
- `dev.doctor4t.wathe.api.combat.KnifeCooldownApi`
- `dev.doctor4t.wathe.api.combat.KnifeCooldownContext`
- `dev.doctor4t.wathe.api.item.ItemPickupApi`
- `dev.doctor4t.wathe.api.item.ItemPickupContext`
- `dev.doctor4t.wathe.api.item.ItemPickupResult`
- `dev.doctor4t.wathe.api.death.DeathApi`
- `dev.doctor4t.wathe.api.death.DeathContext`
- `dev.doctor4t.wathe.api.death.BodySpawnContext`

NoellesRoles 侧接入入口：

- `src/main/java/org/agmas/noellesroles/combat/NoellesRolesCombatBootstrap.java`
- `src/main/java/org/agmas/noellesroles/death/NoellesRolesDeathBootstrap.java`
- `src/main/java/org/agmas/noellesroles/pickup/NoellesItemPickupHandlers.java`

### 自定义球棒与维克那标记生命周期

`VecnaMarkBatHandler` 通过 `BatAttackApi.registerBat(...)` 为标记球棒选择命中模式。存活且处于颠倒疯魔的维克那默认在满蓄力命中时施加永久标记，杀伤开关启用时走 Wathe 的标准球棒伤害。可正常攻击的非存活调试玩家走跳过蓄力的致死模式，旁观交互优先。Wathe 共用球棒准心、持握、命中音效以及标准球棒死因，颠倒疯魔 profile 管理临时物品。接入时先编译 Wathe，再将非 sources jar 替换到本工程的 `libs`，最后编译 NoellesRoles。

颠倒标记的蓝色描边只向仍是维克那的施加者显示，Wathe 主动本能生效时使用主动规则。施加者正式死亡或通过 `GameEvents.ON_ASSIGNED_ROLE_CHANGED` 离开维克那时，其永久和限时标记都撤销；其他维克那施加的标记继续有效。离线目标登录时校验对局和施加批次。时停回溯恢复玩家标记与死亡批次，转职批次保留实际职业变更的结果。

枪械相关逻辑按职业或词条拆到自己的包里，例如：

- `roles/robber/RobberGunHandler.java`：强盗手枪开火和击杀后掉枪。
- `roles/assassin/AssassinGunHandler.java`：无声左轮开火。
- `roles/bounty_hunter/BountyHunterGunHandler.java`：赏金枪械开火。
- `roles/coward/CowardGunCooldownHandler.java`：胆小鬼左轮冷却修正。
- `roles/jester/JesterGunTargetHandler.java`：假左轮客户端目标覆写。
- `roles/executioner/ExecutionerGunPenaltyHandler.java`：仇杀客目标和配置类左轮惩罚豁免。
- `roles/licensed_villain/LicensedVillainGunPenaltyHandler.java`：执照恶棍左轮惩罚豁免。
- `roles/morphling/MorphlingGunPenaltyHandler.java`：变形试剂伪装下的左轮惩罚豁免。

匕首目标/命中按所有者拆到 `MagicianKnifeHandler` 与 `ThiefAllayKnifeHandler`，冷却继续拆为 `DualPersonalityKnifeCooldownHandler`、`JasonKnifeCooldownHandler`、`VecnaKnifeCooldownHandler` 和 `OutlawKnifeCooldownHandler`。手雷爆炸按所有者拆到 `FakeGrenadeExplosionHandler`、`AssassinGrenadeHandler`、`MagicianGrenadeHandler` 与 `ThiefAllayGrenadeHandler`。它们都由 `NoellesRolesCombatBootstrap` 只调用 `init()`，禁止重新集中成一个大处理类。

静语者通过 `MuzzlerKnifeSoundHandler` 接入 Wathe 的 `KnifeAttackApi.registerSoundRule(...)`。使用 Wathe 普通匕首时跳过蓄力声及刺中玩家的音效，沿用原有动作、伤亡、防护、回放和冷却。此接入依赖包含 `PREPARE` / `STAB` 声音规则的 Wathe jar。先构建 Wathe，将新生成的非 sources jar 复制到本项目 `libs`，再构建本项目。

静语玩家的普通文字只转发给允许接收的非存活观察者。转发复用 Wathe 的 `DebugIdentityCommunication.tryBroadcast(...)`，确保开启聊天身份调试时也遵循同样的接收范围。

假手雷和无声手雷现在继承 Wathe `GrenadeItem` 的公共直投/蓄力、生成实体、统计、回放、冷却和消耗流程，只覆写飞行实体携带的真实物品栈。Wathe 客户端与服务端会通过 `GrenadeApi` 统一识别扩展手雷，因此 NoellesRoles 不再维护第二套左键模式状态机。

### 武器目标判定

NoellesRoles 的客户端武器目标必须区分“准心显示”和“真实攻击”两种语义，统一使用 Wathe `WeaponTargetingApi`：

```java
// 准心 / HUD / 玩家名：尸体伪装可以拒绝 TARGET，避免准心变化暴露身份。
EntityHitResult visibleTarget =
        WeaponTargetingApi.getVisibleAlivePlayerTarget(player, range);

// 普通近战或物品真实命中：使用 ATTACK 语义，不能因为准心隐藏而造成无敌。
EntityHitResult attackTarget =
        WeaponTargetingApi.getAttackableAlivePlayerTarget(player, range);

// “可命中”准心必须让 VISIBLE 与 ATTACK 同时指向同一实体。
boolean ready = WeaponTargetingApi.isSameEntityTarget(visibleTarget, attackTarget);

// 枪械需要继续接入 GunShotApi 的目标覆写链时，使用带 stack 的枪械入口。
HitResult gunTarget =
        WeaponTargetingApi.resolveAttackableGunTarget(player, stack, range);

// 服务端独立命中包按目标碰撞箱复核距离，并用近战规则检查遮挡。
boolean reachable = WeaponTargetingApi.hasClearPathToTarget(
        player, target, range, WeaponTargetingApi.BlockPolicy.STANDARD);
```

草花等无碰撞植被可穿过。台阶、栏杆和玻璃板等按射线实际交点遮挡。枪械准心用 `resolveVisibleGunTarget(...)`，开火用 `resolveAttackableGunTarget(...)`，服务端用 `GunShotContext.hasValidGeometry(...)` 支持同样的枪械树叶规则。副手枪使用实际开火手的物品。近战、吹矢和闪电使用 `STANDARD`，树叶会拦截。实体权限、职业、主手、存活和冷却由各自的服务端入口复核。

魔术师播放代理的普通枪击、匕首和刺刀按对应遮挡规则限制直接命中及近距离容错。追忆者狙击弹道维持原有贯穿，准心高亮可经树叶。迈尔斯屠刀保留 Wathe 门的穿透特例。皮卡丘用同一条准心与服务端射线解析 30 格直击，直击落到挡住目标的表面时，0.7 格溅射也会检查遮挡。寻觅仍会发光，本次本地改动的点燃时长为零。

NoellesRoles 猎刀使用 `UseAction.SPEAR` 表现举刀与收刀，成功击杀玩家或悦灵后只保留刺中声音，不再追加 `swingHand(...)`。灵术师附身代用 Wathe 匕首或 Noelles 猎刀也遵循同一表现规则；其它左键近战、击退和平底锅动画不受影响。

扩展武器不要再各自维护 `NoellesItemTargeting` 或重复拼接 `ProjectileUtil` + `TargetVisibilityApi`。具体武器仍按职业 / 词条放在自己的 `item` 或 `roles/<role>/` 包中，公共注册入口只负责调用对应 handler，不要把所有职业目标判定塞进一个大类。

死亡 / 击杀相关逻辑同样按职业或词条拆分，例如：

- `roles/timekeeper/TimekeeperDeathHandler.java`：重复死亡吞噬和时间狭缝。
- `modifiers/dual_personality/DualPersonalityDeathHandler.java`：双重人格致死转化。
- `roles/bounty_hunter/BountyHunterDeathHandler.java`：赏金猎人击杀奖励。
- `roles/controller/ControllerDeathHandler.java`：附体死亡连锁。
- `roles/voodoo/VoodooDeathHandler.java`：巫毒死亡连锁。
- 尸体通用死因/职业/凶手由 Wathe `PlayerBodyInfoApi` 自动写入；NoellesRoles 只保留秃鹫 `BodyConsumedComponent` 和各职业 `PlayerBodyHudApi` 权限规则。
- `roles/assassin/AssassinBodySpawnHandler.java`：刺客隐藏尸体登记。
- `roles/assassin/AssassinTargetVisibilityHandler.java`：刺客隐藏尸体的渲染、准心选中和服务端交互拦截。

优先级按 Wathe `DeathApi` 的常量表达：重复死亡保护最高，其次是特殊存活保护、死亡流程状态、回放上下文、致死确认前拦截、普通逻辑、确认死亡后的奖励 / 二段机制、最终清理。priority 越大越先执行；同 priority 后注册的规则先执行。handler 返回 `PASS` 或不处理时继续往下走，只有明确 `CANCEL`、`ALLOW`、`DENY` 或 `HANDLED` 才终止对应链路。

## 停电 API 接入方式

Wathe 的停电黑幕、停电夜视/失明和恢复电力现在统一由 `dev.doctor4t.wathe.api.blackout.BlackoutApi` 管理。NoellesRoles 不再 mixin `WorldBlackoutComponent` 私有字段；时停者快照只恢复 `wathe:blackout` 世界组件 NBT，组件里已经包含完整倒计时和配置。

当前 Noelles 接入入口是：

- `src/main/java/org/agmas/noellesroles/bootstrap/NoellesRolesBlackoutBootstrap.java`

已有规则：

- Harpy `NeutralRoleCategoryApi.isKillerNeutral(...)` 分类在停电期间获得夜视。
- Harpy `NeutralRoleCategoryApi.isIndependentNeutral(...)` 分类在停电期间获得失明。

新增职业如果要改变停电效果或时长，不要把逻辑直接写进大 bootstrap。按职业新建：

```text
src/main/java/org/agmas/noellesroles/roles/my_role/MyRoleBlackoutHandler.java
```

然后在 `NoellesRolesBlackoutBootstrap.init()` 里调用 `MyRoleBlackoutHandler.init()`。工程师这类“恢复供电”技能直接调用 `BlackoutApi.restorePower(world)`。

## 背包按钮接入方式

NoellesRoles 只消费 Wathe 的公开 API，不在本工程复制 API 类。Wathe API 定义在：

- `D:\哈比快车最新源码\wathe\Wathe - 副本1\src\main\java\dev\doctor4t\wathe\api\client\inventory`

NoellesRoles 的接入代码放在当前工程：

- `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\src\client\java\org\agmas\noellesroles\client\inventory`
- `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\src\client\java\org\agmas\noellesroles\client\ui\roles\<role>`
- `D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\src\client\java\org\agmas\noellesroles\client\ui\modifiers\<modifier>`

新增职业如果要在 Wathe 限制背包里显示玩家选择按钮，优先新建：

```text
src/client/java/org/agmas/noellesroles/client/ui/roles/my_role/MyRoleInventoryButtons.java
```

然后在 `NoellesInventoryButtons.register()` 里加一行：

```java
MyRoleInventoryButtons.register();
```

常规写法：

```java
public static void register() {
    NoellesInventoryButtonSupport.registerLimited("my_role", MyRoleInventoryButtons::create);
}

private static InventoryButtonExtension create(InventoryButtonContext context) {
    return NoellesInventoryButtonSupport.isRole(context.requirePlayer(), NoellesRoleRegistry.MY_ROLE)
            ? new Extension()
            : null;
}
```

需要玩家头像分页时，让内部 `Extension` 继承：

```java
NoellesInventoryButtonSupport.PagedExtension<MyRolePlayerWidget>
```

并在 `populate(...)` 里添加按钮。`PagedExtension` 会负责上一页/下一页按钮、居中坐标、每页 10 人和页码缓存。像变形怪这种点击后按钮必须全部消失的职业，应覆写 `selectionVisible(...)`，让头像和翻页按钮共用同一个可见性条件。

需要动态增删列表时参考 `ConvenerInventoryButtons`：每 tick 比较目标 UUID 列表，变化后重建同一个 group。需要文本输入阶段禁止按 E 关背包时，在自己的 `InventoryButtonExtension.allowInventoryKeyClose(...)` 返回 `false`，并在 `close(...)` 里清掉静态输入状态。

旧的 `LimitedInventoryScreen` / `LimitedHandledScreen` screen mixin 已经迁出或删除。新增背包按钮不要再添加 `*ScreenMixin` 到 `noellesroles.client.mixins.json`；普通屏幕 HUD、准心图标、准心名字、玩家 / 尸体隐藏以及武器目标射线已经有 Wathe `HudOverlayApi` / `CrosshairHudApi` / `RoleNameHudApi` / `TargetVisibilityApi` / `WeaponTargetingApi`，只有相机、输入控制、物品渲染等 Wathe 尚未公开 API 的场景才考虑窄 mixin。

## HUD 接入方式

NoellesRoles 的普通屏幕 HUD 已经迁移到 Wathe 公开 API，不再通过 `InGameHud` 或 `RoleNameRenderer` mixin 注入。新增职业/词条时按现有结构拆文件：

- 普通右下角职业状态：新建 `src/client/java/org/agmas/noellesroles/client/roles/<role>/<RoleName>StatusHud.java`。
- 词条自己的固定屏幕 HUD：新建 `src/client/java/org/agmas/noellesroles/client/hud/modifiers/<modifier>/<ModifierName>Hud.java`。
- 通用注册入口：在 `NoellesHudHandlers.register()` 里调用该职业 `*StatusHud.register()`。
- 重复布局和存活职业过滤：使用 `NoellesHudSupport.registerAliveRole(...)`、`drawBottomRightLine(...)` 或 `drawBottomRightLines(...)`。
- 准心图标、武器锁定和准心下方小进度条：新建 `src/client/java/org/agmas/noellesroles/client/roles/<role>/<RoleName>Crosshair.java`，并在 `NoellesCrosshairHandlers.register()` 里调用；通过 Wathe `CrosshairHudApi.registerProvider(...)` 或 `registerOverlay(...)` 接入，目标选择使用 `WeaponTargetingApi` 的 visible 入口。
- 准心玩家名字、非尸体实体名牌和普通目标提示：使用 Wathe `RoleNameHudApi.registerExtraHud(...)`、`registerName(...)` 或 `registerEntityName(...)`。
- 尸体死因、身份、阵营、凶手和所有尸体操作提示：使用 Wathe `PlayerBodyInfoApi` / `PlayerBodyHudApi`；尸体提示注册 additional lines，不再用 `RoleNameHudApi.registerExtraHud(...)` 固定坐标自绘。
- 狙击镜、黑屏控制、绑架提示这类全屏叠加：使用 `HudOverlayApi.register(...)` 并选择合适的 `HudOverlayLayer`。

尸体信息职责现已拆分：Wathe 保存死者名字、死因、职业、凶手和可回溯死亡时间；Harpy 保存死亡时词条并显示
中立细分类；NoellesRoles 的验尸官/盗墓者只开放 `DEATH / IDENTITY / AFFILIATION`，医师和秃鹫只开放
`DEATH`。所有存活职业均不能看到 `NAME`。秃鹫吞噬后，存活的验尸官、盗墓者、医师和秃鹫本人看到的
已授权信息都会通过 `OBFUSCATE` 变成稳定乱码；非存活观察者继续看到全部真实信息。

`CoronerBodyExamineHudHandler`、`VultureBodyHudHandler`、`AmnesiacBodyHudHandler`、
`NecromancerBodyHudHandler`、`ConvenerBodyHudHandler` 均注册为 additional lines，由 Wathe 自动排在固定信息下方。
`BodyConsumedComponent` 只保存吞噬状态，继续沿用旧组件 ID `noellesroles:body_death_reason` 以兼容存档，
但不再保存 death reason 或 role。时停者进入狭缝时使用 `PlayerLifeStateApi.setForensicallyDead(true)`，
退出、复活或回溯后清除；双重人格等其它特殊存活旁观不会被误判为死亡。

普通职业状态推荐写法：

```java
public static void register() {
    NoellesHudSupport.registerAliveRole("roles/my_role/status", NoellesRoleRegistry.MY_ROLE, context -> {
        MyRolePlayerComponent component = MyRolePlayerComponent.KEY.get(context.player());
        if (!component.shouldShowStatus()) {
            return;
        }
        NoellesHudSupport.drawBottomRightLine(
                context,
                Text.translatable("hud.noellesroles.my_role.status"),
                NoellesRoleRegistry.MY_ROLE.color()
        );
    });
}
```

`registerAliveRole(...)` 会统一检查“本地玩家是该职业”以及 Wathe 的 `GameFunctions.isPlayerAliveAndSurvival(...)` 存活定义，所以死亡、旁观、创造和非局内状态不会继续显示职业 HUD。不是职业独占的 provider，例如被附体者、被绑架者或狙击镜遮罩，必须在自己的 lambda 里显式判断 `context.aliveAndSurvival()`。

不要把多个职业/词条 HUD 合并到一个巨大的 renderer。`NoellesHudHandlers` / `NoellesCrosshairHandlers` 只负责注册顺序，具体状态、文本、颜色和准心判定仍然放在各职业或词条自己的客户端包里；旧的 `*HudMixin` / `*CrosshairMixin` 被 API 替代后，也不要重新加回 `noellesroles.client.mixins.json`。

## 客户端雾效与 Iris 兼容

NoellesRoles 的职业雾效统一接入 Wathe：

- API：`dev.doctor4t.wathe.api.client.fog.FogOverrideApi`
- 杰森 provider：`src/client/java/org/agmas/noellesroles/client/roles/jason/JasonAbilityFogHandler.java`
- 注册入口：`src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientRoleBootstrap.java`

工作顺序是：原版、液体状态和 Wathe 地图雾先计算基础值，职业 provider 再通过 `FogOverrideApi.FogContext` 读取基础值并返回目标 start/end/shape，Wathe 最后把最终值写回 RenderSystem。Iris 的标准 `FogUniforms` 会从 RenderSystem getter 读取该最终值，因此 Sodium + Iris shaderpack 不应把 Wathe 地图雾或杰森雾恢复成普通视频设置视距。世界渲染结束后 Wathe 会调用原版 `BackgroundRenderer.clearFog()` 切换到 GUI 无雾状态，避免 1.21.1 文字 shader 继续使用世界的 `FogColor`，导致聊天栏、tab 和 HUD 在白天变白、夜晚变黑。

新增职业需要雾效时：

1. 在 `client/roles/<role>/` 新建 `<RoleName>FogHandler.java`。
2. 把视距、优先级和过渡时间放入对应 `*Constants`。
3. 在 `NoellesClientRoleBootstrap.register()` 注册 provider。
4. provider 返回 `FogOverride.pass()` 表示当前状态不接管雾效。
5. 不要新增职业自己的 `WorldRenderer.render` 雾效 mixin，也不要直接依赖 Iris 私有类。

如果修改 Wathe 的 Fog API，联调顺序必须是：

```powershell
cd "D:\哈比快车最新源码\wathe\Wathe - 副本1"
.\gradlew.bat build

Copy-Item "build\libs\wathe-1.3.4-1.21.1.jar" `
  "D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1\libs\wathe-1.3.4-1.21.1.jar" `
  -Force

cd "D:\哈比快车最新源码\noellesroles\NoellesRoles - 副本 - 副本 - 副本5.7.1"
.\gradlew.bat build
```

## 新职业注册流程

下面是给其他开发者看的标准接入方式。

### 1. 先注册角色

建议按当前拆分结构注册，不要再把字段加回 `Noellesroles.java`：

- 在 `NoellesRoleIds.java` 里新增稳定 `Identifier`。
- 在 `NoellesRoleRegistry.java` 里新增 `Role` 实例，并用 Wathe 的显式阵营注册方法。
- 如果这是词条，改 `NoellesModifierRegistry.java`；如果这是中立职业，再在 `NoellesNeutralRoleCategories.java` 注册 Harpy 中立细分类。

推荐写法：

```java
// NoellesRoleIds.java
public static final Identifier MY_ROLE_ID = NoellesRolesCore.id("my_role");

// NoellesRoleRegistry.java
public static final Role MY_ROLE = WatheRoles.registerCivilianRole(
    new Role(
        NoellesRoleIds.MY_ROLE_ID,
        0x66CCFF,
        true,
        false,
        Role.MoodType.REAL,
        WatheRoles.CIVILIAN.getMaxSprintTime(),
        false
    )
);
```

如果是杀手、中立或义警，就换成对应的 `registerKillerRole`、`registerNeutralRole` 或 `registerVigilanteRole`。

### 2. 补语言文件

至少补这些键：

- `announcement.role.noellesroles.my_role`
- `announcement.goals.noellesroles.my_role`

如果有 HUD、提示、消息、商店说明，也一起补：

- `hud.noellesroles.my_role.*`
- `message.noellesroles.my_role.*`
- `tip.noellesroles.my_role.*`

`Harpymodloader.refreshRoles()` 会在找不到手写翻译时生成兜底文本，但正式发布最好还是自己写中文。

### 3. 注册开局分配逻辑

如果这个职业需要开局物品、初始冷却、初始状态，就新建：

- `src/main/java/org/agmas/noellesroles/roles/my_role/MyRoleAssignedHandler.java`

然后在 `NoellesRolesRoleAssignedBootstrap` 里按旧顺序加入一行：

```java
MyRoleAssignedHandler.onRoleAssigned(player, role);
```

如果你要在游戏中动态转职，也要记得：

```java
gameWorld.addRole(player, newRole);
ModdedRoleAssigned.EVENT.invoker().assignModdedRole(player, newRole);
```

### 4. 需要持久状态时再上组件

如果职业要存冷却、目标、计数、伪装状态、标记等，就建 CCA 组件：

- `src/main/java/org/agmas/noellesroles/roles/my_role/MyRolePlayerComponent.java`

注册时照着 `NoellesRolesComponents` 里的写法加进去，并把 component id 同步写进 `fabric.mod.json` 的 `custom.cardinal-components`。

建议默认用：

- `RespawnCopyStrategy.NEVER_COPY`
- `AutoSyncedComponent`
- `ServerTickingComponent`，必要时再加 `ClientTickingComponent`

注册新组件后还要同步检查时停者回溯：如果该组件属于局内运行态，外部扩展通过 `TimekeeperSnapshotApi.registerPlayerComponent(...)` 或 `registerWorldComponent(...)` 登记；非 CCA 状态通过 `registerParticipant(...)` 登记。这一步和扩展自己的 CCA initializer 一样属于组件注册的必做项，否则时间回溯只会回滚玩家背包/位置等基础状态，而新组件仍停在回溯前的未来状态。

如果新职业或词条还新增了 `VictoryApi` 规则，尤其是独立阵营胜利、共胜，或活着时会返回 `KEEP_RUNNING` 阻拦普通杀手/乘客结算，也要同步检查 `TimekeeperRiftHandler`。时间狭缝玩家会被 Wathe 当作特殊存活旁观；没有把新阻拦条件加入狭缝收束判断时，最后一个阻拦者死亡后可能仍在狭缝里卡住胜利结算。

### 5. 需要按键或目标选择时，加 packet

如果是普通能力键，可以复用当前的 `ABILITY_PACKET` 分支；如果要独立目标选择，建议单独建 packet。

标准路径：

- `src/main/java/org/agmas/noellesroles/packet/role/my_role/`

注册时要做两步：

1. 在 `NoellesRolesPayloadTypes.register()` 里注册 codec：`PayloadTypeRegistry.playC2S().register(...)`
2. 在 `NoellesRolesPacketReceivers.register()` 里注册服务端接收器：`ServerPlayNetworking.registerGlobalReceiver(...)`

如果有客户端选择界面，就在 `src/client/java/org/agmas/noellesroles/client/...` 里接按钮、屏幕或 HUD。背包内按钮必须优先走 Wathe `InventoryButtonApi`，按上面的“背包按钮接入方式”放到职业自己的 `*InventoryButtons.java`。

### 6. 需要物品、实体或模型时

- 物品放 `src/main/java/org/agmas/noellesroles/item/`
- 实体放 `src/main/java/org/agmas/noellesroles/entities/`
- 职业物品贴图放 `src/main/owned-resources/roles/<role_id>/assets/noellesroles/textures/item/`
- 职业物品模型放 `src/main/owned-resources/roles/<role_id>/assets/noellesroles/models/item/`
- 词条资源把 `roles/<role_id>` 换成 `modifiers/<modifier_id>`；真正的跨职业共享资源放 `shared/<system_id>`
- HUD、皮肤、声音、粒子和着色器也使用同一所有者资源根，再从 `assets/...` 按 Minecraft 标准目录布局
- 文本放 `src/main/resources/assets/noellesroles/lang/`

在客户端 `NoellesClientItemBootstrap#register()` 中用 `ItemTooltipApi.registerItems(...)` 注册物品描述；不要新增
扩展自己的 tooltip callback。只有物品需要额外动态行时才注册 appender。

如果你要让物品有默认冷却，记得在 `ModItems.init()` 里补 `GameConstants.ITEM_COOLDOWNS.put(...)`。

### 7. 需要商店时

两种做法：

- 固定商店：写 `MyRoleShopHandler.getShopEntries()`，然后在 `NoellesRolesShopBootstrap` 里 `registerStatic(...)`
- 默认杀手商店改写：写 `ShopApi.registerShopModifier(...)`

普通发物品商品使用 `new ShopEntry(...)`、`giveToInventory(...)` 或 `directToHotbar(...)`。如果商品是瞬发效果、不是单纯放进背包，必须使用 `ShopEntry.action(...)`；旧式集中交付商品还要在 `NoellesRolesShops.deliverPurchasedStack()` 里补交付分支，并加入即时商品识别。

Wathe 的 `/wathe:shopCooldownBypass <true|false>` 默认关闭。开启后，NoellesRoles 通过 `ShopApi` 注册的普通给予类商品即使显示物品仍在冷却也可以购买；疯魔、恢复电力、冷却刷新等购买即生效商品仍然受冷却限制。NoellesRoles 的 provider 统一调用 `ShopApi.isPurchaseCooldownBlocked(...)`，不要重新复制 `ItemCooldownManager` 与世界开关判定。

### 8. 需要死亡保护、反噬或特殊清理时

把逻辑拆成独立处理器，再接进 `NoellesRolesDeathBootstrap`。保命类机制继续走 `AllowPlayerDeath` 保护链；真正依赖“死亡流程阶段、击杀收益、尸体生成、确认死亡后清理”的机制优先走 Wathe `DeathApi`，不要再 mixin `GameFunctions.killPlayer(...)`。

常见结构：

- `YourRoleDeathProtectionHandler`
- `YourRoleBackfireDeathHandler`
- `YourRoleDeathHandler`
- `YourRoleBodySpawnHandler`

如果这个职业会在回合结束残留实体，也要在 `GameEvents.ON_FINISH_FINALIZE` 里清掉。

### 9. 需要客户端表现时

客户端相关内容统一放在：

- `src/client/java/org/agmas/noellesroles/client/...`

客户端主入口 `NoellesrolesClient` 只负责调用 bootstrap。新增职业客户端能力时，优先在职业包新建 `*AbilityInputHandler`、`*StatusHud`、`*Crosshair` 或 `*FogHandler`，再把 `register()` / `tick()` 调用加入对应的聚合入口；不要把职业判断和状态字段直接写回 `NoellesrolesClient`。

常见内容包括：

- 普通屏幕 HUD：走 `NoellesHudHandlers` + 各职业 `*StatusHud.java`，并接入 Wathe `HudOverlayApi`
- 准心图标 / 武器锁定 / 准心下方进度条：走 Wathe `CrosshairHudApi`
- 准心名字 / 准心附近提示：走 Wathe `RoleNameHudApi`
- 角色头像
- 光标高亮
- 视角/相机
- 皮肤和外观伪装

如果确实需要 mixin，记得加到：

- `src/main/resources/noellesroles.mixins.json`
- `src/client/resources/noellesroles.client.mixins.json`

背包内玩家选择按钮不是 mixin。它们应通过 `NoellesInventoryButtons` 注册，再由各职业包里的 `*InventoryButtons.java` 接入 Wathe `InventoryButtonApi`。
普通屏幕 HUD 也不是 mixin。它们应通过 `NoellesHudHandlers` 注册，再由各职业包里的 `*StatusHud.java` 接入 Wathe `HudOverlayApi`；只有相机、输入控制、物品渲染等缺少公开 API 的场景才保留窄 mixin。
枪击接管、左轮反火、匕首目标/命中/冷却、手雷爆炸、掉落物拾取、默认击杀收益、确认死亡后清理和尸体生成回调都不是 mixin；它们应通过 `NoellesRolesCombatBootstrap` / `NoellesItemPickupHandlers` / `NoellesRolesDeathBootstrap` 调用各所有者 handler 接入 Wathe `GunShotApi` / `KnifeAttackApi` / `KnifeCooldownApi` / `GrenadeApi` / `ItemPickupApi` / `WeaponTargetingApi` / `DeathApi`。
Harpy 开局职业 / 词条分配规则也不是 mixin；同局互斥、绑定生成、词条公告前强制配对应通过 `HackerRoleAssignmentRules`、`InitiateRoleAssignmentRules`、`LoversModifierAssignmentRules`、`DualPersonalityModifierAssignmentRules` 这类小类接入 Harpy assignment API。

### 10. 需要回放和文本时

如果你的职业会改变死亡、物品使用、身份揭露、转职、传送等关键事件，最好同步做两件事：

1. `GameRecordManager.recordGlobalEvent(...)`
2. 在 `NoellesRolesReplayFormatters` 里加对应的格式化器

这样回放文本不会只剩一个“发生了某事”，而是能讲清楚是谁、做了什么、结果是什么。

时停者回溯会带来一个额外的回放时间线问题：世界 tick 可能倒回，但 Wathe 已记录的未来转职事件不会自动删除。若回溯最终帧恢复了运行时职业映射（例如影子小丑由狂信者恢复为影子小丑），必须在完成运行时修复后调用 Wathe 的：

```java
GameRecordManager.recordRoleCorrection(world, playerUuid, oldRole, newRole);
```

该 correction 只影响回放职业缓存，不会单独显示一条回放，也不会触发 `ModdedRoleAssigned` 或职业初始化。Wathe 会将它作为新的职业时间线屏障，忽略回溯终点之后、但属于被废弃未来时间线的旧职业变化；屏障之后真正发生的新转职仍正常显示。

NoellesRoles 接入要求：

- 先恢复职业/词条自己的组件、阶段、任务和物品，再调用 `recordRoleCorrection`；
- 只对确实需要修正的玩家调用，不要覆盖其它特殊转职；
- 正常职业变化继续使用 `GameWorldComponent.addRole(...)` / `recordRoleChange(...)`；
- 影子小丑的回溯恢复示例见 `roles/shadow_jester/ShadowJesterManager.reconcileAfterRewind()`；
- 时停回溯期间应暂停会写目标切换、转职或任务回放的正常 tick 状态机，避免把历史画面重复记录成新事件。

## 开发建议

- 新职业先定阵营，再定是否需要组件、packet、商店和 client。
- 先写最小闭环，再补 HUD 和回放。
- 动态转职时一定要同步 `ModdedRoleAssigned`。
- 尽量把常量收进 `Constants` 类里，别散落 magic number。
- 如果你想让职业能被 `forceRole`、`listRoles` 和开局池稳定识别，务必走 `WatheRoles.register...` 和 `Harpymodloader.setRoleMaximum(...)`。
- 服主日常开关角色可以直接用 HarpyModLoader 的 `/listRoles` 和 `/setEnabledRole <modid:path> true|false`，配置会写进 `HarpyModLoaderConfig` 的 `disabled` 列表。

## 参考扩展

这套仓库的结构和下面几个扩展思路很像：

- `kinssaba`：大体量职业组件化、转职链、商店和 CCA 的分层方式。
- `StarryExpress1.3.2`：目前仅保留指南书 / 图鉴和装饰内容；指南书读取本仓库的职业与词条资料，不在 StarryExpress 中实现玩法。

如果你打算继续加职业，建议先顺着当前仓库和 kinssaba 的写法看一遍，再决定是新建一个大包，还是直接复用现有 `roles/<role>/` 结构。

## Wathe 托盘 API 接入（1.3.3）

托盘效果在 `NoellesRolesTrayEffects` 中实现 `TrayEffectHandler#replayDisplay` 即可复用 Wathe 的通用 `[效果名]` 回放。职业取物限制分别由 `WaiterTrayTakeRules`、`BartenderTrayTakeRules` 和 `CookTrayTakeRules` 注册到 `TrayTakeRegistry`：服务员同类最多 2 份，酒保鸡尾酒和厨师普通食物同类最多 3 份（均为背包+主手总数）。托盘粒子使用 `TrayParticleRegistry.registerProvider` 注册，禁止新增托盘方块实体 mixin。
客户端粒子由 `client/tray/NoellesRolesTrayParticles` 聚合，具体按职业拆分到 `client/roles/bartender/BartenderTrayParticleHandler`、`client/roles/coward/CowardTrayParticleHandler` 和 `client/roles/bomber/BomberTrayParticleHandler`；`NoellesrolesClient` 只调用聚合入口的 `init()`。

## 床粒子接口更新（Wathe 1.3.3）

床效果服务端逻辑继续使用 Wathe `BedEffectRegistry`；客户端床粒子使用 `BedParticleRegistry.registerProvider` 注册。provider 通过 `BedParticleContext` 读取客户端床实体和观察者，按 priority 调度，不能通过 Mixin 注入 `TrimmedBedBlockEntity.clientTick`。

NoellesRoles 使用 `client/bed/NoellesRolesBedParticles` 作为床粒子聚合入口，具体职业逻辑按 `client/roles/<role>/<RoleName>BedParticleHandler` 拆分。炸弹客的定时炸弹床黑烟现在由 `BomberBedParticleHandler` 注册，旧的 `TimedBombBedViewMixin` 已删除并从客户端 Mixin 配置移除；其杀手可见性、粒子位置和稀疏刷新行为保持不变。
# 杀手皇后（killer_queen）

杀手皇后是杀手侧中立职业，使用酸液和标记法杖标记好人/独立中立，通过共享的杀手死亡机会招募玩家，
并在自己仍存活且所有存活合法目标均被标记时触发专属胜利。未完成标记不会阻止正常杀手或乘客结算。
疯魔期间，标记法杖每首次标记两个有效目标会增加一层疯魔护盾；主动本能中的已标记目标使用独立紫色，
与尚未标记但同样显示职业色的好人/独立中立区分。

运行态由 `KillerQueenWorldComponent` 和 `KillerQueenPlayerComponent` 保存，并进入时停者快照：标记按杀手皇后
UUID 独立保存；招募关系保存招募者与目标；疯魔暂停快照只在亡命时刻使用。影子小丑第四阶段和执照恶棍时刻
优先级高于杀手皇后音乐，但不会暂停其服务端疯魔机制；亡命时刻会通过 Wathe `PsychoModeApi.pause/resume`
暂时撤销武器、音乐和全局压制，恢复时继续同一次疯魔。

本职业依赖 Wathe 的疯魔扩展 API：`cooldownItem`、`addRemainingTicks`、`addArmourLayers`、`ensureMinimumCooldown`、
`PsychoModeState`、`pause/resume`。更新 Wathe 后必须先生成非 sources jar，替换本工程 `libs/wathe-*.jar`，
然后再构建 NoellesRoles。

## 客户端输入与回合重置接入

NoellesRoles 的职业输入限制已统一迁移到 Wathe `ClientInputApi`。客户端入口由
`NoellesClientInputBootstrap` 聚合，操控者、定身、灵术师、时停者、绑匪、杰森、违禁者和
双重人格分别在自己的 `*InputRules` 中注册 KeyBinding、键盘、鼠标、输入 tick 和最终动作规则。
扩展侧不再直接 mixin `KeyBinding`、`Keyboard`、`Mouse` 或 `MinecraftClient` 的攻击/使用入口，
也不再自行 accessor `timesPressed` 和 `boundKey`。

玩家级职业状态重置由 `NoellesRolesResetBootstrap` 聚合，各职业 `*ResetHandler` 接入 Harpy
`ResetPlayerEvent`。恋人和双重人格等世界级状态使用 Wathe `GameEvents.ON_BEGIN_INITIALIZE`
在职业/词条分配前清理，并在 `ON_FINISH_FINALIZE` 完成结算后的收尾。旧的 `*ReseterMixin` 和
`RoundModifierStateResetMixin` 已删除。

后续整理中，原本残留在 `NoellesRolesEventBootstrap` 的玩家组件重置和
`registerRoundCleanup` 也已全部按所有者迁移：玩家状态由各职业 `*ResetHandler` 注册
`ResetPlayerEvent`，世界组件与临时实体由对应职业 handler 注册 `ON_FINISH_FINALIZE`。
`NoellesRolesEventBootstrap` 不再直接认识这些组件或实体，只保留真正的全局事件与 server tick 编排。

## 准心关系信息与动态排版

准心玩家信息统一使用 Wathe `RoleNameHudApi.registerAdditionalLine(...)`。Wathe 会按“职业与
词条组合行、阵营、名字、杀手同伙、附加关系行”的顺序动态计算坐标；NoellesRoles 的 provider
不得自行绘制固定 Y 坐标。普通非存活观察者使用 `GameFunctions.isPlayerSpectatingOrCreative`
判定，不能把具有特殊存活授权的 spectator/creative 当作观察者。

当前关系行包括仇杀客、赏金猎人、影子小丑、恋人、双重人格和魔术师皮套。关系目标名称尚未
同步到客户端时隐藏该行，不显示 UUID。赏金猎人目标组件仍不向存活玩家同步，只对正在追踪
赏金猎人实体的普通非存活观察者补发，并在观察者恢复存活或职业变化时清理客户端缓存。

`PartyAnimalTargetHud` 使用 `Placement.ABOVE_NAME` 且保持与名字相同字号；其它能力提示按
`Placement.BELOW_COHORT` 统一排版。新增关系行应继续按职业/词条拆分 handler，由客户端 bootstrap
负责注册顺序，不要恢复旧的固定坐标 `registerExtraHud` 实现。

## 灵媒附身与临时参与者

灵媒服务端状态机由 `MediumManager` 保存，阶段为 `INVITED -> TRANSITION -> POSSESSED -> IDLE`。C2S 只提交选中 UUID 或当前会话号；服务端重新验证开局名单、`isPlayerAliveAndSurvival` / `isPlayerSpectatingOrCreative`、Wathe 正式死亡标记、时间狭缝、冷却、双方在线和会话占用。Wathe `PlayerLifeStateComponent.isRoundDead()` 用于区分实际死亡者与管理员临时旁观者，不能只用 spectator 模式推断死者；该标记由 Wathe `TimekeeperSnapshots` 一并捕获与恢复。

接管不是灵术师那种把输入转写给宿主的附身：被召唤者变为 Adventure 控制者，灵媒成为 Wathe 特殊存活的锁视角观察者；旁观者看到的外观/名字使用灵媒身份。灵媒真实角色表不变，接管灵魂的 `getRole(...)` 暂时解析为 `WatheRoles.CIVILIAN`；`getAssignedRole(...)` 保留身份快照。Wathe `PlayerParticipationApi` 让这组控制关系只计灵媒的一个胜负席位、镜像方停止心情 tick、锁定相机、关闭代理商店/被动收入，并把当前控制者完成的任务收益与完成回放归给灵媒。账号金币仍属于各自 UUID，不随借用背包交换。

身体库存以移交而非复制方式交接，解除时返还实际剩余内容。镇静的免自然衰减、左轮冷却减半和过量判定共用同一份身体状态，与安抚的剩余时间一并移交；守护目标不会移交。心情任务在当前控制者和观察者之间镜像，观察者不另外扣心情、派发或完成任务。恋人配对与关联词条在接受时清理；影子小丑配对解除但保留已有待处理死亡；其它原词条在会话期间暂停，结束时恢复。死者离线、灵媒离线/死亡、灵魂替死、主动解除、回合结束均进入同一幂等收尾入口。语音与聊天通过服务端双方过滤，不能只拦客户端发送。

代理身体受到确认致死伤害时，灵媒侧在 `DeathApi` 标记 `DeathContext.markProxyDeath()`：Wathe 保留正式死亡记录和死者频道处理，但不生成代理尸体、不掉落代理库存、不发默认击杀奖励、不增加平民死亡加时。`confirmedDeath()` 对代理死亡为 false；其它 `DeathApi` handler 仍会运行，任何职业真实击杀奖励都要再检查该标记。灵媒自身死亡不是代理死亡，继续使用普通 DeathApi 与时间狭缝流程。

结算前使用 Wathe `GameEvents.BEFORE_ROUND_END_SNAPSHOT` 解除会话，确保 RoundEndData 中灵魂仍显示原始职业并标记死亡、灵媒恢复为正常 Adventure；停局/管理员直接结束另外由 `BEFORE_GAME_STOP` 清理。时间回溯通过 `MediumRewind` 将会话、身体归属和双方快照作为一组恢复：participant id 使用 `noellesroles:medium_sessions`，生命周期 listener 使用不同的 `noellesroles:medium_rewind_listener`；两类注册共享唯一 ID 命名空间，不能复用同一个 id。发出但未接受的邀请在回溯开始时作废；已附身的双方保护资格联动，禁止只回滚一方或把借用物品栏复制成两份。此参与者数据是灵媒机制专属，不应改成把整个 `GameWorldComponent` 纳入快照。

联机回归至少覆盖：死者和灵媒在邀请、过渡、接管、解除各阶段掉线/重连；双方分别死亡；代理刀击与 Wathe 环境伤害；任务/经济仅结算一次；原阵营胜负和 RoundEndData；恋人、影子小丑绑定；结算快照与管理员直接停局；回溯双方均受保护、均不受保护及历史帧只有一侧处于附身的情况；聊天/空间语音/语音组隔离。

### 灵媒身体姿态与观察者显示

身体交接使用 `MediumBodyPose` 保存视线、头部、身体朝向、上一帧角度/位置、速度、着地和潜行/冲刺/游泳姿态。`MediumManager.lock` 在切相机前镜像方向，接管和解除使用同一份姿态交接。`MediumRules` 在 Wathe 死亡模式切换之前捕获身体，灵魂替死后的回归可保留致死瞬间姿态。会话保存最近姿态与接受时真实职业色，掉线收尾和 `MediumRewind` 同步使用。 受回溯保护的配对保留当前身体方向与已保存尸体色，最终帧统一同步。

客户端 `MediumPoseClientHandler` 在交接边界应用姿态，清理旧的实体位置及头部网络插值，并承接本地观察到的相对头身角度。尚未追踪目标实体时短暂等待，世界变化和会话阶段变化负责清理等待状态。`medium_pose` 载荷在状态边界发送，普通 tick 本地镜像锁定观察者方向。`medium_appearance` 增加会话 UUID，服务端与客户端需配套使用本次构建。

`MediumObserverDisplayHandler` 使用 Wathe `ObserverRoleDisplayApi` 注册身份与尸体透视色覆盖。普通非存活观察者查看接管身体时，职业名、职业色、阵营和词条资料统一来自灵媒。Harpy 继续将职业与词条合成一行。准心关系提示使用 `RoleNameHudApi.registerAdditionalLine` 的动态下方行，显示“被%s附身”，参数使用灵魂真实账号名，文字为灵媒职业色。

`MediumConstants` 提供两个默认开启的独立开关。

- `OVERRIDE_OBSERVER_ROLE_DISPLAY` 控制接管身体的观察者职业名、职业色和身体词条资料覆盖。
- `PRESERVE_SOUL_BODY_ROLE_COLOR` 控制原尸体的召唤前职业色保存与显示。

原尸体颜色在灵魂接受申请前使用 `getAssignedRole` 取值，保存在每具已有真实尸体的 `MediumBodyColorComponent` 中。比如玩家以幻灵身份死亡，死后改为秃鹫再接受申请，原尸体透视色保存秃鹫色。颜色在本次附身结束后继续保留，下一次接受召唤可刷新。Wathe 的验尸职业仍使用其死亡时快照。人工伪尸体沿用自身规则。组件 id 为 `noellesroles:medium_body_color`，已注册 CCA 和 Fabric 清单，并随完整尸体 NBT 回溯；回溯结束补发一次恢复结果。

联机验证重点包括侧头/快速转头/潜行/跑动交接、灵魂替死与掉线回归、中途观察者加入、显示词条来源、两个开关各自关闭，以及回溯到接受申请前后时原尸体颜色和附加行的恢复。


## 魔法少女、绝境逢生与 Wathe 接口

魔法少女（`noellesroles:wizard`）占义警位，分配职业时获得魔杖。左键循环切换攻击、治疗、悬浮、缴械和驱魔，右键施法。悬浮和驱魔需要蓄力。五个快捷按钮只在符合施法资格的存活魔法少女打开 Wathe 对局背包时显示。管理员在对局中可用创造模式手持魔杖调试。

魔法值（`noellesroles:mana`）开局为 0。当前版本的被动收入为每 15 秒 10 点，完成一个任务获得 25 点。管理员可用 `/noellesroles addmano <玩家> <魔力值数字>` 给在线玩家追加非负整数余额。魔杖模式随物品保存，每种模式有独立的玩家冷却，时停者清除物品冷却时会一并清除这五项。

魔法攻击的误伤惩罚沿用 Wathe 左轮规则。魔法驱魔可结束球形范围内非无辜玩家的疯魔，并使其失明。由驱魔施加的失明允许疾跑。

### 假死与复活

- 对局中，仅剩魔法少女这一名无辜方存活玩家、且至少还有 3 名非无辜方存活玩家时，满足资格的魔法少女可在确认死亡后进入假死。坠落列车、杀手皇后招募期间的死亡和代理死亡均排除。假死保留魔杖和已有左轮，将镜头锁在可查看的真实尸体上，并封锁收尸、吞食和职业能力交互。
- 假死 2 秒后开启全场音乐，再等 10 秒在本局记录的开局位置复活。复活时移除尸体，回满生命、体力和心情，并发放一根 Wathe 撬棍（`wathe:crowbar`）。背包已满时，撬棍掉在复活点附近。正式死亡时按职业规则掉落 Wathe 左轮。
- 复活时清空五种魔杖模式的剩余冷却。复活后前 10 秒免疫伤害，坠落列车仍可致死。绝境期间移速乘以 3，切换为假心情并跳过体力消耗，本能用红色描边标出其他存活玩家。之后施法按各模式的绝境冷却计时，施法费用和魔杖显示费用均为 0，原有魔法值余额保留。魔法治疗也对自己生效，悬浮落空免失败冷却。

### 绝境逢生音乐

`wizard.ogg` 在对局中全场循环播放，拥有整合内最高的客户端时刻音乐优先级。亡命时刻、影子小丑第四阶段、执照恶棍、杀手皇后、迈尔斯和杰森的相关时刻曲，以及 Wathe 已登记的疯魔背景音乐，均在绝境曲播放期间让位。各职业的服务端效果按各自规则继续运行，杰森的惊吓音效仍可播放。

魔法少女真正死亡或离开时刻后，绝境曲停止，仍符合条件的其他曲目可恢复。已复活的魔法少女如果活到正常结算，当前绝境曲随 Wathe 的主音量一起淡出，黑场时停止。淡出期间维持音乐优先权，结算收尾时释放，避免其他时刻曲在转场中插播。

维护时可参照 [AGENTS.md 的魔法少女接入说明](AGENTS.md#魔法少女绝境逢生与-wathe-接口)。

## 教授与 Wathe 门碰撞、体力接口

教授在平民位使用试剂帮助玩家。五种手持试剂可对准附近玩家投喂，也可自饮。教授可在背包远程投喂六种试剂。防御试剂手持继续走托盘和饮食，远程则立即获得一层护盾。强化持续期间，移动体力消耗减半，含毒发和定时爆炸在内的致死伤害会在首段被消耗型护盾挡下时追加一次。

- `ProfessorDoorHandler` 使用 Wathe `DoorCollisionApi` 放行 `WATHE` 门。`JasonAbilityDoorHandler` 在无恶不在期间也放行原版类型门、活板门和栅栏门。门组事务继续使用 `DoorApi`。
- `ProfessorPowerHandler` 使用 `PlayerStaminaApi.registerConsumptionMultiplier(...)` 修正 `SPRINT` 与 `WALK`。其他扩展可独立注册倍率，Wathe 保留免耗顺序和移动 tick 的低频体力同步。
- 可消耗护盾用 `DeathApi.markShieldAbsorbed(victim)` 上报已挡伤，供强化在同一次伤害上追加一段。判定点在伤害触发时，投掷或下毒的时间不会提前锁定强化状态。

## 职业背景音乐与首次进世界

Ratatouille 1.4.3 在第一次创建循环实例时会跳过播放条件。未开局时也可能听到巫妖等多条音乐短暂叠播，退出重进后又消失。Wathe 在创建声源前补上了条件检查，使用新版 NoellesRoles 时须同步更新 Wathe。

- 普通职业在 profile 中配置 `backgroundSound(sound, true)`，由 [NoellesClientPsychoBootstrap](src/client/java/org/agmas/noellesroles/client/bootstrap/NoellesClientPsychoBootstrap.java) 调用 `PsychoModeClientApi.registerBackgroundAmbience`。Spring Trap、Jason、巫妖、Vecna 和 Demon Hunter 共用此路径。
- [FriskClient.registerMusic](src/client/java/org/agmas/noellesroles/client/roles/frisk/FriskClient.java) 通过 Wathe 的 `BackgroundAmbienceApi.register` 单独注册宽恕曲。它先检查 Wizard、Exploiter 和亡命状态，再匹配活跃的宽恕 profile。让位只影响音乐，宽恕效果继续。不要再在普通疯魔入口重复登记这条曲子。
- 验证时需完全重启客户端，首次进入无疯魔的存档和服务器，确认没有上述六条音乐的播放请求。随后触发对应 profile，检查多人同曲只播一次、优先曲结束后仍生效的音乐可恢复。

## Frisk 与宽恕球棒

平民 `noellesroles:frisk` 每个任务获得 50 金币，另有 Wathe 被动收入。开局 30 秒后可在背包选中另一名参赛者。标记持续 15 秒，成功冷却 60 秒，选中死亡、狭缝或离线玩家冷却 30 秒。标记仅对施法者可见。被标记者第一次对 Frisk 发起致死请求时，Frisk 免死，标记消耗，攻击者收到提示。坠车沿用 Wathe 最后攻击者归因，魔术师皮套归给本人。

宽恕时刻为 WEAPON 类即时商品，价格 275 金币，持续 45 秒，购买冷却 3 分 50 秒。期间只有坠车可以穿透宽恕时刻的护盾。亡命时刻和绝境逢生只抢占其背景音乐。宽恕球棒或标记反制将杀手、杀手中立、独立中立转成未禁用且没有存活玩家占用的平民，候选耗尽时回退到 Wathe 普通平民。影子小丑按正式配对一起转职。保留普通库存，追加开局物品，余额设为 200 金币，每人给 Frisk 恢复 0.5 心情。

### 调试与依赖

使用含 `BatAttackApi.HitMode.DEBUG_CUSTOM` 的 Wathe 构建。非存活创造玩家可从创造栏取出 `noellesroles:forgive_bat` 免蓄力调试自定义非致死命中。旁观交互优先。正常存活者仅在 Frisk 宽恕时刻使用 `CUSTOM`，仍需满蓄力。旧 `DEBUG_LETHAL` 仅用于明确需要击杀的球棒。更新 API 后先构建 Wathe，再以非 sources jar 覆盖各工程 libs 中的旧版本。
