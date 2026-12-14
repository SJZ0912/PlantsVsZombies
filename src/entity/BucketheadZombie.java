package entity;

import util.GameConfig;

/**
 * 铁桶僵尸：高血量。
 */
public class BucketheadZombie extends Zombie {

    public BucketheadZombie(int x, int y) {
        super(x, y, 350, GameConfig.ZOMBIE_BASE_SPEED, "res/zombie_bucket.png");
    }
}
