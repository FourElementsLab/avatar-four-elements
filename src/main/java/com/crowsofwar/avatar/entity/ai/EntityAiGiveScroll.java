package com.crowsofwar.avatar.entity.ai;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.crowsofwar.avatar.entity.mob.EntityHumanBender;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarItems;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Grants an elemental scroll only after the player proves themselves in a sparring duel,
 * reducing the master's HP to 50% or below without killing them.
 */
public class EntityAiGiveScroll extends Goal {
    private final EntityHumanBender bender;
    @Nullable
    private Player sparringWinner;

    public EntityAiGiveScroll(EntityHumanBender bender) {
        this.bender = bender;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.bender.getScrollsLeft() <= 0 || !this.bender.isAlive()) {
            return false;
        }
        if (this.bender.getHealth() > this.bender.getMaxHealth() * 0.5F) {
            return false;
        }
        LivingEntity candidate = this.bender.getLastHurtByMob();
        if (!(candidate instanceof Player)) {
            candidate = this.bender.getTarget();
        }
        if (candidate instanceof Player player && player.isAlive() && !player.isSpectator()
                && this.bender.distanceToSqr(player) <= 18.0 * 18.0) {
            this.sparringWinner = player;
            return true;
        }
        return false;
    }

    @Override
    public void start() {
        if (this.sparringWinner == null || this.bender.level().isClientSide) {
            return;
        }
        // End the duel peacefully and reward the player with a scroll
        this.bender.setTarget(null);
        this.bender.setLastHurtByMob(null);
        this.bender.getNavigation().stop();
        this.bender.setHealth(this.bender.getMaxHealth());
        this.bender.setScrollsLeft(this.bender.getScrollsLeft() - 1);

        ItemStack scroll = createScrollForElement(this.bender.getElement());
        if (!this.sparringWinner.getInventory().add(scroll)) {
            ItemEntity drop = new ItemEntity(this.bender.level(), this.sparringWinner.getX(), this.sparringWinner.getY() + 0.5, this.sparringWinner.getZ(), scroll);
            this.bender.level().addFreshEntity(drop);
        }

        this.sparringWinner.sendSystemMessage(Component.translatable("avatar.sparring.victory"));
        this.bender.level().playSound(null, this.bender.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (this.bender.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.bender.getX(), this.bender.getY() + 1.4, this.bender.getZ(), 12, 0.4, 0.4, 0.4, 0.05);
        }
        this.sparringWinner = null;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    private static ItemStack createScrollForElement(@Nullable UUID elementId) {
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
        ItemStack stack = new ItemStack(item);
        stack.set(AvatarDataComponents.SCROLL_TIER.get(), 2);
        return stack;
    }
}
