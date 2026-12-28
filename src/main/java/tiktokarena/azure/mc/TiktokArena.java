package tiktokarena.azure.mc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TiktokArena implements ModInitializer {
    public static final String MOD_ID = "tiktok-arena";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final double MAX_RADIUS = 12.0;

    private static TikfinityCommandServer tikfinityServer;

    @Override
    public void onInitialize() {
        ArenaCommands.register();
        ServerTickEvents.END_SERVER_TICK.register(ArenaManager::onServerTick);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            int port = TikfinityConfig.loadPort();
            tikfinityServer = new TikfinityCommandServer(server, port);
            tikfinityServer.start();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (tikfinityServer != null) {
                tikfinityServer.stop();
                tikfinityServer = null;
            }
        });
    }
}