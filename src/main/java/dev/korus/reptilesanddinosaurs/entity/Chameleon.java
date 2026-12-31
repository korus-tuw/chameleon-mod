package dev.korus.reptilesanddinosaurs.entity;

import dev.korus.reptilesanddinosaurs.ReptilesAndDinosaursMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * A small lizard that feels safe as long as nobody is near. Like cats, two chameleons that were fed go looking for
 * each other and get a baby; the food is apples. From time to time it shoots its tongue out far, like chameleons do.
 */
public class Chameleon extends Animal {
    /** Players closer than this (in blocks) make the chameleon camouflage itself. */
    public static final float CAMOUFLAGE_RADIUS = 4.0F;
    /** How long a chameleon stays transparent after a player interacted with it or hurt it. */
    public static final int INTERACTION_CAMOUFLAGE_TICKS = 20 * 5;
    /** Opacity while camouflaged: 1 is fully visible, 0 would be invisible. */
    public static final float CAMOUFLAGE_ALPHA = 0.15F;
    /** Opacity change per tick, so that fading in and out takes about half a second. */
    private static final float FADE_PER_TICK = 0.075F;

    /** No flick is running; otherwise the tick of the running flick, see {@link #tongueCurve(int)}. */
    public static final int TONGUE_IDLE = -1;
    /** Length of one flick in ticks: three to shoot the tongue out, four to hold it, four to pull it back. */
    public static final int TONGUE_FLICK_TICKS = 12;
    /** How long a chameleon waits between two flicks, picked at random. */
    public static final int TONGUE_MIN_INTERVAL_TICKS = 20 * 4;
    public static final int TONGUE_MAX_INTERVAL_TICKS = 20 * 12;

    private static final EntityDataAccessor<Boolean> DATA_CAMOUFLAGED = SynchedEntityData.defineId(Chameleon.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_TONGUE_TICK = SynchedEntityData.defineId(Chameleon.class, EntityDataSerializers.INT);

    /** Server only: remaining ticks of the camouflage caused by an interaction. */
    private int camouflageTicks;
    /** Server only: the tick of the running flick and the ticks left until the next one. */
    private int tongueAnim = TONGUE_IDLE;
    private int tongueCooldown = 20 * 2;
    /** Client only: how far the tongue is out now and how far it was one tick ago, interpolated while rendering. */
    private float tongueExtension;
    private float previousTongueExtension;
    /** Client only: current and previous opacity, interpolated while rendering. */
    private float camouflageAlpha = 1.0F;
    private float previousCamouflageAlpha = 1.0F;

    public Chameleon(EntityType<? extends Chameleon> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.3F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        this.goalSelector.addGoal(2, new Chameleon.ChameleonTemptGoal(this, 0.6, stack -> stack.is(Items.APPLE), true));
        this.goalSelector.addGoal(3, new BreedGoal(this, 0.8));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_CAMOUFLAGED, false);
        entityData.define(DATA_TONGUE_TICK, TONGUE_IDLE);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.previousCamouflageAlpha = this.camouflageAlpha;
            this.camouflageAlpha = Mth.approach(this.camouflageAlpha, this.isCamouflaged() ? CAMOUFLAGE_ALPHA : 1.0F, FADE_PER_TICK);
            this.previousTongueExtension = this.tongueExtension;
            this.tongueExtension = tongueCurve(this.entityData.get(DATA_TONGUE_TICK));
        } else {
            if (this.camouflageTicks > 0) {
                this.camouflageTicks--;
            }

            boolean playerNear = this.level().getNearestPlayer(this, CAMOUFLAGE_RADIUS) != null;
            this.entityData.set(DATA_CAMOUFLAGED, playerNear || this.camouflageTicks > 0);
            this.tickTongue();
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        InteractionResult result = super.interact(player, hand, location);
        if (!this.level().isClientSide()) {
            // any right click counts, also with an empty hand or an item that does nothing
            this.camouflageTicks = INTERACTION_CAMOUFLAGE_TICKS;
        }

        return result;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) {
            this.camouflageTicks = INTERACTION_CAMOUFLAGE_TICKS;
        }

        return hurt;
    }

    /** True while the chameleon is or becomes transparent, on both sides. */
    public boolean isCamouflaged() {
        return this.entityData.get(DATA_CAMOUFLAGED);
    }

    /** The opacity for the current frame: 1 is fully visible, {@link #CAMOUFLAGE_ALPHA} while camouflaged. */
    public float getCamouflageAlpha(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousCamouflageAlpha, this.camouflageAlpha);
    }

    // ---------- the tongue ----------

    /** The ticks are counted on the server, so that every player sees and hears a flick at the same moment. */
    private void tickTongue() {
        if (this.tongueAnim == TONGUE_IDLE) {
            if (--this.tongueCooldown <= 0 && this.isAlive()) {
                this.startTongueFlick();
                return;
            }
        } else if (++this.tongueAnim >= TONGUE_FLICK_TICKS) {
            this.tongueAnim = TONGUE_IDLE;
            this.tongueCooldown = TONGUE_MIN_INTERVAL_TICKS
                    + this.random.nextInt(TONGUE_MAX_INTERVAL_TICKS - TONGUE_MIN_INTERVAL_TICKS + 1);
        }

        this.entityData.set(DATA_TONGUE_TICK, this.tongueAnim);
    }

    /** Shoots the tongue out now, unless it is already out. Only for the server side. */
    public void startTongueFlick() {
        if (this.level().isClientSide() || this.tongueAnim != TONGUE_IDLE) {
            return;
        }

        this.tongueAnim = 0;
        this.entityData.set(DATA_TONGUE_TICK, 0);
        this.playSound(SoundEvents.FROG_TONGUE, 0.4F, this.getVoicePitch() * 1.4F);
    }

    /**
     * How far the tongue is out at the given tick of a flick: 0 is pulled in, 1 is fully out. It shoots out within
     * three ticks, stays out for four and is pulled back during the last four.
     */
    public static float tongueCurve(int tick) {
        if (tick < 0) {
            return 0.0F;
        } else if (tick <= 3) {
            float progress = tick / 3.0F;
            return 1.0F - (1.0F - progress) * (1.0F - progress);
        } else if (tick <= 7) {
            return 1.0F;
        } else {
            return Math.max(1.0F - (tick - 7) / (float) (TONGUE_FLICK_TICKS - 8), 0.0F);
        }
    }

    /** How far the tongue is out in the current frame (0 to 1), on the client side. */
    public float getTongueExtension(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousTongueExtension, this.tongueExtension);
    }

    // ---------- breeding, the same way as cats ----------

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.APPLE);
    }

    @Override
    public @Nullable Chameleon getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return ReptilesAndDinosaursMod.CHAMELEON.create(level, EntitySpawnReason.BREEDING);
    }

    @Override
    protected void playEatingSound() {
        this.playSound(SoundEvents.GENERIC_EAT.value(), 1.0F, this.getVoicePitch());
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.TURTLE_AMBIENT_LAND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        // turtle sounds are much too deep for such a small animal
        return super.getVoicePitch() * 1.4F;
    }

    // ---------- spawning ----------

    /**
     * Chameleons spawn on every solid surface, not only on grass like the other animals, so that they also appear in
     * deserts, on stone and in mushroom fields. Like all animals they need light.
     */
    public static boolean checkChameleonSpawnRules(
            EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random
    ) {
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        boolean brightEnough = EntitySpawnReason.ignoresLightRequirements(spawnReason) || level.getRawBrightness(pos, 0) > 8;
        return brightEnough && ground.isFaceSturdy(level, below, Direction.UP);
    }

    // ---------- saving: the camouflage after an interaction survives a reload ----------

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("CamouflageTicks", this.camouflageTicks);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.camouflageTicks = input.getIntOr("CamouflageTicks", 0);
    }

    /**
     * Cats that were fed go looking for a partner even when their owner still holds food. Without this the goal
     * "follow the player with the apple" would always come before the breeding, because it has the higher priority.
     */
    private static class ChameleonTemptGoal extends TemptGoal {
        private final Animal mob;

        private ChameleonTemptGoal(Chameleon mob, double speedModifier, Predicate<ItemStack> items, boolean canScare) {
            super(mob, speedModifier, items, canScare);
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            return !this.mob.isInLove() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.mob.isInLove() && super.canContinueToUse();
        }
    }
}
