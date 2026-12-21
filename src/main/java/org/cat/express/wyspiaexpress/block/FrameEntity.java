package org.cat.express.wyspiaexpress.block;

import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import dev.doctor4t.wathe.block_entity.SyncingBlockEntity;
import net.minecraft.block.*;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Arrays;

public class FrameEntity extends SyncingBlockEntity {
    private final Material material = new Material();

    public FrameEntity(BlockPos pos, BlockState state) {
        super(FrameBlocks.frameType, pos, state);
    }

    public static BlockPos base(BlockState state, BlockPos pos) {
        return state.getOrEmpty(Properties.DOUBLE_BLOCK_HALF).orElse(DoubleBlockHalf.LOWER) == DoubleBlockHalf.UPPER
                ? pos.down() : pos;
    }

    static ActionResult use(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        BlockState state = world.getBlockState(hit.getBlockPos());
        if (!FrameBlocks.isFrame(state.getBlock())
                || !player.canModifyBlocks() || player.isSpectator()) return ActionResult.PASS;

        ItemStack stack = player.getStackInHand(hand);
        boolean toggle = stack.isOf(FrameBlocks.VENT_TOOL);
        if (toggle && !player.hasPermissionLevel(1)) return ActionResult.FAIL;
        boolean remove = hand == Hand.MAIN_HAND && stack.isEmpty() && player.isSneaking();
        Block block = stack.getItem() instanceof BlockItem item ? item.getBlock() : null;
        boolean cycle = player.isSneaking() && block instanceof FrameBlocks.Ornament;
        if (!toggle && !remove && !cycle && (player.isSneaking() || block == null)) return ActionResult.PASS;
        BlockPos pos = base(state, hit.getBlockPos());
        var entity = world.getBlockEntity(pos);
        Material material;
        if (entity instanceof FrameEntity frame) material = frame.material;
        else if (entity instanceof TrainDoor door) material = door.material;
        else return ActionResult.PASS;

        FrameParts data = material.data;
        Direction side = FrameParts.side(hit);
        var part = FrameParts.depth(hit, side) > 1.001 ? data.parts().get(side) : null;
        if (toggle) {
            if (world.isClient) return ActionResult.SUCCESS;
            boolean vent = !FrameBlocks.isVent(part == null ? state : part.block());
            if (part != null) {
                material.data = data.withPart(side, new FrameParts.Part(part.block().with(FrameBlocks.VENT, vent), part.material()));
                ((SyncingBlockEntity) entity).sync();
            } else {
                world.setBlockState(pos, world.getBlockState(pos).with(FrameBlocks.VENT, vent));
                if (state.contains(Properties.DOUBLE_BLOCK_HALF) && !(state.getBlock() instanceof FrameEntrance)) {
                    var top = world.getBlockState(pos.up());
                    if (top.isOf(state.getBlock())) world.setBlockState(pos.up(), top.with(FrameBlocks.VENT, vent));
                }
            }
            player.sendMessage(Text.translatable(vent ? "message.wyspiaexpress.vent_enabled" : "message.wyspiaexpress.vent_disabled"), true);
            return ActionResult.SUCCESS;
        }
        if (state.getBlock() instanceof FrameBlocks.Ornament && (cycle || remove && data.material().isAir())) {
            if (!world.isClient) world.setBlockState(pos, state.cycle(OrnamentBlock.SHAPE));
            return ActionResult.SUCCESS;
        }
        if (cycle) {
            if (part == null || !(part.block().getBlock() instanceof OrnamentBlock)) return ActionResult.PASS;
            if (!world.isClient) {
                material.data = data.withPart(side, new FrameParts.Part(part.block().cycle(OrnamentBlock.SHAPE), part.material()));
                ((SyncingBlockEntity) entity).sync();
            }
            return ActionResult.SUCCESS;
        }
        FrameParts next;
        BlockState refund = FrameParts.EMPTY;
        if (state.getBlock() instanceof FrameEntrance && block instanceof FrameBlocks.Panel) {
            if (FrameItem.isVent(stack) != FrameBlocks.isVent(state)) return ActionResult.FAIL;
            var ctx = new ItemPlacementContext(player, hand, stack, hit);
            Direction panel = Arrays.stream(ctx.getPlacementDirections())
                    .filter(dir -> dir != state.get(FrameEntrance.ENTRANCE) && !FrameEntrance.hasPanel(state, dir, data.panels()))
                    .findFirst().orElse(null);
            if (panel == null) return ActionResult.FAIL;
            next = new FrameParts(data.material(), data.panels() | (1 << panel.getId()), data.parts());
        } else if (FrameParts.supports(state) && block instanceof FrameBlocks.Frame
                && (block instanceof LadderBlock || block instanceof OrnamentBlock)) {
            next = data.attach(state, hit, block.getDefaultState().with(FrameBlocks.VENT, FrameItem.isVent(stack)));
            if (next == data) return ActionResult.FAIL;
        } else {
            BlockState current = part == null ? data.material() : part.material();
            BlockState texture = FrameParts.EMPTY;
            if (!remove) {
                texture = block.getDefaultState();
                if (texture.hasBlockEntity() || !texture.isOpaqueFullCube(world, pos)) return ActionResult.PASS;
                if (texture.contains(Properties.AXIS)) texture = texture.with(Properties.AXIS, hit.getSide().getAxis());
            }
            if (remove && current.isAir() && part != null) {
                next = data.withPart(side, null);
                refund = part.block();
            } else {
                if (current == texture) return ActionResult.PASS;
                next = part == null ? new FrameParts(texture, data.panels(), data.parts())
                        : data.withPart(side, new FrameParts.Part(part.block(), texture));
                refund = current;
            }
        }
        if (!world.isClient) {
            var sound = (remove ? refund : block.getDefaultState()).getSoundGroup();
            world.playSound(null, pos, remove ? sound.getBreakSound() : sound.getPlaceSound(), SoundCategory.BLOCKS, 1, 1);
            if (!player.isCreative()) {
                if (!remove) stack.decrement(1);
                if (!refund.isAir()) player.getInventory().offerOrDrop(FrameBlocks.isVent(refund)
                        ? FrameItem.ventStack(refund.getBlock()) : new ItemStack(refund.getBlock()));
            }
            material.data = next;
            ((SyncingBlockEntity) entity).sync();
        }
        return ActionResult.SUCCESS;
    }

    static class Material {
        FrameParts data = FrameParts.BLANK;

        void read(NbtCompound tag, SyncingBlockEntity entity) {
            FrameParts next = FrameParts.read(tag);
            if (data.equals(next)) return;
            data = next;
            World world = entity.getWorld();
            if (world != null && world.isClient) {
                var pos = entity.getPos();
                world.updateListeners(pos, Blocks.AIR.getDefaultState(), entity.getCachedState(), Block.NOTIFY_LISTENERS);
                if (entity.getCachedState().contains(Properties.DOUBLE_BLOCK_HALF)
                        && !(entity.getCachedState().getBlock() instanceof FrameEntrance)) {
                    world.updateListeners(pos.up(), Blocks.AIR.getDefaultState(), world.getBlockState(pos.up()), Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    @Override public Object getRenderData() { return material.data; }

    @Override
    protected void writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(tag, lookup);
        material.data.write(tag);
    }

    @Override
    protected void readNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(tag, lookup);
        material.read(tag, this);
    }

    static class TrainDoor extends SmallDoorBlockEntity {
        private final Material material = new Material();

        TrainDoor(BlockPos pos, BlockState state) {
            super(FrameBlocks.doorType, pos, state);
            if (((FrameBlocks.TrainDoor) state.getBlock()).locked) setKeyName("wyspiaexpress:locked");
        }

        @Override
        protected void toggleBlocks() {
            if (getCachedState().getBlock() instanceof FrameEntrance) {
                world.setBlockState(pos, getCachedState().with(Properties.OPEN, open), Block.NOTIFY_ALL);
            } else super.toggleBlocks();
        }

        @Override public Object getRenderData() { return material.data; }

        @Override
        protected void writeNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
            super.writeNbt(tag, lookup);
            material.data.write(tag);
        }

        @Override
        protected void readNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
            super.readNbt(tag, lookup);
            material.read(tag, this);
        }
    }
}
