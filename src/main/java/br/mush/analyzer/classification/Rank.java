package br.mush.analyzer.classification;

/** NONE means "not enough reliable data": nothing is drawn. */
public enum Rank {
    NONE("", 0),
    INICIANTE("[INICIANTE]", 0x55FF55),
    INTERMEDIARIO("[INTERMEDI\u00c1RIO]", 0xFFAA00),
    PRO("[PRO]", 0xAA00AA);

    public final String label;
    public final int color;

    Rank(String label, int color) { this.label = label; this.color = color; }
}
