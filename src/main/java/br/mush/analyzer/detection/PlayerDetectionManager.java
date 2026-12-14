package br.mush.analyzer.detection;

import br.mush.analyzer.api.RequestScheduler;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/** Picks which loaded player to look up next: nearest first. */
public final class PlayerDetectionManager {
    private static final Pattern NICK = Pattern.compile("[A-Za-z0-9_]{1,16}");

    /** Excludes self, NPCs (not in tab list or UUID version 2) and invalid names. */
    public static boolean isRealPlayer(Minecraft mc, EntityPlayer p) {
        return p != mc.thePlayer
                && p.getUniqueID().version() != 2
                && NICK.matcher(p.getName()).matches()
                && mc.getNetHandler().getPlayerInfo(p.getUniqueID()) != null;
    }

    public void schedule(final Minecraft mc, RequestScheduler scheduler) {
        if (!scheduler.ready()) return;
        List<EntityPlayer> players = new ArrayList<EntityPlayer>(mc.theWorld.playerEntities);
        Collections.sort(players, new Comparator<EntityPlayer>() {
            public int compare(EntityPlayer a, EntityPlayer b) {
                return Double.compare(mc.thePlayer.getDistanceSqToEntity(a),
                        mc.thePlayer.getDistanceSqToEntity(b));
            }
        });
        for (EntityPlayer p : players)
            if (isRealPlayer(mc, p) && scheduler.submit(p.getUniqueID(), p.getName())) return;
    }
}
