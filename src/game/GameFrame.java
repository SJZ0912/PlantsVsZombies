package game;

import javax.swing.JFrame;

/**
 * 主窗口：装载游戏面板。
 */
public class GameFrame extends JFrame {
    public GameFrame() {
        GamePanel panel = new GamePanel();
        add(panel);
        setTitle("植物大战僵尸");
        pack();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setVisible(true);
    }
}
