package com.huiying.aiyufarm;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 像素小农场背景音乐播放器。
 *  - 内置两首原创曲（田园晨风 / 丰收小舞曲）
 *  - 支持用户导入的 MP3（持久化在 filesDir/music）
 *  - 三种播放模式：顺序播放（列表循环）/ 随机播放 / 单曲循环
 *  - 手动开关、切歌、切后台暂停 / 回前台继续、TTS 说话时自动压低音量
 */
public class FarmMusic {

    public static final String KEY_BUILTIN_1 = "builtin_1";
    public static final String KEY_BUILTIN_2 = "builtin_2";

    public static final int MODE_SEQ = 0, MODE_SHUFFLE = 1, MODE_ONE = 2;
    public static final String[] MODE_NAMES = {"顺序播放", "随机播放", "单曲循环"};

    private static final float VOL_NORMAL = 0.50f;
    private static final float VOL_DUCKED = 0.20f;

    public static class Track {
        public String key;
        public String name;
        public boolean builtin;
        public int resId;
        public File file;
    }

    private final Context ctx;
    private final FarmStore store;
    private final Random rnd = new Random();
    private MediaPlayer player;
    private String playingKey = null;
    private boolean appPaused = false;
    private boolean released = false;
    private boolean ducked = false;

    public FarmMusic(Context c, FarmStore store) {
        this.ctx = c.getApplicationContext();
        this.store = store;
    }

    public static List<Track> allTracks(FarmStore store) {
        List<Track> out = new ArrayList<>();
        Track t1 = new Track();
        t1.key = KEY_BUILTIN_1;
        t1.name = "田园晨风";
        t1.builtin = true;
        t1.resId = R.raw.bgm_meadow;
        out.add(t1);
        Track t2 = new Track();
        t2.key = KEY_BUILTIN_2;
        t2.name = "丰收小舞曲";
        t2.builtin = true;
        t2.resId = R.raw.bgm_harvest;
        out.add(t2);
        if (store != null) {
            for (File f : store.listImportedMusic()) {
                Track t = new Track();
                t.key = "file:" + f.getName();
                t.name = FarmStore.importedMusicDisplayName(f);
                t.builtin = false;
                t.file = f;
                out.add(t);
            }
        }
        return out;
    }

    private static Track resolve(FarmStore store, String key) {
        List<Track> list = allTracks(store);
        if (key != null) {
            for (Track t : list) {
                if (key.equals(t.key)) return t;
            }
        }
        return list.isEmpty() ? null : list.get(0);
    }

    public static String displayName(FarmStore store, String key) {
        Track t = resolve(store, key);
        return t == null ? "田园晨风" : t.name;
    }

    /** 播放模式名称（0 顺序 / 1 随机 / 2 单曲循环）。 */
    public static String modeName(int mode) {
        if (mode < 0 || mode >= MODE_NAMES.length) return MODE_NAMES[0];
        return MODE_NAMES[mode];
    }

    /** 设置播放模式：立即持久化；当前曲目接着放，播放完自动按新模式切换。 */
    public void setMode(int mode) {
        int m = mode < 0 || mode > MODE_ONE ? MODE_SEQ : mode;
        store.setMusicMode(m);
        if (player != null) {
            try { player.setLooping(m == MODE_ONE); } catch (Throwable ignore) { }
        }
    }

    /** Activity onCreate 后调用：如果开关是开的就开始播放当前选中的曲目。 */
    public void startIfNeeded() {
        released = false;
        appPaused = false;
        if (store.isMusicOn()) playKey(store.getSelectedMusic(), false);
        else stopPlayer();
    }

    public void onPause() {
        appPaused = true;
        if (player != null) {
            try { if (player.isPlaying()) player.pause(); } catch (Throwable ignore) { }
        }
    }

    public void onResume() {
        appPaused = false;
        if (released) return;
        if (!store.isMusicOn()) { stopPlayer(); return; }
        if (player != null && playingKey != null) {
            try {
                player.setLooping(store.getMusicMode() == MODE_ONE);
                if (!player.isPlaying()) player.start();
                return;
            } catch (Throwable ignore) { }
        }
        playKey(store.getSelectedMusic(), false);
    }

    public void release() {
        released = true;
        stopPlayer();
    }

    /** 手动开关。关闭后立即停止；再打开会从当前选中的曲目开始播放。 */
    public void setEnabled(boolean on) {
        store.setMusicOn(on);
        if (on) {
            if (!appPaused && !released) playKey(store.getSelectedMusic(), false);
        } else {
            stopPlayer();
        }
    }

    /**
     * 选择曲目：会自动打开背景音乐并立即切换播放。
     * 返回 true 表示成功开始播放（导入的坏文件会自动回退到内置曲）。
     */
    public boolean select(String key) {
        store.setSelectedMusic(key);
        store.setMusicOn(true);
        boolean ok = playKey(key, true);
        // 导入的坏文件会回退到内置曲并改写 selected，此时返回 false 让界面提示已换回内置音乐
        return ok && key != null && key.equals(store.getSelectedMusic());
    }

    /** 重新按当前存档里的选中项播放（例如导入新 MP3 后）。 */
    public boolean replaySelected() {
        if (!store.isMusicOn()) return false;
        return playKey(store.getSelectedMusic(), true);
    }

    /** 对白/语音时压低一点音乐音量，避免盖住说话声。 */
    public void setDucked(boolean d) {
        if (ducked == d) return;
        ducked = d;
        if (player != null) {
            try { player.setVolume(d ? VOL_DUCKED : VOL_NORMAL, d ? VOL_DUCKED : VOL_NORMAL); } catch (Throwable ignore) { }
        }
    }

    private AudioAttributes attrs() {
        return new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build();
    }

    private void stopPlayer() {
        if (player != null) {
            try { player.setOnCompletionListener(null); } catch (Throwable ignore) { }
            try { player.setOnErrorListener(null); } catch (Throwable ignore) { }
            try { player.stop(); } catch (Throwable ignore) { }
            try { player.release(); } catch (Throwable ignore) { }
            player = null;
        }
        playingKey = null;
        ducked = false;
    }

    /** 一首放完：顺序播放下一首、随机抽一首别的、单曲循环重播当前曲。 */
    private void onTrackCompleted(MediaPlayer finished) {
        if (released || appPaused) return;
        int mode = store.getMusicMode();
        String cur = playingKey != null ? playingKey : store.getSelectedMusic();
        if (mode == MODE_ONE) {
            playKey(cur, true);
            return;
        }
        List<Track> list = allTracks(store);
        if (list.size() <= 1) {
            playKey(cur, true);
            return;
        }
        int idx = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).key.equals(cur)) { idx = i; break; }
        }
        int next;
        if (mode == MODE_SHUFFLE) {
            // 随机下一首：绝不连续重复同一首
            int r = rnd.nextInt(list.size() - 1);
            if (r >= idx) r++;
            next = r;
        } else {
            next = (idx + 1) % list.size();
        }
        playKey(list.get(next).key, true);
    }

    private boolean playKey(String key, boolean restart) {
        if (released) return false;
        Track t = resolve(store, key);
        if (t == null) return false;
        if (!t.key.equals(store.getSelectedMusic())) store.setSelectedMusic(t.key);
        if (!restart && t.key.equals(playingKey) && player != null) {
            try {
                if (player.isPlaying()) return true;
                if (!appPaused) { player.start(); return true; }
            } catch (Throwable ignore) { }
        }
        stopPlayer();
        MediaPlayer mp = null;
        try {
            if (t.builtin) {
                mp = MediaPlayer.create(ctx, t.resId);
                if (mp == null) throw new Exception("create failed");
                try { mp.setAudioAttributes(attrs()); } catch (Throwable ignore) { }
            } else {
                if (t.file == null || !t.file.isFile()) throw new Exception("missing file");
                mp = new MediaPlayer();
                mp.setAudioAttributes(attrs());
                mp.setDataSource(t.file.getAbsolutePath());
                mp.prepare();
            }
            final MediaPlayer thisMp = mp;
            mp.setLooping(store.getMusicMode() == MODE_ONE);
            mp.setVolume(ducked ? VOL_DUCKED : VOL_NORMAL, ducked ? VOL_DUCKED : VOL_NORMAL);
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override public void onCompletion(MediaPlayer m) {
                    if (m != player) return;
                    onTrackCompleted(thisMp);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override public boolean onError(MediaPlayer m, int what, int extra) {
                    if (m == player) stopPlayer();
                    return true;
                }
            });
            mp.start();
            player = mp;
            playingKey = t.key;
            return true;
        } catch (Throwable e) {
            if (mp != null) {
                try { mp.release(); } catch (Throwable ignore) { }
            }
            // 导入的文件可能不是真正的 MP3 / 已损坏：回退到第一首内置曲，保证还有音乐
            if (!t.builtin) {
                store.setSelectedMusic(KEY_BUILTIN_1);
                if (!appPaused) return playKey(KEY_BUILTIN_1, true);
            }
            return false;
        }
    }
}