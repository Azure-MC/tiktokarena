package tiktokarena.azure.mc;

import net.minecraft.commands.arguments.StringArgument;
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
                            src.sendSuccess(() -> Component.literal("§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fArena center created (radius 12 block)."), true);
                            return 1;
                        }))
                    .then(Commands.literal("clear")
                            .executes(ctx -> {
                                var src = ctx.getSource();
                                int removed = ArenaManager.clearArenaMobs();
                                src.sendSuccess(() -> Component.literal("§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fRemoved " + removed + " mob arena."), true);
                                return 1;
                            }))
                    .then(Commands.literal("spawn")
                            .then(Commands.argument("tier", StringArgument.word())
                                    .then(Commands.argument("username", StringArgument.greedyString())
                                            .executes(ctx -> {
                                                String tier = StringArgument.getString(ctx, "tier");
                                                String user = StringArgument.getString(ctx, "username");
                                                String result = ArenaManager.spawnForEvent(tier, user);
                                                ctx.getSource().sendSuccess(() -> Component.literal(result), false);
                                                return 1;
                                            })))));
        });
    }
}