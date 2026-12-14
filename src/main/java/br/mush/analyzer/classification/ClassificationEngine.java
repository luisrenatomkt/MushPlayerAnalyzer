package br.mush.analyzer.classification;

/** Pure logic, no Minecraft classes. Kills are never an input. */
public final class ClassificationEngine {

    public static Rank classify(PlayerStatistics s, Thresholds t) {
        if (s == null || t == null) return Rank.NONE;

        Double matches = s.games;
        if (matches == null && s.wins != null && s.losses != null) matches = s.wins + s.losses;

        // Contradictory profile: refuse to guess.
        if (matches != null && ((s.wins != null && s.wins > matches)
                || (s.losses != null && s.losses > matches))) return Rank.NONE;

        // Very few games in this mode: beginner in experience, whatever the ratios say.
        if (matches != null && matches < t.minMatches) {
            boolean veteran = tier(s.level, t.level) > 0 || tier(s.xp, t.xp) > 0;
            return veteran ? Rank.NONE : Rank.INICIANTE;
        }

        Double winRate = (matches != null && matches > 0 && s.wins != null) ? s.wins / matches : null;

        // Correlated values count once: level/xp are one "progression" indicator,
        // and matches/wins are one "volume" indicator.
        int progression = s.level != null ? tier(s.level, t.level) : tier(s.xp, t.xp);
        int volume = matches != null ? tier(matches, t.matches) : tier(s.wins, t.wins);

        double[] score = new double[2]; // {weighted sum, weight}
        int indicators = 0;
        indicators += add(score, progression, 3);
        indicators += add(score, volume, 2);
        indicators += add(score, tier(winRate, t.winRate), 3);
        indicators += add(score, tier(s.winstreak, t.winstreak), 1);

        if (indicators < 2) return Rank.NONE;

        double avg = score[0] / score[1];
        if (avg >= 1.5 && winRate != null && tier(winRate, t.winRate) >= 1
                && matches >= t.proMinMatches) return Rank.PRO;
        return avg >= 0.7 ? Rank.INTERMEDIARIO : Rank.INICIANTE;
    }

    /** 0, 1 or 2; -1 when the value or its threshold is missing or invalid. */
    private static int tier(Double v, double[] limits) {
        if (v == null || v < 0 || v.isNaN() || limits == null || limits.length < 2) return -1;
        return v >= limits[1] ? 2 : v >= limits[0] ? 1 : 0;
    }

    private static int add(double[] score, int tier, int weight) {
        if (tier < 0) return 0;
        score[0] += tier * weight;
        score[1] += weight;
        return 1;
    }
}
