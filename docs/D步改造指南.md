# D 步改造指南（玩法闭环：波次 / 小推车 / 樱桃 3×3 / 重开）

> 工程：
>
> `D:\PlantsVsZombies`
>
> ，JDK 21，Java Swing。
> 编写依据：2026-11-30 通读当前全部 18 个 
>
> `.java`
>
>  源码后的实测状态；基线全量 
>
> `javac`
>
>  
>
> **0 报错**
>
> 。
> 约束：源码由你本人手动敲入，本指南只给「文件位置 + 改前代码 + 改后代码 + 原理 + 自检」，不替你改源码。
> 本步目标：把现有 "20 只僵尸平铺出怪、圆形距离炸樱桃、无小推车、无重开" 的半成品，补成完整可结算的一局游戏。



***

## 0. 动手前先对齐：当前源码基线（实测快照）

### 0.1 与 D 步直接相关的现状（`GamePanel.java`）



| 现状项  | 当前代码位置（行号以基线为准）                                        | 现状内容                   | D 步处理                                   |
| ---- | ------------------------------------------------------ | ---------------------- | --------------------------------------- |
| 出怪总数 | `:22` `private int zombiesToSpawn = 20;`               | 一次性平铺 20 只，无分波         | D.1 改为三波调度                              |
| 出怪节奏 | `:123-131` 每 120 帧一只                                   | 固定间隔，无波间停顿             | D.1 按波次取间隔，波间休整                         |
| 造怪方法 | `:331-337` `makeZombie(int row)` 单参                    | 铁桶 20%、路障 30%、普通 200 血 | D.1 改双参 `makeZombie(row, wave)`，比例按波次递增 |
| 失败判定 | `:210` 僵尸走出左边界才 `lost`                                 | 没有小推车兜底，压线即判负          | D.2 改为先出小推车，同行车用完才判负                    |
| 樱桃爆炸 | `:187-204` 圆心距离 `< EXPLODE_RANGE(100)`                 | 圆形范围，非原版 3×3           | D.3 改为格子 3×3 判定                         |
| 樱桃免疫 | `CherryBomb.java:25-32` `hurt` 空实现、`isDead` 返回 `false` | **已闭环**，本步不用改          | 仅核对，不重复加                                |
| 胜利判定 | `:221-225` `alive==0 && zombiesToSpawn==0`             | 不区分波次                  | D.1 改为第三波清场才胜利                          |
| 重开   | 无 `reset()`；胜负后 `actionPerformed` 直接 `return`          | 卡死在结算画面                | D.4 补 `reset()` + 点击重开                  |
| 选中卡片 | `:66-76` 点中即选中，再点同一张不取消                                | 无取消选中                  | D.4 补再点取消                               |
| 结算文字 | `:339-345` `drawCenter` 硬编码 `-120` 偏移                  | 长句不居中                  | D.4 用 `FontMetrics` 真正居中                |

### 0.2 已经就位、本步直接复用的配置常量（`GameConfig.java`）

波次：`WAVE1_COUNT=6`、`WAVE2_COUNT=8`、`WAVE3_COUNT=10`、`SPAWN_INTERVAL_W1=200`、`SPAWN_INTERVAL_W2=150`、`SPAWN_INTERVAL_W3=110`、`INTER_WAVE_DELAY=180`、`TOTAL_WAVE=3`。

小推车：`MOWER_SPEED=6`、`MOWER_DAMAGE=9999`、`MOWER_START_X=10`、`MOWER_W=60`、`MOWER_H=50`、`LOSE_LINE_X=GRID_START_X-20`（即 120）。

### 0.3 落地顺序（每做完一小步就编译一次，不要攒到最后）



1. **D.1 波次系统**：字段 → 辅助方法 → 出怪循环 → 造怪方法 → 胜利判定；

2. **D.2 小推车&#x20;**`Mower`：新建实体类 → 面板字段 / 初始化 → 主循环接入 → 绘制；

3. **D.3 樱桃 3×3**：爆炸判定替换 → 常量收口（可选但建议）；

4. **D.4 重开与交互**：`reset()` → 点击重开 → 取消选中 → 文字居中；

5. **D.5 编译 + 实跑验收**。

> 顺序理由：D.1 只改出怪与胜负，不依赖新实体；D.2 新增 
>
> `Mower`
>
>  独立接入；D.3 只改樱桃判定；D.4 收尾交互。每步互不叠加，出错容易定位。



***

## D.1 波次系统

### D.1.1 字段：替换平铺出怪字段，新增波次与休整计时器

**文件**：`src/game/GamePanel.java`

**改前（**`:18-24`**&#x20;字段区）：**



```
private int sunNum = GameConfig.INITIAL_SUN; //阳光数量
private SeedCard selected; //当前选中的卡片
private int sunDropTimer = 0;
private int zombieSpawnTimer = 0;
private int zombiesToSpawn = 20;
private boolean won = false;
private boolean lost = false;
```

**改后：**



```
private int sunNum = GameConfig.INITIAL_SUN; //阳光数量
private SeedCard selected; //当前选中的卡片
private int sunDropTimer = 0;
private int zombieSpawnTimer = 0;
private int zombiesToSpawn = GameConfig.WAVE1_COUNT; //当前波次待出怪数
private int wave = 1; //当前波次（1~TOTAL_WAVE）
private int interWaveTimer = 0; //波间休整计时
private boolean won = false;
private boolean lost = false;
```

**原理：**



* `wave` 记录打到第几波；`zombiesToSpawn` 表示当前这一波还剩几只没出；

* `interWaveTimer` 只在 "当前波已出完且场上已清场" 时累加，用来控制两波之间的停顿；

* 初始 `zombiesToSpawn = WAVE1_COUNT`，第一波 6 只。

**自检：** 字段区不再出现 `= 20` 这个平铺总数；新增的 `wave`、`interWaveTimer` 有初值。

### D.1.2 新增三个辅助方法

**文件**：`src/game/GamePanel.java`，建议放在 `makeZombie(...)` 方法附近（出怪逻辑成组）。



```
// 第 wave 波应出怪数
private int zombieCountOf(int w) {
    switch (w) {
        case 2: return GameConfig.WAVE2_COUNT;
        case 3: return GameConfig.WAVE3_COUNT;
        default: return GameConfig.WAVE1_COUNT;
    }
}

// 第 wave 波的出怪间隔（帧）
private int spawnIntervalOf(int w) {
    switch (w) {
        case 2: return GameConfig.SPAWN_INTERVAL_W2;
        case 3: return GameConfig.SPAWN_INTERVAL_W3;
        default: return GameConfig.SPAWN_INTERVAL_W1;
    }
}

// 场上现存僵尸数量（只统计 objList 里的 Zombie 实体）
private long aliveZombieCount() {
    long n = 0;
    for (GameObject o : objList) {
        if (o instanceof Zombie) n++;
    }
    return n;
}
```

**原理：**



* 波次相关的数值全部来自 `GameConfig`，逻辑里不写死 6/8/10、200/150/110；

* `aliveZombieCount()` 后面波间休整和胜利判定都复用，避免两处各写一遍遍历。

**自检：** 三个方法都是 `private`；`zombieCountOf / spawnIntervalOf` 入参 `w` 用 `switch`，默认值兜底第一波。

### D.1.3 主循环：替换出怪段（原第 3 步）

**文件**：`src/game/GamePanel.java`，`actionPerformed` 内。

**改前（**`:122-131`**）：**



```
//3.生成僵尸
zombieSpawnTimer++;
if(zombieSpawnTimer >= 120 && zombiesToSpawn > 0) {
    zombieSpawnTimer = 0;
    zombiesToSpawn--;
    int row = (int)(Math.random() * GameConfig.GRID_ROW_COUNT);
    Zombie z = makeZombie(row);
    z.setRow(row);
    objList.add(z);
}
```

**改后：**



```
//3.分波生成僵尸
if (zombiesToSpawn > 0) {
    zombieSpawnTimer++;
    if (zombieSpawnTimer >= spawnIntervalOf(wave)) {
        zombieSpawnTimer = 0;
        zombiesToSpawn--;
        int row = (int) (Math.random() * GameConfig.GRID_ROW_COUNT);
        Zombie z = makeZombie(row, wave);
        z.setRow(row);
        objList.add(z);
    }
} else if (aliveZombieCount() == 0) {
    // 当前波出完且场上清场：进入波间休整
    interWaveTimer++;
    if (interWaveTimer >= GameConfig.INTER_WAVE_DELAY && wave < GameConfig.TOTAL_WAVE) {
        interWaveTimer = 0;
        wave++;
        zombiesToSpawn = zombieCountOf(wave);
    }
}
```

**原理（逐条对照）：**



* **分支一**：当前波还有没出的怪 → 按本波间隔计时出怪，`makeZombie` 传两个参 `(row, wave)`；

* **分支二**：当前波已出完（`zombiesToSpawn == 0`）且场上没有活僵尸 → 才开始累加休整计时；休整够 `INTER_WAVE_DELAY` 帧、且还没到最后一波，就 `wave++` 并载入下一波数量；

* 为什么要求 `aliveZombieCount() == 0` 才休整：上一波残余僵尸还在场时，不提前刷下一波，避免两波混在一起压垮防线；

* 第三波清场后不再进分支二升级波次，胜利判定在 D.1.5 收尾。

**自检：**



* 原代码里的硬编码 `120` 已消失，间隔来自 `spawnIntervalOf(wave)`；

* 出怪调用已是 `makeZombie(row, wave)`；

* 波间休整只在 `zombiesToSpawn == 0` 且清场后才计时。

### D.1.4 造怪方法：改双参，比例按波次递增

**文件**：`src/game/GamePanel.java`。

**改前（**`:331-337`**）：**



```
private Zombie makeZombie(int row) {
    int y = GameConfig.GRID_START_Y + row * GameConfig.GRID_HEIGHT + 10;
    double r = Math.random();
    if(r < 0.2) return new BucketheadZombie(820,y);
    if(r < 0.5) return new ConeheadZombie(820,y);
    return new Zombie(820,y,200,GameConfig.ZOMBIE_BASE_SPEED,"res/zombie.png");
}
```

**改后（二选一，两套写法各自自洽，不要混用）：**

> ⚠️ 先看清楚：
>
> `GameConfig`
>
>  目前
>
> **没有**
>
>  
>
> `ZOMBIE_BASE_HP`
>
>  这个常量。如果业务代码里写了 
>
> `GameConfig.ZOMBIE_BASE_HP`
>
> ，却没先去 
>
> `GameConfig`
>
>  加这条常量，IDEA 就会报 "找不到符号"。必须按下面某一套走到底。

**方案一（推荐：普通僵尸血量收口到配置）**

**前置 ①**：先在 `src/util/GameConfig.java` "游戏数值" 段补常量（**先加常量，再写业务代码**）：



```
public static final int ZOMBIE_BASE_HP = 200;
```

**②** `GamePanel.java` 的造怪方法：



```
private Zombie makeZombie(int row, int wave) {
    int y = GameConfig.GRID_START_Y + row * GameConfig.GRID_HEIGHT + 10;
    double r = Math.random();
    if (wave == 1) {
        // 第一波：以普通僵尸为主，少量路障
        if (r < 0.15) return new ConeheadZombie(820, y);
        return new Zombie(820, y, GameConfig.ZOMBIE_BASE_HP,
                GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
    } else if (wave == 2) {
        // 第二波：加入铁桶，路障增多
        if (r < 0.20) return new BucketheadZombie(820, y);
        if (r < 0.45) return new ConeheadZombie(820, y);
        return new Zombie(820, y, GameConfig.ZOMBIE_BASE_HP,
                GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
    } else {
        // 第三波：铁桶 / 路障比例最高
        if (r < 0.30) return new BucketheadZombie(820, y);
        if (r < 0.55) return new ConeheadZombie(820, y);
        return new Zombie(820, y, GameConfig.ZOMBIE_BASE_HP,
                GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
    }
}
```

**方案二（不收口：最少改动，不碰&#x20;**`GameConfig`**）**

造怪方法里普通僵尸血量直接写字面量 `200`，不加任何新常量：



```
private Zombie makeZombie(int row, int wave) {
    int y = GameConfig.GRID_START_Y + row * GameConfig.GRID_HEIGHT + 10;
    double r = Math.random();
    if (wave == 1) {
        if (r < 0.15) return new ConeheadZombie(820, y);
        return new Zombie(820, y, 200, GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
    } else if (wave == 2) {
        if (r < 0.20) return new BucketheadZombie(820, y);
        if (r < 0.45) return new ConeheadZombie(820, y);
        return new Zombie(820, y, 200, GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
    } else {
        if (r < 0.30) return new BucketheadZombie(820, y);
        if (r < 0.55) return new ConeheadZombie(820, y);
        return new Zombie(820, y, 200, GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
    }
}
```

**波次比例表（与代码一致，便于调参核对）：**



| 波次  | 铁桶  | 路障  | 普通  |
| --- | --- | --- | --- |
| 第一波 | 0   | 15% | 85% |
| 第二波 | 20% | 25% | 55% |
| 第三波 | 30% | 25% | 45% |

**自检：**



* 方法签名是 `makeZombie(int row, int wave)`，全工程不再有单参 `makeZombie(row)` 调用；

* 三波比例与上表一致；

* 选方案一：确认 `GameConfig` 已加 `ZOMBIE_BASE_HP`；选方案二：确认方法内是字面量 `200`，没有出现 `GameConfig.ZOMBIE_BASE_HP`。

### D.1.5 胜利判定：第三波出完且清场才胜利

**文件**：`src/game/GamePanel.java`，`actionPerformed` 第 9 步。

**改前（**`:220-225`**）：**



```
//9.判定胜负
long aliveZombies = 0;
for(GameObject o : objList){
    if (o instanceof Zombie) aliveZombies++;
}
if(aliveZombies == 0 && zombiesToSpawn == 0) won = true;
```

**改后：**



```
//9.判定胜负：第三波已出完，且场上没有活僵尸
if (wave == GameConfig.TOTAL_WAVE
        && zombiesToSpawn == 0
        && aliveZombieCount() == 0) {
    won = true;
}
```

**原理：** 旧判定不看波次，第一波清完就可能误判胜利；新判定必须同时满足 "已是第三波 + 该波怪已出完 + 场上清场"。复用 D.1.2 的 `aliveZombieCount()`，不再本地声明 `aliveZombies`。

**自检：** 本段不再出现局部变量 `aliveZombies`；胜利条件含 `wave == TOTAL_WAVE`。

### D.1.6 D.1 编译自检

编译应 0 报错。此时实跑预期：第一波 6 只 → 清场后停顿约 180 帧 → 第二波 8 只 → 再停顿 → 第三波 10 只；第三波清场后弹出 "你赢了"。



***

## D.2 小推车 `Mower`

### D.2.1 新建实体类 `src/entity/Mower.java`

**完整代码（本人敲入）：**



```
package entity;

import util.GameConfig;
import java.awt.*;

public class Mower extends GameObject {

    private final int row;
    private boolean active = false; //待命 false，被触发后 true 向右碾压

    public Mower(int x, int y, int row) {
        super(x, y, GameConfig.MOWER_W, GameConfig.MOWER_H, 1, "res/mower.png");
        this.row = row;
    }

    public void activate() {
        active = true;
    }

    public boolean isActive() {
        return active;
    }

    public int getRow() {
        return row;
    }

    @Override
    public void update() {
        if (active) {
            setX(getX() + GameConfig.MOWER_SPEED);
        }
    }

    public boolean isOutOfRight() {
        return getX() > GameConfig.FRAME_WIDTH + 80;
    }

    // 无 mower.png 时的图形兜底：绿色车体 + 两个轮子
    @Override
    public void paint(Graphics g) {
        super.paint(g);
        g.setColor(new Color(90, 150, 70));
        g.fillRect(getX(), getY() + 10, GameConfig.MOWER_W, 28);
        g.setColor(Color.DARK_GRAY);
        g.fillOval(getX() + 8, getY() + 34, 16, 16);
        g.fillOval(getX() + 36, getY() + 34, 16, 16);
    }
}
```

**逐段原理：**



* **继承&#x20;**`GameObject`：复用坐标、宽高、`isCollide`、`paintOffset` 等公共能力；血量 `1` 仅占位，小推车不参与被啃食；

* `row`**&#x20;字段**：记录属于哪一行，触发与碾压都按同行匹配；`active` 标记待命 / 已出发；

* `update()`：待命时不动；激活后每帧右移 `MOWER_SPEED`（6）；

* `isOutOfRight()`：驶出右边界后供面板回收；

* `paint`**&#x20;兜底**：`super.paint(g)` 先画 `mower.png`（素材缺失时画不出内容），再叠绿色车体 + 轮子。后续 `res/mower.png` 补齐后，删掉兜底的 `fillRect / fillOval` 三行即可，别把 `super.paint(g)` 删掉。

**自检：** 新类能被编译识别；`getRow / activate / isActive / isOutOfRight` 四个方法签名与面板后续调用一致。

### D.2.2 面板字段与初始化

**文件**：`src/game/GamePanel.java`

**① 字段区**（与 `objList / cards` 并列）：



```
private final List<Mower> mowers = new ArrayList<>();
```

> `java.util.List / ArrayList`
>
>  在 
>
> `:9-10`
>
>  已导入，不用再加 import。

**② 抽一个初始化五辆待命车的私有方法**（避免构造器和 `reset()` 各写一遍）：



```
private void initMowers() {
    mowers.clear();
    for (int r = 0; r < GameConfig.GRID_ROW_COUNT; r++) {
        Point mp = getGridPos(r, 0);
        mowers.add(new Mower(GameConfig.MOWER_START_X, mp.y + 20, r));
    }
}
```

**③ 构造器内调用**：放在卡片初始化之后、`timer.start()` 之前（参考现有 `:37-43` 区段）：



```
initMowers();
```

**原理：** 五辆车每行一辆，纵向位置对齐该行格子（`getGridPos(r,0).y + 20`），横向停在 `MOWER_START_X=10`。`initMowers()` 先 `clear()` 再补车，`reset()` 复用它时不会叠车。

### D.2.3 主循环接入：压线触发 + 同行碾压 + 出界回收

**文件**：`src/game/GamePanel.java`，`actionPerformed`。

**插入位置**：放在第 6 步 "僵尸啃食植物" 循环结束之后、第 7 步 "樱桃炸弹" 之前（现有 `:184` 之后）。



```
//6.5 小推车：压线触发；同行有待命车就出车，在行车仍在保护该行，都没有才判负
for (GameObject o : objList) {
    if (!(o instanceof Zombie)) continue;
    Zombie z = (Zombie) o;
    if (z.getX() < GameConfig.LOSE_LINE_X) {
        Mower m = findIdleMower(z.getRow());
        if (m != null) {
            m.activate();
        } else if (findActiveMower(z.getRow()) == null) {
            // 同行既没有待命车、也没有还在碾压的车，才判负
            lost = true;
        }
    }
}

//6.6 已激活的车向右碾压同行僵尸，驶出右边界回收
for (Mower m : mowers) {
    if (!m.isActive()) continue;
    m.update();
    for (GameObject o : objList) {
        if (o instanceof Zombie
                && ((Zombie) o).getRow() == m.getRow()
                && m.isCollide(o)) {
            ((Zombie) o).hurt(GameConfig.MOWER_DAMAGE);
        }
    }
}
mowers.removeIf(Mower::isOutOfRight);
```

**辅助方法**（放在 D.1.2 辅助方法组附近）：



```
// 找同行待命（未出发）的车
private Mower findIdleMower(int row) {
    for (Mower m : mowers) {
        if (m.getRow() == row && !m.isActive()) return m;
    }
    return null;
}

// 找同行仍在向右碾压的车（车驶出右边界已被回收，找不到即 null）
private Mower findActiveMower(int row) {
    for (Mower m : mowers) {
        if (m.getRow() == row && m.isActive()) return m;
    }
    return null;
}
```

**原理（逐条对照）：**



* **压线阈值** `LOSE_LINE_X = 120`：僵尸走到 x<120 才触发，不是等走出左边界；

* **先找同行待命车**：找到就 `activate()` 出车；待命车用完后，同行若还有一辆正在碾压的车（`findActiveMower` 非空），它仍会清掉后面压线的僵尸，不判负；只有待命车和在行车都没有，才 `lost = true`—— 符合原版 "每行一次兜底，车全部用完再压线才失败"；

* **碾压**：激活的车每帧 `update()` 右移，与同行僵尸碰撞就打 `MOWER_DAMAGE(9999)`，一辆车清完整行；

* **回收**：车驶出右边界后 `removeIf` 移除；被清掉的僵尸走现有第 8 步 `toRemove` 统一清理。

**与旧失败判定的衔接：** 现有第 8 步 `:210` 仍保留 `isOutOfLeft()` 判负作为兜底；正常路径下压线阶段已经决定胜负，这一行只防极端漏网，不用删。

### D.2.4 绘制接入

**文件**：`src/game/GamePanel.java`，`paintComponent` 实体绘制循环之后（现有 `:279-281`）：

**改前：**



```
//实体
for(GameObject obj : objList) {
    obj.paint(g);
}
```

**改后：**



```
//实体
for(GameObject obj : objList) {
    obj.paint(g);
}
//小推车（待命车也画在最左侧）
for (Mower m : mowers) {
    m.paint(g);
}
```

**自检：** 待命车静态停在每行最左侧；僵尸压线后该车出发向右，碾过同行僵尸；车驶出右边界消失。

### D.2.5 D.2 编译自检

编译应 0 报错。注意：`Mower` 不在 `objList` 里，所以 D.1.2 的 `aliveZombieCount()`、D.1.5 胜利判定都不会把车算成僵尸，无需额外排除。



***

## D.3 樱桃 3×3 范围爆炸

### D.3.1 先核对：樱桃引信期间免疫已经闭环

**文件**：`src/entity/CherryBomb.java`（现状 `:25-32`）：



```
@Override
public void hurt(int damage){
    //空实现：引信期间免疫一切啃食
}

@Override
public boolean isDead(){
    return false;
}
```

**结论：** 免疫已落地，本步**不要重复添加**。本步只改爆炸范围判定。

### D.3.2 爆炸判定：圆形距离 → 格子 3×3

**文件**：`src/game/GamePanel.java`，第 7 步樱桃炸弹段。

**改前（**`:187-204`**）：**



```
//7.樱桃炸弹爆炸
for(GameObject o : objList){
    if(!(o instanceof CherryBomb)) continue;
    CherryBomb cherry = (CherryBomb)  o;
    if(cherry.isExploded()){
        for(GameObject t : objList){
            if(t instanceof Zombie) {
                Zombie zombie = (Zombie) t;
                double dx = cherry.getX() - zombie.getX();
                double dy = cherry.getY() - zombie.getY();
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance < CherryBomb.EXPLODE_RANGE) {
                    zombie.hurt(CherryBomb.EXPLODE_DAMAGE);
                }
            }
        }
        toRemove.add(cherry);
    }
}
```

**改后（不改樱桃字段名，沿用现有&#x20;**`EXPLODE_DAMAGE`**）：**



```
//7.樱桃炸弹爆炸：以所在格为中心的 3×3 范围
for(GameObject o : objList){
    if(!(o instanceof CherryBomb)) continue;
    CherryBomb cherry = (CherryBomb) o;
    if(cherry.isExploded()){
        int cherryCol = (cherry.getX() - GameConfig.GRID_START_X) / GameConfig.GRID_WIDTH;
        for(GameObject t : objList){
            if(!(t instanceof Zombie)) continue;
            Zombie zombie = (Zombie) t;
            int zombieCol = (zombie.getX() - GameConfig.GRID_START_X) / GameConfig.GRID_WIDTH;
            if (Math.abs(zombie.getRow() - cherry.getRow()) <= 1
                    && Math.abs(zombieCol - cherryCol) <= 1) {
                zombie.hurt(CherryBomb.EXPLODE_DAMAGE);
            }
        }
        toRemove.add(cherry);
    }
}
```

> 若你按 D.3.3 把伤害常量收口并改名为 
>
> `BLAST_DAMAGE`
>
> ，这里的 
>
> `EXPLODE_DAMAGE`
>
>  才同步改成 
>
> `CherryBomb.BLAST_DAMAGE`
>
> ；两套名称必须一致，不要面板用新名、实体留旧名。

**原理：**



* 行：`cherry.getRow()` 来自 `Plant.getRow()`；与僵尸行号差 `<=1` 即上下相邻两行；

* 列：用各自 x 坐标反推格子列号，列差 `<=1` 即左右相邻两列；行列都满足才落在以樱桃为中心的 3×3 内；

* 不再用 `Math.sqrt` 算圆心距离，原版是格子范围，圆形距离会炸到对角偏远处或漏掉贴边目标。

### D.3.3 樱桃常量收口（关闭挂账 A-2，建议本步做）

**现状** `CherryBomb.java:5-7`：



```
private final int EXPLODE_TIME = 30;
public static final int EXPLODE_RANGE = 100;
public static final int EXPLODE_DAMAGE = 1000;
```

**①&#x20;**`GameConfig.java`**&#x20;补常量**（"游戏数值" 段）：



```
public static final int CHERRY_FUSE_FRAMES = 30;   //引信帧数
public static final int CHERRY_BLAST_DAMAGE = 1000; //爆炸伤害
```

**②&#x20;**`CherryBomb.java`**&#x20;改为引用配置：**



```
private int bombTimer = 0;
private final int fuse = GameConfig.CHERRY_FUSE_FRAMES;
public static final int BLAST_DAMAGE = GameConfig.CHERRY_BLAST_DAMAGE;
private boolean exploded = false;
```

**③&#x20;**`update()`**&#x20;内引用改名后的字段：**

**改前：**



```
if(bombTimer >= EXPLODE_TIME){
```

**改后：**



```
if(bombTimer >= fuse){
```

**④ 删除已不再使用的&#x20;**`EXPLODE_RANGE`：3×3 判定不再需要像素半径，该常量整行删除。

**字段名与面板必须一致：**



* 走本收口方案：`CherryBomb` 字段叫 `BLAST_DAMAGE`，面板 D.3.2 伤害调用写 `CherryBomb.BLAST_DAMAGE`；

* 不走收口：`CherryBomb` 保留 `EXPLODE_DAMAGE`，面板写 `CherryBomb.EXPLODE_DAMAGE`。

> 若你选择暂不收口：保留 
>
> `EXPLODE_DAMAGE=1000`
>
> ，面板继续引用 
>
> `EXPLODE_DAMAGE`
>
> ；
>
> `EXPLODE_RANGE`
>
>  在改成 3×3 后已无引用，应删除以免未使用字段警告。

**自检：** 全工程搜索 `EXPLODE_RANGE` 应 0 命中；爆炸只打 3×3 内同行相邻两行、相邻两列的僵尸；樱桃引信期间仍免疫啃食；面板调用的伤害字段名与实体类里的字段名完全一致。



***

## D.4 重开与交互修正

### D.4.1 面板补 `reset()` 方法

**文件**：`src/game/GamePanel.java`。



```
public void reset() {
    objList.clear();
    mowers.clear();
    for (SeedCard c : cards) {
        c.cooldownTimer = 0;
    }
    sunNum = GameConfig.INITIAL_SUN;
    selected = null;
    sunDropTimer = 0;
    zombieSpawnTimer = 0;
    zombiesToSpawn = GameConfig.WAVE1_COUNT;
    wave = 1;
    interWaveTimer = 0;
    won = false;
    lost = false;
    initMowers(); //补回五辆待命车
}
```

**逐项原理：**



* `objList.clear()` 清掉所有植物、僵尸、子弹、阳光；`mowers.clear()` 清掉旧车，再由 `initMowers()` 补新车；

* 五张卡片冷却计时清零；阳光回到开局值；取消选中；

* 所有计时器（天降阳光、出怪、波间休整）归零，波次回到第一波；胜负标志复位；

* 注意 `sunDropTimer` 也要复位 —— 旧版 `reset` 草案漏了它，否则重开后第一朵天降阳光会延迟异常。

### D.4.2 鼠标监听：胜负后点击任意处重开

**文件**：`src/game/GamePanel.java`，构造器内 `mouseClicked` 最开头（`mx / my` 取出之后，捡阳光判断之前）。

**改前**（监听器入口，现有 `:46-48`）：



```
public void mouseClicked(MouseEvent e) {
    int mx = e.getX();
    int my = e.getY();

    //1.先捡阳光
```

**改后：**



```
public void mouseClicked(MouseEvent e) {
    int mx = e.getX();
    int my = e.getY();

    //胜负画面：点击任意处重开
    if (lost || won) {
        reset();
        return;
    }

    //1.先捡阳光
```

**原理：** 结算状态下 `actionPerformed` 早已 `return`，画面冻结；鼠标监听仍在，所以在监听最前面拦截点击，`reset()` 复位后直接返回，不再走捡阳光 / 选卡 / 种植。

### D.4.3 再点一次已选中卡片：取消选中

**文件**：`src/game/GamePanel.java`，卡片选中分支。

**改前（**`:67-76`**）：**



```
//2.点卡片选中
if(my < GameConfig.CARD_Y + GameConfig.CARD_H) {
    for (SeedCard card : cards) {
        if(hitCard(card,mx,my)) {
            if(sunNum >= card.sunCost && card.cooldownTimer <= 0) {
                selected = card;
            }
            return;
        }
    }
}
```

**改后：**



```
//2.点卡片：选中 / 再点取消
if(my < GameConfig.CARD_Y + GameConfig.CARD_H) {
    for (SeedCard card : cards) {
        if(hitCard(card,mx,my)) {
            if (selected == card) {
                selected = null; //再点同一张：取消选中
            } else if (sunNum >= card.sunCost && card.cooldownTimer <= 0) {
                selected = card;
            }
            return;
        }
    }
}
```

**原理：** 先判断点的是不是当前已选中的卡，是就取消；否则再按 "阳光够 + 冷却好" 门槛选中。阳光不足或冷却中的卡点了不会改变选中状态。

### D.4.4 胜负文字用 `FontMetrics` 真正居中

**文件**：`src/game/GamePanel.java`，`drawCenter`。

**改前（**`:339-345`**）：**



```
private void drawCenter(Graphics g, String text) {
    g.setColor(new Color(0,0,0,160));
    g.fillRect(0,200,getWidth(),120);
    g.setColor(Color.WHITE);
    g.setFont(new Font("微软雅黑", Font.BOLD, 36));
    g.drawString(text,getWidth()/2 - 120,270);
}
```

**改后：**



```
private void drawCenter(Graphics g, String text) {
    g.setColor(new Color(0, 0, 0, 160));
    g.fillRect(0, 200, getWidth(), 120);
    g.setColor(Color.WHITE);
    g.setFont(new Font("微软雅黑", Font.BOLD, 36));
    FontMetrics fm = g.getFontMetrics();
    int tx = (getWidth() - fm.stringWidth(text)) / 2;
    g.drawString(text, tx, 270);
}
```

**原理：** 旧写法硬编码左移 `120`，只适配 "你赢了！" 这种短句；长句（如 "僵尸吃到脑子了……"）会偏左。`FontMetrics.stringWidth` 量出文字实际宽度，按 `(面板宽 - 字宽)/2` 算起点，任意长度都居中。`FontMetrics` 在 `java.awt.*`（`:7`）已覆盖，不用加 import。

### D.4.5 D.4 自检



* `reset()` 调用后：场上清空、五辆新车就位、阳光 100、卡片冷却清零、回到第一波；

* 胜负画面点鼠标任意位置即重开，不会先捡阳光或种植物；

* 选中卡片后再点同一张，黄框消失；

* 两句结算文字都在遮罩条水平居中。



***

## D.5 编译与实跑验收清单

### 5.1 编译验收

全量编译命令（在项目根 `D:\PlantsVsZombies` 下执行）：



```
$files = Get-ChildItem -LiteralPath "src" -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding utf8 -d "$env:TEMP\pvz_d_check" $files
```

预期：**0 报错**。常见报错对照：



| 报错信息                                                                  | 原因                            | 处理                                                                                |
| --------------------------------------------------------------------- | ----------------------------- | --------------------------------------------------------------------------------- |
| 找不到符号 `Mower`                                                         | 新类未建或包名不是 `entity`            | 确认 `src/entity/Mower.java`，首行 `package entity;`                                   |
| `makeZombie` 参数个数不匹配                                                  | 调用处还是单参                       | D.1.3 出怪调用改 `makeZombie(row, wave)`                                               |
| 找不到符号 `ZOMBIE_BASE_HP` / `CHERRY_FUSE_FRAMES` / `CHERRY_BLAST_DAMAGE` | 业务代码引用了尚未在 `GameConfig` 定义的常量 | 二选一：① 先按 D.1.4 方案一 / D.3.3 在 `GameConfig` 补常量；② 改回 D.1.4 方案二 / 不收口写法，业务代码里不引用这些常量 |
| 找不到符号 `BLAST_DAMAGE`                                                  | 实体改了字段名，面板还在调用；或反之            | 实体与面板字段名必须一致：收口都用 `BLAST_DAMAGE`，不收口都用 `EXPLODE_DAMAGE`                           |
| `aliveZombieCount()` 重复定义                                             | D.1.5 旧局部遍历没删干净               | 删除旧 `aliveZombies` 局部变量，只留辅助方法                                                    |

### 5.2 实跑验收（对照最终验收）



* [ ] 分三波出怪：6 → 停顿 → 8 → 停顿 → 10，强度逐波递增；

* [ ] 波间有明显停顿，不会两波混场；

* [ ] 每行一辆待命小推车；僵尸压线先出车碾压同行；同行车用完再压线才失败；

* [ ] 樱桃以落点为中心炸 3×3，引信期间不会被啃死；

* [ ] 第三波清场弹出 "你赢了！"；漏过底线弹出失败文案；

* [ ] 胜负画面点击任意处重开，回到开局状态；

* [ ] 卡片可再点取消选中；结算文字水平居中；

* [ ] 全程无编译报错、无卡死在结算画面。



***

## D.6 本步挂账与未决事项（并入统一待办，D/E 后复核）



| 编号     | 事项                                | 本步状态                                                                                                                                    | 后续时机                      |
| ------ | --------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------- | ------------------------- |
| A-1    | 普通僵尸血量收口 `ZOMBIE_BASE_HP`         | **已闭环**：`GameConfig:25` 已补 `=200`，`makeZombie` 三处引用（D.1 报告核验）                                                                           | 无                         |
| A-2    | 樱桃引信 / 伤害常量收口 `GameConfig`        | 可选：D.3.3 收口；`EXPLODE_RANGE` 改 3×3 后已删                                                                                                   | 同上                        |
| E - 素材 | `res/mower.png` 缺失，当前用绿色车体 + 轮子兜底 | D.2.1 兜底图形就位。**删除顺序**：先放图进 `res/` → 构造器加载 → 实跑确认真图显示 → 再删兜底形状（`fillRect/fillOval` 几行，保留 `super.paint(g)`；也可整个 `paint` 重写删掉）；图未接线前兜底一律保留 | D 步全部完成后先提醒补图，E 步素材归置时定取舍 |
| C-9    | 路障 / 铁桶整图取舍与接线                    | 未动，保留代码帽子 / 桶叠加                                                                                                                         | D、E 步做完后连同清单一起定           |
| C-7    | GIF / 拆帧动画播放                      | 未动，程序化浮动兜底                                                                                                                              | F 步前后提醒                   |
| B-P3   | 卡槽底图与植物缩略图等比缩放                    | 未动                                                                                                                                      | E 步素材                     |
| B-P4a  | 冷却进度遮罩替代整卡压灰                      | 未动                                                                                                                                      | 可选增强                      |
| B-P4b  | 选中卡片缩略图跟随鼠标预览                     | 未动                                                                                                                                      | 可选增强                      |



***

## 附录：本步涉及的文件清单



| 文件                                                                     | 本步改动                                                                           |
| ---------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| `src/game/GamePanel.java`                                              | 波次字段 / 辅助方法 / 出怪循环 / 造怪方法 / 胜利判定 / 小推车接入与绘制 / 樱桃 3×3 / `reset()` / 鼠标交互 / 文字居中 |
| `src/entity/Mower.java`                                                | 新建：小推车实体                                                                       |
| `src/entity/CherryBomb.java`                                           | 常量收口（可选建议），删除废弃 `EXPLODE_RANGE`                                                |
| `src/util/GameConfig.java`                                             | 补 `ZOMBIE_BASE_HP`、`CHERRY_FUSE_FRAMES`、`CHERRY_BLAST_DAMAGE`（按收口方案）           |
| `src/entity/Zombie.java`、`ConeheadZombie.java`、`BucketheadZombie.java` | 本步不改，复用现有 `getRow / setRow / hurt / isDead / isOutOfLeft`                      |