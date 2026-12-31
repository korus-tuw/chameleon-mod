package upgradecheck;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Checks what an update from Chameleon 1.1.0 to Reptiles and Dinosaurs 2.0.0 does to a world. The same jar runs
 * twice in the real game (tools\run-upgrade-check.ps1): next to the old mod it fills a world
 * ({@code -Dreptiles-and-dinosaurs.upgrade=prepare}), next to the new one it opens that world again
 * ({@code -Dreptiles-and-dinosaurs.upgrade=verify}) and checks that everything is still there. It only uses the
 * game's own API, so it does not depend on either version of the mod.
 */
public final class UpgradeCheck {
    private static final Logger LOGGER = LoggerFactory.getLogger("reptiles_upgrade_check");
    private static final long MAX_MILLIS = 5 * 60 * 1000L;
    private static final String WORLD = "reptiles-upgrade";
    private static final int GROUND_Y = 201;
    private static final int SETTLE_TICKS = 60;

    private static final net.minecraft.resources.Identifier CHAMELEON = id("chameleon");
    private static final net.minecraft.resources.Identifier LIZARD = id("lizard");
    private static final net.minecraft.resources.Identifier CHAMELEON_EGG = id("chameleon_spawn_egg");
    private static final net.minecraft.resources.Identifier LIZARD_EGG = id("lizard_spawn_egg");
    private static final BlockPos CHEST = new BlockPos(7, GROUND_Y, 1);
    private static final Vec3 EGG_SPOT = new Vec3(7.5, GROUND_Y, 7.5);
    /** The platform with the summoned animals; the animals that appear by themselves in the world around are not counted. */
    private static final AABB PLATFORM = new AABB(-4, GROUND_Y - 3, -4, 14, GROUND_Y + 5, 14);

    private static String mode = "";
    private static int ticks;
    private static int levelTicks;
    private static int finishTicks;
    private static long startMillis;
    private static boolean requested;
    private static boolean jobSent;
    private static volatile String result;

    private UpgradeCheck() {
    }

    private static net.minecraft.resources.Identifier id(String path) {
        return net.minecraft.resources.Identifier.fromNamespaceAndPath("chameleon", path);
    }

    public static void init() {
        String property = System.getProperty("reptiles-and-dinosaurs.upgrade");
        if (property == null) {
            return;
        }
        mode = property;
        if (!mode.equals("prepare") && !mode.equals("verify")) {
            throw new IllegalArgumentException("reptiles-and-dinosaurs.upgrade must be prepare or verify, not " + mode);
        }
        LOGGER.info("[upgrade] mode {}", mode);
        ClientTickEvents.END_CLIENT_TICK.register(UpgradeCheck::tick);
    }

    private static void tick(Minecraft mc) {
        try {
            ticks++;
            if (startMillis == 0) {
                startMillis = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - startMillis > MAX_MILLIS) {
                throw new IllegalStateException("TIMEOUT");
            }
            if (mc.screen instanceof AccessibilityOnboardingScreen) {
                mc.setScreen(null);
                return;
            }
            if (mc.level == null || mc.player == null) {
                levelTicks = 0;
                jobSent = false;
                if (!requested && ticks > 20 && mc.getSingleplayerServer() == null && (mc.screen == null || mc.screen instanceof TitleScreen)) {
                    requested = true;
                    if (mode.equals("prepare")) {
                        LOGGER.info("[upgrade] creating the world {}", WORLD);
                        mc.createWorldOpenFlows().createFreshLevel(
                                WORLD,
                                new LevelSettings(WORLD, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                                new WorldOptions(20270101L, false, false),
                                WorldPresets::createNormalWorldDimensions,
                                null
                        );
                    } else {
                        LOGGER.info("[upgrade] opening the world {}", WORLD);
                        mc.createWorldOpenFlows().openWorld(WORLD, () -> { });
                    }
                }
                return;
            }
            if (result != null) {
                // the world lives some ticks more with what was made in it before it is saved: the camouflage timer
                // of the old chameleon must have started counting
                if (++finishTicks >= 20) {
                    finish(mc);
                }
                return;
            }
            if (++levelTicks == SETTLE_TICKS && !jobSent) {
                jobSent = true;
                MinecraftServer server = mc.getSingleplayerServer();
                server.execute(() -> {
                    try {
                        result = mode.equals("prepare") ? prepare(server) : verify(server);
                    } catch (Throwable t) {
                        result = "FAILED: " + t;
                        LOGGER.error("[upgrade] FAILED: {}", t.toString(), t);
                    }
                });
            }
        } catch (Throwable t) {
            LOGGER.error("[upgrade] FAILED: {}", t.toString(), t);
            mc.stop();
        }
    }

    private static void finish(Minecraft mc) {
        // the world is saved when the game closes
        LOGGER.info("[upgrade] {}", result);
        mc.stop();
    }

    /** Fills the world the way a player of Chameleon 1.1.0 would: summoned animals, eggs in a chest and in the hotbar. */
    private static String prepare(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        // nothing else may appear by itself: the world is filled only by hand
        command(server, "gamerule doMobSpawning false");
        command(server, "gamerule doDaylightCycle false");
        command(server, "gamerule doWeatherCycle false");
        command(server, "time set day");
        for (BlockPos pos : BlockPos.betweenClosed(0, GROUND_Y - 1, 0, 9, GROUND_Y - 1, 9)) {
            level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        }
        for (BlockPos pos : BlockPos.betweenClosed(0, GROUND_Y, 0, 9, GROUND_Y + 5, 9)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        player.teleportTo(4.5, GROUND_Y, 7.5);
        // the commands of the old documentation, with the data the animals can carry
        command(server, "summon chameleon:chameleon 1.5 201 1.5 {CamouflageTicks:1000}");
        command(server, "summon chameleon:chameleon 2.5 201 1.5");
        command(server, "summon chameleon:chameleon 3.5 201 1.5 {Age:-24000}");
        command(server, "summon chameleon:lizard 4.5 201 1.5 {variant:1}");
        command(server, "summon chameleon:lizard 5.5 201 1.5 {variant:2}");
        command(server, "summon chameleon:lizard 6.5 201 1.5 {variant:3}");
        // eggs in a chest and in the hotbar
        level.setBlock(CHEST, Blocks.CHEST.defaultBlockState(), 3);
        Container chest = chest(level);
        chest.setItem(0, new ItemStack(item(CHAMELEON_EGG), 3));
        chest.setItem(1, new ItemStack(item(LIZARD_EGG), 2));
        player.getInventory().setItem(0, new ItemStack(item(CHAMELEON_EGG)));
        player.getInventory().setItem(1, new ItemStack(item(LIZARD_EGG)));
        int chameleons = animals(level, CHAMELEON).size();
        int lizards = animals(level, LIZARD).size();
        check(chameleons == 3 && lizards == 3, "expected 3 chameleons and 3 lizards, found " + chameleons + " and " + lizards);
        return "prepared the world " + WORLD + " with Chameleon 1.1.0: 3 chameleons (one camouflaged, one a baby), 3 lizards in their colours, "
                + "3 chameleon eggs and 2 lizard eggs in a chest, one of each in the hotbar";
    }

    /** Opens the world with the new mod: every id, animal and egg must still be there and work. */
    private static String verify(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        // the registry falls back to the pig for unknown ids, so the key of what the id gives is compared
        EntityType<?> chameleonType = BuiltInRegistries.ENTITY_TYPE.getValue(CHAMELEON);
        EntityType<?> lizardType = BuiltInRegistries.ENTITY_TYPE.getValue(LIZARD);
        check(EntityType.getKey(chameleonType).equals(CHAMELEON), "the animal chameleon:chameleon is not registered any more");
        check(EntityType.getKey(lizardType).equals(LIZARD), "the animal chameleon:lizard is not registered any more");
        check(BuiltInRegistries.ITEM.getKey(item(CHAMELEON_EGG)).equals(CHAMELEON_EGG), "the item chameleon:chameleon_spawn_egg is not registered any more");
        check(BuiltInRegistries.ITEM.getKey(item(LIZARD_EGG)).equals(LIZARD_EGG), "the item chameleon:lizard_spawn_egg is not registered any more");
        check(item(CHAMELEON_EGG) instanceof SpawnEggItem egg && SpawnEggItem.getType(new ItemStack(egg)) == chameleonType, "the chameleon egg does not summon the chameleon");
        check(item(LIZARD_EGG) instanceof SpawnEggItem egg && SpawnEggItem.getType(new ItemStack(egg)) == lizardType, "the lizard egg does not summon the lizard");
        // the animals, read through their saved data because this check knows no class of the mod
        List<Entity> chameleons = animals(level, CHAMELEON);
        List<Entity> lizards = animals(level, LIZARD);
        check(chameleons.size() == 3 && lizards.size() == 3, "expected 3 chameleons and 3 lizards, found " + chameleons.size() + " and " + lizards.size());
        int camouflaged = 0;
        int babies = 0;
        List<Integer> timers = new ArrayList<>();
        for (Entity chameleon : chameleons) {
            CompoundTag tag = save(chameleon);
            int timer = tag.getIntOr("CamouflageTicks", 0);
            timers.add(timer);
            if (timer > 0) {
                camouflaged++;
            }
            if (tag.getIntOr("Age", 0) < 0) {
                babies++;
            }
        }
        check(camouflaged == 1 && babies == 1, "the chameleons lost their data: camouflage timers " + timers + ", babies " + babies);
        check(timers.stream().anyMatch(timer -> timer > 0 && timer < 1000), "the camouflage timer of the old chameleon does not count any more: " + timers);
        Set<Integer> colours = new TreeSet<>();
        for (Entity lizard : lizards) {
            colours.add(save(lizard).getIntOr("variant", -1));
        }
        check(colours.equals(Set.of(1, 2, 3)), "the lizards lost their colours: " + colours);
        // the eggs in the chest and in the hotbar
        Container chest = chest(level);
        int chestChameleonEggs = 0;
        int chestLizardEggs = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            ItemStack stack = chest.getItem(slot);
            if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(CHAMELEON_EGG)) {
                chestChameleonEggs += stack.getCount();
            } else if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(LIZARD_EGG)) {
                chestLizardEggs += stack.getCount();
            }
        }
        check(chestChameleonEggs == 3 && chestLizardEggs == 2, "the chest holds " + chestChameleonEggs + " chameleon eggs and " + chestLizardEggs + " lizard eggs");
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        check(BuiltInRegistries.ITEM.getKey(player.getInventory().getItem(0).getItem()).equals(CHAMELEON_EGG)
                && BuiltInRegistries.ITEM.getKey(player.getInventory().getItem(1).getItem()).equals(LIZARD_EGG), "the eggs in the hotbar are gone");
        // an egg that was stored by the old version still summons its animal: the chameleon with an id that is new
        // (the three summoned chameleons walk around and may stand at the spot of the egg by chance)
        ItemStack egg = chest.getItem(0).copyWithCount(1);
        BlockHitResult hit = new BlockHitResult(EGG_SPOT, Direction.UP, BlockPos.containing(EGG_SPOT).below(), false);
        Set<Integer> before = new TreeSet<>();
        for (Entity entity : level.getAllEntities()) {
            if (EntityType.getKey(entity.getType()).equals(CHAMELEON)) {
                before.add(entity.getId());
            }
        }
        InteractionResult used = egg.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, egg, hit));
        int summoned = 0;
        for (Entity entity : level.getAllEntities()) {
            if (EntityType.getKey(entity.getType()).equals(CHAMELEON) && !before.contains(entity.getId())) {
                summoned++;
            }
        }
        check(summoned == 1, "the old egg summoned " + summoned + " chameleons on the ground (" + used + ")");
        return "PASSED: the world made with Chameleon 1.1.0 still has its 3 chameleons (one still camouflaged and counting, one a baby) and its 3 lizards "
                + "in their colours, the 3 chameleon eggs and 2 lizard eggs in the chest and the two in the hotbar are the same items, and an egg from the chest "
                + "still summons a chameleon";
    }

    // ---------- helpers ----------

    private static Item item(net.minecraft.resources.Identifier identifier) {
        return BuiltInRegistries.ITEM.getValue(identifier);
    }

    /** The animals with this id that exist on the platform. */
    private static List<Entity> animals(ServerLevel level, net.minecraft.resources.Identifier identifier) {
        List<Entity> result = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (PLATFORM.contains(entity.position()) && EntityType.getKey(entity.getType()).equals(identifier)) {
                result.add(entity);
            }
        }
        return result;
    }

    private static Container chest(ServerLevel level) {
        BlockEntity entity = level.getBlockEntity(CHEST, BlockEntityType.CHEST).orElse(null);
        check(entity instanceof Container, "the chest is not there");
        return (Container) entity;
    }

    /** The entity as the world saves it. */
    private static CompoundTag save(Entity entity) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.level().registryAccess());
        check(entity.save(output), "the entity could not be saved");
        return output.buildResult();
    }

    private static void command(MinecraftServer server, String text) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), text);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }
}
