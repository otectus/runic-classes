package com.otectus.runicclasses.gametest.integration.irons;

import io.redspace.ironsspellbooks.api.item.IScroll;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** Test-only native cast exercise. Call only after confirming that Iron's is loaded. */
public final class IronsDayOneCast {

    private IronsDayOneCast() {}

    @Nullable
    public static String verify(ServerPlayer player, ItemStack stack) {
        ISpellContainer container = ISpellContainer.get(stack);
        if (container == null || container.getActiveSpells().isEmpty()) return "no active native Iron's spell";
        SpellSlot slot = container.getActiveSpells().get(0);
        MagicData magic = MagicData.getPlayerMagicData(player);
        if (magic == null) return "player has no Iron's magic data";
        ItemStack oldMainHand = player.getMainHandItem();
        float oldMana = magic.getMana();
        float fullMana = (float) player.getAttributeValue(AttributeRegistry.MAX_MANA.get());
        try {
            magic.resetCastingState();
            magic.setMana(fullMana);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            CastSource source = stack.getItem() instanceof IScroll ? CastSource.SCROLL : CastSource.SPELLBOOK;
            boolean accepted = slot.getSpell().attemptInitiateCast(
                    stack, slot.getLevel(), player.level(), player, source, true, "mainhand");
            return accepted ? null : "native pre-cast rejected " + slot.getSpell().getSpellResource()
                    + " level " + slot.getLevel() + " at the player's full mana " + fullMana;
        } finally {
            magic.resetCastingState();
            magic.setMana(oldMana);
            player.setItemInHand(InteractionHand.MAIN_HAND, oldMainHand);
        }
    }
}
