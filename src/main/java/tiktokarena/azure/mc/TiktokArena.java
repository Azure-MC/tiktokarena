package tiktokarena.azure.mc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public class TiktokArena implements ModInitializer {
    public static final double MAX_RADIUS = 12.0;

    @Override
    public void onInitialize() {
        ArenaCommands.register();
        ServerTickEvents.END_SERVER_TICK.register(ArenaManager::onServerTick);
    }
}