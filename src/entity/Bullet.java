package entity;

import util.GameConfig;

/**
 * 豌豆子弹：向右飞行，超出右边界即回收。
 */
public class Bullet extends GameObject {
    // 飞行速度
    private final int speed = 4;
    // 子弹伤害值
    private final int damage;
    private int row;

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public Bullet(int x, int y, String imgPath, int damage) {
        super(x, y, 20, 20, 0, imgPath);
        this.damage = damage;
    }

    @Override
    public void update() {
        setX(getX() + speed);
    }

    public int getDamage() {
        return damage;
    }

    public boolean isOutOfScreen() {
        return getX() > GameConfig.FRAME_WIDTH;
    }
}
