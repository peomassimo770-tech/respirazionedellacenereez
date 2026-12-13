package it.cenere;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.Vec3;

/** Mezzaluna 3D curva, orientata dove guarda il giocatore e animata in 8 fotogrammi. */
class SlashParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final Vec3 forward, axis, normal;
    private final int combo;

    SlashParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        Vec3 v = new Vec3(vx, vy, vz);
        combo = Math.max(0, Math.min(2, (int) Math.round(v.length()) - 1));
        forward = v.normalize();
        Vec3 side = forward.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(forward).normalize();
        double roll = combo == 0 ? 0.45 : combo == 1 ? Math.PI - 0.45 : 1.45;
        axis = side.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
        normal = forward.cross(axis).normalize();
        xd = yd = zd = 0;
        lifetime = 8;
        setSpriteFromAge(sprites);
    }

    @Override public void tick() {
        xo = x; yo = y; zo = z;
        if (age++ >= lifetime) remove();
        else setSpriteFromAge(sprites);
    }

    @Override public void render(VertexConsumer out, Camera camera, float partial) {
        Vec3 origin = new Vec3(x, y, z).subtract(camera.getPosition());
        // due strati leggermente sfalsati danno spessore al taglio
        layer(out, origin, 0, 1.0, 1.0f);
        layer(out, origin, 0.12, 0.88, 0.55f);
    }

    private void layer(VertexConsumer out, Vec3 origin, double lift, double scale, float opacity) {
        int parts = 24;
        double sweep = combo == 2 ? 2.4 : 2.8;
        for (int i = 0; i < parts; i++) {
            float a = i / (float) parts, b = (i + 1) / (float) parts;
            Vec3 o0 = point(origin, a, 2.9 * scale, sweep, lift), o1 = point(origin, b, 2.9 * scale, sweep, lift);
            Vec3 i0 = point(origin, a, 1.4 * scale, sweep, lift), i1 = point(origin, b, 1.4 * scale, sweep, lift);
            float u0 = lerpU(a), u1 = lerpU(b);
            // fronte e retro
            vertex(out, o0, u0, getV0(), opacity); vertex(out, o1, u1, getV0(), opacity);
            vertex(out, i1, u1, getV1(), opacity); vertex(out, i0, u0, getV1(), opacity);
            vertex(out, i0, u0, getV1(), opacity); vertex(out, i1, u1, getV1(), opacity);
            vertex(out, o1, u1, getV0(), opacity); vertex(out, o0, u0, getV0(), opacity);
        }
    }

    private float lerpU(float t) { return getU0() + (getU1() - getU0()) * t; }

    private Vec3 point(Vec3 origin, float t, double radius, double sweep, double lift) {
        double angle = (t - 0.5) * sweep;
        Vec3 dir = forward.scale(Math.cos(angle)).add(axis.scale(Math.sin(angle)));
        return origin.add(dir.scale(radius)).add(normal.scale(lift + Math.sin(t * Math.PI) * 0.25));
    }

    private void vertex(VertexConsumer out, Vec3 p, float u, float v, float opacity) {
        out.addVertex((float) p.x, (float) p.y, (float) p.z).setUv(u, v)
                .setColor(1f, 1f, 1f, opacity).setLight(0xF000F0);
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
}
