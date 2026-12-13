package it.cenere;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Animazione dei colpi: caricamento, taglio ondulato, ritorno. */
public final class Anim {
    private static final float DURATA = 10f;
    private static final Map<Integer, int[]> ATTIVE = new HashMap<>();

    // prima persona: x, y, z, rotX, rotY, rotZ (inizio e fine del taglio)
    private static final float[][][] PRIMA = {
            {{-0.45f, 0.35f, 0, 10, 0, 60}, {0.3f, -0.3f, -0.25f, -75, 0, -95}},
            {{0.2f, 0.35f, 0, 10, 0, -55}, {-0.75f, -0.3f, -0.25f, -75, 0, 100}},
            {{-0.3f, 0.45f, 0, 40, 0, 5}, {-0.35f, -0.4f, -0.3f, -100, 0, 0}}};
    // terza persona, braccio destro: xRot, yRot (inizio e fine)
    private static final float[][][] TERZA = {
            {{-2.6f, -0.8f}, {-0.6f, 0.8f}},
            {{-2.6f, 0.8f}, {-0.6f, -0.8f}},
            {{-3.0f, 0f}, {-0.4f, 0f}}};

    static void start(LivingEntity e, int combo) {
        ATTIVE.put(e.getId(), new int[]{e.tickCount, Math.floorMod(combo, 3)});
    }

    /** null se non c'è un colpo in corso, altrimenti {avanzamento 0..1, combo}. */
    private static float[] stato(LivingEntity e, float partial) {
        int[] a = ATTIVE.get(e.getId());
        if (a == null) return null;
        float t = (e.tickCount + partial - a[0]) / DURATA;
        return t < 0 || t >= 1 ? null : new float[]{t, a[1]};
    }

    private static float smooth(float t) { return t * t * (3 - 2 * t); }

    private static float chiave(float t, float riposo, float inizio, float fine) {
        if (t < 0.2f) return Mth.lerp(smooth(t / 0.2f), riposo, inizio);
        if (t < 0.6f) {
            float q = 1 - (t - 0.2f) / 0.4f;
            return Mth.lerp(1 - q * q * q, inizio, fine);
        }
        return Mth.lerp(smooth((t - 0.6f) / 0.4f), fine, riposo);
    }

    /** {x, y, z, rotX, rotY, rotZ} per la prima persona. */
    public static float[] primaPersona(LivingEntity e, float partial) {
        float[] s = stato(e, partial);
        if (s == null) return null;
        float[][] k = PRIMA[(int) s[1]];
        float[] out = new float[6];
        for (int i = 0; i < 6; i++) out[i] = chiave(s[0], 0, k[0][i], k[1][i]);
        float onda = Mth.sin(s[0] * Mth.TWO_PI * 2) * (1 - s[0]);
        out[0] += onda * 0.06f;
        out[4] += onda * 18;
        out[5] += onda * 10;
        return out;
    }

    /** {xRot, yRot, zRot} del braccio destro in terza persona. */
    public static float[] terzaPersona(LivingEntity e, float partial) {
        float[] s = stato(e, partial);
        if (s == null) return null;
        float[][] k = TERZA[(int) s[1]];
        float onda = Mth.sin(s[0] * Mth.TWO_PI * 2) * (1 - s[0]);
        return new float[]{chiave(s[0], -0.3f, k[0][0], k[1][0]), chiave(s[0], 0, k[0][1], k[1][1]), onda * 0.25f};
    }
}
