package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;

/**
 * The giant among the animals: four and a half blocks tall, and with its neck it reaches the leaves of the trees,
 * the only animal that eats high up. It walks up to a tree, chews on a leaf for two seconds and the leaf is gone.
 * Nothing shoves a brachiosaurus around.
 */
public class Brachiosaurus extends Dinosaur {
    /** Leaves this many blocks above its feet can be reached, and this far away from its middle. */
    public static final float REACH_MIN_Y = 2.5F;
    public static final float REACH_MAX_Y = 6.5F;
    public static final float REACH_HORIZONTAL = 4.0F;
    /** How long it chews on one leaf before the leaf disappears. */
    public static final int BITE_TICKS = 40;
    /** The pause between two leaves, picked at random: a tree is not bare within a minute. */
    public static final int MIN_PAUSE_TICKS = 80;
    public static final int MAX_PAUSE_TICKS = 160;
    /** Where its neck starts above its feet; the client animates the neck from it. */
    public static final float SHOULDER_HEIGHT = 2.6F;

    private static final EntityDataAccessor<Integer> DATA_BITE_TICKS = SynchedEntityData.defineId(Brachiosaurus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BITE_HEIGHT = SynchedEntityData.defineId(Brachiosaurus.class, EntityDataSerializers.FLOAT);

    /** Server only: ticks until it looks for the next leaf. */
    private int bitePauseTicks;
    /** Server only: the leaf it is eating at the moment. */
    private @Nullable BlockPos bitePos;
    private int crumbTicks;
    /** Client only: how far the neck is raised now and one tick ago, and the smoothed height of the leaf. */
    private float neckRaise;
    private float previousNeckRaise;
    private float neckHeight;
    private float previousNeckHeight;

    public Brachiosaurus(EntityType<? extends Brachiosaurus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dinosaur.dinosaurAttributes(1.5, 1.0)
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        this.addIdleGoals(0.7);
        this.goalSelector.addGoal(1, new EatLeavesGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        entityData.define(DATA_BITE_TICKS, 0);
        entityData.define(DATA_BITE_HEIGHT, 0.0F);
    }

    @Override
    public boolean isPushable() {
        // too heavy to be shoved by anybody, and it does not shove either
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        // the body follows the look closely: the neck is what reaches for the leaves, and it must point at them
        return 30;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // the neck goes up and comes back down smoothly
            this.previousNeckRaise = this.neckRaise;
            this.neckRaise = Mth.approach(this.neckRaise, this.isBiting() ? 1.0F : 0.0F, 0.12F);
            this.previousNeckHeight = this.neckHeight;
            this.neckHeight = Mth.lerp(0.2F, this.neckHeight, this.getBiteHeight());
            return;
        }

        int biteTicks = this.getBiteTicks();
        if (biteTicks > 0) {
            this.entityData.set(DATA_BITE_TICKS, --biteTicks);
            // the whole body turns towards the leaf it eats, so that the neck really reaches for the leaves
            if (this.bitePos != null) {
                float wanted = Mth.wrapDegrees((float) (Math.atan2(this.bitePos.getZ() + 0.5 - this.getZ(), this.bitePos.getX() + 0.5 - this.getX()) * Mth.RAD_TO_DEG) - 90.0F);
                this.yBodyRot = turnTowards(this.yBodyRot, wanted, 12.0F);
                this.setYRot(turnTowards(this.getYRot(), wanted, 12.0F));
                this.yHeadRot = turnTowards(this.yHeadRot, wanted, 12.0F);
            }
            // crumbs of the leaf fall down while it chews
            if (this.bitePos != null && --this.crumbTicks <= 0) {
                this.crumbTicks = 6;
                ServerLevel level = (ServerLevel) this.level();
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(this.bitePos)),
                        this.bitePos.getX() + 0.5, this.bitePos.getY() + 0.2, this.bitePos.getZ() + 0.5, 3, 0.4, 0.1, 0.4, 0.05);
            }
            if (biteTicks == 0) {
                this.swallowBite();
            }
        } else if (this.bitePauseTicks > 0) {
            this.bitePauseTicks--;
        }
    }

    /** The ticks left of the bite it is making, 0 when it does not eat. */
    public int getBiteTicks() {
        return this.entityData.get(DATA_BITE_TICKS);
    }

    public boolean isBiting() {
        return this.getBiteTicks() > 0;
    }

    /** How high the leaf it is eating lies above its shoulder, in blocks; for the neck animation. */
    public float getBiteHeight() {
        return this.entityData.get(DATA_BITE_HEIGHT);
    }

    /** How far the neck is raised towards the leaves in the current frame, 0 to 1, on the client side. */
    public float getNeckRaise(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousNeckRaise, this.neckRaise);
    }

    /** The smoothed height of the leaf above the shoulder in the current frame, on the client side. */
    public float getNeckHeight(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousNeckHeight, this.neckHeight);
    }

    /** Starts eating the leaf at the position; only for the server. */
    private void startBite(BlockPos pos) {
        this.bitePos = pos;
        this.crumbTicks = 0;
        this.entityData.set(DATA_BITE_HEIGHT, (float) (pos.getY() + 0.5 - (this.getY() + SHOULDER_HEIGHT)));
        this.entityData.set(DATA_BITE_TICKS, BITE_TICKS);
        this.playSound(SoundEvents.SNIFFER_EAT, 0.8F, 0.6F);
    }

    /** Moves an angle towards another one by at most the given number of degrees, the shortest way round. */
    private static float turnTowards(float from, float to, float maxDegrees) {
        return from + Mth.clamp(Mth.wrapDegrees(to - from), -maxDegrees, maxDegrees);
    }

    /** The leaf disappears like the grass a sheep has eaten: nothing is dropped. */
    private void swallowBite() {
        ServerLevel level = (ServerLevel) this.level();
        if (this.bitePos != null) {
            BlockState state = level.getBlockState(this.bitePos);
            if (state.is(BlockTags.LEAVES) && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
                level.removeBlock(this.bitePos, false);
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, this.bitePos, Block.getId(state));
            }
        }

        this.bitePos = null;
        this.playSound(SoundEvents.CAMEL_EAT, 1.0F, 0.5F);
        this.bitePauseTicks = MIN_PAUSE_TICKS + this.random.nextInt(MAX_PAUSE_TICKS - MIN_PAUSE_TICKS + 1);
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

    @Override
    public float getVoicePitch() {
        // even deeper than the other dinosaurs: this is the biggest animal of the game
        return super.getVoicePitch() * 0.6F;
    }

    /** Walks up to the nearest leaves and eats them; gives up on leaves it cannot reach. */
    private class EatLeavesGoal extends Goal {
        private static final int GIVE_UP_TICKS = 200;

        private @Nullable BlockPos target;
        private int repathTicks;
        private int giveUpTicks;
        /** The game looks at the goals of a mob only every other tick, so the pause is kept in game time. */
        private long nextScanTime;

        EatLeavesGoal() {
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Brachiosaurus mob = Brachiosaurus.this;
            // looking for leaves goes through about a thousand blocks, so it is done at most once a second
            if (mob.isBiting() || mob.bitePauseTicks > 0 || mob.level().getGameTime() < this.nextScanTime) {
                return false;
            }
            this.nextScanTime = mob.level().getGameTime() + 20;
            this.target = this.findLeaves();
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.target != null
                    && Brachiosaurus.this.level().getBlockState(this.target).is(BlockTags.LEAVES)
                    && (Brachiosaurus.this.isBiting() || Brachiosaurus.this.bitePauseTicks == 0);
        }

        @Override
        public void start() {
            this.repathTicks = 0;
            this.giveUpTicks = 0;
        }

        @Override
        public void stop() {
            this.target = null;
            if (!Brachiosaurus.this.isBiting()) {
                Brachiosaurus.this.getNavigation().stop();
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Brachiosaurus mob = Brachiosaurus.this;
            if (this.target == null) {
                return;
            }

            Vec3 center = Vec3.atCenterOf(this.target);
            if (mob.isBiting()) {
                // it stands still and looks at what it eats
                mob.getNavigation().stop();
                mob.getLookControl().setLookAt(center);
                return;
            }
            if (this.inReach(this.target)) {
                mob.getNavigation().stop();
                mob.getLookControl().setLookAt(center);
                mob.startBite(this.target);
                return;
            }
            if (++this.giveUpTicks > GIVE_UP_TICKS) {
                // these leaves are out of reach; other ones are looked for in a moment
                mob.bitePauseTicks = 100;
                this.target = null;
                return;
            }
            if (--this.repathTicks <= 0 || mob.getNavigation().isDone()) {
                this.repathTicks = 40;
                mob.getNavigation().moveTo(center.x, mob.getY(), center.z, 1.0);
            }
        }

        /** Leaves the animal can reach from where it stands: near enough, and not too high or too low. */
        private boolean inReach(BlockPos pos) {
            double dx = pos.getX() + 0.5 - Brachiosaurus.this.getX();
            double dz = pos.getZ() + 0.5 - Brachiosaurus.this.getZ();
            double height = pos.getY() + 0.5 - Brachiosaurus.this.getY();
            return dx * dx + dz * dz <= REACH_HORIZONTAL * REACH_HORIZONTAL && height >= REACH_MIN_Y && height <= REACH_MAX_Y;
        }

        /** The nearest leaves around the animal: one it can reach if there is any, otherwise the nearest to walk up to. */
        private @Nullable BlockPos findLeaves() {
            BlockPos feet = Brachiosaurus.this.blockPosition();
            Level level = Brachiosaurus.this.level();
            BlockPos nearest = null;
            BlockPos reachable = null;
            double nearestDistance = Double.MAX_VALUE;
            double reachableDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(feet.getX() - 6, feet.getY() + 2, feet.getZ() - 6, feet.getX() + 6, feet.getY() + 7, feet.getZ() + 6)) {
                if (!level.getBlockState(pos).is(BlockTags.LEAVES)) {
                    continue;
                }
                double distance = pos.distSqr(feet);
                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearest = pos.immutable();
                }
                if (distance < reachableDistance && this.inReach(pos)) {
                    reachableDistance = distance;
                    reachable = pos.immutable();
                }
            }

            return reachable != null ? reachable : nearest;
        }
    }
}
