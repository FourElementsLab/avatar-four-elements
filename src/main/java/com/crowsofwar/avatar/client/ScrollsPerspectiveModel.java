package com.crowsofwar.avatar.client;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jetbrains.annotations.Nullable;

/**
 * Wraps scroll item BakedModels in 1.21.1 so that GUI perspective renders the glowing scroll model
 * while world/hand perspectives render the standard scroll model.
 */
public class ScrollsPerspectiveModel extends BakedModelWrapper<BakedModel> {
    private final BakedModel guiModel;

    public ScrollsPerspectiveModel(BakedModel regularModel, BakedModel guiModel) {
        super(regularModel);
        this.guiModel = guiModel;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext displayContext, PoseStack poseStack, boolean applyLeftHandTransform) {
        BakedModel chosen = displayContext == ItemDisplayContext.GUI ? this.guiModel : this.originalModel;
        return chosen.applyTransform(displayContext, poseStack, applyLeftHandTransform);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData, @Nullable RenderType renderType) {
        return this.originalModel.getQuads(state, side, rand, extraData, renderType);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        return this.originalModel.getParticleIcon(data);
    }

    @Override
    public ItemOverrides getOverrides() {
        return this.originalModel.getOverrides();
    }

    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        for (DeferredItem<Item> scrollItem : AvatarItems.ALL_SCROLLS) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(scrollItem.get());
            ModelResourceLocation invMrl = ModelResourceLocation.inventory(id);
            BakedModel regular = models.get(invMrl);
            if (regular == null) {
                continue;
            }
            ModelResourceLocation glowMrl = ModelResourceLocation.standalone(
                    ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "item/" + id.getPath() + "_glow")
            );
            BakedModel glow = models.getOrDefault(glowMrl, regular);
            models.put(invMrl, new ScrollsPerspectiveModel(regular, glow));
        }
    }
}
