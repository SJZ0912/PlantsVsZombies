package entity;

import util.GameConfig;

/**
 * 樱桃炸弹：触发式地雷。僵尸进入 3×3 范围时由面板引爆；
 * 长时间没有僵尸靠近时，走到兜底引信再自行引爆，避免永久占格。
 */
public class CherryBomb extends Plant {
    public static final int BLAST_DAMAGE = GameConfig.CHERRY_BLAST_DAMAGE;

    private int bombTimer = 0;
    private boolean exploded = false;

    public CherryBomb(int x, int y) {
        super(x, y, 70, 70, "res/cherry.png", 1);
    }

    @Override
    public void update() {
        bombTimer++;
        if (bombTimer >= GameConfig.CHERRY_FALLBACK_FRAMES) {
            exploded = true;
        }
    }

    /** 僵尸进入范围时由面板调用引爆。 */
    public void detonate() {
        exploded = true;
    }

    @Override
    public void hurt(int damage) {
        // 樱桃炸弹不被啃食
    }

    @Override
    public boolean isDead() {
        return false;
    }

    public boolean isExploded() {
        return exploded;
    }
}
