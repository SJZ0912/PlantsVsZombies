# C 步检查与反馈（动态表现 + 僵尸素材单独报告）

> 检查对象：`D:\PlantsVsZombies`，JDK 21，Swing 工程。
> 检查方式：① 全量 `javac -encoding utf8` 编译；② 对照《第二天改造方案_独立版.md》C.1–C.6 逐项通读 `entity/` 全部实体源码；③ 核验 `res/` 静态图与 GIF 素材；④ 处理路障 / 铁桶透明素材并核对接线现状。
>
> **结论先行：编译 0 报错（18 个 `.java`）。C.1–C.6 动画主体已落地——植物待机浮动、豌豆 / 寒冰后坐、向日葵弹跳、阳光脉动、僵尸走路起伏与啃食晃动全部就位，导入问题已闭环。剩 3 条观察项（均不阻塞编译与运行），路障 / 铁桶整图素材已生成但接线为可选项；C.7 GIF 动画按你的决定推迟到 F 步之后，已挂账并记录提醒时点。**

---

## 一、编译状态

* 全量 `javac -encoding utf8 -d <临时目录>`：**通过，0 报错**（18 个 `.java`）。
* 上一轮 Peashooter 连锁报错（无法解析 `Graphics` / `@Override` 未重写 / `paintOffset` 参数不匹配 / `paint` 未使用）已闭环：`Peashooter.java:5` 已补 `import java.awt.Graphics;`，其余四个含 `paint` 的实体类导入也齐全。

## 二、C 步逐项核对表

| 方案条目 | 目标 | 源码现状 | 结论 |
| --- | --- | --- | --- |
| C.1 年龄字段 | `GameObject` 持有 `protected int age`，`update()` 每帧 `age++` | `GameObject.java:10` 字段；`:23-25` `update()` 内 `age++` | ✅ 一致 |
| C.1 偏移绘制钩子 | `protected void paintOffset(g, dx, dy)`，只改绘制不改碰撞框 | `GameObject.java:27-31`，按 `x+dx / y+dy` 绘制 | ✅ 一致 |
| C.2 豌豆待机浮动 + 后坐 | 浮动 `sin(age/8.0)*3`，后坐 `-recoil`；`super.update()` 先调 | `Peashooter.java:19-23` update（time++、recoil 衰减）；`:40-43` paint；`recoil` 字段 `:12` | ✅ 一致 |
| C.2 寒冰射手同套 | 浮动 + 后坐，出 `IceBullet` | `SnowPea.java:15-19`；`:34-37` paint；`:26` 出冰豆 | ✅ 一致 |
| C.2 坚果待机浮动 | `sin(age/10.0)*2`，无横向偏移 | `WallNut.java:11-13`；`:16-19` `paintOffset(g,0,bob)` | ✅ 一致 |
| C.2 向日葵弹跳 | `abs(sin(age/10.0))*5` 向上弹 | `SunFlower.java:16-19`；`:31-34` `paintOffset(g,0,-bounce)` | ✅ 一致 |
| C.3 射击后坐力 | 开火帧 `recoil=6`，逐帧衰减 | 豌豆 `Peashooter.java:29`；寒冰 `SnowPea.java:25`；衰减在各自 `update()` | ✅ 一致 |
| C.4 向日葵弹跳 | 见 C.2 向日葵行 | 同上 | ✅ 一致 |
| C.5 阳光脉动 | `sin(age/6.0)*3`；下落 / 落地 / 停留过期逻辑就位 | `Sun.java:19-30` 下落与 `stayTimer`；`:31-33` `isExpired()`；`:36-39` 脉动 | ✅ 一致 |
| C.6 僵尸走路起伏 | 未啃食时上下 `sin(age/6.0)*2` | `Zombie.java:72-73` | ✅ 一致 |
| C.6 僵尸啃食晃动 | 啃食时左右 `sin(age/3.0)*2` | `Zombie.java:70-71`；`eating` 字段 `:12`，`setEating` `:38-40` | ✅ 一致 |
| C.6 减速 / 血量 / 出界 | `applySlow`、`isSlowed`、`hurt`、`isDead`、`isOutOfLeft` | `Zombie.java:34-36`、`:50-52`、`:54-56`、`:58-60`、`:62-64` | ✅ 一致 |
| C.8 自检：偏移不改碰撞 | 动画只作用于绘制，`x/y` 碰撞框不动 | 所有 `paintOffset` 只在 `drawImage` 坐标上加偏移，未回写 `setX/setY` | ✅ 通过 |

## 三、问题清单（观察项，不阻塞）

### O1（观察项）：子类帽子 / 铁桶叠加形状不跟随身体偏移

**文件**：`src/entity/ConeheadZombie.java`、`src/entity/BucketheadZombie.java`

**现状**：父类 `Zombie.paint` 用 `paintOffset(g, dx, dy)` 把身体按走路 / 啃食偏移画出；但两个子类 `paint` 先 `super.paint(g)`，再用原始 `getX()/getY()` 画橙色三角锥（`ConeheadZombie.java:17-21`）和灰色矩形（`BucketheadZombie.java:17-18`）。身体偏移时，帽子 / 桶仍停在原坐标，走路起伏瞬间会有轻微错位。

**处理建议**：
* 短期：保留现状，错位幅度只有 ±2px，课程观感可接受；
* 根治：等 C.9 整图素材接线后，子类不再画叠加形状，直接继承父类偏移绘制，此问题自然消除（接线步骤见指南 C.9）。

### O2（观察项）：阳光在下落阶段也在脉动

**文件**：`src/entity/Sun.java:36-39`

**现状**：脉动幅度 `pulse = sin(age/6.0)*3` 在下落和落地后都生效；指南原意是落地后再脉动。幅度仅 ±3px，下落阶段观感影响很小。

**可选改法**（不改也不阻塞）：脉动只在落地后计算——

```java
@Override
public void paint(Graphics g) {
    int pulse = isLanded ? (int)(Math.sin(age/6.0) * 3) : 0;
    paintOffset(g, 0, pulse);
}
```

### O3（观察项）：新僵尸素材朝向 / 比例与普通僵尸不一致

**现状**：本次生成的 `conehead.png`、`buckethead.png` 是 3/4 正面站姿，现有 `zombie.png` 是侧面行走图；两张新图宽高比不同（路障 300×582 偏瘦长，铁桶 840×859 接近方形），贴进 60×80 实体框会有轻微拉伸。详见第四节素材记录。

### 附：未使用 `age` 的实体

`Bullet.java:26-28`、`CherryBomb.java:15-22` 的 `update()` 未调 `super.update()`，`age` 不增长；这两类当前都不使用 `age` 做动画，**无功能问题**，仅记录。后续若给子弹 / 樱桃加帧动画，再补 `super.update()`。

## 四、僵尸素材处理记录（C.9）

### 4.1 检索与去背结论

* 网络直取的候选图（剪贴画站、精灵图库缩略图）全部是 24 位白底 RGB、无透明通道，缩略图链路会丢掉 alpha；spriters-resource 原站透明帧序列有 Cloudflare 校验，脚本无法直连下载。
* 已从公开剪贴画选到两张经典 PvZ1 站姿全身像，脚本按"从边界连通的近白色"泛洪去背（封闭区域的眼白 / 牙齿不会被挖掉），裁掉白边后放入 `res/`：

| 文件 | 尺寸 / 格式 | 内容 | 透明占比 |
| --- | --- | --- | --- |
| `res/conehead.png` | 300×582，RGBA | 橙色路障锥、红领带棕西装全身像 | 约 8.1% |
| `res/buckethead.png` | 840×859，RGBA | 灰色铁桶、红领带棕西装全身像 | 约 27.7% |

### 4.2 已知局限

1. 3/4 正面站姿 vs 普通僵尸侧面行走图，朝向与画风不完全一致；
2. 宽高比不同，贴入 60×80 框有轻微拉伸；
3. 轮廓边缘可能残留极浅白边；后续精修可从 spriters-resource 浏览器手动下载同套帧序列重裁。

### 4.3 接线现状（未改源码，保留兜底；取舍推迟到 D、E 步后）

两个子类构造器目前仍指向 `res/zombie.png`，叠加形状仍在画——这是刻意保留的兜底。**素材是否采用、是否接线，暂不决定，等 D、E 步做完后连同整份待办清单一起复核；在此之前不要删除子类 `paint`。** 接线方式（届时再定，指南 C.9 有完整代码）：

* `ConeheadZombie.java:11` 图片路径改 `"res/conehead.png"`，删除 `fillPolygon` 三角锥；
* `BucketheadZombie.java:11` 图片路径改 `"res/buckethead.png"`，删除 `fillRect` 铁桶；
* 子类若不再重写 `paint`，原来的 `import java.awt.Color;`、`import java.awt.Graphics;` 一并删除，避免未使用导入警告。

### 4.4 GIF 素材核验（C.7 推迟项）

`res/` 现有 GIF 已逐张核验帧数：

| GIF | 尺寸 | 帧数 | 备注 |
| --- | --- | --- | --- |
| `peashooter.gif` | 71×71 | 13 | 可做拆帧 / 组件级动画 |
| `sun.gif` | 79×79 | 29 | 同上 |
| `sunflower.gif` | 73×74 | 18 | 同上 |
| `zombie.gif` | 166×144 | 18 | 同上 |
| `坚果.gif` | 65×73 | 16 | 同上 |
| `寒冰射手.gif` | 71×71 | 15 | 同上 |
| `普通僵尸啃食.gif` | 166×144 | 21 | 同上 |
| `pea.gif` | 56×34 | 1 | 仅 1 帧，等同静态图 |
| `冰豆.gif` | 56×34 | 1 | 仅 1 帧，等同静态图 |

## 五、挂账待办清单（F 步前后统一提醒）

| 编号 | 事项 | 来源 | 提醒 / 处理时点 |
| --- | --- | --- | --- |
| C-7 | GIF / 拆帧动画播放（原 C.7）；先核验 GIF 能否被 `ImageIcon` 正常换帧，再定组件级或拆帧方案 | C 步决定推迟 | **F 步开始前提醒一次，F 步结束后再提醒一次**，F 步文档完成后再做 |
| C-9 | 路障 / 铁桶素材取舍与接线：替代抠图是否采用、是否换同套素材、是否换图删叠加形状，**暂不决定** | C 步素材 | **D、E 步做完后连同整份清单一起复核**；在此之前保留代码帽子 / 桶兜底，不删子类 `paint` |
| B-P3 | 补 `res/card_slot.png` 卡槽底图；植物缩略图等比缩放居中，不拉满 56×76 卡片 | B 步反馈 | E 步素材到位后 |
| B-P4a | 冷却按 `cooldownTimer / cooldown` 比例画进度遮罩，替代整卡压灰 | B 步反馈 | 可选增强 |
| B-P4b | 选中卡片后缩略图跟随鼠标在草坪上预览 | B 步反馈 | 可选增强 |
| A-1 | 普通僵尸 200 血量从 `GamePanel.makeZombie` 硬编码收进 `GameConfig` | A 步反馈 | 代码规范清理 |
| A-2 | 樱桃 `EXPLODE_TIME / EXPLODE_RANGE / EXPLODE_DAMAGE` 本地常量收口到 `GameConfig` | A 步反馈 | D 步樱桃改造时 |
| E-素材 | `mower.png`、`wallnut2/3.png`、卡槽底图等缺失素材 | E 步清单 | 随素材步统一归置 |

## 六、复核结论

* C 步动画主体达标：四类植物浮动 / 弹跳 / 后坐、阳光脉动、僵尸走路与啃食晃动全部落地，编译 0 报错，导入闭环。
* 三条观察项（帽子错位、阳光下落脉动、素材朝向比例）均不阻塞；O1 随 C.9 接线自然消除，O2 可选改一行，O3 属素材风格取舍。
* **下一步**：进入 D 步玩法闭环（波次调度、小推车、樱桃范围判定、重开）；C-7 GIF 与其余挂账项在 F 步开始前、结束后各复核提醒一次。
