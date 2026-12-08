package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.IdList;
import dev.lumenmc.miningtools.logic.Instamine;
import dev.lumenmc.miningtools.logic.Instamine.HasteMode;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.HashMap;
import java.util.Map;

/** "Is this player holding the right tool with enough Efficiency and haste?" Shared by instamine and hammer. */
public final class ToolGate {
    private final IdList tools;
    private final int minEfficiency;
    private final HasteMode hasteMode;
    private final int minHasteLevel;
    private final boolean blockOnFatigue;
    private final Map<String, TagKey<Item>> itemTags = new HashMap<>();

    public ToolGate(java.util.List<String> tools, int minEfficiency, HasteMode hasteMode, int minHasteLevel, boolean blockOnFatigue) {
        this.tools = new IdList(tools);
        this.minEfficiency = minEfficiency;
        this.hasteMode = hasteMode;
        this.minHasteLevel = minHasteLevel;
        this.blockOnFatigue = blockOnFatigue;
        for (String t : this.tools.tagIds()) itemTags.put(t, TagKey.create(Registries.ITEM, Identifier.parse(t)));
    }

    public boolean toolMatches(ItemStack stack) {
        return !stack.isEmpty() && tools.matches(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                t -> stack.is(itemTags.get(t)));
    }

    /** Tool in the main hand plus Efficiency, haste and fatigue rules. */
    public boolean ok(Player player, ItemStack stack) {
        if (!toolMatches(stack)) return false;
        var enchantments = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> efficiency = enchantments.getOrThrow(Enchantments.EFFICIENCY);
        int level = EnchantmentHelper.getItemEnchantmentLevel(efficiency, stack);
        MobEffectInstance haste = player.getEffect(MobEffects.HASTE);
        Instamine.Haste h = haste == null ? Instamine.Haste.NONE : new Instamine.Haste(haste.getAmplifier(), haste.isAmbient());
        var s = new Instamine.Situation(true, level, h, player.hasEffect(MobEffects.MINING_FATIGUE), true);
        return Instamine.applies(true, minEfficiency, hasteMode, minHasteLevel, blockOnFatigue, s);
    }
}
