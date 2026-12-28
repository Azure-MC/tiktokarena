package tiktokarena.azure.mc;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class TikfinityCommandServer {
    private final MinecraftServer mcServer;
    private final TikfinityCommandExecutor executor;
    private final int port;
    private HttpServer httpServer;

    public TikfinityCommandServer(MinecraftServer mcServer, int port) {
        this.mcServer = mcServer;
        this.executor = new TikfinityCommandExecutor(mcServer);
        this.port = port;
    }

    public void start() {
        if (httpServer != null) {
            return;
        }
        try {
            httpServer = HttpServer.create(new InetSocketAddress(port), 0);
            httpServer.createContext("/v1/server", new RequestHandler());
            httpServer.createContext("/v1/server/exec", new RequestHandler());
            httpServer.setExecutor(null);
            httpServer.start();
            TiktokArena.LOGGER.info("TikFinity HTTP server started on port {}", port);
        } catch (IOException e) {
            TiktokArena.LOGGER.error("Failed to start TikFinity HTTP server on port {}", port, e);
            httpServer = null;
        }
    }

    public void stop() {
        if (httpServer == null) {
            return;
        }
        try {
            httpServer.stop(0);
            TiktokArena.LOGGER.info("TikFinity HTTP server stopped");
        } catch (Exception e) {
            TiktokArena.LOGGER.error("Error stopping TikFinity HTTP server", e);
        } finally {
            httpServer = null;
        }
    }

    private class RequestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "*");

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                exchange.close();
                return;
            }

            try {
                switch (exchange.getRequestURI().getPath()) {
                    case "/v1/server" -> handleServer(exchange);
                    case "/v1/server/exec" -> handleExecute(exchange);
                    default -> exchange.sendResponseHeaders(404, 0);
                }
            } finally {
                exchange.close();
            }
        }

        private void handleExecute(HttpExchange exchange) throws IOException {
            String requestBody;
            try (InputStream reqStream = exchange.getRequestBody()) {
                requestBody = new String(reqStream.readAllBytes(), StandardCharsets.UTF_8);
            }

            String[] parts = requestBody.split("=", 2);
            String command = (requestBody.contains("command=") && parts.length == 2)
                    ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                    : "";

            TiktokArena.LOGGER.info("Received TikFinity command: {}", command);
            executor.execute(command);

            byte[] responseBytes = "OK".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        }

        private void handleServer(HttpExchange exchange) throws IOException {
            String playerName = null;
            try {
                String[] playerNames = mcServer.getPlayerList().getPlayerNamesArray();
                if (playerNames.length > 0) {
                    ServerPlayer player = mcServer.getPlayerList().getPlayerByName(playerNames[0]);
                    if (player != null) {
                        playerName = player.getName().getString();
                    }
                }
            } catch (Exception ignored) {
            }

            exchange.getResponseHeaders().add("Content-Type", "application/json");
            String response = String.format("""
                    {
                      "name": "TikFinity Mod",
                      "motd": "string",
                      "version": "26.4.1",
                      "bukkitVersion": "string",
                      "tps": "string",
                      "playerName": %s,
                      "health": {
                        "cpus": 0,
                        "uptime": 0,
                        "totalMemory": 0,
                        "maxMemory": 0,
                        "freeMemory": 0
                      },
                      "bannedIps": [
                        {
                          "target": "string",
                          "source": "string",
                          "reason": "string",
                          "expiration": "2023-08-01T22:55:55.756Z"
                        }
                      ],
                      "bannedPlayers": [
                        {
                          "target": "string",
                          "source": "string",
                          "reason": "string",
                          "expiration": "2023-08-01T22:55:55.756Z"
                        }
                      ],
                      "whitelistedPlayers": [
                        {
                          "uuid": "string",
                          "name": "string"
                        }
                      ],
                      "maxPlayers": 0,
                      "onlinePlayers": %d
                    }""", playerName != null ? "\"" + escapeJson(playerName) + "\"" : "null",
                    mcServer.getPlayerList().getPlayerCount());

            byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(responseBytes);
            }
        }

        private String escapeJson(String value) {
            return value.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }
}
