package game;

import entity.*;
import util.GameConfig;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 游戏主面板：承载实体、卡槽、输入事件与主循环。
 */
public class GamePanel extends JPanel implements ActionListener {

    private final Timer timer; // 游戏定时器
    private final List<GameObject> objList = new ArrayList<>(); // 存放游戏实体
    private final List<SeedCard> cards = new ArrayList<>();
    private final List<Mower> mowers = new ArrayList<>();

    private int sunNum = GameConfig.INITIAL_SUN; // 阳光数量
    private SeedCard selected; // 当前选中的卡片
    private Point mousePos; // 鼠标当前位置（跟随预览/悬停高亮用）
    private boolean shovelActive = false; // 铲子是否激活
    private int sunDropTimer = 0;
    private int zombieSpawnTimer = 0;
    private int zombiesToSpawn = GameConfig.WAVE1_COUNT;
    private int wave = 1;
    private int interWaveTimer = 0;
    private boolean won = false;
    private boolean lost = false;

    private Image bgImg;
    private Image sunIcon;
    private Image shovelIcon;

    public GamePanel() {
        setPreferredSize(new Dimension(
                GameConfig.FRAME_WIDTH, GameConfig.FRAME_HEIGHT));
        setDoubleBuffered(true); // 防闪烁
        bgImg = new ImageIcon("res/bg.png").getImage();
        sunIcon = new ImageIcon("res/sun.png").getImage();
        shovelIcon = new ImageIcon("res/shovel.png").getImage();

        // 初始化五张卡片：类型，造价，冷却帧，贴图
        cards.add(new SeedCard("sunflower", 50, GameConfig.COOLDOWN_SUNFLOWER, "res/sunflower.png"));
        cards.add(new SeedCard("peashooter", 100, GameConfig.COOLDOWN_PEASHOOTER, "res/peashooter.png"));
        cards.add(new SeedCard("snowpea", 175, GameConfig.COOLDOWN_SNOWPEA, "res/snowpea.png"));
        cards.add(new SeedCard("wallnut", 50, GameConfig.COOLDOWN_WALLNUT, "res/wallnut.png"));
        cards.add(new SeedCard("cherry", 150, GameConfig.COOLDOWN_CHERRY, "res/cherry.png"));

        initMowers();

        timer = new Timer(30, this); // 30ms 刷新一次
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int mx = e.getX();
                int my = e.getY();

                // 胜负画面：点击任意处重开
                if (lost || won) {
                    reset();
                    return;
                }

                // 1.先捡阳光（最上层优先，命中框居中放大）
                Sun picked = sunAt(mx, my);
                if (picked != null) {
                    objList.remove(picked);
                    sunNum += GameConfig.SUN_VALUE;
                    return;
                }

                // 2.铲子槽位切换
                if (hitShovel(mx, my)) {
                    shovelActive = !shovelActive;
                    selected = null;
                    return;
                }

                // 2.1 铲子激活：点选植物移除
                if (shovelActive) {
                    int sc = getColByX(mx);
                    int sr = getRowByY(my);
                    if (sc != -1 && sr != -1) {
                        Plant target = plantAt(sr, sc);
                        if (target != null) {
                            objList.remove(target);
                            shovelActive = false;
                        }
                    }
                    return;
                }

                // 3.点卡片选中
                if (my < GameConfig.CARD_Y + GameConfig.CARD_H) {
                    for (SeedCard card : cards) {
                        if (hitCard(card, mx, my)) {
                            if (selected == card) {
                                selected = null;
                            } else if (sunNum >= card.sunCost && card.cooldownTimer <= 0) {
                                selected = card;
                            }
                            return;
                        }
                    }
                }

                // 3.点格子种植
                if (selected == null) {
                    return;
                }
                int col = getColByX(mx);
                int row = getRowByY(my);
                if (col == -1 || row == -1) {
                    return;
                }
                if (plantAt(row, col) != null) {
                    return;
                }
                if (sunNum < selected.sunCost) {
                    return;
                }

                Point p = getGridPos(row, col);
                Plant plant = selected.createPlant(p.x, p.y);
                if (plant == null) {
                    return;
                }
                plant.setRow(row);
                plant.setCol(col);
                int px = p.x + (GameConfig.GRID_WIDTH - plant.getWidth()) / 2;
                int py = p.y + (GameConfig.GRID_HEIGHT - plant.getHeight()) / 2;
                plant.setX(px);
                plant.setY(py);
                objList.add(plant);
                sunNum -= selected.sunCost;
                selected.cooldownTimer = selected.cooldown;
                selected = null;
            }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                mousePos = new Point(e.getX(), e.getY());
            }
        });
        timer.start();
    }

    // 游戏循环：更新所有物体，重绘画面
    @Override
    public void actionPerformed(ActionEvent e) {

        if (lost || won) {
            repaint();
            return;
        }

        // 1.全局掉落阳光
        sunDropTimer++;
        if (sunDropTimer >= GameConfig.SKY_SUN_INTERVAL) {
            sunDropTimer = 0;
            int randomX = (int) (Math.random() * (GameConfig.SUN_SPAWN_MAX_X - GameConfig.SUN_SPAWN_MIN_X))
                    + GameConfig.SUN_SPAWN_MIN_X;
            objList.add(new Sun(randomX, 0));
        }

        // 2.卡片冷却倒计时
        for (SeedCard card : cards) {
            if (card.cooldownTimer > 0) {
                card.cooldownTimer--;
            }
        }

        // 3.生成僵尸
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
            interWaveTimer++;
            if (interWaveTimer >= GameConfig.INTER_WAVE_DELAY && wave < GameConfig.TOTAL_WAVE) {
                interWaveTimer = 0;
                wave++;
                zombiesToSpawn = zombieCountOf(wave);
            }
        }

        // 4.更新实体，并收集本帧动作产物
        List<GameObject> newborns = new ArrayList<>();
        for (GameObject o : objList) {
            o.update();
            if (o instanceof Plant) {
                Plant plant = (Plant) o;
                plant.setHasTarget(hasZombieInRow(plant.getRow()));
                GameObject produced = plant.act();
                if (produced != null) {
                    newborns.add(produced);
                }
            }
        }
        objList.addAll(newborns);

        // 本帧快照：后续碰撞与清理统一遍历快照，避免边遍历边增删触发并发修改异常
        List<GameObject> snapshot = new ArrayList<>(objList);
        List<GameObject> toRemove = new ArrayList<>();

        // 5.子弹打僵尸
        for (GameObject b : snapshot) {
            if (!(b instanceof Bullet)) continue;
            Bullet bullet = (Bullet) b;
            for (GameObject t : snapshot) {
                if (!(t instanceof Zombie)) continue;
                Zombie zombie = (Zombie) t;
                if (bullet.isCollide(zombie) && bullet.getRow() == zombie.getRow()) {
                    zombie.hurt(bullet.getDamage());
                    if (bullet instanceof IceBullet) {
                        zombie.applySlow();
                    }
                    toRemove.add(bullet);
                    break;
                }
            }
        }

        // 6.僵尸啃食植物
        for (GameObject o : snapshot) {
            if (!(o instanceof Zombie)) continue;
            Zombie zombie = (Zombie) o;
            boolean eating = false;
            for (GameObject p : snapshot) {
                if (!(p instanceof Plant)) continue;
                Plant plant = (Plant) p;
                if (zombie.getRow() == plant.getRow() && zombie.isCollide(plant)) {
                    eating = true;
                    plant.hurt(GameConfig.ZOMBIE_EAT_DAMAGE);
                    if (plant.isDead()) {
                        toRemove.add(plant);
                    }
                    break;
                }
            }
            zombie.setEating(eating);
        }

        // 小推车：僵尸越过防线时触发
        for (GameObject o : snapshot) {
            if (!(o instanceof Zombie)) continue;
            Zombie z = (Zombie) o;
            if (z.getX() < GameConfig.LOSE_LINE_X) {
                Mower m = findIdleMower(z.getRow());
                if (m != null) {
                    m.activate();
                } else if (findActiveMower(z.getRow()) == null) {
                    lost = true;
                }
            }
        }

        // 已激活的小推车沿本行清场
        for (Mower m : mowers) {
            if (!m.isActive()) continue;
            m.update();
            for (GameObject o : snapshot) {
                if (o instanceof Zombie
                        && ((Zombie) o).getRow() == m.getRow()
                        && m.isCollide(o)) {
                    ((Zombie) o).hurt(GameConfig.MOWER_DAMAGE);
                }
            }
        }
        mowers.removeIf(Mower::isOutOfRight);

        // 7.樱桃炸弹：僵尸进入 3×3 范围即引爆；兜底引信到点也自行自爆
        for (GameObject o : snapshot) {
            if (!(o instanceof CherryBomb)) continue;
            CherryBomb cherry = (CherryBomb) o;
            int cherryCx = cherry.getX() + cherry.getWidth() / 2;
            int cherryCy = cherry.getY() + cherry.getHeight() / 2;
            boolean near = false;
            for (GameObject t : snapshot) {
                if (!(t instanceof Zombie)) continue;
                Zombie zombie = (Zombie) t;
                int zombieCx = zombie.getX() + zombie.getWidth() / 2;
                int zombieCy = zombie.getY() + zombie.getHeight() / 2;
                if (Math.abs(zombieCy - cherryCy) <= GameConfig.GRID_HEIGHT
                        && Math.abs(zombieCx - cherryCx) <= GameConfig.GRID_WIDTH) {
                    near = true;
                    zombie.hurt(CherryBomb.BLAST_DAMAGE);
                }
            }
            if (near) {
                cherry.detonate();
            }
            if (near || cherry.isExploded()) {
                toRemove.add(cherry);
            }
        }

        // 8.清理死亡、出界、过期对象
        for (GameObject o : snapshot) {
            if (o instanceof Zombie) {
                Zombie zombie = (Zombie) o;
                if (zombie.isOutOfLeft()) lost = true;
                if (zombie.isDead() || zombie.isOutOfLeft()) toRemove.add(zombie);
            } else if (o instanceof Bullet && ((Bullet) o).isOutOfScreen()) {
                toRemove.add(o);
            } else if (o instanceof Sun && ((Sun) o).isExpired()) {
                toRemove.add(o);
            }
        }
        objList.removeAll(toRemove);

        // 9.判定胜负
        if (wave == GameConfig.TOTAL_WAVE
                && zombiesToSpawn == 0
                && aliveZombieCount() == 0) {
            won = true;
        }

        repaint();
    }

    // 绘制所有物体
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(bgImg, 0, 0, getWidth(), getHeight(), null);

        // 草坪格子线
        g.setColor(new Color(0, 0, 0, 35));
        for (int r = 0; r < GameConfig.GRID_ROW_COUNT; r++) {
            for (int c = 0; c < GameConfig.GRID_COL_COUNT; c++) {
                int gx = GameConfig.GRID_START_X + c * GameConfig.GRID_WIDTH;
                int gy = GameConfig.GRID_START_Y + r * GameConfig.GRID_HEIGHT;
                g.drawRect(gx, gy, GameConfig.GRID_WIDTH, GameConfig.GRID_HEIGHT);
            }
        }

        // 顶部托盘背景
        g.setColor(new Color(122, 84, 46));
        g.fillRect(0, 0, getWidth(), GameConfig.TRAY_H);
        g.setColor(new Color(88, 58, 28));
        g.fillRect(0, GameConfig.TRAY_H - 6, getWidth(), 6);

        // 左侧阳光计数器
        g.setColor(new Color(58, 38, 20));
        g.fillRoundRect(16, 18, 110, 50, 12, 12);
        g.drawImage(sunIcon, 26, 24, 36, 36, null);
        g.setColor(Color.WHITE);
        g.setFont(new Font("微软雅黑", Font.BOLD, 20));
        g.drawString(String.valueOf(sunNum), 72, 54);

        // 卡片栏
        for (int i = 0; i < cards.size(); i++) {
            SeedCard c = cards.get(i);
            int x = GameConfig.CARD_START_X + i * (GameConfig.CARD_W + GameConfig.CARD_GAP);

            // 卡片底图
            g.drawImage(c.image, x, GameConfig.CARD_Y, GameConfig.CARD_W, GameConfig.CARD_H, null);

            // 阳光不足整卡压灰
            if (sunNum < c.sunCost) {
                g.setColor(new Color(0, 0, 0, 120));
                g.fillRect(x, GameConfig.CARD_Y, GameConfig.CARD_W, GameConfig.CARD_H);
            }
            // 冷却中按进度从上往下遮罩
            if (c.cooldownTimer > 0) {
                int maskH = (int) ((double) c.cooldownTimer / c.cooldown * GameConfig.CARD_H);
                g.setColor(new Color(0, 0, 0, 120));
                g.fillRect(x, GameConfig.CARD_Y, GameConfig.CARD_W, maskH);
            }

            // 选中黄框
            if (selected == c) {
                g.setColor(Color.YELLOW);
                g.drawRect(x - 2, GameConfig.CARD_Y - 2, GameConfig.CARD_W + 4, GameConfig.CARD_H + 4);
            }

            // 造价
            g.setColor(new Color(0, 0, 0, 160));
            g.fillRect(x, GameConfig.CARD_Y + GameConfig.CARD_H - 18, GameConfig.CARD_W, 18);
            g.setColor(Color.WHITE);
            g.setFont(new Font("微软雅黑", Font.BOLD, 14));
            g.drawString(String.valueOf(c.sunCost), x + 6, GameConfig.CARD_Y + GameConfig.CARD_H - 5);
        }

        // 铲子槽位
        {
            int sx = shovelX();
            g.setColor(new Color(90, 60, 30));
            g.fillRect(sx, GameConfig.CARD_Y, GameConfig.CARD_W, GameConfig.CARD_H);
            if (shovelIcon != null) {
                g.drawImage(shovelIcon, sx, GameConfig.CARD_Y, GameConfig.CARD_W, GameConfig.CARD_H, null);
            }
            g.setColor(shovelActive ? Color.YELLOW : new Color(88, 58, 28));
            g.drawRect(sx - 2, GameConfig.CARD_Y - 2, GameConfig.CARD_W + 4, GameConfig.CARD_H + 4);
        }

        // 实体
        for (GameObject obj : objList) {
            obj.paint(g);
            if (obj instanceof Zombie) {
                drawZombieHp(g, (Zombie) obj);
            }
        }

        // 小推车
        for (Mower m : mowers) {
            m.paint(g);
        }

        // 选中卡片跟随鼠标预览 + 悬停格子高亮
        if (selected != null && mousePos != null) {
            int hcol = getColByX(mousePos.x);
            int hrow = getRowByY(mousePos.y);
            if (hcol != -1 && hrow != -1) {
                Point hp = getGridPos(hrow, hcol);
                boolean occupied = plantAt(hrow, hcol) != null;
                g.setColor(occupied ? new Color(255, 0, 0, 60) : new Color(255, 255, 0, 60));
                g.fillRect(hp.x, hp.y, GameConfig.GRID_WIDTH, GameConfig.GRID_HEIGHT);
            }
            if (selected.image != null) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.6f));
                g.drawImage(selected.image,
                        mousePos.x - GameConfig.CARD_W / 2,
                        mousePos.y - GameConfig.CARD_H / 2,
                        GameConfig.CARD_W, GameConfig.CARD_H, null);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
            }
        }

        if (won) drawCenter(g, "你赢了！");
        if (lost) drawCenter(g, "僵尸吃到脑子了……");
    }

    // 坐标转换
    public int getColByX(int mouseX) {
        int offset = mouseX - GameConfig.GRID_START_X;
        if (offset < 0) return -1;
        int col = offset / GameConfig.GRID_WIDTH;
        if (col >= GameConfig.GRID_COL_COUNT) return -1;
        return col;
    }

    public int getRowByY(int mouseY) {
        int offset = mouseY - GameConfig.GRID_START_Y;
        if (offset < 0) return -1;
        int row = offset / GameConfig.GRID_HEIGHT;
        if (row >= GameConfig.GRID_ROW_COUNT) return -1;
        return row;
    }

    public Point getGridPos(int row, int col) {
        int x = GameConfig.GRID_START_X + col * GameConfig.GRID_WIDTH;
        int y = GameConfig.GRID_START_Y + row * GameConfig.GRID_HEIGHT;
        return new Point(x, y);
    }

    private int shovelX() {
        return GameConfig.CARD_START_X + cards.size() * (GameConfig.CARD_W + GameConfig.CARD_GAP);
    }

    private boolean hitShovel(int mx, int my) {
        int sx = shovelX();
        return mx >= sx && mx <= sx + GameConfig.CARD_W
                && my >= GameConfig.CARD_Y && my <= GameConfig.CARD_Y + GameConfig.CARD_H;
    }

    private boolean hitCard(SeedCard card, int mx, int my) {
        int index = cards.indexOf(card);
        int x = GameConfig.CARD_START_X + index * (GameConfig.CARD_W + GameConfig.CARD_GAP);
        return mx >= x && mx <= GameConfig.CARD_W + x
                && my >= GameConfig.CARD_Y && my <= GameConfig.CARD_Y + GameConfig.CARD_H;
    }

    private Plant plantAt(int row, int col) {
        for (GameObject o : objList) {
            if (o instanceof Plant) {
                Plant plant = (Plant) o;
                if (plant.getRow() == row && plant.getCol() == col) {
                    return plant;
                }
            }
        }
        return null;
    }

    // 命中最上层的阳光：倒序遍历后绘制的在最上层；命中框按中心外扩 5px，容错边缘点击
    Sun sunAt(int mx, int my) {
        for (int i = objList.size() - 1; i >= 0; i--) {
            GameObject obj = objList.get(i);
            if (obj instanceof Sun) {
                int cx = obj.getX() + obj.getWidth() / 2;
                int cy = obj.getY() + obj.getHeight() / 2;
                int halfX = obj.getWidth() / 2 + 5;
                int halfY = obj.getHeight() / 2 + 5;
                if (Math.abs(mx - cx) <= halfX && Math.abs(my - cy) <= halfY) {
                    return (Sun) obj;
                }
            }
        }
        return null;
    }

    private void initMowers() {
        mowers.clear();
        for (int r = 0; r < GameConfig.GRID_ROW_COUNT; r++) {
            Point mp = getGridPos(r, 0);
            mowers.add(new Mower(GameConfig.MOWER_START_X, mp.y + 20, r));
        }
    }

    public void reset() {
        objList.clear();
        mowers.clear();
        for (SeedCard c : cards) {
            c.cooldownTimer = 0;
        }
        sunNum = GameConfig.INITIAL_SUN;
        selected = null;
        shovelActive = false;
        mousePos = null;
        sunDropTimer = 0;
        zombieSpawnTimer = 0;
        zombiesToSpawn = GameConfig.WAVE1_COUNT;
        wave = 1;
        interWaveTimer = 0;
        won = false;
        lost = false;
        initMowers();
    }

    private Mower findIdleMower(int row) {
        for (Mower m : mowers) {
            if (m.getRow() == row && !m.isActive()) {
                return m;
            }
        }
        return null;
    }

    private Mower findActiveMower(int row) {
        for (Mower m : mowers) {
            if (m.getRow() == row && m.isActive()) {
                return m;
            }
        }
        return null;
    }

    private Zombie makeZombie(int row, int wave) {
        int y = GameConfig.GRID_START_Y + row * GameConfig.GRID_HEIGHT + 10;
        double r = Math.random();
        if (wave == 1) {
            if (r < 0.15) return new ConeheadZombie(820, y);
            return new Zombie(820, y, GameConfig.ZOMBIE_BASE_HP,
                    GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
        } else if (wave == 2) {
            if (r < 0.20) return new BucketheadZombie(820, y);
            if (r < 0.45) return new ConeheadZombie(820, y);
            return new Zombie(820, y, GameConfig.ZOMBIE_BASE_HP,
                    GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
        } else {
            if (r < 0.30) return new BucketheadZombie(820, y);
            if (r < 0.55) return new ConeheadZombie(820, y);
            return new Zombie(820, y, GameConfig.ZOMBIE_BASE_HP,
                    GameConfig.ZOMBIE_BASE_SPEED, "res/zombie.png");
        }
    }

    // 第 wave 波应出怪数
    private int zombieCountOf(int w) {
        switch (w) {
            case 2:
                return GameConfig.WAVE2_COUNT;
            case 3:
                return GameConfig.WAVE3_COUNT;
            default:
                return GameConfig.WAVE1_COUNT;
        }
    }

    // 第 wave 波的出怪间隔
    private int spawnIntervalOf(int w) {
        switch (w) {
            case 2:
                return GameConfig.SPAWN_INTERVAL_W2;
            case 3:
                return GameConfig.SPAWN_INTERVAL_W3;
            default:
                return GameConfig.SPAWN_INTERVAL_W1;
        }
    }

    private long aliveZombieCount() {
        long n = 0;
        for (GameObject obj : objList) {
            if (obj instanceof Zombie) n++;
        }
        return n;
    }

    private boolean hasZombieInRow(int row) {
        for (GameObject o : objList) {
            if (o instanceof Zombie && ((Zombie) o).getRow() == row) {
                return true;
            }
        }
        return false;
    }

    private void drawZombieHp(Graphics g, Zombie z) {
        if (z.getMaxHp() <= 0) return;
        int w = z.getWidth();
        int bx = z.getX();
        int by = z.getY() - 10;
        double ratio = Math.max(0, Math.min(1, (double) z.getHp() / z.getMaxHp()));
        g.setColor(Color.BLACK);
        g.fillRect(bx - 1, by - 1, w + 2, 5);
        g.setColor(ratio > 0.5 ? Color.GREEN : ratio > 0.25 ? Color.YELLOW : Color.RED);
        g.fillRect(bx, by, (int) (w * ratio), 3);
    }

    private void drawCenter(Graphics g, String text) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 200, getWidth(), 120);
        g.setColor(Color.WHITE);
        g.setFont(new Font("微软雅黑", Font.BOLD, 36));
        FontMetrics fm = g.getFontMetrics();
        int tx = (getWidth() - fm.stringWidth(text)) / 2;
        g.drawString(text, tx, 270);
    }

    public List<GameObject> getObjList() {
        return objList;
    }

    public int getSunNum() {
        return sunNum;
    }

    public void setSunNum(int sunNum) {
        this.sunNum = sunNum;
    }
}
