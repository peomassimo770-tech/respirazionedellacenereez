package it.cenere;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import org.lwjgl.glfw.GLFW;

public class CenereClient implements ClientModInitializer {
    static int form;

    @Override
    public void onInitializeClient() {
        KeyMapping prev = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.cenere.prev", GLFW.GLFW_KEY_G, "category.cenere"));
        KeyMapping next = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.cenere.next", GLFW.GLFW_KEY_R, "category.cenere"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (prev.consumeClick()) select(form - 1);
            while (next.consumeClick()) select(form + 1);
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> select(form));
        ParticleFactoryRegistry.getInstance().register(CenereMod.SLASH, s ->
                (type, level, x, y, z, vx, vy, vz) -> new SlashParticle(level, x, y, z, vx, vy, vz, s));
        ClientPlayNetworking.registerGlobalReceiver(AnimPayload.TYPE, (payload, ctx) -> {
            if (ctx.client().level != null
                    && ctx.client().level.getEntity(payload.entity()) instanceof net.minecraft.world.entity.LivingEntity e) {
                Anim.start(e, payload.combo());
            }
        });
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            if (clicks > 0 && player.getMainHandItem().is(CenereMod.KATANA)) ClientPlayNetworking.send(new SlashPayload());
            return false;
        });
        ParticleFactoryRegistry.getInstance().register(CenereMod.EMBER, s -> factory(s, true));
        ParticleFactoryRegistry.getInstance().register(CenereMod.ASH, s -> factory(s, false));
        HudRenderCallback.EVENT.register((g, delta) -> CenereHud.render(g));
    }

    private static void select(int value) {
        form = Math.floorMod(value, Forms.NAMES.length);
        ClientPlayNetworking.send(new FormPayload(form));
    }

    private static ParticleProvider<SimpleParticleType> factory(SpriteSet sprites, boolean ember) {
        return (type, level, x, y, z, vx, vy, vz) -> new Flake(level, x, y, z, vx, vy, vz, sprites, ember);
    }

    static class Flake extends TextureSheetParticle {
        private final boolean ember;
        Flake(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean ember) {
            super(level, x, y, z);
            this.ember = ember;
            xd = vx; yd = vy; zd = vz;
            friction = 0.9f;
            gravity = ember ? -0.04f : 0.02f;
            lifetime = 18 + random.nextInt(20);
            quadSize = ember ? 0.09f : 0.13f;
            pickSprite(sprites);
        }
        @Override public void tick() {
            super.tick();
            alpha = 1f - (float) age / lifetime;
            oRoll = roll;
            roll += 0.15f;
        }
        @Override protected int getLightColor(float tick) { return ember ? 0xF000F0 : super.getLightColor(tick); }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }
}
