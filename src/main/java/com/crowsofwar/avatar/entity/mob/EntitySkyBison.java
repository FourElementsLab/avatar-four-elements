package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.client.gui.ContainerBisonChest;
import com.crowsofwar.avatar.client.gui.ScrollItemHelper;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonBreeding;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonDefendOwner;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonEatGrass;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonFollowAttacker;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonFollowOwner;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonHelpOwnerTarget;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonLand;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonSit;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonTempt;
import com.crowsofwar.avatar.entity.ai.EntityAiBisonWander;
import com.crowsofwar.avatar.entity.data.AnimalCondition;
import com.crowsofwar.avatar.item.BisonArmorTier;
import com.crowsofwar.avatar.item.BisonSaddleTier;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntitySkyBison extends EntityBender implements OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> SYNC_OWNER =
            SynchedEntityData.defineId(EntitySkyBison.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> SYNC_SITTING =
            SynchedEntityData.defineId(EntitySkyBison.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SYNC_FLYING =
            SynchedEntityData.defineId(EntitySkyBison.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<BisonSaddleTier>> SYNC_SADDLE =
            SynchedEntityData.defineId(EntitySkyBison.class, AvatarDataSerializers.SADDLE_TIER_SERIALIZER);
    private static final EntityDataAccessor<Optional<BisonArmorTier>> SYNC_ARMOR =
            SynchedEntityData.defineId(EntitySkyBison.class, AvatarDataSerializers.ARMOR_TIER_SERIALIZER);

    private final AnimalCondition condition = new AnimalCondition(20.0F);
    // Slot 0 = Saddle, Slot 1 = Armor, Slots 2..28 = 27-slot chest inventory (matches ContainerBisonChest)
    private final SimpleContainer inventory = new SimpleContainer(29);
    private int loveTicks = 0;

    public EntitySkyBison(EntityType<? extends EntitySkyBison> type, Level level) {
        super(type, level);
        this.moveControl = new SkyBisonMoveHelper(this);
        this.inventory.addListener(c -> this.syncEquipmentFromInventory());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseBenderAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FLYING_SPEED, 0.45)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_OWNER, Optional.empty());
        builder.define(SYNC_SITTING, false);
        builder.define(SYNC_FLYING, false);
        builder.define(SYNC_SADDLE, Optional.empty());
        builder.define(SYNC_ARMOR, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new EntityAiBisonSit(this));
        this.goalSelector.addGoal(2, new EntityAiBisonBreeding(this));
        this.goalSelector.addGoal(3, new EntityAiBisonTempt(this, 1.0));
        this.goalSelector.addGoal(4, new EntityAiBisonFollowOwner(this));
        this.goalSelector.addGoal(5, new EntityAiBisonFollowAttacker(this));
        this.goalSelector.addGoal(6, new EntityAiBisonLand(this));
        this.goalSelector.addGoal(7, new EntityAiBisonEatGrass(this));
        this.goalSelector.addGoal(8, new EntityAiBisonWander(this));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new EntityAiBisonDefendOwner(this));
        this.targetSelector.addGoal(2, new EntityAiBisonHelpOwnerTarget(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    public static boolean isBisonFood(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == Items.APPLE
                || item == Items.GOLDEN_APPLE
                || item == Items.HAY_BLOCK
                || item == Items.WHEAT
                || item == Items.CARROT
                || item == Items.BAMBOO
                || item == Items.SWEET_BERRIES
                || item == Items.SUGAR
                || item == Items.MELON_SLICE;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 1. Taming & Feeding
        if (isBisonFood(stack)) {
            if (!this.level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.level().playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 0.9F);
                ServerLevel sl = (ServerLevel) this.level();

                if (!this.isTamed()) {
                    // Hay Block / Golden Apple tames immediately; apples/wheat/bamboo/berries have ~40% chance
                    boolean guaranteed = stack.is(Items.HAY_BLOCK) || stack.is(Items.GOLDEN_APPLE);
                    if (guaranteed || this.random.nextInt(5) < 2) {
                        this.setOwnerUUID(player.getUUID());
                        this.setSitting(false);
                        this.navigation.stop();
                        this.setTarget(null);
                        sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.8, this.getZ(), 12, 1.0, 0.8, 1.0, 0.05);
                        sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.8F, 1.15F);
                    } else {
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.8, this.getZ(), 7, 0.8, 0.6, 0.8, 0.04);
                    }
                } else {
                    if (this.getHealth() < this.getMaxHealth()) {
                        this.heal(stack.is(Items.HAY_BLOCK) ? 16.0F : 8.0F);
                        sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.8, this.getZ(), 6, 0.8, 0.6, 0.8, 0.04);
                    } else if (!this.isInLove()) {
                        this.setLoveTicks(600);
                        sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.8, this.getZ(), 8, 0.9, 0.7, 0.9, 0.04);
                    }
                    this.condition.addFoodPoints(4.0F);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        // 2. Owner interactions on tamed bison
        if (this.isTamed() && player.getUUID().equals(this.getOwnerUUID())) {
            // Direct saddle equip
            if (ScrollItemHelper.isBisonSaddle(stack) && this.inventory.getItem(0).isEmpty()) {
                if (!this.level().isClientSide) {
                    ItemStack equipped = stack.copy();
                    equipped.setCount(1);
                    this.inventory.setItem(0, equipped);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.syncEquipmentFromInventory();
                    this.level().playSound(null, this.blockPosition(), SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Direct armor equip
            if (ScrollItemHelper.isBisonArmor(stack) && this.inventory.getItem(1).isEmpty()) {
                if (!this.level().isClientSide) {
                    ItemStack equipped = stack.copy();
                    equipped.setCount(1);
                    this.inventory.setItem(1, equipped);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.syncEquipmentFromInventory();
                    this.level().playSound(null, this.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Shift + Right-Click with empty hand -> toggle "Sit / Wait Here" mode
            // Shift + Right-Click while holding an item -> open Bison Saddle/Armor/Chest GUI
            if (player.isShiftKeyDown()) {
                if (stack.isEmpty()) {
                    if (!this.level().isClientSide) {
                        this.setOrderedToSit(!this.isOrderedToSit());
                        this.petBison(player, false);
                        player.displayClientMessage(
                                Component.translatable(this.isOrderedToSit() ? "avatar.bison.waiting" : "avatar.bison.following"),
                                true
                        );
                    }
                } else if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
                    this.openBisonInventory(sp);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Baby bison cannot be ridden -> pet gently with hearts & calm sound
            if (this.isBaby() && stack.isEmpty()) {
                this.petBison(player, true);
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Normal Right-Click -> Mount & Ride (unsit automatically + warm heart feedback)
            if (!this.level().isClientSide) {
                this.setSitting(false);
                if (stack.isEmpty() && this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.8, this.getZ(), 3, 0.6, 0.3, 0.6, 0.03);
                }
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        // 3. Empty-hand petting for untamed or friendly bison
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            this.petBison(player, true);
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    public void openBisonInventory(ServerPlayer player) {
        player.openMenu(
                new SimpleMenuProvider(
                        (containerId, inv, p) -> new ContainerBisonChest(containerId, inv, this.inventory, this, p),
                        this.getDisplayName()
                ),
                buf -> buf.writeVarInt(this.getId())
        );
    }

    public void syncEquipmentFromInventory() {
        if (this.level().isClientSide) {
            return;
        }
        ItemStack saddleStack = this.inventory.getItem(0);
        BisonSaddleTier saddle = null;
        if (saddleStack.is(AvatarItems.BISON_SADDLE_BASIC.get())) saddle = BisonSaddleTier.BASIC;
        else if (saddleStack.is(AvatarItems.BISON_SADDLE_STURDY.get())) saddle = BisonSaddleTier.STURDY;
        else if (saddleStack.is(AvatarItems.BISON_SADDLE_STUDDED.get())) saddle = BisonSaddleTier.STUDDED;
        else if (saddleStack.is(AvatarItems.BISON_SADDLE_MAJESTIC.get())) saddle = BisonSaddleTier.MAJESTIC;
        this.setSaddleTier(saddle);

        ItemStack armorStack = this.inventory.getItem(1);
        BisonArmorTier armor = null;
        if (armorStack.is(AvatarItems.BISON_ARMOR_WOVEN.get())) armor = BisonArmorTier.WOVEN;
        else if (armorStack.is(AvatarItems.BISON_ARMOR_CHAIN.get())) armor = BisonArmorTier.CHAIN;
        else if (armorStack.is(AvatarItems.BISON_ARMOR_WROUGHT.get())) armor = BisonArmorTier.WROUGHT;
        else if (armorStack.is(AvatarItems.BISON_ARMOR_LEGENDARY.get())) armor = BisonArmorTier.LEGENDARY;
        this.setArmorTier(armor);

        AttributeInstance armorAttr = this.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            double totalArmor = 2.0
                    + (saddle != null ? saddle.getArmorPoints() : 0.0)
                    + (armor != null ? armor.getArmorPoints() : 0.0);
            armorAttr.setBaseValue(totalArmor);
        }
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        BisonSaddleTier saddle = this.getSaddleTier();
        int maxPassengers = saddle != null ? saddle.getMaxPassengers() : 1;
        return !this.isBaby() && this.getPassengers().size() < maxPassengers;
    }

    @Override
    public boolean canBeCollidedWith() {
        return this.isAlive();
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return (other.canBeCollidedWith() || other.isPushable()) && !this.isPassengerOfSameVehicle(other);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        double seatY = this.isBaby() ? 0.90 : (this.getSaddleTier() != null ? 2.72 : 2.58);
        return new Vec3(0.0, seatY, 0.0);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        int idx = this.getPassengers().indexOf(passenger);
        double seatY = this.isBaby() ? 0.90 : (this.getSaddleTier() != null ? 2.72 : 2.58);
        double forwardOff;
        double sideOff;
        switch (idx) {
            case 0 -> { forwardOff = 0.85; sideOff = 0.0; }
            case 1 -> { forwardOff = -0.15; sideOff = -0.58; }
            case 2 -> { forwardOff = -0.15; sideOff = 0.58; }
            case 3 -> { forwardOff = -0.90; sideOff = -0.58; }
            case 4 -> { forwardOff = -0.90; sideOff = 0.58; }
            default -> { forwardOff = -0.90; sideOff = 0.0; }
        }
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        double sin = Mth.sin(rad);
        double cos = Mth.cos(rad);
        double rx = this.getX() - sin * forwardOff + cos * sideOff;
        double rz = this.getZ() + cos * forwardOff + sin * sideOff;
        callback.accept(passenger, rx, this.getY() + seatY, rz);
    }

    private void petBison(Player player, boolean showMessage) {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + (this.isBaby() ? 1.1 : 2.6), this.getZ(), 6, 0.75, 0.4, 0.75, 0.04);
            sl.playSound(null, this.blockPosition(), SoundEvents.COW_AMBIENT, SoundSource.NEUTRAL, 0.75F, this.isBaby() ? 1.15F : 0.62F);
            if (this.isTamed() && this.getHealth() < this.getMaxHealth()) {
                this.heal(1.0F);
            }
            if (showMessage) {
                player.displayClientMessage(Component.translatable("avatar.bison.petted"), true);
            }
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive() && this.isVehicle() && this.getControllingPassenger() instanceof Player rider) {
            this.setYRot(rider.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(rider.getXRot() * 0.45F);
            this.setRot(this.getYRot(), this.getXRot());
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();

            float forward = rider.zza;
            float strafe = rider.xxa * 0.65F;
            BisonArmorTier armor = this.getArmorTier();
            float armorSpeedMult = armor != null ? armor.getSpeedMultiplier() : 1.0F;
            float baseSpeed = (this.isFlying() ? 0.44F : 0.28F) * armorSpeedMult;

            // Space (jump) lifts off into flight or ascends smoothly
            if (isRiderJumping(rider)) {
                if (!this.isFlying()) {
                    this.setFlying(true);
                }
                Vec3 vel = this.getDeltaMovement();
                this.setDeltaMovement(vel.x, Math.min(0.42, vel.y + 0.14), vel.z);
            } else if (this.isFlying()) {
                // Looking down while moving forward descends smoothly; touching ground lands cleanly
                double vy = this.getDeltaMovement().y * 0.72;
                if (forward > 0.05F && rider.getXRot() > 24.0F) {
                    vy = Math.max(-0.34, vy - 0.08);
                } else if (forward > 0.05F && rider.getXRot() < -24.0F) {
                    vy = Math.min(0.32, vy + 0.07);
                } else if (Math.abs(vy) < 0.02) {
                    vy = 0.0;
                }
                this.setDeltaMovement(this.getDeltaMovement().x, vy, this.getDeltaMovement().z);
                if (this.onGround() && vy <= 0.02) {
                    this.setFlying(false);
                }
            }

            if (this.isControlledByLocalInstance()) {
                this.setSpeed(baseSpeed);
                if (this.isFlying()) {
                    this.moveRelative(baseSpeed * 0.35F, new Vec3(strafe, 0.0, forward));
                    this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.86, 0.90, 0.86));
                } else {
                    super.travel(new Vec3(strafe, travelVector.y, forward));
                }
            } else {
                this.setDeltaMovement(Vec3.ZERO);
            }
            this.calculateEntityStateChange();
            return;
        }
        super.travel(travelVector);
    }

    private static java.lang.reflect.Field riderJumpingField;
    private static boolean riderJumpingFieldResolved = false;

    private static boolean isRiderJumping(LivingEntity rider) {
        if (!riderJumpingFieldResolved) {
            riderJumpingFieldResolved = true;
            try {
                java.lang.reflect.Field f = LivingEntity.class.getDeclaredField("jumping");
                f.setAccessible(true);
                riderJumpingField = f;
            } catch (Throwable ignored) {
                riderJumpingField = null;
            }
        }
        if (riderJumpingField != null) {
            try {
                return riderJumpingField.getBoolean(rider);
            } catch (Throwable ignored) {
            }
        }
        return rider.yya > 0.0F;
    }

    private void calculateEntityStateChange() {
        this.calculateEntityAnimation(false);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (!this.level().isClientSide) {
            for (int i = 0; i < this.inventory.getContainerSize(); i++) {
                ItemStack stack = this.inventory.getItem(i);
                if (!stack.isEmpty()) {
                    this.spawnAtLocation(stack);
                    this.inventory.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.condition.onUpdate();
        if (this.loveTicks > 0) {
            this.loveTicks--;
        }
        if (this.isOrderedToSit() && !this.isVehicle()) {
            if (this.isFlying()) {
                this.setFlying(false);
            }
            this.getNavigation().stop();
            this.setTarget(null);
            Vec3 vel = this.getDeltaMovement();
            this.setDeltaMovement(0.0, Math.min(0.0, vel.y), 0.0);
        } else if (this.isFlying() && this.onGround() && !this.isVehicle()) {
            this.setFlying(false);
        }
    }

    @Override
    public UUID getElement() {
        return BendingStyleIds.AIR;
    }

    @Override
    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(SYNC_OWNER).orElse(null);
    }

    public void setOwnerUUID(@Nullable UUID uuid) {
        this.entityData.set(SYNC_OWNER, Optional.ofNullable(uuid));
    }

    @Override
    @Nullable
    public LivingEntity getOwner() {
        UUID uuid = this.getOwnerUUID();
        return uuid == null ? null : this.level().getPlayerByUUID(uuid);
    }

    public boolean isTamed() {
        return this.getOwnerUUID() != null;
    }

    public boolean isSitting() {
        return this.entityData.get(SYNC_SITTING);
    }

    public boolean isOrderedToSit() {
        return this.isSitting();
    }

    public void setOrderedToSit(boolean sitting) {
        this.setSitting(sitting);
    }

    public void setSitting(boolean sitting) {
        this.entityData.set(SYNC_SITTING, sitting);
        if (sitting) {
            this.setFlying(false);
            this.navigation.stop();
            this.setTarget(null);
            Vec3 vel = this.getDeltaMovement();
            this.setDeltaMovement(0.0, Math.min(0.0, vel.y), 0.0);
        }
    }

    /**
     * Commands this tamed Sky Bison to stand up and fly to its owner when summoned by the Bison Whistle.
     */
    public void callToOwner(Player owner) {
        if (owner == null || !owner.isAlive()) {
            return;
        }
        this.setSitting(false);
        this.setTarget(null);
        this.getNavigation().stop();
        this.setFlying(true);

        double distSqr = this.distanceToSqr(owner);
        if (distSqr > 48.0 * 48.0) {
            net.minecraft.world.phys.Vec3 look = owner.getLookAngle();
            double tx = owner.getX() + look.x * 6.0;
            double tz = owner.getZ() + look.z * 6.0;
            double ty = owner.getY() + 3.5;
            this.moveTo(tx, ty, tz, owner.getYRot(), 0.0F);
        }
        this.getLookControl().setLookAt(owner, 30.0F, 30.0F);
        this.getMoveControl().setWantedPosition(owner.getX(), owner.getY() + 2.5, owner.getZ(), 1.45);
        this.level().playSound(null, this.blockPosition(), SoundEvents.COW_AMBIENT, SoundSource.NEUTRAL, 1.2F, 0.55F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.4, this.getZ(), 10, 0.8, 0.5, 0.8, 0.04);
        }
    }

    public boolean isFlying() {
        return this.entityData.get(SYNC_FLYING);
    }

    public void setFlying(boolean flying) {
        this.entityData.set(SYNC_FLYING, flying);
        this.setNoGravity(flying);
    }

    @Nullable
    public BisonSaddleTier getSaddleTier() {
        return this.entityData.get(SYNC_SADDLE).orElse(null);
    }

    public void setSaddleTier(@Nullable BisonSaddleTier tier) {
        this.entityData.set(SYNC_SADDLE, Optional.ofNullable(tier));
    }

    @Nullable
    public BisonArmorTier getArmorTier() {
        return this.entityData.get(SYNC_ARMOR).orElse(null);
    }

    public void setArmorTier(@Nullable BisonArmorTier tier) {
        this.entityData.set(SYNC_ARMOR, Optional.ofNullable(tier));
    }

    public AnimalCondition getCondition() {
        return this.condition;
    }

    public SimpleContainer getInventory() {
        return this.inventory;
    }

    public boolean isInLove() {
        return this.loveTicks > 0;
    }

    public void setLoveTicks(int loveTicks) {
        this.loveTicks = Math.max(0, loveTicks);
    }

    public boolean onLeftClick(Player player) {
        if (player.getUUID().equals(this.getOwnerUUID()) && player.isShiftKeyDown()) {
            this.setOrderedToSit(!this.isOrderedToSit());
            this.petBison(player, false);
            if (!this.level().isClientSide) {
                player.displayClientMessage(
                        Component.translatable(this.isOrderedToSit() ? "avatar.bison.waiting" : "avatar.bison.following"),
                        true
                );
            }
            return true;
        }
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID ownerId = this.getOwnerUUID();
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
        }
        tag.putBoolean("Sitting", this.isSitting());
        tag.putBoolean("Flying", this.isFlying());
        BisonSaddleTier saddle = this.getSaddleTier();
        if (saddle != null) {
            tag.putInt("SaddleTier", saddle.id());
        }
        BisonArmorTier armor = this.getArmorTier();
        if (armor != null) {
            tag.putInt("ArmorTier", armor.id());
        }
        NonNullList<ItemStack> items = NonNullList.withSize(this.inventory.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < this.inventory.getContainerSize(); i++) {
            items.set(i, this.inventory.getItem(i));
        }
        ContainerHelper.saveAllItems(tag, items, this.registryAccess());
        this.condition.writeToNbt(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.setOwnerUUID(tag.getUUID("Owner"));
        }
        this.setSitting(tag.getBoolean("Sitting"));
        this.setFlying(tag.getBoolean("Flying"));
        NonNullList<ItemStack> items = NonNullList.withSize(this.inventory.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, this.registryAccess());
        for (int i = 0; i < this.inventory.getContainerSize(); i++) {
            this.inventory.setItem(i, items.get(i));
        }
        if (tag.contains("SaddleTier") && this.inventory.getItem(0).isEmpty()) {
            this.setSaddleTier(BisonSaddleTier.get(tag.getInt("SaddleTier")));
        }
        if (tag.contains("ArmorTier") && this.inventory.getItem(1).isEmpty()) {
            this.setArmorTier(BisonArmorTier.get(tag.getInt("ArmorTier")));
        }
        this.syncEquipmentFromInventory();
        this.condition.readFromNbt(tag);
    }
}
