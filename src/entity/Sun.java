package entity;

import util.GameConfig;
import java.awt.Graphics;

/**
 * 阳光：下落至地面后停留一段时间，到期回收。
 */
public class Sun extends GameObject {
    private final int fallSpeed = 1;
    private final int stayFrames = 250;
    private int stayTimer = 0;
    private boolean landed = false;

    public Sun(int x, int y) {
        super(x, y, 30, 30, 0, "res/sun.png");
    }

    @Override
    public void update() {
        super.update();
        if (!landed) {
            setY(getY() + fallSpeed);
            if (getY() >= GameConfig.SUN_GROUND_Y) {
                landed = true;
                setY(GameConfig.SUN_GROUND_Y);
            }
        } else {
            stayTimer++;
        }
    }

    public boolean isExpired() {
        return landed && stayTimer >= stayFrames;
    }

    @Override
    public void paint(Graphics g) {
        int pulse = landed ? (int) (Math.sin(age / 6.0) * 3) : 0;
        paintOffset(g, 0, pulse);
    }
}
