package mods.Hileb.optirefine.optifine.cem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CemVariableStoreTest {
    @Test
    void preservesValuesAcrossGrowthAndKeepsEntityStoresIndependent() {
        CemVariableStore first = new CemVariableStore();
        int[] keys = new int[32];
        for (int index = 0; index < keys.length; index++) {
            keys[index] = CemVariableStore.keyFor("var.test" + index);
            first.set(keys[index], index + 0.5F);
        }

        for (int index = 0; index < keys.length; index++) {
            assertEquals(index + 0.5F, first.get(keys[index]));
        }

        CemVariableStore second = new CemVariableStore();
        second.set(keys[0], 99.0F);
        assertEquals(99.0F, second.get(keys[0]));
        assertEquals(0.0F, second.get(keys[1]));
        assertEquals(0.5F, first.get(keys[0]));
    }

    @Test
    void stringCompatibilityUsesTheSameKeyedStorage() {
        CemVariableStore store = new CemVariableStore();
        store.set("var.compat", 4.5F);
        assertEquals(4.5F, store.get(CemVariableStore.keyFor("var.compat")));
        assertEquals(4.5F, store.get("var.compat"));
    }
}
