package com.otectus.runicclasses;

import com.otectus.runicclasses.service.GrantJournal;
import com.otectus.runicclasses.state.ClassState;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link GrantJournal} persistence, recovery tokens, and {@link ClassState}
 * Schema 1/2/3 migration, future-schema quarantine, and collection bounds.
 */
class GrantJournalTest {

    @Test
    void grantJournalRoundTripsThroughNbt() {
        UUID playerId = UUID.randomUUID();
        UUID grantId = UUID.randomUUID();

        GrantJournal journal = new GrantJournal();
        GrantJournal.Entry entry = journal.getOrCreate(playerId);
        entry.sequence = 2;
        entry.grantId = grantId;
        entry.frozenClass = "runicclasses:ranger";
        entry.gearStatus = ClassState.GearStatus.PARTIAL;
        entry.suppliesStatus = ClassState.SuppliesStatus.DONE;
        entry.deliveredMask = ClassState.BIT_WEAPON | ClassState.BIT_HEAD;
        entry.reason = "initial_grant";
        entry.slots.put("primary", new GrantJournal.SlotReceipt("primary", ClassState.BIT_WEAPON,
                "runicclasses:hazel_bow", 1, 1, GrantJournal.SlotState.COMMITTED));
        entry.slots.put("ammunition", new GrantJournal.SlotReceipt("ammunition", ClassState.BIT_AMMO,
                "minecraft:arrow", 16, 0, GrantJournal.SlotState.PENDING_HOLD));

        CompoundTag saved = journal.save(new CompoundTag());
        GrantJournal loaded = GrantJournal.load(saved);

        GrantJournal.Entry back = loaded.find(playerId);
        assertNotNull(back);
        assertEquals(2, back.sequence);
        assertEquals(grantId, back.grantId);
        assertEquals("runicclasses:ranger", back.frozenClass);
        assertEquals(ClassState.GearStatus.PARTIAL, back.gearStatus);
        assertEquals(ClassState.SuppliesStatus.DONE, back.suppliesStatus);
        assertEquals(ClassState.BIT_WEAPON | ClassState.BIT_HEAD, back.deliveredMask);
        assertEquals(2, back.slots.size());
        assertEquals(GrantJournal.SlotState.COMMITTED, back.slots.get("primary").state);
        assertEquals(GrantJournal.SlotState.PENDING_HOLD, back.slots.get("ammunition").state);
    }

    @Test
    void recoveryTokenIsDeterministicAndChangesWithSequence() {
        UUID uuid = UUID.fromString("12345678-1234-4123-8123-123456789abc");
        String t1 = GrantJournal.recoveryToken(uuid, 1);
        String t1Again = GrantJournal.recoveryToken(uuid, 1);
        String t2 = GrantJournal.recoveryToken(uuid, 2);
        assertEquals(6, t1.length());
        assertEquals(t1, t1Again);
        assertNotEquals(t1, t2);
    }

    @Test
    void schemaMigrationAndFutureQuarantineWorkCleanly() {
        // Schema 2 with pendingBagClass migrates to owedClass
        CompoundTag v2 = new CompoundTag();
        v2.putInt("dataVersion", 2);
        v2.putString("pendingBagClass", "runicclasses:druid");
        v2.putBoolean("starterBagGranted", false);
        ClassState s2 = new ClassState();
        s2.deserializeNBT(v2);
        assertFalse(s2.futureSchemaQuarantined);
        assertEquals("runicclasses:druid", s2.owedClass);
        assertEquals(ClassState.GearStatus.UNSEEN, s2.gearStatus);

        // Schema 1 spent migrates to LEGACY
        CompoundTag v1 = new CompoundTag();
        v1.putInt("dataVersion", 1);
        v1.putBoolean("starterBagGranted", true);
        v1.putString("starterBagClass", "runicclasses:paladin");
        ClassState s1 = new ClassState();
        s1.deserializeNBT(v1);
        assertEquals(ClassState.GearStatus.LEGACY, s1.gearStatus);
        assertEquals(ClassState.SuppliesStatus.LEGACY, s1.suppliesStatus);

        // Unknown future schema 99 quarantines for REVIEW
        CompoundTag v99 = new CompoundTag();
        v99.putInt("dataVersion", 99);
        ClassState s99 = new ClassState();
        s99.deserializeNBT(v99);
        assertTrue(s99.futureSchemaQuarantined);
        assertEquals(ClassState.GearStatus.REVIEW, s99.gearStatus);
        assertEquals(ClassState.SuppliesStatus.REVIEW, s99.suppliesStatus);
    }

    @Test
    void studiedTypesAndCooldownsStayBounded() {
        ClassState state = new ClassState();
        for (int i = 0; i < 90; i++) state.rememberStudied("minecraft:mob_" + i);
        assertEquals(ClassState.MAX_STUDIED_TYPES, state.studiedTypes.size());
        assertFalse(state.studiedTypes.contains("minecraft:mob_0"));
        assertTrue(state.studiedTypes.contains("minecraft:mob_89"));

        for (int i = 0; i < 200; i++) state.setCooldownUntil("power_" + i, 1000L + i);
        assertEquals(ClassState.MAX_COOLDOWN_ENTRIES, state.cooldownUntil.size());
    }
}
