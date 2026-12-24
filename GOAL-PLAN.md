# LogFilter 多版本迁移 Stonecutter - 目标与计划 (v6)

> v6 由 v5 演进 (2026-11-04): 矩阵五节点 -> 十二节点, fabric + forge + neoforge 三 loader 并列。
> v5 除 tag 发版外全闭环, 详见文末收尾记录。本文件为 v6 主文件, v5 全文见 git 历史 (分支 stonecutter)。
> v7 (2026-12-25): pack.mcmeta 修复上线 + 三 loader 依赖下探 + 发 1.2.1, 见文末 v7 节; 版本锚点表已同步为 1.2.1 取值 (括注 1.2.0 时代旧值)。

## 任务总结
把 LogFilter 1.2.0 (stonecutter 五节点, fabric + neoforge) 扩展为全 loader 矩阵:
- 加载器矩阵: Fabric + Forge + NeoForge (forge 回归, max 拍板)
- MC 版本: 主版本 1.18.2 / 1.19.2 / 1.20.1 / 1.21.1, 其余能做就做不勉强 (max 拍板)
- 十二节点:
  - fabric: 1.18.2 / 1.19.2 / 1.20.1 / 1.21.1 / 1.21.11
  - forge: 1.18.2 / 1.19.2 / 1.20.1
    - neoforge: 1.20.4 / 1.21.1 / 1.21.11 (1.20.1 已砍: CI 41690712571, moddev 找不到 net.neoforged:neoforge:47.1.82)
- 次要档: 1.20.4-neoforge 与 1.21.11 全系 (能做就做, 失败不救)
- 版本号: 1.2.0 (v5 已发, 本轮只扩兼容范围, 不改号), channel_tag 空 (stable)
- 配置文件: config/logfilter-common.toml 三 loader 同格式互通 (TOML, NightConfig)
- 核心行为 (过滤 + 异步管线) 逐字平移, 不改逻辑, 存量问题 2/3/4 冻结不动

## 网络事实 (2026-11-03/04 实测)
- maven.neoforged.net: 本地死刑 (DNS 污染, alidns 应答为假 IP 199.59.148.89; 4 个墙外 DoH 全 12s 超时, 无 hosts 绕行可用)
  - legacyforge 插件 marker 只在 NeoForged maven (Portal 只有插件介绍页, marker 与具体版本 POM 均 404)
  - forge + neoforge 节点本地构建全禁, 全交 CI (CI 墙外无障碍, 与 v5 neoforge 路线一致)
- maven.minecraftforge.net: 本地直连 200 (官方 maven, 全量 metadata 可拉)
- BMCLAPI: neoforge jar 可达但 POM / neoform 缺失, 且无 moddev 插件 -> 本地构建救不回来, 佐证死刑判决
- Gradle wrapper: 腾讯镜像 (mirrors.cloud.tencent.com/gradle/), gradle-9.7.1 200
- fabricmc / kikugie (releases + snapshots) / plugins.gradle.org / repo1 / parchmentmc: 全 200 本地可达
- gh / git: Steam++ 代理 + hosts + 系统证书库 = 健康
- exec 3600s 上限; [2026-11-04 实证] 本会话 PokerAgent 开「任务结束销毁残留进程」: 后台进程在任务回执时被杀, v5 的分离+轮询方案失效 -> 长构建必须单条 exec 内完成 (单节点构建 ~5-15min < 3600s 可行), 每轮冷启动

## 版本锚点 (2026-11-04 初查; 2026-12-25 依赖下探后同步, 括号内为 1.2.0 时代旧值)
| 组件 | 版本 | 来源 |
|---|---|---|
| fabric-loader | 0.14.25 | [2026-12-25 下探, 原 0.19.2] 0.14 线末尾; 本地构建 + CI 51675393735 全绿 |
| fabric-api 1.18.2 | 0.46.4+1.18.2 | [2026-12-25 下探, 原 0.77.0+1.18.2] 本地构建 + CI 全绿; 旧值来源: Modrinth, 与模板同代互证 |
| fabric-api 1.19.2 | 0.58.6+1.19.2 | [2026-12-25 下探, 原 0.77.0+1.19.2] 本地构建 + CI 全绿; 旧值来源: Modrinth, 模板值互证 |
| fabric-api 1.20.1 | 0.83.0+1.20.1 | [2026-12-25 下探, 原 0.92.12] 本地构建 + CI 全绿; 旧值 v5 实证 |
| fabric-api 1.21.1 | 0.101.2+1.21.1 | [2026-12-25 下探, 原 0.116.7] 本地构建 + CI 全绿; 旧值 v5 实证 |
| fabric-api 1.21.11 | 0.135.1+1.21.11 | [2026-12-25 下探, 原 0.141.6] 本地构建 + CI 全绿; 旧值 v5 实证 |
| forge 1.18.2 | 40.1.0 | [2026-12-25 下探, 原 40.3.12] CI 51675393735 全绿 (本地不可构建, 只认 CI); 旧值 minecraftforge.net 官方 maven 直查 |
| forge 1.19.2 | 43.3.0 | [2026-12-25 下探, 原 43.5.2] CI 全绿 (本地不可构建, 只认 CI); 旧值 minecraftforge.net 官方 maven 直查 |
| forge 1.20.1 | 47.2.0 | [2026-12-25 下探, 原 47.4.28] CI 全绿 (本地不可构建, 只认 CI); 旧值 minecraftforge.net 官方 maven 直查 |
| neoforge 1.20.1 | 47.1.82 | [已砍, CI 41690712571] moddev 只认 net/neoforged/neoforge 坐标, 过渡版不可用 |
| neoforge 1.20.4 | 20.4.239 | [2026-12-25 下探, 原 20.4.253] 20.4 线可用下限 (见风险表); BMCLAPI 模块元数据 + CI 全绿; 旧值 BMCLAPI |
| neoforge 1.21.1 | 21.1.77 | [2026-12-25 下探, 原 21.1.213] 带 moddev bundle 的较早正式版, CI 全绿; 旧值 v5 实证 |
| neoforge 1.21.11 | 21.11.42 | [2026-12-25 下探, 原 21.11.48] 带 moddev bundle 的较早正式版, CI 全绿; 旧值 BMCLAPI 尾部追加区互证 |
| moddev + legacyforge 插件 | 2.0.147 | 模板与项目 version.ref 同源 |
| java | 1.18.2/1.19.2/1.20.1 -> 17, 1.21.x -> 21 | Context.kt javaVersion 映射, 无需手术 |

注意: NeoForge 1.20.1 版本号格式是 47.1.82 (坐标 net/neoforged/forge), 与其他 neoforge 版本的 2x.x.x 格式 (坐标 net/neoforged/neoforge) 不同, 是从 Forge 分叉的过渡产物, 坐标体系特殊。

## 架构

### 构建体系 (参考 stonecutter-mod-template 本地参考件)
- Gradle 9.7.1 wrapper, distributionUrl 腾讯镜像
- settings.gradle.kts: pluginManagement 仓库 (mavenLocal + mavenCentral + gradlePluginPortal + Fabric + NeoForged + KikuGie Releases + KikuGie Snapshots + ParchmentMC), includeBuild(build-logic), foojay 1.0.0, stonecutter 0.10-beta.1, loom-back-compat 0.4.1
  - v6 变更: pluginManagement 回补 NeoForged maven (模板原样有, v5 裁剪掉了, forge 节点的 legacyforge 插件 marker 只能从这里解析; 本地不可达但声明无害, CI 墙外畅通)
- stonecutter create:
  - match("1.18.2", "fabric", "forge") / match("1.19.2", "fabric", "forge") / match("1.20.1", "fabric", "forge") / match("1.20.4", "neoforge") / match("1.21.1", "fabric", "neoforge") / match("1.21.11", "fabric", "neoforge") (11 节点, 1.20.1-neoforge 已砍)
  - vcsVersion = "1.20.1-fabric"
  - [2026-11-04 笔误修正] 原矩阵漏写 1.20.4-neoforge (合计 11 节点, 与任务总结的 12 节点矛盾), 补齐; 另: pluginManagement 的 NeoForged maven v5 从未删过 ("v6 回补"为笔误), 实际无需改动
- 根构建脚本 stonecutter.gradle.kts: swaps (mod_version / mod_id / mod_name / mod_group / minecraft) + loader 常量 + release 常量
- 节点脚本: build.fabric.gradle.kts (loom-back-compat + loom) / build.forge.gradle.kts (legacyforge) / build.neoforge.gradle.kts (moddev)
- build-logic (kotlin-dsl, 平移模板后手术, 见清单)
- CI: build.yml (push 触发全节点 buildAndCollect) / release.yml (tag 触发发布)

### build-logic 手术清单 (v5 已完成的不再列; 相对模板的 forge 相关改动)
1. [ ] 版本目录回补: plugins 段加 legacyforge-moddev = { id = "net.neoforged.moddev.legacyforge", version.ref = "neoforge-moddev" }
2. [x] [2026-11-04 砍掉] loaderVersion 参数化取消: 查模板 Loader.kt 实证其 ForgeLike.generateManifest 不传 loaderVersion (默认 [2,)), 模板 1.19.2-forge 构建通过; 版本数学亦支持: [2,) 涵盖 Forge 40/43/47 与 NeoForge 20.4+/21.x 全部 javafml。原设想的 [40.3.12,) 特化属无实证发明, 弃
3. [x] ModPlatformPlugin.configureJarTask: MixinConfigs 强写删除 (LogFilter 无 mixin)
4. [x] Loader.kt: 删 Loader.Forge.mixinConfigAttribute (联动上一条)
5. [ ] 节点脚本自行声明插件 (build.forge.gradle.kts 的 plugins 块 apply legacyforge), build-logic 的 ModPlatformPlugin 通过 platform DSL 感知 loader, 不重复 apply
6. [ ] iconFile 字段 (NeoForge 26.2+): 旧 Forge mods.toml 解析器对未知字段的容忍度未证, 实测验, 失败则按 loader 分叉
7. [x] pack.mcmeta: Forge 分支 excludedResources 补排除 (与 Fabric/NeoForge 节点对齐)

### 节点脚本 build.forge.gradle.kts (从模板平移后裁剪)
- plugins 块: id("mod-platform") + id("net.neoforged.moddev.legacyforge") 保留
- platform 块: loader = "forge", required("minecraft") + required("forge") 依赖声明保留, forgeLikeVersionRange 取 deps 常量
- legacyForge 块: version 用 deps.minecraft 与 deps.forge 拼接 保留; runs (client + server) 保留, 砍 mixin debug jvm 参数; mods 块保留
- 砍: mixin 块 (无 mixin) / accessTransformers (无 AT) / validateAccessTransformers / datagen sourceSets (无 datagen) / repositories 的 Modrinth maven (无 Modrinth 依赖) / annotationProcessor mixin processor (无 mixin)
- 保留: createMinecraftArtifacts dependsOn stonecutterGenerate (模板的构建顺序钩子)
- 1.21.11 的 ResourceLocation -> Identifier replacements: forge 节点不存在 (forge 只到 1.20.1), 不带

### 源码包结构 (com.lmaxrouter.logfilter)
- 核心 5 类 + platform/fabric + platform/neoforge: v5 已定, 沿用
- 新增 platform/forge:
  - ForgeMod.java: Mod 注解构造器 -> LogFilterBootstrap.init(FMLPaths.CONFIGDIR), 事件注册 MinecraftForge.EVENT_BUS
  - ForgeClientEvents.java: 客户端事件 (LoggingIn 冲刷, ConfigIssues 钩子); 事件类名 1.18.2 = LoggedInEvent, 1.20.1 = LoggingIn, 1.19.2 处于改名期具体名待实测确认
  - 整文件 //? forge {} 条件块 (与 fabric / neoforge 块同构)
- v1 时代的 LogFilterMod.java / AsyncPipelineEvents.java / ModConfig.java 在 v5 已删, 职责由 LogFilterBootstrap / ConfigWatcher / LogFilterConfig 承接, forge 平台复用同一套, 不复活旧类

### 配置系统
- v5 已定: NightConfig 自读 TOML 三 loader 同构, LogFilterConfig 单例, 文件 config/logfilter-common.toml 互通
- fabric: NightConfig jar-in-jar (loom include), Apache-2.0 文件级分许可, v5 已实现沿用
- neoforge: NightConfig compileOnly (发行版自带) 沿用
- forge: 同 neoforge, compileOnly + 发行版依赖 FML 自带 NightConfig, 实测验 (devruntime 是否需要额外依赖)
- 热重载: ConfigWatcher (NIO WatchService, 事件驱动, 批内合并) 平台无关, 三 loader 复用, 不依赖 loader 配置事件

## 实施步骤
1. [x] 信息收集 (源码 10/10 + 模板全件含 forge 节点脚本 + 网络全测 + 版本锚点全实查)
2. [x] GOAL-PLAN v6 落盘
3. [x] git commit 快照 (8b0c6f8: v6 落盘即快照)
4. [x] build-logic 手术 (978a232; 清单 2 砍掉, 3/4/7 完成, 5 并入 6, 6 待实测)
5. [x] 根配置 (5e08b7d + 330eb27: settings 12 节点 match / deps 表新段 / legacyforge 回补; files.disable 互斥 = 505088e 引入)
6. [x] 节点脚本 build.forge.gradle.kts (模板裁剪 + 事件名 1.18.2 分叉 replacements; jar 实证)
7. [x] 源码: platform/forge 两类 (ForgeMod / ForgeClientEvents 镜像 NeoForge 双件; 事件名 jar 实证 1.18.2=LoggedInEvent / 1.19.2+1.20.1=LoggingIn)
8. [ ] 本地试构建 fabric 1.18.2 (loom-back-compat 下探测试, 超模板下限属高危)
9. [ ] push CI 全节点 buildAndCollect (forge + neoforge 全交 CI)
10. [ ] 修问题循环: fabric 本地修, forge/neoforge 看日志修
11. [ ] 冒烟: CI 产物 jar 下载, 手动装实例跑 (fabric 1.20.1 本地深冒烟 v5 已做过, v6 只对新节点抽测)
12. [ ] 完工: 终态 memory + GOAL-PLAN 收尾 + 休眠 bat

## 风险表
- fabric 1.18.2 loom-back-compat 下探: 模板下限 1.19.2, 1.18.2 超范围高危; 失败则考虑 fabric 1.18.2 节点降级或砍
- [已结 2026-12-25: loader 直接定 0.14.25, CI 51675393735 全绿] fabric-loader 0.19.2 跑 1.18.2: 2026 loader 跑 2022 游戏, 未证; 失败回退 per-version 覆盖旧 loader (0.14.x)
- [已判决 2026-11-04, CI 41690712571] NeoForge 1.20.1 砍: moddev 以 net.neoforged:neoforge 坐标解析 47.1.82 找不到, 过渡版本实际在 net.neoforged:forge, 插件不认, 按次要档精神不救
- [已判决 2026-11-04, CI 41702839086 + 本地 compile] 1.18.2 无 Component.literal (分界线=1.19, 1.19.2-fabric 全绿实证): fabric/forge 脚本 <1.19 块 replace 成 new net.minecraft.network.chat.TextComponent (commit 2eb40b4); withStyle(ChatFormatting) 1.18.2 存在 (本地 :1.18.2-fabric:compileJava 通过实证)
- [网络事实 2026-11-04] 本地 forge 全死刑: NFRuntime (net.neoforged:neoform-runtime) 走 maven.neoforged.net, connection refused; forge 三节点构建全交 CI, 本地只验 fabric
- 1.19.2 事件类名: LoggedInEvent -> LoggingIn 改名期, 具体小版本归属未证, 编译期见真章, 失败则版本分叉
- forge mods.toml 的 iconFile 未知字段容忍度: 未证, 实测验
- [已判决 2026-12-25, CI 51661659615] forge 打包 pack.mcmeta 入 jar: 生成件经 processResources 进三节点正式 jar (开包实证); 真问题不在打包而在全工程缺生成逻辑, 见文末 pack.mcmeta 修复
- 1.20.4-neoforge + 1.21.11 次要档: 单独失败不影响主版本交付
- WatchService 防抖: v5 已处理 (500ms 合并窗口), 沿用
- [已判决 2026-12-25] NeoForge 1.20.4 依赖下限 = 20.4.239: 167..237 的模块元数据没有 neoforge-moddev-bundle 变体 (镜像 .module 实查 237 缺 / 238 有; CI 51670378386 在 20.4.167 解析失败); 238 的模块元数据里 slf4j-api 只由 accesstransformers:10.0.1 传递进来 (要 2.0.9), 与 minecraft-dependencies:1.20.4 的 strictly 2.0.7 无解 (CI 51674390609); 239 起 modDevApiElements / modDevRuntimeElements 变体直接声明 slf4j-api strictly 2.0.9 (239..253 的模块元数据全查), CI 51675393735 全绿 - [已判决 2026-12-25] 1.21.1 / 1.21.11 的 NeoForge 下探 21.1.77 / 21.11.42, forge 三线下探 40.1.0 / 43.3.0 / 47.2.0: 仅 CI 编译实证 (51675393735), 未做游戏内冒烟; 属 "能低就低" 取值, 不是各线下限的考证

## 待 max 拍板 (非阻塞, 默认按注释执行)
1. NeoForge 1.20.1: 默认 CI 试, 失败即砍
2. forge 端 NightConfig devruntime: 默认 compileOnly, CI 实测验
3. 产物命名: 沿用 v5 格式 logfilter-1.2.0-fabric+1.21.1.jar 式
4. 存量问题 2/3/4 + debug() 死代码: 冻结不动
5. build/ 与 run/ 残留: 构建失败才清, 不失败留观察

## 历史版本归档
- v5 (stonecutter 五节点时代): git 分支 stonecutter, 本文件被 v6 覆盖前的版本
- v4 (1.1.1 时代): git 历史 f0f0eb4 的 GOAL-PLAN.md (异步化改造 + 1.1.0/1.1.1 发布记录)

## v5 收尾记录 (2026-11-03, 原文平移)
- 步骤 4-9 完成 (e6c5138): fabric 1.20.1 全量通过, maven.neoforged.net 本地 DNS 污染 -> NF 节点编译交 CI, 五节点 buildAndCollect 全绿
- 修复链: efb121d 根治 NightConfig 3.6.7 load() 0 字节空壳 (TestNight 实证, CI 41604700412 五节点绿)
- 深度冒烟完成: config 自愈 (0B -> 4167B 默认落盘) / 过滤零泄漏 (latest-run2.log = run#3b: DEBUG 证据行 1 条, 真目标残留 0) / 热重载三探针 (debug.log 17:03: 坏 TOML 拒载 + Invalid regex 容错 WARN + 还原后干净 reload) / 终态 config 已还原默认
- 步骤 11 完成: 休眠 bat 复核健康 (AddMinutes(30)), 收尾轮已触发
- 步骤 12 完成: 终态 memory + 本记录
- 待 max (v5 遗留): 亲手打 tag 1.2.0 -> release.yml; 决策: 旧 build\libs 三 forge jar 删否 (v6 forge 回归后语境变化: 若 forge 节点重建, 这些 1.1.1 时代 jar 可作对照) / merge main / README 大改版 / 上游 issue (stonecutter 模板 files.disable 对 active 节点必要性)
## [2026-11-04 CI 修循环战报 (7 轮终)]
- log4j AsyncAppender.Builder 泛型性与 MC 版本无单调性, 各 userdev 独立钉: 1.18.2/1.20.1-forge 非泛型, 1.19.2-forge 泛型; raw 写法全版本兼容 (仅 unchecked 警告)
- neoforge 1.20.4 (20.4.253) 过渡期 fml 单类漂移: fml.common 有 Mod 无 EventBusSubscriber, 真实位置 net.neoforged.fml.common.Mod.EventBusSubscriber (嵌套于 Mod.java (Forge 血统形态), FML 源码树实证); 编译期 replace 门控 < 1.20.5
- javadoc doclint 把注释里裸 < 当非法 HTML 标签头: forge 实证, 修法 &lt; 实体转义

## [2026-11-04 发版终章: v1.2.0 已上线三平台]
- 点火链: CI 41880071296 全绿 (7m7s) -> tag 1.2.0 -> release run 41881427449 成功 (7m11s)
- GH Release 1.2.0: 22 附件 (11 mod jar + 11 sources jar), body = 手写双语段 (changelog-notes/1.2.0.md) + cliff 生成段
- Modrinth (AbUDTUku): 11 个 1.2.0 版本条目, 每条 jar + sources
- CurseForge (1783373): publishCurseforge 11 节点 task 全执行, run 绿 (首版建议人工瞄一眼项目页确认)
- 本次发版新机制: changelog-notes/<version>.md 手写前言 (release.yml 拼接 step) / PUB_CURSEFORGE_ENABLE 渠道开关 / 三渠道 vars + secrets 全量接线
- 基建观察: 2026-11-04 GitHub Actions 整体劣化 (run 27min 级, 事件队列 18min 级, gh run view 字段滞后造成一次"僵尸"误诊; 判据改步骤级 + run 年龄)
## [2026-11-05 挂账清算 (max 三裁决)]
- merge main: 陈账作废 — main 分支不存在 (本地/远端均仅 1.20.1forge 与 stonecutter, origin/HEAD -> stonecutter); v5 记录过时, stonecutter 即默认分支, build.yml 收紧无损失
- 旧 build\libs jar: v5 记录中三个 1.1.x forge jar 实际不存在 (记录与实况不符); 实存陈年产物已按 max "删了吧" 清除: logfilter-101.beta.jar; build\ 全程 gitignore, 与仓库无涉
- 上游 issue (stonecutter 模板 files.disable 对 active 节点必要性): 已判决 2026-11-05, 定性 = 文档缺口 (非 bug)
  - 修正误记: "当前 v6 树已无 files 配置"不实 — 实况三节点在役 (build.fabric L23 / build.forge L14 / build.neoforge L24); files.disable 引入提交 = 505088e
  - 判决双证: 探针 A (//? fabric 激活态) generate 副本壳被剥离出裸码; 探针 B (//? neoforge 禁用态) 副本壳原样保留 = javac 合法空文件; 源码链: FileAstUncommenter.uncommentCode + SlashStarUncommentingStrategy (删 COMMENT_OPEN/CLOSE)
  - 模板侧实锤: rotgruengelb/stonecutter-mod-template 的 ForgeEntrypoint 壳形态首日 commit 17384b3 即存在; 星注释壳与 files.disable = 两条平行野生解法, 官方文档均零记载
  - 交付: 草稿 drafts/issue-stonecutter-doc-gap.md (双语, 中文留档); 已双投递 2026-11-06 (max 授权只发英文版): GitHub rotgruengelb/stonecutter-mod-template#40 + Codeberg stonecutter/stonecutter#77, 两侧互 cross-link (Codeberg body 尾链 + GitHub #40 评论)
  - 上游答复 (2026-11-06, KikuGie, Codeberg#77 评论): active 版本条件状态不正确时, 设计意图 = 先跑 Gradle Reset active project 任务; files.disable 与星注释壳两条解法均确认正确 (本项目在用的 files.disable 路线获上游背书)
  - issue 现状: open, 放置 (max 2026-11-06 决策: 不同步 GitHub#40, 不跟进追问; cross-link 评论已使 #40 读者可点至 Codeberg#77 见维护者答案); 补文档与否随上游

## [2026-12-25 pack.mcmeta 修复: 正式 jar 缺文件, 已闭环 (提交 f3b251a)]
- 症状: 游戏加载正式 jar 报 "未能加载有效的ResourcePackInfo"; 模板遗留源文件 src/main/resources/pack.mcmeta 被排掉, 全工程无任何生成逻辑 -> 11 个正式 jar 全缺 pack.mcmeta (1.2.0 发布件: [2026-12-25 开包实证] GitHub Release 的 11 枚正式 jar 同样全缺, sources jar 各带 1 份)
- 根因: Loader.kt 三 loader 的 excludedResources 都含 pack.mcmeta (排除规则由模板 7fcba22 随 Stonecutter 0.10-beta.1 升级引入, 模板也未补生成); 源文件本身也不可用 (description 的 ${mod_id} 无人展开, pack_format 硬编码 15 仅对 1.20.1 正确)
- 决策 (max 拍板原话 "a2,b删"): pack_format 记 stonecutter.properties.toml 全局 [pack_format] 表 (版本 -> pack_format, 三 loader 共用); 删模板遗留源文件
- 改动 (5 文件 +67/-19): Context.kt 加 packFormat (rawOrNull("pack_format") 按节点版本剥标签取值, 未登记版本报错并列出 keys) + packMetadata (JSON 美化); ModPlatformPlugin.kt 的 GenerateModManifestTask 泛化为 GenerateTextFileTask, 新增 generatePackMetadata 写 build/generated/modManifest/pack.mcmeta, processResources 与所有 Jar 任务依赖两个生成任务; Loader.kt 三处 excludedResources 去掉 pack.mcmeta
- 机制依据: Stonecutter 结构化属性按标签 (loader, 版本) 剥段取值, 全局表里的版本键在对应节点直接命中; 查询须在 tags() 之后
- 验证: 11 节点 generatePackMetadata 产出的 pack_format 全对; fabric 5 节点本地 build 51s, remapJar 产物开包实证; CI 51661659615 (f3b251a, Build Project 7m41s) 全绿, 产物 11 枚正式 jar 开包: pack.mcmeta 各 1 份, pack_format = 1.18.2:8 / 1.19.2:9 / 1.20.1:15 / 1.20.4:22 / 1.21.1:34 / 1.21.11:75 (fabric 5 + forge 3 + neoforge 3, loader 清单与顶层目录完好)
- 约束 (今后新增 MC 版本节点): 必须在 [pack_format] 表登记 (取官方客户端 jar 内 version.json 的 pack_version), 否则构建报 "No pack_format entry"; 不得把 pack.mcmeta 加回 excludedResources (排除规则作用于整个 resources 源目录集, 会连生成件一并排掉)
- 本地限制实况: maven.neoforged.net 本机连接超时, 本地跑 buildAndCollect 在 configuration cache 存档阶段因解析 net.neoforged:neoform-runtime 失败而整体终止 (致命, --continue 无效); 本地只显式构建 fabric 节点, forge/neoforge 一律 CI 验证
- 顺带观察 (未处理): 源码 javadoc 报若干 @param/@return 缺失与注释缺失警告 (AsyncLogPipeline / AsyncPipelineConfig / ConfigIssues / ConfigWatcher / Constants / FilterConfig 等), 构建不受影响, 是否补注释待 max
- 发布: 修复在 stonecutter 分支, 未发版; 已发布的 1.2.0 三平台件仍缺 pack.mcmeta, 是否出 1.2.1 由 max 决定 → [2026-12-25] max 原话 "行,我睡觉去了,干完发1.2.1,三个平台直接上线,mr,cf,github"; 随依赖下探一并发 1.2.1, 见文末 v7 节

## [2026-12-25 v7: 三 loader 依赖下探 + v1.2.1 发版]
- max 原话: "现在的forge依赖版本是多少?给他降低一点" / "fabric和neoforge也低点吧,能低就低,也不用一直低到编译不过,就是低一点,不要那么严格" / "行,我睡觉去了,干完发1.2.1,三个平台直接上线,mr,cf,github"
- 目标: 三个 loader 的编译依赖各降一档 (不强求极限下限), 把 pack.mcmeta 修复随 1.2.1 发到 GitHub Release / Modrinth / CurseForge
- 取值 (1.2.0 -> 1.2.1): fabric-loader 0.19.2 -> 0.14.25; fabric-api 1.18.2 0.77.0 -> 0.46.4 / 1.19.2 0.77.0 -> 0.58.6 / 1.20.1 0.92.12 -> 0.83.0 / 1.21.1 0.116.7 -> 0.101.2 / 1.21.11 0.141.6 -> 0.135.1; forge 1.18.2 40.3.12 -> 40.1.0 / 1.19.2 43.5.2 -> 43.3.0 / 1.20.1 47.4.28 -> 47.2.0; neoforge 1.20.4 20.4.253 -> 20.4.239 / 1.21.1 21.1.213 -> 21.1.77 / 1.21.11 21.11.48 -> 21.11.42
- 玩家可见效果: jar 清单里的最低前置版本同步下调 (CI 51675393735 产物开包: fabric.mod.json depends = fabricloader >=0.14.25, fabric-api >= 各线新值; mods.toml / neoforge.mods.toml 的 versionRange = [新值,)); 过滤逻辑与配置格式无改动
- 实证链: fabric 5 节点本地构建通过 -> 137caa9 CI 51670378386 败 (1.20.4 = 20.4.167 缺 moddev bundle) -> d0a140f CI 51674390609 败 (20.4.238 slf4j 冲突) -> 27bff57 CI 51675393735 全绿 (4m26s, buildAndCollect 11 节点)
- 数据源事实 (BMCLAPI 镜像 bmclapi2.bangbang93.com/maven, 带 UA 才给文件, 未缓存回 404): 20.4 线 POM 全有缓存 (167..253 全部依赖 accesstransformers 10.0.1 -> slf4j-api 2.0.9; 238 起 POM 才带 neoform 1.20.4-20240627.114801); .module 只有部分有缓存, 239..253 全查; minecraft-dependencies 1.20.4 的 POM 镜像无缓存
- 记忆纠正: memory 011 旧记 "tag 必须 v+版本" 作废, 实况以 018 为准 (tag 无 v 前缀, 远端 1.1.0+1.20.1 / 1.1.1+1.20.1 / 1.2.0)
- 发布: build CI 51677295254 全绿 (3m20s) -> tag 1.2.1 (e061566) -> release run 51677815919 成功 (2m14s, 13 步全 success); GitHub Release "Log-Filter 1.2.1" (Latest, 22 附件 = 11 正式 jar + 11 sources, body = 手写双语段 + cliff 生成段); Modrinth (AbUDTUku) 11 个 1.2.1 条目 (release 类型, 每条 jar + sources, 公开 API 核验); CurseForge (1783373) release 日志里 publishCurseforge 11 节点任务全执行 (项目页未直接看); 发布件开包: 11 枚正式 jar 全有 pack.mcmeta (pack_format 8/9/15/22/34/75) + version 1.2.1 + 清单范围 = 新值
- 遗留: javadoc 警告 (AsyncLogPipeline / AsyncPipelineConfig / ConfigIssues / ConfigWatcher / Constants / FilterConfig 等 @param/@return 缺失) 未处理, 待 max
