package tiktokarena.azure.mc;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;

public class ArenaCommands {
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("arena")
                    .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                    .then(Commands.literal("setcenter")
                        .executes(ctx -> {
                            var src = ctx.getSource();
                            var level = src.getLevel();
                            ArenaManager.setCenter(level, src.getPosition());
                            ArenaManager.applyArenaGamerules(level, src);
                            src.sendSuccess(() -> Component.literal("Arena center di-set (radius max 12 blok)."), true);
                            return 1;
                        }))
                    .then(Commands.literal("clear")
                            .executes(ctx -> {
                                var src = ctx.getSource();
                                int removed = ArenaManager.clearArenaMobs();
                                src.sendSuccess(() -> Component.literal("Menghapus " + removed + " mob arena."), true);
                                return 1;
                            }))
                    .then(Commands.literal("spawn")
                            .then(Commands.argument("tier", StringArgumentType.word())
                                    .then(Commands.argument("username", StringArgumentType.greedyString())
                                            .executes(ctx -> {
                                                String tier = StringArgumentType.getString(ctx, "tier");
                                                String user = StringArgumentType.getString(ctx, "username");
                                                String result = ArenaManager.spawnForEvent(tier, user);
                                                ctx.getSource().sendSuccess(() -> Component.literal(result), false);
                                                return 1;
                                            })))));
        });
    }
}