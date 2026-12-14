package entity;

import util.GameConfig;

/**
 * 路障僵尸：中等血量。
 */
public class ConeheadZombie extends Zombie {

    public ConeheadZombie(int x, int y) {
        super(x, y, 250, GameConfig.ZOMBIE_BASE_SPEED, "res/zombie_cone.png");
    }
}
