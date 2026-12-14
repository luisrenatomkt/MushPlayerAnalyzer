package br.mush.analyzer.detection;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.ArrayList;
import java.util.List;

/** Reads the sidebar and tab header/footer. Client thread only. */
public final class ClientContext {
    public String title = "";
    public final List<String> sidebar = new ArrayList<String>();
    public String tabText = "";

    public static ClientContext read(Minecraft mc) {
        ClientContext c = new ClientContext();
        Scoreboard board = mc.theWorld.getScoreboard();
        ScoreObjective objective = board.getObjectiveInDisplaySlot(1);
        if (objective != null) {
            c.title = clean(objective.getDisplayName());
            for (Score score : board.getSortedScores(objective)) {
                ScorePlayerTeam team = board.getPlayersTeam(score.getPlayerName());
                c.sidebar.add(clean(ScorePlayerTeam.formatPlayerName(team, score.getPlayerName())));
            }
        }
        c.tabText = tab(mc, "header", "field_175256_i") + "\n" + tab(mc, "footer", "field_175255_h");
        return c;
    }

    private static String tab(Minecraft mc, String name, String srg) {
        try {
            IChatComponent text = ReflectionHelper.getPrivateValue(
                    GuiPlayerTabOverlay.class, mc.ingameGUI.getTabList(), name, srg);
            return text == null ? "" : clean(text.getUnformattedText());
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** Strips colour codes and the invisible symbols servers use to make lines unique. */
    private static String clean(String s) {
        return EnumChatFormatting.getTextWithoutFormattingCodes(s)
                .replaceAll("[^\\p{L}\\p{N}\\p{P}\\s]", "").trim();
    }
}
