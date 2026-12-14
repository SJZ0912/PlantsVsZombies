package util;

public final class GameConfig {
    //工具类禁止实例化
    private GameConfig() {}

    //窗口尺寸
    public static final int FRAME_WIDTH = 800;
    public static final int FRAME_HEIGHT = 600;

    //草坪格子
    public static final int GRID_WIDTH = 58;
    public static final int GRID_HEIGHT = 90;
    public static final int GRID_START_X = 140;
    public static final int GRID_START_Y = 100;
    public static final int GRID_ROW_COUNT = 5;
    public static final int GRID_COL_COUNT = 7;

    //游戏数值
    public static final int INITIAL_SUN = 150; //开局阳光：先保证向日葵+豌豆起手
    public static final int PEA_DAMAGE = 20;
    public static final int ZOMBIE_EAT_DAMAGE = 2;
    public static final int SLOW_FRAMES = 150;
    public static final double ZOMBIE_BASE_SPEED = 0.5; //步行速度（小数位移由累加器处理）
    public static final int ZOMBIE_BASE_HP = 200;
    public static final int CHERRY_FALLBACK_FRAMES = 300; // 兜底自爆帧数（30ms/帧，300 帧≈9s）；正常为僵尸进入 3×3 范围才引爆
    public static final int CHERRY_BLAST_DAMAGE = 1000;

    //阳光经济
    public static final int SUN_VALUE = 25;
    public static final int SUN_GROUND_Y = 520; //阳光落地纵坐标（草坪底行上方）
    public static final int SUN_SPAWN_MIN_X = 30;
    public static final int SUN_SPAWN_MAX_X = 770;
    public static final int SKY_SUN_INTERVAL = 180; //天降阳光节奏加快
    public static final int SUNFLOWER_INTERVAL = 150; //向日葵产阳光加快
    public static final int PEA_SHOOT_INTERVAL = 47;

    //卡片冷却
    public static final int COOLDOWN_SUNFLOWER = 225;
    public static final int COOLDOWN_PEASHOOTER = 225;
    public static final int COOLDOWN_SNOWPEA = 225;
    public static final int COOLDOWN_WALLNUT = 600;
    public static final int COOLDOWN_CHERRY = 450;

    //波次
    public static final int WAVE1_COUNT = 5;
    public static final int WAVE2_COUNT = 8;
    public static final int WAVE3_COUNT = 10;
    public static final int SPAWN_INTERVAL_W1 = 120; //第一波出怪间隔：约3.6秒出第一只
    public static final int SPAWN_INTERVAL_W2 = 150;
    public static final int SPAWN_INTERVAL_W3 = 110;
    public static final int INTER_WAVE_DELAY = 180;
    public static final int TOTAL_WAVE = 3;

    //小推车
    public static final int MOWER_SPEED = 6;
    public static final int MOWER_DAMAGE = 9999;
    public static final int MOWER_START_X = 10;
    public static final int MOWER_W = 60;
    public static final int MOWER_H = 50;
    public static final int LOSE_LINE_X = GRID_START_X - 20;

    //卡槽
    public static final int TRAY_H = 88;
    public static final int CARD_Y = 6;
    public static final int CARD_W = 56;
    public static final int CARD_H = 76;
    public static final int CARD_GAP = 6;
    public static final int CARD_START_X = 150;

}
