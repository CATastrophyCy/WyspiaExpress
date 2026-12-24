package org.cat.express.wyspiaexpress.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import static org.cat.express.wyspiaexpress.block.FrameBlocks.VENT;

public class FrameItem extends BlockItem {
    public static final BlockStateComponent VENT_STATE = BlockStateComponent.DEFAULT.with(VENT, true);

    FrameItem(Block block) {
        super(block, new Settings());
    }

    public static ItemStack ventStack(Block block) {
        var stack = new ItemStack(block);
        stack.set(DataComponentTypes.BLOCK_STATE, VENT_STATE);
        return stack;
    }

    /** The item for a frame part or an applied block. */
    static ItemStack of(BlockState state) {
        return FrameBlocks.isVent(state) ? ventStack(state.getBlock()) : new ItemStack(state.getBlock());
    }

    public static boolean isVent(ItemStack stack) {
        return Boolean.TRUE.equals(stack.getOrDefault(DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT).getValue(VENT));
    }

    @Override
    public Text getName(ItemStack stack) {
        var name = super.getName(stack);
        return isVent(stack) ? Text.translatable("item.wyspiaexpress.vent_frame", name) : name;
    }

    @Override
    protected BlockState getPlacementState(ItemPlacementContext context) {
        var existing = context.getWorld().getBlockState(context.getBlockPos());
        boolean vent = isVent(context.getStack());
        boolean merges = existing.isOf(getBlock())
                || existing.getBlock() instanceof FrameBlocks.Corner && getBlock() instanceof FrameBlocks.Corner;
        if (merges && existing.get(VENT) != vent) return null;
        var state = super.getPlacementState(context);
        return state == null ? null : state.with(VENT, vent);
    }
}
