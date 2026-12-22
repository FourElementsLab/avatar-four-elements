package com.crowsofwar.avatar.bending.bending.plant;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * Plantbending: Nature Heal — draws moisture from nearby grass, leaves, vines, moss, and flowers
 * to heal the bender and restore Chi.
 */
public class AbilityNatureHeal extends Ability {
    private static final DustParticleOptions DEW_AQUA = new DustParticleOptions(new Vector3f(0.32F, 0.94F, 0.68F), 1.25F);

    public AbilityNatureHeal() {
        super(Plantbending.ID, "nature_heal");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        if (!(level instanceof ServerLevel serverLevel) || entity == null || !ctx.getBender().consumeChi(this.getChiCost(ctx))) {
            return;
        }

        BlockPos center = entity.blockPosition();
        int plantCount = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, -2, -6), center.offset(6, 4, 6))) {
            BlockState st = serverLevel.getBlockState(pos);
            if (isFoliage(st)) {
                plantCount++;
                if (plantCount <= 12 && plantCount % 2 == 0) {
                    serverLevel.sendParticles(DEW_AQUA, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.02);
                }
                if (plantCount >= 18) {
                    break;
                }
            }
        }

        float foliageScale = Math.min(1.8F, 0.7F + plantCount * 0.065F);
        float baseHeal = this.getProperty(DAMAGE, ctx, 3.5F);
        float healAmount = baseHeal * foliageScale;
        float chiRestore = (2.0F + ctx.getLevel() * 0.8F) * foliageScale;

        entity.heal(healAmount);
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60 + ctx.getLevel() * 20, 0));
        ctx.getData().chi().changeAvailableChi(chiRestore);

        float xp = this.getProperty(XP_USE, ctx, 3.0F);
        ctx.getData().getAbilityData(this.getName()).addXp(xp);

        serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, entity.getX(), entity.getY() + 1.0, entity.getZ(), 14, 0.6, 0.8, 0.6, 0.06);
        serverLevel.sendParticles(DEW_AQUA, entity.getX(), entity.getY() + 1.0, entity.getZ(), 16, 0.5, 0.7, 0.5, 0.04);
        serverLevel.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85F, 1.35F);
        serverLevel.playSound(null, center, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 0.9F, 1.05F);
    }

    private static boolean isFoliage(BlockState st) {
        return st.is(BlockTags.LEAVES)
                || st.is(BlockTags.FLOWERS)
                || st.is(BlockTags.CROPS)
                || st.is(Blocks.SHORT_GRASS)
                || st.is(Blocks.TALL_GRASS)
                || st.is(Blocks.FERN)
                || st.is(Blocks.LARGE_FERN)
                || st.is(Blocks.VINE)
                || st.is(Blocks.LILY_PAD)
                || st.is(Blocks.MOSS_BLOCK)
                || st.is(Blocks.MOSS_CARPET)
                || st.is(Blocks.SUGAR_CANE)
                || st.is(Blocks.GRASS_BLOCK);
    }
}
