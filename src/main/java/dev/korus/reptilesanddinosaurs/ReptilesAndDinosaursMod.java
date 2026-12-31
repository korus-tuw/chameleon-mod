package dev.korus.reptilesanddinosaurs;

import dev.korus.reptilesanddinosaurs.entity.Chameleon;
import dev.korus.reptilesanddinosaurs.entity.Lizard;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Brachiosaurus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Parasaurolophus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Pteranodon;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Stegosaurus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Therizinosaurus;
import dev.korus.reptilesanddinosaurs.entity.dinosaur.Triceratops;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Predicate;

public final class ReptilesAndDinosaursMod implements ModInitializer {
    public static final String MOD_ID = "reptiles-and-dinosaurs";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * The mod used to be called "chameleon", and the chameleon and the lizard still have the ids of that time. Ids are
     * what a world saves, so they must never change: otherwise the animals of existing worlds would not be found any
     * more. Their item models and textures stay in the folder of this namespace for the same reason.
     */
    private static final String LEGACY_NAMESPACE = "chameleon";

    /**
     * How often a spawn attempt of the creature category picks the animal compared with the other animals of the biome
     * (sheep 12, pig 10, cow 8), and how many appear at once.
     */
    private static final int CHAMELEON_SPAWN_WEIGHT = 8;
    private static final int CHAMELEON_SPAWN_MIN_GROUP = 1;
    private static final int CHAMELEON_SPAWN_MAX_GROUP = 3;
    private static final int LIZARD_SPAWN_WEIGHT = 6;
    private static final int LIZARD_SPAWN_MIN_GROUP = 1;
    private static final int LIZARD_SPAWN_MAX_GROUP = 2;
    /** The dinosaurs are rare on purpose: they are meant to be an encounter, not livestock. */
    private static final int TRICERATOPS_SPAWN_WEIGHT = 2;
    private static final int TRICERATOPS_SPAWN_MIN_GROUP = 1;
    private static final int TRICERATOPS_SPAWN_MAX_GROUP = 2;
    private static final int PARASAUROLOPHUS_SPAWN_WEIGHT = 4;
    private static final int PARASAUROLOPHUS_SPAWN_MIN_GROUP = 1;
    private static final int PARASAUROLOPHUS_SPAWN_MAX_GROUP = 3;
    private static final int BRACHIOSAURUS_SPAWN_WEIGHT = 1;
    private static final int BRACHIOSAURUS_SPAWN_MIN_GROUP = 1;
    private static final int BRACHIOSAURUS_SPAWN_MAX_GROUP = 1;
    private static final int PTERANODON_SPAWN_WEIGHT = 3;
    private static final int PTERANODON_SPAWN_MIN_GROUP = 1;
    private static final int PTERANODON_SPAWN_MAX_GROUP = 2;
    private static final int STEGOSAURUS_SPAWN_WEIGHT = 2;
    private static final int STEGOSAURUS_SPAWN_MIN_GROUP = 1;
    private static final int STEGOSAURUS_SPAWN_MAX_GROUP = 2;
    private static final int THERIZINOSAURUS_SPAWN_WEIGHT = 2;
    private static final int THERIZINOSAURUS_SPAWN_MIN_GROUP = 1;
    private static final int THERIZINOSAURUS_SPAWN_MAX_GROUP = 2;

    private static final ResourceKey<EntityType<?>> CHAMELEON_KEY = ResourceKey.create(Registries.ENTITY_TYPE, legacyId("chameleon"));
    private static final ResourceKey<EntityType<?>> LIZARD_KEY = ResourceKey.create(Registries.ENTITY_TYPE, legacyId("lizard"));
    private static final ResourceKey<Item> CHAMELEON_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, legacyId("chameleon_spawn_egg"));
    private static final ResourceKey<Item> LIZARD_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, legacyId("lizard_spawn_egg"));
    private static final ResourceKey<EntityType<?>> TRICERATOPS_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("triceratops"));
    private static final ResourceKey<EntityType<?>> BRACHIOSAURUS_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("brachiosaurus"));
    private static final ResourceKey<EntityType<?>> PARASAUROLOPHUS_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("parasaurolophus"));
    private static final ResourceKey<Item> TRICERATOPS_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("triceratops_spawn_egg"));
    private static final ResourceKey<Item> BRACHIOSAURUS_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("brachiosaurus_spawn_egg"));
    private static final ResourceKey<Item> PARASAUROLOPHUS_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("parasaurolophus_spawn_egg"));
    private static final ResourceKey<EntityType<?>> PTERANODON_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("pteranodon"));
    private static final ResourceKey<EntityType<?>> STEGOSAURUS_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("stegosaurus"));
    private static final ResourceKey<EntityType<?>> THERIZINOSAURUS_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("therizinosaurus"));
    private static final ResourceKey<Item> PTERANODON_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("pteranodon_spawn_egg"));
    private static final ResourceKey<Item> STEGOSAURUS_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("stegosaurus_spawn_egg"));
    private static final ResourceKey<Item> THERIZINOSAURUS_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, id("therizinosaurus_spawn_egg"));
    private static final ResourceKey<CreativeModeTab> SPAWN_EGGS_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs"));

    /** Biomes with room for the biggest animals: everything of the Overworld except the forests, jungles and taigas. */
    private static final Predicate<BiomeSelectionContext> FORESTS = BiomeSelectors.tag(BiomeTags.IS_FOREST)
            .or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE))
            .or(BiomeSelectors.tag(BiomeTags.IS_TAIGA));
    private static final Predicate<BiomeSelectionContext> OPEN_BIOMES = BiomeSelectors.foundInOverworld().and(FORESTS.negate());

    public static final EntityType<Chameleon> CHAMELEON = Registry.register(BuiltInRegistries.ENTITY_TYPE, CHAMELEON_KEY,
            FabricEntityType.Builder.createMob(Chameleon::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Chameleon::createAttributes))
                    .sized(0.6F, 0.6F)
                    .eyeHeight(0.45F)
                    .build(CHAMELEON_KEY));
    public static final EntityType<Lizard> LIZARD = Registry.register(BuiltInRegistries.ENTITY_TYPE, LIZARD_KEY,
            FabricEntityType.Builder.createMob(Lizard::new, MobCategory.CREATURE, mob -> mob
                            // the same rules as for chameleons: any solid surface and light
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Lizard::createAttributes))
                    .sized(0.6F, 0.4F)
                    .eyeHeight(0.3F)
                    .build(LIZARD_KEY));
    // every dinosaur is bigger than a camel (1.7 wide, 2.375 high); the big ones are seen from further away
    public static final EntityType<Triceratops> TRICERATOPS = Registry.register(BuiltInRegistries.ENTITY_TYPE, TRICERATOPS_KEY,
            FabricEntityType.Builder.createMob(Triceratops::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Triceratops::createAttributes))
                    .sized(2.2F, 2.5F)
                    .eyeHeight(2.1F)
                    .clientTrackingRange(10)
                    .build(TRICERATOPS_KEY));
    public static final EntityType<Brachiosaurus> BRACHIOSAURUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, BRACHIOSAURUS_KEY,
            FabricEntityType.Builder.createMob(Brachiosaurus::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Brachiosaurus::createAttributes))
                    .sized(2.8F, 4.5F)
                    .eyeHeight(3.8F)
                    .clientTrackingRange(10)
                    .build(BRACHIOSAURUS_KEY));
    public static final EntityType<Parasaurolophus> PARASAUROLOPHUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, PARASAUROLOPHUS_KEY,
            FabricEntityType.Builder.createMob(Parasaurolophus::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Parasaurolophus::createAttributes))
                    .sized(1.8F, 3.2F)
                    .eyeHeight(2.6F)
                    .clientTrackingRange(10)
                    .build(PARASAUROLOPHUS_KEY));
    // the pteranodon is a flyer: its body is smaller than a camel's, its wings are far wider than the hitbox
    public static final EntityType<Pteranodon> PTERANODON = Registry.register(BuiltInRegistries.ENTITY_TYPE, PTERANODON_KEY,
            FabricEntityType.Builder.createMob(Pteranodon::new, MobCategory.CREATURE, mob -> mob
                            // like the chameleon, but it only settles near water: it lives on fish
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Pteranodon::checkPteranodonSpawnRules)
                            .defaultAttributes(Pteranodon::createAttributes))
                    .sized(1.2F, 0.9F)
                    .eyeHeight(0.6F)
                    .clientTrackingRange(10)
                    .build(PTERANODON_KEY));
    public static final EntityType<Stegosaurus> STEGOSAURUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, STEGOSAURUS_KEY,
            FabricEntityType.Builder.createMob(Stegosaurus::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Stegosaurus::createAttributes))
                    .sized(1.9F, 2.8F)
                    .eyeHeight(2.0F)
                    .clientTrackingRange(10)
                    .build(STEGOSAURUS_KEY));
    public static final EntityType<Therizinosaurus> THERIZINOSAURUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, THERIZINOSAURUS_KEY,
            FabricEntityType.Builder.createMob(Therizinosaurus::new, MobCategory.CREATURE, mob -> mob
                            .spawnPlacement(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Chameleon::checkChameleonSpawnRules)
                            .defaultAttributes(Therizinosaurus::createAttributes))
                    .sized(1.8F, 3.4F)
                    .eyeHeight(2.9F)
                    .clientTrackingRange(10)
                    .build(THERIZINOSAURUS_KEY));

    public static final Item CHAMELEON_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, CHAMELEON_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(CHAMELEON_SPAWN_EGG_KEY).spawnEgg(CHAMELEON)));
    public static final Item LIZARD_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, LIZARD_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(LIZARD_SPAWN_EGG_KEY).spawnEgg(LIZARD)));
    public static final Item TRICERATOPS_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, TRICERATOPS_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(TRICERATOPS_SPAWN_EGG_KEY).spawnEgg(TRICERATOPS)));
    public static final Item BRACHIOSAURUS_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, BRACHIOSAURUS_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(BRACHIOSAURUS_SPAWN_EGG_KEY).spawnEgg(BRACHIOSAURUS)));
    public static final Item PARASAUROLOPHUS_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, PARASAUROLOPHUS_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(PARASAUROLOPHUS_SPAWN_EGG_KEY).spawnEgg(PARASAUROLOPHUS)));
    public static final Item PTERANODON_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, PTERANODON_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(PTERANODON_SPAWN_EGG_KEY).spawnEgg(PTERANODON)));
    public static final Item STEGOSAURUS_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, STEGOSAURUS_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(STEGOSAURUS_SPAWN_EGG_KEY).spawnEgg(STEGOSAURUS)));
    public static final Item THERIZINOSAURUS_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, THERIZINOSAURUS_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(THERIZINOSAURUS_SPAWN_EGG_KEY).spawnEgg(THERIZINOSAURUS)));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    /** An id from the time before the rename; see {@link #LEGACY_NAMESPACE}. */
    private static Identifier legacyId(String path) {
        return Identifier.fromNamespaceAndPath(LEGACY_NAMESPACE, path);
    }

    @Override
    public void onInitialize() {
        // Chameleons and lizards live in every biome of the Overworld, also in those without grass such as deserts.
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.CREATURE,
                CHAMELEON, CHAMELEON_SPAWN_WEIGHT, CHAMELEON_SPAWN_MIN_GROUP, CHAMELEON_SPAWN_MAX_GROUP);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.CREATURE,
                LIZARD, LIZARD_SPAWN_WEIGHT, LIZARD_SPAWN_MIN_GROUP, LIZARD_SPAWN_MAX_GROUP);
        // The parasaurolophus gets around everywhere; the triceratops and the brachiosaurus need open country.
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.CREATURE,
                PARASAUROLOPHUS, PARASAUROLOPHUS_SPAWN_WEIGHT, PARASAUROLOPHUS_SPAWN_MIN_GROUP, PARASAUROLOPHUS_SPAWN_MAX_GROUP);
        BiomeModifications.addSpawn(OPEN_BIOMES, MobCategory.CREATURE,
                TRICERATOPS, TRICERATOPS_SPAWN_WEIGHT, TRICERATOPS_SPAWN_MIN_GROUP, TRICERATOPS_SPAWN_MAX_GROUP);
        BiomeModifications.addSpawn(OPEN_BIOMES, MobCategory.CREATURE,
                BRACHIOSAURUS, BRACHIOSAURUS_SPAWN_WEIGHT, BRACHIOSAURUS_SPAWN_MIN_GROUP, BRACHIOSAURUS_SPAWN_MAX_GROUP);
        // The pteranodon gets around everywhere there is water (its spawn rule asks for it), so does the therizinosaurus;
        // the stegosaurus needs open country like the other heavy ones.
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.CREATURE,
                PTERANODON, PTERANODON_SPAWN_WEIGHT, PTERANODON_SPAWN_MIN_GROUP, PTERANODON_SPAWN_MAX_GROUP);
        BiomeModifications.addSpawn(OPEN_BIOMES, MobCategory.CREATURE,
                STEGOSAURUS, STEGOSAURUS_SPAWN_WEIGHT, STEGOSAURUS_SPAWN_MIN_GROUP, STEGOSAURUS_SPAWN_MAX_GROUP);
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.CREATURE,
                THERIZINOSAURUS, THERIZINOSAURUS_SPAWN_WEIGHT, THERIZINOSAURUS_SPAWN_MIN_GROUP, THERIZINOSAURUS_SPAWN_MAX_GROUP);

        CreativeModeTabEvents.modifyOutputEvent(SPAWN_EGGS_TAB).register(output -> {
            output.accept(new ItemStack(CHAMELEON_SPAWN_EGG));
            output.accept(new ItemStack(LIZARD_SPAWN_EGG));
            output.accept(new ItemStack(TRICERATOPS_SPAWN_EGG));
            output.accept(new ItemStack(BRACHIOSAURUS_SPAWN_EGG));
            output.accept(new ItemStack(PARASAUROLOPHUS_SPAWN_EGG));
            output.accept(new ItemStack(PTERANODON_SPAWN_EGG));
            output.accept(new ItemStack(STEGOSAURUS_SPAWN_EGG));
            output.accept(new ItemStack(THERIZINOSAURUS_SPAWN_EGG));
        });

        LOGGER.info("Reptiles and Dinosaurs initialised");
    }
}
