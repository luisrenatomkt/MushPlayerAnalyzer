package br.mush.analyzer;

import br.mush.analyzer.api.MushApiClient;
import br.mush.analyzer.api.RequestScheduler;
import br.mush.analyzer.cache.PlayerCache;
import br.mush.analyzer.config.ModConfig;
import br.mush.analyzer.detection.ClientContext;
import br.mush.analyzer.detection.GameModeDetector;
import br.mush.analyzer.detection.PlayerDetectionManager;
import br.mush.analyzer.rendering.PlayerTagRenderer;
import br.mush.analyzer.util.DiagnosticCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.io.File;
import java.util.Locale;

@Mod(modid = "mushplayeranalyzer", name = "Mush Player Analyzer", version = "1.0.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]", acceptableRemoteVersions = "*")
public final class MushPlayerAnalyzer {
    private final PlayerCache cache = new PlayerCache();
    private final PlayerDetectionManager players = new PlayerDetectionManager();
    private File configFile;
    private ModConfig config;
    private MushApiClient client;
    private RequestScheduler scheduler;
    private GameModeDetector detector;
    private boolean enabled;
    private String detected, forced, active;
    private int ticks;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        configFile = new File(e.getModConfigurationDirectory(), "mushplayeranalyzer.json");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        config = ModConfig.load(configFile);
        enabled = config.enabled;
        client = new MushApiClient(config.timeoutMillis);
        scheduler = new RequestScheduler(config, cache, client);
        detector = new GameModeDetector(config);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new PlayerTagRenderer(this));
        ClientCommandHandler.instance.registerCommand(new DiagnosticCommand(this));
        Runtime.getRuntime().addShutdownHook(new Thread() {
            @Override public void run() { scheduler.shutdown(); }
        });
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!enabled || mc.theWorld == null || mc.thePlayer == null || !onMush(mc)) {
            active = null;
            return;
        }
        ticks++;
        if (ticks % 20 == 0) {
            ClientContext c = ClientContext.read(mc);
            detected = detector.detect(c.title, c.sidebar, c.tabText);
        }
        if (ticks % 6000 == 0) cache.prune(config.cacheMinutes * 120000L);
        active = forced != null ? forced : detected;
        // No confident mode, no lookups.
        if (active != null && config.modes.get(active).enabled && ticks % 5 == 0)
            players.schedule(mc, scheduler);
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load e) {
        if (e.world.isRemote) detected = forced = active = null;
    }

    private boolean onMush(Minecraft mc) {
        ServerData server = mc.getCurrentServerData();
        return server != null && server.serverIP.toLowerCase(Locale.ROOT)
                .contains(config.serverAddressContains.toLowerCase(Locale.ROOT));
    }

    public String mode() { return active; }
    public void forceMode(String mode) { forced = mode; }
    public boolean toggle() { enabled = !enabled; return enabled; }
    public ModConfig config() { return config; }
    public PlayerCache cache() { return cache; }
    public MushApiClient client() { return client; }
    public RequestScheduler scheduler() { return scheduler; }
}
