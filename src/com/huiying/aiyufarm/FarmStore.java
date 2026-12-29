package com.huiying.aiyufarm;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 像素小农场本地存储：
 *  - 多存档（每个存档一个 JSON 文件，像 MC 一样选档 / 开新档 / 自动保存）
 *  - 设置（时间流速、摇杆大小、摇杆模式、自动保存、新手教程是否完成）
 */
public class FarmStore {

    private static final String PREFS = "aiyu_farm_store";

    public static class SaveInfo {
        public int id;
        public String name;
        public int day;
        public int money;
        public long savedAt;
        public int tutorialStep;
        public boolean tutorialActive;

        public String timeLabel() {
            try {
                return new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(savedAt));
            } catch (Throwable t) {
                return "";
            }
        }
    }

    public static class Loaded {
        public int id;
        public String name;
        public long savedAt;
        public FarmGame game;
        public float playerX, playerY;
        public int tutorialStep;
        public boolean tutorialActive;
    }

    private final Context ctx;
    private final SharedPreferences sp;
    private final File dir;

    public FarmStore(Context c) {
        ctx = c.getApplicationContext();
        sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        dir = new File(ctx.getFilesDir(), "saves");
        if (!dir.exists()) dir.mkdirs();
    }

    // ======================= 设置 =======================

    /** 0=慢（0.75x） 1=标准（1.0x） 2=快（1.6x） */
    public int getTimeScaleIndex() {
        int i = sp.getInt("time_scale", 1);
        return i < 0 || i > 2 ? 1 : i;
    }

    public void setTimeScaleIndex(int i) {
        if (i < 0) i = 2;
        if (i > 2) i = 0;
        sp.edit().putInt("time_scale", i).apply();
    }

    public float getTimeScale() {
        int i = getTimeScaleIndex();
        return i == 0 ? 0.75f : (i == 2 ? 1.6f : 1.0f);
    }

    public String timeScaleLabel() {
        int i = getTimeScaleIndex();
        return i == 0 ? "慢" : (i == 2 ? "快" : "标准");
    }

    /** 0=小（0.85x） 1=中（1.0x） 2=大（1.18x） */
    public int getJoySizeIndex() {
        int i = sp.getInt("joy_size", 1);
        return i < 0 || i > 2 ? 1 : i;
    }

    public void setJoySizeIndex(int i) {
        if (i < 0) i = 2;
        if (i > 2) i = 0;
        sp.edit().putInt("joy_size", i).apply();
    }

    public float getJoyScale() {
        int i = getJoySizeIndex();
        return i == 0 ? 0.85f : (i == 2 ? 1.18f : 1.0f);
    }

    public String joySizeLabel() {
        int i = getJoySizeIndex();
        return i == 0 ? "小" : (i == 2 ? "大" : "中");
    }

    /** 摇杆模式：0=固定左下角（聊天栏下方）；1=动态（在左侧聊天栏下方预留区按住拖动，松手复位）。 */
    public int getJoyMode() {
        return sp.getInt("joy_mode", 0) == 1 ? 1 : 0;
    }

    public void setJoyMode(int mode) {
        sp.edit().putInt("joy_mode", mode == 1 ? 1 : 0).apply();
    }

    public String joyModeLabel() {
        return getJoyMode() == 1 ? "动态" : "固定";
    }

    public boolean isAutoSave() {
        return sp.getBoolean("auto_save", true);
    }

    public void setAutoSave(boolean v) {
        sp.edit().putBoolean("auto_save", v).apply();
    }

    public boolean isTutorialDone() {
        return sp.getBoolean("tutorial_done", false);
    }

    public void setTutorialDone(boolean v) {
        sp.edit().putBoolean("tutorial_done", v).apply();
    }

    // ======================= 背景音乐设置 / 导入的 MP3 =======================

    /** 背景音乐开关（默认开启，可在主界面「背景音乐」里随时关闭）。 */
    public boolean isMusicOn() {
        return sp.getBoolean("music_on", true);
    }

    public void setMusicOn(boolean v) {
        sp.edit().putBoolean("music_on", v).apply();
    }

    /** 当前选中的曲目 key：内置 builtin_1 / builtin_2，或导入的 file:<文件名>。 */
    public String getSelectedMusic() {
        String s = sp.getString("music_selected", "");
        return s == null ? "" : s;
    }

    public void setSelectedMusic(String key) {
        sp.edit().putString("music_selected", key == null ? "" : key).apply();
    }

    /** 播放模式：0=顺序播放，1=随机播放，2=单曲循环。 */
    public int getMusicMode() {
        int m = sp.getInt("music_mode", 0);
        return m < 0 || m > 2 ? 0 : m;
    }

    public void setMusicMode(int mode) {
        int m = mode < 0 || mode > 2 ? 0 : mode;
        sp.edit().putInt("music_mode", m).apply();
    }

    private File musicDir() {
        File d = new File(ctx.getFilesDir(), "music");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** 已导入的 MP3 文件列表（按导入时间从新到旧）。 */
    public List<File> listImportedMusic() {
        List<File> out = new ArrayList<>();
        File[] fs = musicDir().listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(".mp3")) out.add(f);
            }
        }
        Collections.sort(out, new Comparator<File>() {
            @Override public int compare(File a, File b) {
                int c = Long.compare(b.lastModified(), a.lastModified());
                return c != 0 ? c : a.getName().compareTo(b.getName());
            }
        });
        return out;
    }

    /** 从内部文件名还原用户看到的曲名（去掉 m_时间戳_ 前缀和 .mp3 后缀）。 */
    public static String importedMusicDisplayName(File f) {
        if (f == null) return "我的音乐";
        String n = f.getName();
        if (n.startsWith("m_")) {
            int us = n.indexOf('_', 2);
            if (us > 0 && us + 1 < n.length()) n = n.substring(us + 1);
        }
        if (n.toLowerCase(Locale.ROOT).endsWith(".mp3")) n = n.substring(0, n.length() - 4);
        n = n.trim();
        return n.isEmpty() ? "我的音乐" : n;
    }

    /** 把用户选择的 MP3 复制到应用内部目录，返回内部文件名；失败抛异常。 */
    public String importMusic(InputStream in, String displayName) throws Exception {
        if (in == null) throw new Exception("无法读取文件");
        String base = displayName == null ? "我的音乐" : displayName.trim();
        if (base.toLowerCase(Locale.ROOT).endsWith(".mp3")) base = base.substring(0, base.length() - 4);
        base = base.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").trim();
        if (base.isEmpty()) base = "我的音乐";
        if (base.length() > 36) base = base.substring(0, 36);
        File dir = musicDir();
        long ts = System.currentTimeMillis();
        String fname = "m_" + ts + "_" + base + ".mp3";
        while (new File(dir, fname).exists()) {
            ts++;
            fname = "m_" + ts + "_" + base + ".mp3";
        }
        File out = new File(dir, fname);
        FileOutputStream fos = null;
        boolean ok = false;
        try {
            fos = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 80L * 1024 * 1024) throw new Exception("文件太大（超过 80MB）");
                fos.write(buf, 0, n);
            }
            fos.flush();
            ok = true;
            return fname;
        } finally {
            try { if (fos != null) fos.close(); } catch (Throwable ignore) { }
            try { in.close(); } catch (Throwable ignore) { }
            if (!ok) { try { out.delete(); } catch (Throwable ignore) { } }
        }
    }

    // ======================= 存档列表 =======================

    private File fileFor(int id) {
        return new File(dir, "save_" + id + ".json");
    }

    public List<SaveInfo> listSaves() {
        List<SaveInfo> out = new ArrayList<>();
        File[] fs = dir.listFiles();
        if (fs != null) {
            for (File f : fs) {
                if (!f.isFile() || !f.getName().startsWith("save_") || !f.getName().endsWith(".json")) continue;
                try {
                    JSONObject o = new JSONObject(readText(f));
                    SaveInfo info = new SaveInfo();
                    info.id = o.optInt("id", parseId(f.getName()));
                    info.name = o.optString("name", "农场存档");
                    info.day = o.optInt("day", 1);
                    info.money = o.optInt("money", 0);
                    info.savedAt = o.optLong("savedAt", f.lastModified());
                    info.tutorialStep = o.optInt("tutorialStep", 0);
                    info.tutorialActive = o.optBoolean("tutorialActive", false);
                    out.add(info);
                } catch (Throwable ignore) { }
            }
        }
        Collections.sort(out, new Comparator<SaveInfo>() {
            @Override public int compare(SaveInfo a, SaveInfo b) {
                return Long.compare(b.savedAt, a.savedAt);
            }
        });
        return out;
    }

    private int parseId(String filename) {
        try {
            int a = filename.indexOf("save_") + 5;
            int b = filename.lastIndexOf(".json");
            return Integer.parseInt(filename.substring(a, b));
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 新开一个存档：初始第 1 天，自动命名「新农场 N」。 */
    public SaveInfo createNewSave() {
        int id = sp.getInt("next_save_id", 1);
        if (id < 1) id = 1;
        while (fileFor(id).exists() && id < 100000) id++;
        int seq = sp.getInt("save_seq", 0) + 1;
        sp.edit().putInt("next_save_id", id + 1).putInt("save_seq", seq).apply();
        String name = "新农场 " + seq;
        FarmGame g = new FarmGame();
        SaveInfo info = new SaveInfo();
        info.id = id;
        info.name = name;
        info.day = g.day;
        info.money = g.money;
        info.savedAt = System.currentTimeMillis();
        info.tutorialStep = 0;
        info.tutorialActive = false;
        try {
            writeRaw(info, g, g.playerCol, g.playerRow, 0, false);
        } catch (Throwable ignore) { }
        return info;
    }

    public boolean save(int id, String name, FarmGame g, float playerX, float playerY,
                        int tutorialStep, boolean tutorialActive) {
        if (g == null || id < 1) return false;
        SaveInfo info = new SaveInfo();
        info.id = id;
        info.name = name == null || name.trim().isEmpty() ? ("农场存档 " + id) : name;
        info.day = g.day;
        info.money = g.money;
        info.savedAt = System.currentTimeMillis();
        info.tutorialStep = tutorialStep;
        info.tutorialActive = tutorialActive;
        try {
            writeRaw(info, g, playerX, playerY, tutorialStep, tutorialActive);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void writeRaw(SaveInfo info, FarmGame g, float px, float py,
                          int tutorialStep, boolean tutorialActive) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", info.id);
        o.put("name", info.name);
        o.put("savedAt", info.savedAt);
        o.put("day", g.day);
        o.put("money", g.money);
        o.put("energy", g.energy);
        o.put("energyMax", g.energyMax);
        o.put("rain", g.rain);
        o.put("affinity", g.affinity);
        o.put("playerX", px);
        o.put("playerY", py);
        o.put("playerCol", g.playerCol);
        o.put("playerRow", g.playerRow);
        o.put("npcCol", g.npcCol);
        o.put("npcRow", g.npcRow);
        o.put("clockMin", g.clockMin);
        o.put("lateStreak", g.lateStreak);
        o.put("zone", g.zone);
        o.put("hasSprinkler", g.hasSprinkler);
        o.put("hasBait", g.hasBait);
        o.put("hasRod", g.hasRod);
        o.put("rodTier", g.rodTier);
        o.put("hasLandingNet", g.hasLandingNet);
        o.put("hasFishFinder", g.hasFishFinder);
        o.put("hasCooler", g.hasCooler);
        o.put("selectedBait", g.selectedBait);
        o.put("hasAxe", g.hasAxe);
        o.put("wood", g.wood);
        o.put("fruit", g.fruit);
        o.put("berry", g.berry);
        o.put("satiety", g.satiety);
        o.put("satietyAcc", g.satietyAcc);
        o.put("hasBucket", g.hasBucket);
        o.put("water", g.water);
        o.put("firewood", g.firewood);
        o.put("stoveStock", g.stoveStock);
        o.put("stoveC", g.stoveC);
        o.put("stoveR", g.stoveR);
        o.put("tutorialStep", tutorialStep);
        o.put("tutorialActive", tutorialActive);

        JSONArray seeds = new JSONArray();
        for (int v : g.seeds) seeds.put(v);
        o.put("seeds", seeds);
        JSONArray flowerSeeds = new JSONArray();
        for (int v : g.flowerSeeds) flowerSeeds.put(v);
        o.put("flowerSeeds", flowerSeeds);
        JSONArray flowers = new JSONArray();
        for (int v : g.flowers) flowers.put(v);
        o.put("flowers", flowers);
        JSONArray bouquets = new JSONArray();
        for (java.util.Map.Entry<String, Integer> en : g.bouquets.entrySet()) {
            if (en.getValue() == null || en.getValue() <= 0) continue;
            JSONObject bo = new JSONObject();
            bo.put("key", en.getKey());
            bo.put("count", en.getValue());
            bouquets.put(bo);
        }
        o.put("bouquets", bouquets);
        o.put("bouquetsGiven", g.bouquetsGiven);
        JSONArray saplings = new JSONArray();
        for (int v : g.saplings) saplings.put(v);
        o.put("saplings", saplings);
        JSONArray crops = new JSONArray();
        for (int v : g.crops) crops.put(v);
        o.put("crops", crops);
        JSONArray fish = new JSONArray();
        for (int v : g.fish) fish.put(v);
        o.put("fish", fish);
        JSONArray fishCaught = new JSONArray();
        for (int v : g.fishCaught) fishCaught.put(v);
        o.put("fishCaught", fishCaught);
        JSONArray baits = new JSONArray();
        for (int v : g.baits) baits.put(v);
        o.put("baits", baits);
        JSONArray dishes = new JSONArray();
        for (int v : g.dishes) dishes.put(v);
        o.put("dishes", dishes);
        JSONArray dishCooked = new JSONArray();
        for (int v : g.dishCooked) dishCooked.put(v);
        o.put("dishCooked", dishCooked);
        JSONArray customDishes = new JSONArray();
        for (FarmGame.CustomDishEntry e : g.customDishes.values()) {
            JSONObject eo = new JSONObject();
            eo.put("key", e.key);
            eo.put("stock", e.stock);
            eo.put("cooked", e.cooked);
            customDishes.put(eo);
        }
        o.put("customDishes", customDishes);
        o.put("mush", g.mush);
        JSONArray buffMin = new JSONArray();
        for (int v : g.buffMin) buffMin.put(v);
        o.put("buffMin", buffMin);
        JSONArray buffPower = new JSONArray();
        for (float v : g.buffPower) buffPower.put((double) v);
        o.put("buffPower", buffPower);
        o.put("inside", g.inside);
        o.put("lampStock", g.lampStock);
        JSONArray lamps = new JSONArray();
        for (int[] lp : g.lamps) {
            JSONObject lo = new JSONObject();
            lo.put("c", lp[0]);
            lo.put("r", lp[1]);
            lamps.put(lo);
        }
        o.put("lamps", lamps);
        o.put("swingStock", g.swingStock);
        JSONArray swings = new JSONArray();
        for (int[] sp : g.swings) {
            JSONObject so = new JSONObject();
            so.put("c", sp[0]);
            so.put("r", sp[1]);
            swings.put(so);
        }
        o.put("swings", swings);
        JSONArray diary = new JSONArray();
        for (String line : g.diary) diary.put(line);
        o.put("diary", diary);
        o.put("dayTill", g.dayTill);
        o.put("dayWater", g.dayWater);
        o.put("dayPlant", g.dayPlant);
        o.put("dayHarvest", g.dayHarvest);
        o.put("dayChop", g.dayChop);
        o.put("dayTree", g.dayTree);
        o.put("dayFish", g.dayFish);
        o.put("dayCook", g.dayCook);
        o.put("dayEat", g.dayEat);
        o.put("dayStartMoney", g.dayStartMoney);

        // 即使在港口存档，农场耕地/树也始终按农场自己的地图序列化，避免海图覆盖农田
        int[][] sb = g.zone == FarmGame.ZONE_HARBOR ? g.farmBaseMap() : g.base;
        char[][] kb = g.zone == FarmGame.ZONE_HARBOR ? g.farmBlockKindMap() : g.blockKind;
        JSONArray soil = new JSONArray();
        JSONArray wet = new JSONArray();
        JSONArray ct = new JSONArray();
        JSONArray cp = new JSONArray();
        JSONArray ftArr = new JSONArray();
        JSONArray fpArr = new JSONArray();
        JSONArray clearedTrees = new JSONArray();
        JSONArray trees = new JSONArray();
        JSONArray bushes = new JSONArray();
        for (int r = 0; r < FarmGame.H; r++) {
            for (int c = 0; c < FarmGame.W; c++) {
                int idx = r * FarmGame.W + c;
                if (sb[r][c] == FarmGame.SOIL) soil.put(idx);
                if (g.watered[r][c]) wet.put(idx);
                ct.put(g.cropType[r][c]);
                cp.put(g.cropProgress[r][c]);
                ftArr.put(g.flowerType[r][c]);
                fpArr.put(g.flowerProgress[r][c]);
                boolean treeHere = sb[r][c] == FarmGame.BLOCK && kb[r][c] == FarmGame.BK_TREE;
                // 地图自带的树被砍掉后记录位置，读档时不再复原
                if (g.originalTree[r][c] && !treeHere) clearedTrees.put(idx);
                // 玩家种下的树：位置 + 种类 + 成长阶段
                if (g.treeKind[r][c] > 0 && treeHere) {
                    JSONObject tr = new JSONObject();
                    tr.put("idx", idx);
                    tr.put("kind", g.treeKind[r][c]);
                    tr.put("prog", g.treeProgress[r][c]);
                    trees.put(tr);
                }
                // 灌木：地图自带的野灌木和玩家种下的灌木都记录，被采/被铲除/成长阶段都能原样恢复
                boolean bushHere = sb[r][c] == FarmGame.BLOCK && kb[r][c] == FarmGame.BK_BUSH;
                if (g.bushKind[r][c] > 0 && bushHere) {
                    JSONObject bu = new JSONObject();
                    bu.put("idx", idx);
                    bu.put("kind", g.bushKind[r][c]);
                    bu.put("prog", g.bushProgress[r][c]);
                    bushes.put(bu);
                }
            }
        }
        o.put("soil", soil);
        o.put("wet", wet);
        o.put("cropType", ct);
        o.put("cropProgress", cp);
        o.put("flowerType", ftArr);
        o.put("flowerProgress", fpArr);
        o.put("clearedTrees", clearedTrees);
        o.put("trees", trees);
        o.put("bushes", bushes);

        File f = fileFor(info.id);
        File tmp = new File(dir, "save_" + info.id + ".tmp");
        byte[] data = o.toString().getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            fos.write(data);
            fos.flush();
        }
        if (f.exists()) f.delete();
        if (!tmp.renameTo(f)) {
            // 极少数文件系统 rename 失败：直接覆盖写目标
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(data);
                fos.flush();
            }
            tmp.delete();
        }
    }

    public Loaded load(int id) {
        File f = fileFor(id);
        if (!f.exists()) return null;
        try {
            JSONObject o = new JSONObject(readText(f));
            FarmGame g = new FarmGame();
            Loaded out = new Loaded();
            out.id = o.optInt("id", id);
            out.name = o.optString("name", "农场存档");
            out.savedAt = o.optLong("savedAt", f.lastModified());
            out.game = g;
            out.tutorialStep = o.optInt("tutorialStep", 0);
            out.tutorialActive = o.optBoolean("tutorialActive", false);

            g.day = o.optInt("day", 1);
            g.money = o.optInt("money", 100);
            g.energyMax = o.optInt("energyMax", FarmGame.ENERGY_MAX);
            g.energy = Math.max(0, Math.min(o.optInt("energy", g.energyMax), g.energyMax));
            g.rain = o.optBoolean("rain", false);
            g.affinity = o.optInt("affinity", 0);
            g.playerCol = o.optInt("playerCol", 2);
            g.playerRow = o.optInt("playerRow", 3);
            g.npcCol = o.optInt("npcCol", 4);
            g.npcRow = o.optInt("npcRow", 3);
            out.playerX = (float) o.optDouble("playerX", g.playerCol);
            out.playerY = (float) o.optDouble("playerY", g.playerRow);
            g.clockMin = o.optInt("clockMin", FarmGame.DAY_START_MIN);
            g.lateStreak = o.optInt("lateStreak", 0);
            int savedZone = o.optInt("zone", FarmGame.ZONE_FARM) == FarmGame.ZONE_HARBOR
                    ? FarmGame.ZONE_HARBOR : FarmGame.ZONE_FARM;
            g.hasSprinkler = o.optBoolean("hasSprinkler", false);
            g.hasBait = o.optBoolean("hasBait", false);
            g.hasRod = o.optBoolean("hasRod", false);
            g.rodTier = Math.max(0, Math.min(FarmGame.ROD_COSTS.length - 1, o.optInt("rodTier", 0)));
            g.hasLandingNet = o.optBoolean("hasLandingNet", false);
            g.hasFishFinder = o.optBoolean("hasFishFinder", false);
            g.hasCooler = o.optBoolean("hasCooler", false);
            g.hasAxe = o.optBoolean("hasAxe", false);
            g.wood = Math.max(0, o.optInt("wood", 0));
            g.fruit = Math.max(0, o.optInt("fruit", 0));
            g.berry = Math.max(0, o.optInt("berry", 0));
            g.satiety = Math.max(0, Math.min(FarmGame.SATIETY_MAX, o.optInt("satiety", FarmGame.SATIETY_MAX)));
            g.satietyAcc = Math.max(0, o.optInt("satietyAcc", 0)) % FarmGame.SATIETY_DRAIN_MINUTES;
            g.hasBucket = o.optBoolean("hasBucket", false);
            g.water = Math.max(0, Math.min(FarmGame.BUCKET_CAP, o.optInt("water", 0)));
            g.firewood = Math.max(0, o.optInt("firewood", 0));
            g.stoveStock = Math.max(0, Math.min(1, o.optInt("stoveStock", 0)));
            g.stoveC = o.optInt("stoveC", -1);
            g.stoveR = o.optInt("stoveR", -1);
            g.lampStock = Math.max(0, o.optInt("lampStock", 0));
            g.swingStock = Math.max(0, o.optInt("swingStock", 0));
            g.bouquetsGiven = Math.max(0, o.optInt("bouquetsGiven", 0));
            g.diary.clear();
            JSONArray diary = o.optJSONArray("diary");
            if (diary != null) {
                for (int i = 0; i < diary.length() && g.diary.size() < 30; i++) {
                    String line = diary.optString(i, "");
                    if (line != null && !line.isEmpty()) g.diary.add(line);
                }
            }
            g.dayTill = Math.max(0, o.optInt("dayTill", 0));
            g.dayWater = Math.max(0, o.optInt("dayWater", 0));
            g.dayPlant = Math.max(0, o.optInt("dayPlant", 0));
            g.dayHarvest = Math.max(0, o.optInt("dayHarvest", 0));
            g.dayChop = Math.max(0, o.optInt("dayChop", 0));
            g.dayTree = Math.max(0, o.optInt("dayTree", 0));
            g.dayFish = Math.max(0, o.optInt("dayFish", 0));
            g.dayCook = Math.max(0, o.optInt("dayCook", 0));
            g.dayEat = Math.max(0, o.optInt("dayEat", 0));
            g.dayStartMoney = o.optInt("dayStartMoney", g.money);

            readIntArray(o.optJSONArray("seeds"), g.seeds);
            readIntArray(o.optJSONArray("flowerSeeds"), g.flowerSeeds);
            readIntArray(o.optJSONArray("flowers"), g.flowers);
            g.bouquets.clear();
            JSONArray bouquets = o.optJSONArray("bouquets");
            if (bouquets != null) {
                for (int i = 0; i < bouquets.length(); i++) {
                    JSONObject bo = bouquets.optJSONObject(i);
                    if (bo == null) continue;
                    int[] parsed = FarmGame.parseBouquetKey(bo.optString("key", ""));
                    if (parsed == null) continue;
                    StringBuilder ks = new StringBuilder();
                    for (int j = 0; j < parsed.length; j++) { if (j > 0) ks.append('-'); ks.append(parsed[j]); }
                    int cnt = Math.max(0, bo.optInt("count", 0));
                    if (cnt > 0) g.bouquets.put(ks.toString(), cnt);
                }
            }
            readIntArray(o.optJSONArray("saplings"), g.saplings);
            readIntArray(o.optJSONArray("crops"), g.crops);
            readIntArray(o.optJSONArray("fish"), g.fish);
            JSONArray fishCaught = o.optJSONArray("fishCaught");
            if (fishCaught != null) {
                readIntArray(fishCaught, g.fishCaught);
            } else {
                // 旧存档没有图鉴字段：把鱼篓里现有的鱼算作已收录
                for (int i = 0; i < g.fish.length; i++) g.fishCaught[i] = g.fish[i];
            }
            JSONArray baits = o.optJSONArray("baits");
            if (baits != null) {
                readIntArray(baits, g.baits);
                g.selectedBait = o.optInt("selectedBait", -1);
                if (g.selectedBait < -1 || g.selectedBait >= g.baits.length) g.selectedBait = -1;
            } else if (g.hasBait) {
                // 旧存档的「高级鱼饵」一次性买断 → 折算成 3 份秘制龙王饵并自动挂上
                g.baits[3] = 3;
                g.selectedBait = 3;
            } else {
                g.selectedBait = -1;
            }
            readIntArray(o.optJSONArray("dishes"), g.dishes);
            readIntArray(o.optJSONArray("dishCooked"), g.dishCooked);
            g.customDishes.clear();
            JSONArray customDishes = o.optJSONArray("customDishes");
            if (customDishes != null) {
                for (int i = 0; i < customDishes.length(); i++) {
                    JSONObject eo = customDishes.optJSONObject(i);
                    if (eo == null) continue;
                    String key = eo.optString("key", "");
                    int[] parsed = FarmGame.parseComboKey(key);
                    if (parsed == null) continue;
                    String canon = FarmGame.cookComboKey(parsed, parsed.length);
                    if (canon == null || g.matchRecipe(parsed, parsed.length) >= 0) continue; // 固定配方不存入自创菜
                    int stock = Math.max(0, eo.optInt("stock", 0));
                    int cooked = Math.max(0, eo.optInt("cooked", 0));
                    if (stock == 0 && cooked == 0) continue;
                    if (cooked < 1) cooked = Math.max(1, stock);
                    FarmGame.CustomDishEntry e = new FarmGame.CustomDishEntry();
                    e.key = canon;
                    e.stock = stock;
                    e.cooked = cooked;
                    g.customDishes.put(canon, e);
                }
            }
            g.mush = Math.max(0, o.optInt("mush", 0));
            readIntArray(o.optJSONArray("buffMin"), g.buffMin);
            readFloatArray(o.optJSONArray("buffPower"), g.buffPower);
            for (int b = 0; b < g.buffMin.length; b++) {
                if (g.buffMin[b] < 0) g.buffMin[b] = 0;
                if (g.buffPower[b] < 0f) g.buffPower[b] = 0f;
                if (g.buffMin[b] == 0) g.buffPower[b] = 0f;
            }

            // 先清空会随存档变化的格子，再按存档恢复
            for (int r = 0; r < FarmGame.H; r++) {
                for (int c = 0; c < FarmGame.W; c++) {
                    g.watered[r][c] = false;
                    g.cropType[r][c] = -1;
                    g.cropProgress[r][c] = 0;
                    g.flowerType[r][c] = -1;
                    g.flowerProgress[r][c] = 0;
                    if (g.base[r][c] == FarmGame.SOIL) g.base[r][c] = FarmGame.GRASS;
                    // 先移除初始化时铺上的地图灌木和路灯，后面按存档的 bushes/lamps 列表统一恢复（旧存档在空草地上补回）
                    if (g.base[r][c] == FarmGame.BLOCK && (g.blockKind[r][c] == FarmGame.BK_BUSH || g.blockKind[r][c] == FarmGame.BK_LAMP)) {
                        g.base[r][c] = FarmGame.GRASS;
                        g.blockKind[r][c] = FarmGame.BK_NONE;
                    }
                    g.treeKind[r][c] = FarmGame.TREE_NONE;
                    g.treeProgress[r][c] = 0;
                    g.bushKind[r][c] = FarmGame.BUSH_NONE;
                    g.bushProgress[r][c] = 0;
                }
            }
            // 地图自带的树被砍掉的格子：恢复成草地（旧存档没有这个字段，全部保留）
            JSONArray clearedTrees = o.optJSONArray("clearedTrees");
            if (clearedTrees != null) {
                for (int i = 0; i < clearedTrees.length(); i++) {
                    int idx = clearedTrees.optInt(i, -1);
                    int c = idx % FarmGame.W, r = idx / FarmGame.W;
                    if (g.inBounds(c, r)) {
                        g.base[r][c] = FarmGame.GRASS;
                        g.blockKind[r][c] = FarmGame.BK_NONE;
                    }
                }
            }
            // 玩家种下的树（旧存档没有这个字段，读出来就是空地）
            JSONArray trees = o.optJSONArray("trees");
            if (trees != null) {
                for (int i = 0; i < trees.length(); i++) {
                    JSONObject tr = trees.optJSONObject(i);
                    if (tr == null) continue;
                    int idx = tr.optInt("idx", -1);
                    int c = idx % FarmGame.W, r = idx / FarmGame.W;
                    int kind = tr.optInt("kind", 0);
                    if (!g.inBounds(c, r) || (kind != FarmGame.TREE_NORMAL && kind != FarmGame.TREE_FRUIT)) continue;
                    int max = kind == FarmGame.TREE_FRUIT ? FarmGame.TREE_STAGE_FRUIT : FarmGame.TREE_STAGE_BLOOM;
                    int prog = Math.max(0, Math.min(max, tr.optInt("prog", 0)));
                    g.base[r][c] = FarmGame.BLOCK;
                    g.blockKind[r][c] = FarmGame.BK_TREE;
                    g.treeKind[r][c] = kind;
                    g.treeProgress[r][c] = prog;
                }
            }
            JSONArray soil = o.optJSONArray("soil");
            if (soil != null) {
                for (int i = 0; i < soil.length(); i++) {
                    int idx = soil.optInt(i, -1);
                    int c = idx % FarmGame.W, r = idx / FarmGame.W;
                    if (g.inBounds(c, r)) g.base[r][c] = FarmGame.SOIL;
                }
            }
            JSONArray wet = o.optJSONArray("wet");
            if (wet != null) {
                for (int i = 0; i < wet.length(); i++) {
                    int idx = wet.optInt(i, -1);
                    int c = idx % FarmGame.W, r = idx / FarmGame.W;
                    if (g.inBounds(c, r)) g.watered[r][c] = true;
                }
            }
            JSONArray ct = o.optJSONArray("cropType");
            JSONArray cp = o.optJSONArray("cropProgress");
            JSONArray ftArr = o.optJSONArray("flowerType");
            JSONArray fpArr = o.optJSONArray("flowerProgress");
            for (int idx = 0; idx < FarmGame.W * FarmGame.H; idx++) {
                int c = idx % FarmGame.W, r = idx / FarmGame.W;
                if (ct != null && idx < ct.length()) g.cropType[r][c] = ct.optInt(idx, -1);
                if (cp != null && idx < cp.length()) g.cropProgress[r][c] = cp.optInt(idx, 0);
                if (ftArr != null && idx < ftArr.length()) {
                    int ft = ftArr.optInt(idx, -1);
                    g.flowerType[r][c] = (ft >= 0 && ft < FarmGame.FLOWER_COUNT) ? ft : -1;
                }
                if (fpArr != null && idx < fpArr.length()) g.flowerProgress[r][c] = Math.max(0, fpArr.optInt(idx, 0));
                int ft = g.flowerType[r][c];
                if (ft >= 0) g.flowerProgress[r][c] = Math.min(FarmGame.FLOWER_DAYS[ft], g.flowerProgress[r][c]);
            }
            // 灌木：新存档按 bushes 列表恢复（被铲除的不会出现）；旧存档没有该字段，则在仍是空草地的地图原位长回野灌木
            JSONArray bushes = o.optJSONArray("bushes");
            if (bushes != null) {
                for (int i = 0; i < bushes.length(); i++) {
                    JSONObject bu = bushes.optJSONObject(i);
                    if (bu == null) continue;
                    int idx = bu.optInt("idx", -1);
                    int c = idx % FarmGame.W, r = idx / FarmGame.W;
                    int kind = bu.optInt("kind", 0);
                    if (!g.inBounds(c, r) || (kind != FarmGame.BUSH_WILD && kind != FarmGame.BUSH_PLANTED)) continue;
                    if (g.base[r][c] != FarmGame.GRASS || g.blockKind[r][c] != FarmGame.BK_NONE) continue;
                    int prog = Math.max(0, Math.min(FarmGame.BUSH_STAGE_FRUIT, bu.optInt("prog", 0)));
                    g.base[r][c] = FarmGame.BLOCK;
                    g.blockKind[r][c] = FarmGame.BK_BUSH;
                    g.bushKind[r][c] = kind;
                    g.bushProgress[r][c] = prog;
                }
            } else {
                for (int r = 0; r < FarmGame.H; r++) {
                    for (int c = 0; c < FarmGame.W; c++) {
                        if (!g.originalBush[r][c]) continue;
                        if (g.base[r][c] != FarmGame.GRASS || g.blockKind[r][c] != FarmGame.BK_NONE) continue;
                        g.base[r][c] = FarmGame.BLOCK;
                        g.blockKind[r][c] = FarmGame.BK_BUSH;
                        g.bushKind[r][c] = FarmGame.BUSH_WILD;
                        g.bushProgress[r][c] = FarmGame.BUSH_STAGE_FRUIT;
                    }
                }
            }
            // 恢复摆好的灶台（旧存档没有该字段，stoveC/stoveR 默认 -1）
            if (g.inBounds(g.stoveC, g.stoveR)
                    && g.base[g.stoveR][g.stoveC] == FarmGame.GRASS
                    && g.blockKind[g.stoveR][g.stoveC] == FarmGame.BK_NONE) {
                g.base[g.stoveR][g.stoveC] = FarmGame.BLOCK;
                g.blockKind[g.stoveR][g.stoveC] = FarmGame.BK_STOVE;
            } else if (g.stoveC >= 0 && g.stoveR >= 0) {
                // 位置冲突/损坏：不占格子，退回库存避免丢失
                g.stoveC = -1; g.stoveR = -1;
                g.stoveStock = Math.max(g.stoveStock, 1);
            }
            // 恢复摆好的路灯（可多盏；位置冲突的退回库存避免丢失）
            g.lamps.clear();
            JSONArray lamps = o.optJSONArray("lamps");
            if (lamps != null) {
                for (int i = 0; i < lamps.length(); i++) {
                    JSONObject lo = lamps.optJSONObject(i);
                    if (lo == null) continue;
                    int c = lo.optInt("c", -1), r = lo.optInt("r", -1);
                    if (!g.inBounds(c, r) || g.base[r][c] != FarmGame.GRASS || g.blockKind[r][c] != FarmGame.BK_NONE) {
                        g.lampStock++;
                        continue;
                    }
                    g.base[r][c] = FarmGame.BLOCK;
                    g.blockKind[r][c] = FarmGame.BK_LAMP;
                    g.lamps.add(new int[]{c, r});
                }
            }
            // 恢复摆好的秋千（可多个；位置冲突的退回库存避免丢失）
            g.swings.clear();
            JSONArray swings = o.optJSONArray("swings");
            if (swings != null) {
                for (int i = 0; i < swings.length(); i++) {
                    JSONObject so = swings.optJSONObject(i);
                    if (so == null) continue;
                    int c = so.optInt("c", -1), r = so.optInt("r", -1);
                    if (!g.inBounds(c, r) || g.base[r][c] != FarmGame.GRASS || g.blockKind[r][c] != FarmGame.BK_NONE) {
                        g.swingStock++;
                        continue;
                    }
                    g.base[r][c] = FarmGame.BLOCK;
                    g.blockKind[r][c] = FarmGame.BK_SWING;
                    g.swings.add(new int[]{c, r});
                }
            }
            // 若存档时人在港口，农场地图已按 farmBase 恢复完；最后切回存档所在地图
            g.applyZoneForLoad(savedZone);
            int savedInside = o.optInt("inside", FarmGame.INSIDE_NONE);
            g.inside = (savedZone == FarmGame.ZONE_FARM && (savedInside == FarmGame.INSIDE_HOME || savedInside == FarmGame.INSIDE_PARTNER))
                    ? savedInside : FarmGame.INSIDE_NONE;
            // 运行态重置
            g.resetClockRuntime();
            g.fishState = FarmGame.FISHING_IDLE;
            g.fishBiteAtMs = 0;
            g.fishEscapeAtMs = 0;
            g.fishCastRod = 0;
            g.fishCastBait = -1;
            g.fishCastBoost = 0f;
            g.fishCastRod = 0;
            g.fishBiteWindowMs = FarmGame.BITE_WINDOW_MS;
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    public boolean delete(int id) {
        try {
            return fileFor(id).delete();
        } catch (Throwable t) {
            return false;
        }
    }

    private static void readIntArray(JSONArray a, int[] dst) {
        if (a == null) return;
        int n = Math.min(dst.length, a.length());
        for (int i = 0; i < n; i++) dst[i] = a.optInt(i, dst[i]);
    }

    private static void readFloatArray(JSONArray a, float[] dst) {
        if (a == null) return;
        int n = Math.min(dst.length, a.length());
        for (int i = 0; i < n; i++) dst[i] = (float) a.optDouble(i, dst[i]);
    }

    private static String readText(File f) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (InputStream is = new FileInputStream(f)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}