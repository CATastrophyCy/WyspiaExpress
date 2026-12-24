package org.cat.express.wyspiaexpress.block;

import com.mojang.serialization.MapCodec;
import dev.doctor4t.wathe.block.GlassPanelBlock;
import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.block.PanelBlock;
import dev.doctor4t.wathe.block.SmallDoorBlock;
import dev.doctor4t.wathe.block.TrainLadderBlock;
import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.DoorHinge;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.BlockStatePropertyLootCondition;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.function.CopyStateLootFunction;
import net.minecraft.predicate.StatePredicate;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.cat.express.wyspiaexpress.WyspiaExpress;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class FrameBlocks {
    // Lists false first, because a block's default state takes the first value of each property.
    public static final BooleanProperty VENT = new BooleanProperty("vent") {
        @Override
        public Collection<Boolean> getValues() { return List.of(false, true); }
    };
    public static final Item VENT_TOOL = new Item(new Item.Settings().maxCount(1));
    private static final List<Block> frames = new ArrayList<>();
    private static final List<Block> doors = new ArrayList<>();
    static BlockEntityType<FrameEntity> frameType;
    public static BlockEntityType<SmallDoorBlockEntity> doorType;
    public static Block fullFrame;
    private static Block smallCube;
    public static ItemGroup tab;

    public static void init() {
        Registry.register(Registries.ITEM, id("vent_tool"), VENT_TOOL);
        registerFrames();
        frameType = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("frame"),
                BlockEntityType.Builder.create(FrameEntity::new, frames.toArray(Block[]::new)).build(null));
        doorType = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("frame_door"),
                BlockEntityType.Builder.<SmallDoorBlockEntity>create(FrameEntity.TrainDoor::new, doors.toArray(Block[]::new)).build(null));
        UseBlockCallback.EVENT.register(FrameEntity::use);
        PlayerBlockBreakEvents.BEFORE.register(Corner::breakPiece);
    }

    public static boolean isVent(BlockState state) {
        return state.getOrEmpty(VENT).orElse(false);
    }

    public static boolean isFrame(Block block) {
        return block instanceof Frame || block instanceof TrainDoor;
    }

    private static Identifier id(String path) {
        return Identifier.of(WyspiaExpress.MOD_ID, path);
    }

    private static void registerFrames() {
        List<Block> blocks = new ArrayList<>();
        fullFrame = register("frame", new Cube());
        blocks.add(fullFrame);
        blocks.add(register("frame_slab", new Slab()));
        blocks.add(register("frame_vertical_slab", new VerticalSlab()));
        blocks.add(register("frame_thin_panel", new ThinPanel()));
        blocks.add(register("frame_panel", new Panel()));
        blocks.add(register("frame_stairs", new Stairs()));
        blocks.add(register("frame_pillar", new Post(10)));
        blocks.add(register("frame_beam", new Post(6)));
        blocks.add(register("frame_corner", new Corner()));
        smallCube = register("frame_small_cube", new SmallCube());
        blocks.add(smallCube);
        blocks.add(register("frame_ornament", new Ornament()));
        blocks.add(register("frame_door", new Door()));
        blocks.add(register("frame_train_door", new TrainDoor(false)));
        blocks.add(register("frame_locked_train_door", new TrainDoor(true)));
        blocks.add(register("frame_trapdoor", new Trapdoor()));
        blocks.add(register("frame_ladder", new Ladder()));
        blocks.add(register("frame_entrance", new FrameEntrance(false, false)));
        blocks.add(register("frame_locked_entrance", new FrameEntrance(true, false)));
        blocks.add(register("frame_hatch", new FrameEntrance(false, true)));
        blocks.add(register("frame_locked_hatch", new FrameEntrance(true, true)));
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (!key.getValue().getNamespace().equals(WyspiaExpress.MOD_ID)) return;
            for (var block : blocks) {
                if (!block.getLootTableKey().equals(key)) continue;
                table.apply(CopyStateLootFunction.builder(block).addProperty(VENT)
                        .conditionally(BlockStatePropertyLootCondition.builder(block)
                                .properties(StatePredicate.Builder.create().exactMatch(VENT, true))));
                break;
            }
        });
        tab = Registry.register(Registries.ITEM_GROUP, id("frames"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.wyspiaexpress.frames"))
                .icon(fullFrame.asItem()::getDefaultStack)
                .entries((context, entries) -> {
                    blocks.forEach(entries::add);
                    blocks.forEach(block -> entries.add(FrameItem.ventStack(block)));
                    if (context.hasPermissions()) entries.add(VENT_TOOL);
                }).build());
    }

    private static Block register(String name, Block block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new FrameItem(block));
        (block instanceof TrainDoor ? doors : frames).add(block);
        return block;
    }

    private static AbstractBlock.Settings settings() {
        return AbstractBlock.Settings.create().strength(2).nonOpaque().sounds(BlockSoundGroup.METAL);
    }

    public interface Frame extends BlockEntityProvider {
        @Override
        default BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            if (state.getBlock() instanceof Door && state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) return null;
            return new FrameEntity(pos, state);
        }
    }

    static class Cube extends Block implements Frame {
        Cube() { super(settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(super.getOutlineShape(state, world, pos, context), state, world, pos, context);
        }
    }

    static class Slab extends SlabBlock implements Frame {
        Slab() { super(settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(super.getOutlineShape(state, world, pos, context), state, world, pos, context);
        }
    }

    static class ThinPanel extends GlassPanelBlock implements Frame {
        ThinPanel() { super(settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(super.getOutlineShape(state, world, pos, context), state, world, pos, context);
        }
    }

    static class Panel extends PanelBlock implements Frame {
        Panel() { super(settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(super.getOutlineShape(state, world, pos, context), state, world, pos, context);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return super.getOutlineShape(state, world, pos, context);
        }
    }

    static class Stairs extends StairsBlock implements Frame {
        Stairs() { super(Blocks.STONE.getDefaultState(), settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(super.getOutlineShape(state, world, pos, context), state, world, pos, context);
        }
    }

    static class Ornament extends OrnamentBlock implements Frame {
        Ornament() { super(settings().noCollision()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT, OrnamentDesign.DESIGN);
        }
    }

    static class Door extends DoorBlock implements Frame {
        Door() { super(BlockSetType.OAK, settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT, FrameStyle.STYLE);
        }

        /** The side of the closed door away from its hinge. */
        private static Direction handleSide(BlockState state) {
            var facing = state.get(FACING);
            return state.get(HINGE) == DoorHinge.LEFT ? facing.rotateYClockwise() : facing.rotateYCounterclockwise();
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            var result = super.onUse(state, world, pos, player, hit);
            var side = handleSide(state);
            var other = world.getBlockState(pos.offset(side));
            boolean open = world.getBlockState(pos).get(OPEN);
            if (result.isAccepted() && other.isOf(this) && other.get(FACING) == state.get(FACING) && other.get(HALF) == state.get(HALF)
                    && handleSide(other) == side.getOpposite() && other.get(OPEN) != open) {
                world.setBlockState(pos.offset(side), other.with(OPEN, open), NOTIFY_LISTENERS | REDRAW_ON_MAIN_THREAD);
            }
            return result;
        }
    }

    static class Trapdoor extends TrapdoorBlock implements Frame {
        Trapdoor() { super(BlockSetType.OAK, settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT, FrameStyle.STYLE);
        }
    }

    static class Ladder extends TrainLadderBlock implements Frame {
        Ladder() { super(settings()); }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    public static class TrainDoor extends SmallDoorBlock {
        private static final IntProperty POSITION = IntProperty.of("position", 0, 2);
        private final boolean locked;

        TrainDoor(boolean locked) {
            super(() -> doorType, settings().dynamicBounds());
            this.locked = locked;
            if (!(this instanceof FrameEntrance)) setDefaultState(getDefaultState().with(POSITION, 1));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT, FrameStyle.STYLE);
            if (!(this instanceof FrameEntrance)) builder.add(POSITION);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            var state = super.getPlacementState(ctx);
            if (state == null) return null;
            var hit = ctx.getHitPos().subtract(ctx.getBlockPos().toCenterPos());
            double depth = state.get(FACING).getAxis() == Direction.Axis.X ? hit.x : hit.z;
            return state.with(POSITION, depth < -0.25 ? 0 : depth > 0.25 ? 2 : 1);
        }

        public boolean isLocked() { return locked; }

        private static double offset(BlockState state) {
            return (state.get(POSITION) - 1) * 7 / 16d;
        }

        private VoxelShape move(BlockState state, VoxelShape shape) {
            return state.get(FACING).getAxis() == Direction.Axis.X
                    ? shape.offset(offset(state), 0, 0) : shape.offset(0, 0, offset(state));
        }

        @Override
        protected VoxelShape getShape(BlockState state) {
            return move(state, super.getShape(state));
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            if (context == ShapeContext.absent()) return getShape(state);
            return move(state, super.getOutlineShape(state, world, pos, context));
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return this instanceof FrameEntrance ? BlockRenderType.MODEL : BlockRenderType.ENTITYBLOCK_ANIMATED;
        }
    }

    static class Post extends PillarBlock implements Frame {
        // What a post does towards each side, packed two bits per direction. Zero is the plain post.
        private static final int NARROW_ARM = 1, WIDE_ARM = 2, SHORTENED = 3;
        private static final int NARROW = 6;

        private final int width;
        private final Map<Integer, VoxelShape> shapes = new ConcurrentHashMap<>();

        Post(int width) {
            super(settings().dynamicBounds());
            this.width = width;
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            var axis = state.get(AXIS);
            int sides = 0, joined = 0;
            boolean elbow = false;
            for (Direction side : Direction.values()) {
                var next = pos.offset(side);
                var neighbor = world.getBlockState(next);
                if (side.getAxis() == axis) {
                    if (neighbor.getBlock() instanceof Post
                            || neighbor.isSideSolidFullSquare(world, next, side.getOpposite())) joined |= 1 << side.getId();
                } else if (neighbor.getBlock() instanceof Post post && neighbor.get(AXIS) == side.getAxis()) {
                    sides |= (Math.min(width, post.width) == NARROW ? NARROW_ARM : WIDE_ARM) << side.getId() * 2;
                    elbow |= post.width >= width;
                }
            }
            if (elbow) {
                // At a turn the loose end would stick out past the other post, so it stops at the turn.
                for (var direction : Direction.AxisDirection.values()) {
                    var end = Direction.from(axis, direction);
                    if ((joined & 1 << end.getId()) == 0 && (joined & 1 << end.getOpposite().getId()) != 0) {
                        sides |= SHORTENED << end.getId() * 2;
                    }
                }
            }
            return shapes.computeIfAbsent(sides << 2 | axis.ordinal(), key -> shape(axis, key >> 2));
        }

        private VoxelShape shape(Direction.Axis axis, int sides) {
            var shape = VoxelShapes.empty();
            for (Direction side : Direction.values()) {
                int kind = sides >> side.getId() * 2 & 3;
                boolean along = side.getAxis() == axis;
                if (!along && kind == 0) continue;
                int arm = kind == NARROW_ARM ? NARROW : width;
                int left = (16 - arm) / 2, right = 16 - left;
                shape = VoxelShapes.union(shape, FrameParts.box(side, left, left, right, right,
                        kind == SHORTENED ? (16 - width) / 2 : 0, along ? 8 : (16 - width) / 2));
            }
            return shape;
        }
    }

    static class VerticalSlab extends HorizontalFacingBlock implements Frame {
        private static final VoxelShape[] HALVES = Direction.Type.HORIZONTAL.stream()
                .sorted(Comparator.comparingInt(Direction::getHorizontal))
                .map(side -> FrameParts.box(side, 0, 0, 16, 16, 0, 8)).toArray(VoxelShape[]::new);

        VerticalSlab() { super(settings()); }

        @Override
        protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
            return createCodec(s -> new VerticalSlab());
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(FACING, VENT);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            var hit = ctx.getHitPos().subtract(ctx.getBlockPos().toCenterPos());
            var side = ctx.getSide();
            Direction facing;
            if (side.getAxis().isHorizontal()) facing = side.getOpposite();
            else if (Math.abs(hit.x) > Math.abs(hit.z)) facing = hit.x > 0 ? Direction.EAST : Direction.WEST;
            else facing = hit.z > 0 ? Direction.SOUTH : Direction.NORTH;
            return getDefaultState().with(FACING, facing);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(HALVES[state.get(FACING).getHorizontal()], state, world, pos, context);
        }
    }

    /** Upright quarters of a block. Together with small cubes they can share one block. */
    public static class Corner extends Block implements Frame {
        private static final IntProperty CORNERS = IntProperty.of("corners", 1, 15);
        // Shapes by which eighths are filled: bit 0 is east, bit 1 south, bit 2 the upper half.
        private static final VoxelShape[] EIGHTHS = new VoxelShape[256];
        static {
            EIGHTHS[0] = VoxelShapes.empty();
            for (int i = 0; i < 8; i++) {
                int x = (i & 1) * 8, z = (i & 2) * 4, y = (i & 4) * 2;
                var piece = createCuboidShape(x, y, z, x + 8, y + 8, z + 8);
                for (int j = 0; j < (1 << i); j++) EIGHTHS[j | (1 << i)] = VoxelShapes.union(EIGHTHS[j], piece);
            }
        }

        Corner() { super(settings()); }

        IntProperty pieces() { return CORNERS; }

        /** The eighths that belong to the same piece as the given one. */
        int piece(int eighth) { return 0b10001 << (eighth & 3); }

        /** A bit for every filled eighth of the block. */
        public int eighths(BlockState state) { return state.get(CORNERS) * 0b10001; }

        BlockState withEighths(BlockState state, int eighths) { return state.with(CORNERS, eighths & 15); }

        public static VoxelShape shape(int eighths) { return EIGHTHS[eighths]; }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(pieces(), VENT);
        }

        private static int eighth(Vec3d point, BlockPos pos, Direction outward, double distance) {
            var hit = point.subtract(pos.toCenterPos()).add(Vec3d.of(outward.getVector()).multiply(distance));
            return (hit.x > 0 ? 1 : 0) | (hit.z > 0 ? 2 : 0) | (hit.y > 0 ? 4 : 0);
        }

        private int newPiece(ItemPlacementContext ctx) {
            return piece(eighth(ctx.getHitPos(), ctx.getBlockPos(), ctx.getSide(), 0.001));
        }

        /** The existing piece at a point on the surface. */
        int pieceAt(BlockState state, BlockPos pos, Vec3d point, Direction face) {
            int piece = piece(eighth(point, pos, face, -0.001)), eighths = eighths(state);
            return (piece & eighths) != 0 ? piece : piece(Integer.numberOfTrailingZeros(eighths));
        }

        @Override
        protected boolean canReplace(BlockState state, ItemPlacementContext ctx) {
            return ctx.getStack().getItem() instanceof BlockItem item && item.getBlock() instanceof Corner corner
                    && (eighths(state) & corner.newPiece(ctx)) == 0;
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            var state = ctx.getWorld().getBlockState(ctx.getBlockPos());
            int added = newPiece(ctx);
            if (!(state.getBlock() instanceof Corner corner)) return withEighths(getDefaultState(), added);
            // Mixed pieces are kept as small cubes, which can fill any part of the block.
            var block = corner == this ? this : (Corner) smallCube;
            return block.withEighths(block.getDefaultState(), corner.eighths(state) | added);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(EIGHTHS[eighths(state)], state, world, pos, context);
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            // A corner that turns into small cubes keeps its block entity, and with it the textures.
            if (!(newState.getBlock() instanceof Corner corner)) {
                super.onStateReplaced(state, world, pos, newState, moved);
            } else if (world.getBlockEntity(pos) instanceof FrameEntity entity) {
                entity.changePieces(newState, eighths(state), corner.eighths(newState));
            }
        }

        /** The block without the piece the player is looking at, or null if breaking it should remove all of it. */
        public static BlockState withoutPiece(BlockState state, BlockPos pos, PlayerEntity player) {
            if (!(state.getBlock() instanceof Corner corner) || player.isSneaking()) return null;
            int eighths = corner.eighths(state);
            var eye = player.getEyePos();
            var end = eye.add(player.getRotationVec(1).multiply(player.getBlockInteractionRange() + 1));
            var hit = EIGHTHS[eighths].raycast(eye, end, pos);
            int piece = hit == null ? corner.piece(Integer.numberOfTrailingZeros(eighths))
                    : corner.pieceAt(state, pos, hit.getPos(), hit.getSide());
            int left = eighths & ~piece;
            return left == 0 ? null : corner.withEighths(state, left);
        }

        private static boolean breakPiece(World world, PlayerEntity player, BlockPos pos, BlockState state, BlockEntity entity) {
            var left = withoutPiece(state, pos, player);
            if (left == null) return true;
            var corner = (Corner) state.getBlock();
            int piece = Integer.numberOfTrailingZeros(corner.eighths(state) & ~corner.eighths(left));
            var texture = world.getBlockEntityRenderData(pos) instanceof FrameParts parts ? parts.piece(piece) : FrameParts.EMPTY;
            world.syncWorldEvent(player, 2001, pos, getRawIdFromState(texture.isAir() ? state : texture));
            world.setBlockState(pos, left);
            if (!player.isCreative()) dropStack(world, pos, FrameItem.of(state));
            return false;
        }

        @Override
        protected List<ItemStack> getDroppedStacks(BlockState state, LootContextParameterSet.Builder builder) {
            var drops = super.getDroppedStacks(state, builder);
            for (var stack : drops) if (stack.isOf(asItem())) stack.setCount(Integer.bitCount(state.get(pieces())));
            return drops;
        }
    }

    static class SmallCube extends Corner {
        private static final IntProperty CUBES = IntProperty.of("cubes", 1, 255);

        @Override
        IntProperty pieces() { return CUBES; }

        @Override
        int piece(int eighth) { return 1 << eighth; }

        @Override
        public int eighths(BlockState state) { return state.get(CUBES); }

        @Override
        BlockState withEighths(BlockState state, int eighths) { return state.with(CUBES, eighths); }
    }
}
