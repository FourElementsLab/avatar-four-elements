package com.crowsofwar.avatar;

import com.crowsofwar.avatar.client.AvatarFovChanger;
import com.crowsofwar.avatar.client.AvatarInventoryOverride;
import com.crowsofwar.avatar.client.ClientInput;
import com.crowsofwar.avatar.client.ScrollsPerspectiveModel;
import com.crowsofwar.avatar.client.controls.AvatarControl;
import com.crowsofwar.avatar.client.event.AtmosphericAudioClient;
import com.crowsofwar.avatar.client.event.CelestialVisualsClient;
import com.crowsofwar.avatar.client.event.EnergyUnlockCinematicsClient;
import com.crowsofwar.avatar.client.event.BendingAnimationHandler;
import com.crowsofwar.avatar.client.event.GliderRenderHandler;
import com.crowsofwar.avatar.client.event.OnboardingHintsClient;
import com.crowsofwar.avatar.client.gui.AvatarGuideScreen;
import com.crowsofwar.avatar.client.gui.AvatarUiRenderer;
import com.crowsofwar.avatar.client.gui.FadeElementListener;
import com.crowsofwar.avatar.client.gui.GuiBisonChest;
import com.crowsofwar.avatar.client.gui.RenderElementHandler;
import com.crowsofwar.avatar.client.gui.skills.GetBendingGui;
import com.crowsofwar.avatar.client.gui.skills.SkillsGui;
import com.crowsofwar.avatar.client.model_loaders.obj.AvatarObjModels;
import com.crowsofwar.avatar.client.particles.AvatarParticleProviders;
import com.crowsofwar.avatar.client.particles.newparticles.renderlayers.ParticleBatchRenderer;
import com.crowsofwar.avatar.client.render.AvatarEntityRenderers;
import com.crowsofwar.avatar.client.render.AvatarModelLayers;
import com.crowsofwar.avatar.client.render.RenderSlipstreamInvisibility;
import com.crowsofwar.avatar.client.renderer.LayerGlider;
import com.crowsofwar.avatar.client.renderer.RenderAvatarSphere;
import com.crowsofwar.avatar.client.renderer.RenderLayerAvatarEyes;
import com.crowsofwar.avatar.client.shader.ShaderManager;
import com.crowsofwar.avatar.item.ItemAvatarGuide;
import com.crowsofwar.avatar.item.ItemGlider;
import com.crowsofwar.avatar.item.ItemScroll;
import com.crowsofwar.avatar.network.PacketHandlerClient;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.registry.AvatarMenus;
import com.crowsofwar.avatar.util.data.GliderData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import com.crowsofwar.avatar.entity.mob.EntitySkyBison;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Avatar.MODID, dist = Dist.CLIENT)
public class AvatarClient {
    public AvatarClient(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        // Mod bus registrations
        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(ClientInput.getInstance()::registerKeyMappings);
        modEventBus.addListener(this::registerMenuScreens);
        modEventBus.addListener(this::registerGuiLayers);
        modEventBus.addListener(AvatarModelLayers::registerLayerDefinitions);
        modEventBus.addListener(AvatarEntityRenderers::registerRenderers);
        modEventBus.addListener(LayerGlider::addLayers);
        modEventBus.addListener(RenderLayerAvatarEyes::addLayers);
        modEventBus.addListener(RenderAvatarSphere::addLayers);
        modEventBus.addListener(AvatarParticleProviders::registerProviders);
        modEventBus.addListener(ShaderManager::registerShaders);
        modEventBus.addListener(AvatarObjModels::registerAdditionalModels);
        modEventBus.addListener(ScrollsPerspectiveModel::onModifyBakingResult);

        // Game bus event listeners
        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener(ClientInput.getInstance()::onClientTick);
        gameBus.addListener(ClientInput.getInstance()::onMouseButton);
        gameBus.addListener(AvatarUiRenderer.INSTANCE::onMouseButton);
        gameBus.addListener(AvatarUiRenderer.INSTANCE::onMouseScroll);
        gameBus.addListener(FadeElementListener.getInstance()::onClientTick);
        gameBus.addListener(ParticleBatchRenderer.INSTANCE::onClientTick);
        gameBus.addListener(ParticleBatchRenderer.INSTANCE::onRenderLevelStage);
        gameBus.addListener(CelestialVisualsClient.INSTANCE::onComputeFogColor);
        gameBus.addListener(CelestialVisualsClient.INSTANCE::onClientTick);
        gameBus.addListener(AtmosphericAudioClient.INSTANCE::onClientTick);
        gameBus.addListener(CelestialVisualsClient.INSTANCE::onRenderLevelStage);
        gameBus.addListener(CelestialVisualsClient.INSTANCE::onComputeCameraAngles);
        gameBus.addListener(CelestialVisualsClient.INSTANCE::onRenderGui);
        gameBus.addListener(CelestialVisualsClient.INSTANCE::onRenderScreen);
        gameBus.addListener(EnergyUnlockCinematicsClient.INSTANCE::onClientTick);
        gameBus.addListener(EnergyUnlockCinematicsClient.INSTANCE::onComputeCameraAngles);
        gameBus.addListener(EnergyUnlockCinematicsClient.INSTANCE::onRenderLevelStage);
        gameBus.addListener(EnergyUnlockCinematicsClient.INSTANCE::onRenderGui);
        gameBus.addListener(RenderAvatarSphere::onClientTick);
        gameBus.addListener(RenderAvatarSphere::onCalculateCameraDistance);
        gameBus.addListener(AvatarInventoryOverride.getInstance()::onKeyInput);
        gameBus.addListener(AvatarFovChanger.getInstance()::onComputeFovModifier);
        gameBus.addListener(RenderSlipstreamInvisibility.getInstance()::onRenderLivingPre);
        gameBus.addListener(GliderRenderHandler.getInstance()::onRenderPlayerPre);
        gameBus.addListener(GliderRenderHandler.getInstance()::onRenderPlayerPost);
        gameBus.addListener(BendingAnimationHandler.getInstance()::onRenderHand);
        gameBus.addListener(EventPriority.LOWEST, false, BendingAnimationHandler.getInstance()::onRenderPlayerPre);
        gameBus.addListener(BendingAnimationHandler.getInstance()::onRenderPlayerPost);
        gameBus.addListener(GliderRenderHandler.getInstance()::onRenderLevelStage);
        gameBus.addListener(GliderRenderHandler.getInstance()::onRenderHand);
        gameBus.addListener(GliderRenderHandler.getInstance()::onMouseScroll);
        gameBus.addListener(this::onCalculateDetachedCameraDistance);
        gameBus.addListener(OnboardingHintsClient.INSTANCE::onClientTick);
    }

    private void onCalculateDetachedCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof EntitySkyBison bison) {
            float targetDist = bison.isBaby() ? 5.5F : 10.5F;
            if (event.getDistance() < targetDist) {
                event.setDistance(targetDist);
            }
        }
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            AvatarControl.initControls();
            PacketHandlerClient.setErrorMessageHook(AvatarUiRenderer::displayErrorMessage);
            ItemAvatarGuide.setOpenGuideHook(() -> Minecraft.getInstance().setScreen(new AvatarGuideScreen()));
            PacketHandlerClient.setOpenSkillCardHook(abilityName -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof SkillsGui skillsGui) {
                    skillsGui.openWindowByName(abilityName);
                }
            });
            registerGliderItemProperties();
            registerScrollItemProperties();
            Avatar.LOGGER.info("Initialized {} client subsystems", AvatarInfo.MOD_NAME);
        });
    }


    private void registerScrollItemProperties() {
        ResourceLocation tierKey = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "tier");
        for (var holder : AvatarItems.ALL_SCROLLS) {
            ItemProperties.register(holder.get(), tierKey, (stack, level, entity, seed) -> ItemScroll.getTier(stack) / 7.0F);
        }
    }

    private void registerGliderItemProperties() {
        ResourceLocation statusKey = ResourceLocation.withDefaultNamespace("status");
        ResourceLocation openKey = ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "open");
        ItemProperties.register(AvatarItems.BASIC_GLIDER.get(), statusKey, (stack, level, entity, seed) -> getGliderStatus(stack, entity));
        ItemProperties.register(AvatarItems.MASTER_GLIDER.get(), statusKey, (stack, level, entity, seed) -> getGliderStatus(stack, entity));
        ItemProperties.register(AvatarItems.BASIC_GLIDER.get(), openKey, (stack, level, entity, seed) -> isGliderOpenProperty(stack, entity));
        ItemProperties.register(AvatarItems.MASTER_GLIDER.get(), openKey, (stack, level, entity, seed) -> isGliderOpenProperty(stack, entity));
    }

    private static float isGliderOpenProperty(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        if (stack.getItem() instanceof ItemGlider glider && glider.isBroken(stack)) {
            return 0.0F;
        }
        if (entity instanceof Player player) {
            GliderData data = GliderData.get(player);
            boolean held = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
            if (held && (data.isGliderDeployed() || data.isPlayerGliding())) {
                return 1.0F;
            }
        }
        return stack.getOrDefault(AvatarDataComponents.GLIDER_DEPLOYED.get(), false) ? 1.0F : 0.0F;
    }

    private static float getGliderStatus(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        if (stack.getItem() instanceof ItemGlider glider && glider.isBroken(stack)) {
            return 2.0F;
        }
        if (entity instanceof Player player && GliderData.get(player).isGliderDeployed() && player.getMainHandItem() == stack) {
            return 1.0F;
        }
        return 0.0F;
    }

    private void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(AvatarMenus.BISON_CHEST.get(), GuiBisonChest::new);
        event.register(AvatarMenus.SKILLS_GUI.get(), SkillsGui::new);
        event.register(AvatarMenus.GET_BENDING.get(), GetBendingGui::new);
    }

    private void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(
                VanillaGuiLayers.CROSSHAIR,
                ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "hud"),
                AvatarUiRenderer.INSTANCE
        );
        event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(Avatar.MODID, "active_element"),
                RenderElementHandler.getInstance()
        );
    }
}
