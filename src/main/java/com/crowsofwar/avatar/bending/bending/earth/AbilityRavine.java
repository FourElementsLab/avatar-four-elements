package com.crowsofwar.avatar.bending.bending.earth;

import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.common.BattleScarHandler;
import com.crowsofwar.avatar.entity.EntityOffensive;
import com.crowsofwar.avatar.entity.EntityRavine;
import com.crowsofwar.avatar.entity.data.OffensiveBehaviour;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.Bender;
import com.crowsofwar.avatar.util.data.ctx.AbilityContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class AbilityRavine extends Ability {
    private static final String DESTRUCTION = "destruction";
    private static final String DROP_EQUIPMENT = "dropEquipment";
    private static final String WAVE = "wave";
    private static final DustParticleOptions EARTH_DUST = new DustParticleOptions(new Vector3f(0.56F, 0.44F, 0.30F), 1.45F);

    public AbilityRavine() {
        super(Earthbending.ID, "ravine");
        this.setBaseTier(2);
    }

    @Override
    public void execute(AbilityContext ctx) {
        Level level = ctx.getWorld();
        LivingEntity entity = ctx.getBenderEntity();
        Bender bender = ctx.getBender();
        if (level == null || level.isClientSide || !bender.consumeChi(this.getChiCost(ctx))) {
            return;
        }

        AbilityData abilityData = ctx.getAbilityData();
        double mult = abilityData.getDamageMult() * abilityData.getXpModifier();
        double speed = this.getProperty(SPEED, ctx, 8.0F) * 0.08 * mult;
        float damage = (float) (this.getProperty(DAMAGE, ctx, 4.0F) * mult);
        int lifetime = Math.max(25, (int) (this.getIntProperty(LIFETIME, ctx, 40) * mult));
        float size = (float) (this.getProperty(SIZE, ctx, 1.5F) * 0.5F * mult);
        boolean wave = this.getBooleanProperty(WAVE, ctx, false);
        int ravines = wave ? 3 : 1;

        double yawRad = Math.toRadians(entity.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad)).normalize();
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);

        boolean spawnedAny = false;
        for (int i = 0; i < ravines; i++) {
            double sideOffset = wave ? (i - 1) * Math.max(1.2, size * 1.5) : 0.0;
            Vec3 pos = entity.position()
                    .add(forward.scale(1.2))
                    .add(right.scale(sideOffset));

            BlockPos targetPos = BlockPos.containing(pos.x, pos.y - 1.0, pos.z);
            BlockPos secondPos = targetPos.below();
            boolean targetBendable = Earthbending.isBendable(level, targetPos, level.getBlockState(targetPos), 2);
            boolean secondBendable = Earthbending.isBendable(level, secondPos, level.getBlockState(secondPos), 2);

            if (!targetBendable && !secondBendable) {
                if (i == 0) {
                    bender.sendMessage("avatar.earthSourceFail");
                }
                continue;
            }

            EntityRavine ravine = AvatarEntities.RAVINE.get().create(level);
            if (ravine != null) {
                ravine.setOwner(entity);
                ravine.setDamage(damage);
                ravine.setPos(pos.x, targetBendable ? pos.y : pos.y - 1.0, pos.z);
                ravine.setVelocity(forward.scale(Math.max(0.35, Math.min(1.2, speed))));
                ravine.setAbilityName("ravine");
                ravine.setLifeTime(lifetime);
                ravine.setEntitySize(Math.max(0.5F, size), Math.max(0.5F, size));
                ravine.setBehaviour(new RavineBehaviour());
                ravine.setXp(this.getProperty(XP_HIT, ctx, 3.0F));
                ravine.setDistance(Math.max(8.0, speed * 25.0));
                ravine.setBreakBlocks(this.getBooleanProperty(DESTRUCTION, ctx, false));
                ravine.setDropEquipment(this.getBooleanProperty(DROP_EQUIPMENT, ctx, false));
                level.addFreshEntity(ravine);
                spawnedAny = true;
            }
        }

        // Heavy earthbender stomp animation + seismic ground shockwave ring on cast
        if (spawnedAny) {
            entity.swing(InteractionHand.MAIN_HAND, true);
            if (level instanceof ServerLevel serverLevel) {
                BlockPos under = entity.blockPosition().below();
                BlockState ground = serverLevel.getBlockState(under);
                BlockParticleOption rockOpt = new BlockParticleOption(
                        ParticleTypes.BLOCK,
                        ground.isAir() ? Blocks.STONE.defaultBlockState() : ground
                );
                Vec3 foot = entity.position();
                for (int k = 0; k < 22; k++) {
                    double ang = (k / 22.0) * Math.PI * 2.0;
                    double rx = foot.x + Math.cos(ang) * 1.85;
                    double rz = foot.z + Math.sin(ang) * 1.85;
                    serverLevel.sendParticles(rockOpt, rx, foot.y + 0.15, rz, 2, 0.08, 0.12, 0.08, 0.12);
                    serverLevel.sendParticles(EARTH_DUST, rx, foot.y + 0.25, rz, 1, 0.06, 0.08, 0.06, 0.04);
                }
                serverLevel.playSound(null, foot.x, foot.y, foot.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.35F, 0.65F);
                serverLevel.playSound(null, foot.x, foot.y, foot.z, SoundEvents.RAVAGER_STEP, SoundSource.PLAYERS, 1.15F, 0.72F);
                BattleScarHandler.applyCrackPatch(serverLevel, foot, 2.2);
            }
        }
    }

    public static class RavineBehaviour extends OffensiveBehaviour {
        @Override
        public OffensiveBehaviour onUpdate(EntityOffensive entity) {
            if (entity instanceof EntityRavine ravine && !ravine.level().isClientSide) {
                int frequency = Math.max(1, 3 - (int) Math.min(ravine.velocity().length() * 2.0, 2.0));
                if (ravine.tickCount % frequency == 0) {
                    ravine.spawnGroundTremor();
                }
            }
            return this;
        }

        @Override
        public void fromBytes(FriendlyByteBuf buf) {
        }

        @Override
        public void toBytes(FriendlyByteBuf buf) {
        }

        @Override
        public void load(CompoundTag nbt) {
        }

        @Override
        public void save(CompoundTag nbt) {
        }
    }
}
