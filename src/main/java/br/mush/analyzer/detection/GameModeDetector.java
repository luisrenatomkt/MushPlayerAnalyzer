package br.mush.analyzer.detection;

import br.mush.analyzer.config.ModConfig;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure text scoring. Sidebar title = 3, sidebar line or tab header/footer = 1.
 * Match modes also need an in-game marker; lobbies are vetoed.
 */
public final class GameModeDetector {
    private final ModConfig config;

    public GameModeDetector(ModConfig config) { this.config = config; }

    /** Returns the mode name, or null when not confident. */
    public String detect(String title, List<String> sidebar, String tabText) {
        String head = title.toLowerCase(Locale.ROOT);
        String body = join(sidebar);
        String all = head + "\n" + body;

        for (String marker : config.lobbyMarkers)
            if (all.contains(marker.toLowerCase(Locale.ROOT))) return null;

        boolean active = false;
        for (String marker : config.activeMarkers)
            active |= body.contains(marker.toLowerCase(Locale.ROOT));

        String best = null;
        int bestScore = 0;
        boolean tie = false;
        for (Map.Entry<String, ModConfig.Mode> m : config.modes.entrySet()) {
            int score = 0;
            for (String k : m.getValue().keywords) {
                Pattern p = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(k.toLowerCase(Locale.ROOT))
                        + "(?![\\p{L}\\p{N}])");
                int s = (p.matcher(head).find() ? 3 : 0) + (p.matcher(body).find() ? 1 : 0)
                        + (p.matcher(tabText.toLowerCase(Locale.ROOT)).find() ? 1 : 0);
                score = Math.max(score, s);
            }
            if (score > bestScore) {
                best = m.getKey();
                bestScore = score;
                tie = false;
            } else if (score == bestScore && score > 0) {
                tie = true;
            }
        }
        // Tab text alone (score 1) is too weak: networks advertise every mode there.
        if (tie || bestScore < 2) return null;
        ModConfig.Mode mode = config.modes.get(best);
        return mode.enabled && (active || mode.persistent) ? best : null;
    }

    private static String join(List<String> lines) {
        StringBuilder b = new StringBuilder();
        for (String l : lines) b.append(l.toLowerCase(Locale.ROOT)).append('\n');
        return b.toString();
    }
}
