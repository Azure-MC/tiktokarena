package tiktokarena.azure.mc;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class ArenaManager {
    public static final double MAX_RADIUS = TiktokArena.MAX_RADIUS;

    private static ServerLevel arenaLevel;
    private static Vec3 arenaCenter;

    private static final Map<String, UUID> activeChatMobs = new HashMap<>();
    private static final Map<UUID, String> mobOwners = new HashMap<>();
    private static int tickCounter = 0;

    private static final Map<String, Long> ownerFirstSpawnMs = new HashMap<>();
    private static String currentLeaderOwner = null;
    private static long currentLeaderDurationMs = 0L;

    public static void setCenter(ServerLevel level, Vec3 pos) {
        arenaLevel = level;
        arenaCenter = pos;
    }

    public static boolean hasCenter() {
        return arenaLevel != null && arenaCenter != null;
    }

    public static String spawnForEvent(String tier, String rawUsername) {
        if (!hasCenter()) {
            return "§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fArena invalid. Start '/arena setcenter' first";
        }

        String cleanUser = sanitizeUsername(rawUsername);
        String ownerKey = cleanUser.toLowerCase(Locale.ROOT);
        String normalizedTier = tier.toLowerCase(Locale.ROOT);

        if ("chat".equals(normalizedTier) && isChatBlocked(ownerKey)) {
            return "§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fSkip: " + cleanUser + " mob is active";
        }

        // Spawn 5 kalau gift25 (wither skeleton), sisanya 1
        int count = "gift25".equals(normalizedTier) ? 5 : 1;
        int spawnedCount = 0;

        for (int i = 0; i < count; i++) {
            Mob mob = createMobByTier(normalizedTier, arenaLevel);
            if (mob == null) {
                return "§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fTier not found";
            }

            Vec3 spawnPos = randomPointInArena();
            mob.snapTo(spawnPos.x, spawnPos.y, spawnPos.z, arenaLevel.getRandom().nextFloat() * 360f, 0f);

            applyLoadoutByTier(normalizedTier, mob);
            disableEquipmentDrops(mob);

            mob.setCustomName(Component.literal(cleanUser));
            mob.setCustomNameVisible(true);
            mob.setPersistenceRequired();

            if (arenaLevel.addFreshEntity(mob)) {
                mobOwners.put(mob.getUUID(), ownerKey);
                trackOwnerSpawn(ownerKey, System.currentTimeMillis());
                if ("chat".equals(normalizedTier)) {
                    activeChatMobs.put(ownerKey, mob.getUUID());
                }
                spawnedCount++;
            }
        }

        return spawnedCount == 0
                ? "§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fFailed spawn entity."
                : "§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fSpawned " + spawnedCount + "x " + getMobDisplayName(normalizedTier) + " from " + cleanUser;
    }

    private static String getMobDisplayName(String tier) {
        return switch (tier) {
            case "chat", "gift1", "gift5", "gift10" -> "Zombie";
            case "like" -> "Skeleton";
            case "gift25" -> "Wither Skeleton";
            case "gift50" -> "Warden";
            default -> tier;
        };
    }

    private static Mob createMobByTier(String tier, ServerLevel level) {
        return switch (tier) {
            case "chat", "gift1", "gift5", "gift10" -> new Zombie(EntityTypes.ZOMBIE, level);
            case "like" -> new Skeleton(EntityTypes.SKELETON, level);
            case "gift25" -> new WitherSkeleton(EntityTypes.WITHER_SKELETON, level);
            case "gift50" -> new Warden(EntityTypes.WARDEN, level);
            default -> null;
        };
    }

    private static void applyLoadoutByTier(String tier, Mob mob) {
        switch (tier) {
            case "like" -> mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            case "gift1" -> equipArmor(mob, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
            case "gift5" -> equipArmor(mob, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);
            case "gift10" -> equipArmor(mob, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
            case "gift25" -> mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
            default -> { }
        }
    }

    private static void equipArmor(Mob mob, Item head, Item chest, Item legs, Item feet) {
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(head));
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        mob.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        mob.setItemSlot(EquipmentSlot.FEET, new ItemStack(feet));
    }

    private static void disableEquipmentDrops(Mob mob) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0F);
        }
    }

    private static boolean isChatBlocked(String ownerKey) {
        cleanupDeadEntries();
        UUID existingId = activeChatMobs.get(ownerKey);
        if (existingId == null) return false;

        Entity existing = arenaLevel.getEntity(existingId);
        if (existing != null && existing.isAlive()) return true;

        activeChatMobs.remove(ownerKey);
        return false;
    }

    protected static List<Mob> getAliveArenaMobs() {
        AABB box = new AABB(
                arenaCenter.x - MAX_RADIUS - 4, arenaCenter.y - 6, arenaCenter.z - MAX_RADIUS - 4,
                arenaCenter.x + MAX_RADIUS + 4, arenaCenter.y + 8, arenaCenter.z + MAX_RADIUS + 4
        );
        return arenaLevel.getEntitiesOfClass(Mob.class, box, e -> e.isAlive() && mobOwners.containsKey(e.getUUID()));
    }

    protected static void cleanupDeadEntries() {
        if (arenaLevel == null) return;

        mobOwners.entrySet().removeIf(entry -> {
            Entity e = arenaLevel.getEntity(entry.getKey());
            return e == null || !e.isAlive();
        });

        activeChatMobs.entrySet().removeIf(entry -> {
            Entity e = arenaLevel.getEntity(entry.getValue());
            return e == null || !e.isAlive();
        });
    }

    public static int clearArenaMobs() {
        if (!hasCenter()) return 0;
        int count = 0;
        for (Mob mob : getAliveArenaMobs()) {
            mob.discard();
            count++;
        }
        mobOwners.clear();
        activeChatMobs.clear();
        ownerFirstSpawnMs.clear();
        currentLeaderOwner = null;
        currentLeaderDurationMs = 0L;
        return count;
    }

    // Random spawn mob
    private static Vec3 randomPointInArena() {
        double angle = arenaLevel.getRandom().nextDouble() * Math.PI * 2.0;
        double radius = Math.sqrt(arenaLevel.getRandom().nextDouble()) * MAX_RADIUS;
        double x = arenaCenter.x + Math.cos(angle) * radius;
        double z = arenaCenter.z + Math.sin(angle) * radius;

        BlockPos candidate = BlockPos.containing(x, arenaCenter.y, z);
        while (!arenaLevel.getBlockState(candidate).isAir() && candidate.getY() < arenaCenter.y + 5) {
            candidate = candidate.above();
        }
        return new Vec3(x, candidate.getY(), z);
    }

    private static String sanitizeUsername(String raw) {
        String cleaned = raw.replaceAll("[^a-zA-Z0-9._-]", "");
        if (cleaned.isEmpty()) cleaned = "Viewer";
        return cleaned.length() > 20 ? cleaned.substring(0, 20) : cleaned;
    }

    public static void onServerTick(MinecraftServer server) {
        if (!hasCenter()) return;

        tickCounter++;
        if (tickCounter % 15 != 0) return;
        updateSurvivalAndActionBar(server);

        cleanupDeadEntries();
        List<Mob> arenaMobs = getAliveArenaMobs();
        if (arenaMobs.size() < 2) return;

        for (Mob self : arenaMobs) {
            String myOwner = mobOwners.get(self.getUUID());
            if (myOwner == null) continue;

            LivingEntity currentTarget = self.getTarget();
            if (currentTarget != null && currentTarget.isAlive()) {
                String targetOwner = mobOwners.get(currentTarget.getUUID());
                if (targetOwner != null && !targetOwner.equals(myOwner)) {
                    continue;
                }
            }

            Mob nearestEnemy = findNearestEnemy(self, myOwner, arenaMobs);
            if (nearestEnemy != null) {
                self.setTarget(nearestEnemy);
                if (self instanceof Warden warden) {
                    warden.increaseAngerAt(nearestEnemy, 150, true);
                }
            }
        }
    }

    // Get nearest enemy for PvP
    private static Mob findNearestEnemy(Mob self, String myOwner, List<Mob> candidates) {
        Mob best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (Mob other : candidates) {
            if (other == self || !other.isAlive()) continue;
            String otherOwner = mobOwners.get(other.getUUID());
            if (otherOwner == null || otherOwner.equals(myOwner)) continue;

            double distSq = self.distanceToSqr(other);
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = other;
            }
        }
        return best;
    }

    // Auto run gamerule doMobLoot false & doMobSpawning false
    public static void applyArenaGamerules(ServerLevel level, CommandSourceStack source) {
        MinecraftServer server = level.getServer();
        if (server == null) return;

        CommandSourceStack runner = server.createCommandSourceStack()
                .withLevel(level)
                .withPosition(Vec3.atCenterOf(level.getRespawnData().pos()));

        server.getCommands().performPrefixedCommand(runner, "gamerule mob_drop false");
        server.getCommands().performPrefixedCommand(runner, "gamerule spawn_mobs false");

        source.sendSuccess(() -> Component.literal(
                "§7§l[§f§lTik§c§lTok §b§lArena§7§l] §r§fGamerule active!"
        ), false);
    }

    // Count longest survivor
    private static void trackOwnerSpawn(String ownerKey, long nowMs) {
        ownerFirstSpawnMs.putIfAbsent(ownerKey, nowMs);
    }

    private static void updateSurvivalAndActionBar(MinecraftServer server) {
        long nowMs = System.currentTimeMillis();

        Map<String, Integer> aliveCountByOwner = new HashMap<>();
        for (Mob mob : getAliveArenaMobs()) {
            String owner = mobOwners.get(mob.getUUID());
            if (owner != null) {
                aliveCountByOwner.merge(owner, 1, Integer::sum);
            }
        }

        ownerFirstSpawnMs.keySet().removeIf(owner -> !aliveCountByOwner.containsKey(owner));

        String bestOwner = null;
        long bestDuration = -1L;

        for (Map.Entry<String, Long> entry : ownerFirstSpawnMs.entrySet()) {
            long duration = Math.max(0L, nowMs - entry.getValue());
            if (duration > bestDuration) {
                bestDuration = duration;
                bestOwner = entry.getKey();
            }
        }

        currentLeaderOwner = bestOwner;
        currentLeaderDurationMs = Math.max(0L, bestDuration);

        Component barText = (bestOwner == null)
                ? Component.literal("§f§lWaiting survivor...")
                : Component.literal("§f§lLongest Survivor: §b§l" + bestOwner + " §7§l(§a§l" + formatDuration(currentLeaderDurationMs) + "§7§l)");

        for (var player : server.getPlayerList().getPlayers()) {
            player.sendOverlayMessage(barText);
        }
    }

    private static String formatDuration(long ms) {
        long totalSec = ms / 1000L;
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        return min > 0 ? (min + "m " + sec + "s") : (sec + "s");
    }
}