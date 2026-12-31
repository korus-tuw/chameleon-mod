package smoketest;

import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import dev.korus.reptilesanddinosaurs.entity.Chameleon;
import dev.korus.reptilesanddinosaurs.entity.Lizard;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Brachiosaurus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Parasaurolophus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Pteranodon;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Stegosaurus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Therizinosaurus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Triceratops;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.TagValueOutput;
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
 * Checks the Reptiles and Dinosaurs mod inside a running dev client and takes screenshots; only active with
 * {@code -Dreptiles-and-dinosaurs.smoketest=true}. Not part of the mod.
 * <p>
 * A normal creative world with a fixed seed is created (a flat one would not show whether all biomes get the
 * chameleons, because Fabric picks the biomes of the world's biome source). A stone platform is built at height 200
 * so that the scripted part does not depend on the terrain, and the animals are placed there: the spawn rules,
 * the opacity when a player comes close, after an interaction, feeding with the wrong and the right food, the baby,
 * the spawn egg, the camouflage after being hurt and the tongue flicks of the chameleons are checked one after
 * another, then the colours, the climbing and the spawn egg of the lizards, then the three dinosaurs: their size,
 * the leaves the brachiosaurus eats, the charge of the triceratops, the call of the parasaurolophus and their spawn
 * eggs, then the three animals of 2.1: the fishing of the pteranodon (it brings the catch to the player), the
 * bouncing arrow and the reflected blow of the stegosaurus, the shearing of the therizinosaurus and their spawn eggs,
 * and finally that the ids of the time before the rename still load. Everything that needs the server
 * runs in jobs on the server thread; their results are read a few ticks later.
 */
public final class SmokeTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("reptiles_smoketest");
    private static final long MAX_MILLIS = 14 * 60 * 1000L;
    private static final String WORLD = "reptiles-smoketest";
    private static final float EPSILON = 0.03F;
    /** The platform lies from -16 to 47 in x and from -16 to 15 in z; the chameleons stand towards negative z. */
    private static final int PLATFORM_Y = 200;
    private static final int GROUND_Y = PLATFORM_Y + 1;
    private static final double SPAWN_X = 0.5;
    private static final double SPAWN_Z = 0.5;
    /** Looking north (towards the chameleons, which stand at negative z). */
    private static final float YAW_NORTH = 180.0F;
    /** Looking south, towards the lizards. */
    private static final float YAW_SOUTH = 0.0F;
    /** Looking east, towards the dinosaurs. */
    private static final float YAW_EAST = -90.0F;
    /** Looking west. */
    private static final float YAW_WEST = 90.0F;
    private static final AABB PLATFORM = new AABB(-24, PLATFORM_Y - 2, -24, 64, PLATFORM_Y + 30, 24);
    /** Where the spawn egg is used and counted. */
    private static final Vec3 EGG_TARGET = new Vec3(5.5, GROUND_Y, -4.5);
    /** The lizards live in the south-west of the platform; the climbing wall stands at x = WALL_X. */
    private static final int WALL_X = -10;
    private static final Vec3 LIZARD_EGG_TARGET = new Vec3(-10.5, GROUND_Y, 6.5);
    private static final int[] LIZARD_ROWS = {8, 9};
    /** The dinosaurs live in the east of the platform, from x = 18 on. The tree of the brachiosaurus stands around LEAF_LOG. */
    private static final BlockPos LEAF_LOG = new BlockPos(30, PLATFORM_Y, -15);
    private static final BlockPos LEAVES_MIN = new BlockPos(29, GROUND_Y + 3, -16);
    private static final BlockPos LEAVES_MAX = new BlockPos(31, GROUND_Y + 5, -14);
    /** A leaf far away from every dinosaur: it must stay. */
    private static final BlockPos CONTROL_LEAF = new BlockPos(42, GROUND_Y + 4, -13);
    private static final EntityType<?>[] DINOSAURS = {ReptilesAndDinosaursMod.TRICERATOPS, ReptilesAndDinosaursMod.BRACHIOSAURUS, ReptilesAndDinosaursMod.PARASAUROLOPHUS};
    private static final Item[] DINOSAUR_EGGS = {ReptilesAndDinosaursMod.TRICERATOPS_SPAWN_EGG, ReptilesAndDinosaursMod.BRACHIOSAURUS_SPAWN_EGG, ReptilesAndDinosaursMod.PARASAUROLOPHUS_SPAWN_EGG};
    /** Where the dinosaurs stand in a row (x and z): the triceratops, the brachiosaurus, the parasaurolophus; for the
     *  single photos the other two wait in the north-west corner of the platform, which no camera sees. */
    private static final double[][] DINOSAUR_ROW = {{24.0, -8.0}, {30.0, -8.0}, {36.0, -8.0}};
    private static final double[][] DINOSAUR_CORNER = {{-14.0, -14.0}, {-9.0, -14.0}, {-14.0, -9.0}};
    /** The animals of 2.1 in the order of their scenes: the pteranodon, the stegosaurus, the therizinosaurus. The
     *  pteranodon is a flyer and smaller than a camel, so it is not among the DINOSAURS. */
    private static final EntityType<?>[] NEWCOMERS = {ReptilesAndDinosaursMod.PTERANODON, ReptilesAndDinosaursMod.STEGOSAURUS, ReptilesAndDinosaursMod.THERIZINOSAURUS};
    private static final Item[] NEWCOMER_EGGS = {ReptilesAndDinosaursMod.PTERANODON_SPAWN_EGG, ReptilesAndDinosaursMod.STEGOSAURUS_SPAWN_EGG, ReptilesAndDinosaursMod.THERIZINOSAURUS_SPAWN_EGG};
    /** A pool one block deep in the south-east of the platform, where the pteranodon fishes; the pteranodon settles west of it. */
    private static final BlockPos POOL_MIN = new BlockPos(40, PLATFORM_Y, 8);
    private static final BlockPos POOL_MAX = new BlockPos(45, PLATFORM_Y, 13);
    private static final Vec3 POOL_MIDDLE = new Vec3(43.0, PLATFORM_Y + 0.5, 11.0);
    private static final Vec3 PTERANODON_SPOT = new Vec3(36.5, GROUND_Y, 10.5);
    /** The two heavy newcomers stand here for their photos and scenes, the stegosaurus facing south, the cow behind it. */
    private static final Vec3 NEWCOMER_SPOT = new Vec3(4.5, GROUND_Y, -8.5);
    /** Steps that run again every tick until they are done; they log only when something happens. */
    private static final Set<Integer> REPEATING_STEPS = Set.of(4, 11, 30, 36, 37, 43, 45, 49, 51, 52, 54, 60, 62, 63, 64);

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
    /** The ids of the chameleons near the egg spot before the egg is used: the one with a new id is what the egg added. */
    private static Set<Integer> beforeEgg;
    /** The ids of all chameleons before the apples: the baby is the chameleon with an id that is new afterwards. */
    private static Set<Integer> idsBeforeBreeding = new TreeSet<>();
    private static final int[] lizardIds = new int[12];
    private static int climberId;
    private static long climbStartMillis;
    private static double climbMaxY;
    private static boolean climbShot;
    private static Set<Integer> beforeLizards;
    private static float tongueMax;
    private static boolean tongueShot;
    private static long tongueStartMillis;
    private static float spontaneousMax;
    /** Since when a step waits for a state of the client. */
    private static long clientWaitStartMillis;
    /** The dinosaurs in the order of {@link #DINOSAURS}. */
    private static final int[] dinosaurIds = new int[3];
    /** What the client last saw of every dinosaur (health, death time, pose), for the log. */
    private static final String[] clientView = new String[3];
    private static int leavesBefore;
    /** Since when the current dinosaur scene runs, and whether its screenshot was taken. */
    private static long dinoStartMillis;
    private static boolean dinoShotTaken;
    private static volatile boolean dinoShotReady;
    /** The cow the triceratops charges at. */
    private static int victimId;
    private static float victimHealthBefore;
    private static double victimFastest;
    /** The health of the triceratops when it was looked at last: the scenes after the charge must not hurt it. */
    private static float triceratopsHealth;
    private static Vec3 victimStart;
    private static boolean victimTargeted;
    /** The zombie the parasaurolophus drives away, and the arrow that bounces off it. */
    private static int zombieId;
    private static double zombieDistanceBefore;
    private static double zombieDistanceFurthest;
    private static int arrowId;
    private static int arrowTicks;
    /** How far south the arrow got: the closest it came to the parasaurolophus from the north. */
    private static double arrowClosestZ;
    /** The spawn eggs of the dinosaurs are tried one after the other: index, phase 0 = use it, 1 = count. */
    private static int eggIndex;
    private static int eggPhase;
    private static Set<Integer> idsBeforeEgg;
    private static Vec3 eggTarget;
    /** The animals of 2.1 in the order of {@link #NEWCOMERS}, what the client last saw of them, and their egg loop. */
    private static final int[] newcomerIds = new int[3];
    private static final String[] newcomerView = new String[3];
    private static int newcomerEggIndex;
    /** The pteranodon scene: what was seen, which picture the server asks for, and which were taken. */
    private static volatile boolean sawFlying;
    private static volatile boolean sawCarrying;
    private static volatile boolean codDelivered;
    private static volatile String shotName = "";
    private static volatile boolean flightShotDone;
    private static volatile boolean catchShotDone;
    private static volatile boolean deliveryShotDone;
    /** Server ticks since the catch appeared next to the player, and since the pteranodon carried a fish; the pictures wait a few of them. */
    private static volatile int deliveryTicks;
    private static volatile int catchTicks;
    /** The pictures of the tail sweep and of the shearing, taken once each. */
    private static volatile boolean tailShotDone;
    private static volatile boolean shearShotDone;
    private static boolean shotTaken;
    /** The last state of the pteranodon that was logged, so that every change gets a line. */
    private static volatile String lastState = "";
    /** Where the camera stands while the pteranodon fishes, for the picture in flight. */
    private static volatile Vec3 cameraPos;
    /** The cow that strikes the stegosaurus, its health before the blow and how fast it was thrown. */
    private static int strikerId;
    private static float strikerHealthBefore;
    private static float stegosaurusHealthBefore;
    private static double strikerFastest;
    /** The sheep the therizinosaurus shears. */
    private static int sheepId;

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
        // how the client sees the dinosaurs; a change is worth a line (the server view is in the steps themselves)
        for (int i = 0; i < DINOSAURS.length; i++) {
            if (level.getEntity(dinosaurIds[i]) instanceof LivingEntity seen) {
                String view = seen.getHealth() + " health, death time " + seen.deathTime + ", pose " + seen.getPose();
                if (!view.equals(clientView[i])) {
                    LOGGER.info("[test] at step {} the client sees the {}: {}", step, EntityType.getKey(DINOSAURS[i]).getPath(), view);
                    clientView[i] = view;
                }
            }
        }
        for (int i = 0; i < NEWCOMERS.length; i++) {
            if (level.getEntity(newcomerIds[i]) instanceof LivingEntity seen) {
                String view = seen.getHealth() + " health, death time " + seen.deathTime + ", pose " + seen.getPose();
                if (!view.equals(newcomerView[i])) {
                    LOGGER.info("[test] at step {} the client sees the {}: {}", step, EntityType.getKey(NEWCOMERS[i]).getPath(), view);
                    newcomerView[i] = view;
                }
            }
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
                // the natural spawning was checked in the steps before; from now on nothing may appear by itself,
                // so that the later scenes stay tidy
                onServer(server, s -> command(s, "gamerule doMobSpawning false"));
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
                    // the chameleons that exist before the apples: the baby is the one with an id that is new afterwards
                    idsBeforeBreeding = new TreeSet<>();
                    for (Chameleon chameleon : chameleons(s.overworld())) {
                        idsBeforeBreeding.add(chameleon.getId());
                    }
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
                        // only a chameleon that was not there before the apples is the baby; a baby that the world
                        // generation spawned elsewhere must not pass for it
                        if (chameleon.isBaby() && !idsBeforeBreeding.contains(chameleon.getId())) {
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
                onServer(server, s -> beforeEgg = idsNear(s.overworld(), ReptilesAndDinosaursMod.CHAMELEON, EGG_TARGET, 36.0));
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
                    // the animal with an id that was not there before is what the egg added; counting would be
                    // fooled by the chameleons that walk into or out of the circle meanwhile
                    Chameleon newcomer = (Chameleon) newcomer(s.overworld(), ReptilesAndDinosaursMod.CHAMELEON, EGG_TARGET, 36.0, beforeEgg);
                    int after = chameleonsNear(s.overworld(), EGG_TARGET);
                    check(newcomer != null, "the spawn egg did not add a chameleon near the clicked block: " + beforeEgg.size() + " there before, " + after + " after");
                    check(newcomer.position().distanceToSqr(EGG_TARGET) < 4.0, "no chameleon appeared on the block where the spawn egg was used");
                    idE = newcomer.getId();
                    serverResult = "one chameleon appeared on the clicked block (" + beforeEgg.size() + " near before, " + after + " after)";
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
                onServer(server, s -> beforeLizards = idsNear(s.overworld(), ReptilesAndDinosaursMod.LIZARD, LIZARD_EGG_TARGET, 36.0));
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
                    Lizard newcomer = (Lizard) newcomer(s.overworld(), ReptilesAndDinosaursMod.LIZARD, LIZARD_EGG_TARGET, 36.0, beforeLizards);
                    int after = lizardsNear(s.overworld(), LIZARD_EGG_TARGET);
                    check(newcomer != null, "the lizard spawn egg did not add a lizard near the clicked block: " + beforeLizards.size() + " there before, " + after + " after");
                    check(newcomer.position().distanceToSqr(LIZARD_EGG_TARGET) < 4.0 && newcomer.getVariant() >= 0, "no lizard with a colour appeared where the spawn egg was used");
                    serverResult = "one " + Lizard.VARIANTS.get(newcomer.getVariant()) + " lizard appeared on the clicked block (" + beforeLizards.size() + " near before, " + after + " after)";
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
            // ---------- dinosaurs ----------
            case 38 -> {
                select(mc, 3);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // the triceratops looks to the south-east, the two others to the east: the photos show a
                    // three-quarter view of the first one and the profiles of the others
                    float[] yaws = {YAW_EAST + 45.0F, YAW_EAST, YAW_EAST};
                    for (int i = 0; i < DINOSAURS.length; i++) {
                        dinosaurIds[i] = spawnDinosaur(overworld, DINOSAURS[i], DINOSAUR_ROW[i][0], GROUND_Y, DINOSAUR_ROW[i][1], yaws[i]).getId();
                    }
                    // for the photo of the triceratops the other two wait in the corner, out of the picture
                    place(overworld.getEntity(dinosaurIds[1]), DINOSAUR_CORNER[1][0], GROUND_Y, DINOSAUR_CORNER[1][1], YAW_EAST);
                    place(overworld.getEntity(dinosaurIds[2]), DINOSAUR_CORNER[2][0], GROUND_Y, DINOSAUR_CORNER[2][1], YAW_EAST);
                    teleport(s, 24.0, GROUND_Y, -4.0);
                    serverResult = "";
                });
                // the dinosaur photos are taken without the hud, as with F1
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(24.0, GROUND_Y + 1.62, -4.0), new Vec3(24.0, GROUND_Y + 1.3, -8.0));
                pause(server, 25);
                step = 39;
            }
            case 39 -> {
                check(level.getEntity(dinosaurIds[0]) instanceof Triceratops, "the client did not receive the triceratops");
                check(level.getEntity(dinosaurIds[1]) instanceof Brachiosaurus, "the client did not receive the brachiosaurus");
                check(level.getEntity(dinosaurIds[2]) instanceof Parasaurolophus, "the client did not receive the parasaurolophus");
                for (int i = 0; i < DINOSAURS.length; i++) {
                    check(I18n.exists(DINOSAURS[i].getDescriptionId()), "no name for " + DINOSAURS[i].getDescriptionId());
                    check(I18n.exists(DINOSAUR_EGGS[i].getDescriptionId()), "no name for " + DINOSAUR_EGGS[i].getDescriptionId());
                }
                screenshot(mc, "dino_01_triceratops.png");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    serverResult = describeDinosaurSizes();
                    // the brachiosaurus alone comes into the picture
                    place(overworld.getEntity(dinosaurIds[0]), DINOSAUR_CORNER[0][0], GROUND_Y, DINOSAUR_CORNER[0][1], YAW_EAST);
                    place(overworld.getEntity(dinosaurIds[1]), DINOSAUR_ROW[1][0], GROUND_Y, DINOSAUR_ROW[1][1], YAW_EAST);
                    teleport(s, 31.0, GROUND_Y, -1.5);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(31.0, GROUND_Y + 1.62, -1.5), new Vec3(30.0, GROUND_Y + 2.0, -8.0));
                pause(server, 12);
                step = 40;
            }
            case 40 -> {
                LOGGER.info("[test] dinosaurs: {}", serverResult);
                screenshot(mc, "dino_02_brachiosaurus.png");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // the parasaurolophus alone
                    place(overworld.getEntity(dinosaurIds[1]), DINOSAUR_CORNER[1][0], GROUND_Y, DINOSAUR_CORNER[1][1], YAW_EAST);
                    place(overworld.getEntity(dinosaurIds[2]), DINOSAUR_ROW[2][0], GROUND_Y, DINOSAUR_ROW[2][1], YAW_EAST);
                    teleport(s, 37.5, GROUND_Y, -3.0);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(37.5, GROUND_Y + 1.62, -3.0), new Vec3(36.0, GROUND_Y + 1.3, -8.0));
                pause(server, 12);
                step = 41;
            }
            case 41 -> {
                screenshot(mc, "dino_03_parasaurolophus.png");
                // all three in a row: the parasaurolophus looks to the west, so that its tail does not cover the brachiosaurus
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    place(overworld.getEntity(dinosaurIds[0]), DINOSAUR_ROW[0][0], GROUND_Y, DINOSAUR_ROW[0][1], YAW_EAST + 45.0F);
                    place(overworld.getEntity(dinosaurIds[1]), DINOSAUR_ROW[1][0], GROUND_Y, DINOSAUR_ROW[1][1], YAW_EAST);
                    place(overworld.getEntity(dinosaurIds[2]), DINOSAUR_ROW[2][0], GROUND_Y, DINOSAUR_ROW[2][1], YAW_WEST);
                    teleport(s, 30.5, GROUND_Y, -1.0);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(30.5, GROUND_Y + 1.62, -1.0), new Vec3(30.0, GROUND_Y + 2.2, -8.0));
                pause(server, 12);
                step = 42;
            }
            case 42 -> {
                screenshot(mc, "dino_04_all.png");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // the parasaurolophus looks east again
                    place(overworld.getEntity(dinosaurIds[2]), DINOSAUR_ROW[2][0], GROUND_Y, DINOSAUR_ROW[2][1], YAW_EAST);
                    // a small tree north of the brachiosaurus, too far away to reach from where it stands
                    for (int y = GROUND_Y; y <= GROUND_Y + 4; y++) {
                        overworld.setBlock(new BlockPos(LEAF_LOG.getX(), y, LEAF_LOG.getZ()), Blocks.OAK_LOG.defaultBlockState(), 3);
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(LEAVES_MIN, LEAVES_MAX)) {
                        overworld.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState(), 3);
                    }
                    overworld.setBlock(CONTROL_LEAF, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 3);
                    leavesBefore = countLeaves(overworld);
                    check(leavesBefore >= 20, "the tree for the brachiosaurus is missing: " + leavesBefore + " leaves");
                    dinoStartMillis = System.currentTimeMillis();
                    dinoShotTaken = false;
                    dinoShotReady = false;
                    // south-west of where the brachiosaurus walks up to its tree: the tree behind it, nothing else
                    teleport(s, 26.5, GROUND_Y, -6.0);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(26.5, GROUND_Y + 1.62, -6.0), new Vec3(30.0, GROUND_Y + 2.0, -11.0));
                serverResult = "";
                step = 43;
            }
            case 43 -> {
                // every tick: the brachiosaurus walks up to the tree and eats; the picture is taken once its body has
                // turned to the leaf (or, if that was missed, as soon as the leaf is eaten)
                if ((dinoShotReady || serverResult.startsWith("eaten")) && !dinoShotTaken) {
                    dinoShotTaken = true;
                    screenshot(mc, "dino_05_brachiosaurus_eating.png");
                }
                if (serverResult.startsWith("eaten")) {
                    step = 44;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 40_000L, "the brachiosaurus did not eat a leaf within 40 seconds: " + serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Brachiosaurus brachiosaurus = (Brachiosaurus) overworld.getEntity(dinosaurIds[1]);
                    int leaves = countLeaves(overworld);
                    dinoShotReady = brachiosaurus.isBiting() && brachiosaurus.getBiteTicks() <= Brachiosaurus.BITE_TICKS - 20;
                    serverResult = (brachiosaurus.isBiting() ? "biting" : "not biting") + ", " + leaves + " of " + leavesBefore + " leaves left, at " + brachiosaurus.blockPosition();
                    if (leaves < leavesBefore) {
                        serverResult = "eaten a leaf after " + (System.currentTimeMillis() - dinoStartMillis) + " ms, " + leaves + " of " + leavesBefore + " left";
                    }
                });
            }
            case 44 -> {
                LOGGER.info("[test] brachiosaurus: {}", serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    check(overworld.getBlockState(CONTROL_LEAF).is(Blocks.OAK_LEAVES), "the leaf far away from every dinosaur disappeared too");
                    // the rest of the tree goes away, so that nothing distracts from the scenes that follow
                    for (BlockPos pos : BlockPos.betweenClosed(LEAVES_MIN, LEAVES_MAX)) {
                        overworld.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                    overworld.setBlock(CONTROL_LEAF, Blocks.AIR.defaultBlockState(), 3);
                    // the brachiosaurus would stand in the way of the scenes that follow: it goes back to the corner
                    place(overworld.getEntity(dinosaurIds[1]), DINOSAUR_CORNER[1][0], GROUND_Y, DINOSAUR_CORNER[1][1], YAW_EAST);
                    // the victim: a cow that never walks by itself, six blocks south of the triceratops
                    Cow cow = EntityType.COW.create(overworld, EntitySpawnReason.COMMAND);
                    check(cow != null, "the cow for the triceratops could not be created");
                    cow.snapTo(24.0, GROUND_Y, -2.0, 0.0F, 0.0F);
                    cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
                    cow.setHealth(200.0F);
                    clearGoals(cow);
                    overworld.addFreshEntity(cow);
                    victimId = cow.getId();
                    victimHealthBefore = cow.getHealth();
                    victimStart = cow.position();
                    victimFastest = 0.0;
                    victimTargeted = false;
                    dinoShotTaken = false;
                    Triceratops triceratops = (Triceratops) overworld.getEntity(dinosaurIds[0]);
                    check(triceratops.hurtServer(overworld, overworld.damageSources().mobAttack(cow), 1.0F), "the triceratops could not be hurt");
                    dinoStartMillis = System.currentTimeMillis();
                    dinoShotReady = false;
                    teleport(s, 19.5, GROUND_Y, -5.0);
                });
                mc.options.hideGui = true;
                look(mc, YAW_EAST, 12.0F);
                serverResult = "";
                step = 45;
            }
            case 45 -> {
                // every tick: the triceratops turns at the cow, runs and hits it
                // the picture is taken in the run, when the red flash of the hit it took itself is over
                if (dinoShotReady && !dinoShotTaken) {
                    dinoShotTaken = true;
                    screenshot(mc, "dino_06_triceratops_charge.png");
                }
                if (serverResult.startsWith("hit")) {
                    step = 46;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 12_000L, "the triceratops did not reach the cow that hurt it within 12 seconds: " + serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Triceratops triceratops = (Triceratops) overworld.getEntity(dinosaurIds[0]);
                    Cow cow = (Cow) overworld.getEntity(victimId);
                    LivingEntity target = triceratops.getTarget();
                    if (target == cow) {
                        victimTargeted = true;
                        dinoShotReady = triceratops.distanceTo(cow) <= 4.5;
                    }
                    victimFastest = Math.max(victimFastest, cow.getDeltaMovement().horizontalDistance());
                    serverResult = (target == cow ? "charging" : "looking for the cow") + " at " + triceratops.blockPosition()
                            + ", " + String.format(java.util.Locale.ROOT, "%.1f", triceratops.distanceTo(cow)) + " blocks from the cow, cow health " + cow.getHealth();
                    if (cow.getHealth() < victimHealthBefore) {
                        serverResult = "hit: the cow's health went from " + victimHealthBefore + " to " + cow.getHealth();
                    }
                });
            }
            case 46 -> {
                // the cow flies and lands in the meantime
                pause(server, 30);
                step = 47;
            }
            case 47 -> {
                LOGGER.info("[test] triceratops: {}", serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Cow cow = (Cow) overworld.getEntity(victimId);
                    double landed = cow.position().distanceTo(victimStart);
                    check(victimTargeted, "the triceratops never took the cow that hurt it for its target");
                    check(cow.getHealth() <= victimHealthBefore - Triceratops.CHARGE_DAMAGE, "a hit of the charge did not take " + Triceratops.CHARGE_DAMAGE + " health from the cow: " + cow.getHealth());
                    // the game applies the friction of the ground in the very tick of the hit, so a little over a block per tick is what remains of the throw
                    check(victimFastest >= 1.0, "the charge did not throw the cow, at most " + victimFastest + " blocks per tick");
                    check(landed >= 2.5, "the cow landed only " + landed + " blocks from where it stood");
                    LOGGER.info("[test] triceratops: the cow flew off at {} blocks per tick after the hit and landed {} blocks away",
                            String.format(java.util.Locale.ROOT, "%.2f", victimFastest), String.format(java.util.Locale.ROOT, "%.1f", landed));
                    // the triceratops forgets the cow when it is gone; it waits in the corner, away from the places where
                    // the eggs are used later
                    cow.discard();
                    place(overworld.getEntity(dinosaurIds[0]), DINOSAUR_CORNER[0][0], GROUND_Y, DINOSAUR_CORNER[0][1], YAW_EAST);
                });
                // west of the parasaurolophus: the calling dinosaur on the right, the zombie that it throws away on the left
                teleport(mc, server, 30.5, GROUND_Y, -5.5, YAW_EAST, 12.0F);
                mc.options.hideGui = true;
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // monsters only exist outside peaceful
                    command(s, "difficulty normal");
                    Zombie zombie = EntityType.ZOMBIE.create(overworld, EntitySpawnReason.COMMAND);
                    check(zombie != null, "the zombie for the parasaurolophus could not be created");
                    zombie.snapTo(36.5, GROUND_Y, -2.5, 0.0F, 0.0F);
                    // with a helmet on it does not burn in the sun
                    zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                    clearGoals(zombie);
                    overworld.addFreshEntity(zombie);
                    zombieId = zombie.getId();
                    Parasaurolophus parasaurolophus = (Parasaurolophus) overworld.getEntity(dinosaurIds[2]);
                    // it looks to the west, towards the camera: the raised head of the call is seen from the front
                    place(parasaurolophus, DINOSAUR_ROW[2][0], GROUND_Y, DINOSAUR_ROW[2][1], YAW_WEST);
                    zombieDistanceBefore = zombie.distanceTo(parasaurolophus);
                    zombieDistanceFurthest = zombieDistanceBefore;
                    dinoShotTaken = false;
                    dinoShotReady = false;
                    dinoStartMillis = System.currentTimeMillis();
                    LivingEntity triceratops = (LivingEntity) overworld.getEntity(dinosaurIds[0]);
                    triceratopsHealth = triceratops.getHealth();
                    LOGGER.info("[test] after the charge the triceratops waits at {} with {} health, on the ground {}", triceratops.blockPosition(), triceratopsHealth, triceratops.onGround());
                });
                serverResult = "";
                step = 48;
            }
            case 48 -> {
                pause(server, 5);
                step = 49;
            }
            case 49 -> {
                // every tick: the parasaurolophus notices the zombie, calls, and the zombie flies back
                // the picture is taken while it calls, even if the zombie is already flying
                if (dinoShotReady && !dinoShotTaken) {
                    dinoShotTaken = true;
                    screenshot(mc, "dino_07_parasaurolophus_call.png");
                }
                if (serverResult.startsWith("pushed") && dinoShotTaken) {
                    step = 50;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 8_000L, "the parasaurolophus did not drive the zombie away within 8 seconds: " + serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Parasaurolophus parasaurolophus = (Parasaurolophus) overworld.getEntity(dinosaurIds[2]);
                    Entity zombie = overworld.getEntity(zombieId);
                    check(zombie != null && zombie.isAlive(), "the zombie is gone before the call");
                    LivingEntity triceratops = (LivingEntity) overworld.getEntity(dinosaurIds[0]);
                    if (triceratops == null || triceratops.getHealth() != triceratopsHealth) {
                        LOGGER.info("[test] the triceratops after the charge: {}", triceratops == null ? "gone" : "health " + triceratopsHealth + " -> " + triceratops.getHealth()
                                + " at " + triceratops.blockPosition() + ", y " + triceratops.getY() + ", last damage " + triceratops.getLastDamageSource());
                        if (triceratops != null) {
                            triceratopsHealth = triceratops.getHealth();
                        }
                    }
                    double distance = zombie.distanceTo(parasaurolophus);
                    zombieDistanceFurthest = Math.max(zombieDistanceFurthest, distance);
                    serverResult = (parasaurolophus.isCalling() ? "calling" : "silent") + ", zombie " + String.format(java.util.Locale.ROOT, "%.1f", distance) + " blocks away";
                    dinoShotReady = parasaurolophus.isCalling();
                    if (distance >= zombieDistanceBefore + 2.0) {
                        dinoShotReady = true;
                        serverResult = "pushed: the zombie went from " + String.format(java.util.Locale.ROOT, "%.1f", zombieDistanceBefore) + " to "
                                + String.format(java.util.Locale.ROOT, "%.1f", distance) + " blocks away in " + (System.currentTimeMillis() - dinoStartMillis)
                                + " ms, thrown at " + String.format(java.util.Locale.ROOT, "%.2f", zombie.getDeltaMovement().horizontalDistance()) + " blocks per tick";
                    }
                });
            }
            case 50 -> {
                LOGGER.info("[test] parasaurolophus: {}", serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Entity zombie = overworld.getEntity(zombieId);
                    if (zombie != null) {
                        zombie.discard();
                    }
                    command(s, "difficulty peaceful");
                    dinoStartMillis = System.currentTimeMillis();
                });
                serverResult = "";
                step = 51;
            }
            case 51 -> {
                // every tick: waits until the call has cooled down, then a right click asks for a call and an arrow flies at it
                if (serverResult.equals("ready")) {
                    onServer(server, s -> {
                        ServerLevel overworld = s.overworld();
                        Parasaurolophus parasaurolophus = (Parasaurolophus) overworld.getEntity(dinosaurIds[2]);
                        parasaurolophus.mobInteract(player(s), InteractionHand.MAIN_HAND);
                        check(parasaurolophus.isCalling(), "a right click did not make the parasaurolophus call");
                        // an arrow from the north, straight at its body
                        Arrow arrow = new Arrow(overworld, 36.5, GROUND_Y + 2.0, -18.0, new ItemStack(Items.ARROW), null);
                        arrow.setDeltaMovement(0.0, 0.0, 1.5);
                        overworld.addFreshEntity(arrow);
                        arrowId = arrow.getId();
                        arrowTicks = 0;
                        arrowClosestZ = -Double.MAX_VALUE;
                    });
                    serverResult = "shot";
                    step = 52;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 10_000L, "the parasaurolophus was not ready for another call within 10 seconds: " + serverResult);
                onServer(server, s -> {
                    Parasaurolophus parasaurolophus = (Parasaurolophus) s.overworld().getEntity(dinosaurIds[2]);
                    serverResult = parasaurolophus.isCallReady() ? "ready" : "cooling down, call ticks " + parasaurolophus.getCallTicks();
                });
            }
            case 52 -> {
                // every tick: the arrow comes from the north; while the call lasts it must bounce off
                if (arrowTicks >= 12 && serverResult.startsWith("bounced")) {
                    step = 53;
                    return;
                }
                check(arrowTicks < 60, "the arrow did not bounce off the calling parasaurolophus: " + serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Parasaurolophus parasaurolophus = (Parasaurolophus) overworld.getEntity(dinosaurIds[2]);
                    Entity entity = overworld.getEntity(arrowId);
                    arrowTicks++;
                    if (entity instanceof Arrow arrow) {
                        arrowClosestZ = Math.max(arrowClosestZ, arrow.getZ());
                        double speed = arrow.getDeltaMovement().z;
                        serverResult = "arrow at z " + String.format(java.util.Locale.ROOT, "%.1f", arrow.getZ()) + ", closest z "
                                + String.format(java.util.Locale.ROOT, "%.1f", arrowClosestZ) + ", speed " + String.format(java.util.Locale.ROOT, "%.2f", speed);
                        if (speed < -0.2) {
                            check(arrowClosestZ > -10.0, "the arrow turned around before it reached the parasaurolophus, closest z " + arrowClosestZ);
                            serverResult = "bounced: the arrow turned back at z " + String.format(java.util.Locale.ROOT, "%.1f", arrowClosestZ)
                                    + " and flies north again at " + String.format(java.util.Locale.ROOT, "%.2f", speed) + " blocks per tick; the parasaurolophus still has "
                                    + parasaurolophus.getHealth() + " health";
                        }
                    } else {
                        check(false, "the arrow is gone (stuck in something or picked up) before it bounced, closest z "
                                + String.format(java.util.Locale.ROOT, "%.1f", arrowClosestZ));
                    }
                });
            }
            case 53 -> {
                LOGGER.info("[test] parasaurolophus: {}", serverResult);
                if (eggPhase == 0) {
                    // the scenes are over: all three animals must still be there and healthy (the triceratops took one hit)
                    onServer(server, s -> {
                        for (int i = 0; i < DINOSAURS.length; i++) {
                            LivingEntity dinosaur = (LivingEntity) s.overworld().getEntity(dinosaurIds[i]);
                            check(dinosaur != null && dinosaur.isAlive(), "the " + EntityType.getKey(DINOSAURS[i]) + " of the scenes is gone: "
                                    + (dinosaur == null ? "removed" : "health " + dinosaur.getHealth() + ", last damage " + dinosaur.getLastDamageSource()));
                        }
                        LOGGER.info("[test] after the scenes: " + describeDinosaurHealth(s.overworld()));
                    });
                    // one picture of the two animals that wait in the corner: they must stand there upright and whole
                    eggPhase = 1;
                    teleport(mc, server, -11.5, GROUND_Y, -5.0, YAW_NORTH, 10.0F);
                    mc.options.hideGui = true;
                    pause(server, 12);
                    return;
                }
                eggPhase = 0;
                screenshot(mc, "dino_08_corner.png");
                // 2.5 blocks north of the three spots where the eggs are used
                teleport(mc, server, 30.5, GROUND_Y, 9.0, YAW_SOUTH, 25.0F);
                eggIndex = 0;
                serverResult = "";
                step = 54;
            }
            case 54 -> {
                // every tick: one egg after the other is used on the ground; the dinosaur that appears is the one with
                // an id that was not there before the egg was used
                if (eggIndex == DINOSAURS.length) {
                    step = 56;
                    return;
                }
                EntityType<?> type = DINOSAURS[eggIndex];
                if (eggPhase == 0) {
                    double x = 27.5 + 3.0 * eggIndex;
                    eggTarget = new Vec3(x, GROUND_Y, 11.5);
                    give(mc, 2, new ItemStack(DINOSAUR_EGGS[eggIndex]));
                    select(mc, 2);
                    serverResult = "";
                    onServer(server, s -> {
                        idsBeforeEgg = idsNear(s.overworld(), type, eggTarget, 16.0);
                        serverResult = "noted";
                    });
                    eggPhase = 1;
                    return;
                }
                if (eggPhase == 1) {
                    // only when the server has noted the animals that are there already
                    if (!serverResult.equals("noted")) {
                        return;
                    }
                    BlockHitResult hit = new BlockHitResult(eggTarget, Direction.UP, new BlockPos((int) (eggTarget.x - 0.5), PLATFORM_Y, 11), false);
                    LOGGER.info("[test] {} on the ground: {}", EntityType.getKey(type).getPath(), mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit));
                    dinoStartMillis = System.currentTimeMillis();
                    eggPhase = 2;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 6_000L, "the egg of the " + EntityType.getKey(type) + " did not spawn one within 6 seconds");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Entity newborn = newcomer(overworld, type, eggTarget, 16.0, idsBeforeEgg);
                    if (newborn == null) {
                        return;
                    }
                    LOGGER.info("[test] dinosaur spawn eggs: one {} appeared where the egg was used ({} near before, {} after)",
                            EntityType.getKey(type).getPath(), idsBeforeEgg.size(), dinosaursNear(overworld, type, eggTarget));
                    // the new one goes away again, so that the platform stays tidy
                    newborn.discard();
                    eggIndex++;
                    eggPhase = 0;
                });
            }
            // ---------- the animals of 2.1: the pteranodon, the stegosaurus, the therizinosaurus ----------
            case 56 -> {
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // the stegosaurus for its photo, seen from the front at an angle; the therizinosaurus waits in the corner
                    newcomerIds[1] = spawnDinosaur(overworld, NEWCOMERS[1], NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z, YAW_SOUTH).getId();
                    newcomerIds[2] = spawnDinosaur(overworld, NEWCOMERS[2], DINOSAUR_CORNER[0][0], GROUND_Y, DINOSAUR_CORNER[0][1], YAW_EAST).getId();
                    teleport(s, 1.5, GROUND_Y + 0.5, -5.0);
                    serverResult = "";
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(1.5, GROUND_Y + 2.12, -5.0), new Vec3(NEWCOMER_SPOT.x, GROUND_Y + 1.3, NEWCOMER_SPOT.z));
                pause(server, 25);
                step = 57;
            }
            case 57 -> {
                check(level.getEntity(newcomerIds[1]) instanceof Stegosaurus, "the client did not receive the stegosaurus");
                for (int i = 0; i < NEWCOMERS.length; i++) {
                    check(I18n.exists(NEWCOMERS[i].getDescriptionId()), "no name for " + NEWCOMERS[i].getDescriptionId());
                    check(I18n.exists(NEWCOMER_EGGS[i].getDescriptionId()), "no name for " + NEWCOMER_EGGS[i].getDescriptionId());
                }
                screenshot(mc, "dino_09_stegosaurus.png");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    LOGGER.info("[test] newcomer sizes: {}", describeNewcomerSizes());
                    // the stegosaurus waits in the corner, the therizinosaurus comes into the picture, turned towards the camera
                    place(overworld.getEntity(newcomerIds[1]), DINOSAUR_CORNER[1][0], GROUND_Y, DINOSAUR_CORNER[1][1], YAW_EAST);
                    place(overworld.getEntity(newcomerIds[2]), NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z, YAW_SOUTH + 95.0F);
                    teleport(s, 0.5, GROUND_Y + 0.8, -4.5);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(0.5, GROUND_Y + 2.42, -4.5), new Vec3(NEWCOMER_SPOT.x, GROUND_Y + 1.8, NEWCOMER_SPOT.z));
                pause(server, 12);
                step = 58;
            }
            case 58 -> {
                screenshot(mc, "dino_10_therizinosaurus.png");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // the pteranodon west of the pool, looking at the water; a new one sits two seconds before it takes off
                    newcomerIds[0] = spawnDinosaur(overworld, NEWCOMERS[0], PTERANODON_SPOT.x, GROUND_Y, PTERANODON_SPOT.z, YAW_EAST).getId();
                    for (Vec3 spot : new Vec3[]{new Vec3(41.5, PLATFORM_Y + 0.5, 10.5), new Vec3(43.5, PLATFORM_Y + 0.5, 11.5), new Vec3(44.5, PLATFORM_Y + 0.5, 9.5)}) {
                        Cod cod = EntityType.COD.create(overworld, EntitySpawnReason.COMMAND);
                        check(cod != null, "the cod could not be created");
                        cod.snapTo(spot.x, spot.y, spot.z, 0.0F, 0.0F);
                        overworld.addFreshEntity(cod);
                    }
                    teleport(s, 34.6, GROUND_Y + 0.4, 8.9);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(34.6, GROUND_Y + 2.02, 8.9), new Vec3(PTERANODON_SPOT.x, GROUND_Y + 0.4, PTERANODON_SPOT.z));
                pause(server, 10);
                step = 59;
            }
            case 59 -> {
                check(level.getEntity(newcomerIds[0]) instanceof Pteranodon, "the client did not receive the pteranodon");
                screenshot(mc, "dino_11_pteranodon_ground.png");
                // the camera stays where the picture on the ground was taken, south-west of the pool, and follows the
                // pteranodon from now on, so that every picture has it
                cameraPos = new Vec3(34.6, GROUND_Y + 1.62, 8.9);
                mc.options.hideGui = true;
                shotName = "";
                shotTaken = false;
                flightShotDone = false;
                catchShotDone = false;
                deliveryShotDone = false;
                sawFlying = false;
                sawCarrying = false;
                codDelivered = false;
                catchTicks = 0;
                lastState = "";
                dinoStartMillis = System.currentTimeMillis();
                serverResult = "";
                step = 60;
            }
            case 60 -> {
                // every tick: the pteranodon takes off, circles over the pool, dives at a cod and brings it to the player;
                // three pictures, each asked for on its own: in flight, with the fish in the beak, sitting next to the
                // player after the delivery
                if (!shotName.isEmpty() && !shotTaken) {
                    shotTaken = true;
                    screenshot(mc, shotName);
                    mc.options.hideGui = true;
                    if (shotName.contains("flight")) {
                        flightShotDone = true;
                    } else if (shotName.contains("catch")) {
                        catchShotDone = true;
                    } else {
                        deliveryShotDone = true;
                    }
                    shotName = "";
                    // free for the next picture
                    shotTaken = false;
                }
                if (codDelivered && deliveryShotDone && flightShotDone && catchShotDone) {
                    step = 61;
                    return;
                }
                if (level.getEntity(newcomerIds[0]) instanceof Entity seen) {
                    lookToward(mc, cameraPos, seen.position().add(0.0, 0.3, 0.0));
                }
                check(System.currentTimeMillis() - dinoStartMillis < 120_000L,
                        "the pteranodon did not bring a fish to the player within 2 minutes: " + serverResult + "; flying " + sawFlying + ", carrying " + sawCarrying
                                + ", delivered " + codDelivered + ", pictures " + flightShotDone + " " + catchShotDone + " " + deliveryShotDone);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Pteranodon pteranodon = (Pteranodon) overworld.getEntity(newcomerIds[0]);
                    if (pteranodon.isFlying()) {
                        sawFlying = true;
                    }
                    if (pteranodon.isCarrying()) {
                        sawCarrying = true;
                    }
                    String state = pteranodon.getState().name();
                    if (!state.equals(lastState)) {
                        lastState = state;
                        LOGGER.info("[test] pteranodon {} at {}, carrying {}, {} cod in the pool", state, pteranodon.blockPosition(), pteranodon.isCarrying(), codCount(overworld));
                    }
                    if (!codDelivered) {
                        // the delivery: the fish lies as an item near the player; before that come the pictures of the
                        // catch and of the flight, each once
                        ServerPlayer serverPlayer = player(s);
                        for (Entity entity : overworld.getAllEntities()) {
                            if (entity instanceof ItemEntity item && item.getItem().is(Items.COD) && entity.distanceTo(serverPlayer) < 6.0) {
                                codDelivered = true;
                                deliveryTicks = 0;
                                break;
                            }
                        }
                        if (!codDelivered) {
                            if (!catchShotDone && pteranodon.isCarrying()) {
                                // a few ticks after the catch the wings are spread again, with the fish in the beak
                                if (++catchTicks == 8) {
                                    shotName = "dino_13_pteranodon_catch.png";
                                }
                            } else if (!flightShotDone && pteranodon.isFlying() && pteranodon.getY() > GROUND_Y + 5.0) {
                                // not too close and not too far for the picture
                                double distance = pteranodon.position().distanceTo(cameraPos);
                                if (distance >= 8.0 && distance <= 24.0) {
                                    shotName = "dino_12_pteranodon_flight.png";
                                }
                            }
                        }
                    } else if (!deliveryShotDone && ++deliveryTicks == 10) {
                        // half a second later the wings are folded and the animal sits: the picture of the delivery
                        shotName = "dino_14_pteranodon_delivery.png";
                    }
                    serverResult = "state " + pteranodon.getState() + " at " + pteranodon.blockPosition() + ", carrying " + pteranodon.isCarrying()
                            + ", " + codCount(overworld) + " cod in the pool";
                });
            }
            case 61 -> {
                LOGGER.info("[test] pteranodon: {}", serverResult);
                check(sawFlying, "the pteranodon never took off");
                check(sawCarrying, "the pteranodon caught no fish");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    int cod = codCount(overworld);
                    check(cod == 2, "after the catch the pool holds " + cod + " cod instead of 2");
                    for (Entity entity : overworld.getAllEntities()) {
                        if (entity instanceof ItemEntity item && item.getItem().is(Items.COD)) {
                            item.discard();
                        }
                    }
                    // the stegosaurus faces south; an arrow from the north hits its back and must bounce off the plates
                    place(overworld.getEntity(newcomerIds[1]), NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z, YAW_SOUTH);
                    place(overworld.getEntity(newcomerIds[2]), DINOSAUR_CORNER[2][0], GROUND_Y, DINOSAUR_CORNER[2][1], YAW_EAST);
                    Stegosaurus stegosaurus = (Stegosaurus) overworld.getEntity(newcomerIds[1]);
                    stegosaurusHealthBefore = stegosaurus.getHealth();
                    Arrow arrow = new Arrow(overworld, NEWCOMER_SPOT.x, GROUND_Y + 1.5, -18.0, new ItemStack(Items.ARROW), null);
                    arrow.setDeltaMovement(0.0, 0.0, 1.5);
                    overworld.addFreshEntity(arrow);
                    arrowId = arrow.getId();
                    arrowTicks = 0;
                    arrowClosestZ = -Double.MAX_VALUE;
                    teleport(s, -1.5, GROUND_Y, -6.0);
                });
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(-1.5, GROUND_Y + 1.62, -6.0), new Vec3(NEWCOMER_SPOT.x, GROUND_Y + 1.6, NEWCOMER_SPOT.z - 1.0));
                shotName = "";
                shotTaken = false;
                tailShotDone = false;
                eggPhase = 0;
                dinoStartMillis = System.currentTimeMillis();
                serverResult = "";
                step = 62;
            }
            case 62 -> {
                // every tick, in five phases: the arrow bounces off the plates; a cow behind the stegosaurus strikes it
                // and is thrown back itself; a cow in front of it strikes it and goes free
                if (eggPhase == 0) {
                    if (arrowTicks >= 12 && serverResult.startsWith("bounced")) {
                        eggPhase = 1;
                        return;
                    }
                    check(arrowTicks < 60, "the arrow did not bounce off the stegosaurus: " + serverResult);
                    onServer(server, s -> {
                        ServerLevel overworld = s.overworld();
                        Stegosaurus stegosaurus = (Stegosaurus) overworld.getEntity(newcomerIds[1]);
                        Entity entity = overworld.getEntity(arrowId);
                        arrowTicks++;
                        if (entity instanceof Arrow arrow) {
                            arrowClosestZ = Math.max(arrowClosestZ, arrow.getZ());
                            double speed = arrow.getDeltaMovement().z;
                            serverResult = "arrow at z " + String.format(java.util.Locale.ROOT, "%.1f", arrow.getZ()) + ", closest z "
                                    + String.format(java.util.Locale.ROOT, "%.1f", arrowClosestZ) + ", speed " + String.format(java.util.Locale.ROOT, "%.2f", speed);
                            if (speed < -0.2) {
                                check(arrowClosestZ > -10.5, "the arrow turned around before it reached the stegosaurus, closest z " + arrowClosestZ);
                                check(stegosaurus.getHealth() == stegosaurusHealthBefore,
                                        "the arrow hurt the stegosaurus although it bounced: health " + stegosaurus.getHealth() + " instead of " + stegosaurusHealthBefore);
                                serverResult = "bounced: the arrow turned back at z " + String.format(java.util.Locale.ROOT, "%.1f", arrowClosestZ)
                                        + " and flies north again at " + String.format(java.util.Locale.ROOT, "%.2f", speed) + " blocks per tick; the stegosaurus still has "
                                        + stegosaurus.getHealth() + " health";
                            }
                        } else {
                            check(false, "the arrow is gone (stuck in something or picked up) before it bounced, closest z "
                                    + String.format(java.util.Locale.ROOT, "%.1f", arrowClosestZ));
                        }
                    });
                    return;
                }
                if (eggPhase == 1) {
                    onServer(server, s -> {
                        ServerLevel overworld = s.overworld();
                        // the striker: a cow that never walks by itself, three blocks behind the stegosaurus
                        Cow cow = EntityType.COW.create(overworld, EntitySpawnReason.COMMAND);
                        check(cow != null, "the cow for the stegosaurus could not be created");
                        cow.snapTo(NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z - 3.0, 0.0F, 0.0F);
                        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
                        cow.setHealth(200.0F);
                        clearGoals(cow);
                        overworld.addFreshEntity(cow);
                        strikerId = cow.getId();
                        strikerHealthBefore = cow.getHealth();
                        strikerFastest = 0.0;
                        Stegosaurus stegosaurus = (Stegosaurus) overworld.getEntity(newcomerIds[1]);
                        stegosaurusHealthBefore = stegosaurus.getHealth();
                        check(stegosaurus.hurtServer(overworld, overworld.damageSources().mobAttack(cow), 4.0F), "the stegosaurus could not be hurt from behind");
                        check(stegosaurus.getTailTicks() == Stegosaurus.TAIL_SWING_TICKS, "the tail did not start to sweep for a blow from behind");
                        dinoStartMillis = System.currentTimeMillis();
                    });
                    eggPhase = 2;
                    return;
                }
                if (eggPhase == 2) {
                    // the picture is taken in the middle of the sweep of the tail
                    if (!shotName.isEmpty() && !shotTaken) {
                        shotTaken = true;
                        screenshot(mc, shotName);
                        mc.options.hideGui = true;
                        shotName = "";
                        tailShotDone = true;
                        shotTaken = false;
                    }
                    if (serverResult.startsWith("struck")) {
                        eggPhase = 3;
                        return;
                    }
                    check(System.currentTimeMillis() - dinoStartMillis < 5_000L, "the tail of the stegosaurus did not come to rest: " + serverResult);
                    onServer(server, s -> {
                        ServerLevel overworld = s.overworld();
                        Stegosaurus stegosaurus = (Stegosaurus) overworld.getEntity(newcomerIds[1]);
                        Cow cow = (Cow) overworld.getEntity(strikerId);
                        int tailTicks = stegosaurus.getTailTicks();
                        // after the red flash of the hit is over, while the tail is still far out
                        if (tailTicks <= 10 && tailTicks >= 8 && !tailShotDone) {
                            shotName = "dino_15_stegosaurus_tail.png";
                        }
                        strikerFastest = Math.max(strikerFastest, cow.getDeltaMovement().horizontalDistance());
                        serverResult = "tail ticks " + tailTicks + ", swing " + stegosaurus.getTailSwing(1.0F) + ", stegosaurus health " + stegosaurus.getHealth()
                                + ", cow health " + cow.getHealth() + ", cow speed " + String.format(java.util.Locale.ROOT, "%.2f", cow.getDeltaMovement().horizontalDistance());
                        if (tailTicks == 0 && tailShotDone) {
                            check(Math.abs(stegosaurus.getHealth() - (stegosaurusHealthBefore - 4.0F * Stegosaurus.SIDE_DAMAGE_FACTOR)) < 0.01F,
                                    "a blow from behind took " + (stegosaurusHealthBefore - stegosaurus.getHealth()) + " health from the stegosaurus instead of "
                                            + 4.0F * Stegosaurus.SIDE_DAMAGE_FACTOR);
                            check(Math.abs(cow.getHealth() - (strikerHealthBefore - Stegosaurus.REFLECT_DAMAGE)) < 0.01F,
                                    "the cow that struck from behind lost " + (strikerHealthBefore - cow.getHealth()) + " health instead of " + Stegosaurus.REFLECT_DAMAGE);
                            check(strikerFastest >= 0.3, "the cow that struck from behind was not thrown back: fastest " + strikerFastest);
                            serverResult = "struck: a blow of 4 from behind took " + (stegosaurusHealthBefore - stegosaurus.getHealth()) + " health from the stegosaurus, "
                                    + (strikerHealthBefore - cow.getHealth()) + " from the cow, which flew off at " + String.format(java.util.Locale.ROOT, "%.2f", strikerFastest)
                                    + " blocks per tick; the tail swept to " + stegosaurus.getTailSwing(1.0F);
                        }
                    });
                    return;
                }
                if (eggPhase == 3) {
                    onServer(server, s -> {
                        ServerLevel overworld = s.overworld();
                        Cow cow = (Cow) overworld.getEntity(strikerId);
                        // the same cow, three blocks in front of the stegosaurus now, coming to rest first
                        cow.snapTo(NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z + 3.0, 180.0F, 0.0F);
                        cow.setDeltaMovement(Vec3.ZERO);
                        strikerHealthBefore = cow.getHealth();
                        Stegosaurus stegosaurus = (Stegosaurus) overworld.getEntity(newcomerIds[1]);
                        stegosaurusHealthBefore = stegosaurus.getHealth();
                        check(stegosaurus.hurtServer(overworld, overworld.damageSources().mobAttack(cow), 4.0F), "the stegosaurus could not be hurt from the front");
                        check(stegosaurus.getTailTicks() == 0, "the tail swept for a blow from the front");
                    });
                    eggPhase = 4;
                    return;
                }
                // the result of the blow from the front, then the scene of the therizinosaurus
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Stegosaurus stegosaurus = (Stegosaurus) overworld.getEntity(newcomerIds[1]);
                    Cow cow = (Cow) overworld.getEntity(strikerId);
                    check(Math.abs(stegosaurus.getHealth() - (stegosaurusHealthBefore - 4.0F)) < 0.01F,
                            "a blow from the front took " + (stegosaurusHealthBefore - stegosaurus.getHealth()) + " health from the stegosaurus instead of 4");
                    check(cow.getHealth() == strikerHealthBefore, "the cow that struck from the front lost health: " + (strikerHealthBefore - cow.getHealth()));
                    LOGGER.info("[test] stegosaurus: a blow of 4 from the front took 4 health from the stegosaurus, the cow went free");
                    cow.discard();
                    // the sheep stands south of the spot; the therizinosaurus walks up to it from the spot
                    place(overworld.getEntity(newcomerIds[1]), DINOSAUR_CORNER[1][0], GROUND_Y, DINOSAUR_CORNER[1][1], YAW_EAST);
                    place(overworld.getEntity(newcomerIds[2]), NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z, YAW_SOUTH);
                    Sheep sheep = EntityType.SHEEP.create(overworld, EntitySpawnReason.COMMAND);
                    check(sheep != null, "the sheep could not be created");
                    sheep.snapTo(NEWCOMER_SPOT.x, GROUND_Y, NEWCOMER_SPOT.z + 6.0, 180.0F, 0.0F);
                    sheep.setNoAi(true);
                    overworld.addFreshEntity(sheep);
                    sheepId = sheep.getId();
                    check(!sheep.isSheared() && !sheep.isBaby(), "the sheep for the therizinosaurus has no wool or is a baby");
                });
                LOGGER.info("[test] stegosaurus: {}", serverResult);
                mc.options.hideGui = true;
                lookToward(mc, new Vec3(-1.5, GROUND_Y + 1.62, -6.0), new Vec3(NEWCOMER_SPOT.x, GROUND_Y + 1.8, NEWCOMER_SPOT.z + 3.0));
                shotName = "";
                shotTaken = false;
                shearShotDone = false;
                dinoStartMillis = System.currentTimeMillis();
                serverResult = "";
                step = 63;
            }
            case 63 -> {
                // every tick: the therizinosaurus walks up to the sheep and shears it; the picture shows the sweep of the claws
                if (!shotName.isEmpty() && !shotTaken) {
                    shotTaken = true;
                    screenshot(mc, shotName);
                    mc.options.hideGui = true;
                    shotName = "";
                    shearShotDone = true;
                    shotTaken = false;
                }
                if (serverResult.startsWith("sheared") && shearShotDone) {
                    // 2.5 blocks north of the three spots where the eggs of the newcomers are used
                    teleport(mc, server, 19.5, GROUND_Y, -5.0, YAW_SOUTH, 25.0F);
                    newcomerEggIndex = 0;
                    eggPhase = 0;
                    step = 64;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 30_000L, "the therizinosaurus did not shear the sheep within 30 seconds: " + serverResult);
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Therizinosaurus therizinosaurus = (Therizinosaurus) overworld.getEntity(newcomerIds[2]);
                    Sheep sheep = (Sheep) overworld.getEntity(sheepId);
                    int shearTicks = therizinosaurus.getShearTicks();
                    if (shearTicks <= 14 && shearTicks >= 8 && !shearShotDone) {
                        shotName = "dino_16_therizinosaurus_shearing.png";
                    }
                    int wool = 0;
                    for (Entity entity : overworld.getAllEntities()) {
                        if (entity instanceof ItemEntity item && isWool(item.getItem()) && entity.distanceTo(sheep) < 6.0) {
                            wool++;
                        }
                    }
                    serverResult = "shear ticks " + shearTicks + ", " + String.format(java.util.Locale.ROOT, "%.1f", therizinosaurus.distanceTo(sheep))
                            + " blocks from the sheep, sheared " + sheep.isSheared() + ", " + wool + " wool on the ground";
                    if (sheep.isSheared()) {
                        check(wool >= 1, "the sheep is sheared but no wool lies on the ground: " + wool);
                        serverResult = "sheared: " + wool + " wool lie on the ground, the therizinosaurus stands "
                                + String.format(java.util.Locale.ROOT, "%.1f", therizinosaurus.distanceTo(sheep)) + " blocks from the sheep";
                    }
                });
            }
            case 64 -> {
                // every tick: the eggs of the three newcomers, one after the other, like those of the dinosaurs
                if (newcomerEggIndex == NEWCOMERS.length) {
                    onServer(server, s -> {
                        ServerLevel overworld = s.overworld();
                        for (Entity entity : overworld.getAllEntities()) {
                            if (entity instanceof ItemEntity item && isWool(item.getItem())) {
                                entity.discard();
                            }
                        }
                        Entity sheep = overworld.getEntity(sheepId);
                        if (sheep != null) {
                            sheep.discard();
                        }
                    });
                    step = 65;
                    return;
                }
                EntityType<?> type = NEWCOMERS[newcomerEggIndex];
                if (eggPhase == 0) {
                    double x = 16.5 + 3.0 * newcomerEggIndex;
                    eggTarget = new Vec3(x, GROUND_Y, -2.5);
                    give(mc, 2, new ItemStack(NEWCOMER_EGGS[newcomerEggIndex]));
                    select(mc, 2);
                    serverResult = "";
                    onServer(server, s -> {
                        idsBeforeEgg = idsNear(s.overworld(), type, eggTarget, 16.0);
                        serverResult = "noted";
                    });
                    eggPhase = 1;
                    return;
                }
                if (eggPhase == 1) {
                    // only when the server has noted the animals that are there already
                    if (!serverResult.equals("noted")) {
                        return;
                    }
                    BlockHitResult hit = new BlockHitResult(eggTarget, Direction.UP, new BlockPos((int) (eggTarget.x - 0.5), PLATFORM_Y, -3), false);
                    LOGGER.info("[test] {} on the ground: {}", EntityType.getKey(type).getPath(), mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit));
                    dinoStartMillis = System.currentTimeMillis();
                    eggPhase = 2;
                    return;
                }
                check(System.currentTimeMillis() - dinoStartMillis < 6_000L, "the egg of the " + EntityType.getKey(type) + " did not spawn one within 6 seconds");
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    Entity newborn = newcomer(overworld, type, eggTarget, 16.0, idsBeforeEgg);
                    if (newborn == null) {
                        return;
                    }
                    LOGGER.info("[test] newcomer spawn eggs: one {} appeared where the egg was used", EntityType.getKey(type).getPath());
                    // the new one goes away again, so that the platform stays tidy
                    newborn.discard();
                    newcomerEggIndex++;
                    eggPhase = 0;
                });
            }
            case 65 -> {
                onServer(server, s -> {
                    ServerLevel overworld = s.overworld();
                    // all scenes are over: the six animals must still be there and alive
                    for (int i = 0; i < DINOSAURS.length; i++) {
                        LivingEntity dinosaur = (LivingEntity) overworld.getEntity(dinosaurIds[i]);
                        check(dinosaur != null && dinosaur.isAlive(), "the " + EntityType.getKey(DINOSAURS[i]) + " is gone after the scenes: "
                                + (dinosaur == null ? "removed" : "health " + dinosaur.getHealth() + ", last damage " + dinosaur.getLastDamageSource()));
                    }
                    StringBuilder text = new StringBuilder();
                    for (int i = 0; i < NEWCOMERS.length; i++) {
                        LivingEntity newcomer = (LivingEntity) overworld.getEntity(newcomerIds[i]);
                        check(newcomer != null && newcomer.isAlive(), "the " + EntityType.getKey(NEWCOMERS[i]) + " is gone after the scenes: "
                                + (newcomer == null ? "removed" : "health " + newcomer.getHealth() + ", last damage " + newcomer.getLastDamageSource()));
                        text.append(EntityType.getKey(NEWCOMERS[i]).getPath()).append(" at ").append(newcomer.blockPosition()).append(" with ").append(newcomer.getHealth()).append(" health; ");
                    }
                    LOGGER.info("[test] after all scenes: " + describeDinosaurHealth(s.overworld()) + "; " + text);
                    serverResult = checkLegacyIds(s.overworld());
                });
                step = 66;
            }
            case 66 -> {
                LOGGER.info("[test] old ids: {}", serverResult);
                LOGGER.info("[test] PASSED: natural spawning, spawn rules, all overworld biomes, transparency near a player and after an interaction, "
                        + "apples only, breeding with cooldown, spawn egg, camouflage after being hurt, tongue flicks, "
                        + "lizard colours, lizard climbing over a wall, lizard spawn egg, dinosaur sizes, brachiosaurus eating leaves, "
                        + "triceratops charging, parasaurolophus call and bouncing arrow, dinosaur spawn eggs, "
                        + "pteranodon spawn rule at the pool, pteranodon fishing and bringing the catch to the player, stegosaurus bouncing arrow and "
                        + "reflected blows, therizinosaurus shearing a sheep, newcomer spawn eggs, old ids still load");
                mc.stop();
                step = 67;
            }
            default -> mc.stop();
        }
    }

    // ---------- helpers ----------

    /** Whether the item is a block of wool, whatever its colour. */
    private static boolean isWool(ItemStack stack) {
        return !stack.isEmpty() && Block.byItem(stack.getItem()).defaultBlockState().is(BlockTags.WOOL);
    }

    /** How many cod swim in the pool. */
    private static int codCount(ServerLevel level) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Cod) {
                count++;
            }
        }
        return count;
    }

    /** The two heavy newcomers must be taller and wider than a camel; the hitbox of the pteranodon is only its body. */
    private static String describeNewcomerSizes() {
        EntityDimensions camel = EntityType.CAMEL.getDimensions();
        StringBuilder text = new StringBuilder();
        for (EntityType<?> type : new EntityType<?>[]{NEWCOMERS[1], NEWCOMERS[2]}) {
            EntityDimensions size = type.getDimensions();
            check(size.width() > camel.width() && size.height() > camel.height(),
                    type + " is not bigger than a camel: " + size.width() + " x " + size.height());
            text.append(EntityType.getKey(type).getPath()).append(' ').append(size.width()).append(" x ").append(size.height()).append(", ");
        }
        EntityDimensions flyer = NEWCOMERS[0].getDimensions();
        check(flyer.width() <= 1.5F && flyer.height() <= 1.5F, "the hitbox of the pteranodon is too big for its body: " + flyer.width() + " x " + flyer.height());
        return text + "both bigger than the camel (" + camel.width() + " x " + camel.height() + "); the body of the pteranodon "
                + flyer.width() + " x " + flyer.height();
    }

    /**
     * Runs the world generation spawning of the animals on the platform exactly like the game does it for a new chunk.
     * The biome does not matter: vanilla animals need grass, chameleons spawn everywhere.
     */
    private static String probeNaturalSpawning(ServerLevel level) {
        int chameleons = chameleons(level).size();
        int lizards = lizards(level).size();
        int parasaurolophus = parasaurolophuses(level);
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
        int newParasaurolophus = parasaurolophuses(level) - parasaurolophus;
        int mobs = mobsInPlatform(level) - mobsBefore;
        check(newChameleons > 0, "no chameleon among the " + mobs + " animals that the world generation spawning put on the platform (" + biomeName(level, 0, 0) + ")");
        check(newLizards > 0, "no lizard among the " + mobs + " animals that the world generation spawning put on the platform (" + biomeName(level, 0, 0) + ")");
        check(newParasaurolophus > 0, "no parasaurolophus among the " + mobs + " animals that the world generation spawning put on the platform (" + biomeName(level, 0, 0) + ")");
        return "world generation spawning on the platform: " + newChameleons + " chameleons, " + newLizards + " lizards and " + newParasaurolophus
                + " parasaurolophus among " + mobs + " animals in " + biomeName(level, 0, 0);
    }

    private static int parasaurolophuses(ServerLevel level) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Parasaurolophus) {
                count++;
            }
        }
        return count;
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

    /** A 64 x 32 stone platform at height 200 with free space above, so that the terrain does not matter; a pool lies in its south-east. */
    private static void buildPlatform(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(-16, PLATFORM_Y, -16, 47, PLATFORM_Y, 15)) {
            level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 3);
        }
        for (BlockPos pos : BlockPos.betweenClosed(-16, GROUND_Y, -16, 47, PLATFORM_Y + 20, 15)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        // the pool of the pteranodon: one block deep, six by six, full of source blocks so that it stays; the platform is
        // only one layer thick, so the pool gets a floor of its own
        for (BlockPos pos : BlockPos.betweenClosed(POOL_MIN, POOL_MAX)) {
            level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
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
        // the pteranodon needs water nearby: it settles at the pool, not in the middle of the dry platform
        BlockPos shore = new BlockPos(POOL_MIN.getX() - 1, GROUND_Y, 10);
        check(SpawnPlacements.isSpawnPositionOk(ReptilesAndDinosaursMod.PTERANODON, level, shore), "the spawn position of the pteranodon at the pool is not accepted");
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.PTERANODON, level, EntitySpawnReason.NATURAL, shore, level.getRandom()), "the pteranodon spawn rules fail at the pool by day");
        check(!SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.PTERANODON, level, EntitySpawnReason.NATURAL, stone, level.getRandom()), "the pteranodon spawn rules accept a place without water within " + Pteranodon.WATER_RADIUS + " blocks");
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.STEGOSAURUS, level, EntitySpawnReason.NATURAL, stone, level.getRandom()), "the stegosaurus spawn rules fail above stone by day");
        check(SpawnPlacements.checkSpawnRules(ReptilesAndDinosaursMod.THERIZINOSAURUS, level, EntitySpawnReason.NATURAL, stone, level.getRandom()), "the therizinosaurus spawn rules fail above stone by day");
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

    /**
     * Every biome of the Overworld must have the chameleons, the lizards, the parasaurolophus, the pteranodon and the
     * therizinosaurus, the open biomes (those without a closed forest) also the triceratops, the brachiosaurus and the
     * stegosaurus, and no biome of the Nether or the End any of them.
     */
    private static String describeSpawns(ServerLevel level) {
        HolderLookup<Biome> biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
        int total = 0;
        int overworld = 0;
        int overworldWithChameleons = 0;
        int overworldWithLizards = 0;
        int overworldWithParasaurolophus = 0;
        int overworldWithPteranodon = 0;
        int overworldWithTherizinosaurus = 0;
        int open = 0;
        int openWithTriceratops = 0;
        int openWithBrachiosaurus = 0;
        int openWithStegosaurus = 0;
        int forestedWithBigOnes = 0;
        int outside = 0;
        int outsideWithSpawns = 0;
        List<String> missing = new ArrayList<>();
        for (Holder<Biome> holder : biomes.listElements().toList()) {
            total++;
            boolean chameleons = hasSpawn(holder.value(), ReptilesAndDinosaursMod.CHAMELEON);
            boolean lizards = hasSpawn(holder.value(), ReptilesAndDinosaursMod.LIZARD);
            boolean parasaurolophus = hasSpawn(holder.value(), ReptilesAndDinosaursMod.PARASAUROLOPHUS);
            boolean pteranodon = hasSpawn(holder.value(), ReptilesAndDinosaursMod.PTERANODON);
            boolean therizinosaurus = hasSpawn(holder.value(), ReptilesAndDinosaursMod.THERIZINOSAURUS);
            boolean triceratops = hasSpawn(holder.value(), ReptilesAndDinosaursMod.TRICERATOPS);
            boolean brachiosaurus = hasSpawn(holder.value(), ReptilesAndDinosaursMod.BRACHIOSAURUS);
            boolean stegosaurus = hasSpawn(holder.value(), ReptilesAndDinosaursMod.STEGOSAURUS);
            if (holder.is(BiomeTags.IS_OVERWORLD)) {
                overworld++;
                if (chameleons) {
                    overworldWithChameleons++;
                }
                if (lizards) {
                    overworldWithLizards++;
                }
                if (parasaurolophus) {
                    overworldWithParasaurolophus++;
                }
                if (pteranodon) {
                    overworldWithPteranodon++;
                }
                if (therizinosaurus) {
                    overworldWithTherizinosaurus++;
                }
                boolean forested = holder.is(BiomeTags.IS_FOREST) || holder.is(BiomeTags.IS_JUNGLE) || holder.is(BiomeTags.IS_TAIGA);
                if (forested) {
                    if (triceratops || brachiosaurus || stegosaurus) {
                        forestedWithBigOnes++;
                    }
                } else {
                    open++;
                    if (triceratops) {
                        openWithTriceratops++;
                    }
                    if (brachiosaurus) {
                        openWithBrachiosaurus++;
                    }
                    if (stegosaurus) {
                        openWithStegosaurus++;
                    }
                }
                if (!chameleons || !lizards || !parasaurolophus || !pteranodon || !therizinosaurus) {
                    missing.add(holder.unwrapKey().map(key -> key.identifier().getPath()).orElse("?"));
                }
            } else {
                outside++;
                if (chameleons || lizards || parasaurolophus || triceratops || brachiosaurus || pteranodon || stegosaurus || therizinosaurus) {
                    outsideWithSpawns++;
                }
            }
        }
        check(overworld > 50 && overworldWithChameleons == overworld && overworldWithLizards == overworld && overworldWithParasaurolophus == overworld
                        && overworldWithPteranodon == overworld && overworldWithTherizinosaurus == overworld,
                "only " + overworldWithChameleons + " chameleon, " + overworldWithLizards + " lizard, " + overworldWithParasaurolophus + " parasaurolophus, "
                        + overworldWithPteranodon + " pteranodon and " + overworldWithTherizinosaurus + " therizinosaurus spawns in " + overworld
                        + " overworld biomes, missing " + missing);
        check(open > 0 && openWithTriceratops == open && openWithBrachiosaurus == open && openWithStegosaurus == open && forestedWithBigOnes == 0,
                openWithTriceratops + " triceratops, " + openWithBrachiosaurus + " brachiosaurus and " + openWithStegosaurus + " stegosaurus spawns in " + open
                        + " open overworld biomes, and " + forestedWithBigOnes + " forested biomes have them");
        check(outsideWithSpawns == 0, outsideWithSpawns + " biomes outside the overworld have spawns of the animals");
        return total + " biomes: chameleons, lizards, parasaurolophus, pteranodons and therizinosaurus spawn in all " + overworld
                + " overworld biomes, the triceratops, the brachiosaurus and the stegosaurus in all " + open + " open ones, and in " + outsideWithSpawns + " of "
                + outside + " nether and end biomes spawns nothing";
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
        removeGoals(mob, WaterAvoidingRandomStrollGoal.class);
    }

    private static void removeGoals(Mob mob, Class<?>... types) throws ReflectiveOperationException {
        if (GOAL_SELECTOR == null) {
            GOAL_SELECTOR = Mob.class.getDeclaredField("goalSelector");
            GOAL_SELECTOR.setAccessible(true);
        }

        GoalSelector selector = (GoalSelector) GOAL_SELECTOR.get(mob);
        for (WrappedGoal goal : new ArrayList<>(selector.getAvailableGoals())) {
            for (Class<?> type : types) {
                if (type.isInstance(goal.getGoal())) {
                    selector.removeGoal(goal.getGoal());
                }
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

    /** A dinosaur of the given type at the position, facing north; it does not stroll away by itself. */
    private static Entity spawnDinosaur(ServerLevel level, EntityType<?> type, double x, double y, double z, float yaw) throws ReflectiveOperationException {
        Entity dinosaur = type.create(level, EntitySpawnReason.COMMAND);
        check(dinosaur instanceof Mob, "the entity type could not create " + type);
        // the animals keep the direction they are given: the photos need a known point of view
        dinosaur.snapTo(x, y, z, yaw, 0.0F);
        dinosaur.setYBodyRot(yaw);
        dinosaur.setYHeadRot(yaw);
        level.addFreshEntity(dinosaur);
        removeGoals((Mob) dinosaur, WaterAvoidingRandomStrollGoal.class, LookAtPlayerGoal.class, RandomLookAroundGoal.class);
        return dinosaur;
    }

    /** Moves a dinosaur to a place and turns it there, like a teleport: the photos need known places. */
    private static void place(Entity dinosaur, double x, double y, double z, float yaw) {
        dinosaur.snapTo(x, y, z, yaw, 0.0F);
        dinosaur.setDeltaMovement(Vec3.ZERO);
        dinosaur.setYBodyRot(yaw);
        dinosaur.setYHeadRot(yaw);
        if (dinosaur instanceof Mob mob) {
            // no path is followed any more, and the head looks straight ahead, not where the last goal left it
            mob.getNavigation().stop();
            double radians = Math.toRadians(yaw);
            mob.getLookControl().setLookAt(x - 4.0 * Math.sin(radians), y + mob.getEyeHeight(), z + 4.0 * Math.cos(radians));
        }
    }

    /** Where the three dinosaurs are and how much health they have. */
    private static String describeDinosaurHealth(ServerLevel level) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < DINOSAURS.length; i++) {
            LivingEntity dinosaur = (LivingEntity) level.getEntity(dinosaurIds[i]);
            if (i > 0) {
                text.append("; ");
            }
            text.append(EntityType.getKey(DINOSAURS[i]).getPath()).append(dinosaur == null ? " gone" : " at " + dinosaur.blockPosition() + " with " + dinosaur.getHealth() + " health");
        }
        return text.toString();
    }

    /** Takes away every goal of the mob, so that it only moves when something else moves it. */
    private static void clearGoals(Mob mob) throws ReflectiveOperationException {
        for (String name : List.of("goalSelector", "targetSelector")) {
            java.lang.reflect.Field field = Mob.class.getDeclaredField(name);
            field.setAccessible(true);
            GoalSelector selector = (GoalSelector) field.get(mob);
            for (WrappedGoal goal : new ArrayList<>(selector.getAvailableGoals())) {
                selector.removeGoal(goal.getGoal());
            }
        }
    }

    private static int countLeaves(ServerLevel level) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(LEAVES_MIN, LEAVES_MAX)) {
            if (level.getBlockState(pos).is(Blocks.OAK_LEAVES)) {
                count++;
            }
        }
        return count;
    }

    /** How many entities of the type stand within four blocks of the centre. */
    /** The ids of the animals of a kind near a spot: the animal with an id that is not among them is what a spawn egg added. */
    private static Set<Integer> idsNear(ServerLevel level, EntityType<?> type, Vec3 center, double radiusSquared) {
        Set<Integer> ids = new TreeSet<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity.getType() == type && entity.position().distanceToSqr(center) < radiusSquared) {
                ids.add(entity.getId());
            }
        }
        return ids;
    }

    /** The animal of a kind near a spot that was not there before, or null. */
    private static Entity newcomer(ServerLevel level, EntityType<?> type, Vec3 center, double radiusSquared, Set<Integer> idsBefore) {
        Entity found = null;
        for (Entity entity : level.getAllEntities()) {
            if (entity.getType() == type && entity.position().distanceToSqr(center) < radiusSquared && !idsBefore.contains(entity.getId())) {
                check(found == null, "more than one " + EntityType.getKey(type) + " appeared near " + center);
                found = entity;
            }
        }
        return found;
    }

    private static int dinosaursNear(ServerLevel level, EntityType<?> type, Vec3 center) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity.getType() == type && entity.position().distanceToSqr(center) < 16.0) {
                count++;
            }
        }
        return count;
    }

    /** Every dinosaur must be taller and wider than a camel. */
    private static String describeDinosaurSizes() {
        EntityDimensions camel = EntityType.CAMEL.getDimensions();
        StringBuilder text = new StringBuilder();
        for (EntityType<?> type : DINOSAURS) {
            EntityDimensions size = type.getDimensions();
            check(size.width() > camel.width() && size.height() > camel.height(),
                    type + " is not bigger than a camel: " + size.width() + " x " + size.height());
            text.append(EntityType.getKey(type).getPath()).append(' ').append(size.width()).append(" x ").append(size.height()).append(", ");
        }
        return text + "all bigger than the camel (" + camel.width() + " x " + camel.height() + ")";
    }

    /** The entity as a world saves it, in a tag. */
    private static CompoundTag save(Entity entity) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.level().registryAccess());
        check(entity.save(output), "the entity could not be saved");
        return output.buildResult();
    }

    private static Entity load(ServerLevel level, CompoundTag tag) {
        return EntityType.loadEntityRecursive(tag, level, EntitySpawnReason.LOAD, entity -> entity);
    }

    /**
     * What a world made with Chameleon 1.x contains: animals and eggs with the ids of the old namespace. They must
     * still load, and an id that does not exist any more must be refused, which is what a changed id would do to them.
     */
    private static String checkLegacyIds(ServerLevel level) {
        // the chameleon as it is saved now, with the data of the old version, loads with its camouflage timer
        check(level.getEntity(idA) instanceof Chameleon, "the chameleon A is gone");
        CompoundTag saved = save(level.getEntity(idA));
        String chameleonId = saved.getStringOr("id", "");
        check(chameleonId.equals("chameleon:chameleon"), "a chameleon is saved as " + chameleonId);
        saved.putInt("CamouflageTicks", 77);
        Entity loaded = load(level, saved);
        check(loaded instanceof Chameleon, "the saved chameleon does not load: " + loaded);
        // a lizard as the old jar saved it: the old id and its colour
        saved.putString("id", "chameleon:lizard");
        saved.putInt("variant", 3);
        loaded = load(level, saved);
        check(loaded instanceof Lizard lizard && lizard.getVariant() == 3, "a lizard with the old id does not load with its colour: " + loaded);
        // an id that does not exist any more is refused: such an animal would be lost
        saved.putString("id", "chameleon:gone");
        check(load(level, saved) == null, "an animal with an unknown id must not load");
        // the two eggs: saved with the old id, they load again as the same eggs
        List<String> eggs = new ArrayList<>();
        for (ItemStack stack : List.of(new ItemStack(ReptilesAndDinosaursMod.CHAMELEON_SPAWN_EGG), new ItemStack(ReptilesAndDinosaursMod.LIZARD_SPAWN_EGG))) {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            output.store("item", ItemStack.CODEC, stack);
            CompoundTag tag = output.buildResult().getCompoundOrEmpty("item");
            String id = tag.getStringOr("id", "");
            ItemStack parsed = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(ItemStack.EMPTY);
            check(id.startsWith("chameleon:") && parsed.getItem() == stack.getItem() && SpawnEggItem.getType(parsed) == SpawnEggItem.getType(stack),
                    "the egg saved as " + id + " does not load again as the same egg");
            eggs.add(id);
        }
        return "the chameleon (chameleon:chameleon) and a lizard (chameleon:lizard, colour " + 3 + ") load with their old ids, the eggs "
                + eggs + " as well; an unknown id is refused";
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

    /**
     * Teleports the player on the server and turns the camera on the client. The server side moves only: the client
     * follows when its next movement packet is far off and gets corrected. A real /tp would move the client at once,
     * and with it the old scenes (the breeding, for one) — so they keep this behaviour.
     */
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

    /** Turns the camera from where the player is about to stand towards a point in the world. */
    private static void lookToward(Minecraft mc, Vec3 from, Vec3 to) {
        Vec3 direction = to.subtract(from);
        // the view vector of the game is (-sin(yaw), .., cos(yaw)): yaw 0 looks south, 90 west, 180 north
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
        look(mc, yaw, pitch);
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
        mc.options.hideGui = false;
    }
}
