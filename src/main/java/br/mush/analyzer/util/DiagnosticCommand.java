package br.mush.analyzer.util;

import br.mush.analyzer.MushPlayerAnalyzer;
import br.mush.analyzer.detection.ClientContext;
import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/** /mpa debug, dump, mode, toggle. Chat output only. */
public final class DiagnosticCommand extends CommandBase {
    private final MushPlayerAnalyzer mod;

    public DiagnosticCommand(MushPlayerAnalyzer mod) { this.mod = mod; }

    @Override public String getCommandName() { return "mpa"; }
    @Override public String getCommandUsage(ICommandSender s) { return "/mpa debug|dump <nick>|mode <name|auto>|toggle"; }
    @Override public int getRequiredPermissionLevel() { return 0; }
    @Override public boolean canCommandSenderUseCommand(ICommandSender s) { return true; }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        Minecraft mc = Minecraft.getMinecraft();
        if (args.length == 1 && args[0].equals("debug")) {
            ClientContext c = ClientContext.read(mc);
            say("mode=" + mod.mode() + " title=" + c.title);
            for (String line : c.sidebar) say("  " + line);
            say("tab=" + c.tabText);
        } else if (args.length == 1 && args[0].equals("toggle")) {
            say("enabled=" + mod.toggle());
        } else if (args.length == 2 && args[0].equals("mode")) {
            String name = args[1].toUpperCase(Locale.ROOT);
            if (name.equals("AUTO")) mod.forceMode(null);
            else if (mod.config().modes.containsKey(name)) mod.forceMode(name);
            else { say("Modes: " + mod.config().modes.keySet()); return; }
            say("mode: " + name);
        } else if (args.length == 2 && args[0].equals("dump") && args[1].matches("[A-Za-z0-9_]{1,16}")) {
            final String nick = args[1];
            final File out = new File(mc.mcDataDir, "mpa-dump-" + nick + ".json");
            mod.scheduler().run(new Runnable() {
                public void run() {
                    String message;
                    try {
                        Files.write(out.toPath(), mod.client().fetchRaw(nick).getBytes(StandardCharsets.UTF_8));
                        message = "Saved " + out.getName() + " in the game folder";
                    } catch (Exception e) {
                        message = "Failed: " + e.getMessage();
                    }
                    final String result = message;
                    Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                        public void run() { say(result); }
                    });
                }
            });
        } else {
            say(getCommandUsage(sender));
        }
    }

    private static void say(String text) {
        if (Minecraft.getMinecraft().thePlayer != null)
            Minecraft.getMinecraft().thePlayer.addChatMessage(new ChatComponentText("[MPA] " + text));
    }
}
