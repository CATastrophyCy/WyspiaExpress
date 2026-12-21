package org.cat.express.wyspiaexpress.items;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.WyspiaExpress;
import org.cat.express.wyspiaexpress.WyspiaExpressItems;
import org.cat.express.wyspiaexpress.packets.ReadyTeleportC2SPacket;
import org.jetbrains.annotations.NotNull;

public class TpReadyItem extends Item{
    public TpReadyItem(@NotNull Settings settings) {
        super(settings);
    }
    @Override
    public Text getName(ItemStack stack) {
        return super.getName(stack).copy().setStyle(Style.EMPTY.withColor(TextColor.fromRgb(stack.isOf(WyspiaExpressItems.TP_OP) ? 0xDBA463 : 0x20BB20)));
    }
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        boolean operator = stack.isOf(WyspiaExpressItems.TP_OP);
        if (operator ? !canUseOperator(user) : !canUse(world)) return TypedActionResult.fail(stack);
        if (user instanceof ServerPlayerEntity player) {
            ServerPlayNetworking.send(player, new ReadyTeleportC2SPacket.Open(operator));
        }
        return TypedActionResult.consume(stack);
    }

    public static boolean canUseOperator(PlayerEntity player) {
        return player.isCreative() && player.hasPermissionLevel(1)
                && !WyspiaExpress.SERVER_CONFIG.opTeleportLocations().isEmpty();
    }

    public static boolean canUse(World world) {
        return switch (GameWorldComponent.KEY.get(world).getGameStatus()) {
            case ACTIVE, STARTING, STOPPING -> false;
            default -> true;
        };
    }

    public static boolean isReadyAreaName(String name) {
        return "Ready Area".equalsIgnoreCase(name.strip());
    }
}




