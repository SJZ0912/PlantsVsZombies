package entity;

import util.GameConfig;
import java.awt.Graphics;

/**
 * 寒冰射手：本行有目标时射出减速冰豆。
 */
public class SnowPea extends Plant {
    private int time = 0;
    private int recoil = 0;

    public SnowPea(int x, int y) {
        super(x, y, 60, 60, "res/snowpea.png", 300);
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
            IceBullet bullet = new IceBullet(getX() + 40, getY() + 20);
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
