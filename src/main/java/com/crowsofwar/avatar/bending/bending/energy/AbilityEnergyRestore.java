package com.crowsofwar.avatar.bending.bending.energy;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.blood.BloodDrainHandler;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Energy Restore: restores the bender's Chi and cleanses all negative status effects
 * with a radiant golden-turquoise spiritual pulse.
 */
public class AbilityEnergyRestore extends Ability {
    private static final DustParticleOptions LOTUS_CYAN = new DustParticleOptions(new Vector3f(0.32F, 0.96F, 0.88F), 1.35F);
    private static final DustParticleOptions LOTUS_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.90F, 0.42F), 1.35F);

    public AbilityEnergyRestore() {
        super(Energybending.ID, "energy_restore");
        this.setBaseTier(3);
        this.setBuff(true);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity caster = ctx.getBenderEntity();
        if (!(level instanceof ServerLevel serverLevel) || caster == null) {
            return;
        }

        BendingData data = ctx.getData();
        // Restore Chi (+70% of max Chi) and clear burnout
        float maxChi = data.chi().getMaxChi();
        data.chi().changeAvailableChi(maxChi * 0.70F);
        data.chi().changeTotalChi(maxChi * 0.50F);

        // Remove bending seal / suppression block
        BloodDrainHandler.clearSilence(caster);
        data.getMiscData().setCanUseAbilities(true);

        // Cleanse all negative status effects
        List<Holder<MobEffect>> toRemove = new ArrayList<>();
        for (MobEffectInstance inst : caster.getActiveEffects()) {
            if (!inst.getEffect().value().isBeneficial()) {
                toRemove.add(inst.getEffect());
            }
        }
        for (Holder<MobEffect> effect : toRemove) {
            caster.removeEffect(effect);
        }
        caster.clearFire();
        caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, true));

        // Radiant lotus burst particles
        for (int i = 0; i < 24; i++) {
            double ang = (i / 24.0) * Math.PI * 2.0;
            double r = 1.25;
            serverLevel.sendParticles(i % 2 == 0 ? LOTUS_CYAN : LOTUS_GOLD,
                    caster.getX() + Math.cos(ang) * r, caster.getY() + 0.9, caster.getZ() + Math.sin(ang) * r,
                    2, 0.08, 0.25, 0.08, 0.04);
        }
        serverLevel.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.1, caster.getZ(), 20, 0.6, 0.8, 0.6, 0.08);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.95F, 1.35F);
        serverLevel.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);

        if (caster instanceof Player player) {
            player.displayClientMessage(Component.translatable("avatar.ability.energy_restore.done"), true);
        }
    }
}
