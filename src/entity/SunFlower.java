package entity;

import util.GameConfig;
import java.awt.Graphics;

/**
 * 向日葵：按固定间隔产出阳光。
 */
public class SunFlower extends Plant {
    private int time = 0;

    public SunFlower(int x, int y) {
        super(x, y, 60, 60, "res/sunflower.png", 300);
    }

    @Override
    public void update() {
        super.update();
        time++;
    }

    @Override
    public GameObject act() {
        if (time >= GameConfig.SUNFLOWER_INTERVAL) {
            time = 0;
            return new Sun(getX() + 15, getY() + 10);
        }
        return null;
    }

    @Override
    public void paint(Graphics g) {
        int bounce = (int) (Math.abs(Math.sin(age / 10.0)) * 5);
        paintOffset(g, 0, -bounce);
    }
}
