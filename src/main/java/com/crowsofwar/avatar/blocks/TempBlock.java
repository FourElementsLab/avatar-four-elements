package com.crowsofwar.avatar.blocks;

import com.crowsofwar.avatar.blocks.tiles.TempBlockEntity;
import com.crowsofwar.avatar.registry.AvatarBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class TempBlock extends Block implements EntityBlock {
    private static final VoxelShape FIRE_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public TempBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TempBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof TempBlockEntity be && be.getRenderBlock().is(Blocks.SOUL_FIRE)) {
            return Shapes.empty();
        }
        return super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level.getBlockEntity(pos) instanceof TempBlockEntity be && be.getRenderBlock().is(Blocks.SOUL_FIRE)) {
            return FIRE_SHAPE;
        }
        return super.getShape(state, level, pos, context);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof TempBlockEntity be) {
            BlockState render = be.getRenderBlock();
            if (render.is(Blocks.SOUL_FIRE)) {
                return 10;
            }
            if (render.is(Blocks.LAVA)) {
                return 15;
            }
        }
        return super.getLightEmission(state, level, pos);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == AvatarBlockEntities.TEMP_BLOCK.get()
                ? (lvl, pos, blockState, be) -> TempBlockEntity.serverTick(lvl, pos, blockState, (TempBlockEntity) be)
                : null;
    }
}
