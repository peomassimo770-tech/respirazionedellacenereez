package it.cenere;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class CenereMod implements ModInitializer {
    public static final SimpleParticleType EMBER = FabricParticleTypes.simple(true);
    public static final SimpleParticleType ASH = FabricParticleTypes.simple(true);
    public static final SimpleParticleType SLASH = FabricParticleTypes.simple(true);
    private static final Map<UUID, Long> LAST_SLASH = new HashMap<>();
    private static final Map<UUID, Integer> COMBO = new HashMap<>();
    public static Item KATANA;
    public static final Map<UUID, Integer> SELECTED = new HashMap<>();

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("cenere", path); }

    /** M1: fendente di cenere, con tre inclinazioni in combo. */
    private static void slash(ServerPlayer p) {
        if (!p.getMainHandItem().is(KATANA)) return;
        long now = p.level().getGameTime(), last = LAST_SLASH.getOrDefault(p.getUUID(), -100L);
        if (now - last < 6) return;
        int combo = now - last > 20 ? 0 : (COMBO.getOrDefault(p.getUUID(), 0) + 1) % 3;
        LAST_SLASH.put(p.getUUID(), now);
        COMBO.put(p.getUUID(), combo);
        ServerLevel l = p.serverLevel();
        AnimPayload anim = new AnimPayload(p.getId(), combo);
        ServerPlayNetworking.send(p, anim);
        for (ServerPlayer other : PlayerLookup.tracking(p)) {
            if (other != p) ServerPlayNetworking.send(other, anim);
        }
        Vec3 look = p.getLookAngle();
        Vec3 c = p.getEyePosition().add(0, -0.35, 0);
        // la lunghezza del vettore (1, 2 o 3) dice al client quale taglio disegnare
        Vec3 code = look.scale(combo + 1);
        l.sendParticles(SLASH, c.x, c.y, c.z, 0, code.x, code.y, code.z, 1.0);
        Vec3 front = c.add(look.scale(2));
        l.sendParticles(ASH, front.x, front.y, front.z, 18, 0.7, 0.3, 0.7, 0.02);
        l.sendParticles(EMBER, front.x, front.y, front.z, 6, 0.6, 0.25, 0.6, 0.12);
        l.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, 0.8f + combo * 0.15f);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("ember"), EMBER);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("ash_flake"), ASH);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("slash"), SLASH);
        PayloadTypeRegistry.playC2S().register(SlashPayload.TYPE, SlashPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SlashPayload.TYPE, (payload, ctx) -> slash(ctx.player()));
        PayloadTypeRegistry.playS2C().register(AnimPayload.TYPE, AnimPayload.CODEC);
        KATANA = Registry.register(BuiltInRegistries.ITEM, id("katana"), new KatanaItem(new Item.Properties()
                .fireResistant().rarity(Rarity.EPIC)
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.0F))));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(e -> e.accept(KATANA));

        PayloadTypeRegistry.playC2S().register(FormPayload.TYPE, FormPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FormPayload.TYPE, (payload, ctx) ->
                SELECTED.put(ctx.player().getUUID(), Math.floorMod(payload.form(), Forms.NAMES.length)));

        ServerTickEvents.END_SERVER_TICK.register(server -> Tasks.tick());
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !Forms.tryCounter(entity, source));
    }
}
