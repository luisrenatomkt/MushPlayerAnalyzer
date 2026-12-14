package br.mush.analyzer.rendering;

import br.mush.analyzer.MushPlayerAnalyzer;
import br.mush.analyzer.classification.Rank;
import br.mush.analyzer.detection.PlayerDetectionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.Team;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Draws one line above the vanilla nametag. Depth tested: never visible through walls. */
public final class PlayerTagRenderer {
    private final MushPlayerAnalyzer mod;

    public PlayerTagRenderer(MushPlayerAnalyzer mod) { this.mod = mod; }

    @SubscribeEvent
    public void onSpecials(RenderLivingEvent.Specials.Post event) {
        String mode = mod.mode();
        if (mode == null || !(event.entity instanceof EntityPlayer)) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = (EntityPlayer) event.entity;
        if (!Minecraft.isGuiEnabled() || p.isSneaking() || p.isInvisible()
                || !PlayerDetectionManager.isRealPlayer(mc, p)) return;

        // Respect servers that hide nametags.
        Team team = p.getTeam();
        if (team != null && team.getNameTagVisibility() != Team.EnumVisible.ALWAYS) return;

        double distanceSq = p.getDistanceSqToEntity(mc.getRenderViewEntity());
        int max = mod.config().renderDistance;
        if (distanceSq > (double) max * max) return;

        Rank rank = mod.cache().rank(p.getUniqueID(), mode, mod.config());
        if (rank == Rank.NONE) return;

        double y = event.y + p.height + 0.5 + 0.28;
        // A below-name scoreboard line pushes the vanilla nametag up.
        if (distanceSq < 100 && p.getWorldScoreboard().getObjectiveInDisplaySlot(2) != null)
            y += mc.fontRendererObj.FONT_HEIGHT * 1.15 * 0.02666667;
        draw(mc, rank, event.x, y, event.z);
    }

    private void draw(Minecraft mc, Rank rank, double x, double y, double z) {
        FontRenderer font = mc.fontRendererObj;
        float scale = 0.02666667F; // same world scale as vanilla nametags
        int half = font.getStringWidth(rank.label) / 2;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GL11.glNormal3f(0, 1, 0);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        float pitchSign = mc.gameSettings.thirdPersonView == 2 ? -1 : 1;
        GlStateManager.rotate(mc.getRenderManager().playerViewX * pitchSign, 1, 0, 0);
        GlStateManager.scale(-scale, -scale, scale);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);

        GlStateManager.disableTexture2D();
        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();
        wr.begin(7, DefaultVertexFormats.POSITION_COLOR);
        wr.pos(-half - 1, -1, 0).color(0, 0, 0, 0.25F).endVertex();
        wr.pos(-half - 1, 8, 0).color(0, 0, 0, 0.25F).endVertex();
        wr.pos(half + 1, 8, 0).color(0, 0, 0, 0.25F).endVertex();
        wr.pos(half + 1, -1, 0).color(0, 0, 0, 0.25F).endVertex();
        tess.draw();
        GlStateManager.enableTexture2D();

        GlStateManager.depthMask(true);
        font.drawString(rank.label, -half, 0, 0xFF000000 | rank.color);

        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }
}
