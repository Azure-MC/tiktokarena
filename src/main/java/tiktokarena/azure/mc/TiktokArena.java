package tiktokarena.azure.mc;

import net.fabricmc.api.ModInitializer;

public class TiktokArena implements ModInitializer {
    public static final double MAX_RADIUS = 12.0;

    @Override
    public void onInitialize() {
        ArenaCommands.register();
    }
}