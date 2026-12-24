package org.cat.express.wyspiaexpress.block;

import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import dev.doctor4t.wathe.block_entity.SyncingBlockEntity;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BlockStateComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Arrays;

interface TexturedEntity {
    FrameEntity.Material material();
}

public class FrameEntity extends SyncingBlockEntity implements TexturedEntity {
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
        boolean restyle = player.isSneaking() && block == state.getBlock() && state.contains(FrameStyle.STYLE);
        if (!toggle && !remove && !cycle && !restyle && (player.isSneaking() || block == null)) return ActionResult.PASS;
        BlockPos pos = base(state, hit.getBlockPos());
        var entity = world.getBlockEntity(pos);
        if (!(entity instanceof TexturedEntity textured)) return ActionResult.PASS;
        Material material = textured.material();

        if (restyle) {
            // The right half of what the player looks at goes to the next shape, the left half to the previous one.
            var right = Vec3d.fromPolar(0, player.getYaw() + 90);
            boolean back = hit.getPos().subtract(hit.getBlockPos().toCenterPos()).dotProduct(right) < -1e-3;
            var style = FrameStyle.step(state, back ? -1 : 1);
            if (!world.isClient) {
                setOnBothHalves(world, pos, FrameStyle.STYLE, style);
                player.sendMessage(Text.translatable("message.wyspiaexpress.frame_style",
                        Text.translatable("frame_style.wyspiaexpress." + style.asString()),
                        FrameStyle.of(block).indexOf(style) + 1, FrameStyle.of(block).size()), true);
            }
            return ActionResult.SUCCESS;
        }
        FrameParts data = material.data;
        var mount = data.partAt(state, world, hit);
        var part = data.part(mount);
        if (toggle) {
            if (!world.isClient) toggleVent(player, world, pos, state, entity, material, mount);
            return ActionResult.SUCCESS;
        }
        if (state.getBlock() instanceof FrameBlocks.Ornament && (cycle || remove && data.material().isAir())) {
            if (!world.isClient) {
                var next = OrnamentDesign.next(state);
                world.setBlockState(pos, next);
                showDesign(player, next);
            }
            return ActionResult.SUCCESS;
        }
        if (cycle) {
            if (part == null || !(part.block().getBlock() instanceof OrnamentBlock)) return ActionResult.PASS;
            if (!world.isClient) {
                var next = OrnamentDesign.next(part.block());
                material.data = data.withPart(mount, new FrameParts.Part(next, part.material()));
                ((SyncingBlockEntity) entity).sync();
                showDesign(player, next);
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
            next = data.withPanel(panel);
        } else if (block instanceof FrameBlocks.Frame
                && (block instanceof LadderBlock || block instanceof OrnamentBlock)) {
            var place = mount != null ? mount : data.mount(state, world, hit);
            if (place == null || block instanceof LadderBlock && place.side().getAxis().isVertical()) {
                // Not a surface that holds it, so it becomes a block of its own.
                return FrameParts.isPanel(state) ? ActionResult.FAIL : ActionResult.PASS;
            }
            next = data.attach(place, hit, stack.getOrDefault(DataComponentTypes.BLOCK_STATE, BlockStateComponent.DEFAULT)
                    .applyToState(block.getDefaultState()));
            if (next == data) return ActionResult.FAIL;
        } else if (part == null && state.contains(FrameStyle.STYLE)
                && (remove ? !data.glass().isAir() : FrameParts.isGlass(block))) {
            var glass = remove ? FrameParts.EMPTY : block.getDefaultState();
            if (!remove && (glass == data.glass() || !state.get(FrameStyle.STYLE).holdsGlass())) return ActionResult.PASS;
            next = data.withGlass(glass);
            refund = data.glass();
        } else {
            int piece = part == null && state.getBlock() instanceof FrameBlocks.Corner corner
                    ? corner.pieceAt(state, pos, hit.getPos(), hit.getSide()) : 0;
            BlockState current = part != null ? part.material()
                    : piece != 0 ? data.piece(Integer.numberOfTrailingZeros(piece)) : data.material();
            BlockState texture = FrameParts.EMPTY;
            if (!remove) {
                texture = block.getDefaultState();
                if (texture.hasBlockEntity() || !texture.isOpaqueFullCube(world, pos)) return ActionResult.PASS;
                if (texture.contains(Properties.AXIS)) texture = texture.with(Properties.AXIS, hit.getSide().getAxis());
            }
            if (remove && current.isAir() && part != null) {
                next = data.withPart(mount, null);
                refund = part.block();
            } else {
                // Without this, holding right click textures the frame and then places the block against it.
                if (current == texture) return remove || state.contains(Properties.OPEN) ? ActionResult.PASS : ActionResult.FAIL;
                next = part != null ? data.withPart(mount, new FrameParts.Part(part.block(), texture))
                        : piece != 0 ? data.withPieces(piece, texture, ((FrameBlocks.Corner) state.getBlock()).eighths(state))
                        : data.withMaterial(texture);
                refund = current;
            }
        }
        if (!world.isClient) {
            var sound = (remove ? refund : block.getDefaultState()).getSoundGroup();
            world.playSound(null, pos, remove ? sound.getBreakSound() : sound.getPlaceSound(), SoundCategory.BLOCKS, 1, 1);
            if (!player.isCreative()) {
                if (!remove) stack.decrement(1);
                if (!refund.isAir()) player.getInventory().offerOrDrop(FrameItem.of(refund));
            }
            material.data = next;
            ((SyncingBlockEntity) entity).sync();
        }
        return ActionResult.SUCCESS;
    }

    private static void showDesign(PlayerEntity player, BlockState ornament) {
        player.sendMessage(Text.translatable("message.wyspiaexpress.ornament_design",
                Text.translatable("ornament_design.wyspiaexpress." + ornament.get(OrnamentDesign.DESIGN).asString())), true);
    }

    private static void toggleVent(PlayerEntity player, World world, BlockPos pos, BlockState state, BlockEntity entity,
                                   Material material, FrameParts.Mount mount) {
        var part = material.data.part(mount);
        boolean vent = !FrameBlocks.isVent(part == null ? state : part.block());
        if (part != null) {
            material.data = material.data.withPart(mount,
                    new FrameParts.Part(part.block().with(FrameBlocks.VENT, vent), part.material()));
            ((SyncingBlockEntity) entity).sync();
        } else {
            setOnBothHalves(world, pos, FrameBlocks.VENT, vent);
        }
        player.sendMessage(Text.translatable(vent ? "message.wyspiaexpress.vent_enabled" : "message.wyspiaexpress.vent_disabled"), true);
    }

    private static <T extends Comparable<T>> void setOnBothHalves(World world, BlockPos pos, Property<T> property, T value) {
        var state = world.getBlockState(pos);
        world.setBlockState(pos, state.with(property, value));
        if (!hasTop(state)) return;
        var top = world.getBlockState(pos.up());
        if (top.isOf(state.getBlock())) world.setBlockState(pos.up(), top.with(property, value));
    }

    /** Keeps the textures of a corner or small cube block in step with the pieces it has. */
    void changePieces(BlockState state, int before, int after) {
        material.data = material.data.withPieces(after & ~before, FrameParts.EMPTY, after);
        for (var mount : material.data.loose(state, world, pos)) {
            var part = material.data.part(mount);
            material.data = material.data.withPart(mount, null);
            Block.dropStack(world, pos, FrameItem.of(part.block()));
        }
    }

    private static boolean hasTop(BlockState state) {
        return state.contains(Properties.DOUBLE_BLOCK_HALF) && !(state.getBlock() instanceof FrameEntrance);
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
                if (hasTop(entity.getCachedState())) {
                    world.updateListeners(pos.up(), Blocks.AIR.getDefaultState(), world.getBlockState(pos.up()), Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    @Override public Material material() { return material; }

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

    static class TrainDoor extends SmallDoorBlockEntity implements TexturedEntity {
        private final Material material = new Material();

        TrainDoor(BlockPos pos, BlockState state) {
            super(FrameBlocks.doorType, pos, state);
            if (((FrameBlocks.TrainDoor) state.getBlock()).isLocked()) setKeyName("wyspiaexpress:locked");
        }

        // Wathe opens a facing neighbour too. Entrances use that direction for their hinge, so each one works alone.
        @Override
        protected void toggleOpen() {
            if (!(getCachedState().getBlock() instanceof FrameEntrance)) {
                super.toggleOpen();
                return;
            }
            lastUpdate = world.getTime();
            open = !open;
            world.addSyncedBlockEvent(pos, getCachedState().getBlock(), 1, open ? 1 : 0);
            setCloseCountdown(open ? GameConstants.DOOR_AUTOCLOSE_TIME : 0);
        }

        @Override
        protected void playToggleSound() {
            if (getCachedState().getBlock() instanceof FrameEntrance) {
                world.playSound(null, pos, open ? SoundEvents.BLOCK_COPPER_TRAPDOOR_OPEN : SoundEvents.BLOCK_COPPER_TRAPDOOR_CLOSE,
                        SoundCategory.BLOCKS, 1, 1);
            } else super.playToggleSound();
        }

        @Override
        protected void toggleBlocks() {
            if (getCachedState().getBlock() instanceof FrameEntrance) {
                world.setBlockState(pos, getCachedState().with(Properties.OPEN, open), Block.NOTIFY_ALL);
            } else super.toggleBlocks();
        }

        @Override public Material material() { return material; }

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
