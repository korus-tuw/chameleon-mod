package smoketest;

import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.entity.Chameleon;
import dev.korus.reptilesanddinosaurs.entity.Lizard;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Checks the Chameleon mod inside a running dev client and takes screenshots; only active with
 * {@code -Dreptiles-and-dinosaurs.smoketest=true}. Not part of the mod.
 * <p>
 * A normal creative world with a fixed seed is created (a flat one would not show whether all biomes get the
 * chameleons, because Fabric picks the biomes of the world's biome source). A stone platform is built at height 200
 * so that the scripted part does not depend on the terrain, and the animals are placed there: the spawn rules,
 * the opacity when a player comes close, after an interaction, feeding with the wrong and the right food, the baby,
 * the spawn egg, the camouflage after being hurt and the tongue flicks of the chameleons are checked one after
 * another, then the colours, the climbing and the spawn egg of the lizards. Everything that needs the server
 * runs in jobs on the server thread; their results are read a few ticks later.
 */
public final class SmokeTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("reptiles_smoketest");
    private static final long MAX_MILLIS = 10 * 60 * 1000L;
    private static final String WORLD = "reptiles-smoketest";
    private static final float EPSILON = 0.03F;
    /** The platform lies from -16 to 15 in x and z; the chameleons stand towards negative z. */
    private static final int PLATFORM_Y = 200;
    private static final int GROUND_Y = PLATFORM_Y + 1;
    private static final double SPAWN_X = 0.5;
    private static final double SPAWN_Z = 0.5;
    /** Looking north (towards the chameleons, which stand at negative z). */
    private static final float YAW_NORTH = 180.0F;
    /** Looking south, towards the lizards. */
    private static final float YAW_SOUTH = 0.0F;
    private static final AABB PLATFORM = new AABB(-24, PLATFORM_Y - 2, -24, 24, PLATFORM_Y + 30, 24);
    /** Where the spawn egg is used and counted. */
    private static final Vec3 EGG_TARGET = new Vec3(5.5, GROUND_Y, -4.5);
    /** The lizards live in the south-west of the platform; the climbing wall stands at x = WALL_X. */
    private static final int WALL_X = -10;
    private static final Vec3 LIZARD_EGG_TARGET = new Vec3(-10.5, GROUND_Y, 6.5);
    private static final int[] LIZARD_ROWS = {8, 9};
    /** Steps that run again every tick until they are done; they log only when something happens. */
    private static final Set<Integer> REPEATING_STEPS = Set.of(4, 11, 30, 36, 37);

    private static int ticks;
    private static long startMillis;
    /** The server tick until which the test waits before the next step runs; -1 when it does not wait. */
    private static int waitUntilServerTick = -1;
    private static int step = 0;
    private static int settle = -1;
    private static boolean worldRequested;

    private static volatile String serverResult = "";
    private static volatile Throwable serverError;
    private static int idA;
    private static int idB;
    private static int idC;
    private static int idD;
    private static int idE;
    private static int breedPolls;
    private static int interactionTick;
    private static int beforeEgg;
    private static final int[] lizardIds = new int[12];
    private static int climberId;
    private static long climbStartMillis;
    private static double climbMaxY;
    private static boolean climbShot;
    private static int beforeLizards;
    private static float tongueMax;
    private static boolean tongueShot;
    private static long tongueStartMillis;
    private static float spontaneousMax;
    /** Since when a step waits for a state of the client. */
    private static long clientWaitStartMillis;

    private SmokeTest() {
    }

    public static void init() {
        if (Boolean.getBoolean("reptiles-and-dinosaurs.smoketest")) {
            LOGGER.info("[test] smoke test enabled");
            ClientTickEvents.END_CLIENT_TICK.register(SmokeTest::tick);
        }
    }

    private static void tick(Minecraft mc) {
        try {
            ticks++;
            if (startMillis == 0) {
                startMillis = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - startMillis > MAX_MILLIS) {
                throw new IllegalStateException("TIMEOUT at step " + step);
            }
            if (mc.screen instanceof AccessibilityOnboardingScreen) {
                // first launch of the dev client: nobody is there to press Continue
                mc.setScreen(null);
                return;
            }
            if (mc.level == null || mc.player == null) {
                settle = -1;
                if (!worldRequested && ticks > 20 && mc.getSingleplayerServer() == null && (mc.screen == null || mc.screen instanceof TitleScreen)) {
                    worldRequested = true;
                    LOGGER.info("[test] creating the world");
                    mc.createWorldOpenFlows().createFreshLevel(
                            WORLD,
                            new LevelSettings(WORLD, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                            new WorldOptions(20261228L, false, false),
                            WorldPresets::createNormalWorldDimensions,
                            null
                    );
                }
                return;
            }
            if (settle < 0) {
                // let the world finish loading before anything is sent
                settle = 0;
                pause(mc.getSingleplayerServer(), 40);
            }
            if (serverError != null) {
                throw new IllegalStateException("server job failed at step " + step, serverError);
            }
            if (waitUntilServerTick >= 0) {
                // pauses are counted in server ticks, so that the frame rate of the client does not matter
                if (mc.getSingleplayerServer().getTickCount() < waitUntilServerTick) {
                    return;
                }
                waitUntilServerTick = -1;
            }
            runStep(mc);
        } catch (Throwable t) {
            LOGGER.error("[test] FAILED at step {}: {}", step, t.toString(), t);
            mc.stop();
        }
    }

    private static void runStep(Minecraft mc) {
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        MinecraftServer server = mc.getSingleplayerServer();
        if (!REPEATING_STEPS.contains(step)) {
            LOGGER.info("[test] step {} at {}", step, player.blockPosition());
        }
        switch (step) {
            case 0 -> {
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    command(s, "gamerule doDaylightCycle false");
                    command(s, "gamerule doWeatherCycle false");
                    command(s, "time set day");
                    String biomes = describeSpawns(overworld);
                    buildPlatform(overworld);
                    teleport(s, SPAWN_X, GROUND_Y, SPAWN_Z);
                    serverResult = "world spawn biome " + biomeName(overworld, 0, 0) + "; " + biomes;
                });
                pause(server, 30);
                step = 1;
            }
            case 1 -> {
                LOGGER.info("[test] {}", serverResult);
                look(mc, YAW_NORTH, 14.0F);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    serverResult = probeNaturalSpawning(overworld) + "; " + checkSpawnRules(overworld);
                    removeMobs(overworld);
                    placeScreenshotChameleons(overworld);
                });
                pause(server, 20);
                step = 2;
            }
            case 2 -> {
                LOGGER.info("[test] {}", serverResult);
                Chameleon a = twin(level, idA);
                Chameleon b = twin(level, idB);
                check(a != null && b != null, "the client did not receive the two chameleons");
                check(near(a.getCamouflageAlpha(1.0F), 1.0F) && near(b.getCamouflageAlpha(1.0F), 1.0F),
                        "from 8 blocks away both must be opaque, but A is " + a.getCamouflageAlpha(1.0F) + " and B is " + b.getCamouflageAlpha(1.0F));
                screenshot(mc, "chameleon_01_opaque.png");
                onServer(server, s -> {
                    check(!server(s, idA).isCamouflaged() && !server(s, idB).isCamouflaged(), "the server thinks a chameleon 8 blocks away is camouflaged");
                    serverResult = checkDarkSpawnRule(s.overworld());
                });
                pause(server, 5);
                step = 3;
            }
            case 3 -> {
                LOGGER.info("[test] {}", serverResult);
                // 3.5 blocks from A (camouflaged), 4.6 blocks from B (too far)
                teleport(mc, server, -1.5, GROUND_Y, -5.0, YAW_NORTH, 18.0F);
                clientWaitStartMillis = System.currentTimeMillis();
                pause(server, 5);
                step = 4;
            }
            case 4 -> {
                // waits until the client has faded A to transparent; right after a teleport the client may lag behind
                Chameleon a = twin(level, idA);
                check(System.currentTimeMillis() - clientWaitStartMillis < 15_000L,
                        "A did not turn transparent on the client within 15 seconds, alpha " + (a == null ? "?" : a.getCamouflageAlpha(1.0F)));
                if (a == null || a.getCamouflageAlpha(1.0F) > Chameleon.CAMOUFLAGE_ALPHA + 0.005F) {
                    return;
                }
                step = 5;
            }
            case 5 -> {
                Chameleon a = twin(level, idA);
                Chameleon b = twin(level, idB);
                LOGGER.info("[test] 3.5 blocks from A: A alpha {}, B alpha {}", a.getCamouflageAlpha(1.0F), b.getCamouflageAlpha(1.0F));
                check(near(a.getCamouflageAlpha(1.0F), Chameleon.CAMOUFLAGE_ALPHA), "A must be transparent at 3.5 blocks, alpha is " + a.getCamouflageAlpha(1.0F));
                check(near(b.getCamouflageAlpha(1.0F), 1.0F), "B must stay opaque at 4.6 blocks, alpha is " + b.getCamouflageAlpha(1.0F));
                screenshot(mc, "chameleon_02_near_transparent.png");
                onServer(server, s -> {
                    check(server(s, idA).isCamouflaged(), "server: A is not camouflaged at 3.5 blocks");
                    check(!server(s, idB).isCamouflaged(), "server: B is camouflaged at 4.6 blocks");
                    serverResult = "ok";
                });
                pause(server, 5);
                step = 6;
            }
            case 6 -> {
                LOGGER.info("[test] {}", serverResult);
                // right click with an empty hand
                select(mc, 3);
                Chameleon a = twin(level, idA);
                LOGGER.info("[test] right click on A with an empty hand: {}", mc.gameMode.interact(player, a, new EntityHitResult(a), InteractionHand.MAIN_HAND));
                interactionTick = ticks;
                pause(server, 10);
                step = 7;
            }
            case 7 -> {
                onServer(server, s -> {
                    check(server(s, idA).isCamouflaged(), "server: A is not camouflaged after the interaction");
                    serverResult = "ok";
                });
                teleport(mc, server, SPAWN_X, GROUND_Y, SPAWN_Z, YAW_NORTH, 14.0F);
                step = 8;
            }
            case 8 -> {
                LOGGER.info("[test] {}", serverResult);
                pause(server, 15);
                step = 9;
            }
            case 9 -> {
                Chameleon a = twin(level, idA);
                LOGGER.info("[test] 8 blocks away, {} ticks after the interaction: A alpha {}", ticks - interactionTick, a.getCamouflageAlpha(1.0F));
                check(near(a.getCamouflageAlpha(1.0F), Chameleon.CAMOUFLAGE_ALPHA),
                        "A must stay transparent for a while after the interaction, alpha is " + a.getCamouflageAlpha(1.0F));
                screenshot(mc, "chameleon_03_after_interaction.png");
                clientWaitStartMillis = System.currentTimeMillis();
                pause(server, 100);
                step = 10;
            }
            case 10 -> {
                onServer(server, s -> {
                    check(!server(s, idA).isCamouflaged(), "server: A is still camouflaged more than 5 seconds after the interaction");
                    serverResult = "ok";
                });
                pause(server, 30);
                step = 11;
            }
            case 11 -> {
                // waits until the client has faded A back to opaque
                Chameleon a = twin(level, idA);
                check(System.currentTimeMillis() - clientWaitStartMillis < 20_000L,
                        "A did not turn opaque again on the client within 15 seconds after the interaction wore off, alpha " + (a == null ? "?" : a.getCamouflageAlpha(1.0F)));
                if (a == null || a.getCamouflageAlpha(1.0F) < 0.995F) {
                    return;
                }
                LOGGER.info("[test] {}", serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    idC = spawn(overworld, 5.0, GROUND_Y, -6.0, 0.0F, false).getId();
                    idD = spawn(overworld, 6.0, GROUND_Y, -6.0, 0.0F, false).getId();
                    teleport(s, 5.5, GROUND_Y, -3.5);
                    serverResult = "ok";
                });
                look(mc, YAW_NORTH, 12.0F);
                pause(server, 15);
                step = 12;
            }
            case 12 -> {
                give(mc, 0, new ItemStack(Items.COD));
                give(mc, 1, new ItemStack(Items.APPLE, 2));
                give(mc, 2, new ItemStack(ReptilesAndDinosaursMod.CHAMELEON_SPAWN_EGG));
                select(mc, 0);
                pause(server, 10);
                step = 13;
            }
            case 13 -> {
                Chameleon c = twin(level, idC);
                LOGGER.info("[test] right click on C with a raw cod: {}", mc.gameMode.interact(player, c, new EntityHitResult(c), InteractionHand.MAIN_HAND));
                pause(server, 10);
                step = 14;
            }
            case 14 -> {
                onServer(server, s -> {
                    check(!server(s, idC).isInLove(), "a raw cod put the chameleon in love, only apples may");
                    serverResult = "ok";
                });
                pause(server, 5);
                step = 15;
            }
            case 15 -> {
                LOGGER.info("[test] {}", serverResult);
                select(mc, 1);
                Chameleon c = twin(level, idC);
                Chameleon d = twin(level, idD);
                LOGGER.info("[test] right click on C with an apple: {}", mc.gameMode.interact(player, c, new EntityHitResult(c), InteractionHand.MAIN_HAND));
                LOGGER.info("[test] right click on D with an apple: {}", mc.gameMode.interact(player, d, new EntityHitResult(d), InteractionHand.MAIN_HAND));
                // the apple stays in the hand: like cats, chameleons in love are not distracted by it
                pause(server, 12);
                step = 16;
            }
            case 16 -> {
                screenshot(mc, "chameleon_04_in_love.png");
                onServer(server, s -> {
                    check(server(s, idC).isInLove() && server(s, idD).isInLove(), "the two chameleons are not in love after the apples");
                    serverResult = "ok";
                });
                breedPolls = 0;
                pause(server, 5);
                step = 17;
            }
            case 17 -> {
                onServer(server, s -> {
                    serverResult = "";
                    for (Chameleon chameleon : chameleons(s.overworld())) {
                        // chameleons that the world generation spawned elsewhere may be babies too
                        if (chameleon.isBaby() && PLATFORM.inflate(64).contains(chameleon.position())) {
                            serverResult = "id " + chameleon.getId() + " at " + chameleon.blockPosition();
                        }
                    }
                    if (serverResult.isEmpty() && breedPolls % 4 == 3) {
                        LOGGER.info("[test] parents: {} || {}", describe(server(s, idC)), describe(server(s, idD)));
                    }
                });
                pause(server, 20);
                step = 18;
            }
            case 18 -> {
                if (serverResult.isEmpty()) {
                    check(++breedPolls < 30, "no baby 30 seconds after both parents were in love");
                    pause(server, 20);
                    LOGGER.info("[test] waiting for the baby, poll {}", breedPolls);
                    step = 17;
                    return;
                }
                LOGGER.info("[test] baby born ({}) after {} polls", serverResult, breedPolls);
                onServer(server, s -> {
                    Chameleon c = server(s, idC);
                    Chameleon d = server(s, idD);
                    check(c.getAge() > 0 && d.getAge() > 0, "the parents have no breeding cooldown, ages " + c.getAge() + " and " + d.getAge());
                    check(!c.isInLove() && !d.isInLove(), "the parents are still in love after the baby was born");
                    serverResult = "parents' cooldown " + c.getAge() + " ticks, like cats";
                });
                pause(server, 5);
                step = 19;
            }
            case 19 -> {
                LOGGER.info("[test] {}", serverResult);
                // 4.5 blocks from the parents: they are opaque again on the family photo
                teleport(mc, server, 5.5, GROUND_Y, -1.5, YAW_NORTH, 16.0F);
                step = 20;
            }
            case 20 -> {
                onServer(server, s -> beforeEgg = chameleonsNear(s.overworld(), EGG_TARGET));
                pause(server, 40);
                step = 21;
            }
            case 21 -> {
                screenshot(mc, "chameleon_05_family.png");
                select(mc, 2);
                // the spawn egg is used on the ground 3 blocks in front of the player
                BlockPos target = new BlockPos(5, PLATFORM_Y, -4);
                BlockHitResult hit = new BlockHitResult(new Vec3(5.5, GROUND_Y, -4.0), Direction.UP, target, false);
                LOGGER.info("[test] spawn egg on the ground: {}", mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit));
                pause(server, 15);
                step = 22;
            }
            case 22 -> {
                onServer(server, s -> {
                    int after = chameleonsNear(s.overworld(), EGG_TARGET);
                    check(after == beforeEgg + 1, "the spawn egg did not add exactly one chameleon: " + beforeEgg + " before, " + after + " after");
                    double best = Double.MAX_VALUE;
                    for (Chameleon chameleon : chameleons(s.overworld())) {
                        double distance = chameleon.position().distanceToSqr(EGG_TARGET);
                        if (distance < best) {
                            best = distance;
                            idE = chameleon.getId();
                        }
                    }
                    check(best < 4.0, "no chameleon appeared on the block where the spawn egg was used");
                    serverResult = "one chameleon appeared on the clicked block (" + beforeEgg + " before, " + after + " after)";
                });
                pause(server, 5);
                step = 23;
            }
            case 23 -> {
                LOGGER.info("[test] spawn egg: {}", serverResult);
                screenshot(mc, "chameleon_06_spawn_egg.png");
                teleport(mc, server, SPAWN_X, GROUND_Y, SPAWN_Z, YAW_NORTH, 10.0F);
                step = 24;
            }
            case 24 -> {
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Chameleon e = server(s, idE);
                    double playerDistance = e.position().distanceToSqr(s.getPlayerList().getPlayers().getFirst().position());
                    check(playerDistance > (Chameleon.CAMOUFLAGE_RADIUS + 1.0) * (Chameleon.CAMOUFLAGE_RADIUS + 1.0), "the player is too close for the hurt test: " + playerDistance);
                    check(e.hurtServer(overworld, overworld.damageSources().generic(), 1.0F), "the chameleon could not be hurt");
                    serverResult = "ok";
                });
                pause(server, 5);
                step = 25;
            }
            case 25 -> {
                onServer(server, s -> {
                    check(server(s, idE).isCamouflaged(), "server: the chameleon is not camouflaged after being hurt");
                    serverResult = "ok";
                });
                pause(server, 5);
                step = 26;
            }
            case 26 -> {
                LOGGER.info("[test] hurt without a player nearby: {}", serverResult);
                pause(server, 110);
                step = 27;
            }
            case 27 -> {
                onServer(server, s -> {
                    check(!server(s, idE).isCamouflaged(), "server: the chameleon is still camouflaged more than 5 seconds after being hurt");
                    serverResult = "ok";
                });
                pause(server, 5);
                step = 28;
            }
            // ---------- lizards ----------
            case 28 -> {
                LOGGER.info("[test] {}", serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    buildLizardArea(overworld);
                    // twelve lizards in two rows; which colours they get is random
                    int index = 0;
                    for (int z : LIZARD_ROWS) {
                        for (int i = 0; i < lizardIds.length / LIZARD_ROWS.length; i++) {
                            lizardIds[index++] = spawnLizard(overworld, -13.0 + 1.2 * i, GROUND_Y, z + 0.5, YAW_NORTH, true).getId();
                        }
                    }
                    teleport(s, -10.0, GROUND_Y, 4.0);
                    serverResult = "ok";
                });
                look(mc, YAW_SOUTH, 18.0F);
                pause(server, 25);
                step = 29;
            }
            case 29 -> {
                Set<Integer> colours = new TreeSet<>();
                for (int id : lizardIds) {
                    Lizard lizard = lizardTwin(level, id);
                    check(lizard != null, "the client did not receive the lizard with id " + id);
                    check(lizard.getVariant() >= 0, "the lizard with id " + id + " has no colour on the client");
                    colours.add(lizard.getVariant());
                }
                check(colours.size() >= 2, "all " + lizardIds.length + " lizards got the same colour " + colours);
                LOGGER.info("[test] lizards: {} of {} colours among {} lizards", colours.size(), Lizard.VARIANTS.size(), lizardIds.length);
                screenshot(mc, "lizard_01_colours.png");
                onServer(server, s -> {
                    // the climbing lizard starts west of the wall and walks east in the next step; without its
                    // strolling goal nothing else moves it
                    Lizard lizard = spawnLizard(s.overworld(), WALL_X - 2.5, GROUND_Y, 12.5, 270.0F, false);
                    removeStrollingGoal(lizard);
                    climberId = lizard.getId();
                    climbStartMillis = System.currentTimeMillis();
                    teleport(s, WALL_X - 3.5, GROUND_Y, 7.5);
                    serverResult = "ok";
                });
                look(mc, -38.0F, 22.0F);
                pause(server, 25);
                step = 30;
            }
            case 30 -> {
                // every tick: the lizard is told to walk east like a goal would do; its height is watched on the client
                onServer(server, s -> {
                    Lizard climber = serverLizard(s, climberId);
                    climber.getNavigation().stop();
                    climber.getMoveControl().setWantedPosition(WALL_X + 2.5, GROUND_Y, 12.5, 1.0);
                });
                Lizard climber = lizardTwin(level, climberId);
                check(climber != null, "the client lost the climbing lizard");
                climbMaxY = Math.max(climbMaxY, climber.getY());
                if (!climbShot && climber.getY() > GROUND_Y + 1.5) {
                    climbShot = true;
                    screenshot(mc, "lizard_02_climbing.png");
                }
                boolean across = climber.getX() > WALL_X + 0.5 && climber.onGround() && Math.abs(climber.getY() - GROUND_Y) < 0.1;
                if (!across) {
                    check(System.currentTimeMillis() - climbStartMillis < 15_000L, "the lizard did not climb over the 3 blocks high wall: " + climber.position()
                            + " after " + (System.currentTimeMillis() - climbStartMillis) + " ms, highest point " + climbMaxY);
                    return;
                }
                check(climbMaxY >= GROUND_Y + 2.9, "the lizard got over the wall without climbing it, highest point " + climbMaxY);
                LOGGER.info("[test] lizards: climbed over the 3 blocks high wall in {} ms, highest point y {}",
                        System.currentTimeMillis() - climbStartMillis, climbMaxY);
                pause(server, 10);
                step = 31;
            }
            case 31 -> {
                teleport(mc, server, -10.5, GROUND_Y, 3.0, YAW_SOUTH, 22.0F);
                step = 32;
            }
            case 32 -> {
                onServer(server, s -> beforeLizards = lizardsNear(s.overworld(), LIZARD_EGG_TARGET));
                give(mc, 2, new ItemStack(ReptilesAndDinosaursMod.LIZARD_SPAWN_EGG));
                select(mc, 2);
                pause(server, 15);
                step = 33;
            }
            case 33 -> {
                // the egg is used on the ground in front of the player
                BlockPos target = new BlockPos(-11, PLATFORM_Y, 6);
                BlockHitResult hit = new BlockHitResult(LIZARD_EGG_TARGET, Direction.UP, target, false);
                LOGGER.info("[test] lizard spawn egg on the ground: {}", mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit));
                pause(server, 15);
                step = 34;
            }
            case 34 -> {
                onServer(server, s -> {
                    int after = lizardsNear(s.overworld(), LIZARD_EGG_TARGET);
                    check(after == beforeLizards + 1, "the lizard spawn egg did not add exactly one lizard: " + beforeLizards + " before, " + after + " after");
                    Lizard nearest = null;
                    double best = Double.MAX_VALUE;
                    for (Lizard lizard : lizards(s.overworld())) {
                        double distance = lizard.position().distanceToSqr(LIZARD_EGG_TARGET);
                        if (distance < best) {
                            best = distance;
                            nearest = lizard;
                        }
                    }
                    check(best < 4.0 && nearest.getVariant() >= 0, "no lizard with a colour appeared where the spawn egg was used");
                    serverResult = "one " + Lizard.VARIANTS.get(nearest.getVariant()) + " lizard appeared on the clicked block (" + beforeLizards + " before, " + after + " after)";
                });
                pause(server, 5);
                step = 35;
            }
            // ---------- the tongue of the chameleons ----------
            case 35 -> {
                LOGGER.info("[test] lizard spawn egg: {}", serverResult);
                screenshot(mc, "lizard_03_spawn_egg.png");
                // 5.5 blocks from A, which faces west: the tongue is seen from the side, and A stays opaque
                teleport(mc, server, -1.5, GROUND_Y, -3.0, YAW_NORTH, 25.0F);
                step = 36;
            }
            case 36 -> {
                Chameleon a = twin(level, idA);
                if (tongueStartMillis == 0) {
                    // the flick is started by hand here, so that it is caught for the screenshot
                    onServer(server, s -> {
                        server(s, idA).startTongueFlick();
                        serverResult = "ok";
                    });
                    tongueStartMillis = System.currentTimeMillis();
                    tongueMax = 0.0F;
                    return;
                }
                float extension = a.getTongueExtension(1.0F);
                tongueMax = Math.max(tongueMax, extension);
                if (!tongueShot && extension >= 0.97F) {
                    tongueShot = true;
                    screenshot(mc, "chameleon_07_tongue.png");
                }
                long elapsed = System.currentTimeMillis() - tongueStartMillis;
                if (elapsed < 1500) {
                    return;
                }
                check(tongueMax >= 0.97F, "the tongue did not come fully out after the flick was started, furthest " + tongueMax);
                check(extension < 0.05F, "the tongue is still out one and a half seconds after the flick: " + extension);
                LOGGER.info("[test] tongue: fully out during the started flick, in again one and a half seconds later (furthest {})", tongueMax);
                // now a flick that the chameleon starts by itself within its longest pause
                tongueStartMillis = System.currentTimeMillis();
                spontaneousMax = 0.0F;
                step = 37;
            }
            case 37 -> {
                Chameleon a = twin(level, idA);
                spontaneousMax = Math.max(spontaneousMax, a.getTongueExtension(1.0F));
                long elapsed = System.currentTimeMillis() - tongueStartMillis;
                if (spontaneousMax < 0.97F) {
                    check(elapsed < (Chameleon.TONGUE_MAX_INTERVAL_TICKS + Chameleon.TONGUE_FLICK_TICKS + 60) * 50L,
                            "no tongue flick by itself within " + elapsed + " ms, furthest " + spontaneousMax);
                    return;
                }
                LOGGER.info("[test] tongue: the chameleon flicked by itself after {} ms", elapsed);
                pause(server, 20);
                step = 38;
            }
            case 38 -> {
                LOGGER.info("[test] PASSED: natural spawning, spawn rules, all overworld biomes, transparency near a player and after an interaction, "
                        + "apples only, breeding with cooldown, spawn egg, camouflage after being hurt, tongue flicks, "
                        + "lizard colours, lizard climbing over a wall, lizard spawn egg");
                mc.stop();
                step = 39;
            }
            default -> mc.stop();
        }
    }

    // ---------- helpers ----------

    /**
     * Runs the world generation spawning of the animals on the platform exactly like the game does it for a new chunk.
     * The biome does not matter: vanilla animals need grass, chameleons spawn everywhere.
     */
    private static String probeNaturalSpawning(ServerLevel level) {
        int chameleons = chameleons(level).size();
        int lizards = lizards(level).size();
        int mobsBefore = mobsInPlatform(level);
        RandomSource random = level.getRandom();
        for (int round = 0; round < 150; round++) {
            for (ChunkPos chunk : new ChunkPos[]{new ChunkPos(-1, -1), new ChunkPos(-1, 0), new ChunkPos(0, -1), new ChunkPos(0, 0)}) {
                Holder<Biome> biome = level.getBiome(chunk.getBlockAt(8, GROUND_Y, 8));
                NaturalSpawner.spawnMobsForChunkGeneration(level, biome, chunk, random);
            }
        }
        int newChameleons = chameleons(level).size() - chameleons;
        int newLizards = lizards(level).size() - lizards;
        int mobs = mobsInPlatform(level) - mobsBefore;
        check(newChameleons > 0, "no chameleon among the " + mobs + " animals that the world generation spawning put on the platform (" + biomeName(level, 0, 0) + ")");
        check(newLizards > 0, "no lizard among the " + mobs + " animals that the world generation spawning put on the platform (" + biomeName(level, 0, 0) + ")");
        return "world generation spawning on the platform: " + newChameleons + " chameleons and " + newLizards + " lizards among " + mobs + " animals in " + biomeName(level, 0, 0);
    }

    private static String biomeName(ServerLevel level, int x, int z) {
        return level.getBiome(new BlockPos(x, GROUND_Y, z)).unwrapKey().map(key -> key.identifier().getPath()).orElse("?");
    }

    private static int mobsInPlatform(ServerLevel level) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob && PLATFORM.contains(entity.position())) {
                count++;
            }
        }
        return count;
    }

    private static void removeMobs(ServerLevel level) {
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob && PLATFORM.inflate(32).contains(entity.position())) {
                entity.discard();
            }
        }
    }

    /** A 32 x 32 stone platform at height 200 with free space above, so that the terrain does not matter. */
    private static void buildPlatform(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(-16, PLATFORM_Y, -16, 15, PLATFORM_Y, 15)) {
            level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        }
        for (BlockPos pos : BlockPos.betweenClosed(-16, GROUND_Y, -16, 15, PLATFORM_Y + 20, 15)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    /** A 3 blocks high stone wall from z = 11 to 15 for the climbing test. */
    private static void buildLizardArea(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(WALL_X, GROUND_Y, 11, WALL_X, GROUND_Y + 2, 15)) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
        }
    }

    private static void placeScreenshotChameleons(ServerLevel level) {
        idA = spawn(level, -1.5, GROUND_Y, -8.5, 90.0F, true).getId();
        idB = spawn(level, 1.5, GROUND_Y, -8.5, 45.0F, true).getId();
    }

    private static String checkSpawnRules(ServerLevel level) {
        BlockPos stone = new BlockPos(12, GROUND_Y, 12);
        check(level.getBlockState(stone.below()).is(Blocks.SMOOTH_STONE), "the platform is not where the spawn rules are checked");
        check(level.getRawBrightness(stone, 0) > 8, "it is not bright enough by day for a spawn test: " + level.getRawBrightness(stone, 0));
        check(SpawnPlacements.isSpawnPositionOk(ReptilesAndDinosaursMod.CHAMELEON, level, stone), "the spawn position above stone is not accepted");
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.CHAMELEON, level, EntitySpawnReason.NATURAL, stone, level.getRandom()), "the spawn rules fail above stone by day (mountains)");
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.LIZARD, level, EntitySpawnReason.NATURAL, stone, level.getRandom()), "the lizard spawn rules fail above stone by day");
        BlockPos sand = new BlockPos(10, PLATFORM_Y, 14);
        level.setBlock(sand, Blocks.SAND.defaultBlockState(), 3);
        check(SpawnPlacements.isSpawnPositionOk(ReptilesAndDinosaursMod.CHAMELEON, level, sand.above()), "the spawn position above sand is not accepted");
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.CHAMELEON, level, EntitySpawnReason.NATURAL, sand.above(), level.getRandom()), "the spawn rules fail above sand by day (deserts)");
        BlockPos grass = new BlockPos(14, PLATFORM_Y, 14);
        level.setBlock(grass, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.CHAMELEON, level, EntitySpawnReason.NATURAL, grass.above(), level.getRandom()), "the spawn rules fail above grass by day");
        // a closed stone box for the darkness check, which follows a few ticks later when the light has been updated
        for (BlockPos wall : BlockPos.betweenClosed(9, GROUND_Y, 6, 15, GROUND_Y + 4, 12)) {
            boolean shell = wall.getX() == 9 || wall.getX() == 15 || wall.getZ() == 6 || wall.getZ() == 12 || wall.getY() == GROUND_Y + 4;
            if (shell) {
                level.setBlock(wall, Blocks.STONE.defaultBlockState(), 3);
            }
        }
        return "spawn rules: accepted above stone, sand and grass by day";
    }

    private static String checkDarkSpawnRule(ServerLevel level) {
        BlockPos dark = new BlockPos(12, GROUND_Y, 9);
        check(level.getBlockState(dark).isAir(), "the inside of the stone box is not free");
        check(level.getRawBrightness(dark, 0) <= 8, "it is not dark inside the stone box: " + level.getRawBrightness(dark, 0));
        check(SpawnPlacements.isSpawnPositionOk(ReptilesAndDinosaursMod.CHAMELEON, level, dark), "the spawn position inside the box is not accepted");
        check(!SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.CHAMELEON, level, EntitySpawnReason.NATURAL, dark, level.getRandom()), "the spawn rules accept a dark place");
        check(!SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.LIZARD, level, EntitySpawnReason.NATURAL, dark, level.getRandom()), "the lizard spawn rules accept a dark place");
        return "spawn rules: rejected in the dark (" + level.getRawBrightness(dark, 0) + " light)";
    }

    /** Every biome of the Overworld must have both animals, no biome of the Nether or the End. */
    private static String describeSpawns(ServerLevel level) {
        HolderLookup<Biome> biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        int total = 0;
        int overworld = 0;
        int overworldWithChameleons = 0;
        int overworldWithLizards = 0;
        int outside = 0;
        int outsideWithSpawns = 0;
        List<String> missing = new ArrayList<>();
        for (Holder<Biome> holder : biomes.listElements().toList()) {
            total++;
            boolean chameleons = hasSpawn(holder.value(), ReptilesAndDinosaursMod.CHAMELEON);
            boolean lizards = hasSpawn(holder.value(), ReptilesAndDinosaursMod.LIZARD);
            if (holder.is(BiomeTags.IS_OVERWORLD)) {
                overworld++;
                if (chameleons) {
                    overworldWithChameleons++;
                }
                if (lizards) {
                    overworldWithLizards++;
                }
                if (!chameleons || !lizards) {
                    missing.add(holder.unwrapKey().map(key -> key.identifier().getPath()).orElse("?"));
                }
            } else {
                outside++;
                if (chameleons || lizards) {
                    outsideWithSpawns++;
                }
            }
        }
        check(overworld > 50 && overworldWithChameleons == overworld && overworldWithLizards == overworld,
                "only " + overworldWithChameleons + " chameleon and " + overworldWithLizards + " lizard spawns in " + overworld + " overworld biomes, missing " + missing);
        check(outsideWithSpawns == 0, outsideWithSpawns + " biomes outside the overworld have chameleon or lizard spawns");
        return total + " biomes: chameleons and lizards spawn in all " + overworld + " overworld biomes and in " + outsideWithSpawns + " of " + outside + " nether and end biomes";
    }

    private static boolean hasSpawn(Biome biome, EntityType<?> type) {
        WeightedList<MobSpawnSettings.SpawnerData> mobs = biome.getMobSettings().getMobs(MobCategory.CREATURE);
        for (var entry : mobs.unwrap()) {
            if (entry.value().type() == type) {
                return true;
            }
        }
        return false;
    }

    private static List<Chameleon> chameleons(ServerLevel level) {
        List<Chameleon> result = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Chameleon chameleon) {
                result.add(chameleon);
            }
        }
        return result;
    }

    private static int chameleonsNear(ServerLevel level, Vec3 center) {
        int count = 0;
        for (Chameleon chameleon : chameleons(level)) {
            if (chameleon.position().distanceToSqr(center) < 36.0) {
                count++;
            }
        }
        return count;
    }

    private static List<Lizard> lizards(ServerLevel level) {
        List<Lizard> result = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Lizard lizard) {
                result.add(lizard);
            }
        }
        return result;
    }

    private static int lizardsNear(ServerLevel level, Vec3 center) {
        int count = 0;
        for (Lizard lizard : lizards(level)) {
            if (lizard.position().distanceToSqr(center) < 36.0) {
                count++;
            }
        }
        return count;
    }

    /** Everything that could keep a chameleon from breeding, for the log. */
    private static String describe(Chameleon chameleon) throws ReflectiveOperationException {
        if (GOAL_SELECTOR == null) {
            GOAL_SELECTOR = Mob.class.getDeclaredField("goalSelector");
            GOAL_SELECTOR.setAccessible(true);
        }
        StringBuilder goals = new StringBuilder();
        for (var goal : ((net.minecraft.world.entity.ai.goal.GoalSelector) GOAL_SELECTOR.get(chameleon)).getAvailableGoals()) {
            if (goal.isRunning()) {
                goals.append(goal.getGoal().getClass().getSimpleName()).append(' ');
            }
        }
        return chameleon.blockPosition() + " love " + chameleon.isInLove() + " (" + chameleon.getInLoveTime() + " ticks), age " + chameleon.getAge()
                + ", panicking " + chameleon.isPanicking() + ", on ground " + chameleon.onGround() + ", running goals [" + goals.toString().trim() + "]";
    }

    private static java.lang.reflect.Field GOAL_SELECTOR;

    /** Takes away the goal that makes the animal stroll around, so that only the test moves it. */
    private static void removeStrollingGoal(Mob mob) throws ReflectiveOperationException {
        if (GOAL_SELECTOR == null) {
            GOAL_SELECTOR = Mob.class.getDeclaredField("goalSelector");
            GOAL_SELECTOR.setAccessible(true);
        }

        GoalSelector selector = (GoalSelector) GOAL_SELECTOR.get(mob);
        for (WrappedGoal goal : new ArrayList<>(selector.getAvailableGoals())) {
            if (goal.getGoal() instanceof WaterAvoidingRandomStrollGoal) {
                selector.removeGoal(goal.getGoal());
            }
        }
    }

    private static Chameleon spawn(ServerLevel level, double x, double y, double z, float yaw, boolean noAi) {
        Chameleon chameleon = ReptilesAndDinosaursMod.CHAMELEON.create(level, EntitySpawnReason.COMMAND);
        check(chameleon != null, "the entity type could not create a chameleon");
        chameleon.snapTo(x, y, z, yaw, 0.0F);
        chameleon.setYBodyRot(yaw);
        chameleon.setYHeadRot(yaw);
        chameleon.setNoAi(noAi);
        level.addFreshEntity(chameleon);
        return chameleon;
    }

    private static Lizard spawnLizard(ServerLevel level, double x, double y, double z, float yaw, boolean noAi) {
        Lizard lizard = ReptilesAndDinosaursMod.LIZARD.create(level, EntitySpawnReason.COMMAND);
        check(lizard != null, "the entity type could not create a lizard");
        lizard.snapTo(x, y, z, yaw, 0.0F);
        lizard.setYBodyRot(yaw);
        lizard.setYHeadRot(yaw);
        lizard.setNoAi(noAi);
        level.addFreshEntity(lizard);
        return lizard;
    }

    private interface ServerJob {
        void run(MinecraftServer server) throws Exception;
    }

    /** Runs a job on the server thread; an exception is stored and fails the test at the next client tick. */
    private static void onServer(MinecraftServer server, ServerJob job) {
        server.execute(() -> {
            try {
                job.run(server);
            } catch (Throwable t) {
                serverError = t;
            }
        });
    }

    /** Lets the given number of server ticks pass before the next step runs. */
    private static void pause(MinecraftServer server, int serverTicks) {
        waitUntilServerTick = server.getTickCount() + serverTicks;
    }

    private static void command(MinecraftServer server, String text) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), text);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    /** Teleports the player on the server (like /tp) and turns the camera on the client. */
    private static void teleport(MinecraftServer server, double x, double y, double z) {
        player(server).teleportTo(x, y, z);
    }

    private static void teleport(Minecraft mc, MinecraftServer server, double x, double y, double z, float yaw, float pitch) {
        onServer(server, s -> teleport(s, x, y, z));
        look(mc, yaw, pitch);
    }

    private static void look(Minecraft mc, float yaw, float pitch) {
        LocalPlayer player = mc.player;
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, true, false));
    }

    private static Chameleon server(MinecraftServer server, int id) {
        Entity entity = server.overworld().getEntity(id);
        check(entity instanceof Chameleon, "no chameleon with id " + id + " on the server");
        return (Chameleon) entity;
    }

    private static Chameleon twin(ClientLevel level, int id) {
        Entity entity = level.getEntity(id);
        return entity instanceof Chameleon chameleon ? chameleon : null;
    }

    private static Lizard serverLizard(MinecraftServer server, int id) {
        Entity entity = server.overworld().getEntity(id);
        check(entity instanceof Lizard, "no lizard with id " + id + " on the server");
        return (Lizard) entity;
    }

    private static Lizard lizardTwin(ClientLevel level, int id) {
        Entity entity = level.getEntity(id);
        return entity instanceof Lizard lizard ? lizard : null;
    }

    private static boolean near(float actual, float expected) {
        return Math.abs(actual - expected) < EPSILON;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static void give(Minecraft mc, int hotbar, ItemStack stack) {
        mc.player.connection.send(new ServerboundSetCreativeModeSlotPacket(36 + hotbar, stack));
        mc.player.getInventory().setItem(hotbar, stack);
    }

    private static void select(Minecraft mc, int hotbar) {
        mc.player.getInventory().setSelectedSlot(hotbar);
        mc.player.connection.send(new ServerboundSetCarriedItemPacket(hotbar));
    }

    private static void screenshot(Minecraft mc, String name) {
        LOGGER.info("[test] screenshot {}", name);
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1, component -> { });
    }
}
