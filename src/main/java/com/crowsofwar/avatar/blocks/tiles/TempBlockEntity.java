package com.crowsofwar.avatar.blocks.tiles;

import com.crowsofwar.avatar.registry.AvatarBlockEntities;
import com.crowsofwar.avatar.registry.AvatarBlocks;
import com.crowsofwar.avatar.registry.AvatarParticles;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.joml.Vector3f;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

public class TempBlockEntity extends BlockEntity {
    private static final String TAG_RENDER_BLOCK = "RenderBlock";
    private static final String TAG_RESTORE_BLOCK = "RestoreBlock";
    private static final String TAG_LIFETIME = "Lifetime";

    private BlockState renderBlock = Blocks.AIR.defaultBlockState();
    private BlockState restoreBlock = Blocks.AIR.defaultBlockState();
    private int lifetime = 160;

    public TempBlockEntity(BlockPos pos, BlockState state) {
        super(AvatarBlockEntities.TEMP_BLOCK.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TempBlockEntity blockEntity) {
        blockEntity.lifetime--;
        boolean isSoulFire = blockEntity.renderBlock.is(Blocks.SOUL_FIRE);
        boolean isHot = blockEntity.renderBlock.is(Blocks.LAVA) || blockEntity.renderBlock.is(Blocks.MAGMA_BLOCK);
        if (isSoulFire && level instanceof ServerLevel serverLevel) {
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                blockEntity.lifetime = 0;
            } else {
                if (blockEntity.lifetime % 5 == 0) {
                    serverLevel.sendParticles(
                            ParticleTypes.SOUL_FIRE_FLAME,
                            pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5,
                            2, 0.25, 0.15, 0.25, 0.015
                    );
                    serverLevel.sendParticles(
                            new DustParticleOptions(new Vector3f(0.18F, 0.78F, 1.0F), 1.05F),
                            pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                            1, 0.25, 0.15, 0.25, 0.01
                    );
                }
                if (blockEntity.lifetime % 8 == 0) {
                    AABB box = new AABB(pos).inflate(0.05, 0.25, 0.05);
                    List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
                    for (LivingEntity living : entities) {
                        if (!living.fireImmune()) {
                            living.igniteForSeconds(4);
                            living.hurt(level.damageSources().inFire(), 2.3F);
                        }
                    }
                }
            }
        }
        if (isHot && level instanceof ServerLevel serverLevel) {
            if (blockEntity.lifetime % 10 == 0) {
                serverLevel.sendParticles(
                        blockEntity.renderBlock.is(Blocks.LAVA) ? ParticleTypes.LAVA : AvatarParticles.FIRE.get(),
                        pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                        1, 0.25, 0.05, 0.25, 0.01
                );
            }
            if (blockEntity.lifetime % 8 == 0) {
                AABB box = new AABB(pos).inflate(0.05, 0.35, 0.05);
                List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box);
                for (LivingEntity living : entities) {
                    if (!living.fireImmune()) {
                        living.igniteForSeconds(3);
                        living.hurt(level.damageSources().lava(), blockEntity.renderBlock.is(Blocks.LAVA) ? 3.0F : 1.5F);
                    }
                }
            }
        }
        if (blockEntity.lifetime <= 0) {
            BlockState target = (blockEntity.restoreBlock != null && !blockEntity.restoreBlock.is(AvatarBlocks.TEMP_BLOCK.get()))
                    ? blockEntity.restoreBlock
                    : Blocks.AIR.defaultBlockState();
            level.setBlock(pos, target, Block.UPDATE_ALL);
            level.sendBlockUpdated(pos, state, target, Block.UPDATE_ALL);
            if (isHot && level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.25, 0.1, 0.25, 0.02);
                if (level.random.nextInt(5) == 0) {
                    level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 1.2F);
                }
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_RENDER_BLOCK)) {
            this.renderBlock = NbtUtils.readBlockState(
                    registries.lookupOrThrow(Registries.BLOCK),
                    tag.getCompound(TAG_RENDER_BLOCK)
            );
        }
        if (tag.contains(TAG_RESTORE_BLOCK)) {
            this.restoreBlock = NbtUtils.readBlockState(
                    registries.lookupOrThrow(Registries.BLOCK),
                    tag.getCompound(TAG_RESTORE_BLOCK)
            );
        }
        if (tag.contains(TAG_LIFETIME)) {
            this.lifetime = tag.getInt(TAG_LIFETIME);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_RENDER_BLOCK, NbtUtils.writeBlockState(this.renderBlock));
        tag.put(TAG_RESTORE_BLOCK, NbtUtils.writeBlockState(this.restoreBlock));
        tag.putInt(TAG_LIFETIME, this.lifetime);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public BlockState getRenderBlock() {
        return this.renderBlock;
    }

    public void setRenderBlock(BlockState renderBlock) {
        this.renderBlock = renderBlock;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    public BlockState getRestoreBlock() {
        return this.restoreBlock;
    }

    public void setRestoreBlock(BlockState restoreBlock) {
        if (restoreBlock != null && !restoreBlock.is(AvatarBlocks.TEMP_BLOCK.get())) {
            this.restoreBlock = restoreBlock;
            this.setChanged();
        }
    }

    public int getLifetime() {
        return this.lifetime;
    }

    public void setLifetime(int lifetime) {
        this.lifetime = Math.max(1, lifetime);
        this.setChanged();
    }
}
