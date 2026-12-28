package tiktokarena.azure.mc;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

public class TikfinityCommandExecutor {
    private final MinecraftServer server;

    public TikfinityCommandExecutor(MinecraftServer server) {
        this.server = server;
    }

    public void execute(String command) {
        if (command == null || command.trim().isEmpty()) {
            return;
        }

        server.execute(() -> {
            CommandSourceStack source = resolveCommandSource();
            Commands commandsManager = server.getCommands();

            String[] commands = Arrays.stream(command.split("\n"))
                    .map(String::trim)
                    .filter(cmd -> !cmd.isEmpty())
                    .map(cmd -> cmd.startsWith("/") ? cmd : "/" + cmd)
                    .toArray(String[]::new);

            for (String cmd : commands) {
                commandsManager.performPrefixedCommand(source, cmd);
            }
        });
    }

    private CommandSourceStack resolveCommandSource() {
        String[] playerNames = server.getPlayerList().getPlayerNamesArray();
        if (playerNames.length > 0) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(playerNames[0]);
            if (player != null) {
                return player.createCommandSourceStack();
            }
        }
        return server.createCommandSourceStack();
    }
}
