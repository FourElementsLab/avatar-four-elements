package com.crowsofwar.avatar.util.command;

import com.crowsofwar.avatar.config.AbilityPropertiesManager;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

public class ArgumentAbility implements ArgumentType<String> {
    private static final DynamicCommandExceptionType UNKNOWN_ABILITY =
            new DynamicCommandExceptionType(name -> Component.literal("Unknown ability: " + name));

    private static final List<String> DEFAULT_ABILITIES = List.of(
            "air_gust", "air_jump", "airblade", "cloudburst", "air_bubble", "air_burst", "slipstream",
            "fire_shot", "flame_strike", "flamethrower", "fireball", "fire_redirect", "flame_glide", "immolate",
            "flow_control", "water_arc", "wave", "water_skate", "water_blast", "water_whip", "cleanse",
            "earth_control", "mine_blocks", "ravine", "wall", "earth_redirect", "earth_spikes", "restore",
            "ice_burst", "ice_prison",
            "sand_prison", "sandstorm",
            "lightning_spear", "lightning_arc", "lightning_redirect", "lightning_raze",
            "explosion", "explosive_pillar"
    );

    public static ArgumentAbility ability() {
        return new ArgumentAbility();
    }

    public static String getAbility(CommandContext<CommandSourceStack> context, String name) {
        return context.getArgument(name, String.class);
    }

    private static Collection<String> knownAbilities() {
        Set<String> loaded = AbilityPropertiesManager.INSTANCE.getLoadedAbilityNames();
        return loaded.isEmpty() ? DEFAULT_ABILITIES : loaded;
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        String name = reader.readUnquotedString().toLowerCase();
        if (!knownAbilities().contains(name)) {
            throw UNKNOWN_ABILITY.create(name);
        }
        return name;
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        return SharedSuggestionProvider.suggest(knownAbilities(), builder);
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("air_gust", "fireball", "water_arc", "earth_control");
    }
}
