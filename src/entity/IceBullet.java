package entity;

import util.GameConfig;

/**
 * 冰豆子弹：命中后使僵尸减速。
 */
public class IceBullet extends Bullet {

    public IceBullet(int x, int y) {
        super(x, y, "res/icepea.png", GameConfig.PEA_DAMAGE);
    }
}
