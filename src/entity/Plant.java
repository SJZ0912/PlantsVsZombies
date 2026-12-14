package entity;

/**
 * 植物基类：持有所在行/列与是否有可攻击目标。
 * 造价由 SeedCard.sunCost 唯一维护，实体侧不再重复存储。
 */
public class Plant extends GameObject {
    private int row;
    private int col;
    private boolean hasTarget; // 本行是否有可攻击目标（由面板每帧回填）

    public void setHasTarget(boolean hasTarget) {
        this.hasTarget = hasTarget;
    }

    public boolean hasTarget() {
        return hasTarget;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getCol() {
        return col;
    }

    public void setCol(int col) {
        this.col = col;
    }

    public void hurt(int damage) {
        setHp(getHp() - damage);
    }

    public boolean isDead() {
        return getHp() <= 0;
    }

    public GameObject act() {
        return null;
    }

    public Plant(int x, int y, int w, int h, String img, int hp) {
        super(x, y, w, h, hp, img);
    }
}
