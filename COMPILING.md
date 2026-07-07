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

## 调试与性能分析

生产环境强烈建议安装 **spark** 进行性能分析：

```bash
/spark tps
/spark profiler --thread Server Thread
```

没有 profiler 的情况下，很难判断哪些优化真正生效。

## 许可证

各子项目保留各自原许可证。修改部分请遵循对应项目的开源协议。
