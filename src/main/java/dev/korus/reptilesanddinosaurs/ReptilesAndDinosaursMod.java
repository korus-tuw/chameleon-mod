package dev.korus.reptilesanddinosaurs;

import dev.korus.reptilesanddinosaurs.entity.Chameleon;
import dev.korus.reptilesanddinosaurs.entity.Lizard;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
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

    private static final ResourceKey<EntityType<?>> CHAMELEON_KEY = ResourceKey.create(Registries.ENTITY_TYPE, legacyId("chameleon"));
    private static final ResourceKey<EntityType<?>> LIZARD_KEY = ResourceKey.create(Registries.ENTITY_TYPE, legacyId("lizard"));
    private static final ResourceKey<Item> CHAMELEON_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, legacyId("chameleon_spawn_egg"));
    private static final ResourceKey<Item> LIZARD_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, legacyId("lizard_spawn_egg"));
    private static final ResourceKey<CreativeModeTab> SPAWN_EGGS_TAB =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("spawn_eggs"));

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
    public static final Item CHAMELEON_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, CHAMELEON_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(CHAMELEON_SPAWN_EGG_KEY).spawnEgg(CHAMELEON)));
    public static final Item LIZARD_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, LIZARD_SPAWN_EGG_KEY,
            new SpawnEggItem(new Item.Properties().setId(LIZARD_SPAWN_EGG_KEY).spawnEgg(LIZARD)));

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

        CreativeModeTabEvents.modifyOutputEvent(SPAWN_EGGS_TAB).register(output -> {
            output.accept(new ItemStack(CHAMELEON_SPAWN_EGG));
            output.accept(new ItemStack(LIZARD_SPAWN_EGG));
        });

        LOGGER.info("Reptiles and Dinosaurs initialised");
    }
}
