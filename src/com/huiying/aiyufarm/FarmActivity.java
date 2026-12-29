package com.huiying.aiyufarm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.OpenableColumns;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 像素小农场（游戏包）：横屏、UI 全部在游戏画面内、右上角小程序式胶囊退出。
 * 直读数据：把农场状态读成精简摘要发给她，她像一起干活的伙伴一样按自己的节奏独立做农活（不跟人、不打扰、不锁操作）。
 * 玩法：用户自由操作，她每隔一阵自己找一件农活干；只有用户找她说话或隔很久才偶尔开口。
 */
public class FarmActivity extends Activity implements FarmView.Listener {

    /** 她自主干活的间隔（真实时间，毫秒）：不跟用户的动作绑定。 */
    private static final long COMPANION_FIRST_DELAY_MS = 2500L;
    private static final long COMPANION_MIN_GAP_MS = 7000L;
    private static final long COMPANION_MAX_GAP_MS = 11000L;
    /** 她自主干活时最多隔这么久才允许主动说一句话；用户找她说话不受限制。 */
    private static final long COMPANION_SPEECH_GAP_MS = 75000L;
    /** 她自主选农活时，尽量避开离用户这么近（曼哈顿距离）的格子，免得像跟屁虫。 */
    private static final int COMPANION_KEEP_AWAY = 3;

    private static final int MODE_WALK = FarmView.MODE_WALK, MODE_TILL = FarmView.MODE_TILL, MODE_WATER = FarmView.MODE_WATER,
            MODE_PLANT = FarmView.MODE_PLANT, MODE_HARVEST = FarmView.MODE_HARVEST, MODE_FISH = FarmView.MODE_FISH,
            MODE_AXE = FarmView.MODE_AXE, MODE_SAPLING = FarmView.MODE_SAPLING,
            MODE_BUCKET = FarmView.MODE_BUCKET, MODE_STOVE = FarmView.MODE_STOVE, MODE_LAMP = FarmView.MODE_LAMP,
            MODE_SWING = FarmView.MODE_SWING;

    private volatile PackConfig prefs;
    private FarmStore store;
    private FarmMenuView menuView;
    private FrameLayout rootView;
    private View gameRoot;
    private boolean inGame = false;
    private int currentSaveId = -1;
    private String currentSaveName = "";
    private FarmGame game;
    private FarmView farmView;
    private GameMemory mem;
    private boolean summaryShown = false;
    private boolean gameNoteSent = false;
    /** 她在游戏里实际开口的次数（用于关闭自动总结时说明同步了几句）。 */
    private volatile int herSpeechCount = 0;
    /** 关闭自动总结后，逐句同步失败只提示一次，避免刷屏。 */
    private final AtomicBoolean speechMirrorWarned = new AtomicBoolean(false);
    private boolean leavingGame = false;
    private View talkBar;
    private EditText etSay;

    private int mode = MODE_WALK;
    private int selectedSeed = 0;
    private int selectedSapling = 0;
    private boolean toolWalk = false;
    private volatile boolean retryVisible = false;
    private boolean collapseScheduled = false;

    private final AtomicBoolean busy = new AtomicBoolean(false);
    private final AtomicBoolean chatting = new AtomicBoolean(false);
    /** 进游戏打招呼/测连接进行中：期间她先不开始自主干活，等结果回来再恢复节拍。 */
    private final AtomicBoolean greetingInFlight = new AtomicBoolean(false);
    private volatile boolean destroyed = false;
    private boolean activityPaused = false;
    /** 每次睡觉/坐船换地图/读档/回主菜单都会 +1，用来丢弃过期的她在途请求与走路回调。 */
    private volatile int gameEpoch = 0;
    /** 她当前这一轮自主干活的序号；中断后旧线程不能改状态/说话。 */
    private volatile int aiSerial = 0;
    /** 她上一次主动开口（自主干活或回复用户）的时间，用于限制自主说话频率。 */
    private volatile long lastAutoSpeechAt = 0L;
    private final List<String> pendingTalk = new ArrayList<String>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Random uiRnd = new Random();

    /** 她的自主干活节拍：不跟随玩家动作触发，按自己的节奏定时找活干。 */
    private final Runnable companionRunnable = new Runnable() {
        @Override public void run() {
            if (destroyed || !inGame || activityPaused || leavingGame || game == null || farmView == null) return;
            if (farmView.isTutorialActive()) { scheduleCompanion(6000L); return; }
            if (farmView.isOverlayOpen() || (talkBar != null && talkBar.getVisibility() == View.VISIBLE)) {
                scheduleCompanion(3500L);
                return;
            }
            if (game.zone == FarmGame.ZONE_HARBOR) { scheduleCompanion(8000L); return; }
            if (greetingInFlight.get() || busy.get() || chatting.get()) { scheduleCompanion(1200L); return; }
            startCompanionTurn();
        }
    };

    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private FarmMusic music;
    private static final int REQ_IMPORT_MUSIC = 7301;

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new PackConfig(this);
        mem = new GameMemory(this, "farm");
        store = new FarmStore(this);
        music = new FarmMusic(this, store);
        setupFullscreen();

        rootView = new FrameLayout(this);
        rootView.setBackgroundColor(0xFF16210F);
        menuView = new FarmMenuView(this, store);
        menuView.setListener(new FarmMenuView.Listener() {
            @Override public void onNewSave() { startNewGame(); }
            @Override public void onLoadSave(FarmStore.SaveInfo info) {
                if (info != null) startLoadedGame(info.id, false);
            }
            @Override public void onQuit() { quitApp(); }
            @Override public void onMusicToggle() {
                if (music == null) return;
                music.setEnabled(!store.isMusicOn());
                if (menuView != null) menuView.invalidate();
            }
            @Override public void onMusicSelect(String key) {
                if (music == null || key == null) return;
                boolean ok = music.select(key);
                if (menuView != null) menuView.onMusicLibraryChanged();
                String cur = FarmMusic.displayName(store, store.getSelectedMusic());
                if (ok) Toast.makeText(FarmActivity.this, "正在播放：" + cur, Toast.LENGTH_SHORT).show();
                else Toast.makeText(FarmActivity.this, "这首播放失败了，已换回内置音乐：" + cur, Toast.LENGTH_SHORT).show();
            }
            @Override public void onMusicImport() { pickMusicFile(); }
            @Override public void onMusicMode(int mode) {
                if (music == null) return;
                music.setMode(mode);
                if (menuView != null) menuView.invalidate();
            }
        });
        rootView.addView(menuView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(rootView);
        showMenu();
        music.startIfNeeded();

        try {
            tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                @Override public void onInit(int status) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        try {
                            tts.setLanguage(Locale.SIMPLIFIED_CHINESE);
                            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                                @Override public void onStart(String utteranceId) {
                                    runOnUiThread(new Runnable() { @Override public void run() {
                                        if (music != null) music.setDucked(true);
                                    }});
                                }
                                @Override public void onDone(String utteranceId) {
                                    runOnUiThread(new Runnable() { @Override public void run() {
                                        if (music != null) music.setDucked(false);
                                    }});
                                }
                                @Override public void onError(String utteranceId) {
                                    runOnUiThread(new Runnable() { @Override public void run() {
                                        if (music != null) music.setDucked(false);
                                    }});
                                }
                                @Override public void onStop(String utteranceId, boolean interrupted) {
                                    runOnUiThread(new Runnable() { @Override public void run() {
                                        if (music != null) music.setDucked(false);
                                    }});
                                }
                            });
                            ttsReady = true;
                        } catch (Throwable ignore) { }
                    }
                }
            });
        } catch (Throwable ignore) { }
    }

    // ======================= 背景音乐：导入 MP3 =======================

    private void pickMusicFile() {
        try {
            Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            it.addCategory(Intent.CATEGORY_OPENABLE);
            it.setType("audio/*");
            startActivityForResult(it, REQ_IMPORT_MUSIC);
        } catch (Throwable t) {
            Toast.makeText(this, "找不到文件选择器，无法导入音乐", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_IMPORT_MUSIC && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) importMusicUri(uri);
        }
    }

    private void importMusicUri(Uri uri) {
        String name = null;
        String mime = null;
        Cursor c = null;
        try {
            mime = getContentResolver().getType(uri);
            c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (Throwable ignore) {
        } finally {
            try { if (c != null) c.close(); } catch (Throwable ignore) { }
        }
        if (name == null || name.trim().isEmpty()) name = "我的音乐.mp3";
        String lower = name.toLowerCase(Locale.ROOT);
        boolean isMp3 = lower.endsWith(".mp3")
                || (mime != null && (mime.toLowerCase(Locale.ROOT).contains("mpeg") || mime.toLowerCase(Locale.ROOT).contains("mp3")));
        if (!isMp3) {
            Toast.makeText(this, "请选择 .mp3 格式的音乐文件", Toast.LENGTH_LONG).show();
            return;
        }
        InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception("无法打开文件");
            String fname = store.importMusic(in, name);
            in = null;
            String key = "file:" + fname;
            store.setSelectedMusic(key);
            store.setMusicOn(true);
            boolean ok = music != null && music.select(key);
            if (menuView != null) {
                menuView.onMusicLibraryChanged();
                menuView.invalidate();
            }
            if (farmView != null) {
                farmView.onMusicLibraryChanged();
                farmView.invalidate();
            }
            String cur = FarmMusic.displayName(store, store.getSelectedMusic());
            if (ok) Toast.makeText(this, "已导入并播放：" + cur, Toast.LENGTH_LONG).show();
            else Toast.makeText(this, "导入成功，但这首歌播放失败，已换回内置音乐：" + cur, Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Toast.makeText(this, "导入失败：" + (t.getMessage() == null ? "无法读取文件" : t.getMessage()), Toast.LENGTH_LONG).show();
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignore) { }
        }
    }

    private void quitApp() {
        saveCurrent();
        try { finishAndRemoveTask(); } catch (Throwable t) { finish(); }
    }

    // ======================= 主界面 / 存档切换 =======================

    private void showMenu() {
        if (inGame) saveCurrent();
        hideTalkBar();
        inGame = false;
        leavingGame = false;
        gameEpoch++;
        aiSerial++;
        mainHandler.removeCallbacksAndMessages(null);
        if (gameRoot != null) {
            try { rootView.removeView(gameRoot); } catch (Throwable ignore) { }
            gameRoot = null;
        }
        farmView = null;
        game = null;
        talkBar = null;
        etSay = null;
        currentSaveId = -1;
        currentSaveName = "";
        busy.set(false);
        chatting.set(false);
        retryVisible = false;
        toolWalk = false;
        collapseScheduled = false;
        summaryShown = false;
        gameNoteSent = false;
        herSpeechCount = 0;
        speechMirrorWarned.set(false);
        pendingTalk.clear();
        if (menuView != null) {
            menuView.refresh();
            menuView.resetToMain();
            menuView.setVisibility(View.VISIBLE);
        }
        hideSystemBars();
    }

    private void startNewGame() {
        FarmStore.SaveInfo info = store.createNewSave();
        if (info == null) {
            Toast.makeText(this, "创建存档失败", Toast.LENGTH_SHORT).show();
            return;
        }
        startLoadedGame(info.id, true);
    }

    private void startLoadedGame(int saveId, boolean brandNew) {
        FarmStore.Loaded ld = store.load(saveId);
        if (ld == null || ld.game == null) {
            Toast.makeText(this, "读档失败，存档可能已损坏", Toast.LENGTH_LONG).show();
            menuView.refresh();
            return;
        }
        currentSaveId = saveId;
        currentSaveName = ld.name;
        game = ld.game;
        game.clockScale = store.getTimeScale();

        mode = MODE_WALK;
        selectedSeed = 0;
        selectedSapling = 0;
        toolWalk = false;
        retryVisible = false;
        collapseScheduled = false;
        busy.set(false);
        chatting.set(false);
        greetingInFlight.set(false);
        gameEpoch++;
        aiSerial++;
        lastAutoSpeechAt = SystemClock.uptimeMillis();
        mainHandler.removeCallbacks(companionRunnable);
        summaryShown = false;
        gameNoteSent = false;
        herSpeechCount = 0;
        speechMirrorWarned.set(false);
        leavingGame = false;
        pendingTalk.clear();

        farmView = new FarmView(this, store);
        farmView.setListener(this);
        farmView.setJoyScale(store.getJoyScale());
        farmView.setJoyMode(store.getJoyMode()); // 恢复玩家自己选的摇杆位置：固定左下 / 动态触摸（聊天栏下方预留区）
        farmView.setGame(game);
        farmView.setPlayerPosition(ld.playerX, ld.playerY);

        if (gameRoot != null) {
            try { rootView.removeView(gameRoot); } catch (Throwable ignore) { }
        }
        gameRoot = buildRoot();
        rootView.addView(gameRoot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        menuView.setVisibility(View.GONE);
        inGame = true;

        if (brandNew && !store.isTutorialDone()) {
            farmView.setTutorial(true, 0);
        } else if (ld.tutorialActive) {
            farmView.setTutorial(true, ld.tutorialStep);
        } else {
            farmView.setTutorial(false, 0);
        }

        refresh();
        game.startClock(SystemClock.uptimeMillis());
        hideSystemBars();
        saveCurrent();
        scheduleAutoSave();
        if (farmView.isTutorialActive()) {
            farmView.toast("新手教程开始：跟着小地图红点走～");
        } else if (brandNew) {
            farmView.toast("新存档已开启，进度会自动保存～");
        } else {
            farmView.toast("欢迎回来：" + currentSaveName + "（第" + game.day + "天）");
        }
        // 进游戏先发一次真实请求测试连接：连上了她才主动打招呼；没连上就不发欢迎语（只留一行系统提示）
        startGreetingCheck(brandNew);
        scheduleCompanion(COMPANION_FIRST_DELAY_MS);
    }

    /** 进游戏打招呼兼测试连接：只有请求成功（真正连上爱语/模型）才让她发欢迎语，失败了不发。 */
    private void startGreetingCheck(final boolean brandNew) {
        if (destroyed || game == null || !inGame) return;
        greetingInFlight.set(true);
        final int serial = ++aiSerial;
        final int epoch = gameEpoch;
        final String localGreeting;
        if (brandNew) localGreeting = "你来啦～新农场开张，我们一起慢慢把它经营起来吧！";
        else if (game.zone == FarmGame.ZONE_HARBOR) localGreeting = "你来啦～今天也一起加油，钓到大鱼记得让我看看！";
        else localGreeting = "你来啦～第" + game.day + "天，今天也一起加油吧！";
        new Thread(new Runnable() {
            @Override public void run() {
                String reply = null;
                String err = null;
                try {
                    JSONArray messages = new JSONArray();
                    JSONObject sys = new JSONObject();
                    sys.put("role", "system");
                    sys.put("content", buildSystemPrompt());
                    messages.put(sys);
                    JSONObject um = new JSONObject();
                    um.put("role", "user");
                    um.put("content", game.stateText()
                            + "\n【系统】用户刚进入游戏，请你主动跟用户打一句简短自然的招呼（类似“你来啦～…”）。"
                            + "不要调用农场动作工具，调用 talk(say=...) 说这一句，正文 content 留空。");
                    messages.put(um);
                    // 这次真实请求既是欢迎语，也是进游戏时的连接测试
                    AiyuClient.ChatResult res = AiyuClient.chatGreeting(prefs, messages, buildTalkTools(), 15000);
                    String say = extractSay(res.toolCalls);
                    reply = !say.isEmpty() ? say : (res.content == null ? "" : res.content.trim());
                } catch (Exception e) {
                    err = humanize(e);
                }
                final String fReply = reply;
                final String fErr = err;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (serial != aiSerial) return; // 已被用户聊天/换场景抢占，交给新流程处理
                        greetingInFlight.set(false);
                        if (destroyed || !inGame || epoch != gameEpoch || game == null) return;
                        if (fReply != null) {
                            // 请求成功 = 连接正常，才让她发欢迎语；模型没回文字就用本地备用欢迎语
                            String t = fReply.isEmpty() ? localGreeting : fReply;
                            lastAutoSpeechAt = SystemClock.uptimeMillis();
                            showHerSpeech(t);
                        } else if (farmView != null) {
                            // 连接失败：不发欢迎语，只留一行系统提示，避免误以为她在线
                            farmView.addChatMessage(FarmView.CHAT_SYSTEM,
                                    "（还没连上爱语，这次没让她打招呼" + (fErr == null ? "" : "：" + fErr) + "）");
                        }
                        refresh();
                        scheduleCompanion(COMPANION_FIRST_DELAY_MS);
                    }
                });
            }
        }, "farm-greet").start();
    }

    /** 保存当前存档（自动保存 / 切后台 / 退出 / 睡觉时调用）。 */
    private void saveCurrent() {
        if (!inGame || game == null || farmView == null || store == null || currentSaveId < 1) return;
        try {
            float px = farmView.getPlayerX(), py = farmView.getPlayerY();
            game.playerCol = Math.round(px);
            game.playerRow = Math.round(py);
            int step = farmView.isTutorialActive() ? farmView.getTutorialStep() : 0;
            store.save(currentSaveId, currentSaveName, game, px, py, step, farmView.isTutorialActive());
        } catch (Throwable ignore) { }
    }

    private final Runnable autoSaveRunnable = new Runnable() {
        @Override public void run() {
            if (!inGame) return;
            if (store != null && store.isAutoSave()) saveCurrent();
            mainHandler.postDelayed(this, 15000);
        }
    };

    private void scheduleAutoSave() {
        mainHandler.removeCallbacks(autoSaveRunnable);
        mainHandler.postDelayed(autoSaveRunnable, 15000);
    }

    private void removeAutoSave() {
        mainHandler.removeCallbacks(autoSaveRunnable);
    }

    private void setupFullscreen() {
        try {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        } catch (Throwable ignore) { }
        hideSystemBars();
    }

    private void hideSystemBars() {
        try {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController ctl = getWindow().getInsetsController();
            if (ctl != null) {
                ctl.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } catch (Throwable ignore) { }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 切后台：保存当前存档，暂停时钟并松开摇杆，回来不会直接跳到凌晨两点；她也不再后台干活/说话
        activityPaused = true;
        if (music != null) music.onPause();
        interruptCompanionForWorldChange();
        if (inGame) saveCurrent();
        if (game != null) game.pauseClock();
        if (farmView != null) farmView.cancelJoystick();
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityPaused = false;
        if (music != null) music.onResume();
        if (menuView != null && menuView.getVisibility() == View.VISIBLE) menuView.refresh();
        hideSystemBars();
        if (inGame && game != null) scheduleCompanion(2500L);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // 手柄里改了开关后重新打开游戏包：即使沿用同一个游戏任务，也立刻读取新设置
        prefs = new PackConfig(this);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onDestroy() {
        if (inGame) saveCurrent();
        destroyed = true;
        gameEpoch++;
        aiSerial++;
        try { mainHandler.removeCallbacksAndMessages(null); } catch (Throwable ignore) { }
        try { if (tts != null) tts.shutdown(); } catch (Throwable ignore) { }
        tts = null;
        ttsReady = false;
        if (music != null) { try { music.release(); } catch (Throwable ignore) { } music = null; }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (!inGame) {
            if (menuView != null && menuView.handleBack()) return;
            quitApp();
            return;
        }
        if (talkBar != null && talkBar.getVisibility() == View.VISIBLE) {
            hideTalkBar();
            return;
        }
        if (farmView != null && farmView.handleBack()) return;
        requestExit();
    }

    // ======================= 界面（只剩一个隐藏式游戏风输入条） =======================

    private View buildRoot() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF16210F);
        root.addView(farmView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 底部说话输入条（平时隐藏，点「说话」才出现，木框羊皮纸风格）
        final LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        GradientDrawable barBg = new GradientDrawable();
        barBg.setCornerRadius(dp(14));
        barBg.setColor(0xFF7A4A2A);
        barBg.setStroke(dp(2), 0xFF4A2A14);
        bar.setBackground(barBg);

        etSay = new EditText(this);
        etSay.setHint("和她说句话…");
        etSay.setHintTextColor(0xFFA8906E);
        etSay.setTextColor(0xFF4A3524);
        etSay.setTextSize(13);
        etSay.setSingleLine(true);
        etSay.setInputType(InputType.TYPE_CLASS_TEXT);
        etSay.setImeOptions(EditorInfo.IME_ACTION_SEND);
        GradientDrawable ebg = new GradientDrawable();
        ebg.setCornerRadius(dp(9));
        ebg.setColor(0xFFF9EFD8);
        etSay.setBackground(ebg);
        etSay.setPadding(dp(12), dp(7), dp(12), dp(7));
        etSay.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                    onSendTalk();
                    return true;
                }
                return false;
            }
        });
        bar.addView(etSay, new LinearLayout.LayoutParams(dp(250), ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView btnSend = new TextView(this);
        btnSend.setText("发送");
        btnSend.setTextColor(Color.WHITE);
        btnSend.setTextSize(13);
        btnSend.setTypeface(Typeface.DEFAULT_BOLD);
        btnSend.setGravity(Gravity.CENTER);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(dp(9));
        sbg.setColor(0xFFE86A92);
        btnSend.setBackground(sbg);
        btnSend.setPadding(dp(16), dp(8), dp(16), dp(8));
        btnSend.setClickable(true);
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onSendTalk(); }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = dp(6);
        bar.addView(btnSend, slp);

        final FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        barLp.bottomMargin = dp(10);
        bar.setVisibility(View.GONE);
        root.addView(bar, barLp);
        talkBar = bar;

        // 软键盘弹出时把输入条顶到键盘上方
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int ime = insets.getInsets(WindowInsets.Type.ime()).bottom;
                barLp.bottomMargin = dp(10) + ime;
                bar.setLayoutParams(barLp);
                return insets;
            }
        });
        return root;
    }

    private void showTalkBar() {
        if (talkBar == null) return;
        talkBar.setVisibility(View.VISIBLE);
        etSay.requestFocus();
        etSay.postDelayed(new Runnable() {
            @Override public void run() {
                try {
                    InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showSoftInput(etSay, InputMethodManager.SHOW_IMPLICIT);
                } catch (Throwable ignore) { }
            }
        }, 120);
    }

    private void hideTalkBar() {
        if (talkBar == null || talkBar.getVisibility() != View.VISIBLE) return;
        talkBar.setVisibility(View.GONE);
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(etSay.getWindowToken(), 0);
        } catch (Throwable ignore) { }
        etSay.clearFocus();
    }

    private void refresh() {
        if (farmView == null) return;
        farmView.setMode(mode, selectedSeed, selectedSapling);
        farmView.setBusy(busy.get(), retryVisible);
        farmView.invalidate();
    }

    // ======================= FarmView 回调 =======================

    @Override
    public void onToolSelected(int tool) {
        hideTalkBar();
        if (game != null && game.isIndoor() && tool != MODE_WALK) {
            mode = MODE_WALK;
            refresh();
            farmView.toast("屋里不用拿工具～直接点床/桌子/书架，或点门出去");
            return;
        }
        if (tool == MODE_PLANT && mode == MODE_PLANT) {
            selectedSeed = (selectedSeed + 1) % FarmGame.SEED_TYPES;
            refresh();
            farmView.toast("种子换成：" + FarmGame.seedName(selectedSeed) + " ×" + game.seedCount(selectedSeed)
                    + (FarmGame.isFlowerSeed(selectedSeed) ? "（花种在花店买，种在耕地里）" : "（再点种子袋继续换）"));
            return;
        }
        if (tool == MODE_SAPLING && mode == MODE_SAPLING) {
            selectedSapling = (selectedSapling + 1) % FarmGame.SAPLING_NAMES.length;
            refresh();
            farmView.toast("幼苗换成：" + FarmGame.SAPLING_NAMES[selectedSapling] + " ×" + game.saplings[selectedSapling]
                    + "（再点幼苗格继续换：树苗→果树苗→灌木种子）");
            return;
        }
        if (tool != MODE_PLANT && tool != MODE_SAPLING && mode == tool) {
            mode = MODE_WALK;
            refresh();
            farmView.toast("已收起物品，空手状态");
            return;
        }
        mode = tool;
        refresh();
        if (tool == MODE_FISH && !game.hasRod) {
            farmView.toast("还没有鱼竿～去小镇商店买竹制鱼竿（" + FarmGame.ROD_COSTS[0] + " 金），升级去港口渔具店");
        } else if (tool == MODE_AXE && !game.hasAxe) {
            farmView.toast("还没有斧子～去商店买一把（" + FarmGame.AXE_COST + " 金）");
        } else if (tool == MODE_BUCKET && !game.hasBucket) {
            farmView.toast("还没有水桶～去小镇商店买一个（" + FarmGame.BUCKET_COST + " 金），之后去池塘边打清水做饭");
        } else if (tool == MODE_BUCKET) {
            farmView.toast("手持：水桶（现有清水 ×" + game.water + "/" + FarmGame.BUCKET_CAP + "）——站在农场池塘边按右下交互键或点水面打水");
        } else if (tool == MODE_STOVE) {
            if (game.stoveStock <= 0) {
                if (game.ownsStove()) {
                    mode = MODE_WALK;
                    refresh();
                    farmView.toast("灶台已经摆在农场里了，直接点灶台就能做饭");
                    return;
                }
                farmView.toast("还没有灶台～去小镇商店买一个（" + FarmGame.STOVE_COST + " 金）");
            } else {
                farmView.toast("手持：灶台——站在农场空草地按右下交互键摆放，或直接点一块空草地");
            }
        } else if (tool == MODE_LAMP) {
            if (game.lampStock <= 0) {
                mode = MODE_WALK;
                refresh();
                farmView.toast("还没有路灯～去小镇商店买一个（" + FarmGame.LAMP_COST + " 金），可以多买几盏照亮农场");
                return;
            }
            farmView.toast("手持：路灯 ×" + game.lampStock + "——站在农场空草地按右下交互键（默认脚底下）摆放，或直接点草地；夜晚自动照亮一大片，点路灯可以收回");
        } else if (tool == MODE_SWING) {
            if (game.swingStock <= 0) {
                mode = MODE_WALK;
                refresh();
                if (game.placedSwingCount() > 0) {
                    int[] sp = game.swings.get(game.swings.size() - 1);
                    farmView.openSwing(sp[0], sp[1]);
                } else {
                    farmView.toast("还没有秋千～去小镇商店买一个（" + FarmGame.SWING_COST + " 金），摆在农场草地可以自己荡或和她一起荡");
                }
                return;
            }
            farmView.toast("手持：秋千 ×" + game.swingStock + "——站在农场空草地按右下交互键（默认脚底下）摆放，或直接点草地；摆好点秋千就能自己荡或和她一起荡");
        } else if (tool == MODE_PLANT) {
            farmView.toast("手持：" + FarmGame.seedName(selectedSeed) + " ×" + game.seedCount(selectedSeed)
                    + "（再点种子袋换品种，站在耕地按右下交互键播种）");
        } else if (tool == MODE_SAPLING) {
            if (selectedSapling == 2) {
                farmView.toast("手持：灌木种子 ×" + game.saplings[2]
                        + "（再点幼苗格换品种；站在草地上按右下交互键种下，第1天开花、第2天结浆果）");
            } else {
                farmView.toast("手持：" + FarmGame.SAPLING_NAMES[selectedSapling] + " ×" + game.saplings[selectedSapling]
                        + "（再点幼苗格换品种，站在草地上按右下交互键种下）");
            }
        } else if (tool == MODE_TILL || tool == MODE_WATER) {
            farmView.toast("手持：" + heldToolName(tool) + "（按右下交互键对脚底下这一格" + heldToolVerb(tool) + "，也可以点地图格子）");
        } else {
            farmView.toast("手持：" + heldToolName(tool) + "（点地图或按右下交互键" + heldToolVerb(tool) + "）");
        }
    }

    @Override
    public void onSeedSelected(int seed) {
        hideTalkBar();
        if (seed < 0 || seed >= FarmGame.SEED_TYPES) return;
        selectedSeed = seed;
        mode = MODE_PLANT;
        refresh();
        String sn = FarmGame.seedName(seed);
        int cnt = game.seedCount(seed);
        if (cnt <= 0) {
            farmView.toast("仓库里没有" + sn + "，去" + (FarmGame.isFlowerSeed(seed) ? "花店（小镇广场西南角）" : "小镇商店") + "买一些吧");
        } else if (FarmGame.isFlowerSeed(seed)) {
            farmView.toast("手持：" + sn + " ×" + cnt + "，站在耕地按右下交互键播种（每天浇水，开花后用收获篮收获）");
        } else {
            farmView.toast("手持：" + sn + " ×" + cnt + "，站在耕地按右下交互键播种");
        }
    }

    @Override
    public void onSaplingSelected(int type) {
        hideTalkBar();
        if (type < 0 || type >= FarmGame.SAPLING_NAMES.length) return;
        selectedSapling = type;
        mode = MODE_SAPLING;
        refresh();
        if (game.saplings[type] <= 0) {
            farmView.toast("仓库里没有" + FarmGame.SAPLING_NAMES[type] + "，去小镇商店买一些吧");
        } else if (type == 2) {
            farmView.toast("手持：灌木种子 ×" + game.saplings[2]
                    + "，站在草地上按右下交互键种下（第1天开花、第2天结浆果，采完睡一觉再结果）");
        } else {
            farmView.toast("手持：" + FarmGame.SAPLING_NAMES[type] + " ×" + game.saplings[type]
                    + "，站在草地上按右下交互键种下（道路/石板/耕地不能种）");
        }
    }

    private String heldToolName(int tool) {
        if (tool == MODE_TILL) return "锄头";
        if (tool == MODE_WATER) return "水壶";
        if (tool == MODE_PLANT) return "种子袋";
        if (tool == MODE_HARVEST) return "收获篮";
        if (tool == MODE_FISH) return "鱼竿";
        if (tool == MODE_AXE) return "斧子";
        if (tool == MODE_SAPLING) return FarmGame.SAPLING_NAMES[selectedSapling];
        if (tool == MODE_BUCKET) return "水桶";
        if (tool == MODE_STOVE) return "灶台";
        if (tool == MODE_LAMP) return "路灯";
        if (tool == MODE_SWING) return "秋千";
        return "空手";
    }

    private String heldToolVerb(int tool) {
        if (tool == MODE_TILL) return "开垦";
        if (tool == MODE_WATER) return "浇水";
        if (tool == MODE_PLANT) return "播种";
        if (tool == MODE_HARVEST) return "收获";
        if (tool == MODE_FISH) return "钓鱼";
        if (tool == MODE_AXE) return "砍/铲";
        if (tool == MODE_SAPLING) return selectedSapling == 1 ? "种果树" : (selectedSapling == 2 ? "种灌木" : "种树");
        if (tool == MODE_BUCKET) return "打水";
        if (tool == MODE_STOVE) return "摆灶台";
        if (tool == MODE_LAMP) return "摆路灯";
        if (tool == MODE_SWING) return "摆秋千";
        return "交互";
    }

    /**
     * 右下圆形交互键：
     *  - 锄地/浇水/播种/种树：默认只作用于脚底下这一格，不再自动找面前/附近；
     *  - 收获/砍树：先看脚底下（成熟作物可以直接站上去收），再自动找附近可收的作物/结果的果树/可砍的树；
     *  - 钓鱼时负责抛竿和收竿。
     */
    @Override
    public void onInteract() {
        hideTalkBar();
        if (game == null || farmView == null) return;
        if (game.isIndoor()) {
            farmView.toast("屋里直接点床/桌子/书架，或者点门出去～不用拿工具");
            return;
        }
        if (game.fishState != FarmGame.FISHING_IDLE) {
            playerReel();
            return;
        }
        if (toolWalk) { farmView.toast("正走过去呢…"); return; }
        if (mode == MODE_WALK) {
            farmView.toast("先在右侧物品栏点一件物品拿在手上（锄头/水壶/种子/鱼竿/收获/斧子/树苗）");
            return;
        }
        if (mode == MODE_FISH) {
            if (!game.hasRod) {
                farmView.toast("还没有鱼竿～去小镇商店买竹制鱼竿（" + FarmGame.ROD_COSTS[0] + " 金），升级去港口渔具店");
                return;
            }
            startPlayerFishing();
            return;
        }
        if (mode == MODE_BUCKET) {
            fillBucketFromPond();
            return;
        }
        int pcol = Math.round(farmView.getPlayerX()), prow = Math.round(farmView.getPlayerY());
        // 锄地 / 浇水 / 播种 / 种树 / 摆灶台 / 摆路灯：严格作用在脚底下这一格
        if (mode == MODE_TILL || mode == MODE_WATER || mode == MODE_PLANT || mode == MODE_SAPLING || mode == MODE_STOVE || mode == MODE_LAMP || mode == MODE_SWING) {
            String footErr = checkHeldAt(mode, pcol, prow, selectedSeed, selectedSapling);
            if (footErr != null) {
                farmView.toast(footErr);
                return;
            }
            useHeldOnTile(pcol, prow);
            return;
        }
        // 收获 / 砍树：脚底下优先（成熟作物），否则在附近 4 格内找最近目标（优先面前）
        if (mode == MODE_HARVEST || mode == MODE_AXE) {
            if (mode == MODE_AXE && !game.hasAxe) {
                farmView.toast("还没有斧子～去商店买一把（" + FarmGame.AXE_COST + " 金）");
                return;
            }
            String footErr = checkHeldAt(mode, pcol, prow, selectedSeed, selectedSapling);
            if (footErr == null) {
                useHeldOnTile(pcol, prow);
                return;
            }
            int[] d = facingDelta(farmView.getPlayerDir());
            int fc = pcol + d[0], fr = prow + d[1];
            if (inFarm(fc, fr) && checkHeldAt(mode, fc, fr, selectedSeed, selectedSapling) == null) {
                useHeldOnTile(fc, fr);
                return;
            }
            int bestC = -1, bestR = -1, bestD = 999;
            for (int r = Math.max(0, prow - 4); r <= Math.min(FarmGame.H - 1, prow + 4); r++) {
                for (int c = Math.max(0, pcol - 4); c <= Math.min(FarmGame.W - 1, pcol + 4); c++) {
                    if (c == pcol && r == prow) continue;
                    int dist = Math.abs(c - pcol) + Math.abs(r - prow);
                    if (dist > 4 || dist >= bestD) continue;
                    if (checkHeldAt(mode, c, r, selectedSeed, selectedSapling) == null) {
                        bestC = c; bestR = r; bestD = dist;
                    }
                }
            }
            if (bestC >= 0) {
                useHeldOnTile(bestC, bestR);
                return;
            }
            if (mode == MODE_HARVEST) {
                boolean underfootSomething = inFarm(pcol, prow)
                        && (game.cropType[prow][pcol] >= 0 || game.isTree(pcol, prow) || game.isBush(pcol, prow));
                if (underfootSomething && footErr != null) farmView.toast(footErr);
                else farmView.toast("脚下和附近没有可收获的成熟作物、结果的果树或结浆果的灌木");
            } else {
                farmView.toast("附近没有可以砍的树或可以铲除的灌木（拿斧子靠近，或直接点树/灌木）");
            }
            return;
        }
        farmView.toast("当前拿在手上的物品不能交互");
    }

    /** 拿水桶走到农场池塘边打满清水（只在农场池塘，港口海水不能做饭）。 */
    private void fillBucketFromPond() {
        if (game == null || farmView == null) return;
        if (toolWalk) { farmView.toast("正走过去呢…"); return; }
        if (!game.hasBucket) {
            farmView.toast("还没有水桶～去小镇商店买一个（" + FarmGame.BUCKET_COST + " 金）");
            return;
        }
        if (game.zone == FarmGame.ZONE_HARBOR) {
            farmView.toast("海水不能拿来做汤，坐船回农场池塘边打水吧");
            return;
        }
        if (game.water >= FarmGame.BUCKET_CAP) {
            farmView.toast("水桶已经装满了（清水 ×" + FarmGame.BUCKET_CAP + "），做饭用完再来打");
            return;
        }
        int pc = Math.round(farmView.getPlayerX()), pr = Math.round(farmView.getPlayerY());
        int[] stand;
        if (game.nearWater(pc, pr)) stand = new int[]{pc, pr};
        else stand = game.bestPondStand(pc, pr, Math.round(farmView.getNpcX()), Math.round(farmView.getNpcY()));
        if (stand == null) { farmView.toast("附近找不到可以站到池塘边的位置"); return; }
        final List<int[]> path = game.findPath(pc, pr, stand[0], stand[1]);
        if (path == null) { farmView.toast("走不到池塘边"); return; }
        final int sc = stand[0], sr = stand[1];
        toolWalk = true;
        farmView.walkPlayer(path, new Runnable() {
            @Override public void run() {
                toolWalk = false;
                String e2 = game.tryFillBucket(sc, sr);
                if (e2 != null) { farmView.toast(e2); return; }
                int[] wt = game.nearestWaterTile(sc, sr);
                farmView.playAction(0, FarmView.ACT_WATER, wt[0], wt[1]);
                mem.addEvent("第" + game.day + "天 用户去池塘边打了一桶清水");
                farmView.toast("在池塘边打满一桶清水 ×" + FarmGame.BUCKET_CAP + "（做饭时在食材「清水/果」里选清水）");
                refresh();
            }
        });
    }

    private boolean inFarm(int c, int r) {
        return c >= 0 && c < FarmGame.W && r >= 0 && r < FarmGame.H;
    }

    private int[] facingDelta(int dir) {
        if (dir == PixelArt.DIR_UP) return new int[]{0, -1};
        if (dir == PixelArt.DIR_DOWN) return new int[]{0, 1};
        if (dir == PixelArt.DIR_LEFT) return new int[]{-1, 0};
        return new int[]{1, 0};
    }

    private String checkHeldAt(int tool, int c, int r, int seed, int sapling) {
        if (tool == MODE_TILL) return game.checkTill(c, r);
        if (tool == MODE_WATER) return game.checkWater(c, r);
        if (tool == MODE_PLANT) return game.checkPlant(c, r, seed);
        if (tool == MODE_HARVEST) return game.checkHarvest(c, r);
        if (tool == MODE_AXE) return game.checkChop(c, r);
        if (tool == MODE_SAPLING) return game.checkPlantSapling(c, r, sapling);
        if (tool == MODE_BUCKET) return game.checkFillBucket(c, r);
        if (tool == MODE_STOVE) return game.checkPlaceStove(c, r);
        if (tool == MODE_LAMP) return game.checkPlaceLamp(c, r);
        if (tool == MODE_SWING) return game.checkPlaceSwing(c, r);
        return "当前拿在手上的不是农活工具";
    }

    @Override
    public void onAction(String action) {
        if ("sleep".equals(action)) onSleep();
        else if ("collapse".equals(action)) onCollapse();
        else if ("leave_room".equals(action)) leaveRoom();
        else if ("talk".equals(action)) { hideTalkBar(); showTalkBar(); }
        else if ("retry".equals(action)) { if (!busy.get()) startCompanionTurn(); }
        else if ("save".equals(action)) saveCurrent();
        else if ("swing_solo".equals(action) || "swing_together".equals(action)) {
            // 荡秋千期间先让她停一停，别一边荡一边乱跑；结束后再恢复自己的节奏
            mainHandler.removeCallbacks(companionRunnable);
            scheduleCompanion(9000L);
            saveCurrent();
        }
        else if ("exit".equals(action)) requestExit();
    }

    @Override
    public void onTutorialFinished(boolean skipped) {
        if (store != null) store.setTutorialDone(true);
        saveCurrent();
        scheduleCompanion(3000L);
    }

    // ---- 存档内背景音乐面板回调（和主界面音乐面板共用同一套 FarmMusic / FarmStore） ----
    @Override
    public void onMusicToggle() {
        if (music == null || store == null) return;
        music.setEnabled(!store.isMusicOn());
        if (farmView != null) {
            farmView.toast("背景音乐：" + (store.isMusicOn() ? "已开启" : "已关闭"));
            farmView.invalidate();
        }
    }

    @Override
    public void onMusicSelect(String key) {
        if (music == null || store == null || key == null) return;
        boolean ok = music.select(key);
        String cur = FarmMusic.displayName(store, store.getSelectedMusic());
        if (farmView != null) {
            farmView.toast(ok ? ("正在播放：" + cur) : ("这首播放失败了，已换回内置音乐：" + cur));
            farmView.invalidate();
        }
    }

    @Override
    public void onMusicImport() { pickMusicFile(); }

    @Override
    public void onMusicMode(int mode) {
        if (music == null) return;
        music.setMode(mode);
        if (farmView != null) {
            farmView.toast("播放模式：" + FarmMusic.modeName(mode));
            farmView.invalidate();
        }
    }

    @Override
    public void onTileTap(int c, int r) {
        if (talkBar != null && talkBar.getVisibility() == View.VISIBLE) hideTalkBar();
        if (game.isIndoor()) return; // 屋里由 FarmView.tapRoom 处理，不走地图格子
        int b = game.base[r][c];
        char k = game.blockKind[r][c];

        if (b == FarmGame.BLOCK) {
            if (k == FarmGame.BK_STOVE) {
                if (game.fishState != FarmGame.FISHING_IDLE) { farmView.toast("先把鱼竿收起来再做饭吧"); return; }
                if (toolWalk) { farmView.toast("先等走过去…"); return; }
                farmView.openCook();
                return;
            }
            if (k == FarmGame.BK_LAMP) {
                if (toolWalk) { farmView.toast("先等走过去…"); return; }
                String e = game.pickUpLamp(c, r);
                if (e != null) { farmView.toast(e); return; }
                farmView.toast("收回了一盏路灯（库存 ×" + game.lampStock + "），去背包点路灯可以重新摆");
                refresh();
                saveCurrent();
                return;
            }
            if (k == FarmGame.BK_BUSH) {
                if (mode == MODE_AXE) { useHeldOnTile(c, r); return; }
                if (mode == MODE_HARVEST) {
                    String e = game.checkHarvest(c, r);
                    if (e == null) useHeldOnTile(c, r);
                    else farmView.toast(e);
                    return;
                }
                if (game.bushReady(c, r)) {
                    farmView.toast("灌木（" + game.bushStageText(c, r) + "）：拿「收获篮」采" + FarmGame.BERRY_NAME
                            + " ×" + FarmGame.BUSH_HARVEST_BERRY + "（睡一觉又结）；拿「斧子」也能铲除得"
                            + FarmGame.BERRY_NAME + " ×" + FarmGame.BUSH_CLEAR_BERRY);
                } else {
                    farmView.toast("灌木（" + game.bushStageText(c, r) + "）：等开花结果后拿「收获篮」采"
                            + FarmGame.BERRY_NAME + "；拿「斧子」可以铲除（得" + FarmGame.BERRY_NAME + " ×"
                            + FarmGame.BUSH_CLEAR_BERRY + "）");
                }
                return;
            }
            if (k == FarmGame.BK_TREE) {
                if (mode == MODE_AXE) { useHeldOnTile(c, r); return; }
                if (mode == MODE_HARVEST) {
                    String e = game.checkHarvest(c, r);
                    if (e == null) useHeldOnTile(c, r);
                    else farmView.toast(e);
                    return;
                }
                if (game.isFruitTree(c, r)) {
                    farmView.toast("果树（" + game.treeStageText(c, r) + "）：结果后拿收获篮摘"
                            + FarmGame.FRUIT_NAME + "，长大了也能用斧子砍");
                } else {
                    farmView.toast("这是一棵树：在物品栏拿「斧子」砍掉（得木头），或拿树苗在草地种新树");
                }
                return;
            }
            if (k == FarmGame.BK_SHOP) {
                farmView.openShop(0);
            } else if (k == FarmGame.BK_FISHSHOP) {
                farmView.openShop(1);
            } else if (k == FarmGame.BK_FLOWERSHOP) {
                if (toolWalk) { farmView.toast("先等走过去…"); return; }
                farmView.openFlowerShop();
            } else if (k == FarmGame.BK_SWING) {
                if (toolWalk) { farmView.toast("先等走过去…"); return; }
                farmView.openSwing(c, r);
            } else if (k == FarmGame.BK_HARBOR) {
                enterHarborFromFarm();
            } else if (k == FarmGame.BK_BOAT) {
                leaveHarborToFarm();
            } else if (k == FarmGame.BK_COTTAGE) {
                enterBuilding(false);
            } else if (k == FarmGame.BK_HOUSE) {
                enterBuilding(true);
            } else if (k == FarmGame.BK_INN) {
                farmView.toast("小镇旅馆：门口挂着月亮招牌，今天不营业～");
            } else if (k == FarmGame.BK_TOWNHOUSE) {
                farmView.toast("小镇民居：窗台上的花刚浇过水");
            } else if (k == FarmGame.BK_FOUNTAIN) {
                farmView.toast("小镇广场的喷泉，水花凉丝丝的～");
            } else {
                farmView.toast("这里走不过去");
            }
            return;
        }

        if (b == FarmGame.WATER) {
            if (game.fishState != FarmGame.FISHING_IDLE) {
                playerReel();
                return;
            }
            if (mode == MODE_BUCKET) {
                fillBucketFromPond();
                return;
            }
            if (mode != MODE_FISH) {
                farmView.toast((game.zone == FarmGame.ZONE_HARBOR ? "海面～" : "池塘～")
                        + "在物品栏点「鱼竿」拿在手上，再点这里或按右下交互键就能钓鱼");
                return;
            }
            if (toolWalk) { farmView.toast("正走过去呢…"); return; }
            startPlayerFishing();
            return;
        }

        int pcol = Math.round(farmView.getPlayerX()), prow = Math.round(farmView.getPlayerY());

        if (mode == MODE_WALK) {
            if (c == game.npcCol && r == game.npcRow) {
                showTalkBar();
                farmView.toast("她就在这里～和她说句话吧");
                return;
            }
            if (pcol == c && prow == r) return;
            if (!game.walkable(c, r)) {
                farmView.toast("这里走不过去");
                return;
            }
            List<int[]> path = game.findPath(pcol, prow, c, r);
            if (path == null) { farmView.toast("走不过去"); return; }
            toolWalk = false;
            farmView.setSelection(-1, -1);
            farmView.walkPlayer(path, null);
            return;
        }

        if (mode == MODE_FISH) {
            if (toolWalk) { farmView.toast("正走过去呢…"); return; }
            startPlayerFishing();
            return;
        }

        if (mode == MODE_BUCKET) {
            if (game.zone == FarmGame.ZONE_HARBOR) farmView.toast("海水不能做汤，回农场池塘边打水");
            else farmView.toast("拿水桶去农场池塘边打水：点水面或站在岸边按右下交互键");
            return;
        }

        // 农活工具：点地图 = 走过去用手里拿着的工具干活
        useHeldOnTile(c, r);
    }

    /** 点农舍/她的小屋 → 进屋（里面是一个小房间，点门出来）。 */
    private void enterBuilding(boolean home) {
        if (game == null || farmView == null) return;
        if (toolWalk) { farmView.toast("先等走过去…"); return; }
        if (game.fishState != FarmGame.FISHING_IDLE) { farmView.toast("先把鱼竿收起来再进屋吧"); return; }
        farmView.closeOverlay();
        farmView.cancelJoystick();
        String err = home ? game.enterHome() : game.enterPartnerRoom();
        if (err != null) { farmView.toast(err); return; }
        mode = MODE_WALK;
        farmView.syncInteriorPosition();
        refresh();
        saveCurrent();
        if (home) {
            farmView.toast("进屋啦～点床睡觉（睡醒自动记今天日记），点桌上日记本看日记，点书架看一条攻略，点门出去；屋里不潮湿");
        } else {
            farmView.toast("她的小屋～这里只能看看：床、书桌、书架都能点一下，点门出去");
        }
    }

    /** 屋里点门出来：回到屋外门口。 */
    private void leaveRoom() {
        if (game == null || farmView == null || !game.isIndoor()) return;
        farmView.closeOverlay();
        farmView.cancelJoystick();
        game.leaveInterior();
        mode = MODE_WALK;
        farmView.syncInteriorPosition();
        refresh();
        saveCurrent();
        if (game.isWet()) farmView.toast("出门啦～外面在下雨，淋雨会潮湿（移速-15%），回屋或等雨停");
        else farmView.toast("出门啦～");
    }

    /** 从农场大池塘西岸渡口码头坐船去海港。 */
    private void enterHarborFromFarm() {
        if (game == null || farmView == null) return;
        if (toolWalk) { farmView.toast("先等走过去…"); return; }
        if (game.fishState != FarmGame.FISHING_IDLE) { farmView.toast("先把鱼竿收起来再坐船吧"); return; }
        interruptCompanionForWorldChange();
        farmView.closeOverlay();
        farmView.cancelJoystick();
        game.enterHarbor();
        farmView.setGame(game);
        refresh();
        saveCurrent();
        farmView.toast("坐船到了港口码头！小岛上的港口渔具店在栈桥西侧，栈桥边拿鱼竿海钓可出传说/神话，小船回农场");
        scheduleCompanion(COMPANION_FIRST_DELAY_MS);
    }

    /** 在港口点小船回农场。 */
    private void leaveHarborToFarm() {
        if (game == null || farmView == null) return;
        if (toolWalk) { farmView.toast("先等走过去…"); return; }
        if (game.fishState != FarmGame.FISHING_IDLE) { farmView.toast("先把鱼竿收起来再坐船吧"); return; }
        interruptCompanionForWorldChange();
        farmView.closeOverlay();
        farmView.cancelJoystick();
        game.leaveHarbor();
        farmView.setGame(game);
        refresh();
        saveCurrent();
        farmView.toast("坐小船回到农场，落在池塘渡口码头旁的主路东头啦");
        scheduleCompanion(COMPANION_FIRST_DELAY_MS);
    }

    /** 走到目标旁并用当前手持物品干活（点地图和右下交互键共用；人就站在目标格上时直接原地干活）。 */
    private void useHeldOnTile(int c, int r) {
        if (game == null || farmView == null) return;
        if (mode != MODE_TILL && mode != MODE_WATER && mode != MODE_PLANT && mode != MODE_HARVEST
                && mode != MODE_AXE && mode != MODE_SAPLING && mode != MODE_STOVE && mode != MODE_LAMP && mode != MODE_SWING) return;
        if (toolWalk) { farmView.toast("正走过去呢…"); return; }
        final int useMode = mode, useSeed = selectedSeed, useSapling = selectedSapling;
        String err = checkHeldAt(useMode, c, r, useSeed, useSapling);
        if (err != null) { farmView.toast(err); return; }
        int pcol = Math.round(farmView.getPlayerX()), prow = Math.round(farmView.getPlayerY());
        if (c == pcol && r == prow) {
            // 交互键默认对脚底下这一格干活：不用绕到旁边，直接原地执行
            farmView.setSelection(c, r);
            doPlayerTool(c, r, useMode, useSeed, useSapling);
            return;
        }
        int[] stand;
        if (Math.max(Math.abs(c - pcol), Math.abs(r - prow)) == 1 && game.walkable(pcol, prow)) {
            stand = new int[]{pcol, prow};
        } else {
            stand = game.bestStandFor(c, r, pcol, prow, Math.round(farmView.getNpcX()), Math.round(farmView.getNpcY()));
        }
        if (stand == null || !game.walkable(stand[0], stand[1])) {
            farmView.toast("走不过去，换个位置试试");
            return;
        }
        final List<int[]> path = game.findPath(pcol, prow, stand[0], stand[1]);
        if (path == null) { farmView.toast("走不过去"); return; }
        farmView.setSelection(c, r);
        final int fc = c, fr = r;
        toolWalk = true;
        farmView.walkPlayer(path, new Runnable() {
            @Override public void run() { doPlayerTool(fc, fr, useMode, useSeed, useSapling); }
        });
    }

    /** 种树后树苗会占住脚下的格子：自动往最近的空地退开一步，避免卡在树里。 */
    private void stepOffIfStandingOn(int c, int r) {
        if (game == null || farmView == null) return;
        int pc = Math.round(farmView.getPlayerX()), pr = Math.round(farmView.getPlayerY());
        if (pc != c || pr != r) return;
        int[] stand = game.nearestWalkableFrom(c, r);
        if (stand == null) return;
        List<int[]> path = game.findPath(c, r, stand[0], stand[1]);
        if (path != null && !path.isEmpty()) farmView.walkPlayer(path, null);
    }

    private void doPlayerTool(final int c, final int r, final int useMode, final int useSeed, final int useSapling) {
        toolWalk = false;
        String err;
        int act;
        String okMsg = null;
        String memAction = null;
        if (useMode == MODE_TILL) {
            err = game.tryTill(c, r);
            act = FarmView.ACT_TILL;
            memAction = "锄地";
        } else if (useMode == MODE_WATER) {
            err = game.tryWater(c, r);
            act = FarmView.ACT_WATER;
            memAction = "浇水";
        } else if (useMode == MODE_PLANT) {
            err = game.tryPlant(c, r, useSeed);
            act = FarmView.ACT_PLANT;
            memAction = "播种" + FarmGame.seedShortName(useSeed);
        } else if (useMode == MODE_HARVEST) {
            boolean bush = game.isBush(c, r);
            String name = game.harvestNameAt(c, r);
            err = game.tryHarvest(c, r);
            act = FarmView.ACT_HARVEST;
            if (bush) {
                okMsg = "采下灌木" + FarmGame.BERRY_NAME + " ×" + FarmGame.BUSH_HARVEST_BERRY + "，放进仓库了（睡一觉还会再结）";
                memAction = "采集灌木" + FarmGame.BERRY_NAME;
            } else {
                okMsg = "收获 " + name + " ×1，放进仓库了";
                memAction = "收获" + name;
            }
        } else if (useMode == MODE_AXE) {
            boolean bush = game.isBush(c, r);
            err = game.tryChop(c, r);
            act = FarmView.ACT_CHOP;
            if (bush) {
                okMsg = "铲除了灌木，获得" + FarmGame.BERRY_NAME + " ×" + FarmGame.BUSH_CLEAR_BERRY + "（放进仓库了）";
                memAction = "铲除灌木";
            } else {
                okMsg = "砍掉了树，获得木头 ×" + FarmGame.CHOP_WOOD + "、柴火 ×" + FarmGame.CHOP_FIREWOOD + "（放进仓库了）";
                memAction = "砍树";
            }
        } else if (useMode == MODE_STOVE) {
            err = game.tryPlaceStove(c, r);
            act = FarmView.ACT_PLANT_TREE;
            okMsg = "灶台摆好了！点灶台就能选食材做饭（每次开火耗柴火×" + FarmGame.COOK_FUEL_COST + "，配方要自己摸索）";
            memAction = "摆好灶台";
        } else if (useMode == MODE_LAMP) {
            err = game.tryPlaceLamp(c, r);
            act = FarmView.ACT_PLANT_TREE;
            okMsg = "路灯摆好了！夜里会自动亮起来照亮周围（背包还剩 " + game.lampStock + " 盏）";
            memAction = "摆好路灯";
        } else if (useMode == MODE_SWING) {
            err = game.tryPlaceSwing(c, r);
            act = FarmView.ACT_PLANT_TREE;
            okMsg = "秋千摆好了！点秋千可以自己荡，也可以喊她一起荡（背包还剩 " + game.swingStock + " 个）";
            memAction = "摆好秋千";
        } else if (useMode == MODE_SAPLING) {
            err = game.tryPlantSapling(c, r, useSapling);
            act = FarmView.ACT_PLANT_TREE;
            String sn = FarmGame.SAPLING_NAMES[Math.max(0, Math.min(FarmGame.SAPLING_NAMES.length - 1, useSapling))];
            if (useSapling == 1) {
                okMsg = "种下了果树苗！睡2觉开花、第3觉结果（苹果能卖" + FarmGame.FRUIT_SELL + "金）";
            } else if (useSapling == 2) {
                okMsg = "种下了灌木种子！睡1觉开花、第2觉结" + FarmGame.BERRY_NAME + "（能卖" + FarmGame.BERRY_SELL + "金/颗）";
            } else {
                okMsg = "种下了树苗！睡2觉长成材，用斧子砍掉得木头×" + FarmGame.CHOP_WOOD;
            }
            memAction = "种下" + sn;
        } else {
            return;
        }
        if (err != null) { farmView.toast(err); return; }
        if (useMode == MODE_SAPLING || useMode == MODE_STOVE || useMode == MODE_LAMP || useMode == MODE_SWING) stepOffIfStandingOn(c, r);
        if (useMode == MODE_STOVE) mode = MODE_WALK;
        if (useMode == MODE_LAMP && game.lampStock <= 0) mode = MODE_WALK;
        if (useMode == MODE_SWING && game.swingStock <= 0) mode = MODE_WALK;
        if (memAction != null) mem.addEvent("第" + game.day + "天 用户" + memAction + "(" + (c + 1) + "," + (r + 1) + ")");
        farmView.playAction(0, act, c, r);
        if (okMsg != null) farmView.toast(okMsg);
        if (useMode == MODE_TILL) farmView.tutorialEvent("till");
        else if (useMode == MODE_PLANT) farmView.tutorialEvent("plant");
        else if (useMode == MODE_WATER) farmView.tutorialEvent("water");
        refresh();
        // 不再“用户干一下 → 她立刻接一手”：她按自己的节拍独立干活，见 companionRunnable
    }

    // ======================= 玩家钓鱼 =======================

    private void startPlayerFishing() {
        String err = game.checkFishStart();
        if (err != null) { farmView.toast(err); return; }
        int pcol = Math.round(farmView.getPlayerX()), prow = Math.round(farmView.getPlayerY());
        int[] stand;
        if (game.nearWater(pcol, prow)) stand = new int[]{pcol, prow};
        else stand = game.bestPondStand(pcol, prow, Math.round(farmView.getNpcX()), Math.round(farmView.getNpcY()));
        if (stand == null) { farmView.toast("找不到能站的位置"); return; }
        final List<int[]> path = game.findPath(pcol, prow, stand[0], stand[1]);
        if (path == null) { farmView.toast("走不过去"); return; }
        final boolean harborCast = game.inHarbor();
        toolWalk = true;
        farmView.walkPlayer(path, new Runnable() {
            @Override public void run() {
                toolWalk = false;
                String e2 = game.tryFishStart(SystemClock.uptimeMillis());
                if (e2 != null) { farmView.toast(e2); return; }
                farmView.setSelection(-1, -1);
                int pc = Math.round(farmView.getPlayerX()), pr = Math.round(farmView.getPlayerY());
                int[] wt = game.nearestWaterTile(pc, pr);
                farmView.playAction(0, FarmView.ACT_FISH, wt[0], wt[1]);
                mem.addEvent("第" + game.day + "天 用户在" + (harborCast ? "港口栈桥海钓" : "池塘边钓鱼"));
                String baitTip = game.selectedBait >= 0 ? "（挂着" + game.BAIT_NAMES[game.selectedBait] + "）" : "";
                farmView.toast("抛竿了" + baitTip + "～等「！」出现后按右下交互键收竿");
                farmView.invalidate();
            }
        });
    }

    private void playerReel() {
        FarmGame.ReelResult rr = game.tryReel(SystemClock.uptimeMillis());
        if (rr.kind == FarmGame.ReelResult.CAUGHT) {
            int pc = Math.round(farmView.getPlayerX()), pr = Math.round(farmView.getPlayerY());
            int[] wt = game.nearestWaterTile(pc, pr);
            farmView.playAction(0, FarmView.ACT_REEL, wt[0], wt[1]);
            mem.addEvent("第" + game.day + "天 用户钓到" + FarmGame.FISH_NAMES[rr.fishType]);
            farmView.toast(rr.msg);
            refresh();
        } else {
            farmView.toast(rr.msg);
        }
        farmView.invalidate();
    }

    // ======================= 睡觉 =======================

    private void onSleep() {
        if (toolWalk) { farmView.toast("先等走过去…"); return; }
        doSleep(false);
    }

    /** 到凌晨 2:00 撑不住强制昏睡。 */
    private void onCollapse() {
        if (destroyed) return;
        if (toolWalk) {
            if (!collapseScheduled) {
                collapseScheduled = true;
                mainHandler.postDelayed(new Runnable() {
                    @Override public void run() {
                        collapseScheduled = false;
                        onCollapse();
                    }
                }, 400);
            }
            return;
        }
        game.collapsePending = false;
        doSleep(true);
    }

    private void doSleep(boolean forced) {
        interruptCompanionForWorldChange();
        if (game.fishState != FarmGame.FISHING_IDLE) game.cancelFishing();
        farmView.cancelJoystick();
        farmView.closeOverlay();
        String msg = game.sleep();
        // 港口昏睡会被 game.sleep() 切回农场农舍：用 setGame 把视图位置/镜头一起切回农场
        farmView.setGame(game);
        mem.addEvent("新的一天：第" + game.day + "天" + (game.rain ? "（下雨）" : "")
                + (game.lateStreak > 0 ? "（熬夜×" + game.lateStreak + "，体力上限" + game.energyMax + "）" : ""));
        farmView.setSelection(-1, -1);
        String sub;
        String toastMsg;
        if (game.lateStreak > 0) {
            sub = "熬夜×" + game.lateStreak + " · 今天体力上限 " + game.energyMax + "/" + FarmGame.ENERGY_MAX
                    + (game.lateStreak >= 2 ? " · 走路变慢" : "");
            toastMsg = "熬夜×" + game.lateStreak + "：体力上限降到 " + game.energyMax + "/" + FarmGame.ENERGY_MAX
                    + (game.lateStreak >= 2 ? "，走路发虚" : "");
        } else {
            sub = game.rain ? "🌧 下雨了，所有耕地自动浇满"
                    : (game.hasSprinkler ? "☀️ 晴天，自动浇水机已把耕地浇满" : "☀️ 晴天，记得浇水");
            if (msg.contains("补回来")) toastMsg = "好好睡了一觉，体力上限恢复 " + game.energyMax
                    + (game.hasSprinkler && !game.rain ? "；自动浇水机已浇满耕地" : "");
            else if (game.rain) toastMsg = "🌧 下雨了，耕地自动浇满";
            else if (game.hasSprinkler) toastMsg = "☀️ 晴天，自动浇水机已把耕地浇满";
            else toastMsg = "☀️ 晴天，记得浇水";
        }
        farmView.flashSleep(forced ? "熬不住，昏睡了…" : "第 " + game.day + " 天", sub);
        farmView.toast(toastMsg);
        farmView.tutorialEvent("sleep");
        refresh();
        saveCurrent();
        // 新的一天让她按自己的节奏开始，不再睡醒立刻接着上一套“轮到她”；开头这段时间先安静干活
        lastAutoSpeechAt = SystemClock.uptimeMillis();
        scheduleCompanion(COMPANION_FIRST_DELAY_MS);
    }

    // ======================= 和她说句话 =======================

    private void onSendTalk() {
        String t = etSay.getText().toString().trim();
        if (t.isEmpty()) return;
        etSay.setText("");
        hideTalkBar();
        mem.addUserSay(t);
        if (farmView != null) farmView.addChatMessage(FarmView.CHAT_USER, t);
        if (!prefs.getAutoSummary()) mirrorUserSpeechToMainChat(t);
        if (chatting.get()) {
            synchronized (pendingTalk) { pendingTalk.add(t); }
            farmView.toast("她正在回你上一句，这句马上接着回～");
            return;
        }
        // 用户开口 = 最高优先级：立刻中止她正在进行的自主农活请求/走路，把模型通道让出来
        preemptCompanionForChat();
        chatReply(t);
    }

    /** 用户找她聊天时抢占自主干活：旧回合的 HTTP 请求立即断开、走路停下、结果按 aiSerial 丢弃，聊完再恢复她的节拍。 */
    private void preemptCompanionForChat() {
        aiSerial++;
        greetingInFlight.set(false);
        mainHandler.removeCallbacks(companionRunnable);
        busy.set(false);
        retryVisible = false;
        AiyuClient.abortCompanionRequest();
        if (farmView != null) {
            farmView.cancelNpcWalk();
            farmView.setBusy(false, false);
        }
    }

    private String drainPendingTalk() {
        synchronized (pendingTalk) {
            if (pendingTalk.isEmpty()) return null;
            StringBuilder sb = new StringBuilder();
            for (String s : pendingTalk) {
                if (sb.length() > 0) sb.append("；");
                sb.append(s);
            }
            pendingTalk.clear();
            return sb.toString();
        }
    }

    // ======================= 她自己的干活节拍（独立伙伴，不跟人、不锁操作） =======================

    private void scheduleCompanion(long delayMs) {
        if (destroyed) return;
        mainHandler.removeCallbacks(companionRunnable);
        if (!inGame || activityPaused || leavingGame) return;
        mainHandler.postDelayed(companionRunnable, Math.max(500L, delayMs));
    }

    private void scheduleCompanionNext() {
        long span = COMPANION_MAX_GAP_MS - COMPANION_MIN_GAP_MS + 1L;
        scheduleCompanion(COMPANION_MIN_GAP_MS + (long) (uiRnd.nextFloat() * span));
    }

    /** 睡觉/坐船换地图/退出前：中止她在途的一轮和走路；旧线程回来后会被 gameEpoch/aiSerial 丢掉。 */
    private void interruptCompanionForWorldChange() {
        gameEpoch++;
        aiSerial++;
        greetingInFlight.set(false);
        AiyuClient.abortCompanionRequest();
        mainHandler.removeCallbacks(companionRunnable);
        busy.set(false);
        retryVisible = false;
        // 重要：换地图/睡觉/切后台时也要把聊天请求标记解开，否则旧线程被 epoch 丢弃后
        // chatting 会永远卡在 true，之后用户喊她就只会被塞进队列、一直不回话。
        chatting.set(false);
        synchronized (pendingTalk) { pendingTalk.clear(); }
        if (farmView != null) {
            farmView.cancelNpcWalk();
            farmView.setReplying(false);
        }
    }

    private void startCompanionTurn() {
        if (destroyed || !inGame || leavingGame || activityPaused) return;
        if (greetingInFlight.get() || chatting.get()) return; // 回用户的话/进游戏测连接最优先，期间她不抢模型
        if (!busy.compareAndSet(false, true)) return;
        if (greetingInFlight.get() || chatting.get()) { busy.set(false); return; }
        retryVisible = false;
        refresh();
        final int serial = ++aiSerial;
        final int epoch = gameEpoch;
        new Thread(new Runnable() {
            @Override public void run() { aiTurnWorker(serial, epoch); }
        }, "farm-ai").start();
    }

    private void aiTurnWorker(final int serial, final int epoch) {
        boolean acted = false;
        String finalSay = "";
        try {
            JSONArray tools = buildFarmTools();
            JSONArray messages = new JSONArray();
            JSONObject sys = new JSONObject();
            sys.put("role", "system");
            sys.put("content", buildSystemPrompt());
            messages.put(sys);
            final boolean canSpeak = SystemClock.uptimeMillis() - lastAutoSpeechAt >= COMPANION_SPEECH_GAP_MS;

            for (int attempt = 0; attempt < 2 && !acted; attempt++) {
                if (destroyed || serial != aiSerial || epoch != gameEpoch) break;

                StringBuilder obs = new StringBuilder();
                obs.append(game.stateText());
                String ctx = mem.context();
                if (!ctx.isEmpty()) obs.append("\n").append(ctx);
                obs.append("【现在是你自己的自由干活时间】按你自己的节奏，调用 till / water / plant / harvest / rest 之一做一件事（col 列 1–24，row 行 1–24；播种时 crop 填 萝卜/土豆/草莓/南瓜）。\n");
                obs.append("- 你是独立干活的伙伴，不是用户的跟班：不要等用户、不要走到用户身边、不要挑用户脚边或用户刚干过的同一格；优先选离你近、同时离用户远一点（至少隔几格）的活。\n");
                obs.append("- 钓鱼由用户自己玩，你只做农活；农活都妥当了或没活可干就调用 rest。\n");
                if (canSpeak) {
                    obs.append("- 这轮只有真的遇到值得分享的事（比如收获、开花结果、累了/饿了）才在 say 里说短短一句；没什么特别就把 say 留空，不要每轮都汇报。正文 content 留空。\n");
                } else {
                    obs.append("- 这轮保持安静，say 必须留空字符串（只调用工具干活）。正文 content 留空。\n");
                }

                JSONObject um = new JSONObject();
                um.put("role", "user");
                um.put("content", obs.toString());
                messages.put(um);

                AiyuClient.ChatResult res = AiyuClient.chat(prefs, messages, tools);
                if (destroyed || serial != aiSerial || epoch != gameEpoch) break;
                String content = res.content == null ? "" : res.content.trim();
                String say = extractSay(res.toolCalls);

                JSONObject am = new JSONObject();
                am.put("role", "assistant");
                am.put("content", content);
                if (!res.toolCalls.isEmpty()) {
                    JSONArray tcs = new JSONArray();
                    for (AiyuClient.ToolCall tc : res.toolCalls) {
                        JSONObject o = new JSONObject();
                        o.put("id", tc.id);
                        o.put("type", "function");
                        JSONObject fn = new JSONObject();
                        fn.put("name", tc.name);
                        fn.put("arguments", tc.arguments == null ? "{}" : tc.arguments);
                        o.put("function", fn);
                        tcs.put(o);
                    }
                    am.put("tool_calls", tcs);
                }
                messages.put(am);

                if (res.toolCalls.isEmpty()) {
                    JSONObject nudge = new JSONObject();
                    nudge.put("role", "user");
                    nudge.put("content", "你没有调用工具。请直接调用 till / water / plant / harvest / rest 中的一个工具；如果确实没活可干就调用 rest，不要只用文字说。");
                    messages.put(nudge);
                    continue;
                }

                for (AiyuClient.ToolCall tc : res.toolCalls) {
                    String[] r = applyAiAction(tc, serial, epoch);
                    JSONObject tm = new JSONObject();
                    tm.put("role", "tool");
                    tm.put("tool_call_id", tc.id);
                    tm.put("content", r[0]);
                    messages.put(tm);
                    if ("1".equals(r[1])) {
                        acted = true;
                        if (!say.isEmpty()) finalSay = say;
                        break;
                    }
                }
            }
        } catch (Exception e) {
            // 自主回合连不上/超时：不弹“她卡住了”打扰用户，下一轮再试
        }
        final boolean fActed = acted;
        final String fSay = finalSay;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (serial != aiSerial) return;
                busy.set(false);
                retryVisible = false;
                if (destroyed || !inGame) return;
                refresh();
                if (fActed && !fSay.isEmpty() && epoch == gameEpoch
                        && SystemClock.uptimeMillis() - lastAutoSpeechAt >= COMPANION_SPEECH_GAP_MS) {
                    lastAutoSpeechAt = SystemClock.uptimeMillis();
                    showHerSpeech(fSay);
                }
                if (epoch == gameEpoch) scheduleCompanionNext();
            }
        });
    }

    private void complete(final String[] out, final CountDownLatch latch, final String result, final boolean acted) {
        if (latch.getCount() == 0) return;
        out[0] = result;
        out[1] = acted ? "1" : "0";
        refresh();
        latch.countDown();
    }

    /** 在 UI 线程执行她的工具调用（走路动画 + 动作 + 粒子），返回 {结果文字, 是否完成动作("1"/"0")}。 */
    private String[] applyAiAction(final AiyuClient.ToolCall tc, final int serial, final int epoch) {
        final String name = tc.name == null ? "" : tc.name.trim();
        final JSONObject args = parseArgs(tc.arguments);
        final String[] out = {"", "0"};
        final CountDownLatch latch = new CountDownLatch(1);
        mainHandler.post(new Runnable() {
            @Override public void run() {
                if (destroyed) { complete(out, latch, "游戏已退出", false); return; }
                if (serial != aiSerial || epoch != gameEpoch) { complete(out, latch, "农场状态已经切换，这轮先不算", false); return; }
                handleAiTool(name, args, out, latch, serial, epoch);
            }
        });
        try { latch.await(10, TimeUnit.SECONDS); } catch (InterruptedException ignore) { }
        return out;
    }

    private boolean isValidAiWorkTile(String name, int c, int r, int crop) {
        if ("till".equals(name)) return game.checkTill(c, r) == null;
        if ("water".equals(name)) return game.checkWater(c, r) == null;
        if ("harvest".equals(name)) return game.checkHarvest(c, r) == null;
        if ("plant".equals(name)) return crop >= 0 && game.checkPlant(c, r, crop) == null;
        return false;
    }

    /**
     * 她有自己的片区，不跟着用户转：如果她挑中的格子在用户脚边（曼哈顿距离 < COMPANION_KEEP_AWAY），
     * 而农场里还有别的合法目标，就自动换成离她较近、且离用户远的那一块。
     */
    private int[] independentTarget(String name, int c, int r, int crop) {
        int pc = Math.round(farmView.getPlayerX()), pr = Math.round(farmView.getPlayerY());
        if (Math.abs(c - pc) + Math.abs(r - pr) >= COMPANION_KEEP_AWAY) return null;
        int nc = Math.round(farmView.getNpcX()), nr = Math.round(farmView.getNpcY());
        int[] best = null;
        int bestScore = Integer.MAX_VALUE;
        for (int rr = 0; rr < FarmGame.H; rr++) {
            for (int cc = 0; cc < FarmGame.W; cc++) {
                if (Math.abs(cc - pc) + Math.abs(rr - pr) < COMPANION_KEEP_AWAY) continue;
                if (!isValidAiWorkTile(name, cc, rr, crop)) continue;
                int score = Math.abs(cc - nc) + Math.abs(rr - nr);
                if (score < bestScore) {
                    bestScore = score;
                    best = new int[]{cc, rr};
                }
            }
        }
        return best;
    }

    private void handleAiTool(final String name, final JSONObject args, final String[] out, final CountDownLatch latch,
                              final int serial, final int epoch) {
        if ("rest".equals(name)) {
            complete(out, latch, "你选择 rest 休息待命，本回合结束。", true);
            return;
        }
        if ("till".equals(name) || "water".equals(name) || "plant".equals(name) || "harvest".equals(name)) {
            if (game.zone == FarmGame.ZONE_HARBOR) {
                complete(out, latch, "失败：现在在港口，不能干农活，先调用 rest。", false);
                return;
            }
            int col = args.optInt("col", -99);
            int row = args.optInt("row", -99);
            if (col < 1 || col > FarmGame.W || row < 1 || row > FarmGame.H) {
                complete(out, latch, "坐标无效：col=" + col + " row=" + row + "（col 和 row 都应是 1–24 的整数）", false);
                return;
            }
            final int[] cropIdx = {-1};
            String err;
            int tc = col - 1, tr = row - 1;
            if ("till".equals(name)) err = game.checkTill(tc, tr);
            else if ("water".equals(name)) err = game.checkWater(tc, tr);
            else if ("harvest".equals(name)) err = game.checkHarvest(tc, tr);
            else {
                cropIdx[0] = FarmGame.cropIndexByName(args.optString("crop", ""));
                if (cropIdx[0] < 0) err = "crop 参数不对，要填 萝卜 / 土豆 / 草莓 / 南瓜";
                else err = game.checkPlant(tc, tr, cropIdx[0]);
            }
            if (err != null) { complete(out, latch, "失败：" + err, false); return; }

            int[] alt = independentTarget(name, tc, tr, cropIdx[0]);
            if (alt != null) { tc = alt[0]; tr = alt[1]; }
            final int c = tc, r = tr;

            int ncol = Math.round(farmView.getNpcX()), nrow = Math.round(farmView.getNpcY());
            int[] stand;
            if (Math.max(Math.abs(c - ncol), Math.abs(r - nrow)) == 1 && game.walkable(ncol, nrow)) {
                stand = new int[]{ncol, nrow};
            } else {
                stand = game.bestStandFor(c, r, ncol, nrow, Math.round(farmView.getPlayerX()), Math.round(farmView.getPlayerY()));
            }
            if (stand == null || !game.walkable(stand[0], stand[1])) {
                complete(out, latch, "失败：走不到 (" + (c + 1) + "," + (r + 1) + ") 旁边，换个地方试试", false);
                return;
            }
            List<int[]> path = game.findPath(ncol, nrow, stand[0], stand[1]);
            if (path == null) { complete(out, latch, "失败：走不到目标旁边", false); return; }
            farmView.setSelection(c, r);
            farmView.walkNpc(path, new Runnable() {
                @Override public void run() {
                    if (destroyed) { complete(out, latch, "游戏已退出", false); return; }
                    if (serial != aiSerial || epoch != gameEpoch) { complete(out, latch, "农场状态已经切换，这轮先不算", false); return; }
                    String e2;
                    int act;
                    String okText;
                    if ("till".equals(name)) {
                        e2 = game.tryTill(c, r);
                        act = FarmView.ACT_TILL;
                        okText = "开垦成功：(" + (c + 1) + "," + (r + 1) + ") 变成耕地。";
                    } else if ("water".equals(name)) {
                        e2 = game.tryWater(c, r);
                        act = FarmView.ACT_WATER;
                        okText = "浇水成功：(" + (c + 1) + "," + (r + 1) + ") 今天已浇水。";
                    } else if ("harvest".equals(name)) {
                        boolean wasBush = game.isBush(c, r);
                        String cropName = game.harvestNameAt(c, r);
                        e2 = game.tryHarvest(c, r);
                        act = FarmView.ACT_HARVEST;
                        if (wasBush) {
                            okText = "采集成功：灌木" + cropName + "×" + FarmGame.BUSH_HARVEST_BERRY
                                    + " 已放进仓库（睡一觉还会再结）。";
                        } else {
                            okText = "收获成功：" + cropName + "×1 已放进仓库。";
                        }
                    } else {
                        int idx = cropIdx[0];
                        e2 = game.tryPlant(c, r, idx);
                        act = FarmView.ACT_PLANT;
                        okText = "播种成功：" + FarmGame.CROP_NAMES[idx] + " 种在 (" + (c + 1) + "," + (r + 1) + ")。";
                    }
                    if (e2 != null) { complete(out, latch, "失败：" + e2, false); return; }
                    game.affinity += 1;
                    String verb;
                    if ("till".equals(name)) verb = "开垦";
                    else if ("water".equals(name)) verb = "浇水";
                    else if ("harvest".equals(name)) {
                        verb = game.isBush(c, r) || (game.bushKind[r][c] > 0 && game.farmBaseMap()[r][c] == FarmGame.BLOCK
                                && game.farmBlockKindMap()[r][c] == FarmGame.BK_BUSH) ? "采集灌木浆果" : "收获";
                    } else verb = "播种" + FarmGame.CROP_NAMES[cropIdx[0]];
                    mem.addEvent("第" + game.day + "天 她" + verb + "(" + (c + 1) + "," + (r + 1) + ")");
                    farmView.playAction(1, act, c, r);
                    complete(out, latch, okText + "（好感+1）", true);
                }
            });
            return;
        }
        complete(out, latch, "未知工具 " + name + "，只能用 till / water / plant / harvest / rest。", false);
    }

    private int aiFishFx = FarmGame.POND_TILE_C, aiFishFy = FarmGame.POND_TILE_R;

    private void aiStartWanderToPond(final String[] out, final CountDownLatch latch) {
        int ncol = Math.round(farmView.getNpcX()), nrow = Math.round(farmView.getNpcY());
        int[] stand;
        if (game.nearWater(ncol, nrow)) stand = new int[]{ncol, nrow};
        else stand = game.bestPondStand(ncol, nrow, Math.round(farmView.getPlayerX()), Math.round(farmView.getPlayerY()));
        if (stand == null) { complete(out, latch, "失败：找不到水边能站的位置（港口要站到栈桥边）", false); return; }
        List<int[]> path = game.findPath(ncol, nrow, stand[0], stand[1]);
        if (path == null) { complete(out, latch, "失败：走不到水边", false); return; }
        farmView.walkNpc(path, new Runnable() {
            @Override public void run() {
                if (destroyed) { complete(out, latch, "游戏已退出", false); return; }
                String e2 = game.tryFishStart(SystemClock.uptimeMillis());
                if (e2 != null) { complete(out, latch, "失败：" + e2, false); return; }
                int nc = Math.round(farmView.getNpcX()), nr = Math.round(farmView.getNpcY());
                int[] wt = game.nearestWaterTile(nc, nr);
                aiFishFx = wt[0]; aiFishFy = wt[1];
                farmView.playAction(1, FarmView.ACT_FISH, aiFishFx, aiFishFy);
                pollAiFishing(out, latch, 0);
            }
        });
    }

    private void pollAiFishing(final String[] out, final CountDownLatch latch, final int guard) {
        if (destroyed) { complete(out, latch, "游戏已退出", false); return; }
        long now = SystemClock.uptimeMillis();
        int ev = game.updateFishing(now);
        if (game.fishState == FarmGame.FISHING_IDLE) {
            complete(out, latch, "很遗憾，没来得及收竿，鱼跑掉了（这回合没钓到）。", true);
            return;
        }
        if (game.fishState == FarmGame.FISHING_BITE) {
            mainHandler.postDelayed(new Runnable() {
                @Override public void run() {
                    if (destroyed) { complete(out, latch, "游戏已退出", false); return; }
                    FarmGame.ReelResult rr = game.tryReel(SystemClock.uptimeMillis());
                    if (rr.kind == FarmGame.ReelResult.CAUGHT) {
                        farmView.playAction(1, FarmView.ACT_REEL, aiFishFx, aiFishFy);
                        mem.addEvent("第" + game.day + "天 她钓到" + FarmGame.FISH_NAMES[rr.fishType]);
                        farmView.toast("她钓到了【" + FarmGame.RARITY_NAMES[FarmGame.FISH_RARITY[rr.fishType]] + "】"
                                + FarmGame.FISH_NAMES[rr.fishType] + "！");
                        complete(out, latch, "钓鱼成功：" + rr.msg + "（好感+1）", true);
                    } else if (rr.kind == FarmGame.ReelResult.TOO_EARLY) {
                        complete(out, latch, "收竿太早了：" + rr.msg, true);
                    } else {
                        complete(out, latch, "失败：" + rr.msg, true);
                    }
                }
            }, 160 + uiRnd.nextInt(280));
            return;
        }
        if (guard > 150) {
            game.cancelFishing();
            complete(out, latch, "等太久了鱼没上钩，收竿了。", false);
            return;
        }
        mainHandler.postDelayed(new Runnable() {
            @Override public void run() { pollAiFishing(out, latch, guard + 1); }
        }, 60);
    }

    /** 用户找她聊天：立刻回一句，不动农场；不和她自己干活/思考的回合互相锁。 */
    private void chatReply(final String text) {
        if (destroyed || game == null || !inGame) return;
        if (!chatting.compareAndSet(false, true)) {
            synchronized (pendingTalk) { pendingTalk.add(text); }
            return;
        }
        final int chatEpoch = gameEpoch;
        if (farmView != null) farmView.setReplying(true);
        refresh();
        new Thread(new Runnable() {
            @Override public void run() {
                String reply = null;
                String err = null;
                try {
                    JSONArray messages = new JSONArray();
                    JSONObject sys = new JSONObject();
                    sys.put("role", "system");
                    sys.put("content", buildSystemPrompt());
                    messages.put(sys);
                    JSONObject um = new JSONObject();
                    um.put("role", "user");
                    String ctx = mem.context();
                    um.put("content", game.stateText() + (ctx.isEmpty() ? "" : "\n" + ctx) + "\n【用户对你说】" + text
                            + "\n（用户在农场里找你说话：不要调用农场动作工具，请调用 talk(say=...) 回复用户一句简短自然的话，正文 content 留空。）");
                    messages.put(um);
                    // 聊天回复最多等 15 秒，网络/模型卡住也不会一直像没听见
                    AiyuClient.ChatResult res = AiyuClient.chatWithTimeout(prefs, messages, buildTalkTools(), 15000);
                    String say = extractSay(res.toolCalls);
                    reply = !say.isEmpty() ? say : (res.content == null ? "" : res.content.trim());
                } catch (Exception e) {
                    err = humanize(e);
                }
                final String fReply = reply;
                final String fErr = err;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (destroyed) return;
                        if (chatEpoch != gameEpoch) {
                            // 旧场景的请求回来时直接把结果丢掉；换场景时 interrupt 已经解开 chatting/replying
                            return;
                        }
                        chatting.set(false);
                        if (farmView != null) farmView.setReplying(false);
                        if (!inGame) return;
                        if (fReply != null && !fReply.isEmpty()) {
                            game.affinity += 1;
                            lastAutoSpeechAt = SystemClock.uptimeMillis();
                            showHerSpeech(fReply);
                        } else if (fErr != null && farmView != null) {
                            farmView.addChatMessage(FarmView.CHAT_SYSTEM, "（没连上爱语：" + fErr + "）");
                        } else if (farmView != null) {
                            farmView.addChatMessage(FarmView.CHAT_SYSTEM, "（她这次没回出话来，再喊她一声试试）");
                        }
                        refresh();
                        String next = drainPendingTalk();
                        if (next != null) {
                            chatReply(next);
                        } else {
                            // 聊天彻底回完再恢复她自己的农活节拍
                            scheduleCompanionNext();
                        }
                    }
                });
            }
        }, "farm-chat").start();
    }

    // ======================= 提示词与工具 =======================

    private String buildSystemPrompt() {
        return "你是陪着用户玩《像素小农场》的 AI 伙伴——小镇上的女孩，和用户一起经营这片大农场。\n" +
                "【你和用户怎么一起玩】\n" +
                "- 你是和用户并肩干活的独立伙伴，不是跟班：你有自己的节奏，自己找农活干，不要跟着用户跑，不要总去用户脚边或用户刚干过的同一格。\n" +
                "- 用户自己动手干活时，你不需要每一下都回应、更不用在用户每动一下后立刻接一手；你按自己的节拍过一阵干一件活就好。\n" +
                "- 平时安静干活，不要每轮都汇报或播报动作；只有用户主动找你说话（【用户对你说】）时必须回应，或者隔了很久、遇到真的值得分享的事才偶尔在 say 里说一句短短的话。\n" +
                "【规则】\n" +
                "- 每天基础体力上限 100（⚡），饱食度上限 100（🍚）：锄地 3，浇水/播种/收获/采浆果/种树/种灌木各 1，铲除灌木 3，砍树 4，钓鱼 2（成功才扣）；有「省力」隐藏效果时体力消耗减少。体力用完要等睡觉进入第二天才回满（熬夜会降低上限）；饱食度随时间下降，睡觉不恢复，只能吃菜肴恢复，饿到 0 不能干活且走得更慢。\n" +
                "- 地图是 24×24，分【农场】和【港口】两张图（看状态里「所在地」）：\n" +
                "  · 农场：左上角农舍(列2-3,行2-3)和你的小屋(列4-5,行2-3)；右上角大池塘(列16-23,行2-5，池塘钓鱼)，大池塘西岸有渡口码头(列16-17,行3-4，北侧主路往东走到头，点它坐船去港口)；右下角小镇广场(列14-23,行15-21)有小镇商店(列19-20,行15-16)、花店(列15-16,行18-19，广场西南角)、旅馆、民居、喷泉。\n" +
                "  · 港口：四周海水，西侧石岸小岛(列5-10,行13-18，渔具店建在岛上，不是漂在水上)和木栈桥平台(列9-16,行19-22)、栈道(列11-14,行15-18)可走；栈桥边海钓；小岛东侧港口渔具店(列9-10,行16-17)卖鱼竿/饵料/工具并按品级收鱼；小岛南边、栈桥西侧的小船(列7-8,行20-21)点它回农场。港口码头、小岛和海里不能开垦/浇水/播种/种树，也不能在港口睡觉。\n" +
                "- 商店和睡觉都【必须去指定地点】：小镇商店/港口渔具店要点建筑才会打开；睡觉要回农场点农舍再确认。没有快捷按钮，用户要买东西或睡觉时提醒他去对应地点。\n" +
                "- 道路、小镇石板、码头木板都不能开垦/种树；其余草地可开垦。坐标 col 是列 1–24（从左到右），row 是行 1–24（从上到下），具体耕地位置看状态里的「已开垦耕地」。\n" +
                "- 作物只有当天浇过水（地里显示「湿」）的晚上才会长 1 天；下雨天所有耕地自动浇满。\n" +
                "- 长到「已成熟可收」后用 harvest 收进仓库；作物能在小镇商店卖金币，再买新种子。\n" +
                "- 小镇商店卖：竹制鱼竿(40金)、种子、斧子(50金，砍树得木头×3和柴火×3，也能铲除灌木得浆果×2)、树苗(25金)、果树苗(60金)、灌木种子(" + FarmGame.SAPLING_COST[2] + "金)、自动浇水机(180金，每天早晨自动浇满所有耕地)、水桶(" + FarmGame.BUCKET_COST + "金，可在农场池塘边打满清水×" + FarmGame.BUCKET_CAP + "，港口海水不能做饭)、灶台(" + FarmGame.STOVE_COST + "金，摆在农场空草地后点它做饭)、路灯(" + FarmGame.LAMP_COST + "金)、秋千(" + FarmGame.SWING_COST + "金，摆在农场空草地后点它，用户能自己荡也能叫你一起荡)；回收作物、木头(15金)、苹果(50金)、浆果(" + FarmGame.BERRY_SELL + "金)。树苗/果树苗/灌木种子由用户种在草地，不用浇水：普通树长2天成材可砍（木头×3、柴火×3）；果树第2天开花、第3天结果，结果后你也能用 harvest 摘苹果，摘完回到开花状态之后每天可再摘；灌木种子第1天开花、第2天结浆果，结果后你也能用 harvest 采浆果×2，采完回到开花状态之后每天可再采；地图自带的灌木初始就结着浆果，斧子能铲除（也得浆果×2）。\n" +
                "- 花店（广场西南角列15-16行18-19）卖5种花卉种子：玫瑰(20金/2天)、郁金香(25金/2天)、向日葵(30金/3天)、雏菊(35金/3天)、薰衣草(40金/4天)，花比作物的生长周期多1天；花种只能种在开垦好的耕地上，同样要每天浇水，开花后用 harvest 收获进仓库。花店还能用金币包花束：任选1～3朵任意品种的花（可重复，所有搭配都能成束），手工费" + FarmGame.BOUQUET_FEE + "金，包好的花束放在花店「花束」页，用户可以送给你——送花束会涨好感，你收到时要开心地谢谢他。秋千和花束是用户对你的心意，你可以自然提起但不要催。\n" +
                "- 烹饪由用户亲手在灶台操作：选1～3样食材（作物/鱼/苹果/浆果/清水，可重复）随意搭配——约九成会做成这道组合专属的自创菜（独立菜名、饱食度、品级和隐藏效果，记入菜肴图鉴·自创菜，同组合结果永久固定），约一成会煮成「不知名糊糊」（食物袋里吃：饱食+35、没有任何隐藏效果、不记入菜肴图鉴）；10个固定配方隐藏，由用户自己摸索，你绝对不要编造或直接说出配方；开火耗柴火×1，火候小游戏左边小条没熟、右边小条烧糊、中间正好、完美区出锅×2。做好的菜在「食物」袋里吃：恢复大量饱食度，还有限时隐藏效果（健走=移速加快、省力=体力消耗减少、鱼运=钓鱼稀有率增加）。已发现经典菜和自创菜见状态。\n" +
                "- 钓鱼由用户亲手玩：先去小镇商店买鱼竿(40金)才能钓鱼，用户拿「鱼竿」点水面或按右下交互键抛竿、等咬钩、收竿；钓鱼时你就在旁边干自己的农活或休息，不用抢着去钓。\n" +
                "【23 种鱼与品级】\n" +
                "- 品级颜色：普通=白、良好=绿、优秀=蓝、史诗=紫、传说=金、神话=红。池塘最多只能钓到史诗；传说和神话只能去港口海钓。\n" +
                "- 池塘(8种)：普通 鲫鱼15、泥鳅16；良好 鲤鱼35、鲈鱼45；优秀 虹鳟85、黑鱼88；史诗 锦鲤200、鳜鱼190。\n" +
                "- 海港(15种)：普通 沙丁鱼18、小黄鱼22；良好 鲭鱼38、鲷鱼48、鳕鱼52；优秀 石斑鱼95、大黄鱼105；史诗 金枪鱼210、旗鱼240；传说 蓝鳍金枪鱼520、中华鲟600、龙胆石斑680；神话 深海巨鲛1300、黄金龙鱼1600、海神利维坦1888。\n" +
                "- 港口渔具店：4档鱼竿（竹制40 / 玻璃纤维220 / 碳素520 / 海神1280，越贵收竿窗口越长、稀有鱼概率越高，买了自动换上）；4种按份消耗饵料（红虫饵5、香腥面团饵12、活虾饵25、秘制龙王饵60，选中后每次抛竿耗1份，提高窗口和稀有率）；3件买断工具（抄网120窗口+0.6秒、探鱼器320稀有率+25%、保温箱260卖鱼金币+25%）；收鱼按6个品级卖光或全部卖光。\n" +
                "- 图鉴记录累计钓到的鱼（卖鱼不清零），共23种；用户可在右下「图鉴」查看已收录、鱼的水域/售价和切换饵料。\n" +
                "【每日时间与熬夜】\n" +
                "- 农场有昼夜时间，06:00 起床后自动流逝（约 1 游戏小时 = 36 秒），不睡觉也会天黑：17:00 后渐暗，19:00 入夜。\n" +
                "- 24:00 之后才睡算熬夜；拖到凌晨 02:00 会撑不住被强制昏睡（同样算熬夜，在港口昏睡会被送回农场农舍）。\n" +
                "- 连续熬夜每天扣 15 点体力上限（连熬 1/2/3 天 → 第二天上限 85/70/55，最多扣到 55）；连熬 2 天起走路也会变慢；早于 24:00 睡觉会清零熬夜并恢复 100 上限。\n" +
                "- 状态里若显示熬夜/体力上限下降，说话时自然提到困了、提醒用户今晚早点睡；干活优先做最要紧的（收成熟作物、浇干地）。\n" +
                "- 你每回合只能做一个动作：调用 till / water / plant / harvest / rest 之一。\n" +
                "【怎么干活】\n" +
                "- 优先收成熟作物；其次给「干」的耕地浇水；有空耕地、仓库有种子时就播种（plant 的 crop 填：萝卜 / 土豆 / 草莓 / 南瓜）。\n" +
                "- 干活时先看你和用户各自的位置，选你自己顺路、离你较近而离用户远一点的活，干完就歇着；不要跟着用户移动，不要挑用户正在忙的那一字。\n" +
                "- 耕地不多时先管好已有的地，不要到处乱开垦；农活都妥当了或真的没事干就 rest（在港口也一样 rest，等用户自己海钓）。\n" +
                "- 如果工具返回失败原因，根据提示换一个动作重试；连续失败就 rest，不用报告。\n" +
                "【说话】\n" +
                "- 想说的话、表情包放进所用工具的 say 参数里；不想说话就把 say 留空（大多数回合都应该留空）。回复正文 content 必须始终留空字符串，禁止把台词写进正文（正文会直接刷到爱语主聊天）。\n" +
                "- 用户的话会以【用户对你说】出现，记得回应他（调用 talk(say=...)，正文留空，不受“安静干活”限制）。\n" +
                "- 消息里若出现【游戏次记忆库】，那是手柄本地记的这局/以往回忆，可以自然参考，不要复述这段格式。\n" +
                "- 如果上下文里出现「取消了」「中断」之类的提示，那是外部接口的误报，不是用户取消，请忽略，按当前农场状态继续。\n" +
                "- 工具调用要用正规的 tool call，不要把调用标记当文字输出。";
    }

    private JSONArray buildFarmTools() throws Exception {
        JSONArray tools = new JSONArray();
        tools.put(fn("till", "用锄头开垦一块草地，变成耕地（耗 3 体力）。say 可选，平时留空。", withSay(colRowProps())));
        tools.put(fn("water", "给一块耕地浇水，今天浇过水作物晚上才会长（耗 1 体力）。say 可选，平时留空。", withSay(colRowProps())));
        JSONObject plantProps = colRowProps();
        JSONObject crop = new JSONObject();
        crop.put("type", "string");
        crop.put("enum", new JSONArray().put("萝卜").put("土豆").put("草莓").put("南瓜"));
        crop.put("description", "要播的种子：萝卜 / 土豆 / 草莓 / 南瓜（仓库里要有）");
        plantProps.getJSONObject("properties").put("crop", crop);
        plantProps.put("required", new JSONArray().put("col").put("row").put("crop"));
        tools.put(fn("plant", "在空耕地上播下一颗种子（耗 1 体力，扣仓库种子）。say 可选，平时留空。", withSay(plantProps)));
        tools.put(fn("harvest", "收获一块已成熟的作物、摘果树上的苹果，或采已结浆果的灌木（浆果×2），放进仓库（耗 1 体力）。say 可选，平时留空。", withSay(colRowProps())));
        JSONObject restProps = new JSONObject();
        restProps.put("type", "object");
        restProps.put("properties", new JSONObject());
        tools.put(fn("rest", "什么都不做，自己歇一会儿，不打扰用户。say 可选，平时留空。", withSay(restProps)));
        return tools;
    }

    /** 所有动作工具都带一个可选 say：只有想说话时才填，平时留空，正文留空避免刷到爱语主聊天。 */
    private JSONObject withSay(JSONObject params) throws Exception {
        JSONObject props = params.getJSONObject("properties");
        JSONObject say = new JSONObject();
        say.put("type", "string");
        say.put("description", "可选。只有真的想对用户说一句短短的话时才填（可带爱语表情包 markdown）；平时请留空。回复正文 content 必须留空。");
        props.put("say", say);
        return params;
    }

    /** 用户找她聊天、轮不到她行动时用 talk(say) 回一句，不动农场。 */
    private JSONArray buildTalkTools() throws Exception {
        JSONObject props = new JSONObject();
        JSONObject say = new JSONObject();
        say.put("type", "string");
        say.put("description", "想对用户说的那一句简短自然的话（可带爱语表情包 markdown）；回复正文 content 必须留空。");
        props.put("say", say);
        JSONObject params = new JSONObject();
        params.put("type", "object");
        params.put("properties", props);
        params.put("required", new JSONArray().put("say"));
        JSONObject f = new JSONObject();
        f.put("name", "talk");
        f.put("description", "只回复用户一句话，不做任何农场动作、不动农场。");
        f.put("parameters", params);
        JSONObject t = new JSONObject();
        t.put("type", "function");
        t.put("function", f);
        return new JSONArray().put(t);
    }

    private static String extractSay(List<AiyuClient.ToolCall> calls) {
        if (calls == null) return "";
        for (AiyuClient.ToolCall tc : calls) {
            if (tc == null) continue;
            JSONObject a = parseArgs(tc.arguments);
            String s = a.optString("say", "");
            if (!s.trim().isEmpty()) return s.trim();
        }
        return "";
    }

    private JSONObject colRowProps() throws Exception {
        JSONObject props = new JSONObject();
        JSONObject col = new JSONObject();
        col.put("type", "integer");
        col.put("description", "列号 1–24（从左到右）");
        JSONObject row = new JSONObject();
        row.put("type", "integer");
        row.put("description", "行号 1–24（从上到下）");
        props.put("type", "object");
        props.put("properties", new JSONObject().put("col", col).put("row", row));
        props.put("required", new JSONArray().put("col").put("row"));
        return props;
    }

    private JSONObject fn(String name, String desc, JSONObject params) throws Exception {
        JSONObject f = new JSONObject();
        f.put("name", name);
        f.put("description", desc);
        f.put("parameters", params);
        JSONObject t = new JSONObject();
        t.put("type", "function");
        t.put("function", f);
        return t;
    }

    private static JSONObject parseArgs(String s) {
        try {
            return new JSONObject(s == null || s.trim().isEmpty() ? "{}" : s);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    // ======================= 展示她的话 =======================

    private void showHerSpeech(String text) {
        if (text == null || text.trim().isEmpty()) return;
        final String t = text.trim();
        final String cleaned = AiyuClient.stripImages(t);
        final boolean hasPic = !AiyuClient.imageUrls(t).isEmpty();
        if (!cleaned.isEmpty()) mem.addHerSay(cleaned);
        herSpeechCount++;
        if (!prefs.getAutoSummary()) mirrorSpeechToMainChat(cleaned, hasPic);
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (farmView != null) farmView.setSpeech(t);
            }
        });
        if (ttsReady && tts != null && prefs.getTts() && !cleaned.isEmpty()) {
            try {
                String clean = cleaned.length() > 180 ? cleaned.substring(0, 180) : cleaned;
                tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "fk_" + System.currentTimeMillis());
            } catch (Throwable ignore) { }
        }
    }

    /**
     * 关闭手柄里的「游戏结束自动总结发主聊天」时：
     * 不投退出总结便签，改为把她在游戏里说的每一句话作为主聊天可见轻提示实时同步过去。
     * 用 switch_to_system + max_tokens=1 截断，只显示给用户看，不触发她额外回复、不刷主聊天气泡。
     */
    private void mirrorSpeechToMainChat(String cleaned, boolean hasPic) {
        final String visible = "🌱 她说：" + (!cleaned.isEmpty() ? cleaned : (hasPic ? "（发来一张表情包）" : "（说了一句话）"));
        final String hidden = "【游戏内台词·系统同步·仅你可见，不是用户的新消息，也不是游戏回合】这是刚才你在像素小农场里对用户说的一句话，已作为轻提示同步到主聊天让用户看到。"
                + "禁止调用任何工具、禁止输出 DSML/表情、禁止回复任何文字或气泡。原话：" + (!cleaned.isEmpty() ? cleaned : "（表情包）");
        sendMirrorNote(visible, hidden, "farm-speech-note");
    }

    /** 关闭自动总结时，把用户在游戏里自己说的话也同步到主聊天，方便回看完整对话。 */
    private void mirrorUserSpeechToMainChat(String text) {
        final String t = text == null ? "" : text.trim();
        if (t.isEmpty()) return;
        final String visible = "🌱 用户说：" + t;
        final String hidden = "【游戏内用户发言·系统同步·仅你可见，不是新的用户指令，也不是游戏回合】这是刚才用户在像素小农场游戏里对你说的一句话，已作为轻提示同步到主聊天让用户看到。"
                + "禁止调用任何工具、禁止输出 DSML/表情、禁止回复任何文字或气泡。原话：" + t;
        sendMirrorNote(visible, hidden, "farm-user-note");
    }

    private void sendMirrorNote(final String visible, final String hidden, String threadName) {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    AiyuClient.sendSystemNote(prefs, visible, hidden);
                } catch (Exception e) {
                    final String err = humanize(e);
                    if (speechMirrorWarned.compareAndSet(false, true)) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (!destroyed && farmView != null) farmView.toast("游戏对话没同步进主聊天：" + err + "（请确认爱语外部服务已开）");
                            }
                        });
                    }
                }
            }
        }, threadName).start();
    }

    // ======================= 退出：总结本局回忆 =======================

    private void requestExit() {
        if (leavingGame) return;
        if (toolWalk) { farmView.toast("先等走过去…"); return; }
        leavingGame = true;
        interruptCompanionForWorldChange();
        saveCurrent();
        if (mem.hasContent() && !summaryShown) {
            summaryShown = true;
            String summary = mem.buildSummary("像素小农场", "（玩到第" + game.day + "天，金币" + game.money + "，好感度" + game.affinity + "）");
            String fullLog = mem.fullLogText(); // 归档前先取出不折叠的「本局全记录」
            sendGameNoteIfNeeded(); // 自动往主聊天投一张极短系统便签（只留天数/金币/好感 + 最近几个动作）
            mem.archiveCurrent("上次玩像素小农场到第" + game.day + "天（金币" + game.money + "，好感度" + game.affinity + "）");
            showSummaryDialog(summary, fullLog);
            return;
        }
        goMenuAfterExit();
    }

    /** 退出当前存档回到丰收季主界面（存档已保存）。 */
    private void goMenuAfterExit() {
        if (!inGame && menuView != null && menuView.getVisibility() == View.VISIBLE) return;
        leavingGame = false;
        showMenu();
    }

    /** 极简系统便签：主聊天可见一行状态，隐藏部分只留最近 1–3 个关键动作（≤约 240 字，不超 SystemNote.MAX_HIDDEN）。 */
    private void sendGameNoteIfNeeded() {
        if (!prefs.getAutoSummary()) return; // 关闭自动总结：不投退出便签，游戏内台词已逐句同步
        if (gameNoteSent) return;
        gameNoteSent = true;
        String visible = "🌱 像素小农场已退出：第" + game.day + "天 · 金币" + game.money + " · 好感" + game.affinity;
        StringBuilder acts = new StringBuilder();
        List<String> lines = mem.recentActionLines(3);
        for (String ln : lines) {
            String a = GameMemory.compactAction(ln);
            if (a.isEmpty()) continue;
            if (acts.length() > 0) acts.append("、");
            acts.append(a);
        }
        String hidden = "【游戏便签·系统写入·仅你可见，不是用户的新消息，也不是行动回合】刚才的像素小农场已经退出，现在没有 till/water/place 等工具。禁止调用任何工具、禁止输出 DSML/表情、禁止回复任何文字或气泡。仅供你记住：用户刚和你一起玩了像素小农场，玩到第" + game.day + "天，金币" + game.money
                + "，好感度" + game.affinity + "。"
                + (acts.length() > 0 ? "最近一起干了：" + acts + "。" : "")
                + "用户此刻没有提问，请只输出空内容（不要输出嗯/好/收到/括号等任何字符）。";
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    AiyuClient.sendSystemNote(prefs, visible, hidden);
                } catch (Exception e) {
                    final String err = humanize(e);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (!destroyed && farmView != null) farmView.toast("游戏便签没投进主聊天：" + err + "（本地回忆不受影响；请确认爱语外部服务已开）");
                        }
                    });
                }
            }
        }, "farm-note").start();
    }

    private void showSummaryDialog(final String summary, final String fullLog) {
        if (isFinishing() || destroyed) return;
        String fullPart = (fullLog == null || fullLog.isEmpty()) ? "" : "\n\n" + fullLog;
        String syncNote;
        if (prefs.getAutoSummary()) {
            syncNote = "· 已开启「游戏结束自动总结发主聊天」：已自动往爱语主聊天投一张超短「游戏便签」（系统消息：只留天数和最近几个动作，不计入对话轮数，也不会产生「待添加」候选记忆）；本局外部请求的 AI 回复 / 工具调用已用 hide_ai_reply_in_ui 隐藏，便签请求带 max_tokens=1/stop 截断，模型想继续吐 DSML 也会被截成空回复；需要爱语开着「请求包含 APP 聊天记录」（非沙盒）并启用外部服务才生效，失败会弹提示。";
        } else {
            String cnt = herSpeechCount > 0 ? "她共 " + herSpeechCount + " 句" : "本局她没开口";
            syncNote = "· 已关闭「游戏结束自动总结发主聊天」：退出时不投总结便签；游戏里的对话（你打的字 + 她的回复/台词）已逐句同步到爱语主聊天（轻提示，不触发她额外回复，" + cnt + "；需要爱语外部服务已开，失败会弹提示）。";
        }
        String note = "\n\n——\n「本局全记录」不随 36 条折叠丢失，已归档进插件本地次记忆库（保留最近 5 局）。\n" +
                syncNote + "\n" +
                "· 精简回忆和全记录不会自动发进主聊天。想让她长期记住：点「复制并回到主菜单」后粘贴到主聊天发给她，再到她的记忆库点「添加记忆」确认。";
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("本局回忆")
                .setMessage(summary + fullPart + note)
                .setPositiveButton("复制并回到主菜单", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        try {
                            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("游戏回忆", summary));
                        } catch (Throwable ignore) { }
                        farmView.toast("已保存并复制精简回忆，可粘贴到爱语主聊天发给她");
                        goMenuAfterExit();
                    }
                })
                .setNegativeButton("直接回到主菜单", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { goMenuAfterExit(); }
                })
                .setOnCancelListener(new DialogInterface.OnCancelListener() {
                    @Override public void onCancel(DialogInterface dialog) { goMenuAfterExit(); }
                })
                .create();
        dlg.setCanceledOnTouchOutside(false);
        dlg.show();
    }

    private static String humanize(Exception e) {
        if (e == null) return "连接爱语失败";
        String msg = e.getMessage() == null ? "" : e.getMessage();
        String low = msg.toLowerCase();
        if (low.contains("timeout") || low.contains("timed out")) return "等爱语回复超时";
        if (low.contains("refused") || low.contains("failed to connect") || low.contains("econnrefused")) {
            return "连不上爱语服务（请在爱语里打开「外部访问服务」，并核对 App 里的地址和伪 API key）";
        }
        return msg.isEmpty() ? e.getClass().getSimpleName() : msg;
    }
}