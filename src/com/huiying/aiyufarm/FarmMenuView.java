package com.huiying.aiyufarm;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 像素小农场 · 丰收季主界面（纯 Canvas 像素风，横屏）。
 * 左侧：开始游戏（存档列表/新存档/删除）、设置、查看更新、退出游戏；
 * 右侧：游戏名称「像素小农场」；背景：手绘像素丰收农场。
 */
public class FarmMenuView extends View {

    public interface Listener {
        void onNewSave();
        void onLoadSave(FarmStore.SaveInfo info);
        void onQuit();
        void onMusicToggle();
        void onMusicSelect(String key);
        void onMusicImport();
        void onMusicMode(int mode);
    }

    private static final int ST_MAIN = 0, ST_WORLDS = 1, ST_SETTINGS = 2, ST_UPDATES = 3, ST_CONFIRM_DELETE = 4, ST_MUSIC = 5;
    private static final int ROWS_PER_PAGE = 4;
    private static final int MUSIC_ROWS_PER_PAGE = 3;

    private static final int H_START = 1, H_SETTINGS = 2, H_UPDATES = 3, H_QUIT = 4, H_MUSIC = 5;
    private static final int H_BACK_MAIN = 10, H_NEW_SAVE = 11, H_LOAD = 12, H_DELETE_REQ = 13;
    private static final int H_PAGE_PREV = 14, H_PAGE_NEXT = 15;
    private static final int H_DELETE_OK = 16, H_DELETE_CANCEL = 17;
    private static final int H_TIME = 20, H_JOY = 21, H_JOYMODE = 26, H_AUTOSAVE = 22, H_REPLAY_TUT = 23, H_SET_BACK = 24;
    private static final int H_UPD_BACK = 25;
    private static final int H_MUSIC_TOGGLE = 30, H_MUSIC_TRACK = 31, H_MUSIC_IMPORT = 32, H_MUSIC_BACK = 33;
    private static final int H_MUSIC_PREV = 34, H_MUSIC_NEXT = 35, H_MUSIC_MODE = 36;

    private final FarmStore store;
    private Listener listener;
    private int state = ST_MAIN;
    private final List<FarmStore.SaveInfo> saves = new ArrayList<>();
    private int page = 0;
    private int musicPage = 0;
    private FarmStore.SaveInfo pendingDelete = null;

    private float scale = 1f, dw = 480f;
    private final Paint pix = new Paint();
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmpRect = new RectF();

    private static class Hit {
        final RectF r;
        final int id;
        final Object obj;
        Hit(int id, float l, float t, float r2, float b, Object obj) {
            this.r = new RectF(l, t, r2, b);
            this.id = id;
            this.obj = obj;
        }
        boolean contains(float x, float y) { return r.contains(x, y); }
    }

    private final ArrayList<Hit> hits = new ArrayList<>();
    private Hit pressed = null;

    private String toast = null;
    private long toastUntil = 0;

    public FarmMenuView(Context c, FarmStore store) {
        super(c);
        this.store = store;
        pix.setAntiAlias(false);
        pix.setFilterBitmap(false);
        pix.setStyle(Paint.Style.FILL);
        tp.setStyle(Paint.Style.FILL);
        setBackgroundColor(0xFF2A1A0E);
    }

    public void setListener(Listener l) { this.listener = l; }

    /** 每次回到主界面或存档变化时刷新。 */
    public void refresh() {
        saves.clear();
        saves.addAll(store.listSaves());
        int maxPage = Math.max(0, (saves.size() - 1) / ROWS_PER_PAGE);
        if (page > maxPage) page = maxPage;
        if (page < 0) page = 0;
        invalidate();
    }

    public void resetToMain() {
        state = ST_MAIN;
        pendingDelete = null;
        musicPage = 0;
        pressed = null;
        refresh();
    }

    /** 导入/切歌后调用：让音乐列表回到第一页并重绘。 */
    public void onMusicLibraryChanged() {
        musicPage = 0;
        invalidate();
    }

    public boolean handleBack() {
        if (state == ST_CONFIRM_DELETE) {
            pendingDelete = null;
            state = ST_WORLDS;
            invalidate();
            return true;
        }
        if (state != ST_MAIN) {
            state = ST_MAIN;
            invalidate();
            return true;
        }
        return false;
    }

    private void toast(String s) {
        toast = s;
        toastUntil = SystemClock.uptimeMillis() + 2000;
        postInvalidateOnAnimation();
    }

    // ======================= 设计坐标换算（270 高，宽度随屏幕比例延伸） =======================

    private void ensureMetrics() {
        float h = getHeight();
        if (h <= 0) return;
        scale = h / 270f;
        dw = getWidth() / scale;
    }

    private float ux(float x) { return x * scale; }

    /** 像素矩形（设计坐标 -> 屏幕整数像素，保证像素边缘清晰）。 */
    private void pr(Canvas cv, int color, float x, float y, float w, float h) {
        pix.setColor(color);
        float l = Math.round(x * scale), t = Math.round(y * scale);
        float r = Math.round((x + w) * scale), b = Math.round((y + h) * scale);
        if (r > l && b > t) cv.drawRect(l, t, r, b, pix);
    }

    private void prR(Canvas cv, int color, float x, float y, float w, float h) {
        pix.setColor(color);
        cv.drawRoundRect(x * scale, y * scale, (x + w) * scale, (y + h) * scale, 5 * scale, 5 * scale, pix);
    }

    private void tx(Canvas cv, String s, float x, float y, float size, int color, Paint.Align align, boolean bold) {
        // 小字号配轻阴影，避免大偏移阴影像重影
        txShadow(cv, s, x, y, size, color, align, bold, 0x66000000, 0.6f);
    }

    private void txShadow(Canvas cv, String s, float x, float y, float size, int color,
                          Paint.Align align, boolean bold, int shadowColor, float shadowOff) {
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tp.setTextSize(size * scale);
        tp.setTextAlign(align);
        tp.clearShadowLayer();
        if (shadowColor != 0) {
            tp.setColor(shadowColor);
            cv.drawText(s, x * scale + shadowOff * scale, y * scale + shadowOff * scale, tp);
        }
        tp.setColor(color);
        cv.drawText(s, x * scale, y * scale, tp);
    }

    private void txOutline(Canvas cv, String s, float x, float y, float size, int fill, int outline,
                           Paint.Align align) {
        // 用描边画笔一次性画外轮廓，再叠填充，避免多方向叠字产生重影
        strokeP.setTypeface(Typeface.DEFAULT_BOLD);
        strokeP.setTextSize(size * scale);
        strokeP.setTextAlign(align);
        strokeP.setStyle(Paint.Style.STROKE);
        strokeP.setStrokeJoin(Paint.Join.ROUND);
        strokeP.setStrokeWidth(Math.max(2f, size * 0.10f) * scale);
        strokeP.setColor(outline);
        strokeP.clearShadowLayer();
        cv.drawText(s, x * scale, y * scale, strokeP);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextSize(size * scale);
        tp.setTextAlign(align);
        tp.clearShadowLayer();
        tp.setColor(fill);
        cv.drawText(s, x * scale, y * scale, tp);
    }

    private void addHit(int id, float l, float t, float r, float b, Object obj) {
        hits.add(new Hit(id, l, t, r, b, obj));
    }

    private void addHit(int id, RectF r, Object obj) {
        hits.add(new Hit(id, r.left, r.top, r.right, r.bottom, obj));
    }

    // ======================= 绘制入口 =======================

    @Override
    protected void onDraw(Canvas cv) {
        ensureMetrics();
        hits.clear();
        long now = SystemClock.uptimeMillis();
        drawHarvestScene(cv);
        drawScrims(cv);
        drawTitleArea(cv, now);
        drawMainButtons(cv);

        if (state == ST_WORLDS) drawWorlds(cv);
        else if (state == ST_SETTINGS) drawSettings(cv);
        else if (state == ST_UPDATES) drawUpdates(cv);
        else if (state == ST_CONFIRM_DELETE) drawDeleteConfirm(cv);
        else if (state == ST_MUSIC) drawMusic(cv);

        drawToast(cv, now);
        if (toastUntil > now) postInvalidateDelayed(80);
        else postInvalidateDelayed(160); // 飘落叶子的小动画
    }

    private void drawScrims(Canvas cv) {
        // 左侧按钮区 + 右侧标题区轻微压暗，保证文字清晰，同时保留丰收背景
        pix.setColor(0x2E1A0E00);
        cv.drawRect(0, ux(86), ux(214), ux(262), pix);
        cv.drawRect(ux(dw - 224), ux(58), ux(dw), ux(226), pix);
    }

    // ======================= 丰收农场像素背景 =======================

    private void drawHarvestScene(Canvas cv) {
        // 天空：暖色分层晚霞
        int[] sky = {0xFFF2A65A, 0xFFF6B96D, 0xFFF9CC82, 0xFFFBDD99, 0xFFFFE9B2};
        float bandH = 122f / sky.length;
        for (int i = 0; i < sky.length; i++) pr(cv, sky[i], 0, i * bandH, dw, bandH + 1);

        // 太阳 + 光晕（像素方块）
        float sunX = dw * 0.47f, sunY = 30f;
        pr(cv, 0x55FFF0B8, sunX - 30, sunY - 30, 60, 60);
        pr(cv, 0x66FFE28C, sunX - 24, sunY - 24, 48, 48);
        pr(cv, 0xFFFFD25A, sunX - 16, sunY - 16, 32, 32);
        pr(cv, 0xFFFFE48E, sunX - 11, sunY - 11, 22, 22);
        pr(cv, 0xFFFFF2BD, sunX - 7, sunY - 7, 14, 14);
        int[] ray = {0, -26, 0, 4, 34, 0, -34, 0, 0, 26, -25, 0, 25, 0, 0, -26};
        for (int i = 0; i < ray.length; i += 4) {
            pr(cv, 0xAAFFE9A8, sunX + ray[i] - 2, sunY + ray[i + 1] - 2, 4, 4);
        }

        // 云朵（方块叠成）
        drawCloud(cv, 24, 28, 1.0f);
        drawCloud(cv, dw * 0.22f, 16, 0.8f);
        drawCloud(cv, dw * 0.63f, 38, 0.9f);
        drawCloud(cv, dw * 0.80f, 20, 0.65f);

        // 远山（阶梯状像素剪影）
        for (float x = -8; x < dw + 8; x += 8) {
            int y1 = 108 - (int) (10 * Math.sin(x / 66f)) - (int) (5 * Math.sin(x / 27f + 1.2f));
            pr(cv, 0xFFC59A52, x, y1, 8, 140 - y1);
        }
        for (float x = -8; x < dw + 8; x += 8) {
            int y2 = 120 - (int) (7 * Math.sin(x / 54f + 2.0f));
            pr(cv, 0xFF9F9A45, x, y2, 8, 150 - y2);
        }

        // 中景草地
        pr(cv, 0xFF8FA345, 0, 132, dw, 22);
        pr(cv, 0xFF7E9440, 0, 148, dw, 10);

        // 谷仓（红墙白边 + 深红屋顶 + 大门 + 小窗）
        float bx = dw * 0.50f - 36;
        pr(cv, 0xFF6E3A22, bx - 3, 104, 78, 46);
        pr(cv, 0xFFB94A36, bx, 106, 72, 42);
        pr(cv, 0xFF8E3529, bx - 4, 101, 80, 5);
        pr(cv, 0xFF8E3529, bx + 4, 96, 64, 5);
        pr(cv, 0xFF8E3529, bx + 14, 91, 44, 5);
        pr(cv, 0xFF8E3529, bx + 25, 86, 22, 5);
        pr(cv, 0xFFF4E7C0, bx, 111, 72, 4);
        pr(cv, 0xFFF4E7C0, bx, 147, 72, 3);
        pr(cv, 0xFF6B2D22, bx + 24, 124, 24, 25);
        pr(cv, 0xFFF4E7C0, bx + 24, 124, 24, 3);
        pr(cv, 0xFFF4E7C0, bx + 24, 146, 24, 3);
        pr(cv, 0xFFF4E7C0, bx + 34, 124, 3, 25);
        pr(cv, 0xFFFFE28A, bx + 10, 118, 8, 8);
        pr(cv, 0xFF6B3A22, bx + 12, 118, 1.5f, 8);
        pr(cv, 0xFF6B3A22, bx + 10, 121, 8, 1.5f);
        pr(cv, 0xFFFFE28A, bx + 54, 118, 8, 8);
        pr(cv, 0xFF6B3A22, bx + 56, 118, 1.5f, 8);
        pr(cv, 0xFF6B3A22, bx + 54, 121, 8, 1.5f);

        // 谷仓旁筒仓
        float siloX = bx + 77;
        pr(cv, 0xFF6E3A22, siloX - 2, 101, 22, 49);
        pr(cv, 0xFFD9D2BC, siloX, 103, 18, 45);
        pr(cv, 0xFFB8B09B, siloX, 110, 18, 2);
        pr(cv, 0xFFB8B09B, siloX, 122, 18, 2);
        pr(cv, 0xFFB8B09B, siloX, 134, 18, 2);
        pr(cv, 0xFF8C5138, siloX + 2, 97, 14, 4);
        pr(cv, 0xFF6E3A22, siloX + 5, 93, 8, 4);

        // 稻草人
        float scX = dw * 0.34f;
        pr(cv, 0xFF6B4428, scX, 138, 3, 32);
        pr(cv, 0xFF6B4428, scX - 10, 146, 23, 3);
        pr(cv, 0xFFC9813D, scX - 8, 142, 19, 15);
        pr(cv, 0xFFE4A34E, scX - 12, 145, 27, 4);
        pr(cv, 0xFFEBD18E, scX - 4, 134, 11, 9);
        pr(cv, 0xFF9A6A38, scX - 8, 132, 19, 3);
        pr(cv, 0xFF7F5129, scX - 4, 127, 11, 5);
        pr(cv, 0xFF4A3220, scX - 2, 137, 2, 2);
        pr(cv, 0xFF4A3220, scX + 4, 137, 2, 2);

        // 苹果树
        float treeX = dw - 52;
        pr(cv, 0xFF5E3B22, treeX + 12, 128, 8, 32);
        pr(cv, 0xFF4C7332, treeX - 6, 106, 44, 26);
        pr(cv, 0xFF5C8A3B, treeX, 98, 32, 16);
        pr(cv, 0xFF6B9A45, treeX + 4, 100, 22, 10);
        pr(cv, 0xFF4C7332, treeX - 10, 114, 10, 14);
        pr(cv, 0xFF4C7332, treeX + 32, 112, 10, 15);
        pr(cv, 0xFFD94332, treeX + 4, 112, 4, 4);
        pr(cv, 0xFFD94332, treeX + 20, 107, 4, 4);
        pr(cv, 0xFFD94332, treeX + 28, 120, 4, 4);
        pr(cv, 0xFFD94332, treeX + 10, 124, 4, 4);
        pr(cv, 0xFF7AA14A, treeX - 4, 160, 48, 5);

        // 远处风车（右侧山丘上）
        float wmX = dw - 104;
        pr(cv, 0xFF7D6A52, wmX, 98, 5, 36);
        pr(cv, 0xFF6B5A44, wmX + 1, 96, 3, 4);
        pr(cv, 0xFFE8D8B0, wmX - 12, 100, 12, 3);
        pr(cv, 0xFFE8D8B0, wmX - 2, 90, 3, 12);
        pr(cv, 0xFFE8D8B0, wmX + 3, 100, 12, 3);
        pr(cv, 0xFFE8D8B0, wmX - 2, 103, 3, 12);

        // 木栅栏横穿院子
        for (float x = 0; x < dw; x += 26) {
            pr(cv, 0xFF7A5230, x, 156, 5, 17);
            pr(cv, 0xFFA06D42, x + 1, 157, 2, 5);
        }
        pr(cv, 0xFF8D623B, 0, 160, dw, 3);
        pr(cv, 0xFF8D623B, 0, 167, dw, 3);

        // 前景农田：一排排垄沟
        pr(cv, 0xFFB98246, 0, 176, dw, 94);
        for (int i = 0; i < 8; i++) {
            int col = (i % 2 == 0) ? 0xFFA9713B : 0xFFC99252;
            pr(cv, col, 0, 180 + i * 11, dw, 5);
        }

        // 麦田 / 玉米行（竖直像素杆 + 金黄麦穗）
        for (int row = 0; row < 5; row++) {
            float y = 188 + row * 15;
            for (float x = 8; x < dw; x += 9) {
                if ((Math.round(x / 9) + row) % 5 == 0) continue;
                int h = 9 + (int) (3 * Math.abs(Math.sin(x * 0.31f + row)));
                pr(cv, 0xFFC89637, x, y + 4 - h, 2, h);
                pr(cv, 0xFFEFC855, x - 1.5f, y + 1 - h, 5, 4);
                pr(cv, 0xFFDBAA3D, x + 1, y + 5 - h, 2, 5);
            }
        }

        // 前景大南瓜（像素阶梯造型）
        drawPumpkin(cv, dw * 0.36f, 232, 1.0f);
        drawPumpkin(cv, dw * 0.43f, 244, 0.8f);
        drawPumpkin(cv, dw * 0.62f, 236, 1.1f);
        drawPumpkin(cv, dw * 0.70f, 250, 0.75f);
        drawPumpkin(cv, 24, 244, 0.85f);

        // 干草捆（前景）
        drawHay(cv, 62, 224, 34, 22);
        drawHay(cv, dw - 110, 230, 38, 24);
        drawHay(cv, dw * 0.55f, 222, 26, 17);

        // 木箱装南瓜
        float crateX = dw * 0.48f;
        pr(cv, 0xFF4A2C17, crateX - 2, 228, 42, 26);
        pr(cv, 0xFF9A6637, crateX, 230, 38, 22);
        pr(cv, 0xFF7B4E29, crateX, 238, 38, 2);
        pr(cv, 0xFF7B4E29, crateX + 18, 230, 2, 22);
        pr(cv, 0xFFE9792C, crateX + 5, 222, 12, 10);
        pr(cv, 0xFFF59B45, crateX + 7, 224, 4, 4);
        pr(cv, 0xFFE9792C, crateX + 20, 224, 13, 9);
        pr(cv, 0xFFF59B45, crateX + 23, 226, 4, 3);
        pr(cv, 0xFF4F7A2B, crateX + 10, 219, 3, 4);
        pr(cv, 0xFF4F7A2B, crateX + 25, 221, 3, 4);

        // 小路（从谷仓门口延伸到画面下方）
        pr(cv, 0xFFD2A86B, bx + 27, 149, 18, 18);
        pr(cv, 0xFFD2A86B, bx + 18, 166, 36, 18);
        pr(cv, 0xFFD2A86B, bx + 6, 183, 60, 20);
        pr(cv, 0xFFD2A86B, bx - 10, 202, 92, 24);
        pr(cv, 0xFFD2A86B, bx - 28, 225, 128, 45);
        pr(cv, 0xFFC2955A, bx + 28, 150, 4, 16);
        pr(cv, 0xFFC2955A, bx + 26, 184, 5, 18);
        pr(cv, 0xFFC2955A, bx + 10, 226, 6, 40);

        // 天空小鸟
        pr(cv, 0xFF5A4634, dw * 0.30f, 54, 5, 2);
        pr(cv, 0xFF5A4634, dw * 0.30f - 2, 52, 2, 2);
        pr(cv, 0xFF5A4634, dw * 0.30f + 5, 52, 2, 2);
        pr(cv, 0xFF5A4634, dw * 0.33f, 44, 4, 2);
        pr(cv, 0xFF5A4634, dw * 0.33f - 2, 42, 2, 2);
        pr(cv, 0xFF5A4634, dw * 0.33f + 4, 42, 2, 2);
    }

    private void drawCloud(Canvas cv, float x, float y, float s) {
        int c = 0xCCFFF4DC;
        int c2 = 0x99FFE9C4;
        pr(cv, c2, x + 8 * s, y - 8 * s, 24 * s, 10 * s);
        pr(cv, c, x, y, 44 * s, 12 * s);
        pr(cv, c, x + 8 * s, y - 6 * s, 24 * s, 8 * s);
        pr(cv, c2, x + 6 * s, y + 12 * s, 32 * s, 4 * s);
    }

    private void drawPumpkin(Canvas cv, float x, float y, float s) {
        // 像素阶梯南瓜：宽 26*s 高 20*s，x/y 为左上角
        int body = 0xFFE8792B, hi = 0xFFF59A45, dk = 0xFFB8551F, stem = 0xFF4F7A2B;
        pr(cv, dk, x + 6 * s, y + 3 * s, 14 * s, 2 * s);
        pr(cv, dk, x + 3 * s, y + 5 * s, 20 * s, 12 * s);
        pr(cv, dk, x + 6 * s, y + 17 * s, 14 * s, 2 * s);
        pr(cv, body, x + 4 * s, y + 4 * s, 18 * s, 14 * s);
        pr(cv, body, x + 2 * s, y + 7 * s, 22 * s, 8 * s);
        pr(cv, hi, x + 6 * s, y + 6 * s, 6 * s, 4 * s);
        pr(cv, hi, x + 16 * s, y + 6 * s, 3 * s, 3 * s);
        pr(cv, 0xFF9C471B, x + 9 * s, y + 6 * s, 2 * s, 11 * s);
        pr(cv, 0xFF9C471B, x + 15 * s, y + 6 * s, 2 * s, 11 * s);
        pr(cv, stem, x + 12 * s, y, 4 * s, 4 * s);
        pr(cv, stem, x + 16 * s, y + 1 * s, 3 * s, 2 * s);
    }

    private void drawHay(Canvas cv, float x, float y, float w, float h) {
        pr(cv, 0xFF6B4A25, x - 1.5f, y - 1.5f, w + 3, h + 3);
        pr(cv, 0xFFE0B24C, x, y, w, h);
        pr(cv, 0xFFF0C968, x, y, w, 3);
        pr(cv, 0xFFC49236, x, y + h * 0.42f, w, 2.5f);
        pr(cv, 0xFFC49236, x, y + h * 0.72f, w, 2);
        pr(cv, 0xFFB37E2C, x + w * 0.28f, y, 2, h);
        pr(cv, 0xFFB37E2C, x + w * 0.68f, y, 2, h);
    }

    // ======================= 右侧标题 =======================

    private void drawTitleArea(Canvas cv, long now) {
        float cx = dw - 112;
        // 标题木牌底衬
        pr(cv, 0x66241208, cx - 98, 72, 204, 104);
        pr(cv, 0x33FFE0A0, cx - 98, 72, 204, 2);
        // 主标题
        txOutline(cv, "像素小农场", cx, 121, 35, 0xFFFFF1C8, 0xFF4A2A12, Paint.Align.CENTER);
        txOutline(cv, "和爱语一起过丰收季", cx, 147, 14, 0xFFFFE0A6, 0xFF4A2A12, Paint.Align.CENTER);

        // 小木牌：版本 + 存档数
        float pw = 166, ph = 24;
        float px = cx - pw / 2, py = 162;
        pr(cv, 0xAA2A1808, px + 2, py + 3, pw, ph);
        pr(cv, 0xFF4A2A12, px, py, pw, ph);
        pr(cv, 0xFFE7C17C, px + 2, py + 2, pw - 4, ph - 4);
        int count = saves.size();
        tx(cv, "v1.17.1 · 存档 " + count + " 个", cx, py + 16, 10.5f, 0xFF5A381C, Paint.Align.CENTER, true);

        // 底部飘落的小叶子点缀
        float t = (now % 4000) / 4000f;
        float lx = dw - 70 + 12 * (float) Math.sin(t * 6.28f);
        float ly = 196 + 14 * t;
        pr(cv, 0xFFD9792C, lx, ly, 4, 3);
        pr(cv, 0xFFE8A63A, dw - 180 - 10 * (float) Math.sin(t * 6.28f + 1f), 186 + 18 * t, 3, 3);

        tx(cv, "触摸按钮操作 · 进度自动保存", dw - 18, 258, 9, 0xFFF8E9C8, Paint.Align.RIGHT, false);
    }

    // ======================= 左侧主按钮 =======================

    private void drawMainButtons(Canvas cv) {
        float x = 24, w = 176, h = 29, y = 86, gap = 4;
        drawPixelButton(cv, x, y, w, h, H_START, "▶  开始游戏", 0xFF5E9B44, 0xFF3F6C2D, 0xFFFFF6DA);
        drawPixelButton(cv, x, y + (h + gap), w, h, H_MUSIC, "♪  背景音乐", 0xFF8A63B8, 0xFF5D3F86, 0xFFFFF4FF);
        drawPixelButton(cv, x, y + (h + gap) * 2, w, h, H_SETTINGS, "⚙  设置", 0xFFC48847, 0xFF85552C, 0xFFFFF4D8);
        drawPixelButton(cv, x, y + (h + gap) * 3, w, h, H_UPDATES, "📜  查看更新", 0xFF5B86A8, 0xFF395B75, 0xFFFFF4D8);
        drawPixelButton(cv, x, y + (h + gap) * 4, w, h, H_QUIT, "⏻  退出游戏", 0xFFAA5840, 0xFF733728, 0xFFFFF4D8);
        tx(cv, "丰收季 · 像素田园", 24, 263, 9, 0xFFF3DFB8, Paint.Align.LEFT, false);
    }

    private void drawPixelButton(Canvas cv, float x, float y, float w, float h, int id,
                                 String label, int bg, int dark, int textColor) {
        boolean isPressed = pressed != null && pressed.id == id;
        float ox = isPressed ? 1.5f : 0f, oy = isPressed ? 2f : 0f;
        addHit(id, x, y, x + w, y + h, null);
        // 投影
        pr(cv, 0xAA1E1208, x + 3, y + 4, w, h);
        // 深色描边
        pr(cv, 0xFF34200F, x + ox, y + oy, w, h);
        // 主体
        pr(cv, isPressed ? dark : bg, x + 2 + ox, y + 2 + oy, w - 4, h - 4);
        if (!isPressed) {
            pr(cv, 0x55FFFFFF, x + 3 + ox, y + 3 + oy, w - 6, 2);
            pr(cv, 0x33FFFFFF, x + 3 + ox, y + 3 + oy, 2, h - 8);
            pr(cv, 0x33000000, x + 3 + ox, y + h - 5 + oy, w - 6, 2);
        }
        // 像素角装饰
        pr(cv, 0xFF34200F, x + 2, y + 2, 3, 3);
        pr(cv, 0xFF34200F, x + w - 5, y + 2, 3, 3);
        pr(cv, 0xFF34200F, x + 2, y + h - 5, 3, 3);
        pr(cv, 0xFF34200F, x + w - 5, y + h - 5, 3, 3);
        // 文字
        txShadow(cv, label, x + w / 2 + ox, y + h / 2 + 5.5f + oy, 15, textColor,
                Paint.Align.CENTER, true, 0x881E1208, 0.85f);
    }

    // ======================= 木框面板公共绘制 =======================

    private void drawPanel(Canvas cv, float x, float y, float w, float h, String title) {
        pr(cv, 0xAA160D06, x + 4, y + 5, w, h);
        pr(cv, 0xFF3B2413, x, y, w, h);
        pr(cv, 0xFFF6E7C2, x + 4, y + 4, w - 8, h - 8);
        pr(cv, 0xFFE7C17C, x + 4, y + 4, w - 8, 30);
        pr(cv, 0xFFC89A52, x + 4, y + 33, w - 8, 2);
        pr(cv, 0xFF8A5B2B, x + 4, y + 4, w - 8, 3);
        pr(cv, 0xFF8A5B2B, x + 4, y + h - 7, w - 8, 3);
        pr(cv, 0xFF8A5B2B, x + 4, y + 4, 3, h - 8);
        pr(cv, 0xFF8A5B2B, x + w - 7, y + 4, 3, h - 8);
        txOutline(cv, title, x + w / 2, y + 25, 16, 0xFFFFF6DA, 0xFF5A381C, Paint.Align.CENTER);
    }

    private void drawSmallButton(Canvas cv, float x, float y, float w, float h, int id,
                                 String label, int bg, int dark, int textColor, Object obj) {
        boolean isP = pressed != null && pressed.id == id;
        float oy = isP ? 1.5f : 0f;
        addHit(id, x, y, x + w, y + h, obj);
        pr(cv, 0xAA2A1808, x + 2, y + 3, w, h);
        pr(cv, 0xFF3B2413, x, y + oy, w, h);
        pr(cv, isP ? dark : bg, x + 2, y + 2 + oy, w - 4, h - 4);
        if (!isP) pr(cv, 0x44FFFFFF, x + 3, y + 3 + oy, w - 6, 2);
        txShadow(cv, label, x + w / 2, y + h / 2 + 4.5f + oy, Math.min(13, h * 0.5f),
                textColor, Paint.Align.CENTER, true, 0x771E1208, 0.65f);
    }

    // ======================= 存档列表 =======================

    private void drawWorlds(Canvas cv) {
        float pw = Math.min(430f, dw - 70f);
        float px = (dw - pw) / 2f, py = 20, ph = 232;
        drawPanel(cv, px, py, pw, ph, "选择存档");

        int total = saves.size();
        int pages = Math.max(1, (total + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
        if (page >= pages) page = pages - 1;
        if (page < 0) page = 0;

        if (total == 0) {
            tx(cv, "还没有存档，点下面「开启新存档」开始第一座农场吧！", dw / 2, 122, 12.5f,
                    0xFF6E4E2B, Paint.Align.CENTER, true);
            tx(cv, "进度会自动保存，下次可以接着玩。", dw / 2, 145, 10.5f, 0xFF8A6A44, Paint.Align.CENTER, false);
        } else {
            int from = page * ROWS_PER_PAGE;
            int to = Math.min(total, from + ROWS_PER_PAGE);
            float rowX = px + 18, rowW = pw - 36, rowH = 29;
            float rowY = py + 44;
            for (int i = from; i < to; i++) {
                FarmStore.SaveInfo s = saves.get(i);
                float y = rowY + (i - from) * (rowH + 5);
                drawSaveRow(cv, rowX, y, rowW, rowH, s);
            }
            if (pages > 1) {
                // 页码 + 翻页
                float ny = py + 22;
                addHit(H_PAGE_PREV, px + pw - 132, ny - 13, px + pw - 108, ny + 11, null);
                addHit(H_PAGE_NEXT, px + pw - 44, ny - 13, px + pw - 20, ny + 11, null);
                tx(cv, "‹", px + pw - 120, ny + 6, 16, page > 0 ? 0xFF5A381C : 0xFFB59B76, Paint.Align.CENTER, true);
                tx(cv, "›", px + pw - 32, ny + 6, 16, page < pages - 1 ? 0xFF5A381C : 0xFFB59B76, Paint.Align.CENTER, true);
                tx(cv, (page + 1) + "/" + pages, px + pw - 76, ny + 5, 10, 0xFF6E4E2B, Paint.Align.CENTER, true);
            } else {
                tx(cv, "共 " + total + " 个存档", px + pw - 30, py + 25, 9.5f, 0xFF6E4E2B, Paint.Align.RIGHT, false);
            }
        }

        // 底部按钮：开启新存档 / 返回
        float by = py + ph - 46, bh = 30;
        float bwNew = 168, bwBack = 88;
        float totalW = bwNew + 10 + bwBack;
        float bx = (dw - totalW) / 2f;
        drawSmallButton(cv, bx, by, bwNew, bh, H_NEW_SAVE, "＋  开启新存档",
                0xFF5E9B44, 0xFF3F6C2D, 0xFFFFF6DA, null);
        drawSmallButton(cv, bx + bwNew + 10, by, bwBack, bh, H_BACK_MAIN, "返回",
                0xFFC48847, 0xFF85552C, 0xFFFFF4D8, null);
    }

    private void drawSaveRow(Canvas cv, float x, float y, float w, float h, FarmStore.SaveInfo s) {
        addHit(H_LOAD, x, y, x + w, y + h, s);
        boolean isP = pressed != null && pressed.id == H_LOAD && pressed.obj == s;
        pr(cv, 0xFFD9B97A, x + 2, y + 2, w, h);
        pr(cv, 0xFF3B2413, x, y, w, h);
        pr(cv, isP ? 0xFFE8D4A6 : 0xFFFBF0D2, x + 2, y + 2, w - 4, h - 4);
        pr(cv, 0xFFFFFBF0, x + 3, y + 3, w - 6, 2);
        // 选中高亮条
        pr(cv, 0xFF5E9B44, x + 2, y + 2, 5, h - 4);
        tx(cv, s.name, x + 15, y + 13.5f, 12.5f, 0xFF4A2E14, Paint.Align.LEFT, true);
        String sub = "第 " + s.day + " 天 · 金币 " + s.money + " · " + s.timeLabel()
                + (s.tutorialActive ? " · 教程中" : "");
        tx(cv, sub, x + 15, y + 25.5f, 8.8f, 0xFF7B5A33, Paint.Align.LEFT, false);
        // 删除按钮
        float dwid = 42, dh = 19;
        float dx = x + w - dwid - 6, dy = y + (h - dh) / 2;
        drawSmallButton(cv, dx, dy, dwid, dh, H_DELETE_REQ, "删除",
                0xFFC06652, 0xFF823C2F, 0xFFFFF4E8, s);
    }

    private void drawDeleteConfirm(Canvas cv) {
        // 先补齐背景被世界列表顶掉的点击区（禁止误点）
        pix.setColor(0x99100804);
        cv.drawRect(0, 0, getWidth(), getHeight(), pix);
        float w = 292, h = 116, x = (dw - w) / 2, y = (270 - h) / 2;
        pr(cv, 0xCC160D06, x + 4, y + 5, w, h);
        pr(cv, 0xFF3B2413, x, y, w, h);
        pr(cv, 0xFFF6E7C2, x + 4, y + 4, w - 8, h - 8);
        pr(cv, 0xFFE7C17C, x + 4, y + 4, w - 8, 28);
        txOutline(cv, "删除存档", x + w / 2, y + 23, 15, 0xFFFFF6DA, 0xFF5A381C, Paint.Align.CENTER);
        String name = pendingDelete == null ? "" : pendingDelete.name;
        tx(cv, "确定删除「" + name + "」吗？", x + w / 2, y + 55, 12.5f, 0xFF4A2E14, Paint.Align.CENTER, true);
        tx(cv, "删除后无法恢复哦。", x + w / 2, y + 73, 10, 0xFF8A6A44, Paint.Align.CENTER, false);
        float bw = 94, bh = 26;
        float by = y + h - 36;
        drawSmallButton(cv, x + 35, by, bw, bh, H_DELETE_OK, "删除",
                0xFFC06652, 0xFF823C2F, 0xFFFFF4E8, null);
        drawSmallButton(cv, x + w - 35 - bw, by, bw, bh, H_DELETE_CANCEL, "取消",
                0xFFC48847, 0xFF85552C, 0xFFFFF4D8, null);
    }

    // ======================= 背景音乐 =======================

    private String fitText(String s, float maxW, float size, boolean bold) {
        if (s == null) return "";
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tp.clearShadowLayer();
        tp.setTextSize(size * scale);
        float maxPx = maxW * scale;
        if (tp.measureText(s) <= maxPx) return s;
        String ell = "…";
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() > 1 && tp.measureText(sb.toString() + ell) > maxPx) {
            sb.deleteCharAt(sb.length() - 1);
        }
        return sb.toString() + ell;
    }

    private void drawMusic(Canvas cv) {
        float pw = Math.min(430f, dw - 70f);
        float px = (dw - pw) / 2f, py = 10, ph = 250;
        drawPanel(cv, px, py, pw, ph, "背景音乐");

        List<FarmMusic.Track> tracks = FarmMusic.allTracks(store);
        int total = tracks.size();
        int pages = Math.max(1, (total + MUSIC_ROWS_PER_PAGE - 1) / MUSIC_ROWS_PER_PAGE);
        if (musicPage >= pages) musicPage = pages - 1;
        if (musicPage < 0) musicPage = 0;

        if (pages > 1) {
            float ny = py + 16;
            addHit(H_MUSIC_PREV, px + pw - 118, ny - 14, px + pw - 94, ny + 12, null);
            addHit(H_MUSIC_NEXT, px + pw - 42, ny - 14, px + pw - 18, ny + 12, null);
            tx(cv, "‹", px + pw - 106, ny + 5, 16, musicPage > 0 ? 0xFF5A381C : 0xFFB59B76, Paint.Align.CENTER, true);
            tx(cv, "›", px + pw - 30, ny + 5, 16, musicPage < pages - 1 ? 0xFF5A381C : 0xFFB59B76, Paint.Align.CENTER, true);
            tx(cv, (musicPage + 1) + "/" + pages, px + pw - 68, ny + 3, 9.5f, 0xFF6E4E2B, Paint.Align.CENTER, true);
        } else {
            tx(cv, "共 " + total + " 首", px + pw - 20, py + 21, 9.2f, 0xFF6E4E2B, Paint.Align.RIGHT, false);
        }

        float x = px + 20, w = pw - 40, h = 22;
        float y = py + 36;
        drawSettingRow(cv, x, y, w, h, H_MUSIC_TOGGLE, "背景音乐开关",
                store.isMusicOn() ? "开启  ▸" : "关闭  ▸");

        // 播放模式三选一：顺序播放 / 随机播放 / 单曲循环
        float my = y + h + 4;
        addHitModeRowBg(cv, x, my, w, h, "播放模式");
        float segW = 74, segGap = 4;
        float segX0 = x + w - 6 - (segW * 3 + segGap * 2);
        int curMode = store.getMusicMode();
        for (int i = 0; i < 3; i++) {
            float sx = segX0 + i * (segW + segGap);
            boolean sel = curMode == i;
            addHit(H_MUSIC_MODE, sx, my + 3, sx + segW, my + h - 3, i);
            boolean isP = pressed != null && pressed.id == H_MUSIC_MODE && pressed.obj instanceof Integer && (Integer) pressed.obj == i;
            pr(cv, 0xFF3B2413, sx, my + 3, segW, h - 6);
            pr(cv, sel ? (isP ? 0xFF4F8A39 : 0xFF5E9B44) : (isP ? 0xFFE8D4A6 : 0xFFFBF0D2), sx + 1.5f, my + 4.5f, segW - 3, h - 9);
            tx(cv, FarmMusic.MODE_NAMES[i], sx + segW / 2f, my + 15.5f, 9.2f,
                    sel ? 0xFFFFFFFF : 0xFF4A2E14, Paint.Align.CENTER, sel);
        }

        boolean on = store.isMusicOn();
        String selKey = store.getSelectedMusic();
        float rowH = 21, rowGap = 3;
        float rowY = my + h + 5;
        int from = musicPage * MUSIC_ROWS_PER_PAGE;
        int to = Math.min(total, from + MUSIC_ROWS_PER_PAGE);
        for (int i = from; i < to; i++) {
            FarmMusic.Track t = tracks.get(i);
            drawMusicRow(cv, x, rowY + (i - from) * (rowH + rowGap), w, rowH, t,
                    t.key.equals(selKey), on);
        }

        float hy = py + 164;
        hy = drawWrapped(cv, "点曲目切歌并开启；顺序/随机自动播下一首，单曲循环只重复当前曲。", x, hy, w, 8.7f, 0xFF7B5A33, false);
        drawWrapped(cv, "可导入自己的 .mp3：点下面选歌，会保存在游戏里，下次打开还在。", x, hy + 1, w, 8.7f, 0xFF7B5A33, false);

        float by = py + ph - 39, bh = 27;
        float bwImport = 150, bwBack = 86;
        float totalW = bwImport + 10 + bwBack;
        float bx = (dw - totalW) / 2f;
        drawSmallButton(cv, bx, by, bwImport, bh, H_MUSIC_IMPORT, "＋  导入 MP3",
                0xFF4A90B8, 0xFF285A7A, 0xFFFFFFFF, null);
        drawSmallButton(cv, bx + bwImport + 10, by, bwBack, bh, H_MUSIC_BACK, "返回",
                0xFFC48847, 0xFF85552C, 0xFFFFF4D8, null);
    }

    /** 播放模式行底色 + 左侧文字（和设置行同款）。 */
    private void addHitModeRowBg(Canvas cv, float x, float y, float w, float h, String label) {
        pr(cv, 0xFF3B2413, x, y, w, h);
        pr(cv, 0xFFFBF0D2, x + 2, y + 2, w - 4, h - 4);
        tx(cv, label, x + 12, y + 16, 11.5f, 0xFF4A2E14, Paint.Align.LEFT, true);
    }

    private void drawMusicRow(Canvas cv, float x, float y, float w, float h, FarmMusic.Track t,
                              boolean selected, boolean musicOn) {
        addHit(H_MUSIC_TRACK, x, y, x + w, y + h, t.key);
        boolean isP = pressed != null && pressed.id == H_MUSIC_TRACK && t.key.equals(pressed.obj);
        pr(cv, 0xFFD9B97A, x + 2, y + 2, w, h);
        pr(cv, selected ? 0xFF5E9B44 : 0xFF3B2413, x, y, w, h);
        pr(cv, isP ? 0xFFE8D4A6 : (selected ? 0xFFF1F7DD : 0xFFFBF0D2), x + 2, y + 2, w - 4, h - 4);
        if (selected) pr(cv, 0xFF5E9B44, x + 2, y + 2, 5, h - 4);
        String nm = fitText(t.name, w - 132, 10.8f, true);
        tx(cv, nm, x + 13, y + 14.2f, 10.8f, 0xFF4A2E14, Paint.Align.LEFT, true);
        String tag = selected ? (musicOn ? "♪ 正在播放" : "已选 · 已暂停")
                : (t.builtin ? "内置" : "MP3 导入");
        tx(cv, tag, x + w - 10, y + 14.2f, 9.2f,
                selected ? 0xFF3F7A2A : 0xFF7B5A33, Paint.Align.RIGHT, selected);
    }

    // ======================= 设置 =======================

    private void drawSettings(Canvas cv) {
        float pw = Math.min(430f, dw - 70f);
        float px = (dw - pw) / 2f, py = 13, ph = 244;
        drawPanel(cv, px, py, pw, ph, "设置");

        float x = px + 22, w = pw - 44, h = 23, gap = 4;
        float y = py + 41;
        drawSettingRow(cv, x, y, w, h, H_TIME, "时间流速", store.timeScaleLabel() + "  ▸");
        drawSettingRow(cv, x, y + (h + gap), w, h, H_JOY, "摇杆大小", store.joySizeLabel() + "  ▸");
        drawSettingRow(cv, x, y + (h + gap) * 2, w, h, H_JOYMODE, "摇杆位置", store.joyModeLabel() + "  ▸");
        drawSettingRow(cv, x, y + (h + gap) * 3, w, h, H_AUTOSAVE, "自动保存", (store.isAutoSave() ? "开" : "关") + "  ▸");
        drawSettingRowButton(cv, x, y + (h + gap) * 4, w, h, H_REPLAY_TUT, "新手教程", "重新观看");

        // 说明文字放在返回按钮上方，避免与按钮重叠造成“重影”
        float fy = y + (h + gap) * 5;
        tx(cv, "时间流速只改变昼夜流速 · 自动保存：每 15 秒 / 睡觉 / 切后台 / 退出时保存", x, fy + 11, 9.1f,
                0xFF7B5A33, Paint.Align.LEFT, false);
        tx(cv, "摇杆可选「动态」（聊天栏下方左侧预留区按住出现）或「固定」（常驻左下），都不会飘进地图；「摇杆大小」调尺寸", x, fy + 22, 9.1f,
                0xFF7B5A33, Paint.Align.LEFT, false);

        float bw = 96, bh = 27;
        float bx = (dw - bw) / 2f, by = py + ph - 35;
        drawSmallButton(cv, bx, by, bw, bh, H_SET_BACK, "返回", 0xFFC48847, 0xFF85552C, 0xFFFFF4D8, null);
    }

    private void drawSettingRow(Canvas cv, float x, float y, float w, float h, int id, String label, String value) {
        boolean isP = pressed != null && pressed.id == id;
        addHit(id, x, y, x + w, y + h, null);
        pr(cv, 0xFF3B2413, x, y, w, h);
        pr(cv, isP ? 0xFFEFE0BA : 0xFFFBF0D2, x + 2, y + 2, w - 4, h - 4);
        tx(cv, label, x + 12, y + 16, 11.5f, 0xFF4A2E14, Paint.Align.LEFT, true);
        float vw = 88, vh = h - 8;
        float vx = x + w - vw - 6, vy = y + 4;
        pr(cv, 0xFF8A5B2B, vx, vy, vw, vh);
        pr(cv, 0xFFE7C17C, vx + 2, vy + 2, vw - 4, vh - 4);
        tx(cv, value, vx + vw / 2, y + 16, 10.5f, 0xFF5A381C, Paint.Align.CENTER, true);
    }

    private void drawSettingRowButton(Canvas cv, float x, float y, float w, float h, int id,
                                      String label, String btnLabel) {
        addHit(id, x, y, x + w, y + h, null);
        pr(cv, 0xFF3B2413, x, y, w, h);
        pr(cv, 0xFFFBF0D2, x + 2, y + 2, w - 4, h - 4);
        tx(cv, label, x + 12, y + 16, 11.5f, 0xFF4A2E14, Paint.Align.LEFT, true);
        float bw = 88, bh = h - 8;
        float bx = x + w - bw - 6, by = y + 4;
        boolean isP = pressed != null && pressed.id == id;
        pr(cv, 0xFF8A5B2B, bx, by, bw, bh);
        pr(cv, isP ? 0xFFA87840 : 0xFFD9A45C, bx + 2, by + 2, bw - 4, bh - 4);
        tx(cv, btnLabel, bx + bw / 2, y + 16, 10.2f, 0xFFFFF6DA, Paint.Align.CENTER, true);
    }

    // ======================= 查看更新 =======================

    private void drawUpdates(Canvas cv) {
        float pw = Math.min(424f, dw - 70f);
        float px = (dw - pw) / 2f, py = 16, ph = 252;
        drawPanel(cv, px, py, pw, ph, "更新日志 · 像素小农场 v1.17.1");

        float x = px + 22;
        float y = py + 48;
        float contentBottom = py + ph - 46;
        cv.save();
        cv.clipRect(px + 8, py + 37, px + pw - 8, contentBottom);
        y = drawWrapped(cv, "【v1.17.1 秋千摆动重做 + 清晨鱼肚白只留 6–7 点】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 秋千：固定木架不再跟着歪，只有绳索、座板和坐在上面的两个人绕顶梁左右自然摆动；两个人坐得更贴合座板，不会叠成一团", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 光影：清晨「鱼肚白」只在 6:00–7:00 出现（6:00–6:30 最明显，6:30–7:00 渐退）；7:00 起恢复正常的白天亮光，不再拖到八点多", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 保留 v1.17.0 全部内容：花店/五种花/花束送她/秋千/路灯旁喷泉修复等", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.17.0 秋千 + 花店 + 五种花 + 花束送她 + 修路灯喷泉】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 修 bug：摆在农场的路灯旁边不会再凭空多出一个喷泉了", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 商店新增秋千（150 金，可买多个）：背包点「秋千」在农场空草地摆好，点秋千可选「自己荡秋千」或「和她一起荡」，也能收回背包", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 小镇广场西南角新增花店，卖 5 种花种：玫瑰(20金/2天)、郁金香(25金/2天)、向日葵(30金/3天)、雏菊(35金/3天)、薰衣草(40金/4天)；花种种在耕地里，每天浇水，开花后用收获篮收花", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 花店可包花束：任选 1～3 朵任意品种的花（可重复，所有搭配都能成束），手工费 12 金；在花店「花束」页把花束送给她会涨好感，花束越丰富涨得越多", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 保留 v1.16.1 全部内容：地图光影、限时效果、雨天、路灯、烹饪、图鉴等", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.16.1 重做地图光影：清晨鱼肚白 · 正午最亮 · 黄昏变黄】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 删掉原来那几条「贴在屏幕上」的光束和漂浮光点，光影全部改成作用在地图场景上，跟着地图格子和物体走", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 清晨鱼肚白：整张地图泛偏冷的淡白微蓝天光（不再是最早那种暖橙），水塘/草地贴地飘着薄雾，清晨影子又长又偏冷蓝灰", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 正午最亮：12:15 前后整张地图最亮，草地/广场/土路有斑驳日晒光斑，水面波光最闪，树和房屋的影子缩到最短", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 黄昏光线变黄：16:30 起转暖，17:30–18:00 整张地图变成金黄（西边落日侧更浓），房屋/树/灌木/灶台和角色在地上拖出长影；夜晚推后到 18:15 起渐暗，不把黄昏的金黄压没了", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 每棵树树冠有随太阳方向变化的受光高光；屋子窗外的天色和洒在地板上的光也跟着清晨/正午/黄昏变色", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 保留 v1.16.0 全部内容：限时标注、雨天潮湿-15%、路灯、进屋/日记/攻略/她的小屋等", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.16.0 光线天气 + 路灯 + 进屋日记书架】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 菜肴限时：经典菜和自创菜的隐藏效果都直接标出限时多久（图鉴、食物袋、吃菜/做菜提示全都有，自创菜也一样）", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 晴天光线：地图有随太阳时间流动的暖色阳光、斜斜光束和漂浮光点，清晨/黄昏偏金橙、正午明亮；17:30 起渐暗，夜晚明显变黑，灯光更突出", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 雨天：画面有斜雨丝和地面水花；户外淋雨会「潮湿」移速-15%，进任何屋子都不潮湿（雨天耕地照旧自动浇满）", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 路灯：小镇商店 80 金/盏，可买多盏；在背包点「路灯」拿在手上，对脚底下空草地按交互键摆放；夜里照亮一大片，点路灯可收回", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 进屋：点农舍进屋——点床弹睡觉确认；点桌上日记本看日记（每次睡觉自动记下当天做了什么的简短统计，最新在上、最多30条）；点书架随机弹一条一闪而过的攻略；点门出去；点她的小屋也能进但只能看看", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.15.1 任意搭配＝专属自创菜】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 灶台选 1～3 样食材随意搭配：约九成会做成这个组合专属的自创菜——有独立菜名、饱食度、品级和隐藏效果，同一组合结果永久固定，做过的记入「图鉴→菜肴图鉴→自创菜 N 道」分页查看；剩下一成仍是「不知名糊糊」（饱食+35、无特效、不进图鉴）", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 食物袋第 1 页仍是 10 道经典菜 + 糊糊，后面每页 11 道自创菜，可翻页、直接吃；10 道固定配方仍精确出原来的经典菜", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.15.0 任意搭配做菜 + 音乐模式】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 灶台支持 1～3 样食材任意搭配 + 音乐播放模式（初版把非固定搭配归到最接近的经典菜，已由 v1.15.1 改为专属自创菜）", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "· 存档里也能开背景音乐：右上角「・・・」→「背景音乐」，可开关、切歌、导入 MP3；新增顺序播放 / 随机播放 / 单曲循环三种模式（主界面音乐面板同步可选）", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.14.1 重做内置音乐】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 修复 v1.14.0 内置曲主旋律颤音相位错误（音高越飘越怪）；两首曲子重新编曲为温暖的木琴/尤克里里/八音盒田园风，《田园晨风》《丰收小舞曲》重新合成，保留背景音乐开关、选曲和导入 MP3", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.14.0 背景音乐 + 导入 MP3】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 主界面新增「背景音乐」按键：可手动开关、点选曲目；内置两首原创轻松曲子《田园晨风》《丰收小舞曲》（纯程序合成，无版权素材）；支持导入自己的 .mp3，循环播放，切后台自动暂停、她说话时音乐自动压低", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.9 改名像素小农场】", x, y, pw - 44, 9.6f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 游戏改名为「像素小农场」；包名不变，可覆盖安装保留旧存档，玩法不变", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.8 全新应用图标】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 暖阳+红顶农舍+嫩芽新图标；自适应图标支持圆形/超椭圆/圆角方形等桌面遮罩，新增圆形图标与 Android 13 主题单色图标", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.7 欢迎语=连接测试】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 进游戏先向她发一次真实请求：连上爱语/模型成功才主动打招呼；没连上就不发欢迎语，只在聊天栏留一行系统提示；测连接期间不抢着干农活；请求可被你的聊天立刻打断", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.6 恢复自选摇杆位置】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 设置里「摇杆位置」重新可以切换动态/固定，进游戏读取你自己保存的选择，不再强制固定", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 1;
        y = drawWrapped(cv, "· 动态：聊天栏下方最左侧预留区按住才出现（圆心夹在预留区内，不再飘到地图/聊天上）；固定：常驻同区域", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.5 回话提速 + 最高优先级】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 用户找她聊天的超时从45秒缩到15秒；你一发消息就立刻打断她正在进行的自主农活请求和走路，把模型通道让给你的回复，聊完再恢复她干活", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.4 喊她必回 + 进游戏招呼 + 摇杆归位】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 修复睡觉/坐船/切后台后「正在回你」卡死；超时/空回复会提示；进游戏她主动打招呼；摇杆固定在最左边聊天栏下方", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.3 伙伴提速 + 聊天记录】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 伙伴约7–11秒自己干一件农活、走路更快；左栏聊天记录同时显示「你：…」和「她：…」，可上下滑动回看历史", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.2 主聊天同步开关】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 配合手柄 v1.5.10：开启自动总结时退出投游戏便签；关闭后不自动总结，游戏内对话逐句同步到主聊天", x, y, pw - 44, 8.6f, 0xFF4A2E14, false) + 2;
        y = drawWrapped(cv, "【v1.13.0 及往期】", x, y, pw - 44, 9.0f, 0xFF5E9B44, true) + 1;
        y = drawWrapped(cv, "· 饱食度/烹饪10道菜/菜肴图鉴；灌木浆果；港口六品级鱼/图鉴分组；砍树果树；多存档；教程；自动浇水机；昼夜熬夜", x, y, pw - 44, 8.6f, 0xFF4A2E14, false);
        cv.restore();

        float bw = 96, bh = 27;
        float bx = (dw - bw) / 2f, by = py + ph - 41;
        drawSmallButton(cv, bx, by, bw, bh, H_UPD_BACK, "返回", 0xFFC48847, 0xFF85552C, 0xFFFFF4D8, null);
    }

    private float drawWrapped(Canvas cv, String text, float x, float y, float maxW, float size,
                              int color, boolean bold) {
        tp.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tp.clearShadowLayer();
        tp.setTextSize(size * scale);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setColor(color);
        float maxPx = maxW * scale;
        StringBuilder line = new StringBuilder();
        float lineH = size * 1.30f;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            line.append(ch);
            if (tp.measureText(line.toString()) > maxPx && line.length() > 1) {
                line.deleteCharAt(line.length() - 1);
                cv.drawText(line.toString(), x * scale, y * scale, tp);
                y += lineH;
                line.setLength(0);
                line.append(ch);
            }
        }
        if (line.length() > 0) {
            cv.drawText(line.toString(), x * scale, y * scale, tp);
            y += lineH;
        }
        return y;
    }

    // ======================= Toast =======================

    private void drawToast(Canvas cv, long now) {
        if (toast == null || now > toastUntil) return;
        tp.clearShadowLayer();
        tp.setTextSize(12 * scale);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        tp.setTextAlign(Paint.Align.CENTER);
        float tw = tp.measureText(toast) + 32 * scale;
        float th = 28 * scale;
        float left = (getWidth() - tw) / 2f, top = getHeight() - th - 16 * scale;
        pix.setColor(0xDD2A1808);
        cv.drawRoundRect(left, top, left + tw, top + th, 8 * scale, 8 * scale, pix);
        tp.setColor(0xFFFFF1C8);
        cv.drawText(toast, getWidth() / 2f, top + th * 0.68f, tp);
    }

    // ======================= 触摸 =======================

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        ensureMetrics();
        float x = e.getX() / scale, y = e.getY() / scale;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = null;
                for (int i = hits.size() - 1; i >= 0; i--) {
                    Hit h = hits.get(i);
                    if (h.contains(x, y)) { pressed = h; break; }
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                Hit h = pressed;
                pressed = null;
                if (h != null && h.contains(x, y)) {
                    performClick();
                    perform(h);
                }
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                pressed = null;
                invalidate();
                return true;
        }
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void perform(Hit h) {
        if (state == ST_CONFIRM_DELETE) {
            if (h.id == H_DELETE_OK) {
                if (pendingDelete != null) {
                    store.delete(pendingDelete.id);
                    toast("已删除「" + pendingDelete.name + "」");
                }
                pendingDelete = null;
                state = ST_WORLDS;
                refresh();
            } else if (h.id == H_DELETE_CANCEL) {
                pendingDelete = null;
                state = ST_WORLDS;
                invalidate();
            }
            return;
        }
        if (state != ST_MAIN) {
            if (h.id == H_BACK_MAIN || h.id == H_SET_BACK || h.id == H_UPD_BACK || h.id == H_MUSIC_BACK) {
                state = ST_MAIN;
                invalidate();
                return;
            }
            if (state == ST_MUSIC) {
                if (h.id == H_MUSIC_TOGGLE) {
                    if (listener != null) listener.onMusicToggle();
                    toast("背景音乐：" + (store.isMusicOn() ? "已开启" : "已关闭"));
                    invalidate();
                } else if (h.id == H_MUSIC_TRACK) {
                    if (h.obj instanceof String && listener != null) listener.onMusicSelect((String) h.obj);
                    invalidate();
                } else if (h.id == H_MUSIC_IMPORT) {
                    if (listener != null) listener.onMusicImport();
                } else if (h.id == H_MUSIC_MODE) {
                    int m = h.obj instanceof Integer ? (Integer) h.obj : 0;
                    if (listener != null) listener.onMusicMode(m);
                    toast("播放模式：" + FarmMusic.modeName(m));
                    invalidate();
                } else if (h.id == H_MUSIC_PREV) {
                    if (musicPage > 0) { musicPage--; invalidate(); }
                } else if (h.id == H_MUSIC_NEXT) {
                    int total = FarmMusic.allTracks(store).size();
                    int pages = Math.max(1, (total + MUSIC_ROWS_PER_PAGE - 1) / MUSIC_ROWS_PER_PAGE);
                    if (musicPage < pages - 1) { musicPage++; invalidate(); }
                }
                return;
            }
            if (state == ST_WORLDS) {
                if (h.id == H_NEW_SAVE) {
                    if (listener != null) listener.onNewSave();
                } else if (h.id == H_LOAD) {
                    if (listener != null && h.obj instanceof FarmStore.SaveInfo) {
                        listener.onLoadSave((FarmStore.SaveInfo) h.obj);
                    }
                } else if (h.id == H_DELETE_REQ) {
                    if (h.obj instanceof FarmStore.SaveInfo) {
                        pendingDelete = (FarmStore.SaveInfo) h.obj;
                        state = ST_CONFIRM_DELETE;
                        invalidate();
                    }
                } else if (h.id == H_PAGE_PREV) {
                    if (page > 0) { page--; invalidate(); }
                } else if (h.id == H_PAGE_NEXT) {
                    int pages = Math.max(1, (saves.size() + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE);
                    if (page < pages - 1) { page++; invalidate(); }
                }
            } else if (state == ST_SETTINGS) {
                if (h.id == H_TIME) {
                    store.setTimeScaleIndex(store.getTimeScaleIndex() + 1);
                    toast("时间流速：" + store.timeScaleLabel());
                } else if (h.id == H_JOY) {
                    store.setJoySizeIndex(store.getJoySizeIndex() + 1);
                    toast("摇杆大小：" + store.joySizeLabel());
                } else if (h.id == H_JOYMODE) {
                    store.setJoyMode(store.getJoyMode() == 0 ? 1 : 0);
                    toast("摇杆位置：" + store.joyModeLabel() + (store.getJoyMode() == 1 ? "（左下预留区按住出现）" : "（固定左下）"));
                } else if (h.id == H_AUTOSAVE) {
                    store.setAutoSave(!store.isAutoSave());
                    toast("自动保存：" + (store.isAutoSave() ? "开" : "关"));
                } else if (h.id == H_REPLAY_TUT) {
                    store.setTutorialDone(false);
                    toast("已重置：下次新建存档会重新走新手教程");
                }
                invalidate();
            }
            return;
        }
        // 主界面
        if (h.id == H_START) {
            page = 0;
            refresh();
            state = ST_WORLDS;
            invalidate();
        } else if (h.id == H_MUSIC) {
            musicPage = 0;
            state = ST_MUSIC;
            invalidate();
        } else if (h.id == H_SETTINGS) {
            state = ST_SETTINGS;
            invalidate();
        } else if (h.id == H_UPDATES) {
            state = ST_UPDATES;
            invalidate();
        } else if (h.id == H_QUIT) {
            if (listener != null) listener.onQuit();
        }
    }
}