package mods.Hileb.optirefine.optifine.cem;

import java.util.HashMap;
import java.util.Map;

/** A small open-addressed primitive table, allocated only when an entity writes a variable. */
public final class CemVariableStore {
    private static final Map<String, Integer> VARIABLE_KEYS = new HashMap<>();
    private static int nextKey = 1;

    private int[] keys = new int[8];
    private float[] values = new float[8];
    private int size;

    static synchronized int keyFor(String name) {
        Integer key = VARIABLE_KEYS.get(name);
        if (key != null) {
            return key;
        }
        int created = nextKey++;
        VARIABLE_KEYS.put(name, created);
        return created;
    }

    private static int slotFor(int key, int mask) {
        return (key * 0x9E3779B9) & mask;
    }

    private int find(int key) {
        int slot = slotFor(key, keys.length - 1);
        while (keys[slot] != 0 && keys[slot] != key) {
            slot = (slot + 1) & (keys.length - 1);
        }
        return slot;
    }

    public float get(String name) {
        return get(keyFor(name));
    }

    float get(int key) {
        return values[find(key)];
    }

    public void set(String name, float value) {
        set(keyFor(name), value);
    }

    void set(int key, float value) {
        int slot = find(key);
        if (keys[slot] == 0) {
            if ((size + 1) * 2 >= keys.length) {
                grow();
                slot = find(key);
            }
            keys[slot] = key;
            ++size;
        }
        values[slot] = value;
    }

    private void grow() {
        int[] previousKeys = keys;
        float[] previousValues = values;
        keys = new int[previousKeys.length * 2];
        values = new float[keys.length];
        for (int i = 0; i < previousKeys.length; ++i) {
            if (previousKeys[i] != 0) {
                int slot = find(previousKeys[i]);
                keys[slot] = previousKeys[i];
                values[slot] = previousValues[i];
            }
        }
    }
}
