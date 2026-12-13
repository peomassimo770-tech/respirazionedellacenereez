package it.cenere;

import net.fabricmc.api.ModInitializer;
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

import java.util.*;

public class CenereMod implements ModInitializer {
    public static final SimpleParticleType EMBER = FabricParticleTypes.simple(true);
    public static final SimpleParticleType ASH = FabricParticleTypes.simple(true);
    public static Item KATANA;
    public static final Map<UUID, Integer> SELECTED = new HashMap<>();

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("cenere", path); }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("ember"), EMBER);
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("ash_flake"), ASH);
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
