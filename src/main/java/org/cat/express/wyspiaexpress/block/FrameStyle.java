package org.cat.express.wyspiaexpress.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.StringIdentifiable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The look of a frame door, trapdoor, entrance or hatch, in the order a player goes through them.
 * It only changes the model, never the collision.
 */
public enum FrameStyle implements StringIdentifiable {
    PANELLED(Use.ALL, Opening.NONE), CABIN(Use.DOOR, Opening.NONE), LOUVERED(Use.ALL, Opening.NONE), BRACED(Use.ALL, Opening.NONE),
    RIVETED(Use.ALL, Opening.NONE), FLAT(Use.ALL, Opening.NONE),
    GLAZED(Use.ALL, Opening.GLASS), CARRIAGE(Use.DOOR, Opening.GLASS), HALF_GLASS(Use.DOOR, Opening.GLASS),
    FRENCH(Use.DOOR, Opening.GLASS), PORTHOLE(Use.ALL, Opening.GLASS),
    WINDOWED(Use.ALL, Opening.EMPTY), SLATTED(Use.ALL, Opening.EMPTY), MESH(Use.ALL, Opening.EMPTY), BARRED(Use.ALL, Opening.EMPTY),
    LATTICE(Use.ALL, Opening.EMPTY), GRATE(Use.COVER, Opening.EMPTY), FAN(Use.COVER, Opening.EMPTY), SUNBURST(Use.COVER, Opening.EMPTY);

    private enum Use { ALL, DOOR, COVER }

    private enum Opening { NONE, EMPTY, GLASS }

    public static final EnumProperty<FrameStyle> STYLE = EnumProperty.of("style", FrameStyle.class);

    private final Use use;
    private final Opening opening;

    FrameStyle(Use use, Opening opening) {
        this.use = use;
        this.opening = opening;
    }

    /** Has openings that show the glass a player puts in. */
    public boolean holdsGlass() { return opening != Opening.NONE; }

    /** Has glass even before a player puts any in. */
    public boolean hasOwnGlass() { return opening == Opening.GLASS; }

    /** The shapes made for doors, or the ones for trapdoors, entrances and hatches. */
    public static List<FrameStyle> of(Block block) {
        boolean door = block instanceof DoorBlock || block instanceof FrameBlocks.TrainDoor && !(block instanceof FrameEntrance);
        return Arrays.stream(values()).filter(style -> style.use == Use.ALL || style.use == (door ? Use.DOOR : Use.COVER)).toList();
    }

    static FrameStyle step(BlockState state, int steps) {
        var styles = of(state.getBlock());
        return styles.get(Math.floorMod(styles.indexOf(state.get(STYLE)) + steps, styles.size()));
    }

    @Override
    public String asString() { return name().toLowerCase(Locale.ROOT); }
}
