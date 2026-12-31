package dev.korus.reptilesanddinosaurs.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A small lizard that comes in six colours and climbs walls and obstacles like a spider: as soon as it walks against
 * a wall it creeps upwards. Lizards cannot be fed or bred.
 */
public class Lizard extends Animal {
    /** The colours a lizard can have; the client draws {@code textures/entity/lizard/<name>.png} for each of them. */
    public static final List<String> VARIANTS = List.of("green", "sand", "blue", "orange", "gray", "red");
    /** The colour of a lizard that was not given one yet. */
    public static final int NO_VARIANT = -1;

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(Lizard.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(Lizard.class, EntityDataSerializers.BOOLEAN);

    public Lizard(EntityType<? extends Lizard> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.MOVEMENT_SPEED, 0.32F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        // like spiders: the paths of a lizard may lead up a wall
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_VARIANT, NO_VARIANT);
        entityData.define(DATA_CLIMBING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }

        // The flag is synced instead of returning the collision directly, so that the server and every client agree
        // on whether the lizard hangs on a wall; the spider does the same.
        this.entityData.set(DATA_CLIMBING, this.horizontalCollision);
        if (this.getVariant() == NO_VARIANT) {
            // for example after /summon without a colour
            this.setVariant(this.random.nextInt(VARIANTS.size()));
        }
    }

    @Override
    public boolean onClimbable() {
        return this.entityData.get(DATA_CLIMBING);
    }

    @Override
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData
    ) {
        if (this.getVariant() == NO_VARIANT) {
            this.setVariant(level.getRandom().nextInt(VARIANTS.size()));
        }

        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    /** The colour of the lizard, an index into {@link #VARIANTS}; {@link #NO_VARIANT} until one was picked. */
    public int getVariant() {
        int variant = this.entityData.get(DATA_VARIANT);
        return variant >= 0 && variant < VARIANTS.size() ? variant : NO_VARIANT;
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, variant >= 0 && variant < VARIANTS.size() ? variant : NO_VARIANT);
    }

    // ---------- lizards do not breed ----------

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.AXOLOTL_IDLE_AIR;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AXOLOTL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AXOLOTL_DEATH;
    }

    @Override
    public float getVoicePitch() {
        // a lizard is much smaller than an axolotl
        return super.getVoicePitch() * 1.8F;
    }

    // ---------- saving ----------

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("variant", this.getVariant());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setVariant(input.getIntOr("variant", NO_VARIANT));
    }
}
