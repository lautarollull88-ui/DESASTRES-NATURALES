package com.naturaldisasters.registry;

import com.naturaldisasters.NaturalDisasters;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModContent {
    public static final SimpleParticleType SAND = FabricParticleTypes.simple(true);
    public static final SimpleParticleType DUST = FabricParticleTypes.simple(true);
    public static final SimpleParticleType DEBRIS = FabricParticleTypes.simple(true);
    public static final SimpleParticleType FOAM = FabricParticleTypes.simple(true);
    public static final SimpleParticleType HAIL = FabricParticleTypes.simple(true);
    public static final SimpleParticleType EMBER = FabricParticleTypes.simple(true);
    public static final SimpleParticleType SNOW = FabricParticleTypes.simple(true);

    /** Capa de arena: igual que la nieve en capas, pero sin tick aleatorio (no se derrite). */
    public static final Block SAND_LAYER = new SandLayerBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND).replaceable().forceSolidOff().strength(0.1F)
            .sound(SoundType.SAND).pushReaction(PushReaction.DESTROY));

    private static final class SandLayerBlock extends SnowLayerBlock {
        private SandLayerBlock(BlockBehaviour.Properties properties) {
            super(properties);
        }
    }

    public static void register() {
        particle("sand", SAND);
        particle("dust", DUST);
        particle("debris", DEBRIS);
        particle("foam", FOAM);
        particle("hail", HAIL);
        particle("ember", EMBER);
        particle("snow", SNOW);
        Registry.register(BuiltInRegistries.BLOCK, NaturalDisasters.id("sand_layer"), SAND_LAYER);
        Item item = Registry.register(BuiltInRegistries.ITEM, NaturalDisasters.id("sand_layer"),
                new BlockItem(SAND_LAYER, new Item.Properties()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.NATURAL_BLOCKS).register(e -> e.accept(item));
    }

    private static void particle(String name, SimpleParticleType type) {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, NaturalDisasters.id(name), type);
    }
}
