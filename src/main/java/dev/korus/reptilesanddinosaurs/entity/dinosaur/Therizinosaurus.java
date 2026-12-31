package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * The shearer among the dinosaurs: a two-legged plant eater, three and a half blocks tall, with claws as long as a
 * forearm. It goes after nobody, but it cannot stand a sheep that still wears its wool: it walks up to it and one
 * sweep of the claws shears the sheep like shears would, and the wool falls to the ground. Whoever hurts it sees it
 * run away.
 */
public class Therizinosaurus extends Dinosaur {
    /** How far away it notices a sheep with its wool on, and how close it must come to shear it. */
    public static final double SHEAR_RADIUS = 24.0;
    public static final double SHEAR_RANGE = 2.8;
    /** How long the sweep of the claws lasts, and the pause after it. */
    public static final int SHEAR_TICKS = 20;
    public static final int SHEAR_COOLDOWN_TICKS = 300;

    private static final EntityDataAccessor<Integer> DATA_SHEAR_TICKS = SynchedEntityData.defineId(Therizinosaurus.class, EntityDataSerializers.INT);

    /** Server only: ticks until it looks for the next sheep. */
    private int shearCooldown;
    /** Client only: how far the claws have swept now and one tick ago. */
    private float shear;
    private float previousShear;

    public Therizinosaurus(EntityType<? extends Therizinosaurus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dinosaur.dinosaurAttributes(1.0, 0.2)
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, SHEAR_RADIUS + 4.0);
    }

    @Override
    protected void registerGoals() {
        this.addIdleGoals(0.9);
        this.goalSelector.addGoal(2, new PanicGoal(this, 1.5));
        this.goalSelector.addGoal(3, new ShearGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_SHEAR_TICKS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.previousShear = this.shear;
            this.shear = Mth.approach(this.shear, this.isShearing() ? 1.0F : 0.0F, 0.15F);
            return;
        }

        int shearTicks = this.getShearTicks();
        if (shearTicks > 0) {
            this.entityData.set(DATA_SHEAR_TICKS, shearTicks - 1);
        }
        if (this.shearCooldown > 0) {
            this.shearCooldown--;
        }
    }

    /** The ticks left of the sweep of the claws, 0 when the arms hang still. */
    public int getShearTicks() {
        return this.entityData.get(DATA_SHEAR_TICKS);
    }

    public boolean isShearing() {
        return this.getShearTicks() > 0;
    }

    /** How far the claws are swept in the current frame, 0 to 1, on the client side. */
    public float getShearAmount(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousShear, this.shear);
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.SNIFFER_IDLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SNIFFER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SNIFFER_DEATH;
    }

    /** Walks up to the nearest sheep that still has its wool and shears it; gives up on sheep it cannot reach. */
    private class ShearGoal extends Goal {
        private static final int GIVE_UP_TICKS = 400;

        private @Nullable Sheep victim;
        private int repathTicks;
        private int giveUpTicks;
        /** The game looks at the goals of a mob only every other tick, so the pause is kept in game time. */
        private long nextScanTime;

        ShearGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Therizinosaurus mob = Therizinosaurus.this;
            if (mob.shearCooldown > 0 || mob.isShearing() || mob.level().getGameTime() < this.nextScanTime) {
                return false;
            }
            // looking for sheep goes through everything alive around, so it is done at most twice a second
            this.nextScanTime = mob.level().getGameTime() + 10;
            this.victim = this.findSheep();
            return this.victim != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.victim != null && this.victim.isAlive() && Therizinosaurus.this.distanceToSqr(this.victim) < 64.0 * 64.0
                    && (Therizinosaurus.this.isShearing() || this.victim.readyForShearing());
        }

        @Override
        public void start() {
            this.repathTicks = 0;
            this.giveUpTicks = 0;
        }

        @Override
        public void stop() {
            this.victim = null;
            if (!Therizinosaurus.this.isShearing()) {
                Therizinosaurus.this.getNavigation().stop();
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Therizinosaurus mob = Therizinosaurus.this;
            Sheep sheep = this.victim;
            if (sheep == null) {
                return;
            }
            mob.getLookControl().setLookAt(sheep, mob.getMaxHeadYRot(), mob.getMaxHeadXRot());
            if (mob.isShearing()) {
                // it stands still and sweeps the claws
                mob.getNavigation().stop();
                return;
            }
            if (mob.distanceTo(sheep) <= SHEAR_RANGE) {
                this.shear(sheep);
                return;
            }
            if (++this.giveUpTicks > GIVE_UP_TICKS) {
                // this sheep cannot be reached; others are looked for in a moment
                mob.shearCooldown = 100;
                this.victim = null;
                return;
            }
            if (--this.repathTicks <= 0 || mob.getNavigation().isDone()) {
                this.repathTicks = 30;
                mob.getNavigation().moveTo(sheep, 1.2);
            }
        }

        /** The nearest sheep around that still wears its wool and is grown up. */
        private @Nullable Sheep findSheep() {
            Therizinosaurus mob = Therizinosaurus.this;
            List<Sheep> sheep = mob.level().getEntitiesOfClass(Sheep.class, mob.getBoundingBox().inflate(SHEAR_RADIUS), Sheep::readyForShearing);
            Sheep nearest = null;
            double nearestDistance = Double.MAX_VALUE;
            for (Sheep candidate : sheep) {
                double distance = mob.distanceToSqr(candidate);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = candidate;
                }
            }

            return nearest;
        }

        /** The sweep of the claws: the sheep loses its wool like under shears, unless mob griefing is off. */
        private void shear(Sheep sheep) {
            Therizinosaurus mob = Therizinosaurus.this;
            ServerLevel level = (ServerLevel) mob.level();
            mob.getNavigation().stop();
            mob.entityData.set(DATA_SHEAR_TICKS, SHEAR_TICKS);
            mob.shearCooldown = SHEAR_COOLDOWN_TICKS;
            if (level.getGameRules().get(GameRules.MOB_GRIEFING)) {
                sheep.shear(level, SoundSource.NEUTRAL, ItemStack.EMPTY);
            }
        }
    }
}
