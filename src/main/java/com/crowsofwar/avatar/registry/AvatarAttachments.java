package com.crowsofwar.avatar.registry;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.util.data.BendingData;
import com.crowsofwar.avatar.util.data.GliderData;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class AvatarAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Avatar.MODID);

    public static final Supplier<AttachmentType<BendingData>> BENDING_DATA = ATTACHMENT_TYPES.register(
            "bending_data",
            () -> AttachmentType.serializable(BendingData::new)
                    .copyOnDeath()
                    .build()
    );

    public static final Supplier<AttachmentType<GliderData>> GLIDER_DATA = ATTACHMENT_TYPES.register(
            "glider_data",
            () -> AttachmentType.builder(GliderData::new)
                    .serialize(GliderData.CODEC)
                    .build()
    );

    private AvatarAttachments() {
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
