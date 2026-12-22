package com.crowsofwar.avatar.loot;

import com.crowsofwar.avatar.registry.AvatarDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * NeoForge 1.21.1 Global Loot Modifier that injects an elemental bending scroll
 * with a configured chance and tier range into vanilla structure chest loot tables.
 */
public class AddScrollLootModifier extends LootModifier {
    public static final MapCodec<AddScrollLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            LootModifier.codecStart(inst).and(inst.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(m -> m.item),
                    Codec.FLOAT.fieldOf("chance").forGetter(m -> m.chance),
                    Codec.INT.optionalFieldOf("min_tier", 1).forGetter(m -> m.minTier),
                    Codec.INT.optionalFieldOf("max_tier", 3).forGetter(m -> m.maxTier)
            )).apply(inst, AddScrollLootModifier::new)
    );

    private final Item item;
    private final float chance;
    private final int minTier;
    private final int maxTier;

    public AddScrollLootModifier(LootItemCondition[] conditionsIn, Item item, float chance, int minTier, int maxTier) {
        super(conditionsIn);
        this.item = item;
        this.chance = chance;
        this.minTier = Math.max(1, minTier);
        this.maxTier = Math.max(this.minTier, Math.min(7, maxTier));
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (context.getRandom().nextFloat() < this.chance) {
            int tier = this.minTier + context.getRandom().nextInt(this.maxTier - this.minTier + 1);
            ItemStack stack = new ItemStack(this.item);
            stack.set(AvatarDataComponents.SCROLL_TIER.get(), tier);
            generatedLoot.add(stack);
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
