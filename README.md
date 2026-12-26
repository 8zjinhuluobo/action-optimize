# Action Optimize（动作优化）

[![Minecraft 1.21.1 | 1.21.11](https://img.shields.io/badge/Minecraft-1.21.1%20%7C%201.21.11-62b47a)](https://modrinth.com/mod/action-optimize)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-dbb69c)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**纯客户端 Fabric 动作与四肢动画优化模组**。只在本地渲染层生效：不拦截鼠标/键盘、不修改输入事件、不发送额外网络包，服务端无需安装。

- Modrinth：https://modrinth.com/mod/action-optimize
- 支持版本：Minecraft **1.21.1** 与 **1.21.11**（1.21.2–1.21.10 未逐一适配）
- 游戏内按 **K** 打开设置界面（5 个开关 + 粒子预览 + 实时遥测）

## 1.1.0 主要改动（参考史诗战斗 Epic Fight 修复髋部与腿部连接）

- **修复“屁股/骨盆消失、躯干与腿脱节”**：新增独立骨盆桥 `actionopt_pelvis`，从左右腿顶部 3px 重映射为 `8.5 × 4.45 × 4.9` 模型像素的髋部/裤腰体块，向下多包住大腿根 3px 并封底；冲刺、挥砍、横移、腾空时始终盖住髋关节。
  - 1.21.1：`PlayerEntityModel` 只渲染构造时缓存的固定部件列表，因此骨盆桥挂到 `body` 髋枢轴下并改写为髋局部坐标。
  - 1.21.11：`Model.render()` 递归渲染根节点，骨盆桥挂在 `body` 下并自动随躯干运动。
- **躯干改为绕髋部弯曲**：`body`/`jacket` 上移 12px，俯仰枢轴从脖子移到腰髋（y=12）。
- **头颈、肩臂跟随髋部旋转**：按躯干 pitch/roll/yaw 重新落位头部原点与双臂肩点，修复屈身时头、肩与躯干裂开。
- **收敛原版夸张摆幅**：原版冲刺 `±1.4 rad` 的摆腿乘 `0.52`（行走乘 `0.78`），冲刺髋摆约 `±0.87 rad`，大腿根始终埋在骨盆桥内。
- **保留肘/膝两段弯曲**：肘 `splitY=3.64`、膝 `splitY=6.0`，上下切口均有封口面，袖口/裤腿外层同步切分。
- **姿态回退**：潜行、滑翔、游泳、骑乘时回到原版姿态并保留原版潜行 pivot。

其他效果：第一人称待机呼吸、冲刺下压侧摆、挥砍位移旋转、落地冲量回弹、切换物品下压；第三人称待机呼吸、冲刺前倾、挥砍躯干扭转、横移侧倾、腾空抬臂收腿；落地 Cloud/Crit 尘环粒子（16–20 个）。配置保存到 `config/action-optimize.properties`。

## 仓库结构

```
action-optimize-1.21.1/    # Minecraft 1.21.1（Yarn 1.21.1+build.3，Loom 1.7.4）
action-optimize-1.21.11/   # Minecraft 1.21.11（Yarn 1.21.11+build.6，Loom 1.14.10）
.github/workflows/         # 推送 main 自动构建两个 jar 并更新 v1.1.0 Release
```

两版分别构建：1.21.11 的实体模型改为 `RenderState` + 渲染根节点递归架构，与 1.21.1 直接传实体的 `ModelPart` 接口不兼容。

## 构建

需要 **JDK 21**。

```bash
# Minecraft 1.21.1（Gradle 8.10.2）
cd action-optimize-1.21.1
gradle build --no-daemon
# 产物：build/libs/action-optimize-1.1.0.jar

# Minecraft 1.21.11（Gradle 9.8.2）
cd action-optimize-1.21.11
gradle build --no-daemon
# 产物：build/libs/action-optimize-1.21.11-1.1.0.jar
```

推送 `main` 后 GitHub Actions 会自动构建两版并把重命名后的 jar 挂到 `v1.1.0` Release：

- `action-optimize-1.1.0-mc1.21.1.jar`
- `action-optimize-1.1.0-mc1.21.11.jar`

## 安装

1. 安装 Fabric Loader（≥ 0.20.1）、Fabric API 与 Java 21。
2. 把对应版本的 jar 放进 `.minecraft/mods/` 即可，无需改服务端。
3. 进游戏按 **K** 打开设置界面（可在“控制”里改键）。

## 实测

两版均在独立虚拟显示（Xvfb + Mesa llvmpipe）下自动进入本地超平坦创造世界完成 20 张截图 + 22 项指标断言：

| 版本 | 结果 | 骨盆可见帧 | 骨盆 Y 范围 | 冲刺前倾 | 肘 / 膝 | 落地尘 / 冲量 |
|---|---|---|---|---|---|---|
| 1.21.1 | **42 / 42 通过** | 106 | [10.60, 15.05] | 0.197 | 1.08 / 0.84 | 17 / 0.052 |
| 1.21.11 | **42 / 42 通过** | 110 | [10.60, 15.05] | 0.193 | 1.08 / 0.84 | 17 / 0.052 |

测试期间未结束任何已有进程。

## 说明

- 仅改变本地渲染，不改变碰撞箱、攻击距离或移动速度；其他玩家未安装本模组时看不到你的动作效果。
- 不接管、不取消、不重绑定任何鼠标或键盘输入。
- 许可证：MIT。
