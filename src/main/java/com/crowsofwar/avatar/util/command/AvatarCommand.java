package com.crowsofwar.avatar.util.command;

import com.crowsofwar.avatar.Avatar;
import com.crowsofwar.avatar.bending.bending.Abilities;
import com.crowsofwar.avatar.bending.bending.Ability;
import com.crowsofwar.avatar.bending.bending.BendingStyle;
import com.crowsofwar.avatar.bending.bending.BendingStyles;
import com.crowsofwar.avatar.common.AgniKaiDuelManager;
import com.crowsofwar.avatar.common.AvatarStateHandler;
import com.crowsofwar.avatar.common.FireKarmaHandler;
import com.crowsofwar.avatar.entity.mob.EntityAzula;
import com.crowsofwar.avatar.entity.mob.EntityCombustionMan;
import com.crowsofwar.avatar.entity.mob.EntityHama;
import com.crowsofwar.avatar.registry.AvatarEntities;
import com.crowsofwar.avatar.common.LionTurtleAltarGenerator;
import com.crowsofwar.avatar.common.SpiritCutsceneHandler;
import com.crowsofwar.avatar.common.WorldCelestialEvents;
import com.crowsofwar.avatar.common.WorldCelestialEvents.CelestialEvent;
import com.crowsofwar.avatar.config.AbilityPropertiesManager;
import com.crowsofwar.avatar.network.AvatarNetwork;
import com.crowsofwar.avatar.network.packets.PacketCPlayerData;
import com.crowsofwar.avatar.network.packets.PacketCSyncAbilityProperties;
import com.crowsofwar.avatar.util.data.AbilityData;
import com.crowsofwar.avatar.util.data.BendingData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = Avatar.MODID)
public final class AvatarCommand {
    private AvatarCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("avatar")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("bending")
                        .then(Commands.literal("add")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("bending", ArgumentBendingController.bending())
                                                .executes(ctx -> addBending(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        ArgumentBendingController.getBendings(ctx, "bending")
                                                )))))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("bending", ArgumentBendingController.bending())
                                                .executes(ctx -> removeBending(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        ArgumentBendingController.getBendings(ctx, "bending")
                                                )))))
                        .then(Commands.literal("list")
                                .executes(ctx -> listBending(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> listBending(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("ability")
                        .then(Commands.literal("get")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("ability", ArgumentAbility.ability())
                                                .executes(ctx -> getAbility(
                                                        ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        ArgumentAbility.getAbility(ctx, "ability")
                                                )))))
                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("ability", ArgumentAbility.ability())
                                                .then(Commands.argument("level", IntegerArgumentType.integer(-1, AbilityData.MAX_LEVEL))
                                                        .executes(ctx -> setAbility(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                ArgumentAbility.getAbility(ctx, "ability"),
                                                                IntegerArgumentType.getInteger(ctx, "level"),
                                                                null
                                                        ))
                                                        .then(Commands.argument("path", StringArgumentType.word())
                                                                .executes(ctx -> setAbility(
                                                                        ctx.getSource(),
                                                                        EntityArgument.getPlayer(ctx, "player"),
                                                                        ArgumentAbility.getAbility(ctx, "ability"),
                                                                        IntegerArgumentType.getInteger(ctx, "level"),
                                                                        StringArgumentType.getString(ctx, "path")
                                                                ))))))))
                .then(Commands.literal("xp")
                        .then(Commands.literal("set")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("ability", ArgumentAbility.ability())
                                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F, 100.0F))
                                                        .executes(ctx -> setXp(
                                                                ctx.getSource(),
                                                                EntityArgument.getPlayer(ctx, "player"),
                                                                ArgumentAbility.getAbility(ctx, "ability"),
                                                                FloatArgumentType.getFloat(ctx, "amount")
                                                        )))))))
                .then(Commands.literal("config")
                        .then(Commands.literal("sync")
                                .executes(ctx -> syncAbilityConfigs(ctx.getSource())))
                        .then(Commands.literal("info")
                                .executes(ctx -> configInfo(ctx.getSource()))))
                .then(Commands.literal("max")
                        .executes(ctx -> maxPlayer(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> maxPlayer(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("state")
                        .then(Commands.literal("on")
                                .executes(ctx -> toggleState(ctx.getSource(), ctx.getSource().getPlayerOrException(), true))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> toggleState(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), true))))
                        .then(Commands.literal("off")
                                .executes(ctx -> toggleState(ctx.getSource(), ctx.getSource().getPlayerOrException(), false))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> toggleState(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), false))))
                        .then(Commands.literal("berserk")
                                .executes(ctx -> {
                                    ServerPlayer target = ctx.getSource().getPlayerOrException();
                                    AvatarStateHandler.triggerBerserkForTest(target);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Triggered Berserk Avatar State for " + target.getGameProfile().getName()), true);
                                    return 1;
                                })))
                .then(Commands.literal("event")
                        .then(Commands.literal("comet")
                                .executes(ctx -> setCelestialEvent(ctx.getSource(), CelestialEvent.SOZINS_COMET)))
                        .then(Commands.literal("eclipse")
                                .executes(ctx -> setCelestialEvent(ctx.getSource(), CelestialEvent.SOLAR_ECLIPSE)))
                        .then(Commands.literal("fullmoon")
                                .executes(ctx -> setCelestialEvent(ctx.getSource(), CelestialEvent.FULL_MOON)))
                        .then(Commands.literal("clear")
                                .executes(ctx -> setCelestialEvent(ctx.getSource(), CelestialEvent.NONE))))
                .then(Commands.literal("firecolor")
                        .then(Commands.literal("default")
                                .executes(ctx -> setFireColor(ctx.getSource(), ctx.getSource().getPlayerOrException(), FireKarmaHandler.OVERRIDE_DEFAULT)))
                        .then(Commands.literal("blue")
                                .executes(ctx -> setFireColor(ctx.getSource(), ctx.getSource().getPlayerOrException(), FireKarmaHandler.OVERRIDE_BLUE)))
                        .then(Commands.literal("golden")
                                .executes(ctx -> setFireColor(ctx.getSource(), ctx.getSource().getPlayerOrException(), FireKarmaHandler.OVERRIDE_GOLDEN)))
                        .then(Commands.literal("karma")
                                .then(Commands.argument("value", IntegerArgumentType.integer(FireKarmaHandler.MIN_KARMA, FireKarmaHandler.MAX_KARMA))
                                        .executes(ctx -> setFireKarma(
                                                ctx.getSource(),
                                                ctx.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(ctx, "value")
                                        )))))
                .then(Commands.literal("testenergy")
                        .executes(ctx -> spawnTestEnergyAltar(ctx.getSource(), ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("spiritcutscene")
                        .then(Commands.argument("stage", IntegerArgumentType.integer(1, 4))
                                .executes(ctx -> runSpiritCutscene(
                                        ctx.getSource(),
                                        ctx.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(ctx, "stage")
                                ))))
                .then(Commands.literal("spawnboss")
                        .then(Commands.literal("combustionman")
                                .executes(ctx -> spawnCombustionMan(ctx.getSource(), ctx.getSource().getPlayerOrException())))
                        .then(Commands.literal("azula")
                                .executes(ctx -> spawnAzula(ctx.getSource(), ctx.getSource().getPlayerOrException())))
                        .then(Commands.literal("hama")
                                .executes(ctx -> spawnHama(ctx.getSource(), ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("duel")
                        .then(Commands.literal("accept")
                                .executes(ctx -> AgniKaiDuelManager.acceptChallenge(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                        .then(Commands.literal("decline")
                                .executes(ctx -> AgniKaiDuelManager.declineChallenge(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                        .then(Commands.literal("cancel")
                                .executes(ctx -> AgniKaiDuelManager.forfeitOrCancel(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> AgniKaiDuelManager.sendChallenge(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player")
                                ) ? 1 : 0)))
                .then(Commands.literal("unlockall")
                        .executes(ctx -> unlockAll(ctx.getSource(), ctx.getSource().getPlayerOrException(), AbilityData.MAX_LEVEL))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> unlockAll(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), AbilityData.MAX_LEVEL))
                                .then(Commands.argument("level", IntegerArgumentType.integer(0, AbilityData.MAX_LEVEL))
                                        .executes(ctx -> unlockAll(
                                                ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player"),
                                                IntegerArgumentType.getInteger(ctx, "level")
                                        )))))
        );

        // Public survival-friendly /agnikai command (no OP required)
        dispatcher.register(Commands.literal("agnikai")
                .then(Commands.literal("accept")
                        .executes(ctx -> AgniKaiDuelManager.acceptChallenge(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("decline")
                        .executes(ctx -> AgniKaiDuelManager.declineChallenge(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("cancel")
                        .executes(ctx -> AgniKaiDuelManager.forfeitOrCancel(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("forfeit")
                        .executes(ctx -> AgniKaiDuelManager.forfeitOrCancel(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> AgniKaiDuelManager.sendChallenge(
                                ctx.getSource().getPlayerOrException(),
                                EntityArgument.getPlayer(ctx, "player"),
                                false
                        ) ? 1 : 0)
                        .then(Commands.literal("real")
                                .executes(ctx -> AgniKaiDuelManager.sendChallenge(
                                        ctx.getSource().getPlayerOrException(),
                                        EntityArgument.getPlayer(ctx, "player"),
                                        true
                                ) ? 1 : 0)))
        );
    }

    private static int spawnCombustionMan(CommandSourceStack source, ServerPlayer player) {
        EntityCombustionMan boss = AvatarEntities.COMBUSTION_MAN.get().create(player.serverLevel());
        if (boss == null) {
            source.sendFailure(Component.literal("Failed to create EntityCombustionMan."));
            return 0;
        }
        net.minecraft.world.phys.Vec3 pos = player.position().add(player.getLookAngle().scale(8.0));
        boss.moveTo(pos.x, player.getY() + 0.5, pos.z, player.getYRot() + 180.0F, 0.0F);
        player.serverLevel().addFreshEntity(boss);
        source.sendSuccess(() -> Component.translatable("avatar.boss.combustion_man.spawned"), true);
        return 1;
    }

    private static int spawnAzula(CommandSourceStack source, ServerPlayer player) {
        EntityAzula boss = AvatarEntities.AZULA.get().create(player.serverLevel());
        if (boss == null) {
            source.sendFailure(Component.literal("Failed to create EntityAzula."));
            return 0;
        }
        net.minecraft.world.phys.Vec3 pos = player.position().add(player.getLookAngle().scale(8.0));
        boss.moveTo(pos.x, player.getY() + 0.5, pos.z, player.getYRot() + 180.0F, 0.0F);
        player.serverLevel().addFreshEntity(boss);
        source.sendSuccess(() -> Component.translatable("avatar.boss.azula.spawned"), true);
        return 1;
    }

    private static int spawnHama(CommandSourceStack source, ServerPlayer player) {
        EntityHama boss = AvatarEntities.HAMA.get().create(player.serverLevel());
        if (boss == null) {
            source.sendFailure(Component.literal("Failed to create EntityHama."));
            return 0;
        }
        net.minecraft.world.phys.Vec3 pos = player.position().add(player.getLookAngle().scale(8.0));
        boss.moveTo(pos.x, player.getY() + 0.5, pos.z, player.getYRot() + 180.0F, 0.0F);
        player.serverLevel().addFreshEntity(boss);
        source.sendSuccess(() -> Component.translatable("avatar.boss.hama.spawned"), true);
        return 1;
    }

    private static int addBending(CommandSourceStack source, ServerPlayer target, List<UUID> bendings) {
        BendingData data = BendingData.get(target);
        int added = 0;
        for (UUID id : bendings) {
            if (!data.hasBendingId(id)) {
                data.addBendingId(id);
                added++;
            }
        }
        if (data.getActiveBendingId() == null && !bendings.isEmpty()) {
            data.setActiveBendingId(bendings.get(0));
        }
        sync(target, data);
        int finalAdded = added;
        source.sendSuccess(() -> Component.literal("Added " + finalAdded + " bending style(s) to " + target.getGameProfile().getName()), true);
        return added;
    }

    private static int removeBending(CommandSourceStack source, ServerPlayer target, List<UUID> bendings) {
        BendingData data = BendingData.get(target);
        int removed = 0;
        for (UUID id : bendings) {
            if (data.hasBendingId(id)) {
                data.removeBendingId(id);
                removed++;
            }
        }
        sync(target, data);
        int finalRemoved = removed;
        source.sendSuccess(() -> Component.literal("Removed " + finalRemoved + " bending style(s) from " + target.getGameProfile().getName()), true);
        return removed;
    }

    private static int listBending(CommandSourceStack source, ServerPlayer target) {
        BendingData data = BendingData.get(target);
        List<UUID> bendings = data.getAllBendingIds();
        if (bendings.isEmpty()) {
            source.sendSuccess(() -> Component.literal(target.getGameProfile().getName() + " is a non-bender."), false);
            return 0;
        }
        String joined = String.join(", ", bendings.stream().map(ArgumentBendingController::getNameForId).toList());
        source.sendSuccess(() -> Component.literal(target.getGameProfile().getName() + " bendings (" + bendings.size() + "): " + joined), false);
        return bendings.size();
    }

    private static int getAbility(CommandSourceStack source, ServerPlayer target, String abilityName) {
        AbilityData abilityData = BendingData.get(target).getAbilityData(abilityName);
        source.sendSuccess(() -> Component.literal(
                target.getGameProfile().getName() + " - " + abilityName
                        + ": level=" + abilityData.getLevel()
                        + ", path=" + abilityData.getPath()
                        + ", xp=" + abilityData.getXp()
        ), false);
        return 1;
    }

    private static int setAbility(CommandSourceStack source, ServerPlayer target, String abilityName, int level, String pathName) {
        BendingData data = BendingData.get(target);
        AbilityData abilityData = data.getAbilityData(abilityName);
        abilityData.setLevel(level);
        if (pathName != null) {
            try {
                abilityData.setPath(AbilityData.AbilityTreePath.valueOf(pathName.toUpperCase()));
            } catch (IllegalArgumentException e) {
                source.sendFailure(Component.literal("Invalid path '" + pathName + "'. Use main, first, or second."));
                return 0;
            }
        }
        sync(target, data);
        source.sendSuccess(() -> Component.literal(
                "Set " + target.getGameProfile().getName() + "'s " + abilityName + " to level " + abilityData.getLevel() + " (" + abilityData.getPath() + ")"
        ), true);
        return 1;
    }

    private static int setXp(CommandSourceStack source, ServerPlayer target, String abilityName, float amount) {
        BendingData data = BendingData.get(target);
        AbilityData abilityData = data.getAbilityData(abilityName);
        abilityData.setXp(amount);
        sync(target, data);
        source.sendSuccess(() -> Component.literal(
                "Set " + target.getGameProfile().getName() + "'s XP for " + abilityName + " to " + amount
        ), true);
        return 1;
    }

    private static int syncAbilityConfigs(CommandSourceStack source) {
        var map = AbilityPropertiesManager.INSTANCE.toSyncMap();
        AvatarNetwork.sendToAllPlayers(new PacketCSyncAbilityProperties(map));
        source.sendSuccess(() -> Component.literal("Synced " + map.size() + " ability definitions to all clients. Use /reload to re-read datapacks."), true);
        return map.size();
    }

    private static int configInfo(CommandSourceStack source) {
        int count = AbilityPropertiesManager.INSTANCE.all().size();
        source.sendSuccess(() -> Component.literal("Loaded " + count + " ability JSON definitions from data/avatarmod/abilities/."), false);
        return count;
    }

    private static int unlockAll(CommandSourceStack source, ServerPlayer target, int level) {
        BendingData data = BendingData.get(target);
        for (BendingStyle style : BendingStyles.all()) {
            if (!data.hasBendingId(style.getId())) {
                data.addBendingId(style.getId());
            }
        }
        if (data.getActiveBendingId() == null && !BendingStyles.all().isEmpty()) {
            data.setActiveBendingId(BendingStyles.all().get(0).getId());
        }
        int unlockedAbilities = 0;
        for (Ability ability : Abilities.all()) {
            AbilityData ad = data.getAbilityData(ability.getName());
            ad.setLevel(level);
            ad.setXp(100.0F);
            if (level >= AbilityData.MAX_LEVEL && ad.getPath() == AbilityData.AbilityTreePath.MAIN) {
                ad.setPath(AbilityData.AbilityTreePath.FIRST);
            }
            unlockedAbilities++;
        }
        data.chi().setMaxChi(100.0F);
        data.chi().setTotalChi(100.0F);
        data.chi().setAvailableChi(100.0F);
        sync(target, data);
        int finalCount = unlockedAbilities;
        source.sendSuccess(() -> Component.literal(
                "Unlocked all " + BendingStyles.all().size() + " bending styles and " + finalCount
                        + " abilities (level " + (level + 1) + ") + full Chi for " + target.getGameProfile().getName()
        ), true);
        return finalCount;
    }

    private static int maxPlayer(CommandSourceStack source, ServerPlayer target) {
        int res = unlockAll(source, target, AbilityData.MAX_LEVEL);
        BendingData data = BendingData.get(target);
        if (data != null && data.getPerformance() != null) {
            data.getPerformance().setScore(100.0);
        }
        sync(target, data);
        source.sendSuccess(() -> Component.literal("Maxed all elements, abilities, Chi, and BattlePerformanceScore for " + target.getGameProfile().getName()), true);
        return res;
    }

    private static int toggleState(CommandSourceStack source, ServerPlayer target, boolean enable) {
        AvatarStateHandler.setAvatarState(target, enable);
        source.sendSuccess(() -> Component.literal("Avatar State " + (enable ? "ENABLED" : "DISABLED") + " for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int setCelestialEvent(CommandSourceStack source, CelestialEvent event) {
        WorldCelestialEvents.setForcedEvent(source.getServer(), event);
        if (event == CelestialEvent.NONE) {
            source.sendSuccess(() -> Component.translatable("avatar.cmd.event.cleared"), true);
        } else {
            source.sendSuccess(() -> Component.translatable("avatar.cmd.event.set", Component.translatable(event.getTranslationKey())), true);
        }
        return 1;
    }

    private static int setFireColor(CommandSourceStack source, ServerPlayer target, int overrideId) {
        FireKarmaHandler.setColorOverride(target, overrideId);
        FireKarmaHandler.FireColor color = FireKarmaHandler.getFireColor(target);
        source.sendSuccess(() -> Component.translatable(
                "avatar.cmd.firecolor.set",
                target.getGameProfile().getName(),
                Component.translatable(color.getTranslationKey())
        ), true);
        return 1;
    }

    private static int setFireKarma(CommandSourceStack source, ServerPlayer target, int karma) {
        FireKarmaHandler.setKarma(target, karma);
        FireKarmaHandler.FireColor color = FireKarmaHandler.getFireColor(target);
        source.sendSuccess(() -> Component.translatable(
                "avatar.cmd.firecolor.karma",
                target.getGameProfile().getName(),
                karma,
                Component.translatable(color.getTranslationKey())
        ), true);
        return 1;
    }

    private static int spawnTestEnergyAltar(CommandSourceStack source, ServerPlayer player) {
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        net.minecraft.core.BlockPos target = player.blockPosition().offset(
                (int) Math.round(look.x * 12.0),
                0,
                (int) Math.round(look.z * 12.0)
        );
        net.minecraft.core.BlockPos core = LionTurtleAltarGenerator.spawnAltarAt(player.serverLevel(), target);
        source.sendSuccess(() -> Component.translatable("avatar.cmd.testenergy.spawned", core.getX(), core.getY(), core.getZ()), true);
        return 1;
    }

    private static void sync(ServerPlayer player, BendingData data) {
        AvatarNetwork.sendToPlayersTrackingEntityAndSelf(player, PacketCPlayerData.full(player.getUUID(), data));
    }

    private static int runSpiritCutscene(CommandSourceStack source, ServerPlayer player, int stage) {
        boolean started = SpiritCutsceneHandler.startCutscene(player, stage, true);
        if (!started) {
            source.sendFailure(Component.translatable("avatar.spirit_cutscene.cmd.failed"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("avatar.spirit_cutscene.cmd.started", stage), false);
        return 1;
    }
}
