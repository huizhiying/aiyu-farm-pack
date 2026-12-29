package com.huiying.aiyufarm;

import android.app.Activity;
import android.content.Intent;

/**
 * 游戏包配置：由「爱语陪玩手柄」启动本游戏包时通过 Intent extras 传入（连接地址/伪 key/模型/语音开关/主聊天同步方式）。
 * 这样手柄和游戏分开装，连接设置和玩法开关只需要在手柄里填一次。
 */
public class PackConfig {
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final boolean tts;
    /** true=退出时自动总结本局投主聊天便签（默认）；false=不总结，改为她在游戏里说的话逐句同步到主聊天。 */
    private final boolean autoSummary;

    public PackConfig(Activity a) {
        Intent i = a.getIntent();
        String u = i == null ? null : i.getStringExtra("base_url");
        String k = i == null ? null : i.getStringExtra("api_key");
        String m = i == null ? null : i.getStringExtra("model");
        baseUrl = (u == null || u.trim().isEmpty()) ? "http://127.0.0.1:8866/v1" : u.trim();
        apiKey = k == null ? "" : k.trim();
        model = (m == null || m.trim().isEmpty()) ? "aiyu-proxy" : m.trim();
        boolean t = true;
        if (i != null && i.hasExtra("tts")) t = i.getBooleanExtra("tts", true);
        tts = t;
        boolean s = true;
        if (i != null && i.hasExtra("auto_summary")) s = i.getBooleanExtra("auto_summary", true);
        autoSummary = s;
    }

    public String getBaseUrl() { return baseUrl; }
    public String getApiKey() { return apiKey; }
    public String getModel() { return model; }
    public boolean getTts() { return tts; }
    public boolean getAutoSummary() { return autoSummary; }
}