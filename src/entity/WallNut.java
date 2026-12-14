package entity;

import java.awt.Graphics;

/**
 * 坚果墙：高血量阻挡，不攻击。
 */
public class WallNut extends Plant {
    public WallNut(int x, int y) {
        super(x, y, 60, 80, "res/wallnut.png", 1000);
    }

    @Override
    public void paint(Graphics g) {
        int bob = (int) (Math.sin(age / 10.0) * 2);
        paintOffset(g, 0, bob);
    }
}
