package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.client.gui.ContainerBisonChest;
import com.crowsofwar.avatar.client.gui.ContainerGetBending;
import com.crowsofwar.avatar.client.gui.ContainerSkillsGui;
import com.crowsofwar.avatar.util.BisonInventoryPreventDismount;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AvatarMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Avatar.MODID);

    public static final Supplier<MenuType<ContainerBisonChest>> BISON_CHEST = MENUS.register(
            "bison_chest",
            () -> IMenuTypeExtension.create(ContainerBisonChest::fromNetwork)
    );

    public static final Supplier<MenuType<ContainerSkillsGui>> SKILLS_GUI = MENUS.register(
            "skills_gui",
            () -> IMenuTypeExtension.create(ContainerSkillsGui::fromNetwork)
    );

    public static final Supplier<MenuType<ContainerGetBending>> GET_BENDING = MENUS.register(
            "get_bending",
            () -> IMenuTypeExtension.create(ContainerGetBending::fromNetwork)
    );

    private AvatarMenus() {
    }

    public static void register(IEventBus modEventBus) {
        MENUS.register(modEventBus);
        BisonInventoryPreventDismount.setPreventDismountCheck(
                (player, mount) -> player.containerMenu instanceof ContainerBisonChest
        );
    }
}
