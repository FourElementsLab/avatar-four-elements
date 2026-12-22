package com.crowsofwar.avatar.entity.mob;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.ai.EntityAIAttackMobs;
import com.crowsofwar.avatar.entity.ai.EntityAIBenderDefendVillage;
import com.crowsofwar.avatar.entity.ai.EntityAiGiveScroll;
import com.crowsofwar.avatar.entity.ai.EntityAiKeepDistance;
import com.crowsofwar.avatar.entity.ai.EntityAiUseStaff;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarItems;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public abstract class EntityHumanBender extends EntityBender {
    private static final double ANTI_CROWD_RADIUS = 40.0;
    private static final int MAX_NEARBY_BENDERS = 2;

    private static final EntityDataAccessor<Integer> SYNC_SKIN =
            SynchedEntityData.defineId(EntityHumanBender.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_SCROLLS_LEFT =
            SynchedEntityData.defineId(EntityHumanBender.class, EntityDataSerializers.INT);

    private boolean scrollSold = false;

    protected EntityHumanBender(EntityType<? extends EntityHumanBender> type, Level level) {
        super(type, level);
    }

    /**
     * Balanced spawn predicate for wandering elemental masters:
     * - Surface sky visibility (Earthbenders may also appear in open caves/canyons at Y >= 24)
     * - Anti-crowding cap: prevents clusters of more than 2 benders within 40 blocks.
     */
    public static boolean checkBenderSpawnRules(
            EntityType<? extends EntityHumanBender> type,
            ServerLevelAccessor level,
            MobSpawnType spawnType,
            BlockPos pos,
            RandomSource random
    ) {
        if (!Mob.checkMobSpawnRules(type, level, spawnType, pos, random)) {
            return false;
        }
        if (spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION) {
            boolean isEarth = type == AvatarEntities.EARTHBENDER.get();
            if (!level.canSeeSky(pos) && !(isEarth && pos.getY() >= 24)) {
                return false;
            }
            List<EntityHumanBender> nearby = level.getEntitiesOfClass(
                    EntityHumanBender.class,
                    new AABB(pos).inflate(ANTI_CROWD_RADIUS)
            );
            if (nearby.size() >= MAX_NEARBY_BENDERS) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SYNC_SKIN, 0);
        builder.define(SYNC_SCROLLS_LEFT, 3);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        // High priority so sparring duels immediately conclude at <= 50% HP and award the scroll
        this.goalSelector.addGoal(1, new EntityAiGiveScroll(this));
        this.addBendingTasks();
        this.goalSelector.addGoal(2, new EntityAiUseStaff(this));
        this.goalSelector.addGoal(3, new EntityAiKeepDistance(this, 1.0, 5.0));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new EntityAIBenderDefendVillage(this));
        this.targetSelector.addGoal(3, new EntityAIAttackMobs(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        // Peaceful diamond trade: 1 diamond -> 1 Tier II elemental scroll (once per master),
        // independent of EntityAiGiveScroll sparring rewards.
        if (stack.is(Items.DIAMOND) && this.getTarget() != player) {
            if (!this.level().isClientSide) {
                if (this.scrollSold) {
                    this.level().playSound(null, this.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.9F, 1.0F);
                    player.displayClientMessage(Component.translatable("avatar.bender.trade.sold_out"), true);
                } else {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.scrollSold = true;
                    ItemStack scroll = createElementalScroll(this.getElement(), 2);
                    if (!player.getInventory().add(scroll)) {
                        ItemEntity drop = new ItemEntity(this.level(), player.getX(), player.getY() + 0.5, player.getZ(), scroll);
                        this.level().addFreshEntity(drop);
                    }
                    this.level().playSound(null, this.blockPosition(), SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 1.0F, 1.05F);
                    this.level().playSound(null, this.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.8F, 1.15F);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.4, this.getZ(), 10, 0.35, 0.35, 0.35, 0.04);
                    }
                    player.displayClientMessage(Component.translatable("avatar.bender.trade.success"), true);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private static ItemStack createElementalScroll(@Nullable UUID elementId, int tier) {
        Item item = AvatarItems.SCROLL_ALL.get();
        if (BendingStyleIds.AIR.equals(elementId)) {
            item = AvatarItems.SCROLL_AIR.get();
        } else if (BendingStyleIds.FIRE.equals(elementId)) {
            item = AvatarItems.SCROLL_FIRE.get();
        } else if (BendingStyleIds.WATER.equals(elementId)) {
            item = AvatarItems.SCROLL_WATER.get();
        } else if (BendingStyleIds.EARTH.equals(elementId)) {
            item = AvatarItems.SCROLL_EARTH.get();
        }
        ItemStack scroll = new ItemStack(item);
        scroll.set(AvatarDataComponents.SCROLL_TIER.get(), tier);
        return scroll;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        // Never fight fellow wandering masters, villagers, or village iron golems
        if (target instanceof EntityHumanBender || target instanceof Villager || target instanceof IronGolem) {
            return;
        }
        super.setTarget(target);
    }

    protected void addBendingTasks() {
    }

    protected int getNumSkins() {
        return 1;
    }

    public int getSkin() {
        return this.entityData.get(SYNC_SKIN);
    }

    public void setSkin(int skin) {
        this.entityData.set(SYNC_SKIN, skin);
    }

    public int getScrollsLeft() {
        return this.entityData.get(SYNC_SCROLLS_LEFT);
    }

    public void setScrollsLeft(int scrollsLeft) {
        this.entityData.set(SYNC_SCROLLS_LEFT, Math.max(0, scrollsLeft));
    }

    public boolean hasSoldScroll() {
        return this.scrollSold;
    }

    public void setScrollSold(boolean scrollSold) {
        this.scrollSold = scrollSold;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Skin", this.getSkin());
        tag.putInt("ScrollsLeft", this.getScrollsLeft());
        tag.putBoolean("ScrollSold", this.scrollSold);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setSkin(tag.getInt("Skin"));
        if (tag.contains("ScrollsLeft")) {
            this.setScrollsLeft(tag.getInt("ScrollsLeft"));
        }
        this.scrollSold = tag.getBoolean("ScrollSold");
    }
}
