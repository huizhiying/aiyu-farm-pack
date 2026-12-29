package com.huiying.aiyufarm;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 像素小农场 · 游戏画面（横屏全屏 Canvas）：
 * 地图 + 像素 HUD + 物品栏 + 对话框 + 商店/菜单面板 + 微信小程序式右上角胶囊，全部画在游戏里，没有突兀的系统控件。
 * 角色沿路径平滑行走（4 方向 + 2 帧迈步动画），干活有动作/粒子，钓鱼有浮标/水花。
 */
public class FarmView extends View {

    public static final int MODE_WALK = 0, MODE_TILL = 1, MODE_WATER = 2, MODE_PLANT = 3, MODE_HARVEST = 4, MODE_FISH = 5,
            MODE_AXE = 6, MODE_SAPLING = 7, MODE_BUCKET = 8, MODE_STOVE = 9, MODE_LAMP = 10, MODE_SWING = 11;
    public static final int ACT_TILL = 0, ACT_WATER = 1, ACT_PLANT = 2, ACT_HARVEST = 3, ACT_FISH = 4, ACT_REEL = 5,
            ACT_CHOP = 6, ACT_PLANT_TREE = 7;

    private static final int OV_NONE = 0, OV_SHOP = 1, OV_MENU = 2, OV_HELP = 3, OV_BACKPACK = 4,
            OV_SLEEP = 5, OV_FISHBOOK = 6, OV_COOK = 7, OV_COOKING = 8, OV_COOK_RESULT = 9, OV_FOOD = 10,
            OV_MUSIC = 11, OV_DIARY = 12, OV_FLOWER = 13, OV_SWING = 14;

    /** 室内房间逻辑尺寸：12×8 格（横向正好和地图视口同宽，纵向居中）。 */
    private static final int ROOM_W = 12, ROOM_H = 8;

    private static final int H_CAP_MENU = 1, H_CAP_EXIT = 2, H_TOOL = 3, H_SHOP = 4, H_SLEEP = 5, H_TALK = 6, H_RETRY = 7,
            H_OV_CLOSE = 10, H_TAB = 11, H_BUY_SEED = 12, H_SELL_CROP = 13, H_BUY_ROD = 14, H_SELL_FISH = 15,
            H_MENU_CONT = 16, H_MENU_HELP = 17, H_MENU_EXIT = 18, H_HELP_CLOSE = 19,
            H_BUY_SPRINKLER = 20, H_BUY_BAIT = 21, H_BACKPACK = 22, H_INTERACT = 23, H_BP_CLOSE = 24, H_BP_SEED = 25,
            H_BUY_AXE = 26, H_BUY_SAPLING = 27, H_SELL_WOOD = 28, H_SELL_FRUIT = 29, H_BP_SAPLING = 30,
            H_FISHBOOK = 31, H_BOOK_TAB = 32, H_BOOK_BAIT = 33, H_BOOK_PREV = 34, H_BOOK_NEXT = 35,
            H_SLEEP_YES = 36, H_SLEEP_NO = 37, H_BUY_ROD_TIER = 38, H_BUY_BAIT_TYPE = 39, H_BUY_TOOL = 40,
            H_SELL_FISH_RARITY = 41, H_SELL_ALL_FISH = 42, H_SELL_BERRY = 43,
            H_HUD_FOOD = 44, H_FOOD_SLOT = 45, H_BUY_BUCKET = 46, H_BUY_STOVE = 47, H_BP_STOVE = 48,
            H_COOK_CAT = 49, H_COOK_PREV = 50, H_COOK_NEXT = 51, H_COOK_ING = 52, H_COOK_SLOT = 53,
            H_COOK_CLEAR = 54, H_COOK_START = 55, H_COOK_CLOSE = 56, H_COOK_PICKUP = 57,
            H_COOK_STOP = 58, H_COOK_DONE = 59, H_COOK_AGAIN = 60, H_FOOD_EAT = 61,
            H_MENU_MUSIC = 62, H_MUSIC_TOGGLE = 63, H_MUSIC_TRACK = 64, H_MUSIC_MODE = 65,
            H_MUSIC_IMPORT = 66, H_MUSIC_BACK = 67, H_MUSIC_PREV = 68, H_MUSIC_NEXT = 69,
            H_FOOD_CUSTOM_EAT = 70, H_FOOD_PREV = 71, H_FOOD_NEXT = 72,
            H_DISH_CUSTOM = 73, H_DISH_CUST_PREV = 74, H_DISH_CUST_NEXT = 75, H_DISH_CUST_BACK = 76,
            H_BUY_LAMP = 77, H_BP_LAMP = 78, H_DIARY_CLOSE = 79,
            H_BUY_SWING = 80, H_BP_SWING = 81, H_BP_FLOWER = 82,
            H_FLOWER_TAB = 83, H_FLOWER_BUY = 84, H_FLOWER_SELL = 85, H_FLOWER_PICK = 86,
            H_FLOWER_SLOT = 87, H_FLOWER_CLEAR = 88, H_FLOWER_WRAP = 89,
            H_FLOWER_PREV = 90, H_FLOWER_NEXT = 91, H_GIVE_BOUQUET = 92,
            H_SWING_SOLO = 93, H_SWING_TOGETHER = 94, H_SWING_PICKUP = 95, H_SWING_CLOSE = 96;

    /** 右侧物品栏 10 格（2×5）：锄头 / 水壶 / 种子袋 / 鱼竿 / 收获篮 / 斧子 / 树苗 / 水桶 / 食物 / 背包。 */
    private static final int SLOT_HOE = 0, SLOT_CAN = 1, SLOT_SEED = 2, SLOT_ROD = 3, SLOT_BASKET = 4,
            SLOT_AXE = 5, SLOT_SAPLING = 6, SLOT_BUCKET = 7, SLOT_FOOD = 8, SLOT_BAG = 9;
    private static final int[] SLOT_MODE = {MODE_TILL, MODE_WATER, MODE_PLANT, MODE_FISH, MODE_HARVEST,
            MODE_AXE, MODE_SAPLING, MODE_BUCKET};

    public interface Listener {
        void onTileTap(int col, int row);
        void onToolSelected(int tool);
        void onSeedSelected(int seed);
        void onSaplingSelected(int type);
        void onInteract();
        void onAction(String action); // "sleep" / "talk" / "retry" / "exit" / "collapse"
        void onTutorialFinished(boolean skipped);
        void onMusicToggle();
        void onMusicSelect(String key);
        void onMusicImport();
        void onMusicMode(int mode);
    }

    /** 地图视口一次显示 12×12 格（世界 24×24，镜头跟随玩家滚动）。 */
    private static final int VIEW_TILES = 12;

    private Listener listener;
    private FarmGame game;
    private final FarmStore store;
    private final PixelArt art = new PixelArt();
    private static final int MUSIC_ROWS = 4;
    private int musicPage = 0;

    private int mode = MODE_WALK, selectedSeed = 0, selectedSapling = 0;
    private boolean busy = false, retryVisible = false, replying = false;
    private int overlay = OV_NONE, shopTab = 0, shopType = 0;
    private int flowerTab = 0, flowerPage = 0;
    private final int[] bouquetSel = new int[FarmGame.BOUQUET_MAX_FLOWERS];
    private int bouquetSelN = 0;
    private int swingC = -1, swingR = -1;
    private float swingUntil = 0f, swingStart = 0f, swingWithPlayer = 0f;
    private boolean swingTogether = false, swingActivePlayer = false;
    private static final float SWING_DURATION_MS = 6500f;
    private static final int FLOWER_PAGE_SIZE = 5;
    private int bookTab = 0, bookPage = 0;
    private static final int BOOK_PAGE_SIZE = 8;
    private static final int COOK_PAGE_SIZE = 8;
    private int fishFxC = FarmGame.POND_TILE_C, fishFxR = FarmGame.POND_TILE_R;

    /** 左栏聊天记录：她的话、你说的话和系统提示都按时间留下，可上下滑动回看。 */
    public static final int CHAT_USER = 0, CHAT_HER = 1, CHAT_SYSTEM = 2;
    private static final int MAX_CHAT_LINES = 80;
    static class ChatLine {
        int who;
        String text;
    }
    private final ArrayList<ChatLine> chatLog = new ArrayList<ChatLine>();
    private float chatScrollFromBottom = 0f;
    private float chatMaxScroll = 0f;
    private float chatContentHeight = 0f;
    private boolean chatDragging = false;
    private boolean chatDragged = false;
    private float chatDragLastY = 0f;
    private RectF dlgRect = new RectF();
    private Bitmap stickerBmp = null;
    private int stickerSeq = 0;
    private final Paint imgP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private String toastText = null;
    private long toastUntil = 0;

    private String sleepTitle = "", sleepSub = "";
    private long sleepStart = 0, sleepUntil = 0;

    // 角色行走
    class Mover {
        float x, y;
        int dir = PixelArt.DIR_DOWN;
        float walkT = 0;
        boolean moving = false;
        ArrayList<int[]> path = new ArrayList<int[]>();
        Runnable done;
    }
    private final Mover pMv = new Mover();
    private final Mover nMv = new Mover();
    private static final float WALK_SPEED = 4.6f; // 格/秒

    // 镜头（世界格坐标，左上角），平滑跟随玩家
    private float camX = 0, camY = 0;

    // 虚拟摇杆：固定屏幕左下角（类似 MC 手机版）或动态模式（在屏幕左下区域按住拖动即出现）；
    // 视觉 360° 跟手，实际方向吸附到 8 个方向
    private static final int JOY_FIXED = 0, JOY_DYNAMIC = 1;
    private int joyMode = JOY_FIXED;
    private float joyCx, joyCy, joyHomeCx, joyHomeCy, joyR, joyKnobR;
    private float joyScale = 1f;
    private boolean joyActive = false;
    private boolean joyMoved = false;

    // 新手教程（小地图 + 步骤提示，可跳过）
    public static final int TUT_STEPS = 6;
    private boolean tutorialActive = false;
    private int tutorialStep = 0;
    private int tutTargetC = -1, tutTargetR = -1;
    private final RectF tutorRect = new RectF(), tutorSkipRect = new RectF(), tutorMapRect = new RectF();
    private float joyTouchX = 0, joyTouchY = 0;
    private float joyDirX = 0, joyDirY = 0;
    private boolean collapseNotified = false;
    private final Paint lightP = new Paint(Paint.ANTI_ALIAS_FLAG);

    // 干活动作动画
    private int actActor = -1, actKind = 0, actC = 0, actR = 0;
    private long actStart = 0, actUntil = 0;

    // 粒子
    static class Part {
        float x, y, vx, vy;
        long born, life;
        int color;
        float size;
    }
    private final ArrayList<Part> parts = new ArrayList<Part>();

    // 布局
    private float mapX, mapY, mapSize, cell;
    private float leftX, leftW, rightX, rightW;
    private float hudTop, hudH, dlgTop, dlgH;
    private RectF capRect = new RectF(), capLeftRect = new RectF(), capRightRect = new RectF();
    private final RectF joyZoneRect = new RectF();
    private final RectF[] toolRects = new RectF[10];
    private final RectF[] actRects = new RectF[2];
    private final RectF[] bpSeedRects = new RectF[4];
    private final RectF[] bpSaplingRects = new RectF[3];
    private final RectF[] tabRects = new RectF[4];
    private final RectF[] bookTabRects = new RectF[3];
    private final RectF[] bookCardRects = new RectF[10];
    private final RectF[] bookBaitRects = new RectF[4];
    private RectF retryRect = new RectF();
    private RectF bpStoveRect = new RectF(), bpLampRect = new RectF(), bpSwingRect = new RectF(), bpFlowerRect = new RectF(), hudSatRect = new RectF();
    private RectF diaryRect = new RectF(), diaryCloseRect = new RectF();
    private RectF flowerRect = new RectF(), flowerCloseRect = new RectF();
    private final RectF[] flowerTabRects = new RectF[3];
    private final RectF[] flowerSeedRects = new RectF[5];
    private final RectF[] flowerPickRects = new RectF[5];
    private final RectF[] flowerSlotRects = new RectF[3];
    private final RectF[] bouquetRects = new RectF[FLOWER_PAGE_SIZE];
    private final RectF[] bouquetGiveRects = new RectF[FLOWER_PAGE_SIZE];
    private RectF flowerWrapRect = new RectF(), flowerClearRect = new RectF();
    private RectF flowerPrevRect = new RectF(), flowerNextRect = new RectF();
    private RectF swingRect = new RectF(), swingCloseRect = new RectF(), swingSoloRect = new RectF(),
            swingTogetherRect = new RectF(), swingPickupRect = new RectF();
    private Paint lightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path roomPath = new android.graphics.Path();
    private RectF invPanelRect = new RectF(), interactRect = new RectF();
    private RectF backpackRect = new RectF(), bpCloseRect = new RectF();
    private RectF shopRect = new RectF(), shopCloseRect = new RectF();
    private RectF menuRect = new RectF(), menuContRect = new RectF(), menuMusicRect = new RectF(), menuHelpRect = new RectF(), menuExitRect = new RectF();
    private RectF musicRect = new RectF(), musicCloseRect = new RectF(), musicToggleRect = new RectF();
    private RectF musicImportRect = new RectF(), musicBackRect = new RectF();
    private RectF musicPrevRect = new RectF(), musicNextRect = new RectF();
    private final RectF[] musicModeRects = new RectF[3];
    private final RectF[] musicRowRects = new RectF[MUSIC_ROWS];
    private RectF helpRect = new RectF(), helpCloseRect = new RectF();
    private RectF bookRect = new RectF(), bookCloseRect = new RectF(), bookPrevRect = new RectF(), bookNextRect = new RectF();
    private RectF bookCustomBtnRect = new RectF();
    private boolean dishBookCustom = false;
    private int dishCustomPage = 0;
    private final ArrayList<String> dishCustomKeys = new ArrayList<>();
    private RectF sleepRect = new RectF(), sleepYesRect = new RectF(), sleepNoRect = new RectF();
    // 烹饪面板 / 火候小游戏 / 结果 / 食物袋
    private RectF cookRect = new RectF(), cookCloseRect = new RectF(), cookPrevRect = new RectF(), cookNextRect = new RectF();
    private RectF cookClearRect = new RectF(), cookStartRect = new RectF(), cookPickupRect = new RectF();
    private final RectF[] cookCatRects = new RectF[3];
    private final RectF[] cookSlotRects = new RectF[3];
    private final RectF[] cookIngRects = new RectF[8];
    private RectF cookingRect = new RectF(), cookBarRect = new RectF(), cookStopRect = new RectF();
    private RectF cookResultRect = new RectF(), cookDoneRect = new RectF(), cookAgainRect = new RectF();
    private RectF foodRect = new RectF(), foodCloseRect = new RectF(), foodPrevRect = new RectF(), foodNextRect = new RectF();
    private final RectF[] foodRects = new RectF[FarmGame.DISH_COUNT + 1];
    private int cookCat = 0, cookPage = 0, cookSelN = 0, cookDish = -1, cookResultKind = 0;
    private String cookCustomKey = null;
    private int foodPage = 0, foodCustomPages = 1;
    private final ArrayList<String> foodCustomKeys = new ArrayList<>();
    private final int[] cookSel = new int[3];
    private int[] cookPageIds = new int[0];
    private int cookPages = 1;
    private long cookStartMs = 0;
    private String cookResultMsg = "";

    static class ShopRow {
        RectF row = new RectF(), btn = new RectF();
        // 0 竹制鱼竿, 1 种子, 2 作物, 4 自动浇水机, 6 斧子, 7 树苗/果树苗/灌木种子, 8 木头, 9 苹果, 10 浆果,
        // 20 港口鱼竿等级, 21 港口饵料, 22 港口工具, 23 港口按品级收鱼, 24 港口一键卖光所有鱼
        int kind;
        int idx;
    }
    private final ArrayList<ShopRow> shopRows = new ArrayList<ShopRow>();

    static class Hit {
        float x0, y0, x1, y1;
        int type, arg;
        Object obj;
        boolean contains(float x, float y) { return x >= x0 && x <= x1 && y >= y0 && y <= y1; }
    }
    private final ArrayList<Hit> hits = new ArrayList<Hit>();

    // 画笔
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pix = new Paint();
    private final Rect src = new Rect();
    private final RectF dst = new RectF();
    private final Paint.FontMetrics fm = new Paint.FontMetrics();

    private long lastNow = 0;
    private int safeL = 0, safeT = 0, safeR = 0, safeB = 0;

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }
    private float sp(float v) { return v * getResources().getDisplayMetrics().scaledDensity; }

    public FarmView(Context c, FarmStore store) {
        super(c);
        this.store = store;
        setFocusable(true);
        setBackgroundColor(0xFF16210F);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        pix.setFilterBitmap(false);
        pix.setAntiAlias(false);
        for (int i = 0; i < toolRects.length; i++) toolRects[i] = new RectF();
        for (int i = 0; i < actRects.length; i++) actRects[i] = new RectF();
        for (int i = 0; i < bpSeedRects.length; i++) bpSeedRects[i] = new RectF();
        for (int i = 0; i < bpSaplingRects.length; i++) bpSaplingRects[i] = new RectF();
        for (int i = 0; i < tabRects.length; i++) tabRects[i] = new RectF();
        for (int i = 0; i < bookTabRects.length; i++) bookTabRects[i] = new RectF();
        for (int i = 0; i < bookCardRects.length; i++) bookCardRects[i] = new RectF();
        for (int i = 0; i < bookBaitRects.length; i++) bookBaitRects[i] = new RectF();
        for (int i = 0; i < cookCatRects.length; i++) cookCatRects[i] = new RectF();
        for (int i = 0; i < cookSlotRects.length; i++) cookSlotRects[i] = new RectF();
        for (int i = 0; i < cookIngRects.length; i++) cookIngRects[i] = new RectF();
        for (int i = 0; i < foodRects.length; i++) foodRects[i] = new RectF();
        for (int i = 0; i < musicModeRects.length; i++) musicModeRects[i] = new RectF();
        for (int i = 0; i < musicRowRects.length; i++) musicRowRects[i] = new RectF();
        for (int i = 0; i < flowerTabRects.length; i++) flowerTabRects[i] = new RectF();
        for (int i = 0; i < flowerSeedRects.length; i++) flowerSeedRects[i] = new RectF();
        for (int i = 0; i < flowerPickRects.length; i++) flowerPickRects[i] = new RectF();
        for (int i = 0; i < flowerSlotRects.length; i++) flowerSlotRects[i] = new RectF();
        for (int i = 0; i < bouquetRects.length; i++) { bouquetRects[i] = new RectF(); bouquetGiveRects[i] = new RectF(); }
    }

    public void setListener(Listener l) { this.listener = l; }

    /** 主界面设置：摇杆大小倍率。 */
    public void setJoyScale(float s) {
        joyScale = Math.max(0.7f, Math.min(1.35f, s));
        rebuildLayout();
        invalidate();
    }

    /** 摇杆位置：0=固定左下（聊天栏下方常驻）；1=动态（聊天栏下方左侧预留区按住出现，不飘到地图上）。 */
    public void setJoyMode(int mode) {
        joyMode = mode == JOY_DYNAMIC ? JOY_DYNAMIC : JOY_FIXED;
        cancelJoystick();
        rebuildLayout();
        invalidate();
    }

    /** 用户找她聊天时在标题旁显示「正在回你…」，回复到或断开后关闭。 */
    public void setReplying(boolean r) {
        if (replying != r) {
            replying = r;
            invalidate();
        }
    }

    /** 读档后恢复玩家精确连续坐标（不强行吸附到整格）。 */
    public void setPlayerPosition(float x, float y) {
        pMv.x = x;
        pMv.y = y;
        pMv.path.clear();
        pMv.moving = false;
        pMv.done = null;
        camX = clampCam(pMv.x + 0.5f - VIEW_TILES / 2f, FarmGame.W - VIEW_TILES);
        camY = clampCam(pMv.y + 0.5f - VIEW_TILES / 2f, FarmGame.H - VIEW_TILES);
        invalidate();
    }

    // ======================= 新手教程 =======================

    public void setTutorial(boolean active, int step) {
        tutorialActive = active;
        tutorialStep = Math.max(0, Math.min(TUT_STEPS - 1, step));
        if (tutorialActive) updateTutorialTarget();
        invalidate();
    }

    public boolean isTutorialActive() { return tutorialActive; }

    public int getTutorialStep() { return tutorialStep; }

    private String tutorialNeed(int step) {
        switch (step) {
            case 0: return "walk";
            case 1: return "till";
            case 2: return "plant";
            case 3: return "water";
            case 4: return "buy_seed";
            case 5: return "sleep";
            default: return "";
        }
    }

    private String tutorialTitle(int step) {
        switch (step) {
            case 0: return "走一走";
            case 1: return "锄地";
            case 2: return "播种";
            case 3: return "浇水";
            case 4: return "去小镇买东西";
            case 5: return "睡一觉";
            default: return "";
        }
    }

    private String tutorialDesc(int step) {
        switch (step) {
            case 0: return joyMode == JOY_DYNAMIC
                    ? "在屏幕左下区域按住拖动移动。跟着小地图红点，走到农田发光格。"
                    : "左下角摇杆 8 方向移动。跟着小地图红点，走到农田里发光的格子。";
            case 1: return "点右侧「锄头」拿在手上，站在草地或走到小地图红点处，按右下圆键开垦脚底下这一格（道路不能锄）。";
            case 2: return "点「种子」拿在手上，站在刚开垦的耕地上按右下圆键播种萝卜（再点种子可换种）。";
            case 3: return "点「水壶」拿在手上，站在种了作物的耕地上按右下圆键浇水。";
            case 4: return "跟着小地图红点去右下角小镇，点商店建筑，买 1 包种子（以后想海钓，去右上大池塘西岸的渡口码头坐船）。";
            case 5: return "回左上角农舍，点农舍进屋，再点屋里的床睡觉结束今天。浇过水的作物睡一觉就会长大，教程完成！";
            default: return "";
        }
    }

    /** 玩家完成某个动作（till/plant/water/buy_seed/sleep）时由 Activity 或购买逻辑调用。 */
    public void tutorialEvent(String ev) {
        if (!tutorialActive || ev == null) return;
        if (!tutorialNeed(tutorialStep).equals(ev)) return;
        tutorialStep++;
        if (tutorialStep >= TUT_STEPS) {
            tutorialActive = false;
            tutorialStep = TUT_STEPS;
            toast("🎉 新手教程完成！可以自由种田啦");
            if (listener != null) listener.onTutorialFinished(false);
        } else {
            updateTutorialTarget();
            toast("教程 " + (tutorialStep + 1) + "/" + TUT_STEPS + "：" + tutorialTitle(tutorialStep));
        }
        invalidate();
    }

    private void skipTutorial() {
        if (!tutorialActive) return;
        tutorialActive = false;
        if (listener != null) listener.onTutorialFinished(true);
        toast("已跳过新手教程，可以自由游玩");
        invalidate();
    }

    private void updateTutorialTarget() {
        if (game == null) { tutTargetC = tutTargetR = -1; return; }
        int pc = Math.round(pMv.x), pr = Math.round(pMv.y);
        if (tutorialStep == 0) {
            tutTargetC = 6; tutTargetR = 6;
        } else if (tutorialStep == 1) {
            findNearestTile(pc, pr, 1, -1, false);
        } else if (tutorialStep == 2) {
            findNearestTile(pc, pr, 2, -1, false);
        } else if (tutorialStep == 3) {
            findNearestTile(pc, pr, 3, 1, false);
        } else if (tutorialStep == 4) {
            tutTargetC = 18; tutTargetR = 14;
        } else if (tutorialStep == 5) {
            tutTargetC = 2; tutTargetR = 2; // 农舍中心（点农舍弹睡觉确认）
        }
    }

    private void findNearestTile(int pc, int pr, int kind, int sub, boolean dummy) {
        int bestC = -1, bestR = -1, bestD = Integer.MAX_VALUE;
        for (int r = 0; r < FarmGame.H; r++) {
            for (int c = 0; c < FarmGame.W; c++) {
                boolean ok = false;
                if (kind == 1) {
                    ok = game.base[r][c] == FarmGame.GRASS && !game.isTownTile(c, r) && !game.isRoad(c, r);
                } else if (kind == 2) {
                    ok = game.base[r][c] == FarmGame.SOIL && game.cropType[r][c] < 0;
                } else if (kind == 3) {
                    ok = game.base[r][c] == FarmGame.SOIL && game.cropType[r][c] >= 0 && !game.watered[r][c];
                }
                if (!ok) continue;
                int d = Math.abs(c - pc) + Math.abs(r - pr);
                if (kind == 1 && c == pc && r == pr) d += 1; // 优先指旁边一格
                if (d < bestD) { bestD = d; bestC = c; bestR = r; }
            }
        }
        if (bestC < 0 && kind == 2) {
            // 还没开垦就退回到最近的草地提示
            findNearestTile(pc, pr, 1, -1, false);
            return;
        }
        if (bestC < 0 && kind == 3) {
            findNearestTile(pc, pr, 2, -1, false);
            return;
        }
        tutTargetC = bestC;
        tutTargetR = bestR;
    }

    public void setGame(FarmGame g) {
        this.game = g;
        if (g.isIndoor()) {
            pMv.x = 5.5f; pMv.y = 5.55f; pMv.dir = PixelArt.DIR_UP;
        } else {
            pMv.x = g.playerCol; pMv.y = g.playerRow;
        }
        nMv.x = g.npcCol; nMv.y = g.npcRow;
        pMv.path.clear(); nMv.path.clear();
        pMv.moving = false; nMv.moving = false;
        pMv.done = null; nMv.done = null;
        camX = clampCam(pMv.x + 0.5f - VIEW_TILES / 2f, FarmGame.W - VIEW_TILES);
        camY = clampCam(pMv.y + 0.5f - VIEW_TILES / 2f, FarmGame.H - VIEW_TILES);
        cancelJoystick();
        rebuildLayout();
        invalidate();
    }

    /** 进/出屋子后调用：把玩家摆到门口（屋里）或屋外门口（农场），清掉移动和摇杆状态。 */
    public void syncInteriorPosition() {
        if (game == null) return;
        cancelJoystick();
        pMv.path.clear(); pMv.done = null; pMv.moving = false; pMv.walkT = 0;
        if (game.isIndoor()) {
            pMv.x = 5.5f; pMv.y = 5.55f; pMv.dir = PixelArt.DIR_UP;
        } else {
            pMv.x = game.playerCol; pMv.y = game.playerRow;
            camX = clampCam(pMv.x + 0.5f - VIEW_TILES / 2f, FarmGame.W - VIEW_TILES);
            camY = clampCam(pMv.y + 0.5f - VIEW_TILES / 2f, FarmGame.H - VIEW_TILES);
        }
        invalidate();
    }

    private static float clampCam(float v, float max) {
        if (v < 0) return 0;
        if (v > max) return max;
        return v;
    }

    /** 松开摇杆（打开面板、暂停、睡觉时调用）。 */
    public void cancelJoystick() {
        joyActive = false;
        joyMoved = false;
        joyDirX = 0;
        joyDirY = 0;
        joyTouchX = 0;
        joyTouchY = 0;
        joyCx = joyHomeCx;
        joyCy = joyHomeCy;
        pMv.moving = false;
        pMv.walkT = 0;
    }

    private void openOverlay(int ov) {
        cancelJoystick();
        overlay = ov;
        rebuildLayout();
        invalidate();
    }

    public void setMode(int mode, int selectedSeed, int selectedSapling) {
        this.mode = mode;
        this.selectedSeed = selectedSeed;
        this.selectedSapling = selectedSapling;
        invalidate();
    }

    public void setBusy(boolean busy, boolean retryVisible) {
        boolean layoutChanged = this.retryVisible != retryVisible;
        this.busy = busy;
        this.retryVisible = retryVisible;
        if (layoutChanged) rebuildLayout();
        invalidate();
    }

    /** 聊天记录追加一条（0=你说，1=她说，2=系统提示）；新消息自动滚到最下面。 */
    public void addChatMessage(int who, String text) {
        if (text == null) return;
        String t = text.trim();
        if (t.isEmpty()) return;
        ChatLine c = new ChatLine();
        c.who = who;
        c.text = t;
        chatLog.add(c);
        while (chatLog.size() > MAX_CHAT_LINES) chatLog.remove(0);
        chatScrollFromBottom = 0f;
        stickerSeq++;
        stickerBmp = null;
        invalidate();
    }

    /** 她说的话：追加到聊天记录，同时按需下载最后一张表情包。 */
    public void setSpeech(String text) {
        if (text == null) return;
        final String cleaned = AiyuClient.stripImages(text);
        final List<String> urls = AiyuClient.imageUrls(text);
        if (!cleaned.isEmpty()) addChatMessage(CHAT_HER, cleaned);
        else if (!urls.isEmpty()) addChatMessage(CHAT_HER, "[表情包]");
        final int seq = ++stickerSeq;
        stickerBmp = null;
        if (!urls.isEmpty()) {
            final String url = urls.get(0);
            new Thread(new Runnable() {
                @Override public void run() {
                    final Bitmap b = fetchSticker(url);
                    if (b == null) return;
                    post(new Runnable() {
                        @Override public void run() {
                            if (seq == stickerSeq) {
                                stickerBmp = b;
                                invalidate();
                            }
                        }
                    });
                }
            }, "farm-sticker").start();
        }
        invalidate();
    }

    private Bitmap fetchSticker(String raw) {
        String[] candidates = new String[]{raw};
        try {
            URL u = new URL(raw);
            int port = u.getPort() == -1 ? ("https".equals(u.getProtocol()) ? 443 : 80) : u.getPort();
            String alt = new URL(u.getProtocol(), "127.0.0.1", port, u.getFile()).toString();
            if (!alt.equals(raw)) candidates = new String[]{raw, alt};
        } catch (Exception ignore) { }
        for (String s : candidates) {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(s);
                conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(8000);
                conn.setInstanceFollowRedirects(true);
                if (conn.getResponseCode() == 200) {
                    try (InputStream is = conn.getInputStream()) {
                        Bitmap b = BitmapFactory.decodeStream(is);
                        if (b != null) return b;
                    }
                }
            } catch (Throwable ignore) { }
            finally {
                if (conn != null) conn.disconnect();
            }
        }
        return null;
    }

    public float getPlayerX() { return pMv.x; }
    public float getPlayerY() { return pMv.y; }
    public int getPlayerDir() { return pMv.dir; }
    public float getNpcX() { return nMv.x; }
    public float getNpcY() { return nMv.y; }

    public void toast(String text) {
        if (text == null) return;
        toastText = text;
        toastUntil = SystemClock.uptimeMillis() + 2400;
        invalidate();
    }

    /** 一闪而过的提示（书架攻略用：多停一会儿但不用点确认，自己淡出）。 */
    public void toast(String text, long ms) {
        if (text == null) return;
        toastText = text;
        toastUntil = SystemClock.uptimeMillis() + Math.max(600, ms);
        invalidate();
    }

    public void openShop() { openShop(0); }

    /** type 0=小镇商店（买/卖），1=港口渔具店（鱼竿/饵料/工具/收鱼）。 */
    public void openShop(int type) {
        shopType = type == 1 ? 1 : 0;
        shopTab = 0;
        openOverlay(OV_SHOP);
    }

    /** 点小镇花店打开花店面板：买花种 / 包花束 / 花束送她。 */
    public void openFlowerShop() {
        flowerTab = 0;
        flowerPage = 0;
        bouquetSelN = 0;
        openOverlay(OV_FLOWER);
    }

    /** 点摆好的秋千：选择自己荡 / 和伴侣一起荡 / 收回。 */
    public void openSwing(int c, int r) {
        swingC = c;
        swingR = r;
        openOverlay(OV_SWING);
    }

    /** 当前是否正在荡秋千。 */
    private boolean swingActive() { return swingActive(SystemClock.uptimeMillis()); }

    private boolean swingActive(long now) { return now < (long) swingUntil; }

    /** 开始一段秋千动画：玩家自己荡，或叫上她一起荡。 */
    private void startSwingAnim(int c, int r, boolean together) {
        if (!game.isSwing(c, r)) { toast("秋千不见啦"); return; }
        long now = SystemClock.uptimeMillis();
        swingC = c;
        swingR = r;
        swingStart = now;
        swingUntil = now + SWING_DURATION_MS;
        swingTogether = together;
        swingActivePlayer = true;
        openOverlay(OV_NONE);
        cancelJoystick();
        pMv.path.clear();
        pMv.moving = false;
        if (together) {
            toast("🤝 你和她一起荡秋千～");
            if (listener != null) listener.onAction("swing_together");
        } else {
            toast("🎋 秋千晃呀晃，心情也变好了～");
            if (listener != null) listener.onAction("swing_solo");
        }
        lastNow = 0;
        invalidate();
    }

    private List<String> bouquetKeyList() {
        List<String> out = new ArrayList<String>();
        if (game == null) return out;
        for (java.util.Map.Entry<String, Integer> en : game.bouquets.entrySet()) {
            if (en.getKey() != null && en.getValue() != null && en.getValue() > 0) out.add(en.getKey());
        }
        return out;
    }

    /** 点农舍后弹出的睡觉确认框（必须到农舍才能睡）。 */
    public void openSleepConfirm() {
        openOverlay(OV_SLEEP);
    }

    /** 打开农舍桌上的日记本（每次睡觉后记下的当日简短统计）。 */
    public void openDiary() {
        openOverlay(OV_DIARY);
    }

    /** 鱼类图鉴 / 饵料面板。 */
    public void openFishBook() {
        bookTab = 0;
        bookPage = Math.max(0, Math.min(bookPage, maxBookPage()));
        dishBookCustom = false;
        dishCustomPage = 0;
        openOverlay(OV_FISHBOOK);
    }

    private int maxBookPage() {
        // 图鉴按 6 个品级各占一页：普通 / 良好 / 优秀 / 史诗 / 传说 / 神话
        return Math.max(0, FarmGame.RARITY_NAMES.length - 1);
    }

    /** 点灶台打开烹饪面板（由 FarmActivity 调用）。 */
    public void openCook() {
        cookCat = 0;
        cookPage = 0;
        cookSelN = 0;
        cookDish = -1;
        cookCustomKey = null;
        cookResultMsg = "";
        openOverlay(OV_COOK);
    }

    /** 返回键：关掉当前面板。返回 true 表示已经消费。 */
    public boolean handleBack() {
        if (overlay == OV_COOKING) return true; // 火候小游戏必须点「停！」
        if (overlay == OV_COOK_RESULT) {
            openOverlay(OV_NONE);
            return true;
        }
        if (overlay == OV_COOK || overlay == OV_FOOD) {
            openOverlay(OV_NONE);
            return true;
        }
        if (overlay == OV_HELP || overlay == OV_MUSIC) {
            openOverlay(OV_MENU);
            return true;
        }
        if (overlay == OV_BACKPACK) {
            openOverlay(OV_NONE);
            return true;
        }
        if (overlay != OV_NONE) {
            openOverlay(OV_NONE);
            return true;
        }
        return false;
    }

    /** 游戏内右上角「・・・」→ 背景音乐：和主界面音乐面板共用同一套曲库/开关/模式。 */
    public void openGameMusic() {
        String sel = store == null ? FarmMusic.KEY_BUILTIN_1 : store.getSelectedMusic();
        int idx = 0;
        java.util.List<FarmMusic.Track> ts = FarmMusic.allTracks(store);
        for (int i = 0; i < ts.size(); i++) if (ts.get(i).key.equals(sel)) { idx = i; break; }
        musicPage = idx / MUSIC_ROWS;
        openOverlay(OV_MUSIC);
    }

    /** 主界面导入/删歌后通知游戏内音乐面板刷新。 */
    public void onMusicLibraryChanged() {
        int total = FarmMusic.allTracks(store).size();
        int pages = Math.max(1, (total + MUSIC_ROWS - 1) / MUSIC_ROWS);
        musicPage = Math.max(0, Math.min(musicPage, pages - 1));
        rebuildHits();
        invalidate();
    }

    public void closeOverlay() {
        if (overlay != OV_NONE) {
            openOverlay(OV_NONE);
        }
    }

    /** 是否有商店/背包/烹饪/图鉴等面板盖在农场上面（她在面板打开时先不自己找活，避免背景乱动）。 */
    public boolean isOverlayOpen() { return overlay != OV_NONE; }

    /** 睡觉/坐船/退出时叫停她的走路；被叫停的回调会看到 epoch 已变，不会真的干活。 */
    public void cancelNpcWalk() {
        nMv.path.clear();
        nMv.moving = false;
        nMv.walkT = 0;
        Runnable d = nMv.done;
        nMv.done = null;
        if (d != null) d.run();
    }

    public void flashSleep(String title, String sub) {
        sleepTitle = title;
        sleepSub = sub == null ? "" : sub;
        sleepStart = SystemClock.uptimeMillis();
        sleepUntil = sleepStart + 1800;
        invalidate();
    }

    public void walkPlayer(List<int[]> path, Runnable done) {
        startWalk(pMv, path, done);
    }

    public void walkNpc(List<int[]> path, Runnable done) {
        startWalk(nMv, path, done);
    }

    private void startWalk(Mover m, List<int[]> path, Runnable done) {
        if (path == null || path.isEmpty()) {
            if (done != null) post(done);
            return;
        }
        m.path.clear();
        m.path.addAll(path);
        m.done = done;
        m.moving = true;
        lastNow = 0;
        invalidate();
    }

    public void playAction(int actor, int act, int tc, int tr) {
        long now = SystemClock.uptimeMillis();
        actActor = actor;
        actKind = act;
        actC = tc; actR = tr;
        actStart = now;
        actUntil = now + 430;
        if (act == ACT_FISH || act == ACT_REEL) {
            fishFxC = tc;
            fishFxR = tr;
        }
        Mover m = actor == 0 ? pMv : nMv;
        float dx = (tc + 0.5f) - (m.x + 0.5f), dy = (tr + 0.5f) - (m.y + 0.5f);
        if (Math.abs(dx) >= Math.abs(dy)) {
            if (dx > 0.1f) m.dir = PixelArt.DIR_RIGHT;
            else if (dx < -0.1f) m.dir = PixelArt.DIR_LEFT;
        } else {
            if (dy > 0.1f) m.dir = PixelArt.DIR_DOWN;
            else if (dy < -0.1f) m.dir = PixelArt.DIR_UP;
        }
        burstAct(act, tc, tr);
        invalidate();
    }

    // ======================= 粒子 =======================

    private void addPart(float x, float y, float vx, float vy, int color, long life, float size) {
        if (parts.size() > 90) return;
        Part q = new Part();
        q.x = x; q.y = y; q.vx = vx; q.vy = vy; q.color = color; q.size = size;
        q.born = SystemClock.uptimeMillis(); q.life = life;
        parts.add(q);
    }

    private void burstAct(int act, int c, int r) {
        float cx = c + 0.5f, cy = r + 0.5f;
        if (act == ACT_TILL) {
            int[] cols = {0xFF8A5A34, 0xFFB88554, 0xFF6B4222, 0xFFD0A06C};
            for (int i = 0; i < 12; i++) addPart(cx + rnd() * 0.4f - 0.2f, cy + rnd() * 0.2f, (rnd() - 0.5f) * 2.6f, -1.6f - rnd() * 1.8f, cols[i % 4], 520, 1.8f);
        } else if (act == ACT_WATER) {
            int[] cols = {0xFF7FC8F2, 0xFF4FA8E8, 0xFFD6F0FF, 0xFF9ED8F8};
            for (int i = 0; i < 12; i++) addPart(cx + rnd() * 0.6f - 0.3f, cy - 0.1f, (rnd() - 0.5f) * 1.6f, 0.4f + rnd() * 1.4f, cols[i % 4], 520, 1.7f);
        } else if (act == ACT_PLANT) {
            int[] cols = {0xFF6FC24E, 0xFF4E9A3A, 0xFF9BE070, 0xFFD9B27C};
            for (int i = 0; i < 8; i++) addPart(cx + rnd() * 0.3f - 0.15f, cy, (rnd() - 0.5f) * 1.2f, -0.8f - rnd() * 1.2f, cols[i % 4], 480, 1.6f);
        } else if (act == ACT_HARVEST) {
            int[] cols = {0xFFFFE27A, 0xFFFFFFFF, 0xFF8FD760, 0xFFFFB3CB};
            for (int i = 0; i < 14; i++) addPart(cx + rnd() * 0.5f - 0.25f, cy - rnd() * 0.3f, (rnd() - 0.5f) * 2.2f, -1.2f - rnd() * 2.2f, cols[i % 4], 650, 1.8f);
        } else if (act == ACT_FISH || act == ACT_REEL) {
            int[] cols = {0xFFB9E3FA, 0xFFFFFFFF, 0xFF7FC8F2, 0xFF4FA8E8};
            float bx = fishFxC + 0.5f, by = fishFxR + 0.5f;
            for (int i = 0; i < 16; i++) addPart(bx + rnd() * 0.7f - 0.35f, by + rnd() * 0.3f - 0.15f, (rnd() - 0.5f) * 2.4f, -1.2f - rnd() * 2.4f, cols[i % 4], 620, 1.8f);
        }
    }

    private void splashPond() {
        int[] cols = {0xFFB9E3FA, 0xFFFFFFFF, 0xFF7FC8F2};
        float bx = fishFxC + 0.5f, by = fishFxR + 0.5f;
        for (int i = 0; i < 12; i++) addPart(bx + rnd() * 0.6f - 0.3f, by + rnd() * 0.3f - 0.15f, (rnd() - 0.5f) * 2.0f, -1.0f - rnd() * 2.0f, cols[i % 3], 520, 1.7f);
    }

    private static float rnd() { return (float) Math.random(); }

    // ======================= 布局 =======================

    private void addHit(int type, int arg, RectF r) {
        Hit h = new Hit();
        h.x0 = r.left; h.y0 = r.top; h.x1 = r.right; h.y1 = r.bottom;
        h.type = type; h.arg = arg;
        hits.add(h);
    }

    private void addHitObj(int type, String obj, RectF r) {
        Hit h = new Hit();
        h.x0 = r.left; h.y0 = r.top; h.x1 = r.right; h.y1 = r.bottom;
        h.type = type; h.obj = obj;
        hits.add(h);
    }

    private void rebuildLayout() {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float ox = safeL, oy = safeT;
        float uw = w - safeL - safeR, uh = h - safeT - safeB;
        float pad = dp(6);

        mapSize = Math.min(uh - pad * 2, uw * 0.74f);
        cell = mapSize / VIEW_TILES; // 视口 12×12，世界 24×24；格子大小和旧版一致，靠镜头滚动看全图
        mapX = ox + (uw - mapSize) / 2f;
        mapY = oy + (uh - mapSize) / 2f;
        leftX = ox + pad;
        leftW = mapX - pad - leftX;
        rightX = mapX + mapSize + pad;
        rightW = ox + uw - pad - rightX;

        // 虚拟摇杆：固定模式下常驻屏幕左下角；动态模式下位置由触点决定
        joyR = dp(34) * joyScale;
        joyKnobR = dp(15f) * joyScale;
        joyHomeCx = ox + dp(13) + joyR;
        joyHomeCy = oy + uh - dp(12) - joyR;
        if (joyMode == JOY_FIXED || !joyActive) {
            joyCx = joyHomeCx;
            joyCy = joyHomeCy;
        }
        // 固定/动态模式都在左侧聊天栏底部预留摇杆区，避免摇杆飘到地图和聊天上
        float joyReserve = joyR * 2 + dp(20);

        // 小程序胶囊（右上角）
        float cw = dp(86), ch = dp(30);
        capRect.set(ox + uw - pad - cw, oy + pad, ox + uw - pad, oy + pad + ch);
        float midX = capRect.centerX();
        capLeftRect.set(capRect.left, capRect.top, midX, capRect.bottom);
        capRightRect.set(midX, capRect.top, capRect.right, capRect.bottom);

        // 左侧 HUD + 对话框（固定摇杆模式下底部给左下角摇杆留出空间）
        hudTop = oy + pad;
        hudH = dp(108);
        hudSatRect.set(leftX, hudTop + dp(65), leftX + leftW, hudTop + dp(86));
        dlgTop = hudTop + hudH + dp(6);
        float dlgBottom = oy + uh - pad - joyReserve;
        dlgH = Math.max(dp(64), dlgBottom - dlgTop);
        dlgRect.set(leftX, dlgTop, leftX + leftW, dlgTop + dlgH);
        // 动态摇杆的触发/显示区域：聊天栏正下方、最左边的预留条（与固定摇杆同区域）
        joyZoneRect.set(leftX, dlgRect.bottom + dp(2), leftX + leftW, oy + uh - dp(4));

        // 新手教程卡片（覆盖在地图顶部；左边小地图 + 右边步骤文字 + 跳过按钮）
        float tW = Math.max(dp(230), mapSize - dp(16));
        float tH = dp(82);
        tutorRect.set(mapX + (mapSize - tW) / 2f, mapY + dp(8), mapX + (mapSize + tW) / 2f, mapY + dp(8) + tH);
        float ms = dp(66);
        tutorMapRect.set(tutorRect.left + dp(8), tutorRect.bottom - dp(8) - ms,
                tutorRect.left + dp(8) + ms, tutorRect.bottom - dp(8));
        tutorSkipRect.set(tutorRect.right - dp(54), tutorRect.top + dp(6),
                tutorRect.right - dp(6), tutorRect.top + dp(22));

        // 右侧物品栏（背包格 2×5）+ 右下圆键 + 底部「说话 / 图鉴」两个键（商店、睡觉必须去地点交互）
        float gap = dp(4);
        float cellW = (rightW - gap) / 2f;
        float gridTop = capRect.bottom + dp(7);
        float actH = dp(34), actGap = dp(6), actBlock = actH * 2 + actGap;
        float bottomY = oy + uh - pad;
        float actTop = bottomY - actBlock;
        float gridAvail = actTop - gridTop - dp(48) - dp(8) - gap * 4;
        float cellH = Math.max(dp(24), Math.min(dp(40), gridAvail / 5f));
        for (int i = 0; i < 10; i++) {
            int col = i % 2, row = i / 2;
            toolRects[i].set(rightX + col * (cellW + gap), gridTop + row * (cellH + gap),
                    rightX + col * (cellW + gap) + cellW, gridTop + row * (cellH + gap) + cellH);
        }
        float gridBottom = gridTop + 5 * cellH + 4 * gap;
        float bagPad = dp(4);
        invPanelRect.set(rightX - bagPad, gridTop - dp(4), rightX + rightW + bagPad, gridBottom + dp(4));
        // 右下角中间的圆形交互键：放在物品栏和底部「说话 / 图鉴」之间
        float d = Math.min(dp(64), Math.min(rightW - dp(8), actTop - gridBottom - dp(8)));
        if (d < dp(36)) d = dp(36);
        float icx = rightX + rightW / 2f, icy = (gridBottom + actTop) / 2f;
        interactRect.set(icx - d / 2f, icy - d / 2f, icx + d / 2f, icy + d / 2f);
        for (int i = 0; i < 2; i++) {
            actRects[i].set(rightX, actTop + i * (actH + actGap), rightX + rightW, actTop + i * (actH + actGap) + actH);
        }
        // 她的回合失败时的「重试」放在地图底部中央，避免挤占右下布局
        retryRect.set(mapX + mapSize / 2f - dp(52), mapY + mapSize - dp(76),
                mapX + mapSize / 2f + dp(52), mapY + mapSize - dp(50));

        // 背包面板（种子袋 4 行 + 树苗/果树苗/灌木种子 3 行 + 仓库摘要）
        float bkw = Math.min(dp(430), w - dp(50)), bkh = Math.min(h - dp(12), dp(362));
        backpackRect.set((w - bkw) / 2f, (h - bkh) / 2f, (w + bkw) / 2f, (h + bkh) / 2f);
        bpCloseRect.set(backpackRect.right - dp(38), backpackRect.top + dp(7), backpackRect.right - dp(8), backpackRect.top + dp(35));
        float bpRowH = Math.min(dp(23), Math.max(dp(14), (bkh - dp(186)) / 8f)), bpRowGap = dp(3);
        float bpRowsTop = backpackRect.top + dp(50);
        for (int i = 0; i < 4; i++) {
            float ry0 = bpRowsTop + i * (bpRowH + bpRowGap);
            bpSeedRects[i].set(backpackRect.left + dp(14), ry0, backpackRect.right - dp(14), ry0 + bpRowH);
        }
        float bpFlowerTop = bpSeedRects[3].bottom + bpRowGap;
        bpFlowerRect.set(backpackRect.left + dp(14), bpFlowerTop, backpackRect.right - dp(14), bpFlowerTop + bpRowH);
        float bpSaplingTop = bpFlowerRect.bottom + dp(10);
        for (int i = 0; i < 3; i++) {
            float ry0 = bpSaplingTop + i * (bpRowH + bpRowGap);
            bpSaplingRects[i].set(backpackRect.left + dp(14), ry0, backpackRect.right - dp(14), ry0 + bpRowH);
        }
        float bpgap = dp(5), bpColW = (bkw - dp(28) - bpgap * 2) / 3f;
        float bpbTop = backpackRect.bottom - dp(58), bpbBot = backpackRect.bottom - dp(34);
        bpStoveRect.set(backpackRect.left + dp(14), bpbTop, backpackRect.left + dp(14) + bpColW, bpbBot);
        bpLampRect.set(bpStoveRect.right + bpgap, bpbTop, bpStoveRect.right + bpgap + bpColW, bpbBot);
        bpSwingRect.set(bpLampRect.right + bpgap, bpbTop, bpLampRect.right + bpgap + bpColW, bpbBot);
        float dw = Math.min(dp(480), w - dp(50)), dh = Math.min(h - dp(16), dp(372));
        diaryRect.set((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f);
        diaryCloseRect.set(diaryRect.right - dp(38), diaryRect.top + dp(7), diaryRect.right - dp(8), diaryRect.top + dp(35));

        // 商店面板（小镇商店 2 个标签 / 港口渔具店 4 个标签）
        float sw = Math.min(dp(480), w - dp(70));
        float sh = Math.min(h - dp(16), dp(404));
        shopRect.set((w - sw) / 2f, (h - sh) / 2f, (w + sw) / 2f, (h + sh) / 2f);
        shopCloseRect.set(shopRect.right - dp(38), shopRect.top + dp(7), shopRect.right - dp(8), shopRect.top + dp(35));
        int tabCount = shopType == 1 ? 4 : 2;
        float tw = shopType == 1 ? dp(64) : dp(70), tgap = dp(6);
        for (int i = 0; i < 4; i++) {
            float tx0 = shopRect.left + dp(14) + i * (tw + tgap);
            if (i < tabCount) tabRects[i].set(tx0, shopRect.top + dp(44), tx0 + tw, shopRect.top + dp(70));
            else tabRects[i].set(tx0, shopRect.top + dp(44), tx0 + tw, shopRect.top + dp(44));
        }
        shopRows.clear();
        int[] kinds, idxs;
        if (shopType == 0) {
            if (shopTab == 0) {
                kinds = new int[]{0, 1, 1, 1, 1, 6, 7, 7, 7, 4, 11, 12, 13, 14};
                idxs = new int[]{0, 0, 1, 2, 3, 0, 0, 1, 2, 0, 0, 0, 0, 0};
            } else {
                kinds = new int[]{2, 2, 2, 2, 8, 9, 10};
                idxs = new int[]{0, 1, 2, 3, 0, 0, 0};
            }
        } else {
            if (shopTab == 0) { kinds = new int[]{20, 20, 20, 20}; idxs = new int[]{0, 1, 2, 3}; }
            else if (shopTab == 1) { kinds = new int[]{21, 21, 21, 21}; idxs = new int[]{0, 1, 2, 3}; }
            else if (shopTab == 2) { kinds = new int[]{22, 22, 22}; idxs = new int[]{0, 1, 2}; }
            else { kinds = new int[]{23, 23, 23, 23, 23, 23, 24}; idxs = new int[]{0, 1, 2, 3, 4, 5, 0}; }
        }
        float rowsTop = shopRect.top + dp(76);
        float rowsBottom = shopRect.bottom - dp(24);
        int n = kinds.length;
        float rowH = Math.min(dp(31), (rowsBottom - rowsTop) / n);
        for (int i = 0; i < n; i++) {
            ShopRow sr = new ShopRow();
            float y = rowsTop + i * rowH;
            sr.row.set(shopRect.left + dp(12), y, shopRect.right - dp(12), y + rowH);
            float bw = dp(48), bh = Math.max(dp(15), Math.min(dp(22), rowH - dp(5)));
            sr.btn.set(sr.row.right - bw, y + (rowH - bh) / 2f, sr.row.right, y + (rowH - bh) / 2f + bh);
            sr.kind = kinds[i];
            sr.idx = idxs[i];
            shopRows.add(sr);
        }

        // 花店面板（3 个标签：买花种 / 包花束 / 花束）
        float fsW = Math.min(dp(480), w - dp(70)), fsH = Math.min(h - dp(16), dp(404));
        flowerRect.set((w - fsW) / 2f, (h - fsH) / 2f, (w + fsW) / 2f, (h + fsH) / 2f);
        flowerCloseRect.set(flowerRect.right - dp(38), flowerRect.top + dp(7), flowerRect.right - dp(8), flowerRect.top + dp(35));
        for (int i = 0; i < 3; i++) {
            float fx0 = flowerRect.left + dp(14) + i * dp(76);
            flowerTabRects[i].set(fx0, flowerRect.top + dp(44), fx0 + dp(70), flowerRect.top + dp(70));
        }
        float fsTop = flowerRect.top + dp(80), fsBottom = flowerRect.bottom - dp(20);
        // 标签 0：5 行花种
        float fsRowH = Math.min(dp(46), (fsBottom - fsTop) / 5f);
        for (int i = 0; i < 5; i++) {
            float ry = fsTop + i * fsRowH;
            flowerSeedRects[i].set(flowerRect.left + dp(14), ry, flowerRect.right - dp(14), ry + fsRowH - dp(4));
        }
        // 标签 1：3 个花束槽 + 5 个花按钮 + 清空/包装
        float fsSlotW = dp(86), fsSlotGap = dp(8), fsSlotsTotal = fsSlotW * 3 + fsSlotGap * 2;
        float fsSx0 = flowerRect.centerX() - fsSlotsTotal / 2f;
        for (int i = 0; i < 3; i++) {
            float x = fsSx0 + i * (fsSlotW + fsSlotGap);
            flowerSlotRects[i].set(x, fsTop, x + fsSlotW, fsTop + dp(58));
        }
        float pickW = (fsW - dp(28) - dp(6) * 4) / 5f;
        float pickTop = fsTop + dp(78);
        for (int i = 0; i < 5; i++) {
            float x = flowerRect.left + dp(14) + i * (pickW + dp(6));
            flowerPickRects[i].set(x, pickTop, x + pickW, pickTop + dp(72));
        }
        float wrapTop = pickTop + dp(90);
        flowerClearRect.set(flowerRect.left + dp(14), wrapTop, flowerRect.left + dp(14) + dp(92), wrapTop + dp(38));
        flowerWrapRect.set(flowerRect.right - dp(14) - dp(170), wrapTop, flowerRect.right - dp(14), wrapTop + dp(38));
        // 标签 2：花束列表 5 行 + 翻页
        float bRowH = Math.min(dp(48), (fsBottom - dp(30) - fsTop) / FLOWER_PAGE_SIZE);
        for (int i = 0; i < FLOWER_PAGE_SIZE; i++) {
            float ry = fsTop + i * bRowH;
            bouquetRects[i].set(flowerRect.left + dp(14), ry, flowerRect.right - dp(14), ry + bRowH - dp(4));
            bouquetGiveRects[i].set(bouquetRects[i].right - dp(68), ry + dp(7), bouquetRects[i].right, bouquetRects[i].bottom - dp(6));
        }
        flowerPrevRect.set(flowerRect.left + dp(14), fsBottom - dp(26), flowerRect.left + dp(58), fsBottom);
        flowerNextRect.set(flowerRect.right - dp(58), fsBottom - dp(26), flowerRect.right - dp(14), fsBottom);

        // 秋千操作小面板
        float sgw = Math.min(dp(320), w - dp(70)), sgh = dp(168);
        swingRect.set((w - sgw) / 2f, (h - sgh) / 2f, (w + sgw) / 2f, (h + sgh) / 2f);
        swingCloseRect.set(swingRect.right - dp(38), swingRect.top + dp(7), swingRect.right - dp(8), swingRect.top + dp(35));
        float sgbw = (sgw - dp(28) - dp(8)) / 2f, sgbh = dp(38), sgy = swingRect.top + dp(54);
        swingSoloRect.set(swingRect.left + dp(14), sgy, swingRect.left + dp(14) + sgbw, sgy + sgbh);
        swingTogetherRect.set(swingSoloRect.right + dp(8), sgy, swingSoloRect.right + dp(8) + sgbw, sgy + sgbh);
        swingPickupRect.set(swingRect.left + dp(14), sgy + sgbh + dp(10), swingRect.right - dp(14), sgy + sgbh * 2 + dp(10));

        // 睡觉确认框（点农舍后弹出）
        float slw = Math.min(dp(336), w - dp(60)), slh = dp(158);
        sleepRect.set((w - slw) / 2f, (h - slh) / 2f, (w + slw) / 2f, (h + slh) / 2f);
        float sbw = (slw - dp(40)) / 2f, sbh = dp(34), sby = sleepRect.bottom - dp(48);
        sleepNoRect.set(sleepRect.left + dp(14), sby, sleepRect.left + dp(14) + sbw, sby + sbh);
        sleepYesRect.set(sleepRect.right - dp(14) - sbw, sby, sleepRect.right - dp(14), sby + sbh);

        // 鱼类图鉴 / 饵料面板
        float bw2 = Math.min(dp(480), w - dp(36)), bh2 = Math.min(h - dp(14), dp(376));
        bookRect.set((w - bw2) / 2f, (h - bh2) / 2f, (w + bw2) / 2f, (h + bh2) / 2f);
        bookCloseRect.set(bookRect.right - dp(38), bookRect.top + dp(7), bookRect.right - dp(8), bookRect.top + dp(35));
        for (int i = 0; i < 3; i++) {
            float tx0 = bookRect.left + dp(14) + i * dp(90);
            bookTabRects[i].set(tx0, bookRect.top + dp(44), tx0 + dp(84), bookRect.top + dp(70));
        }
        float contentTop = bookRect.top + dp(78), contentBottom = bookRect.bottom - dp(42);
        float cgap = dp(5), cardW = (bw2 - dp(28) - cgap) / 2f;
        // 顶部留出品级标题条，下面 2 列 × 4 行放同一品级的鱼
        float rarH = dp(20f), cardsTop = contentTop + rarH + dp(3);
        float cardH = Math.min(dp(56), Math.max(dp(34), (contentBottom - cardsTop - cgap * 3) / 4f));
        for (int i = 0; i < BOOK_PAGE_SIZE; i++) {
            int col = i % 2, row = i / 2;
            float x0 = bookRect.left + dp(14) + col * (cardW + cgap);
            float y0 = cardsTop + row * (cardH + cgap);
            bookCardRects[i].set(x0, y0, x0 + cardW, y0 + cardH);
        }
        // 菜肴图鉴（第 3 个标签）：2 列 × 5 行放 10 道菜
        float dishTop = contentTop + dp(2);
        float dishCardH = Math.max(dp(32), (contentBottom - dishTop - cgap * 4) / 5f);
        for (int i = 0; i < FarmGame.DISH_COUNT; i++) {
            int col = i % 2, row = i / 2;
            float x0 = bookRect.left + dp(14) + col * (cardW + cgap);
            float y0 = dishTop + row * (dishCardH + cgap);
            bookCardRects[i].set(x0, y0, x0 + cardW, y0 + dishCardH);
        }
        float fbh = dp(26), fby = bookRect.bottom - dp(35);
        bookPrevRect.set(bookRect.left + dp(14), fby, bookRect.left + dp(74), fby + fbh);
        bookNextRect.set(bookRect.right - dp(74), fby, bookRect.right - dp(14), fby + fbh);
        bookCustomBtnRect.set(bookRect.centerX() - dp(65), fby, bookRect.centerX() + dp(65), fby + fbh);
        // 菜肴图鉴·自创菜分页（每页 2×5 共 10 张卡）
        dishCustomKeys.clear();
        if (game != null && bookTab == 2 && dishBookCustom) {
            dishCustomKeys.addAll(game.customDishes.keySet());
        }
        int dishCustomPages = Math.max(1, (dishCustomKeys.size() + 9) / 10);
        dishCustomPage = Math.max(0, Math.min(dishCustomPage, dishCustomPages - 1));
        float baitTop = contentTop + dp(44), baitGap = dp(6);
        float baitH = Math.min(dp(40), (contentBottom - baitTop - baitGap * 3) / 4f);
        for (int i = 0; i < 4; i++) {
            float y0 = baitTop + i * (baitH + baitGap);
            bookBaitRects[i].set(bookRect.left + dp(14), y0, bookRect.right - dp(14), y0 + baitH);
        }

        // 灶台烹饪面板：已选食材 3 格 + 分类/翻页 + 食材列表 4×2 + 底部收回/清空/开火
        float ckw = Math.min(dp(500), w - dp(36)), ckh = Math.min(h - dp(12), dp(400));
        cookRect.set((w - ckw) / 2f, (h - ckh) / 2f, (w + ckw) / 2f, (h + ckh) / 2f);
        cookCloseRect.set(cookRect.right - dp(38), cookRect.top + dp(7), cookRect.right - dp(8), cookRect.top + dp(35));
        float cpad = dp(14);
        float slotGap = dp(7), slotW = (ckw - cpad * 2 - slotGap * 2) / 3f, slotH = dp(52);
        float slotTop = cookRect.top + dp(49);
        for (int i = 0; i < 3; i++) {
            float sx0 = cookRect.left + cpad + i * (slotW + slotGap);
            cookSlotRects[i].set(sx0, slotTop, sx0 + slotW, slotTop + slotH);
        }
        float catTop = slotTop + slotH + dp(8), catH = dp(24), catW = dp(74);
        for (int i = 0; i < 3; i++) {
            float x0 = cookRect.left + cpad + i * (catW + dp(5));
            cookCatRects[i].set(x0, catTop, x0 + catW, catTop + catH);
        }
        cookPrevRect.set(cookRect.right - cpad - dp(100), catTop, cookRect.right - cpad - dp(58), catTop + catH);
        cookNextRect.set(cookRect.right - cpad - dp(52), catTop, cookRect.right - cpad, catTop + catH);
        float ingTop = catTop + catH + dp(7);
        float btnH = dp(30), btnY = cookRect.bottom - dp(12) - btnH;
        float ingBottom = btnY - dp(8), ingGap = dp(5);
        float ingW = (ckw - cpad * 2 - ingGap * 3) / 4f;
        float ingH = Math.min(dp(58), Math.max(dp(34), (ingBottom - ingTop - ingGap) / 2f));
        for (int i = 0; i < 8; i++) {
            int col = i % 4, row = i / 4;
            float x0 = cookRect.left + cpad + col * (ingW + ingGap);
            float y0 = ingTop + row * (ingH + ingGap);
            cookIngRects[i].set(x0, y0, x0 + ingW, y0 + ingH);
        }
        cookPickupRect.set(cookRect.left + cpad, btnY, cookRect.left + cpad + dp(102), btnY + btnH);
        cookClearRect.set(cookPickupRect.right + dp(8), btnY, cookPickupRect.right + dp(8) + dp(80), btnY + btnH);
        cookStartRect.set(cookRect.right - cpad - dp(136), btnY, cookRect.right - cpad, btnY + btnH);
        // 当前分类的食材翻页
        int[] allIng = buildCookList();
        cookPages = Math.max(1, (allIng.length + COOK_PAGE_SIZE - 1) / COOK_PAGE_SIZE);
        cookPage = Math.max(0, Math.min(cookPage, cookPages - 1));
        int st = cookPage * COOK_PAGE_SIZE;
        int cnt = Math.max(0, Math.min(COOK_PAGE_SIZE, allIng.length - st));
        cookPageIds = new int[cnt];
        for (int i = 0; i < cnt; i++) cookPageIds[i] = allIng[st + i];

        // 火候小游戏面板
        float kgw = Math.min(dp(460), w - dp(36)), kgh = dp(196);
        cookingRect.set((w - kgw) / 2f, (h - kgh) / 2f, (w + kgw) / 2f, (h + kgh) / 2f);
        cookBarRect.set(cookingRect.left + dp(30), cookingRect.top + dp(88),
                cookingRect.right - dp(30), cookingRect.top + dp(118));
        cookStopRect.set(cookingRect.centerX() - dp(74), cookingRect.bottom - dp(58),
                cookingRect.centerX() + dp(74), cookingRect.bottom - dp(16));

        // 烹饪结果面板
        float rgw = Math.min(dp(400), w - dp(40)), rgh = dp(220);
        cookResultRect.set((w - rgw) / 2f, (h - rgh) / 2f, (w + rgw) / 2f, (h + rgh) / 2f);
        float rbw = dp(126), rbg = dp(14), rby = cookResultRect.bottom - dp(52);
        cookDoneRect.set(cookResultRect.centerX() - rbg / 2f - rbw, rby, cookResultRect.centerX() - rbg / 2f, rby + dp(34));
        cookAgainRect.set(cookResultRect.centerX() + rbg / 2f, rby, cookResultRect.centerX() + rbg / 2f + rbw, rby + dp(34));

        // 食物袋面板
        float fw = Math.min(dp(500), w - dp(36)), fh = Math.min(h - dp(14), dp(400));
        foodRect.set((w - fw) / 2f, (h - fh) / 2f, (w + fw) / 2f, (h + fh) / 2f);
        foodCloseRect.set(foodRect.right - dp(38), foodRect.top + dp(7), foodRect.right - dp(8), foodRect.top + dp(35));
        foodPrevRect.set(foodRect.right - dp(124), foodRect.top + dp(7), foodRect.right - dp(96), foodRect.top + dp(35));
        foodNextRect.set(foodRect.right - dp(92), foodRect.top + dp(7), foodRect.right - dp(64), foodRect.top + dp(35));
        int foodRows = FarmGame.DISH_COUNT + 1; // 第 1 页：10 道经典菜 + 不知名糊糊；后面每页 11 道自创菜
        foodCustomKeys.clear();
        if (game != null) {
            for (FarmGame.CustomDishEntry e : game.customDishes.values()) {
                if (e.cooked > 0 || e.stock > 0) foodCustomKeys.add(e.key);
            }
        }
        foodCustomPages = 1 + (foodCustomKeys.isEmpty() ? 0 : (foodCustomKeys.size() + foodRows - 1) / foodRows);
        foodPage = Math.max(0, Math.min(foodPage, foodCustomPages - 1));
        float fTop = foodRect.top + dp(72), fBottom = foodRect.bottom - dp(14), fGap = dp(3);
        float fRowH = Math.min(dp(36), Math.max(dp(21), (fBottom - fTop - fGap * (foodRows - 1)) / foodRows));
        for (int i = 0; i < foodRows; i++) {
            float y0 = fTop + i * (fRowH + fGap);
            foodRects[i].set(foodRect.left + dp(14), y0, foodRect.right - dp(14), y0 + fRowH);
        }

        // 菜单面板（继续游戏 / 背景音乐 / 玩法说明 / 返回手柄）
        float mw = dp(220), mh = dp(216);
        menuRect.set((w - mw) / 2f, (h - mh) / 2f, (w + mw) / 2f, (h + mh) / 2f);
        float mbH = dp(32), mbGap = dp(7);
        float mby = menuRect.top + dp(46);
        float mbx0 = menuRect.left + dp(20), mbx1 = menuRect.right - dp(20);
        menuContRect.set(mbx0, mby, mbx1, mby + mbH);
        menuMusicRect.set(mbx0, mby + (mbH + mbGap), mbx1, mby + 2 * mbH + mbGap);
        menuHelpRect.set(mbx0, mby + 2 * (mbH + mbGap), mbx1, mby + 3 * mbH + 2 * mbGap);
        menuExitRect.set(mbx0, mby + 3 * (mbH + mbGap), mbx1, mby + 4 * mbH + 3 * mbGap);

        // 存档内背景音乐面板（右上角「・・・」→ 背景音乐）
        float musw = Math.min(dp(470), w - dp(36)), mush = Math.min(h - dp(12), dp(370));
        musicRect.set((w - musw) / 2f, (h - mush) / 2f, (w + musw) / 2f, (h + mush) / 2f);
        musicCloseRect.set(musicRect.right - dp(38), musicRect.top + dp(7), musicRect.right - dp(8), musicRect.top + dp(35));
        musicNextRect.set(musicRect.right - dp(66), musicRect.top + dp(10), musicRect.right - dp(42), musicRect.top + dp(34));
        musicPrevRect.set(musicRect.right - dp(92), musicRect.top + dp(10), musicRect.right - dp(68), musicRect.top + dp(34));
        float mmx0 = musicRect.left + dp(16), mmx1 = musicRect.right - dp(16);
        float mrowH = dp(28);
        float myT = musicRect.top + dp(42);
        musicToggleRect.set(mmx0, myT, mmx1, myT + mrowH);
        float myM = myT + mrowH + dp(6);
        float segPad = dp(92), segGap = dp(6);
        float segW = (mmx1 - mmx0 - segPad - segGap * 2) / 3f;
        float segX0 = mmx1 - (segW * 3 + segGap * 2);
        for (int i = 0; i < 3; i++) {
            float sx0 = segX0 + i * (segW + segGap);
            musicModeRects[i].set(sx0, myM + dp(3), sx0 + segW, myM + mrowH - dp(3));
        }
        float rowsY = myM + mrowH + dp(8);
        float musBtnY = musicRect.bottom - dp(44);
        float hintSpace = dp(34), rowGap = dp(4);
        float mrow2H = Math.min(dp(36), Math.max(dp(23), (musBtnY - hintSpace - rowsY - rowGap * 3) / 4f));
        for (int i = 0; i < MUSIC_ROWS; i++) {
            float y0 = rowsY + i * (mrow2H + rowGap);
            musicRowRects[i].set(mmx0, y0, mmx1, y0 + mrow2H);
        }
        float impW = dp(156), backW = dp(92), btnGap = dp(12);
        float musBtnX0 = (w - (impW + backW + btnGap)) / 2f;
        musicImportRect.set(musBtnX0, musBtnY, musBtnX0 + impW, musBtnY + dp(30));
        musicBackRect.set(musBtnX0 + impW + btnGap, musBtnY, musBtnX0 + impW + btnGap + backW, musBtnY + dp(30));

        // 说明面板
        float hw = Math.min(dp(440), w - dp(60)), hh = Math.min(h - dp(10), dp(352));
        helpRect.set((w - hw) / 2f, (h - hh) / 2f, (w + hw) / 2f, (h + hh) / 2f);
        helpCloseRect.set(helpRect.centerX() - dp(55), helpRect.bottom - dp(42), helpRect.centerX() + dp(55), helpRect.bottom - dp(12));

        rebuildHits();
    }

    private int[] buildCookList() {
        if (game == null) return new int[0];
        int[] tmp = new int[4 + FarmGame.FISH_NAMES.length + 3];
        int n = 0;
        if (cookCat == 0) {
            for (int i = 0; i < 4; i++) if (game.ingredientStock(i) > 0) tmp[n++] = i;
        } else if (cookCat == 1) {
            for (int i = 0; i < FarmGame.FISH_NAMES.length; i++) {
                if (game.ingredientStock(FarmGame.ING_FISH_BASE + i) > 0) tmp[n++] = FarmGame.ING_FISH_BASE + i;
            }
        } else {
            if (game.water > 0) tmp[n++] = FarmGame.ING_WATER;
            if (game.fruit > 0) tmp[n++] = FarmGame.ING_APPLE;
            if (game.berry > 0) tmp[n++] = FarmGame.ING_BERRY;
        }
        return Arrays.copyOf(tmp, n);
    }

    private void rebuildHits() {
        hits.clear();
        if (overlay == OV_NONE) {
            addHit(H_CAP_MENU, 0, capLeftRect);
            addHit(H_CAP_EXIT, 0, capRightRect);
            for (int i = 0; i < 8; i++) addHit(H_TOOL, SLOT_MODE[i], toolRects[i]);
            addHit(H_FOOD_SLOT, 0, toolRects[SLOT_FOOD]);
            addHit(H_BACKPACK, 0, toolRects[SLOT_BAG]);
            addHit(H_HUD_FOOD, 0, hudSatRect);
            addHit(H_INTERACT, 0, interactRect);
            addHit(H_TALK, 0, actRects[0]);
            addHit(H_FISHBOOK, 0, actRects[1]);
            if (retryVisible) addHit(H_RETRY, 0, retryRect);
        } else if (overlay == OV_SHOP) {
            addHit(H_OV_CLOSE, 0, shopCloseRect);
            int tabCount = shopType == 1 ? 4 : 2;
            for (int i = 0; i < tabCount; i++) addHit(H_TAB, i, tabRects[i]);
            for (ShopRow sr : shopRows) {
                if (sr.kind == 0) addHit(H_BUY_ROD, 0, sr.btn);
                else if (sr.kind == 1) addHit(H_BUY_SEED, sr.idx, sr.btn);
                else if (sr.kind == 2) addHit(H_SELL_CROP, sr.idx, sr.btn);
                else if (sr.kind == 4) addHit(H_BUY_SPRINKLER, 0, sr.btn);
                else if (sr.kind == 6) addHit(H_BUY_AXE, 0, sr.btn);
                else if (sr.kind == 7) addHit(H_BUY_SAPLING, sr.idx, sr.btn);
                else if (sr.kind == 8) addHit(H_SELL_WOOD, 0, sr.btn);
                else if (sr.kind == 9) addHit(H_SELL_FRUIT, 0, sr.btn);
                else if (sr.kind == 10) addHit(H_SELL_BERRY, 0, sr.btn);
                else if (sr.kind == 11) addHit(H_BUY_BUCKET, 0, sr.btn);
                else if (sr.kind == 12) addHit(H_BUY_STOVE, 0, sr.btn);
                else if (sr.kind == 13) addHit(H_BUY_LAMP, 0, sr.btn);
                else if (sr.kind == 14) addHit(H_BUY_SWING, 0, sr.btn);
                else if (sr.kind == 20) addHit(H_BUY_ROD_TIER, sr.idx, sr.btn);
                else if (sr.kind == 21) addHit(H_BUY_BAIT_TYPE, sr.idx, sr.btn);
                else if (sr.kind == 22) addHit(H_BUY_TOOL, sr.idx, sr.btn);
                else if (sr.kind == 23) addHit(H_SELL_FISH_RARITY, sr.idx, sr.btn);
                else if (sr.kind == 24) addHit(H_SELL_ALL_FISH, 0, sr.btn);
            }
        } else if (overlay == OV_MENU) {
            addHit(H_MENU_CONT, 0, menuContRect);
            addHit(H_MENU_MUSIC, 0, menuMusicRect);
            addHit(H_MENU_HELP, 0, menuHelpRect);
            addHit(H_MENU_EXIT, 0, menuExitRect);
        } else if (overlay == OV_MUSIC) {
            addHit(H_MUSIC_TOGGLE, 0, musicToggleRect);
            for (int i = 0; i < 3; i++) addHit(H_MUSIC_MODE, i, musicModeRects[i]);
            int totalTracks = FarmMusic.allTracks(store).size();
            int pages = Math.max(1, (totalTracks + MUSIC_ROWS - 1) / MUSIC_ROWS);
            if (pages > 1) {
                addHit(H_MUSIC_PREV, 0, musicPrevRect);
                addHit(H_MUSIC_NEXT, 0, musicNextRect);
            }
            int fromTrack = musicPage * MUSIC_ROWS;
            for (int i = 0; i < MUSIC_ROWS && fromTrack + i < totalTracks; i++) {
                addHit(H_MUSIC_TRACK, fromTrack + i, musicRowRects[i]);
            }
            addHit(H_MUSIC_IMPORT, 0, musicImportRect);
            addHit(H_MUSIC_BACK, 0, musicBackRect);
        } else if (overlay == OV_HELP) {
            addHit(H_HELP_CLOSE, 0, helpCloseRect);
        } else if (overlay == OV_BACKPACK) {
            addHit(H_BP_CLOSE, 0, bpCloseRect);
            for (int i = 0; i < 4; i++) addHit(H_BP_SEED, i, bpSeedRects[i]);
            for (int i = 0; i < 3; i++) addHit(H_BP_SAPLING, i, bpSaplingRects[i]);
            addHit(H_BP_STOVE, 0, bpStoveRect);
            addHit(H_BP_LAMP, 0, bpLampRect);
            addHit(H_BP_SWING, 0, bpSwingRect);
            addHit(H_BP_FLOWER, 0, bpFlowerRect);
        } else if (overlay == OV_FLOWER) {
            addHit(H_OV_CLOSE, 0, flowerCloseRect);
            for (int i = 0; i < 3; i++) addHit(H_FLOWER_TAB, i, flowerTabRects[i]);
            if (flowerTab == 0) {
                for (int i = 0; i < 5; i++) addHit(H_FLOWER_BUY, i, flowerSeedRects[i]);
            } else if (flowerTab == 1) {
                for (int i = 0; i < 5; i++) addHit(H_FLOWER_PICK, i, flowerPickRects[i]);
                for (int i = 0; i < 3; i++) addHit(H_FLOWER_SLOT, i, flowerSlotRects[i]);
                addHit(H_FLOWER_CLEAR, 0, flowerClearRect);
                addHit(H_FLOWER_WRAP, 0, flowerWrapRect);
            } else {
                List<String> keys = bouquetKeyList();
                int pages = Math.max(1, (keys.size() + FLOWER_PAGE_SIZE - 1) / FLOWER_PAGE_SIZE);
                if (pages > 1) {
                    addHit(H_FLOWER_PREV, 0, flowerPrevRect);
                    addHit(H_FLOWER_NEXT, 0, flowerNextRect);
                }
                int off = flowerPage * FLOWER_PAGE_SIZE;
                for (int i = 0; i < FLOWER_PAGE_SIZE && off + i < keys.size(); i++) {
                    addHitObj(H_GIVE_BOUQUET, keys.get(off + i), bouquetGiveRects[i]);
                }
            }
        } else if (overlay == OV_SWING) {
            addHit(H_SWING_SOLO, 0, swingSoloRect);
            addHit(H_SWING_TOGETHER, 0, swingTogetherRect);
            addHit(H_SWING_PICKUP, 0, swingPickupRect);
            addHit(H_SWING_CLOSE, 0, swingCloseRect);
        } else if (overlay == OV_DIARY) {
            addHit(H_DIARY_CLOSE, 0, diaryCloseRect);
        } else if (overlay == OV_SLEEP) {
            addHit(H_SLEEP_YES, 0, sleepYesRect);
            addHit(H_SLEEP_NO, 0, sleepNoRect);
        } else if (overlay == OV_FISHBOOK) {
            addHit(H_OV_CLOSE, 0, bookCloseRect);
            addHit(H_BOOK_TAB, 0, bookTabRects[0]);
            addHit(H_BOOK_TAB, 1, bookTabRects[1]);
            addHit(H_BOOK_TAB, 2, bookTabRects[2]);
            if (bookTab == 0) {
                addHit(H_BOOK_PREV, 0, bookPrevRect);
                addHit(H_BOOK_NEXT, 0, bookNextRect);
            } else if (bookTab == 1) {
                for (int i = 0; i < 4; i++) addHit(H_BOOK_BAIT, i, bookBaitRects[i]);
            } else if (bookTab == 2) {
                if (dishBookCustom) {
                    addHit(H_DISH_CUST_BACK, 0, bookCustomBtnRect);
                    if (dishCustomKeys.size() > 10) {
                        addHit(H_DISH_CUST_PREV, 0, bookPrevRect);
                        addHit(H_DISH_CUST_NEXT, 0, bookNextRect);
                    }
                } else {
                    addHit(H_DISH_CUSTOM, 0, bookCustomBtnRect);
                }
            }
        } else if (overlay == OV_COOK) {
            addHit(H_COOK_CLOSE, 0, cookCloseRect);
            for (int i = 0; i < 3; i++) addHit(H_COOK_CAT, i, cookCatRects[i]);
            addHit(H_COOK_PREV, 0, cookPrevRect);
            addHit(H_COOK_NEXT, 0, cookNextRect);
            for (int i = 0; i < cookPageIds.length && i < cookIngRects.length; i++) addHit(H_COOK_ING, i, cookIngRects[i]);
            for (int i = 0; i < 3; i++) addHit(H_COOK_SLOT, i, cookSlotRects[i]);
            addHit(H_COOK_CLEAR, 0, cookClearRect);
            addHit(H_COOK_START, 0, cookStartRect);
            addHit(H_COOK_PICKUP, 0, cookPickupRect);
        } else if (overlay == OV_COOKING) {
            addHit(H_COOK_STOP, 0, cookStopRect);
            addHit(H_COOK_STOP, 0, cookBarRect);
        } else if (overlay == OV_COOK_RESULT) {
            addHit(H_COOK_DONE, 0, cookDoneRect);
            addHit(H_COOK_AGAIN, 0, cookAgainRect);
        } else if (overlay == OV_FOOD) {
            addHit(H_OV_CLOSE, 0, foodCloseRect);
            if (foodCustomPages > 1) {
                addHit(H_FOOD_PREV, 0, foodPrevRect);
                addHit(H_FOOD_NEXT, 0, foodNextRect);
            }
            if (foodPage == 0) {
                for (int i = 0; i <= FarmGame.DISH_COUNT; i++) addHit(H_FOOD_EAT, i, foodRects[i]);
            } else {
                int off = (foodPage - 1) * (FarmGame.DISH_COUNT + 1);
                int rows = FarmGame.DISH_COUNT + 1;
                for (int j = 0; j < rows && off + j < foodCustomKeys.size(); j++) {
                    addHitObj(H_FOOD_CUSTOM_EAT, foodCustomKeys.get(off + j), foodRects[j]);
                }
            }
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildLayout();
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        Insets sb = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        safeL = sb.left; safeT = sb.top; safeR = sb.right; safeB = sb.bottom;
        rebuildLayout();
        return insets;
    }

    // ======================= 触摸 =======================

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        float x = e.getX(), y = e.getY();
        if (action == MotionEvent.ACTION_DOWN) {
            if (overlay == OV_NONE && tutorialActive && tutorSkipRect.contains(x, y)) {
                return true; // 松开时再跳过，避免误触地图
            }
            if (overlay == OV_NONE && tutorialActive && tutorRect.contains(x, y)) {
                return true; // 教程卡片/小地图区域不触发动态摇杆
            }
            if (overlay == OV_NONE && dlgRect.contains(x, y)) {
                // 左栏聊天记录：按住上下拖动翻看之前的对话，优先级高于动态摇杆
                chatDragging = true;
                chatDragged = false;
                chatDragLastY = y;
                return true;
            }
            if (overlay == OV_NONE && game != null && pMv.done == null && inJoystickZone(x, y)) {
                // 抓住摇杆：若正在点地自动寻路，直接接管为手动移动
                pMv.path.clear();
                pMv.moving = false;
                if (joyMode == JOY_DYNAMIC) {
                    // 动态摇杆：出现在聊天栏下方左侧预留区内，并夹在预留区内不飘到地图/聊天上
                    float minX = joyZoneRect.left + joyR, maxX = joyZoneRect.right - joyR;
                    float minY = joyZoneRect.top + joyR, maxY = joyZoneRect.bottom - joyR;
                    joyCx = maxX < minX ? joyZoneRect.centerX() : Math.max(minX, Math.min(maxX, x));
                    joyCy = maxY < minY ? joyZoneRect.centerY() : Math.max(minY, Math.min(maxY, y));
                    joyMoved = false;
                } else {
                    joyCx = joyHomeCx;
                    joyCy = joyHomeCy;
                }
                joyActive = true;
                updateJoy(x, y);
                performClick();
                invalidate();
                return true;
            }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (chatDragging) {
                float dy = y - chatDragLastY;
                chatDragLastY = y;
                if (Math.abs(dy) > 0.4f) chatDragged = true;
                if (chatMaxScroll > 0f) {
                    chatScrollFromBottom = Math.max(0f, Math.min(chatMaxScroll, chatScrollFromBottom + dy));
                    invalidate();
                }
                return true;
            }
            if (joyActive) {
                updateJoy(x, y);
                invalidate();
            }
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            chatDragging = false;
            if (joyActive) endJoystick();
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            if (chatDragging) {
                chatDragging = false;
                // 单击聊天栏：如果正在翻旧记录，点一下快速回到底部
                if (!chatDragged && chatScrollFromBottom > 0.5f) {
                    chatScrollFromBottom = 0f;
                    invalidate();
                }
                performClick();
                return true;
            }
            if (joyActive) {
                boolean wasDynamicTap = joyMode == JOY_DYNAMIC && !joyMoved;
                endJoystick();
                if (wasDynamicTap) tapMapTile(x, y);
                performClick();
                return true;
            }
            if (overlay == OV_NONE && tutorialActive && tutorSkipRect.contains(x, y)) {
                skipTutorial();
                performClick();
                return true;
            }
            if (overlay == OV_NONE && tutorialActive && tutorRect.contains(x, y)) {
                return true; // 点教程卡片空白处不穿透到地图
            }
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.contains(x, y)) {
                    dispatch(h);
                    performClick();
                    return true;
                }
            }
            if (overlay == OV_NONE && game != null) tapMapTile(x, y);
        }
        return true;
    }

    /** 点地图格子：让她/玩家自动走过去（动态摇杆轻点未拖动时也走这里）。 */
    private void tapMapTile(float x, float y) {
        if (overlay != OV_NONE || game == null) return;
        if (x >= mapX && x < mapX + mapSize && y >= mapY && y < mapY + mapSize) {
            if (game.isIndoor()) { tapRoom(x, y); return; }
            int c = (int) Math.floor(camX + (x - mapX) / cell);
            int r = (int) Math.floor(camY + (y - mapY) / cell);
            if (c >= 0 && c < FarmGame.W && r >= 0 && r < FarmGame.H && listener != null) {
                listener.onTileTap(c, r);
            }
        }
    }

    private float roomY0() {
        return mapY + (mapSize - cell * ROOM_H) / 2f;
    }

    /** 室内点击：点床/桌子(日记)/书架/门直接触发，不用走过去；她的房间只能弹一句看看的话。 */
    private void tapRoom(float x, float y) {
        float rx = (x - mapX) / cell;
        float ry = (y - roomY0()) / cell;
        if (rx < 0 || rx > ROOM_W || ry < 0 || ry > ROOM_H) return;
        // 门（底部中间）：点门才能出去
        if (rx > 4.75f && rx < 7.25f && ry > 6.30f) {
            if (listener != null) listener.onAction("leave_room");
            return;
        }
        boolean home = game.isInHome();
        if (rx > 0.70f && rx < 3.70f && ry > 1.40f && ry < 3.70f) {         // 床
            if (home) { openSleepConfirm(); }
            else toast("她的床铺得整整齐齐的，枕边还放着一个小玩偶……她的小屋只能看看～", 2600);
            return;
        }
        if (rx > 6.90f && rx < 9.95f && ry > 1.30f && ry < 3.10f) {         // 桌子
            if (home) { openDiary(); }
            else toast("她的桌上摆着小镜子、干花和写了一半的便签……只能看看，不能乱翻～", 2600);
            return;
        }
        if (rx > 9.95f && rx < 11.90f && ry > 1.05f && ry < 4.25f) {        // 书架
            if (home) toast("攻略：" + game.nextGuideTip(), 4200);          // 一闪而过，不用点确认
            else toast("她的书架上摆着几本诗集和晒干的花束……只能看看～", 2400);
            return;
        }
        if (home) toast("屋里可以点：床=睡觉 · 桌上的日记本=看记录 · 书架=看攻略 · 门=出去");
        else toast("这是她的小屋，只能看看～ 点门可以出去");
    }

    private boolean inJoystickZone(float x, float y) {
        if (joyMode == JOY_DYNAMIC) {
            // 动态摇杆：只在左侧聊天栏下方预留区内按住出现，按钮/教程卡片优先响应点击
            if (joyZoneRect.width() <= 0f || joyZoneRect.height() <= 0f) return false;
            if (!joyZoneRect.contains(x, y)) return false;
            if (tutorialActive && (tutorRect.contains(x, y) || tutorSkipRect.contains(x, y))) return false;
            for (int i = hits.size() - 1; i >= 0; i--) {
                if (hits.get(i).contains(x, y)) return false;
            }
            return true;
        }
        float dx = x - joyCx, dy = y - joyCy;
        float hitR = joyR * 1.45f;
        return dx * dx + dy * dy <= hitR * hitR;
    }

    /** 摇杆输入：视觉位置跟手（360°），实际方向吸附到 8 个方向之一。 */
    private void updateJoy(float x, float y) {
        joyTouchX = x;
        joyTouchY = y;
        float dx = x - joyCx, dy = y - joyCy;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d < dp(7)) {
            joyDirX = 0;
            joyDirY = 0;
            return;
        }
        joyMoved = true;
        double ang = Math.atan2(dy, dx);
        int sector = (int) Math.round(ang / (Math.PI / 4.0));
        sector = ((sector % 8) + 8) % 8;
        final float k = 0.70710677f;
        switch (sector) {
            case 0: joyDirX = 1; joyDirY = 0; break;              // 右
            case 1: joyDirX = k; joyDirY = k; break;              // 右下
            case 2: joyDirX = 0; joyDirY = 1; break;              // 下
            case 3: joyDirX = -k; joyDirY = k; break;             // 左下
            case 4: joyDirX = -1; joyDirY = 0; break;             // 左
            case 5: joyDirX = -k; joyDirY = -k; break;            // 左上
            case 6: joyDirX = 0; joyDirY = -1; break;             // 上
            default: joyDirX = k; joyDirY = -k; break;            // 右上
        }
    }

    private void endJoystick() {
        cancelJoystick();
        if (game != null) {
            game.playerCol = Math.round(pMv.x);
            game.playerRow = Math.round(pMv.y);
        }
        invalidate();
    }

    private void dispatch(Hit h) {
        long now = SystemClock.uptimeMillis();
        switch (h.type) {
            case H_CAP_MENU:
                openOverlay(OV_MENU);
                break;
            case H_CAP_EXIT:
                if (listener != null) listener.onAction("exit");
                break;
            case H_TOOL:
                if (listener != null) listener.onToolSelected(h.arg);
                break;
            case H_BACKPACK:
                openOverlay(OV_BACKPACK);
                break;
            case H_INTERACT:
                if (listener != null) listener.onInteract();
                break;
            case H_BP_CLOSE:
                openOverlay(OV_NONE);
                break;
            case H_BP_SEED:
                openOverlay(OV_NONE);
                if (listener != null) listener.onSeedSelected(h.arg);
                break;
            case H_BP_SAPLING:
                openOverlay(OV_NONE);
                if (listener != null) listener.onSaplingSelected(h.arg);
                break;
            case H_TALK:
                if (listener != null) listener.onAction("talk");
                break;
            case H_FISHBOOK:
                openFishBook();
                break;
            case H_RETRY:
                if (listener != null) listener.onAction("retry");
                break;
            case H_OV_CLOSE:
                openOverlay(OV_NONE);
                break;
            case H_TAB:
                shopTab = h.arg; rebuildLayout(); invalidate();
                break;
            case H_BOOK_TAB:
                bookTab = h.arg == 1 ? 1 : (h.arg == 2 ? 2 : 0);
                if (bookTab != 2) { dishBookCustom = false; dishCustomPage = 0; }
                rebuildLayout(); invalidate();
                break;
            case H_BOOK_PREV:
                if (bookPage > 0) { bookPage--; invalidate(); }
                break;
            case H_BOOK_NEXT:
                if (bookPage < maxBookPage()) { bookPage++; invalidate(); }
                break;
            case H_BOOK_BAIT:
                if (game != null) {
                    int bi = h.arg;
                    if (bi < 0 || bi >= FarmGame.BAIT_NAMES.length) break;
                    if (game.selectedBait == bi) {
                        game.selectBait(-1);
                        toast("已取消挂饵，下次抛竿不消耗饵料");
                    } else if (game.selectBait(bi)) {
                        toast("下次抛竿使用「" + FarmGame.BAIT_NAMES[bi] + "」：每次抛竿消耗1份");
                    } else {
                        toast(FarmGame.BAIT_NAMES[bi] + "用完了，去港口渔具店买");
                    }
                }
                invalidate();
                break;
            case H_SLEEP_YES:
                openOverlay(OV_NONE);
                if (listener != null) listener.onAction("sleep");
                break;
            case H_SLEEP_NO:
                openOverlay(OV_NONE);
                break;
            case H_BUY_ROD_TIER:
                if (game != null) {
                    int tier = h.arg;
                    if (tier < 0 || tier >= FarmGame.ROD_NAMES.length) break;
                    if (game.ownsRodTier(tier)) {
                        toast(tier == game.currentRodTier() ? "正在用这根鱼竿" : "已经拥有这根鱼竿了");
                    } else if (game.buyRodTier(tier)) {
                        toast("换上了「" + FarmGame.ROD_NAMES[tier] + "」！" + FarmGame.ROD_DESCS[tier]);
                    } else {
                        toast("金币不够（" + FarmGame.ROD_NAMES[tier] + " " + FarmGame.ROD_COSTS[tier] + " 金）");
                    }
                }
                invalidate();
                break;
            case H_BUY_BAIT_TYPE:
                if (game != null) {
                    int bi = h.arg;
                    if (bi < 0 || bi >= FarmGame.BAIT_NAMES.length) break;
                    if (game.buyBaitType(bi)) {
                        toast("买了 1 份" + FarmGame.BAIT_NAMES[bi] + "（现有 " + game.baits[bi] + " 份）");
                    } else {
                        toast("金币不够（" + FarmGame.BAIT_NAMES[bi] + " " + FarmGame.BAIT_PRICES[bi] + " 金/份）");
                    }
                }
                invalidate();
                break;
            case H_BUY_TOOL:
                if (game != null) {
                    int ti = h.arg;
                    if (ti < 0 || ti >= FarmGame.TOOL_NAMES.length) break;
                    if (game.hasTool(ti)) toast("已经有" + FarmGame.TOOL_NAMES[ti] + "了");
                    else if (game.buyTool(ti)) toast("买到" + FarmGame.TOOL_NAMES[ti] + "！" + FarmGame.TOOL_DESCS[ti]);
                    else toast("金币不够（" + FarmGame.TOOL_NAMES[ti] + " " + FarmGame.TOOL_COSTS[ti] + " 金）");
                }
                invalidate();
                break;
            case H_SELL_FISH_RARITY:
                if (game != null) {
                    int rarity = h.arg;
                    if (rarity < 0 || rarity >= FarmGame.RARITY_NAMES.length) break;
                    int got = game.sellFishByRarity(rarity);
                    if (got > 0) toast("卖出全部【" + FarmGame.RARITY_NAMES[rarity] + "】鱼 +" + got + " 金");
                    else toast("鱼篓里没有【" + FarmGame.RARITY_NAMES[rarity] + "】鱼");
                }
                invalidate();
                break;
            case H_SELL_ALL_FISH:
                if (game != null) {
                    int got = game.sellAllFish();
                    if (got > 0) toast("卖光全部鱼获 +" + got + " 金");
                    else toast("鱼篓是空的");
                }
                invalidate();
                break;
            case H_BUY_SEED:
                if (game != null) {
                    if (game.buySeed(h.arg)) {
                        toast("买了 1 个" + FarmGame.CROP_NAMES[h.arg] + "种子");
                        tutorialEvent("buy_seed");
                    } else toast("金币不够～");
                }
                invalidate();
                break;
            case H_SELL_CROP:
                if (game != null) {
                    if (game.sellCrop(h.arg)) toast("卖出 " + FarmGame.CROP_NAMES[h.arg] + " +" + FarmGame.SELL_PRICE[h.arg] + " 金");
                    else toast("仓库里没有" + FarmGame.CROP_NAMES[h.arg]);
                }
                invalidate();
                break;
            case H_BUY_ROD:
                if (game != null) {
                    if (game.hasRod) toast("已经有鱼竿了（想升级去港口渔具店）");
                    else if (game.buyRod()) toast("买到竹制鱼竿！在右侧物品栏点「鱼竿」拿在手上，按右下交互键钓鱼");
                    else toast("金币不够（竹制鱼竿 " + FarmGame.ROD_COST + " 金）");
                }
                invalidate();
                break;
            case H_BUY_SPRINKLER:
                if (game != null) {
                    if (game.hasSprinkler) toast("田边已经装好自动浇水机了");
                    else if (game.buySprinkler()) toast("买到自动浇水机！已装在田边，每天早晨自动浇满所有耕地");
                    else toast("金币不够（自动浇水机 " + FarmGame.SPRINKLER_COST + " 金）");
                }
                invalidate();
                break;
            case H_BUY_AXE:
                if (game != null) {
                    if (game.hasAxe) toast("已经有斧子了");
                    else if (game.buyAxe()) toast("买到斧子了！在物品栏点「斧子」拿在手上，按右下圆键或点树就能砍树得木头");
                    else toast("金币不够（斧子 " + FarmGame.AXE_COST + " 金）");
                }
                invalidate();
                break;
            case H_BUY_SAPLING:
                if (game != null) {
                    int si = h.arg;
                    if (si < 0 || si >= FarmGame.SAPLING_NAMES.length) break;
                    if (game.buySapling(si)) {
                        String what = si == 2 ? "袋灌木种子" : "棵" + FarmGame.SAPLING_NAMES[si];
                        toast("买了 1 " + what + "！在物品栏点「树苗」格循环选到"
                                + FarmGame.SAPLING_NAMES[si] + "，站在草地上按右下圆键种下");
                    } else toast("金币不够（" + FarmGame.SAPLING_NAMES[si] + " " + FarmGame.SAPLING_COST[si] + " 金）");
                }
                invalidate();
                break;
            case H_SELL_WOOD:
                if (game != null) {
                    if (game.sellWood()) toast("卖出 木头 +" + FarmGame.WOOD_SELL + " 金");
                    else toast("仓库里没有木头");
                }
                invalidate();
                break;
            case H_SELL_FRUIT:
                if (game != null) {
                    if (game.sellFruit()) toast("卖出 " + FarmGame.FRUIT_NAME + " +" + FarmGame.FRUIT_SELL + " 金");
                    else toast("仓库里没有" + FarmGame.FRUIT_NAME);
                }
                invalidate();
                break;
            case H_SELL_BERRY:
                if (game != null) {
                    if (game.sellBerry()) toast("卖出 " + FarmGame.BERRY_NAME + " +" + FarmGame.BERRY_SELL + " 金");
                    else toast("仓库里没有" + FarmGame.BERRY_NAME);
                }
                invalidate();
                break;
            case H_MENU_CONT:
                openOverlay(OV_NONE);
                break;
            case H_MENU_MUSIC:
                openGameMusic();
                break;
            case H_MENU_HELP:
                openOverlay(OV_HELP);
                break;
            case H_MENU_EXIT:
                if (listener != null) listener.onAction("exit");
                break;
            case H_HELP_CLOSE:
                openOverlay(OV_MENU);
                break;
            case H_HUD_FOOD:
            case H_FOOD_SLOT:
                foodPage = 0;
                openOverlay(OV_FOOD);
                break;
            case H_BP_STOVE:
                if (game != null) {
                    if (game.stoveStock > 0) {
                        openOverlay(OV_NONE);
                        if (listener != null) listener.onToolSelected(MODE_STOVE);
                    } else if (game.stoveC >= 0) {
                        openCook();
                    } else {
                        toast("还没有灶台，去小镇商店买（" + FarmGame.STOVE_COST + " 金）");
                    }
                }
                break;
            case H_BUY_BUCKET:
                if (game != null) {
                    if (game.hasBucket) toast("已经有水桶了");
                    else if (game.buyBucket()) toast("买到水桶！物品栏点「水桶」，去农场池塘边按右下圆键打满清水");
                    else toast("金币不够（水桶 " + FarmGame.BUCKET_COST + " 金）");
                }
                invalidate();
                break;
            case H_BUY_STOVE:
                if (game != null) {
                    if (game.ownsStove()) toast("已经有灶台了");
                    else if (game.buyStove()) toast("买到灶台！打开背包点「灶台」拿出来，站在空草地按右下圆键摆好");
                    else toast("金币不够（灶台 " + FarmGame.STOVE_COST + " 金）");
                }
                invalidate();
                break;
            case H_BUY_LAMP:
                if (game != null) {
                    if (game.buyLamp()) toast("买到 1 盏路灯！打开背包点「路灯」拿出来，站在农场空草地按右下圆键摆好（现有 " + game.lampStock + " 盏待摆）");
                    else toast("金币不够（路灯 " + FarmGame.LAMP_COST + " 金/盏）");
                }
                invalidate();
                break;
            case H_BP_LAMP:
                if (game != null) {
                    if (game.lampStock > 0) {
                        openOverlay(OV_NONE);
                        if (listener != null) listener.onToolSelected(MODE_LAMP);
                    } else {
                        toast("背包里没有路灯，去小镇商店买（" + FarmGame.LAMP_COST + " 金/盏）");
                    }
                }
                break;
            case H_DIARY_CLOSE:
                openOverlay(OV_NONE);
                break;
            case H_BUY_SWING:
                if (game != null) {
                    if (game.buySwing()) toast("买到 1 个秋千！打开背包点「秋千」拿出来，站在农场空草地按右下圆键摆好（现有 " + game.swingStock + " 个待摆）");
                    else toast("金币不够（秋千 " + FarmGame.SWING_COST + " 金/个）");
                }
                invalidate();
                break;
            case H_BP_SWING:
                if (game != null) {
                    if (game.swingStock > 0) {
                        openOverlay(OV_NONE);
                        if (listener != null) listener.onToolSelected(MODE_SWING);
                    } else if (game.placedSwingCount() > 0) {
                        openOverlay(OV_NONE);
                        int[] sp = game.swings.get(game.swings.size() - 1);
                        openSwing(sp[0], sp[1]);
                    } else {
                        toast("背包里没有秋千，去小镇商店买（" + FarmGame.SWING_COST + " 金/个）");
                    }
                }
                break;
            case H_BP_FLOWER:
                if (game != null && listener != null) {
                    int base = FarmGame.CROP_NAMES.length;
                    int cur = FarmGame.isFlowerSeed(selectedSeed) ? selectedSeed : base - 1;
                    int pick = -1;
                    for (int k = 1; k <= FarmGame.FLOWER_COUNT; k++) {
                        int t = base + ((cur - base + k + FarmGame.FLOWER_COUNT) % FarmGame.FLOWER_COUNT);
                        if (game.seedCount(t) > 0) { pick = t; break; }
                    }
                    if (pick < 0) {
                        toast("还没有花种，去小镇广场西南角的花店买");
                    } else {
                        openOverlay(OV_NONE);
                        listener.onSeedSelected(pick);
                    }
                }
                break;
            case H_FLOWER_TAB:
                flowerTab = Math.max(0, Math.min(2, h.arg));
                flowerPage = 0;
                rebuildLayout();
                invalidate();
                break;
            case H_FLOWER_BUY:
                if (game != null) {
                    int fi = h.arg;
                    if (fi < 0 || fi >= FarmGame.FLOWER_COUNT) break;
                    if (game.buyFlowerSeed(fi)) {
                        toast("买了 1 袋" + FarmGame.FLOWER_NAMES[fi] + "种子（现有 " + game.flowerSeeds[fi] + " 袋）");
                        if (listener != null) listener.onAction("save");
                    } else {
                        toast("金币不够（" + FarmGame.FLOWER_NAMES[fi] + "种子 " + FarmGame.FLOWER_SEED_COST[fi] + " 金）");
                    }
                }
                invalidate();
                break;
            case H_FLOWER_PICK:
                if (game != null) {
                    int fi = h.arg;
                    if (fi < 0 || fi >= FarmGame.FLOWER_COUNT) break;
                    if (bouquetSelN >= FarmGame.BOUQUET_MAX_FLOWERS) {
                        toast("一束花最多放 " + FarmGame.BOUQUET_MAX_FLOWERS + " 朵，点上面的花可以拿掉");
                    } else if (game.flowers[fi] <= 0) {
                        toast("仓库里没有" + FarmGame.FLOWER_NAMES[fi] + "，先去种一点吧");
                    } else {
                        bouquetSel[bouquetSelN++] = fi;
                    }
                }
                invalidate();
                break;
            case H_FLOWER_SLOT:
                if (h.arg >= 0 && h.arg < bouquetSelN) {
                    for (int i = h.arg; i < bouquetSelN - 1; i++) bouquetSel[i] = bouquetSel[i + 1];
                    bouquetSelN--;
                    invalidate();
                }
                break;
            case H_FLOWER_CLEAR:
                bouquetSelN = 0;
                invalidate();
                break;
            case H_FLOWER_WRAP:
                if (game != null) {
                    String err = game.checkWrapBouquet(bouquetSel, bouquetSelN);
                    if (err != null) {
                        toast(err);
                    } else {
                        String key = game.wrapBouquet(bouquetSel, bouquetSelN);
                        if (key != null) {
                            bouquetSelN = 0;
                            int cnt = game.bouquets.get(key) == null ? 1 : game.bouquets.get(key);
                            toast("💐 包好了「" + FarmGame.bouquetName(key) + "」！花束×" + cnt + "（花店标签「花束」可以送给她）");
                            if (listener != null) listener.onAction("save");
                        }
                    }
                }
                invalidate();
                break;
            case H_FLOWER_PREV:
                if (flowerPage > 0) { flowerPage--; rebuildHits(); invalidate(); }
                break;
            case H_FLOWER_NEXT: {
                if (game != null) {
                    int pages = Math.max(1, (bouquetKeyList().size() + FLOWER_PAGE_SIZE - 1) / FLOWER_PAGE_SIZE);
                    if (flowerPage < pages - 1) { flowerPage++; rebuildHits(); invalidate(); }
                }
                break;
            }
            case H_GIVE_BOUQUET:
                if (game != null && h.obj instanceof String) {
                    String key = (String) h.obj;
                    String err = game.checkGiveBouquet(key);
                    if (err != null) {
                        toast(err);
                    } else {
                        int gain = game.tryGiveBouquet(key);
                        if (gain > 0) {
                            String bname = FarmGame.bouquetName(key);
                            toast("💐 你把「" + bname + "」送给了她，她开心地收下了（好感 +" + gain + "）");
                            setSpeech("哇，这束「" + bname + "」好漂亮！谢谢你～我会好好收着的！");
                            addChatMessage(CHAT_SYSTEM, "你把「" + bname + "」送给了她，她开心地收下了（好感 +" + gain + "）");
                            if (listener != null) listener.onAction("save");
                        }
                    }
                }
                rebuildLayout();
                invalidate();
                break;
            case H_SWING_SOLO:
                if (game != null && game.isSwing(swingC, swingR)) startSwingAnim(swingC, swingR, false);
                else { openOverlay(OV_NONE); toast("秋千不见啦"); }
                break;
            case H_SWING_TOGETHER:
                if (game != null && game.isSwing(swingC, swingR)) startSwingAnim(swingC, swingR, true);
                else { openOverlay(OV_NONE); toast("秋千不见啦"); }
                break;
            case H_SWING_PICKUP:
                if (game != null && game.isSwing(swingC, swingR)) {
                    String err = game.pickUpSwing(swingC, swingR);
                    openOverlay(OV_NONE);
                    if (err == null) {
                        toast("秋千收回背包了（库存×" + game.swingStock + "）");
                        if (listener != null) listener.onAction("save");
                    } else toast(err);
                } else openOverlay(OV_NONE);
                break;
            case H_SWING_CLOSE:
                openOverlay(OV_NONE);
                break;
            case H_COOK_CAT:
                cookCat = Math.max(0, Math.min(2, h.arg));
                cookPage = 0;
                rebuildLayout();
                invalidate();
                break;
            case H_COOK_PREV:
                if (cookPage > 0) { cookPage--; rebuildLayout(); invalidate(); }
                break;
            case H_COOK_NEXT:
                if (cookPage < cookPages - 1) { cookPage++; rebuildLayout(); invalidate(); }
                break;
            case H_COOK_ING:
                if (game != null && h.arg >= 0 && h.arg < cookPageIds.length) {
                    int id = cookPageIds[h.arg];
                    if (game.ingredientStock(id) <= 0) {
                        toast(game.ingredientName(id) + "用完了");
                    } else if (cookSelN >= cookSel.length) {
                        toast("锅里最多放 3 样食材，先点上面的食材格拿出来");
                    } else {
                        cookSel[cookSelN++] = id;
                    }
                }
                invalidate();
                break;
            case H_COOK_SLOT:
                if (h.arg >= 0 && h.arg < cookSelN) {
                    for (int i = h.arg; i < cookSelN - 1; i++) cookSel[i] = cookSel[i + 1];
                    cookSelN--;
                }
                invalidate();
                break;
            case H_COOK_CLEAR:
                cookSelN = 0;
                invalidate();
                break;
            case H_COOK_START:
                if (game != null) {
                    if (cookSelN <= 0) { toast("先从下面选食材放进锅里（1～3 样随意搭配）"); break; }
                    String selErr = game.checkCookSelection(cookSel, cookSelN);
                    if (selErr != null) { toast(selErr); break; }
                    FarmGame.CookOutcome oc = game.resolveCookOutcome(cookSel, cookSelN);
                    if (oc == null) { toast("这锅食材组合不对"); break; }
                    String err = game.consumeCookSelection(cookSel, cookSelN);
                    if (err != null) { toast(err); break; }
                    cookCustomKey = null;
                    if (oc.kind == 0) cookDish = oc.fixedDish;
                    else if (oc.kind == FarmGame.COOK_RESULT_MUSH) cookDish = FarmGame.COOK_RESULT_MUSH;
                    else { cookDish = FarmGame.COOK_RESULT_CUSTOM; cookCustomKey = oc.customKey; }
                    cookStartMs = SystemClock.uptimeMillis();
                    openOverlay(OV_COOKING);
                }
                break;
            case H_COOK_STOP:
                if (game != null && overlay == OV_COOKING && (cookDish >= 0 || cookDish == FarmGame.COOK_RESULT_MUSH || cookDish == FarmGame.COOK_RESULT_CUSTOM)) {
                    float pos = cookPointerPos(now);
                    int quality = game.evaluateCook(pos);
                    cookResultKind = quality;
                    if (cookDish == FarmGame.COOK_RESULT_CUSTOM && cookCustomKey != null) {
                        cookResultMsg = game.applyCustomCookResult(cookCustomKey, quality);
                    } else {
                        cookResultMsg = game.applyCookResult(cookDish, quality);
                    }
                    openOverlay(OV_COOK_RESULT);
                }
                break;
            case H_COOK_DONE:
                openOverlay(OV_NONE);
                break;
            case H_COOK_AGAIN:
                openCook();
                break;
            case H_COOK_CLOSE:
                openOverlay(OV_NONE);
                break;
            case H_COOK_PICKUP:
                if (game != null) {
                    String err = game.pickUpStove();
                    openOverlay(OV_NONE);
                    toast(err == null ? "灶台收回背包了，在背包里点「灶台」可以再摆出来" : err);
                }
                break;
            case H_FOOD_EAT:
                if (game != null && h.arg >= 0 && h.arg <= FarmGame.DISH_COUNT) {
                    if (h.arg == FarmGame.DISH_COUNT) {
                        String msg = game.eatMush();
                        toast(msg != null ? msg : (game.mush <= 0 ? "「" + FarmGame.MUSH_NAME + "」吃完了，下次做菜再煮" : "现在还不饿"));
                    } else {
                        String msg = game.eatDish(h.arg);
                        toast(msg != null ? msg : (game.dishes[h.arg] <= 0 ? "「" + FarmGame.DISH_NAMES[h.arg] + "」吃完了，去灶台再做" : "这道菜还没解锁"));
                    }
                }
                invalidate();
                break;
            case H_FOOD_CUSTOM_EAT:
                if (game != null && h.obj instanceof String) {
                    String key = (String) h.obj;
                    String msg = game.eatCustomDish(key);
                    toast(msg != null ? msg : ("「" + game.customDishName(key) + "」吃完了，去灶台再做"));
                }
                rebuildHits();
                invalidate();
                break;
            case H_FOOD_PREV:
                if (foodPage > 0) { foodPage--; rebuildHits(); invalidate(); }
                break;
            case H_FOOD_NEXT:
                if (foodPage < foodCustomPages - 1) { foodPage++; rebuildHits(); invalidate(); }
                break;
            case H_DISH_CUSTOM:
                dishBookCustom = true;
                dishCustomPage = 0;
                rebuildLayout();
                invalidate();
                break;
            case H_DISH_CUST_BACK:
                dishBookCustom = false;
                rebuildLayout();
                invalidate();
                break;
            case H_DISH_CUST_PREV: {
                int pages = Math.max(1, (dishCustomKeys.size() + 9) / 10);
                if (dishCustomPage > 0) dishCustomPage--;
                else dishCustomPage = pages - 1;
                rebuildHits();
                invalidate();
                break;
            }
            case H_DISH_CUST_NEXT: {
                int pages = Math.max(1, (dishCustomKeys.size() + 9) / 10);
                if (dishCustomPage < pages - 1) dishCustomPage++;
                else dishCustomPage = 0;
                rebuildHits();
                invalidate();
                break;
            }
            // ---- 存档内背景音乐面板 ----
            case H_MUSIC_TOGGLE:
                if (listener != null) listener.onMusicToggle();
                invalidate();
                break;
            case H_MUSIC_MODE:
                if (h.arg >= 0 && h.arg < 3) {
                    if (listener != null) listener.onMusicMode(h.arg);
                    invalidate();
                }
                break;
            case H_MUSIC_TRACK: {
                java.util.List<FarmMusic.Track> ts = FarmMusic.allTracks(store);
                if (h.arg >= 0 && h.arg < ts.size() && listener != null) listener.onMusicSelect(ts.get(h.arg).key);
                invalidate();
                break;
            }
            case H_MUSIC_PREV: {
                int pages = Math.max(1, (FarmMusic.allTracks(store).size() + MUSIC_ROWS - 1) / MUSIC_ROWS);
                if (musicPage > 0) musicPage--;
                else musicPage = pages - 1;
                rebuildHits();
                invalidate();
                break;
            }
            case H_MUSIC_NEXT: {
                int pages = Math.max(1, (FarmMusic.allTracks(store).size() + MUSIC_ROWS - 1) / MUSIC_ROWS);
                if (musicPage < pages - 1) musicPage++;
                else musicPage = 0;
                rebuildHits();
                invalidate();
                break;
            }
            case H_MUSIC_IMPORT:
                if (listener != null) listener.onMusicImport();
                break;
            case H_MUSIC_BACK:
                openOverlay(OV_MENU);
                break;
        }
    }

    /** 火候指针 0..1：从左到右再折返（约 2.2 秒一个来回）。 */
    private float cookPointerPos(long now) {
        float period = 2200f;
        long el = Math.max(0, now - cookStartMs);
        float t = (el % (long) period) / period;
        return t < 0.5f ? t * 2f : 2f - t * 2f;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    // ======================= 每帧更新 =======================

    private static float clampF(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** 室内走动：摇杆在 12×8 的房间地板上移动，避开床/桌子/书架（床和家具只挡身体，不会把人卡死）。 */
    private void updateIndoorMove(long now, float dt) {
        if (pMv.done != null) { pMv.path.clear(); pMv.done = null; pMv.moving = false; }
        if (!(joyActive && (joyDirX != 0 || joyDirY != 0))) {
            pMv.moving = false;
            pMv.walkT = 0;
            return;
        }
        if (overlay != OV_NONE) { cancelJoystick(); pMv.moving = false; return; }
        float speed = WALK_SPEED * game.moveSpeedFactor() * 0.9f;
        boolean moved = false;
        if (joyDirX != 0) {
            float nx = pMv.x + joyDirX * speed * dt;
            if (roomFree(nx, pMv.y)) { pMv.x = nx; moved = true; }
        }
        if (joyDirY != 0) {
            float ny = pMv.y + joyDirY * speed * dt;
            if (roomFree(pMv.x, ny)) { pMv.y = ny; moved = true; }
        }
        pMv.x = clampF(pMv.x, 0.55f, ROOM_W - 1.55f);
        pMv.y = clampF(pMv.y, 1.15f, ROOM_H - 1.30f);
        if (Math.abs(joyDirX) >= Math.abs(joyDirY)) pMv.dir = joyDirX > 0 ? PixelArt.DIR_RIGHT : PixelArt.DIR_LEFT;
        else pMv.dir = joyDirY > 0 ? PixelArt.DIR_DOWN : PixelArt.DIR_UP;
        if (moved) { pMv.moving = true; pMv.walkT += dt; }
        else { pMv.moving = false; pMv.walkT = 0; }
    }

    /** 房间里的家具碰撞（用角色身体中心判断）：床 / 主桌 / 书架。 */
    private boolean roomFree(float nx, float ny) {
        float cx = nx + 0.5f, cy = ny + 0.5f;
        if (cx > 0.70f && cx < 3.70f && cy > 1.40f && cy < 3.65f) return false;   // 床
        if (cx > 6.85f && cx < 9.95f && cy > 1.45f && cy < 3.05f) return false;   // 桌子
        if (cx > 9.95f && cx < 11.85f && cy > 1.20f && cy < 4.20f) return false;  // 书架
        return true;
    }

    private void update(long now) {
        if (game == null) return;
        float dt = lastNow == 0 ? 0.016f : Math.min(0.06f, (now - lastNow) / 1000f);
        lastNow = now;

        // 每日时间自动流逝（不睡觉也会天黑）；到凌晨 2:00 通知 Activity 强制昏睡
        game.updateClock(now);
        if (game.collapsePending) {
            if (!collapseNotified) {
                collapseNotified = true;
                if (listener != null) listener.onAction("collapse");
            }
        } else {
            collapseNotified = false;
        }

        // 钓鱼状态推进
        int ev = game.updateFishing(now);
        if (ev == 1) {
            toast("咬钩了！快点右下交互键收竿！");
            splashPond();
        } else if (ev == 2) {
            toast("哎呀，没来得及收竿，鱼跑掉了…");
        }

        // 在屋里（农舍 / 她的小屋）：只做室内走动，不跑外面的 NPC、镜头、教程
        if (game.isIndoor()) {
            updateIndoorMove(now, dt);
            return;
        }

        updateMover(pMv, true, dt, now);
        updateMover(nMv, false, dt, now);

        if (swingActive()) {
            cancelJoystick();
            pMv.moving = false;
            pMv.walkT = 0;
        }
        // 虚拟摇杆移动：8 方向、对角线速度归一（0.707），撞墙时按轴滑动
        if (joyActive && (joyDirX != 0 || joyDirY != 0)) {
            if (overlay != OV_NONE) {
                cancelJoystick();
            } else if (pMv.done == null) {
                if (game.fishState != FarmGame.FISHING_IDLE) {
                    game.cancelFishing();
                    toast("收竿了");
                }
                float speed = WALK_SPEED * game.moveSpeedFactor();
                boolean moved = false;
                if (joyDirX != 0) {
                    float nx = pMv.x + joyDirX * speed * dt;
                    if (game.walkable(Math.round(nx), Math.round(pMv.y))) { pMv.x = nx; moved = true; }
                }
                if (joyDirY != 0) {
                    float ny = pMv.y + joyDirY * speed * dt;
                    if (game.walkable(Math.round(pMv.x), Math.round(ny))) { pMv.y = ny; moved = true; }
                }
                if (Math.abs(joyDirX) >= Math.abs(joyDirY)) pMv.dir = joyDirX > 0 ? PixelArt.DIR_RIGHT : PixelArt.DIR_LEFT;
                else pMv.dir = joyDirY > 0 ? PixelArt.DIR_DOWN : PixelArt.DIR_UP;
                if (moved) {
                    pMv.moving = true;
                    pMv.walkT += dt;
                    game.playerCol = Math.round(pMv.x);
                    game.playerRow = Math.round(pMv.y);
                } else {
                    pMv.moving = false;
                    pMv.walkT = 0;
                }
            } else {
                pMv.moving = false;
                pMv.walkT = 0;
            }
        } else if (joyActive && pMv.done == null) {
            pMv.moving = false;
            pMv.walkT = 0;
        }

        // 新手教程第 1 步：用摇杆走到农田里的发光格
        if (tutorialActive && tutorialStep == 0 && tutTargetC >= 0 && pMv.done == null) {
            float tdx = pMv.x - tutTargetC, tdy = pMv.y - tutTargetR;
            if (tdx * tdx + tdy * tdy <= 0.65f * 0.65f) tutorialEvent("walk");
        }
        // 新手教程第 4 步容错：如果种的作物已经全湿了（先浇水再播种），直接算完成
        if (tutorialActive && tutorialStep == 3) {
            boolean hasCrop = false, hasDry = false;
            for (int r = 0; r < FarmGame.H; r++) {
                for (int c = 0; c < FarmGame.W; c++) {
                    if (game.base[r][c] == FarmGame.SOIL && game.cropType[r][c] >= 0) {
                        hasCrop = true;
                        if (!game.watered[r][c]) hasDry = true;
                    }
                }
            }
            if (hasCrop && !hasDry) tutorialEvent("water");
        }

        // 她被重置到逻辑坐标时对齐视觉（比如睡觉后回到小屋附近）；玩家是连续坐标不强行吸附
        if (!nMv.moving && (Math.abs(nMv.x - game.npcCol) > 0.01f || Math.abs(nMv.y - game.npcRow) > 0.01f)
                && nMv.done == null) {
            nMv.x = game.npcCol; nMv.y = game.npcRow;
        }

        // 镜头平滑跟随玩家
        float tcx = clampCam(pMv.x + 0.5f - VIEW_TILES / 2f, FarmGame.W - VIEW_TILES);
        float tcy = clampCam(pMv.y + 0.5f - VIEW_TILES / 2f, FarmGame.H - VIEW_TILES);
        float k = 1f - (float) Math.exp(-dt * 7f);
        camX += (tcx - camX) * k;
        camY += (tcy - camY) * k;

        // 粒子
        for (int i = parts.size() - 1; i >= 0; i--) {
            Part q = parts.get(i);
            if (now - q.born > q.life) { parts.remove(i); continue; }
            q.vy += 5.5f * dt;
            q.x += q.vx * dt;
            q.y += q.vy * dt;
        }
    }

    private void updateMover(Mover m, boolean isPlayer, float dt, long now) {
        if (m.path.isEmpty()) {
            m.moving = false;
            if (isPlayer && joyActive) return; // 摇杆走路时保留 walkT，步行动画才连续
            m.walkT = 0;
            return;
        }
        float remaining = WALK_SPEED * (isPlayer ? 1f : 1.22f) * dt; // 她走路比她自己的农活节奏再快一点
        while (remaining > 0 && !m.path.isEmpty()) {
            int[] t = m.path.get(0);
            float dx = t[0] - m.x, dy = t[1] - m.y;
            float d = Math.abs(dx) + Math.abs(dy);
            if (d < 0.0001f) { m.path.remove(0); continue; }
            if (Math.abs(dx) > Math.abs(dy)) m.dir = dx > 0 ? PixelArt.DIR_RIGHT : PixelArt.DIR_LEFT;
            else m.dir = dy > 0 ? PixelArt.DIR_DOWN : PixelArt.DIR_UP;
            if (d <= remaining) {
                m.x = t[0]; m.y = t[1];
                m.path.remove(0);
                remaining -= d;
            } else {
                m.x += (dx > 0 ? 1f : (dx < 0 ? -1f : 0f)) * remaining;
                m.y += (dy > 0 ? 1f : (dy < 0 ? -1f : 0f)) * remaining;
                remaining = 0;
            }
        }
        m.walkT += dt;
        m.moving = !m.path.isEmpty();
        if (!m.moving) {
            m.x = Math.round(m.x); m.y = Math.round(m.y);
            m.walkT = 0;
            if (game != null) {
                if (isPlayer) { game.playerCol = (int) m.x; game.playerRow = (int) m.y; }
                else { game.npcCol = (int) m.x; game.npcRow = (int) m.y; }
            }
            Runnable d = m.done;
            m.done = null;
            if (d != null) post(d);
        }
    }

    private boolean needsAnim(long now) {
        return !pMv.path.isEmpty() || !nMv.path.isEmpty() || actUntil > now || sleepUntil > now || swingActive(now)
                || toastUntil > now || !parts.isEmpty() || (game != null && game.fishState != FarmGame.FISHING_IDLE);
    }

    // ======================= 绘制 =======================

    private void blit(Canvas cv, Bitmap b, float x, float y, float w, float h) {
        if (b == null) return;
        src.set(0, 0, b.getWidth(), b.getHeight());
        dst.set(x, y, x + w, y + h);
        cv.drawBitmap(b, src, dst, pix);
    }

    @Override
    protected void onDraw(Canvas cv) {
        if (game == null) return;
        long now = SystemClock.uptimeMillis();
        update(now);
        float w = getWidth(), h = getHeight();
        if (mapSize <= 0) rebuildLayout();

        drawBackground(cv, w, h);

        // 世界层：裁剪到地图视口；户外按镜头平移到世界格坐标，室内直接画房间
        cv.save();
        cv.clipRect(mapX, mapY, mapX + mapSize, mapY + mapSize);
        if (game.isIndoor()) {
            drawRoom(cv, now);
        } else {
            cv.translate(mapX - camX * cell, mapY - camY * cell);
            drawMap(cv, now);
            drawGroundLight(cv, now);
            drawGroundShadows(cv, now);
            drawEntities(cv, now);
            drawAmbientLight(cv, now);
            drawNight(cv, now);
            drawWorldFx(cv, now);
            drawWeather(cv, now);
            if (tutorialActive) drawTutorialTarget(cv, now);
        }
        cv.restore();

        drawUi(cv, now);
        if (tutorialActive && overlay == OV_NONE) drawTutorial(cv, now);

        if (overlay == OV_SHOP) drawShop(cv, now);
        else if (overlay == OV_MENU) drawMenu(cv);
        else if (overlay == OV_MUSIC) drawGameMusic(cv);
        else if (overlay == OV_HELP) drawHelp(cv);
        else if (overlay == OV_BACKPACK) drawBackpack(cv);
        else if (overlay == OV_SLEEP) drawSleepConfirm(cv);
        else if (overlay == OV_FISHBOOK) drawFishBook(cv);
        else if (overlay == OV_COOK) drawCook(cv);
        else if (overlay == OV_COOKING) drawCooking(cv, now);
        else if (overlay == OV_COOK_RESULT) drawCookResult(cv);
        else if (overlay == OV_FOOD) drawFood(cv);
        else if (overlay == OV_DIARY) drawDiary(cv);
        else if (overlay == OV_FLOWER) drawFlowerShop(cv);
        else if (overlay == OV_SWING) drawSwingPanel(cv);

        drawSleep(cv, now);
        drawToast(cv, now);

        // 游戏有昼夜时钟、水波、角色动画，持续按帧刷新
        if (isAttachedToWindow()) postInvalidateOnAnimation();
    }

    private void drawBackground(Canvas cv, float w, float h) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF1B2A15);
        cv.drawRect(0, 0, w, h, p);
        // 两侧暗色木纹
        p.setColor(0xFF22341B);
        for (int i = 0; i < 6; i++) cv.drawRect(0, i * h / 6f, w, i * h / 6f + h / 24f, p);
        // 地图外框
        float b = dp(3.5f);
        p.setColor(0xFF2A1A0E);
        cv.drawRect(mapX - b, mapY - b, mapX + mapSize + b, mapY + mapSize + b, p);
        p.setColor(0xFF8A5A34);
        cv.drawRect(mapX - dp(1.5f), mapY - dp(1.5f), mapX + mapSize + dp(1.5f), mapY + mapSize + dp(1.5f), p);
        p.setColor(0xFF2A1A0E);
        cv.drawRect(mapX - dp(0.5f), mapY - dp(0.5f), mapX + mapSize + dp(0.5f), mapY + mapSize + dp(0.5f), p);
    }

    /** 24×24 地图上的土路（只影响外观，不影响通行，但游戏逻辑里道路不能开垦/种树）。 */
    private boolean isPathTile(int c, int r) {
        return game != null && game.isRoad(c, r);
    }

    private Bitmap matureSprite(int type) {
        if (type == 0) return art.radish;
        if (type == 1) return art.potato;
        if (type == 2) return art.strawberry;
        return art.pumpkin;
    }

    /** 农场水格或建在水上的渡口码头格（画水面时当作同一片水域，不在码头周围画沙滩岸线）。 */
    private boolean isFarmWaterOrFerry(int c, int r) {
        if (c < 0 || c >= FarmGame.W || r < 0 || r >= FarmGame.H) return false;
        int b = game.base[r][c];
        return b == FarmGame.WATER || (b == FarmGame.BLOCK && game.blockKind[r][c] == FarmGame.BK_HARBOR);
    }

    private void drawMap(Canvas cv, long now) {
        int waterFrame = (int) ((now / 620) % 3);
        float u = cell / 32f;
        int c0 = Math.max(0, (int) Math.floor(camX) - 1), c1 = Math.min(FarmGame.W - 1, (int) Math.ceil(camX + VIEW_TILES) + 1);
        int r0 = Math.max(0, (int) Math.floor(camY) - 1), r1 = Math.min(FarmGame.H - 1, (int) Math.ceil(camY + VIEW_TILES) + 1);
        if (game.zone == FarmGame.ZONE_HARBOR) {
            drawHarborMap(cv, now, c0, c1, r0, r1);
            return;
        }
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                float x = c * cell, y = r * cell;
                int b = game.base[r][c];
                char bk = game.blockKind[r][c];
                boolean ferryTile = b == FarmGame.BLOCK && bk == FarmGame.BK_HARBOR;
                if (b == FarmGame.WATER || ferryTile) {
                    blit(cv, art.water[waterFrame], x, y, cell, cell);
                    if (ferryTile) continue; // 渡口码头浮在水面，底下画水，避免透明区露出黑底
                    // 岸边：相邻是陆地的一侧画浅滩 + 水边暗线
                    if (r + 1 < FarmGame.H && !isFarmWaterOrFerry(c, r + 1)) {
                        p.setColor(0xFF3C7FB8); cv.drawRect(x, y + cell - 4.2f * u, x + cell, y + cell - 2.6f * u, p);
                        p.setColor(0xFFE3CD99); cv.drawRect(x, y + cell - 2.6f * u, x + cell, y + cell, p);
                        p.setColor(0xFFC9AF7C); cv.drawRect(x, y + cell - 0.8f * u, x + cell, y + cell, p);
                    }
                    if (c > 0 && !isFarmWaterOrFerry(c - 1, r)) {
                        p.setColor(0xFF3C7FB8); cv.drawRect(x + 1.6f * u, y, x + 3.2f * u, y + cell, p);
                        p.setColor(0xFFE3CD99); cv.drawRect(x, y, x + 1.6f * u, y + cell, p);
                    }
                    if (r == 0) { p.setColor(0xFF3C7FB8); cv.drawRect(x, y, x + cell, y + 2.0f * u, p); }
                    else if (!isFarmWaterOrFerry(c, r - 1)) { p.setColor(0xFF3C7FB8); cv.drawRect(x, y, x + cell, y + 1.8f * u, p); }
                    if (c == FarmGame.W - 1) { p.setColor(0xFF3C7FB8); cv.drawRect(x + cell - 2.0f * u, y, x + cell, y + cell, p); }
                    continue;
                }
                Bitmap g;
                boolean townTile = b == FarmGame.GRASS && game.isTownTile(c, r);
                boolean pathTile = b == FarmGame.GRASS && !townTile && isPathTile(c, r);
                if (townTile) {
                    g = art.plaza[(c * 5 + r * 3) % 2];
                } else if (pathTile) {
                    g = art.path[(c * 3 + r * 5) % 2];
                } else {
                    int hh = (c * 37 + r * 91 + 17) % 100;
                    if (hh < 4) g = art.grass[5];
                    else if (hh < 7) g = art.grass[6];
                    else if (hh < 15) g = art.grass[7];
                    else if (hh < 19) g = art.grass[8];
                    else g = art.grass[(c * 7 + r * 13) % 5];
                }
                blit(cv, g, x, y, cell, cell);
                if (townTile) {
                    // 广场西/南边缘压一道浅影，让石板和草地分界更自然
                    p.setStyle(Paint.Style.FILL);
                    if (c == 13) { p.setColor(0x447A6444); cv.drawRect(x, y, x + cell * 0.10f, y + cell, p); }
                    if (r == 20) { p.setColor(0x447A6444); cv.drawRect(x, y + cell * 0.90f, x + cell, y + cell, p); }
                }

                if (b == FarmGame.SOIL) {
                    blit(cv, game.watered[r][c] ? art.soilWet : art.soilDry, x, y, cell, cell);
                    int t = game.cropType[r][c];
                    if (t >= 0) {
                        int prog = game.cropProgress[r][c];
                        Bitmap crop;
                        if (prog >= FarmGame.GROW_DAYS[t]) crop = matureSprite(t);
                        else if (prog == 0) crop = art.seed;
                        else if (prog == 1) crop = art.sprout;
                        else crop = art.leafy;
                        float sway = (prog >= 1) ? (float) Math.sin(now / 700.0 + c * 1.3 + r) * u * 0.7f : 0f;
                        blit(cv, crop, x + sway, y, cell, cell);
                    }
                    int ft = game.flowerType[r][c];
                    if (ft >= 0 && ft < FarmGame.FLOWER_COUNT) {
                        int prog = game.flowerProgress[r][c];
                        Bitmap fb;
                        if (prog >= FarmGame.FLOWER_DAYS[ft]) fb = art.flower[ft];
                        else if (prog == 0) fb = art.seed;
                        else if (prog == 1) fb = art.sprout;
                        else fb = art.leafy;
                        float sway = (prog >= 1) ? (float) Math.sin(now / 680.0 + c * 1.1 + r * 0.7) * u * 0.9f : 0f;
                        blit(cv, fb, x + sway, y, cell, cell);
                    }
                    if (game.watered[r][c]) {
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(0xFF2F86D6);
                        cv.drawCircle(x + cell * 0.84f, y + cell * 0.15f, 2.2f * u, p);
                        p.setColor(0xFFBFE4FF);
                        cv.drawCircle(x + cell * 0.80f, y + cell * 0.12f, 0.8f * u, p);
                    }
                }
            }
        }

        // 大池塘点缀（池塘在列 15–22、行 1–4，0 基；避开西岸渡口码头）
        blit(cv, art.lily, 18 * cell, 1 * cell, cell, cell);
        blit(cv, art.lily, 21 * cell, 4 * cell, cell, cell);
        blit(cv, art.rock, 21 * cell, 1 * cell, cell, cell);
        blit(cv, art.reeds, 22 * cell, 3 * cell, cell, cell);
        blit(cv, art.reeds, 17 * cell, 4 * cell, cell * 0.9f, cell * 0.9f);

        // 通往小镇的路牌（农舍前路口一块、小镇入口一块）
        blit(cv, art.signpost, 11 * cell + cell * 0.10f, 2 * cell + cell * 0.18f, cell * 0.80f, cell * 0.80f);
        blit(cv, art.signpost, 13 * cell + cell * 0.10f, 13 * cell + cell * 0.16f, cell * 0.80f, cell * 0.80f);

        // 自动浇水机（买了之后安放在农舍旁的草地上，田边）
        if (game.hasSprinkler) {
            blit(cv, art.icoSprinkler, 5 * cell + cell * 0.05f, 4 * cell + cell * 0.05f, cell * 0.90f, cell * 0.90f);
        }

        // 选中格：像素角标
        int selC = selectedC, selR = selectedR;
        if (selC >= 0 && selC < FarmGame.W && selR >= 0 && selR < FarmGame.H) {
            float x = selC * cell, y = selR * cell;
            float len = cell * 0.26f, th = Math.max(dp(2f), cell * 0.05f);
            drawCorner(cv, x, y, len, th, 0xFF6E3A12, dp(1.5f));
            drawCorner(cv, x, y, len, th, 0xFFFFF2A8, 0f);
        }
    }

    /** 港口海图：动态海水 + 西侧石岸小岛（渔具店建在岛上）+ 木栈桥 + 码头边缘木桩，海面随机浪花。 */
    private void drawHarborMap(Canvas cv, long now, int c0, int c1, int r0, int r1) {
        int waterFrame = (int) ((now / 620) % 3);
        float u = cell / 32f;
        p.setStyle(Paint.Style.FILL);
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                float x = c * cell, y = r * cell;
                int b = game.base[r][c];
                char bk = game.blockKind[r][c];
                boolean boatTile = b == FarmGame.BLOCK && bk == FarmGame.BK_BOAT;
                if (b == FarmGame.DOCK) {
                    // 木板：四条横向木板 + 交错接缝 + 边缘高光
                    int rows = 4;
                    float ph = cell / rows;
                    for (int i = 0; i < rows; i++) {
                        p.setColor((i + r) % 2 == 0 ? 0xFFBE8B54 : 0xFFA87644);
                        cv.drawRect(x, y + i * ph, x + cell, y + (i + 1) * ph, p);
                        p.setColor(0xFF855430);
                        cv.drawRect(x, y + i * ph, x + cell, y + i * ph + Math.max(1f, u), p);
                        float seamX = x + (((i + c + r) % 2 == 0) ? cell * 0.36f : cell * 0.72f);
                        cv.drawRect(seamX, y + i * ph, seamX + Math.max(1f, u), y + (i + 1) * ph, p);
                    }
                    p.setColor(0x33FFFFFF);
                    cv.drawRect(x, y, x + cell, y + 1.2f * u, p);
                    // 靠海一侧的深色护栏边
                    p.setColor(0xFF5E3A20);
                    if (r == 0 || game.base[r - 1][c] != FarmGame.DOCK) cv.drawRect(x, y, x + cell, y + 2.2f * u, p);
                    if (r == FarmGame.H - 1 || game.base[r + 1][c] != FarmGame.DOCK) cv.drawRect(x, y + cell - 2.2f * u, x + cell, y + cell, p);
                    if (c == 0 || game.base[r][c - 1] != FarmGame.DOCK) cv.drawRect(x, y, x + 2.2f * u, y + cell, p);
                    if (c == FarmGame.W - 1 || game.base[r][c + 1] != FarmGame.DOCK) cv.drawRect(x + cell - 2.2f * u, y, x + cell, y + cell, p);
                    // 转角木桩
                    boolean upW = r == 0 || game.base[r - 1][c] != FarmGame.DOCK;
                    boolean dnW = r == FarmGame.H - 1 || game.base[r + 1][c] != FarmGame.DOCK;
                    boolean lfW = c == 0 || game.base[r][c - 1] != FarmGame.DOCK;
                    boolean rtW = c == FarmGame.W - 1 || game.base[r][c + 1] != FarmGame.DOCK;
                    if ((upW || dnW) && (lfW || rtW)) {
                        float px = (lfW && !rtW) ? x - 1.5f * u : x + cell - 3.5f * u;
                        float py = (upW && !dnW) ? y - 1.5f * u : y + cell - 3.5f * u;
                        p.setColor(0xFF3A2417); cv.drawRect(px, py, px + 5f * u, py + 5f * u, p);
                        p.setColor(0xFF8A5A34); cv.drawRect(px + 1f * u, py + 1f * u, px + 4f * u, py + 4f * u, p);
                    }
                } else if (b == FarmGame.WATER || boatTile) {
                    blit(cv, art.water[waterFrame], x, y, cell, cell);
                    if (boatTile) continue; // 小船停在海水上，船底画海水，不再露黑底
                    // 海面点缀：按坐标 + 时间闪烁的小浪花
                    int hh = (c * 31 + r * 57) % 29;
                    if (hh == 3 && ((now / 500 + c + r) % 4 == 0)) {
                        p.setColor(0xCCE8F8FF);
                        cv.drawRect(x + cell * 0.28f, y + cell * 0.44f, x + cell * 0.62f, y + cell * 0.44f + 1.6f * u, p);
                        cv.drawRect(x + cell * 0.40f, y + cell * 0.36f, x + cell * 0.40f + 1.6f * u, y + cell * 0.52f, p);
                    }
                    if (r + 1 < FarmGame.H && game.base[r + 1][c] == FarmGame.DOCK) {
                        p.setColor(0x66FFFFFF);
                        cv.drawRect(x, y + cell - 3.0f * u, x + cell, y + cell - 1.6f * u, p);
                    }
                } else if (game.isHarborLand(c, r)) {
                    // 小岛地面：草地 + 渔具店门前石板；渔具店建筑格底下也铺石板，避免透明处露黑
                    boolean apron = (c >= 8 && c <= 9 && r >= 15 && r <= 17);
                    Bitmap g = apron ? art.plaza[(c * 5 + r * 3) % 2] : art.grass[(c * 7 + r * 13) % 5];
                    blit(cv, g, x, y, cell, cell);
                    if (b == FarmGame.BLOCK) {
                        // 建筑占地压一点暗影，让地基落在小岛上
                        p.setColor(0x33000000);
                        cv.drawRect(x, y + cell - 2.2f * u, x + cell, y + cell, p);
                    }
                    // 临水一侧画石砌岸壁（与木栈道相接的边不砌墙，直接上岸）
                    boolean wallTop = r == 0 || (!game.isHarborLand(c, r - 1) && game.base[r - 1][c] != FarmGame.DOCK);
                    boolean wallBot = r == FarmGame.H - 1 || (!game.isHarborLand(c, r + 1) && game.base[r + 1][c] != FarmGame.DOCK);
                    boolean wallLf = c == 0 || (!game.isHarborLand(c - 1, r) && game.base[r][c - 1] != FarmGame.DOCK);
                    boolean wallRt = c == FarmGame.W - 1 || (!game.isHarborLand(c + 1, r) && game.base[r][c + 1] != FarmGame.DOCK);
                    if (wallTop) {
                        p.setColor(0xFF6F6658); cv.drawRect(x, y, x + cell, y + 6.2f * u, p);
                        p.setColor(0xFFD6CDBB); cv.drawRect(x, y, x + cell, y + 2.5f * u, p);
                        for (float sx = x + 5.5f * u; sx < x + cell; sx += 8.5f * u) {
                            p.setColor(0xFF4E463C); cv.drawRect(sx, y, sx + 1.3f * u, y + 6.2f * u, p);
                        }
                    }
                    if (wallBot) {
                        p.setColor(0xFF6F6658); cv.drawRect(x, y + cell - 6.2f * u, x + cell, y + cell, p);
                        p.setColor(0xFFD6CDBB); cv.drawRect(x, y + cell - 2.5f * u, x + cell, y + cell, p);
                        for (float sx = x + 5.5f * u; sx < x + cell; sx += 8.5f * u) {
                            p.setColor(0xFF4E463C); cv.drawRect(sx, y + cell - 6.2f * u, sx + 1.3f * u, y + cell, p);
                        }
                    }
                    if (wallLf) {
                        p.setColor(0xFF6F6658); cv.drawRect(x, y, x + 6.2f * u, y + cell, p);
                        p.setColor(0xFFD6CDBB); cv.drawRect(x, y, x + 2.5f * u, y + cell, p);
                        for (float sy = y + 5.5f * u; sy < y + cell; sy += 8.5f * u) {
                            p.setColor(0xFF4E463C); cv.drawRect(x, sy, x + 6.2f * u, sy + 1.3f * u, p);
                        }
                    }
                    if (wallRt) {
                        p.setColor(0xFF6F6658); cv.drawRect(x + cell - 6.2f * u, y, x + cell, y + cell, p);
                        p.setColor(0xFFD6CDBB); cv.drawRect(x + cell - 2.5f * u, y, x + cell, y + cell, p);
                        for (float sy = y + 5.5f * u; sy < y + cell; sy += 8.5f * u) {
                            p.setColor(0xFF4E463C); cv.drawRect(x + cell - 6.2f * u, sy, x + cell, sy + 1.3f * u, p);
                        }
                    }
                }
            }
        }
        // 远海深色过渡（地图边缘）
        p.setColor(0x22103058);
        cv.drawRect(0, 0, FarmGame.W * cell, 1.5f * cell, p);
        cv.drawRect(0, FarmGame.H * cell - 1.5f * cell, FarmGame.W * cell, FarmGame.H * cell, p);
        // 选中格
        int selC = selectedC, selR = selectedR;
        if (selC >= 0 && selC < FarmGame.W && selR >= 0 && selR < FarmGame.H) {
            float x = selC * cell, y = selR * cell;
            float len = cell * 0.26f, th = Math.max(dp(2f), cell * 0.05f);
            drawCorner(cv, x, y, len, th, 0xFF6E3A12, dp(1.5f));
            drawCorner(cv, x, y, len, th, 0xFFFFF2A8, 0f);
        }
    }

    private int selectedC = -1, selectedR = -1;

    public void setSelection(int c, int r) {
        selectedC = c;
        selectedR = r;
        invalidate();
    }

    private void drawCorner(Canvas cv, float x, float y, float len, float th, int color, float expand) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        float x0 = x - expand, y0 = y - expand, x1 = x + cell + expand, y1 = y + cell + expand;
        // 四个 L 角
        cv.drawRect(x0, y0, x0 + len, y0 + th, p);
        cv.drawRect(x0, y0, x0 + th, y0 + len, p);
        cv.drawRect(x1 - len, y0, x1, y0 + th, p);
        cv.drawRect(x1 - th, y0, x1, y0 + len, p);
        cv.drawRect(x0, y1 - th, x0 + len, y1, p);
        cv.drawRect(x0, y1 - len, x0 + th, y1, p);
        cv.drawRect(x1 - len, y1 - th, x1, y1, p);
        cv.drawRect(x1 - th, y1 - len, x1, y1, p);
    }

    // ---------- 建筑 / 树 / 角色（按底部 y 排序） ----------

    static class Obj {
        float sortY;
        int type; // 0 house, 1 shop, 2 cottage, 3 treeA, 4 treeB, 5 player, 6 npc, 7 lamp, 8 bench, 9 townInn, 10 townHouse, 11 fountain
        int c, r;
    }

    private final ArrayList<Obj> objs = new ArrayList<Obj>();

    /** 农场大池塘西岸的渡口码头：木栈桥从岸边伸进池塘，小帆船停在上方水面，蓝牌提示可坐船去港口。 */
    private void drawFarmFerry(Canvas cv, Obj o, long now) {
        float u = cell / 32f;
        float x = o.c * cell, y = o.r * cell;
        p.setStyle(Paint.Style.FILL);
        // 停靠的小帆船（先画船，栈桥压住船底，像靠在栈桥边）
        float bob = (float) Math.sin(now / 760.0) * cell * 0.035f;
        float bs = cell * 1.24f;
        blit(cv, art.boat, x + cell * 0.74f, y + cell * 0.06f + bob, bs, bs);
        // 木栈码头平台（位于下方格，从左侧道路伸进池塘）
        float px = x + cell * 0.03f, py = y + cell * 0.92f, pw = cell * 1.55f, ph = cell * 0.58f;
        p.setColor(0x33000000);
        cv.drawRoundRect(px + 1.8f * u, py + 3.6f * u, px + pw + 1.8f * u, py + ph + 3.6f * u, 5f * u, 5f * u, p);
        p.setColor(0xFF6E4525);
        cv.drawRoundRect(px, py, px + pw, py + ph, 5f * u, 5f * u, p);
        p.setColor(0xFFB98450);
        cv.drawRoundRect(px + 2f * u, py + 2f * u, px + pw - 2f * u, py + ph - 2f * u, 4f * u, 4f * u, p);
        // 木板横缝 + 错位竖缝
        p.setColor(0xFF875632);
        for (int i = 1; i < 4; i++) {
            float ly = py + ph * i / 4f;
            cv.drawRect(px + 4f * u, ly, px + pw - 4f * u, ly + 1.1f * u, p);
        }
        for (int i = 0; i < 3; i++) {
            float sx = px + pw * (0.22f + 0.26f * i) + (i % 2 == 0 ? 0f : 5f * u);
            cv.drawRect(sx, py + 3f * u, sx + 1.0f * u, py + ph - 3f * u, p);
        }
        // 四角木桩
        float[][] posts = {{px + 1.5f * u, py + 1.5f * u}, {px + pw - 5.8f * u, py + 1.5f * u},
                {px + 1.5f * u, py + ph - 6.4f * u}, {px + pw - 5.8f * u, py + ph - 6.4f * u}};
        for (float[] pt : posts) {
            p.setColor(0xFF3A2417);
            cv.drawRect(pt[0], pt[1], pt[0] + 4.4f * u, pt[1] + 5.4f * u, p);
            p.setColor(0xFFC08A55);
            cv.drawRect(pt[0] + 1.0f * u, pt[1] + 1.0f * u, pt[0] + 3.4f * u, pt[1] + 3.2f * u, p);
        }
        // 蓝色渡口指示牌（白浪纹）
        float sgx = px + pw * 0.13f, sgy = py - cell * 0.46f;
        p.setColor(0xFF3A2417);
        cv.drawRect(sgx + 5.5f * u, sgy + 9f * u, sgx + 8.5f * u, py + 3f * u, p);
        cv.drawRoundRect(sgx - 2f * u, sgy - 1f * u, sgx + 19f * u, sgy + 12f * u, 2.5f * u, 2.5f * u, p);
        p.setColor(0xFF2E78A8);
        cv.drawRoundRect(sgx, sgy + 1f * u, sgx + 17f * u, sgy + 10f * u, 2f * u, 2f * u, p);
        p.setColor(0xFFFFFFFF);
        cv.drawRect(sgx + 2.5f * u, sgy + 4.2f * u, sgx + 8.6f * u, sgy + 5.8f * u, p);
        cv.drawRect(sgx + 7.0f * u, sgy + 2.6f * u, sgx + 8.8f * u, sgy + 7.4f * u, p);
        cv.drawRect(sgx + 9.6f * u, sgy + 5.2f * u, sgx + 14.5f * u, sgy + 6.8f * u, p);
    }

    private void drawEntities(Canvas cv, long now) {
        objs.clear();
        for (int r = 0; r < FarmGame.H; r++) {
            for (int c = 0; c < FarmGame.W; c++) {
                if (game.base[r][c] != FarmGame.BLOCK) continue;
                char k = game.blockKind[r][c];
                if (k == FarmGame.BK_BUSH) {
                    Obj o = new Obj();
                    o.type = 16;
                    o.c = c; o.r = r;
                    o.sortY = (r + 1) * cell + 1;
                    objs.add(o);
                } else if (k == FarmGame.BK_TREE) {
                    Obj o = new Obj();
                    o.type = ((c * 7 + r * 3) % 2 == 0) ? 3 : 4;
                    o.c = c; o.r = r;
                    o.sortY = (r + 1) * cell + 2;
                    objs.add(o);
                } else if (k == FarmGame.BK_STOVE) {
                    Obj o = new Obj();
                    o.type = 17;
                    o.c = c; o.r = r;
                    o.sortY = (r + 0.95f) * cell;
                    objs.add(o);
                } else if (k == FarmGame.BK_LAMP || k == FarmGame.BK_SWING) {
                    // 玩家摆的路灯 / 秋千都在下面的列表里单独画，绝不落到建筑兜底分支（否则路灯旁会多出喷泉）
                    continue;
                } else if (k != FarmGame.BK_HOUSE && k != FarmGame.BK_SHOP && k != FarmGame.BK_COTTAGE
                        && k != FarmGame.BK_INN && k != FarmGame.BK_TOWNHOUSE && k != FarmGame.BK_FOUNTAIN
                        && k != FarmGame.BK_HARBOR && k != FarmGame.BK_FISHSHOP && k != FarmGame.BK_BOAT
                        && k != FarmGame.BK_FLOWERSHOP) {
                    continue;
                } else {
                    boolean topLeft = (r == 0 || game.blockKind[r - 1][c] != k)
                            && (c == 0 || game.blockKind[r][c - 1] != k);
                    if (!topLeft) continue;
                    Obj o = new Obj();
                    o.type = k == FarmGame.BK_HOUSE ? 0
                            : (k == FarmGame.BK_SHOP ? 1
                            : (k == FarmGame.BK_COTTAGE ? 2
                            : (k == FarmGame.BK_INN ? 9
                            : (k == FarmGame.BK_TOWNHOUSE ? 10
                            : (k == FarmGame.BK_HARBOR ? 15
                            : (k == FarmGame.BK_FISHSHOP ? 13
                            : (k == FarmGame.BK_BOAT ? 14
                            : (k == FarmGame.BK_FOUNTAIN ? 11 : 20))))))));
                    o.c = c; o.r = r;
                    o.sortY = (r + 2) * cell;
                    objs.add(o);
                }
            }
        }
        // 小镇广场装饰：路灯 + 喷泉边长椅（只在农场地图画）
        if (game.zone == FarmGame.ZONE_FARM) {
            int[][] lamps = {{13, 14}, {20, 14}, {13, 20}, {19, 20}, {15, 16}, {21, 18}};
            for (int[] lp : lamps) {
                Obj o = new Obj();
                o.type = 7; o.c = lp[0]; o.r = lp[1];
                o.sortY = (lp[1] + 0.92f) * cell;
                objs.add(o);
            }
            // 玩家在商店买来摆好的路灯（可多盏）
            for (int[] lp : game.lamps) {
                Obj o = new Obj();
                o.type = 19; o.c = lp[0]; o.r = lp[1];
                o.sortY = (lp[1] + 0.95f) * cell;
                objs.add(o);
            }
            // 玩家摆好的秋千（可多个）
            for (int[] sp : game.swings) {
                Obj o = new Obj();
                o.type = 21; o.c = sp[0]; o.r = sp[1];
                o.sortY = (sp[1] + 0.98f) * cell;
                objs.add(o);
            }
            int[][] benches = {{15, 19}, {19, 19}};
            for (int[] bp : benches) {
                Obj o = new Obj();
                o.type = 8; o.c = bp[0]; o.r = bp[1];
                o.sortY = (bp[1] + 0.92f) * cell;
                objs.add(o);
            }
        }
        Obj po = new Obj(); po.type = 5; po.sortY = (pMv.y + 0.92f) * cell; objs.add(po);
        Obj no = new Obj(); no.type = 6; no.sortY = (nMv.y + 0.92f) * cell; objs.add(no);

        java.util.Collections.sort(objs, new java.util.Comparator<Obj>() {
            @Override public int compare(Obj a, Obj b) { return Float.compare(a.sortY, b.sortY); }
        });

        float u = cell / 32f;
        for (Obj o : objs) {
            if (o.type == 0 || o.type == 1 || o.type == 2 || o.type == 9 || o.type == 10 || o.type == 11
                    || o.type == 13 || o.type == 20) {
                Bitmap b;
                if (o.type == 0) b = art.house;
                else if (o.type == 1) b = art.shop;
                else if (o.type == 2) b = art.cottage;
                else if (o.type == 9) b = art.townInn;
                else if (o.type == 10) b = art.townHouse;
                else if (o.type == 13) b = art.harborShop;
                else if (o.type == 20) b = art.flowerShop;
                else b = art.fountain;
                blit(cv, b, o.c * cell, o.r * cell - cell * 0.04f, cell * 2f, cell * 2f);
            } else if (o.type == 15) {
                // 农场大池塘西岸渡口码头：木栈桥 + 停靠的小帆船 + 蓝牌（不是店铺）
                drawFarmFerry(cv, o, now);
            } else if (o.type == 14) {
                // 回农场的小帆船：水面上轻轻上下浮动
                float bob = (float) Math.sin(now / 720.0) * cell * 0.04f;
                blit(cv, art.boat, o.c * cell, o.r * cell - cell * 0.05f + bob, cell * 2f, cell * 2f);
            } else if (o.type == 7) {
                float lw = cell * 0.50f, lh = cell * 1.05f;
                float lx = (o.c + 0.5f) * cell - lw / 2f, ly = (o.r + 1f) * cell - lh;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x33000000);
                cv.drawOval(lx - cell * 0.06f, ly + lh - cell * 0.16f, lx + lw + cell * 0.06f, ly + lh + cell * 0.04f, p);
                blit(cv, art.lamp, lx, ly, lw, lh);
            } else if (o.type == 19) {
                // 玩家摆的路灯：比小镇装饰灯略大，位置上移一点，夜里会更亮
                float lw = cell * 0.62f, lh = cell * 1.28f;
                float lx = (o.c + 0.5f) * cell - lw / 2f, ly = (o.r + 1f) * cell - lh + cell * 0.02f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x40000000);
                cv.drawOval(lx - cell * 0.10f, ly + lh - cell * 0.18f, lx + lw + cell * 0.10f, ly + lh + cell * 0.05f, p);
                blit(cv, art.lamp, lx, ly, lw, lh);
                // 灯头暖黄的小灯泡
                p.setColor(0xFFFFE08A);
                cv.drawCircle((o.c + 0.5f) * cell, ly + lh * 0.13f, Math.max(dp(2.4f), cell * 0.075f), p);
                p.setColor(0xFFFFFFFF);
                cv.drawCircle((o.c + 0.5f) * cell - cell * 0.02f, ly + lh * 0.12f, Math.max(dp(1.1f), cell * 0.032f), p);
            } else if (o.type == 8) {
                float bw = cell * 1.15f, bh = cell * 0.62f;
                blit(cv, art.bench, o.c * cell - cell * 0.05f, (o.r + 0.88f) * cell - bh, bw, bh);
            } else if (o.type == 3 || o.type == 4) {
                float sx = o.c * cell, sy = o.r * cell;
                int tk = game.treeKind[o.r][o.c];
                int tp = game.treeProgress[o.r][o.c];
                float scale = 1f;
                if (tk == FarmGame.TREE_NORMAL) {
                    scale = tp <= 0 ? 0.42f : (tp == 1 ? 0.68f : 1f);
                } else if (tk == FarmGame.TREE_FRUIT) {
                    scale = tp <= 0 ? 0.42f : (tp == 1 ? 0.66f : 0.94f);
                }
                float tw = cell * scale, th = cell * 1.5f * scale;
                float cx = (o.c + 0.5f) * cell;
                float bottom = (o.r + 1) * cell;
                float tx = cx - tw / 2f, ty = bottom - th;
                // 树影
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x33000000);
                cv.drawOval(cx - tw * 0.36f, bottom - cell * 0.22f, cx + tw * 0.36f, bottom + cell * 0.02f, p);
                blit(cv, o.type == 3 ? art.treeA : art.treeB, tx, ty, tw, th);
                // 果树：开花（粉白花簇）与结果（红苹果）阶段直接画在树冠上
                if (tk == FarmGame.TREE_FRUIT && tp >= FarmGame.TREE_STAGE_BLOOM) {
                    float ccx = cx, ccy = ty + th * 0.40f;
                    if (tp >= FarmGame.TREE_STAGE_FRUIT) {
                        float rr = Math.max(dp(1.6f), tw * 0.075f);
                        float[][] pts = {
                                {-0.20f, -0.04f}, {0.17f, 0.02f}, {-0.04f, 0.14f},
                                {0.23f, -0.15f}, {-0.25f, -0.18f}, {0.05f, -0.22f}
                        };
                        for (float[] pt : pts) {
                            float fx = ccx + pt[0] * tw, fy = ccy + pt[1] * th;
                            p.setColor(0xFF6E1B12);
                            cv.drawCircle(fx, fy, rr * 1.28f, p);
                            p.setColor(0xFFE8453C);
                            cv.drawCircle(fx, fy, rr, p);
                            p.setColor(0xFFFFC2A8);
                            cv.drawCircle(fx - rr * 0.32f, fy - rr * 0.32f, rr * 0.34f, p);
                        }
                    } else {
                        float rr = Math.max(dp(1.3f), tw * 0.055f);
                        float[][] pts = {
                                {-0.22f, -0.06f}, {-0.06f, -0.18f}, {0.12f, -0.10f}, {0.24f, 0.00f},
                                {-0.16f, 0.10f}, {0.04f, 0.06f}, {0.18f, 0.16f}, {-0.02f, -0.02f}
                        };
                        for (int i = 0; i < pts.length; i++) {
                            float fx = ccx + pts[i][0] * tw, fy = ccy + pts[i][1] * th;
                            p.setColor(0xFFFF8FB8);
                            cv.drawCircle(fx, fy, rr, p);
                            p.setColor(0xFFFFF0F6);
                            cv.drawCircle(fx - rr * 0.28f, fy - rr * 0.28f, rr * 0.45f, p);
                        }
                    }
                }
            } else if (o.type == 16) {
                // 灌木：幼苗=小苗；开花=花簇；结浆果=红浆果挂满枝头
                float cx = (o.c + 0.5f) * cell, bottom = (o.r + 1) * cell;
                int stage = game.bushProgress[o.r][o.c];
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x33000000);
                if (stage <= 0) {
                    float sw = cell * 0.52f, sh = cell * 0.68f;
                    cv.drawOval(cx - sw * 0.34f, bottom - cell * 0.15f, cx + sw * 0.34f, bottom + cell * 0.03f, p);
                    blit(cv, art.sprout, cx - sw / 2f, bottom - sh - cell * 0.03f, sw, sh);
                } else {
                    float bw = cell * 0.94f, bh = bw * 26f / 32f;
                    float bx = cx - bw / 2f, by = bottom - cell * 0.07f - bh;
                    cv.drawOval(cx - bw * 0.36f, bottom - cell * 0.17f, cx + bw * 0.36f, bottom + cell * 0.02f, p);
                    blit(cv, art.bush, bx, by, bw, bh);
                    float ccx = cx, ccy = by + bh * 0.55f;
                    if (stage >= FarmGame.BUSH_STAGE_FRUIT) {
                        float rr = Math.max(dp(1.5f), bw * 0.068f);
                        float[][] pts = {
                                {-0.24f, -0.10f}, {0.02f, -0.18f}, {0.25f, -0.05f},
                                {-0.12f, 0.08f}, {0.14f, 0.12f}, {0.31f, 0.10f}
                        };
                        for (float[] pt : pts) {
                            float fx = ccx + pt[0] * bw, fy = ccy + pt[1] * bh;
                            p.setColor(0xFF6E1B12);
                            cv.drawCircle(fx, fy, rr * 1.28f, p);
                            p.setColor(0xFFD6335A);
                            cv.drawCircle(fx, fy, rr, p);
                            p.setColor(0xFFFFB6C4);
                            cv.drawCircle(fx - rr * 0.30f, fy - rr * 0.30f, rr * 0.34f, p);
                        }
                    } else {
                        float rr = Math.max(dp(1.3f), bw * 0.050f);
                        float[][] pts = {
                                {-0.24f, -0.10f}, {-0.04f, -0.20f}, {0.18f, -0.10f},
                                {0.30f, 0.02f}, {-0.12f, 0.06f}, {0.08f, 0.08f}
                        };
                        for (int i = 0; i < pts.length; i++) {
                            float fx = ccx + pts[i][0] * bw, fy = ccy + pts[i][1] * bh;
                            p.setColor(i % 2 == 0 ? 0xFFFFFFFF : 0xFFFFE27A);
                            cv.drawCircle(fx, fy, rr, p);
                            p.setColor(0xFFFF9EC2);
                            cv.drawCircle(fx, fy, rr * 0.45f, p);
                        }
                    }
                }
            } else if (o.type == 17) {
                // 灶台：石头灶身 + 铁锅 + 小火苗（有菜在锅里时火苗更旺）
                float cx = (o.c + 0.5f) * cell, bottom = (o.r + 1) * cell;
                float sw = cell * 0.80f, sh = sw * 48f / 32f;
                float sx = cx - sw / 2f, sy = bottom - sh + cell * 0.04f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x33000000);
                cv.drawOval(cx - sw * 0.42f, bottom - cell * 0.14f, cx + sw * 0.42f, bottom + cell * 0.04f, p);
                blit(cv, art.stove, sx, sy, sw, sh);
                // 锅口飘起的小蒸汽/火苗点
                float flick = (now / 240) % 3;
                p.setColor(0xCCFFB347);
                cv.drawCircle(sx + sw * 0.34f, sy + sh * 0.52f - flick * u * 0.8f, 1.8f * u, p);
                p.setColor(0xCCFF7043);
                cv.drawCircle(sx + sw * 0.34f, sy + sh * 0.58f, 1.3f * u, p);
                p.setColor(0x99FFFFFF);
                cv.drawCircle(sx + sw * 0.62f, sy + sh * 0.20f - flick * u, 1.4f * u, p);
            } else if (o.type == 21) {
                // 摆好的秋千：木架固定不动，只让绳索+座板+坐在上面的人绕顶梁左右摆（不再整块乱歪）
                float cx = (o.c + 0.5f) * cell, bottom = (o.r + 1f) * cell;
                float sw = cell * 1.34f, sh = sw;
                float tx = cx - sw / 2f, ty = bottom - sh + cell * 0.02f;
                boolean here = swingActive(now) && swingC == o.c && swingR == o.r;
                float deg;
                if (here) deg = (float) Math.sin((now - swingStart) / 1000f * 3.2f) * 18f;
                else deg = (float) Math.sin(now / 900.0 + o.c * 1.7 + o.r) * 1.8f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x33000000);
                cv.drawOval(cx - cell * 0.54f, bottom - cell * 0.18f, cx + cell * 0.54f, bottom + cell * 0.04f, p);
                // 1) 固定的 A 字木架和顶梁
                blit(cv, art.swingFrame, tx, ty, sw, sh);
                // 2) 绳索、座板和坐着的人一起绕顶梁中心摆动
                float pivotX = cx, pivotY = ty + sh * (12f / 64f);
                cv.save();
                cv.rotate(deg, pivotX, pivotY);
                blit(cv, art.swingSeat, tx, ty, sw, sh);
                if (here) {
                    float seatY = ty + sh * 0.70f;
                    float rw = cell * 0.52f;
                    Bitmap pb = art.role[0][PixelArt.DIR_DOWN][0];
                    Bitmap nb = art.role[1][PixelArt.DIR_DOWN][0];
                    if (swingTogether) {
                        blit(cv, pb, cx - cell * 0.21f - rw / 2f, seatY - rw * 0.80f, rw, rw);
                        blit(cv, nb, cx + cell * 0.21f - rw / 2f, seatY - rw * 0.80f, rw, rw);
                    } else {
                        blit(cv, pb, cx - rw / 2f, seatY - rw * 0.80f, rw, rw);
                    }
                }
                cv.restore();
            } else {
                boolean isPlayer = o.type == 5;
                if (swingActive(now) && ((isPlayer && swingActivePlayer) || (!isPlayer && swingTogether))) continue;
                Mover m = isPlayer ? pMv : nMv;
                int frame = 0;
                boolean acting = (actActor == (isPlayer ? 0 : 1)) && now < actUntil;
                if (m.moving) frame = ((int) (m.walkT * 9f)) % 2 == 0 ? 1 : 2;
                else if (acting) frame = ((int) ((now - actStart) / 100f) % 2 == 0) ? 1 : 2;
                float x = m.x * cell, y = m.y * cell;
                // 影子
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x40000000);
                cv.drawOval(x + cell * 0.2f, y + cell * 0.8f, x + cell * 0.8f, y + cell * 0.98f, p);
                float bob = (m.moving && frame == 2) ? -u : 0f;
                blit(cv, art.role[isPlayer ? 0 : 1][m.dir][frame], x, y + bob, cell, cell);
            }
        }
    }

    // ---------- 世界里的特效：钓鱼浮标、干活工具、昼夜灯光（世界坐标） ----------

    private void drawWorldFx(Canvas cv, long now) {
        float u = cell / 32f;
        p.setStyle(Paint.Style.FILL);
        // 小镇喷泉：顶部循环溅起的小水珠（只在农场地图）
        if (game.zone == FarmGame.ZONE_FARM
                && camX <= 20 && camX + VIEW_TILES >= 16 && camY <= 20 && camY + VIEW_TILES >= 16) {
            float ftx = 18.0f * cell, fty = 17.24f * cell;
            for (int i = 0; i < 7; i++) {
                float ph = ((now / 1100f) + i / 7f) % 1f;
                float spread = (i - 3f) * 0.16f;
                float dx = ftx + spread * cell * (0.35f + ph);
                float dy = fty - cell * 0.36f * (float) Math.sin(ph * Math.PI) + cell * 0.10f * ph;
                int a = (int) (215 * (1f - ph * 0.75f));
                p.setColor((a << 24) | 0xD6F0FF);
                float sz = Math.max(dp(1.6f), u * 2.4f);
                cv.drawRect(dx - sz / 2, dy - sz / 2, dx + sz / 2, dy + sz / 2, p);
            }
        }
        // 自动浇水机：两侧喷出的小水雾
        if (game.zone == FarmGame.ZONE_FARM && game.hasSprinkler) {
            float spx = 5.5f * cell, spy = 4.30f * cell;
            for (int i = 0; i < 6; i++) {
                float ph = ((now / 950f) + i * 0.17f) % 1f;
                float side = (i % 2 == 0) ? -1f : 1f;
                float dx = spx + side * cell * (0.16f + 0.42f * ph);
                float dy = spy - cell * 0.34f * (float) Math.sin(ph * Math.PI) + cell * 0.08f * ph;
                int a = (int) (210 * (1f - ph * 0.8f));
                p.setColor((a << 24) | 0x8FD0F5);
                float sz = Math.max(dp(1.4f), u * 2.0f);
                cv.drawRect(dx - sz / 2, dy - sz / 2, dx + sz / 2, dy + sz / 2, p);
            }
        }
        // 钓鱼
        if (game.fishState != FarmGame.FISHING_IDLE) {
            float bx = (fishFxC + 0.5f) * cell, by = (fishFxR + 0.5f) * cell;
            // 涟漪
            float t = (now % 900) / 900f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(dp(1f), u * 0.9f));
            p.setColor((int) (0x88 * (1 - t)) << 24 | 0xDFF4FF);
            cv.drawOval(bx - cell * (0.16f + 0.38f * t), by - cell * (0.10f + 0.24f * t), bx + cell * (0.16f + 0.38f * t), by + cell * (0.10f + 0.24f * t), p);
            p.setStyle(Paint.Style.FILL);
            // 鱼线：从离池塘最近的钓鱼者头顶连到浮标
            Mover fisher;
            if (game.nearWater(Math.round(pMv.x), Math.round(pMv.y))) fisher = pMv;
            else if (game.nearWater(Math.round(nMv.x), Math.round(nMv.y))) fisher = nMv;
            else fisher = Math.abs(pMv.x - fishFxC) + Math.abs(pMv.y - fishFxR)
                    <= Math.abs(nMv.x - fishFxC) + Math.abs(nMv.y - fishFxR) ? pMv : nMv;
            float hx = (fisher.x + 0.5f) * cell, hy = (fisher.y + 0.32f) * cell;
            p.setColor(0xCCF2F6FA);
            p.setStrokeWidth(Math.max(dp(0.8f), u * 0.45f));
            cv.drawLine(hx, hy, bx, by - cell * 0.05f, p);
            p.setStyle(Paint.Style.FILL);
            // 浮标
            float bobY;
            if (game.fishState == FarmGame.FISHING_CAST) {
                bobY = (float) Math.sin(now / 260.0) * dp(2f);
            } else {
                bobY = cell * 0.07f + (float) Math.sin(now / 40.0) * dp(1.2f);
            }
            float bw = cell * 0.34f, bh = cell * 0.44f;
            blit(cv, art.bobber, bx - bw / 2f, by - bh + dp(4f) + bobY, bw, bh);
            if (game.fishState == FarmGame.FISHING_BITE) {
                // 感叹号气泡
                float cx = bx, cy = by - cell * 0.78f + (float) Math.sin(now / 90.0) * dp(2f);
                float rw = dp(19), rh = dp(25);
                p.setColor(0xFF3A2417);
                cv.drawRoundRect(cx - rw / 2 - dp(1.6f), cy - rh / 2 - dp(1.6f), cx + rw / 2 + dp(1.6f), cy + rh / 2 + dp(1.6f), dp(7), dp(7), p);
                p.setColor(0xFFFFF6D8);
                cv.drawRoundRect(cx - rw / 2, cy - rh / 2, cx + rw / 2, cy + rh / 2, dp(6), dp(6), p);
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setStyle(Paint.Style.FILL);
                tp.setColor(0xFFE8453C);
                tp.setTextSize(sp(17));
                tp.clearShadowLayer();
                cv.drawText("!", cx, cy + sp(6.2f), tp);
            }
        }

        // 干活工具挥动（在角色和作物之上）
        if (now < actUntil && actActor >= 0) {
            Mover m = actActor == 0 ? pMv : nMv;
            float prog = Math.min(1f, (now - actStart) / 430f);
            float sx = (m.x + 0.5f) * cell, sy = (m.y + 0.3f) * cell;
            float tx = (actC + 0.5f) * cell, ty = (actR + 0.42f) * cell;
            float px = sx + (tx - sx) * prog;
            float py = sy + (ty - sy) * prog - (float) Math.sin(prog * Math.PI) * cell * 0.32f;
            Bitmap tool;
            if (actKind == ACT_TILL) tool = art.icoHoe;
            else if (actKind == ACT_WATER) tool = art.icoCan;
            else if (actKind == ACT_PLANT) tool = art.icoSeedBag;
            else if (actKind == ACT_HARVEST) tool = art.icoBasket;
            else if (actKind == ACT_FISH) tool = art.icoRod;
            else if (actKind == ACT_CHOP) tool = art.icoAxe;
            else if (actKind == ACT_PLANT_TREE) tool = art.sprout;
            else tool = art.icoRod;
            float ts = cell * 0.48f;
            blit(cv, tool, px - ts / 2, py - ts / 2, ts, ts);
        }

        // 粒子
        p.setStyle(Paint.Style.FILL);
        for (Part q : parts) {
            float k = (now - q.born) / (float) q.life;
            int alpha = (int) (255 * Math.max(0f, 1f - k * k));
            p.setColor((alpha << 24) | (q.color & 0xFFFFFF));
            float s = u * q.size;
            cv.drawRect(q.x * cell - s / 2, q.y * cell - s / 2, q.x * cell + s / 2, q.y * cell + s / 2, p);
        }
    }

    // ---------- 昼夜光线与天气：随游戏时钟流动的阳光/暖橙/夜晚变黑，雨丝和潮湿 ----------

    private static float frac01(float v) {
        return v - (float) Math.floor(v);
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int mixRgb(int c1, int c2, float t) {
        t = clamp01(t);
        int r = (int) (((c1 >> 16) & 0xFF) * (1f - t) + ((c2 >> 16) & 0xFF) * t);
        int g = (int) (((c1 >> 8) & 0xFF) * (1f - t) + ((c2 >> 8) & 0xFF) * t);
        int b = (int) ((c1 & 0xFF) * (1f - t) + (c2 & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    private static float hash2(int c, int r, int salt) {
        float v = (float) (Math.sin(c * 12.9898 + r * 78.233 + salt * 37.719) * 43758.5453);
        return frac01(v);
    }

    /** 黄昏暖黄程度 0..1（午后转暖，17:30–18:00 最黄，入夜褪去）。 */
    private float duskWarmK() {
        if (game == null || game.rain) return 0f;
        return clamp01((game.sunlightWarmth() - 0.16f) / 0.80f);
    }

    /** 正午晴光强度 0..1：12:15 前后最亮；清晨让位给鱼肚白，黄昏让位给金黄。 */
    private float noonLightK() {
        if (game == null || game.rain) return 0f;
        float sun = game.sunlightStrength();
        if (sun <= 0.02f) return 0f;
        float dawn = game.dawnPale();
        float warm = duskWarmK();
        float mid = Math.max(0f, 1f - Math.abs(game.clockMin - 735f) / 210f);
        return clamp01(sun * (1f - dawn) * Math.max(0f, 1f - warm * 1.5f) * (0.68f + 0.32f * mid));
    }

    /** 当前时段落在地面/水面/树冠上的光该用什么颜色（RGB）：清晨冷白、正午亮白微黄、黄昏金黄。 */
    private int phaseLightRgb() {
        float ww = duskWarmK();
        float wd = (game == null || game.rain) ? 0f : game.dawnPale() * (1f - ww);
        float wn = noonLightK();
        float sum = wd + ww + wn;
        if (sum <= 0.001f) return 0xF3C86A;
        int r = (int) ((0xE6 * wd + 0xFF * ww + 0xFF * wn) / sum);
        int g = (int) ((0xF1 * wd + 0xC2 * ww + 0xF5 * wn) / sum);
        int b = (int) ((0xF5 * wd + 0x46 * ww + 0xBE * wn) / sum);
        return (r << 16) | (g << 8) | b;
    }

    /** 三层同心椭圆叠出柔和的圆斑（比 RadialGradient 省分配，用来画地面光斑/影子/薄雾）。 */
    private void softOval(Canvas cv, float cx, float cy, float rx, float ry, int rgb, int alpha) {
        if (alpha <= 0 || rx <= 0f || ry <= 0f) return;
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        int a1 = Math.min(255, alpha * 26 / 100);
        int a2 = Math.min(255, alpha * 34 / 100);
        int a3 = Math.min(255, alpha * 40 / 100);
        p.setColor((a1 << 24) | rgb);
        cv.drawOval(cx - rx * 1.35f, cy - ry * 1.35f, cx + rx * 1.35f, cy + ry * 1.35f, p);
        p.setColor((a2 << 24) | rgb);
        cv.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, p);
        p.setColor((a3 << 24) | rgb);
        cv.drawOval(cx - rx * 0.62f, cy - ry * 0.62f, cx + rx * 0.62f, cy + ry * 0.62f, p);
    }

    /**
     * 贴着地图的光：世界坐标里的斑驳日晒光斑、水面波光、清晨薄雾——不是贴在屏幕上的光条。
     * 画在地图/实体下面，跟着镜头滚动和地图格子走。
     */
    private void drawGroundLight(Canvas cv, long now) {
        if (game == null || game.rain) return;
        float ww = duskWarmK();
        float wd = game.dawnPale() * (1f - ww);
        float wn = noonLightK();
        float lit = clamp01(wd + ww + wn);
        if (lit <= 0.03f) return;
        int rgb = phaseLightRgb();
        float u = cell / 32f;
        int c0 = Math.max(0, (int) Math.floor(camX) - 1), c1 = Math.min(FarmGame.W - 1, (int) Math.ceil(camX + VIEW_TILES) + 1);
        int r0 = Math.max(0, (int) Math.floor(camY) - 1), r1 = Math.min(FarmGame.H - 1, (int) Math.ceil(camY + VIEW_TILES) + 1);

        // 1) 清晨鱼肚白：贴着水塘/草地/低洼处缓缓飘的薄雾（固定在世界坐标里）
        if (wd > 0.05f) {
            int mistA = (int) (22 + 18 * wd);
            for (int i = 0; i < 8; i++) {
                float bx = (0.7f + i * 2.9f + (float) Math.sin(now / 7300.0 + i * 1.37) * 0.45f) * cell;
                float by = (1.8f + ((i * 5) % 19) * 1.08f + (float) Math.cos(now / 6100.0 + i * 0.8) * 0.22f) * cell;
                if (bx + cell * 4f < camX * cell || bx - cell * 4f > (camX + VIEW_TILES) * cell
                        || by + cell * 1.5f < camY * cell || by - cell * 1.5f > (camY + VIEW_TILES) * cell) continue;
                float rx = cell * (2.5f + (i % 3) * 0.55f), ry = cell * (0.62f + (i % 2) * 0.18f);
                softOval(cv, bx, by, rx, ry, 0xF2F7F8, mistA);
            }
        }

        // 2) 草地/广场/土路上的斑驳日晒光斑：位置由地图格子哈希决定
        int patchBase = (int) (wd * 58f + wn * 72f + ww * 84f);
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (game.base[r][c] != FarmGame.GRASS) continue;
                float h = hash2(c, r, 1);
                if (h > 0.44f) continue;
                float h2 = hash2(c, r, 2), h3 = hash2(c, r, 3), h4 = hash2(c, r, 4);
                float cx = (c + 0.18f + 0.64f * h2) * cell;
                float cy = (r + 0.18f + 0.64f * h3) * cell;
                float sway = (float) Math.sin(now / 1900.0 + h * 6.28f + c * 0.7f + r * 0.4f) * u * 1.1f;
                float rad = cell * (0.25f + 0.22f * h4);
                softOval(cv, cx + sway, cy, rad * 1.25f, rad * 0.78f, rgb, patchBase);
                if (h3 > 0.42f) {
                    softOval(cv, cx + rad * 0.62f - sway * 0.5f, cy + rad * 0.24f, rad * 0.62f, rad * 0.44f, rgb, (int) (patchBase * 0.78f));
                }
            }
        }

        // 3) 水面波光：正午最亮、清晨淡银白、黄昏金橙；每片水格有固定位置，波光慢慢闪动
        int glintR = Math.min(255, ((rgb >> 16) & 0xFF) + 28);
        int glintG = Math.min(255, ((rgb >> 8) & 0xFF) + 28);
        int glintB = Math.min(255, (rgb & 0xFF) + 24);
        int glintRgb = (glintR << 16) | (glintG << 8) | glintB;
        float glintBase = (wd * 100f + wn * 150f + ww * 164f) * (0.45f + 0.55f * lit);
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (game.base[r][c] != FarmGame.WATER) continue;
                float h = hash2(c, r, 11);
                if (h > 0.58f) continue;
                float h2 = hash2(c, r, 12), h3 = hash2(c, r, 13), h4 = hash2(c, r, 14);
                float tw = 0.5f + 0.5f * (float) Math.sin(now / 620.0 + h * 31.0 + c * 0.9f - r * 0.6f);
                tw = 0.25f + 0.75f * tw * tw;
                int ga = (int) (glintBase * (0.35f + 0.65f * tw));
                if (ga <= 2) continue;
                float slide = (float) Math.sin(now / 1700.0 + h3 * 6.28f) * cell * 0.05f;
                float gx = (c + 0.22f + 0.56f * h2) * cell + slide;
                float gy = (r + 0.25f + 0.5f * h3) * cell;
                p.setStyle(Paint.Style.FILL);
                p.setShader(null);
                p.setColor((Math.min(255, ga) << 24) | glintRgb);
                float gw = cell * (0.09f + 0.13f * h4) * (0.72f + 0.5f * tw);
                float gh = Math.max(dp(1.2f), u * (1.5f + 0.6f * h2));
                cv.drawRoundRect(gx - gw, gy - gh, gx + gw, gy + gh, gh, gh, p);
                if (h4 > 0.34f) {
                    float gxi = (c + 0.25f + 0.5f * h4) * cell - slide * 0.6f;
                    float gyi = gy + cell * 0.28f;
                    float gw2 = gw * 0.55f;
                    cv.drawRoundRect(gxi - gw2, gyi - gh * 0.8f, gxi + gw2, gyi + gh * 0.8f, gh, gh, p);
                }
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    /**
     * 地上的影子：太阳从东（右）升、从西（左）落，清晨/黄昏影子长，正午影子短；
     * 房屋、树、灌木、灶台和两个角色都在地面上投出对应的斜影。
     */
    private void drawGroundShadows(Canvas cv, long now) {
        if (game == null || game.rain) return;
        float sun = game.sunlightStrength();
        if (sun <= 0.02f) return;
        float prog = clamp01((game.clockMin - 360f) / 720f); // 06:00–18:00
        float elev = (float) Math.sin(prog * Math.PI);
        float dirX = Math.max(-1f, Math.min(1f, (game.clockMin - 720f) / 360f)); // 早上 -1（影子向左），傍晚 +1（向右）
        float len = 0.18f + 0.98f * (1f - elev);
        float shDx = dirX * len * cell;
        float shDy = (0.07f + 0.52f * (1f - elev)) * cell;

        float ww = duskWarmK();
        float wd = game.dawnPale() * (1f - ww);
        float wn = noonLightK();
        int sRgb;
        if (ww >= wd && ww >= wn) sRgb = 0x2B1F19;        // 黄昏：暖棕影
        else if (wd > 0.22f && wd >= wn) sRgb = 0x1E2838; // 清晨：偏冷蓝灰的鱼肚白长影
        else sRgb = 0x16251C;                             // 正午：短而实的绿荫
        int baseA = (int) (wd * 64f + wn * 56f + ww * 72f);
        if (baseA < 6) return;

        int c0 = Math.max(0, (int) Math.floor(camX) - 1), c1 = Math.min(FarmGame.W - 1, (int) Math.ceil(camX + VIEW_TILES) + 1);
        int r0 = Math.max(0, (int) Math.floor(camY) - 1), r1 = Math.min(FarmGame.H - 1, (int) Math.ceil(camY + VIEW_TILES) + 1);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);

        // 1) 房屋：从墙脚向背光一侧倒出大片影子
        float ox = shDx * 0.88f, oy = shDy * 0.88f;
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (game.base[r][c] != FarmGame.BLOCK) continue;
                char k = game.blockKind[r][c];
                boolean building = k == FarmGame.BK_HOUSE || k == FarmGame.BK_SHOP || k == FarmGame.BK_COTTAGE
                        || k == FarmGame.BK_INN || k == FarmGame.BK_TOWNHOUSE || k == FarmGame.BK_FISHSHOP
                        || k == FarmGame.BK_FLOWERSHOP;
                if (!building) continue;
                boolean topLeft = (r == 0 || game.blockKind[r - 1][c] != k)
                        && (c == 0 || game.blockKind[r][c - 1] != k);
                if (!topLeft) continue;
                float x = c * cell, y = r * cell;
                float l = x + cell * 0.16f + ox, t = y + cell * 0.92f + oy;
                float rr = x + cell * 1.84f + ox, b = y + cell * 1.96f + oy;
                int ba = Math.min(255, (int) (baseA * 1.05f));
                p.setColor(((ba * 28 / 100) << 24) | sRgb);
                cv.drawRoundRect(l - cell * 0.10f, t - cell * 0.08f, rr + cell * 0.10f, b + cell * 0.08f, cell * 0.26f, cell * 0.26f, p);
                p.setColor(((ba * 34 / 100) << 24) | sRgb);
                cv.drawRoundRect(l, t, rr, b, cell * 0.22f, cell * 0.22f, p);
                p.setColor(((ba * 38 / 100) << 24) | sRgb);
                cv.drawRoundRect(l + cell * 0.13f, t + cell * 0.06f, rr - cell * 0.13f, b - cell * 0.06f, cell * 0.20f, cell * 0.20f, p);
            }
        }

        // 2) 树、灌木、灶台的影子
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (game.base[r][c] != FarmGame.BLOCK) continue;
                char k = game.blockKind[r][c];
                float cx = (c + 0.5f) * cell, bottom = (r + 1) * cell;
                if (k == FarmGame.BK_TREE) {
                    int tk = game.treeKind[r][c], tp = game.treeProgress[r][c];
                    float scale = 1f;
                    if (tk == FarmGame.TREE_NORMAL) scale = tp <= 0 ? 0.42f : (tp == 1 ? 0.68f : 1f);
                    else if (tk == FarmGame.TREE_FRUIT) scale = tp <= 0 ? 0.42f : (tp == 1 ? 0.66f : 0.94f);
                    float tw = cell * scale;
                    float tx = cx + shDx * 0.68f, ty = bottom - cell * 0.16f + shDy * 0.72f;
                    float rx = tw * 0.30f + Math.abs(shDx) * 0.46f + cell * 0.03f;
                    float ry = Math.max(cell * 0.06f, cell * 0.085f + shDy * 0.16f);
                    softOval(cv, tx, ty, rx, ry, sRgb, baseA);
                } else if (k == FarmGame.BK_BUSH) {
                    if (game.bushProgress[r][c] <= 0) continue;
                    softOval(cv, cx + shDx * 0.48f, bottom - cell * 0.12f + shDy * 0.50f,
                            cell * 0.26f + Math.abs(shDx) * 0.26f, cell * 0.075f + shDy * 0.10f, sRgb, (int) (baseA * 0.8f));
                } else if (k == FarmGame.BK_STOVE) {
                    softOval(cv, cx + shDx * 0.45f, bottom - cell * 0.10f + shDy * 0.45f,
                            cell * 0.28f + Math.abs(shDx) * 0.22f, cell * 0.075f + shDy * 0.09f, sRgb, (int) (baseA * 0.8f));
                } else if (k == FarmGame.BK_SWING) {
                    softOval(cv, cx + shDx * 0.50f, bottom - cell * 0.12f + shDy * 0.50f,
                            cell * 0.38f + Math.abs(shDx) * 0.30f, cell * 0.08f + shDy * 0.11f, sRgb, (int) (baseA * 0.8f));
                }
            }
        }

        // 3) 两个角色也在地面拖出一点斜影（荡秋千时坐在秋千上的人不在地面，另一个人的影子照常）
        if (!swingActive(now)) {
            drawActorDirectionalShadow(cv, pMv, shDx, shDy, sRgb, baseA);
        }
        if (!(swingActive(now) && swingTogether)) drawActorDirectionalShadow(cv, nMv, shDx, shDy, sRgb, baseA);
        p.setStyle(Paint.Style.FILL);
    }

    private void drawActorDirectionalShadow(Canvas cv, Mover m, float shDx, float shDy, int rgb, int alpha) {
        float cx = (m.x + 0.5f) * cell + shDx * 0.58f;
        float cy = (m.y + 0.9f) * cell + shDy * 0.58f;
        float rx = cell * 0.24f + Math.abs(shDx) * 0.36f;
        float ry = cell * 0.065f + shDy * 0.12f;
        softOval(cv, cx, cy, rx, ry, rgb, (int) (alpha * 0.85f));
    }

    /**
     * 环境光：清晨整张地图泛冷白「鱼肚白」，正午最亮，黄昏整张地图转金黄；
     * 光照色带固定在世界坐标上（东→西渐变），并给每棵树的树冠加上受光面高光。
     * 不画任何横跨屏幕的“光束”或漂浮光点——那些应该在地图场景里（drawGroundLight/drawGroundShadows）。
     */
    private void drawAmbientLight(Canvas cv, long now) {
        float x0 = camX * cell - 2, y0 = camY * cell - 2;
        float s = VIEW_TILES * cell + 4;
        float mapW = FarmGame.W * cell;
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
        if (game.rain) {
            // 阴雨天：压一层冷灰蓝，让雨丝更明显
            p.setColor(0x2E3C526C);
            cv.drawRect(x0, y0, x0 + s, y0 + s, p);
            return;
        }
        float dawn = game.dawnPale();
        float warm = duskWarmK();
        float noon = noonLightK();

        // 1) 正午：整张地图提亮（一天里最亮的时段）
        if (noon > 0.01f) {
            int a = Math.min(255, (int) (40f * noon));
            p.setColor((a << 24) | 0xFFFBE6);
            cv.drawRect(x0, y0, x0 + s, y0 + s, p);
        }
        // 2) 清晨鱼肚白：西侧微暖淡白 → 东侧（日出方向）偏冷的淡蓝白，色带锚定在整张世界地图上
        if (dawn > 0.01f) {
            int a = Math.min(255, (int) (86f * dawn));
            int ae = Math.min(255, (int) (a * 1.04f));
            int cWest = (a << 24) | 0xF4ECE6;
            int cMid = ((int) (a * 0.96f) << 24) | 0xE3EEF2;
            int cEast = (ae << 24) | 0xC6DCEB;
            p.setShader(new LinearGradient(0f, 0f, mapW, 0f,
                    new int[]{cWest, cMid, cEast}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(x0, y0, x0 + s, y0 + s, p);
            p.setShader(null);
        }
        // 3) 黄昏光线变黄：西侧（落日方向）更浓的暖黄 → 东侧略浅的金黄
        if (warm > 0.01f) {
            int a = Math.min(255, (int) (92f * warm));
            int cWest = (a << 24) | 0xFFA626;
            int cMid = ((int) (a * 0.92f) << 24) | 0xFFBE3E;
            int cEast = ((int) (a * 0.84f) << 24) | 0xFFD060;
            p.setShader(new LinearGradient(0f, 0f, mapW, 0f,
                    new int[]{cWest, cMid, cEast}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(x0, y0, x0 + s, y0 + s, p);
            p.setShader(null);
        }
        // 4) 树冠受光面：跟着每棵树，早上偏右、傍晚偏左，颜色/强度随时段变化
        float ww = warm;
        float wd = dawn * (1f - ww);
        float wn = noon;
        if (wd + ww + wn > 0.05f && game.sunlightStrength() > 0.12f) {
            int lr = phaseLightRgb();
            int hiRgb = (Math.min(255, ((lr >> 16) & 0xFF) + 16) << 16)
                    | (Math.min(255, ((lr >> 8) & 0xFF) + 14) << 8)
                    | Math.min(255, (lr & 0xFF) + 12);
            int hiA = (int) (wd * 46f + wn * 54f + ww * 66f);
            float sunX = -Math.max(-1f, Math.min(1f, (game.clockMin - 720f) / 360f));
            float u = cell / 32f;
            int c0 = Math.max(0, (int) Math.floor(camX) - 1), c1 = Math.min(FarmGame.W - 1, (int) Math.ceil(camX + VIEW_TILES) + 1);
            int r0 = Math.max(0, (int) Math.floor(camY) - 1), r1 = Math.min(FarmGame.H - 1, (int) Math.ceil(camY + VIEW_TILES) + 1);
            for (int r = r0; r <= r1; r++) {
                for (int c = c0; c <= c1; c++) {
                    if (game.base[r][c] != FarmGame.BLOCK || game.blockKind[r][c] != FarmGame.BK_TREE) continue;
                    int tk = game.treeKind[r][c], tp = game.treeProgress[r][c];
                    float scale = 1f;
                    if (tk == FarmGame.TREE_NORMAL) scale = tp <= 0 ? 0.42f : (tp == 1 ? 0.68f : 1f);
                    else if (tk == FarmGame.TREE_FRUIT) scale = tp <= 0 ? 0.42f : (tp == 1 ? 0.66f : 0.94f);
                    float tw = cell * scale, th = cell * 1.5f * scale;
                    float bottom = (r + 1) * cell, top = bottom - th;
                    float sway = (float) Math.sin(now / 1600.0 + c * 0.9f + r * 0.6f) * u * 0.8f;
                    softOval(cv, (c + 0.5f) * cell + sunX * tw * 0.16f + sway, top + th * 0.36f,
                            tw * 0.20f, tw * 0.12f, hiRgb, hiA);
                }
            }
        }
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    /** 雨天：斜斜的雨丝 + 地面上不断扩散的小水花/涟漪（户外才画；屋里窗外另有雨景，不会淋湿）。 */
    private void drawWeather(Canvas cv, long now) {
        if (!game.rain) return;
        float x0 = camX * cell, y0 = camY * cell, s = VIEW_TILES * cell;
        // 雨丝
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(dp(1.0f), cell * 0.034f));
        p.setColor(0x9ACBE9FF);
        long t = now;
        for (int i = 0; i < 120; i++) {
            float seed = frac01((float) Math.sin(i * 12.9898f) * 43758.5453f);
            float speed = cell * (8.5f + (i % 5) * 1.7f);
            float fall = (t / 1000f * speed + seed * s * 1.4f) % (s * 1.2f);
            float baseX = x0 + frac01(i * 0.61803f + seed * 0.37f) * s * 1.15f - s * 0.05f;
            float y = y0 - s * 0.15f + fall;
            float len = cell * (0.50f + (i % 3) * 0.19f);
            float x = baseX - fall * 0.24f;
            cv.drawLine(x, y, x - len * 0.24f, y + len, p);
        }
        // 地面小水花 / 涟漪
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(dp(0.9f), cell * 0.028f));
        for (int i = 0; i < 16; i++) {
            float seed = frac01((float) Math.sin((i + 41) * 7.233f) * 12731.17f);
            float period = 620f + (i % 4) * 190f;
            float ph = ((now % (long) period) / period + seed) % 1f;
            float wx = x0 + frac01(seed * 5.7f + i * 0.213f) * s;
            float wy = y0 + frac01(seed * 3.1f + i * 0.371f) * s;
            int a = (int) (150 * (1f - ph) * (1f - ph));
            p.setColor((a << 24) | 0xCFEDFF);
            float rw = cell * (0.10f + 0.32f * ph), rh = rw * 0.42f;
            cv.drawOval(wx - rw, wy - rh, wx + rw, wy + rh, p);
            if (ph < 0.35f) {
                p.setColor((a << 24) | 0xE8F7FF);
                float sh = cell * 0.32f * (ph / 0.35f);
                cv.drawLine(wx, wy - sh, wx, wy - sh * 1.5f, p);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    private void drawNight(Canvas cv, long now) {
        float dk = game.nightDarkness();
        if (dk <= 0.01f) return;
        float x0 = camX * cell - 2, y0 = camY * cell - 2;
        float s = VIEW_TILES * cell + 4;
        p.setStyle(Paint.Style.FILL);
        // 夜晚明显变黑（最多约 84% 深的夜蓝），灯光和路灯会更突出
        p.setColor(((int) (dk * 255f)) << 24 | 0x080F28);
        cv.drawRect(x0, y0, x0 + s, y0 + s, p);

        float k = Math.min(1f, dk / 0.35f);
        if (game.zone == FarmGame.ZONE_HARBOR) {
            drawLight(cv, 9.0f * cell, 15.7f * cell, cell * 4.0f, k * 1.05f);   // 港口渔具店灯
            drawLight(cv, 11.5f * cell, 16.5f * cell, cell * 2.5f, k * 0.6f);  // 栈道灯
            drawLight(cv, 7.0f * cell, 19.6f * cell, cell * 2.7f, k * 0.75f);   // 小船灯
            drawLight(cv, (pMv.x + 0.5f) * cell, (pMv.y + 0.45f) * cell, cell * 3.6f, k);
            drawLight(cv, (nMv.x + 0.5f) * cell, (nMv.y + 0.45f) * cell, cell * 2.8f, k * 0.9f);
            return;
        }
        drawLight(cv, 2.0f * cell, 1.5f * cell, cell * 3.4f, k * 0.95f);        // 农舍窗灯
        drawLight(cv, 4.0f * cell, 1.5f * cell, cell * 3.2f, k * 0.95f);        // 她的小屋灯
        drawLight(cv, 15.0f * cell, 14.6f * cell, cell * 3.0f, k * 0.85f);      // 小镇旅馆灯
        drawLight(cv, 19.0f * cell, 14.6f * cell, cell * 3.0f, k * 0.9f);       // 小镇商店灯
        drawLight(cv, 22.0f * cell, 14.6f * cell, cell * 2.8f, k * 0.85f);      // 小镇民居灯
        drawLight(cv, 18.0f * cell, 17.7f * cell, cell * 2.8f, k * 0.65f);      // 广场喷泉
        drawLight(cv, 16.0f * cell, 3.2f * cell, cell * 2.8f, k * 0.85f);       // 池塘渡口码头灯
        drawLight(cv, 13.5f * cell, 14.5f * cell, cell * 2.2f, k * 0.75f);      // 广场路灯
        drawLight(cv, 20.5f * cell, 14.5f * cell, cell * 2.2f, k * 0.75f);
        drawLight(cv, 13.5f * cell, 20.5f * cell, cell * 2.2f, k * 0.75f);
        drawLight(cv, 19.5f * cell, 20.5f * cell, cell * 2.2f, k * 0.75f);
        // 玩家买来摆好的路灯：每盏照亮周围一大片（半径约 5 格），灯头加一团暖芯
        for (int[] lp : game.lamps) {
            float lx = (lp[0] + 0.5f) * cell, ly = (lp[1] + 0.5f) * cell;
            drawLight(cv, lx, ly, cell * 5.2f, k * 1.15f);
            p.setStyle(Paint.Style.FILL);
            int ca = Math.min(255, (int) (130 * k));
            p.setColor((ca << 24) | 0xFFE18A);
            cv.drawCircle(lx, (lp[1] + 0.85f) * cell, cell * 0.50f, p);
            p.setColor((Math.min(255, (int) (190 * k)) << 24) | 0xFFF2BE);
            cv.drawCircle(lx, (lp[1] + 0.85f) * cell, cell * 0.18f, p);
        }
        drawLight(cv, (pMv.x + 0.5f) * cell, (pMv.y + 0.45f) * cell, cell * 3.6f, k);      // 玩家身边
        drawLight(cv, (nMv.x + 0.5f) * cell, (nMv.y + 0.45f) * cell, cell * 2.8f, k * 0.9f); // 她身边
    }

    private void drawLight(Canvas cv, float cx, float cy, float r, float strength) {
        if (cx + r < camX * cell || cx - r > (camX + VIEW_TILES) * cell
                || cy + r < camY * cell || cy - r > (camY + VIEW_TILES) * cell) return;
        int a0 = Math.min(255, (int) (168 * strength));
        int a1 = Math.min(255, (int) (84 * strength));
        int a2 = Math.min(255, (int) (26 * strength));
        lightP.setShader(new RadialGradient(cx, cy, r,
                new int[]{(a0 << 24) | 0xFFE6A0, (a1 << 24) | 0xFFD27A, (a2 << 24) | 0xFFD27A, 0x00FFD27A},
                new float[]{0f, 0.45f, 0.78f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, r, lightP);
    }

    // ======================= 室内场景（农舍 / 她的小屋） =======================

    private void roomTag(Canvas cv, String s, float cx, float cy, int fg, int bg) {
        tp.setTextSize(sp(7.6f));
        float tw = tp.measureText(s);
        float pw = tw + dp(8), ph = dp(13.5f);
        float x0 = Math.max(mapX + dp(4), Math.min(cx - pw / 2f, mapX + mapSize - dp(4) - pw));
        float y0 = cy - ph / 2f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        cv.drawRoundRect(x0 + dp(1), y0 + dp(1.4f), x0 + pw + dp(1), y0 + ph + dp(1.4f), dp(4), dp(4), p);
        p.setColor(bg);
        cv.drawRoundRect(x0, y0, x0 + pw, y0 + ph, dp(4), dp(4), p);
        label(cv, s, x0 + pw / 2f, cy, 7.6f, fg);
    }

    /** 后墙上的窗户：白天蓝天阳光、雨天灰蓝雨丝、夜晚星空月牙（只是景色，屋里不会淋湿）。 */
    private void drawRoomWindow(Canvas cv, float x, float y, float w, float h, long now) {
        p.setStyle(Paint.Style.FILL);
        // 窗框与窗台
        p.setColor(0xFF5A341C);
        cv.drawRect(x - dp(3), y - dp(3), x + w + dp(3), y + h + dp(3), p);
        p.setColor(0xFF8A5632);
        cv.drawRect(x - dp(1.5f), y - dp(1.5f), x + w + dp(1.5f), y + h + dp(1.5f), p);
        // 玻璃里的天色
        float dk = game.nightDarkness();
        boolean night = dk > 0.38f;
        cv.save();
        cv.clipRect(x, y, x + w, y + h);
        if (game.rain) {
            p.setColor(night ? 0xFF26324E : 0xFF70808F);
            cv.drawRect(x, y, x + w, y + h, p);
            // 窗外的雨丝
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(dp(1f), dp(1.1f)));
            p.setColor(0xCCBFE2FF);
            for (int i = 0; i < 10; i++) {
                float sx = x + ((i * 0.37f + (now % 900) / 900f * 0.5f) % 1f) * w;
                float sy = y + (((i * 0.61f + (now % 1100) / 1100f) % 1f)) * h;
                cv.drawLine(sx, sy, sx - h * 0.10f, sy + h * 0.22f, p);
            }
            p.setStyle(Paint.Style.FILL);
        } else if (night) {
            p.setColor(0xFF131C38);
            cv.drawRect(x, y, x + w, y + h, p);
            // 星星
            for (int i = 0; i < 9; i++) {
                float sx = x + (((i * 0.37f + 0.11f) % 0.94f) + 0.03f) * w;
                float sy = y + (((i * 0.53f + 0.09f) % 0.80f) + 0.04f) * h;
                int tw = 140 + (int) (90 * Math.sin(now / 480.0 + i * 1.9));
                p.setColor((tw << 24) | 0xFFF3D0);
                cv.drawCircle(sx, sy, dp(1.1f), p);
            }
            // 月牙
            p.setColor(0xFFFFF2C2);
            cv.drawCircle(x + w * 0.72f, y + h * 0.34f, h * 0.17f, p);
            p.setColor(0xFF131C38);
            cv.drawCircle(x + w * 0.78f, y + h * 0.29f, h * 0.15f, p);
        } else {
            // 窗外的天色跟着时段走：清晨鱼肚白、白天蓝天、黄昏金橙
            float progress = clamp01((game.clockMin - 360f) / 720f);
            float dawnW = game.dawnPale();
            float duskW = duskWarmK();
            int skyTop = 0x8FD0F5, skyBot = 0xB8E3FA;
            skyTop = mixRgb(skyTop, 0xB6CBD9, dawnW * 0.88f);
            skyBot = mixRgb(skyBot, 0xF4E9E3, dawnW * 0.88f);
            skyTop = mixRgb(skyTop, 0xE7894E, duskW * 0.92f);
            skyBot = mixRgb(skyBot, 0xFFD27A, duskW * 0.92f);
            p.setColor(0xFF000000 | skyTop);
            cv.drawRect(x, y, x + w, y + h, p);
            p.setColor(0xFF000000 | skyBot);
            cv.drawRect(x, y + h * 0.55f, x + w, y + h, p);
            // 太阳：清晨在东（右）边低处，正午升到最高，黄昏落到西（左）边贴近地平线
            float elev = (float) Math.sin(progress * Math.PI);
            float sx = x + w * (0.82f - 0.64f * progress);
            float sy = y + h * (0.58f - 0.30f * elev);
            float sr = h * (0.13f + 0.06f * elev);
            int sunCore = 0xFFF2A8;
            sunCore = mixRgb(sunCore, 0xFFFBF0, dawnW * 0.45f);
            sunCore = mixRgb(sunCore, 0xFFA646, duskW);
            p.setColor((0x55 << 24) | sunCore);
            cv.drawCircle(sx, sy, sr * 2.0f, p);
            p.setColor(0xFF000000 | sunCore);
            cv.drawCircle(sx, sy, sr, p);
            // 云
            int cloud = 0xFFFFFF;
            cloud = mixRgb(cloud, 0xF2F4F5, dawnW * 0.45f);
            cloud = mixRgb(cloud, 0xFFDDA8, duskW * 0.78f);
            p.setColor(0xE6000000 | cloud);
            cv.drawOval(x + w * 0.10f, y + h * 0.42f, x + w * 0.38f, y + h * 0.62f, p);
            cv.drawOval(x + w * 0.22f, y + h * 0.34f, x + w * 0.48f, y + h * 0.60f, p);
        }
        cv.restore();
        // 十字窗棂
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF6B3F22);
        cv.drawRect(x + w / 2f - dp(1.4f), y, x + w / 2f + dp(1.4f), y + h, p);
        cv.drawRect(x, y + h * 0.48f - dp(1.2f), x + w, y + h * 0.48f + dp(1.2f), p);
        // 窗台
        p.setColor(0xFFB07A45);
        cv.drawRect(x - dp(6), y + h + dp(3), x + w + dp(6), y + h + dp(8), p);
        p.setColor(0xFF7A4A28);
        cv.drawRect(x - dp(6), y + h + dp(7.5f), x + w + dp(6), y + h + dp(9.5f), p);
        // 窗帘（左右各一幅，带褶皱）
        int curtain = game.isInHome() ? 0xFFE9A6A0 : 0xFFC9A6DF;
        int curtainD = game.isInHome() ? 0xFFC77E77 : 0xFFA57BC2;
        for (int side = 0; side < 2; side++) {
            float cx0 = side == 0 ? x - dp(10) : x + w - dp(2);
            p.setColor(curtain);
            cv.drawRoundRect(cx0, y - dp(4), cx0 + dp(13), y + h + dp(4), dp(4), dp(4), p);
            p.setColor(curtainD);
            cv.drawRect(cx0 + dp(4), y - dp(2), cx0 + dp(5.6f), y + h + dp(2), p);
            cv.drawRect(cx0 + dp(8.5f), y - dp(2), cx0 + dp(10f), y + h + dp(2), p);
        }
    }

    /** 画整个室内：木地板、后墙、窗、地毯、门、床、桌子(日记/她的书桌)、书架，最后画角色和夜晚柔和灯光。 */
    private void drawRoom(Canvas cv, long now) {
        boolean home = game.isInHome();
        float rx = mapX, ry = roomY0();
        float rw = cell * ROOM_W, rh = cell * ROOM_H;
        p.setStyle(Paint.Style.FILL);
        // 房间外深色底 + 边框
        p.setColor(0xFF20140C);
        cv.drawRect(mapX, mapY, mapX + mapSize, mapY + mapSize, p);
        p.setColor(0xFF3B2415);
        cv.drawRect(rx - dp(2.5f), ry - dp(2.5f), rx + rw + dp(2.5f), ry + rh + dp(2.5f), p);

        // 后墙（1.55 格高）
        float wallH = cell * 1.55f;
        p.setColor(home ? 0xFFD8C29A : 0xFFE3C8C4);
        cv.drawRect(rx, ry, rx + rw, ry + wallH, p);
        for (int i = 0; i < 24; i++) {
            p.setColor(home ? (i % 2 == 0 ? 0x16FFFFFF : 0x0E000000) : (i % 2 == 0 ? 0x1AFFFFFF : 0x0E000000));
            float sx = rx + i * rw / 24f;
            cv.drawRect(sx, ry, sx + rw / 24f, ry + wallH, p);
        }
        // 踢脚线
        p.setColor(0xFF8A5A34);
        cv.drawRect(rx, ry + wallH - dp(3), rx + rw, ry + wallH + dp(2), p);
        p.setColor(0xFF5A341C);
        cv.drawRect(rx, ry + wallH + dp(1.5f), rx + rw, ry + wallH + dp(3.5f), p);

        // 地板
        float fy0 = ry + wallH + dp(3);
        float fh = ry + rh - fy0;
        p.setColor(home ? 0xFFC99A62 : 0xFFD3A6A0);
        cv.drawRect(rx, fy0, rx + rw, ry + rh, p);
        for (int r = 0; r < 8; r++) {
            float ly = fy0 + r * fh / 8f;
            p.setColor(0x1C000000);
            cv.drawRect(rx, ly, rx + rw, ly + dp(1.2f), p);
            for (int c = 0; c < 12; c++) {
                float sx = rx + c * cell + ((r % 2 == 0) ? 0 : cell * 0.5f);
                p.setColor(0x13000000);
                cv.drawRect(sx, ly, sx + dp(1.1f), ly + fh / 8f, p);
            }
        }
        // 晴天时从窗户洒到地板上的一道光（清晨冷白、正午亮白、黄昏金黄）
        if (!game.rain && game.sunlightStrength() > 0.15f) {
            float sun = game.sunlightStrength();
            int lr = phaseLightRgb();
            int a = Math.min(255, (int) (16 + 22 * sun));
            p.setColor((a << 24) | lr);
            roomPath.reset();
            roomPath.moveTo(rx + cell * 4.35f, fy0);
            roomPath.lineTo(rx + cell * 6.9f, fy0);
            roomPath.lineTo(rx + cell * 6.4f, fy0 + cell * 3.1f);
            roomPath.lineTo(rx + cell * 3.2f, fy0 + cell * 3.1f);
            roomPath.close();
            cv.drawPath(roomPath, p);
        }

        // 窗户（后墙中央）
        drawRoomWindow(cv, rx + cell * 4.30f, ry + cell * 0.22f, cell * 2.55f, cell * 1.05f, now);

        // 地毯
        p.setColor(0x40000000);
        cv.drawRoundRect(rx + cell * 4.30f + dp(2), fy0 + cell * 2.15f + dp(2), rx + cell * 7.70f + dp(2), fy0 + cell * 3.95f + dp(2), dp(8), dp(8), p);
        p.setColor(home ? 0xFF9A5E48 : 0xFFB76E9A);
        cv.drawRoundRect(rx + cell * 4.30f, fy0 + cell * 2.15f, rx + cell * 7.70f, fy0 + cell * 3.95f, dp(8), dp(8), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.6f));
        p.setColor(home ? 0xFFE8C796 : 0xFFFFD9E8);
        cv.drawRoundRect(rx + cell * 4.52f, fy0 + cell * 2.35f, rx + cell * 7.48f, fy0 + cell * 3.75f, dp(5), dp(5), p);
        p.setStyle(Paint.Style.FILL);

        // 门（底部中间，点它出去）
        float dx = rx + cell * 5.05f, dy = ry + cell * 6.58f, dw = cell * 1.90f, dh = cell * 1.40f;
        p.setColor(0x44000000);
        cv.drawRoundRect(dx - dp(2), dy - dp(2) + dp(3), dx + dw + dp(5), dy + dh + dp(5), dp(3), dp(3), p);
        p.setColor(0xFF4E2E16);
        cv.drawRoundRect(dx - dp(3), dy - dp(3), dx + dw + dp(3), dy + dh + dp(3), dp(3), dp(3), p);
        p.setColor(home ? 0xFF91582F : 0xFF9B6280);
        cv.drawRoundRect(dx, dy, dx + dw, dy + dh, dp(2), dp(2), p);
        p.setColor(0x26000000);
        cv.drawRect(dx + dw * 0.16f, dy + dh * 0.12f, dx + dw * 0.84f, dy + dh * 0.42f, p);
        cv.drawRect(dx + dw * 0.16f, dy + dh * 0.52f, dx + dw * 0.84f, dy + dh * 0.86f, p);
        p.setColor(0xFFFFD54F);
        cv.drawCircle(dx + dw * 0.80f, dy + dh * 0.52f, dp(2.8f), p);
        p.setColor(home ? 0xFFB98952 : 0xFFCC94B0);
        cv.drawRoundRect(dx - cell * 0.32f, dy + dh - dp(1), dx + dw + cell * 0.32f, dy + dh + dp(5), dp(2), dp(2), p);
        roomTag(cv, "门 · 出去", dx + dw / 2f, dy + dp(9), 0xFFFFF4D8, 0xFF4A2A16);

        // ---- 床（左上方，房间坐标约 x0.85..3.4 / y1.50..3.55）----
        float bx = rx + cell * 0.85f, by = ry + cell * 1.50f, bw = cell * 2.55f, bh = cell * 2.05f;
        p.setColor(0x38000000);
        cv.drawRoundRect(bx + dp(3), by + dp(4), bx + bw + dp(3), by + bh + dp(4), dp(4), dp(4), p);
        p.setColor(0xFF5A341C);
        cv.drawRoundRect(bx - dp(3), by - dp(3), bx + bw + dp(3), by + bh + dp(3), dp(4), dp(4), p);
        p.setColor(0xFF8A5632);
        cv.drawRoundRect(bx, by, bx + bw, by + bh, dp(3), dp(3), p);
        p.setColor(0xFF6B3F22);
        cv.drawRect(bx, by, bx + bw, by + cell * 0.32f, p);             // 床头板
        p.setColor(0xFFF7F0DE);
        cv.drawRoundRect(bx + cell * 0.12f, by + cell * 0.40f, bx + cell * 1.02f, by + cell * 0.82f, dp(3), dp(3), p);  // 枕头
        p.setColor(home ? 0xFFD95B73 : 0xFFB98CDB);
        cv.drawRoundRect(bx + cell * 0.07f, by + cell * 0.82f, bx + bw - cell * 0.07f, by + bh - cell * 0.11f, dp(4), dp(4), p); // 被子
        p.setColor(home ? 0xFFF4B8C2 : 0xFFEBD0F5);
        for (int i = 0; i < 3; i++) {
            cv.drawRect(bx + cell * (0.30f + i * 0.72f), by + cell * 0.86f, bx + cell * (0.30f + i * 0.72f) + dp(2), by + bh - cell * 0.14f, p);
        }
        p.setColor(0xAAFFFFFF);
        cv.drawRect(bx + cell * 0.07f, by + bh - cell * 0.30f, bx + bw - cell * 0.07f, by + bh - cell * 0.255f, p);
        // 床脚轮子/小脚
        p.setColor(0xFF4E2E16);
        cv.drawRect(bx + dp(1), by + bh + dp(1), bx + dp(5), by + bh + dp(5), p);
        cv.drawRect(bx + bw - dp(5), by + bh + dp(1), bx + bw - dp(1), by + bh + dp(5), p);
        roomTag(cv, home ? "床 · 睡觉" : "床（只能看看）", bx + bw / 2f, by + bh + dp(11), 0xFFFFF4D8, 0xFF4A2A16);

        // ---- 桌子（右上方，房间坐标约 x7.0..9.8 / y1.55..2.90）----
        float kx = rx + cell * 7.05f, ky = ry + cell * 1.58f, kw = cell * 2.65f, kh = cell * 1.28f;
        p.setColor(0x38000000);
        cv.drawRoundRect(kx + dp(3), ky + dp(4), kx + kw + dp(3), ky + kh + dp(4), dp(3), dp(3), p);
        p.setColor(0xFF4E2E16);
        cv.drawRect(kx + dp(3), ky + cell * 0.34f, kx + dp(7), ky + kh, p);                    // 左桌腿
        cv.drawRect(kx + kw - dp(7), ky + cell * 0.34f, kx + kw - dp(3), ky + kh, p);          // 右桌腿
        p.setColor(0xFF8A5A34);
        cv.drawRect(kx + dp(3), ky + cell * 0.36f, kx + kw - dp(3), ky + kh - dp(1), p);        // 桌身
        p.setColor(0xFF7A4A28);
        cv.drawRect(kx + kw * 0.50f - dp(1), ky + cell * 0.44f, kx + kw * 0.50f + dp(1), ky + kh - dp(2), p); // 抽屉中线
        p.setColor(0xFFA8733F);
        cv.drawRect(kx, ky, kx + kw, ky + cell * 0.36f, p);                                  // 桌面
        p.setColor(0xFF6B3F22);
        cv.drawRect(kx, ky + cell * 0.36f, kx + kw, ky + cell * 0.36f + dp(1.6f), p);
        p.setColor(0xFFFFD54F);
        cv.drawCircle(kx + kw * 0.36f, ky + cell * 0.78f, dp(1.7f), p);
        cv.drawCircle(kx + kw * 0.64f, ky + cell * 0.78f, dp(1.7f), p);
        if (home) {
            // 桌上摊着/摆着的日记本（红皮 + 米色纸页 + 黄书签）
            float jx = kx + cell * 0.42f, jy = ky - cell * 0.18f, jw = cell * 1.02f, jh = cell * 0.58f;
            p.setColor(0x40000000);
            cv.drawRoundRect(jx + dp(2), jy + dp(3), jx + jw + dp(2), jy + jh + dp(3), dp(2), dp(2), p);
            p.setColor(0xFF5A2A1A);
            cv.drawRoundRect(jx - dp(1.5f), jy - dp(1.5f), jx + jw + dp(1.5f), jy + jh + dp(1.5f), dp(2), dp(2), p);
            p.setColor(0xFFF7EAD0);                                                     // 纸页边
            cv.drawRect(jx + jw - dp(4), jy, jx + jw + dp(0.5f), jy + jh, p);
            p.setColor(0xFFB83A3A);                                                     // 红封面
            cv.drawRoundRect(jx, jy, jx + jw - dp(3), jy + jh, dp(2), dp(2), p);
            p.setColor(0xFF7A2222);                                                     // 书脊
            cv.drawRect(jx, jy, jx + dp(3), jy + jh, p);
            p.setColor(0xFFFFD54F);                                                     // 书签
            cv.drawRect(jx + jw * 0.64f, jy + jh - dp(1), jx + jw * 0.64f + dp(3), jy + jh + dp(6), p);
            label(cv, "日记", jx + (jw - dp(3)) * 0.55f, jy + jh * 0.53f, 7.4f, 0xFFFFF0D8);
            // 小台灯（装饰）
            float lx = kx + cell * 1.95f, ly = ky + dp(1);
            p.setColor(0xFF4E2E16);
            cv.drawRect(lx - dp(1.2f), ly - cell * 0.36f, lx + dp(1.2f), ly + dp(2), p);
            p.setColor(0xFFE8B44A);
            cv.drawRoundRect(lx - cell * 0.20f, ly - cell * 0.58f, lx + cell * 0.20f, ly - cell * 0.34f, dp(3), dp(3), p);
            roomTag(cv, "桌子 · 日记本", kx + kw / 2f, ky + kh + dp(11), 0xFFFFF4D8, 0xFF4A2A16);
        } else {
            // 她的书桌：小镜子 + 花瓶干花 + 叠好的便签
            float mx = kx + cell * 0.72f, my = ky - cell * 0.58f, mw = cell * 0.70f, mh = cell * 0.62f;
            p.setColor(0xFFC98A5A);
            cv.drawOval(mx - dp(2), my - dp(2), mx + mw + dp(2), my + mh + dp(2), p);
            p.setColor(0xFFDCEFF7);
            cv.drawOval(mx, my, mx + mw, my + mh, p);
            p.setColor(0x88FFFFFF);
            cv.drawOval(mx + mw * 0.16f, my + mh * 0.16f, mx + mw * 0.46f, my + mh * 0.44f, p);
            p.setColor(0xFFFFD1E2);
            cv.drawRect(mx + mw * 0.22f, my + mh * 0.54f, mx + mw * 0.78f, my + mh * 0.66f, p);
            // 花瓶
            float vx = kx + cell * 1.88f, vy = ky - cell * 0.10f;
            p.setColor(0xFF7FA7C9);
            cv.drawRoundRect(vx - cell * 0.12f, vy - cell * 0.30f, vx + cell * 0.12f, vy + dp(2), dp(3), dp(3), p);
            p.setColor(0xFF6FAE45);
            cv.drawRect(vx - dp(0.8f), vy - cell * 0.55f, vx + dp(0.8f), vy - cell * 0.28f, p);
            p.setColor(0xFFFF9EC2); cv.drawCircle(vx - dp(2), vy - cell * 0.60f, dp(3.2f), p);
            p.setColor(0xFFFFE27A); cv.drawCircle(vx + dp(3), vy - cell * 0.52f, dp(3.0f), p);
            p.setColor(0xFFF7EAD0); cv.drawRoundRect(kx + cell * 0.42f, ky + dp(1), kx + cell * 1.05f, ky + cell * 0.28f, dp(2), dp(2), p);
            roomTag(cv, "她的桌子（只能看看）", kx + kw / 2f, ky + kh + dp(11), 0xFFFFF4D8, 0xFF4A2A16);
        }

        // ---- 书架（右侧靠墙，房间坐标约 x10.1..11.55 / y1.30..4.10）----
        float shx = rx + cell * 10.10f, shy = ry + cell * 1.30f, shw = cell * 1.55f, shh = cell * 2.80f;
        p.setColor(0x38000000);
        cv.drawRoundRect(shx + dp(3), shy + dp(4), shx + shw + dp(3), shy + shh + dp(4), dp(3), dp(3), p);
        p.setColor(0xFF4E2E16);
        cv.drawRoundRect(shx - dp(2), shy - dp(2), shx + shw + dp(2), shy + shh + dp(2), dp(2), dp(2), p);
        p.setColor(home ? 0xFF7A4C2A : 0xFF8A5A78);
        cv.drawRect(shx, shy, shx + shw, shy + shh, p);
        int shelves = 3;
        float compH = (shh - dp(4)) / shelves;
        int[] bookCols = {0xFFD9534F, 0xFF5DA548, 0xFF4F93AE, 0xFFE3A23C, 0xFF8E6BBF, 0xFFE86A92, 0xFF6FAE45, 0xFFE8743C};
        for (int s = 0; s < shelves; s++) {
            float cy0 = shy + dp(2) + s * compH;
            p.setColor(0xFF4A2A14);
            cv.drawRect(shx + dp(2), cy0, shx + shw - dp(2), cy0 + compH - dp(2), p);
            // 一排书（高低/颜色略有变化）
            float byy = cy0 + compH - dp(3);
            float xx = shx + dp(4);
            for (int i = 0; xx < shx + shw - dp(6) && i < 8; i++) {
                int bkw = (int) dp(4.4f + ((i + s) % 3) * 1.5f);
                int bkh = (int) (compH * (0.58f + ((i * 3 + s) % 4) * 0.075f));
                p.setColor(bookCols[(i * 3 + s * 5) % bookCols.length]);
                cv.drawRect(xx, byy - bkh, xx + bkw, byy, p);
                p.setColor(0x33FFFFFF);
                cv.drawRect(xx, byy - bkh, xx + bkw, byy - bkh + dp(1), p);
                xx += bkw + dp(1.1f);
            }
        }
        // 书架顶上的小盆栽
        p.setColor(0xFF6FAE45);
        cv.drawCircle(shx + shw * 0.5f, shy - dp(4), dp(5), p);
        roomTag(cv, home ? "书架 · 攻略" : "书架（只看）", shx + shw / 2f, shy + shh + dp(11), 0xFFFFF4D8, 0xFF4A2A16);

        // ---- 玩家角色 ----
        int frame = 0;
        if (pMv.moving) frame = ((int) (pMv.walkT * 9f)) % 2 == 0 ? 1 : 2;
        float px = rx + pMv.x * cell, py = ry + pMv.y * cell;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x44000000);
        cv.drawOval(px + cell * 0.20f, py + cell * 0.80f, px + cell * 0.80f, py + cell * 0.97f, p);
        float bob = (pMv.moving && frame == 2) ? -cell * 0.035f : 0f;
        blit(cv, art.role[0][pMv.dir][frame], px, py + bob, cell, cell);

        // ---- 室内时段色调：清晨鱼肚白、正午亮一点、黄昏泛黄（再叠夜晚压暗和灯光） ----
        if (!game.rain) {
            float rwW = duskWarmK();
            float rwD = game.dawnPale() * (1f - rwW);
            float rwN = noonLightK();
            if (rwD > 0.01f) {
                p.setColor((Math.min(255, (int) (34f * rwD)) << 24) | 0xDDEAF1);
                cv.drawRect(rx, ry, rx + rw, ry + rh, p);
            }
            if (rwN > 0.01f) {
                p.setColor((Math.min(255, (int) (18f * rwN)) << 24) | 0xFFF8E0);
                cv.drawRect(rx, ry, rx + rw, ry + rh, p);
            }
            if (rwW > 0.01f) {
                p.setColor((Math.min(255, (int) (50f * rwW)) << 24) | 0xFFBE40);
                cv.drawRect(rx, ry, rx + rw, ry + rh, p);
            }
        }

        // ---- 室内夜晚：稍微压暗一点，桌灯/床头暖光（屋内再晚也不会潮湿/淋雨） ----
        float dk = game.nightDarkness();
        if (dk > 0.04f) {
            p.setColor((Math.min(255, (int) (dk * 95f)) << 24) | 0x10162E);
            cv.drawRect(rx, ry, rx + rw, ry + rh, p);
            float k = Math.min(1f, dk / 0.45f);
            int ga = Math.min(255, (int) (120 * k));
            lightP.setShader(new RadialGradient(rx + cell * 8.4f, ry + cell * 2.0f, cell * 3.8f,
                    new int[]{(ga << 24) | 0xFFD88A, 0x00FFD88A}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(rx + cell * 8.4f, ry + cell * 2.0f, cell * 3.8f, lightP);
            lightP.setShader(new RadialGradient(rx + cell * 6.0f, ry + cell * 5.6f, cell * 3.4f,
                    new int[]{(ga << 24) | 0xFFD88A, 0x00FFD88A}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(rx + cell * 6.0f, ry + cell * 5.6f, cell * 3.4f, lightP);
        }
        // 顶部小牌子：当前房间名 + 提示（屋里不下雨、不潮湿）
        String title = home ? "我的农舍 · 点床睡觉 / 桌子看日记 / 书架看攻略 / 门出去"
                : "她的小屋 · 只能看看 / 点门出去";
        float tw0 = 8.4f;
        tp.setTextSize(sp(tw0));
        float barH = dp(20);
        float barW = Math.min(rw - dp(4), tp.measureText(title) + dp(18));
        float barX = rx + (rw - barW) / 2f;
        float barY = Math.max(mapY + dp(2), ry - barH - dp(6));
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xE63A2416);
        cv.drawRoundRect(barX, barY, barX + barW, barY + barH, dp(7), dp(7), p);
        label(cv, fit(title, barW - dp(12), tw0), rx + rw / 2f, barY + barH / 2f, tw0, 0xFFFFF0D0);
    }

    // ======================= 游戏内 UI =======================

    private void panel(Canvas cv, float x, float y, float w, float h, int fill, int border) {
        float r = dp(7), bw = dp(1.7f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55000000);
        cv.drawRoundRect(x + dp(1.2f), y + dp(2.2f), x + w + dp(1.2f), y + h + dp(2.2f), r, r, p);
        p.setColor(border);
        cv.drawRoundRect(x, y, x + w, y + h, r, r, p);
        p.setColor(fill);
        cv.drawRoundRect(x + bw, y + bw, x + w - bw, y + h - bw, r - bw, r - bw, p);
        p.setColor(0x40FFFFFF);
        cv.drawRect(x + r, y + bw, x + w - r, y + bw + dp(1.2f), p);
    }

    private void text(Canvas cv, String s, float x, float y, float sizeSp, int color, Paint.Align align) {
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(color);
        tp.setTextSize(sp(sizeSp));
        tp.setTextAlign(align);
        tp.setShadowLayer(dp(1.4f), 0, dp(1.2f), 0x66000000);
        cv.drawText(s, x, y, tp);
        tp.clearShadowLayer();
    }

    private float baseY(Paint paint, float cy) {
        paint.getFontMetrics(fm);
        return cy - (fm.ascent + fm.descent) / 2f;
    }

    private void label(Canvas cv, String s, float cx, float cy, float sizeSp, int color) {
        tp.setTextSize(sp(sizeSp));
        float by = baseY(tp, cy);
        text(cv, s, cx, by, sizeSp, color, Paint.Align.CENTER);
    }

    private void drawUi(Canvas cv, long now) {
        float u = cell / 32f;
        // ---------- 左栏：状态 HUD ----------
        panel(cv, leftX, hudTop, leftW, hudH, 0xFFF7E7C6, 0xFF7A4A2A);
        float px = leftX + dp(9);
        float rowY = hudTop + dp(15);
        // 第 1 行：天气图标 + 日期时间 + 时段（熬夜显示标记）
        blit(cv, game.rain ? art.icoRain : art.icoSun, px - dp(1), rowY - dp(9), dp(18), dp(18));
        text(cv, "第" + game.day + "天 " + game.clockText() + " " + game.phaseName(), px + dp(19), rowY + sp(4.4f), 11.5f, 0xFF4A3524, Paint.Align.LEFT);
        if (game.lateStreak > 0) {
            text(cv, "熬夜×" + game.lateStreak, leftX + leftW - dp(8), rowY + sp(4.2f), 9.8f, 0xFFC0392B, Paint.Align.RIGHT);
        }
        // 第 2 行：金币 + 好感
        rowY = hudTop + dp(34);
        blit(cv, art.icoCoin, px - dp(1), rowY - dp(9), dp(18), dp(18));
        text(cv, String.valueOf(game.money), px + dp(20), rowY + sp(4.2f), 12.5f, 0xFF4A3524, Paint.Align.LEFT);
        blit(cv, art.icoHeart, leftX + leftW - dp(52), rowY - dp(9), dp(17), dp(17));
        text(cv, String.valueOf(game.affinity), leftX + leftW - dp(32), rowY + sp(4.2f), 12.5f, 0xFF4A3524, Paint.Align.LEFT);
        // 第 3 行：体力条
        rowY = hudTop + dp(53);
        blit(cv, art.icoBolt, px - dp(1), rowY - dp(9), dp(18), dp(18));
        float barX = px + dp(20), barW = leftW - dp(20) - dp(44), barH = dp(10), barY = rowY - barH / 2;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF5A3A22);
        cv.drawRoundRect(barX, barY, barX + barW, barY + barH, dp(3), dp(3), p);
        float frac = Math.max(0f, Math.min(1f, game.energy / (float) Math.max(1, game.energyMax)));
        if (frac > 0) {
            int ec = frac > 0.5f ? 0xFF6FC24E : (frac > 0.25f ? 0xFFF2C14E : 0xFFE85548);
            p.setColor(ec);
            cv.drawRoundRect(barX + dp(1.2f), barY + dp(1.2f), barX + dp(1.2f) + (barW - dp(2.4f)) * frac, barY + barH - dp(1.2f), dp(2.2f), dp(2.2f), p);
            p.setColor(0x55FFFFFF);
            cv.drawRect(barX + dp(2), barY + dp(1.6f), barX + dp(2) + (barW - dp(4)) * frac, barY + dp(3.2f), p);
        }
        p.setColor(0x66000000);
        for (int i = 1; i < 5; i++) {
            float sx = barX + barW * i / 5f;
            cv.drawRect(sx, barY + dp(1), sx + dp(1), barY + barH - dp(1), p);
        }
        text(cv, game.energy + "/" + game.energyMax, leftX + leftW - dp(8), rowY + sp(4f), 9.8f, game.energyMax < FarmGame.ENERGY_MAX ? 0xFFC0392B : 0xFF4A3524, Paint.Align.RIGHT);
        // 第 4 行：饱食度条（点这一行也能打开食物袋）
        rowY = hudTop + dp(73);
        blit(cv, art.icoSat, px - dp(1), rowY - dp(9), dp(18), dp(18));
        float sbarX = px + dp(20), sbarW = leftW - dp(20) - dp(44), sbarH = dp(10), sbarY = rowY - sbarH / 2;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF5A3A22);
        cv.drawRoundRect(sbarX, sbarY, sbarX + sbarW, sbarY + sbarH, dp(3), dp(3), p);
        float sfrac = Math.max(0f, Math.min(1f, game.satiety / (float) FarmGame.SATIETY_MAX));
        if (sfrac > 0) {
            int sc = sfrac > 0.5f ? 0xFFF08A3C : (sfrac > 0.22f ? 0xFFF2C14E : 0xFFE85548);
            p.setColor(sc);
            cv.drawRoundRect(sbarX + dp(1.2f), sbarY + dp(1.2f), sbarX + dp(1.2f) + (sbarW - dp(2.4f)) * sfrac, sbarY + sbarH - dp(1.2f), dp(2.2f), dp(2.2f), p);
            p.setColor(0x55FFFFFF);
            cv.drawRect(sbarX + dp(2), sbarY + dp(1.6f), sbarX + dp(2) + (sbarW - dp(4)) * sfrac, sbarY + dp(3.2f), p);
        }
        p.setColor(0x66000000);
        for (int i = 1; i < 5; i++) {
            float sx = sbarX + sbarW * i / 5f;
            cv.drawRect(sx, sbarY + dp(1), sx + dp(1), sbarY + sbarH - dp(1), p);
        }
        text(cv, game.satiety + "/" + FarmGame.SATIETY_MAX, leftX + leftW - dp(8), rowY + sp(4f), 9.8f, game.satiety <= 20 ? 0xFFC0392B : 0xFF4A3524, Paint.Align.RIGHT);
        // 第 5 行：鱼篓 / 鱼竿
        rowY = hudTop + dp(95);
        blit(cv, art.icoFish, px - dp(1), rowY - dp(8), dp(17), dp(17));
        String fishText;
        String zoneTag = game.isInHome() ? "农舍" : (game.isInPartnerRoom() ? "她的小屋" : (game.zone == FarmGame.ZONE_HARBOR ? "港口" : "农场"));
        if (game.isWet()) zoneTag += " · 潮湿-15%";
        if (!game.isIndoor() && game.zone == FarmGame.ZONE_FARM) {
            float sun = game.sunlightStrength();
            if (game.rain) zoneTag += " · 雨天";
            else if (game.dawnPale() > 0.35f) zoneTag += " · 鱼肚白";
            else if (game.sunlightWarmth() > 0.55f) zoneTag += " · 金黄";
            else if (sun > 0.9f && Math.abs(game.clockMin - 750) < 75) zoneTag += " · 正午";
            else if (sun > 0.05f) zoneTag += " · 晴光";
        }
        if (!game.hasRod) fishText = zoneTag + " · 还没买鱼竿";
        else if (game.fishCount() == 0) fishText = zoneTag + " · " + game.rodShortName() + " · 鱼篓空";
        else fishText = zoneTag + " · " + game.rodShortName() + " · 鱼篓" + game.fishCount() + "条(" + game.fishValue() + "金)";
        text(cv, fishText, px + dp(19), rowY + sp(4f), 10.0f, 0xFF4A3524, Paint.Align.LEFT);

        // ---------- 左栏下：对话框 ----------
        panel(cv, leftX, dlgTop, leftW, dlgH, 0xFFF9EFD8, 0xFF7A4A2A);
        float av = dp(34);
        // 头像底
        p.setColor(0xFFF2CFBF);
        cv.drawRoundRect(leftX + dp(8), dlgTop + dp(8), leftX + dp(8) + av, dlgTop + dp(8) + av, dp(5), dp(5), p);
        p.setColor(0xFF7A4A2A);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.4f));
        cv.drawRoundRect(leftX + dp(8), dlgTop + dp(8), leftX + dp(8) + av, dlgTop + dp(8) + av, dp(5), dp(5), p);
        p.setStyle(Paint.Style.FILL);
        // 她的头像（从角色图里裁头部）
        Bitmap avatar = art.role[1][PixelArt.DIR_DOWN][0];
        src.set(6, 1, 27, 26);
        dst.set(leftX + dp(10), dlgTop + dp(10), leftX + dp(8) + av - dp(2), dlgTop + dp(8) + av - dp(2));
        cv.drawBitmap(avatar, src, dst, pix);
        // 名字 + 状态
        text(cv, "她", leftX + dp(8) + av + dp(7), dlgTop + dp(22), 12.5f, 0xFF7A4A2A, Paint.Align.LEFT);
        if (replying) {
            text(cv, "正在回你…", leftX + dp(8) + av + dp(30), dlgTop + dp(22), 9.5f, 0xFFC0557A, Paint.Align.LEFT);
        } else if (busy) {
            text(cv, "她自己干活中…", leftX + dp(8) + av + dp(30), dlgTop + dp(22), 9.5f, 0xFFB0805A, Paint.Align.LEFT);
        } else if (game != null) {
            String buffLine = game.activeBuffSummary();
            if (!"无".equals(buffLine)) {
                text(cv, fit("效果：" + buffLine, leftW - dp(92), 8.6f), leftX + leftW - dp(8), dlgTop + dp(22), 8.6f, 0xFFB8621A, Paint.Align.RIGHT);
            }
        }
        float tx0 = leftX + dp(10), tw = leftW - dp(20);
        float viewTop = dlgTop + dp(8) + av + dp(8);
        float viewBottom = dlgTop + dlgH - dp(8);
        float viewH = Math.max(1f, viewBottom - viewTop);
        float chatFs = 10.6f;
        float chatLineH = sp(chatFs) * 1.42f;
        float msgGap = dp(4);
        java.util.List<String> vLines = new ArrayList<String>();
        java.util.List<Integer> vColors = new ArrayList<Integer>();
        java.util.List<Boolean> vGapBefore = new ArrayList<Boolean>();
        float contentH = 0f;
        if (chatLog.isEmpty()) {
            List<String> ph = wrapChat("点右下「说话」找她聊天，或一起干活；聊过的内容都会留在这里，可上下滑动回看～", tw, 10.8f);
            for (String s : ph) {
                vLines.add(s); vColors.add(0xFF9A8A78); vGapBefore.add(Boolean.FALSE);
                contentH += chatLineH;
            }
        } else {
            boolean firstMsg = true;
            for (ChatLine cl : chatLog) {
                String prefix = cl.who == CHAT_USER ? "你：" : (cl.who == CHAT_HER ? "她：" : "· ");
                int color = cl.who == CHAT_USER ? 0xFF2F6591 : (cl.who == CHAT_HER ? 0xFF6E3A20 : 0xFF8B7B68);
                List<String> ls = wrapChat(prefix + cl.text, tw, chatFs);
                for (int j = 0; j < ls.size(); j++) {
                    boolean gapBefore = j == 0 && !firstMsg;
                    vLines.add(ls.get(j)); vColors.add(color); vGapBefore.add(gapBefore);
                    contentH += chatLineH + (gapBefore ? msgGap : 0f);
                }
                firstMsg = false;
            }
        }
        chatContentHeight = contentH;
        chatMaxScroll = Math.max(0f, contentH - viewH);
        if (chatScrollFromBottom > chatMaxScroll) chatScrollFromBottom = chatMaxScroll;
        if (chatScrollFromBottom < 0f) chatScrollFromBottom = 0f;
        float startY = chatLog.isEmpty() ? viewTop : (viewBottom - contentH + chatScrollFromBottom);
        cv.save();
        cv.clipRect(tx0 - dp(1), viewTop, tx0 + tw + dp(1), viewBottom);
        tp.setTypeface(Typeface.DEFAULT);
        tp.setStyle(Paint.Style.FILL);
        tp.setTextSize(sp(chatFs));
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setShadowLayer(0, 0, 0, 0);
        float yy = startY;
        for (int i = 0; i < vLines.size(); i++) {
            if (vGapBefore.get(i)) yy += msgGap;
            tp.setColor(vColors.get(i));
            cv.drawText(vLines.get(i), tx0, yy + sp(chatFs), tp);
            yy += chatLineH;
        }
        // 她发来的表情包：停在最新消息时贴在聊天区右下角（翻看旧记录时先隐藏，避免遮挡文字）
        if (stickerBmp != null && chatScrollFromBottom < 0.5f) {
            float size = Math.min(dp(42), Math.min(viewH - dp(2), tw - dp(4)));
            if (size > dp(10)) {
                float r = tx0 + tw - dp(1), b = viewBottom - dp(1);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xE6FFFDF5);
                cv.drawRoundRect(r - size - dp(2), b - size - dp(2), r + dp(1), b + dp(1), dp(4), dp(4), p);
                dst.set(r - size, b - size, r, b);
                cv.drawBitmap(stickerBmp, null, dst, imgP);
            }
        }
        cv.restore();
        // 聊天记录滚动条（最新在底；上下滑动或单击快速回到底部）
        if (chatMaxScroll > 0.1f) {
            float csBarX = leftX + leftW - dp(5.5f);
            float csBarW = dp(2.6f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x22000000);
            cv.drawRoundRect(csBarX, viewTop, csBarX + csBarW, viewBottom, csBarW, csBarW, p);
            float thumbH = Math.max(dp(16), viewH * (viewH / Math.max(viewH, contentH)));
            float ratio = 1f - (chatScrollFromBottom / chatMaxScroll);
            float thumbTop = viewTop + (viewH - thumbH) * ratio;
            p.setColor(0x997A4A2A);
            cv.drawRoundRect(csBarX, thumbTop, csBarX + csBarW, thumbTop + thumbH, csBarW, csBarW, p);
        }
        tp.setTypeface(Typeface.DEFAULT_BOLD);

        // ---------- 右栏：背包式物品栏（2×5：锄头/水壶/种子/鱼竿/收获/斧子/树苗/水桶/食物/背包） ----------
        panel(cv, invPanelRect.left, invPanelRect.top, invPanelRect.width(), invPanelRect.height(), 0xFF5A3A22, 0xFF2E1A0C);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1f));
        p.setColor(0x66F2D6A2);
        cv.drawRoundRect(invPanelRect.left + dp(3), invPanelRect.top + dp(3), invPanelRect.right - dp(3), invPanelRect.bottom - dp(3), dp(4), dp(4), p);
        p.setStyle(Paint.Style.FILL);
        Bitmap saplingIcon = selectedSapling == 1 ? art.icoApple : (selectedSapling == 2 ? art.bush : art.sprout);
        Bitmap[] sIcons = {art.icoHoe, art.icoCan, art.icoSeedBag, art.icoRod, art.icoBasket,
                art.icoAxe, saplingIcon, art.icoBucket, art.icoMeal, art.icoBackpack};
        String[] sLabels = {"锄头", "水壶", "种子", "鱼竿", "收获", "斧子",
                selectedSapling == 1 ? "果树" : (selectedSapling == 2 ? "灌木" : "树苗"), "水桶", "食物", "背包"};
        for (int i = 0; i < 10; i++) {
            RectF r = toolRects[i];
            boolean sel = i < 8 && mode == SLOT_MODE[i];
            boolean dim = (i == SLOT_ROD && !game.hasRod) || (i == SLOT_AXE && !game.hasAxe)
                    || (i == SLOT_BUCKET && !game.hasBucket);
            float lift = sel ? -dp(1.6f) : 0;
            float rt = r.top + lift, rb = r.bottom + lift;
            // 槽位阴影
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x55000000);
            cv.drawRoundRect(r.left + dp(0.8f), rt + dp(2f), r.right + dp(0.8f), rb + dp(2f), dp(5), dp(5), p);
            // 外框（选中金边）+ 内槽
            p.setColor(sel ? 0xFFFFD24A : 0xFF2A170B);
            cv.drawRoundRect(r.left, rt, r.right, rb, dp(5), dp(5), p);
            p.setColor(sel ? 0xFFFFF4D2 : (dim ? 0xFFD8CAB0 : 0xFFE8D3A9));
            cv.drawRoundRect(r.left + dp(1.6f), rt + dp(1.6f), r.right - dp(1.6f), rb - dp(1.6f), dp(4), dp(4), p);
            p.setColor(0x33000000);
            cv.drawRect(r.left + dp(2.5f), rt + dp(2.2f), r.right - dp(2.5f), rt + dp(3.4f), p);
            // 图标
            float ih = Math.min(dp(22), r.height() - dp(10));
            float ix = r.left + dp(7);
            if (i == SLOT_SAPLING && selectedSapling == 1) blit(cv, sIcons[i], ix, (rt + rb) / 2f - ih * 0.56f, ih * 0.95f, ih * 1.12f);
            else if (i == SLOT_SAPLING && selectedSapling == 2) blit(cv, sIcons[i], ix, (rt + rb) / 2f - ih * 0.42f, ih, ih * 0.82f);
            else blit(cv, sIcons[i], ix, (rt + rb) / 2f - ih / 2f, ih, ih);
            String lbl = sLabels[i];
            if (i == SLOT_ROD) lbl = game.hasRod ? game.rodShortName() : "鱼竿";
            else if (i == SLOT_AXE && !game.hasAxe) lbl = "斧子·无";
            else if (i == SLOT_BUCKET && !game.hasBucket) lbl = "水桶·无";
            tp.setTextSize(sp(9.6f));
            float lblBy = baseY(tp, (rt + rb) / 2f);
            text(cv, lbl, r.left + dp(33), lblBy, 9.6f,
                    sel ? 0xFFB03030 : (dim ? 0xFF8A7A66 : 0xFF4A2C14), Paint.Align.LEFT);
            boolean hasBadge = i == SLOT_SEED || i == SLOT_SAPLING || i == SLOT_BUCKET || i == SLOT_FOOD;
            if (hasBadge) {
                int n = i == SLOT_SEED ? game.seedCount(selectedSeed)
                        : (i == SLOT_SAPLING ? game.saplings[selectedSapling]
                        : (i == SLOT_BUCKET ? (game.hasBucket ? game.water : -1) : game.foodTotal()));
                if (n >= 0) {
                    float bx = r.right - dp(12f), by = (rt + rb) / 2f;
                    int bc = n <= 0 ? 0xFF9A9A9A
                            : (i == SLOT_SEED ? 0xFFE86A92
                            : (i == SLOT_SAPLING ? 0xFF5DA548
                            : (i == SLOT_BUCKET ? 0xFF4F9FDF : 0xFFE3A23C)));
                    p.setColor(bc);
                    cv.drawCircle(bx, by, dp(7.2f), p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1f));
                    p.setColor(0xFFFFFFFF);
                    cv.drawCircle(bx, by, dp(7.2f), p);
                    p.setStyle(Paint.Style.FILL);
                    tp.setTextSize(sp(8.2f));
                    tp.setTextAlign(Paint.Align.CENTER);
                    tp.setColor(0xFFFFFFFF);
                    tp.setShadowLayer(0, 0, 0, 0);
                    cv.drawText(n > 99 ? "99+" : String.valueOf(n), bx, baseY(tp, by), tp);
                }
            }
        }
        // 圆形交互键（使用手里拿着的物品）
        drawInteractButton(cv, now);

        // ---------- 右栏：底部动作按钮（商店/睡觉已改为必须去对应地点交互） ----------
        drawActionBtn(cv, actRects[0], art.icoChat, "说话", 0xFFE86A92, 0xFF8E3454, 0xFFFFFFFF);
        drawActionBtn(cv, actRects[1], art.icoBook, "图鉴", 0xFF4A90B8, 0xFF285A7A, 0xFFFFFFFF);
        if (retryVisible) {
            drawActionBtn(cv, retryRect, null, "让她重试", 0xFFF0556E, 0xFF7A1E30, 0xFFFFFFFF);
        }

        // ---------- 钓鱼提示条 ----------
        if (game.fishState != FarmGame.FISHING_IDLE) {
            boolean bite = game.fishState == FarmGame.FISHING_BITE;
            String msg = bite ? "咬钩了！快点右下交互键收竿！" : "等鱼儿上钩…（按右下交互键收竿）";
            tp.setTextSize(sp(12.5f));
            float twd = tp.measureText(msg) + dp(34), th = dp(28);
            float bx = mapX + mapSize / 2f, by = mapY + mapSize - dp(40);
            boolean blink = bite && ((now / 220) % 2 == 0);
            panel(cv, bx - twd / 2, by, twd, th, bite ? (blink ? 0xFFFFE27A : 0xFFFFC64C) : 0xFFF7E7C6, bite ? 0xFFB03020 : 0xFF7A4A2A);
            label(cv, msg, bx, by + th / 2, 12.5f, bite ? 0xFF7A1E10 : 0xFF4A3524);
        }

        // ---------- 虚拟摇杆（固定左下 / 动态左下） ----------
        if (overlay == OV_NONE) drawJoystick(cv);

        // ---------- 右上角：微信小程序式胶囊 ----------
        float rad = capRect.height() / 2f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        cv.drawRoundRect(capRect.left, capRect.top, capRect.right, capRect.bottom, rad, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1));
        p.setColor(0x40FFFFFF);
        cv.drawRoundRect(capRect.left, capRect.top, capRect.right, capRect.bottom, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
        float midX = capRect.centerX(), midY = capRect.centerY();
        p.setColor(0x44FFFFFF);
        cv.drawRect(midX - dp(0.5f), capRect.top + capRect.height() * 0.26f, midX + dp(0.5f), capRect.bottom - capRect.height() * 0.26f, p);
        // 左半：三个点
        p.setColor(0xFFFFFFFF);
        float dotR = dp(1.7f);
        cv.drawCircle(midX - dp(23), midY, dotR, p);
        cv.drawCircle(midX - dp(12.5f), midY, dotR, p);
        cv.drawCircle(midX - dp(2f), midY, dotR, p);
        // 右半：⊙
        float rx = (midX + capRect.right) / 2f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.7f));
        cv.drawCircle(rx, midY, dp(6.2f), p);
        p.setStyle(Paint.Style.FILL);
        cv.drawCircle(rx, midY, dp(2.6f), p);
    }

    private void drawJoystick(Canvas cv) {
        if (game == null) return;
        // 动态模式：未按下时不显示固定摇杆，在左下区域按住拖动时才在触点处出现
        if (joyMode == JOY_DYNAMIC && !joyActive) return;
        boolean on = joyActive;
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? 0x5A1E140C : 0x3A1E140C);
        cv.drawCircle(joyCx, joyCy, joyR, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.8f));
        p.setColor(on ? 0xCCFFF3D0 : 0x99FFF3D0);
        cv.drawCircle(joyCx, joyCy, joyR, p);
        p.setStrokeWidth(dp(1.1f));
        p.setColor(on ? 0x66FFF3D0 : 0x3CFFF3D0);
        cv.drawCircle(joyCx, joyCy, joyR * 0.52f, p);
        // 摇杆头：视觉上 360° 跟手，实际方向吸附 8 方向
        float kx = joyCx, ky = joyCy;
        if (on) {
            float dx = joyTouchX - joyCx, dy = joyTouchY - joyCy;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            float maxD = joyR - joyKnobR * 0.35f;
            if (d > maxD && d > 0.001f) { dx = dx / d * maxD; dy = dy / d * maxD; }
            kx += dx;
            ky += dy;
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55000000);
        cv.drawCircle(kx + dp(1), ky + dp(2), joyKnobR, p);
        p.setColor(on ? 0xFFF7E7C6 : 0xDDF7E7C6);
        cv.drawCircle(kx, ky, joyKnobR, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2f));
        p.setColor(0xFF7A4A2A);
        cv.drawCircle(kx, ky, joyKnobR, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66FFFFFF);
        cv.drawCircle(kx - dp(4), ky - dp(4.5f), dp(4.2f), p);
        // 固定模式常驻在屏幕左下角；动态模式仅在按住时绘于触点（不贴边裁字）
    }

    // ======================= 新手教程：小地图 + 目标高亮 =======================

    private void drawTutorialTarget(Canvas cv, long now) {
        if (tutTargetC < 0 || tutTargetC >= FarmGame.W || tutTargetR < 0 || tutTargetR >= FarmGame.H) return;
        float x = tutTargetC * cell, y = tutTargetR * cell;
        float pulse = (now % 900) / 900f;
        float len = cell * (0.26f + 0.06f * (float) Math.sin(pulse * Math.PI * 2));
        float th = Math.max(dp(2f), cell * 0.055f);
        drawCorner(cv, x, y, len, th, 0xFF6E3A12, dp(1.8f));
        drawCorner(cv, x, y, len, th, pulse < 0.5f ? 0xFFFFE066 : 0xFFFFB833, 0f);
    }

    private void drawTutorial(Canvas cv, long now) {
        if (game == null || tutorialStep < 0 || tutorialStep >= TUT_STEPS) return;
        panel(cv, tutorRect.left, tutorRect.top, tutorRect.width(), tutorRect.height(), 0xF8F9EFD8, 0xFFB8862E);

        // ---- 小地图 24×24 缩略 ----
        float ml = tutorMapRect.left, mt = tutorMapRect.top;
        float mw = tutorMapRect.width(), mh = tutorMapRect.height();
        float tw = mw / FarmGame.W, th = mh / FarmGame.H;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF3A2417);
        cv.drawRect(ml - dp(2), mt - dp(2), ml + mw + dp(2), mt + mh + dp(2), p);
        for (int r = 0; r < FarmGame.H; r++) {
            for (int c = 0; c < FarmGame.W; c++) {
                int col;
                if (game.base[r][c] == FarmGame.WATER) col = 0xFF4D9BD6;
                else if (game.base[r][c] == FarmGame.SOIL) col = game.watered[r][c] ? 0xFF5E3A20 : 0xFFA9743F;
                else if (game.base[r][c] == FarmGame.BLOCK) {
                    char k = game.blockKind[r][c];
                    if (k == FarmGame.BK_SHOP) col = 0xFFF2A23A;
                    else if (k == FarmGame.BK_HOUSE) col = 0xFFC95B44;
                    else if (k == FarmGame.BK_COTTAGE) col = 0xFFD078A0;
                    else if (k == FarmGame.BK_BUSH) col = game.bushReady(c, r) ? 0xFFC94A5A : 0xFF4E7A3C;
                    else if (k == FarmGame.BK_TREE) {
                        if (game.isFruitTree(c, r)) col = game.treeProgress[r][c] >= FarmGame.TREE_STAGE_FRUIT ? 0xFFE06A4A : 0xFF6E8F4A;
                        else col = 0xFF3F6B34;
                    }
                    else if (k == FarmGame.BK_INN) col = 0xFF7D6BC0;
                    else if (k == FarmGame.BK_FLOWERSHOP) col = 0xFFE88CA8;
                    else if (k == FarmGame.BK_FOUNTAIN) col = 0xFFA9DDF2;
                    else if (k == FarmGame.BK_SWING) col = 0xFFD7A45C;
                    else col = 0xFFB58C63;
                } else if (game.isTownTile(c, r)) col = 0xFFD8C28D;
                else if (game.isRoad(c, r)) col = 0xFFC8A26A;
                else col = 0xFF7C9A4A;
                p.setColor(col);
                cv.drawRect(ml + c * tw, mt + r * th, ml + (c + 1) * tw + 0.4f, mt + (r + 1) * th + 0.4f, p);
            }
        }
        // 玩家（黄点）/ 她（粉点）
        float ppx = ml + (pMv.x + 0.5f) * tw, ppy = mt + (pMv.y + 0.5f) * th;
        ppx = Math.max(ml + dp(2), Math.min(ml + mw - dp(2), ppx));
        ppy = Math.max(mt + dp(2), Math.min(mt + mh - dp(2), ppy));
        float pr = Math.max(dp(2.6f), tw * 1.05f);
        p.setColor(0xFF2A1A0E);
        cv.drawCircle(ppx, ppy, pr + dp(1.1f), p);
        p.setColor(0xFFFFF15A);
        cv.drawCircle(ppx, ppy, pr, p);
        float npx = ml + (nMv.x + 0.5f) * tw, npy = mt + (nMv.y + 0.5f) * th;
        p.setColor(0xFF2A1A0E);
        cv.drawCircle(npx, npy, pr * 0.72f + dp(0.8f), p);
        p.setColor(0xFFFF8DB0);
        cv.drawCircle(npx, npy, pr * 0.72f, p);
        // 目标红框闪烁
        if (tutTargetC >= 0 && tutTargetC < FarmGame.W && tutTargetR >= 0 && tutTargetR < FarmGame.H) {
            float tx0 = ml + tutTargetC * tw, ty0 = mt + tutTargetR * th;
            float tx1 = tx0 + tw, ty1 = ty0 + th;
            boolean bright = (now / 380) % 2 == 0;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.7f));
            p.setColor(bright ? 0xFFFF3B30 : 0xFFFFD23B);
            cv.drawRect(tx0 - dp(1.6f), ty0 - dp(1.6f), tx1 + dp(1.6f), ty1 + dp(1.6f), p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.4f));
        p.setColor(0xFF7A4A2A);
        cv.drawRect(ml, mt, ml + mw, mt + mh, p);
        p.setStyle(Paint.Style.FILL);

        // ---- 文字与跳过按钮 ----
        float tx0 = tutorMapRect.right + dp(8);
        float textW = tutorRect.right - dp(8) - tx0;
        text(cv, "新手教程 " + (tutorialStep + 1) + "/" + TUT_STEPS + " · " + tutorialTitle(tutorialStep),
                tx0, tutorRect.top + dp(17), 10.2f, 0xFFB03030, Paint.Align.LEFT);
        // 跳过按钮
        panel(cv, tutorSkipRect.left, tutorSkipRect.top, tutorSkipRect.width(), tutorSkipRect.height(),
                0xFFE05555, 0xFF7A1A1A);
        label(cv, "跳过", tutorSkipRect.centerX(), tutorSkipRect.centerY(), 9.5f, 0xFFFFFFFF);
        // 正文（最多 3 行）
        List<String> lines = wrap(tutorialDesc(tutorialStep), textW, 3);
        for (int i = 0; i < lines.size(); i++) {
            text(cv, lines.get(i), tx0, tutorRect.top + dp(35) + i * dp(14f), 10.2f, 0xFF4A3524, Paint.Align.LEFT);
        }
    }

    private Bitmap heldIcon() {
        if (game != null && game.fishState != FarmGame.FISHING_IDLE) return art.icoRod;
        switch (mode) {
            case MODE_TILL: return art.icoHoe;
            case MODE_WATER: return art.icoCan;
            case MODE_PLANT: return art.icoSeedBag;
            case MODE_FISH: return art.icoRod;
            case MODE_HARVEST: return art.icoBasket;
            case MODE_AXE: return art.icoAxe;
            case MODE_SAPLING: return selectedSapling == 1 ? art.icoApple : (selectedSapling == 2 ? art.bush : art.sprout);
            case MODE_BUCKET: return art.icoBucket;
            case MODE_STOVE: return art.icoStove;
            case MODE_LAMP: return art.lamp;
            case MODE_SWING: return art.swing;
            default: return null;
        }
    }

    private String heldActionLabel() {
        if (game.fishState == FarmGame.FISHING_BITE) return "收竿!";
        if (game.fishState == FarmGame.FISHING_CAST) return "收竿";
        switch (mode) {
            case MODE_TILL: return "开垦";
            case MODE_WATER: return "浇水";
            case MODE_PLANT: return "播种";
            case MODE_FISH: return "钓鱼";
            case MODE_HARVEST: return "收获";
            case MODE_AXE: return "砍/铲";
            case MODE_SAPLING: return selectedSapling == 1 ? "种果树" : (selectedSapling == 2 ? "种灌木" : "种树");
            case MODE_BUCKET: return "打水";
            case MODE_STOVE: return "摆灶台";
            case MODE_LAMP: return "摆路灯";
            case MODE_SWING: return "摆秋千";
            default: return "空手";
        }
    }

    private void drawInteractButton(Canvas cv, long now) {
        if (game == null) return;
        float cx = interactRect.centerX(), cy = interactRect.centerY();
        float R = Math.min(interactRect.width(), interactRect.height()) / 2f;
        boolean fishOn = game.fishState != FarmGame.FISHING_IDLE;
        boolean bite = game.fishState == FarmGame.FISHING_BITE;
        int fill, border, fg;
        if (bite) {
            boolean blink = ((now / 180) % 2 == 0);
            fill = blink ? 0xFFFFE066 : 0xFFFFB23C;
            border = 0xFFB03020;
            fg = 0xFF7A1E10;
        } else if (fishOn) {
            fill = 0xFF4F9AC0; border = 0xFF235064; fg = 0xFFFFFFFF;
        } else {
            switch (mode) {
                case MODE_TILL: fill = 0xFFC98A46; border = 0xFF5A3216; fg = 0xFFFFFFFF; break;
                case MODE_WATER: fill = 0xFF4F9FDF; border = 0xFF1F4F7A; fg = 0xFFFFFFFF; break;
                case MODE_PLANT: fill = 0xFF6FAE45; border = 0xFF2E5620; fg = 0xFFFFFFFF; break;
                case MODE_HARVEST: fill = 0xFFE3A23C; border = 0xFF7A4A12; fg = 0xFF3A2408; break;
                case MODE_FISH: fill = 0xFF4F93AE; border = 0xFF235064; fg = 0xFFFFFFFF; break;
                case MODE_AXE: fill = 0xFFB5653C; border = 0xFF5A2A14; fg = 0xFFFFFFFF; break;
                case MODE_SAPLING: fill = 0xFF4F9A52; border = 0xFF245224; fg = 0xFFFFFFFF; break;
                case MODE_BUCKET: fill = 0xFF4F9FDF; border = 0xFF1F4F7A; fg = 0xFFFFFFFF; break;
                case MODE_STOVE: fill = 0xFFB86A3C; border = 0xFF5A2A14; fg = 0xFFFFFFFF; break;
                case MODE_LAMP: fill = 0xFFD9A441; border = 0xFF6A4716; fg = 0xFF3A2408; break;
                case MODE_SWING: fill = 0xFFD7A45C; border = 0xFF6A4716; fg = 0xFF3A2408; break;
                default: fill = 0xFF6B5A40; border = 0xFF2E1A0C; fg = 0xFFF7E7C6; break;
            }
        }
        // 圆形按钮：投影 + 奶油外圈 + 深色描边 + 内填色
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        cv.drawCircle(cx + dp(1), cy + dp(2.4f), R, p);
        p.setColor(0xFFF7E7C6);
        cv.drawCircle(cx, cy, R, p);
        p.setColor(border);
        cv.drawCircle(cx, cy, R - dp(2.2f), p);
        p.setColor(fill);
        cv.drawCircle(cx, cy, R - dp(3.4f), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.1f));
        p.setColor(0x55FFFFFF);
        cv.drawCircle(cx, cy, R - dp(5.2f), p);
        p.setStyle(Paint.Style.FILL);
        Bitmap icon = heldIcon();
        String lbl = heldActionLabel();
        if (icon != null) {
            float ih = Math.min(dp(22), R * 0.78f);
            blit(cv, icon, cx - ih / 2f, cy - dp(14f), ih, ih);
            label(cv, lbl, cx, cy + dp(10.8f), 9.4f, fg);
        } else {
            label(cv, lbl, cx, cy, 10.5f, fg);
        }
    }

    private void drawBackpack(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, backpackRect.left, backpackRect.top, backpackRect.width(), backpackRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        float titleIconSize = dp(24);
        blit(cv, art.icoBackpack, backpackRect.left + dp(14), backpackRect.top + dp(8), titleIconSize, titleIconSize);
        tp.setTextSize(sp(14.5f));
        text(cv, "背包", backpackRect.left + dp(44), backpackRect.top + dp(26), 14.5f, 0xFF4A3524, Paint.Align.LEFT);
        // 金币
        String money = String.valueOf(game.money);
        tp.setTextSize(sp(12f));
        float mw = tp.measureText(money);
        blit(cv, art.icoCoin, bpCloseRect.left - dp(10) - mw - dp(22), backpackRect.top + dp(12), dp(19), dp(19));
        text(cv, money, bpCloseRect.left - dp(10), backpackRect.top + dp(26), 12f, 0xFF4A3524, Paint.Align.RIGHT);
        // 关闭
        panel(cv, bpCloseRect.left, bpCloseRect.top, bpCloseRect.width(), bpCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", bpCloseRect.centerX(), baseY(tp, bpCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        // 种子袋：4 种作物
        tp.setTextSize(sp(9.5f));
        text(cv, "种子袋（点一行拿在手上，播种）", backpackRect.left + dp(15), backpackRect.top + dp(47), 9.5f, 0xFF8A5A2A, Paint.Align.LEFT);
        for (int i = 0; i < 4; i++) {
            RectF r = bpSeedRects[i];
            boolean sel = mode == MODE_PLANT && selectedSeed == i;
            float cy = r.centerY();
            panel(cv, r.left, r.top, r.width(), r.height(), sel ? 0xFFFFF2CF : 0xFFF1E0BE, sel ? 0xFFE0A020 : 0xFFB8895A);
            float is = Math.min(dp(21), r.height() - dp(5));
            blit(cv, matureSprite(i), r.left + dp(7), cy - is / 2f, is, is);
            text(cv, FarmGame.CROP_NAMES[i] + "种子", r.left + dp(35), cy + sp(3.8f), 10.6f, 0xFF4A3524, Paint.Align.LEFT);
            tp.setTextSize(sp(9f));
            float nw = tp.measureText(FarmGame.CROP_NAMES[i] + "种子");
            text(cv, "长" + FarmGame.GROW_DAYS[i] + "天 · 卖" + FarmGame.SELL_PRICE[i] + "金",
                    r.left + dp(35) + nw + dp(9), cy + sp(3.5f), 9f, 0xFF8A6A4A, Paint.Align.LEFT);
            String stock = "×" + game.seeds[i];
            text(cv, stock, r.right - dp(58), cy + sp(3.8f), 10.6f, game.seeds[i] > 0 ? 0xFF4A3524 : 0xFFC0392B, Paint.Align.RIGHT);
            RectF btn = new RectF(r.right - dp(52), r.top + dp(3.5f), r.right - dp(6), r.bottom - dp(3.5f));
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), sel ? 0xFF5DA548 : 0xFFE86A92, sel ? 0xFF2E6A26 : 0xFF8E3454);
            label(cv, sel ? "手持" : "选种", btn.centerX(), btn.centerY(), 9f, 0xFFFFFFFF);
        }
        // 花种行：5 种花种共用一行，点这里自动换到下一种有库存的花种并拿在手上
        {
            RectF r = bpFlowerRect;
            float cy = r.centerY();
            int fs = FarmGame.CROP_NAMES.length;
            int selFi = FarmGame.isFlowerSeed(selectedSeed) ? selectedSeed - fs : -1;
            if (selFi < 0) {
                for (int k = 0; k < FarmGame.FLOWER_COUNT; k++) {
                    if (game.flowerSeeds[k] > 0) { selFi = k; break; }
                }
                if (selFi < 0) selFi = 0;
            }
            boolean sel = mode == MODE_PLANT && FarmGame.isFlowerSeed(selectedSeed) && selectedSeed - fs == selFi;
            panel(cv, r.left, r.top, r.width(), r.height(), sel ? 0xFFFFF2CF : 0xFFF4E7CB, sel ? 0xFFE0A020 : 0xFFB8895A);
            float is = Math.min(dp(20), r.height() - dp(4));
            blit(cv, art.flower[selFi], r.left + dp(8), cy - is / 2f, is, is);
            text(cv, "花种·" + FarmGame.FLOWER_NAMES[selFi], r.left + dp(34), cy + sp(3.8f), 10.2f, 0xFF4A3524, Paint.Align.LEFT);
            tp.setTextSize(sp(8.4f));
            float nw = tp.measureText("花种·" + FarmGame.FLOWER_NAMES[selFi]);
            String all = "（共5种，点按钮换）";
            text(cv, all, r.left + dp(34) + nw + dp(6), cy + sp(3.4f), 8.4f, 0xFF8A6A4A, Paint.Align.LEFT);
            int stockN = game.flowerSeeds[selFi];
            text(cv, "×" + stockN, r.right - dp(62), cy + sp(3.8f), 10.2f, stockN > 0 ? 0xFF4A3524 : 0xFFC0392B, Paint.Align.RIGHT);
            RectF btn = new RectF(r.right - dp(56), r.top + dp(3f), r.right - dp(5), r.bottom - dp(3f));
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), sel ? 0xFF5DA548 : 0xFFE86A92, sel ? 0xFF2E6A26 : 0xFF8E3454);
            label(cv, sel ? "换/手持" : "换种", btn.centerX(), btn.centerY(), 8.2f, 0xFFFFFFFF);
        }
        // 幼苗袋：普通树苗 / 果树苗 / 灌木种子
        tp.setTextSize(sp(9.5f));
        text(cv, "幼苗袋（点一行拿在手上，种在草地；灌木第1天开花、第2天结浆果）", backpackRect.left + dp(15), bpSaplingRects[0].top - dp(6), 9.5f, 0xFF8A5A2A, Paint.Align.LEFT);
        for (int i = 0; i < 3; i++) {
            RectF r = bpSaplingRects[i];
            boolean sel = mode == MODE_SAPLING && selectedSapling == i;
            float cy = r.centerY();
            panel(cv, r.left, r.top, r.width(), r.height(), sel ? 0xFFEAF6D8 : 0xFFF1E0BE, sel ? 0xFF5DA548 : 0xFFB8895A);
            float is = Math.min(dp(20), r.height() - dp(4));
            Bitmap sicon = i == 0 ? art.sprout : (i == 1 ? art.icoApple : art.bush);
            if (i == 2) blit(cv, sicon, r.left + dp(8), cy - is * 0.41f, is, is * 0.82f);
            else blit(cv, sicon, r.left + dp(8), cy - is / 2f, is, is);
            text(cv, FarmGame.SAPLING_NAMES[i], r.left + dp(35), cy + sp(3.8f), 10.6f, 0xFF4A3524, Paint.Align.LEFT);
            tp.setTextSize(sp(9f));
            float nw = tp.measureText(FarmGame.SAPLING_NAMES[i]);
            String desc = i == 0 ? "长2天成材 · 砍树得木头×" + FarmGame.CHOP_WOOD
                    : (i == 1 ? "第2天开花 · 第3天结果 · " + FarmGame.FRUIT_NAME + "卖" + FarmGame.FRUIT_SELL + "金"
                    : "第1天开花 · 第2天结" + FarmGame.BERRY_NAME + " · 卖" + FarmGame.BERRY_SELL + "金/颗");
            text(cv, desc, r.left + dp(35) + nw + dp(9), cy + sp(3.5f), 9f, 0xFF8A6A4A, Paint.Align.LEFT);
            String stock = "×" + game.saplings[i];
            text(cv, stock, r.right - dp(58), cy + sp(3.8f), 10.6f, game.saplings[i] > 0 ? 0xFF4A3524 : 0xFFC0392B, Paint.Align.RIGHT);
            RectF btn = new RectF(r.right - dp(52), r.top + dp(3.5f), r.right - dp(6), r.bottom - dp(3.5f));
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), sel ? 0xFF5DA548 : 0xFF6FAE45, sel ? 0xFF2E6A26 : 0xFF3E6A2A);
            label(cv, sel ? "手持" : "选苗", btn.centerX(), btn.centerY(), 9f, 0xFFFFFFFF);
        }
        // 底部三格：灶台 / 路灯 / 秋千
        {
            RectF r = bpStoveRect;
            float cy = r.centerY();
            boolean stock = game.stoveStock > 0;
            boolean placed = game.stoveC >= 0;
            panel(cv, r.left, r.top, r.width(), r.height(), stock || placed ? 0xFFFFF2CF : 0xFFF1E0BE, stock ? 0xFFE0A020 : 0xFFB8895A);
            float is = Math.min(dp(18), r.height() - dp(4));
            blit(cv, art.icoStove, r.left + dp(4), cy - is / 2f, is, is);
            String sname = stock ? "灶台×" + game.stoveStock : (placed ? "灶台·田" : "灶台·无");
            text(cv, fit(sname, r.width() - dp(28), 8.6f), r.left + dp(24), cy + sp(3.2f), 8.6f, 0xFF4A3524, Paint.Align.LEFT);
            RectF btn = new RectF(r.right - dp(38), r.top + dp(3), r.right - dp(3), r.bottom - dp(3));
            int bbg = stock ? 0xFF5DA548 : (placed ? 0xFFE3A23C : 0xFFB8AD9A);
            int bbd = stock ? 0xFF2E6A26 : (placed ? 0xFF7A4A12 : 0xFF7A6A55);
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
            label(cv, stock ? "摆" : (placed ? "做" : "买"), btn.centerX(), btn.centerY(), 8.2f, stock || placed ? 0xFFFFFFFF : 0xFFF0E8DC);
        }
        {
            RectF r = bpLampRect;
            float cy = r.centerY();
            boolean stock = game.lampStock > 0;
            panel(cv, r.left, r.top, r.width(), r.height(), stock ? 0xFFFFF2CF : 0xFFF1E0BE, stock ? 0xFFE0A020 : 0xFFB8895A);
            float is = Math.min(dp(18), r.height() - dp(4));
            blit(cv, art.lamp, r.left + dp(5), cy - is / 2f, is, is);
            String lname = "路灯×" + game.lampStock + "/" + game.placedLampCount();
            text(cv, fit(lname, r.width() - dp(28), 8.6f), r.left + dp(24), cy + sp(3.2f), 8.6f, 0xFF4A3524, Paint.Align.LEFT);
            RectF btn = new RectF(r.right - dp(38), r.top + dp(3), r.right - dp(3), r.bottom - dp(3));
            int bbg = stock ? 0xFFE3A23C : 0xFFB8AD9A;
            int bbd = stock ? 0xFF7A4A12 : 0xFF7A6A55;
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
            label(cv, stock ? "摆" : "买", btn.centerX(), btn.centerY(), 8.2f, stock ? 0xFFFFFFFF : 0xFFF0E8DC);
        }
        {
            RectF r = bpSwingRect;
            float cy = r.centerY();
            boolean stock = game.swingStock > 0;
            panel(cv, r.left, r.top, r.width(), r.height(), stock ? 0xFFFFF2CF : 0xFFF1E0BE, stock ? 0xFFE0A020 : 0xFFB8895A);
            float is = Math.min(dp(18), r.height() - dp(4));
            blit(cv, art.swing, r.left + dp(4), cy - is / 2f, is, is);
            String gname = "秋千×" + game.swingStock + "/" + game.placedSwingCount();
            text(cv, fit(gname, r.width() - dp(28), 8.6f), r.left + dp(24), cy + sp(3.2f), 8.6f, 0xFF4A3524, Paint.Align.LEFT);
            RectF btn = new RectF(r.right - dp(38), r.top + dp(3), r.right - dp(3), r.bottom - dp(3));
            int bbg = stock ? 0xFF5DA548 : 0xFFB8AD9A;
            int bbd = stock ? 0xFF2E6A26 : 0xFF7A6A55;
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
            label(cv, stock ? "摆" : "买", btn.centerX(), btn.centerY(), 8.2f, stock ? 0xFFFFFFFF : 0xFFF0E8DC);
        }
        // 仓库与鱼篓摘要
        float sy = bpSaplingRects[2].bottom + dp(14);
        StringBuilder sb = new StringBuilder("仓库：");
        for (int i = 0; i < 4; i++) {
            if (i > 0) sb.append(" ");
            sb.append(FarmGame.CROP_NAMES[i]).append("×").append(game.crops[i]);
        }
        text(cv, sb.toString(), backpackRect.left + dp(15), sy, 9.2f, 0xFF4A3524, Paint.Align.LEFT);
        String line2 = "木头×" + game.wood + "  " + FarmGame.FRUIT_NAME + "×" + game.fruit
                + "  " + FarmGame.BERRY_NAME + "×" + game.berry
                + "  清水×" + game.water + "  柴火×" + game.firewood + "  食物×" + game.foodTotal();
        text(cv, fit(line2, backpackRect.width() - dp(28), 8.8f), backpackRect.left + dp(15), sy + dp(12.5f), 8.8f, 0xFF4A3524, Paint.Align.LEFT);
        String line3 = "鱼篓" + game.fishCount() + "  鱼竿：" + (game.hasRod ? game.rodShortName() : "未买")
                + "  斧子：" + (game.hasAxe ? "有" : "无") + "  水桶：" + (game.hasBucket ? "有" : "无")
                + "  秋千" + game.swingStock + "/" + game.placedSwingCount()
                + "  花束：" + game.bouquets.size() + "种  已送" + game.bouquetsGiven;
        text(cv, fit(line3, backpackRect.width() - dp(28), 8.4f), backpackRect.left + dp(15), sy + dp(25f), 8.4f, 0xFF4A3524, Paint.Align.LEFT);
        text(cv, fit("花种在花店买、耕地种；花店可包花束送她；秋千在小镇商店买，点秋千可选自己荡/一起荡；路灯/秋千/灶台在农场空草地摆", backpackRect.width() - dp(28), 7.9f),
                backpackRect.left + dp(15), backpackRect.bottom - dp(21), 7.9f, 0xFF8A6A4A, Paint.Align.LEFT);
        text(cv, fit("右下圆键：锄地/播种/浇水/种树/摆灶台/摆路灯/摆秋千默认脚底下；收获/砍树/钓鱼/打水/烹饪自动找附近；雨天户外潮湿移速-15%", backpackRect.width() - dp(28), 7.9f),
                backpackRect.left + dp(15), backpackRect.bottom - dp(8), 7.9f, 0xFF8A6A4A, Paint.Align.LEFT);
    }

    private void drawActionBtn(Canvas cv, RectF r, Bitmap icon, String text, int bg, int border, int fg) {
        panel(cv, r.left, r.top, r.width(), r.height(), bg, border);
        boolean compact = r.height() < dp(30);
        float ih = r.height() * (compact ? 0.66f : 0.62f);
        float tx = r.centerX();
        if (icon != null) {
            blit(cv, icon, r.left + (compact ? dp(7) : dp(9)), r.centerY() - ih / 2f, ih, ih);
            tx = r.centerX() + (compact ? dp(7) : dp(8));
        }
        float fs = compact ? 10.8f : 12.5f;
        tp.setTextSize(sp(fs));
        float by = baseY(tp, r.centerY());
        text(cv, text, tx, by, fs, fg, Paint.Align.CENTER);
    }

    private List<String> wrapChat(String s, float maxW, float sizeSp) {
        List<String> lines = new ArrayList<String>();
        if (s == null) s = "";
        tp.setTextSize(sp(sizeSp));
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\n') {
                lines.add(cur.toString());
                cur.setLength(0);
                continue;
            }
            cur.append(ch);
            if (tp.measureText(cur.toString()) > maxW) {
                cur.setLength(cur.length() - 1);
                lines.add(cur.toString());
                cur.setLength(0);
                cur.append(ch);
            }
        }
        if (cur.length() > 0 || lines.isEmpty()) lines.add(cur.toString());
        return lines;
    }

    private List<String> wrap(String s, float maxW, int maxLines) {
        List<String> lines = new ArrayList<String>();
        if (s == null) s = "";
        tp.setTextSize(sp(11f));
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\n') {
                lines.add(cur.toString());
                cur.setLength(0);
                if (lines.size() >= maxLines) break;
                continue;
            }
            cur.append(ch);
            if (tp.measureText(cur.toString()) > maxW) {
                cur.setLength(cur.length() - 1);
                lines.add(cur.toString());
                cur.setLength(0);
                cur.append(ch);
                if (lines.size() >= maxLines) break;
            }
        }
        if (lines.size() < maxLines && cur.length() > 0) lines.add(cur.toString());
        if (lines.size() == maxLines && cur.length() > 0 && !s.endsWith(cur.toString())) {
            String last = lines.get(maxLines - 1);
            if (last.length() > 1) last = last.substring(0, last.length() - 1);
            lines.set(maxLines - 1, last + "…");
        }
        return lines;
    }

    // ---------- 农舍日记弹窗 ----------

    private void drawDiary(Canvas cv) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xB2100804);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        float x = diaryRect.left, y = diaryRect.top, rw = diaryRect.width(), rh = diaryRect.height();
        // 投影 + 纸面
        p.setColor(0x55000000);
        cv.drawRoundRect(x + dp(4), y + dp(6), x + rw + dp(4), y + rh + dp(6), dp(12), dp(12), p);
        p.setColor(0xFF6B3F22);
        cv.drawRoundRect(x - dp(3), y - dp(3), x + rw + dp(3), y + rh + dp(3), dp(12), dp(12), p);
        p.setColor(0xFFFBF1DC);
        cv.drawRoundRect(x, y, x + rw, y + rh, dp(10), dp(10), p);
        // 顶部纸带
        p.setColor(0xFFE8D5AE);
        cv.drawRoundRect(x, y, x + rw, y + dp(46), dp(10), dp(10), p);
        p.setColor(0xFFE8D5AE);
        cv.drawRect(x, y + dp(34), x + rw, y + dp(46), p);
        p.setColor(0xFFC9A66B);
        cv.drawRect(x, y + dp(46), x + rw, y + dp(47.5f), p);
        // 标题与副标题
        label(cv, "农舍日记", x + rw / 2f, y + dp(20), 15.5f, 0xFF5A341C);
        label(cv, fit("每次回农舍点床睡觉，自动记下当天的简短统计（最新在最上面 · 最多保留30条）", rw - dp(88), 8.0f),
                x + rw / 2f, y + dp(37), 8.0f, 0xFF8A6A4A);
        // 关闭按钮
        p.setColor(0xFF8A3B2A);
        cv.drawRoundRect(diaryCloseRect.left, diaryCloseRect.top, diaryCloseRect.right, diaryCloseRect.bottom, dp(7), dp(7), p);
        p.setColor(0xFF5A2418);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.4f));
        cv.drawRoundRect(diaryCloseRect.left, diaryCloseRect.top, diaryCloseRect.right, diaryCloseRect.bottom, dp(7), dp(7), p);
        p.setStyle(Paint.Style.FILL);
        label(cv, "×", diaryCloseRect.centerX(), diaryCloseRect.centerY() - dp(0.6f), 13.5f, 0xFFFFF2E0);

        // 纸面横线（像笔记本）
        float bodyTop = y + dp(54);
        float bodyBottom = y + rh - dp(28);
        p.setColor(0x22C9A66B);
        for (float ly = bodyTop + dp(14); ly < bodyBottom; ly += dp(17)) {
            cv.drawRect(x + dp(16), ly, x + rw - dp(16), ly + dp(1), p);
        }
        float tx = x + dp(22), tw = rw - dp(44);
        float fs = 9.4f;
        float lineH = sp(fs) * 1.44f;
        if (game.diary == null || game.diary.isEmpty()) {
            label(cv, "还没有日记。", x + rw / 2f, (bodyTop + bodyBottom) / 2f - dp(10), 12.0f, 0xFF8A6A4A);
            label(cv, "今晚回农舍，点床睡一觉，这里就会记下今天做了什么。", x + rw / 2f, (bodyTop + bodyBottom) / 2f + dp(10), 9.6f, 0xFF9A7A58);
        } else {
            cv.save();
            cv.clipRect(x + dp(8), bodyTop, x + rw - dp(8), bodyBottom);
            float cy = bodyTop + dp(4);
            boolean first = true;
            for (int i = 0; i < game.diary.size(); i++) {
                String entry = game.diary.get(i);
                List<String> lines = wrapChat(entry, tw, fs);
                float blockH = lines.size() * lineH + dp(11);
                if (cy + blockH > bodyBottom - dp(2)) break;
                // 每条前面一个小书签点
                p.setColor(i == 0 ? 0xFFD9534F : 0xFFC9A66B);
                cv.drawRoundRect(x + dp(12), cy + dp(3), x + dp(16.5f), cy + dp(3) + lineH * 0.72f, dp(1.5f), dp(1.5f), p);
                for (int j = 0; j < lines.size(); j++) {
                    String line = lines.get(j);
                    int color = j == 0 ? 0xFF5A341C : 0xFF6B4A2E;
                    float base = cy + dp(3) + j * lineH + sp(fs) * 0.96f;
                    text(cv, line, tx, base, j == 0 ? fs + 0.4f : fs, color, Paint.Align.LEFT);
                }
                cy += blockH;
                if (!first) {
                    p.setColor(0x33B9905A);
                    cv.drawRect(x + dp(20), cy - dp(5), x + rw - dp(20), cy - dp(4), p);
                }
                first = false;
            }
            cv.restore();
        }
        // 底部提示
        label(cv, "点右上角 × 关闭", x + rw / 2f, y + rh - dp(13), 8.2f, 0xFF9A7A58);
    }

    // ---------- 商店 ----------

    private void drawShop(Canvas cv, long now) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, shopRect.left, shopRect.top, shopRect.width(), shopRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        boolean harbor = shopType == 1;
        // 标题
        blit(cv, harbor ? art.harborShop : art.icoShop, shopRect.left + dp(12), shopRect.top + dp(8), dp(30), dp(30));
        tp.setTextSize(sp(15f));
        text(cv, harbor ? "港口渔具店" : "小镇商店", shopRect.left + dp(48), shopRect.top + dp(28), 15f, 0xFF4A3524, Paint.Align.LEFT);
        // 金币
        String money = String.valueOf(game.money);
        tp.setTextSize(sp(12.5f));
        float mw = tp.measureText(money);
        blit(cv, art.icoCoin, shopCloseRect.left - dp(12) - mw - dp(22), shopRect.top + dp(13), dp(20), dp(20));
        text(cv, money, shopCloseRect.left - dp(12), shopRect.top + dp(28), 12.5f, 0xFF4A3524, Paint.Align.RIGHT);
        // 关闭按钮
        panel(cv, shopCloseRect.left, shopCloseRect.top, shopCloseRect.width(), shopCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", shopCloseRect.centerX(), baseY(tp, shopCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        // Tab
        String[] tabs = harbor ? new String[]{"鱼竿", "饵料", "工具", "收鱼"} : new String[]{"买", "卖"};
        for (int i = 0; i < tabs.length; i++) drawTab(cv, tabRects[i], tabs[i], shopTab == i);
        // 行
        for (ShopRow sr : shopRows) {
            drawShopRow(cv, sr);
        }
        String note;
        if (!harbor) {
            note = shopTab == 0 ? "斧子砍树得柴火 · 水桶打清水 · 灶台做饭 · 路灯(80金)照明 · 秋千(150金)自己或和她一起荡"
                    : "回收作物/木头/苹果/浆果；鱼获请去港口渔具店「收鱼」按品级卖；花种/花束请去小镇广场西南角的花店";
        } else if (shopTab == 0) note = "鱼竿越来越好：咬钩窗口更长、稀有鱼概率更高（抽到后自动换上）";
        else if (shopTab == 1) note = "选中饵料后每次抛竿消耗 1 份；可在右下「图鉴→饵料」切换或取消挂饵";
        else if (shopTab == 2) note = "钓鱼工具买断后永久生效：抄网 / 探鱼器 / 保温箱";
        else note = "按品级一键卖光鱼篓（保温箱 +25% 已计入）；池塘最高史诗，传说/神话来自港口海钓";
        float noteFs = 8.5f;
        tp.setTextSize(sp(noteFs));
        String noteShow = fit(note, shopRect.width() - dp(24), noteFs);
        text(cv, noteShow, shopRect.centerX(), shopRect.bottom - dp(8), noteFs, 0xFF8A6A4A, Paint.Align.CENTER);
    }

    private String fit(String s, float maxW, float fs) {
        if (s == null) return "";
        tp.setTextSize(sp(fs));
        if (tp.measureText(s) <= maxW) return s;
        String ell = "…";
        for (int i = s.length() - 1; i > 0; i--) {
            String t = s.substring(0, i) + ell;
            if (tp.measureText(t) <= maxW) return t;
        }
        return ell;
    }

    private int rarityInk(int rarity) {
        switch (rarity) {
            case FarmGame.R_GOOD: return 0xFF2E7D32;
            case FarmGame.R_FINE: return 0xFF1E5FA8;
            case FarmGame.R_EPIC: return 0xFF6A2F9A;
            case FarmGame.R_LEGEND: return 0xFF9A6B00;
            case FarmGame.R_MYTH: return 0xFFB82820;
            default: return 0xFF4A3524;
        }
    }

    private void drawTab(Canvas cv, RectF r, String s, boolean sel) {
        panel(cv, r.left, r.top, r.width(), r.height(), sel ? 0xFFE05555 : 0xFFE6CFA6, sel ? 0xFF8A2A2A : 0xFF8A6A4A);
        label(cv, s, r.centerX(), r.centerY(), 12f, sel ? 0xFFFFFFFF : 0xFF5A3A1E);
    }

    private void drawShopRow(Canvas cv, ShopRow sr) {
        RectF r = sr.row, b = sr.btn;
        float cy = r.centerY();
        float is = Math.min(dp(24), r.height() - dp(2));
        Bitmap icon;
        String name, desc, own;
        boolean btnOn = true;
        String btnTxt;
        int btnBg = 0xFFE86A92, btnBorder = 0xFF8E3454;
        // 行底色（隔行稍深）
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x14000000);
        cv.drawRect(r.left, r.bottom - dp(1), r.right, r.bottom, p);

        int nameColor = 0xFF4A3524;
        if (sr.kind == 0) {
            icon = art.icoRod;
            if (game.hasRod) {
                name = "竹制鱼竿"; desc = "已有" + game.rodName() + " · 升级去港口渔具店"; own = ""; btnTxt = "已有"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                name = "竹制鱼竿"; desc = "基础鱼竿 · 咬钩窗口2.3秒"; own = FarmGame.ROD_COSTS[0] + " 金"; btnTxt = "买";
                if (game.money < FarmGame.ROD_COSTS[0]) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            }
        } else if (sr.kind == 1) {
            int i = sr.idx;
            icon = matureSprite(i);
            name = FarmGame.CROP_NAMES[i] + "种子";
            desc = FarmGame.SEED_COST[i] + "金 · 长" + FarmGame.GROW_DAYS[i] + "天 · 卖" + FarmGame.SELL_PRICE[i] + "金";
            own = "已有 " + game.seeds[i];
            btnTxt = "买1";
            if (game.money < FarmGame.SEED_COST[i]) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
        } else if (sr.kind == 2) {
            int i = sr.idx;
            icon = matureSprite(i);
            name = FarmGame.CROP_NAMES[i];
            desc = "卖 " + FarmGame.SELL_PRICE[i] + " 金/个";
            own = "仓库 " + game.crops[i];
            btnTxt = "卖1";
            if (game.crops[i] <= 0) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5F9EE0; btnBorder = 0xFF2E5E96; }
        } else if (sr.kind == 4) {
            icon = art.icoSprinkler;
            if (game.hasSprinkler) {
                name = "自动浇水机"; desc = "每天早晨自动浇满所有耕地（已装在田边）"; own = ""; btnTxt = "已有"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                name = "自动浇水机"; desc = "每天早晨自动浇满所有耕地"; own = FarmGame.SPRINKLER_COST + " 金"; btnTxt = "买";
                if (game.money < FarmGame.SPRINKLER_COST) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            }
        } else if (sr.kind == 6) {
            icon = art.icoAxe;
            if (game.hasAxe) {
                name = "斧子"; desc = "已拥有：砍树得木头×" + FarmGame.CHOP_WOOD + "、柴火×" + FarmGame.CHOP_FIREWOOD + "，也能铲除灌木得浆果×" + FarmGame.BUSH_CLEAR_BERRY; own = ""; btnTxt = "已有"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                name = "斧子"; desc = "砍树得木头×" + FarmGame.CHOP_WOOD + "、柴火×" + FarmGame.CHOP_FIREWOOD + "，也能铲除灌木得浆果×" + FarmGame.BUSH_CLEAR_BERRY; own = FarmGame.AXE_COST + " 金"; btnTxt = "买";
                if (game.money < FarmGame.AXE_COST) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            }
        } else if (sr.kind == 7) {
            int i = sr.idx;
            icon = i == 0 ? art.sprout : (i == 1 ? art.icoApple : art.bush);
            name = FarmGame.SAPLING_NAMES[i];
            desc = i == 0 ? "种草地 · 长2天成材 · 砍树得木头×" + FarmGame.CHOP_WOOD
                    : (i == 1 ? "种草地 · 第2天开花 · 第3天结果 · " + FarmGame.FRUIT_NAME + "卖" + FarmGame.FRUIT_SELL + "金"
                    : "种草地 · 第1天开花 · 第2天结浆果×" + FarmGame.BUSH_HARVEST_BERRY + " · 卖" + FarmGame.BERRY_SELL + "金/颗");
            own = "已有 " + game.saplings[i];
            btnTxt = "买1";
            if (game.money < FarmGame.SAPLING_COST[i]) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5DA548; btnBorder = 0xFF2E6A26; }
        } else if (sr.kind == 10) {
            icon = art.icoBerry;
            name = FarmGame.BERRY_NAME;
            desc = "卖 " + FarmGame.BERRY_SELL + " 金/颗（用收获篮采灌木，或斧子铲除灌木获得）";
            own = "仓库 " + game.berry;
            btnTxt = "卖1";
            if (game.berry <= 0) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5F9EE0; btnBorder = 0xFF2E5E96; }
        } else if (sr.kind == 8) {
            icon = art.icoWood;
            name = "木头";
            desc = "卖 " + FarmGame.WOOD_SELL + " 金/个（砍树获得）";
            own = "仓库 " + game.wood;
            btnTxt = "卖1";
            if (game.wood <= 0) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5F9EE0; btnBorder = 0xFF2E5E96; }
        } else if (sr.kind == 9) {
            icon = art.icoApple;
            name = FarmGame.FRUIT_NAME;
            desc = "卖 " + FarmGame.FRUIT_SELL + " 金/个（果树结果）";
            own = "仓库 " + game.fruit;
            btnTxt = "卖1";
            if (game.fruit <= 0) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5F9EE0; btnBorder = 0xFF2E5E96; }
        } else if (sr.kind == 11) {
            icon = art.icoBucket;
            if (game.hasBucket) {
                name = "水桶"; desc = "已拥有：在农场池塘边拿水桶按右下圆键，一次打满清水×" + FarmGame.BUCKET_CAP; own = ""; btnTxt = "已有"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                name = "水桶"; desc = "农场池塘边打清水×" + FarmGame.BUCKET_CAP + "，做汤做菜要用"; own = FarmGame.BUCKET_COST + " 金"; btnTxt = "买";
                if (game.money < FarmGame.BUCKET_COST) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
                else { btnBg = 0xFF4F9FDF; btnBorder = 0xFF1F4F7A; }
            }
        } else if (sr.kind == 12) {
            icon = art.icoStove;
            if (game.stoveC >= 0) {
                name = "灶台"; desc = "已摆放在农场草地上，点灶台就能开火做饭"; own = ""; btnTxt = "已有"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else if (game.stoveStock > 0) {
                name = "灶台"; desc = "已买在背包里：打开背包点「灶台」摆到农场空草地"; own = ""; btnTxt = "待摆"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                name = "灶台"; desc = "买后摆农场空草地，用作物/鱼/清水做菜（耗柴火）"; own = FarmGame.STOVE_COST + " 金"; btnTxt = "买";
                if (game.money < FarmGame.STOVE_COST) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
                else { btnBg = 0xFFB86A3C; btnBorder = 0xFF5A2A14; }
            }
        } else if (sr.kind == 13) {
            icon = art.lamp;
            name = "路灯";
            desc = "摆农场空草地 · 夜晚照亮一大片 · 可摆多盏";
            own = "有" + game.lampStock + "盏 · " + FarmGame.LAMP_COST + "金";
            btnTxt = "买1";
            if (game.money < FarmGame.LAMP_COST) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFFE3A23C; btnBorder = 0xFF7A4A12; }
        } else if (sr.kind == 14) {
            icon = art.swing;
            name = "秋千";
            desc = "摆农场空草地 · 点它可选自己荡或和伴侣一起荡";
            own = "有" + game.swingStock + "个 · " + FarmGame.SWING_COST + "金";
            btnTxt = "买1";
            if (game.money < FarmGame.SWING_COST) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5DA548; btnBorder = 0xFF2E6A26; }
        } else if (sr.kind == 20) {
            int tier = Math.max(0, Math.min(FarmGame.ROD_NAMES.length - 1, sr.idx));
            icon = art.icoRod;
            name = FarmGame.ROD_NAMES[tier];
            desc = FarmGame.ROD_DESCS[tier];
            if (game.ownsRodTier(tier)) {
                boolean cur = tier == game.currentRodTier();
                own = cur ? "使用中" : "已拥有"; btnTxt = cur ? "当前" : "已有";
                btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                own = FarmGame.ROD_COSTS[tier] + " 金";
                btnTxt = game.hasRod ? "升级" : "买";
                if (game.money < FarmGame.ROD_COSTS[tier]) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
                else { btnBg = 0xFF5DA548; btnBorder = 0xFF2E6A26; }
            }
        } else if (sr.kind == 21) {
            int type = Math.max(0, Math.min(FarmGame.BAIT_NAMES.length - 1, sr.idx));
            icon = art.icoBait;
            name = FarmGame.BAIT_NAMES[type];
            desc = FarmGame.BAIT_DESCS[type];
            own = "有" + game.baits[type] + " · " + FarmGame.BAIT_PRICES[type] + "金";
            btnTxt = "买1";
            if (game.money < FarmGame.BAIT_PRICES[type]) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFFE3A23C; btnBorder = 0xFF7A4A12; }
        } else if (sr.kind == 22) {
            int ti = Math.max(0, Math.min(FarmGame.TOOL_NAMES.length - 1, sr.idx));
            icon = ti == FarmGame.TOOL_NET ? art.icoNet : (ti == FarmGame.TOOL_FINDER ? art.icoFinder : art.icoCooler);
            name = FarmGame.TOOL_NAMES[ti];
            desc = FarmGame.TOOL_DESCS[ti];
            if (game.hasTool(ti)) {
                own = "已拥有"; btnTxt = "已有"; btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55;
            } else {
                own = FarmGame.TOOL_COSTS[ti] + " 金"; btnTxt = "买";
                if (game.money < FarmGame.TOOL_COSTS[ti]) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
                else { btnBg = 0xFF5DA548; btnBorder = 0xFF2E6A26; }
            }
        } else if (sr.kind == 23) {
            int rarity = Math.max(0, Math.min(FarmGame.RARITY_NAMES.length - 1, sr.idx));
            icon = art.fishTier[rarity];
            int cnt = game.fishCountByRarity(rarity);
            int val = game.fishValueByRarity(rarity);
            name = "【" + FarmGame.RARITY_NAMES[rarity] + "】鱼";
            nameColor = rarityInk(rarity);
            desc = "鱼篓 " + cnt + " 条" + (cnt > 0 ? " · 卖光得 " + val + " 金" : " · 暂无");
            own = "";
            btnTxt = "卖光";
            if (cnt <= 0) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5F9EE0; btnBorder = 0xFF2E5E96; }
        } else {
            icon = art.icoFish;
            int cnt = game.fishCount();
            name = "全部鱼获";
            desc = "一键卖光鱼篓里所有鱼";
            own = cnt > 0 ? "共" + cnt + "条" : "空";
            btnTxt = "全卖";
            if (cnt <= 0) { btnOn = false; btnBg = 0xFFB8AD9A; btnBorder = 0xFF7A6A55; }
            else { btnBg = 0xFF5F9EE0; btnBorder = 0xFF2E5E96; }
        }
        if (sr.kind == 23) blit(cv, icon, r.left + dp(3), cy - is * 0.36f, is * 1.12f, is * 0.78f);
        else blit(cv, icon, r.left + dp(4), cy - is / 2f, is, is);
        float tx = r.left + dp(4) + is * 1.2f + dp(4);
        boolean compact = r.height() < dp(26);
        float nameFs = compact ? 10.2f : 11f, descFs = compact ? 8.4f : 9f, ownFs = compact ? 9f : 9.5f;
        tp.setTextSize(sp(nameFs));
        text(cv, name, tx, cy + sp(nameFs * 0.35f), nameFs, nameColor, Paint.Align.LEFT);
        float nw = tp.measureText(name);
        float ownW = 0;
        tp.setTextSize(sp(ownFs));
        if (!own.isEmpty()) ownW = tp.measureText(own);
        float descX = tx + nw + dp(6);
        float descMax = b.left - dp(5) - (own.isEmpty() ? 0 : ownW + dp(6)) - descX - dp(2);
        String descShow = fit(desc, Math.max(dp(20), descMax), descFs);
        text(cv, descShow, descX, cy + sp(descFs * 0.35f), descFs, 0xFF8A6A4A, Paint.Align.LEFT);
        text(cv, own, b.left - dp(5), cy + sp(ownFs * 0.35f), ownFs, 0xFF7A5A3A, Paint.Align.RIGHT);
        panel(cv, b.left, b.top, b.width(), b.height(), btnBg, btnBorder);
        label(cv, btnTxt, b.centerX(), b.centerY(), compact ? 8.8f : 9.5f, btnOn ? 0xFFFFFFFF : 0xFFF0E8DC);
    }

    // ---------- 花店面板 ----------

    private void drawFlowerShop(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, flowerRect.left, flowerRect.top, flowerRect.width(), flowerRect.height(), 0xFFFBEEDF, 0xFF8A4A62);
        blit(cv, art.flowerShop, flowerRect.left + dp(12), flowerRect.top + dp(7), dp(32), dp(32));
        text(cv, "花店", flowerRect.left + dp(50), flowerRect.top + dp(28), 15f, 0xFF5A3244, Paint.Align.LEFT);
        // 金币
        String money = String.valueOf(game.money);
        tp.setTextSize(sp(12.5f));
        float mw = tp.measureText(money);
        blit(cv, art.icoCoin, flowerCloseRect.left - dp(12) - mw - dp(22), flowerRect.top + dp(13), dp(20), dp(20));
        text(cv, money, flowerCloseRect.left - dp(12), flowerRect.top + dp(28), 12.5f, 0xFF4A3524, Paint.Align.RIGHT);
        // 关闭
        panel(cv, flowerCloseRect.left, flowerCloseRect.top, flowerCloseRect.width(), flowerCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", flowerCloseRect.centerX(), baseY(tp, flowerCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        // 标签
        String[] tabs = {"买花种", "包花束", "花束"};
        for (int i = 0; i < 3; i++) drawTab(cv, flowerTabRects[i], tabs[i], flowerTab == i);

        if (flowerTab == 0) {
            for (int i = 0; i < FarmGame.FLOWER_COUNT; i++) {
                RectF r = flowerSeedRects[i];
                float cy = r.centerY();
                panel(cv, r.left, r.top, r.width(), r.height(), 0xFFFFF6EA, 0xFFC79AAE);
                float is = Math.min(dp(28), r.height() - dp(6));
                blit(cv, art.flower[i], r.left + dp(10), cy - is / 2f, is, is);
                float tx = r.left + dp(12) + is + dp(8);
                text(cv, FarmGame.FLOWER_NAMES[i] + "种子", tx, cy + sp(4.2f), 11.6f, 0xFF4A3524, Paint.Align.LEFT);
                tp.setTextSize(sp(11.6f));
                float nw = tp.measureText(FarmGame.FLOWER_NAMES[i] + "种子");
                String desc = FarmGame.FLOWER_SEED_COST[i] + "金 · 长" + FarmGame.FLOWER_DAYS[i] + "天 · 开花可包花束";
                RectF btn = new RectF(r.right - dp(56), r.top + dp(7), r.right - dp(7), r.bottom - dp(7));
                text(cv, fit(desc, btn.left - dp(7) - (tx + nw + dp(8)), 9f), tx + nw + dp(8), cy + sp(3.8f), 9f, 0xFF8A6A4A, Paint.Align.LEFT);
                text(cv, "已有 " + game.flowerSeeds[i], btn.left - dp(7), cy + sp(3.8f), 9.4f, 0xFF6A4A3A, Paint.Align.RIGHT);
                boolean can = game.money >= FarmGame.FLOWER_SEED_COST[i];
                panel(cv, btn.left, btn.top, btn.width(), btn.height(), can ? 0xFFE86A92 : 0xFFB8AD9A, can ? 0xFF8E3454 : 0xFF7A6A55);
                label(cv, "买1", btn.centerX(), btn.centerY(), 10.5f, can ? 0xFFFFFFFF : 0xFFF0E8DC);
            }
            label(cv, "点一行买 1 袋花种 · 种在耕地里每天浇水，开花后用收获篮收下花朵", flowerRect.centerX(), flowerRect.bottom - dp(10), 8.8f, 0xFF8A6A4A);
        } else if (flowerTab == 1) {
            // 顶部：花束预览名 / 提示
            String preview;
            if (bouquetSelN == 0) {
                preview = "点下面的花放进花束（1～3 朵，任意搭配都能包）";
            } else {
                String key = FarmGame.bouquetKey(bouquetSel, bouquetSelN);
                preview = "将做成「" + FarmGame.bouquetName(key) + "」";
            }
            float headY = flowerRect.top + dp(74);
            label(cv, fit(preview, flowerRect.width() - dp(30), 10.2f), flowerRect.centerX(), headY, 10.2f, 0xFF6A3A4E);
            // 3 个花槽
            for (int i = 0; i < FarmGame.BOUQUET_MAX_FLOWERS; i++) {
                RectF r = flowerSlotRects[i];
                boolean filled = i < bouquetSelN;
                panel(cv, r.left, r.top, r.width(), r.height(), filled ? 0xFFFFF3E0 : 0xFFF4E6D4, filled ? 0xFFE86A92 : 0xFFC7A6A0);
                if (filled) {
                    int fi = bouquetSel[i];
                    float is = Math.min(dp(32), r.height() - dp(8));
                    blit(cv, art.flower[fi], r.centerX() - is / 2f, r.top + dp(4), is, is);
                    label(cv, FarmGame.FLOWER_NAMES[fi], r.centerX(), r.bottom - dp(7), 8.6f, 0xFF6A3A4E);
                    label(cv, "×", r.right - dp(9), r.top + dp(9), 9f, 0xFFB04A5E);
                } else {
                    label(cv, "＋", r.centerX(), r.centerY(), 18f, 0xFFC7A6A0);
                }
            }
            // 5 个花按钮（显示库存）
            boolean full = bouquetSelN >= FarmGame.BOUQUET_MAX_FLOWERS;
            for (int i = 0; i < FarmGame.FLOWER_COUNT; i++) {
                RectF r = flowerPickRects[i];
                boolean has = game.flowers[i] > 0;
                panel(cv, r.left, r.top, r.width(), r.height(), has ? 0xFFFFF6EA : 0xFFEFE3D3, has ? 0xFFD08AA4 : 0xFFCFC0B2);
                float is = Math.min(dp(30), r.width() - dp(8));
                blit(cv, art.flower[i], r.centerX() - is / 2f, r.top + dp(4), is, is);
                label(cv, FarmGame.FLOWER_NAMES[i], r.centerX(), r.top + dp(40), 8.8f, has ? 0xFF4A3524 : 0xFFA89888);
                label(cv, "×" + game.flowers[i], r.centerX(), r.top + dp(54), 9.2f, has ? 0xFFB04A5E : 0xFFA89888);
            }
            // 清空 + 包装
            boolean canWrap = !full && bouquetSelN > 0 && game.checkWrapBouquet(bouquetSel, bouquetSelN) == null;
            panel(cv, flowerClearRect.left, flowerClearRect.top, flowerClearRect.width(), flowerClearRect.height(), 0xFFE6CFA6, 0xFF8A6A4A);
            label(cv, "清空", flowerClearRect.centerX(), flowerClearRect.centerY(), 11f, 0xFF5A3A1E);
            panel(cv, flowerWrapRect.left, flowerWrapRect.top, flowerWrapRect.width(), flowerWrapRect.height(),
                    canWrap ? 0xFFE86A92 : 0xFFB8AD9A, canWrap ? 0xFF8E3454 : 0xFF7A6A55);
            label(cv, "包成花束（" + FarmGame.BOUQUET_FEE + "金）", flowerWrapRect.centerX(), flowerWrapRect.centerY(), 11.2f, 0xFFFFFFFF);
            String tip = "手工费 " + FarmGame.BOUQUET_FEE + " 金 · 已选 " + bouquetSelN + "/" + FarmGame.BOUQUET_MAX_FLOWERS + " 朵";
            text(cv, tip, flowerRect.left + dp(16), flowerRect.bottom - dp(9), 8.8f, 0xFF8A6A4A, Paint.Align.LEFT);
        } else {
            List<String> keys = bouquetKeyList();
            if (keys.isEmpty()) {
                label(cv, "还没有花束～先去「包花束」用收获的花包一束吧", flowerRect.centerX(), flowerRect.top + dp(150), 11f, 0xFF8A6A4A);
            } else {
                int pages = Math.max(1, (keys.size() + FLOWER_PAGE_SIZE - 1) / FLOWER_PAGE_SIZE);
                if (flowerPage >= pages) flowerPage = pages - 1;
                int off = flowerPage * FLOWER_PAGE_SIZE;
                for (int i = 0; i < FLOWER_PAGE_SIZE && off + i < keys.size(); i++) {
                    RectF r = bouquetRects[i];
                    String key = keys.get(off + i);
                    float cy = r.centerY();
                    panel(cv, r.left, r.top, r.width(), r.height(), 0xFFFFF6EA, 0xFFC79AAE);
                    float is = Math.min(dp(28), r.height() - dp(5));
                    blit(cv, art.icoBouquet, r.left + dp(8), cy - is / 2f, is, is);
                    int count = game.bouquets.get(key) == null ? 0 : game.bouquets.get(key);
                    RectF gb = bouquetGiveRects[i];
                    text(cv, FarmGame.bouquetName(key), r.left + dp(12) + is + dp(6), cy + sp(3.8f), 11f, 0xFF4A3524, Paint.Align.LEFT);
                    tp.setTextSize(sp(9.2f));
                    float bw = tp.measureText(FarmGame.bouquetName(key));
                    text(cv, "×" + count, gb.left - dp(8), cy + sp(3.6f), 9.6f, 0xFFB04A5E, Paint.Align.RIGHT);
                    boolean ok = game.checkGiveBouquet(key) == null;
                    panel(cv, gb.left, gb.top, gb.width(), gb.height(), ok ? 0xFFE86A92 : 0xFFB8AD9A, ok ? 0xFF8E3454 : 0xFF7A6A55);
                    label(cv, "送她", gb.centerX(), gb.centerY(), 9.6f, 0xFFFFFFFF);
                }
                if (pages > 1) {
                    panel(cv, flowerPrevRect.left, flowerPrevRect.top, flowerPrevRect.width(), flowerPrevRect.height(), 0xFFE6CFA6, 0xFF8A6A4A);
                    label(cv, "‹", flowerPrevRect.centerX(), flowerPrevRect.centerY(), 13f, 0xFF5A3A1E);
                    panel(cv, flowerNextRect.left, flowerNextRect.top, flowerNextRect.width(), flowerNextRect.height(), 0xFFE6CFA6, 0xFF8A6A4A);
                    label(cv, "›", flowerNextRect.centerX(), flowerNextRect.centerY(), 13f, 0xFF5A3A1E);
                    label(cv, (flowerPage + 1) + "/" + pages, flowerRect.centerX(), flowerPrevRect.centerY(), 9.6f, 0xFF6A4A3A);
                }
            }
            label(cv, "把花束送给她会涨好感（花束越丰富涨得越多）", flowerRect.centerX(), flowerRect.bottom - dp(9), 8.8f, 0xFF8A6A8A);
        }
    }

    private void drawSwingPanel(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, swingRect.left, swingRect.top, swingRect.width(), swingRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        blit(cv, art.swing, swingRect.left + dp(12), swingRect.top + dp(8), dp(30), dp(30));
        text(cv, "秋千", swingRect.left + dp(48), swingRect.top + dp(28), 15f, 0xFF4A3524, Paint.Align.LEFT);
        panel(cv, swingCloseRect.left, swingCloseRect.top, swingCloseRect.width(), swingCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", swingCloseRect.centerX(), baseY(tp, swingCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        label(cv, "自己荡一会儿，还是叫她一起？", swingRect.centerX(), swingRect.top + dp(44), 9.8f, 0xFF8A5A2A);
        panel(cv, swingSoloRect.left, swingSoloRect.top, swingSoloRect.width(), swingSoloRect.height(), 0xFF5DA548, 0xFF2E6A26);
        label(cv, "自己荡秋千", swingSoloRect.centerX(), swingSoloRect.centerY(), 11.8f, 0xFFFFFFFF);
        panel(cv, swingTogetherRect.left, swingTogetherRect.top, swingTogetherRect.width(), swingTogetherRect.height(), 0xFFE86A92, 0xFF8E3454);
        label(cv, "和她一起荡", swingTogetherRect.centerX(), swingTogetherRect.centerY(), 11.8f, 0xFFFFFFFF);
        panel(cv, swingPickupRect.left, swingPickupRect.top, swingPickupRect.width(), swingPickupRect.height(), 0xFFE6CFA6, 0xFF8A6A4A);
        label(cv, "收回秋千到背包", swingPickupRect.centerX(), swingPickupRect.centerY(), 10.8f, 0xFF5A3A1E);
    }

    // ---------- 睡觉确认 / 鱼类图鉴与饵料 ----------

    private void drawSleepConfirm(Canvas cv) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, sleepRect.left, sleepRect.top, sleepRect.width(), sleepRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        blit(cv, art.icoMoon, sleepRect.left + dp(14), sleepRect.top + dp(12), dp(28), dp(28));
        text(cv, "回农舍睡觉？", sleepRect.left + dp(50), sleepRect.top + dp(33), 15f, 0xFF4A3524, Paint.Align.LEFT);
        String line1 = "结束第 " + game.day + " 天，进入第 " + (game.day + 1) + " 天 06:00";
        String line2 = "浇过水的作物和种下的树会成长；体力回满，熬夜也会结算。";
        tp.setTextSize(sp(9.5f));
        text(cv, fit(line1, sleepRect.width() - dp(30), 9.8f), sleepRect.centerX(), sleepRect.top + dp(62), 9.8f, 0xFF4A3524, Paint.Align.CENTER);
        text(cv, fit(line2, sleepRect.width() - dp(30), 9.0f), sleepRect.centerX(), sleepRect.top + dp(80), 9.0f, 0xFF7A5A3A, Paint.Align.CENTER);
        panel(cv, sleepNoRect.left, sleepNoRect.top, sleepNoRect.width(), sleepNoRect.height(), 0xFFE6CFA6, 0xFF8A6A4A);
        label(cv, "再等等", sleepNoRect.centerX(), sleepNoRect.centerY(), 12f, 0xFF5A3A1E);
        panel(cv, sleepYesRect.left, sleepYesRect.top, sleepYesRect.width(), sleepYesRect.height(), 0xFF6B7FD7, 0xFF38488C);
        label(cv, "睡觉", sleepYesRect.centerX(), sleepYesRect.centerY(), 12f, 0xFFFFFFFF);
    }

    private void drawFishBook(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, bookRect.left, bookRect.top, bookRect.width(), bookRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        blit(cv, art.icoBook, bookRect.left + dp(12), bookRect.top + dp(8), dp(28), dp(28));
        text(cv, bookTab == 2 ? "图鉴 · 菜肴" : (bookTab == 1 ? "图鉴 · 饵料" : "图鉴 · 鱼类"),
                bookRect.left + dp(46), bookRect.top + dp(28), 15f, 0xFF4A3524, Paint.Align.LEFT);
        // 金币
        String money = String.valueOf(game.money);
        tp.setTextSize(sp(12f));
        float mw = tp.measureText(money);
        blit(cv, art.icoCoin, bookCloseRect.left - dp(10) - mw - dp(22), bookRect.top + dp(12), dp(19), dp(19));
        text(cv, money, bookCloseRect.left - dp(10), bookRect.top + dp(27), 12f, 0xFF4A3524, Paint.Align.RIGHT);
        panel(cv, bookCloseRect.left, bookCloseRect.top, bookCloseRect.width(), bookCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", bookCloseRect.centerX(), baseY(tp, bookCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        drawTab(cv, bookTabRects[0], "鱼类图鉴", bookTab == 0);
        drawTab(cv, bookTabRects[1], "饵料", bookTab == 1);
        drawTab(cv, bookTabRects[2], "菜肴图鉴", bookTab == 2);

        if (bookTab == 0) {
            int maxPage = maxBookPage();
            bookPage = Math.max(0, Math.min(bookPage, maxPage));
            int rarity = bookPage; // 每页固定一个品级，同品级鱼排在一块，不再混在一起
            int[] ids = FarmGame.fishIndicesByRarity(rarity);
            int seenInPage = 0;
            for (int id : ids) if (game.fishCaught[id] > 0) seenInPage++;
            // 品级标题条（用该品级代表色）
            String[] colorNames = {"白色", "绿色", "蓝色", "紫色", "金色", "红色"};
            float hx0 = bookRect.left + dp(14), hx1 = bookRect.right - dp(14);
            float hy0 = bookRect.top + dp(78), hy1 = hy0 + dp(20);
            int rColor = FarmGame.RARITY_COLOR[rarity];
            int rInk = (rarity == FarmGame.R_COMMON || rarity == FarmGame.R_GOOD || rarity == FarmGame.R_LEGEND)
                    ? 0xFF3A2417 : 0xFFFFFFFF;
            panel(cv, hx0, hy0, hx1 - hx0, hy1 - hy0, rColor, 0xFF5A3A22);
            text(cv, FarmGame.RARITY_NAMES[rarity] + "品级（" + colorNames[rarity] + "） · 共 " + ids.length + " 种",
                    hx0 + dp(10), hy0 + dp(14.2f), 10.4f, rInk, Paint.Align.LEFT);
            text(cv, "已收录 " + seenInPage + "/" + ids.length + " 种",
                    hx1 - dp(10), hy0 + dp(14.2f), 9.6f, rInk, Paint.Align.RIGHT);
            for (int i = 0; i < ids.length && i < BOOK_PAGE_SIZE; i++) {
                drawFishCard(cv, bookCardRects[i], ids[i]);
            }
            // 3 种鱼（传说/神话）页面下方空位放该品级小贴士
            if (ids.length <= 3) {
                RectF tr = new RectF(bookCardRects[4].left, bookCardRects[4].top, bookCardRects[7].right, bookCardRects[7].bottom);
                panel(cv, tr.left, tr.top, tr.width(), tr.height(), 0xFFF1E0BE, 0xFFB8895A);
                String tip = rarity == FarmGame.R_MYTH
                        ? "神话鱼是海港专属：只有港口栈桥海钓才可能上钩，池塘钓不到。\n深海巨鲛、黄金龙鱼、海神利维坦售价 1300~1888 金。\n高阶鱼竿 + 秘制龙王饵 + 探鱼器可以提高稀有鱼出现概率。"
                        : "传说鱼只栖息在海港：蓝鳍金枪鱼、中华鲟、龙胆石斑都要去港口栈桥海钓（池塘最高只能到史诗）。\n建议用海神钓竿，搭配活虾饵或秘制龙王饵，再带上探鱼器。";
                List<String> tls = wrap(tip, tr.width() - dp(24), 5);
                float ty = tr.top + dp(18);
                for (String s : tls) {
                    text(cv, s, tr.left + dp(12), ty, 9.2f, 0xFF6B4A2A, Paint.Align.LEFT);
                    ty += sp(9.2f) * 1.65f;
                }
            }
            boolean hasPrev = bookPage > 0, hasNext = bookPage < maxPage;
            panel(cv, bookPrevRect.left, bookPrevRect.top, bookPrevRect.width(), bookPrevRect.height(),
                    hasPrev ? 0xFFE6CFA6 : 0xFFD8CDB8, hasPrev ? 0xFF8A6A4A : 0xFFB0A48E);
            label(cv, "◀ 上页", bookPrevRect.centerX(), bookPrevRect.centerY(), 9.8f, hasPrev ? 0xFF5A3A1E : 0xFFA09480);
            panel(cv, bookNextRect.left, bookNextRect.top, bookNextRect.width(), bookNextRect.height(),
                    hasNext ? 0xFFE6CFA6 : 0xFFD8CDB8, hasNext ? 0xFF8A6A4A : 0xFFB0A48E);
            label(cv, "下页 ▶", bookNextRect.centerX(), bookNextRect.centerY(), 9.8f, hasNext ? 0xFF5A3A1E : 0xFFA09480);
            String pageInfo = "第 " + (bookPage + 1) + "/" + (maxPage + 1) + " 页 · " + FarmGame.RARITY_NAMES[rarity]
                    + "品级 · 已收录 " + game.fishDexCount() + "/" + FarmGame.FISH_NAMES.length + " 种";
            float midX = (bookPrevRect.right + bookNextRect.left) / 2f;
            label(cv, pageInfo, midX, bookPrevRect.centerY() - dp(5), 9.8f, 0xFF4A3524);
            String tips = "品级页：普通白 → 良好绿 → 优秀蓝 → 史诗紫 → 传说金 → 神话红 · 池塘最高史诗，港口海钓出传说/神话";
            text(cv, fit(tips, bookRect.width() - dp(28), 8.3f), bookRect.centerX(), bookPrevRect.centerY() + dp(10), 8.3f, 0xFF8A6A4A, Paint.Align.CENTER);
        } else if (bookTab == 1) {
            // 当前鱼竿 / 工具概览
            String rodLine = "鱼竿：" + (game.hasRod ? game.rodName() : "未买") + "   当前收竿窗口约 "
                    + (Math.round(game.biteWindowMs() / 100f) / 10f) + " 秒   " + (game.zone == FarmGame.ZONE_HARBOR ? "（港口海钓）" : "（池塘，最高史诗）");
            text(cv, fit(rodLine, bookRect.width() - dp(28), 9.8f), bookRect.left + dp(14), bookRect.top + dp(92), 9.8f, 0xFF4A3524, Paint.Align.LEFT);
            String toolLine = "工具：抄网" + (game.hasLandingNet ? "✓" : "×") + "  探鱼器" + (game.hasFishFinder ? "✓" : "×")
                    + "  保温箱" + (game.hasCooler ? "✓" : "×") + "   每次抛竿消耗 1 份选中饵料";
            text(cv, fit(toolLine, bookRect.width() - dp(28), 8.8f), bookRect.left + dp(14), bookRect.top + dp(108), 8.8f, 0xFF7A5A3A, Paint.Align.LEFT);
            for (int i = 0; i < FarmGame.BAIT_NAMES.length; i++) {
                RectF r = bookBaitRects[i];
                boolean sel = game.selectedBait == i;
                int stock = game.baits[i];
                float cy = r.centerY();
                boolean clickable = stock > 0 || sel;
                panel(cv, r.left, r.top, r.width(), r.height(), sel ? 0xFFFFF0CC : 0xFFF1E0BE,
                        sel ? 0xFFE0A020 : 0xFFB8895A);
                float is = Math.min(dp(24), r.height() - dp(5));
                blit(cv, art.icoBait, r.left + dp(7), cy - is / 2f, is, is);
                text(cv, FarmGame.BAIT_NAMES[i], r.left + dp(36), cy + sp(4.0f), 11.2f, 0xFF4A3524, Paint.Align.LEFT);
                tp.setTextSize(sp(11.2f));
                float nw = tp.measureText(FarmGame.BAIT_NAMES[i]);
                String desc = FarmGame.BAIT_DESCS[i] + " · " + FarmGame.BAIT_PRICES[i] + "金/份";
                RectF btn = new RectF(r.right - dp(54), r.top + dp(4), r.right - dp(6), r.bottom - dp(4));
                float descMax = btn.left - dp(8) - (r.left + dp(36) + nw + dp(8));
                text(cv, fit(desc, Math.max(dp(30), descMax), 9.0f), r.left + dp(36) + nw + dp(8), cy + sp(3.8f), 9.0f, 0xFF8A6A4A, Paint.Align.LEFT);
                text(cv, "库存 " + stock, btn.left - dp(8), cy + sp(3.8f), 9.0f, stock > 0 ? 0xFF4A3524 : 0xFFC0392B, Paint.Align.RIGHT);
                int bbg, bbd, bfg;
                String btxt;
                if (sel) { bbg = 0xFF5DA548; bbd = 0xFF2E6A26; bfg = 0xFFFFFFFF; btxt = "取消"; }
                else if (stock > 0) { bbg = 0xFF4A90B8; bbd = 0xFF285A7A; bfg = 0xFFFFFFFF; btxt = "选用"; }
                else { bbg = 0xFFB8AD9A; bbd = 0xFF7A6A55; bfg = 0xFFF0E8DC; btxt = "缺货"; }
                panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
                label(cv, btxt, btn.centerX(), btn.centerY(), 9.2f, bfg);
            }
            String hint = "饵料买自港口渔具店；选中后每次抛竿自动消耗 1 份，不同饵料增加收竿窗口和稀有鱼概率";
            text(cv, fit(hint, bookRect.width() - dp(28), 8.4f), bookRect.centerX(), bookRect.bottom - dp(14), 8.4f, 0xFF8A6A4A, Paint.Align.CENTER);
        } else {
            drawDishBook(cv);
        }
    }

    /** 菜肴图鉴：经典菜 10 道 + 任意搭配做出的自创菜图鉴（按发现顺序分页）。 */
    private void drawDishBook(Canvas cv) {
        float hx0 = bookRect.left + dp(14), hx1 = bookRect.right - dp(14);
        float hy0 = bookRect.top + dp(78), hy1 = hy0 + dp(21);
        panel(cv, hx0, hy0, hx1 - hx0, hy1 - hy0, 0xFFF1E0BE, 0xFFB8895A);
        if (!dishBookCustom) {
            text(cv, "菜肴图鉴（经典菜配方不公开）", hx0 + dp(10), hy0 + dp(14.5f), 9.6f, 0xFF5A3A1E, Paint.Align.LEFT);
            String cnt = "经典 " + game.dishDexCount() + "/" + FarmGame.DISH_COUNT + " · 自创菜 " + game.customDishCount() + " 道";
            text(cv, cnt, hx1 - dp(10), hy0 + dp(14.5f), 9.0f, 0xFF5A3A1E, Paint.Align.RIGHT);
            for (int i = 0; i < FarmGame.DISH_COUNT; i++) drawDishCard(cv, bookCardRects[i], i);
            String foot = "经典菜只给模糊提示 · 完美火候×2";
            float footMax = bookCustomBtnRect.left - dp(10) - (bookRect.left + dp(14));
            text(cv, fit(foot, footMax, 8.2f), bookRect.left + dp(14), bookCustomBtnRect.centerY() + sp(3f),
                    8.2f, 0xFF8A6A4A, Paint.Align.LEFT);
            panel(cv, bookCustomBtnRect.left, bookCustomBtnRect.top, bookCustomBtnRect.width(), bookCustomBtnRect.height(),
                    0xFF4A90B8, 0xFF285A7A);
            label(cv, "自创菜 " + game.customDishCount() + " 道 ›", bookCustomBtnRect.centerX(),
                    bookCustomBtnRect.centerY(), 9.3f, 0xFFFFFFFF);
            return;
        }
        int total = dishCustomKeys.size();
        int pages = Math.max(1, (total + 9) / 10);
        dishCustomPage = Math.max(0, Math.min(dishCustomPage, pages - 1));
        text(cv, "自创菜图鉴（任意搭配做出）", hx0 + dp(10), hy0 + dp(14.5f), 9.6f, 0xFF5A3A1E, Paint.Align.LEFT);
        String cnt = pages > 1 ? ("第 " + (dishCustomPage + 1) + "/" + pages + " 页 · 共 " + total + " 道") : ("已收录 " + total + " 道");
        text(cv, cnt, hx1 - dp(10), hy0 + dp(14.5f), 9.0f, 0xFF5A3A1E, Paint.Align.RIGHT);
        if (total == 0) {
            List<String> ls = wrap("还没有自创菜。去灶台用 1～3 样食材任意搭配：约九成会做出一道这个组合专属的新菜（有独立菜名、饱食度和隐藏效果），约一成煮成不知名糊糊。",
                    bookRect.width() - dp(60), 4);
            float ey = bookRect.centerY() - (ls.size() - 1) * dp(9f);
            for (String s : ls) {
                label(cv, s, bookRect.centerX(), ey, 10.0f, 0xFF8A6A4A);
                ey += sp(10.0f) * 1.8f;
            }
        } else {
            int off = dishCustomPage * 10;
            for (int j = 0; j < 10 && off + j < total; j++) {
                String key = dishCustomKeys.get(off + j);
                FarmGame.CustomDishEntry e = game.customDishes.get(key);
                if (e != null) drawCustomDishCard(cv, bookCardRects[j], e);
            }
        }
        if (pages > 1) {
            boolean hasPrev = dishCustomPage > 0, hasNext = dishCustomPage < pages - 1;
            panel(cv, bookPrevRect.left, bookPrevRect.top, bookPrevRect.width(), bookPrevRect.height(),
                    hasPrev ? 0xFFE6CFA6 : 0xFFD8CDB8, hasPrev ? 0xFF8A6A4A : 0xFFB0A48E);
            label(cv, "◀ 上页", bookPrevRect.centerX(), bookPrevRect.centerY(), 9.6f, hasPrev ? 0xFF5A3A1E : 0xFFA09480);
            panel(cv, bookNextRect.left, bookNextRect.top, bookNextRect.width(), bookNextRect.height(),
                    hasNext ? 0xFFE6CFA6 : 0xFFD8CDB8, hasNext ? 0xFF8A6A4A : 0xFFB0A48E);
            label(cv, "下页 ▶", bookNextRect.centerX(), bookNextRect.centerY(), 9.6f, hasNext ? 0xFF5A3A1E : 0xFFA09480);
        }
        panel(cv, bookCustomBtnRect.left, bookCustomBtnRect.top, bookCustomBtnRect.width(), bookCustomBtnRect.height(),
                0xFFC48847, 0xFF85552C);
        label(cv, "返回经典菜", bookCustomBtnRect.centerX(), bookCustomBtnRect.centerY(), 9.6f, 0xFFFFF4D8);
    }

    private void drawCustomDishCard(Canvas cv, RectF r, FarmGame.CustomDishEntry e) {
        FarmGame.CustomDishInfo info = game.customDishInfo(e.key);
        if (info == null) return;
        int tier = info.tier;
        int tierColor = FarmGame.RARITY_COLOR[tier];
        int ink = rarityInk(tier);
        panel(cv, r.left, r.top, r.width(), r.height(), 0xFFF7EBD0, tierColor);
        float cy = r.centerY();
        float is = Math.min(dp(30), r.height() - dp(8));
        drawCustomDishIcon(cv, r.left + dp(6), cy - is / 2f, is, info);
        float tx = r.left + dp(10) + is;
        float rightPad = dp(6);
        String badge = FarmGame.RARITY_NAMES[tier];
        float bfs = 8.0f;
        tp.setTextSize(sp(bfs));
        float bw = tp.measureText(badge) + dp(10), bh = dp(14f);
        float bx1 = r.right - rightPad, bx0 = bx1 - bw, by0 = r.top + dp(4);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF3A2417);
        cv.drawRoundRect(bx0 - dp(1), by0 - dp(1), bx1 + dp(1), by0 + bh + dp(1), dp(4), dp(4), p);
        p.setColor(tierColor);
        cv.drawRoundRect(bx0, by0, bx1, by0 + bh, dp(3.4f), dp(3.4f), p);
        label(cv, badge, (bx0 + bx1) / 2f, by0 + bh / 2f, bfs, tier == FarmGame.R_COMMON ? 0xFF4A3524 : 0xFFFFFFFF);
        text(cv, fit(info.name, bx0 - dp(6) - tx, 9.8f), tx, r.top + r.height() * 0.30f, 9.8f, ink, Paint.Align.LEFT);
        String eff = "自创 · 饱食+" + info.satiety + " · 限时" + FarmGame.durationText(info.buffMin) + "：" + game.buffEffectDesc(info.buffType, info.buffPower);
        text(cv, fit(eff, r.right - rightPad - tx, 7.8f), tx, r.top + r.height() * 0.58f, 7.8f, 0xFF7A5A3A, Paint.Align.LEFT);
        String cnt = "已做 " + e.cooked + " 次 · 现有 " + e.stock;
        text(cv, fit(cnt, r.right - rightPad - tx, 8.0f), tx, r.top + r.height() * 0.83f, 8.0f, 0xFF5E7A44, Paint.Align.LEFT);
    }

    /** 自创菜小图标：汤类画一只漂着配料的汤碗，其他画盘子盛着菜；配色按品级和组合略作变化。 */
    private void drawCustomDishIcon(Canvas cv, float x, float y, float s, FarmGame.CustomDishInfo info) {
        p.setStyle(Paint.Style.FILL);
        int tier = info.tier;
        int accent = FarmGame.RARITY_COLOR[tier];
        int h = (info.key == null ? 0 : info.key.hashCode());
        if (info.soup) {
            p.setColor(0xFF6B4A2A);
            cv.drawOval(x + s * 0.06f, y + s * 0.34f, x + s * 0.94f, y + s * 0.94f, p);
            p.setColor(0xFFEFE3C8);
            cv.drawOval(x + s * 0.12f, y + s * 0.40f, x + s * 0.88f, y + s * 0.88f, p);
            p.setColor(0xFFE2A84E);
            cv.drawOval(x + s * 0.17f, y + s * 0.27f, x + s * 0.83f, y + s * 0.66f, p);
            p.setColor(accent == 0xFFFFFFFF ? 0xFFF7F0DE : accent);
            cv.drawOval(x + s * 0.23f, y + s * 0.31f, x + s * 0.77f, y + s * 0.60f, p);
            int[] cols = {0xFF6FC24E, 0xFFE8743C, 0xFFF7E08A};
            for (int i = 0; i < 3; i++) {
                float fx = x + s * (0.30f + 0.16f * ((Math.abs(h >> (i * 3)) % 3)));
                float fy = y + s * (0.39f + 0.06f * (i % 2));
                p.setColor(cols[(Math.abs(h >> (i * 2)) + i) % 3]);
                cv.drawCircle(fx, fy, s * 0.07f, p);
            }
        } else {
            p.setColor(0xFF6B4A2A);
            cv.drawOval(x + s * 0.05f, y + s * 0.34f, x + s * 0.95f, y + s * 0.92f, p);
            p.setColor(0xFFF4EAD4);
            cv.drawOval(x + s * 0.10f, y + s * 0.38f, x + s * 0.90f, y + s * 0.88f, p);
            p.setColor(0xFFE8D3AA);
            cv.drawOval(x + s * 0.22f, y + s * 0.46f, x + s * 0.78f, y + s * 0.80f, p);
            int[] cols = {0xFF6FC24E, 0xFFE8743C, 0xFFF2C14E, 0xFFC46A8A};
            for (int i = 0; i < 4; i++) {
                float fx = x + s * (0.30f + 0.12f * (i % 2) + 0.05f * (i / 2));
                float fy = y + s * (0.52f + 0.10f * (i / 2));
                p.setColor(cols[(Math.abs(h >> (i * 2)) + i) % 4]);
                cv.drawCircle(fx, fy, s * 0.075f, p);
            }
            p.setColor(accent == 0xFFFFFFFF ? 0xFFD9C9A4 : accent);
            cv.drawCircle(x + s * 0.50f, y + s * 0.64f, s * 0.08f, p);
        }
    }

    private void drawDishCard(Canvas cv, RectF r, int idx) {
        boolean seen = game.dishCooked[idx] > 0;
        int tier = FarmGame.DISH_TIER[idx];
        int tierColor = FarmGame.RARITY_COLOR[tier];
        int ink = rarityInk(tier);
        panel(cv, r.left, r.top, r.width(), r.height(),
                seen ? 0xFFF7EBD0 : 0xFFE7DCC8, seen ? tierColor : 0xFFBBA98C);
        float cy = r.centerY();
        float is = Math.min(dp(30), r.height() - dp(8));
        if (seen) {
            blit(cv, art.dish[idx], r.left + dp(6), cy - is / 2f, is, is);
        } else {
            // 未发现：灰色盘子剪影 + ？
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFB9AE9C);
            cv.drawCircle(r.left + dp(6) + is / 2f, cy, is * 0.43f, p);
            p.setColor(0xFF9A8E7C);
            cv.drawCircle(r.left + dp(6) + is / 2f, cy, is * 0.29f, p);
            label(cv, "？", r.left + dp(6) + is / 2f, cy, 11f, 0xFFF4EAD8);
        }
        float tx = r.left + dp(10) + is;
        float rightPad = dp(6);
        // 品级徽章
        String badge = FarmGame.RARITY_NAMES[tier];
        float bfs = 8.0f;
        tp.setTextSize(sp(bfs));
        float bw = tp.measureText(badge) + dp(10), bh = dp(14f);
        float bx1 = r.right - rightPad, bx0 = bx1 - bw, by0 = r.top + dp(4);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF3A2417);
        cv.drawRoundRect(bx0 - dp(1), by0 - dp(1), bx1 + dp(1), by0 + bh + dp(1), dp(4), dp(4), p);
        p.setColor(tierColor);
        cv.drawRoundRect(bx0, by0, bx1, by0 + bh, dp(3.4f), dp(3.4f), p);
        label(cv, badge, (bx0 + bx1) / 2f, by0 + bh / 2f, bfs, tier == FarmGame.R_COMMON ? 0xFF4A3524 : 0xFFFFFFFF);
        String nm = seen ? FarmGame.DISH_NAMES[idx] : "？？？";
        text(cv, fit(nm, bx0 - dp(6) - tx, 10.4f), tx, r.top + r.height() * 0.30f, 10.4f, seen ? ink : 0xFF7A6E60, Paint.Align.LEFT);
        if (seen) {
            String eff = "饱食+" + FarmGame.DISH_SATIETY[idx] + " · " + game.dishEffectDesc(idx);
            text(cv, fit(eff, r.right - rightPad - tx, 8.0f), tx, r.top + r.height() * 0.58f, 8.0f, 0xFF7A5A3A, Paint.Align.LEFT);
            String cnt = "已做 " + game.dishCooked[idx] + " 次 · 现有 " + game.dishes[idx];
            text(cv, fit(cnt, r.right - rightPad - tx, 8.0f), tx, r.top + r.height() * 0.83f, 8.0f, 0xFF5E7A44, Paint.Align.LEFT);
        } else {
            String clue = FarmGame.DISH_CLUES[idx];
            text(cv, fit(clue, r.right - rightPad - tx, 8.0f), tx, r.top + r.height() * 0.56f, 8.0f, 0xFF9A8A78, Paint.Align.LEFT);
            text(cv, fit("未发现 · 去灶台试搭配", r.right - rightPad - tx, 7.8f), tx, r.top + r.height() * 0.82f, 7.8f, 0xFF9A8A78, Paint.Align.LEFT);
        }
    }

    private void drawFishCard(Canvas cv, RectF r, int idx) {
        int rarity = FarmGame.FISH_RARITY[idx];
        int habitat = FarmGame.FISH_HABITAT[idx];
        boolean seen = game.fishCaught[idx] > 0;
        float cy = r.centerY();
        panel(cv, r.left, r.top, r.width(), r.height(), seen ? 0xFFF7EBD0 : 0xFFE7DCC8,
                seen ? 0xFFB8895A : 0xFFBBA98C);
        float ih = Math.min(dp(30), r.height() - dp(12));
        float iw = ih * 32f / 22f;
        if (seen) {
            blit(cv, art.fishTier[rarity], r.left + dp(6), cy - ih / 2f, iw, ih);
        } else {
            // 未发现：灰色鱼影
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x552A241E);
            cv.drawOval(r.left + dp(8), cy - ih * 0.34f, r.left + dp(8) + iw * 0.72f, cy + ih * 0.34f, p);
            p.setColor(0x882A241E);
            cv.drawRect(r.left + dp(6) + iw * 0.68f, cy - ih * 0.24f, r.left + dp(6) + iw, cy + ih * 0.24f, p);
        }
        float tx = r.left + dp(10) + iw;
        float rightPad = dp(6);
        // 品级徽章
        String badge = FarmGame.RARITY_NAMES[rarity];
        float bfs = 8.2f;
        tp.setTextSize(sp(bfs));
        float bw = tp.measureText(badge) + dp(10), bh = dp(14f);
        float bx1 = r.right - rightPad, bx0 = bx1 - bw, by0 = r.top + dp(5);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF3A2417);
        cv.drawRoundRect(bx0 - dp(1), by0 - dp(1), bx1 + dp(1), by0 + bh + dp(1), dp(4), dp(4), p);
        p.setColor(FarmGame.RARITY_COLOR[rarity]);
        cv.drawRoundRect(bx0, by0, bx1, by0 + bh, dp(3.4f), dp(3.4f), p);
        label(cv, badge, (bx0 + bx1) / 2f, by0 + bh / 2f, bfs, rarity == FarmGame.R_COMMON ? 0xFF4A3524 : 0xFFFFFFFF);
        // 名称（给徽章让出右侧空间）
        String nm = seen ? FarmGame.FISH_NAMES[idx] : "？？？";
        String nmShow = fit(nm, bx0 - dp(6) - tx, 10.8f);
        text(cv, nmShow, tx, r.top + r.height() * 0.30f, 10.8f, seen ? rarityInk(rarity) : 0xFF7A6E60, Paint.Align.LEFT);
        String line2 = (habitat == FarmGame.HABITAT_POND ? "池塘" : "海上") + " · 售价 " + FarmGame.FISH_PRICE[idx] + " 金";
        text(cv, fit(line2, r.right - rightPad - tx, 8.8f), tx, r.top + r.height() * 0.58f, 8.8f, 0xFF7A5A3A, Paint.Align.LEFT);
        String line3;
        if (seen) line3 = "已钓到 " + game.fishCaught[idx] + " 条";
        else if (habitat == FarmGame.HABITAT_SEA) line3 = "未发现 · 去港口海钓";
        else line3 = "未发现 · 池塘可钓";
        text(cv, fit(line3, r.right - rightPad - tx, 8.3f), tx, r.top + r.height() * 0.85f, 8.3f, seen ? 0xFF5E7A44 : 0xFF9A8A78, Paint.Align.LEFT);
    }

    // ---------- 灶台烹饪 / 火候小游戏 / 食物袋 ----------

    private Bitmap ingredientIcon(int id) {
        if (id >= 0 && id < 4) return matureSprite(id);
        if (id >= FarmGame.ING_FISH_BASE && id < FarmGame.ING_FISH_BASE + FarmGame.FISH_NAMES.length) {
            int fi = id - FarmGame.ING_FISH_BASE;
            return art.fishTier[FarmGame.FISH_RARITY[fi]];
        }
        if (id == FarmGame.ING_WATER) return art.icoWater;
        if (id == FarmGame.ING_APPLE) return art.icoApple;
        if (id == FarmGame.ING_BERRY) return art.icoBerry;
        return art.icoMeal;
    }

    private void drawCook(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, cookRect.left, cookRect.top, cookRect.width(), cookRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        blit(cv, art.icoStove, cookRect.left + dp(12), cookRect.top + dp(7), dp(30), dp(30));
        text(cv, "灶台做饭", cookRect.left + dp(48), cookRect.top + dp(28), 15f, 0xFF4A3524, Paint.Align.LEFT);
        // 柴火 / 水库存
        String res = "柴火×" + game.firewood + "  清水×" + game.water;
        text(cv, res, cookCloseRect.left - dp(10), cookRect.top + dp(27), 9.2f, 0xFF8A5A2A, Paint.Align.RIGHT);
        panel(cv, cookCloseRect.left, cookCloseRect.top, cookCloseRect.width(), cookCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", cookCloseRect.centerX(), baseY(tp, cookCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        // 锅里已选食材（最多 3 格，点已选的可以拿出来）
        text(cv, "锅里（1～3样随意搭：约九成做出组合专属自创菜、一成煮糊）：", cookRect.left + dp(14), cookSlotRects[0].top - dp(5), 8.2f, 0xFF8A6A4A, Paint.Align.LEFT);
        for (int i = 0; i < 3; i++) {
            RectF r = cookSlotRects[i];
            boolean filled = i < cookSelN;
            panel(cv, r.left, r.top, r.width(), r.height(), filled ? 0xFFFFF2CF : 0xFFF1E0BE,
                    filled ? 0xFFE0A020 : 0xFFB8895A);
            if (filled) {
                int id = cookSel[i];
                float is = Math.min(dp(28), r.height() - dp(8));
                blit(cv, ingredientIcon(id), r.left + dp(7), r.centerY() - is / 2f, is, is);
                text(cv, fit(game.ingredientName(id), r.width() - is - dp(18), 10.4f), r.left + dp(11) + is, r.centerY() + sp(3.6f), 10.4f, 0xFF4A3524, Paint.Align.LEFT);
            } else {
                label(cv, "＋ 放食材", r.centerX(), r.centerY(), 9.2f, 0xFFA08C70);
            }
        }
        // 分类标签 + 翻页
        String[] cats = {"农作物", "鱼获", "清水/果"};
        for (int i = 0; i < 3; i++) drawTab(cv, cookCatRects[i], cats[i], cookCat == i);
        boolean hp = cookPage > 0, hn = cookPage < cookPages - 1;
        panel(cv, cookPrevRect.left, cookPrevRect.top, cookPrevRect.width(), cookPrevRect.height(),
                hp ? 0xFFE6CFA6 : 0xFFD8CDB8, hp ? 0xFF8A6A4A : 0xFFB0A48E);
        label(cv, "◀", cookPrevRect.centerX(), cookPrevRect.centerY(), 9.5f, hp ? 0xFF5A3A1E : 0xFFA09480);
        panel(cv, cookNextRect.left, cookNextRect.top, cookNextRect.width(), cookNextRect.height(),
                hn ? 0xFFE6CFA6 : 0xFFD8CDB8, hn ? 0xFF8A6A4A : 0xFFB0A48E);
        label(cv, "▶", cookNextRect.centerX(), cookNextRect.centerY(), 9.5f, hn ? 0xFF5A3A1E : 0xFFA09480);
        float pgMid = (cookCatRects[2].right + cookPrevRect.left) / 2f;
        if (cookPrevRect.left - cookCatRects[2].right > dp(36)) {
            label(cv, (cookPage + 1) + "/" + cookPages, pgMid, cookPrevRect.centerY(), 8.8f, 0xFF6B4A2A);
        }
        // 食材列表 4×2
        if (cookPageIds.length == 0) {
            String empty = cookCat == 0 ? "仓库里没有农作物了：去种地收获，或去小镇商店买种子"
                    : (cookCat == 1 ? "鱼篓里没有鱼了：拿鱼竿去池塘或港口钓鱼"
                    : "没有清水/苹果/浆果了：拿水桶去池塘打水，果树/灌木结果后收获");
            RectF er = new RectF(cookIngRects[0].left, cookIngRects[0].top, cookIngRects[3].right, cookIngRects[5].bottom);
            List<String> ls = wrap(empty, er.width() - dp(20), 3);
            float ey = er.centerY() - (ls.size() - 1) * dp(8f);
            for (String s : ls) {
                label(cv, s, er.centerX(), ey, 9.6f, 0xFF9A8A78);
                ey += sp(9.6f) * 1.6f;
            }
        } else {
            for (int i = 0; i < cookPageIds.length && i < cookIngRects.length; i++) {
                int id = cookPageIds[i];
                RectF r = cookIngRects[i];
                int stock = game.ingredientStock(id);
                panel(cv, r.left, r.top, r.width(), r.height(), 0xFFFFF6E0, 0xFFC9A06A);
                float is = Math.min(dp(26), r.height() * 0.42f);
                Bitmap ic = ingredientIcon(id);
                blit(cv, ic, r.centerX() - is / 2f, r.top + dp(4), is, is);
                text(cv, fit(game.ingredientName(id), r.width() - dp(8), 9.4f), r.centerX(), r.bottom - dp(7), 9.4f, 0xFF4A3524, Paint.Align.CENTER);
                text(cv, "×" + stock, r.right - dp(4), r.top + dp(11), 8.4f, 0xFFB8621A, Paint.Align.RIGHT);
            }
        }
        // 底部按钮：收回灶台 / 清空 / 开火
        panel(cv, cookPickupRect.left, cookPickupRect.top, cookPickupRect.width(), cookPickupRect.height(), 0xFFB8AD9A, 0xFF7A6A55);
        label(cv, "收回灶台", cookPickupRect.centerX(), cookPickupRect.centerY(), 9.6f, 0xFF4A3524);
        boolean canClear = cookSelN > 0;
        panel(cv, cookClearRect.left, cookClearRect.top, cookClearRect.width(), cookClearRect.height(),
                canClear ? 0xFFE6CFA6 : 0xFFD8CDB8, canClear ? 0xFF8A6A4A : 0xFFB0A48E);
        label(cv, "清空", cookClearRect.centerX(), cookClearRect.centerY(), 9.8f, canClear ? 0xFF5A3A1E : 0xFFA09480);
        boolean canStart = cookSelN > 0;
        panel(cv, cookStartRect.left, cookStartRect.top, cookStartRect.width(), cookStartRect.height(),
                canStart ? 0xFFE8743C : 0xFFB8AD9A, canStart ? 0xFF8A3414 : 0xFF7A6A55);
        label(cv, "开火做饭（柴火-1）", cookStartRect.centerX(), cookStartRect.centerY(), 10.2f, 0xFFFFFFFF);
    }

    private void drawCooking(Canvas cv, long now) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xBB000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, cookingRect.left, cookingRect.top, cookingRect.width(), cookingRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        label(cv, "控制火候！", cookingRect.centerX(), cookingRect.top + dp(26), 14.5f, 0xFF4A3524);
        text(cv, fit("指针停在正中间完美区：出锅×2 · 最左小条「没熟」、最右小条「烧糊」会浪费食材",
                cookingRect.width() - dp(36), 9.2f), cookingRect.centerX(), cookingRect.top + dp(46), 9.2f, 0xFF7A5A3A, Paint.Align.CENTER);
        RectF b = cookBarRect;
        float rad = dp(5);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF4A2C14);
        cv.drawRoundRect(b.left - dp(2), b.top - dp(2), b.right + dp(2), b.bottom + dp(2), rad + dp(1), rad + dp(1), p);
        float xRaw = b.left + b.width() * FarmGame.COOK_RAW_EDGE;
        float xP0 = b.left + b.width() * FarmGame.COOK_PERFECT_LO;
        float xP1 = b.left + b.width() * FarmGame.COOK_PERFECT_HI;
        float xBurnt = b.left + b.width() * FarmGame.COOK_BURNT_EDGE;
        p.setColor(0xFF5E7387);
        cv.drawRect(b.left, b.top, xRaw, b.bottom, p);
        p.setColor(0xFFF2C14E);
        cv.drawRect(xRaw, b.top, xP0, b.bottom, p);
        p.setColor(0xFF65C466);
        cv.drawRect(xP0, b.top, xP1, b.bottom, p);
        p.setColor(0xFFF2C14E);
        cv.drawRect(xP1, b.top, xBurnt, b.bottom, p);
        p.setColor(0xFFB03A2E);
        cv.drawRect(xBurnt, b.top, b.right, b.bottom, p);
        p.setColor(0x33FFFFFF);
        cv.drawRect(xRaw, b.top + dp(1.5f), xBurnt, b.top + dp(4f), p);
        // 小条文字
        tp.setTextSize(sp(8.0f));
        if (xRaw - b.left > dp(23)) label(cv, "没熟", (b.left + xRaw) / 2f, b.centerY(), 8.0f, 0xFFFFFFFF);
        if (b.right - xBurnt > dp(23)) label(cv, "烧糊", (b.right + xBurnt) / 2f, b.centerY(), 8.0f, 0xFFFFFFFF);
        label(cv, "完美", (xP0 + xP1) / 2f, b.centerY(), 8.0f, 0xFF1E4A20);
        // 指针
        float pos = cookPointerPos(now);
        float px = b.left + b.width() * pos;
        p.setColor(0xCC2E1A0C);
        cv.drawRoundRect(px - dp(2f), b.top - dp(8), px + dp(2f), b.bottom + dp(6), dp(2), dp(2), p);
        p.setColor(0xFFFFF2A8);
        cv.drawRoundRect(px - dp(1f), b.top - dp(7), px + dp(1f), b.bottom + dp(5), dp(1), dp(1), p);
        p.setColor(0xFF2E1A0C);
        cv.drawCircle(px, b.top - dp(11), dp(4.2f), p);
        p.setColor(0xFFFFD24A);
        cv.drawCircle(px, b.top - dp(11), dp(2.8f), p);
        int q = game.evaluateCook(pos);
        String nowTxt = q == FarmGame.COOK_PERFECT ? "就是现在！完美火候"
                : (q == FarmGame.COOK_RAW ? "太早了，还没熟…" : (q == FarmGame.COOK_BURNT ? "太晚了，要烧糊了！" : "火候正好，再等等完美区"));
        int nowColor = q == FarmGame.COOK_PERFECT ? 0xFF2E7D32 : (q == FarmGame.COOK_BURNT ? 0xFFC0392B : (q == FarmGame.COOK_RAW ? 0xFF3E6C8A : 0xFF9A6B00));
        label(cv, nowTxt, cookingRect.centerX(), b.bottom + dp(16), 9.6f, nowColor);
        // 停止按钮
        panel(cv, cookStopRect.left, cookStopRect.top, cookStopRect.width(), cookStopRect.height(), 0xFFE8743C, 0xFF8A3414);
        label(cv, "停！", cookStopRect.centerX(), cookStopRect.centerY(), 15f, 0xFFFFFFFF);
    }

    private void drawCookResult(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xBB000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, cookResultRect.left, cookResultRect.top, cookResultRect.width(), cookResultRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        String title;
        int titleColor;
        if (cookResultKind == FarmGame.COOK_PERFECT) { title = "完美火候！"; titleColor = 0xFF2E7D32; }
        else if (cookResultKind == FarmGame.COOK_GOOD) { title = "火候正好！"; titleColor = 0xFFB8621A; }
        else if (cookResultKind == FarmGame.COOK_BURNT) { title = "烧糊了…"; titleColor = 0xFFC0392B; }
        else { title = "没熟…"; titleColor = 0xFF3E6C8A; }
        label(cv, title, cookResultRect.centerX(), cookResultRect.top + dp(30), 16f, titleColor);
        boolean ok = cookResultKind == FarmGame.COOK_PERFECT || cookResultKind == FarmGame.COOK_GOOD;
        float msgTop;
        boolean mush = cookDish == FarmGame.COOK_RESULT_MUSH;
        boolean custom = cookDish == FarmGame.COOK_RESULT_CUSTOM && cookCustomKey != null;
        if (ok && (cookDish >= 0 || mush || custom)) {
            float is = dp(44);
            if (mush) {
                drawMushIcon(cv, cookResultRect.centerX() - is / 2f, cookResultRect.top + dp(48), is);
            } else if (custom) {
                FarmGame.CustomDishInfo ci = game.customDishInfo(cookCustomKey);
                if (ci != null) drawCustomDishIcon(cv, cookResultRect.centerX() - is / 2f, cookResultRect.top + dp(48), is, ci);
            } else {
                blit(cv, art.dish[cookDish], cookResultRect.centerX() - is / 2f, cookResultRect.top + dp(48), is, is);
            }
            if (cookResultKind == FarmGame.COOK_PERFECT) {
                label(cv, "×2", cookResultRect.centerX() + dp(34), cookResultRect.top + dp(86), 11f, 0xFF2E7D32);
            }
            msgTop = cookResultRect.top + dp(112);
        } else {
            msgTop = cookResultRect.top + dp(74);
        }
        List<String> lines = wrap(cookResultMsg, cookResultRect.width() - dp(40), 3);
        for (String s : lines) {
            label(cv, s, cookResultRect.centerX(), msgTop, 10.0f, 0xFF4A3524);
            msgTop += sp(10.0f) * 1.55f;
        }
        panel(cv, cookDoneRect.left, cookDoneRect.top, cookDoneRect.width(), cookDoneRect.height(), 0xFFE6CFA6, 0xFF8A6A4A);
        label(cv, "收工", cookDoneRect.centerX(), cookDoneRect.centerY(), 11f, 0xFF5A3A1E);
        panel(cv, cookAgainRect.left, cookAgainRect.top, cookAgainRect.width(), cookAgainRect.height(), 0xFF5DA548, 0xFF2E6A26);
        label(cv, "再做一个", cookAgainRect.centerX(), cookAgainRect.centerY(), 11f, 0xFFFFFFFF);
    }

    private void drawFood(Canvas cv) {
        if (game == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, foodRect.left, foodRect.top, foodRect.width(), foodRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        blit(cv, art.icoMeal, foodRect.left + dp(12), foodRect.top + dp(7), dp(30), dp(30));
        text(cv, "食物袋", foodRect.left + dp(48), foodRect.top + dp(28), 15f, 0xFF4A3524, Paint.Align.LEFT);
        panel(cv, foodCloseRect.left, foodCloseRect.top, foodCloseRect.width(), foodCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        tp.setTextSize(sp(15f));
        text(cv, "×", foodCloseRect.centerX(), baseY(tp, foodCloseRect.centerY()), 15f, 0xFFFFFFFF, Paint.Align.CENTER);
        if (foodCustomPages > 1) {
            boolean hasPrev = foodPage > 0, hasNext = foodPage < foodCustomPages - 1;
            panel(cv, foodPrevRect.left, foodPrevRect.top, foodPrevRect.width(), foodPrevRect.height(),
                    hasPrev ? 0xFFE6CFA6 : 0xFFD8CDB8, hasPrev ? 0xFF8A6A4A : 0xFFB0A48E);
            label(cv, "‹", foodPrevRect.centerX(), foodPrevRect.centerY(), 15f, hasPrev ? 0xFF5A3A1E : 0xFFA09480);
            panel(cv, foodNextRect.left, foodNextRect.top, foodNextRect.width(), foodNextRect.height(),
                    hasNext ? 0xFFE6CFA6 : 0xFFD8CDB8, hasNext ? 0xFF8A6A4A : 0xFFB0A48E);
            label(cv, "›", foodNextRect.centerX(), foodNextRect.centerY(), 15f, hasNext ? 0xFF5A3A1E : 0xFFA09480);
            text(cv, (foodPage + 1) + "/" + foodCustomPages, foodPrevRect.left - dp(6), foodRect.top + dp(25), 9.0f,
                    0xFF7A5A3A, Paint.Align.RIGHT);
        }
        // 饱食度与当前生效的隐藏效果
        String status = "饱食度 " + game.satiety + "/" + FarmGame.SATIETY_MAX + "   当前效果：" + game.activeBuffSummary();
        text(cv, fit(status, foodRect.width() - dp(28), 9.4f), foodRect.left + dp(14), foodRect.top + dp(49), 9.4f,
                game.satiety <= 20 ? 0xFFC0392B : 0xFF5A3A1E, Paint.Align.LEFT);
        int total = game.foodTotal();
        String invLine = "共 " + total + " 份 · 经典 " + game.dishDexCount() + "/" + FarmGame.DISH_COUNT
                + " · 自创菜 " + game.customDishCount() + " 道";
        text(cv, fit(invLine, foodRect.width() - dp(28), 8.4f),
                foodRect.right - dp(14), foodRect.top + dp(64), 8.4f, 0xFF8A6A4A, Paint.Align.RIGHT);
        if (foodPage == 0) {
        for (int i = 0; i < FarmGame.DISH_COUNT; i++) {
            RectF r = foodRects[i];
            int have = game.dishes[i];
            boolean seen = game.dishCooked[i] > 0;
            int tier = FarmGame.DISH_TIER[i];
            boolean canEat = have > 0;
            panel(cv, r.left, r.top, r.width(), r.height(),
                    canEat ? 0xFFF7EBD0 : 0xFFE9DFCC, canEat ? FarmGame.RARITY_COLOR[tier] : 0xFFBBA98C);
            float cy = r.centerY();
            float is = Math.min(dp(24), r.height() - dp(5));
            if (seen) {
                blit(cv, art.dish[i], r.left + dp(5), cy - is / 2f, is, is);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFB9AE9C);
                cv.drawCircle(r.left + dp(5) + is / 2f, cy, is * 0.42f, p);
                label(cv, "？", r.left + dp(5) + is / 2f, cy, 9.6f, 0xFFF4EAD8);
            }
            float tx = r.left + dp(9) + is;
            float btnW = dp(44), btnH = Math.min(dp(21), r.height() - dp(7));
            float bx0 = r.right - dp(5) - btnW, bx1 = r.right - dp(5);
            float cntW = dp(30);
            float textMax = bx0 - cntW - dp(4) - tx;
            String nm = seen ? FarmGame.DISH_NAMES[i] : "？？？";
            text(cv, nm, tx, cy + sp(3.4f), 10.0f, seen ? rarityInk(tier) : 0xFF7A6E60, Paint.Align.LEFT);
            tp.setTextSize(sp(10.0f));
            float nw = tp.measureText(nm);
            String desc;
            if (seen) desc = "饱食+" + FarmGame.DISH_SATIETY[i] + " · " + game.dishEffectDesc(i);
            else desc = FarmGame.DISH_CLUES[i];
            float dx = tx + nw + dp(7);
            text(cv, fit(desc, Math.max(dp(20), bx0 - cntW - dp(4) - dx), 8.3f), dx, cy + sp(3.2f), 8.3f,
                    seen ? 0xFF7A5A3A : 0xFF9A8A78, Paint.Align.LEFT);
            text(cv, seen ? "×" + have : "", bx0 - dp(4), cy + sp(3.5f), 9.6f, have > 0 ? 0xFF4A3524 : 0xFFA09480, Paint.Align.RIGHT);
            RectF btn = new RectF(bx0, cy - btnH / 2f, bx1, cy + btnH / 2f);
            int bbg = canEat ? 0xFFE8743C : 0xFFB8AD9A;
            int bbd = canEat ? 0xFF8A3414 : 0xFF7A6A55;
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
            label(cv, canEat ? "吃" : (seen ? "吃完" : "未解锁"), btn.centerX(), btn.centerY(), 8.6f,
                    canEat ? 0xFFFFFFFF : 0xFFF0E8DC);
        }
        // 第 11 行：不知名糊糊（能恢复饱食度，没有隐藏效果，不记入菜肴图鉴）
        {
            RectF r = foodRects[FarmGame.DISH_COUNT];
            int have = game.mush;
            boolean canEat = have > 0;
            panel(cv, r.left, r.top, r.width(), r.height(),
                    canEat ? 0xFFF3EBD8 : 0xFFE9DFCC, canEat ? 0xFF8A7A52 : 0xFFBBA98C);
            float cy = r.centerY();
            float is = Math.min(dp(24), r.height() - dp(5));
            drawMushIcon(cv, r.left + dp(5), cy - is / 2f, is);
            float tx = r.left + dp(9) + is;
            float btnW = dp(44), btnH = Math.min(dp(21), r.height() - dp(7));
            float bx0 = r.right - dp(5) - btnW, bx1 = r.right - dp(5);
            float cntW = dp(30);
            String nm = FarmGame.MUSH_NAME;
            text(cv, nm, tx, cy + sp(3.4f), 10.0f, 0xFF6B5A34, Paint.Align.LEFT);
            tp.setTextSize(sp(10.0f));
            float nw = tp.measureText(nm);
            String desc = "饱食+" + FarmGame.MUSH_SATIETY + " · 无特殊效果（不记入菜肴图鉴）";
            float dx = tx + nw + dp(7);
            text(cv, fit(desc, Math.max(dp(20), bx0 - cntW - dp(4) - dx), 8.2f), dx, cy + sp(3.2f), 8.2f,
                    0xFF7A6A4A, Paint.Align.LEFT);
            text(cv, "×" + have, bx0 - dp(4), cy + sp(3.5f), 9.6f, have > 0 ? 0xFF4A3524 : 0xFFA09480, Paint.Align.RIGHT);
            RectF btn = new RectF(bx0, cy - btnH / 2f, bx1, cy + btnH / 2f);
            int bbg = canEat ? 0xFFE8743C : 0xFFB8AD9A;
            int bbd = canEat ? 0xFF8A3414 : 0xFF7A6A55;
            panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
            label(cv, canEat ? "吃" : "吃完", btn.centerX(), btn.centerY(), 8.6f,
                    canEat ? 0xFFFFFFFF : 0xFFF0E8DC);
        }
        } else {
            // 第 2 页起：自创菜（每页 11 道，复用餐盘行位置）
            int off = (foodPage - 1) * 11;
            for (int j = 0; j < 11 && off + j < foodCustomKeys.size(); j++) {
                String key = foodCustomKeys.get(off + j);
                FarmGame.CustomDishEntry e = game.customDishes.get(key);
                FarmGame.CustomDishInfo info = game.customDishInfo(key);
                if (e == null || info == null) continue;
                RectF r = foodRects[j];
                boolean canEat = e.stock > 0;
                int tier = info.tier;
                panel(cv, r.left, r.top, r.width(), r.height(),
                        canEat ? 0xFFF7EBD0 : 0xFFE9DFCC, canEat ? FarmGame.RARITY_COLOR[tier] : 0xFFBBA98C);
                float cy = r.centerY();
                float is = Math.min(dp(24), r.height() - dp(5));
                drawCustomDishIcon(cv, r.left + dp(5), cy - is / 2f, is, info);
                float tx = r.left + dp(9) + is;
                float btnW = dp(44), btnH = Math.min(dp(21), r.height() - dp(7));
                float bx0 = r.right - dp(5) - btnW, bx1 = r.right - dp(5);
                float cntW = dp(30);
                float textMax = bx0 - cntW - dp(4) - tx;
                String nm = info.name;
                text(cv, fit(nm, textMax * 0.50f, 9.6f), tx, cy + sp(3.4f), 9.6f, rarityInk(tier), Paint.Align.LEFT);
                tp.setTextSize(sp(9.6f));
                float nw = tp.measureText(nm);
                if (nw > textMax * 0.50f) nw = textMax * 0.50f;
                String desc = "饱食+" + info.satiety + " · 限时" + FarmGame.durationText(info.buffMin) + "：" + game.buffEffectDesc(info.buffType, info.buffPower);
                float dx = tx + nw + dp(7);
                text(cv, fit(desc, Math.max(dp(20), bx0 - cntW - dp(4) - dx), 8.2f), dx, cy + sp(3.2f), 8.2f,
                        0xFF7A5A3A, Paint.Align.LEFT);
                text(cv, "×" + e.stock, bx0 - dp(4), cy + sp(3.5f), 9.6f, canEat ? 0xFF4A3524 : 0xFFA09480, Paint.Align.RIGHT);
                RectF btn = new RectF(bx0, cy - btnH / 2f, bx1, cy + btnH / 2f);
                int bbg = canEat ? 0xFFE8743C : 0xFFB8AD9A;
                int bbd = canEat ? 0xFF8A3414 : 0xFF7A6A55;
                panel(cv, btn.left, btn.top, btn.width(), btn.height(), bbg, bbd);
                label(cv, canEat ? "吃" : "吃完", btn.centerX(), btn.centerY(), 8.6f,
                        canEat ? 0xFFFFFFFF : 0xFFF0E8DC);
            }
        }
    }

    /** 不知名糊糊的小图标：一只碗里盛着灰绿色的糊状物。 */
    private void drawMushIcon(Canvas cv, float x, float y, float s) {
        p.setStyle(Paint.Style.FILL);
        // 碗
        p.setColor(0xFF6B4A2A);
        cv.drawOval(x + s * 0.08f, y + s * 0.40f, x + s * 0.92f, y + s * 0.94f, p);
        p.setColor(0xFFE8D6B2);
        cv.drawOval(x + s * 0.14f, y + s * 0.46f, x + s * 0.86f, y + s * 0.88f, p);
        // 糊状物
        p.setColor(0xFF8B8A5C);
        cv.drawOval(x + s * 0.18f, y + s * 0.28f, x + s * 0.82f, y + s * 0.68f, p);
        p.setColor(0xFFA6A372);
        cv.drawOval(x + s * 0.28f, y + s * 0.32f, x + s * 0.64f, y + s * 0.56f, p);
        // 小气泡/斑点
        p.setColor(0xFF6E7048);
        cv.drawCircle(x + s * 0.42f, y + s * 0.45f, s * 0.045f, p);
        cv.drawCircle(x + s * 0.60f, y + s * 0.40f, s * 0.035f, p);
        cv.drawCircle(x + s * 0.70f, y + s * 0.52f, s * 0.03f, p);
    }

    // ---------- 菜单 / 说明 ----------

    private void drawMenu(Canvas cv) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, menuRect.left, menuRect.top, menuRect.width(), menuRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        label(cv, "像素小农场", menuRect.centerX(), menuRect.top + dp(26), 14f, 0xFF4A3524);
        drawMenuBtn(cv, menuContRect, "继续游戏", 0xFF6FC24E, 0xFF2E6A26, 0xFFFFFFFF);
        drawMenuBtn(cv, menuMusicRect, "背景音乐", 0xFF4A90B8, 0xFF285A7A, 0xFFFFFFFF);
        drawMenuBtn(cv, menuHelpRect, "玩法说明", 0xFFF2C14E, 0xFF7A4A12, 0xFF4A3408);
        drawMenuBtn(cv, menuExitRect, "返回手柄", 0xFFE86A92, 0xFF8E3454, 0xFFFFFFFF);
    }

    private void drawMenuBtn(Canvas cv, RectF r, String s, int bg, int border, int fg) {
        panel(cv, r.left, r.top, r.width(), r.height(), bg, border);
        label(cv, s, r.centerX(), r.centerY(), 12.5f, fg);
    }

    /** 存档内背景音乐面板：开关 + 三种播放模式 + 曲目分页 + 导入 MP3 + 返回。 */
    private void drawGameMusic(Canvas cv) {
        if (store == null) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xAA000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, musicRect.left, musicRect.top, musicRect.width(), musicRect.height(), 0xFFF7E7C6, 0xFF7A4A2A);
        text(cv, "背景音乐", musicRect.left + dp(16), musicRect.top + dp(25), 15f, 0xFF4A3524, Paint.Align.LEFT);

        List<FarmMusic.Track> tracks = FarmMusic.allTracks(store);
        int total = tracks.size();
        int pages = Math.max(1, (total + MUSIC_ROWS - 1) / MUSIC_ROWS);
        musicPage = Math.max(0, Math.min(musicPage, pages - 1));
        String pageTxt = pages > 1 ? ("第 " + (musicPage + 1) + "/" + pages + " 页") : ("共 " + total + " 首");
        text(cv, pageTxt, musicPrevRect.left - dp(6), musicRect.top + dp(24), 8.8f, 0xFF7A5A3A, Paint.Align.RIGHT);
        // 翻页
        panel(cv, musicPrevRect.left, musicPrevRect.top, musicPrevRect.width(), musicPrevRect.height(),
                pages > 1 ? 0xFFE6CFA6 : 0xFFD8CDB8, pages > 1 ? 0xFF8A6A4A : 0xFFB0A48E);
        label(cv, "‹", musicPrevRect.centerX(), musicPrevRect.centerY(), 15f, pages > 1 ? 0xFF5A3A1E : 0xFFA09480);
        panel(cv, musicNextRect.left, musicNextRect.top, musicNextRect.width(), musicNextRect.height(),
                pages > 1 ? 0xFFE6CFA6 : 0xFFD8CDB8, pages > 1 ? 0xFF8A6A4A : 0xFFB0A48E);
        label(cv, "›", musicNextRect.centerX(), musicNextRect.centerY(), 15f, pages > 1 ? 0xFF5A3A1E : 0xFFA09480);
        // 关闭
        panel(cv, musicCloseRect.left, musicCloseRect.top, musicCloseRect.width(), musicCloseRect.height(), 0xFFE86A6A, 0xFF7A2A2A);
        label(cv, "×", musicCloseRect.centerX(), musicCloseRect.centerY(), 14f, 0xFFFFFFFF);

        boolean on = store.isMusicOn();
        // 开关行
        panel(cv, musicToggleRect.left, musicToggleRect.top, musicToggleRect.width(), musicToggleRect.height(), 0xFFFFF6E0, 0xFFC9A06A);
        text(cv, "背景音乐开关", musicToggleRect.left + dp(12), musicToggleRect.top + dp(19), 11f, 0xFF4A3524, Paint.Align.LEFT);
        text(cv, on ? "开启  ▸" : "关闭  ▸", musicToggleRect.right - dp(12), musicToggleRect.top + dp(19), 11f,
                on ? 0xFF2E7D32 : 0xFF9A6B00, Paint.Align.RIGHT);

        // 播放模式行
        float my = musicToggleRect.bottom + dp(6);
        float mh = musicToggleRect.height();
        panel(cv, musicToggleRect.left, my, musicToggleRect.width(), mh, 0xFFFFF6E0, 0xFFC9A06A);
        text(cv, "播放模式", musicToggleRect.left + dp(12), my + dp(19), 11f, 0xFF4A3524, Paint.Align.LEFT);
        int curMode = store.getMusicMode();
        for (int i = 0; i < 3; i++) {
            RectF sr = musicModeRects[i];
            boolean sel = curMode == i;
            panel(cv, sr.left, sr.top, sr.width(), sr.height(),
                    sel ? 0xFF5E9B44 : 0xFFF7E7C6, sel ? 0xFF2E6A26 : 0xFFB8895A);
            label(cv, FarmMusic.MODE_NAMES[i], sr.centerX(), sr.centerY(), 9.3f, sel ? 0xFFFFFFFF : 0xFF5A3A1E);
        }

        // 曲目列表
        String selKey = store.getSelectedMusic();
        int from = musicPage * MUSIC_ROWS;
        for (int i = 0; i < MUSIC_ROWS; i++) {
            int idx = from + i;
            if (idx >= total) break;
            FarmMusic.Track t = tracks.get(idx);
            RectF r = musicRowRects[i];
            boolean selected = t.key.equals(selKey);
            panel(cv, r.left, r.top, r.width(), r.height(),
                    selected ? 0xFFFFE6A8 : 0xFFFFF6E0, selected ? (on ? 0xFF5E9B44 : 0xFFC08A2A) : 0xFFC9A06A);
            text(cv, selected && on ? "♪" : "·", r.left + dp(12), r.top + r.height() / 2f + sp(4.2f), 12f,
                    selected ? (on ? 0xFF2E7D32 : 0xFFB06A1A) : 0xFFA08C70, Paint.Align.LEFT);
            text(cv, fit(t.name, r.width() - dp(76), 10.6f), r.left + dp(30), r.top + r.height() / 2f + sp(3.8f), 10.6f,
                    selected ? 0xFF3E2A12 : 0xFF4A3524, Paint.Align.LEFT);
            String tag = t.builtin ? "内置" : "导入";
            text(cv, tag + (selected ? " · 当前" : ""), r.right - dp(12), r.top + r.height() / 2f + sp(3.4f), 8.6f,
                    selected ? 0xFF2E6A26 : 0xFF9A7A52, Paint.Align.RIGHT);
        }

        // 提示
        float hy = musicImportRect.top - dp(26);
        text(cv, fit("点曲目切歌并开启；顺序/随机自动播下一首，单曲循环只重复当前曲。", musicRect.width() - dp(32), 8.4f),
                musicRect.left + dp(16), hy, 8.4f, 0xFF7B5A33, Paint.Align.LEFT);
        text(cv, fit("可导入自己的 .mp3，会保存在游戏里，下次打开还在。", musicRect.width() - dp(32), 8.4f),
                musicRect.left + dp(16), hy + sp(8.4f) * 1.55f, 8.4f, 0xFF7B5A33, Paint.Align.LEFT);

        // 底部按钮
        panel(cv, musicImportRect.left, musicImportRect.top, musicImportRect.width(), musicImportRect.height(), 0xFF4A90B8, 0xFF285A7A);
        label(cv, "＋ 导入 MP3", musicImportRect.centerX(), musicImportRect.centerY(), 10.6f, 0xFFFFFFFF);
        panel(cv, musicBackRect.left, musicBackRect.top, musicBackRect.width(), musicBackRect.height(), 0xFFC48847, 0xFF85552C);
        label(cv, "返回", musicBackRect.centerX(), musicBackRect.centerY(), 10.6f, 0xFFFFF4D8);
    }

    private void drawHelp(Canvas cv) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        panel(cv, helpRect.left, helpRect.top, helpRect.width(), helpRect.height(), 0xFFF9EFD8, 0xFF7A4A2A);
        label(cv, "玩法说明", helpRect.centerX(), helpRect.top + dp(22), 13.5f, 0xFF4A3524);
        String[] lines = {
                "· 右侧物品栏10格：工具/种子/树苗/水桶/食物/背包；点格子拿在手上，再点收起",
                "· 右下圆键是交互键：拿工具时自动用对应工具，锄地/播种/浇水/种树/灌木/摆灶台默认脚底下，其余自动找附近",
                "· 饱食度会随时间下降，睡觉不恢复，只能吃菜恢复；饿到0不能干活且走得更慢；点HUD饱食条或「食物」格打开食物袋",
                "· 水桶：小镇商店买后，在农场池塘边拿水桶按圆键打满清水×" + FarmGame.BUCKET_CAP + "；港口海水不能做饭",
                "· 柴火：用斧子砍树得木头×" + FarmGame.CHOP_WOOD + "、柴火×" + FarmGame.CHOP_FIREWOOD + "；灶台每次开火耗柴火×1",
                "· 灶台：小镇商店买后，打开背包点「灶台」摆到农场空草地；点灶台做饭，选1～3样食材随意搭配，配方不公开自己摸索",
                "· 任意搭配约九成做出该组合专属的自创菜（独立菜名/饱食度/隐藏效果，记入图鉴→自创菜），剩下一成煮成「不知名糊糊」：饱食+35、无隐藏效果、不进图鉴",
                "· 火候：指针停在中间完美区出锅×2，最左小条没熟、最右小条烧糊会浪费食材；做过的菜记入「图鉴→菜肴图鉴」",
                "· 菜肴恢复大量饱食度并带限时隐藏效果：健走=移速加快、省力=体力消耗减少、鱼运=钓鱼稀有率增加",
                "· 地图灌木结浆果：拿「收获篮」点它或按圆键采浆果×2；拿「斧子」铲除也得浆果×2，睡一觉又结果",
                "· 商店和睡觉必须去地点：小镇商店买卖/买水桶灶台路灯；点农舍进屋点床睡觉；点她的小屋只能看看；点屋里的门出去；农场大池塘西岸渡口码头坐船去港口",
                "· 道路/石板/码头不能开垦；普通树2天成材；果树第2天开花第3天结果；灌木种子第1天开花第2天结浆果",
                "· 背景音乐：右上角「・・・」→「背景音乐」在存档里也能开关、切歌、导入MP3，支持顺序播放/随机播放/单曲循环",
                "· 作物当天浇水睡一觉长1天；24点后睡算熬夜，凌晨2点昏倒自动回农舍；她自己有节奏地找农活干，不跟人、不锁你操作；点「说话」或点她聊天"
        };
        float ly = helpRect.top + dp(46);
        float lh = sp(10.5f) * 1.67f;
        for (String s : lines) {
            tp.setTextSize(sp(10.5f));
            // 长行自动缩一点字号，避免超出面板
            float fs = 10.5f;
            while (fs > 8.2f && tp.measureText(s) > helpRect.width() - dp(32)) {
                fs -= 0.4f;
                tp.setTextSize(sp(fs));
            }
            text(cv, s, helpRect.left + dp(18), ly, fs, 0xFF4A3524, Paint.Align.LEFT);
            ly += lh;
        }
        drawMenuBtn(cv, helpCloseRect, "我明白了", 0xFF6FC24E, 0xFF2E6A26, 0xFFFFFFFF);
    }

    // ---------- 睡觉转场 / 顶部提示 ----------

    private void drawSleep(Canvas cv, long now) {
        if (now >= sleepUntil) return;
        float t = (now - sleepStart) / (float) (sleepUntil - sleepStart);
        float alpha;
        if (t < 0.28f) alpha = t / 0.28f;
        else if (t < 0.72f) alpha = 1f;
        else alpha = Math.max(0f, (1f - t) / 0.28f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(((int) (255 * alpha)) << 24 | 0x0A1424);
        cv.drawRect(0, 0, getWidth(), getHeight(), p);
        int ta = (int) (255 * alpha);
        tp.setTextSize(sp(28f));
        text(cv, sleepTitle, getWidth() / 2f, getHeight() / 2f - dp(4), 28f, (ta << 24) | 0xFFF6DC, Paint.Align.CENTER);
        if (!sleepSub.isEmpty()) {
            text(cv, sleepSub, getWidth() / 2f, getHeight() / 2f + dp(28), 12f, (ta << 24) | 0xD8E8F8, Paint.Align.CENTER);
        }
    }

    private void drawToast(Canvas cv, long now) {
        if (toastText == null || now >= toastUntil) return;
        float left = toastUntil - now;
        float alpha = Math.min(1f, left / 350f);
        float ts = 11.5f;
        tp.setTextSize(sp(ts));
        float avail = mapSize - dp(16) - dp(28);
        float raw = tp.measureText(toastText);
        if (raw > avail && raw > 0) {
            ts = Math.max(8.5f, ts * avail / raw);
            tp.setTextSize(sp(ts));
            raw = tp.measureText(toastText);
        }
        float tw = Math.min(raw + dp(28), mapSize - dp(16));
        float th = dp(27);
        float tx = mapX + mapSize / 2f, ty = mapY + dp(10);
        p.setStyle(Paint.Style.FILL);
        p.setColor(((int) (170 * alpha)) << 24 | 0x1E140C);
        cv.drawRoundRect(tx - tw / 2, ty, tx + tw / 2, ty + th, dp(8), dp(8), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1));
        p.setColor(((int) (110 * alpha)) << 24 | 0xF7E7C6);
        cv.drawRoundRect(tx - tw / 2, ty, tx + tw / 2, ty + th, dp(8), dp(8), p);
        p.setStyle(Paint.Style.FILL);
        text(cv, toastText, tx, ty + th / 2 + sp(ts * 0.35f), ts, (((int) (255 * alpha)) << 24) | 0xFFF6E8, Paint.Align.CENTER);
    }
}