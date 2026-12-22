package com.crowsofwar.avatar.client.command;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.config.ConfigClient;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * Client-side command (/avatar eyes ...) allowing live adjustment of Avatar State glowing eyes
 * in F5 without restarting the game. Values persist locally in ConfigClient.
 */
@EventBusSubscriber(modid = Avatar.MODID, value = Dist.CLIENT)
public final class AvatarEyesClientCommand {
    private AvatarEyesClientCommand() {
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("avatar")
                        .then(Commands.literal("eyes")
                                .then(Commands.literal("offset")
                                        .then(Commands.argument("y", FloatArgumentType.floatArg(-4.0F, 4.0F))
                                                .executes(ctx -> {
                                                    float y = FloatArgumentType.getFloat(ctx, "y");
                                                    ConfigClient.INSTANCE.avatarEyesOffsetY.set((double) y);
                                                    ConfigClient.SPEC.save();
                                                    sendFeedback(ctx.getSource(), Component.translatable("avatar.eyes.cmd.offset", String.format("%.2f", y)));
                                                    return 1;
                                                })))
                                .then(Commands.literal("spacing")
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(-2.0F, 2.0F))
                                                .executes(ctx -> {
                                                    float s = FloatArgumentType.getFloat(ctx, "value");
                                                    ConfigClient.INSTANCE.avatarEyesSpacing.set((double) s);
                                                    ConfigClient.SPEC.save();
                                                    sendFeedback(ctx.getSource(), Component.translatable("avatar.eyes.cmd.spacing", String.format("%.2f", s)));
                                                    return 1;
                                                })))
                                .then(Commands.literal("size")
                                        .then(Commands.argument("width", FloatArgumentType.floatArg(0.5F, 3.0F))
                                                .then(Commands.argument("height", FloatArgumentType.floatArg(0.5F, 3.0F))
                                                        .executes(ctx -> {
                                                            float w = FloatArgumentType.getFloat(ctx, "width");
                                                            float h = FloatArgumentType.getFloat(ctx, "height");
                                                            ConfigClient.INSTANCE.avatarEyesWidth.set((double) w);
                                                            ConfigClient.INSTANCE.avatarEyesHeight.set((double) h);
                                                            ConfigClient.SPEC.save();
                                                            sendFeedback(ctx.getSource(), Component.translatable("avatar.eyes.cmd.size",
                                                                    String.format("%.2f", w), String.format("%.2f", h)));
                                                            return 1;
                                                        }))))
                                .then(Commands.literal("toggle")
                                        .executes(ctx -> {
                                            boolean next = !ConfigClient.INSTANCE.avatarEyesEnabled.get();
                                            ConfigClient.INSTANCE.avatarEyesEnabled.set(next);
                                            ConfigClient.SPEC.save();
                                            sendFeedback(ctx.getSource(), Component.translatable(
                                                    next ? "avatar.eyes.cmd.enabled" : "avatar.eyes.cmd.disabled"));
                                            return 1;
                                        }))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> {
                                            ConfigClient.INSTANCE.avatarEyesEnabled.set(true);
                                            ConfigClient.INSTANCE.avatarEyesOffsetY.set(0.0);
                                            ConfigClient.INSTANCE.avatarEyesSpacing.set(0.0);
                                            ConfigClient.INSTANCE.avatarEyesWidth.set(1.0);
                                            ConfigClient.INSTANCE.avatarEyesHeight.set(1.0);
                                            ConfigClient.SPEC.save();
                                            sendFeedback(ctx.getSource(), Component.translatable("avatar.eyes.cmd.reset"));
                                            return 1;
                                        }))
                                .then(Commands.literal("status")
                                        .executes(ctx -> {
                                            sendFeedback(ctx.getSource(), Component.translatable("avatar.eyes.cmd.status",
                                                    ConfigClient.INSTANCE.avatarEyesEnabled.get() ? "ON" : "OFF",
                                                    String.format("%.2f", ConfigClient.INSTANCE.avatarEyesOffsetY.get()),
                                                    String.format("%.2f", ConfigClient.INSTANCE.avatarEyesSpacing.get()),
                                                    String.format("%.2f", ConfigClient.INSTANCE.avatarEyesWidth.get()),
                                                    String.format("%.2f", ConfigClient.INSTANCE.avatarEyesHeight.get())));
                                            return 1;
                                        })))
        );
    }

    private static void sendFeedback(CommandSourceStack source, Component msg) {
        source.sendSuccess(() -> msg, false);
    }
}
