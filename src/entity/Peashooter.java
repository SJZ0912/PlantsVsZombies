package entity;

import util.GameConfig;
import java.awt.Graphics;

/**
 * 豌豆射手：本行有目标时按间隔射出豌豆。
 */
public class Peashooter extends Plant {
    // 发射计时器
    private int time = 0;
    // 开火后座帧数
    private int recoil = 0;

    public Peashooter(int x, int y) {
        super(x, y, 60, 60, "res/peashooter.png", 300);
    }

    @Override
    public void update() {
        super.update();
        time++;
        if (recoil > 0) {
            recoil--;
        }
    }

    @Override
    public GameObject act() {
        if (!hasTarget()) {
            return null;
        }
        if (time >= GameConfig.PEA_SHOOT_INTERVAL) {
            time = 0;
            recoil = 6;
            Bullet bullet = new Bullet(
                    getX() + 40, getY() + 20,
                    "res/pea.png", GameConfig.PEA_DAMAGE);
            bullet.setRow(getRow());
            return bullet;
        }
        return null;
    }

    @Override
    public void paint(Graphics g) {
        int bob = (int) (Math.sin(age / 8.0) * 3);
        paintOffset(g, -recoil, bob);
    }
}
