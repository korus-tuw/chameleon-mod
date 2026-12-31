package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A plant eater the size of a car, peaceful as long as nobody touches it. Whoever hurts it gets charged: the
 * triceratops lowers its horns, runs twice as fast as it walks and throws its victim far. Like the polar bear it
 * stays angry for a while and forgets the attacker afterwards.
 */
public class Triceratops extends Dinosaur implements NeutralMob {
    /** How much faster a charging triceratops is than a strolling one (a factor on its own speed). */
    public static final double CHARGE_SPEED = 2.0;
    /** The damage of one hit and how far the hit throws the victim, on top of the ordinary attack knockback. */
    public static final float CHARGE_DAMAGE = 8.0F;
    public static final double CHARGE_KNOCKBACK = 2.0;

    private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(Triceratops.class, EntityDataSerializers.BOOLEAN);

    private long persistentAngerEndTime;
    private @Nullable EntityReference<LivingEntity> persistentAngerTarget;
    /** Server only: ticks until the next puff of dust under the feet of a charging triceratops. */
    private int dustTicks;
    /** Client only: how far the head is lowered now and one tick ago, interpolated while rendering. */
    private float charge;
    private float previousCharge;

    public Triceratops(EntityType<? extends Triceratops> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dinosaur.dinosaurAttributes(1.0, 0.6)
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 28.0)
                .add(Attributes.ATTACK_DAMAGE, CHARGE_DAMAGE);
    }

    @Override
    protected void registerGoals() {
        this.addIdleGoals(0.8);
        this.goalSelector.addGoal(1, new ChargeGoal());
        // whoever hurts one triceratops has the whole herd against it
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_CHARGING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // the head goes down and comes back up smoothly
            this.previousCharge = this.charge;
            this.charge = Mth.approach(this.charge, this.isCharging() ? 1.0F : 0.0F, 0.1F);
            return;
        }

        this.updatePersistentAnger((ServerLevel) this.level(), true);
        if (this.isCharging() && this.getDeltaMovement().horizontalDistanceSqr() > 0.004 && --this.dustTicks <= 0) {
            this.dustTicks = 3;
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.POOF,
                    this.getX(), this.getY() + 0.2, this.getZ(), 3, 0.6, 0.05, 0.6, 0.02);
        }
    }

    /** True while the triceratops runs at its target; the client lowers the head for it. */
    public boolean isCharging() {
        return this.entityData.get(DATA_CHARGING);
    }

    /** How far the head is lowered for the charge in the current frame, 0 to 1, on the client side. */
    public float getChargeAmount(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousCharge, this.charge);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt && target instanceof LivingEntity living) {
            // the charge throws much further than an ordinary hit of the game
            living.knockback(CHARGE_KNOCKBACK, Math.sin(this.getYRot() * Mth.DEG_TO_RAD), -Math.cos(this.getYRot() * Mth.DEG_TO_RAD));
            living.hurtMarked = true;
        }

        return hurt;
    }

    @Override
    protected void playAttackSound() {
        this.playSound(SoundEvents.RAVAGER_ATTACK, 1.0F, 0.8F);
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POLAR_BEAR_DEATH;
    }

    // ---------- anger, saved like that of the polar bear ----------

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.readPersistentAngerSaveData(this.level(), input);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        this.addPersistentAngerSaveData(output);
    }

    @Override
    public void startPersistentAngerTimer() {
        this.setTimeToRemainAngry(PERSISTENT_ANGER_TIME.sample(this.random));
    }

    @Override
    public void setPersistentAngerEndTime(long endTime) {
        this.persistentAngerEndTime = endTime;
    }

    @Override
    public long getPersistentAngerEndTime() {
        return this.persistentAngerEndTime;
    }

    @Override
    public void setPersistentAngerTarget(final @Nullable EntityReference<LivingEntity> persistentAngerTarget) {
        this.persistentAngerTarget = persistentAngerTarget;
    }

    @Override
    public @Nullable EntityReference<LivingEntity> getPersistentAngerTarget() {
        return this.persistentAngerTarget;
    }

    /** The ordinary melee attack of the game, only faster; it marks the charge for the head animation and the dust. */
    private class ChargeGoal extends MeleeAttackGoal {
        ChargeGoal() {
            super(Triceratops.this, CHARGE_SPEED, true);
        }

        @Override
        public void start() {
            super.start();
            Triceratops.this.entityData.set(DATA_CHARGING, true);
            Triceratops.this.playSound(SoundEvents.RAVAGER_ROAR, 1.0F, 1.3F);
        }

        @Override
        public void stop() {
            super.stop();
            Triceratops.this.entityData.set(DATA_CHARGING, false);
        }
    }
}
