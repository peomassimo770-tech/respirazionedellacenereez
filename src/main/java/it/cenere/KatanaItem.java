package it.cenere;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;

public class KatanaItem extends SwordItem {
    public KatanaItem(Properties props) { super(Tiers.NETHERITE, props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer sp) {
            int form = CenereMod.SELECTED.getOrDefault(sp.getUUID(), 0);
            sp.swing(hand, true);
            player.getCooldowns().addCooldown(this, Forms.COOLDOWNS[form]);
            Forms.cast(sp, form);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.igniteForSeconds(2);
        return super.hurtEnemy(stack, target, attacker);
    }
}
