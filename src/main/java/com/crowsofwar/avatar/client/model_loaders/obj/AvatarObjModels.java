package com.crowsofwar.avatar.client.model_loaders.obj;

import com.crowsofwar.avatar.Avatar;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.obj.ObjLoader;

/**
 * Integrates NeoForge's built-in {@link ObjLoader} for Avatar Mod's OBJ glider models.
 * Both basic and master/advanced variants are baked against the block atlas so their
 * UVs match {@link InventoryMenu#BLOCK_ATLAS} 1-to-1 with crisp textures.
 */
public final class AvatarObjModels {
    public static final ModelResourceLocation GLIDER_MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "glider/glider_model")
    );
    public static final ModelResourceLocation GLIDER_ADVANCED_MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "glider/glider_model_advanced")
    );
    public static final ResourceLocation GLIDER_BASIC_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/models/glider_basic.png");
    public static final ResourceLocation GLIDER_ADVANCED_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "textures/models/glider_advanced.png");

    private AvatarObjModels() {
    }

    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        ObjLoader.INSTANCE.toString();
        event.register(GLIDER_MODEL);
        event.register(GLIDER_ADVANCED_MODEL);
    }

    public static void renderGliderModel(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            ResourceLocation texture
    ) {
        Minecraft mc = Minecraft.getInstance();
        boolean advanced = GLIDER_ADVANCED_TEXTURE.equals(texture);
        BakedModel baked = mc.getModelManager().getModel(advanced ? GLIDER_ADVANCED_MODEL : GLIDER_MODEL);
        if (baked == mc.getModelManager().getMissingModel()) {
            baked = mc.getModelManager().getModel(GLIDER_MODEL);
            if (baked == mc.getModelManager().getMissingModel()) {
                return;
            }
        }
        // Baked OBJ quads carry block-atlas UVs, so always bind InventoryMenu.BLOCK_ATLAS
        RenderType renderType = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
        VertexConsumer consumer = bufferSource.getBuffer(renderType);
        mc.getBlockRenderer().getModelRenderer().renderModel(
                poseStack.last(),
                consumer,
                null,
                baked,
                1.0F, 1.0F, 1.0F,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY,
                renderType
        );
    }
}
