package game;

import entity.CherryBomb;
import entity.Peashooter;
import entity.Plant;
import entity.SnowPea;
import entity.SunFlower;
import entity.WallNut;

import javax.swing.ImageIcon;
import java.awt.Image;

/**
 * 卡槽卡片：维护植物类型、造价、冷却与图标，并负责造出对应植物。
 * 造价以此处的 {@link #sunCost} 为唯一来源。
 */
public class SeedCard {

    public final String plantKey;
    public final int sunCost;
    public final int cooldown;
    public final Image image;
    public int cooldownTimer = 0;

    public SeedCard(String plantKey, int sunCost, int cooldown, String imgPath) {
        this.plantKey = plantKey;
        this.sunCost = sunCost;
        this.cooldown = cooldown;
        this.image = new ImageIcon(imgPath).getImage();
    }

    // 按类型造出对应植物，返回父类 Plant 引用
    public Plant createPlant(int x, int y) {
        switch (plantKey) {
            case "sunflower":
                return new SunFlower(x, y);
            case "peashooter":
                return new Peashooter(x, y);
            case "snowpea":
                return new SnowPea(x, y);
            case "wallnut":
                return new WallNut(x, y);
            case "cherry":
                return new CherryBomb(x, y);
            default:
                return null;
        }
    }
}
