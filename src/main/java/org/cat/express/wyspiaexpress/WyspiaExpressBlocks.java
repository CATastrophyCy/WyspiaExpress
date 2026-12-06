package org.cat.express.wyspiaexpress;

import dev.doctor4t.wathe.block.PanelBlock;
import dev.doctor4t.wathe.index.WatheBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class WyspiaExpressBlocks {
    public static final Block VENT_ANTHRACITE_STEEL = register("vent_anthracite_steel",
            new Block(AbstractBlock.Settings.copy(WatheBlocks.ANTHRACITE_STEEL)));
    public static final Block VENT_ANTHRACITE_STEEL_PANEL = register("vent_anthracite_steel_panel",
            new PanelBlock(AbstractBlock.Settings.copy(WatheBlocks.ANTHRACITE_STEEL_PANEL)));

    private WyspiaExpressBlocks() {}

    public static void init() {
        Registry.register(Registries.ITEM_GROUP, Identifier.of(WyspiaExpress.MOD_ID, "vents"),
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.wyspiaexpress.vents"))
                        .icon(() -> VENT_ANTHRACITE_STEEL.asItem().getDefaultStack())
                        .entries((context, entries) -> {
                            entries.add(VENT_ANTHRACITE_STEEL);
                            entries.add(VENT_ANTHRACITE_STEEL_PANEL);
                        })
                        .build());
    }

    public static boolean isVent(BlockState state) {
        return state.isOf(VENT_ANTHRACITE_STEEL) || state.isOf(VENT_ANTHRACITE_STEEL_PANEL);
    }

    private static Block register(String name, Block block) {
        Identifier id = Identifier.of(WyspiaExpress.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }
}
