package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A walking fortress: two rows of plates along its back and four spikes on its tail. It never goes after anybody,
 * not even whoever hurts it. Arrows and other projectiles bounce off the plates. A blow from the front goes through;
 * a blow from the side or from behind costs the attacker two hearts and throws them back, while the stegosaurus
 * itself loses only a quarter of the damage and its tail sweeps towards the attacker.
 */
public class Stegosaurus extends Dinosaur {
    /** Blows from within this angle on both sides of the direction it faces go through; all others hit the plates. */
    public static final float FRONT_ARC_DEGREES = 60.0F;
    /** The part of the damage that a blow from the side or from behind still does. */
    public static final float SIDE_DAMAGE_FACTOR = 0.25F;
    /** What a blow from the side or from behind costs the attacker, and how far it throws them. */
    public static final float REFLECT_DAMAGE = 4.0F;
    public static final double REFLECT_KNOCKBACK = 1.0;
    /** How long the tail sweeps. */
    public static final int TAIL_SWING_TICKS = 20;

    private static final EntityDataAccessor<Integer> DATA_TAIL_TICKS = SynchedEntityData.defineId(Stegosaurus.class, EntityDataSerializers.INT);
    /** On which side the attacker stands: 1 on the right of the animal, -1 on the left. */
    private static final EntityDataAccessor<Integer> DATA_TAIL_SIDE = SynchedEntityData.defineId(Stegosaurus.class, EntityDataSerializers.INT);

    public Stegosaurus(EntityType<? extends Stegosaurus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dinosaur.dinosaurAttributes(1.0, 0.5)
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        this.addIdleGoals(0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_TAIL_TICKS, 0);
        entityData.define(DATA_TAIL_SIDE, 1);
    }

    @Override
    public void tick() {
        super.tick();
        int tailTicks = this.getTailTicks();
        if (!this.level().isClientSide() && tailTicks > 0) {
            this.entityData.set(DATA_TAIL_TICKS, tailTicks - 1);
        }
    }

    /** The ticks left of the tail sweep, 0 when the tail hangs still. */
    public int getTailTicks() {
        return this.entityData.get(DATA_TAIL_TICKS);
    }

    /**
     * How far the tail is swept sideways in the current frame, -1 to 1: negative to the left, positive to the right.
     */
    public float getTailSwing(float partialTicks) {
        float progress = Mth.clamp((TAIL_SWING_TICKS - (this.getTailTicks() - partialTicks)) / TAIL_SWING_TICKS, 0.0F, 1.0F);
        return Mth.sin(progress * (float) Math.PI) * this.entityData.get(DATA_TAIL_SIDE);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        // only a blow by hand is judged by its direction: projectiles bounce off anyway, and damage that was
        // reflected by somebody else's armour must not bounce back and forth
        LivingEntity striker = null;
        if ((source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.PLAYER_ATTACK)) && source.getEntity() instanceof LivingEntity living) {
            Vec3 toStriker = living.position().subtract(this.position());
            if (toStriker.lengthSqr() > 1.0E-4 && toStriker.normalize().dot(this.forward()) < Math.cos(FRONT_ARC_DEGREES * Mth.DEG_TO_RAD)) {
                striker = living;
            }
        }

        boolean hurt = super.hurtServer(level, source, striker == null ? damage : damage * SIDE_DAMAGE_FACTOR);
        if (hurt && striker != null) {
            this.reflect(level, striker);
        }

        return hurt;
    }

    /** The blow costs the attacker: damage like thorns, a throw, and the tail sweeps towards them. */
    private void reflect(ServerLevel level, LivingEntity striker) {
        striker.hurtServer(level, level.damageSources().thorns(this), REFLECT_DAMAGE);
        // knockback throws away from the direction it is given, hence the minus
        Vec3 toStriker = striker.position().subtract(this.position());
        if (toStriker.horizontalDistanceSqr() < 0.01) {
            double angle = this.random.nextDouble() * Math.PI * 2;
            toStriker = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
        }
        Vec3 push = toStriker.normalize();
        striker.knockback(REFLECT_KNOCKBACK, -push.x, -push.z);
        striker.hurtMarked = true;
        level.sendParticles(ParticleTypes.CRIT, striker.getX(), striker.getY() + striker.getBbHeight() * 0.5, striker.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
        level.playSound(null, striker.getX(), striker.getY(), striker.getZ(), SoundEvents.BONE_BLOCK_HIT, SoundSource.NEUTRAL, 1.0F, 0.6F);
        this.playSound(SoundEvents.ARMADILLO_HURT_REDUCED, 1.0F, 0.7F);

        // the tail goes to the side the blow came from; the right hand of an animal that faces (fx, fz) is (-fz, fx)
        Vec3 forward = this.forward();
        double side = toStriker.x * -forward.z + toStriker.z * forward.x;
        this.entityData.set(DATA_TAIL_SIDE, side < 0.0 ? -1 : 1);
        this.entityData.set(DATA_TAIL_TICKS, TAIL_SWING_TICKS);
    }

    /** The direction the animal faces, horizontally. */
    private Vec3 forward() {
        float yaw = this.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    /** Arrows and other projectiles always bounce off the plates and fly back towards whoever shot. */
    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        return ProjectileDeflection.REVERSE;
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.ARMADILLO_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMADILLO_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMADILLO_DEATH;
    }
}
