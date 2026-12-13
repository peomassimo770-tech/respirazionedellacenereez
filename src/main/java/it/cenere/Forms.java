package it.cenere;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.IntConsumer;

final class Forms {
    static final String[] NAMES = {"Velo di Fuliggine", "Brace Dormiente", "Pioggia Grigia", "Vento del Cratere",
            "Cupola di Cenere", "Scia di Cenere", "Miraggio di Cenere", "Eruzione Silente",
            "Tempesta di Cenere", "Nube di Cenere"};
    static final int[] COOLDOWNS = {60, 100, 80, 100, 240, 400, 200, 100, 500, 600};
    private static final Set<UUID> GUARD = new HashSet<>();

    static void cast(ServerPlayer p, int form) {
        switch (form) {
            case 0 -> velo(p);
            case 1 -> brace(p);
            case 2 -> pioggia(p);
            case 3 -> vento(p);
            case 4 -> cupola(p);
            case 5 -> scia(p);
            case 6 -> miraggio(p);
            case 7 -> eruzione(p);
            case 8 -> tempesta(p);
            default -> nube(p);
        }
    }

    // ---- utilità ----
    private static Vec3 chest(LivingEntity e) { return e.position().add(0, e.getBbHeight() * 0.65, 0); }

    private static List<LivingEntity> around(ServerPlayer p, Vec3 c, double r) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(c, c).inflate(r),
                e -> e != p && e.isAlive() && !(e instanceof ArmorStand) && !e.isAlliedTo(p));
    }

    private static LivingEntity aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        return around(p, p.position(), range).stream()
                .filter(e -> chest(e).subtract(eye).normalize().dot(look) > 0.8 && p.hasLineOfSight(e))
                .min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }

    private static void hit(ServerPlayer p, LivingEntity t, float damage) {
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), damage);
        t.igniteForSeconds(3);
        Fx.put(p.serverLevel(), CenereMod.EMBER, chest(t), 10, 0.2, 0.2);
    }

    private static void effect(LivingEntity e, Holder<MobEffect> type, int ticks, int level) {
        e.addEffect(new MobEffectInstance(type, ticks, level, false, false));
    }

    /** Ripete un'azione finché il giocatore è vivo. */
    private static void repeat(ServerPlayer p, int times, int gap, IntConsumer action) {
        for (int i = 0; i < times; i++) {
            int step = i;
            Tasks.later(1 + i * gap, () -> { if (p.isAlive() && !p.hasDisconnected()) action.accept(step); });
        }
    }

    private static boolean tp(ServerPlayer p, Vec3 to) {
        if (!p.serverLevel().noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) return false;
        p.teleportTo(to.x, to.y, to.z);
        return true;
    }

    private static void push(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hurtMarked = true;
    }

    // ---- le dieci forme ----
    private static void velo(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        LivingEntity t = aim(p, 14);
        Vec3 from = chest(p);
        effect(p, MobEffects.INVISIBILITY, 20, 0);
        Fx.burst(l, from);
        if (t == null) { push(p, p.getLookAngle().scale(1.8)); return; }
        Vec3 behind = t.position().subtract(Vec3.directionFromRotation(0, t.getYRot()).scale(1.4));
        if (!tp(p, behind)) tp(p, t.position().add(0, t.getBbHeight(), 0));
        p.lookAt(EntityAnchorArgument.Anchor.EYES, chest(t));
        Fx.line(l, from, chest(p));
        repeat(p, 1, 1, i -> Tasks.later(4, () -> {
            p.swing(InteractionHand.MAIN_HAND, true);
            Fx.arc(l, chest(t), p.getLookAngle(), 1.6, 0.75, 3.2);
            hit(p, t, 16);
        }));
    }

    private static void brace(ServerPlayer p) {
        GUARD.add(p.getUUID());
        effect(p, MobEffects.MOVEMENT_SLOWDOWN, 40, 6);
        repeat(p, 20, 2, i -> {
            if (GUARD.contains(p.getUUID())) {
                Fx.ring(p.serverLevel(), p.position().add(0, 0.1 + (i % 5) * 0.15, 0), 1.1, CenereMod.EMBER);
            }
        });
        Tasks.later(42, () -> GUARD.remove(p.getUUID()));
    }

    /** true = danno annullato e contrattacco. */
    static boolean tryCounter(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer p) || !(source.getEntity() instanceof LivingEntity attacker)
                || attacker == p || !GUARD.remove(p.getUUID())) return false;
        Tasks.later(1, () -> {
            ServerLevel l = p.serverLevel();
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            p.swing(InteractionHand.MAIN_HAND, true);
            Fx.sound(l, chest(p), SoundEvents.ANVIL_LAND, 0.6f, 1.8f);
            Fx.burst(l, chest(attacker));
            Fx.arc(l, chest(p), attacker.position().subtract(p.position()), 2.2, 0.2, 4.0);
            if (p.distanceToSqr(attacker) < 36) {
                hit(p, attacker, 18);
                attacker.knockback(1.5, p.getX() - attacker.getX(), p.getZ() - attacker.getZ());
            }
        });
        return true;
    }

    private static void pioggia(ServerPlayer p) {
        repeat(p, 10, 2, i -> {
            ServerLevel l = p.serverLevel();
            Vec3 c = chest(p).add(p.getLookAngle().scale(1.2));
            p.swing(InteractionHand.MAIN_HAND, true);
            Fx.arc(l, c, p.getLookAngle(), 1.5 + (i % 3) * 0.25, i % 2 == 0 ? 0.8 : -0.8, 2.6);
            Fx.put(l, CenereMod.ASH, c, 15, 0.8, 0.02);
            for (LivingEntity t : around(p, c.add(p.getLookAngle()), 2.2)) {
                hit(p, t, 3);
                effect(t, MobEffects.WEAKNESS, 80, 1);
                t.stopUsingItem();
            }
        });
    }

    private static void vento(ServerPlayer p) {
        Vec3 dir = p.getLookAngle().multiply(1, 0.2, 1).normalize();
        Set<LivingEntity> done = new HashSet<>();
        Fx.sound(p.serverLevel(), chest(p), SoundEvents.FIRECHARGE_USE, 1.4f, 0.6f);
        repeat(p, 12, 1, i -> {
            push(p, dir.scale(1.3));
            p.fallDistance = 0;
            Fx.vortex(p.serverLevel(), p.position(), 0.8, 2.0, i * 1.1);
            for (LivingEntity t : around(p, chest(p), 2.3)) {
                if (done.add(t)) {
                    hit(p, t, 13);
                    t.setDeltaMovement(t.getDeltaMovement().add(0, 0.6, 0));
                    t.hurtMarked = true;
                }
            }
        });
    }

    private static void cupola(ServerPlayer p) {
        LivingEntity t = aim(p, 20);
        if (t == null) { p.getCooldowns().removeCooldown(CenereMod.KATANA); return; }
        Vec3 alto = t.position().add(0, 5, 0);
        Vec3 partenza = p.position();
        effect(p, MobEffects.DAMAGE_RESISTANCE, 190, 2);
        Fx.sound(p.serverLevel(), chest(t), SoundEvents.FIRECHARGE_USE, 1.2f, 0.5f);
        p.swing(InteractionHand.MAIN_HAND, true);
        double[] angolo = {0};
        repeat(p, 170, 1, i -> {
            p.fallDistance = 0;
            if (!t.isAlive()) return;
            ServerLevel l = p.serverLevel();
            Vec3 c = t.position().add(0, t.getBbHeight() / 2, 0);
            // 1) le scie partono da te e raggiungono il bersaglio
            if (i < 15) {
                for (int k = 0; k < 3; k++) {
                    double q = i / 15.0, a = q * 6 + k * 2.1;
                    Vec3 at = chest(p).lerp(c, q).add(Math.cos(a) * (1 - q), Math.sin(a) * (1 - q), Math.sin(a) * (1 - q));
                    Fx.line(l, chest(p).lerp(c, Math.max(0, q - 0.15)), at);
                }
                return;
            }
            // 2) lo portano in alto e lo tengono fermo
            t.setDeltaMovement(alto.subtract(t.position()).scale(0.25));
            t.hurtMarked = true;
            t.fallDistance = 0;
            Fx.vortex(l, t.position().subtract(0, 1, 0), 0.7, 2.5, i * 0.8);
            Fx.line(l, new Vec3(c.x, alto.y - 5, c.z), c);
            // 3) la cupola si chiude dal basso verso l'alto
            if (i >= 30) {
                double fin = Math.min(1, (i - 30) / 30.0);
                for (int k = 0; k < 90; k++) {
                    double y = -1 + 2 * fin * p.getRandom().nextDouble();
                    double a = p.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(1 - y * y);
                    Vec3 at = c.add(new Vec3(Math.cos(a) * r, y, Math.sin(a) * r).scale(2.4));
                    Fx.put(l, CenereMod.ASH, at, 1, 0.05, 0);
                    if (k % 6 == 0) Fx.put(l, ParticleTypes.LARGE_SMOKE, at, 1, 0.05, 0);
                    if (k % 9 == 0) Fx.put(l, CenereMod.EMBER, at, 1, 0.02, 0);
                }
            }
            // 4) corri fino a poca distanza, le ceneri ti sollevano, poi giri e colpisci
            Vec3 verso = new Vec3(partenza.x - c.x, 0, partenza.z - c.z);
            verso = verso.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : verso.normalize();
            if (i >= 60 && i < 90) {
                Vec3 meta = new Vec3(c.x + verso.x * 4.5, p.getY(), c.z + verso.z * 4.5);
                Vec3 manca = meta.subtract(p.position());
                if (manca.horizontalDistance() > 0.4 && verso.dot(manca) < 0) {
                    Vec3 passo = manca.normalize().scale(Math.min(0.75, manca.length() / (90 - i) * 1.6));
                    boolean ostacolo = !l.noCollision(p, p.getBoundingBox().move(passo.x, 0.05, passo.z));
                    p.setSprinting(true);
                    p.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(c.x, p.getEyeY(), c.z));
                    push(p, new Vec3(passo.x, ostacolo ? 0.45 : p.onGround() ? -0.08 : -0.3, passo.z));
                    Fx.put(l, CenereMod.ASH, p.position().add(0, 0.1, 0), 10, 0.3, 0.02);
                    if (i % 3 == 0) Fx.sound(l, p.position(), SoundEvents.SAND_STEP, 1f, 0.8f);
                }
            } else if (i >= 90 && i < 108) {
                p.setSprinting(false);
                Vec3 meta = c.add(verso.x * 3.3, -1, verso.z * 3.3);
                p.lookAt(EntityAnchorArgument.Anchor.EYES, c);
                push(p, meta.subtract(p.position()).scale(0.22));
                double altezza = Math.max(0.2, p.getY() - partenza.y);
                Fx.vortex(l, new Vec3(p.getX(), p.getY() - altezza, p.getZ()), 0.3, altezza, i * 0.9);
                Fx.put(l, CenereMod.ASH, p.position(), 25, 0.3, 0.02);
                Fx.put(l, CenereMod.EMBER, p.position(), 4, 0.2, 0.02);
            } else if (i >= 108) {
                int j = i - 108;
                double a = Math.atan2(verso.z, verso.x) + j * 0.17;
                // l'angolo di partenza resta quello da cui sei salito
                if (j == 0) angolo[0] = a;
                a = angolo[0] + j * 0.17;
                Vec3 pos = c.add(Math.cos(a) * 3.3, -1 + Math.sin(j * 0.34) * 0.8, Math.sin(a) * 3.3);
                p.lookAt(EntityAnchorArgument.Anchor.EYES, c);
                push(p, pos.subtract(p.position()).scale(0.6));
                Fx.put(l, CenereMod.ASH, p.position(), 8, 0.25, 0.01);
                if (j % 6 == 0 && j <= 54) {
                    boolean ultimo = j == 54;
                    p.swing(InteractionHand.MAIN_HAND, true);
                    Fx.arc(l, c, c.subtract(pos), 2.2, (j / 6 % 2 == 0 ? 0.8 : -0.8), ultimo ? 4.5 : 3.0);
                    Fx.line(l, pos.add(0, 1, 0), c);
                    Fx.put(l, CenereMod.EMBER, c, 20, 0.4, 0.25);
                    hit(p, t, ultimo ? 8 : 3);
                    if (ultimo) {
                        Fx.burst(l, c);
                        Fx.sound(l, c, SoundEvents.ANVIL_LAND, 0.8f, 1.5f);
                    }
                }
            }
        });
        // alla fine torni dove eri partito
        Tasks.later(172, () -> {
            if (!p.isAlive() || p.hasDisconnected()) return;
            p.fallDistance = 0;
            p.teleportTo(partenza.x, partenza.y, partenza.z);
        });
    }

    private static void scia(ServerPlayer p) {
        effect(p, MobEffects.MOVEMENT_SPEED, 200, 3);
        Fx.sound(p.serverLevel(), chest(p), SoundEvents.BLAZE_SHOOT, 1f, 0.5f);
        Fx.burst(p.serverLevel(), chest(p));
        // 10 secondi di polvere che esce dal corpo e resta dietro
        repeat(p, 200, 1, i -> {
            ServerLevel l = p.serverLevel();
            Vec3 dietro = chest(p).subtract(Vec3.directionFromRotation(0, p.getYRot()).scale(0.5));
            Fx.put(l, CenereMod.ASH, dietro, 8, 0.3, 0.01);
            Fx.put(l, CenereMod.ASH, p.position().add(0, 0.3, 0), 4, 0.2, 0.01);
            if (i % 2 == 0) Fx.put(l, ParticleTypes.SMOKE, dietro, 6, 0.25, 0.01);
            if (i % 4 == 0) Fx.put(l, CenereMod.EMBER, dietro, 2, 0.2, 0.02);
        });
    }

    private static void muovi(ServerPlayer p, Vec3 pos, Vec3 guarda) {
        ServerLevel l = p.serverLevel();
        if (!l.noCollision(p, p.getBoundingBox().move(pos.subtract(p.position())))) return;
        float yaw = (float) Math.toDegrees(Math.atan2(guarda.z - pos.z, guarda.x - pos.x)) - 90f;
        p.teleportTo(l, pos.x, pos.y, pos.z, yaw, 10f);
    }

    private static void miraggio(ServerPlayer p) {
        LivingEntity t = aim(p, 14);
        if (t == null) { p.getCooldowns().removeCooldown(CenereMod.KATANA); return; }
        double inizio = Math.atan2(p.getZ() - t.getZ(), p.getX() - t.getX());
        effect(p, MobEffects.DAMAGE_RESISTANCE, 80, 3);
        effect(t, MobEffects.MOVEMENT_SLOWDOWN, 64, 6);
        effect(t, MobEffects.CONFUSION, 120, 0);
        repeat(p, 61, 1, i -> {
            if (!t.isAlive()) return;
            ServerLevel l = p.serverLevel();
            Vec3 c = t.position();
            double a = inizio + i * 0.26;
            for (int k = 0; k < 3; k++) {
                double q = a + k * Math.PI * 2 / 3;
                Vec3 pos = c.add(Math.cos(q) * 3, 0, Math.sin(q) * 3);
                if (k == 0) muovi(p, pos, c);
                else Fx.clone(l, pos, c.subtract(pos), i);
                Fx.put(l, CenereMod.ASH, pos.add(0, 0.2, 0), 3, 0.2, 0.01);
            }
            if (i % 15 == 0) Fx.sound(l, c, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.5f);
            if (i == 60) {
                p.swing(InteractionHand.MAIN_HAND, true);
                Fx.arc(l, chest(t), t.position().subtract(p.position()), 2.2, Math.PI / 2, 3.6);
                Fx.burst(l, chest(t));
                hit(p, t, 14);
                t.setDeltaMovement(0, 0.75, 0);
                t.hurtMarked = true;
            }
        });
    }

    private static void eruzione(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        // un istante di quiete, poi l'estrazione
        Fx.put(l, CenereMod.EMBER, p.position().add(0, 0.8, 0), 6, 0.2, 0.01);
        Tasks.later(8, () -> {
            if (!p.isAlive()) return;
            Vec3 f = p.getLookAngle().multiply(1, 0, 1).normalize();
            push(p, f.scale(1.1));
            p.swing(InteractionHand.MAIN_HAND, true);
            Vec3 c = chest(p).add(f);
            Fx.arc(l, c, f.add(0, 0.3, 0), 2.6, Math.PI / 2, 3.8);
            Fx.vortex(l, p.position().add(f.scale(2)), 0.5, 4, 0);
            Fx.sound(l, c, SoundEvents.BLAZE_SHOOT, 1.2f, 0.7f);
            for (LivingEntity t : around(p, c.add(f), 2.8)) {
                hit(p, t, 15);
                t.setDeltaMovement(0, 1.1, 0);
                t.hurtMarked = true;
            }
        });
    }

    private static void tempesta(ServerPlayer p) {
        effect(p, MobEffects.DAMAGE_RESISTANCE, 80, 2);
        effect(p, MobEffects.FIRE_RESISTANCE, 100, 0);
        effect(p, MobEffects.MOVEMENT_SPEED, 80, 2);
        Fx.sound(p.serverLevel(), chest(p), SoundEvents.WITHER_SHOOT, 1f, 0.5f);
        repeat(p, 30, 2, i -> {
            ServerLevel l = p.serverLevel();
            double a = i * 2.1;
            Fx.vortex(l, p.position(), 2.5, 3.5, i * 0.7);
            Fx.arc(l, chest(p), new Vec3(Math.cos(a), Math.sin(i) * 0.3, Math.sin(a)), 3 + (i % 3), Math.sin(i * 1.7), 3.6);
            Fx.ring(l, p.position().add(0, 0.15, 0), 1 + (i % 10) * 0.7, CenereMod.EMBER);
            if (i % 4 == 0) {
                p.swing(InteractionHand.MAIN_HAND, true);
                for (LivingEntity t : around(p, p.position(), 7)) hit(p, t, 5);
            }
            if (i == 29) {
                Fx.burst(l, chest(p));
                Fx.sound(l, chest(p), SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.6f);
                for (LivingEntity t : around(p, p.position(), 8)) {
                    hit(p, t, 12);
                    t.knockback(2, p.getX() - t.getX(), p.getZ() - t.getZ());
                }
            }
        });
    }

    private static void nube(ServerPlayer p) {
        double raggio = 12;
        Fx.sound(p.serverLevel(), chest(p), SoundEvents.FIRECHARGE_USE, 1.5f, 0.4f);
        // 12 secondi: la nube ti segue
        repeat(p, 120, 2, i -> {
            ServerLevel l = p.serverLevel();
            double r = Math.min(raggio, 2 + i);
            for (int k = 0; k < 110; k++) {
                double a = p.getRandom().nextDouble() * Math.PI * 2;
                double d = Math.sqrt(p.getRandom().nextDouble()) * r;
                Vec3 at = p.position().add(Math.cos(a) * d, 0.2 + p.getRandom().nextDouble() * 3, Math.sin(a) * d);
                Fx.put(l, CenereMod.ASH, at, 3, 0.4, 0.01);
                if (k % 2 == 0) Fx.put(l, ParticleTypes.LARGE_SMOKE, at, 1, 0.5, 0.01);
                if (k % 9 == 0) Fx.put(l, CenereMod.EMBER, at, 1, 0.3, 0.02);
            }
            Fx.ring(l, p.position().add(0, 0.2, 0), r, CenereMod.EMBER);
            if (i % 10 == 0) {
                for (LivingEntity t : around(p, p.position(), r)) {
                    if (t.distanceToSqr(p) > r * r) continue;
                    t.hurt(p.damageSources().inFire(), 4);
                    t.igniteForSeconds(4);
                    effect(t, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                }
            }
        });
    }
}
