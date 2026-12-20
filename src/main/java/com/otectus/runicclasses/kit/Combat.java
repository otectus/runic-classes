package com.otectus.runicclasses.kit;

import com.otectus.runicclasses.equipment.ClassEquipmentTags;
import com.otectus.runicclasses.equipment.EquipmentEligibility;
import com.otectus.runicclasses.host.CombatHost;
import com.otectus.runicclasses.host.GateAction;
import com.otectus.runicclasses.host.Hosts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared combat vocabulary for class effects. Host-independent: delegates secondary-damage context
 * and magic tagging to {@link Hosts#combat()} and ally resolution to {@link AllyPolicy}.
 */
public final class Combat {

    public static final int IRON_CHEST_DEFENSE = 6;

    private Combat() {}

    public static boolean isMelee(DamageSource source, @Nullable Entity attacker) {
        return attacker != null && source.getEntity() == attacker && source.getDirectEntity() == attacker
                && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !isMagic(source);
    }

    public static boolean isProjectile(DamageSource source, @Nullable Entity attacker) {
        return attacker != null && source.getEntity() == attacker && source.is(DamageTypeTags.IS_PROJECTILE);
    }

    public static boolean isMagic(DamageSource source) {
        return Hosts.combat().isMagicDamage(source);
    }

    public static boolean unarmed(Player player) {
        return player.getMainHandItem().isEmpty();
    }

    public static boolean monkTechniqueReady(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.isEmpty()) return true;
        return monkWeaponReady(player);
    }

    public static boolean monkWeaponReady(Player player) {
        ItemStack main = player.getMainHandItem();
        return !main.isEmpty() && main.is(ClassEquipmentTags.MONK_WEAPONS) && player.getOffhandItem().isEmpty()
                && EquipmentEligibility.allows(player, main, GateAction.ATTACK);
    }

    public static boolean isUndead(LivingEntity entity) {
        return entity.getMobType() == MobType.UNDEAD;
    }

    public static boolean lightChest(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return !(chest.getItem() instanceof ArmorItem armor) || armor.getDefense() < IRON_CHEST_DEFENSE;
    }

    public static boolean noHeavyArmor(Player player) {
        for (ItemStack stack : player.getArmorSlots()) {
            if (!lightPiece(stack)) return false;
        }
        return true;
    }

    public static boolean lightPiece(ItemStack stack) {
        if (!(stack.getItem() instanceof ArmorItem armor)) return true;
        int iron = switch (armor.getEquipmentSlot()) {
            case HEAD, FEET -> 2;
            case LEGS -> 5;
            case CHEST -> IRON_CHEST_DEFENSE;
            default -> Integer.MAX_VALUE;
        };
        return armor.getDefense() < iron;
    }

    public static boolean isAlly(Player member, @Nullable Entity other) {
        return AllyPolicy.isAlly(member, other);
    }

    public static boolean isEnemy(Player member, @Nullable Entity other) {
        if (!(other instanceof LivingEntity living) || !living.isAlive() || other instanceof ArmorStand) return false;
        if (other instanceof Player || isAlly(member, other)) return false;
        if (other instanceof Enemy) return true;
        return other instanceof Mob mob && mob.getTarget() != null && isAlly(member, mob.getTarget());
    }

    public static List<LivingEntity> alliesNear(ServerPlayer member, Vec3 center, double radius, boolean includeSelf) {
        AABB box = new AABB(center, center).inflate(radius);
        double r2 = radius * radius;
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : member.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == member && !includeSelf) continue;
            if (e.distanceToSqr(center) <= r2 && isAlly(member, e)) out.add(e);
        }
        return out;
    }

    public static List<LivingEntity> enemiesNear(ServerPlayer member, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius);
        double r2 = radius * radius;
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity e : member.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (e.distanceToSqr(center) <= r2 && isEnemy(member, e)) out.add(e);
        }
        return out;
    }

    public static boolean isPetOf(Entity entity, Player owner) {
        return entity instanceof TamableAnimal pet && pet.isTame() && owner.getUUID().equals(pet.getOwnerUUID());
    }

    public static boolean isAnimalOrArthropod(@Nullable Entity entity) {
        return entity instanceof Animal || (entity instanceof LivingEntity l && l.getMobType() == MobType.ARTHROPOD);
    }

    /**
     * Deals class-effect damage as a Runic secondary hit, restoring the target's prior
     * {@code invulnerableTime} if the damage is refused or canceled (HIGH-06).
     */
    public static boolean secondaryHurt(ServerPlayer owner, LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0.0f || !target.isAlive() || target.isRemoved() || !Hosts.combat().mayEmitSecondary()) return false;
        try (CombatHost.SecondaryScope scope = Hosts.combat().pushSecondary(owner.getUUID())) {
            if (scope.isSuppressed()) return false;
            int priorInvuln = target.invulnerableTime;
            target.invulnerableTime = 0;
            boolean dealt = target.hurt(source, amount);
            if (!dealt) {
                target.invulnerableTime = priorInvuln;
            }
            return dealt;
        }
    }

    public static boolean inCombat(ServerPlayer player, long now) {
        return now - CombatMemory.of(player).lastCombatTick <= 100;
    }
}
