package tiktokarena.azure.mc;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class TikfinityConfig {
    public static final int DEFAULT_PORT = 4567;
    private static final String CONFIG_FILE = "tiktok-arena.properties";

    public static int loadPort() {
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        Properties props = new Properties();

        if (Files.exists(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                props.load(in);
                String rawPort = props.getProperty("port", String.valueOf(DEFAULT_PORT)).trim();
                int parsed = Integer.parseInt(rawPort);
                if (parsed > 0 && parsed <= 65535) {
                    return parsed;
                }
                TiktokArena.LOGGER.warn("Invalid port '{}' in {}, using default {}", rawPort, CONFIG_FILE, DEFAULT_PORT);
            } catch (IOException | NumberFormatException e) {
                TiktokArena.LOGGER.warn("Failed to read {}, using default port {}", CONFIG_FILE, DEFAULT_PORT, e);
            }
            return DEFAULT_PORT;
        }

        props.setProperty("port", String.valueOf(DEFAULT_PORT));
        try {
            Files.createDirectories(configPath.getParent());
            try (OutputStream out = Files.newOutputStream(configPath)) {
                props.store(out, "TikTok Arena / TikFinity Connector config");
            }
        } catch (IOException e) {
            TiktokArena.LOGGER.warn("Failed to create default config {}", CONFIG_FILE, e);
        }
        return DEFAULT_PORT;
    }
}
