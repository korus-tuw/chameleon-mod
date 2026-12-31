package dev.korus.reptilesanddinosaurs.entity.dinosaur;

import dev.korus.reptilesanddinosaurs.entity.Chameleon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import net.minecraft.world.entity.animal.fish.Salmon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Predicate;

/**
 * The fisher among the dinosaurs: a pterosaur with a wing span of five and a half blocks. It soars in circles above
 * the water where it lives, watches for fish, dives and pulls one out. The catch is not for itself: it flies to the
 * nearest player within thirty-two blocks, lands next to them and drops the fish. Only when nobody is near does it eat
 * the fish in the air. Whoever hurts it sees it climb steeply and stay away for a few seconds.
 */
public class Pteranodon extends Dinosaur implements FlyingAnimal {
    /** It circles this far from the place it lives, and this high above it. */
    public static final double SOAR_RADIUS = 10.0;
    public static final double SOAR_HEIGHT = 8.0;
    /** How far around, and how far below itself, it looks for fish. */
    public static final double FISH_RADIUS = 24.0;
    public static final double FISH_DEPTH = 24.0;
    /** How high above a fish it hovers before it dives, and how close it must come to catch it. */
    public static final double DIVE_HEIGHT = 6.0;
    public static final double CATCH_DISTANCE = 1.5;
    /** A player this close gets the catch brought over. */
    public static final double DELIVER_RADIUS = 32.0;
    /** After a delivery it does not fish for this long. */
    public static final int MIN_DELIVER_COOLDOWN_TICKS = 1200;
    public static final int MAX_DELIVER_COOLDOWN_TICKS = 3600;
    /** How long it sits on the ground after a delivery. */
    public static final int MIN_REST_TICKS = 60;
    public static final int MAX_REST_TICKS = 100;
    /** How long it keeps away from whoever hurt it. */
    public static final int ESCAPE_TICKS = 100;
    /** Water this close is enough for a pteranodon to settle when it spawns. */
    public static final int WATER_RADIUS = 6;
    /**
     * How fast the wings speed it up, in blocks per tick and tick. The flying animals of the game get far less
     * (0.02), which is fine for a bee but not for a dive.
     */
    public static final float FLIGHT_ACCELERATION = 0.1F;

    /** Speeds relative to its flying speed: soaring, flying over a fish, diving, carrying the catch, fleeing. */
    private static final double SOAR_SPEED = 1.0;
    private static final double HUNT_SPEED = 1.3;
    private static final double DIVE_SPEED = 2.4;
    private static final double DELIVER_SPEED = 1.5;
    private static final double ESCAPE_SPEED = 2.2;
    /** How far along the circle the point lies that it flies to, in radians. */
    private static final double CIRCLE_STEP = 0.045;

    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(Pteranodon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CARRY = SynchedEntityData.defineId(Pteranodon.class, EntityDataSerializers.BOOLEAN);
    /** What it hunts: fish in the water, except the pufferfish. */
    private static final Predicate<AbstractFish> PREY = fish -> fish.isAlive() && fish.isInWater() && !(fish instanceof Pufferfish);

    /** What it is doing; the client reads it for the wing animation. */
    public enum State {
        SOAR, HUNT, DIVE, CLIMB, DELIVER, LAND, LANDED, TAKEOFF, ESCAPE
    }

    /** Server only: the place it circles above, where it appeared or last delivered a fish. */
    private @Nullable BlockPos anchor;
    private @Nullable AbstractFish prey;
    private @Nullable Player customer;
    private @Nullable Vec3 landingSpot;
    /** The fish in its beak, empty when it carries nothing. */
    private ItemStack carried = ItemStack.EMPTY;
    private int deliverCooldown;
    /** Server only: how long it has been in the current state, and how long it rests on the ground. */
    private int stateTicks;
    /** A new pteranodon sits two seconds before it takes off. */
    private int restTicks = 40;
    private int scanInTicks = 20;
    private int repathTicks;
    private int flapTicks;
    private double climbY;
    private double angle;
    private int circleDirection = 1;
    private double fleeX;
    private double fleeZ;
    /** Client only: how far the wings are spread now and one tick ago, and how far it is diving. */
    private float flight;
    private float previousFlight;
    private float dive;
    private float previousDive;

    public Pteranodon(EntityType<? extends Pteranodon> type, Level level) {
        super(type, level);
        // the flying move control of the game: it turns gravity off as soon as the animal flies and keeps it off
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Dinosaur.dinosaurAttributes(1.0, 0.0)
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.35)
                .add(Attributes.FOLLOW_RANGE, DELIVER_RADIUS);
    }

    /** The rules of the chameleon, and water nearby: a fisher settles at a river, a lake or the sea. */
    public static boolean checkPteranodonSpawnRules(
            EntityType<Pteranodon> type, LevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random
    ) {
        return Chameleon.checkChameleonSpawnRules(type, level, spawnReason, pos, random) && waterNear(level, pos);
    }

    private static boolean waterNear(LevelAccessor level, BlockPos pos) {
        for (BlockPos around : BlockPos.betweenClosed(pos.offset(-WATER_RADIUS, -2, -WATER_RADIUS), pos.offset(WATER_RADIUS, 2, WATER_RADIUS))) {
            if (level.getFluidState(around).is(FluidTags.WATER)) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected void registerGoals() {
        // no strolling: it is on the wing, and where it flies is decided in tick()
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        // like a bee: straight through the air, and a point above nothing solid is no destination
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level) {
            @Override
            public boolean isStableDestination(BlockPos pos) {
                return !this.level.getBlockState(pos.below()).isAir();
            }
        };
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(false);
        navigation.setRequiredPathLength(48.0F);
        return navigation;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        super.defineSynchedData(entityData);
        // a new pteranodon sits a moment before it takes off
        entityData.define(DATA_STATE, State.LANDED.ordinal());
        entityData.define(DATA_CARRY, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            // the wings spread and fold smoothly, the dive pose comes and goes
            this.previousFlight = this.flight;
            this.flight = Mth.approach(this.flight, this.isFlying() ? 1.0F : 0.0F, 0.1F);
            this.previousDive = this.dive;
            this.dive = Mth.approach(this.dive, this.getState() == State.DIVE ? 1.0F : 0.0F, 0.15F);
            return;
        }

        if (this.anchor == null) {
            this.anchor = this.blockPosition();
        }
        if (this.deliverCooldown > 0) {
            this.deliverCooldown--;
        }
        this.stateTicks++;
        switch (this.getState()) {
            case SOAR -> this.soar();
            case HUNT -> this.hunt();
            case DIVE -> this.dive();
            case CLIMB -> this.climb();
            case DELIVER -> this.deliver();
            case LAND -> this.land();
            case LANDED -> {
                if (this.stateTicks >= this.restTicks) {
                    this.enter(State.TAKEOFF);
                }
            }
            case TAKEOFF -> {
                this.flyTo(this.getX(), this.getY() + SOAR_HEIGHT, this.getZ(), 1.2);
                if (this.stateTicks >= 25 || this.horizontalCollision) {
                    this.enter(State.SOAR);
                }
            }
            case ESCAPE -> this.escape();
        }
        if (this.isFlying() && this.getDeltaMovement().lengthSqr() > 0.01 && ++this.flapTicks >= 24) {
            this.flapTicks = 0;
            this.playSound(SoundEvents.PHANTOM_FLAP, 0.6F, 0.9F);
        }
    }

    @Override
    public void travel(Vec3 input) {
        // its wings are stronger than the game allows its own flying animals: faster in the air, and it swims out of the water
        this.travelFlying(input, 0.06F, 0.02F, FLIGHT_ACCELERATION);
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState state, BlockPos pos) {
        // a flyer does not fall
    }

    // ---------- the states ----------

    private void soar() {
        this.angle += CIRCLE_STEP * this.circleDirection;
        double height = SOAR_HEIGHT + Mth.sin(this.tickCount * 0.02F) * 1.5;
        if (this.horizontalCollision) {
            // something in the way: fly higher
            height += 4.0;
        }
        if (this.tickCount % 300 == 0 && this.random.nextInt(3) == 0) {
            this.circleDirection = -this.circleDirection;
        }
        Vec3 middle = Vec3.atCenterOf(this.anchor);
        double ahead = this.angle + 0.5;
        this.flyTo(middle.x + Math.cos(ahead) * SOAR_RADIUS, middle.y + height, middle.z + Math.sin(ahead) * SOAR_RADIUS, SOAR_SPEED);

        if (--this.scanInTicks <= 0) {
            this.scanInTicks = 20;
            if (this.deliverCooldown == 0 && this.carried.isEmpty()) {
                AbstractFish fish = this.findFish();
                if (fish != null) {
                    this.prey = fish;
                    this.enter(State.HUNT);
                }
            }
        }
    }

    private void hunt() {
        AbstractFish fish = this.prey;
        if (fish == null || !PREY.test(fish) || this.stateTicks > 300) {
            this.enter(State.SOAR);
            return;
        }
        this.flyTo(fish.getX(), fish.getY() + DIVE_HEIGHT, fish.getZ(), HUNT_SPEED);
        if (this.horizontalDistanceToSqr(fish) <= 6.25 && this.getY() - fish.getY() >= DIVE_HEIGHT - 2.5) {
            this.enter(State.DIVE);
        }
    }

    private void dive() {
        AbstractFish fish = this.prey;
        if (fish == null || !PREY.test(fish) || this.stateTicks > 60) {
            this.enter(State.CLIMB);
            return;
        }
        this.flyTo(fish.getX(), fish.getY(), fish.getZ(), DIVE_SPEED);
        double distance = this.distanceToSqr(fish);
        if (distance < CATCH_DISTANCE * CATCH_DISTANCE || this.isInWater() && distance < 9.0) {
            this.catchFish(fish);
        }
    }

    private void climb() {
        // straight up out of the water, with a little drift so that it does not stand on its tail
        Vec3 speed = this.getDeltaMovement();
        double driftX = Math.abs(speed.x) + Math.abs(speed.z) > 0.05 ? speed.x : 0.05;
        double driftZ = Math.abs(speed.x) + Math.abs(speed.z) > 0.05 ? speed.z : 0.05;
        this.flyTo(this.getX() + driftX, this.climbY, this.getZ() + driftZ, 1.3);
        if (this.getY() >= this.climbY - 0.5 || this.stateTicks > 40) {
            Player player = this.findCustomer();
            if (player != null) {
                this.customer = player;
                this.enter(State.DELIVER);
            } else {
                this.eatCatch();
                this.enter(State.SOAR);
            }
        }
    }

    private void deliver() {
        Player player = this.customer;
        if (player == null || !player.isAlive() || player.isSpectator() || this.stateTicks > 600) {
            this.eatCatch();
            this.enter(State.SOAR);
            return;
        }
        if (this.horizontalDistanceToSqr(player) <= 25.0 && Math.abs(player.getY() - this.getY()) < 8.0) {
            Vec3 spot = this.findLandingSpot(player);
            if (spot != null) {
                this.landingSpot = spot;
                this.enter(State.LAND);
                return;
            }
        }
        if (--this.repathTicks <= 0 || this.getNavigation().isDone()) {
            this.repathTicks = 20;
            this.getNavigation().moveTo(player.getX(), player.getY() + 5.0, player.getZ(), DELIVER_SPEED);
        }
    }

    private void land() {
        Vec3 spot = this.landingSpot;
        if (spot == null) {
            this.dropCatch();
            this.enter(State.LANDED);
            return;
        }
        // half a block below the surface, so that it really touches the ground and the game notices
        this.flyTo(spot.x, spot.y - 0.5, spot.z, 1.1);
        if (this.onGround() || this.isInWater() || this.stateTicks > 120) {
            this.stopMoving();
            this.dropCatch();
            this.enter(State.LANDED);
        }
    }

    private void escape() {
        if (this.stateTicks < 15) {
            // first straight up, out of reach
            this.flyTo(this.getX(), this.getY() + 10.0, this.getZ(), ESCAPE_SPEED);
        } else {
            this.flyTo(this.getX() + this.fleeX * 12.0, this.getY() + 6.0, this.getZ() + this.fleeZ * 12.0, ESCAPE_SPEED);
        }
        if (this.stateTicks >= ESCAPE_TICKS) {
            this.enter(State.SOAR);
        }
    }

    /** Changes the state and prepares the new one; only for the server. */
    private void enter(State state) {
        this.stateTicks = 0;
        switch (state) {
            case SOAR -> {
                this.getNavigation().stop();
                this.getNavigation().resetMaxVisitedNodesMultiplier();
                this.prey = null;
                this.customer = null;
                this.landingSpot = null;
                this.scanInTicks = 20;
            }
            case CLIMB -> this.climbY = this.getY() + DIVE_HEIGHT + 2.0;
            case DELIVER -> {
                this.getNavigation().setMaxVisitedNodesMultiplier(10.0F);
                this.repathTicks = 0;
            }
            case LANDED -> {
                this.getNavigation().stop();
                this.getNavigation().resetMaxVisitedNodesMultiplier();
                this.restTicks = MIN_REST_TICKS + this.random.nextInt(MAX_REST_TICKS - MIN_REST_TICKS + 1);
            }
            case TAKEOFF, ESCAPE -> this.getNavigation().stop();
            default -> {
            }
        }
        this.entityData.set(DATA_STATE, state.ordinal());
    }

    // ---------- the fish ----------

    /** The nearest fish below itself, inside the circle it flies and the water under it. */
    private @Nullable AbstractFish findFish() {
        AABB box = new AABB(
                this.getX() - FISH_RADIUS, this.getY() - FISH_DEPTH, this.getZ() - FISH_RADIUS,
                this.getX() + FISH_RADIUS, this.getY() + 2.0, this.getZ() + FISH_RADIUS
        );
        AbstractFish nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (AbstractFish fish : this.level().getEntitiesOfClass(AbstractFish.class, box, PREY)) {
            double distance = this.horizontalDistanceToSqr(fish);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = fish;
            }
        }

        return nearest;
    }

    /** Catches the fish: it disappears from the water with a splash, and the pteranodon carries it in its beak. */
    private void catchFish(AbstractFish fish) {
        ServerLevel level = (ServerLevel) this.level();
        this.carried = new ItemStack(fish instanceof Cod ? Items.COD : fish instanceof Salmon ? Items.SALMON : Items.TROPICAL_FISH);
        fish.discard();
        level.sendParticles(ParticleTypes.SPLASH, fish.getX(), fish.getY() + 0.3, fish.getZ(), 25, 0.5, 0.15, 0.5, 0.3);
        level.sendParticles(ParticleTypes.BUBBLE, fish.getX(), fish.getY() + 0.2, fish.getZ(), 15, 0.4, 0.1, 0.4, 0.05);
        level.playSound(null, fish.getX(), fish.getY(), fish.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 1.2F, 0.7F);
        this.entityData.set(DATA_CARRY, true);
        this.enter(State.CLIMB);
    }

    /** A player the catch is brought to: the nearest one within reach that is not a spectator, or none. */
    private @Nullable Player findCustomer() {
        if (this.carried.isEmpty() || this.deliverCooldown > 0) {
            return null;
        }
        Player player = this.level().getNearestPlayer(this, DELIVER_RADIUS);
        return player != null && player.isAlive() && !player.isSpectator() ? player : null;
    }

    /** A free spot on the ground next to the player: in the direction the pteranodon comes from, then around. */
    private @Nullable Vec3 findLandingSpot(Player player) {
        ServerLevel level = (ServerLevel) this.level();
        Vec3 fromPlayer = this.position().subtract(player.position());
        double dx = fromPlayer.x;
        double dz = fromPlayer.z;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.1) {
            dx = 1.0;
            dz = 0.0;
            length = 1.0;
        }
        dx /= length;
        dz /= length;
        // the direction towards the pteranodon, its neighbours left and right, and the opposite side
        double[][] directions = {{dx, dz}, {dz, -dx}, {-dz, dx}, {-dx, -dz}};
        for (double distance = 2.5; distance <= 4.0; distance += 1.5) {
            for (double[] direction : directions) {
                int x = Mth.floor(player.getX() + direction[0] * distance);
                int z = Mth.floor(player.getZ() + direction[1] * distance);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y <= level.getMinY()) {
                    continue;
                }
                BlockPos spot = new BlockPos(x, y, z);
                if (level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)
                        && level.noCollision(this, this.getDimensions(Pose.STANDING).makeBoundingBox(Vec3.atBottomCenterOf(spot)))) {
                    return Vec3.atBottomCenterOf(spot);
                }
            }
        }

        // nothing free around: the place of the player itself
        return player.position();
    }

    /** Lets the fish fall where it sits; after that it rests and does not fish for a while. */
    private void dropCatch() {
        if (!this.carried.isEmpty()) {
            this.spawnAtLocation((ServerLevel) this.level(), this.carried);
            this.carried = ItemStack.EMPTY;
            this.entityData.set(DATA_CARRY, false);
            this.playSound(SoundEvents.ITEM_PICKUP, 0.8F, 0.6F);
        }
        this.deliverCooldown = MIN_DELIVER_COOLDOWN_TICKS + this.random.nextInt(MAX_DELIVER_COOLDOWN_TICKS - MIN_DELIVER_COOLDOWN_TICKS + 1);
    }

    /** Nobody to bring it to: the fish is eaten in the air. */
    private void eatCatch() {
        if (!this.carried.isEmpty()) {
            this.carried = ItemStack.EMPTY;
            this.entityData.set(DATA_CARRY, false);
            this.playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
        }
        this.deliverCooldown = MIN_DELIVER_COOLDOWN_TICKS / 4 + this.random.nextInt(MIN_DELIVER_COOLDOWN_TICKS / 4);
    }

    /** Flies straight at a point with the given speed; the point is given anew every tick. */
    private void flyTo(double x, double y, double z, double speed) {
        this.getMoveControl().setWantedPosition(x, y, z, speed);
    }

    /** Lets the move control rest, so that the animal stops where it is. */
    private void stopMoving() {
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0);
    }

    private double horizontalDistanceToSqr(Entity entity) {
        double dx = entity.getX() - this.getX();
        double dz = entity.getZ() - this.getZ();
        return dx * dx + dz * dz;
    }

    // ---------- what the client reads ----------

    public State getState() {
        return State.values()[this.entityData.get(DATA_STATE)];
    }

    /** True while it is on the wing: the client spreads the wings for it. */
    public boolean isFlying() {
        State state = this.getState();
        return state != State.LAND && state != State.LANDED;
    }

    public boolean isCarrying() {
        return this.entityData.get(DATA_CARRY);
    }

    /** How far the wings are spread in the current frame, 0 to 1, on the client side. */
    public float getFlightAmount(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousFlight, this.flight);
    }

    /** How far it leans into the dive in the current frame, 0 to 1, on the client side. */
    public float getDiveAmount(float partialTicks) {
        return Mth.lerp(partialTicks, this.previousDive, this.dive);
    }

    // ---------- being hurt ----------

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && this.isAlive()) {
            // struck: straight up and away, whoever it was
            Entity attacker = source.getEntity();
            Vec3 away = attacker == null ? Vec3.ZERO : this.position().subtract(attacker.position());
            if (away.horizontalDistanceSqr() < 0.01) {
                double randomAngle = this.random.nextDouble() * Math.PI * 2;
                away = new Vec3(Math.cos(randomAngle), 0.0, Math.sin(randomAngle));
            }
            Vec3 direction = away.normalize();
            this.fleeX = direction.x;
            this.fleeZ = direction.z;
            this.enter(State.ESCAPE);
        }

        return hurt;
    }

    // ---------- saving ----------

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("Anchor", BlockPos.CODEC).ifPresent(pos -> this.anchor = pos);
        this.carried = input.read("Catch", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.entityData.set(DATA_CARRY, !this.carried.isEmpty());
        this.deliverCooldown = input.getIntOr("DeliverCooldown", 0);
        // one that sat on the ground sits a moment more, one that flew soars again
        this.restTicks = 40;
        this.entityData.set(DATA_STATE, (input.getBooleanOr("Grounded", false) ? State.LANDED : State.SOAR).ordinal());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.anchor != null) {
            output.store("Anchor", BlockPos.CODEC, this.anchor);
        }
        if (!this.carried.isEmpty()) {
            output.store("Catch", ItemStack.CODEC, this.carried);
        }
        output.putInt("DeliverCooldown", this.deliverCooldown);
        State state = this.getState();
        output.putBoolean("Grounded", state == State.LANDED || state == State.LAND);
    }

    // ---------- sounds ----------

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }
}
