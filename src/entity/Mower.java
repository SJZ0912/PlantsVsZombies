package entity;

import util.GameConfig;

/**
 * 小推车：被触发后沿本行向右清场。
 */
public class Mower extends GameObject {
    private final int row;
    private boolean active = false;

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
}
