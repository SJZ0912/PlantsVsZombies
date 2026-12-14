package entity;

import util.GameConfig;
import java.awt.Graphics;

/**
 * 僵尸：向左移动，啃食本行植物；可被冰豆减速。
 */
public class Zombie extends GameObject {
    private final double baseSpeed;
    private double speed;
    private int row;
    private int slowTimer = 0;
    private boolean eating = false;
    private double moveAcc = 0; // 小数位移累加，避免低速取整后冻结

    public Zombie(int x, int y, int hp, double speed, String imgPath) {
        super(x, y, 60, 80, hp, imgPath);
        this.speed = speed;
        this.baseSpeed = speed;
    }

    @Override
    public void update() {
        super.update();
        if (slowTimer > 0) {
            slowTimer--;
            speed = Math.max(0.25, baseSpeed / 2);
        } else {
            speed = baseSpeed;
        }

        if (!eating) {
            moveAcc += speed;
            int step = (int) moveAcc;
            if (step > 0) {
                setX(getX() - step);
                moveAcc -= step;
            }
        }
    }

    public void applySlow() {
        slowTimer = GameConfig.SLOW_FRAMES;
    }

    public void setEating(boolean eating) {
        this.eating = eating;
    }

    public boolean isEating() {
        return eating;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public boolean isSlowed() {
        return slowTimer > 0;
    }

    public void hurt(int damage) {
        setHp(getHp() - damage);
    }

    public boolean isDead() {
        return getHp() <= 0;
    }

    public boolean isOutOfLeft() {
        return getX() < -getWidth();
    }

    @Override
    public void paint(Graphics g) {
        int dx = 0;
        int dy = 0;
        if (eating) {
            dx = (int) (Math.sin(age / 3.0) * 2);
        } else {
            dy = (int) (Math.sin(age / 6.0) * 2);
        }
        paintOffset(g, dx, dy);
    }
}
