package entity;

import java.awt.Graphics;
import java.awt.Image;
import javax.swing.ImageIcon;

/**
 * 游戏实体基类：坐标、尺寸、血量、贴图与碰撞判定。
 */
public class GameObject {
    private int x;
    private int y;
    private int width;
    private int height;
    private int hp;
    private int maxHp;
    protected int age = 0;
    private Image image;

    public GameObject(int x, int y, int width, int height, int hp, String imgPath) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.hp = hp;
        this.maxHp = hp;
        if (imgPath != null) {
            this.image = new ImageIcon(imgPath).getImage();
        }
    }

    public void update() {
        age++;
    }

    protected void paintOffset(Graphics g, int dx, int dy) {
        if (image != null) {
            g.drawImage(image, x + dx, y + dy, width, height, null);
        }
    }

    public void paint(Graphics g) {
        if (image != null) {
            g.drawImage(image, x, y, width, height, null);
        }
    }

    public boolean isCollide(GameObject other) {
        return this.x < other.x + other.width
                && this.x + this.width > other.x
                && this.y < other.y + other.height
                && this.y + this.height > other.y;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setHp(int hp) {
        this.hp = hp;
    }
}
