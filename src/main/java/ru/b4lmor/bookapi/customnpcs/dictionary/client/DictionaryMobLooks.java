package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.Util;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps a virtual mouse position for every previewed mob, so models slowly turn left and right
 * instead of staring at the real cursor. State is shared between the grid and the detail view.
 */
public final class DictionaryMobLooks {
    private static final RandomSource RNG = RandomSource.create();
    private static final float MAX_OFFSET = 25f;
    private static final float SMOOTHNESS = 2.5f;
    private static final int MIN_DELAY_MS = 1000;
    private static final int MAX_DELAY_MS = 4000;

    private static final Map<String, MobLook> LOOKS = new HashMap<>();

    private DictionaryMobLooks() {
    }

    /** Returns the virtual X coordinate the model should look at. */
    public static float lookX(String key, LivingEntity entity, float centerX) {
        long now = Util.getMillis();
        MobLook look = LOOKS.get(key);
        if (look == null || look.entity != entity) {
            look = new MobLook(entity, now);
            LOOKS.put(key, look);
        }
        return centerX + look.offset(now);
    }

    public static void clear() {
        LOOKS.clear();
    }

    private static final class MobLook {
        private final LivingEntity entity;
        private float offset;
        private float target;
        private long lastMs;
        private long nextChangeMs;

        private MobLook(LivingEntity entity, long now) {
            this.entity = entity;
            this.lastMs = now;
            // Desynchronise the models from each other.
            this.nextChangeMs = now + RNG.nextInt(MAX_DELAY_MS);
        }

        private float offset(long now) {
            float dt = Math.max(0f, (now - lastMs) / 1000f);
            lastMs = now;

            if (now >= nextChangeMs) {
                target = (RNG.nextFloat() * 2 - 1) * MAX_OFFSET;
                nextChangeMs = now + MIN_DELAY_MS + RNG.nextInt(MAX_DELAY_MS - MIN_DELAY_MS);
            }
            offset += (target - offset) * (1 - (float) Math.exp(-dt * SMOOTHNESS));
            return offset;
        }
    }
}
