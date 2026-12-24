package org.cat.express.wyspiaexpress.block;

import dev.doctor4t.wathe.block.OrnamentBlock;
import dev.doctor4t.wathe.block.property.OrnamentShape;
import dev.doctor4t.wathe.index.WatheBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;

/** The train ornament that a frame ornament takes its pattern from. The three oxidized coppers share the copper pattern. */
public enum OrnamentDesign implements StringIdentifiable {
    GOLD, BRONZE, COPPER, DARK_STEEL, PLATINUM, STAINLESS_STEEL;

    public static final EnumProperty<OrnamentDesign> DESIGN = EnumProperty.of("design", OrnamentDesign.class);

    /** All but gold come from WathExtras, which is optional. */
    public static Block block(BlockState state) {
        return state.get(DESIGN).source() instanceof OrnamentBlock ornament ? ornament : WatheBlocks.GOLD_ORNAMENT;
    }

    private Block source() {
        return this == GOLD ? WatheBlocks.GOLD_ORNAMENT : Registries.BLOCK.get(Identifier.of("wathextras", asString() + "_ornament"));
    }

    /** Shows the centre pattern, or the next one if it already shows. */
    static BlockState next(BlockState state) {
        var shape = state.get(OrnamentBlock.SHAPE);
        if (shape != OrnamentShape.CENTER && shape != OrnamentShape.LEFT_RIGHT_CENTER) {
            // Only the left and right borders can be combined with a centre pattern.
            return state.with(OrnamentBlock.SHAPE, shape == OrnamentShape.LEFT_RIGHT ? OrnamentShape.LEFT_RIGHT_CENTER : OrnamentShape.CENTER);
        }
        do state = state.cycle(DESIGN);
        while (!(state.get(DESIGN).source() instanceof OrnamentBlock));
        return state;
    }

    @Override
    public String asString() { return name().toLowerCase(Locale.ROOT); }
}
