package it.cenere;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class Fx {
    private static final ParticleOptions FIRE_EDGE =
            new DustColorTransitionOptions(new Vector3f(1f, 0.75f, 0.2f), new Vector3f(0.8f, 0.15f, 0.02f), 1.3f);
    private static final ParticleOptions ASH_BODY =
            new DustColorTransitionOptions(new Vector3f(0.45f, 0.4f, 0.38f), new Vector3f(0.08f, 0.07f, 0.07f), 2.2f);

    static void put(ServerLevel l, ParticleOptions p, Vec3 at, int count, double spread, double speed) {
        l.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    static void sound(ServerLevel l, Vec3 at, SoundEvent s, float volume, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch);
    }

    /** Scia a mezzaluna: bordo incandescente, corpo di cenere. roll inclina il taglio. */
    static void arc(ServerLevel l, Vec3 center, Vec3 look, double radius, double roll, double sweep) {
        Vec3 f = look.normalize();
        Vec3 side = f.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(f).normalize();
        Vec3 axis = side.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
        for (int i = 0; i <= 28; i++) {
            double t = i / 28.0, a = -sweep / 2 + sweep * t, thick = Math.sin(Math.PI * t);
            Vec3 dir = f.scale(Math.cos(a)).add(axis.scale(Math.sin(a)));
            put(l, FIRE_EDGE, center.add(dir.scale(radius)), 2, 0.03, 0);
            put(l, ASH_BODY, center.add(dir.scale(radius - 0.35 * thick)), 1, 0.08, 0);
            if (i % 4 == 0) put(l, CenereMod.EMBER, center.add(dir.scale(radius + 0.1)), 1, 0.1, 0.05);
        }
        sound(l, center, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.7f);
    }

    private static final ParticleOptions OMBRA =
            new DustColorTransitionOptions(new Vector3f(0.3f, 0.27f, 0.26f), new Vector3f(0.12f, 0.1f, 0.1f), 0.8f);

    /** Sagoma di cenere che imita il personaggio, lama compresa. */
    static void clone(ServerLevel l, Vec3 piedi, Vec3 guarda, int passo) {
        Vec3 f = new Vec3(guarda.x, 0, guarda.z).normalize(), lato = new Vec3(-f.z, 0, f.x);
        double falcata = Math.sin(passo * 0.9) * 0.3;
        for (int i = 0; i <= 5; i++) {
            double q = i / 5.0;
            for (int s = -1; s <= 1; s += 2) {
                // gambe, busto e braccia
                put(l, OMBRA, piedi.add(lato.scale(s * 0.13)).add(f.scale(s * falcata * (1 - q))).add(0, q * 0.75, 0), 1, 0.02, 0);
                put(l, OMBRA, piedi.add(lato.scale(s * 0.18)).add(0, 0.75 + q * 0.7, 0), 1, 0.04, 0);
                put(l, OMBRA, piedi.add(lato.scale(s * 0.38)).add(0, 1.4 - q * 0.65, 0), 1, 0.02, 0);
            }
            // lama
            put(l, FIRE_EDGE, piedi.add(lato.scale(0.4)).add(f.scale(q * 1.1)).add(0, 0.75 + q * 0.35, 0), 1, 0, 0);
        }
        put(l, OMBRA, piedi.add(0, 1.7, 0), 14, 0.13, 0);
    }

    static void ring(ServerLevel l, Vec3 center, double radius, ParticleOptions p) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            put(l, p, center.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 1, 0.05, 0.01);
        }
    }

    static void vortex(ServerLevel l, Vec3 base, double radius, double height, double phase) {
        for (int i = 0; i < 36; i++) {
            double h = i / 36.0, a = phase + h * Math.PI * 6, r = radius * (0.4 + h);
            Vec3 at = base.add(Math.cos(a) * r, h * height, Math.sin(a) * r);
            put(l, i % 3 == 0 ? FIRE_EDGE : ASH_BODY, at, 1, 0.05, 0);
            if (i % 6 == 0) put(l, CenereMod.ASH, at, 2, 0.2, 0.03);
        }
    }

    static void burst(ServerLevel l, Vec3 at) {
        put(l, CenereMod.EMBER, at, 25, 0.25, 0.35);
        put(l, CenereMod.ASH, at, 25, 0.5, 0.08);
        put(l, ParticleTypes.LAVA, at, 8, 0.3, 0);
        put(l, ParticleTypes.LARGE_SMOKE, at, 14, 0.4, 0.05);
    }

    static void line(ServerLevel l, Vec3 from, Vec3 to) {
        int steps = (int) (from.distanceTo(to) * 4) + 1;
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            put(l, ASH_BODY, at, 2, 0.2, 0);
            put(l, FIRE_EDGE, at, 1, 0.05, 0);
        }
    }
}
