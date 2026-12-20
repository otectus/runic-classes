package com.otectus.runicclasses.perk.handlers;

import com.otectus.runicclasses.integration.irons.IronsSpellsBridge;
import com.otectus.runicclasses.kit.ClassModule;
import com.otectus.runicclasses.kit.Hit;
import com.otectus.runicclasses.kit.Perks;
import com.otectus.runicclasses.kit.SpellCast;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Wizard (Intelligence / Magic) — the Study.
 * Host-independent; Spell Economy's fallback triggers strictly from {@link com.otectus.runicclasses.mixin.PaidEnchantMixin}
 * after a genuine paid survival enchanting-table operation (HIGH-08).
 */
public final class WizardPerks implements ClassModule {

    static final String SPELL_ECONOMY = "cls_wizard_spell_economy";
    static final String PRODIGY = "cls_wizard_prodigy";
    static final String ARCHMAGE = "cls_wizard_archmage";

    @Override
    public void spellCast(ServerPlayer member, SpellCast cast) {
        if (Perks.on(member, SPELL_ECONOMY)) cast.reduceManaCost(Perks.pct(SPELL_ECONOMY, 0));
    }

    @Override
    public int spellLevelBonus(ServerPlayer member) {
        return Perks.on(member, ARCHMAGE) ? 1 : 0;
    }

    @Override
    public void outgoing(Hit hit) {
        if (hit.magic && !IronsSpellsBridge.active() && Perks.on(hit.member, ARCHMAGE)) hit.addPercent(Perks.pct(ARCHMAGE, 0));
    }

    @Override
    public double levelUpDiscount(Player member, @Nullable String skillName) {
        if (!Perks.on(member, PRODIGY) || skillName == null) return 0.0;
        boolean studied = "intelligence".equals(skillName) || "magic".equals(skillName);
        return studied ? Perks.pct(PRODIGY, 0) : 0.0;
    }

    /** Called by {@code PaidEnchantMixin} strictly after a survival enchanting table click spent XP levels. */
    public static void onPaidEnchant(ServerPlayer player, int levelsSpent) {
        if (player == null || levelsSpent <= 0 || player.getAbilities().instabuild) return;
        if (IronsSpellsBridge.active() || !Perks.on(player, SPELL_ECONOMY)) return;
        player.giveExperienceLevels(1);
    }
}
