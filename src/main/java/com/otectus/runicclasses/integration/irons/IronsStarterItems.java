package com.otectus.runicclasses.integration.irons;

import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.StarterMagicItems;
import io.redspace.ironsspellbooks.api.item.IScroll;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellSlot;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Iron's Spells API calls, isolated so installations without Iron's never link these classes. */
public final class IronsStarterItems implements StarterMagicItems.Impl {

    private IronsStarterItems() {}

    public static void install() {
        StarterMagicItems.register("irons_spellbooks", new IronsStarterItems());
    }

    @Override
    public void initialize(ItemStack stack, LoadoutDefinition.Candidate candidate) {
        List<LoadoutDefinition.IronsSpell> presets = candidate.ironsSpells();
        if (presets.isEmpty()) throw new IllegalArgumentException("missing Iron's preset");
        List<AbstractSpell> spells = resolveSpells(presets);
        if (stack.getItem() instanceof SpellBook book) {
            book.initializeSpellContainer(stack);
            for (int i = 0; i < spells.size(); i++) {
                LoadoutDefinition.IronsSpell preset = presets.get(i);
                ISpellContainer container = ISpellContainer.get(stack);
                if (container == null || !container.addSpell(spells.get(i), preset.level(), false, stack)) {
                    throw new IllegalArgumentException("Iron's spellbook rejected " + preset.id() + " level " + preset.level());
                }
            }
        } else if (stack.getItem() instanceof IScroll) {
            if (presets.size() != 1) throw new IllegalArgumentException("an Iron's scroll holds exactly one spell");
            ISpellContainer.createScrollContainer(spells.get(0), presets.get(0).level(), stack);
        } else {
            throw new IllegalArgumentException("Iron's preset requires a native spellbook or scroll");
        }
    }

    @Nullable
    @Override
    public String verify(ItemStack stack, LoadoutDefinition.Candidate candidate) {
        List<LoadoutDefinition.IronsSpell> expected = candidate.ironsSpells();
        if (expected.isEmpty()) return "missing Iron's preset";
        if (!(stack.getItem() instanceof SpellBook) && !(stack.getItem() instanceof IScroll)) {
            return "Iron's preset is not on a native spellbook or scroll";
        }
        try {
            resolveSpells(expected);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        ISpellContainer container = ISpellContainer.get(stack);
        if (container == null) return "Iron's item has no native spell container";
        List<LoadoutDefinition.IronsSpell> actual = new ArrayList<>();
        List<SpellSlot> active = container.getActiveSpells();
        for (int i = 0; i < active.size(); i++) {
            SpellSlot slot = active.get(i);
            if (slot.index() != i) return "Iron's active spell slot " + i + " read back index " + slot.index();
            if (!slot.getSpell().isEnabled()) return "Iron's spell is disabled: " + slot.getSpell().getSpellResource();
            actual.add(new LoadoutDefinition.IronsSpell(slot.getSpell().getSpellResource(), slot.getLevel()));
        }
        return expected.equals(actual) ? null : "Iron's read back " + actual + ", expected " + expected;
    }

    private static List<AbstractSpell> resolveSpells(List<LoadoutDefinition.IronsSpell> presets) {
        List<AbstractSpell> resolved = new ArrayList<>();
        for (LoadoutDefinition.IronsSpell preset : presets) {
            AbstractSpell spell = SpellRegistry.getSpell(preset.id());
            if (spell == null || spell == SpellRegistry.none() || !preset.id().equals(spell.getSpellResource())) {
                throw new IllegalArgumentException("Iron's spell is not registered: " + preset.id());
            }
            if (!spell.isEnabled()) throw new IllegalArgumentException("Iron's spell is disabled: " + preset.id());
            if (preset.level() < spell.getMinLevel() || preset.level() > spell.getMaxLevel()) {
                throw new IllegalArgumentException("Iron's spell " + preset.id() + " rejects level " + preset.level()
                        + " (allowed " + spell.getMinLevel() + "-" + spell.getMaxLevel() + ")");
            }
            resolved.add(spell);
        }
        return resolved;
    }
}
