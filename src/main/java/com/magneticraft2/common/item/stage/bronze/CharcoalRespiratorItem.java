package com.magneticraft2.common.item.stage.bronze;

import com.magneticraft2.common.registry.registers.ItemRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A real head-slot respirator. Filter life is not vanilla combat durability. */
public final class CharcoalRespiratorItem extends ArmorItem {
    private static final String CHARGE = "FilterSeconds";
    public static final int CAPACITY = 180;
    private static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(ArmorItem.Type type) { return 0; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return 0; }
        @Override public int getEnchantmentValue() { return 0; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
        @Override public String getName() { return "magneticraft2:charcoal_respirator"; }
        @Override public float getToughness() { return 0f; }
        @Override public float getKnockbackResistance() { return 0f; }
    };

    public CharcoalRespiratorItem() {
        super(MATERIAL, Type.HELMET, new Properties().stacksTo(1));
    }

    public static int charge(ItemStack mask) {
        return mask.hasTag() && mask.getTag().contains(CHARGE)
                ? Mth.clamp(mask.getTag().getInt(CHARGE), 0, CAPACITY) : CAPACITY;
    }

    /** Consumes one exposed second of a real installed filter; called server-side only. */
    public static boolean consumeFilter(ServerPlayer player, ItemStack mask) {
        int left = charge(mask);
        if (left <= 0) return false;
        int next = left - 1;
        mask.getOrCreateTag().putInt(CHARGE, next);
        player.getInventory().setChanged();
        if (next == 30 || next == 0)
            player.displayClientMessage(Component.translatable(
                    "message.magneticraft2.pollution.filter_warning", next), false);
        return true;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack mask = player.getItemInHand(hand);
        ItemStack replacement = player.getOffhandItem();
        if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()
                && replacement.is(ItemRegistry.ITEM_CHARCOAL_FILTER.get())) {
            if (!level.isClientSide) {
                if (charge(mask) < CAPACITY) {
                    if (!player.getAbilities().instabuild) replacement.shrink(1);
                    mask.getOrCreateTag().putInt(CHARGE, CAPACITY);
                    player.getInventory().setChanged();
                    player.displayClientMessage(Component.translatable(
                            "message.magneticraft2.pollution.filter_replaced"), true);
                } else {
                    player.displayClientMessage(Component.translatable(
                            "message.magneticraft2.pollution.filter_full"), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(mask, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override public boolean isBarVisible(ItemStack stack) { return charge(stack) < CAPACITY; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * charge(stack) / CAPACITY); }
    @Override public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(Math.max(0f, (float) charge(stack) / CAPACITY) / 3f, 1f, 1f);
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level,
                                          List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.magneticraft2.pollution.respirator_charge",
                charge(stack), CAPACITY));
        tooltip.add(Component.translatable("tooltip.magneticraft2.pollution.respirator_protection"));
        tooltip.add(Component.translatable("tooltip.magneticraft2.pollution.respirator_replace"));
    }
}
