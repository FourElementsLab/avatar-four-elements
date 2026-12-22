package com.crowsofwar.avatar.bending.bending.air;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingAi;
import com.crowsofwar.avatar.entity.AvatarEntity;
import com.crowsofwar.avatar.entity.EntityAirBubble;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.StatusControlController;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

public class AbilityAirBubble extends Ability {
    public AbilityAirBubble() {
        super(Airbending.ID, "air_bubble");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (level == null || level.isClientSide) {
            return;
        }
        EntityAirBubble existing = AvatarEntity.lookupControlledEntity(level, EntityAirBubble.class, entity);
        if (existing != null) {
            existing.discard();
            ctx.getData().removeStatusControl(StatusControlController.BUBBLE_CONTRACT);
            ctx.getData().removeStatusControl(StatusControlController.BUBBLE_EXPAND);
            level.playSound(null, entity.blockPosition(), SoundEvents.BREEZE_IDLE_AIR, SoundSource.PLAYERS, 0.7F, 0.9F);
            return;
        }
        if (!ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }
        EntityAirBubble bubble = AvatarEntities.AIR_BUBBLE.get().create(level);
        if (bubble != null) {
            float size = Math.max(1.8F, this.getProperty(SIZE, ctx, 2.2F));
            float maxHp = this.getProperty("maxHealth", ctx, 20.0F);
            if (maxHp > 0.0F && maxHp < 14.0F) {
                // Match Ice Shield (~20 HP) progression: Lvl1=14, Lvl2=18, Lvl3=20, Lvl4_2=25 (Lvl4_1=-1 unbreakable)
                maxHp = Math.max(14.0F, maxHp * 2.5F);
            }
            // Balanced upkeep so the dome stays reliable in combat instead of collapsing immediately
            float chiPerSec = Math.min(0.60F, this.getProperty("chiPerSecond", ctx, 1.0F) * 0.45F);
            boolean hover = this.getBooleanProperty("hover", ctx, false);

            bubble.setPos(entity.getX(), entity.getY(), entity.getZ());
            bubble.setOwner(entity);
            bubble.setShieldSize(size);
            bubble.setMaxHealth(maxHp);
            bubble.setHealth(maxHp < 0.0F ? 25.0F : maxHp);
            bubble.setChiPerSecond(chiPerSec);
            bubble.setHover(hover);
            level.addFreshEntity(bubble);

            // Allow instant deactivation via RMB StatusControl OR pressing the ability key again
            ctx.getData().addStatusControl(StatusControlController.BUBBLE_CONTRACT);
            level.playSound(null, entity.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.85F, 1.25F);
        }
    }

    @Override
    public BendingAi getAi(Mob entity, Bender bender) {
        return new AiAirBubble(this, entity, bender);
    }
}
