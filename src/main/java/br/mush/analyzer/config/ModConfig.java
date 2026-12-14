package br.mush.analyzer.config;

import br.mush.analyzer.classification.Thresholds;
import com.google.gson.Gson;
import org.apache.logging.log4j.LogManager;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModConfig {
    public static final class Mode {
        public boolean enabled = true;
        /** Free-for-all arenas where no match markers exist. */
        public boolean persistent;
        public List<String> apiKeys, keywords;
    }

    public boolean enabled = true;
    public String serverAddressContains = "mush";
    public int renderDistance = 48, cacheMinutes = 30, requestIntervalMillis = 750, maxConcurrent = 2,
            timeoutMillis = 5000, retryBaseSeconds = 5, retryMaxSeconds = 300, notFoundRetrySeconds = 900;
    public Map<String, List<String>> fields;
    public List<String> lobbyMarkers, activeMarkers;
    public LinkedHashMap<String, Mode> modes;
    public Map<String, Thresholds> thresholds;

    public Thresholds thresholdsFor(String mode) {
        Thresholds t = thresholds.get(mode);
        return t != null ? t : thresholds.get("DEFAULT");
    }

    public static ModConfig load(File file) {
        try {
            if (!file.exists()) {
                InputStream in = ModConfig.class.getResourceAsStream("/assets/mushplayeranalyzer/defaults.json");
                try { Files.copy(in, file.toPath()); } finally { in.close(); }
            }
            Reader r = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8);
            try { return check(new Gson().fromJson(r, ModConfig.class)); } finally { r.close(); }
        } catch (Exception e) {
            LogManager.getLogger("MPA").error("Bad config, using built-in defaults", e);
            return check(new Gson().fromJson(new InputStreamReader(
                    ModConfig.class.getResourceAsStream("/assets/mushplayeranalyzer/defaults.json"),
                    StandardCharsets.UTF_8), ModConfig.class));
        }
    }

    private static ModConfig check(ModConfig c) {
        if (c == null || c.modes == null || c.thresholds == null || c.fields == null
                || c.lobbyMarkers == null || c.activeMarkers == null)
            throw new IllegalStateException("config is missing sections");
        c.requestIntervalMillis = Math.max(500, c.requestIntervalMillis);
        c.maxConcurrent = Math.max(1, Math.min(3, c.maxConcurrent));
        c.cacheMinutes = Math.max(1, c.cacheMinutes);
        return c;
    }
}
