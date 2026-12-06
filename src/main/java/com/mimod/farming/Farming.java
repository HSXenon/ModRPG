package com.mimod.farming;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.ShapeContext;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;

/**
 * Hortalizas (tomate, cebolla, lechuga, maíz, ajo y chile) que se cultivan en tierra de labranza o tierra
 * normal y también aparecen silvestres por el mundo, y la planta medicinal que cura al comerla. El botín
 * (semillas o la hortaliza madura) sale de la tabla de botín del bloque, igual que el trigo de Minecraft.
 */
public final class Farming {
    private Farming() {}

    public enum Kind {
        TOMATO(2, 1.0F), ONION(2, 0.8F), LETTUCE(1, 1.2F), CORN(3, 0.8F), GARLIC(1, 0.6F), CHILI(1, 1.4F);

        public final int nutrition;
        public final float saturation;

        Kind(int nutrition, float saturation) {
            this.nutrition = nutrition;
            this.saturation = saturation;
        }
    }

    public static final Map<Kind, CropBlock> CROPS = new EnumMap<>(Kind.class);
    public static final Map<Kind, Item> SEEDS = new EnumMap<>(Kind.class);
    public static final Map<Kind, Item> PRODUCE = new EnumMap<>(Kind.class);

    public static final Item VEGETABLE_STEW = registerItem("vegetable_stew", new Item(new Item.Settings().maxCount(1)
            .food(new FoodComponent.Builder().nutrition(10).saturationModifier(1.6F).build())));

    public static final Block MEDICINAL_PLANT = register("medicinal_plant", new FlowerBlock(StatusEffects.REGENERATION, 5.0F,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_GREEN).noCollision().breakInstantly().sounds(BlockSoundGroup.CROP)
                    .offset(AbstractBlock.OffsetType.XZ).pistonBehavior(net.minecraft.block.piston.PistonBehavior.DESTROY)));
    public static final Item MEDICINAL_PLANT_ITEM = registerItem("medicinal_plant", new BlockItem(MEDICINAL_PLANT, new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible()
                    .statusEffect(new net.minecraft.entity.effect.StatusEffectInstance(StatusEffects.REGENERATION, 100, 1), 1F).build())));

    static {
        for (Kind kind : Kind.values()) {
            String id = kind.name().toLowerCase(Locale.ROOT);
            CropBlock block = register(id + "_crop", new CropBlock(AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN)
                    .noCollision().breakInstantly().sounds(BlockSoundGroup.CROP).ticksRandomly()
                    .pistonBehavior(net.minecraft.block.piston.PistonBehavior.DESTROY)));
            CROPS.put(kind, block);
            SEEDS.put(kind, registerItem(id + "_seeds", new BlockItem(block, new Item.Settings())));
            PRODUCE.put(kind, registerItem(id, new Item(new Item.Settings()
                    .food(new FoodComponent.Builder().nutrition(kind.nutrition).saturationModifier(kind.saturation).build()))));
        }
    }

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    private static <T extends Block> T register(String name, T block) {
        return Registry.register(Registries.BLOCK, id(name), block);
    }

    private static Item registerItem(String name, Item item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    private static void wildFeature(String placed, RegistryKey<Biome>... biomes) {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(biomes), GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(placed)));
    }

    public static void init() {
        for (Kind kind : Kind.values()) {
            wildFeature(kind.name().toLowerCase(Locale.ROOT) + "_patch",
                    net.minecraft.world.biome.BiomeKeys.PLAINS, net.minecraft.world.biome.BiomeKeys.SUNFLOWER_PLAINS,
                    net.minecraft.world.biome.BiomeKeys.MEADOW);
        }
        BiomeModifications.addFeature(BiomeSelectors.tag(BiomeTags.IS_FOREST), GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, id("medicinal_plant_patch")));
    }

    /** Hortaliza cultivable: crece sola con luz (0 a 3) sobre tierra de labranza o tierra normal. */
    public static class CropBlock extends Block {
        public static final IntProperty AGE = IntProperty.of("age", 0, 3);
        private static final VoxelShape[] SHAPES = {
                VoxelShapes.cuboid(0, 0, 0, 1, 0.125, 1), VoxelShapes.cuboid(0, 0, 0, 1, 0.3125, 1),
                VoxelShapes.cuboid(0, 0, 0, 1, 0.5, 1), VoxelShapes.cuboid(0, 0, 0, 1, 0.6875, 1)};

        public CropBlock(Settings settings) {
            super(settings);
            setDefaultState(getStateManager().getDefaultState().with(AGE, 0));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(AGE);
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPES[state.get(AGE)];
        }

        @Override
        protected boolean hasRandomTicks(BlockState state) {
            return state.get(AGE) < 3;
        }

        @Override
        protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            if (world.getBaseLightLevel(pos, 0) >= 8 && random.nextInt(6) == 0) {
                world.setBlockState(pos, state.with(AGE, state.get(AGE) + 1), Block.NOTIFY_LISTENERS);
            }
        }

        @Override
        protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
            BlockState below = world.getBlockState(pos.down());
            return below.isIn(BlockTags.DIRT) || below.getBlock() instanceof FarmlandBlock;
        }

        public boolean isMature(BlockState state) {
            return state.get(AGE) >= 3;
        }
    }
}
