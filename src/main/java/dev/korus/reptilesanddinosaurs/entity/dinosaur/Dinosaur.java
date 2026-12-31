package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * What the three dinosaurs have in common: big plant eaters that step over a whole block, sound deeper than the
 * animals whose voices they borrow, and cannot be fed, bred or tamed.
 */
public abstract class Dinosaur extends Animal {
    protected Dinosaur(EntityType<? extends Dinosaur> type, Level level) {
        super(type, level);
    }

    /** The attributes every dinosaur has; health, speed and the rest are added by each of them. */
    protected static AttributeSupplier.Builder dinosaurAttributes(double stepHeight, double knockbackResistance) {
        return Animal.createAnimalAttributes()
                .add(Attributes.STEP_HEIGHT, stepHeight)
                .add(Attributes.KNOCKBACK_RESISTANCE, knockbackResistance);
    }

    /** The goals that never hurt anything: swim, stroll, look at players and around. A dinosaur adds its own around them. */
    protected void addIdleGoals(double strollSpeed) {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, strollSpeed));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------- no food, no breeding ----------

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

    /** Like the polar bear: a herd never contains babies, there is no food that would make them grow up. */
    @Override
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData groupData
    ) {
        if (groupData == null) {
            groupData = new AgeableMob.AgeableMobGroupData(false);
        }

        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    /** A big animal turns its head less far than a small one. */
    @Override
    public int getMaxHeadYRot() {
        return 50;
    }

    @Override
    public float getVoicePitch() {
        // the voices come from animals that are smaller than a dinosaur
        return super.getVoicePitch() * 0.65F;
    }
}
