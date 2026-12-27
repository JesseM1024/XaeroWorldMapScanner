# Xaero World Map Scanner

适用于 **Minecraft 1.20.1 / Forge 47.x** 的纯客户端模组。在 Xaero's World Map 上叠加显示：

- **Create: Diesel Generators** 的原油区块信息；
- **Immersive Engineering** 的矿脉与岩心探测信息。

地图上的资源层默认关闭，通过地图左上角的 **Map scanner** 按钮打开控制面板后启用。

## 功能

- **原油区块层**：按 16×16 区块显示原油档位、无油区块、精确 `mB` 或扫描器样本。
- **矿脉层**：显示矿脉范围、矿种颜色、圆心方块与岩心采样点；悬停查看矿种、半径、饱和度和数据来源。
- **筛选**：原油档位与具体矿种都支持多选；矿种较多时分页显示。
- **地图遮罩**：可选在资源图形下叠加半透明深色幕布，降低底图干扰。
- **可读的悬停提示**：多行自绘提示框，按项分行并避开屏幕边缘。
- **并行原油扫描**：同时监视背包 36 格和副手格中的原油探测器。
- **模拟专用服务器**：单人/局域网主机可用它禁用集成服务端直读，仅使用客户端样本，检查远程服务器下的显示效果。

### 原油档位与颜色

| 档位 | 颜色 | 含义 |
|---|---|---|
| 无油 | 灰色 `#8B95A5` | 精确值为 0，或扫描器类别为无油 |
| 低储量 | 绿色 `#45D86B` | 低于高储量分界线 |
| 高储量 | 黄色 `#F6D34A` | 达到高储量分界线但并非无限 |
| 无限供应 | 橙色 `#FF8A2B` | 精确 `Integer.MAX_VALUE`，或操作栏确认的 Bottomless Supply |

高储量分界线默认为 `(oilThreshold + oilInfiniteThreshold) / 2 = 7,000,000 mB`。颜色同时适用于精确数据与扫描器样本。

使用原油探测器时，物品 NBT 的 `Type` 会被读入；同时会读取游戏操作栏中柴油动力返回的本次结果，用来区分 `Type=3` 的**高储量**与 **Bottomless Supply**。如果操作栏消息没有被捕获（例如被其它消息覆盖或来自旧存档），该样本会显示为未细分的类别 3 并提示重新扫描，不会当作已确认的高储量或无限。

## 环境要求

| 组件 | 要求 |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.x |
| [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map) | 必需；支持 1.47.x（`[1.47.0, 1.48.0)`） |
| [Immersive Engineering](https://modrinth.com/mod/immersiveengineering) | 可选；启用矿脉层时必需 |
| [Create: Diesel Generators](https://modrinth.com/mod/create-diesel-generators) | 可选；启用原油层时必需 |

本模组仅需安装在客户端，不需要在服务端安装，也不会发送自定义网络包。其它模组的信息只会在其本身已同步到客户端时显示。

## 安装

1. 安装对应版本的 Forge、Xaero's World Map，以及你要查看的资源模组。
2. 将 `xaeroworldmapscanner-<version>.jar` 放入客户端的 `mods` 文件夹。
3. 启动游戏并打开世界地图，点击左上角的 **Map scanner** 按钮。

## 使用

- 点击地图左上角的 **Map scanner** 打开面板；再次点击、点击面板关闭按钮或关闭地图即可收起。
- 打开 **资源覆盖层**，再按需打开 **原油区块层** 或 **沉浸工程矿脉层**。
- 原油筛选可选 `全部 / 无油 / 低 / 高 / 无限`；矿种筛选可从当前维度的矿列表中选择，支持多选与分页。
- 面板里的开关和筛选只在本次运行中生效；重启后恢复为配置文件中的初始值。
- 单机时打开 **模拟专用服务器（禁用直读）** 会丢弃当前精确快照并停止请求集成服务端数据，只保留客户端已同步的样本。多人服务器上该开关没有作用。

## 数据来源与限制

### 单人 / 局域网主机

模组通过服务端主线程读取当前进程中已加载的区块：

- **原油**：读取柴油动力保存的区块原油量，显示精确 `mB`。
- **矿脉**：复制完整的 Immersive Engineering 矿脉列表，显示准确的中心、半径、矿种和衰减。

只查询服务端视距加 `scanMarginChunks` 范围内的已加载区块（总半径上限 32 区块）；不会加载区块，未加载区域没有精确数据。精确快照只保存在内存中，不写入磁盘。

### 专用服务器

没有服务端 companion 时，只能使用游戏已经同步给客户端的物品数据：

- **原油**：原油探测器的物品 NBT 提供 `Type=1/2/3`，操作栏消息进一步区分高储量与无限供应。探测器倒计时 `20 tick` 结束后查询玩家**当时所在区块**，不会保存右键时的区块；同一物品格的多把探测器共用计时，不同物品格各自独立。客户端记录的是观察到完成时的玩家位置，高速移动或高延迟时可能有极小偏差。远程样本不含具体 `mB`。
- **矿脉**：`survey_tools` 物品 NBT 提供探测中心与矿种；`coresample` 提供岩心点的矿种、占比、饱和度和贫化。缺少半径时仅显示中心；根据中心与岩心样本拟合出的圆形会标为估算边界。

操作栏消息是瞬时信息：如果被其它模组覆盖、超时或未能捕获，扫描器 `Type=3` 样本会保持为“未确认类别 3”，筛选时暂归“高”档，需要重新扫描才能细分。

### 持久化

- 扫描器、探测工具和岩心留下的客户端样本保存在 `config/xaero_world_map_scanner/surveys/`，按会话分成 JSON 文件。
- 删除对应（或全部）JSON 文件可以清空已保存的样本。
- Xaero 的元素渲染 API 在 1.47.x 内变动较大，因此当前锁定 `[1.47.0, 1.48.0)`。

## 配置

首次运行后生成 `config/xaeroworldmapscanner-client.toml`：

| 键 | 默认值 | 说明 |
|---|---:|---|
| `general.enabled` | `false` | 覆盖层总开关的启动状态 |
| `general.showOil` | `false` | 原油层的启动状态 |
| `general.showImmersiveEngineering` | `false` | 矿脉层的启动状态 |
| `general.simulateDedicatedServer` | `false` | 启动时是否模拟专用服务器 |
| `general.dimBaseMap` | `true` | 渲染资源层时是否暗化底图 |
| `general.scanMarginChunks` | `1` | 集成扫描超出服务端视距的区块数（`0..8`） |
| `general.scanIntervalTicks` | `600` | 地图保持打开时的精确扫描刷新间隔（`20..1200` tick） |

## 从源码构建

需要 **JDK 17**。构建依赖以下已安装在本地 `mods` 目录中的兼容性 jar（仅编译引用，不会打包进产物）：

- `xaeroworldmap-forge-1.20.1-1.47.0.jar`
- `ImmersiveEngineering-1.20.1-10.2.0-183.jar`
- `createdieselgenerators-1.20.1-1.3.12.jar`

Windows：

```bat
gradlew.bat build -PtargetModsDir="C:\path\to\mods"
```

Linux / macOS：

```bash
./gradlew build -PtargetModsDir="/path/to/mods"
```

产物输出到 `build/libs/`。运行 `./gradlew test` 可执行单元测试。若 `gradle.properties` 中的 `org.gradle.java.home` 与本机不一致，请改为本机 JDK 17 的路径，或删除该行并设置 `JAVA_HOME`。

## 许可证

[MIT](LICENSE)

本项目与 Xaero's World Map、Immersive Engineering、Create: Diesel Generators 的开发者没有隶属关系。
