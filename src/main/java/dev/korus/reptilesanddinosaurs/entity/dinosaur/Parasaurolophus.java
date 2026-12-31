package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * A duck-billed plant eater with a long crest on its head. When a monster comes close it blows its crest like a
 * horn: the call throws the monsters around it back, slows them down, and arrows bounce off it while it calls. A
 * player can ask for a call with a right click, which makes it a living alarm for a base.
 */
public class Parasaurolophus extends Dinosaur {
    /** It calls when a monster comes this close, and the call reaches this far. */
    public static final double TRIGGER_RADIUS = 8.0;
    public static final double CALL_RADIUS = 12.0;
    public static final int CALL_TICKS = 30;
    /** The pause between two calls. */
    public static final int CALL_COOLDOWN_TICKS = 100;
    /** How hard the call throws a monster back; the further away the monster, the weaker. */
    public static final double CALL_KNOCKBACK = 1.6;

    private static final EntityDataAccessor<Integer> DATA_CALL_TICKS = SynchedEntityData.defineId(Parasaurolophus.class, EntityDataSerializers.INT);
    /** What the call affects: everything hostile, except the bosses that a call should not throw around. */
    private static final Predicate<LivingEntity> CALL_TARGETS = entity -> entity instanceof Enemy && entity.isAlive()
            && entity.getType() != EntityType.WITHER && entity.getType() != EntityType.ENDER_DRAGON;

    /** Server only: ticks until the next call is possible, until the next look for monsters and until the next ring of the call. */
    private int callCooldown;
    private int scanInTicks = 10;
    private int ringTicks;
    /** Client only: how far the head is thrown back now and one tick ago, interpolated while rendering. */
    private float call;
    private float previousCall;

    public Parasaurolophus(EntityType<? extends Parasaurolophus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dinosaur.dinosaurAttributes(1.0, 0.3)
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        this.addIdleGoals(1.0);
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.6));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_CALL_TICKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // the head goes back and returns smoothly
            this.previousCall = this.call;
            this.call = Mth.approach(this.call, this.isCalling() ? 1.0F : 0.0F, 0.2F);
            return;
        }

        if (this.callCooldown > 0) {
            this.callCooldown--;
        }
        int callTicks = this.getCallTicks();
        if (callTicks > 0) {
            this.entityData.set(DATA_CALL_TICKS, callTicks - 1);
            if (--this.ringTicks <= 0) {
                this.ringTicks = 6;
                this.spawnRing(callTicks);
            }
        } else if (--this.scanInTicks <= 0) {
            this.scanInTicks = 10;
            if (this.callCooldown == 0 && !this.monstersNear().isEmpty()) {
                this.startCall();
            }
        }
    }

    /** The ticks left of the call it is making, 0 when it is silent. */
    public int getCallTicks() {
        return this.entityData.get(DATA_CALL_TICKS);
    }

    public boolean isCalling() {
        return this.getCallTicks() > 0;
    }

    /** Whether it may call again now; only meaningful on the server, where the cooldown runs. */
    public boolean isCallReady() {
        return this.callCooldown == 0 && !this.isCalling();
    }

    /** How far the head is thrown back for the call in the current frame, 0 to 1, on the client side. */
    public float getCallAmount(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousCall, this.call);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.callCooldown == 0) {
            // struck: it answers with its call, which throws the attacker back if it is a monster
            this.startCall();
        }

        return hurt;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.callCooldown > 0 || this.isCalling()) {
            return InteractionResult.PASS;
        }
        // a right click asks for a call; the client only asks, the server answers
        if (player.level() instanceof ServerLevel) {
            this.startCall();
            return InteractionResult.SUCCESS_SERVER;
        }

        return InteractionResult.SUCCESS;
    }

    /** While it calls, arrows and other projectiles bounce off it. */
    @Override
    public ProjectileDeflection deflection(Projectile projectile) {
        return this.isCalling() ? ProjectileDeflection.REVERSE : ProjectileDeflection.NONE;
    }

    private List<LivingEntity> monstersNear() {
        return this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(TRIGGER_RADIUS), CALL_TARGETS);
    }

    /** Blows the crest now; only for the server. */
    private void startCall() {
        ServerLevel level = (ServerLevel) this.level();
        this.callCooldown = CALL_COOLDOWN_TICKS;
        this.ringTicks = 0;
        this.entityData.set(DATA_CALL_TICKS, CALL_TICKS);

        List<Holder.Reference<SoundEvent>> horns = SoundEvents.GOAT_HORN_SOUND_VARIANTS;
        Holder<SoundEvent> horn = horns.get(this.random.nextInt(horns.size()));
        level.playSound(null, this.getX(), this.getY(), this.getZ(), horn, this.getSoundSource(), 2.0F, 0.6F);

        Vec3 middle = this.position();
        for (LivingEntity monster : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(CALL_RADIUS), CALL_TARGETS)) {
            double dx = monster.getX() - middle.x;
            double dz = monster.getZ() - middle.z;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance < 0.01) {
                dx = this.random.nextDouble() - 0.5;
                dz = this.random.nextDouble() - 0.5;
                distance = Math.sqrt(dx * dx + dz * dz);
            }
            // knockback throws away from the direction it is given, hence the minus
            double strength = CALL_KNOCKBACK * (1.0 - 0.5 * distance / CALL_RADIUS);
            monster.knockback(strength, -dx / distance, -dz / distance);
            monster.hurtMarked = true;
            if (monster instanceof Mob mob) {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
            }
        }
    }

    /** One ring of the call; the rings grow while the call lasts. */
    private void spawnRing(int callTicks) {
        ServerLevel level = (ServerLevel) this.level();
        double radius = CALL_RADIUS * (1.0 - callTicks / (double) CALL_TICKS);
        int count = Math.max(8, (int) (radius * 4));
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            level.sendParticles(ParticleTypes.SONIC_BOOM,
                    this.getX() + Math.cos(angle) * radius, this.getY() + 1.5, this.getZ() + Math.sin(angle) * radius,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.CAMEL_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAMEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_DEATH;
    }
}
