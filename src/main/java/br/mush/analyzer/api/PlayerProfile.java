package br.mush.analyzer.api;

import br.mush.analyzer.classification.PlayerStatistics;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Safe view over the profile JSON. Unknown or missing fields simply yield null. */
public final class PlayerProfile {
    private final JsonObject stats;

    private PlayerProfile(JsonObject stats) { this.stats = stats; }

    /** Returns null if the payload has no statistics object. */
    public static PlayerProfile parse(JsonObject root) {
        JsonObject body = root;
        for (String wrapper : new String[]{"response", "data", "player"}) {
            if (child(body, "stats") != null) break;
            JsonObject inner = child(body, wrapper);
            if (inner != null) body = inner;
        }
        JsonObject stats = child(body, "stats");
        return stats == null ? null : new PlayerProfile(stats);
    }

    public PlayerStatistics statisticsFor(List<String> modeKeys, Map<String, List<String>> fields) {
        JsonObject mode = null;
        for (String key : modeKeys) if (mode == null) mode = child(stats, key);
        if (mode == null) return null; // never fall back to another mode or to global stats

        PlayerStatistics s = new PlayerStatistics();
        s.wins = number(mode, fields.get("wins"));
        s.losses = number(mode, fields.get("losses"));
        s.games = number(mode, fields.get("games"));
        s.level = number(mode, fields.get("level"));
        s.xp = number(mode, fields.get("xp"));
        s.winstreak = number(mode, fields.get("winstreak"));
        return s;
    }

    private static Double number(JsonObject obj, List<String> aliases) {
        if (aliases == null) return null;
        for (String alias : aliases) {
            if (normalize(alias).contains("kill") || normalize(alias).contains("kdr")) continue;
            JsonElement e = find(obj, alias);
            if (e == null || !e.isJsonPrimitive()) continue;
            try {
                double d = e.getAsDouble();
                if (d >= 0 && !Double.isInfinite(d) && !Double.isNaN(d)) return d;
            } catch (NumberFormatException ignored) {
                // not numeric: try the next alias
            }
        }
        return null;
    }

    private static JsonObject child(JsonObject obj, String name) {
        JsonElement e = find(obj, name);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }

    private static JsonElement find(JsonObject obj, String name) {
        String wanted = normalize(name);
        for (Map.Entry<String, JsonElement> entry : obj.entrySet())
            if (normalize(entry.getKey()).equals(wanted)) return entry.getValue();
        return null;
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "").replace(" ", "");
    }
}
