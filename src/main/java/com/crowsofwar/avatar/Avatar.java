package com.crowsofwar.avatar;

import com.crowsofwar.avatar.common.triggers.AvatarTriggers;
import com.crowsofwar.avatar.config.ConfigChi;
import com.crowsofwar.avatar.config.ConfigClient;
import com.crowsofwar.avatar.config.ConfigGlider;
import com.crowsofwar.avatar.config.ConfigMobs;
import com.crowsofwar.avatar.config.ConfigSkills;
import com.crowsofwar.avatar.config.ConfigStats;
import com.crowsofwar.avatar.entity.data.Behavior;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.registry.AvatarArmorMaterials;
import com.crowsofwar.avatar.registry.AvatarAttachments;
import com.crowsofwar.avatar.registry.AvatarBendingRegistry;
import com.crowsofwar.avatar.registry.AvatarBlockEntities;
import com.crowsofwar.avatar.registry.AvatarBlocks;
import com.crowsofwar.avatar.registry.AvatarCreativeTabs;
import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.registry.AvatarItems;
import com.crowsofwar.avatar.registry.AvatarLootModifiers;
import com.crowsofwar.avatar.registry.AvatarMenus;
import com.crowsofwar.avatar.registry.AvatarParticles;
import com.crowsofwar.avatar.registry.AvatarSounds;
import com.crowsofwar.avatar.registry.AvatarStructures;
import com.crowsofwar.avatar.util.AvatarDataSerializers;
import com.crowsofwar.avatar.util.command.AvatarArgumentTypes;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(Avatar.MODID)
public class Avatar {
    public static final String MODID = "avatarmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Avatar(IEventBus modEventBus, ModContainer modContainer) {
        AvatarLog.setLogger(LOGGER);

        AvatarDataComponents.register(modEventBus);
        AvatarAttachments.register(modEventBus);
        AvatarDataSerializers.register(modEventBus);
        Behavior.registerBehaviours();
        AvatarBendingRegistry.init();
        AvatarBlocks.register(modEventBus);
        AvatarBlockEntities.register(modEventBus);
        AvatarEntities.register(modEventBus);
        AvatarArmorMaterials.register(modEventBus);
        AvatarItems.register(modEventBus);
        AvatarLootModifiers.register(modEventBus);
        AvatarMenus.register(modEventBus);
        AvatarCreativeTabs.register(modEventBus);
        AvatarParticles.register(modEventBus);
        AvatarSounds.register(modEventBus);
        AvatarStructures.register(modEventBus);
        AvatarTriggers.register(modEventBus);
        AvatarArgumentTypes.register(modEventBus);

        modEventBus.addListener(AvatarNetwork::registerPayloads);

        modContainer.registerConfig(ModConfig.Type.SERVER, ConfigStats.SPEC, "avatarmod-stats.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, ConfigSkills.SPEC, "avatarmod-skills.toml");
        modContainer.registerConfig(ModConfig.Type.SERVER, ConfigChi.SPEC, "avatarmod-chi.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, ConfigMobs.SPEC, "avatarmod-mobs.toml");
        modContainer.registerConfig(ModConfig.Type.COMMON, ConfigGlider.SPEC, "avatarmod-glider.toml");
        modContainer.registerConfig(ModConfig.Type.CLIENT, ConfigClient.SPEC, "avatarmod-client.toml");

        LOGGER.info("Initialized {} ({})", AvatarInfo.MOD_NAME, AvatarInfo.VERSION);
    }
}
