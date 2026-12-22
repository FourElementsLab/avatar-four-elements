package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.client.gui.InventoryOstrichChest;
import com.crowsofwar.avatar.item.OstrichEquipmentTier;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarItems;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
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
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class EntityOstrichHorse extends Animal implements OwnableEntity, PlayerRideableJumping, HasCustomInventoryScreen {
    private static final EntityDataAccessor<Float> SYNC_RIDE_SPEED =
            SynchedEntityData.defineId(EntityOstrichHorse.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SYNC_EQUIPMENT =
            SynchedEntityData.defineId(EntityOstrichHorse.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<UUID>> SYNC_OWNER =
            SynchedEntityData.defineId(EntityOstrichHorse.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> SYNC_SADDLED =
            SynchedEntityData.defineId(EntityOstrichHorse.class, EntityDataSerializers.BOOLEAN);

    private final InventoryOstrichChest chest = new InventoryOstrichChest();
    private int temper = 0;
    private float playerJumpPendingScale = 0.0F;
    private boolean isJumping = false;

    public EntityOstrichHorse(EntityType<? extends EntityOstrichHorse> type, Level level) {
        super(type, level);
        this.chest.addListener(c -> this.syncEquipmentFromInventory());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.45)
                .add(Attributes.ARMOR, 0.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_RIDE_SPEED, 0.0F);
        builder.define(SYNC_EQUIPMENT, -1);
        builder.define(SYNC_OWNER, Optional.empty());
        builder.define(SYNC_SADDLED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.25));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public static boolean isOstrichFood(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == Items.WHEAT
                || item == Items.CARROT
                || item == Items.GOLDEN_CARROT
                || item == Items.APPLE
                || item == Items.GOLDEN_APPLE
                || item == Items.SUGAR
                || item == Items.HAY_BLOCK;
    }

    @Nullable
    public static OstrichEquipmentTier resolveArmorTier(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(AvatarItems.OSTRICH_EQUIP_WOVEN.get()) || stack.is(Items.LEATHER_HORSE_ARMOR)) {
            return OstrichEquipmentTier.WOVEN;
        }
        if (stack.is(AvatarItems.OSTRICH_EQUIP_CHAIN.get())
                || stack.is(Items.IRON_HORSE_ARMOR)
                || stack.is(Items.GOLDEN_HORSE_ARMOR)) {
            return OstrichEquipmentTier.CHAIN;
        }
        if (stack.is(AvatarItems.OSTRICH_EQUIP_PLATE.get()) || stack.is(Items.DIAMOND_HORSE_ARMOR)) {
            return OstrichEquipmentTier.PLATE;
        }
        return null;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return isOstrichFood(stack);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 1. Feeding: tame untamed ostrich-horse, or heal/breed tamed one
        if (isOstrichFood(stack)) {
            if (!this.isTamed()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    ServerLevel sl = (ServerLevel) this.level();
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.05F);
                    boolean premium = stack.is(Items.HAY_BLOCK) || stack.is(Items.GOLDEN_APPLE) || stack.is(Items.GOLDEN_CARROT);
                    this.temper = Math.min(100, this.temper + (premium ? 45 : 25));
                    if (this.temper >= 100 || (premium && this.random.nextInt(3) < 2) || this.random.nextInt(3) == 0) {
                        this.tameTo(player);
                    } else {
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.5, this.getZ(), 6, 0.45, 0.35, 0.45, 0.03);
                    }
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            if (this.getHealth() < this.getMaxHealth()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    boolean premium = stack.is(Items.HAY_BLOCK) || stack.is(Items.GOLDEN_APPLE) || stack.is(Items.GOLDEN_CARROT);
                    this.heal(premium ? 14.0F : 6.0F);
                    ServerLevel sl = (ServerLevel) this.level();
                    sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 1.0F, 1.05F);
                    sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.5, this.getZ(), 6, 0.45, 0.35, 0.45, 0.04);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            return super.mobInteract(player, hand);
        }

        // 2. Tamed interactions: Shift+Right-Click opens inventory; Saddle & Armor direct-equip; Right-Click mounts
        if (this.isTamed()) {
            if (player.isShiftKeyDown()) {
                if (!this.level().isClientSide) {
                    this.openCustomInventoryScreen(player);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Direct saddle equip
            if (stack.is(Items.SADDLE) && this.chest.getItem(InventoryOstrichChest.SLOT_SADDLE).isEmpty()) {
                if (!this.level().isClientSide) {
                    ItemStack equipped = stack.copy();
                    equipped.setCount(1);
                    this.chest.setItem(InventoryOstrichChest.SLOT_SADDLE, equipped);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.syncEquipmentFromInventory();
                    this.level().playSound(null, this.blockPosition(), SoundEvents.HORSE_SADDLE, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            // Direct ostrich / horse armor equip (swaps out existing armor cleanly)
            if (resolveArmorTier(stack) != null) {
                if (!this.level().isClientSide) {
                    ItemStack existing = this.chest.getItem(InventoryOstrichChest.SLOT_ARMOR).copy();
                    ItemStack equipped = stack.copy();
                    equipped.setCount(1);
                    this.chest.setItem(InventoryOstrichChest.SLOT_ARMOR, equipped);
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                        if (!existing.isEmpty() && !player.getInventory().add(existing)) {
                            this.spawnAtLocation(existing);
                        }
                    }
                    this.syncEquipmentFromInventory();
                    this.level().playSound(null, this.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }

            if (!this.isBaby()) {
                if (!this.level().isClientSide) {
                    player.setYRot(this.getYRot());
                    player.setXRot(this.getXRot());
                    player.startRiding(this);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
        } else if (!this.isBaby() && stack.isEmpty()) {
            // 3. Untamed adult ostrich-horse: mount to tame via riding attempts (like vanilla Horse)
            if (!this.level().isClientSide) {
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    private void tameTo(Player player) {
        this.setOwnerUUID(player.getUUID());
        this.temper = 100;
        this.navigation.stop();
        this.setTarget(null);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.5, this.getZ(), 10, 0.55, 0.45, 0.55, 0.05);
            sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.75F, 1.2F);
        }
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!this.level().isClientSide && player instanceof ServerPlayer sp && this.isTamed()) {
            sp.openMenu(new SimpleMenuProvider(
                    (containerId, playerInventory, p) -> new ChestMenu(net.minecraft.world.inventory.MenuType.GENERIC_9x1, containerId, playerInventory, this.chest, 1),
                    this.getDisplayName()
            ));
        }
    }

    public void syncEquipmentFromInventory() {
        if (this.level().isClientSide) {
            return;
        }
        ItemStack saddleStack = this.chest.getItem(InventoryOstrichChest.SLOT_SADDLE);
        ItemStack armorStack = this.chest.getItem(InventoryOstrichChest.SLOT_ARMOR);

        OstrichEquipmentTier tier = resolveArmorTier(armorStack);
        // Also accept ostrich equipment placed in slot 0 for player convenience
        if (tier == null) {
            tier = resolveArmorTier(saddleStack);
        }
        boolean saddled = saddleStack.is(Items.SADDLE) || armorStack.is(Items.SADDLE) || tier != null;

        this.setSaddled(saddled);
        this.setEquipment(tier);

        AttributeInstance armorAttr = this.getAttribute(Attributes.ARMOR);
        if (armorAttr != null) {
            double armorBonus = 0.0;
            if (tier != null) {
                armorBonus = switch (tier) {
                    case WOVEN -> 4.0;
                    case CHAIN -> 8.0;
                    case PLATE -> 12.0;
                };
            }
            armorAttr.setBaseValue(armorBonus);
        }
    }

    public boolean canControlMount() {
        return this.isTamed() && (this.isSaddled() || this.getEquipment() != null);
    }

    @Override
    @Nullable
    public LivingEntity getControllingPassenger() {
        if (!this.isTamed()) {
            return null;
        }
        Entity first = this.getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return !this.isBaby() && this.getPassengers().isEmpty();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, 1.18, 0.0);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        if (!this.hasPassenger(passenger)) {
            return;
        }
        callback.accept(passenger, this.getX(), this.getY() + 1.18, this.getZ());
    }

    @Override
    public void onPlayerJump(int jumpPower) {
        if (!this.canJump()) {
            return;
        }
        int clamped = Math.max(0, Math.min(100, jumpPower));
        if (clamped >= 90) {
            this.playerJumpPendingScale = 1.0F;
        } else {
            this.playerJumpPendingScale = 0.4F + 0.4F * (clamped / 90.0F);
        }
    }

    @Override
    public boolean canJump() {
        return this.canControlMount();
    }

    @Override
    public void handleStartJump(int jumpPower) {
        this.isJumping = true;
    }

    @Override
    public void handleStopJump() {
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
            float strafe = rider.xxa * 0.5F;
            if (forward <= 0.0F) {
                forward *= 0.35F;
            }

            boolean equipped = this.canControlMount();
            float speed = equipped ? 0.56F : 0.30F;

            if (this.onGround() && this.playerJumpPendingScale > 0.0F) {
                double jumpVel = 0.42 + 0.46 * this.playerJumpPendingScale;
                Vec3 vel = this.getDeltaMovement();
                this.setDeltaMovement(vel.x, jumpVel, vel.z);
                if (forward > 0.0F) {
                    float yawRad = this.getYRot() * Mth.DEG_TO_RAD;
                    double forwardBoost = 0.32 * this.playerJumpPendingScale;
                    this.setDeltaMovement(this.getDeltaMovement().add(
                            -Mth.sin(yawRad) * forwardBoost,
                            0.0,
                            Mth.cos(yawRad) * forwardBoost
                    ));
                }
                this.hasImpulse = true;
                this.isJumping = true;
                this.playerJumpPendingScale = 0.0F;
                this.level().playSound(null, this.blockPosition(), SoundEvents.HORSE_JUMP, SoundSource.NEUTRAL, 0.7F, 1.15F);
            }

            if (this.isControlledByLocalInstance()) {
                this.setSpeed(speed);
                super.travel(new Vec3(strafe, travelVector.y, forward));
            } else {
                this.setDeltaMovement(Vec3.ZERO);
            }

            if (this.onGround()) {
                this.isJumping = false;
                this.playerJumpPendingScale = 0.0F;
            }

            if (!this.level().isClientSide) {
                float horizSpeed = (float) this.getDeltaMovement().horizontalDistance();
                this.setRideSpeed(horizSpeed);
            }
            this.calculateEntityAnimation(false);
            return;
        }
        if (!this.level().isClientSide && this.getRideSpeed() > 0.01F) {
            this.setRideSpeed(0.0F);
        }
        super.travel(travelVector);
    }

    @Override
    public void tick() {
        super.tick();
        // Vanilla horse-style riding taming for untamed ostrich-horses
        if (!this.level().isClientSide && !this.isTamed() && this.isVehicle()
                && this.getFirstPassenger() instanceof Player rider && this.tickCount % 20 == 0) {
            this.temper = Math.min(100, this.temper + 18 + this.random.nextInt(15));
            if (this.temper >= 100 || this.random.nextInt(100) < this.temper) {
                this.tameTo(rider);
            } else if (this.random.nextInt(3) == 0) {
                rider.stopRiding();
                ServerLevel sl = (ServerLevel) this.level();
                sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.5, this.getZ(), 7, 0.45, 0.35, 0.45, 0.03);
                sl.playSound(null, this.blockPosition(), SoundEvents.HORSE_ANGRY, SoundSource.NEUTRAL, 0.9F, 1.15F);
            }
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage(Math.max(0.0F, fallDistance - 4.0F), multiplier * 0.5F, source);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (!this.level().isClientSide) {
            for (int i = 0; i < this.chest.getContainerSize(); i++) {
                ItemStack stack = this.chest.getItem(i);
                if (!stack.isEmpty()) {
                    this.spawnAtLocation(stack);
                    this.chest.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        EntityOstrichHorse baby = AvatarEntities.OSTRICH_HORSE.get().create(level);
        if (baby != null && this.getOwnerUUID() != null) {
            baby.setOwnerUUID(this.getOwnerUUID());
        }
        return baby;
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

    public boolean isSaddled() {
        return this.entityData.get(SYNC_SADDLED);
    }

    public void setSaddled(boolean saddled) {
        this.entityData.set(SYNC_SADDLED, saddled);
    }

    public float getRideSpeed() {
        return this.entityData.get(SYNC_RIDE_SPEED);
    }

    public void setRideSpeed(float speed) {
        this.entityData.set(SYNC_RIDE_SPEED, speed);
    }

    @Nullable
    public OstrichEquipmentTier getEquipment() {
        return OstrichEquipmentTier.get(this.entityData.get(SYNC_EQUIPMENT));
    }

    public void setEquipment(@Nullable OstrichEquipmentTier tier) {
        this.entityData.set(SYNC_EQUIPMENT, tier == null ? -1 : tier.id());
    }

    public SimpleContainer getChest() {
        return this.chest;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID owner = this.getOwnerUUID();
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putBoolean("Tamed", true);
        } else {
            tag.putBoolean("Tamed", false);
        }
        tag.putInt("Temper", this.temper);
        tag.putBoolean("Saddled", this.isSaddled());
        tag.putFloat("RideSpeed", this.getRideSpeed());
        tag.putInt("Equipment", this.entityData.get(SYNC_EQUIPMENT));

        NonNullList<ItemStack> items = NonNullList.withSize(this.chest.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < this.chest.getContainerSize(); i++) {
            items.set(i, this.chest.getItem(i));
        }
        ContainerHelper.saveAllItems(tag, items, this.registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            this.setOwnerUUID(tag.getUUID("Owner"));
        }
        this.temper = tag.getInt("Temper");
        this.setRideSpeed(tag.getFloat("RideSpeed"));

        NonNullList<ItemStack> items = NonNullList.withSize(this.chest.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, this.registryAccess());
        for (int i = 0; i < this.chest.getContainerSize(); i++) {
            this.chest.setItem(i, items.get(i));
        }
        this.syncEquipmentFromInventory();

        // Preserve legacy NBT fields if chest slots were empty
        if (tag.contains("Saddled") && tag.getBoolean("Saddled") && !this.isSaddled()) {
            this.setSaddled(true);
        }
        if (tag.contains("Equipment") && this.getEquipment() == null) {
            int eq = tag.getInt("Equipment");
            if (eq >= 0) {
                this.entityData.set(SYNC_EQUIPMENT, eq);
            }
        }
    }
}
