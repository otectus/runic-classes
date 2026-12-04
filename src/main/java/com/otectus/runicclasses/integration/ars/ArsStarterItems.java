package com.otectus.runicclasses.integration.ars;

import com.hollingsworth.arsnouveau.api.registry.GlyphRegistry;
import com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart;
import com.hollingsworth.arsnouveau.api.spell.ISpellCaster;
import com.hollingsworth.arsnouveau.api.spell.ISpellCasterProvider;
import com.hollingsworth.arsnouveau.api.spell.Spell;
import com.hollingsworth.arsnouveau.common.items.SpellBook;
import com.otectus.runicclasses.equipment.LoadoutDefinition;
import com.otectus.runicclasses.equipment.StarterMagicItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Ars Nouveau API calls, isolated so installations without Ars never link these classes. */
public final class ArsStarterItems implements StarterMagicItems.Impl {

    private ArsStarterItems() {}

    public static void install() {
        StarterMagicItems.register("ars_nouveau", new ArsStarterItems());
    }

    @Override
    public void initialize(ItemStack stack, LoadoutDefinition.Candidate candidate) {
        LoadoutDefinition.ArsSpell preset = candidate.arsSpell();
        if (preset == null) throw new IllegalArgumentException("missing Ars preset");
        if (!(stack.getItem() instanceof SpellBook book) || !(stack.getItem() instanceof ISpellCasterProvider provider)) {
            throw new IllegalArgumentException("Ars preset requires a native spellbook");
        }
        List<AbstractSpellPart> parts = resolveParts(preset, book);
        Spell spell = new Spell(parts);
        if (!spell.isValid()) throw new IllegalArgumentException("Ars rejected spell recipe " + preset.recipe());
        ISpellCaster caster = provider.getSpellCaster(stack);
        caster.setSpell(spell, 0);
        caster.setSpellName(preset.name(), 0);
        caster.setCurrentSlot(0);
    }

    @Nullable
    @Override
    public String verify(ItemStack stack, LoadoutDefinition.Candidate candidate) {
        LoadoutDefinition.ArsSpell expected = candidate.arsSpell();
        if (expected == null) return "missing Ars preset";
        if (!(stack.getItem() instanceof SpellBook book) || !(stack.getItem() instanceof ISpellCasterProvider provider)) {
            return "Ars preset is not on a native spellbook";
        }
        ISpellCaster caster = provider.getSpellCaster(stack);
        if (caster.getCurrentSlot() != 0) return "Ars selected slot is " + caster.getCurrentSlot() + ", expected 0";
        Spell spell = caster.getSpell(0);
        if (spell == null || !spell.isValid()) return "Ars slot 0 has no valid spell";
        List<ResourceLocation> actual = spell.serializeRecipe();
        if (!expected.recipe().equals(actual) || !expected.name().equals(caster.getSpellName(0))) {
            return "Ars read back " + caster.getSpellName(0) + " " + actual
                    + ", expected " + expected.name() + " " + expected.recipe();
        }
        try {
            resolveParts(expected, book);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        return null;
    }

    private static List<AbstractSpellPart> resolveParts(LoadoutDefinition.ArsSpell preset, SpellBook book) {
        List<AbstractSpellPart> parts = new ArrayList<>();
        for (ResourceLocation id : preset.recipe()) {
            AbstractSpellPart part = GlyphRegistry.getSpellPart(id);
            if (part == null) throw new IllegalArgumentException("Ars glyph is not registered: " + id);
            if (!part.isEnabled()) throw new IllegalArgumentException("Ars glyph is disabled: " + id);
            if (part.getConfigTier().value > book.getTier().value) {
                throw new IllegalArgumentException("Ars glyph " + id + " is tier " + part.getConfigTier().value
                        + " but the book is tier " + book.getTier().value);
            }
            parts.add(part);
        }
        return parts;
    }
}
