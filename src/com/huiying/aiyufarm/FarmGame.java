package com.huiying.aiyufarm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 像素小农场 · 纯逻辑（24×24）：开垦/播种/浇水/生长/收获/商店/体力/天气/好感度 + 钓鱼 + 寻路 + 昼夜时间/熬夜。
 * 游戏是我们自己的代码，所以可以直接把农场状态变成精简文字给 AI（直读数据），不需要截屏识别。
 */
public class FarmGame {
    public static final int W = 24, H = 24;

    public static final int GRASS = 0, BLOCK = 1, WATER = 2, SOIL = 3, DOCK = 4;

    public static final char BK_NONE = 0, BK_HOUSE = 'H', BK_SHOP = 'S', BK_COTTAGE = 'C', BK_TREE = 'T',
            BK_INN = 'I', BK_TOWNHOUSE = 'U', BK_FOUNTAIN = 'F', BK_HARBOR = 'P', BK_FISHSHOP = 'G', BK_BOAT = 'B',
            BK_BUSH = 'J', BK_STOVE = 'K', BK_LAMP = 'L', BK_FLOWERSHOP = 'W', BK_SWING = 'Y';

    public static final int ZONE_FARM = 0, ZONE_HARBOR = 1;
    /** 室内场景：无（在户外农场/港口）、自己的农舍、她的小屋。 */
    public static final int INSIDE_NONE = 0, INSIDE_HOME = 1, INSIDE_PARTNER = 2;
    /** 雨天在户外会「潮湿」：移动速度降低 15%；进屋后不受影响。 */
    public static final float WET_SPEED_PENALTY = 0.15f;
    /** 农场大池塘西岸的渡口码头（0 基：列 15-16 行 2-3 → 1 基列 16-17 行 3-4），紧挨北侧主路东头。 */
    public static final int HARBOR_C = 15, HARBOR_R = 2;
    /** 从港口坐船回农场时落脚点（0 基：列 14 行 3 → 1 基列 15 行 4，北侧主路东头、渡口码头西侧）。 */
    public static final int HARBOR_RETURN_C = 14, HARBOR_RETURN_R = 3;
    /** 港口渔具店建在西侧石岸小岛上（港口地图 1 基：列 9-10 行 16-17）与回农场小船（列 7-8 行 20-21）。 */
    public static final int FISHSHOP_C = 8, FISHSHOP_R = 15;
    public static final int BOAT_C = 6, BOAT_R = 19;
    /** 港口西侧渔具店所在的小岛/石岸（0 基：列 4-9 行 12-17 → 1 基列 5-10 行 13-18）。 */
    public static final int ISLAND_C0 = 4, ISLAND_C1 = 9, ISLAND_R0 = 12, ISLAND_R1 = 17;

    public static final String[] CROP_NAMES = {"萝卜", "土豆", "草莓", "南瓜"};
    public static final String[] CROP_EMOJI = {"🥕", "🥔", "🍓", "🎃"};
    public static final int[] GROW_DAYS = {2, 3, 4, 5};
    public static final int[] SEED_COST = {10, 25, 50, 80};
    public static final int[] SELL_PRICE = {25, 60, 110, 200};

    // ---- 花店 / 5 种花卉 / 花束 ----
    /** 花店建在小镇广场西南角（0 基：列 14-15 行 17-18）。 */
    public static final int FLOWERSHOP_C = 14, FLOWERSHOP_R = 17;
    public static final int FLOWER_COUNT = 5;
    public static final String[] FLOWER_NAMES = {"玫瑰", "郁金香", "向日葵", "雏菊", "薰衣草"};
    public static final String[] FLOWER_EMOJI = {"🌹", "🌷", "🌻", "🌼", "💜"};
    public static final int[] FLOWER_DAYS = {2, 2, 3, 3, 4};
    public static final int[] FLOWER_SEED_COST = {20, 25, 30, 35, 40};
    public static final int[] FLOWER_SELL_PRICE = {45, 55, 65, 75, 90};
    /** 种子袋里一共 9 种种子：0..3 作物（商店买），4..8 对应 5 种花卉（花店买）。 */
    public static final int SEED_TYPES = CROP_NAMES.length + FLOWER_COUNT;
    public static final int BOUQUET_FEE = 12;              // 花店包一束花的手工费（金币）
    public static final int BOUQUET_MAX_FLOWERS = 3;       // 一束花最多放 3 朵（任意搭配都能包）
    public static final int SWING_COST = 150;              // 小镇商店：秋千（可买多个，摆农场草地）

    public static final int ENERGY_MAX = 100;
    public static final int COST_TILL = 3, COST_WATER = 1, COST_PLANT = 1, COST_HARVEST = 1, COST_FISH = 2;

    // ---- 每日时间 / 熬夜 ----
    /** 现实 1 秒 ≈ 1.67 游戏分钟（600ms = 1 游戏分钟），06:00 到次日 02:00 约 12 分钟。 */
    public static final long MS_PER_GAME_MINUTE = 600L;
    /** 主界面「设置 → 时间流速」：0.75=慢，1.0=标准，1.6=快（只影响游戏时钟流速）。 */
    public float clockScale = 1f;
    public static final int DAY_START_MIN = 6 * 60;       // 06:00
    public static final int LATE_SLEEP_MIN = 24 * 60;     // 24:00 之后睡算熬夜
    public static final int SLEEP_LIMIT_MIN = 26 * 60;    // 26:00（凌晨 2:00）撑不住强制昏睡
    public static final int LATE_ENERGY_PENALTY = 15;     // 连续熬夜每晚 -15 体力上限（最多 -45）
    public static final int LATE_ENERGY_PENALTY_MAX = 45;

    // 大池塘（列 15–22，行 1–4，0 基）中心，供画面层画浮标/水花/鱼线用
    public static final int POND_C0 = 15, POND_C1 = 22, POND_R0 = 1, POND_R1 = 4;
    public static final float POND_CX = 19.0f, POND_CY = 3.0f;
    public static final int POND_TILE_C = 19, POND_TILE_R = 3;

    // ---- 钓鱼：品级 / 鱼种 ----
    /** 品级：0普通(白) 1良好(绿) 2优秀(蓝) 3史诗(紫) 4传说(金) 5神话(红)。 */
    public static final int R_COMMON = 0, R_GOOD = 1, R_FINE = 2, R_EPIC = 3, R_LEGEND = 4, R_MYTH = 5;
    public static final int POND_MAX_RARITY = R_EPIC; // 池塘最多只能钓到史诗
    public static final String[] RARITY_NAMES = {"普通", "良好", "优秀", "史诗", "传说", "神话"};
    public static final int[] RARITY_COLOR = {0xFFF5F5F0, 0xFF56B85A, 0xFF3F8FE0, 0xFF9B59D0, 0xFFF2C037, 0xFFE8453C};
    public static final int HABITAT_POND = 0, HABITAT_SEA = 1;
    /** 23 种鱼：前 5 个顺序与旧版一致（0 鲫鱼 1 鲤鱼 2 鲈鱼 3 虹鳟 4 锦鲤），旧存档鱼篓可直接沿用。 */
    public static final String[] FISH_NAMES = {
            "鲫鱼", "鲤鱼", "鲈鱼", "虹鳟", "锦鲤",
            "泥鳅", "沙丁鱼", "小黄鱼", "鲭鱼", "鲷鱼", "鳕鱼",
            "黑鱼", "石斑鱼", "大黄鱼", "鳜鱼", "金枪鱼", "旗鱼",
            "蓝鳍金枪鱼", "中华鲟", "龙胆石斑", "深海巨鲛", "黄金龙鱼", "海神利维坦"
    };
    public static final int[] FISH_PRICE = {
            15, 35, 45, 85, 200,
            16, 18, 22, 38, 48, 52,
            88, 95, 105, 190, 210, 240,
            520, 600, 680, 1300, 1600, 1888
    };
    public static final int[] FISH_RARITY = {
            R_COMMON, R_GOOD, R_GOOD, R_FINE, R_EPIC,
            R_COMMON, R_COMMON, R_COMMON, R_GOOD, R_GOOD, R_GOOD,
            R_FINE, R_FINE, R_FINE, R_EPIC, R_EPIC, R_EPIC,
            R_LEGEND, R_LEGEND, R_LEGEND, R_MYTH, R_MYTH, R_MYTH
    };
    public static final int[] FISH_HABITAT = {
            HABITAT_POND, HABITAT_POND, HABITAT_POND, HABITAT_POND, HABITAT_POND,
            HABITAT_POND, HABITAT_SEA, HABITAT_SEA, HABITAT_SEA, HABITAT_SEA, HABITAT_SEA,
            HABITAT_POND, HABITAT_SEA, HABITAT_SEA, HABITAT_POND, HABITAT_SEA, HABITAT_SEA,
            HABITAT_SEA, HABITAT_SEA, HABITAT_SEA, HABITAT_SEA, HABITAT_SEA, HABITAT_SEA
    };
    /** 各品级出现权重（池塘最高只能出史诗；海港可出到神话，受鱼竿/饵料/探鱼器加成）。 */
    private static final float[] TIER_WEIGHT_POND = {52f, 27f, 14f, 7f, 0f, 0f};
    private static final float[] TIER_WEIGHT_SEA = {36f, 27f, 18f, 11f, 5.2f, 2.8f};

    // ---- 鱼竿 / 钓鱼工具 / 饵料 ----
    public static final String[] ROD_NAMES = {"竹制鱼竿", "玻璃纤维鱼竿", "碳素鱼竿", "海神钓竿"};
    public static final String[] ROD_SHORT = {"竹竿", "玻纤竿", "碳素竿", "海神竿"};
    public static final int[] ROD_COSTS = {40, 220, 520, 1280};
    public static final int ROD_COST = 40; // 竹制鱼竿（兼容旧引用）
    public static final int[] ROD_BITE_BONUS_MS = {0, 500, 900, 1400};
    public static final float[] ROD_RARE_BONUS = {0f, 0.15f, 0.35f, 0.65f};
    public static final String[] ROD_DESCS = {"基础鱼竿 · 咬钩窗口2.3秒", "咬钩窗口+0.5秒 · 稀有率+15%",
            "咬钩窗口+0.9秒 · 稀有率+35%", "咬钩窗口+1.4秒 · 稀有率+65%"};

    public static final String[] BAIT_NAMES = {"红虫饵", "香腥面团饵", "活虾饵", "秘制龙王饵"};
    public static final int[] BAIT_PRICES = {5, 12, 25, 60};
    public static final int BAIT_COUNT = 4;
    public static final int[] BAIT_BITE_BONUS_MS = {400, 600, 900, 1200};
    public static final float[] BAIT_RARE_BONUS = {0.05f, 0.18f, 0.35f, 0.70f};
    public static final String[] BAIT_DESCS = {"窗口+0.4秒 · 稀有率+5%", "窗口+0.6秒 · 稀有率+18%",
            "窗口+0.9秒 · 稀有率+35%", "窗口+1.2秒 · 稀有率+70%"};
    public static final int BAIT_COST = 80; // 旧版高级鱼饵（兼容旧引用/旧存档迁移）

    public static final int TOOL_NET = 0, TOOL_FINDER = 1, TOOL_COOLER = 2;
    public static final String[] TOOL_NAMES = {"抄网", "探鱼器", "保温箱"};
    public static final int[] TOOL_COSTS = {120, 320, 260};
    public static final String[] TOOL_DESCS = {"咬钩收竿窗口+0.6秒", "稀有鱼概率额外+25%", "卖鱼金币+25%"};
    public static final int NET_BITE_BONUS_MS = 600;
    public static final float FINDER_RARE_BONUS = 0.25f;

    public static final int FISHING_IDLE = 0, FISHING_CAST = 1, FISHING_BITE = 2;
    public static final long BITE_WINDOW_MS = 2300;        // 基础咬钩收竿时间窗
    public static final long BAIT_BITE_WINDOW_MS = 3800;   // 旧版高级鱼饵窗口（兼容旧引用）

    // ---- 小镇商店（消耗品/设备，一次性买断） ----
    public static final int SPRINKLER_COST = 180;          // 自动浇水机：每天早晨自动浇满所有耕地

    // ---- 砍树 / 树苗 / 果树 / 灌木与浆果 ----
    public static final int AXE_COST = 50;                 // 斧子：一次性买断，可砍树，也可铲除灌木
    public static final String[] SAPLING_NAMES = {"树苗", "果树苗", "灌木种子"};
    public static final int[] SAPLING_COST = {25, 60, 35}; // 普通树苗 / 果树苗 / 灌木种子
    public static final int WOOD_SELL = 15;                // 木头回收价
    public static final int FRUIT_SELL = 50;               // 苹果回收价
    public static final String FRUIT_NAME = "苹果";
    public static final int CHOP_WOOD = 3;                 // 每砍一棵树获得木头数量
    public static final int COST_CHOP = 4, COST_PLANT_TREE = 1;
    public static final int TREE_NONE = 0, TREE_NORMAL = 1, TREE_FRUIT = 2;
    /** 种植树成长阶段：普通树 0树苗→1小树→2成材；果树 0树苗→1小树→2开花→3结果。 */
    public static final int TREE_STAGE_BLOOM = 2, TREE_STAGE_FRUIT = 3;

    /** 灌木：地图自带的野灌木或玩家用灌木种子种下；成熟后先开花、再结浆果。 */
    public static final String BERRY_NAME = "浆果";
    public static final int BERRY_SELL = 20;
    public static final int BUSH_HARVEST_BERRY = 2;        // 收获篮采一次得 2 颗浆果
    public static final int BUSH_CLEAR_BERRY = 2;          // 斧子铲除灌木得 2 颗浆果
    public static final int COST_PLANT_BUSH = 1, COST_CLEAR_BUSH = 3;
    public static final int BUSH_NONE = 0, BUSH_WILD = 1, BUSH_PLANTED = 2;
    /** 灌木阶段：0 幼苗 → 1 开花 → 2 结浆果（野灌木初始就是 2；采完回到 1，睡一觉再结果）。 */
    public static final int BUSH_STAGE_BLOOM = 1, BUSH_STAGE_FRUIT = 2;

    // ---- 饱食度 / 水桶 / 灶台 / 烹饪 / 菜肴 ----
    public static final int SATIETY_MAX = 100;
    /** 每流逝 24 游戏分钟饱食度 -1（一天约掉 50）；睡觉不恢复饱食度，只能靠吃菜。 */
    public static final int SATIETY_DRAIN_MINUTES = 24;
    public static final int BUCKET_COST = 60;              // 水桶：一次性买断，可在池塘边打清水
    public static final int STOVE_COST = 120;              // 灶台：一次性买断，摆在农场草地做饭
    public static final int LAMP_COST = 80;                // 路灯：可买多盏，摆在农场草地，夜晚照亮周围
    public static final int BUCKET_CAP = 5;                // 水桶容量：一次打满 5 份清水
    public static final int CHOP_FIREWOOD = 3;             // 每砍一棵树额外获得柴火×3
    public static final int COOK_FUEL_COST = 1;            // 每次开火消耗 1 份柴火
    public static final int COOK_RAW = 0, COOK_GOOD = 1, COOK_PERFECT = 2, COOK_BURNT = 3;
    /** 火候条：最左 0~10% 没熟，最右 90~100% 烧糊；中间 44~56% 是完美区。 */
    public static final float COOK_RAW_EDGE = 0.10f, COOK_BURNT_EDGE = 0.90f;
    public static final float COOK_PERFECT_LO = 0.44f, COOK_PERFECT_HI = 0.56f;

    // 隐藏效果：吃菜后限时生效
    public static final int BUFF_NONE = 0, BUFF_SPEED = 1, BUFF_STAMINA = 2, BUFF_FISH = 3;
    public static final String[] BUFF_NAMES = {"", "健走", "省力", "鱼运"};
    public static final int BUFF_COUNT = 4;

    // 食材 id：0..3 作物；10..33 鱼（10+鱼索引）；40 清水；41 苹果；42 浆果
    public static final int ING_FISH_BASE = 10, ING_WATER = 40, ING_APPLE = 41, ING_BERRY = 42;

    /** 10 道菜（配方不公开，由玩家在灶台自行摸索；数组按食材 id 升序存）。 */
    public static final int DISH_COUNT = 10;
    public static final String[] DISH_NAMES = {
            "萝卜清汤", "土豆浓汤", "草莓甜汤", "南瓜浓汤", "苹果炖鲤鱼",
            "土豆炖鲫鱼", "草莓烤虹鳟", "浆果鲈鱼汤", "南瓜炖黑鱼", "锦鲤苹果汤"
    };
    public static final int[] DISH_SATIETY = {42, 55, 45, 68, 72, 78, 82, 88, 95, 100};
    public static final int[] DISH_TIER = {R_COMMON, R_COMMON, R_GOOD, R_GOOD, R_GOOD, R_FINE, R_FINE, R_FINE, R_EPIC, R_LEGEND};
    public static final int[] DISH_BUFF_TYPE = {
            BUFF_STAMINA, BUFF_STAMINA, BUFF_SPEED, BUFF_STAMINA, BUFF_SPEED,
            BUFF_STAMINA, BUFF_SPEED, BUFF_FISH, BUFF_STAMINA, BUFF_FISH
    };
    public static final float[] DISH_BUFF_POWER = {0.25f, 0.30f, 0.25f, 0.35f, 0.30f, 0.35f, 0.35f, 0.30f, 0.40f, 0.40f};
    public static final int[] DISH_BUFF_MIN = {240, 300, 300, 360, 360, 420, 420, 420, 480, 600};
    public static final String[] DISH_CLUES = {
            "汤类 · 从最基础的搭配试起", "汤类 · 越煮越浓", "甜汤 · 试试酸酸甜甜的组合", "汤类 · 金黄色的暖汤",
            "炖菜 · 果香和鱼香", "炖菜 · 鱼和块茎作物", "烤鱼 · 酸甜果味点缀", "鱼汤 · 加一点浆果和清水",
            "炖菜 · 金色瓜类和黑鱼", "汤类 · 锦鲤的华丽搭配"
    };
    public static final int[][] DISH_RECIPES = {
            {0, ING_WATER},                          // 萝卜清汤
            {1, ING_WATER},                          // 土豆浓汤
            {2, ING_WATER},                          // 草莓甜汤
            {3, ING_WATER},                          // 南瓜浓汤
            {ING_FISH_BASE + 1, ING_APPLE},          // 苹果炖鲤鱼
            {1, ING_FISH_BASE + 0},                  // 土豆炖鲫鱼
            {2, ING_FISH_BASE + 3},                  // 草莓烤虹鳟
            {ING_FISH_BASE + 2, ING_WATER, ING_BERRY}, // 浆果鲈鱼汤
            {3, ING_FISH_BASE + 11},                 // 南瓜炖黑鱼
            {ING_FISH_BASE + 4, ING_WATER, ING_APPLE}  // 锦鲤苹果汤
    };
    /** 非固定配方搭配里，约 10% 会煮成不知名糊糊：能垫饱肚子，但没有隐藏效果，也不进菜肴图鉴。 */
    public static final String MUSH_NAME = "不知名糊糊";
    public static final int MUSH_SATIETY = 35;
    public static final int COOK_RESULT_MUSH = -2;
    /** 任意搭配（非固定配方、非糊糊）会做出一整道该组合专属的自创菜，而不是套用上面 10 道经典菜。 */
    public static final int COOK_RESULT_CUSTOM = -3;
    public static final int MUSH_CHANCE_DENOM = 10;

    /** 自创菜（由一组 1–3 样食材决定，名字/饱食度/品级/隐藏效果都由组合唯一确定）。 */
    public static class CustomDishInfo {
        public String key;       // 排序后的食材 id 用逗号连接，如 "0,1,40"
        public String name;      // 组合专属菜名，例如「鲜鱼汤·土豆鲫鱼」
        public int satiety;
        public int tier;
        public int buffType;
        public float buffPower;
        public int buffMin;
        public boolean soup;
    }

    /** 玩家已发现/持有的自创菜记录。 */
    public static class CustomDishEntry {
        public String key;
        public int stock;   // 食物袋里还有几份
        public int cooked;  // 累计成功做过几次（>0 即已记入自创菜图鉴）
    }

    /** 任意搭配的开火结果分类。 */
    public static class CookOutcome {
        public int kind;          // 0 = 固定配方经典菜；COOK_RESULT_MUSH；COOK_RESULT_CUSTOM
        public int fixedDish = -1; // kind==0 时有效
        public String customKey;   // kind==COOK_RESULT_CUSTOM 时有效
    }

    // 农场与港口两张 24×24 地图各自常驻；base/blockKind 指向当前所在地图（zone）。
    public final int[][] farmBase = new int[H][W];
    public final char[][] farmBlockKind = new char[H][W];
    public final int[][] harborBase = new int[H][W];
    public final char[][] harborBlockKind = new char[H][W];
    public int[][] base = farmBase;
    public char[][] blockKind = farmBlockKind;
    public int zone = ZONE_FARM;
    public final boolean[][] watered = new boolean[H][W];
    public final int[][] cropType = new int[H][W];     // -1 = 无作物
    public final int[][] cropProgress = new int[H][W]; // 已浇过水的天数
    /** 花圃：flowerType -1 = 无花，0..4 对应 FLOWER_NAMES；同样要浇水才会长。 */
    public final int[][] flowerType = new int[H][W];
    public final int[][] flowerProgress = new int[H][W];

    public int day = 1;
    public int money = 100;
    public int energy = ENERGY_MAX;
    public int energyMax = ENERGY_MAX;
    public boolean rain = false;
    public int affinity = 0;
    public final int[] seeds = {3, 1, 0, 0};
    public final int[] crops = {0, 0, 0, 0};
    public final int[] flowerSeeds = new int[FLOWER_COUNT];
    public final int[] flowers = new int[FLOWER_COUNT];
    /** 花束库存：key 是排好序的花索引（如 "0-2-2"），value 是几束。 */
    public final LinkedHashMap<String, Integer> bouquets = new LinkedHashMap<>();
    public int bouquetsGiven = 0;
    public int playerCol = 2, playerRow = 3;
    public int npcCol = 4, npcRow = 3;

    // ---- 小镇设备 / 树木 ----
    public boolean hasSprinkler = false;
    public boolean hasBait = false;
    public boolean hasAxe = false;
    public final int[] saplings = {0, 0, 0};         // 树苗 / 果树苗 / 灌木种子
    public int wood = 0, fruit = 0, berry = 0;       // 仓库里的木头 / 苹果 / 浆果
    /** 地图初始自带的树/灌木（被砍掉/铲除后靠存档里的列表记录，避免读档复原）。 */
    public final boolean[][] originalTree = new boolean[H][W];
    public final boolean[][] originalBush = new boolean[H][W];
    /** 玩家种下的树：0=无，TREE_NORMAL=普通树，TREE_FRUIT=果树。地图自带的树 treeKind=0。 */
    public final int[][] treeKind = new int[H][W];
    public final int[][] treeProgress = new int[H][W];
    /** 灌木：BUSH_NONE / BUSH_WILD（地图自带） / BUSH_PLANTED（玩家种下）；progress 0幼苗/1开花/2结浆果。 */
    public final int[][] bushKind = new int[H][W];
    public final int[][] bushProgress = new int[H][W];

    // ---- 饱食度 / 烹饪 / 菜肴 ----
    public int satiety = SATIETY_MAX;
    public int satietyAcc = 0;
    public boolean hasBucket = false;
    public int water = 0, firewood = 0;               // 清水 / 柴火
    public int stoveStock = 0;                        // 还没摆出来的灶台数量
    public int stoveC = -1, stoveR = -1;              // 已摆放的灶台位置（-1 = 还没摆）
    public int lampStock = 0;                         // 背包里还没摆出来的路灯数量
    /** 已摆在农场上的路灯坐标（0 基 {c,r}），可以摆多盏。 */
    public final ArrayList<int[]> lamps = new ArrayList<>();
    public int swingStock = 0;                        // 背包里还没摆出来的秋千数量
    /** 已摆在农场上的秋千坐标（0 基 {c,r}），可以摆多个。 */
    public final ArrayList<int[]> swings = new ArrayList<>();
    /** 当前是否在室内：INSIDE_NONE / INSIDE_HOME（农舍）/ INSIDE_PARTNER（她的小屋）。 */
    public int inside = INSIDE_NONE;
    /** 农舍日记：每次睡觉记一条当天干了什么的简短统计，最新的在最前。 */
    public final ArrayList<String> diary = new ArrayList<>();
    // 当天行为统计（睡觉时写入日记后清零）
    public int dayTill = 0, dayWater = 0, dayPlant = 0, dayHarvest = 0, dayChop = 0, dayTree = 0;
    public int dayFish = 0, dayCook = 0, dayEat = 0, dayStartMoney = 100;
    private int lastGuideIdx = -1;
    /** 农舍书架上的一闪而过小攻略（点书架随机出一条，点床/桌子/门另有互动）。 */
    public static final String[] GUIDE_TIPS = {
            "去港口栈桥海钓，能钓到传说、神话级大鱼，比农场池塘的收获更大！",
            "作物要每天浇水才会长大；下雨天所有耕地会自动浇满，自动浇水机也能每天帮你浇。",
            "灶台里选 1～3 样食材任意搭配：约九成会做成这道组合专属的自创菜，剩下一成煮成糊糊。",
            "火候条最左是没熟、最右是烧糊；停在中间完美区出锅能拿双份！",
            "吃菜有隐藏效果：健走加速、省力省体力、鱼运加稀有鱼概率，效果都限时，注意倒计时。",
            "夜里地图会变黑，去小镇商店买路灯摆在路边，夜里灯下会亮起来。",
            "钓鱼前挂上饵料，再配上抄网、探鱼器、保温箱，稀有鱼更容易上钩。",
            "下雨天在户外走会「潮湿」，移动速度降低 15%；进屋里就不受影响。",
            "熬夜会扣体力上限，连续熬夜还会走路发虚变慢，记得早点回农舍睡觉。",
            "苹果和浆果能直接做菜，也能卖给小镇商店换金币；果树和灌木采完睡一觉又会再结。",
            "斧子既能砍树得木头和柴火，也能铲除灌木拿浆果；柴火是灶台开火必须的。",
            "空草地可以种树、果树和灌木；道路、耕地和小镇石板不能种，别浪费种子啦。",
            "花店在小镇广场西南角：买 5 种花种，种下后每天浇水，开花收进仓库就能花金币包成花束。",
            "花束任意搭配都能包（1～3 朵随便配），送给伴侣能涨好感；秋千可以自己荡，也能和她一起荡。"
    };
    public final int[] dishes = new int[DISH_COUNT];  // 做好的经典菜库存
    public final int[] dishCooked = new int[DISH_COUNT]; // 经典菜累计成功做过次数（>0 即图鉴已发现）
    /** 任意搭配做出来的自创菜：按发现顺序保存，key 对应组合（排序后的食材 id）。 */
    public final LinkedHashMap<String, CustomDishEntry> customDishes = new LinkedHashMap<>();
    public int mush = 0;                              // 不知名糊糊库存（回饱食、无特效、不进图鉴）
    public final int[] buffMin = new int[BUFF_COUNT]; // 各隐藏效果剩余游戏分钟
    public final float[] buffPower = new float[BUFF_COUNT];

    // ---- 时间系统 ----
    /** 当天已过的分钟数：06:00 = 360，24:00 = 1440，次日 02:00 = 1560。 */
    public int clockMin = DAY_START_MIN;
    private long clockAnchorMs = 0;
    private boolean clockStarted = false;
    /** 到达 02:00 时置 true，画面层通知 Activity 执行强制昏睡。 */
    public boolean collapsePending = false;
    /** 连续熬夜天数（>=24:00 才睡或昏睡 +1；早睡清零）。 */
    public int lateStreak = 0;

    // ---- 钓鱼状态 / 渔具 / 鱼篓 / 图鉴 ----
    public boolean hasRod = false;
    public int rodTier = 0;                                  // 已拥有鱼竿的最高等级 0..3
    public boolean hasLandingNet = false, hasFishFinder = false, hasCooler = false;
    public final int[] baits = new int[BAIT_COUNT];          // 4 种饵料库存（按份消耗）
    public int selectedBait = -1;                            // -1 不挂饵，0..3 对应 BAIT_NAMES
    public final int[] fish = new int[FISH_NAMES.length];    // 鱼篓（卖出会减少）
    public final int[] fishCaught = new int[FISH_NAMES.length]; // 图鉴累计钓到次数（卖出不减）
    public int fishState = FISHING_IDLE;
    public long fishBiteAtMs = 0, fishEscapeAtMs = 0;
    public long fishBiteWindowMs = BITE_WINDOW_MS;
    public int fishCaughtType = -1;
    public int fishCastRod = 0, fishCastBait = -1;
    public float fishCastBoost = 0f;

    private final Random rnd = new Random();

    public FarmGame() {
        init();
    }

    private void init() {
        zone = ZONE_FARM;
        base = farmBase;
        blockKind = farmBlockKind;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                farmBase[r][c] = GRASS;
                farmBlockKind[r][c] = BK_NONE;
                watered[r][c] = false;
                cropType[r][c] = -1;
                cropProgress[r][c] = 0;
                flowerType[r][c] = -1;
                flowerProgress[r][c] = 0;
                originalTree[r][c] = false;
                treeKind[r][c] = TREE_NONE;
                treeProgress[r][c] = 0;
                originalBush[r][c] = false;
                bushKind[r][c] = BUSH_NONE;
                bushProgress[r][c] = 0;
            }
        }
        for (int i = 0; i < fish.length; i++) { fish[i] = 0; fishCaught[i] = 0; }
        for (int i = 0; i < baits.length; i++) baits[i] = 0;
        for (int i = 0; i < dishes.length; i++) { dishes[i] = 0; dishCooked[i] = 0; }
        customDishes.clear();
        mush = 0;
        for (int i = 0; i < buffMin.length; i++) { buffMin[i] = 0; buffPower[i] = 0f; }
        satiety = SATIETY_MAX;
        satietyAcc = 0;
        hasBucket = false;
        water = 0;
        firewood = 0;
        stoveStock = 0;
        stoveC = -1; stoveR = -1;
        lampStock = 0;
        lamps.clear();
        swingStock = 0;
        swings.clear();
        for (int i = 0; i < FLOWER_COUNT; i++) { flowerSeeds[i] = 0; flowers[i] = 0; }
        bouquets.clear();
        bouquetsGiven = 0;
        inside = INSIDE_NONE;
        diary.clear();
        dayTill = dayWater = dayPlant = dayHarvest = dayChop = dayTree = 0;
        dayFish = dayCook = dayEat = 0;
        dayStartMoney = 100;
        // 24×24 农场小镇：左上角农舍与她的小屋紧挨着，右上角大池塘（西岸渡口码头），右下角小镇广场（商店/旅馆/民居/喷泉）
        fillBlock(1, 1, 2, 2, BK_HOUSE);         // 农舍：列2-3，行2-3
        fillBlock(3, 1, 2, 2, BK_COTTAGE);       // 她的小屋：列4-5，行2-3（和农舍并排紧挨）
        for (int r = POND_R0; r <= POND_R1; r++) for (int c = POND_C0; c <= POND_C1; c++) base[r][c] = WATER; // 大池塘：列16-23，行2-5
        // 渡口码头：大池塘西岸（列16-17，行3-4），北侧主路走到头就到，点它坐船去港口
        fillBlock(HARBOR_C, HARBOR_R, 2, 2, BK_HARBOR);
        // 小镇广场（列14-23，行15-21）：北侧一排三栋建筑，广场中间喷泉
        fillBlock(14, 14, 2, 2, BK_INN);          // 小镇旅馆：列15-16，行15-16
        fillBlock(18, 14, 2, 2, BK_SHOP);         // 小镇商店：列19-20，行15-16
        fillBlock(21, 14, 2, 2, BK_TOWNHOUSE);    // 小镇民居：列22-23，行15-16
        fillBlock(17, 17, 2, 2, BK_FOUNTAIN);     // 广场喷泉：列18-19，行18-19
        fillBlock(FLOWERSHOP_C, FLOWERSHOP_R, 2, 2, BK_FLOWERSHOP); // 花店：广场西南角（列15-16，行18-19）
        int[][] trees = {
                {8, 0}, {13, 1}, {23, 5}, {10, 6}, {18, 7}, {14, 8}, {21, 9}, {7, 9}, {10, 13}, {16, 11},
                {2, 13}, {8, 15}, {2, 18}, {9, 19}, {23, 12}, {2, 22}, {7, 22}, {15, 22}, {19, 22}, {22, 22}
        };
        for (int[] t : trees) {
            base[t[1]][t[0]] = BLOCK;
            blockKind[t[1]][t[0]] = BK_TREE;
            originalTree[t[1]][t[0]] = true;
        }
        // 地图自带的灌木（之前只是地面装饰，现在变成可采集/铲除的真实灌木；初始已结满浆果）
        int[][] bushes = {
                {6, 6}, {15, 7}, {2, 9}, {19, 10}, {9, 9}, {6, 14},
                {10, 17}, {14, 12}, {20, 11}, {2, 20}, {10, 22}, {17, 23}
        };
        for (int[] b : bushes) {
            base[b[1]][b[0]] = BLOCK;
            blockKind[b[1]][b[0]] = BK_BUSH;
            originalBush[b[1]][b[0]] = true;
            bushKind[b[1]][b[0]] = BUSH_WILD;
            bushProgress[b[1]][b[0]] = BUSH_STAGE_FRUIT;
        }
        initHarborMap();
        playerCol = 2;
        playerRow = 3;
        npcCol = 4;
        npcRow = 3;
        hasSprinkler = false;
        hasBait = false;
        hasAxe = false;
        hasRod = false;
        rodTier = 0;
        hasLandingNet = false;
        hasFishFinder = false;
        hasCooler = false;
        selectedBait = -1;
        fishCastRod = 0;
        fishCastBait = -1;
        fishCastBoost = 0f;
        fishCaughtType = -1;
        saplings[0] = 0;
        saplings[1] = 0;
        saplings[2] = 0;
        wood = 0;
        fruit = 0;
        berry = 0;
        fishBiteWindowMs = BITE_WINDOW_MS;
        clockMin = DAY_START_MIN;
        clockStarted = false;
        clockAnchorMs = 0;
        collapsePending = false;
        lateStreak = 0;
        energyMax = ENERGY_MAX;
        energy = ENERGY_MAX;
        dayStartMoney = money;
    }

    /** 港口海图（24×24）：四周海水，西侧石岸小岛（渔具店建在岛上）+ 木栈桥 + 回农场的小船。 */
    private void initHarborMap() {
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                harborBase[r][c] = WATER;
                harborBlockKind[r][c] = BK_NONE;
            }
        }
        // 西侧小岛（1 基：列 5-10，行 13-18）：石砌岸边的草地，渔具店建在岛上而不是漂在水上
        for (int r = ISLAND_R0; r <= ISLAND_R1; r++) {
            for (int c = ISLAND_C0; c <= ISLAND_C1; c++) harborBase[r][c] = GRASS;
        }
        // 木栈桥平台（1 基：列 9-16，行 19-22）与伸向海里的栈道（1 基：列 11-14，行 15-18）；栈道/平台和小岛东南角相接
        for (int r = 18; r <= 21; r++) for (int c = 8; c <= 15; c++) harborBase[r][c] = DOCK;
        for (int r = 14; r <= 17; r++) for (int c = 10; c <= 13; c++) harborBase[r][c] = DOCK;
        // 港口渔具店（1 基：列 9-10，行 16-17）盖在小岛东侧，门口石板直通栈道
        fillHarborBlock(FISHSHOP_C, FISHSHOP_R, 2, 2, BK_FISHSHOP);
        // 回农场的小船（1 基：列 7-8，行 20-21，停在栈桥平台西侧水面）
        fillHarborBlock(BOAT_C, BOAT_R, 2, 2, BK_BOAT);
    }

    /** 这一格是不是港口小岛/渔具店占的陆地（画面层用来画草地/石岸，而不是水面）。 */
    public boolean isHarborLand(int c, int r) {
        if (!inBounds(c, r)) return false;
        int b = harborBase[r][c];
        return b == GRASS || (b == BLOCK && harborBlockKind[r][c] == BK_FISHSHOP);
    }

    /** 按品级取鱼种索引（同品级排在同一页，页内按售价从低到高）。 */
    public static int[] fishIndicesByRarity(int rarity) {
        int n = 0;
        for (int i = 0; i < FISH_RARITY.length; i++) if (FISH_RARITY[i] == rarity) n++;
        int[] ids = new int[n];
        int k = 0;
        for (int i = 0; i < FISH_RARITY.length; i++) if (FISH_RARITY[i] == rarity) ids[k++] = i;
        for (int i = 1; i < n; i++) {
            int v = ids[i], j = i - 1;
            while (j >= 0 && (FISH_PRICE[ids[j]] > FISH_PRICE[v]
                    || (FISH_PRICE[ids[j]] == FISH_PRICE[v] && ids[j] > v))) {
                ids[j + 1] = ids[j];
                j--;
            }
            ids[j + 1] = v;
        }
        return ids;
    }

    private void fillHarborBlock(int c0, int r0, int w, int h, char kind) {
        for (int r = r0; r < r0 + h; r++) {
            for (int c = c0; c < c0 + w; c++) {
                harborBase[r][c] = BLOCK;
                harborBlockKind[r][c] = kind;
            }
        }
    }

    public boolean inHarbor() { return zone == ZONE_HARBOR; }
    public int[][] farmBaseMap() { return farmBase; }
    public char[][] farmBlockKindMap() { return farmBlockKind; }

    /** 切换当前地图（读档用；不改角色坐标）。 */
    public void applyZoneForLoad(int z) {
        zone = z == ZONE_HARBOR ? ZONE_HARBOR : ZONE_FARM;
        base = zone == ZONE_HARBOR ? harborBase : farmBase;
        blockKind = zone == ZONE_HARBOR ? harborBlockKind : farmBlockKind;
        if (zone == ZONE_HARBOR) inside = INSIDE_NONE;
    }

    public boolean isIndoor() { return inside != INSIDE_NONE; }
    public boolean isInHome() { return inside == INSIDE_HOME; }
    public boolean isInPartnerRoom() { return inside == INSIDE_PARTNER; }
    /** 玩家此刻是否淋在雨里（室内不算；港口/农场户外都算）。 */
    public boolean isRainingOnPlayer() { return rain && inside == INSIDE_NONE; }
    /** 雨天户外会潮湿：移速 -15%；进到任何屋子里都不潮湿。 */
    public boolean isWet() { return isRainingOnPlayer(); }
    public String wetStatusText() { return isWet() ? "潮湿（移速-15%）" : "干爽"; }

    /** 进入自己的农舍（只能从农场、且没在钓鱼时进）。返回 null 表示成功，否则是原因。 */
    public String enterHome() {
        if (zone != ZONE_FARM) return "先坐船回农场才能进屋";
        if (inside == INSIDE_HOME) return null;
        if (inside == INSIDE_PARTNER) { inside = INSIDE_HOME; return null; }
        if (fishState != FISHING_IDLE) return "先把鱼竿收起来再进屋吧";
        inside = INSIDE_HOME;
        return null;
    }

    /** 进入她的小屋（里面只能看看，没有床/日记/书架攻略这些功能）。 */
    public String enterPartnerRoom() {
        if (zone != ZONE_FARM) return "先坐船回农场才能进屋";
        if (inside == INSIDE_PARTNER) return null;
        if (inside == INSIDE_HOME) { inside = INSIDE_PARTNER; return null; }
        if (fishState != FISHING_IDLE) return "先把鱼竿收起来再进屋吧";
        inside = INSIDE_PARTNER;
        return null;
    }

    /** 从屋里点门出来：回到屋外的门口（农舍门口列3行4，她的小屋门口列5行4，1 基显示）。 */
    public void leaveInterior() {
        if (inside == INSIDE_HOME) { playerCol = 2; playerRow = 3; }
        else if (inside == INSIDE_PARTNER) { playerCol = 4; playerRow = 3; }
        inside = INSIDE_NONE;
    }

    /** 点书架随机弹一条一闪而过的攻略知识（尽量不连续重复同一条）。 */
    public String nextGuideTip() {
        if (GUIDE_TIPS.length == 0) return "";
        if (GUIDE_TIPS.length == 1) return GUIDE_TIPS[0];
        int i = rnd.nextInt(GUIDE_TIPS.length);
        if (i == lastGuideIdx) i = (i + 1 + rnd.nextInt(GUIDE_TIPS.length - 1)) % GUIDE_TIPS.length;
        lastGuideIdx = i;
        return GUIDE_TIPS[i];
    }

    // ---- 地图光线：随游戏时钟流动（清晨鱼肚白 → 正午最亮 → 黄昏光线变黄 → 夜晚变黑） ----
    private static float smooth01(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    /** 阳光强度 0..1（19:00 后为 0；06:00–07:00 由鱼肚白过渡到正常亮光，07:00–16:00 白天正常最亮，16:00–19:00 渐暗）。 */
    public float sunlightStrength() {
        int m = clockMin;
        if (m < 6 * 60 || m >= 19 * 60) return 0f;
        if (m < 7 * 60) return 0.45f + 0.55f * smooth01((m - 360) / 60f);
        if (m < 16 * 60) return 1f;
        return 1f - smooth01((m - 960) / 180f) * 0.95f;
    }

    /**
     * 清晨「鱼肚白」程度 0..1：只在 06:00–07:00 出现。
     * 06:00–06:30 最明显（偏冷淡白），06:30–07:00 渐退，07:00 起恢复正常的白天光。
     */
    public float dawnPale() {
        int m = clockMin;
        if (m < 6 * 60 || m >= 7 * 60) return 0f;
        if (m < 6 * 60 + 30) return 1f;
        return 1f - smooth01((m - 390) / 30f);
    }

    /** 阳光暖黄程度 0..1：清晨 06:00–07:00 偏冷（约 0.06）、07:00 起回到正常中性光（约 0.10）、午后转暖、17:30–18:00 最黄，入夜褪去。 */
    public float sunlightWarmth() {
        int m = clockMin;
        if (m < 7 * 60) return 0.06f;
        if (m < 15 * 60) return 0.10f + 0.06f * smooth01((m - 540) / 360f);
        if (m < 16 * 60 + 30) return 0.16f + 0.30f * smooth01((m - 900) / 90f);
        if (m < 17 * 60 + 45) return 0.46f + 0.50f * smooth01((m - 990) / 75f);
        if (m < 19 * 60) return 0.96f - 0.55f * smooth01((m - 1065) / 75f);
        return 0f;
    }

    /** 夜晚黑暗程度 0..1：18:15 起才渐暗（让黄昏的金黄留得住），19:00 入夜，22:00 后很黑，凌晨 2:00 最暗。 */
    public float nightDarkness() {
        int m = clockMin;
        if (m < 18 * 60 + 15) return 0f;
        if (m < 19 * 60) return 0.40f * smooth01((m - 1095) / 45f);
        if (m < 20 * 60 + 30) return 0.40f + 0.18f * smooth01((m - 1140) / 90f);
        if (m < 22 * 60) return 0.58f + 0.12f * smooth01((m - 1230) / 90f);
        if (m < 24 * 60) return 0.70f + 0.08f * smooth01((m - 1320) / 120f);
        return 0.78f + 0.06f * smooth01((m - 1440) / 120f);
    }

    /** 从农场大池塘西岸渡口码头坐船去海港（玩家与她一起到码头）。 */
    public void enterHarbor() {
        applyZoneForLoad(ZONE_HARBOR);
        cancelFishing();
        playerCol = 11; playerRow = 19; // 栈桥平台上
        npcCol = 12; npcRow = 19;
    }

    /** 从港口坐小船回农场（落在池塘渡口码头西侧的北侧主路东头）。 */
    public void leaveHarbor() {
        applyZoneForLoad(ZONE_FARM);
        cancelFishing();
        playerCol = HARBOR_RETURN_C; playerRow = HARBOR_RETURN_R;
        npcCol = 4; npcRow = 3;
    }

    /** 小镇广场石板区域（列 13–22，行 14–20，0 基）——画面层铺石板，不种地。 */
    public boolean isTownTile(int c, int r) {
        return c >= 13 && c <= 22 && r >= 14 && r <= 20;
    }

    /** 地图上的土路（与画面层共用同一套规则）：道路可以走，但不能开垦、不能种树。 */
    public boolean isRoad(int c, int r) {
        if (r == 3 && c >= 1 && c <= 14) return true;      // 北侧主路
        if (c == 4 && r >= 3 && r <= 21) return true;      // 西侧主路
        if (r == 11 && c >= 4 && c <= 12) return true;     // 中部横路
        if (c == 12 && r >= 3 && r <= 21) return true;     // 去小镇的路
        if (r == 21 && c >= 4 && c <= 12) return true;     // 南侧横路
        return false;
    }

    /** 这一格是不是树（地图自带的树或玩家种的树都算）。 */
    public boolean isTree(int c, int r) {
        return inBounds(c, r) && base[r][c] == BLOCK && blockKind[r][c] == BK_TREE;
    }

    /** 这一格是不是玩家种下的树。 */
    public boolean isPlantedTree(int c, int r) {
        return isTree(c, r) && treeKind[r][c] > 0;
    }

    /** 这一格是不是玩家种下的果树。 */
    public boolean isFruitTree(int c, int r) {
        return isTree(c, r) && treeKind[r][c] == TREE_FRUIT;
    }

    /** 果树是否已经结果、可以摘苹果。 */
    public boolean fruitReady(int c, int r) {
        return isTree(c, r) && treeKind[r][c] == TREE_FRUIT && treeProgress[r][c] >= TREE_STAGE_FRUIT;
    }

    /** 这一格是不是灌木（地图自带或玩家种下的都算）。 */
    public boolean isBush(int c, int r) {
        return inBounds(c, r) && base[r][c] == BLOCK && blockKind[r][c] == BK_BUSH;
    }

    /** 这一格是不是摆好的灶台（只能摆在农场草地）。 */
    public boolean isStove(int c, int r) {
        return inBounds(c, r) && base[r][c] == BLOCK && blockKind[r][c] == BK_STOVE;
    }

    /** 这一格是不是玩家用灌木种子种下的灌木。 */
    public boolean isPlantedBush(int c, int r) {
        return isBush(c, r) && bushKind[r][c] == BUSH_PLANTED;
    }

    /** 灌木是否已经结浆果、可以采集。 */
    public boolean bushReady(int c, int r) {
        return isBush(c, r) && bushProgress[r][c] >= BUSH_STAGE_FRUIT;
    }

    /** 灌木当前阶段文字（给提示/状态/AI 用）。 */
    public String bushStageText(int c, int r) {
        if (!isBush(c, r)) return "无";
        int prog = bushProgress[r][c];
        boolean wild = bushKind[r][c] != BUSH_PLANTED;
        if (prog <= 0) return "灌木苗";
        if (prog == 1) return wild ? "开花中（采过了，睡一觉再结浆果）" : "开花中";
        return "已结浆果（可采集）";
    }

    /** 树当前阶段文字（给提示/状态/AI 用）。 */
    public String treeStageText(int c, int r) {
        if (!isTree(c, r)) return "无";
        int tk = treeKind[r][c], prog = treeProgress[r][c];
        if (tk == TREE_FRUIT) {
            if (prog <= 0) return "果树苗";
            if (prog == 1) return "小果树";
            if (prog == TREE_STAGE_BLOOM) return "开花中";
            return "已结果（可摘" + FRUIT_NAME + "）";
        }
        if (tk == TREE_NORMAL) {
            if (prog <= 0) return "树苗";
            if (prog == 1) return "小树";
            return "已成材（可砍）";
        }
        return "大树（可砍）";
    }

    /** 收获/摘果后显示的名字。 */
    public String harvestNameAt(int c, int r) {
        if (!inBounds(c, r)) return "作物";
        if (isBush(c, r)) return BERRY_NAME;
        if (isTree(c, r)) return treeKind[r][c] == TREE_FRUIT ? FRUIT_NAME : "树";
        int ft = flowerType[r][c];
        if (ft >= 0 && ft < FLOWER_COUNT) return FLOWER_NAMES[ft];
        int t = cropType[r][c];
        return t >= 0 ? CROP_NAMES[t] : "作物";
    }

    private void fillBlock(int c0, int r0, int w, int h, char kind) {
        for (int r = r0; r < r0 + h; r++) {
            for (int c = c0; c < c0 + w; c++) {
                base[r][c] = BLOCK;
                blockKind[r][c] = kind;
            }
        }
    }

    public boolean inBounds(int c, int r) {
        return c >= 0 && c < W && r >= 0 && r < H;
    }

    public boolean cropMature(int c, int r) {
        int t = cropType[r][c];
        return t >= 0 && cropProgress[r][c] >= GROW_DAYS[t];
    }

    public int remainingDays(int c, int r) {
        int ft = flowerType[r][c];
        if (ft >= 0 && ft < FLOWER_COUNT) return Math.max(0, FLOWER_DAYS[ft] - flowerProgress[r][c]);
        int t = cropType[r][c];
        if (t < 0) return 0;
        return Math.max(0, GROW_DAYS[t] - cropProgress[r][c]);
    }

    // ======================= 种子 / 花卉 通用小工具 =======================

    public static boolean isFlowerSeed(int type) {
        return type >= CROP_NAMES.length && type < SEED_TYPES;
    }

    public static String seedName(int type) {
        if (isFlowerSeed(type)) return FLOWER_NAMES[type - CROP_NAMES.length] + "种子";
        return type >= 0 && type < CROP_NAMES.length ? CROP_NAMES[type] + "种子" : "种子";
    }

    public static String seedShortName(int type) {
        if (isFlowerSeed(type)) return FLOWER_NAMES[type - CROP_NAMES.length];
        return type >= 0 && type < CROP_NAMES.length ? CROP_NAMES[type] : "种子";
    }

    public static int seedDays(int type) {
        if (isFlowerSeed(type)) return FLOWER_DAYS[type - CROP_NAMES.length];
        return GROW_DAYS[Math.max(0, Math.min(GROW_DAYS.length - 1, type))];
    }

    public static int seedCost(int type) {
        if (isFlowerSeed(type)) return FLOWER_SEED_COST[type - CROP_NAMES.length];
        return SEED_COST[Math.max(0, Math.min(SEED_COST.length - 1, type))];
    }

    public static int seedSellPrice(int type) {
        if (isFlowerSeed(type)) return FLOWER_SELL_PRICE[type - CROP_NAMES.length];
        return SELL_PRICE[Math.max(0, Math.min(SELL_PRICE.length - 1, type))];
    }

    public int seedCount(int type) {
        if (isFlowerSeed(type)) return flowerSeeds[type - CROP_NAMES.length];
        return type >= 0 && type < seeds.length ? seeds[type] : 0;
    }

    public boolean hasFlower(int c, int r) {
        return inBounds(c, r) && flowerType[r][c] >= 0;
    }

    public boolean flowerReady(int c, int r) {
        int ft = inBounds(c, r) ? flowerType[r][c] : -1;
        return ft >= 0 && ft < FLOWER_COUNT && flowerProgress[r][c] >= FLOWER_DAYS[ft];
    }

    public String flowerStageText(int c, int r) {
        int ft = inBounds(c, r) ? flowerType[r][c] : -1;
        if (ft < 0 || ft >= FLOWER_COUNT) return "无";
        int p = flowerProgress[r][c];
        if (p <= 0) return "花苗";
        if (p < FLOWER_DAYS[ft]) return "花苞（还需浇水 " + (FLOWER_DAYS[ft] - p) + " 天）";
        return "开花啦（可收获）";
    }

    // ======================= 时间 / 昼夜 / 熬夜 =======================

    /** 开始/重新锚定时钟（画面第一次运行、从后台回来时调用）。 */
    public void startClock(long realNowMs) {
        clockAnchorMs = realNowMs;
        clockStarted = true;
    }

    /** 暂停时钟（Activity onPause 时调用，避免切后台回来直接跳到凌晨 2 点）。 */
    public void pauseClock() {
        clockStarted = false;
    }

    /** 读档后重置运行态时钟（保留已保存的 clockMin / day）。 */
    public void resetClockRuntime() {
        clockAnchorMs = 0;
        clockStarted = false;
        collapsePending = false;
    }

    /**
     * 推进时钟。返回 1 表示刚到达凌晨 2:00、触发强制昏睡；0 表示正常。
     * 时间只增不减，所以就算不睡觉也会走到天黑。
     */
    public int updateClock(long realNowMs) {
        if (!clockStarted) {
            startClock(realNowMs);
            return 0;
        }
        if (collapsePending) return 0;
        long msPerMin = Math.max(100L, Math.round(MS_PER_GAME_MINUTE / Math.max(0.25f, clockScale)));
        long elapsed = realNowMs - clockAnchorMs;
        if (elapsed < msPerMin) return 0;
        long adv = elapsed / msPerMin;
        clockAnchorMs += adv * msPerMin;
        clockMin += (int) adv;
        advanceBodyMinutes((int) adv);
        if (clockMin >= SLEEP_LIMIT_MIN) {
            clockMin = SLEEP_LIMIT_MIN;
            collapsePending = true;
            return 1;
        }
        return 0;
    }

    /** 推进饱食度消耗与菜肴隐藏效果倒计时（分钟）。 */
    public void advanceBodyMinutes(int adv) {
        if (adv <= 0) return;
        for (int b = 1; b < BUFF_COUNT; b++) {
            if (buffMin[b] > 0) {
                buffMin[b] = Math.max(0, buffMin[b] - adv);
                if (buffMin[b] == 0) buffPower[b] = 0f;
            }
        }
        if (satiety > 0) {
            satietyAcc += adv;
            int loss = satietyAcc / SATIETY_DRAIN_MINUTES;
            if (loss > 0) {
                satiety = Math.max(0, satiety - loss);
                satietyAcc %= SATIETY_DRAIN_MINUTES;
            }
        } else {
            satietyAcc = 0;
        }
    }

    public static String formatMinute(int min) {
        int m = ((min % 1440) + 1440) % 1440;
        int hh = m / 60, mm = m % 60;
        return (hh < 10 ? "0" : "") + hh + ":" + (mm < 10 ? "0" : "") + mm;
    }

    public String clockText() {
        return formatMinute(clockMin);
    }

    /** 当前时段：清晨 / 白天 / 黄昏 / 夜晚 / 深夜。 */
    public String phaseName() {
        if (clockMin < 8 * 60) return "清晨";
        if (clockMin < 17 * 60) return "白天";
        if (clockMin < 19 * 60) return "黄昏";
        if (clockMin < 24 * 60) return "夜晚";
        return "深夜";
    }

    public boolean isLateNight() {
        return clockMin >= LATE_SLEEP_MIN;
    }

    /** 移速倍率：熬夜发虚变慢，饿到 0 更慢；「健走」隐藏效果会加速。 */
    public float moveSpeedFactor() {
        float f = 1f;
        if (lateStreak >= 3) f *= 0.78f;
        else if (lateStreak >= 2) f *= 0.85f;
        if (satiety <= 0) f *= 0.85f;
        if (isWet()) f *= 1f - WET_SPEED_PENALTY;
        if (buffMin[BUFF_SPEED] > 0 && buffPower[BUFF_SPEED] > 0f) f *= 1f + buffPower[BUFF_SPEED];
        return f;
    }

    /** 干活/钓鱼的体力消耗：受「省力」隐藏效果影响。 */
    public int energyCost(int base) {
        if (base <= 0) return 0;
        if (buffMin[BUFF_STAMINA] > 0 && buffPower[BUFF_STAMINA] > 0f) {
            return Math.max(1, Math.round(base * (1f - buffPower[BUFF_STAMINA])));
        }
        return base;
    }

    /** 饿到 0 时不能干费体力的活；返回 null 表示不饿。 */
    private String starveCheck() {
        if (satiety <= 0) return "饿得没力气了，先打开「食物」吃点东西恢复饱食度";
        return null;
    }

    /** 熬夜惩罚说明（给 UI / 提示词用）。 */
    public String latePenaltySummary() {
        if (lateStreak <= 0) return "没熬夜，精神不错";
        String s = "连续熬夜" + lateStreak + "天：今天体力上限 " + energyMax + "/" + ENERGY_MAX;
        if (lateStreak >= 2) s += "，走路发虚变慢";
        return s;
    }

    // ======================= 行走 / 寻路 =======================

    /** 人和她可以站的格子：草地，或耕地（作物不挡路，站在作物上才能用交互键给脚下浇水/收获）。 */
    public boolean walkable(int c, int r) {
        if (!inBounds(c, r)) return false;
        int b = base[r][c];
        return b == GRASS || b == SOIL || b == DOCK;
    }

    private static final int[][] D4 = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

    /**
     * 四方向 BFS 最短路径（不含起点，含终点）。目标不可走或到不了返回 null；起点==终点返回空列表。
     */
    public List<int[]> findPath(int sc, int sr, int tc, int tr) {
        if (!inBounds(tc, tr) || !walkable(tc, tr)) return null;
        if (sc == tc && sr == tr) return new ArrayList<int[]>();
        int[][] prev = new int[H][W];
        for (int r = 0; r < H; r++) for (int c = 0; c < W; c++) prev[r][c] = -2;
        ArrayDeque<int[]> q = new ArrayDeque<int[]>();
        q.add(new int[]{sc, sr});
        prev[sr][sc] = -1;
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            for (int[] d : D4) {
                int nc = cur[0] + d[0], nr = cur[1] + d[1];
                if (!walkable(nc, nr) || prev[nr][nc] != -2) continue;
                prev[nr][nc] = cur[1] * W + cur[0];
                if (nc == tc && nr == tr) {
                    // 回溯
                    ArrayList<int[]> path = new ArrayList<int[]>();
                    int pc = tc, pr = tr;
                    while (!(pc == sc && pr == sr)) {
                        path.add(0, new int[]{pc, pr});
                        int p = prev[pr][pc];
                        pc = p % W;
                        pr = p / W;
                    }
                    return path;
                }
                q.add(new int[]{nc, nr});
            }
        }
        return null;
    }

    /**
     * 找一个能"站在旁边对着 (c,r) 干活"的格子（8 邻域里可走、且从 (fromC,fromR) 能走到、路最短的）。
     * 会避开 avoidC/avoidR（比如对方站着的格子）。
     */
    public int[] bestStandFor(int c, int r, int fromC, int fromR, int avoidC, int avoidR) {
        int[] best = null;
        List<int[]> bestPath = null;
        for (int dc = -1; dc <= 1; dc++) {
            for (int dr = -1; dr <= 1; dr++) {
                if (dc == 0 && dr == 0) continue;
                int nc = c + dc, nr = r + dr;
                if (!walkable(nc, nr)) continue;
                if (nc == avoidC && nr == avoidR) continue;
                List<int[]> p = findPath(fromC, fromR, nc, nr);
                if (p == null) continue;
                if (best == null || p.size() < bestPath.size()) {
                    best = new int[]{nc, nr};
                    bestPath = p;
                }
            }
        }
        return best;
    }

    /** 从 (sc,sr) 出发能走到的最近可走格（用于种树后自动从树下退开；起点本身不可走也能用）。 */
    public int[] nearestWalkableFrom(int sc, int sr) {
        int[] best = null;
        int bestD = Integer.MAX_VALUE;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (!walkable(c, r)) continue;
                if (c == sc && r == sr) continue;
                int d = Math.abs(c - sc) + Math.abs(r - sr);
                if (d >= bestD) continue;
                List<int[]> p = findPath(sc, sr, c, r);
                if (p == null) continue;
                best = new int[]{c, r};
                bestD = d;
            }
        }
        return best;
    }

    /** 池塘岸边能站着钓鱼的格子（与池塘 8 邻域相邻且可走），按离 (fromC,fromR) 的路程排序。 */
    public int[] bestPondStand(int fromC, int fromR, int avoidC, int avoidR) {
        int[] best = null;
        List<int[]> bestPath = null;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (!walkable(c, r)) continue;
                if (c == avoidC && r == avoidR) continue;
                if (!nearWater(c, r)) continue;
                List<int[]> p = findPath(fromC, fromR, c, r);
                if (p == null) continue;
                if (best == null || p.size() < bestPath.size()) {
                    best = new int[]{c, r};
                    bestPath = p;
                }
            }
        }
        return best;
    }

    public boolean nearWater(int c, int r) {
        for (int dc = -1; dc <= 1; dc++) {
            for (int dr = -1; dr <= 1; dr++) {
                if (dc == 0 && dr == 0) continue;
                if (inBounds(c + dc, r + dr) && base[r + dr][c + dc] == WATER) return true;
            }
        }
        return false;
    }

    // ======================= 农活：先 check（无副作用）再执行 =======================

    /** 找离 (c,r) 最近的一格海水/池水，用于浮标和水花落点（半径 3 内）。 */
    public int[] nearestWaterTile(int c, int r) {
        int bestC = -1, bestR = -1, bestD = Integer.MAX_VALUE;
        for (int dr = -3; dr <= 3; dr++) {
            for (int dc = -3; dc <= 3; dc++) {
                int nc = c + dc, nr = r + dr;
                if (!inBounds(nc, nr) || base[nr][nc] != WATER) continue;
                int d = dc * dc + dr * dr;
                if (d < bestD) { bestD = d; bestC = nc; bestR = nr; }
            }
        }
        if (bestC < 0) return new int[]{POND_TILE_C, POND_TILE_R};
        return new int[]{bestC, bestR};
    }

    public String checkTill(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (zone == ZONE_HARBOR) return "港口码头和海里不能开垦，回农场再锄地";
        if (base[r][c] == BLOCK || base[r][c] == WATER) return "这里不能开垦（是建筑/树/灌木/池塘）";
        if (base[r][c] == DOCK) return "码头木板不能开垦";
        if (isTownTile(c, r)) return "这里是小镇广场的石板地，不能开垦";
        if (isRoad(c, r)) return "这里是道路，不能开垦";
        if (base[r][c] == SOIL) return "这里已经开垦过了";
        if (base[r][c] != GRASS) return "这里不能开垦";
        int cost = energyCost(COST_TILL);
        if (energy < cost) return "体力不够了（锄地需要 " + cost + " 体力），请 rest 或等用户点睡觉";
        return null;
    }

    public String checkWater(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (base[r][c] != SOIL) return "这里不是耕地，要先 till 开垦";
        if (watered[r][c]) return "这块地今天已经浇过水了";
        int cost = energyCost(COST_WATER);
        if (energy < cost) return "体力不够了（浇水需要 " + cost + " 体力）";
        return null;
    }

    public String checkPlant(int c, int r, int type) {
        if (type < 0 || type >= SEED_TYPES) return "seed 必须在 0..8 之间（0萝卜 1土豆 2草莓 3南瓜 4玫瑰 5郁金香 6向日葵 7雏菊 8薰衣草）";
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (base[r][c] != SOIL) return "这里不是耕地，要先 till 开垦";
        if (cropType[r][c] >= 0) return "这块地已经种了" + CROP_NAMES[cropType[r][c]];
        if (flowerType[r][c] >= 0) return "这块地已经种了" + FLOWER_NAMES[flowerType[r][c]];
        if (seedCount(type) <= 0) return "仓库里没有" + seedName(type) + "了，去" + (isFlowerSeed(type) ? "花店" : "商店") + "买";
        int cost = energyCost(COST_PLANT);
        if (energy < cost) return "体力不够了（播种需要 " + cost + " 体力）";
        return null;
    }

    public String checkHarvest(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (isBush(c, r)) {
            int prog = bushProgress[r][c];
            if (prog <= 0) return "灌木苗还小，等它长大开花结浆果";
            if (prog == BUSH_STAGE_BLOOM) return "灌木正在开花，还没结浆果；睡一觉明天再来采";
            int cost = energyCost(COST_HARVEST);
            if (energy < cost) return "体力不够了（采浆果需要 " + cost + " 体力）";
            return null;
        }
        if (isTree(c, r)) {
            if (treeKind[r][c] == TREE_FRUIT) {
                int prog = treeProgress[r][c];
                if (prog < TREE_STAGE_BLOOM) return "果树还小，等它长大开花结果";
                if (prog == TREE_STAGE_BLOOM) return "果树正在开花，还没结果；睡一觉明天再来看看";
                int cost = energyCost(COST_HARVEST);
                if (energy < cost) return "体力不够了（摘果需要 " + cost + " 体力）";
                return null;
            }
            return "这是树，不能收获（成材后可以用斧子砍掉）";
        }
        int ft = flowerType[r][c];
        if (ft >= 0 && ft < FLOWER_COUNT) {
            if (flowerProgress[r][c] < FLOWER_DAYS[ft]) return "还没开花（还需浇水成长 " + remainingDays(c, r) + " 天）";
            int cost = energyCost(COST_HARVEST);
            if (energy < cost) return "体力不够了（收获需要 " + cost + " 体力）";
            return null;
        }
        int t = cropType[r][c];
        if (t < 0) return "这里没有作物";
        if (cropProgress[r][c] < GROW_DAYS[t]) return "还没成熟（还需浇水成长 " + remainingDays(c, r) + " 天）";
        int cost = energyCost(COST_HARVEST);
        if (energy < cost) return "体力不够了（收获需要 " + cost + " 体力）";
        return null;
    }

    /** 斧子砍树/铲除灌木检查：地图自带的大树/灌木可以直接砍；种下的树要成材（进度≥2）才能砍，种下的灌木随时可铲除。 */
    public String checkChop(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (isStove(c, r)) return "这是灶台，不能砍；点灶台打开面板可以收回灶台";
        if (!hasAxe) return "你还没有斧子，要先在商店花 " + AXE_COST + " 金买一把";
        if (isBush(c, r)) {
            int cost = energyCost(COST_CLEAR_BUSH);
            if (energy < cost) return "体力不够了（铲除灌木需要 " + cost + " 体力）";
            return null;
        }
        if (!isTree(c, r)) return "这里没有树或灌木";
        if (treeKind[r][c] > 0 && treeProgress[r][c] < TREE_STAGE_BLOOM) {
            return treeKind[r][c] == TREE_FRUIT ? "果树还小，等长大再砍" : "树苗还小，等它长大成材再砍";
        }
        int cost = energyCost(COST_CHOP);
        if (energy < cost) return "体力不够了（砍树需要 " + cost + " 体力）";
        return null;
    }

    /** 种树/种灌木检查：树苗和灌木种子只能种在草地（道路、石板、耕地、建筑/池塘/已有植物上都不行）。 */
    public String checkPlantSapling(int c, int r, int type) {
        if (type < 0 || type >= SAPLING_NAMES.length) return "type 必须是 0（树苗）、1（果树苗）或 2（灌木种子）";
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (zone == ZONE_HARBOR) return "港口不能种树或灌木，回农场草地再种";
        if (base[r][c] == DOCK) return "码头木板不能种树或灌木";
        if (base[r][c] == BLOCK) {
            if (isTree(c, r)) return "这里已经有一棵树了";
            if (isBush(c, r)) return "这里已经有一丛灌木了";
            if (isStove(c, r)) return "这里摆着灶台，换个空草地";
            return "这里是建筑，不能种树或灌木";
        }
        if (base[r][c] == WATER) return "池塘里不能种树或灌木";
        if (base[r][c] == SOIL) return "树苗/灌木种子要种在草地上，不能种在耕地里";
        if (isTownTile(c, r)) return "小镇广场的石板地不能种树或灌木";
        if (isRoad(c, r)) return "这里是道路，不能种树或灌木";
        if (saplings[type] <= 0) return "仓库里没有" + SAPLING_NAMES[type] + "了，去小镇商店买";
        int cost = type == 2 ? energyCost(COST_PLANT_BUSH) : energyCost(COST_PLANT_TREE);
        if (energy < cost) return "体力不够了（种" + (type == 2 ? "灌木" : "树") + "需要 " + cost + " 体力）";
        return null;
    }

    public String tryTill(int c, int r) {
        String e = checkTill(c, r);
        if (e != null) return e;
        base[r][c] = SOIL;
        watered[r][c] = false;
        energy = Math.max(0, energy - energyCost(COST_TILL));
        dayTill++;
        return null;
    }

    public String tryWater(int c, int r) {
        String e = checkWater(c, r);
        if (e != null) return e;
        watered[r][c] = true;
        energy = Math.max(0, energy - energyCost(COST_WATER));
        dayWater++;
        return null;
    }

    public String tryPlant(int c, int r, int type) {
        String e = checkPlant(c, r, type);
        if (e != null) return e;
        if (isFlowerSeed(type)) {
            int fi = type - CROP_NAMES.length;
            flowerSeeds[fi]--;
            flowerType[r][c] = fi;
            flowerProgress[r][c] = 0;
        } else {
            seeds[type]--;
            cropType[r][c] = type;
            cropProgress[r][c] = 0;
        }
        energy = Math.max(0, energy - energyCost(COST_PLANT));
        dayPlant++;
        return null;
    }

    public String tryHarvest(int c, int r) {
        String e = checkHarvest(c, r);
        if (e != null) return e;
        if (isBush(c, r)) {
            // 采灌木浆果：灌木从「已结浆果」退回「开花中」，睡一觉后重新结浆果，可以反复采
            berry += BUSH_HARVEST_BERRY;
            bushProgress[r][c] = BUSH_STAGE_BLOOM;
            energy = Math.max(0, energy - energyCost(COST_HARVEST));
            dayHarvest++;
            return null;
        }
        if (isTree(c, r)) {
            // 摘苹果：果树从「已结果」退回「开花中」，睡一觉后重新结果，可以反复收
            fruit++;
            treeProgress[r][c] = TREE_STAGE_BLOOM;
            energy = Math.max(0, energy - energyCost(COST_HARVEST));
            dayHarvest++;
            return null;
        }
        int ft = flowerType[r][c];
        if (ft >= 0 && ft < FLOWER_COUNT) {
            flowers[ft]++;
            flowerType[r][c] = -1;
            flowerProgress[r][c] = 0;
            energy = Math.max(0, energy - energyCost(COST_HARVEST));
            dayHarvest++;
            return null;
        }
        int t = cropType[r][c];
        crops[t]++;
        cropType[r][c] = -1;
        cropProgress[r][c] = 0;
        energy = Math.max(0, energy - energyCost(COST_HARVEST));
        dayHarvest++;
        return null;
    }

    /** 用斧子砍树/铲除灌木：砍掉后变回草地并得到木头/柴火/浆果。 */
    public String tryChop(int c, int r) {
        String e = checkChop(c, r);
        if (e != null) return e;
        if (isBush(c, r)) {
            base[r][c] = GRASS;
            blockKind[r][c] = BK_NONE;
            bushKind[r][c] = BUSH_NONE;
            bushProgress[r][c] = 0;
            watered[r][c] = false;
            cropType[r][c] = -1;
            cropProgress[r][c] = 0;
            berry += BUSH_CLEAR_BERRY;
            energy = Math.max(0, energy - energyCost(COST_CLEAR_BUSH));
            dayChop++;
            return null;
        }
        base[r][c] = GRASS;
        blockKind[r][c] = BK_NONE;
        treeKind[r][c] = TREE_NONE;
        treeProgress[r][c] = 0;
        bushKind[r][c] = BUSH_NONE;
        bushProgress[r][c] = 0;
        watered[r][c] = false;
        cropType[r][c] = -1;
        cropProgress[r][c] = 0;
        wood += CHOP_WOOD;
        firewood += CHOP_FIREWOOD;
        energy = Math.max(0, energy - energyCost(COST_CHOP));
        dayChop++;
        return null;
    }

    /** 种下树苗/果树苗/灌木种子：占用草地，之后每天睡觉自动长。 */
    public String tryPlantSapling(int c, int r, int type) {
        String e = checkPlantSapling(c, r, type);
        if (e != null) return e;
        saplings[type]--;
        base[r][c] = BLOCK;
        cropType[r][c] = -1;
        cropProgress[r][c] = 0;
        watered[r][c] = false;
        if (type == 2) {
            blockKind[r][c] = BK_BUSH;
            bushKind[r][c] = BUSH_PLANTED;
            bushProgress[r][c] = 0;
            treeKind[r][c] = TREE_NONE;
            treeProgress[r][c] = 0;
            energy = Math.max(0, energy - energyCost(COST_PLANT_BUSH));
        } else {
            blockKind[r][c] = BK_TREE;
            treeKind[r][c] = type == 1 ? TREE_FRUIT : TREE_NORMAL;
            treeProgress[r][c] = 0;
            bushKind[r][c] = BUSH_NONE;
            bushProgress[r][c] = 0;
            energy = Math.max(0, energy - energyCost(COST_PLANT_TREE));
        }
        dayTree++;
        return null;
    }

    /**
     * 睡觉：结算生长 → 进入第二天。
     * 24:00 及以后才睡（含凌晨 2:00 昏睡）记为熬夜：连续熬夜每天扣 15 体力上限（最多 -45），连熬 2 天起走路变慢；
     * 早于 24:00 睡则清空熬夜连击，体力上限恢复正常。
     */
    public String sleep() {
        // 必须在农场农舍睡觉：如果在港口昏睡，会被送回农场农舍；醒来在农舍门口
        applyZoneForLoad(ZONE_FARM);
        inside = INSIDE_NONE;
        playerCol = 2; playerRow = 3;
        int sleptAt = clockMin;
        int prevStreak = lateStreak;
        boolean late = sleptAt >= LATE_SLEEP_MIN;
        // 睡前把今天干了什么统计成一条农舍日记（写进桌子上的日记本，最新的在最前，最多留 30 条）
        diary.add(0, buildDiaryEntry(sleptAt, late));
        while (diary.size() > 30) diary.remove(diary.size() - 1);
        if (late) lateStreak++;
        else lateStreak = 0;
        energyMax = ENERGY_MAX - Math.min(LATE_ENERGY_PENALTY_MAX, lateStreak * LATE_ENERGY_PENALTY);

        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                int t = cropType[r][c];
                if (t >= 0 && watered[r][c] && cropProgress[r][c] < GROW_DAYS[t]) {
                    cropProgress[r][c]++;
                }
                int ft = flowerType[r][c];
                if (ft >= 0 && ft < FLOWER_COUNT && watered[r][c] && flowerProgress[r][c] < FLOWER_DAYS[ft]) {
                    flowerProgress[r][c]++;
                }
                // 种下的树不需要浇水，每天睡一觉自动长一阶段
                int tk = treeKind[r][c];
                if (tk > 0 && base[r][c] == BLOCK && blockKind[r][c] == BK_TREE) {
                    int max = tk == TREE_FRUIT ? TREE_STAGE_FRUIT : TREE_STAGE_BLOOM;
                    if (treeProgress[r][c] < max) treeProgress[r][c]++;
                }
                // 灌木不需要浇水：种下的灌木 0苗→1开花→2结浆果；采过的灌木开花后也每晚重新结果
                if (bushKind[r][c] > 0 && base[r][c] == BLOCK && blockKind[r][c] == BK_BUSH
                        && bushProgress[r][c] < BUSH_STAGE_FRUIT) {
                    bushProgress[r][c]++;
                }
            }
        }
        day++;
        rain = rnd.nextDouble() < 0.22;
        // 新的一天：睡前统计清零、以当前金币作为新的一天起始（用来算当天金币变化）
        dayTill = dayWater = dayPlant = dayHarvest = dayChop = dayTree = 0;
        dayFish = dayCook = dayEat = 0;
        dayStartMoney = money;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (base[r][c] == SOIL) watered[r][c] = rain || hasSprinkler;
            }
        }
        energy = energyMax;
        fishState = FISHING_IDLE; // 收竿睡觉
        fishBiteAtMs = 0;
        fishEscapeAtMs = 0;
        clockMin = DAY_START_MIN;
        collapsePending = false;
        clockStarted = false;
        clockAnchorMs = 0;
        // 她第二天早上出现在你们俩的小屋门口附近
        int[][] spots = {{4, 3}, {4, 4}, {3, 3}, {5, 3}, {4, 5}};
        int[] sp = spots[rnd.nextInt(spots.length)];
        npcCol = sp[0];
        npcRow = sp[1];

        StringBuilder sb = new StringBuilder();
        sb.append("第").append(day).append("天 ")
                .append(rain ? "🌧 下雨了，所有耕地自动浇满"
                        : (hasSprinkler ? "☀️ 晴天，自动浇水机已把耕地浇满" : "☀️ 晴天，记得浇水"));
        if (late) {
            sb.append("；昨晚熬到 ").append(formatMinute(sleptAt)).append(" 才睡（连续熬夜").append(lateStreak).append("天）：今天体力上限 ")
                    .append(energyMax).append("/").append(ENERGY_MAX);
            if (lateStreak >= 2) sb.append("，走路发虚变慢");
            if (lateStreak >= 3) sb.append("，再熬下去身体要垮了，今晚早点睡！");
        } else if (prevStreak > 0) {
            sb.append("；好好睡了一觉，把熬夜的疲惫补回来了（体力上限恢复 ").append(energyMax).append("）");
        }
        return sb.toString();
    }

    /** 拼一条日记：第几天、天气、几点睡的、今天各干了多少次活、金币变化，简短统计。 */
    private String buildDiaryEntry(int sleptAt, boolean late) {
        StringBuilder sb = new StringBuilder();
        sb.append("第").append(day).append("天 · ").append(rain ? "雨天" : "晴天")
                .append(" · ").append(formatMinute(sleptAt)).append(" 睡觉").append(late ? "（熬夜）" : "").append("\n");
        sb.append("锄地 ").append(dayTill).append(" 次 · 播种 ").append(dayPlant).append(" 次 · 浇水 ").append(dayWater)
                .append(" 次 · 收获 ").append(dayHarvest).append(" 次")
                .append(" · 砍树 ").append(dayChop).append(" 次 · 栽种 ").append(dayTree).append(" 次\n");
        sb.append("钓鱼 ").append(dayFish).append(" 条 · 做菜 ").append(dayCook).append(" 道 · 吃饭 ").append(dayEat).append(" 次");
        int delta = money - dayStartMoney;
        if (delta != 0) sb.append(" · 金币 ").append(delta > 0 ? "+" : "").append(delta);
        return sb.toString();
    }

    // ======================= 商店 =======================

    public boolean buySeed(int type) {
        if (type < 0 || type >= CROP_NAMES.length) return false;
        if (money < SEED_COST[type]) return false;
        money -= SEED_COST[type];
        seeds[type]++;
        return true;
    }

    public boolean sellCrop(int type) {
        if (type < 0 || type >= CROP_NAMES.length) return false;
        if (crops[type] <= 0) return false;
        crops[type]--;
        money += SELL_PRICE[type];
        return true;
    }

    // ======================= 花店：花种 / 包花束 / 送伴侣 =======================

    /** 花店：买 1 袋花卉种子（0..4 对应 FLOWER_NAMES）。 */
    public boolean buyFlowerSeed(int fi) {
        if (fi < 0 || fi >= FLOWER_COUNT) return false;
        if (money < FLOWER_SEED_COST[fi]) return false;
        money -= FLOWER_SEED_COST[fi];
        flowerSeeds[fi]++;
        return true;
    }

    /** 花店：把收获的单朵花卖掉换金币（可选玩法）。 */
    public boolean sellFlower(int fi) {
        if (fi < 0 || fi >= FLOWER_COUNT) return false;
        if (flowers[fi] <= 0) return false;
        flowers[fi]--;
        money += FLOWER_SELL_PRICE[fi];
        return true;
    }

    /** 把选中的花（1～3 朵，任意搭配、允许重复）规范化成排序后的 key。 */
    public static String bouquetKey(int[] sel, int n) {
        if (sel == null || n <= 0 || n > BOUQUET_MAX_FLOWERS) return null;
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            if (sel[i] < 0 || sel[i] >= FLOWER_COUNT) return null;
            arr[i] = sel[i];
        }
        Arrays.sort(arr);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append('-');
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    public static int[] parseBouquetKey(String key) {
        if (key == null || key.isEmpty()) return null;
        String[] ps = key.split("-");
        if (ps.length < 1 || ps.length > BOUQUET_MAX_FLOWERS) return null;
        int[] out = new int[ps.length];
        for (int i = 0; i < ps.length; i++) {
            try { out[i] = Integer.parseInt(ps[i]); } catch (Throwable t) { return null; }
            if (out[i] < 0 || out[i] >= FLOWER_COUNT) return null;
        }
        Arrays.sort(out);
        return out;
    }

    public static int bouquetFlowerCount(String key) {
        int[] a = parseBouquetKey(key);
        return a == null ? 0 : a.length;
    }

    /** 花束名字：按花种计数，例如「玫瑰×2+郁金香花束」。 */
    public static String bouquetName(String key) {
        int[] a = parseBouquetKey(key);
        if (a == null) return "花束";
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < a.length) {
            int j = i;
            while (j < a.length && a[j] == a[i]) j++;
            if (sb.length() > 0) sb.append("+");
            sb.append(FLOWER_NAMES[a[i]]);
            if (j - i > 1) sb.append("×").append(j - i);
            i = j;
        }
        sb.append("花束");
        return sb.toString();
    }

    /** 花束卖相/好感加成：花越多、越贵越开心。 */
    public static int bouquetGiftAffinity(String key) {
        int[] a = parseBouquetKey(key);
        if (a == null) return 0;
        int sum = 0;
        for (int f : a) sum += 3 + f;
        return Math.min(15, 2 + sum); // 单朵 5~9，三朵最高 15
    }

    /** 检查能不能包花束：1～3 朵任意搭配，花库存够、金币够手工费。 */
    public String checkWrapBouquet(int[] sel, int n) {
        if (sel == null || n <= 0) return "先点下面的花，往花束里放 1～3 朵（任意搭配都能包）";
        if (n > BOUQUET_MAX_FLOWERS) return "一束花最多放 " + BOUQUET_MAX_FLOWERS + " 朵";
        int[] need = new int[FLOWER_COUNT];
        for (int i = 0; i < n; i++) {
            int f = sel[i];
            if (f < 0 || f >= FLOWER_COUNT) return "花种不对";
            need[f]++;
        }
        for (int i = 0; i < FLOWER_COUNT; i++) {
            if (need[i] > flowers[i]) {
                return "仓库里的" + FLOWER_NAMES[i] + "不够（需要 " + need[i] + " 朵，现有 " + flowers[i] + " 朵）";
            }
        }
        if (money < BOUQUET_FEE) return "金币不够付包装费（需要 " + BOUQUET_FEE + " 金）";
        return null;
    }

    /** 花店花金币包一束花：扣掉花和手工费，放进花束库存，返回花束 key；失败返回 null。 */
    public String wrapBouquet(int[] sel, int n) {
        String key = bouquetKey(sel, n);
        if (key == null) return null;
        if (checkWrapBouquet(sel, n) != null) return null;
        for (int i = 0; i < n; i++) flowers[sel[i]]--;
        money -= BOUQUET_FEE;
        Integer old = bouquets.get(key);
        bouquets.put(key, old == null ? 1 : old + 1);
        return key;
    }

    /** 检查能不能把某束花送给她：要在农场（花店/户外），且手里真有这束花。 */
    public String checkGiveBouquet(String key) {
        if (parseBouquetKey(key) == null) return "没有这束花";
        Integer cnt = bouquets.get(key);
        if (cnt == null || cnt <= 0) return "花束已经送完了，去花店再包一束吧";
        if (zone == ZONE_HARBOR) return "先坐船回农场，再把这束花送给她";
        return null;
    }

    /** 把一束花送给伴侣：消耗 1 束，涨好感，返回获得的好感（失败返回 -1）。 */
    public int tryGiveBouquet(String key) {
        if (checkGiveBouquet(key) != null) return -1;
        int cnt = bouquets.get(key);
        if (cnt <= 1) bouquets.remove(key); else bouquets.put(key, cnt - 1);
        int gain = bouquetGiftAffinity(key);
        affinity += gain;
        bouquetsGiven++;
        return gain;
    }

    /** 竹制鱼竿（小镇商店/港口渔具店 基础款，兼容旧调用）。 */
    public boolean buyRod() {
        return buyRodTier(0);
    }

    /** 买/升级鱼竿：只能往更高级买，价格见 ROD_COSTS；买完 hasRod=true 且 rodTier=tier。 */
    public boolean buyRodTier(int tier) {
        if (tier < 0 || tier >= ROD_COSTS.length) return false;
        int cur = hasRod ? rodTier : -1;
        if (tier <= cur) return false;
        if (money < ROD_COSTS[tier]) return false;
        money -= ROD_COSTS[tier];
        hasRod = true;
        rodTier = tier;
        return true;
    }

    public boolean ownsRodTier(int tier) {
        return hasRod && rodTier >= tier;
    }

    public int currentRodTier() {
        return hasRod ? Math.max(0, Math.min(ROD_COSTS.length - 1, rodTier)) : -1;
    }

    public String rodName() {
        return ROD_NAMES[Math.max(0, Math.min(ROD_NAMES.length - 1, rodTier))];
    }

    public String rodShortName() {
        return ROD_SHORT[Math.max(0, Math.min(ROD_SHORT.length - 1, rodTier))];
    }

    /** 小镇商店：自动浇水机（一次性买断，180 金）。 */
    public boolean buySprinkler() {
        if (hasSprinkler || money < SPRINKLER_COST) return false;
        money -= SPRINKLER_COST;
        hasSprinkler = true;
        return true;
    }

    /** 旧版高级鱼饵（兼容旧调用/旧存档迁移；新玩法用 4 种可消耗饵料）。 */
    public boolean buyBait() {
        if (hasBait || money < BAIT_COST) return false;
        money -= BAIT_COST;
        hasBait = true;
        baits[3] += 3;
        if (selectedBait < 0) selectedBait = 3;
        return true;
    }

    /** 港口渔具店：买 1 份饵料（type 0..3，可叠加）。 */
    public boolean buyBaitType(int type) {
        if (type < 0 || type >= BAIT_NAMES.length) return false;
        if (money < BAIT_PRICES[type]) return false;
        money -= BAIT_PRICES[type];
        baits[type]++;
        if (selectedBait < 0) selectedBait = type; // 第一次买饵料自动挂上
        return true;
    }

    public int baitStockTotal() {
        int n = 0;
        for (int b : baits) n += b;
        return n;
    }

    public String baitSummary() {
        if (selectedBait >= 0 && selectedBait < baits.length && baits[selectedBait] > 0) {
            return BAIT_NAMES[selectedBait] + "×" + baits[selectedBait];
        }
        int total = baitStockTotal();
        return total > 0 ? "未选(库存" + total + ")" : "无";
    }

    public String baitNameOrNone() {
        if (selectedBait >= 0 && selectedBait < baits.length && baits[selectedBait] > 0) return BAIT_NAMES[selectedBait];
        return "不挂饵";
    }

    /** 选择/取消饵料：type=-1 表示不挂饵；库存为 0 时不能选用（返回 false）。 */
    public boolean selectBait(int type) {
        if (type == -1) { selectedBait = -1; return true; }
        if (type < 0 || type >= baits.length) return false;
        if (baits[type] <= 0) return false;
        selectedBait = type;
        return true;
    }

    public boolean hasTool(int tool) {
        if (tool == TOOL_NET) return hasLandingNet;
        if (tool == TOOL_FINDER) return hasFishFinder;
        if (tool == TOOL_COOLER) return hasCooler;
        return false;
    }

    /** 港口渔具店：买断钓鱼工具（抄网/探鱼器/保温箱）。 */
    public boolean buyTool(int tool) {
        if (tool < 0 || tool >= TOOL_NAMES.length) return false;
        if (hasTool(tool)) return false;
        if (money < TOOL_COSTS[tool]) return false;
        money -= TOOL_COSTS[tool];
        if (tool == TOOL_NET) hasLandingNet = true;
        else if (tool == TOOL_FINDER) hasFishFinder = true;
        else hasCooler = true;
        return true;
    }

    /** 小镇商店：斧子（一次性买断，50 金），用来砍树得木头。 */
    public boolean buyAxe() {
        if (hasAxe || money < AXE_COST) return false;
        money -= AXE_COST;
        hasAxe = true;
        return true;
    }

    /** 小镇商店：买一棵树苗（type 0=普通树苗，1=果树苗）。 */
    public boolean buySapling(int type) {
        if (type < 0 || type >= SAPLING_NAMES.length) return false;
        if (money < SAPLING_COST[type]) return false;
        money -= SAPLING_COST[type];
        saplings[type]++;
        return true;
    }

    public boolean sellWood() {
        if (wood <= 0) return false;
        wood--;
        money += WOOD_SELL;
        return true;
    }

    public boolean sellFruit() {
        if (fruit <= 0) return false;
        fruit--;
        money += FRUIT_SELL;
        return true;
    }

    /** 小镇商店：卖 1 颗浆果（灌木采集/铲除获得）。 */
    public boolean sellBerry() {
        if (berry <= 0) return false;
        berry--;
        money += BERRY_SELL;
        return true;
    }

    // ======================= 水桶 / 灶台 / 烹饪 / 菜肴 =======================

    /** 小镇商店：买水桶（一次性，60 金）。 */
    public boolean buyBucket() {
        if (hasBucket || money < BUCKET_COST) return false;
        money -= BUCKET_COST;
        hasBucket = true;
        return true;
    }

    public boolean buyLamp() {
        if (money < LAMP_COST) return false;
        money -= LAMP_COST;
        lampStock++;
        return true;
    }

    public boolean isLamp(int c, int r) {
        return inBounds(c, r) && base[r][c] == BLOCK && blockKind[r][c] == BK_LAMP;
    }

    public int placedLampCount() { return lamps.size(); }

    /** 检查能不能在 (c,r) 摆路灯：只能摆在农场空草地上（道路/耕地/水面/石板/已有东西都不行），可以摆多盏。 */
    public String checkPlaceLamp(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        if (lampStock <= 0) return "背包里没有路灯了，去小镇商店买（" + LAMP_COST + " 金/盏）";
        if (zone == ZONE_HARBOR) return "港口不能摆路灯，回农场草地摆";
        if (base[r][c] == DOCK) return "码头木板不能摆路灯";
        if (base[r][c] == BLOCK) return "这里已经有东西了，换个空草地";
        if (base[r][c] == WATER) return "水面上不能摆路灯";
        if (base[r][c] == SOIL) return "耕地不能摆路灯，换旁边的空草地";
        if (isTownTile(c, r)) return "小镇广场的石板地不能摆路灯";
        if (isRoad(c, r)) return "道路不能摆路灯，摆在路边的空草地上才能照亮";
        if (base[r][c] != GRASS) return "这里不能摆路灯";
        return null;
    }

    /** 摆放一盏路灯：占用一格草地，可以反复买、反复摆。 */
    public String tryPlaceLamp(int c, int r) {
        String e = checkPlaceLamp(c, r);
        if (e != null) return e;
        base[r][c] = BLOCK;
        blockKind[r][c] = BK_LAMP;
        lampStock--;
        lamps.add(new int[]{c, r});
        return null;
    }

    /** 点地图上已摆好的路灯把它收回背包（格子恢复草地，之后可以换个位置再摆）。 */
    public String pickUpLamp(int c, int r) {
        if (!isLamp(c, r)) return "这里没有路灯";
        base[r][c] = GRASS;
        blockKind[r][c] = BK_NONE;
        for (int i = lamps.size() - 1; i >= 0; i--) {
            int[] p = lamps.get(i);
            if (p[0] == c && p[1] == r) { lamps.remove(i); break; }
        }
        lampStock++;
        return null;
    }

    // ---- 秋千：小镇商店购买，摆农场草地；可以自己荡，也可以和她一起荡 ----

    public boolean buySwing() {
        if (money < SWING_COST) return false;
        money -= SWING_COST;
        swingStock++;
        return true;
    }

    public boolean isSwing(int c, int r) {
        return inBounds(c, r) && base[r][c] == BLOCK && blockKind[r][c] == BK_SWING;
    }

    public int placedSwingCount() { return swings.size(); }

    /** 检查能不能在 (c,r) 摆秋千：和路灯一样只能摆农场空草地，可以摆多个。 */
    public String checkPlaceSwing(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        if (swingStock <= 0) return "背包里没有秋千了，去小镇商店买（" + SWING_COST + " 金/个）";
        if (zone == ZONE_HARBOR) return "港口不能摆秋千，回农场草地摆";
        if (base[r][c] == DOCK) return "码头木板不能摆秋千";
        if (base[r][c] == BLOCK) return "这里已经有东西了，换个空草地";
        if (base[r][c] == WATER) return "水面上不能摆秋千";
        if (base[r][c] == SOIL) return "耕地不能摆秋千，换旁边的空草地";
        if (isTownTile(c, r)) return "小镇广场的石板地不能摆秋千";
        if (isRoad(c, r)) return "道路不能摆秋千，摆在路边的空草地上";
        if (base[r][c] != GRASS) return "这里不能摆秋千";
        return null;
    }

    public String tryPlaceSwing(int c, int r) {
        String e = checkPlaceSwing(c, r);
        if (e != null) return e;
        base[r][c] = BLOCK;
        blockKind[r][c] = BK_SWING;
        swingStock--;
        swings.add(new int[]{c, r});
        return null;
    }

    public String pickUpSwing(int c, int r) {
        if (!isSwing(c, r)) return "这里没有秋千";
        base[r][c] = GRASS;
        blockKind[r][c] = BK_NONE;
        for (int i = swings.size() - 1; i >= 0; i--) {
            int[] p = swings.get(i);
            if (p[0] == c && p[1] == r) { swings.remove(i); break; }
        }
        swingStock++;
        return null;
    }

    /** 是否已经拥有灶台（摆在场上或库存里都算）。 */
    public boolean ownsStove() {
        return stoveStock > 0 || stoveC >= 0;
    }

    /** 小镇商店：买灶台（一次性，120 金，买完进入库存等用户摆放）。 */
    public boolean buyStove() {
        if (ownsStove() || money < STOVE_COST) return false;
        money -= STOVE_COST;
        stoveStock = 1;
        return true;
    }

    /** 检查能不能把灶台摆在 (c,r)：只能摆在农场空草地（道路/石板/耕地/码头/水面/建筑/植物都不行）。 */
    public String checkPlaceStove(int c, int r) {
        if (!inBounds(c, r)) return "坐标越界（col/row 都是 1–24）";
        if (stoveStock <= 0) {
            if (stoveC >= 0) return "灶台已经摆在地上了，点灶台可以做饭或收回";
            return "还没有灶台，先去小镇商店买（" + STOVE_COST + " 金）";
        }
        if (zone == ZONE_HARBOR) return "港口不能摆灶台，回农场草地摆";
        if (base[r][c] == DOCK) return "码头木板不能摆灶台";
        if (base[r][c] == BLOCK) return "这里已经有东西了，换个空草地";
        if (base[r][c] == WATER) return "水面上不能摆灶台";
        if (base[r][c] == SOIL) return "耕地不能摆灶台，换旁边的空草地";
        if (isTownTile(c, r)) return "小镇广场的石板地不能摆灶台";
        if (isRoad(c, r)) return "道路不能摆灶台";
        if (base[r][c] != GRASS) return "这里不能摆灶台";
        return null;
    }

    /** 摆放灶台：占用一格草地。 */
    public String tryPlaceStove(int c, int r) {
        String e = checkPlaceStove(c, r);
        if (e != null) return e;
        base[r][c] = BLOCK;
        blockKind[r][c] = BK_STOVE;
        stoveStock--;
        stoveC = c;
        stoveR = r;
        return null;
    }

    /** 点击灶台面板里的「收回灶台」：把灶台收回库存，格子恢复草地。 */
    public String pickUpStove() {
        if (stoveC < 0 || stoveR < 0) return "场上没有灶台";
        int c = stoveC, r = stoveR;
        if (inBounds(c, r) && base[r][c] == BLOCK && blockKind[r][c] == BK_STOVE) {
            base[r][c] = GRASS;
            blockKind[r][c] = BK_NONE;
        }
        stoveC = -1; stoveR = -1;
        stoveStock++;
        return null;
    }

    /** 检查能不能在 (c,r) 用桶打水：必须买水桶、在农场池塘边、且桶没满。 */
    public String checkFillBucket(int c, int r) {
        if (!hasBucket) return "还没有水桶，先去小镇商店买（" + BUCKET_COST + " 金）";
        if (zone == ZONE_HARBOR) return "海水不能做饭，回农场池塘边打水";
        if (water >= BUCKET_CAP) return "水桶已经装满了（清水×" + BUCKET_CAP + "），做饭用完再来";
        if (!inBounds(c, r) || !nearWater(c, r)) return "要站在池塘边才能打水";
        return null;
    }

    /** 在池塘边打满一桶清水（最多 BUCKET_CAP 份）。 */
    public String tryFillBucket(int c, int r) {
        String e = checkFillBucket(c, r);
        if (e != null) return e;
        water = BUCKET_CAP;
        return null;
    }

    public boolean hasBuff(int type) {
        return type > 0 && type < BUFF_COUNT && buffMin[type] > 0 && buffPower[type] > 0f;
    }

    /** 隐藏效果说明（不含品级/配方）。 */
    public String buffEffectDesc(int type, float power) {
        int pct = Math.round(power * 100f);
        if (type == BUFF_SPEED) return "移动速度+" + pct + "%";
        if (type == BUFF_STAMINA) return "干活/钓鱼体力消耗-" + pct + "%";
        if (type == BUFF_FISH) return "钓鱼稀有鱼概率+" + pct + "%";
        return "";
    }

    public static String durationText(int min) {
        if (min < 60) return min + "分钟";
        int h = min / 60, m = min % 60;
        return m == 0 ? h + "小时" : h + "小时" + m + "分";
    }

    /** 这道菜吃下后的隐藏效果说明：明确标出限时多久（已发现的菜才在 UI 显示）。 */
    public String dishEffectDesc(int dish) {
        if (dish < 0 || dish >= DISH_COUNT) return "";
        int bt = DISH_BUFF_TYPE[dish];
        return "限时" + durationText(DISH_BUFF_MIN[dish]) + "：" + buffEffectDesc(bt, DISH_BUFF_POWER[dish]);
    }

    /** 这道菜在食物袋/图鉴里的完整效果摘要。 */
    public String dishSummary(int dish) {
        if (dish < 0 || dish >= DISH_COUNT) return "";
        return "饱食+" + DISH_SATIETY[dish] + " · 隐藏效果：" + dishEffectDesc(dish);
    }

    /** 当前生效的隐藏效果摘要（给 HUD/状态用）。 */
    public String activeBuffSummary() {
        StringBuilder sb = new StringBuilder();
        for (int b = 1; b < BUFF_COUNT; b++) {
            if (!hasBuff(b)) continue;
            if (sb.length() > 0) sb.append("、");
            sb.append(BUFF_NAMES[b]).append("+").append(Math.round(buffPower[b] * 100f)).append("%(剩")
                    .append(durationText(buffMin[b])).append(")");
        }
        return sb.length() == 0 ? "无" : sb.toString();
    }

    /** 食材名称（作物 / 鱼 / 清水 / 苹果 / 浆果）。 */
    public String ingredientName(int id) {
        if (id >= 0 && id < CROP_NAMES.length) return CROP_NAMES[id];
        if (id >= ING_FISH_BASE && id < ING_FISH_BASE + FISH_NAMES.length) return FISH_NAMES[id - ING_FISH_BASE];
        if (id == ING_WATER) return "清水";
        if (id == ING_APPLE) return FRUIT_NAME;
        if (id == ING_BERRY) return BERRY_NAME;
        return "食材";
    }

    /** 食材当前库存。 */
    public int ingredientStock(int id) {
        if (id >= 0 && id < CROP_NAMES.length) return crops[id];
        if (id >= ING_FISH_BASE && id < ING_FISH_BASE + FISH_NAMES.length) return fish[id - ING_FISH_BASE];
        if (id == ING_WATER) return water;
        if (id == ING_APPLE) return fruit;
        if (id == ING_BERRY) return berry;
        return 0;
    }

    private void consumeIngredient(int id) {
        if (id >= 0 && id < CROP_NAMES.length) crops[id]--;
        else if (id >= ING_FISH_BASE && id < ING_FISH_BASE + FISH_NAMES.length) fish[id - ING_FISH_BASE]--;
        else if (id == ING_WATER) water = Math.max(0, water - 1);
        else if (id == ING_APPLE) fruit = Math.max(0, fruit - 1);
        else if (id == ING_BERRY) berry = Math.max(0, berry - 1);
    }

    /** 玩家在灶台选的固定配方（最多 3 样）能配成哪道菜；配不出返回 -1。不检查库存和柴火。 */
    public int matchRecipe(int[] ings, int n) {
        if (ings == null || n <= 0) return -1;
        int[] sel = Arrays.copyOf(ings, n);
        Arrays.sort(sel);
        for (int d = 0; d < DISH_RECIPES.length; d++) {
            int[] rec = DISH_RECIPES[d];
            if (rec.length != n) continue;
            boolean same = true;
            for (int i = 0; i < n; i++) if (rec[i] != sel[i]) { same = false; break; }
            if (same) return d;
        }
        return -1;
    }

    /**
     * 任意 1–3 样食材搭配的结果：固定配方 → 对应经典菜；其余按稳定哈希约九成做成该组合专属的自创菜，
     * 约一成煮成不知名糊糊。不检查库存/柴火。兼容旧调用：返回经典菜 0..9、COOK_RESULT_MUSH 或 COOK_RESULT_CUSTOM。
     */
    public int resolveCook(int[] ings, int n) {
        CookOutcome o = resolveCookOutcome(ings, n);
        if (o == null) return -1;
        if (o.kind == 0) return o.fixedDish;
        return o.kind;
    }

    /** 解析任意搭配：固定配方优先；其余用组合稳定哈希决定糊糊（约 10%）还是专属自创菜（约 90%）。 */
    public CookOutcome resolveCookOutcome(int[] ings, int n) {
        if (ings == null || n <= 0 || n > 3) return null;
        int fixed = matchRecipe(ings, n);
        if (fixed >= 0) {
            CookOutcome o = new CookOutcome();
            o.kind = 0;
            o.fixedDish = fixed;
            return o;
        }
        String key = cookComboKey(ings, n);
        if (key == null) return null;
        int[] sel = parseComboKey(key);
        int h = cookComboHash(sel, sel.length);
        CookOutcome o = new CookOutcome();
        if ((h & 0x7fffffff) % MUSH_CHANCE_DENOM == 0) {
            o.kind = COOK_RESULT_MUSH;
        } else {
            o.kind = COOK_RESULT_CUSTOM;
            o.customKey = key;
        }
        return o;
    }

    /** 食材组合的规范 key：排序后的食材 id 用逗号连接（同一组食材不分顺序，永远得到同一结果）。 */
    public static String cookComboKey(int[] ings, int n) {
        if (ings == null || n <= 0 || n > 3) return null;
        int[] sel = Arrays.copyOf(ings, n);
        Arrays.sort(sel);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sel.length; i++) {
            if (!isValidIngredientId(sel[i])) return null;
            if (i > 0) sb.append(',');
            sb.append(sel[i]);
        }
        return sb.toString();
    }

    public static boolean isValidIngredientId(int id) {
        if (id >= 0 && id < CROP_NAMES.length) return true;
        if (id >= ING_FISH_BASE && id < ING_FISH_BASE + FISH_NAMES.length) return true;
        return id == ING_WATER || id == ING_APPLE || id == ING_BERRY;
    }

    /** 把组合 key 解析回升序食材 id 数组；不合法返回 null。 */
    public static int[] parseComboKey(String key) {
        if (key == null || key.isEmpty()) return null;
        String[] parts = key.split(",");
        if (parts.length < 1 || parts.length > 3) return null;
        int[] out = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                int id = Integer.parseInt(parts[i].trim());
                if (!isValidIngredientId(id)) return null;
                out[i] = id;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        Arrays.sort(out);
        return out;
    }

    /**
     * 计算一组任意搭配的自创菜资料：组合专属菜名、饱食度、品级、隐藏效果。
     * 同一组食材永远得到同一道自创菜；不同组合的菜名也不相同（清水是否入锅会体现在汤/炒等做法上）。
     */
    public CustomDishInfo customDishInfo(String key) {
        int[] ids = parseComboKey(key);
        if (ids == null) return null;
        CustomDishInfo info = new CustomDishInfo();
        info.key = cookComboKey(ids, ids.length);
        boolean hasFish = false, hasFruit = false, hasCrop = false, hasWater = false;
        int waterCnt = 0;
        int maxFishRarity = -1;
        int sat = 18;
        StringBuilder base = new StringBuilder();
        for (int i = 0; i < ids.length; ) {
            int id = ids[i];
            int cnt = 1;
            while (i + cnt < ids.length && ids[i + cnt] == id) cnt++;
            if (id >= 0 && id < CROP_NAMES.length) {
                hasCrop = true;
                sat += (id == 1 || id == 3) ? 14 : 10;
            } else if (id >= ING_FISH_BASE && id < ING_FISH_BASE + FISH_NAMES.length) {
                hasFish = true;
                int r = FISH_RARITY[id - ING_FISH_BASE];
                maxFishRarity = Math.max(maxFishRarity, r);
                sat += 14 + r * 6;
            } else if (id == ING_WATER) {
                hasWater = true;
                waterCnt = cnt;
                sat += 6;
            } else if (id == ING_APPLE) {
                hasFruit = true;
                sat += 12;
            } else if (id == ING_BERRY) {
                hasFruit = true;
                sat += 8;
            }
            if (id != ING_WATER) {
                if (cnt == 2) base.append("双份");
                else if (cnt >= 3) base.append("三份");
                base.append(ingredientName(id));
            }
            i += cnt;
        }
        info.satiety = Math.max(30, Math.min(115, sat));
        if (base.length() == 0) {
            // 只放了清水（非固定配方）
            info.name = ids.length == 1 ? "山泉清饮" : (ids.length == 2 ? "双份山泉清饮" : "三份山泉清饮");
            info.soup = true;
        } else if (hasFish) {
            if (hasWater && hasFruit) { info.name = "果香鲜鱼汤·" + base; info.soup = true; }
            else if (hasWater) { info.name = "鲜鱼汤·" + base; info.soup = true; }
            else if (hasFruit) { info.name = "果香烤鱼·" + base; info.soup = false; }
            else if (ids.length == 1) { info.name = "香煎" + base; info.soup = false; }
            else { info.name = "香煎鱼排·" + base; info.soup = false; }
        } else if (hasFruit) {
            if (hasWater) { info.name = "果味甜汤·" + base; info.soup = true; }
            else { info.name = "果味小食·" + base; info.soup = false; }
        } else if (hasCrop) {
            if (hasWater) { info.name = "田园浓汤·" + base; info.soup = true; }
            else if (ids.length == 1) { info.name = "清炒" + base; info.soup = false; }
            else { info.name = "杂蔬小炒·" + base; info.soup = false; }
        } else {
            info.name = "家常小菜·" + base;
            info.soup = false;
        }
        // 清水不进前缀名，但放 2/3 份清水要能跟 1 份清水区分开（否则成菜名会撞车）
        if (base.length() > 0 && waterCnt >= 2) {
            info.name += (waterCnt == 2 ? "（双份泉水）" : "（三份泉水）");
        }
        int tier = R_COMMON;
        if (maxFishRarity >= 0) tier = Math.max(tier, maxFishRarity);
        if (hasFruit || info.satiety >= 75) tier = Math.max(tier, R_GOOD);
        info.tier = tier;
        if (hasFish) info.buffType = BUFF_FISH;
        else if (hasFruit) info.buffType = BUFF_SPEED;
        else info.buffType = BUFF_STAMINA;
        float power = 0.20f + 0.04f * (ids.length - 1) + 0.03f * tier;
        info.buffPower = Math.round(Math.max(0.20f, Math.min(0.40f, power)) * 100f) / 100f;
        info.buffMin = Math.max(180, Math.min(480, 180 + info.satiety * 2 + tier * 20));
        return info;
    }

    public String customDishName(String key) {
        CustomDishInfo info = customDishInfo(key);
        return info == null ? "自创菜" : info.name;
    }

    public String customDishEffectDesc(String key) {
        CustomDishInfo info = customDishInfo(key);
        if (info == null) return "";
        return "限时" + durationText(info.buffMin) + "：" + buffEffectDesc(info.buffType, info.buffPower);
    }

    public String customDishSummary(String key) {
        CustomDishInfo info = customDishInfo(key);
        if (info == null) return "";
        return "饱食+" + info.satiety + " · 隐藏效果：" + customDishEffectDesc(info.key);
    }

    /** 已发现的自创菜道数（做过至少一次就算收录）。 */
    public int customDishCount() {
        return customDishes.size();
    }

    /** 食材组合的稳定哈希（同一组食材永远得到同一结果，方便玩家自己摸索规律）。 */
    private static int cookComboHash(int[] sel, int n) {
        int h = 0x811C9DC5;
        for (int i = 0; i < n; i++) {
            h ^= (sel[i] + 1);
            h *= 0x01000193;
        }
        h ^= (n * 131);
        h *= 0x01000193;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h;
    }

    /** 检查任意搭配（1–3 样，可重复）的食材库存 + 柴火够不够；返回 null 表示可以开火。 */
    public String checkCookSelection(int[] ings, int n) {
        if (ings == null || n <= 0 || n > 3) return "锅里至少放 1 样食材（最多 3 样）";
        if (firewood < COOK_FUEL_COST) return "没有柴火了，用斧子砍树可以得到柴火";
        for (int i = 0; i < n; i++) {
            int id = ings[i];
            int need = 0;
            for (int j = 0; j < n; j++) if (ings[j] == id) need++;
            int stock = ingredientStock(id);
            if (stock < need) {
                return "缺少" + ingredientName(id) + "（需要 " + need + " 份，现有 " + Math.max(0, stock) + " 份）";
            }
        }
        return null;
    }

    /** 任意搭配开火：扣掉锅里每样食材和 1 份柴火。 */
    public String consumeCookSelection(int[] ings, int n) {
        String e = checkCookSelection(ings, n);
        if (e != null) return e;
        for (int i = 0; i < n; i++) consumeIngredient(ings[i]);
        firewood = Math.max(0, firewood - COOK_FUEL_COST);
        return null;
    }

    /** 检查做这道菜的食材+柴火够不够；返回 null 表示可以开火。 */
    public String checkCook(int dish) {
        if (dish < 0 || dish >= DISH_COUNT) return "没有这道菜";
        if (firewood < COOK_FUEL_COST) return "没有柴火了，用斧子砍树可以得到柴火";
        int[] rec = DISH_RECIPES[dish];
        for (int id : rec) {
            int need = 0;
            for (int x : rec) if (x == id) need++;
            if (ingredientStock(id) < need) return "缺少" + ingredientName(id) + "（" + need + " 份）";
        }
        return null;
    }

    /** 开火：扣掉配方食材和 1 份柴火（之后进入火候小游戏）。 */
    public String consumeCookIngredients(int dish) {
        String e = checkCook(dish);
        if (e != null) return e;
        for (int id : DISH_RECIPES[dish]) consumeIngredient(id);
        firewood = Math.max(0, firewood - COOK_FUEL_COST);
        return null;
    }

    /** 火候判定：指针位置 0..1。左端小条没熟，右端小条烧糊，中间完美区最香。 */
    public int evaluateCook(float pos) {
        if (pos < COOK_RAW_EDGE) return COOK_RAW;
        if (pos > COOK_BURNT_EDGE) return COOK_BURNT;
        if (pos >= COOK_PERFECT_LO && pos <= COOK_PERFECT_HI) return COOK_PERFECT;
        return COOK_GOOD;
    }

    /** 结算烹饪：普通出锅×1，完美火候×2 并记入图鉴；没熟/烧糊浪费食材；糊糊能吃饱但不进图鉴。 */
    public String applyCookResult(int dish, int quality) {
        if (dish == COOK_RESULT_MUSH) {
            if (quality == COOK_PERFECT) {
                mush += 2;
                dayCook++;
                return "完美火候！竟然做出了「" + MUSH_NAME + "」×2（能恢复饱食度，没有特殊效果，也没记入菜肴图鉴）";
            }
            if (quality == COOK_GOOD) {
                mush += 1;
                dayCook++;
                return "火候正好！做出了一坨「" + MUSH_NAME + "」×1（能恢复饱食度，没有特殊效果，也没记入菜肴图鉴）";
            }
            if (quality == COOK_BURNT) return "火候太大，烧糊了！这一锅直接成了黑炭…";
            return "火候太小，没熟！这一锅还是生的…";
        }
        if (dish < 0 || dish >= DISH_COUNT) return "没有这道菜";
        String name = DISH_NAMES[dish];
        if (quality == COOK_PERFECT) {
            dishes[dish] += 2;
            dishCooked[dish] += 2;
            dayCook++;
            return "完美火候！「" + name + "」×2 出锅，已记入菜肴图鉴（隐藏效果：" + dishEffectDesc(dish) + "）";
        }
        if (quality == COOK_GOOD) {
            dishes[dish] += 1;
            dishCooked[dish] += 1;
            dayCook++;
            return "火候正好！「" + name + "」×1 出锅，已记入菜肴图鉴（隐藏效果：" + dishEffectDesc(dish) + "）";
        }
        if (quality == COOK_BURNT) return "火候太大，烧糊了！食材和柴火都浪费了…";
        return "火候太小，没熟！食材和柴火都浪费了…";
    }

    /** 结算自创菜：普通出锅×1，完美火候×2，都会记入菜肴图鉴·自创菜；没熟/烧糊浪费食材。 */
    public String applyCustomCookResult(String key, int quality) {
        CustomDishInfo info = customDishInfo(key);
        if (info == null) return "没有这道菜";
        if (quality == COOK_BURNT) return "火候太大，烧糊了！食材和柴火都浪费了…";
        if (quality == COOK_RAW) return "火候太小，没熟！这一锅还是生的…";
        int add = quality == COOK_PERFECT ? 2 : 1;
        CustomDishEntry e = customDishes.get(info.key);
        if (e == null) {
            e = new CustomDishEntry();
            e.key = info.key;
            customDishes.put(info.key, e);
        }
        e.stock += add;
        e.cooked += add;
        dayCook++;
        if (quality == COOK_PERFECT) {
            return "完美火候！自创菜「" + info.name + "」×2 出锅，已记入菜肴图鉴·自创菜（隐藏效果：" + customDishEffectDesc(info.key) + "）";
        }
        return "火候正好！自创菜「" + info.name + "」×1 出锅，已记入菜肴图鉴·自创菜（隐藏效果：" + customDishEffectDesc(info.key) + "）";
    }

    /** 吃一道菜：恢复饱食度并触发隐藏效果；返回提示文字（没有菜返回 null）。 */
    public String eatDish(int dish) {
        if (dish < 0 || dish >= DISH_COUNT || dishes[dish] <= 0) return null;
        dishes[dish]--;
        int before = satiety;
        satiety = Math.min(SATIETY_MAX, satiety + DISH_SATIETY[dish]);
        int gained = satiety - before;
        int bt = DISH_BUFF_TYPE[dish];
        if (bt > 0 && bt < BUFF_COUNT) {
            float p = DISH_BUFF_POWER[dish];
            if (!hasBuff(bt) || p >= buffPower[bt]) buffPower[bt] = p;
            buffMin[bt] = Math.max(buffMin[bt], DISH_BUFF_MIN[dish]);
        }
        dayEat++;
        return "吃下「" + DISH_NAMES[dish] + "」：饱食+" + gained + "（" + satiety + "/" + SATIETY_MAX + "），"
                + BUFF_NAMES[bt] + "生效（限时" + durationText(DISH_BUFF_MIN[dish]) + "）："
                + buffEffectDesc(bt, DISH_BUFF_POWER[dish]);
    }

    /** 吃一份自创菜：按这道菜自己的饱食度恢复并触发它的隐藏效果；没有库存返回 null。 */
    public String eatCustomDish(String key) {
        CustomDishInfo info = customDishInfo(key);
        if (info == null) return null;
        CustomDishEntry e = customDishes.get(info.key);
        if (e == null || e.stock <= 0) return null;
        e.stock--;
        int before = satiety;
        satiety = Math.min(SATIETY_MAX, satiety + info.satiety);
        int gained = satiety - before;
        int bt = info.buffType;
        if (bt > 0 && bt < BUFF_COUNT) {
            if (!hasBuff(bt) || info.buffPower >= buffPower[bt]) buffPower[bt] = info.buffPower;
            buffMin[bt] = Math.max(buffMin[bt], info.buffMin);
        }
        dayEat++;
        return "吃下「" + info.name + "」：饱食+" + gained + "（" + satiety + "/" + SATIETY_MAX + "），"
                + BUFF_NAMES[bt] + "生效（限时" + durationText(info.buffMin) + "）："
                + buffEffectDesc(bt, info.buffPower);
    }

    /** 吃一份不知名糊糊：只恢复饱食度，没有任何隐藏效果；返回提示文字（没有返回 null）。 */
    public String eatMush() {
        if (mush <= 0) return null;
        mush--;
        int before = satiety;
        satiety = Math.min(SATIETY_MAX, satiety + MUSH_SATIETY);
        int gained = satiety - before;
        dayEat++;
        return "吃下「" + MUSH_NAME + "」：饱食+" + gained + "（" + satiety + "/" + SATIETY_MAX + "），没有特殊效果，但好歹垫了垫肚子。";
    }

    public int foodTotal() {
        int n = mush;
        for (int d : dishes) n += d;
        for (CustomDishEntry e : customDishes.values()) n += Math.max(0, e.stock);
        return n;
    }

    public int dishDexCount() {
        int n = 0;
        for (int c : dishCooked) if (c > 0) n++;
        return n;
    }

    /** 计算稀有度加成（鱼竿 + 本次饵料 + 探鱼器 + 菜肴「鱼运」隐藏效果）。 */
    private float rareBoostFor(int rod, int bait) {
        int r = Math.max(0, Math.min(ROD_RARE_BONUS.length - 1, rod));
        float b = ROD_RARE_BONUS[r];
        if (bait >= 0 && bait < BAIT_RARE_BONUS.length) b += BAIT_RARE_BONUS[bait];
        if (hasFishFinder) b += FINDER_RARE_BONUS;
        if (hasBuff(BUFF_FISH)) b += buffPower[BUFF_FISH];
        return b;
    }

    /** 当前配置下的咬钩收竿窗口（毫秒），用于面板展示；实际抛竿时按当时鱼竿/饵料锁定。 */
    public long biteWindowMs() {
        int rod = hasRod ? Math.max(0, Math.min(ROD_COSTS.length - 1, rodTier)) : 0;
        long ms = BITE_WINDOW_MS + ROD_BITE_BONUS_MS[rod];
        if (selectedBait >= 0 && selectedBait < baits.length && baits[selectedBait] > 0) {
            ms += BAIT_BITE_BONUS_MS[selectedBait];
        }
        if (hasLandingNet) ms += NET_BITE_BONUS_MS;
        return ms;
    }

    /** 单条鱼的卖价（买了保温箱 +25%，四舍五入）。 */
    public int fishSellPrice(int type) {
        if (type < 0 || type >= FISH_PRICE.length) return 0;
        int p = FISH_PRICE[type];
        if (hasCooler) return (p * 5 + 2) / 4;
        return p;
    }

    public boolean sellFish(int type) {
        if (type < 0 || type >= FISH_NAMES.length) return false;
        if (fish[type] <= 0) return false;
        fish[type]--;
        money += fishSellPrice(type);
        return true;
    }

    /** 某品级在鱼篓里的条数。 */
    public int fishCountByRarity(int rarity) {
        int n = 0;
        for (int i = 0; i < fish.length; i++) if (FISH_RARITY[i] == rarity) n += fish[i];
        return n;
    }

    /** 某品级鱼篓卖价合计（含保温箱加成）。 */
    public int fishValueByRarity(int rarity) {
        int v = 0;
        for (int i = 0; i < fish.length; i++) if (FISH_RARITY[i] == rarity) v += fish[i] * fishSellPrice(i);
        return v;
    }

    /** 港口「收鱼」：卖光某个品级的鱼，返回获得金币（0 表示该品级没鱼）。 */
    public int sellFishByRarity(int rarity) {
        int total = 0;
        for (int i = 0; i < fish.length; i++) {
            if (FISH_RARITY[i] != rarity || fish[i] <= 0) continue;
            total += fish[i] * fishSellPrice(i);
            fish[i] = 0;
        }
        money += total;
        return total;
    }

    /** 港口「收鱼」：一键卖光所有鱼，返回获得金币。 */
    public int sellAllFish() {
        int total = 0;
        for (int i = 0; i < fish.length; i++) {
            if (fish[i] <= 0) continue;
            total += fish[i] * fishSellPrice(i);
            fish[i] = 0;
        }
        money += total;
        return total;
    }

    public int fishCount() {
        int n = 0;
        for (int f : fish) n += f;
        return n;
    }

    public int fishValue() {
        int v = 0;
        for (int i = 0; i < fish.length; i++) v += fish[i] * fishSellPrice(i);
        return v;
    }

    /** 图鉴已收录的鱼种数（钓到过至少一次）。 */
    public int fishDexCount() {
        int n = 0;
        for (int f : fishCaught) if (f > 0) n++;
        return n;
    }

    // ======================= 钓鱼状态机 =======================

    public String checkFishStart() {
        if (!hasRod) return "你还没有鱼竿，要先在小镇商店或港口渔具店买一根";
        String hungry = starveCheck();
        if (hungry != null) return hungry;
        if (fishState != FISHING_IDLE) return "已经在钓鱼了，先收竿";
        int cost = energyCost(COST_FISH);
        if (energy < cost) return "体力不够了（钓鱼需要 " + cost + " 体力）";
        return null;
    }

    /** 抛竿：成功返回 null，进入"等鱼咬钩"状态；按当前选中的饵料扣 1 份并锁定本次鱼竿/饵料/探鱼器加成。 */
    public String tryFishStart(long nowMs) {
        String e = checkFishStart();
        if (e != null) return e;
        int rod = hasRod ? Math.max(0, Math.min(ROD_COSTS.length - 1, rodTier)) : 0;
        int bait = -1;
        if (selectedBait >= 0 && selectedBait < baits.length && baits[selectedBait] > 0) {
            bait = selectedBait;
            baits[bait]--;
        }
        fishCastRod = rod;
        fishCastBait = bait;
        fishCastBoost = rareBoostFor(rod, bait);
        fishState = FISHING_CAST;
        int delay = 1200 + rnd.nextInt(2200) - rod * 150;
        fishBiteAtMs = nowMs + Math.max(700, delay);
        fishBiteWindowMs = BITE_WINDOW_MS + ROD_BITE_BONUS_MS[rod]
                + (bait >= 0 ? BAIT_BITE_BONUS_MS[bait] : 0)
                + (hasLandingNet ? NET_BITE_BONUS_MS : 0);
        fishEscapeAtMs = 0;
        return null;
    }

    /**
     * 推进钓鱼状态。返回 0=没变化，1=刚咬钩（可以收竿了），2=没来得及收竿、鱼跑了。
     */
    public int updateFishing(long nowMs) {
        if (fishState == FISHING_CAST && nowMs >= fishBiteAtMs) {
            fishState = FISHING_BITE;
            fishEscapeAtMs = nowMs + fishBiteWindowMs;
            return 1;
        }
        if (fishState == FISHING_BITE && nowMs >= fishEscapeAtMs) {
            fishState = FISHING_IDLE;
            return 2;
        }
        return 0;
    }

    public void cancelFishing() {
        fishState = FISHING_IDLE;
        fishBiteAtMs = 0;
        fishEscapeAtMs = 0;
    }

    /**
     * 按当前所在地图 + 本次抛竿锁定的稀有度加成抽一条鱼：
     * 先在品级上按权重抽（池塘品级上限为史诗；海港可出到神话），再在该品级、该水域的鱼里等概率抽一种。
     */
    public int pickFish() {
        int habitat = zone == ZONE_HARBOR ? HABITAT_SEA : HABITAT_POND;
        int maxTier = habitat == HABITAT_POND ? POND_MAX_RARITY : R_MYTH;
        float[] baseW = habitat == HABITAT_SEA ? TIER_WEIGHT_SEA : TIER_WEIGHT_POND;
        float[] weights = new float[R_MYTH + 1];
        float total = 0f;
        for (int t = 0; t <= maxTier; t++) {
            weights[t] = baseW[t] * (1f + fishCastBoost * t * 0.9f);
            total += weights[t];
        }
        float roll = rnd.nextFloat() * Math.max(0.0001f, total);
        int tier = maxTier;
        for (int t = 0; t <= maxTier; t++) {
            if (roll < weights[t]) { tier = t; break; }
            roll -= weights[t];
        }
        int count = 0;
        for (int i = 0; i < FISH_NAMES.length; i++) {
            if (FISH_RARITY[i] == tier && FISH_HABITAT[i] == habitat) count++;
        }
        if (count <= 0) {
            for (int i = 0; i < FISH_NAMES.length; i++) {
                if (FISH_HABITAT[i] == habitat && FISH_RARITY[i] <= maxTier) return i;
            }
            return 0;
        }
        int pick = rnd.nextInt(count);
        for (int i = 0; i < FISH_NAMES.length; i++) {
            if (FISH_RARITY[i] == tier && FISH_HABITAT[i] == habitat) {
                if (pick == 0) return i;
                pick--;
            }
        }
        return 0;
    }

    public static class ReelResult {
        public static final int TOO_EARLY = 1, CAUGHT = 2, NOT_FISHING = 3;
        public final int kind;
        public final int fishType;
        public final String msg;

        ReelResult(int kind, int fishType, String msg) {
            this.kind = kind;
            this.fishType = fishType;
            this.msg = msg;
        }
    }

    /** 收竿：咬钩窗口内 → 钓到一条鱼（进鱼篓并计入图鉴）；还在等 → 收太早鱼跑了。 */
    public ReelResult tryReel(long nowMs) {
        updateFishing(nowMs);
        if (fishState == FISHING_IDLE) {
            return new ReelResult(ReelResult.NOT_FISHING, -1, "现在没有在钓鱼");
        }
        if (fishState == FISHING_CAST) {
            fishState = FISHING_IDLE;
            return new ReelResult(ReelResult.TOO_EARLY, -1, "收竿太早了，鱼还没咬钩就被吓跑了");
        }
        fishState = FISHING_IDLE;
        int t = pickFish();
        boolean first = fishCaught[t] == 0;
        fish[t]++;
        fishCaught[t]++;
        fishCaughtType = t;
        dayFish++;
        energy = Math.max(0, energy - energyCost(COST_FISH));
        affinity += 1;
        int rarity = FISH_RARITY[t];
        String msg = "钓到了【" + RARITY_NAMES[rarity] + "】" + FISH_NAMES[t] + "×1！已放进鱼篓（能卖 "
                + fishSellPrice(t) + " 金" + (first ? " · 新图鉴收录" : "") + "）";
        return new ReelResult(ReelResult.CAUGHT, t, msg);
    }

    public static int cropIndexByName(String name) {
        if (name == null) return -1;
        String s = name.trim();
        for (int i = 0; i < CROP_NAMES.length; i++) {
            if (CROP_NAMES[i].equals(s) || CROP_EMOJI[i].equals(s)) return i;
        }
        if (s.equals("radish") || s.equals("potato") || s.equals("strawberry") || s.equals("pumpkin")) {
            if (s.startsWith("rad")) return 0;
            if (s.startsWith("pot")) return 1;
            if (s.startsWith("str")) return 2;
            return 3;
        }
        return -1;
    }

    private String invText() {
        StringBuilder sb = new StringBuilder();
        sb.append("种子");
        boolean any = false;
        for (int i = 0; i < seeds.length; i++) {
            if (seeds[i] > 0) {
                if (any) sb.append("、");
                sb.append(CROP_NAMES[i]).append("×").append(seeds[i]);
                any = true;
            }
        }
        if (!any) sb.append("无");
        sb.append("；作物");
        any = false;
        for (int i = 0; i < crops.length; i++) {
            if (crops[i] > 0) {
                if (any) sb.append("、");
                sb.append(CROP_NAMES[i]).append("×").append(crops[i]);
                any = true;
            }
        }
        if (!any) sb.append("无");
        sb.append("；鱼篓");
        any = false;
        for (int i = 0; i < fish.length; i++) {
            if (fish[i] > 0) {
                if (any) sb.append("、");
                sb.append("【").append(RARITY_NAMES[FISH_RARITY[i]]).append("】").append(FISH_NAMES[i])
                        .append("×").append(fish[i]).append("(卖").append(fishSellPrice(i)).append(")");
                any = true;
            }
        }
        if (!any) sb.append("无");
        sb.append("；树苗：普通×").append(saplings[0]).append("、果树×").append(saplings[1]).append("、灌木种子×").append(saplings[2])
                .append("；木头×").append(wood).append("；柴火×").append(firewood)
                .append("；").append(FRUIT_NAME).append("×").append(fruit)
                .append("；").append(BERRY_NAME).append("×").append(berry).append("(卖").append(BERRY_SELL).append(")")
                .append("；水桶：").append(hasBucket ? "有" : "无").append("，清水×").append(water)
                .append("；灶台：").append(stoveC >= 0 ? "已摆在(" + (stoveC + 1) + "," + (stoveR + 1) + ")" : (stoveStock > 0 ? "库存×" + stoveStock + "(未摆)" : "无"))
                .append("；路灯：库存×").append(lampStock).append("、已摆").append(lamps.size()).append("盏")
                .append("；秋千：库存×").append(swingStock).append("、已摆").append(swings.size()).append("个")
                .append("；花卉：");
        boolean anyFl = false;
        for (int i = 0; i < FLOWER_COUNT; i++) {
            if (flowers[i] > 0) {
                if (anyFl) sb.append("、");
                sb.append(FLOWER_NAMES[i]).append("×").append(flowers[i]);
                anyFl = true;
            }
        }
        if (!anyFl) sb.append("无");
        if (!bouquets.isEmpty()) {
            sb.append("；花束：");
            boolean anyB = false;
            for (Map.Entry<String, Integer> en : bouquets.entrySet()) {
                if (en.getValue() <= 0) continue;
                if (anyB) sb.append("、");
                sb.append(bouquetName(en.getKey())).append("×").append(en.getValue());
                anyB = true;
            }
            if (!anyB) sb.append("无");
        }
        sb.append("；菜肴：");
        boolean anyDish = false;
        for (int i = 0; i < DISH_COUNT; i++) {
            if (dishes[i] > 0) {
                if (anyDish) sb.append("、");
                sb.append(DISH_NAMES[i]).append("×").append(dishes[i]);
                anyDish = true;
            }
        }
        if (!anyDish) sb.append("无");
        for (CustomDishEntry ce : customDishes.values()) {
            if (ce.stock <= 0) continue;
            sb.append("、").append(customDishName(ce.key)).append("×").append(ce.stock);
        }
        if (mush > 0) sb.append("、").append(MUSH_NAME).append("×").append(mush).append("(饱食+").append(MUSH_SATIETY).append("、无特效)");
        return sb.toString();
    }

    private String rodStatusText() {
        if (!hasRod) return "未买（小镇商店或港口渔具店，竹制鱼竿" + ROD_COSTS[0] + "金）";
        return rodName() + "（咬钩收竿窗口约" + (Math.round(biteWindowMs() / 100f) / 10f) + "秒）";
    }

    private String toolStatusText() {
        return "抄网" + (hasLandingNet ? "有" : "无") + "/探鱼器" + (hasFishFinder ? "有" : "无")
                + "/保温箱" + (hasCooler ? "有" : "无");
    }

    /**
     * 给 AI 的精简状态摘要（直读数据核心）。
     * 不逐格画地图——只列出时间/熬夜状态、当前所在地图、已开垦的耕地、仓库、钓鱼和关键数值。
     */
    public String stateText() {
        StringBuilder sb = new StringBuilder();
        sb.append("【像素小农场 · 第").append(day).append("天 ").append(clockText()).append(" ").append(phaseName())
                .append(" · ").append(rain ? "🌧 雨天" : "☀️ 晴天")
                .append(" · 体力 ").append(energy).append("/").append(energyMax)
                .append(" · 饱食 ").append(satiety).append("/").append(SATIETY_MAX)
                .append(" · 金币 ").append(money)
                .append(" · 好感度 ").append(affinity)
                .append(" · 位置：").append(inside == INSIDE_HOME ? "农场·农舍屋里" : (inside == INSIDE_PARTNER ? "农场·她的小屋" : (zone == ZONE_HARBOR ? "港口海图" : "农场")))
                .append(" · 体感：").append(wetStatusText()).append("】\n");
        if (isIndoor()) {
            if (inside == INSIDE_HOME) {
                sb.append("室内：用户此刻在自己的农舍屋里（不下雨、不潮湿）。屋里有床（点床=弹出睡觉确认，睡觉只能在这里进行）、桌子（桌上有日记本，每次睡觉后会自动写下当天干了什么的简短统计，可点开看）、书架（点一下随机一闪而过一条攻略知识，不用点确认）、门（点门才能出去）。屋里不能干农活/钓鱼/开店。伴侣在屋外忙活。\n");
            } else {
                sb.append("室内：用户此刻在她的小屋里。这里只能看看（没有床可以睡、没有日记、没有书架攻略），点门才能出去；伴侣本人在屋外农场忙活。\n");
            }
        }
        if (isWet()) {
            sb.append("天气体感：现在外面下雨，用户淋雨处于「潮湿」状态，移动速度降低15%；进到农舍或她的小屋屋里就不会潮湿。\n");
        }
        if (lateStreak > 0) {
            sb.append("状态：").append(latePenaltySummary()).append("。\n");
        }
        sb.append("身体：饱食度 ").append(satiety).append("/").append(SATIETY_MAX)
                .append(satiety <= 0 ? "（饿扁了，干不了活，提醒用户打开「食物」吃菜）" : (satiety <= 20 ? "（有点饿）" : ""))
                .append("；隐藏效果：").append(activeBuffSummary()).append("。\n");
        sb.append("24×24 地图：列 col 1–24 从左到右，行 row 1–24 从上到下。用户在(")
                .append(Math.round(playerCol) + 1).append(",").append(Math.round(playerRow) + 1).append(")，你在(")
                .append(npcCol + 1).append(",").append(npcRow + 1).append(")。\n");
        if (zone == ZONE_HARBOR) {
            sb.append("当前在港口海图：四周是海水，西侧石岸小岛(列5-10,行13-18)和木栈桥平台(列9-16,行19-22)、栈道(列11-14,行15-18)可走；港口渔具店(列9-10,行16-17)建在小岛东侧，卖鱼竿升级/饵料/工具并按品级收鱼；回农场的小船(列7-8,行20-21)停在小岛南边、栈桥平台西侧海面，只能由用户点击坐回农场。用户可在海里拿鱼竿海钓（最高能钓到传说、神话级海鱼）；港口里不能 till/water/plant/harvest/种树，回农场再干农活；睡觉也必须回农场农舍。\n");
        } else {
            sb.append("固定布局：左上角农舍(列2-3,行2-3)与你的小屋(列4-5,行2-3)紧挨着；右上角大池塘(列16-23,行2-5，可钓鱼，池塘最高只能钓到史诗级)，大池塘西岸有渡口码头(列16-17,行3-4，从北侧主路往东走到头就到，用户点它坐船去港口海钓)；右下角小镇广场(列14-23,行15-21)有小镇商店(列19-20,行15-16)、旅馆(列15-16,行15-16)、民居(列22-23,行15-16)、喷泉(列18-19,行18-19)、花店(列15-16,行18-19，广场西南角)；去小镇的路是列13的土路(行4-22)，从北侧主路(行4,列2-15)一直通到小镇；土路和小镇石板都不能开垦/种树，其余草地都可以 till 开垦（锄地耗3体力）。\n");
        }
        sb.append("地点交互（没有商店/睡觉快捷按钮）：买东西必须去小镇商店或港口渔具店；睡觉必须回农场点农舍→进屋→点床（用户点农舍进门，在屋里点床弹睡觉确认，点门才出来）；农舍里点桌子能看日记、点书架会弹一条一闪而过的攻略；相邻的她的小屋也能点进去，但她的房间只能看看，不能睡觉也没有日记/攻略。你不能替用户睡觉或开店。\n");
        sb.append("时间：06:00 起床，时间自动流逝；24:00 后睡算熬夜，02:00 会撑不住昏睡（若在港口会被送回农场农舍）；连续熬夜会降体力上限，连熬2天起走路变慢。\n");
        sb.append("小镇商店：竹制鱼竿(").append(ROD_COSTS[0]).append("金，").append(hasRod ? "已有" + rodName() : "未买")
                .append(")、种子、自动浇水机(").append(SPRINKLER_COST).append("金，").append(hasSprinkler ? "已安装" : "未买")
                .append(")、斧子(").append(AXE_COST).append("金，").append(hasAxe ? "已拥有" : "未买")
                .append(")、树苗(").append(SAPLING_COST[0]).append("金)、果树苗(").append(SAPLING_COST[1])
                .append("金)、灌木种子(").append(SAPLING_COST[2]).append("金)、水桶(").append(BUCKET_COST)
                .append("金，").append(hasBucket ? "已有" : "未买").append(")、灶台(").append(STOVE_COST)
                .append("金，").append(ownsStove() ? "已有" : "未买").append(")、路灯(").append(LAMP_COST)
                .append("金/盏，可买多盏，库存×").append(lampStock).append("、已摆").append(lamps.size()).append("盏)")
                .append("、秋千(").append(SWING_COST).append("金/个，可买多个，库存×").append(swingStock)
                .append("、已摆").append(swings.size()).append("个)")
                .append(")；回收作物、木头(").append(WOOD_SELL)
                .append("金)、").append(FRUIT_NAME).append("(").append(FRUIT_SELL).append("金)、").append(BERRY_NAME)
                .append("(").append(BERRY_SELL).append("金)。\n");
        sb.append("烹饪/饱食：饱食度会随时间下降、睡觉不恢复，只能吃菜肴或不知名糊糊恢复；饿到0不能干活且走得更慢。用户可买水桶去农场池塘边打清水×")
                .append(BUCKET_CAP).append("、买灶台摆在农场空草地；砍树额外得柴火×").append(CHOP_FIREWOOD)
                .append("。在灶台可用作物/鱼/苹果/浆果/清水任意选1–3样食材开火（每次耗柴火×").append(COOK_FUEL_COST)
                .append("）：约九成任意搭配会做成这道组合专属的自创菜（有独立菜名、饱食度和隐藏效果，记入菜肴图鉴·自创菜），约一成会煮成「").append(MUSH_NAME).append("」（饱食+").append(MUSH_SATIETY)
                .append("、无特殊效果、不进菜肴图鉴）；10 道固定配方的经典菜隐藏、由用户自己摸索（你不要编造或直接报配方）；火候小游戏由用户亲手点停：最左小条没熟、最右小条烧糊、中间正好、完美区出锅×2。已发现经典菜 ")
                .append(dishDexCount()).append("/").append(DISH_COUNT).append("、自创菜 ").append(customDishCount()).append(" 道；吃菜有隐藏效果（都限时，菜肴界面上直接标出限时多久，自创菜也一样）：健走(移速+)、省力(体力消耗-)、鱼运(钓鱼稀有率+)；正在生效的效果与剩余时间见「隐藏效果」。\n");
        sb.append("环境/光线：晴天的光影是作用在地图场景上的（不是贴屏幕的光条）——清晨是偏冷的鱼肚白，正午最亮、水面有波光，黄昏光线变黄、树和房屋在地面拉出长影，树冠/草地有随光色变化的受光斑；18:15 起渐暗、19:00 入夜夜里地图变黑；雨天有雨丝和地面积水，户外淋雨会潮湿、移速-15%，进屋不潮湿，雨天所有耕地自动浇满。路灯可在小镇商店买（").append(LAMP_COST).append("金/盏），由用户摆在农场空草地，夜里灯下照亮一大片，点路灯可收回。秋千也可在小镇商店买（").append(SWING_COST).append("金/个）摆在农场空草地，点秋千可选择自己荡或和伴侣一起荡。\n");
        sb.append("花店（小镇广场西南角，列15-16行18-19）：卖 5 种花种——玫瑰").append(FLOWER_SEED_COST[0]).append("金/").append(FLOWER_DAYS[0])
                .append("天、郁金香").append(FLOWER_SEED_COST[1]).append("金/").append(FLOWER_DAYS[1])
                .append("天、向日葵").append(FLOWER_SEED_COST[2]).append("金/").append(FLOWER_DAYS[2])
                .append("天、雏菊").append(FLOWER_SEED_COST[3]).append("金/").append(FLOWER_DAYS[3])
                .append("天、薰衣草").append(FLOWER_SEED_COST[4]).append("金/").append(FLOWER_DAYS[4])
                .append("天；花种要像作物一样种在耕地里、每天浇水，开花后用收获篮收下花朵。花店还能花 ").append(BOUQUET_FEE)
                .append(" 金手工费把 1～3 朵任意搭配的花包成花束（所有搭配都能包）；花束可以送给你（伴侣），会涨好感；用户可以在花店面板里买花种/包花束/送花束。\n");
        sb.append("港口渔具店：升级鱼竿（玻璃纤维").append(ROD_COSTS[1]).append("/碳素").append(ROD_COSTS[2]).append("/海神").append(ROD_COSTS[3])
                .append("金）、4种饵料（红虫5/香腥面团12/活虾25/秘制龙王60金，按份消耗）、工具（抄网").append(TOOL_COSTS[0])
                .append("/探鱼器").append(TOOL_COSTS[1]).append("/保温箱").append(TOOL_COSTS[2]).append("金），并按品级收鱼。\n");
        if (zone == ZONE_HARBOR) {
            sb.append("仓库：").append(invText()).append("\n");
            sb.append("钓鱼：鱼竿=").append(rodStatusText()).append("；当前饵料=").append(baitSummary())
                    .append("；工具=").append(toolStatusText()).append("；鱼图鉴已收录").append(fishDexCount()).append("/").append(FISH_NAMES.length).append("。\n");
            return sb.toString();
        }
        sb.append("种树/灌木规则：树苗、果树苗、灌木种子由用户种在草地，不需要浇水，每天睡一觉长一阶段；普通树长2天成材可砍得木头×3、柴火×3；果树第2天开花、第3天结果，结果后可用 harvest 工具摘").append(FRUIT_NAME).append("（摘完回到开花状态，之后每天可再摘）；灌木种子第1天开花、第2天结浆果，结浆果后可用 harvest 工具采").append(BERRY_NAME).append("×2（采完回到开花状态，之后每天可再采）；地图自带的灌木初始就结着浆果，斧子可以铲除灌木（也得浆果×2）并变回草地。\n");
        sb.append("已开垦耕地（干=今天还没浇水，湿=已浇水；作物要当天浇过水晚上才长1天）：\n");
        int cnt = 0;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (farmBase[r][c] != SOIL) continue;
                cnt++;
                sb.append("(").append(c + 1).append(",").append(r + 1).append(") ");
                sb.append(watered[r][c] ? "湿" : "干").append(" ");
                int t = cropType[r][c];
                int ft = flowerType[r][c];
                if (ft >= 0 && ft < FLOWER_COUNT) {
                    if (flowerProgress[r][c] >= FLOWER_DAYS[ft]) {
                        sb.append(FLOWER_NAMES[ft]).append(" 已开花可收\n");
                    } else {
                        sb.append(FLOWER_NAMES[ft]).append(" 成长中(还需浇水").append(FLOWER_DAYS[ft] - flowerProgress[r][c]).append("天)\n");
                    }
                } else if (t < 0) {
                    sb.append("空\n");
                } else if (cropProgress[r][c] >= GROW_DAYS[t]) {
                    sb.append(CROP_NAMES[t]).append(" 已成熟可收\n");
                } else {
                    sb.append(CROP_NAMES[t]).append(" 成长中(还需浇水").append(GROW_DAYS[t] - cropProgress[r][c]).append("天)\n");
                }
            }
        }
        if (cnt == 0) sb.append("（还没有开垦任何地）\n");
        sb.append("已种的树：");
        int tcnt = 0;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (treeKind[r][c] > 0 && farmBase[r][c] == BLOCK && farmBlockKind[r][c] == BK_TREE) {
                    if (tcnt > 0) sb.append("；");
                    sb.append("(").append(c + 1).append(",").append(r + 1).append(")")
                            .append(treeKind[r][c] == TREE_FRUIT ? "果树" : "普通树").append(" ").append(treeStageText(c, r));
                    tcnt++;
                }
            }
        }
        if (tcnt == 0) sb.append("无");
        sb.append("\n");
        sb.append("灌木：");
        int bcnt = 0;
        for (int r = 0; r < H; r++) {
            for (int c = 0; c < W; c++) {
                if (bushKind[r][c] > 0 && farmBase[r][c] == BLOCK && farmBlockKind[r][c] == BK_BUSH) {
                    if (bcnt > 0) sb.append("；");
                    sb.append("(").append(c + 1).append(",").append(r + 1).append(")")
                            .append(bushKind[r][c] == BUSH_PLANTED ? "种植灌木" : "野灌木").append(" ").append(bushStageText(c, r));
                    bcnt++;
                }
            }
        }
        if (bcnt == 0) sb.append("无");
        sb.append("\n");
        sb.append("仓库：").append(invText()).append("\n");
        sb.append("钓鱼：鱼竿=").append(rodStatusText()).append("；当前饵料=").append(baitSummary())
                .append("；工具=").append(toolStatusText()).append("；池塘最高史诗级（在港口海钓才能钓到传说/神话）；鱼图鉴已收录")
                .append(fishDexCount()).append("/").append(FISH_NAMES.length).append("。\n");
        return sb.toString();
    }
}