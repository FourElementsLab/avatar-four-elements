package com.crowsofwar.avatar.util.command;

import com.crowsofwar.avatar.bending.bending.BendingStyleIds;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

public class ArgumentBendingController implements ArgumentType<List<UUID>> {
    private static final DynamicCommandExceptionType UNKNOWN_BENDING =
            new DynamicCommandExceptionType(name -> Component.literal("Unknown bending style: " + name));

    public static final Map<String, UUID> BENDING_BY_NAME = new LinkedHashMap<>();

    static {
        BENDING_BY_NAME.put("airbending", BendingStyleIds.AIR);
        BENDING_BY_NAME.put("firebending", BendingStyleIds.FIRE);
        BENDING_BY_NAME.put("waterbending", BendingStyleIds.WATER);
        BENDING_BY_NAME.put("earthbending", BendingStyleIds.EARTH);
        BENDING_BY_NAME.put("icebending", BendingStyleIds.ICE);
        BENDING_BY_NAME.put("sandbending", BendingStyleIds.SAND);
        BENDING_BY_NAME.put("lightningbending", BendingStyleIds.LIGHTNING);
        BENDING_BY_NAME.put("combustionbending", BendingStyleIds.COMBUSTION);
        BENDING_BY_NAME.put("lavabending", BendingStyleIds.LAVA);
        BENDING_BY_NAME.put("metalbending", BendingStyleIds.METAL);
        BENDING_BY_NAME.put("bloodbending", BendingStyleIds.BLOOD);
        BENDING_BY_NAME.put("spiritbending", BendingStyleIds.SPIRIT);
        BENDING_BY_NAME.put("energybending", BendingStyleIds.ENERGY);
        BENDING_BY_NAME.put("energy", BendingStyleIds.ENERGY);
    }

    public static ArgumentBendingController bending() {
        return new ArgumentBendingController();
    }

    @SuppressWarnings("unchecked")
    public static List<UUID> getBendings(CommandContext<CommandSourceStack> context, String name) {
        return (List<UUID>) context.getArgument(name, List.class);
    }

    public static String getNameForId(UUID id) {
        for (Map.Entry<String, UUID> entry : BENDING_BY_NAME.entrySet()) {
            if (entry.getValue().equals(id)) {
                return entry.getKey();
            }
        }
        return id.toString();
    }

    @Override
    public List<UUID> parse(StringReader reader) throws CommandSyntaxException {
        String token = reader.readUnquotedString().toLowerCase();
        if ("all".equals(token)) {
            return List.copyOf(BENDING_BY_NAME.values());
        }
        UUID id = BENDING_BY_NAME.get(token);
        if (id == null) {
            throw UNKNOWN_BENDING.create(token);
        }
        return List.of(id);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        List<String> options = new java.util.ArrayList<>(BENDING_BY_NAME.keySet());
        options.add("all");
        return SharedSuggestionProvider.suggest(options, builder);
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("airbending", "firebending", "waterbending", "earthbending", "all");
    }
}
