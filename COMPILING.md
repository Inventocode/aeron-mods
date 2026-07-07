# Aeron Mod 编译与部署指南

本项目是面向低性能 Android/ARM 手机服务端（NeoForge 1.21.1）整合的优化向模组集合。仓库包含多个独立子项目，每个子项目都有自己的 Gradle 构建。

## 环境要求

- **JDK 21+**（推荐 GraalVM 或 Temurin；OpenJDK 25 亦可编译）
- **Gradle 8.14+**（各子项目已自带 `gradlew`，也可使用系统 Gradle）
- **至少 8GB 可用内存**（编译 Create / CCTweaked 等大型模组需要）
- **稳定的国际网络**（需要访问 `maven.neoforged.net`、`parchmentmc.org`、`plugins.gradle.org`、`libraries.minecraft.net` 等）

## 快速开始

```bash
# 1. 克隆仓库
git clone https://gitee.com/YYFDFS/aeron-mod.git
cd aeron-mod

# 2. 按依赖顺序编译（见下文“编译顺序”）
./ZstdMc/gradlew -p ZstdMc build
./Create/gradlew -p Create build
./CreateBigCannons/gradlew -p CreateBigCannons build
./CCTweaked/gradlew -p CCTweaked build
./WorldEdit/gradlew -p WorldEdit build
./LetMeDespawn/gradlew -p LetMeDespawn build
./Lithium/gradlew -p Lithium build
./ModernFix/gradlew -p ModernFix build
./NetMusicList/gradlew -p NetMusicList build

# 3. 收集产物
mkdir -p server-mods
find . -path '*/build/libs/*.jar' -not -name '*-sources.jar' -not -name '*-dev.jar' -exec cp {} server-mods/ \;
```

## 编译顺序

由于部分模组存在依赖关系，建议按以下顺序编译：

| 顺序 | 模组 | 说明 |
|------|------|------|
| 1 | `Lithium` | 底层性能优化，其它模组可能依赖 |
| 2 | `ModernFix` | 启动/内存优化 |
| 3 | `LetMeDespawn` | 生物清理 |
| 4 | `Create` | 机械动力本体，耗时较长 |
| 5 | `CreateBigCannons` | 依赖 Create |
| 6 | `CCTweaked` | 计算机模组，耗时较长 |
| 7 | `WorldEdit` | 建筑辅助 |
| 8 | `ZstdMc` | 网络压缩（无 `gradlew`，见下方说明） |
| 9 | `NetMusicList` | 网络音乐列表 |

依赖 Architectury、ClothConfig、Curios、DragonLib 等库模组的子项目通常会自动下载，无需先编译。

## 完整模组列表

当前仓库包含以下子项目（按字母排序）。标记为 **已修改** 的是本项目中做了代码级优化的模组。

| 模组 | 类型 | 适用端 | 是否修改 | 说明 |
|------|------|--------|---------|------|
| `AIImprovements` | 优化 | 服务端 | 否 | AI 行为简化 |
| `AllTheLeaks` | 优化 | 双端 | 否 | 内存泄漏修复 |
| `AlmostUnified` | 工具 | 服务端 | 否 | 统一矿物/配方 |
| `AlternateCurrent` | 优化 | 服务端 | 否 | 红石线路优化 |
| `Amber` | 库 | 双端 | 否 | 辅助库 |
| `Architectury` | 库 | 双端 | 否 | 多平台 API |
| `CCTweaked` | 玩法 | 服务端 | **是** | 计算机模组；已做线程限制与无玩家降频 |
| `Chunky` | 工具 | 服务端 | 否 | 预生成区块 |
| `ClothConfig` | 库 | 双端 | 否 | 配置界面/API |
| `Clumps` | 优化 | 服务端 | 否 | 合并经验球 |
| `ConstructionWandKOTS` | 玩法 | 双端 | 否 | 建筑杖 |
| `Create` | 内容 | 双端 | **是** | 机械动力；已做碰撞裁剪、KineticNetwork 缓存 |
| `CreateAeronautics` | 内容 | 双端 | 否 | Create 航空 |
| `CreateBigCannons` | 内容 | 双端 | **是** | Create 大炮；已做弹片上限、弹体加载限制 |
| `CreateRailwaysNavigator` | 内容 | 双端 | 否 | 铁路导航 |
| `Curios` | 库 | 双端 | 否 | 饰品栏 API |
| `DragonLib` | 库 | 双端 | 否 | Create Railways Navigator 依赖 |
| `FastFurnace` | 优化 | 服务端 | 否 | 熔炉性能优化 |
| `FastSuite` | 优化 | 服务端 | 否 | 配方匹配优化 |
| `FastWorkbench` | 优化 | 服务端 | 否 | 工作台性能优化 |
| `FerriteCore` | 优化 | 双端 | 否 | 内存占用优化 |
| `ForgeConfigAPIPort` | 库 | 双端 | 否 | 配置 API 移植 |
| `KotlinForForge` | 库 | 双端 | 否 | Kotlin 运行时 |
| `Ksyxis` | 优化 | 服务端 | 否 | 出生点区块优化 |
| `LazyDFU` | 优化 | 客户端 | 否 | 延迟数据修复 |
| `LetMeDespawn` | 优化 | 服务端 | 否 | 强制清理持久化生物 |
| `Liteminer` | 玩法 | 双端 | 否 | 连锁采集 |
| `Lithium` | 优化 | 双端 | 否 | 底层性能优化 |
| `ModernFix` | 优化 | 双端 | 否 | 启动/内存优化 |
| `Neruina` | 工具 | 服务端 | 否 | 实体崩溃保护 |
| `NetMusic` | 内容 | 双端 | **是** | 网络音乐；已做音频缓冲池化 |
| `NetMusicAdvancedPlayer` | 内容 | 双端 | 否 | 高级音乐播放器 |
| `NetMusicList` | 内容 | 双端 | **是** | 网络音乐列表；已做 LRU + TTL 缓存 |
| `Noisium` | 优化 | 服务端 | 否 | 噪声生成优化 |
| `PacketFixer` | 优化 | 双端 | 否 | 网络包修复 |
| `RitchiesProjectileLib` | 库 | 双端 | 否 | 弹道/实体库 |
| `Sable` | 库 | 双端 | 否 | 物理引擎，Create Aeronautics 依赖 |
| `Searchables` | 库 | 客户端 | 否 | 搜索框库 |
| `Sepals` | 优化 | 服务端 | 否 | 生物 AI 优化 |
| `ServerCore` | 优化 | 服务端 | 否 | 服务端综合优化 |
| `SmoothChunkSave` | 优化 | 服务端 | 否 | 区块保存平滑化 |
| `WorldEdit` | 工具 | 服务端 | **是** | 建筑编辑；已设默认 50 万方块上限 |
| `ZstdMc` | 优化 | 双端 | **是** | 网络压缩；已恢复原生 Zstd、缓冲池化 |
| `cbcperipheral` | 内容 | 服务端 | 否 | Create Big Cannons 的 CC 外设 |

### 已删除的模组

以下模组已从本仓库移除，因为与现有模组重复、不适合服务端或缺少源码：

- `RadiumReforged`：与 `Lithium` 功能重复，mixin 冲突风险高
- `C2ME`：多线程区块，对 6GB 内存手机服务端压力过大
- `Connectivity`：空目录，无源码
- `rrls`：纯客户端
- `AcceleratedRendering`：纯客户端

## 特殊子项目说明

### ZstdMc

该子项目没有 `gradlew` 脚本，但有 `settings.gradle` 和 `build.gradle`。使用系统 Gradle 编译：

```bash
cd ZstdMc
gradle build
```

产物会生成在 `ZstdMc/build/libs/`：
- `zstdmc-fit.jar`：瘦包，运行时依赖外部 zstd-jni
- `zstdmc-fat.jar`：阴影包，已包含 zstd-jni，推荐服务端使用

### Create / CCTweaked / WorldEdit

这三个是最大的子项目，首次编译会下载大量依赖并运行反编译/重编译，可能需要 15-30 分钟甚至更久。建议单独编译以便观察输出：

```bash
./Create/gradlew -p Create build --console=plain
```

如果网络不稳定导致依赖下载失败，可重复运行相同命令，Gradle 会从断点继续。

## 服务端部署

### 1. 安装 NeoForge 1.21.1 服务端

```bash
mkdir aeron-server
cd aeron-server
java -jar neoforge-21.1.219-installer.jar --installServer .
```

### 2. 放置模组

将上一步收集的 `.jar` 放入 `aeron-server/mods/`。

### 3. 启动服务端

```bash
./run.sh
# 或 Windows 下
run.bat
```

首次启动会生成 `eula.txt`，需要同意 EULA 后再次启动。

## 本项目已做的主要优化

这些优化代码已包含在对应子项目中：

- **ZstdMc**：恢复 Zstd 原生压缩、缓冲池化、自适应压缩等级
- **Create**：机械碰撞裁剪、KineticNetwork 稳态缓存
- **Create Big Cannons**：弹片数量上限、弹体区块加载限制
- **CCTweaked**：低内存线程限制、无玩家区域降频
- **WorldEdit**：默认 50 万方块上限
- **NetMusicList**：LRU + TTL 缓存

## 常见问题

### Gradle 插件下载失败

如果遇到 `Plugin [id: 'org.gradle.toolchains.foojay-resolver-convention'] was not found`，检查网络是否能访问 `plugins.gradle.org`。必要时可尝试：

```bash
./gradlew build --refresh-dependencies
```

### 内存不足

编译大型模组时若出现 OOM，增加 Gradle 堆内存：

```bash
export GRADLE_OPTS="-Xmx6g -XX:MaxMetaspaceSize=1g"
```

### 模组冲突

本项目已删除与 Lithium 重复的 `RadiumReforged`、以及 `C2ME`、`rrls`、`AcceleratedRendering` 等不适合服务端或重复的模组。如果在整合其它模组时遇到 mixin 冲突，优先排查是否仍有 Lithium 的 Fork 或重复优化模组。

## 无稳定网络时的编译方案

如果在手机/ARM 设备或内网环境编译，网络不稳定会导致 Gradle 和 Minecraft 依赖反复下载失败。推荐以下方案：

### 方案一：在有稳定网络的机器上预编译（推荐）

找一台能稳定访问外网的电脑：

```bash
git clone https://gitee.com/YYFDFS/aeron-mod.git
cd aeron-mod
# 编译全部子项目
for dir in Lithium ModernFix LetMeDespawn Create CreateBigCannons CCTweaked WorldEdit ZstdMc NetMusicList; do
    if [ -f "$dir/gradlew" ]; then
        "$dir/gradlew" -p "$dir" build
    else
        (cd "$dir" && gradle build)
    fi
done

# 收集产物
mkdir server-mods
find . -path '*/build/libs/*.jar' -not -name '*-sources.jar' -not -name '*-dev.jar' -exec cp {} server-mods/ \;
```

将 `server-mods/` 整个目录通过 U 盘、FTP、ADB 等方式传到目标设备。

### 方案二：导出 Gradle 缓存

在联网机器上跑过一次完整编译后，Gradle 缓存已经包含所有依赖。打包缓存目录：

```bash
# Linux/macOS
tar czf gradle-cache.tar.gz ~/.gradle/caches ~/.gradle/wrapper

# 传到目标设备后解压
mkdir -p ~/.gradle
tar xzf gradle-cache.tar.gz -C ~
```

在目标设备上使用 `--offline` 模式编译：

```bash
./Create/gradlew -p Create build --offline
```

### 方案三：安装服务端时预下载 Minecraft 库

NeoForge installer 需要下载 Minecraft 服务端 jar 和运行库。在联网机器上执行：

```bash
java -jar neoforge-21.1.219-installer.jar --installServer ./aeron-server
```

然后将整个 `aeron-server/` 目录传到目标设备，再放入模组 jar 即可启动。

### 方案四：搭建本地 Maven/Gradle 代理（团队长期方案）

如果有多个设备需要反复编译，可在内网部署：

- **Nexus Repository Manager** 或 **JFrog Artifactory**
- 配置 Gradle 使用内网代理仓库
- 第一次从外网同步依赖，之后全部走内网

在 `~/.gradle/init.gradle` 中配置代理仓库：

```groovy
allprojects {
    repositories {
        maven { url 'http://your-nexus:8081/repository/maven-public/' }
    }
}
```

## 调试与性能分析

生产环境强烈建议安装 **spark** 进行性能分析：

```bash
/spark tps
/spark profiler --thread Server Thread
```

没有 profiler 的情况下，很难判断哪些优化真正生效。

## 许可证

各子项目保留各自原许可证。修改部分请遵循对应项目的开源协议。
