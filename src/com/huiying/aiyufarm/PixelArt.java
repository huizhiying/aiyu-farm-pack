package com.huiying.aiyufarm;

import android.graphics.Bitmap;

/**
 * 像素小农场 · 程序化像素素材（2x 精度：地面 32×32，建筑 64×64，树 32×48，角色 32×32，四方向三帧行走）。
 * 全部由代码绘制，不依赖外部贴图；统一暖色调 + 深色描边 + 明暗三层。
 */
public class PixelArt {

    public static final int DIR_DOWN = 0, DIR_UP = 1, DIR_LEFT = 2, DIR_RIGHT = 3;

    public static final int OUT = 0xFF3A2417;

    // 地面
    public final Bitmap[] grass = new Bitmap[9];   // 0-4 纯草变体, 5 白花, 6 粉花, 7 草簇, 8 小石子
    public final Bitmap[] path = new Bitmap[2];    // 踩出来的土路
    public final Bitmap[] plaza = new Bitmap[2];   // 小镇石板广场砖
    public final Bitmap soilDry, soilWet;
    public final Bitmap[] water = new Bitmap[3];   // 3 帧波纹
    // 建筑 / 自然物
    public final Bitmap house, shop, cottage, townInn, townHouse, fountain, lamp, signpost, bench,
            treeA, treeB, bush, reeds, lily, rock, bobber, harborShop, boat, stove, flowerShop, swing;
    /** 秋千拆分绘制：木架固定不动，只让绳索+座板+人绕着顶梁左右摆。 */
    public final Bitmap swingFrame, swingSeat;
    /** 5 种花卉（索引同 FarmGame.FLOWER_NAMES）。 */
    public final Bitmap[] flower = new Bitmap[5];
    // 作物
    public final Bitmap seed, sprout, leafy, radish, potato, strawberry, pumpkin;
    // 角色 [0=用户农夫, 1=她][DIR_*][0=站立, 1=迈左脚, 2=迈右脚]
    public final Bitmap[][][] role = new Bitmap[2][4][3];
    // 鱼（图鉴/商店/鱼篓）
    public final Bitmap[] fish = new Bitmap[5];
    /** 6 个品级的通用鱼图标（白/绿/蓝/紫/金/红）。 */
    public final Bitmap[] fishTier = new Bitmap[6];
    // UI 图标 32×32
    public final Bitmap icoCoin, icoHeart, icoBolt, icoSun, icoRain, icoBoots, icoHoe, icoCan, icoSeedBag,
            icoBasket, icoRod, icoShop, icoMoon, icoChat, icoFish, icoSprinkler, icoBait, icoBackpack,
            icoAxe, icoWood, icoApple, icoBerry, icoBook, icoNet, icoFinder, icoCooler,
            icoBucket, icoFirewood, icoSat, icoMeal, icoStove, icoWater, icoBouquet;
    /** 10 道菜的 32×32 图标（索引同 FarmGame.DISH_NAMES）。 */
    public final Bitmap[] dish = new Bitmap[10];

    public PixelArt() {
        for (int i = 0; i < 5; i++) grass[i] = makeGrass(i, 0);
        grass[5] = makeGrass(10, 1);
        grass[6] = makeGrass(11, 2);
        grass[7] = makeGrass(12, 3);
        grass[8] = makeGrass(13, 4);
        path[0] = makePath(0);
        path[1] = makePath(1);
        plaza[0] = makePlaza(0);
        plaza[1] = makePlaza(1);
        soilDry = makeSoil(false);
        soilWet = makeSoil(true);
        for (int i = 0; i < 3; i++) water[i] = makeWater(i);
        house = makeHouse();
        shop = makeShop();
        cottage = makeCottage();
        townInn = makeTownInn();
        townHouse = makeTownHouse();
        fountain = makeFountain();
        lamp = makeLamp();
        signpost = makeSignpost();
        bench = makeBench();
        treeA = makeTree(false);
        treeB = makeTree(true);
        bush = makeBush();
        reeds = makeReeds();
        lily = makeLily();
        rock = makeRock();
        bobber = makeBobber();
        harborShop = makeHarborShop();
        boat = makeBoat();
        stove = makeStove();
        flowerShop = makeFlowerShop();
        swing = makeSwing();
        swingFrame = makeSwingFrame();
        swingSeat = makeSwingSeat();
        for (int i = 0; i < 5; i++) flower[i] = makeFlower(i);
        seed = makeSeed();
        sprout = makeSprout();
        leafy = makeLeafy();
        radish = makeRadish();
        potato = makePotato();
        strawberry = makeStrawberry();
        pumpkin = makePumpkin();
        for (int g = 0; g < 2; g++) {
            for (int f = 0; f < 3; f++) {
                role[g][DIR_DOWN][f] = makeRole(g == 1, DIR_DOWN, f);
                role[g][DIR_UP][f] = makeRole(g == 1, DIR_UP, f);
                Cv left = makeRoleLeft(g == 1, f);
                left.outline(OUT);
                role[g][DIR_LEFT][f] = left.bmp();
                Cv right = new Cv(left.w, left.h);
                for (int y = 0; y < left.h; y++) {
                    for (int x = 0; x < left.w; x++) {
                        right.px[y * left.w + (left.w - 1 - x)] = left.px[y * left.w + x];
                    }
                }
                role[g][DIR_RIGHT][f] = right.bmp();
            }
        }
        for (int i = 0; i < 5; i++) fish[i] = makeFish(i);
        for (int i = 0; i < 6; i++) fishTier[i] = makeFishTier(i);
        icoCoin = makeIcoCoin();
        icoHeart = makeIcoHeart();
        icoBolt = makeIcoBolt();
        icoSun = makeIcoSun();
        icoRain = makeIcoRain();
        icoBoots = makeIcoBoots();
        icoHoe = makeIcoHoe();
        icoCan = makeIcoCan();
        icoSeedBag = makeIcoSeedBag();
        icoBasket = makeIcoBasket();
        icoRod = makeIcoRod();
        icoShop = makeIcoShop();
        icoMoon = makeIcoMoon();
        icoChat = makeIcoChat();
        icoFish = makeIcoFish();
        icoSprinkler = makeIcoSprinkler();
        icoBait = makeIcoBait();
        icoBackpack = makeIcoBackpack();
        icoAxe = makeIcoAxe();
        icoWood = makeIcoWood();
        icoApple = makeIcoApple();
        icoBerry = makeIcoBerry();
        icoBook = makeIcoBook();
        icoNet = makeIcoNet();
        icoFinder = makeIcoFinder();
        icoCooler = makeIcoCooler();
        icoBucket = makeIcoBucket();
        icoFirewood = makeIcoFirewood();
        icoSat = makeIcoSat();
        icoMeal = makeIcoMeal();
        icoStove = makeIcoStove();
        icoWater = makeIcoWater();
        icoBouquet = makeIcoBouquet();
        for (int i = 0; i < dish.length; i++) dish[i] = makeDish(i);
    }

    // ======================= 画布 =======================

    static class Cv {
        final int w, h;
        final int[] px;

        Cv(int w, int h) {
            this.w = w;
            this.h = h;
            this.px = new int[w * h];
        }

        void dot(int x, int y, int c) {
            if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = c;
        }

        int get(int x, int y) {
            if (x < 0 || y < 0 || x >= w || y >= h) return 0;
            return px[y * w + x];
        }

        void rect(int x0, int y0, int x1, int y1, int c) {
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) dot(x, y, c);
        }

        void frame(int x0, int y0, int x1, int y1, int c) {
            for (int x = x0; x <= x1; x++) { dot(x, y0, c); dot(x, y1, c); }
            for (int y = y0; y <= y1; y++) { dot(x0, y, c); dot(x1, y, c); }
        }

        void ellipse(double cx, double cy, double rx, double ry, int c) {
            int x0 = (int) Math.floor(cx - rx - 1), x1 = (int) Math.ceil(cx + rx + 1);
            int y0 = (int) Math.floor(cy - ry - 1), y1 = (int) Math.ceil(cy + ry + 1);
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
                    if (dx * dx + dy * dy <= 1.0) dot(x, y, c);
                }
            }
        }

        void line(int x0, int y0, int x1, int y1, int c) {
            int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0);
            int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
            int err = dx - dy;
            while (true) {
                dot(x0, y0, c);
                if (x0 == x1 && y0 == y1) break;
                int e2 = err * 2;
                if (e2 > -dy) { err -= dy; x0 += sx; }
                if (e2 < dx) { err += dx; y0 += sy; }
            }
        }

        int dark(int c, double f) {
            int a = (c >>> 24) & 0xFF;
            int r = (int) (((c >> 16) & 0xFF) * f);
            int g = (int) (((c >> 8) & 0xFF) * f);
            int b = (int) ((c & 0xFF) * f);
            if (r > 255) r = 255; if (g > 255) g = 255; if (b > 255) b = 255;
            return (a << 24) | (r << 16) | (g << 8) | b;
        }

        int mix(int c1, int c2, double t) {
            int r = (int) (((c1 >> 16) & 0xFF) * (1 - t) + ((c2 >> 16) & 0xFF) * t);
            int g = (int) (((c1 >> 8) & 0xFF) * (1 - t) + ((c2 >> 8) & 0xFF) * t);
            int b = (int) ((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }

        /** 给不透明像素外圈加 1px 描边（四邻）。 */
        void outline(int c) {
            int[] copy = px.clone();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (((copy[y * w + x] >>> 24) & 0xFF) != 0) continue;
                    boolean near = false;
                    if (x > 0 && ((copy[y * w + x - 1] >>> 24) & 0xFF) != 0) near = true;
                    if (x < w - 1 && ((copy[y * w + x + 1] >>> 24) & 0xFF) != 0) near = true;
                    if (y > 0 && ((copy[(y - 1) * w + x] >>> 24) & 0xFF) != 0) near = true;
                    if (y < h - 1 && ((copy[(y + 1) * w + x] >>> 24) & 0xFF) != 0) near = true;
                    if (near) px[y * w + x] = c;
                }
            }
        }

        Bitmap bmp() {
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            b.setPixels(px, 0, w, 0, 0, w, h);
            return b;
        }
    }

    static int hash(int x, int y, int s) {
        int n = x * 374761393 + y * 668265263 + s * 1274126177;
        n = (n ^ (n >>> 13)) * 1274126177;
        return (n ^ (n >>> 16)) & 0x7fffffff;
    }

    // ======================= 地面 =======================

    private static void blade(Cv v, int x, int y, int d, int dd, int l) {
        v.dot(x, y, d); v.dot(x, y + 1, d); v.dot(x, y + 2, dd);
        v.dot(x + 2, y - 1, d); v.dot(x + 2, y, d); v.dot(x + 2, y + 1, dd);
        v.dot(x + 4, y, l); v.dot(x + 4, y + 1, d);
    }

    private static Bitmap makeGrass(int variant, int deco) {
        Cv v = new Cv(32, 32);
        int base = 0xFF76BF57, dark = 0xFF68B04B, deeper = 0xFF589C41, light = 0xFF88CF64, lighter = 0xFF9CDD76;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int h = hash(x, y, variant * 7 + 3);
                int c = base;
                if (h % 13 == 0) c = dark;
                else if (h % 21 == 0) c = light;
                v.px[y * 32 + x] = c;
            }
        }
        for (int i = 0; i < 3; i++) {
            int gx = 3 + (hash(variant, i, 11) % 22);
            int gy = 5 + (hash(i, variant, 23) % 21);
            blade(v, gx, gy, dark, deeper, light);
        }
        if (deco == 1) { // 小白花三朵
            daisy(v, 9, 9, 0xFFFFFFFF, 0xFFFFE27A, 0xFF4E8A3A);
            daisy(v, 21, 15, 0xFFFFFFFF, 0xFFFFE27A, 0xFF4E8A3A);
            daisy(v, 13, 23, 0xFFFFF6D8, 0xFFFFD45C, 0xFF4E8A3A);
        } else if (deco == 2) { // 粉花
            daisy(v, 8, 11, 0xFFFFB3CB, 0xFFFFE27A, 0xFF4E8A3A);
            daisy(v, 20, 8, 0xFFFFD35A, 0xFFE8803A, 0xFF4E8A3A);
            daisy(v, 18, 22, 0xFFFFC2D6, 0xFFFFE27A, 0xFF4E8A3A);
            daisy(v, 25, 17, 0xFFFFFFFF, 0xFFFFE27A, 0xFF4E8A3A);
        } else if (deco == 3) { // 高草丛
            tallGrass(v, 8, 16, dark, deeper, lighter);
            tallGrass(v, 18, 20, dark, deeper, lighter);
            tallGrass(v, 22, 11, dark, deeper, lighter);
        } else if (deco == 4) { // 小石子 + 草
            v.ellipse(13.5, 19.5, 4.6, 3.0, 0xFF5E564E);
            v.ellipse(13.0, 18.6, 4.0, 2.4, 0xFFB3ABA0);
            v.ellipse(12.0, 17.8, 2.2, 1.2, 0xFFD6CFC5);
            v.dot(15, 19, 0xFF8A8177); v.dot(16, 19, 0xFF8A8177);
            v.ellipse(22.0, 9.5, 2.2, 1.6, 0xFF6C645C);
            v.ellipse(21.6, 9.0, 1.6, 1.0, 0xFFA8A095);
            blade(v, 6, 9, dark, deeper, light);
        }
        return v.bmp();
    }

    private static void daisy(Cv v, int x, int y, int petal, int heart, int stem) {
        // 花茎 + 叶
        v.dot(x, y + 1, stem); v.dot(x, y + 2, stem); v.dot(x, y + 3, 0xFF3E7230);
        v.dot(x - 1, y + 2, stem); v.dot(x + 1, y + 3, stem);
        // 花瓣
        v.dot(x - 1, y - 1, petal); v.dot(x, y - 1, petal); v.dot(x + 1, y - 1, petal);
        v.dot(x - 1, y, petal); v.dot(x + 1, y, petal);
        v.dot(x - 1, y + 1, petal); v.dot(x + 1, y + 1, petal);
        v.dot(x, y + 1, petal);
        v.dot(x - 2, y, petal); v.dot(x + 2, y, petal);
        v.dot(x, y, heart);
    }

    private static void tallGrass(Cv v, int x, int y, int d, int dd, int l) {
        v.line(x, y, x - 2, y - 5, d);
        v.line(x + 1, y, x + 1, y - 6, l);
        v.line(x + 2, y, x + 4, y - 4, d);
        v.dot(x - 1, y - 2, dd); v.dot(x + 2, y - 3, dd);
        v.dot(x - 2, y, dd); v.dot(x, y, dd); v.dot(x + 2, y, dd);
    }

    private static Bitmap makePath(int variant) {
        Cv v = new Cv(32, 32);
        int base = 0xFFCFA973, dark = 0xFFB7915C, light = 0xFFE2C18F, peb = 0xFFA59070, pebL = 0xFFEEDDB8;
        int gBase = 0xFF76BF57, gDark = 0xFF68B04B;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int h = hash(x, y, variant * 13 + 5);
                int c = base;
                if (h % 11 == 0) c = dark;
                else if (h % 19 == 0) c = light;
                v.px[y * 32 + x] = c;
            }
        }
        // 小石子
        int[][] pebbles = variant == 0 ? new int[][]{{8, 9}, {22, 20}} : new int[][]{{18, 8}, {9, 23}};
        for (int[] p : pebbles) {
            v.ellipse(p[0] + 0.5, p[1] + 0.5, 2.6, 1.8, 0xFF7C6A52);
            v.ellipse(p[0] + 0.5, p[1] + 0.2, 2.2, 1.4, peb);
            v.dot(p[0] - 1, p[1] - 1, pebL);
        }
        // 零散土粒
        for (int i = 0; i < 8; i++) {
            int px = 3 + hash(i, variant, 41) % 26;
            int py = 3 + hash(variant, i, 53) % 26;
            v.dot(px, py, dark);
        }
        // 边缘草侵入（很稀疏，避免土路出现明显方格）
        for (int i = 3; i < 30; i++) {
            if (hash(i, variant, 61) % 9 == 0) v.dot(i, 0, hash(i, 1, 62) % 2 == 0 ? gBase : gDark);
            if (hash(i, variant, 71) % 9 == 0) v.dot(i, 31, hash(i, 3, 72) % 2 == 0 ? gBase : gDark);
            if (hash(i, variant, 81) % 9 == 0) v.dot(0, i, hash(i, 5, 82) % 2 == 0 ? gBase : gDark);
            if (hash(i, variant, 91) % 9 == 0) v.dot(31, i, hash(i, 7, 92) % 2 == 0 ? gBase : gDark);
        }
        return v.bmp();
    }

    /** 小镇广场石板砖（32×32，两种错缝变体）。 */
    private static Bitmap makePlaza(int variant) {
        Cv v = new Cv(32, 32);
        int base = variant == 0 ? 0xFFD6C8AC : 0xFFCFC0A2;
        int dark = variant == 0 ? 0xFFB4A484 : 0xFFAA9A7C;
        int light = 0xFFEADFC4, groove = 0xFF8F8068, grooveD = 0xFF75684F;
        for (int row = 0; row < 4; row++) {
            int y0 = row * 8;
            int off = (row % 2 == 0) ? 0 : 8;
            for (int bx = -1; bx < 3; bx++) {
                int x0 = off + bx * 16;
                int c = ((row * 5 + bx * 3 + variant * 7) % 6 == 0) ? dark : base;
                for (int yy = y0; yy <= y0 + 7; yy++) {
                    for (int k = 0; k < 16; k++) {
                        int x = x0 + k;
                        if (x < 0 || x >= 32) continue;
                        int col = c;
                        if (yy == y0) col = light;
                        if (yy == y0 + 7) col = groove;
                        v.dot(x, yy, col);
                    }
                }
                for (int yy = y0; yy <= y0 + 7; yy++) {
                    if (x0 >= 0 && x0 < 32) v.dot(x0, yy, grooveD);
                    if (x0 + 1 >= 0 && x0 + 1 < 32) v.dot(x0 + 1, yy, light);
                }
            }
        }
        if (variant == 0) {
            v.dot(21, 18, 0xFF8FAF6A); v.dot(22, 18, 0xFF7FA05C); v.dot(22, 19, 0xFF8FAF6A);
            v.dot(6, 5, 0xFFB4A484); v.dot(7, 13, 0xFFB4A484); v.dot(26, 27, 0xFFB4A484);
        } else {
            v.dot(9, 12, 0xFF8FAF6A); v.dot(10, 12, 0xFF7FA05C); v.dot(10, 13, 0xFF8FAF6A);
            v.dot(24, 6, 0xFFB4A484); v.dot(17, 21, 0xFFB4A484); v.dot(5, 26, 0xFF8FAF6A);
        }
        return v.bmp();
    }

    private static Bitmap makeSoil(boolean wet) {
        int base = wet ? 0xFF6F4729 : 0xFFA06E42;
        int dark = wet ? 0xFF57351D : 0xFF835530;
        int deep = wet ? 0xFF462A16 : 0xFF6E4424;
        int light = wet ? 0xFF875C3A : 0xFFBC8B58;
        int edge = wet ? 0xFF452915 : 0xFF6B4222;
        Cv v = new Cv(32, 32);
        for (int y = 0; y < 32; y++) {
            int m = y % 8;
            for (int x = 0; x < 32; x++) {
                int c = base;
                if (m == 0) c = light;
                else if (m == 1) c = base;
                else if (m == 4) c = dark;
                else if (m == 5) c = deep;
                int h = hash(x, y, wet ? 9 : 4);
                if (h % 23 == 0 && m != 0 && m != 4) c = dark;
                if (h % 29 == 0 && m >= 1 && m <= 2) c = light;
                v.px[y * 32 + x] = c;
            }
        }
        // 土块颗粒
        for (int i = 0; i < 7; i++) {
            int cx = 3 + hash(i, wet ? 1 : 0, 33) % 26;
            int cy = 3 + hash(wet ? 1 : 0, i, 37) % 26;
            v.dot(cx, cy, wet ? 0xFF9A6C48 : 0xFFD0A06C);
            v.dot(cx + 1, cy + 1, deep);
        }
        if (wet) {
            // 湿润反光
            for (int i = 0; i < 4; i++) {
                int cx = 4 + hash(i, 7, 51) % 22;
                int cy = 2 + (i * 8) % 28;
                v.dot(cx, cy, 0xFF9E744E); v.dot(cx + 1, cy, 0xFF8E6440);
            }
        }
        // 边框
        v.frame(0, 0, 31, 31, edge);
        // 暗角
        for (int i = 1; i < 6; i++) { v.dot(i, 1, edge); v.dot(1, i, edge); v.dot(31 - i, 1, edge); v.dot(30, i, edge); }
        return v.bmp();
    }

    private static Bitmap makeWater(int frame) {
        Cv v = new Cv(32, 32);
        int top = 0xFF64B2E8, mid = 0xFF4F9CDA, bot = 0xFF4489C8;
        for (int y = 0; y < 32; y++) {
            int c = y < 8 ? top : (y < 22 ? mid : bot);
            for (int x = 0; x < 32; x++) v.px[y * 32 + x] = c;
        }
        // 三条错位波纹（周期 32，水平无缝）
        double phase = frame * (32.0 / 3.0);
        for (int x = 0; x < 32; x++) {
            int y1 = 7 + (int) Math.round(Math.sin((x + phase) * 2 * Math.PI / 32.0) * 1.8);
            v.dot(x, y1, 0xFF8FD0F5); v.dot(x, y1 + 1, 0xFF7CC3EC);
            int y2 = 16 + (int) Math.round(Math.sin((x + 11 + phase) * 2 * Math.PI / 32.0) * 2.0);
            v.dot(x, y2, 0xFF86CAF1);
            int y3 = 25 + (int) Math.round(Math.sin((x + 21 + phase) * 2 * Math.PI / 32.0) * 1.6);
            v.dot(x, y3, 0xFF6FB8E8);
            if ((x + frame * 5) % 11 == 0) { v.dot(x, y3, 0xFFD6F0FF); v.dot(x + 1, y3, 0xFFB9E3FA); }
            if ((x + frame * 7) % 17 == 0) v.dot(x, y1 - 2, 0xFFE8F7FF);
        }
        // 少量亮斑
        for (int i = 0; i < 4; i++) {
            int sx = (i * 9 + frame * 11) % 30 + 1;
            int sy = (i * 7 + frame * 5) % 28 + 2;
            v.dot(sx, sy, 0xFFDFF4FF);
        }
        return v.bmp();
    }

    // ======================= 建筑 =======================

    /** 带瓦片纹理的梯形屋顶。返回屋顶下沿 y。 */
    private static int roof(Cv v, int y0, int y1, int cxTop, int halfTop, int cxBot, int halfBot,
                            int base, int dark, int light, int ridge) {
        for (int y = y0; y <= y1; y++) {
            double t = (y - y0) / (double) (y1 - y0);
            int cx = (int) Math.round(cxTop + (cxBot - cxTop) * t);
            int half = (int) Math.round(halfTop + (halfBot - halfTop) * t);
            int left = cx - half, right = cx + half;
            int row = (y - y0) / 6;
            int ly = (y - y0) % 6;
            for (int x = left; x <= right; x++) {
                int col = base;
                int xoff = ((x - left) + (row % 2) * 4) % 8;
                if (ly == 5) col = dark;
                else if (ly == 4 && xoff >= 6) col = dark;
                if (xoff == 0 && ly > 0 && ly < 5) col = dark;
                if (ly == 1 && xoff == 3) col = light;
                if (ly == 2 && xoff == 2) col = dark;
                // 受光面（左侧亮）与背光面
                if (x < left + Math.max(3, half / 4) && ly != 5 && xoff != 0) col = light;
                if (x > right - Math.max(2, half / 5) && ly != 5) col = dark;
                v.dot(x, y, col);
            }
            v.dot(left, y, OUT);
            v.dot(right, y, OUT);
        }
        // 屋脊
        int l0 = cxTop - halfTop, r0 = cxTop + halfTop;
        v.rect(l0, y0 - 2, r0, y0, ridge);
        v.rect(l0, y0 - 2, r0, y0 - 2, light);
        v.dot(l0 - 1, y0 - 1, OUT); v.dot(r0 + 1, y0 - 1, OUT);
        for (int x = l0; x <= r0; x++) v.dot(x, y0 - 3, OUT);
        return y1;
    }

    private static void windowBox(Cv v, int x0, int y0, int x1, int y1, boolean pink) {
        // 窗框 + 玻璃 + 十字 + 反光
        v.rect(x0 - 1, y0 - 1, x1 + 1, y1 + 1, OUT);
        v.rect(x0, y0, x1, y1, 0xFFFFF4DC);
        v.rect(x0 + 2, y0 + 2, x1 - 2, y1 - 2, 0xFF9BD3F0);
        v.rect(x0 + 2, y0 + 2, x1 - 2, y0 + 4, 0xFFB9E3F8);
        int mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
        v.rect(mx, y0 + 2, mx, y1 - 2, 0xFFFFF4DC);
        v.rect(x0 + 2, my, x1 - 2, my, 0xFFFFF4DC);
        // 玻璃斜向高光
        v.line(x0 + 4, my - 1, x0 + 6, y0 + 4, 0xFFFFFFFF);
        v.line(x0 + 5, my - 1, x0 + 7, y0 + 4, 0xFFFFFFFF);
        // 窗台
        v.rect(x0 - 3, y1 + 1, x1 + 3, y1 + 3, 0xFF9A6A3E);
        v.rect(x0 - 3, y1 + 1, x1 + 3, y1 + 1, 0xFFBE8B57);
        v.rect(x0 - 3, y1 + 3, x1 + 3, y1 + 3, OUT);
        // 花箱
        v.rect(x0 - 1, y1 + 4, x1 + 1, y1 + 7, 0xFF7E4A2A);
        v.rect(x0 - 1, y1 + 4, x1 + 1, y1 + 4, 0xFFA56A3E);
        int[] fc = pink ? new int[]{0xFFFF8FB4, 0xFFFFE27A, 0xFFFFFFFF, 0xFFFF6F9C}
                : new int[]{0xFFE85555, 0xFFFFE27A, 0xFFF7F2FF, 0xFFFF9A5A};
        for (int x = x0; x <= x1; x += 2) {
            v.dot(x, y1 + 4, 0xFF4E9A3A);
            v.dot(x + 1, y1 + 5, fc[((x - x0) / 2) % fc.length]);
            v.dot(x, y1 + 3, 0xFF5FAE4A);
            if ((x - x0) % 4 == 0) v.dot(x + 1, y1 + 3, fc[((x - x0) / 4 + 1) % fc.length]);
        }
    }

    private static void door(Cv v, int x0, int y0, int x1, int y1, int wood, int woodDark, int woodLight, boolean roundWin) {
        v.rect(x0 - 2, y0 - 2, x1 + 2, y1, OUT);
        v.rect(x0 - 1, y0 - 1, x1 + 1, y1, 0xFFE9D3A8);
        v.rect(x0, y0, x1, y1, wood);
        for (int x = x0 + 3; x < x1; x += 4) v.rect(x, y0, x, y1, woodDark);
        v.rect(x0, y0, x1, y0, woodDark);
        v.rect(x0, y0, x0 + 1, y1 - 2, woodLight);
        if (roundWin) {
            int cx = (x0 + x1) / 2, cy = y0 + 6;
            v.ellipse(cx + 0.5, cy + 0.5, 3.6, 3.6, woodDark);
            v.ellipse(cx + 0.5, cy + 0.5, 2.6, 2.6, 0xFFA9D8F2);
            v.dot(cx - 1, cy - 1, 0xFFFFFFFF);
        }
        v.dot(x1 - 2, (y0 + y1) / 2 + 1, 0xFFF2C14E);
        v.dot(x1 - 2, (y0 + y1) / 2 + 2, 0xFFB8862E);
        // 门槛石阶
        v.rect(x0 - 2, y1 + 1, x1 + 2, y1 + 3, 0xFFB0A79A);
        v.rect(x0 - 2, y1 + 1, x1 + 2, y1 + 1, 0xFFD2CABE);
        v.rect(x0 - 2, y1 + 3, x1 + 2, y1 + 3, OUT);
    }

    private static void lantern(Cv v, int x, int y) {
        v.rect(x - 1, y - 2, x + 1, y - 2, OUT);
        v.rect(x - 2, y - 1, x + 2, y + 3, OUT);
        v.rect(x - 1, y, x + 1, y + 2, 0xFFFFE27A);
        v.dot(x, y + 1, 0xFFFFF7C9);
        v.rect(x - 1, y - 3, x + 1, y - 3, 0xFF8A5A34);
    }

    private static void foundation(Cv v, int x0, int y0, int x1, int y1) {
        // 石头地基
        v.rect(x0, y0, x1, y1, 0xFF9C9184);
        v.rect(x0, y0, x1, y0, 0xFFB8AD9F);
        for (int x = x0 + 4; x <= x1; x += 7) v.rect(x, y0 + 1, x, y1, 0xFF7E7468);
        for (int x = x0 + 7; x <= x1 - 3; x += 14) v.rect(x, y0 + 3, x + 1, y1 - 1, 0xFF8A8074);
    }

    private static Bitmap makeHouse() {
        Cv v = new Cv(64, 64);
        int roofBase = 0xFFC95843, roofDark = 0xFFA03D2E, roofLight = 0xFFE27A61, ridge = 0xFF8A3324;
        int wall = 0xFFF4E2BF, wallDark = 0xFFE0C99E, wallLight = 0xFFFBF0D8;
        // 墙
        v.rect(7, 33, 56, 61, wall);
        for (int y = 41; y < 58; y += 8) v.rect(7, y, 56, y, wallDark);
        for (int x = 9; x < 56; x += 9) { v.dot(x, 37, wallDark); v.dot(x, 49, wallDark); }
        // 墙边木柱
        v.rect(7, 33, 11, 60, 0xFF9C6B3F);
        v.rect(7, 33, 8, 60, 0xFFBE8A57);
        v.rect(52, 33, 56, 60, 0xFF9C6B3F);
        v.rect(52, 33, 53, 60, 0xFFBE8A57);
        for (int y = 36; y < 58; y += 10) { v.dot(10, y, 0xFF7A4E2A); v.dot(54, y + 3, 0xFF7A4E2A); }
        // 屋檐投影
        v.rect(11, 33, 51, 35, wallLight);
        v.rect(11, 33, 51, 33, 0xFFCDB58A);
        // 烟囱
        v.rect(44, 1, 51, 12, 0xFFA8543F);
        v.rect(44, 1, 45, 12, 0xFFC76F57);
        v.rect(46, 5, 50, 5, 0xFF7E3A2A); v.rect(46, 9, 50, 9, 0xFF7E3A2A);
        v.rect(43, 0, 52, 2, 0xFF6E3324);
        v.rect(43, 0, 52, 0, 0xFF8E4A38);
        // 屋顶
        roof(v, 6, 31, 31, 8, 31, 29, roofBase, roofDark, roofLight, ridge);
        // 屋檐木条
        v.rect(2, 32, 60, 34, 0xFF8A4A2A);
        v.rect(2, 32, 60, 32, 0xFFB0683E);
        v.rect(2, 34, 60, 34, OUT);
        // 窗（左）+ 红百叶
        windowBox(v, 14, 39, 25, 50, false);
        v.rect(10, 38, 12, 51, 0xFFB34A36);
        v.rect(27, 38, 29, 51, 0xFFB34A36);
        v.rect(10, 38, 12, 38, 0xFFD26A52); v.rect(27, 38, 29, 38, 0xFFD26A52);
        // 门（右）
        door(v, 40, 40, 50, 60, 0xFF9A5A30, 0xFF7A4220, 0xFFB87A48, false);
        // 门上小窗
        v.rect(42, 43, 48, 47, OUT);
        v.rect(43, 44, 47, 46, 0xFFA9D8F2);
        v.dot(44, 44, 0xFFFFFFFF);
        // 门口灯笼
        lantern(v, 36, 44);
        // 地基
        foundation(v, 5, 58, 58, 62);
        // 外描边
        v.outline(OUT);
        return v.bmp();
    }

    private static Bitmap makeShop() {
        Cv v = new Cv(64, 64);
        int wall = 0xFFE3BE8C, wallDark = 0xFFC69C68, wallLight = 0xFFF2D6AA;
        v.rect(6, 30, 57, 60, wall);
        for (int y = 36; y < 58; y += 7) v.rect(6, y, 57, y, wallDark);
        for (int x = 10; x < 57; x += 10) { v.dot(x, 33, wallDark); v.dot(x, 44, wallDark); }
        // 角柱
        v.rect(6, 30, 9, 59, 0xFF9C6B3F);
        v.rect(54, 30, 57, 59, 0xFF9C6B3F);
        v.rect(6, 30, 7, 59, 0xFFBE8A57);
        // 屋顶（矮一些，下面接遮阳棚）
        roof(v, 4, 17, 31, 12, 31, 23, 0xFF8E3A2C, 0xFF6E281E, 0xFFAE5140, 0xFF5E2018);
        // 店招牌挂在屋顶下
        v.rect(27, 12, 35, 19, OUT);
        v.rect(28, 13, 34, 18, 0xFFF7E6B8);
        v.dot(30, 15, 0xFF6B4226); v.dot(30, 16, 0xFF6B4226); v.dot(31, 16, 0xFFE8803A);
        v.dot(32, 15, 0xFF6B4226); v.dot(33, 15, 0xFF6B4226); v.dot(33, 16, 0xFF6B4226);
        // 红白条纹遮阳棚
        for (int y = 18; y <= 29; y++) {
            for (int x = 2; x <= 61; x++) {
                boolean red = ((x - 2) / 5) % 2 == 0;
                int col = red ? 0xFFE4554E : 0xFFFBF0DC;
                if (y >= 28) col = red ? 0xFFC24440 : 0xFFE4D6C0;
                if (y == 19) col = red ? 0xFFF0746C : 0xFFFFFFFF;
                v.dot(x, y, col);
            }
            v.dot(2, y, OUT); v.dot(61, y, OUT);
        }
        // 遮阳棚波浪下摆
        for (int x = 2; x <= 61; x++) {
            boolean red = ((x - 2) / 5) % 2 == 0;
            if (((x - 2) % 10) < 7) v.dot(x, 30, red ? 0xFFC24440 : 0xFFD9CBB4);
            v.dot(x, 31, OUT);
        }
        // 橱窗（左，带货架）
        v.rect(8, 34, 30, 51, OUT);
        v.rect(9, 35, 29, 50, 0xFFFFF4DC);
        v.rect(11, 37, 27, 48, 0xFFA8D8F0);
        v.rect(11, 37, 27, 41, 0xFFC2E6F8);
        // 货架：胡萝卜 & 苹果 & 种子袋
        v.rect(11, 46, 27, 47, 0xFF9A6A3E);
        v.rect(12, 43, 14, 45, 0xFFE8803A); v.dot(13, 42, 0xFF4E9A3A);
        v.rect(16, 43, 18, 45, 0xFFE85555); v.rect(16, 43, 18, 43, 0xFFFF9A9A); v.dot(17, 42, 0xFF4E9A3A);
        v.rect(20, 42, 23, 45, 0xFFD9B27C); v.rect(21, 42, 22, 42, 0xFF8A5A34); v.dot(21, 41, 0xFF4E9A3A);
        v.rect(24, 38, 26, 40, 0xFFE85555); v.dot(25, 37, 0xFF4E9A3A);
        v.rect(12, 38, 14, 40, 0xFFFFE27A);
        // 玻璃反光
        v.line(13, 48, 18, 38, 0x99FFFFFF);
        v.line(15, 48, 20, 38, 0x66FFFFFF);
        // 门（右）
        door(v, 37, 38, 48, 59, 0xFF8A5A34, 0xFF6E4426, 0xFFAD7A4C, true);
        // 门口木桶（右下角）
        v.rect(50, 50, 58, 60, OUT);
        v.rect(51, 51, 57, 59, 0xFFB57A45);
        v.rect(51, 53, 57, 53, 0xFF7A4E2A);
        v.rect(51, 57, 57, 57, 0xFF7A4E2A);
        v.rect(52, 51, 53, 59, 0xFFD29A62);
        v.ellipse(54.0, 49.5, 3.6, 1.8, 0xFFE8803A);
        v.dot(53, 48, 0xFF4E9A3A); v.dot(54, 48, 0xFF5FAE4A);
        // 门口小木箱（左下角）
        v.rect(3, 53, 11, 60, OUT);
        v.rect(4, 54, 10, 59, 0xFFC08A55);
        v.rect(4, 56, 10, 56, 0xFF8A5A34);
        v.dot(6, 57, 0xFFE85555); v.dot(8, 57, 0xFFE85555); v.dot(7, 57, 0xFF4E9A3A);
        foundation(v, 4, 58, 59, 62);
        v.outline(OUT);
        return v.bmp();
    }

    /** 港口渔具店：蓝顶、蓝白遮阳棚、鱼形招牌（只建在港口小岛上；农场渡口用木栈桥+小帆船，不再复用这个店铺）。 */
    private static Bitmap makeHarborShop() {
        Cv v = new Cv(64, 64);
        int wall = 0xFFE9DFC6, wallDark = 0xFFC8B995, beam = 0xFF6E4E32;
        v.rect(7, 30, 56, 60, wall);
        for (int y = 37; y < 58; y += 7) v.rect(7, y, 56, y, wallDark);
        v.rect(7, 30, 10, 59, beam);
        v.rect(53, 30, 56, 59, beam);
        v.rect(7, 30, 8, 59, 0xFF9C744C);
        v.rect(53, 30, 54, 59, 0xFF9C744C);
        // 蓝瓦屋顶
        roof(v, 5, 20, 31, 12, 31, 25, 0xFF3F82A8, 0xFF295D7C, 0xFF66ACCE, 0xFF1D4761);
        // 鱼形招牌
        v.rect(23, 10, 40, 20, OUT);
        v.rect(24, 11, 39, 19, 0xFFF8EED8);
        v.ellipse(30, 15, 5.2, 3.2, 0xFF3F82A8);
        v.ellipse(29, 14, 2.6, 1.2, 0xFF9AD4EE);
        v.rect(35, 12, 36, 18, 0xFF3F82A8);
        v.rect(36, 13, 37, 17, 0xFF3F82A8);
        v.rect(37, 14, 38, 16, 0xFF3F82A8);
        v.dot(27, 14, 0xFF17303F);
        // 蓝白条纹遮阳棚
        for (int y = 20; y <= 30; y++) {
            for (int x = 2; x <= 61; x++) {
                boolean blue = ((x - 2) / 5) % 2 == 0;
                int col = blue ? 0xFF4A90B8 : 0xFFFBF3E2;
                if (y >= 28) col = blue ? 0xFF397797 : 0xFFE2D6C0;
                if (y == 21) col = blue ? 0xFF78BCDD : 0xFFFFFFFF;
                v.dot(x, y, col);
            }
            v.dot(2, y, OUT); v.dot(61, y, OUT);
        }
        for (int x = 2; x <= 61; x++) {
            boolean blue = ((x - 2) / 5) % 2 == 0;
            if (((x - 2) % 10) < 7) v.dot(x, 31, blue ? 0xFF397797 : 0xFFD9CBB4);
            v.dot(x, 32, OUT);
        }
        // 左侧展示窗（挂着鱼）
        v.rect(11, 36, 31, 51, OUT);
        v.rect(12, 37, 30, 50, 0xFFCDEAF5);
        v.rect(12, 37, 30, 40, 0xFFE6F5FA);
        v.rect(15, 43, 21, 46, 0xFF6F9FB5); v.rect(21, 42, 23, 47, 0xFF4A7C94);
        v.rect(23, 46, 28, 49, 0xFFE0A84E); v.rect(28, 45, 29, 50, 0xFFB57A2E);
        v.line(13, 49, 18, 37, 0x99FFFFFF);
        // 门
        door(v, 38, 37, 49, 59, 0xFF7E5A3C, 0xFF5E4028, 0xFFA47A54, true);
        // 墙上的红白救生圈
        v.ellipse(51.5, 43.5, 5.2, 5.2, OUT);
        v.ellipse(51.5, 43.5, 3.8, 3.8, 0xFFF6F0E2);
        v.ellipse(51.5, 43.5, 2.2, 2.2, 0xFFB78F62);
        v.dot(51, 39, 0xFFE85548); v.dot(52, 40, 0xFFE85548);
        v.dot(51, 47, 0xFFE85548); v.dot(52, 47, 0xFFE85548);
        foundation(v, 5, 58, 59, 62);
        v.outline(OUT);
        return v.bmp();
    }

    /** 港口回农场的小帆船（64×64 透明底）。 */
    private static Bitmap makeBoat() {
        Cv v = new Cv(64, 64);
        int out = 0xFF2E1C10, hull = 0xFF9A6238, hullD = 0xFF6E4322, hullL = 0xFFC08A55;
        // 桅杆
        v.rect(28, 5, 32, 44, out);
        v.rect(29, 6, 31, 43, 0xFF7E5330);
        v.rect(30, 7, 30, 42, 0xFFB58858);
        // 红三角旗
        for (int y = 5; y <= 11; y++) v.rect(33, y, 33 + (11 - y), y, y == 5 || y == 11 ? out : 0xFFE85548);
        // 白帆（右侧大三角 + 左侧小三角）
        int[] ex = {35, 55};
        for (int y = 9; y <= 38; y++) {
            int x1 = 34 + (y - 9) * 20 / 29;
            v.rect(33, y, x1, y, 0xFFFBF1DC);
            v.rect(x1, y, x1, y, 0xFFE0CFB0);
            if (y % 7 == 0) v.rect(33, y, x1, y, 0xFFD9C6A4);
        }
        for (int y = 14; y <= 38; y++) {
            int x1 = 28 - (y - 14) * 12 / 24;
            v.rect(x1, y, 27, y, 0xFFF3E6CC);
            if (y % 7 == 0) v.rect(x1, y, 27, y, 0xFFD0BC98);
        }
        // 船身
        for (int y = 41; y <= 59; y++) {
            int half = y < 49 ? 5 + (y - 41) * 2 : 21 - (y - 49) * 2;
            for (int x = 31 - half - 1; x <= 31 + half + 1; x++) v.dot(x, y, out);
            int col = y <= 43 ? hullL : (y == 49 || y == 50 ? 0xFFE8DDC8 : (y > 54 ? hullD : hull));
            for (int x = 31 - half; x <= 31 + half; x++) v.dot(x, y, col);
        }
        // 船舷高光 + 小锚
        v.rect(12, 44, 50, 44, 0xFFE2B47A);
        v.rect(29, 47, 33, 52, 0xFF5A4634);
        v.rect(30, 48, 32, 50, 0xFFD9C7A8);
        v.dot(27, 47, 0xFFD9C7A8); v.dot(35, 47, 0xFFD9C7A8);
        return v.bmp();
    }

    private static Bitmap makeCottage() {
        Cv v = new Cv(64, 64);
        int roofBase = 0xFFEE8FA8, roofDark = 0xFFC9657F, roofLight = 0xFFFBB3C5, ridge = 0xFFB45770;
        int wall = 0xFFFBEFE0, wallDark = 0xFFEAD9C4, beam = 0xFFB98A5E, beamL = 0xFFD6A97A;
        // 墙
        v.rect(8, 33, 55, 60, wall);
        // 墙上阴影
        v.rect(8, 33, 55, 34, 0xFFE3CDB2);
        // 都铎式木梁
        v.rect(8, 33, 10, 60, beam); v.rect(8, 33, 8, 60, beamL);
        v.rect(53, 33, 55, 60, beam); v.rect(53, 33, 53, 60, beamL);
        v.rect(8, 45, 55, 46, beam);
        v.line(11, 34, 22, 44, beam); v.line(12, 34, 23, 44, beam);
        v.line(52, 34, 41, 44, beam); v.line(51, 34, 40, 44, beam);
        v.rect(8, 53, 55, 54, beam);
        v.line(11, 55, 22, 60, beam); v.line(52, 55, 41, 60, beam);
        // 烟囱（粉色砖）
        v.rect(45, 1, 51, 12, 0xFFC97088);
        v.rect(45, 1, 46, 12, 0xFFE89AB0);
        v.rect(47, 5, 50, 5, 0xFFA8546C); v.rect(47, 9, 50, 9, 0xFFA8546C);
        v.rect(44, 0, 52, 2, 0xFFA8546C);
        v.rect(44, 0, 52, 0, 0xFFD9809A);
        // 屋顶
        roof(v, 6, 31, 31, 7, 31, 29, roofBase, roofDark, roofLight, ridge);
        // 屋檐
        v.rect(2, 32, 61, 34, 0xFFA8546C);
        v.rect(2, 32, 61, 32, 0xFFD98AA0);
        v.rect(2, 34, 61, 34, OUT);
        // 屋顶大爱心
        int hc = 0xFFFFF4F7, hd = 0xFFD96B88;
        v.rect(27, 12, 31, 16, hd); v.rect(33, 12, 37, 16, hd);
        v.rect(26, 15, 38, 18, hd); v.rect(28, 19, 36, 20, hd); v.rect(30, 21, 34, 22, hd); v.rect(31, 23, 33, 23, hd);
        v.rect(28, 11, 32, 15, hc); v.rect(34, 11, 37, 15, hc);
        v.rect(27, 14, 37, 17, hc); v.rect(29, 18, 35, 19, hc); v.rect(31, 20, 33, 21, hc);
        v.dot(29, 12, 0xFFFFFFFF); v.dot(30, 13, 0xFFFFFFFF);
        // 阁楼圆窗
        v.ellipse(31.5, 26.5, 4.6, 4.6, OUT);
        v.ellipse(31.5, 26.5, 3.4, 3.4, 0xFFB6E0F5);
        v.dot(30, 25, 0xFFFFFFFF); v.dot(31, 25, 0xFFFFFFFF);
        v.line(29, 28, 34, 21, 0xFFFFF4DC);
        // 窗（左，蕾丝帘 + 花箱）
        windowBox(v, 15, 39, 26, 50, true);
        // 门（右粉门）
        door(v, 40, 40, 50, 60, 0xFFE58CA4, 0xFFC76C86, 0xFFF7AEC0, true);
        // 门前小地垫
        v.rect(40, 62, 50, 62, 0xFFD4696E);
        // 门口壁灯
        lantern(v, 35, 44);
        // 攀爬藤蔓（左边）
        v.line(9, 36, 11, 58, 0xFF4E8A3A);
        for (int y = 38; y <= 57; y += 4) {
            v.dot(10, y, 0xFF5FAE4A); v.dot(12, y + 1, 0xFF6FC058); v.dot(8, y + 2, 0xFF5FAE4A);
            if (y % 8 == 2) v.dot(11, y, 0xFFFFB3CB);
            if (y % 8 == 6) v.dot(9, y + 1, 0xFFFFE27A);
        }
        // 地基
        foundation(v, 6, 58, 57, 62);
        v.outline(OUT);
        return v.bmp();
    }

    // ======================= 小镇建筑 / 装饰 =======================

    private static Bitmap makeTownInn() {
        Cv v = new Cv(64, 64);
        int wall = 0xFFF1E4CC, wallDark = 0xFFD8C3A0, beam = 0xFF7A5A3E, beamL = 0xFFA27E58;
        int roofBase = 0xFF5F8FD0, roofDark = 0xFF3F68A8, roofLight = 0xFF87B4EA, ridge = 0xFF31528C;
        v.rect(6, 30, 57, 61, wall);
        for (int y = 38; y < 58; y += 9) v.rect(6, y, 57, y, wallDark);
        v.rect(6, 30, 9, 61, beam); v.rect(6, 30, 7, 61, beamL);
        v.rect(54, 30, 57, 61, beam); v.rect(54, 30, 55, 61, beamL);
        v.rect(6, 45, 57, 46, beam);
        // 烟囱
        v.rect(45, 1, 52, 12, 0xFF8A7A6A); v.rect(45, 1, 46, 12, 0xFFB3A492);
        v.rect(46, 5, 51, 5, 0xFF6E6356); v.rect(46, 9, 51, 9, 0xFF6E6356);
        v.rect(44, 0, 53, 2, 0xFF6E6356); v.rect(44, 0, 53, 0, 0xFF9A8C7A);
        // 蓝屋顶
        roof(v, 6, 30, 31, 8, 31, 29, roofBase, roofDark, roofLight, ridge);
        v.rect(2, 31, 61, 33, 0xFF3A5A8C); v.rect(2, 31, 61, 31, 0xFF6E96C8); v.rect(2, 33, 61, 33, OUT);
        // 阁楼圆窗
        v.ellipse(31.5, 20.5, 4.8, 4.8, OUT);
        v.ellipse(31.5, 20.5, 3.6, 3.6, 0xFFB6E0F5);
        v.line(28, 22, 35, 18, 0xFFFFF4DC);
        // 两扇窗
        windowBox(v, 12, 36, 23, 47, false);
        windowBox(v, 41, 36, 52, 47, true);
        // 紫色木门
        door(v, 27, 39, 37, 60, 0xFF7A5AA0, 0xFF5A407C, 0xFFA486C8, true);
        // 门楣小招牌（月亮 = 旅馆）
        v.rect(25, 33, 39, 37, OUT);
        v.rect(26, 34, 38, 36, 0xFFF7E6B8);
        v.ellipse(31.5, 35.2, 2.3, 2.3, 0xFFE8B84A);
        v.dot(32, 34, 0xFFF7E6B8); v.dot(32, 35, 0xFFF7E6B8); v.dot(31, 34, 0xFFF7E6B8);
        lantern(v, 43, 50);
        foundation(v, 4, 58, 59, 62);
        v.outline(OUT);
        return v.bmp();
    }

    private static Bitmap makeTownHouse() {
        Cv v = new Cv(64, 64);
        int wall = 0xFFF3E0C2, wallDark = 0xFFDCC49E, trim = 0xFF8A6A48;
        int roofBase = 0xFF4E9E86, roofDark = 0xFF337565, roofLight = 0xFF76C4AC, ridge = 0xFF285C4F;
        v.rect(7, 33, 56, 61, wall);
        for (int y = 40; y < 58; y += 7) v.rect(7, y, 56, y, wallDark);
        for (int x = 12; x < 56; x += 8) { v.dot(x, 37, wallDark); v.dot(x + 4, 44, wallDark); }
        v.rect(7, 33, 10, 60, trim); v.rect(7, 33, 8, 60, 0xFFB08A60);
        v.rect(53, 33, 56, 60, trim); v.rect(53, 33, 54, 60, 0xFFB08A60);
        // 烟囱
        v.rect(13, 1, 20, 12, 0xFF9E5A44); v.rect(13, 1, 14, 12, 0xFFC27A60);
        v.rect(14, 5, 19, 5, 0xFF7E3A2A); v.rect(14, 9, 19, 9, 0xFF7E3A2A);
        v.rect(12, 0, 21, 2, 0xFF6E3A2C); v.rect(12, 0, 21, 0, 0xFFA05A44);
        // 青绿屋顶
        roof(v, 6, 31, 31, 8, 31, 29, roofBase, roofDark, roofLight, ridge);
        v.rect(2, 32, 61, 34, 0xFF7A4E3A); v.rect(2, 32, 61, 32, 0xFFA8705A); v.rect(2, 34, 61, 34, OUT);
        // 阁楼圆窗
        v.ellipse(31.5, 22, 4.4, 4.4, OUT);
        v.ellipse(31.5, 22, 3.2, 3.2, 0xFFCDEBF5);
        v.line(28, 24, 34, 20, 0xFFFFFFFF);
        // 窗（左，花箱）
        windowBox(v, 13, 39, 24, 50, true);
        // 门（右）
        door(v, 38, 40, 48, 60, 0xFF7A5AA0, 0xFF5A407C, 0xFFA486C8, false);
        // 门口盆栽
        v.rect(51, 51, 58, 60, OUT);
        v.rect(52, 52, 57, 59, 0xFFB26A45);
        v.ellipse(54.5, 48, 5.2, 4.8, 0xFF3F8A34);
        v.ellipse(53.5, 47, 2.8, 2.4, 0xFF6FC24E);
        v.dot(56, 46, 0xFFFFE27A); v.dot(52, 46, 0xFFFFB3CB);
        lantern(v, 33, 45);
        foundation(v, 5, 58, 58, 62);
        v.outline(OUT);
        return v.bmp();
    }

    /** 小镇广场喷泉（64×64，占 2×2 格）。 */
    private static Bitmap makeFountain() {
        Cv v = new Cv(64, 64);
        int stone = 0xFFCFC4AE, stoneD = 0xFFA89C84, stoneL = 0xFFEDE4D0;
        // 池底石座
        v.ellipse(32, 47, 27, 13.5, stoneD);
        v.ellipse(32, 44.5, 26, 12.5, stone);
        v.ellipse(32, 42.5, 23, 10, stoneL);
        v.ellipse(32, 42.5, 20.5, 8.3, 0xFF3F86BC);
        v.ellipse(32, 42.0, 19.2, 7.4, 0xFF5FB4E8);
        v.ellipse(32, 41.7, 17.0, 6.2, 0xFF7FC8F2);
        // 水面波纹高光
        v.ellipse(26.5, 40.2, 4.0, 1.2, 0xFFD6F0FF);
        v.ellipse(37, 43.2, 3.4, 1.1, 0xFFB9E3FA);
        v.ellipse(33, 38.8, 2.4, 0.9, 0xFFE8F8FF);
        // 中央石柱
        v.rect(27, 23, 36, 44, stone);
        v.rect(27, 23, 29, 44, stoneL);
        v.rect(34, 23, 36, 44, stoneD);
        v.rect(25, 40, 38, 45, stoneD);
        v.rect(26, 39, 37, 40, stoneL);
        // 上层水盘
        v.ellipse(32, 22.5, 15.5, 5.8, stoneD);
        v.ellipse(32, 20.8, 14.2, 5.2, stoneL);
        v.ellipse(32, 20.5, 11.6, 3.8, 0xFF4FA8E0);
        v.ellipse(31, 19.7, 7.0, 2.0, 0xFF8FD0F5);
        v.ellipse(30, 19.2, 3.4, 1.0, 0xFFD6F0FF);
        // 顶部喷头
        v.rect(29, 8, 34, 19, stone);
        v.rect(29, 8, 31, 19, stoneL);
        v.rect(25, 8, 38, 11, stoneD);
        v.rect(26, 7, 37, 8, stoneL);
        v.ellipse(32, 6.5, 5.0, 2.0, 0xFF6FC0EE);
        // 流下的水柱
        int wc = 0xFFC6E9FC, wd = 0xFF8FD0F5;
        v.line(19, 24, 17, 42, wc); v.line(21, 26, 20, 41, wd);
        v.line(45, 24, 47, 42, wc); v.line(43, 26, 44, 41, wd);
        v.line(27, 11, 24, 20, wc); v.line(37, 11, 40, 20, wc);
        v.line(28, 11, 26, 19, wd); v.line(36, 11, 38, 19, wd);
        // 池边装饰石点
        v.dot(9, 47, stoneD); v.dot(55, 47, stoneD); v.dot(32, 59, stoneD);
        v.outline(OUT);
        return v.bmp();
    }

    /** 小镇路灯（16×32）。 */
    private static Bitmap makeLamp() {
        Cv v = new Cv(16, 32);
        v.rect(5, 28, 10, 30, OUT);
        v.rect(6, 28, 9, 30, 0xFF4A4A5C);
        v.rect(7, 10, 8, 28, 0xFF3A3A4A);
        v.rect(6, 12, 9, 13, 0xFF4A4A5C);
        // 灯罩
        v.rect(3, 3, 12, 10, OUT);
        v.rect(4, 4, 11, 9, 0xFFFFD86A);
        v.rect(5, 5, 10, 8, 0xFFFFF2B8);
        v.rect(6, 4, 9, 5, 0xFFFFFFFF);
        // 顶盖
        v.rect(2, 2, 13, 3, OUT);
        v.rect(3, 2, 12, 2, 0xFF3A3A4A);
        v.rect(6, 0, 9, 2, OUT);
        v.rect(6, 0, 9, 1, 0xFF4A4A5C);
        v.outline(OUT);
        return v.bmp();
    }

    /** 去小镇的路牌（24×24）：木牌上画个小房子箭头。 */
    private static Bitmap makeSignpost() {
        Cv v = new Cv(24, 24);
        int wood = 0xFFC08A55, woodD = 0xFF8A5A34, woodL = 0xFFE2B27A;
        // 立柱
        v.rect(10, 9, 13, 23, OUT);
        v.rect(11, 9, 12, 22, woodD);
        v.rect(11, 9, 11, 22, wood);
        // 两块指示牌
        v.rect(3, 3, 20, 9, OUT);
        v.rect(4, 4, 18, 8, wood);
        v.rect(4, 4, 18, 4, woodL);
        for (int i = 0; i < 4; i++) { v.dot(19 + i, 6 + 0, i == 0 ? OUT : 0); }
        // 箭头尖（向右）
        v.dot(19, 5, OUT); v.dot(20, 6, OUT); v.dot(19, 7, OUT);
        v.dot(19, 6, woodL);
        // 小房子图案
        v.rect(7, 6, 13, 7, 0xFFC95843);
        v.rect(8, 5, 12, 5, 0xFFC95843);
        v.rect(8, 7, 12, 8, 0xFFF4E2BF);
        v.dot(10, 8, 0xFF9A5A30);
        // 下部小牌
        v.rect(12, 11, 21, 16, OUT);
        v.rect(13, 12, 20, 15, wood);
        v.rect(13, 12, 20, 12, woodL);
        v.dot(14, 14, woodD); v.dot(16, 14, woodD); v.dot(18, 14, woodD);
        v.outline(OUT);
        return v.bmp();
    }

    /** 广场长椅（32×16）。 */
    private static Bitmap makeBench() {
        Cv v = new Cv(32, 16);
        int wood = 0xFFB87A45, woodD = 0xFF8A5A34, woodL = 0xFFD9A066, metal = 0xFF4A4A5C;
        // 靠背
        v.rect(3, 2, 28, 7, OUT);
        v.rect(4, 3, 27, 6, wood);
        v.rect(4, 3, 27, 3, woodL);
        v.rect(4, 5, 27, 5, woodD);
        // 坐板
        v.rect(2, 8, 29, 11, OUT);
        v.rect(3, 9, 28, 10, wood);
        v.rect(3, 9, 28, 9, woodL);
        // 扶手/椅腿
        v.rect(4, 11, 6, 14, OUT); v.rect(5, 11, 5, 14, metal);
        v.rect(25, 11, 27, 14, OUT); v.rect(26, 11, 26, 14, metal);
        v.rect(3, 7, 6, 12, OUT); v.rect(4, 8, 5, 11, metal);
        v.rect(25, 7, 28, 12, OUT); v.rect(26, 8, 27, 11, metal);
        v.outline(OUT);
        return v.bmp();
    }

    // ======================= 树 / 自然物 =======================

    private static Bitmap makeTree(boolean fruit) {
        Cv v = new Cv(32, 48);
        // 地面投影
        // 树干
        int tb = 0xFF7A4E2C, td = 0xFF55341A, tl = 0xFF9A6A42;
        v.rect(13, 32, 19, 46, tb);
        v.rect(13, 32, 14, 46, tl);
        v.rect(18, 32, 19, 46, td);
        v.line(15, 35, 15, 43, td);
        v.rect(11, 44, 21, 46, tb);
        v.rect(11, 44, 12, 46, tl);
        v.rect(20, 44, 21, 46, td);
        v.dot(12, 47, td); v.dot(19, 47, td);
        // 树冠：多层椭圆团
        int cOut = 0xFF17401F, cDeep = 0xFF245A2E, cBase = 0xFF3A8B3F, cLight = 0xFF55AB4D, cHi = 0xFF7BCB61, cHi2 = 0xFF9BE07C;
        // 暗色剪影（外轮廓）
        v.ellipse(16, 19, 14.5, 13.5, cOut);
        v.ellipse(8, 24, 8.5, 9, cOut);
        v.ellipse(24, 23, 8.5, 9.5, cOut);
        v.ellipse(12, 9, 8, 7, cOut);
        v.ellipse(21, 9, 8, 7, cOut);
        // 暗部
        v.ellipse(16, 20, 13.2, 12.2, cDeep);
        v.ellipse(7.5, 24.5, 7, 7.8, cDeep);
        v.ellipse(24.5, 23.5, 7, 8, cDeep);
        // 主体
        v.ellipse(15, 17.5, 12.2, 11, cBase);
        v.ellipse(8, 23, 6.2, 7, cBase);
        v.ellipse(24, 22, 6.2, 7, cBase);
        // 暗叶团（右下）
        v.ellipse(21, 25, 6, 4.6, cDeep);
        v.ellipse(11, 27, 5, 3.4, cDeep);
        // 受光叶团（左上）
        v.ellipse(11.5, 11.5, 7.6, 6.4, cLight);
        v.ellipse(19, 12, 5.6, 4.8, cLight);
        v.ellipse(6.5, 19.5, 4.6, 4.8, cLight);
        v.ellipse(25, 17.5, 3.6, 3.6, cLight);
        // 高光
        v.ellipse(10, 9.5, 4.6, 3.4, cHi);
        v.ellipse(15.5, 10, 3.2, 2.4, cHi);
        v.ellipse(5.5, 18, 2.4, 2.6, cHi);
        v.dot(8, 7, cHi2); v.dot(9, 7, cHi2); v.dot(10, 8, cHi2); v.dot(11, 8, cHi2);
        v.dot(14, 9, cHi2); v.dot(15, 9, cHi2);
        v.dot(6, 16, cHi2); v.dot(7, 16, cHi2);
        // 叶丛纹理点
        for (int i = 0; i < 26; i++) {
            int lx = 4 + hash(i, fruit ? 1 : 0, 17) % 24;
            int ly = 5 + hash(fruit ? 1 : 0, i, 29) % 26;
            int cur = v.get(lx, ly);
            if (cur == cBase) v.dot(lx, ly, (i % 2 == 0) ? cLight : cDeep);
            else if (cur == cLight && i % 3 == 0) v.dot(lx, ly, cHi);
            else if (cur == cDeep && i % 3 == 0) v.dot(lx, ly, cBase);
        }
        // 叶缘缺口（打破圆滑感）
        for (int i = 0; i < 16; i++) {
            double ang = i * 2 * Math.PI / 16.0;
            int gx = (int) Math.round(16 + Math.cos(ang) * 15);
            int gy = (int) Math.round(18 + Math.sin(ang) * 14.5);
            if (gy < 40) { v.dot(gx, gy, 0); if (i % 3 == 0) v.dot(gx - 1, gy, 0); }
        }
        if (fruit) {
            // 小果子
            int[][] fr = {{8, 14}, {19, 18}, {24, 12}, {13, 23}, {22, 27}};
            for (int[] p : fr) {
                v.ellipse(p[0] + 0.5, p[1] + 0.5, 2.0, 2.0, 0xFF8E2A22);
                v.ellipse(p[0] + 0.5, p[1] + 0.2, 1.4, 1.4, 0xFFE85548);
                v.dot(p[0] - 1, p[1] - 1, 0xFFFFB0A8);
            }
        }
        v.outline(cOut);
        return v.bmp();
    }

    private static Bitmap makeBush() {
        Cv v = new Cv(32, 26);
        int cOut = 0xFF17401F, cDeep = 0xFF245A2E, cBase = 0xFF3A8B3F, cLight = 0xFF55AB4D, cHi = 0xFF7BCB61;
        v.ellipse(16, 15, 13.5, 9.6, cOut);
        v.ellipse(16, 15.5, 12.2, 8.4, cDeep);
        v.ellipse(15, 14.5, 11.2, 7.6, cBase);
        v.ellipse(10, 11.5, 6.4, 4.6, cLight);
        v.ellipse(21, 12, 5, 4, cLight);
        v.ellipse(8.5, 10, 3, 2.2, cHi);
        v.dot(12, 9, cHi); v.dot(13, 9, cHi); v.dot(20, 10, cHi);
        for (int i = 0; i < 12; i++) {
            int lx = 4 + hash(i, 3, 19) % 24, ly = 7 + hash(3, i, 23) % 14;
            int cur = v.get(lx, ly);
            if (cur == cBase) v.dot(lx, ly, i % 2 == 0 ? cLight : cDeep);
        }
        int[] fc = {0xFFFF8FB4, 0xFFFFE27A, 0xFFFFFFFF};
        for (int i = 0; i < 4; i++) {
            int fx = 7 + i * 6, fy = 11 + (i % 2) * 5;
            v.dot(fx, fy, fc[i % 3]); v.dot(fx + 1, fy, fc[(i + 1) % 3]); v.dot(fx, fy - 1, fc[i % 3]);
        }
        v.outline(cOut);
        return v.bmp();
    }

    private static Bitmap makeReeds() {
        Cv v = new Cv(32, 32);
        int st = 0xFF4E8A3A, stL = 0xFF6FC058, br = 0xFF7A4E2C, brL = 0xFFA06A42;
        for (int i = 0; i < 4; i++) {
            int x = 7 + i * 5;
            int top = 6 + (i % 2) * 4;
            v.line(x, 29, x, top, st);
            v.dot(x + 1, 29, stL);
            v.ellipse(x + 0.5, top, 1.6, 4.2, br);
            v.dot(x, top - 2, brL);
            v.dot(x - 2, 22, st); v.dot(x - 3, 20, stL);
        }
        v.outline(0xFF2A4A20);
        return v.bmp();
    }

    private static Bitmap makeLily() {
        Cv v = new Cv(32, 32);
        v.ellipse(15.5, 18.5, 11.6, 7.2, 0xFF1E5A34);
        v.ellipse(15.5, 18.0, 10.6, 6.4, 0xFF3E8E4A);
        v.ellipse(13.0, 16.2, 6.0, 3.4, 0xFF55AB5A);
        // 缺口
        for (int x = 20; x <= 27; x++) { double yy = 18 + (x - 23) * 0.55; v.dot(x, (int) Math.round(yy), 0); v.dot(x, (int) Math.round(yy) + 1, 0); }
        v.dot(15, 17, 0xFF7BCB61); v.dot(16, 16, 0xFF7BCB61);
        // 荷花
        int p1 = 0xFFFFD1E0, p2 = 0xFFFF9DBE, p3 = 0xFFFF6F9C;
        v.ellipse(15.5, 11.5, 2.0, 3.6, p2);
        v.ellipse(12.2, 12.5, 2.0, 3.2, p1);
        v.ellipse(18.8, 12.5, 2.0, 3.2, p1);
        v.ellipse(10.2, 14.5, 2.4, 2.0, p2);
        v.ellipse(20.8, 14.5, 2.4, 2.0, p2);
        v.ellipse(15.5, 14.0, 2.2, 2.2, p3);
        v.dot(15, 13, 0xFFFFE27A); v.dot(16, 13, 0xFFFFE27A); v.dot(15, 12, 0xFFFFF2B8);
        v.outline(0xFF35502A);
        return v.bmp();
    }

    private static Bitmap makeRock() {
        Cv v = new Cv(32, 32);
        v.ellipse(16, 21.5, 10.5, 6.0, 0xFF3E3A36);
        v.ellipse(15.5, 20.5, 9.6, 5.2, 0xFF8E877E);
        v.ellipse(13.0, 18.5, 5.8, 3.2, 0xFFB3ACA2);
        v.ellipse(11.5, 17.2, 3.0, 1.6, 0xFFD6CFC5);
        v.ellipse(20.5, 22.0, 3.6, 2.0, 0xFF6E6860);
        v.dot(17, 20, 0xFF7C756C); v.dot(18, 20, 0xFF7C756C);
        // 青苔
        v.dot(8, 23, 0xFF5FAE4A); v.dot(9, 23, 0xFF6FC058); v.dot(9, 24, 0xFF4E8A3A);
        v.dot(23, 24, 0xFF5FAE4A); v.dot(24, 24, 0xFF6FC058);
        v.outline(0xFF2E2A26);
        return v.bmp();
    }

    private static Bitmap makeBobber() {
        Cv v = new Cv(14, 18);
        v.ellipse(7, 8, 4.2, 4.2, OUT);
        v.ellipse(7, 8, 3.2, 3.2, 0xFFFFFFFF);
        v.ellipse(7, 8, 3.2, 3.2, 0xFFFFFFFF);
        // 上半红
        for (int y = 4; y <= 7; y++) for (int x = 3; x <= 10; x++) {
            double dx = (x + 0.5 - 7) / 3.2, dy = (y + 0.5 - 8) / 3.2;
            if (dx * dx + dy * dy <= 1.0 && y <= 7) v.dot(x, y, 0xFFE85548);
        }
        v.dot(6, 6, 0xFFFFB0A8);
        v.rect(6, 1, 8, 4, OUT);
        v.rect(6, 2, 7, 3, 0xFFF2C14E);
        v.dot(5, 12, 0xFF9ED4F2); v.dot(6, 13, 0xFF9ED4F2);
        return v.bmp();
    }

    // ======================= 作物（32×32，透明底） =======================

    private static Bitmap makeSeed() {
        Cv v = new Cv(32, 32);
        // 小土包
        v.ellipse(16, 23.5, 7.0, 3.6, OUT);
        v.ellipse(16, 23.0, 6.2, 3.0, 0xFF8E6242);
        v.ellipse(15, 22.2, 4.4, 1.8, 0xFFB3835A);
        v.dot(12, 22, 0xFFE0B47E); v.dot(13, 22, 0xFFE0B47E);
        // 种子粒
        v.ellipse(13.5, 19.2, 1.8, 1.3, 0xFF4E3220);
        v.dot(13, 19, 0xFFD9B27C);
        v.ellipse(18.5, 19.6, 1.8, 1.3, 0xFF4E3220);
        v.dot(18, 19, 0xFFD9B27C);
        v.dot(16, 18, 0xFF5E3E26);
        // 小芽
        v.dot(13, 16, 0xFF5FAE4A); v.dot(12, 15, 0xFF7BCB61);
        v.outline(0xFF2E1E12);
        return v.bmp();
    }

    private static Bitmap makeSprout() {
        Cv v = new Cv(32, 32);
        v.ellipse(16, 27.0, 6.4, 2.6, OUT);
        v.ellipse(16, 26.6, 5.6, 2.0, 0xFF7A5236);
        // 茎
        v.rect(15, 17, 16, 26, 0xFF4E9A3A);
        v.rect(15, 17, 15, 26, 0xFF6FC058);
        // 两片叶
        v.ellipse(10.5, 15.0, 5.4, 3.2, OUT);
        v.ellipse(21.5, 15.5, 5.4, 3.2, OUT);
        v.ellipse(10.5, 14.8, 4.6, 2.6, 0xFF5AAD3E);
        v.ellipse(21.5, 15.3, 4.6, 2.6, 0xFF6CC24E);
        v.ellipse(9.5, 14.0, 2.4, 1.2, 0xFF8FD760);
        v.ellipse(21.0, 14.6, 2.4, 1.2, 0xFF9BE070);
        v.line(8, 15, 12, 15, 0xFF3D7A26);
        v.line(20, 16, 23, 16, 0xFF3D8B34);
        return v.bmp();
    }

    private static Bitmap makeLeafy() {
        Cv v = new Cv(32, 32);
        v.ellipse(16, 27.2, 6.4, 2.4, OUT);
        v.ellipse(16, 26.8, 5.6, 1.8, 0xFF7A5236);
        v.rect(15, 18, 16, 26, 0xFF3D8B34);
        int d = OUT, base = 0xFF3D8B34, mid = 0xFF4E9A32, light = 0xFF6CC24E, hi = 0xFF8FD760;
        // 大叶团
        v.ellipse(9.0, 18.0, 6.2, 4.2, d);
        v.ellipse(23.0, 18.0, 6.2, 4.2, d);
        v.ellipse(16.0, 12.5, 6.6, 4.8, d);
        v.ellipse(9.2, 17.8, 5.4, 3.4, mid);
        v.ellipse(22.8, 17.8, 5.4, 3.4, mid);
        v.ellipse(16.0, 12.5, 5.8, 4.0, base);
        v.ellipse(14.5, 11.5, 4.2, 2.8, light);
        v.ellipse(7.6, 16.8, 2.8, 1.8, light);
        v.ellipse(21.4, 17.2, 2.8, 1.8, light);
        v.ellipse(13.5, 10.6, 2.0, 1.2, hi);
        v.dot(7, 16, hi); v.dot(22, 17, hi);
        // 叶脉
        v.line(12, 12, 19, 13, 0xFF3D8B34);
        v.line(6, 18, 12, 18, 0xFF3D8B34);
        v.line(20, 18, 26, 18, 0xFF3D8B34);
        v.outline(0xFF1E4A20);
        return v.bmp();
    }

    private static Bitmap makeRadish() {
        Cv v = new Cv(32, 32);
        // 叶子
        int d = 0xFF1E4A20;
        leafUp(v, 16, 12, -6, -8, 0xFF4E9A32, 0xFF6CC24E, 0xFF8FD760);
        leafUp(v, 16, 12, 0, -10, 0xFF5AAD3E, 0xFF6CC24E, 0xFF9BE070);
        leafUp(v, 16, 12, 6, -8, 0xFF4E9A32, 0xFF6CC24E, 0xFF8FD760);
        leafUp(v, 16, 13, -10, -4, 0xFF3D8B34, 0xFF4E9A32, 0xFF6CC24E);
        leafUp(v, 16, 13, 10, -4, 0xFF3D8B34, 0xFF4E9A32, 0xFF6CC24E);
        // 萝卜根
        v.ellipse(16, 21.5, 8.6, 7.8, OUT);
        v.ellipse(16, 21.3, 7.6, 6.9, 0xFFB02A34);
        v.ellipse(15.2, 21.0, 6.5, 5.8, 0xFFE5484D);
        v.ellipse(12.5, 19.5, 2.6, 4.0, 0xFFFF8A8A);
        v.ellipse(13.0, 17.8, 1.4, 2.0, 0xFFFFC2C2);
        v.ellipse(16, 27.5, 3.6, 2.2, 0xFFFFF2F2);
        v.ellipse(16, 29.2, 1.6, 1.0, 0xFFFFF2F2);
        v.dot(20, 24, 0xFFC23238); v.dot(21, 22, 0xFFC23238);
        return v.bmp();
    }

    private static void leafUp(Cv v, int x, int y, int dx, int dy, int dark, int mid, int hi) {
        int cx = x + dx / 2, cy = y + dy / 2;
        double len = Math.sqrt(dx * dx + dy * dy);
        double nx = -dy / len * 2.2, ny = dx / len * 2.2;
        v.line((int) (x + nx), (int) (y + ny), cx + (int) (nx * 0.6), cy + (int) (ny * 0.6), dark);
        v.line((int) (x - nx), (int) (y - ny), cx - (int) (nx * 0.6), cy - (int) (ny * 0.6), dark);
        v.ellipse(cx, cy, Math.abs(nx) + 1.2, Math.abs(ny) + 1.2, mid);
        v.ellipse(cx - 0.8, cy - 0.8, 1.2, 1.0, hi);
        v.dot(x + dx, y + dy, mid);
    }

    private static Bitmap makePotato() {
        Cv v = new Cv(32, 32);
        int out = 0xFF1E4A20;
        v.ellipse(16, 15.5, 12.4, 9.4, out);
        v.ellipse(16, 15.5, 11.4, 8.4, 0xFF347C32);
        v.ellipse(11.0, 12.5, 6.0, 4.4, 0xFF4E9A32);
        v.ellipse(21.0, 12.8, 6.0, 4.4, 0xFF4E9A32);
        v.ellipse(8.6, 11.2, 3.0, 2.0, 0xFF6CC24E);
        v.ellipse(19.4, 11.4, 3.0, 2.0, 0xFF6CC24E);
        v.ellipse(16, 19.0, 7.4, 4.2, 0xFF2C6A28);
        v.ellipse(14.0, 18.0, 4.6, 2.6, 0xFF3D8B34);
        // 小白花
        blossom(v, 8, 8); blossom(v, 16, 5); blossom(v, 24, 8); blossom(v, 22, 14);
        // 土里露出来的土豆
        v.ellipse(8.5, 26.0, 4.6, 3.2, out);
        v.ellipse(8.3, 25.6, 3.8, 2.5, 0xFFB8834C);
        v.ellipse(7.6, 24.7, 1.8, 1.0, 0xFFE0B47E);
        v.dot(9, 26, 0xFF8A5A2C);
        v.ellipse(22.5, 26.0, 4.6, 3.2, out);
        v.ellipse(22.7, 25.6, 3.8, 2.5, 0xFFC9935C);
        v.ellipse(22.0, 24.7, 1.8, 1.0, 0xFFE9C08C);
        v.dot(24, 26, 0xFF8A5A2C);
        return v.bmp();
    }

    private static void blossom(Cv v, int x, int y) {
        int p = 0xFFFFF6E0, c = 0xFFF5C842;
        v.dot(x - 1, y, p); v.dot(x + 1, y, p); v.dot(x, y - 1, p); v.dot(x, y + 1, p);
        v.dot(x, y, c);
        v.dot(x - 2, y, 0xFFD9CFB8); v.dot(x + 2, y, 0xFFD9CFB8);
    }

    private static void berry(Cv v, int cx, int cy) {
        v.ellipse(cx, cy, 3.2, 3.8, 0xFF5E1418);
        v.ellipse(cx, cy, 2.6, 3.2, 0xFFE23B3B);
        v.ellipse(cx - 0.8, cy - 1.0, 1.0, 1.3, 0xFFFF9AA0);
        v.dot(cx, cy - 4, 0xFF4E9A32); v.dot(cx - 1, cy - 4, 0xFF5FAE4A); v.dot(cx + 1, cy - 4, 0xFF4E9A32);
        v.dot(cx - 1, cy + 1, 0xFFF7D34D); v.dot(cx + 1, cy, 0xFFF7D34D);
    }

    private static Bitmap makeStrawberry() {
        Cv v = new Cv(32, 32);
        int out = 0xFF1E4A20;
        v.ellipse(16, 16.5, 12.4, 9.4, out);
        v.ellipse(16, 16.5, 11.4, 8.4, 0xFF347C32);
        v.ellipse(10.8, 13.0, 6.0, 4.4, 0xFF4E9A32);
        v.ellipse(21.2, 13.2, 6.0, 4.4, 0xFF4E9A32);
        v.ellipse(8.6, 11.6, 3.0, 2.0, 0xFF6CC24E);
        v.ellipse(19.6, 11.8, 3.0, 2.0, 0xFF6CC24E);
        v.ellipse(16, 20.0, 7.0, 4.0, 0xFF2C6A28);
        // 小花
        blossom(v, 12, 8); blossom(v, 20, 8);
        // 草莓
        berry(v, 8, 21); berry(v, 15, 23); berry(v, 22, 21); berry(v, 19, 16);
        return v.bmp();
    }

    private static Bitmap makePumpkin() {
        Cv v = new Cv(32, 32);
        int out = 0xFF5E2A08;
        // 藤叶
        v.ellipse(6.5, 13.0, 4.6, 3.2, out);
        v.ellipse(6.5, 12.8, 3.8, 2.4, 0xFF4E9A32);
        v.dot(5, 12, 0xFF7BCB61);
        v.line(8, 18, 11, 14, 0xFF3D8B34);
        // 南瓜主体
        v.ellipse(16.5, 20.0, 12.4, 9.4, out);
        v.ellipse(16.5, 19.7, 11.6, 8.6, 0xFFB5560E);
        v.ellipse(16.0, 19.5, 10.8, 8.0, 0xFFF0872B);
        // 南瓜瓣（竖向深沟 + 高光）
        int gap = 0xFFD96A17, hiC = 0xFFFFAE5A;
        for (int k = -1; k <= 1; k++) {
            int bx = 16 + k * 6;
            for (int y = 13; y <= 27; y++) {
                double dy = (y + 0.5 - 19.7) / 8.6;
                if (Math.abs(dy) >= 1) continue;
                double half = 11.6 * Math.sqrt(1 - dy * dy);
                double xx = bx - 16.5;
                if (Math.abs(xx) < half - 1.5) {
                    int py = (int) Math.round(19.7 + dy * 8.0);
                    v.dot(bx, py, gap);
                    if (y < 18) v.dot(bx - 2, py, hiC);
                }
            }
        }
        v.ellipse(11.0, 15.6, 2.6, 2.0, 0xFFFFC27A);
        v.ellipse(12.6, 14.8, 1.2, 0.9, 0xFFFFE2B8);
        // 蒂
        v.rect(15, 8, 18, 11, out);
        v.rect(16, 8, 17, 11, 0xFF4E7A2C);
        v.rect(17, 8, 18, 11, 0xFF3D6222);
        v.dot(16, 7, 0xFF6FA53E);
        // 卷须
        v.line(19, 12, 22, 10, 0xFF3D8B34); v.line(22, 10, 24, 11, 0xFF4E9A32);
        v.dot(24, 12, 0xFF6CC24E);
        return v.bmp();
    }

    // ======================= 角色（32×32） =======================

    private static int shoelace(int c) { return c; }

    private static Bitmap makeRole(boolean girl, int dir, int frame) {
        Cv v = new Cv(32, 32);
        int bob = frame == 1 ? 0 : (frame == 2 ? 0 : 0);
        if (girl) drawGirlFrontBack(v, dir, frame); else drawPlayerFrontBack(v, dir, frame);
        v.outline(OUT);
        return v.bmp();
    }

    private static Cv makeRoleLeft(boolean girl, int frame) {
        Cv v = new Cv(32, 32);
        if (girl) drawGirlLeft(v, frame); else drawPlayerLeft(v, frame);
        return v;
    }

    // ---------- 用户（草帽农夫）正/背面 ----------
    private static void drawPlayerFrontBack(Cv v, int dir, int frame) {
        boolean back = dir == DIR_UP;
        int skin = 0xFFF6CBA0, skinD = 0xFFDBA478, skinL = 0xFFFFE0BC;
        int hair = 0xFF6B4423, hairD = 0xFF4E2F16, hairL = 0xFF8A5C34;
        int shirt = 0xFFC9503F, shirtD = 0xFFA03A2E, shirtL = 0xFFDD6A56;
        int denim = 0xFF3E6CB0, denimD = 0xFF2F5288, denimL = 0xFF5585C8;
        int boot = 0xFF6B4326, bootD = 0xFF4A2C15, bootL = 0xFF8A5C34;
        int hat = 0xFFE8C36A, hatD = 0xFFC49A48, hatL = 0xFFF7DB8E, band = 0xFFB0563C;

        int la, ra; // 腿脚：0 站立，1 迈左脚（左腿前伸），2 迈右脚
        // 手臂摆动（front/back 视图里手臂上下 1px 摆动）
        int armYB = frame == 1 ? 1 : (frame == 2 ? -1 : 0);
        int legLiftL = frame == 1 ? 1 : 0;
        int legLiftR = frame == 2 ? 1 : 0;
        int bodyBob = (frame == 1 || frame == 2) ? 1 : 0; // 迈步时整体上移 1px（在腿长里补偿）

        // ---- 靴子 ----
        int by = 28 - bodyBob;
        // 左脚
        v.rect(10, by - legLiftL, 14, by + 2 - legLiftL, boot);
        v.rect(10, by + 2 - legLiftL, 14, by + 2 - legLiftL, bootD);
        v.rect(11, by - legLiftL, 12, by - legLiftL, bootL);
        // 右脚
        v.rect(17, by - legLiftR, 21, by + 2 - legLiftR, boot);
        v.rect(17, by + 2 - legLiftR, 21, by + 2 - legLiftR, bootD);
        v.rect(18, by - legLiftR, 19, by - legLiftR, bootL);

        // ---- 裤子 ----
        int py = 23 - bodyBob;
        v.rect(11, py, 20, py + 5, denim);
        v.rect(11, py, 11, py + 5, denimD);
        v.rect(20, py, 20, py + 5, denimD);
        v.rect(15, py + 3, 16, py + 5, denimD); // 裤缝
        v.rect(12, py + 1, 13, py + 2, denimL);

        // ---- 背带裤胸挡 ----
        int ty = 16 - bodyBob; // 上身起点
        v.rect(10, ty, 21, ty + 7, shirt);
        v.rect(10, ty, 10, ty + 7, shirtD);
        v.rect(21, ty, 21, ty + 7, shirtD);
        v.rect(12, ty + 1, 14, ty + 2, shirtL);
        // 手臂
        v.rect(7, ty + 1 + armYB, 9, ty + 6 + armYB, shirt);
        v.rect(7, ty + 1 + armYB, 7, ty + 6 + armYB, shirtD);
        v.rect(7, ty + 7 + armYB, 9, ty + 8 + armYB, skin);      // 左手
        v.rect(22, ty + 1 - armYB, 24, ty + 6 - armYB, shirt);
        v.rect(24, ty + 1 - armYB, 24, ty + 6 - armYB, shirtD);
        v.rect(22, ty + 7 - armYB, 24, ty + 8 - armYB, skin);    // 右手
        v.dot(7, ty + 8 + armYB, skinD); v.dot(24, ty + 8 - armYB, skinD);

        if (back) {
            // 背面：背带交叉
            v.rect(12, ty + 1, 13, ty + 3, denim); v.rect(18, ty + 1, 19, ty + 3, denim);
            v.line(12, ty + 1, 19, ty + 5, denim); v.line(19, ty + 1, 12, ty + 5, denim);
            v.rect(11, ty + 5, 20, ty + 7, denim);
            v.rect(11, ty + 5, 20, ty + 5, denimL);
            // 裤后袋
            v.rect(12, py + 1, 14, py + 3, denimD); v.rect(17, py + 1, 19, py + 3, denimD);
        } else {
            // 正面胸挡
            v.rect(12, ty + 3, 19, ty + 7, denim);
            v.rect(12, ty + 3, 19, ty + 3, denimL);
            v.rect(12, ty + 1, 13, ty + 3, denim); v.rect(18, ty + 1, 19, ty + 3, denim);
            v.dot(12, ty + 4, 0xFFF4C84A); v.dot(19, ty +4, 0xFFF4C84A);
            v.rect(14, ty + 5, 17, ty + 6, denimD); // 口袋
            // 领口
            v.rect(14, ty, 17, ty, skin);
            v.dot(13, ty, 0xFFFFF2E2); v.dot(18, ty, 0xFFFFF2E2);
        }

        // ---- 头 ----
        int hy = 6 - bodyBob;
        // 脸
        v.rect(10, hy, 21, hy + 8, skin);
        v.rect(10, hy, 21, hy, skinL);
        v.rect(21, hy + 1, 21, hy + 8, skinD);
        v.dot(9, hy + 3, skin); v.dot(9, hy + 4, skin);
        v.dot(22, hy + 3, skin); v.dot(22, hy + 4, skin);
        // 头发
        v.rect(10, hy - 1, 21, hy + 1, hair);
        v.dot(11, hy, hairL); v.dot(12, hy, hairL); v.dot(13, hy, hairL);
        v.dot(11, hy + 1, hair); v.dot(13, hy + 1, hair); v.dot(15, hy + 1, hair);
        v.dot(17, hy + 1, hair); v.dot(19, hy + 1, hair); v.dot(20, hy + 1, hair);
        // 鬓角
        v.rect(9, hy + 1, 9, hy + 4, hair);
        v.rect(22, hy + 1, 22, hy + 4, hairD);
        if (!back) {
            // 眼睛（2px 高）
            v.rect(13, hy + 4, 13, hy + 5, 0xFF33241A);
            v.rect(18, hy + 4, 18, hy + 5, 0xFF33241A);
            v.dot(13, hy + 4, 0xFF5A3E2A); v.dot(18, hy + 4, 0xFF5A3E2A);
            // 腮红 + 嘴
            v.dot(11, hy + 6, 0xFFEE9F8C); v.dot(20, hy + 6, 0xFFEE9F8C);
            v.rect(15, hy + 7, 16, hy + 7, 0xFFA35C4A);
        } else {
            // 后脑勺头发纹理
            v.rect(10, hy + 2, 21, hy + 8, hair);
            v.rect(10, hy + 2, 10, hy + 8, hairD);
            v.rect(21, hy + 2, 21, hy + 8, hairD);
            v.line(12, hy + 3, 12, hy + 7, hairL);
            v.line(16, hy + 3, 16, hy + 7, hairD);
            v.line(19, hy + 3, 19, hy + 7, hairL);
            v.dot(22, hy + 5, skinD); v.dot(9, hy + 5, skinD);
        }

        // ---- 草帽 ----
        int y0 = hy - 6;
        // 帽顶
        v.rect(11, y0, 20, y0 + 3, hat);
        v.rect(12, y0, 15, y0, hatL);
        v.rect(19, y0 + 1, 20, y0 + 3, hatD);
        v.dot(13, y0, 0xFFFFE9AE);
        // 帽带
        v.rect(11, y0 + 3, 20, y0 + 4, band);
        v.dot(12, y0 + 3, 0xFFD87A5C);
        // 帽檐
        v.rect(5, y0 + 4, 10, y0 + 6, hat);
        v.rect(21, y0 + 4, 26, y0 + 6, hat);
        v.rect(5, y0 + 5, 26, y0 + 6, hatD);
        v.rect(5, y0 + 4, 7, y0 + 4, hat);
        v.rect(24, y0 + 4, 26, y0 + 4, hatD);
        v.dot(6, y0 + 4, hatL);
        v.rect(11, y0 + 4, 20, y0 + 4, hatD);
    }

    // ---------- 用户（草帽农夫）左侧面 ----------
    private static void drawPlayerLeft(Cv v, int frame) {
        int skin = 0xFFF6CBA0, skinD = 0xFFDBA478, skinL = 0xFFFFE0BC;
        int hair = 0xFF6B4423, hairD = 0xFF4E2F16, hairL = 0xFF8A5C34;
        int shirt = 0xFFC9503F, shirtD = 0xFFA03A2E, shirtL = 0xFFDD6A56;
        int denim = 0xFF3E6CB0, denimD = 0xFF2F5288, denimL = 0xFF5585C8;
        int boot = 0xFF6B4326, bootD = 0xFF4A2C15, bootL = 0xFF8A5C34;
        int hat = 0xFFE8C36A, hatD = 0xFFC49A48, hatL = 0xFFF7DB8E, band = 0xFFB0563C;

        int bodyBob = (frame == 1 || frame == 2) ? 1 : 0;
        int hy = 6 - bodyBob;
        int ty = 16 - bodyBob;
        int py = 23 - bodyBob;

        // 腿：frame 1 前腿（左）向前伸、后腿向后；frame 2 相反
        int lx1, lx2, lyOff;
        if (frame == 0) {
            // 双脚并拢
            v.rect(11, py, 15, 28, denim); v.rect(11, 24, 12, 27, denimL);
            v.rect(16, py, 20, 28, denim); v.rect(19, 24, 20, 27, denimD);
            v.rect(9, 28, 14, 30, boot); v.rect(9, 30, 14, 30, bootD); v.rect(10, 28, 11, 28, bootL);
            v.rect(17, 28, 22, 30, boot); v.rect(17, 30, 22, 30, bootD); v.rect(18, 28, 19, 28, bootL);
        } else if (frame == 1) {
            // 前腿向左跨
            v.rect(8, py + 1, 14, 27, denim); v.rect(8, py + 1, 9, 27, denimL);
            v.rect(15, py + 1, 19, 28, denimD);
            v.rect(6, 28, 12, 30, boot); v.rect(6, 30, 12, 30, bootD); v.rect(7, 28, 8, 28, bootL);
            v.rect(16, 28, 20, 30, boot); v.rect(16, 30, 20, 30, bootD); v.rect(17, 28, 18, 28, bootL);
        } else {
            // 后腿向左跨（身体略微前倾）
            v.rect(13, py + 1, 18, 27, denim); v.rect(13, py + 1, 14, 27, denimL);
            v.rect(9, py + 1, 13, 28, denimD);
            v.rect(12, 28, 17, 30, boot); v.rect(12, 30, 17, 30, bootD); v.rect(13, 28, 14, 28, bootL);
            v.rect(7, 28, 12, 30, boot); v.rect(7, 30, 12, 30, bootD); v.rect(8, 28, 9, 28, bootL);
        }

        // 躯干（左侧）
        v.rect(12, ty, 20, ty + 7, shirt);
        v.rect(19, ty, 20, ty + 7, shirtD);
        v.rect(13, ty + 1, 15, ty + 2, shirtL);
        // 背带裤侧面
        v.rect(13, ty + 4, 20, ty + 7, denim);
        v.rect(13, ty + 4, 20, ty + 4, denimL);
        v.rect(14, ty + 1, 15, ty + 4, denim);
        v.dot(14, ty + 4, 0xFFF4C84A);
        // 手臂摆动（前臂）
        int ay = ty + 2 + (frame == 1 ? -1 : (frame == 2 ? 1 : 0));
        v.rect(13, ay, 16, ay + 5, shirt);
        v.rect(13, ay, 13, ay + 5, shirtD);
        v.rect(13, ay + 6, 15, ay + 7, skin);
        v.dot(13, ay + 7, skinD);

        // 头（侧面朝左）
        v.rect(10, hy, 20, hy + 8, skin);
        v.rect(10, hy, 20, hy, skinL);
        // 鼻子
        v.dot(9, hy + 4, skin); v.dot(9, hy + 5, skinD);
        // 眼睛
        v.rect(12, hy + 4, 12, hy + 5, 0xFF33241A);
        v.dot(12, hy + 4, 0xFF5A3E2A);
        // 腮红/嘴
        v.dot(11, hy + 6, 0xFFEE9F8C);
        v.dot(10, hy + 7, 0xFFA35C4A);
        // 耳朵
        v.dot(16, hy + 4, skinD); v.dot(16, hy + 5, skinD);
        // 头发（后脑勺 + 鬓角）
        v.rect(15, hy - 1, 21, hy + 7, hair);
        v.rect(20, hy - 1, 21, hy + 7, hairD);
        v.rect(14, hy, 17, hy + 1, hair);
        v.line(17, hy + 2, 17, hy + 6, hairL);
        v.rect(21, hy + 2, 21, hy + 6, hairD);

        // 草帽（侧视）
        int y0 = hy - 6;
        v.rect(12, y0, 20, y0 + 3, hat);
        v.rect(13, y0, 15, y0, hatL);
        v.rect(19, y0 + 1, 20, y0 + 3, hatD);
        v.rect(12, y0 + 3, 20, y0 + 4, band);
        // 帽檐前后伸
        v.rect(4, y0 + 4, 11, y0 + 6, hat);
        v.rect(21, y0 + 4, 25, y0 + 6, hat);
        v.rect(4, y0 + 5, 25, y0 + 6, hatD);
        v.rect(12, y0 + 4, 20, y0 + 4, hatD);
        v.dot(5, y0 + 4, hatL);
    }

    // ---------- 她（棕发粉裙女孩）正/背面 ----------
    private static void drawGirlFrontBack(Cv v, int dir, int frame) {
        boolean back = dir == DIR_UP;
        int skin = 0xFFFBD5B0, skinD = 0xFFE0AE86, skinL = 0xFFFFE6CC;
        int hair = 0xFF6E4028, hairD = 0xFF522D1A, hairL = 0xFF965F3E;
        int dress = 0xFFF58FAE, dressD = 0xFFD96C8C, dressL = 0xFFFFB3CA;
        int white = 0xFFFFF6F2, whiteD = 0xFFE6D5CF;
        int shoe = 0xFF8B5A34, shoeD = 0xFF5E3A1E;
        int bow = 0xFFFF6F9C, bowD = 0xFFD44E7A;

        int armYB = frame == 1 ? 1 : (frame == 2 ? -1 : 0);
        int legLiftL = frame == 1 ? 1 : 0;
        int legLiftR = frame == 2 ? 1 : 0;
        int bodyBob = (frame == 1 || frame == 2) ? 1 : 0;

        // ---- 鞋 + 白袜腿 ----
        int by = 28 - bodyBob;
        // 左腿
        v.rect(11, by - 2 - legLiftL, 14, by + 1 - legLiftL, white);
        v.rect(11, by - legLiftL, 14, by + 2 - legLiftL, shoe);
        v.rect(11, by + 2 - legLiftL, 14, by + 2 - legLiftL, shoeD);
        // 右腿
        v.rect(17, by - 2 - legLiftR, 20, by + 1 - legLiftR, white);
        v.rect(17, by - legLiftR, 20, by + 2 - legLiftR, shoe);
        v.rect(17, by + 2 - legLiftR, 20, by + 2 - legLiftR, shoeD);

        // ---- 裙摆（梯形 + 白花边） ----
        int sy = 20 - bodyBob;
        for (int i = 0; i <= 7; i++) {
            int half = 5 + i / 2;          // 5..8
            int col = i >= 6 ? white : dress;
            if (i == 5) col = dressD;
            v.rect(16 - half, sy + i, 15 + half, sy + i, col);
        }
        // 裙摆褶皱阴影
        v.line(12, sy + 2, 10, sy + 6, dressD);
        v.line(19, sy + 2, 21, sy + 6, dressD);
        v.rect(16, sy + 1, 16, sy + 5, dressD);
        // 裙摆白边上的小孔点
        for (int x = 9; x <= 23; x += 3) v.dot(x, sy + 7, 0xFFF7C7D4);

        // ---- 上身（连衣裙 + 白围裙/白领） ----
        int ty = 16 - bodyBob;
        // 泡泡袖
        v.ellipse(8.6, ty + 2.0 + armYB, 2.6, 2.2, dress);
        v.ellipse(23.4, ty + 2.0 - armYB, 2.6, 2.2, dress);
        v.dot(8, ty + 2 + armYB, dressL); v.dot(23, ty + 2 - armYB, dressL);
        // 手臂
        v.rect(7, ty + 4 + armYB, 9, ty + 7 + armYB, skin);
        v.rect(22, ty + 4 - armYB, 24, ty + 7 - armYB, skin);
        v.dot(7, ty + 7 + armYB, skinD); v.dot(24, ty + 7 - armYB, skinD);
        // 身躯
        v.rect(11, ty + 1, 20, ty + 4, dress);
        v.rect(11, ty + 1, 11, ty + 4, dressD);
        v.rect(20, ty + 1, 20, ty + 4, dressD);
        // 白领
        v.rect(13, ty, 18, ty, white);
        v.dot(12, ty + 1, white); v.dot(19, ty + 1, white);
        v.dot(13, ty + 1, white); v.dot(18, ty + 1, white);

        if (back) {
            // 背后围裙带蝴蝶结
            v.rect(11, ty + 3, 20, ty + 4, white);
            v.rect(13, ty + 2, 14, ty + 4, white);
            v.rect(17, ty + 2, 18, ty + 4, white);
            v.ellipse(12.5, ty + 3.5, 2.2, 1.6, white); v.ellipse(19.5, ty + 3.5, 2.2, 1.6, white);
            v.dot(16, ty + 3, whiteD); v.dot(15, ty + 4, white); v.dot(16, ty + 5, white);
        } else {
            // 前围裙
            v.rect(13, ty + 2, 18, ty + 4, white);
            v.rect(13, ty + 5, 18, sy + 5, white);
            v.rect(18, ty + 5, 18, sy + 5, whiteD);
            // 围裙小口袋
            v.rect(14, ty + 6, 17, ty + 7, whiteD);
            v.line(14, ty + 6, 17, ty + 6, 0xFFE8D0CA);
        }

        // ---- 脸 ----
        int hy = 5 - bodyBob;
        v.rect(10, hy, 21, hy + 9, skin);
        v.rect(10, hy, 21, hy, skinL);
        v.rect(21, hy + 1, 21, hy + 9, skinD);
        v.dot(9, hy + 4, skin); v.dot(9, hy + 5, skin);
        v.dot(22, hy + 4, skin); v.dot(22, hy + 5, skin);
        if (!back) {
            // 刘海
            v.rect(10, hy, 21, hy + 1, hair);
            v.dot(10, hy + 2, hair); v.dot(11, hy + 2, hair); v.dot(14, hy + 2, hair);
            v.dot(16, hy + 2, hairD); v.dot(17, hy + 2, hair);
            v.dot(20, hy + 2, hair); v.dot(21, hy + 2, hair);
            v.dot(12, hy, hairL); v.dot(13, hy, hairL); v.dot(18, hy, hairL);
            // 大眼睛（2×3，带高光）
            v.rect(13, hy + 4, 14, hy + 6, 0xFF3A2619);
            v.rect(17, hy + 4, 18, hy + 6, 0xFF3A2619);
            v.dot(13, hy + 4, 0xFFFFFFFF); v.dot(17, hy + 4, 0xFFFFFFFF);
            v.dot(14, hy + 6, 0xFF6E4630); v.dot(18, hy + 6, 0xFF6E4630);
            // 睫毛
            v.dot(13, hy + 3, 0xFF3A2619); v.dot(14, hy + 3, 0xFF3A2619);
            v.dot(17, hy + 3, 0xFF3A2619); v.dot(18, hy + 3, 0xFF3A2619);
            // 腮红 + 小嘴
            v.dot(11, hy + 7, 0xFFF7A3A6); v.dot(12, hy + 7, 0xFFF7A3A6);
            v.dot(19, hy + 7, 0xFFF7A3A6); v.dot(20, hy + 7, 0xFFF7A3A6);
            v.dot(15, hy + 8, 0xFFC9686E); v.dot(16, hy + 8, 0xFFC9686E);
        } else {
            // 背面头发
            v.rect(10, hy, 21, hy + 9, hair);
            v.rect(10, hy, 10, hy + 9, hairD);
            v.rect(21, hy, 21, hy + 9, hairD);
            v.rect(11, hy, 15, hy, hairL);
            v.line(13, hy + 2, 13, hy + 8, hairL);
            v.line(17, hy + 2, 17, hy + 8, hairD);
            v.line(19, hy + 2, 19, hy + 8, hairL);
        }

        // ---- 长发（两鬓垂到裙摆） ----
        // 左侧发
        v.rect(7, hy + 2, 10, hy + 11, hair);
        v.rect(7, hy + 2, 7, hy + 11, hairD);
        v.rect(9, hy + 4, 9, hy + 9, hairL);
        // 发尾卷
        v.dot(7, hy + 12, hairD); v.dot(8, hy + 12, hair); v.dot(9, hy + 12, hair);
        // 右侧发
        v.rect(21, hy + 2, 24, hy + 11, hair);
        v.rect(24, hy + 2, 24, hy + 11, hairD);
        v.rect(22, hy + 4, 22, hy + 9, hairL);
        v.dot(22, hy + 12, hair); v.dot(23, hy + 12, hair); v.dot(24, hy + 12, hairD);

        // ---- 头顶 + 蝴蝶结 ----
        v.ellipse(16, hy - 0.5, 7.2, 3.2, hair);
        v.rect(11, hy - 2, 20, hy - 1, hair);
        v.dot(13, hy - 2, hairL); v.dot(14, hy - 2, hairL); v.dot(15, hy - 1, hairL);
        // 右侧粉色蝴蝶结
        v.ellipse(22.5, hy - 1.5, 2.6, 2.0, bow);
        v.ellipse(25.8, hy - 1.5, 2.6, 2.0, bow);
        v.rect(23, hy - 2, 25, hy, bowD);
        v.dot(24, hy - 1, 0xFFFFE27A);
        v.dot(21, hy - 2, 0xFFFFB3CB);
    }

    // ---------- 她（女孩）左侧面 ----------
    private static void drawGirlLeft(Cv v, int frame) {
        int skin = 0xFFFBD5B0, skinD = 0xFFE0AE86, skinL = 0xFFFFE6CC;
        int hair = 0xFF6E4028, hairD = 0xFF522D1A, hairL = 0xFF965F3E;
        int dress = 0xFFF58FAE, dressD = 0xFFD96C8C, dressL = 0xFFFFB3CA;
        int white = 0xFFFFF6F2, whiteD = 0xFFE6D5CF;
        int shoe = 0xFF8B5A34, shoeD = 0xFF5E3A1E;
        int bow = 0xFFFF6F9C, bowD = 0xFFD44E7A;

        int bodyBob = (frame == 1 || frame == 2) ? 1 : 0;
        int hy = 5 - bodyBob;
        int ty = 16 - bodyBob;
        int sy = 20 - bodyBob;

        // 腿（侧面迈步）
        if (frame == 0) {
            v.rect(12, sy + 7, 14, 27, white);
            v.rect(16, sy + 7, 18, 27, white);
            v.rect(10, 28, 15, 30, shoe); v.rect(10, 30, 15, 30, shoeD);
            v.rect(15, 28, 20, 30, shoe); v.rect(15, 30, 20, 30, shoeD);
        } else if (frame == 1) {
            v.rect(9, sy + 7, 12, 27, white);
            v.rect(16, sy + 7, 19, 27, white);
            v.rect(7, 28, 13, 30, shoe); v.rect(7, 30, 13, 30, shoeD);
            v.rect(16, 28, 21, 30, shoe); v.rect(16, 30, 21, 30, shoeD);
        } else {
            v.rect(13, sy + 7, 16, 27, white);
            v.rect(9, sy + 7, 12, 27, white);
            v.rect(11, 28, 17, 30, shoe); v.rect(11, 30, 17, 30, shoeD);
            v.rect(7, 28, 12, 30, shoe); v.rect(7, 30, 12, 30, shoeD);
        }

        // 裙摆（侧面，前后摆动）
        int swing = frame == 1 ? 1 : (frame == 2 ? -1 : 0);
        for (int i = 0; i <= 7; i++) {
            int half = 4 + i / 2;
            int col = i >= 6 ? white : (i == 5 ? dressD : dress);
            v.rect(16 - half - (i > 3 ? swing : 0), sy + i, 15 + half + (i > 3 ? swing : 0), sy + i, col);
        }
        v.line(13, sy + 2, 11, sy + 5, dressD);
        v.line(19, sy + 2, 20, sy + 6, dressD);
        // 白围裙侧面
        v.rect(10, sy + 1, 13, sy + 5, white);
        v.rect(13, sy + 1, 13, sy + 5, whiteD);

        // 上身
        v.ellipse(12.4, ty + 2.0, 2.6, 2.2, dress);   // 泡泡袖
        v.dot(12, ty + 2, dressL);
        v.rect(12, ty + 1, 20, ty + 4, dress);
        v.rect(19, ty + 1, 20, ty + 4, dressD);
        v.rect(14, ty, 18, ty, white); // 白领
        // 手臂
        int ay = ty + 4 + (frame == 1 ? 1 : (frame == 2 ? -1 : 0));
        v.rect(11, ay, 14, ay + 3, skin);
        v.dot(11, ay + 3, skinD);

        // 头（侧面朝左）
        v.rect(11, hy, 20, hy + 9, skin);
        v.rect(11, hy, 20, hy, skinL);
        v.dot(10, hy + 5, skin); v.dot(10, hy + 6, skinD); // 小鼻子
        // 眼睛
        v.rect(12, hy + 4, 13, hy + 6, 0xFF3A2619);
        v.dot(12, hy + 4, 0xFFFFFFFF);
        v.dot(12, hy + 3, 0xFF3A2619); v.dot(13, hy + 3, 0xFF3A2619);
        v.dot(11, hy + 7, 0xFFF7A3A6); v.dot(12, hy + 7, 0xFFF7A3A6);
        v.dot(11, hy + 8, 0xFFC9686E);
        // 头发：刘海 + 后脑 + 披肩长发
        v.rect(12, hy, 20, hy + 1, hair);
        v.dot(12, hy + 2, hair); v.dot(15, hy + 2, hairL); v.dot(16, hy + 2, hair); v.dot(19, hy + 2, hair);
        v.rect(18, hy + 1, 24, hy + 11, hair);       // 后发
        v.rect(23, hy + 1, 24, hy + 11, hairD);
        v.rect(19, hy + 3, 19, hy + 8, hairL);
        v.rect(16, hy, 20, hy + 2, hair);
        v.dot(22, hy + 12, hair); v.dot(23, hy + 12, hairD); v.dot(20, hy + 12, hairD);
        // 蝴蝶结（后脑）
        v.ellipse(22.5, hy + 0.5, 2.6, 2.0, bow);
        v.ellipse(25.8, hy + 0.5, 2.6, 2.0, bow);
        v.rect(23, hy, 25, hy + 1, bowD);
        v.dot(24, hy + 1, 0xFFFFE27A);
    }

    // ======================= 鱼（5 种，32×22） =======================

    private static Bitmap makeFish(int type) {
        Cv v = new Cv(32, 22);
        int body, belly, fin, line, out = 0xFF2A241E;
        int[] patches = null;
        if (type == 0) { body = 0xFF9FB9C9; belly = 0xFFE8F0F4; fin = 0xFF6F8B9E; line = 0xFF7E99AB; }        // 鲫鱼
        else if (type == 1) { body = 0xFFE09A4E; belly = 0xFFF8D8A8; fin = 0xFFB56C2A; line = 0xFFC57E36; }   // 鲤鱼
        else if (type == 2) { body = 0xFF6FA55A; belly = 0xFFD3E6B8; fin = 0xFF3F7A3C; line = 0xFF3F6E36; }    // 鲈鱼
        else if (type == 3) { body = 0xFFE58A9C; belly = 0xFFFBD9DE; fin = 0xFFC26076; line = 0xFFF2B7C8; }    // 虹鳟
        else { body = 0xFFF6F1E8; belly = 0xFFFFFFFF; fin = 0xFFE0D8CC; line = 0xFFD6CCBE; }                  // 锦鲤
        // 尾鳍
        v.ellipse(27.0, 11.0, 3.8, 5.6, out);
        v.ellipse(26.6, 11.0, 2.8, 4.6, fin);
        v.dot(27, 11, 0); v.dot(28, 11, 0); v.dot(29, 11, 0);
        // 背鳍 + 腹鳍
        v.ellipse(14.5, 5.4, 4.8, 2.4, out);
        v.ellipse(14.5, 5.8, 3.8, 1.6, fin);
        v.ellipse(14.0, 17.0, 3.6, 2.0, out);
        v.ellipse(14.0, 16.6, 2.8, 1.4, fin);
        // 身体
        v.ellipse(14.5, 11.0, 11.2, 6.8, out);
        v.ellipse(14.5, 11.0, 10.2, 5.8, body);
        // 腹部
        v.ellipse(13.5, 13.6, 7.6, 2.6, belly);
        // 侧线
        v.line(8, 11, 22, 11, line);
        if (type == 2) {
            for (int x = 10; x <= 20; x += 4) v.line(x, 7, x - 1, 15, 0xFF3F6E36);
        }
        if (type == 3) {
            v.line(7, 10, 22, 10, 0xFFE05A78);
            v.line(8, 9, 21, 9, 0xFFFFD0DC);
        }
        if (type == 4) {
            // 锦鲤红斑
            v.ellipse(10.0, 8.5, 2.8, 2.0, 0xFFE2483C);
            v.ellipse(16.5, 12.5, 3.0, 2.2, 0xFFE2483C);
            v.ellipse(20.5, 8.0, 2.0, 1.6, 0xFFE2483C);
            v.dot(12, 9, 0xFFFF8070); v.dot(17, 12, 0xFFFF8070);
        } else {
            v.ellipse(10.5, 8.2, 3.4, 1.6, 0x99FFFFFF);
        }
        // 鳞片
        for (int i = 0; i < 5; i++) {
            int sx = 11 + i * 2;
            v.dot(sx, 9 + (i % 2), out);
        }
        // 眼睛
        v.ellipse(7.6, 9.4, 2.0, 2.0, 0xFFFFFFFF);
        v.ellipse(7.2, 9.4, 1.2, 1.2, 0xFF241A12);
        v.dot(7, 9, 0xFFFFFFFF);
        // 嘴
        v.line(3, 11, 5, 12, out);
        return v.bmp();
    }

    /** 6 个品级的通用鱼图标：白=普通、绿=良好、蓝=优秀、紫=史诗、金=传说、红=神话。 */
    private static Bitmap makeFishTier(int tier) {
        Cv v = new Cv(32, 22);
        int out = 0xFF2A241E;
        int body, belly, fin, line;
        if (tier == 0) { body = 0xFFE8ECEF; belly = 0xFFFFFFFF; fin = 0xFFB9C4CC; line = 0xFFC9D2D8; }
        else if (tier == 1) { body = 0xFF6FBF6A; belly = 0xFFD8F0C8; fin = 0xFF3F8A48; line = 0xFF4E9A52; }
        else if (tier == 2) { body = 0xFF5D9BE6; belly = 0xFFCFE4FA; fin = 0xFF376FB8; line = 0xFF447FC4; }
        else if (tier == 3) { body = 0xFFA36AD8; belly = 0xFFE7D3F5; fin = 0xFF7544A8; line = 0xFF8656B8; }
        else if (tier == 4) { body = 0xFFF2C037; belly = 0xFFFFEBA8; fin = 0xFFC08E1E; line = 0xFFD9A62B; }
        else { body = 0xFFE8453C; belly = 0xFFFFC2B8; fin = 0xFFA82824; line = 0xFFC4342E; }
        // 尾鳍
        v.ellipse(27.0, 11.0, 3.8, 5.6, out);
        v.ellipse(26.6, 11.0, 2.8, 4.6, fin);
        v.dot(27, 11, 0); v.dot(28, 11, 0); v.dot(29, 11, 0);
        // 背鳍 + 腹鳍
        v.ellipse(14.5, 5.4, 4.8, 2.4, out);
        v.ellipse(14.5, 5.8, 3.8, 1.6, fin);
        v.ellipse(14.0, 17.0, 3.6, 2.0, out);
        v.ellipse(14.0, 16.6, 2.8, 1.4, fin);
        // 身体
        v.ellipse(14.5, 11.0, 11.2, 6.8, out);
        v.ellipse(14.5, 11.0, 10.2, 5.8, body);
        // 腹部
        v.ellipse(13.5, 13.6, 7.6, 2.6, belly);
        // 侧线
        v.line(8, 11, 22, 11, line);
        v.ellipse(10.5, 8.2, 3.4, 1.6, 0x55FFFFFF);
        // 鳞片
        for (int i = 0; i < 5; i++) v.dot(11 + i * 2, 9 + (i % 2), out);
        // 眼睛
        v.ellipse(7.6, 9.4, 2.0, 2.0, 0xFFFFFFFF);
        v.ellipse(7.2, 9.4, 1.2, 1.2, 0xFF241A12);
        v.dot(7, 9, 0xFFFFFFFF);
        // 嘴
        v.line(3, 11, 5, 12, out);
        // 传说/神话加一点小皇冠状背鳍高光
        if (tier >= 4) {
            v.dot(13, 4, 0xFFFFF6C8); v.dot(15, 3, 0xFFFFF6C8); v.dot(17, 4, 0xFFFFF6C8);
        }
        return v.bmp();
    }

    // ======================= UI 图标 32×32 =======================

    private static Cv icon() { return new Cv(32, 32); }

    private static Bitmap makeIcoBook() {
        Cv v = icon();
        int out = 0xFF2A1C14, cover = 0xFF3F82A8, coverD = 0xFF295D7C, page = 0xFFFBF1DC, line = 0xFFD9C7A8;
        v.rect(5, 4, 26, 28, out);
        v.rect(6, 5, 25, 27, cover);
        v.rect(6, 5, 9, 27, coverD);
        v.rect(4, 6, 7, 26, out);
        v.rect(5, 7, 6, 25, coverD);
        // 书页
        v.rect(11, 7, 24, 25, page);
        for (int y = 10; y <= 22; y += 4) v.rect(13, y, 22, y, line);
        // 封面小鱼
        v.ellipse(17, 17, 6.2, 3.8, out);
        v.ellipse(17, 17, 5.2, 2.8, 0xFF7FC0E0);
        v.rect(22, 14, 24, 20, out); v.rect(22, 15, 23, 19, 0xFF4A90B8);
        v.dot(14, 16, 0xFFFFFFFF); v.dot(14, 16, 0xFF1A2E3A);
        return v.bmp();
    }

    private static Bitmap makeIcoNet() {
        Cv v = icon();
        int out = 0xFF2E1C10, wood = 0xFF9A6A42, woodL = 0xFFC8925C, net = 0xFFF2E8D0, mesh = 0xFF8A9AA6;
        // 手柄
        for (int i = 0; i < 15; i++) v.rect(4 + i, 27 - i, 7 + i, 29 - i, out);
        for (int i = 0; i < 15; i++) v.rect(5 + i, 27 - i, 6 + i, 28 - i, i % 5 == 0 ? woodL : wood);
        // 网圈
        v.ellipse(20, 11, 10.5, 9.5, out);
        v.ellipse(20, 11, 8.6, 7.6, net);
        v.ellipse(20, 11, 6.6, 5.6, 0xFFDDEEF2);
        for (int i = -6; i <= 6; i += 3) {
            v.line(20 + i, 5, 20 + i - 2, 17, mesh);
            v.line(13, 11 + i, 27, 11 + i, mesh);
        }
        v.ellipse(20, 11, 8.6, 7.6, 0);
        v.ellipse(20, 11, 10.0, 9.0, out);
        v.ellipse(20, 11, 8.4, 7.4, 0);
        v.ellipse(20, 11, 7.0, 6.0, net);
        for (int i = -5; i <= 5; i += 3) {
            v.line(20 + i, 6, 20 + i - 2, 16, mesh);
            v.line(14, 11 + i, 26, 11 + i, mesh);
        }
        return v.bmp();
    }

    private static Bitmap makeIcoFinder() {
        Cv v = icon();
        int out = 0xFF1E2A32, body = 0xFF3C5A6E, screen = 0xFF9FE0E8, dark = 0xFF16303C;
        v.rect(4, 6, 27, 25, out);
        v.rect(6, 8, 25, 23, body);
        v.rect(8, 10, 23, 20, dark);
        v.rect(9, 11, 22, 19, screen);
        // 屏幕上的鱼影与声呐弧线
        v.ellipse(14, 15, 3.6, 2.2, 0xFF1E5A68);
        v.rect(17, 13, 19, 17, 0xFF1E5A68);
        for (int i = 0; i < 3; i++) v.line(20 + i * 2, 17, 15, 18 + i, 0xFF2E7A88);
        v.rect(10, 22, 21, 22, 0xFF6E9AA8);
        // 天线/按钮
        v.rect(22, 4, 24, 8, out);
        v.dot(23, 4, 0xFFE85548);
        return v.bmp();
    }

    private static Bitmap makeIcoCooler() {
        Cv v = icon();
        int out = 0xFF1E2A32, box = 0xFF4A90B8, boxD = 0xFF2F6E92, lid = 0xFFE8F2F6, ice = 0xFF9AD4EE;
        v.rect(5, 11, 26, 26, out);
        v.rect(6, 12, 25, 25, box);
        v.rect(6, 20, 25, 22, boxD);
        v.rect(6, 12, 25, 16, lid);
        v.rect(7, 13, 24, 15, 0xFFF8FCFE);
        // 提手
        v.rect(11, 8, 20, 11, out);
        v.rect(12, 9, 19, 10, 0xFFF8FCFE);
        // 雪花
        v.rect(14, 18, 17, 21, 0xFFFFFFFF);
        v.rect(15, 17, 16, 22, 0xFFFFFFFF);
        v.rect(13, 19, 18, 20, 0xFFFFFFFF);
        v.dot(15, 19, box);
        // 侧面冰袋扣
        v.rect(8, 12, 10, 25, ice);
        return v.bmp();
    }

    private static Bitmap makeIcoCoin() {
        Cv v = icon();
        int out = 0xFF6E4A12, g1 = 0xFFF7C948, g2 = 0xFFD99E2B, g3 = 0xFFFFE58A;
        v.ellipse(16, 16, 12.5, 12.5, out);
        v.ellipse(16, 16, 11.0, 11.0, g2);
        v.ellipse(16, 15.4, 10.4, 10.4, g1);
        v.ellipse(12.5, 11.5, 3.4, 2.2, g3);
        v.frame(10, 10, 21, 21, g2);
        v.rect(15, 11, 16, 20, g2); v.rect(12, 14, 19, 15, g2); v.rect(13, 18, 18, 19, g2);
        return v.bmp();
    }

    private static Bitmap makeIcoHeart() {
        Cv v = icon();
        int out = 0xFF5E1E2A, r = 0xFFF0556E, d = 0xFFC93A55, l = 0xFFFF9AAC;
        // 心形
        v.ellipse(10.5, 11.5, 6.2, 5.8, out); v.ellipse(21.5, 11.5, 6.2, 5.8, out);
        v.ellipse(10.5, 11.5, 5.2, 4.8, r); v.ellipse(21.5, 11.5, 5.2, 4.8, r);
        v.line(6, 13, 16, 26, out); v.line(26, 13, 16, 26, out); v.line(5, 12, 16, 27, out); v.line(27, 12, 16, 27, out);
        for (int y = 8; y <= 26; y++) {
            for (int x = 6; x <= 26; x++) {
                // 填充内部
                double dx = (x + 0.5 - 16) / 10.6, dy = (y + 0.5 - 12.5) / 10.5;
                boolean inside = (x < 16) ? ((x + 0.5 - 10.5) * (x + 0.5 - 10.5) / 26 + (y + 0.5 - 11.5) * (y + 0.5 - 11.5) / 21 <= 1)
                        : ((x + 0.5 - 21.5) * (x + 0.5 - 21.5) / 26 + (y + 0.5 - 11.5) * (y + 0.5 - 11.5) / 21 <= 1);
                boolean tri = y > 13 && Math.abs(x + 0.5 - 16) <= (26.5 - (y + 0.5)) * 0.78;
                if (inside || tri) v.dot(x, y, r);
            }
        }
        v.dot(9, 9, l); v.dot(10, 8, l); v.dot(11, 8, l); v.dot(8, 10, l);
        v.dot(18, 20, d); v.dot(19, 19, d); v.dot(17, 21, d);
        return v.bmp();
    }

    private static Bitmap makeIcoBolt() {
        Cv v = icon();
        int out = 0xFF6E4A12, y1 = 0xFFFFD94A, y2 = 0xFFFFF09A, y3 = 0xFFE0A82B;
        int[] xs = {19, 22, 16, 20, 12, 16, 10, 15, 13, 23, 14, 19};
        int[] ys = {2, 14, 14, 20, 20, 30, 30, 12, 12, 4, 4, 2};
        // 多边形填充（逐行扫描）
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (inPoly(x, y, xs, ys, 12)) v.dot(x, y, y1);
            }
        }
        v.line(19, 4, 14, 12, y2); v.line(18, 5, 14, 11, y2);
        v.line(19, 21, 14, 28, y3); v.line(20, 21, 15, 28, y3);
        v.outline(out);
        v.outline(out);
        return v.bmp();
    }

    private static boolean inPoly(int x, int y, int[] xs, int[] ys, int n) {
        boolean inside = false;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            if (((ys[i] > y) != (ys[j] > y)) &&
                    (x < (xs[j] - xs[i]) * (y - ys[i]) / (double) (ys[j] - ys[i]) + xs[i])) inside = !inside;
        }
        return inside;
    }

    private static Bitmap makeIcoSun() {
        Cv v = icon();
        int out = 0xFF7A4E12, y1 = 0xFFF7C948, y2 = 0xFFFFE58A, y3 = 0xFFE0A82B;
        // 光芒
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int x0 = (int) Math.round(16 + Math.cos(a) * 9), y0 = (int) Math.round(16 + Math.sin(a) * 9);
            int x1 = (int) Math.round(16 + Math.cos(a) * 13.5), y1b = (int) Math.round(16 + Math.sin(a) * 13.5);
            v.line(x0, y0, x1, y1b, out); v.line(x0 + 1, y0, x1, y1b, y1); v.line(x0, y0 + 1, x1, y1b, y1);
        }
        v.ellipse(16, 16, 9.6, 9.6, out);
        v.ellipse(16, 16, 8.4, 8.4, y3);
        v.ellipse(16, 15.6, 7.8, 7.8, y1);
        v.ellipse(13.5, 13.0, 3.0, 2.4, y2);
        v.dot(14, 15, 0xFFB97A1E); v.dot(18, 15, 0xFFB97A1E);
        v.line(13, 19, 15, 20, 0xFFB97A1E); v.line(15, 20, 17, 20, 0xFFB97A1E); v.line(17, 20, 19, 19, 0xFFB97A1E);
        return v.bmp();
    }

    private static Bitmap makeIcoRain() {
        Cv v = icon();
        int out = 0xFF2A3A4E, c1 = 0xFFE8F0F6, c2 = 0xFFB9CADA, c3 = 0xFF8EA4BC, drop = 0xFF4FA3E8;
        v.ellipse(11, 13, 6.5, 5.2, out); v.ellipse(19, 11, 7.4, 6.2, out); v.ellipse(23, 15, 5.0, 4.4, out);
        v.rect(6, 13, 27, 17, out);
        v.ellipse(11, 13, 5.4, 4.2, c1); v.ellipse(19, 11, 6.3, 5.2, c1); v.ellipse(23, 15, 4.0, 3.4, c1);
        v.rect(7, 14, 26, 16, c1);
        v.rect(8, 17, 25, 17, c2);
        v.ellipse(11, 10.5, 2.4, 1.2, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            int dx = 9 + i * 6;
            v.line(dx, 21, dx - 2, 25, drop); v.line(dx, 21, dx - 1, 25, drop); v.dot(dx - 1, 26, drop);
            v.dot(dx - 2, 26, 0xFFB9E0FF);
        }
        return v.bmp();
    }

    private static Bitmap makeIcoBoots() {
        Cv v = icon();
        int out = 0xFF2E1C10, b = 0xFF8A5A34, d = 0xFF6B4326, l = 0xFFB07A4A, s = 0xFF4A2C15;
        // 靴筒
        v.rect(9, 4, 17, 18, out);
        v.rect(10, 5, 16, 18, b);
        v.rect(10, 5, 11, 18, l);
        v.rect(16, 5, 16, 18, d);
        v.rect(9, 10, 17, 11, s);
        // 靴脚
        v.rect(9, 18, 23, 26, out);
        v.rect(10, 19, 22, 25, b);
        v.rect(10, 19, 12, 25, l);
        v.rect(20, 20, 22, 24, d);
        v.rect(9, 26, 24, 28, out);
        v.rect(10, 26, 23, 27, s);
        v.dot(14, 22, 0xFFE8C36A); v.dot(18, 22, 0xFFE8C36A);
        return v.bmp();
    }

    private static Bitmap makeIcoHoe() {
        Cv v = icon();
        int out = 0xFF2E1C10, wood = 0xFF9A6A42, woodL = 0xFFC08A57, metal = 0xFFB9C2CC, metalD = 0xFF7E8A96, metalL = 0xFFE8EEF4;
        // 木柄（斜）
        for (int i = 0; i < 20; i++) {
            int x = 6 + i, y = 26 - i;
            v.rect(x - 1, y - 1, x + 2, y + 2, out);
        }
        for (int i = 0; i < 20; i++) {
            int x = 6 + i, y = 26 - i;
            v.rect(x, y, x + 1, y + 1, wood);
            v.dot(x, y, woodL);
        }
        // 锄头刃（右上）
        v.rect(22, 3, 29, 8, out);
        v.rect(23, 4, 28, 7, metal);
        v.rect(23, 4, 28, 4, metalL);
        v.rect(23, 6, 28, 7, metalD);
        v.rect(21, 7, 24, 12, out);
        v.rect(22, 8, 23, 11, metalD);
        return v.bmp();
    }

    private static Bitmap makeIcoCan() {
        Cv v = icon();
        int out = 0xFF163A5A, c1 = 0xFF5FB0E8, c2 = 0xFF3F8CC8, c3 = 0xFFA9DDF8;
        // 壶身
        v.rect(8, 12, 22, 26, out);
        v.rect(9, 13, 21, 25, c1);
        v.rect(9, 13, 21, 14, c3);
        v.rect(19, 15, 21, 25, c2);
        v.rect(11, 16, 12, 23, c3);
        // 提手
        v.rect(10, 6, 20, 11, out);
        v.rect(12, 8, 18, 10, 0);
        v.rect(10, 6, 20, 7, c2);
        v.rect(10, 6, 11, 11, c1);
        v.rect(19, 6, 20, 11, c2);
        // 壶嘴
        v.line(22, 17, 28, 10, out); v.line(22, 18, 28, 11, out);
        v.line(23, 17, 28, 11, c1); v.line(23, 18, 28, 12, c2);
        v.ellipse(28.5, 9.5, 2.2, 2.2, out);
        v.ellipse(28.5, 9.5, 1.4, 1.4, c1);
        // 水滴
        v.dot(29, 14, 0xFF8FD0F5); v.dot(28, 16, 0xFF8FD0F5); v.dot(30, 17, 0xFFB9E3FA);
        return v.bmp();
    }

    private static Bitmap makeIcoSeedBag() {
        Cv v = icon();
        int out = 0xFF3A2A1A, bag = 0xFFD9B27C, bagD = 0xFFB8894F, bagL = 0xFFF0D2A2;
        v.ellipse(16, 20, 9.5, 8.5, out);
        v.ellipse(16, 20, 8.4, 7.4, bag);
        v.ellipse(12.5, 17.5, 3.0, 2.6, bagL);
        v.ellipse(20, 23, 3.4, 3.0, bagD);
        // 袋口
        v.rect(11, 8, 21, 13, out);
        v.rect(12, 9, 20, 12, bagD);
        v.rect(10, 12, 22, 14, 0xFF8A5A34);
        v.rect(11, 12, 21, 13, 0xFFB57A45);
        // 袋口冒出的芽
        v.rect(15, 4, 16, 8, 0xFF4E9A32);
        v.ellipse(12.5, 4.0, 2.8, 1.6, 0xFF5AAD3E); v.dot(12, 3, 0xFF8FD760);
        v.ellipse(19.5, 4.5, 2.8, 1.6, 0xFF6CC24E); v.dot(19, 4, 0xFF9BE070);
        // 袋子上的嫩芽图案
        v.dot(14, 20, 0xFF4E8A3A); v.dot(15, 19, 0xFF6CC24E); v.dot(17, 19, 0xFF6CC24E); v.dot(18, 20, 0xFF4E8A3A);
        v.rect(15, 20, 17, 23, 0xFF4E8A3A);
        return v.bmp();
    }

    private static Bitmap makeIcoBackpack() {
        Cv v = icon();
        int out = 0xFF3A2417, body = 0xFFB86B32, bodyD = 0xFF8E4E22, bodyL = 0xFFD98A4A;
        int flap = 0xFFE0A05A, strap = 0xFF6B3A1A, buckle = 0xFFF7C948, pocket = 0xFFA35A28;
        // 顶部提手 / 肩带弧
        v.rect(10, 5, 22, 10, out);
        v.rect(11, 6, 21, 9, bodyD);
        v.rect(13, 4, 19, 8, out);
        v.rect(13, 5, 19, 7, 0x00000000);
        // 包身
        v.rect(5, 9, 27, 29, out);
        v.rect(6, 10, 26, 28, body);
        v.rect(6, 10, 8, 28, bodyL);
        v.rect(24, 10, 26, 28, bodyD);
        // 翻盖
        v.rect(6, 10, 26, 18, out);
        v.rect(7, 11, 25, 17, flap);
        v.rect(7, 11, 25, 12, 0xFFFFD08A);
        v.rect(7, 17, 25, 18, bodyD);
        // 两条扣带 + 金属扣
        v.rect(10, 14, 13, 24, strap);
        v.rect(19, 14, 22, 24, strap);
        v.rect(10, 18, 13, 21, buckle);
        v.rect(19, 18, 22, 21, buckle);
        v.dot(11, 19, 0xFFFFF2A8);
        v.dot(20, 19, 0xFFFFF2A8);
        // 前袋
        v.rect(9, 22, 23, 28, out);
        v.rect(10, 23, 22, 27, pocket);
        v.rect(10, 23, 22, 24, bodyL);
        // 描边收口
        v.outline(out);
        return v.bmp();
    }

    private static Bitmap makeIcoBasket() {
        Cv v = icon();
        int out = 0xFF3A2416, w1 = 0xFFC9925C, w2 = 0xFF9A6A3A, w3 = 0xFFE8C08A;
        // 提手
        v.ellipse(16, 13, 9.5, 9.5, out);
        v.ellipse(16, 13, 7.6, 7.6, 0);
        v.ellipse(16, 14, 8.6, 9.0, out);
        v.ellipse(16, 14.4, 6.8, 7.2, 0);
        // 篮身
        v.rect(5, 15, 27, 28, out);
        v.rect(6, 16, 26, 27, w1);
        for (int y = 18; y < 27; y += 3) v.rect(6, y, 26, y, w2);
        for (int x = 8; x < 26; x += 4) v.rect(x, 16, x, 27, w2);
        v.rect(6, 16, 26, 17, w3);
        // 篮里的菜
        v.ellipse(11, 14, 3.6, 3.2, out); v.ellipse(11, 14, 2.6, 2.2, 0xFFE85555); v.dot(10, 13, 0xFFFFB0A8);
        v.ellipse(20, 13, 3.6, 3.4, out); v.ellipse(20, 13, 2.6, 2.4, 0xFFE8803A); v.dot(21, 11, 0xFF5FAE4A);
        v.ellipse(15.5, 12, 3.0, 2.8, out); v.ellipse(15.5, 12, 2.0, 1.8, 0xFF8FD760);
        return v.bmp();
    }

    private static Bitmap makeIcoRod() {
        Cv v = icon();
        int out = 0xFF2E1C10, wood = 0xFF9A6A42, woodL = 0xFFC8925C, line = 0xFFE8F0F6, red = 0xFFE85548;
        for (int i = 0; i < 23; i++) {
            int x = 5 + i, y = 27 - i;
            v.rect(x - 1, y - 1, x + 2, y + 2, out);
        }
        for (int i = 0; i < 23; i++) {
            int x = 5 + i, y = 27 - i;
            int w = i < 4 ? 2 : 1;
            v.rect(x, y, x + w - 1, y + w - 1, i % 6 == 0 ? woodL : wood);
        }
        // 鱼线与浮标
        v.line(27, 5, 27, 20, out); v.line(26, 5, 26, 20, line);
        v.ellipse(26.5, 22, 1.8, 2.2, out); v.dot(26, 21, red); v.dot(27, 22, 0xFFFFFFFF); v.dot(26, 23, red);
        return v.bmp();
    }

    private static Bitmap makeIcoShop() {
        Cv v = icon();
        int out = 0xFF3A2416, wall = 0xFFF4E2BF, roof = 0xFFC95843, awn1 = 0xFFE4554E, awn2 = 0xFFFBF0DC, door = 0xFF9A5A30;
        v.rect(7, 13, 25, 27, out);
        v.rect(8, 14, 24, 26, wall);
        // 屋顶
        for (int y = 4; y <= 11; y++) { int half = 4 + (y - 4) * 6 / 7; v.rect(16 - half, y, 15 + half, y, roof); }
        v.rect(16, 4, 15, 4, roof);
        // 遮阳棚
        for (int y = 12; y <= 15; y++) {
            for (int x = 6; x <= 26; x++) v.dot(x, y, ((x - 6) / 4) % 2 == 0 ? awn1 : awn2);
        }
        v.rect(6, 16, 26, 16, out);
        v.rect(8, 18, 13, 22, 0xFFA8D8F0); v.rect(9, 19, 10, 19, 0xFFFFFFFF);
        v.rect(17, 18, 23, 26, door);
        v.dot(21, 22, 0xFFF2C14E);
        v.rect(7, 27, 25, 27, out);
        v.rect(6, 26, 26, 27, 0xFF8E877E);
        v.outline(out);
        return v.bmp();
    }

    private static Bitmap makeIcoMoon() {
        Cv v = icon();
        int out = 0xFF3A3A5E, c1 = 0xFFF7E27A, c2 = 0xFFFFF6BF, c3 = 0xFFD9BC4E;
        v.ellipse(15, 16, 11.5, 11.5, out);
        v.ellipse(15, 16, 10.2, 10.2, c1);
        v.ellipse(20.5, 12.5, 8.6, 8.6, 0);
        v.ellipse(20.5, 12.5, 9.8, 9.8, out);
        v.ellipse(21.0, 12.5, 9.4, 9.4, 0);
        v.ellipse(11.5, 12.0, 2.6, 3.2, c2);
        v.dot(10, 19, c3); v.dot(11, 20, c3); v.dot(13, 22, c3);
        // 小星星
        v.dot(24, 7, 0xFFFFF6BF); v.dot(26, 11, 0xFFFFF6BF); v.dot(23, 4, 0xFFFFE27A); v.dot(27, 6, 0xFFFFE27A);
        return v.bmp();
    }

    private static Bitmap makeIcoChat() {
        Cv v = icon();
        int out = 0xFF3A2A2A, c1 = 0xFFFFFFFF, c2 = 0xFFF2E6EA, dot = 0xFFD96A92;
        v.rect(4, 5, 27, 21, out);
        v.rect(6, 7, 25, 19, c1);
        // 圆角去掉
        v.dot(4, 5, 0); v.dot(27, 5, 0); v.dot(4, 21, 0); v.dot(27, 21, 0);
        v.dot(5, 5, 0); v.dot(26, 5, 0); v.dot(5, 21, 0); v.dot(26, 21, 0);
        // 尾巴
        v.line(16, 21, 16, 27, out); v.line(17, 21, 17, 27, out); v.line(15, 21, 16, 26, out); v.line(16, 26, 17, 26, out);
        v.line(16, 21, 16, 26, c1);
        // 三个点
        v.ellipse(10, 13, 1.8, 1.8, dot); v.ellipse(16, 13, 1.8, 1.8, dot); v.ellipse(22, 13, 1.8, 1.8, dot);
        v.dot(9, 12, 0xFFFFB3CB); v.dot(15, 12, 0xFFFFB3CB); v.dot(21, 12, 0xFFFFB3CB);
        return v.bmp();
    }

    private static Bitmap makeIcoFish() {
        Cv v = icon();
        int out = 0xFF163A5A, b1 = 0xFF4F9CDA, b2 = 0xFF2F78B2, l = 0xFFB9E3FA;
        v.ellipse(27, 16, 4.6, 6.2, out);
        v.ellipse(26.6, 16, 3.6, 5.2, b2);
        v.dot(27, 16, 0); v.dot(28, 16, 0);
        v.ellipse(14, 16, 10.6, 7.2, out);
        v.ellipse(14, 16, 9.6, 6.2, b1);
        v.ellipse(13, 19, 7.0, 2.4, l);
        v.ellipse(14, 8.5, 4.0, 2.0, out); v.ellipse(14, 8.8, 3.0, 1.2, b2);
        v.ellipse(7, 14.5, 2.0, 2.0, 0xFFFFFFFF); v.ellipse(6.6, 14.5, 1.2, 1.2, 0xFF241A12);
        return v.bmp();
    }

    /** 自动浇水机图标（32×32）：蓝色小机器 + 向两侧喷水。 */
    private static Bitmap makeIcoSprinkler() {
        Cv v = icon();
        int out = 0xFF1E3444, body = 0xFF4F8FB0, bodyD = 0xFF356E8E, bodyL = 0xFF8FC8E0, gold = 0xFFE8B84A, goldL = 0xFFFFE27A;
        // 底座
        v.rect(6, 22, 25, 28, out);
        v.rect(7, 23, 24, 27, body);
        v.rect(8, 23, 23, 24, bodyL);
        v.rect(7, 26, 24, 27, bodyD);
        // 机身
        v.rect(12, 13, 19, 22, out);
        v.rect(13, 14, 18, 22, gold);
        v.rect(13, 14, 14, 22, goldL);
        v.rect(17, 14, 18, 22, 0xFFC8962E);
        // 喷头
        v.ellipse(15.5, 11.2, 7.4, 4.2, out);
        v.ellipse(15.5, 10.6, 6.0, 3.0, body);
        v.ellipse(15.0, 10.0, 3.6, 1.6, bodyL);
        v.dot(14, 9, 0xFFFFFFFF);
        // 喷出的水滴
        int w = 0xFF3F9CE0, wl = 0xFFBFE6FA;
        v.rect(3, 9, 4, 13, w); v.dot(3, 8, wl);
        v.rect(27, 9, 28, 13, w); v.dot(28, 8, wl);
        v.rect(1, 15, 2, 17, w); v.dot(2, 16, wl);
        v.rect(29, 15, 30, 17, w); v.dot(29, 16, wl);
        v.rect(7, 5, 8, 8, w); v.dot(7, 4, wl);
        v.rect(23, 5, 24, 8, w); v.dot(24, 4, wl);
        // 指示灯
        v.dot(10, 25, 0xFF6FC24E); v.dot(13, 25, 0xFFE85548); v.dot(21, 25, 0xFFF2C14E);
        v.outline(out);
        return v.bmp();
    }

    /** 高级鱼饵图标（32×32）：带橙盖的饵料罐 + 红色浮标。 */
    private static Bitmap makeIcoBait() {
        Cv v = icon();
        int out = 0xFF2A3440;
        // 罐身
        v.rect(7, 11, 23, 28, out);
        v.rect(8, 13, 22, 27, 0xFFE8F2F6);
        v.rect(9, 17, 21, 26, 0xFF9FD0EA);
        v.rect(9, 23, 21, 26, 0xFF6FB0D8);
        v.rect(8, 13, 22, 14, 0xFFFFFFFF);
        // 盖子
        v.rect(6, 8, 24, 12, out);
        v.rect(7, 9, 23, 11, 0xFFE8803A);
        v.rect(8, 9, 22, 9, 0xFFFFB05A);
        // 罐里的彩色饵料颗粒
        v.rect(11, 19, 13, 21, 0xFFE85555); v.dot(11, 19, 0xFFFFB0B0);
        v.rect(15, 21, 17, 23, 0xFFD96B88);
        v.rect(13, 24, 15, 26, 0xFFF2C14E);
        v.rect(18, 18, 20, 20, 0xFF6FC24E); v.dot(18, 18, 0xFFB8F090);
        v.dot(19, 24, 0xFFFFFFFF); v.dot(11, 23, 0xFFFFFFFF);
        // 罐上小标签
        v.rect(10, 14, 20, 16, 0xFFF7E6B8);
        v.dot(12, 15, out); v.dot(15, 15, out); v.dot(18, 15, out);
        // 右侧浮标
        v.rect(25, 13, 28, 19, out);
        v.rect(26, 14, 27, 16, 0xFFE8453C);
        v.rect(26, 17, 27, 18, 0xFFFFFFFF);
        v.rect(26, 20, 27, 22, out);
        v.dot(27, 23, out); v.dot(28, 24, out); v.dot(27, 25, out);
        v.outline(out);
        return v.bmp();
    }

    /** 斧子图标（32×32）：木柄 + 银灰斧刃。 */
    private static Bitmap makeIcoAxe() {
        Cv v = icon();
        int out = 0xFF2E1C10, wood = 0xFF9A6A42, woodL = 0xFFC08A57,
                metal = 0xFFB9C2CC, metalD = 0xFF7E8A96, metalL = 0xFFE8EEF4;
        // 斜木柄（左下到右上）
        for (int i = 0; i < 21; i++) {
            int x = 6 + i, y = 27 - i;
            v.rect(x - 1, y - 1, x + 2, y + 2, out);
        }
        for (int i = 0; i < 21; i++) {
            int x = 6 + i, y = 27 - i;
            v.rect(x, y, x + 1, y + 1, wood);
            v.dot(x, y, woodL);
        }
        // 斧刃（右上）
        v.rect(17, 3, 29, 14, out);
        v.rect(18, 4, 28, 13, metal);
        v.rect(18, 4, 28, 6, metalL);
        v.rect(25, 6, 28, 13, metalD);
        v.rect(15, 6, 20, 11, metalD);
        v.rect(16, 7, 19, 10, metal);
        v.rect(20, 12, 25, 14, out);
        return v.bmp();
    }

    /** 木头图标（32×32）：三根堆叠的原木。 */
    private static Bitmap makeIcoWood() {
        Cv v = icon();
        int out = 0xFF3A2417, bark = 0xFF8E5A32, barkD = 0xFF6B4224, barkL = 0xFFB57A45,
                cut = 0xFFE8C48E, ring = 0xFFB98A54;
        // 下层两根
        v.rect(3, 20, 15, 29, out); v.rect(4, 21, 14, 28, bark);
        v.rect(4, 21, 14, 22, barkL); v.rect(4, 27, 14, 28, barkD);
        v.ellipse(5.5, 24.5, 2.2, 3.6, out); v.ellipse(5.5, 24.5, 1.4, 2.6, cut); v.dot(5, 24, ring);
        v.rect(17, 20, 29, 29, out); v.rect(18, 21, 28, 28, bark);
        v.rect(18, 21, 28, 22, barkL); v.rect(18, 27, 28, 28, barkD);
        v.ellipse(19.5, 24.5, 2.2, 3.6, out); v.ellipse(19.5, 24.5, 1.4, 2.6, cut); v.dot(19, 24, ring);
        // 上层一根
        v.rect(9, 11, 23, 21, out); v.rect(10, 12, 22, 20, bark);
        v.rect(10, 12, 22, 13, barkL); v.rect(10, 19, 22, 20, barkD);
        v.ellipse(11.5, 16, 2.4, 4.0, out); v.ellipse(11.5, 16, 1.5, 2.9, cut); v.dot(11, 16, ring);
        return v.bmp();
    }

    /** 苹果图标（32×32）：红苹果 + 叶子。 */
    private static Bitmap makeIcoApple() {
        Cv v = icon();
        int out = 0xFF4A1814, red = 0xFFE8453C, redD = 0xFFB82E28, redL = 0xFFFF8A70;
        v.ellipse(16, 19, 10.2, 9.6, out);
        v.ellipse(16, 19, 9.0, 8.4, red);
        v.ellipse(20, 22, 4.6, 5.0, redD);
        v.ellipse(12.5, 15.5, 3.2, 2.8, redL);
        v.dot(11, 14, 0xFFFFD0C0);
        // 果柄
        v.rect(15, 7, 17, 12, out);
        v.rect(15, 8, 16, 12, 0xFF7A4A2A);
        // 叶子
        v.ellipse(21, 8.5, 4.6, 2.2, 0xFF2E6A26);
        v.ellipse(21, 8.5, 3.8, 1.5, 0xFF5DA548);
        v.dot(20, 8, 0xFF9BE070);
        return v.bmp();
    }

    /** 浆果图标（32×32）：三颗红紫色浆果 + 绿叶。 */
    private static Bitmap makeIcoBerry() {
        Cv v = icon();
        int out = 0xFF401322, red = 0xFFD6335A, redD = 0xFF9E1F42, redL = 0xFFFF7B96;
        // 叶子
        v.ellipse(12, 9, 5.2, 2.4, 0xFF245A2E);
        v.ellipse(12, 9, 4.2, 1.6, 0xFF55AB4D);
        v.ellipse(21, 10, 5.0, 2.2, 0xFF245A2E);
        v.ellipse(21, 10, 4.0, 1.4, 0xFF6EC25E);
        // 三颗浆果
        v.ellipse(11, 17, 6.3, 6.0, out);
        v.ellipse(11, 17, 5.2, 4.9, red);
        v.ellipse(13, 19.5, 2.4, 2.6, redD);
        v.dot(9, 15, redL); v.dot(10, 14, redL);
        v.ellipse(22, 18, 6.0, 5.7, out);
        v.ellipse(22, 18, 4.9, 4.6, red);
        v.ellipse(24, 20.5, 2.2, 2.4, redD);
        v.dot(20, 16, redL); v.dot(21, 15, redL);
        v.ellipse(16, 23.5, 5.6, 5.2, out);
        v.ellipse(16, 23.5, 4.5, 4.1, red);
        v.ellipse(18, 25.5, 2.0, 2.0, redD);
        v.dot(14, 21, redL);
        // 小果蒂
        v.rect(15, 8, 17, 12, out);
        v.dot(16, 9, 0xFF6E4A2C);
        return v.bmp();
    }

    // ======================= 烹饪相关素材 =======================

    /** 地图上的灶台（32×48）：石砌灶身 + 铁锅 + 灶口柴火。 */
    private static Bitmap makeStove() {
        Cv v = new Cv(32, 48);
        int out = 0xFF3A2417, iron = 0xFF4B4A52, ironD = 0xFF32313A, ironL = 0xFF777683;
        int brick = 0xFF9A5A3C, brickD = 0xFF7A4229, brickL = 0xFFBE7F58, pot = 0xFF5E5D66, potL = 0xFF9A99A4;
        // 锅盖/锅
        v.rect(8, 4, 23, 17, out);
        v.rect(10, 6, 21, 15, pot);
        v.rect(11, 7, 19, 9, potL);
        v.rect(13, 2, 18, 4, out);
        v.rect(14, 3, 17, 4, ironL);
        // 台面
        v.rect(2, 16, 29, 23, out);
        v.rect(4, 17, 27, 21, iron);
        v.rect(5, 17, 26, 18, ironL);
        v.rect(4, 22, 27, 23, ironD);
        // 灶身（砖砌）
        v.rect(4, 22, 27, 44, out);
        v.rect(6, 24, 25, 42, brick);
        for (int y = 27; y < 42; y += 5) v.rect(6, y, 25, y, brickD);
        for (int y = 29; y < 42; y += 5) {
            v.rect(10, y, 10, y + 1, brickD);
            v.rect(16, y + 2, 16, y + 3, brickD);
            v.rect(21, y, 21, y + 1, brickD);
        }
        v.rect(6, 24, 7, 41, brickL);
        // 灶口
        v.rect(10, 29, 21, 42, out);
        v.rect(12, 31, 19, 40, 0xFF1E1512);
        v.rect(13, 35, 18, 40, 0xFFE4581C);
        v.rect(14, 37, 17, 40, 0xFFFFB43A);
        v.dot(15, 34, 0xFFFFE27A); v.dot(17, 36, 0xFFE4581C);
        // 木柴
        v.rect(12, 40, 19, 41, 0xFF6B4222);
        // 灶脚
        v.rect(4, 43, 9, 47, out); v.rect(5, 44, 8, 46, ironD);
        v.rect(22, 43, 27, 47, out); v.rect(23, 44, 26, 46, ironD);
        return v.bmp();
    }

    /** 水桶图标（32×32）：铁桶 + 提手 + 清水。 */
    private static Bitmap makeIcoBucket() {
        Cv v = icon();
        int out = 0xFF33404A, metal = 0xFFB9C6CE, metalD = 0xFF7D8E99, metalL = 0xFFE8F1F5;
        int water = 0xFF4FA8E8, waterL = 0xFF9AD8FF;
        // 提手
        v.line(8, 15, 11, 5, out); v.line(11, 5, 21, 5, out); v.line(21, 5, 24, 15, out);
        v.line(9, 14, 12, 7, metalD); v.line(12, 7, 20, 7, metalD); v.line(20, 7, 23, 14, metalD);
        // 桶身
        for (int y = 13; y <= 27; y++) {
            int half = 8 + (y - 13) * 2 / 14;
            v.rect(16 - half - 1, y, 16 + half + 1, y, out);
        }
        for (int y = 14; y <= 26; y++) {
            int half = 7 + (y - 14) * 2 / 12;
            int col = y <= 18 ? water : metal;
            v.rect(16 - half, y, 16 + half, y, col);
            if (y == 18) v.rect(16 - half, y, 16 + half, y, metalD);
            if (y == 19 || y == 20) v.rect(16 - half, y, 16 + half, y, metalD);
        }
        // 水面高光
        v.rect(10, 15, 15, 15, waterL);
        v.dot(19, 16, waterL); v.dot(12, 22, metalL); v.dot(13, 24, metalL);
        return v.bmp();
    }

    /** 柴火图标（32×32）：两根木柴 + 火苗。 */
    private static Bitmap makeIcoFirewood() {
        Cv v = icon();
        int out = 0xFF3A2417, bark = 0xFF7A4A2A, barkD = 0xFF5A331C, end = 0xFFD9A96A, flame = 0xFFF26B1D, flameL = 0xFFFFC83D;
        // 两根斜放木柴
        v.rect(3, 18, 26, 25, out);
        v.rect(4, 19, 25, 23, bark);
        v.rect(4, 22, 25, 23, barkD);
        v.ellipse(25, 21, 3.2, 3.0, out); v.ellipse(25, 21, 2.2, 2.1, end);
        v.rect(6, 13, 28, 19, out);
        v.rect(7, 14, 27, 17, bark);
        v.rect(7, 16, 27, 17, barkD);
        v.ellipse(27, 16, 2.9, 2.7, out); v.ellipse(27, 16, 2.0, 1.8, end);
        // 小火苗
        v.ellipse(16, 8, 4.2, 5.2, out);
        v.ellipse(16, 8.5, 3.0, 4.0, flame);
        v.ellipse(16, 9.5, 1.5, 2.2, flameL);
        v.dot(15, 4, flameL);
        return v.bmp();
    }

    /** 饱食度图标（32×32）：热腾腾的饭碗。 */
    private static Bitmap makeIcoSat() {
        Cv v = icon();
        int out = 0xFF3A2417, bowl = 0xFFE0783C, bowlL = 0xFFF3A05C, bowlD = 0xFFB55728;
        int rice = 0xFFFFF5DC, riceD = 0xFFE4D6B6;
        // 蒸汽
        v.rect(11, 4, 12, 8, 0xFFDCE7EC); v.rect(15, 2, 16, 7, 0xFFDCE7EC); v.rect(20, 4, 21, 8, 0xFFDCE7EC);
        // 米饭
        v.ellipse(16, 13, 9.5, 4.8, out);
        v.ellipse(16, 13, 8.5, 3.8, rice);
        v.ellipse(18, 14, 4.5, 1.8, riceD);
        // 碗
        v.ellipse(16, 18, 12.2, 8.6, out);
        v.ellipse(16, 17, 11.2, 7.2, bowl);
        v.ellipse(16, 19.5, 8.6, 4.4, bowlD);
        v.ellipse(11, 16, 2.6, 3.2, bowlL);
        v.rect(7, 20, 25, 22, out);
        v.rect(8, 21, 24, 21, bowl);
        return v.bmp();
    }

    /** 食物袋图标（32×32）：餐盘罩 + 小星。 */
    private static Bitmap makeIcoMeal() {
        Cv v = icon();
        int out = 0xFF3A2417, dome = 0xFFE8B84B, domeL = 0xFFF8DC7C, domeD = 0xFFBD8A28, plate = 0xFFF4EEDC;
        v.ellipse(16, 25, 13.5, 4.2, out);
        v.ellipse(16, 24.5, 12.4, 3.2, plate);
        // 罩子
        v.ellipse(16, 17, 11.8, 10.2, out);
        v.ellipse(16, 17.5, 10.6, 8.8, dome);
        v.ellipse(12, 14, 3.2, 3.6, domeL);
        v.ellipse(19, 20, 4.6, 3.6, domeD);
        // 盖钮
        v.ellipse(16, 6, 2.8, 2.6, out);
        v.ellipse(16, 6, 1.8, 1.7, domeL);
        // 高光星
        v.dot(22, 12, 0xFFFFF2B8); v.dot(23, 13, 0xFFFFF2B8);
        return v.bmp();
    }

    /** 灶台图标（32×32）：小号灶台，用于商店/物品栏/背包。 */
    private static Bitmap makeIcoStove() {
        Cv v = icon();
        int out = 0xFF3A2417, iron = 0xFF4B4A52, ironL = 0xFF777683, brick = 0xFF9A5A3C, brickD = 0xFF7A4229;
        v.rect(10, 4, 21, 12, out);
        v.rect(11, 5, 20, 11, 0xFF5E5D66);
        v.rect(12, 6, 18, 8, ironL);
        v.rect(4, 11, 27, 16, out);
        v.rect(5, 12, 26, 15, iron);
        v.rect(6, 12, 25, 12, ironL);
        v.rect(6, 16, 25, 28, out);
        v.rect(8, 17, 23, 27, brick);
        v.rect(8, 20, 23, 20, brickD);
        v.rect(8, 24, 23, 24, brickD);
        v.rect(12, 19, 19, 27, out);
        v.rect(13, 21, 18, 26, 0xFF1E1512);
        v.rect(14, 23, 17, 26, 0xFFE4581C);
        v.rect(15, 24, 16, 26, 0xFFFFC83D);
        v.rect(6, 27, 10, 30, out);
        v.rect(21, 27, 25, 30, out);
        return v.bmp();
    }

    /** 清水图标（32×32）：蓝色水滴。 */
    private static Bitmap makeIcoWater() {
        Cv v = icon();
        int out = 0xFF1F4A66, blue = 0xFF4FA8E8, blueD = 0xFF2F7FBF, blueL = 0xFFB6E6FF;
        for (int y = 4; y <= 13; y++) {
            int half = 1 + (y - 4) * 5 / 9;
            v.rect(16 - half - 1, y, 16 + half + 1, y, out);
        }
        for (int y = 5; y <= 13; y++) {
            int half = Math.max(1, (y - 4) * 4 / 9);
            v.rect(16 - half, y, 16 + half, y, blue);
        }
        v.ellipse(16, 20, 9.6, 9.0, out);
        v.ellipse(16, 20, 8.4, 7.8, blue);
        v.ellipse(19, 23, 4.4, 4.0, blueD);
        v.ellipse(12, 17, 2.4, 3.0, blueL);
        v.dot(11, 16, 0xFFFFFFFF); v.dot(22, 19, blueL);
        return v.bmp();
    }

    /** 10 道菜的图标（32×32）：不同汤色/菜色 + 对应点缀。 */
    private static Bitmap makeDish(int idx) {
        Cv v = icon();
        int out = 0xFF3A2417;
        int[] soup = {
                0xFFF2D79A, 0xFFF4CD72, 0xFFF28EA2, 0xFFFFA93D, 0xFFC5793F,
                0xFFE2B25A, 0xFFEF7D6B, 0xFFA958B0, 0xFFE06F2A, 0xFFFFD05A
        };
        int[] bowl = {
                0xFFEDE5D3, 0xFFE9D8AE, 0xFFF8D7DF, 0xFFF1C45E, 0xFFD4A06B,
                0xFFE5C16F, 0xFFF3B0A6, 0xFFD8B4DE, 0xFFE39A55, 0xFFF6DE8C
        };
        int sc = soup[Math.max(0, Math.min(soup.length - 1, idx))];
        int bc = bowl[Math.max(0, Math.min(bowl.length - 1, idx))];
        // 热气
        v.dot(11, 5, 0xFFE8F0F2); v.dot(12, 4, 0xFFE8F0F2);
        v.dot(16, 3, 0xFFE8F0F2); v.dot(17, 4, 0xFFE8F0F2);
        v.dot(21, 5, 0xFFE8F0F2);
        // 盘子
        v.ellipse(16, 25.5, 13.4, 4.2, out);
        v.ellipse(16, 24.8, 12.2, 3.2, 0xFFF3EDDC);
        // 碗
        v.ellipse(16, 18.5, 12.2, 8.8, out);
        v.ellipse(16, 17.5, 11.2, 7.4, bc);
        v.ellipse(16, 19.8, 8.2, 4.2, v.dark(bc, 0.86));
        v.ellipse(16, 16.2, 8.8, 4.2, sc);
        v.ellipse(16, 15.6, 7.4, 2.8, v.mix(sc, 0xFFFFFFFF, 0.22));
        // 各道菜的点缀
        int fish = 0xFF6E8796, fishL = 0xFFA9C1CE, red = 0xFFE33B4E, green = 0xFF58A845;
        if (idx == 0) { // 萝卜清汤：白萝卜块 + 葱花
            v.rect(10, 14, 13, 16, 0xFFF8F3E4); v.rect(18, 15, 21, 17, 0xFFF8F3E4);
            v.dot(15, 13, green); v.dot(20, 13, green);
        } else if (idx == 1) { // 土豆浓汤：土豆块 + 香草
            v.rect(11, 14, 14, 16, 0xFFF0DC8C); v.rect(17, 15, 20, 17, 0xFFE9CE70);
            v.dot(14, 13, green); v.dot(19, 13, green);
        } else if (idx == 2) { // 草莓甜汤：草莓丁
            v.ellipse(12, 15, 2.1, 2.1, red); v.ellipse(18, 15, 2.1, 2.1, red);
            v.ellipse(22, 16, 1.6, 1.6, red); v.dot(12, 14, 0xFFFFC0CA);
        } else if (idx == 3) { // 南瓜浓汤：南瓜块 + 奶油纹
            v.rect(11, 14, 14, 16, 0xFFFFB43A); v.rect(18, 15, 21, 17, 0xFFE88A20);
            v.dot(16, 14, 0xFFFFF0D0); v.dot(17, 15, 0xFFFFF0D0);
        } else if (idx == 4) { // 苹果炖鲤鱼：鱼块 + 苹果丁
            v.ellipse(15, 15.5, 4.2, 2.2, fish); v.dot(13, 14, fishL);
            v.rect(20, 14, 22, 16, 0xFFE34B3D);
        } else if (idx == 5) { // 土豆炖鲫鱼：鱼 + 土豆
            v.ellipse(14, 15.5, 4.2, 2.2, fish); v.rect(19, 14, 22, 16, 0xFFF0DC8C);
            v.dot(11, 13, green);
        } else if (idx == 6) { // 草莓烤虹鳟：虹鳟 + 草莓
            v.ellipse(15, 15.5, 4.6, 2.3, 0xFFD9705A); v.dot(13, 14, 0xFFFFB49E);
            v.ellipse(21, 15, 1.8, 1.8, red);
        } else if (idx == 7) { // 浆果鲈鱼汤：紫色汤 + 鱼 + 浆果
            v.ellipse(14, 15.5, 4.0, 2.0, fish);
            v.ellipse(20, 14, 1.7, 1.7, 0xFFD6335A); v.ellipse(22, 16, 1.5, 1.5, 0xFF9E1F42);
        } else if (idx == 8) { // 南瓜炖黑鱼：黑鱼块 + 南瓜
            v.ellipse(14, 15.5, 4.3, 2.2, 0xFF3E4A52); v.dot(13, 14, 0xFF7C8D98);
            v.rect(19, 14, 22, 16, 0xFFFFB43A);
        } else { // 锦鲤苹果汤：红金锦鲤 + 苹果
            v.ellipse(15, 15.6, 4.8, 2.4, 0xFFE25A2E);
            v.dot(13, 14, 0xFFFFF0D0); v.dot(15, 16, 0xFFFFD05A);
            v.rect(20, 14, 22, 16, 0xFFE34B3D);
        }
        // 碗沿高光
        v.dot(8, 18, 0xFFFBF5E6); v.dot(9, 20, v.dark(bc, 1.04));
        return v.bmp();
    }

    // ======================= 花店 / 花卉 / 花束 / 秋千 =======================

    /** 花店建筑（64×64，占 2×2 格）：奶油墙 + 玫瑰粉屋顶 + 花箱与花环招牌。 */
    private static Bitmap makeFlowerShop() {
        Cv v = new Cv(64, 64);
        int wall = 0xFFFFF1DE, wallDark = 0xFFEFD4B8, trim = 0xFF9A6A7E;
        int roofBase = 0xFFE87EA0, roofDark = 0xFFC2557A, roofLight = 0xFFFFAEC8, ridge = 0xFF9E3F61;
        v.rect(6, 31, 57, 61, wall);
        for (int y = 39; y < 58; y += 8) v.rect(6, y, 57, y, wallDark);
        v.rect(6, 31, 9, 61, trim); v.rect(6, 31, 7, 61, 0xFFC294A8);
        v.rect(54, 31, 57, 61, trim); v.rect(54, 31, 55, 61, 0xFFC294A8);
        // 花团锦簇的小烟囱
        v.rect(45, 1, 52, 12, 0xFFB98A6E); v.rect(45, 1, 46, 12, 0xFFDDB093);
        v.rect(44, 0, 53, 2, 0xFF8E6050);
        // 粉红屋顶
        roof(v, 6, 30, 31, 8, 31, 29, roofBase, roofDark, roofLight, ridge);
        // 粉色白条纹遮阳棚
        for (int x = 2; x <= 61; x++) {
            boolean pink = ((x - 2) / 5) % 2 == 0;
            v.rect(x, 30, x, 35, pink ? 0xFFFFB3CB : 0xFFFFF3F6);
        }
        v.rect(2, 30, 61, 30, 0xFFB84A6E);
        v.rect(2, 35, 61, 35, OUT);
        for (int x = 4; x <= 60; x += 5) v.rect(x, 35, x + 1, 36, 0xFFB84A6E);
        // 阁楼小花窗
        v.ellipse(31.5, 20.5, 4.8, 4.8, OUT);
        v.ellipse(31.5, 20.5, 3.6, 3.6, 0xFFCDEBF5);
        v.line(28, 22, 35, 19, 0xFFFFF4DC);
        // 两扇带花箱的橱窗
        windowBox(v, 11, 39, 23, 50, true);
        windowBox(v, 40, 39, 52, 50, true);
        // 中间绿色木门
        door(v, 27, 42, 36, 60, 0xFF6FAF6E, 0xFF4C854E, 0xFF9AD49A, true);
        // 门楣招牌：小花朵
        v.rect(24, 37, 39, 42, OUT);
        v.rect(25, 38, 38, 41, 0xFFFFF3D0);
        v.ellipse(31.5, 39.5, 2.2, 1.9, 0xFFE86A92);
        v.dot(31, 39, 0xFFFFE27A);
        v.dot(27, 39, 0xFF4E9A3A); v.dot(28, 40, 0xFF5FAE4A);
        v.dot(36, 39, 0xFF4E9A3A); v.dot(35, 40, 0xFF5FAE4A);
        // 门口的桶装花束
        v.rect(8, 53, 14, 61, OUT);
        v.rect(9, 54, 13, 60, 0xFF9A7A62);
        v.ellipse(11, 51, 4.6, 4.0, 0xFF3F8A34);
        v.dot(9, 50, 0xFFFFB3CB); v.dot(12, 49, 0xFFFFE27A); v.dot(13, 52, 0xFFFF7FA0);
        v.rect(50, 53, 56, 61, OUT);
        v.rect(51, 54, 55, 60, 0xFF9A7A62);
        v.ellipse(53, 51, 4.6, 4.0, 0xFF3F8A34);
        v.dot(51, 50, 0xFFB58BE8); v.dot(54, 49, 0xFFFFE27A); v.dot(55, 52, 0xFFFFB3CB);
        // 屋檐垂下的花环
        for (int x = 10; x <= 54; x += 7) {
            v.dot(x, 37, 0xFF5FAE4A);
            v.dot(x + 1, 38, (x / 7) % 2 == 0 ? 0xFFFFB3CB : 0xFFFFE27A);
        }
        lantern(v, 17, 45);
        foundation(v, 4, 58, 59, 62);
        v.outline(OUT);
        return v.bmp();
    }

    /** 秋千（64×64）：木架 + 双绳木板秋千，缠着藤蔓和小花。 */
    private static Bitmap makeSwing() {
        Cv v = new Cv(64, 64);
        drawSwingFrameParts(v);
        drawSwingSeatParts(v);
        v.outline(OUT);
        return v.bmp();
    }

    /** 秋千固定木架：两侧 A 字架 + 斜撑 + 顶梁 + 藤蔓小花（不随秋千摆动）。 */
    private static Bitmap makeSwingFrame() {
        Cv v = new Cv(64, 64);
        drawSwingFrameParts(v);
        v.outline(OUT);
        return v.bmp();
    }

    /** 秋千摆动部分：双绳 + 吊环 + 木板座（绕顶梁中心摆动）。 */
    private static Bitmap makeSwingSeat() {
        Cv v = new Cv(64, 64);
        drawSwingSeatParts(v);
        v.outline(OUT);
        return v.bmp();
    }

    private static void drawSwingFrameParts(Cv v) {
        int wood = 0xFFB07A48, woodD = 0xFF7E522C, woodL = 0xFFD6A46C;
        // 两侧 A 字木架
        v.rect(8, 14, 13, 58, OUT);
        v.rect(9, 14, 12, 57, wood);
        v.rect(9, 14, 10, 57, woodL);
        v.rect(4, 52, 18, 58, OUT);
        v.rect(5, 53, 17, 57, woodD);
        v.rect(51, 14, 56, 58, OUT);
        v.rect(52, 14, 55, 57, wood);
        v.rect(52, 14, 53, 57, woodL);
        v.rect(46, 52, 60, 58, OUT);
        v.rect(47, 53, 59, 57, woodD);
        // 斜撑
        for (int i = 0; i < 20; i++) {
            int x1 = 10 + i, y1 = 54 - i;
            v.dot(x1, y1, woodD); v.dot(x1 + 1, y1, wood);
            int x2 = 54 - i, y2 = 54 - i;
            v.dot(x2, y2, woodD); v.dot(x2 - 1, y2, wood);
        }
        // 顶梁
        v.rect(5, 8, 59, 15, OUT);
        v.rect(6, 9, 58, 14, wood);
        v.rect(6, 9, 58, 10, woodL);
        v.rect(6, 13, 58, 14, woodD);
        // 吊环
        v.ellipse(19.5, 16, 2.8, 2.4, 0xFF8A6A48);
        v.ellipse(44.5, 16, 2.8, 2.4, 0xFF8A6A48);
        // 顶梁藤蔓与小花
        for (int x = 8; x <= 56; x++) {
            if ((x / 3) % 2 == 0) v.dot(x, 8, 0xFF4E8A3A);
            if (x % 9 == 2) v.dot(x, 7, 0xFFFFB3CB);
            if (x % 9 == 6) v.dot(x, 7, 0xFFFFE27A);
        }
    }

    private static void drawSwingSeatParts(Cv v) {
        int wood = 0xFFB07A48, woodD = 0xFF7E522C, woodL = 0xFFD6A46C, rope = 0xFFE9D7A8, ropeD = 0xFFBFA36A;
        // 绳子
        for (int y = 15; y <= 42; y++) {
            boolean dash = (y / 3) % 2 == 0;
            v.dot(19, y, dash ? rope : ropeD); v.dot(20, y, dash ? ropeD : rope);
            v.dot(44, y, dash ? rope : ropeD); v.dot(45, y, dash ? ropeD : rope);
        }
        // 座板
        v.rect(13, 41, 51, 50, OUT);
        v.rect(14, 42, 50, 49, wood);
        v.rect(14, 42, 50, 43, woodL);
        v.rect(14, 47, 50, 49, woodD);
        v.rect(17, 45, 47, 46, 0xFFC8925A);
    }

    /** 5 种花（32×32）：0 玫瑰 1 郁金香 2 向日葵 3 雏菊 4 薰衣草。 */
    private static Bitmap makeFlower(int idx) {
        Cv v = new Cv(32, 32);
        int stem = 0xFF3F8A3C, stemL = 0xFF66B85A;
        // 花茎
        if (idx != 2 && idx != 4) v.rect(15, 15, 16, 28, stem);
        if (idx == 2) v.rect(15, 17, 16, 28, stem);
        if (idx == 4) { v.rect(15, 14, 16, 28, stem); }
        // 叶子
        v.ellipse(10.5, 23, 4.6, 2.2, stem); v.ellipse(10, 22.4, 2.6, 1.2, stemL);
        v.ellipse(21.5, 25, 4.6, 2.2, stem); v.ellipse(21, 24.4, 2.6, 1.2, stemL);
        if (idx == 0) { // 玫瑰
            v.ellipse(16, 12, 9.2, 8.4, 0xFF8E1E3A);
            v.ellipse(16, 12, 8.0, 7.2, 0xFFE03A5E);
            v.ellipse(14, 10.5, 4.2, 3.8, 0xFFFF7A98);
            v.ellipse(17.5, 13.5, 3.0, 2.6, 0xFFB62248);
            v.dot(13, 9, 0xFFFFD6E0);
        } else if (idx == 1) { // 郁金香
            v.ellipse(16, 13, 8.0, 8.6, 0xFFB24A7E);
            v.ellipse(16, 12.2, 6.8, 7.2, 0xFFFF86B0);
            v.rect(11, 7, 14, 13, 0xFFFF86B0); v.rect(18, 7, 21, 13, 0xFFFF86B0);
            v.rect(15, 6, 17, 12, 0xFFFFB0CE);
            v.dot(13, 9, 0xFFFFD6E6);
        } else if (idx == 2) { // 向日葵
            for (int a = 0; a < 12; a++) {
                double ang = a * Math.PI / 6.0;
                int px = (int) Math.round(16 + Math.cos(ang) * 8.6);
                int py = (int) Math.round(13 + Math.sin(ang) * 8.0);
                v.ellipse(px, py, 3.2, 2.8, 0xFFB8781A);
                v.ellipse(px, py, 2.4, 2.0, 0xFFFFD23E);
            }
            v.ellipse(16, 13, 5.6, 5.2, 0xFF8A5A1E);
            v.ellipse(16, 13, 4.4, 4.0, 0xFF6B4318);
            v.dot(14, 12, 0xFFB88A3E); v.dot(18, 14, 0xFFB88A3E);
        } else if (idx == 3) { // 雏菊
            for (int a = 0; a < 8; a++) {
                double ang = a * Math.PI / 4.0;
                int px = (int) Math.round(16 + Math.cos(ang) * 6.6);
                int py = (int) Math.round(13 + Math.sin(ang) * 6.2);
                v.ellipse(px, py, 3.4, 3.0, 0xFFBFC6CC);
                v.ellipse(px, py, 2.8, 2.4, 0xFFFFFFFF);
            }
            v.ellipse(16, 13, 4.4, 4.0, 0xFFD69E1E);
            v.ellipse(16, 12.6, 3.4, 3.0, 0xFFFFD84A);
            v.dot(15, 12, 0xFFFFF2B0);
        } else { // 薰衣草
            for (int i = 0; i < 5; i++) {
                int y = 6 + i * 3;
                v.ellipse(13, y, 2.4, 2.0, 0xFF7E56B8);
                v.ellipse(19, y + 1, 2.4, 2.0, 0xFF7E56B8);
                v.ellipse(16, y + 1, 2.8, 2.2, 0xFFA57AE0);
                v.dot(15, y, 0xFFD2B8FF);
            }
            v.dot(16, 5, 0xFF6B46A8);
        }
        v.outline(0xFF3A2417);
        return v.bmp();
    }

    /** 花束图标（32×32）：奶油包装纸 + 三朵花。 */
    private static Bitmap makeIcoBouquet() {
        Cv v = icon();
        int out = 0xFF3A2417;
        // 包装纸（倒三角）
        for (int y = 14; y <= 28; y++) {
            int half = Math.max(1, (28 - y) * 10 / 14);
            v.rect(16 - half - 1, y, 16 + half + 1, y, out);
        }
        for (int y = 15; y <= 27; y++) {
            int half = Math.max(1, (28 - y) * 9 / 14);
            v.rect(16 - half, y, 16 + half, y, 0xFFFFEFD4);
            v.rect(16 + half - 1, y, 16 + half, y, 0xFFE7C8A4);
        }
        // 丝带
        v.rect(11, 20, 21, 22, out);
        v.rect(12, 20, 20, 21, 0xFFE86A92);
        // 花叶
        v.ellipse(9, 13, 4.2, 3.2, 0xFF3F8A3C);
        v.ellipse(23, 13, 4.2, 3.2, 0xFF3F8A3C);
        v.ellipse(16, 10, 3.6, 3.4, 0xFF66B85A);
        // 三朵花
        v.ellipse(10, 11, 4.2, 4.0, out); v.ellipse(10, 11, 3.3, 3.1, 0xFFFF7A98); v.dot(9, 10, 0xFFFFD6E0);
        v.ellipse(22, 11, 4.2, 4.0, out); v.ellipse(22, 11, 3.3, 3.1, 0xFFFFD23E); v.ellipse(22, 11, 1.6, 1.5, 0xFF8A5A1E);
        v.ellipse(16, 7, 4.4, 4.2, out); v.ellipse(16, 7, 3.5, 3.3, 0xFFA57AE0); v.dot(15, 6, 0xFFD2B8FF);
        v.outline(out);
        return v.bmp();
    }
}