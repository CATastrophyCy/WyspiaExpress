package org.cat.express.wyspiaexpress.block;

import com.mojang.serialization.MapCodec;
import dev.doctor4t.wathe.block.GlassPanelBlock;
import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.block.PanelBlock;
import dev.doctor4t.wathe.block.SmallDoorBlock;
import dev.doctor4t.wathe.block.TrainLadderBlock;
import dev.doctor4t.wathe.block_entity.SmallDoorBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.Item;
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
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.cat.express.wyspiaexpress.WyspiaExpress;

import java.util.ArrayList;
import java.util.List;

public final class FrameBlocks {
    public static final BooleanProperty VENT = BooleanProperty.of("vent");
    public static final Item VENT_TOOL = new Item(new Item.Settings().maxCount(1));
    private static final List<Block> frames = new ArrayList<>();
    private static final List<Block> doors = new ArrayList<>();
    static BlockEntityType<FrameEntity> frameType;
    public static BlockEntityType<SmallDoorBlockEntity> doorType;
    public static Block fullFrame;

    public static void init() {
        Registry.register(Registries.ITEM, id("vent_tool"), VENT_TOOL);
        registerFrames();
        frameType = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("frame"),
                BlockEntityType.Builder.create(FrameEntity::new, frames.toArray(Block[]::new)).build(null));
        doorType = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("frame_door"),
                BlockEntityType.Builder.<SmallDoorBlockEntity>create(FrameEntity.TrainDoor::new, doors.toArray(Block[]::new)).build(null));
        UseBlockCallback.EVENT.register(FrameEntity::use);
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
        blocks.add(register("frame_small_cube", new SmallCube()));
        blocks.add(register("frame_ornament", new Ornament()));
        blocks.add(register("frame_door", new Door()));
        blocks.add(register("frame_train_door", new TrainDoor(false)));
        blocks.add(register("frame_locked_train_door", new TrainDoor(true)));
        blocks.add(register("frame_trapdoor", new Trapdoor()));
        blocks.add(register("frame_ladder", new Ladder()));
        blocks.add(register("frame_entrance", new FrameEntrance(false)));
        blocks.add(register("frame_locked_entrance", new FrameEntrance(true)));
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
        Registry.register(Registries.ITEM_GROUP, id("frames"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.wyspiaexpress.frames"))
                .icon(fullFrame.asItem()::getDefaultStack)
                .entries((context, entries) -> blocks.forEach(entries::add)).build());
        Registry.register(Registries.ITEM_GROUP, id("vent_frames"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.wyspiaexpress.vent_frames"))
                .icon(() -> FrameItem.ventStack(fullFrame))
                .entries((context, entries) -> {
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
        return AbstractBlock.Settings.create().strength(2).nonOpaque();
    }

    public interface Frame extends BlockEntityProvider {
        @Override
        default BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            if (state.getBlock() instanceof Door && state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER) return null;
            return new FrameEntity(pos, state);
        }
    }

    static class Cube extends Block implements Frame {
        Cube() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class Slab extends SlabBlock implements Frame {
        Slab() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class ThinPanel extends GlassPanelBlock implements Frame {
        ThinPanel() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class Panel extends PanelBlock implements Frame {
        Panel() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return FrameParts.outline(super.getOutlineShape(state, world, pos, context), world, pos, context);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return super.getOutlineShape(state, world, pos, context);
        }
    }

    static class Stairs extends StairsBlock implements Frame {
        Stairs() {
            super(Blocks.STONE.getDefaultState(), settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class Ornament extends OrnamentBlock implements Frame {
        Ornament() {
            super(settings().noCollision());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class Door extends DoorBlock implements Frame {
        Door() {
            super(BlockSetType.OAK, settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class Trapdoor extends TrapdoorBlock implements Frame {
        Trapdoor() {
            super(BlockSetType.OAK, settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    static class Ladder extends TrainLadderBlock implements Frame {
        Ladder() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }
    }

    public static class TrainDoor extends SmallDoorBlock {
        private static final IntProperty POSITION = IntProperty.of("position", 0, 2);
        final boolean locked;

        TrainDoor(boolean locked) {
            super(() -> doorType, settings().dynamicBounds());
            this.locked = locked;
            setDefaultState(getDefaultState().with(VENT, false));
            if (!(this instanceof FrameEntrance)) setDefaultState(getDefaultState().with(POSITION, 1));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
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

        public static double offset(BlockState state) {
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
        private final VoxelShape[] shapes = new VoxelShape[3];

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(VENT);
        }

        Post(int width) {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
            int a = (16 - width) / 2;
            int b = 16 - a;
            shapes[0] = createCuboidShape(0, a, a, 16, b, b);
            shapes[1] = createCuboidShape(a, 0, a, b, 16, b);
            shapes[2] = createCuboidShape(a, a, 0, b, b, 16);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return shapes[state.get(AXIS).ordinal()];
        }
    }

    static class VerticalSlab extends HorizontalFacingBlock implements Frame {
        VerticalSlab() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
        }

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
            return FrameParts.box(state.get(FACING), 0, 0, 16, 16, 0, 8);
        }
    }

    static class Corner extends Block implements Frame {
        private static final IntProperty CORNERS = IntProperty.of("corners", 1, 15);
        private final VoxelShape[] shapes;

        Corner() {
            super(settings());
            setDefaultState(getDefaultState().with(VENT, false));
            int height = this instanceof SmallCube ? 8 : 16;
            shapes = new VoxelShape[height == 8 ? 256 : 16];
            shapes[0] = VoxelShapes.empty();
            for (int i = 0; (1 << i) < shapes.length; i++) {
                int x = (i & 1) * 8, z = (i & 2) * 4, y = (i & 4) * 2;
                var piece = createCuboidShape(x, y, z, x + 8, y + height, z + 8);
                for (int j = 0; j < (1 << i); j++) shapes[j | (1 << i)] = VoxelShapes.union(shapes[j], piece);
            }
        }

        IntProperty pieces() { return CORNERS; }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(pieces(), VENT);
        }

        private int piece(ItemPlacementContext ctx) {
            var hit = ctx.getHitPos().subtract(ctx.getBlockPos().toCenterPos())
                    .add(Vec3d.of(ctx.getSide().getVector()).multiply(0.001));
            return 1 << ((hit.x > 0 ? 1 : 0) | (hit.z > 0 ? 2 : 0) | (this instanceof SmallCube && hit.y > 0 ? 4 : 0));
        }

        @Override
        protected boolean canReplace(BlockState state, ItemPlacementContext ctx) {
            return ctx.getStack().isOf(asItem()) && (state.get(pieces()) & piece(ctx)) == 0;
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            var state = ctx.getWorld().getBlockState(ctx.getBlockPos());
            int existing = state.isOf(this) ? state.get(pieces()) : 0;
            return getDefaultState().with(pieces(), existing | piece(ctx));
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return shapes[state.get(pieces())];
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
    }
}
