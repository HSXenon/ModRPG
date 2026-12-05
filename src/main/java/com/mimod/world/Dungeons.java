package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.entity.ModEntities;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

/**
 * Mazmorras: el núcleo del centro lanza 3 oleadas al acercarse un jugador; al vencer la última se vuelve
 * un cofre con botín. Si todos se alejan, se reinicia. También registra la brújula del explorador.
 */
public final class Dungeons {
    private Dungeons() {}

    public static final TagKey<Structure> EXPLORABLE = TagKey.of(RegistryKeys.STRUCTURE, id("explorable"));
    public static final RegistryKey<LootTable> LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/dungeon"));

    /** Oleadas: cada lista son los monstruos que aparecen a la vez. */
    public static final List<List<EntityType<? extends MobEntity>>> WAVES = List.of(
            List.of(EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SKELETON),
            List.of(EntityType.SPIDER, EntityType.SPIDER, ModEntities.MINI_SKELETON, ModEntities.MINI_SKELETON, ModEntities.MINI_CREEPER),
            List.of(ModEntities.CYCLOPS, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.WITCH));
    private static final int[][] SPOTS = {{5, 5}, {-5, 5}, {5, -5}, {-5, -5}, {0, 5}, {0, -5}, {5, 0}, {-5, 0}};

    public static final CoreBlock CORE = Registry.register(Registries.BLOCK, id("dungeon_core"), new CoreBlock(
            AbstractBlock.Settings.create().mapColor(MapColor.BLACK).strength(-1F, 3600000F).sounds(BlockSoundGroup.STONE).luminance(s -> 7).dropsNothing()));
    public static final Item CORE_ITEM = Registry.register(Registries.ITEM, id("dungeon_core"), new BlockItem(CORE, new Item.Settings()));
    public static final BlockEntityType<CoreEntity> CORE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("dungeon_core"),
            BlockEntityType.Builder.create(CoreEntity::new, CORE).build());
    public static final Item EXPLORER_COMPASS = Registry.register(Registries.ITEM, id("explorer_compass"),
            new ExplorerCompass(new Item.Settings().maxCount(1)));

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    public static void init() {}

    public static class CoreBlock extends BlockWithEntity {
        public CoreBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(CoreBlock::new);
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new CoreEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : validateTicker(type, CORE_ENTITY, CoreEntity::tick);
        }
    }

    public static class CoreEntity extends BlockEntity {
        /** 0: esperando; 1..3: oleada en curso. */
        private int wave;

        public CoreEntity(BlockPos pos, BlockState state) {
            super(CORE_ENTITY, pos, state);
        }

        public int wave() {
            return wave;
        }

        private String tag() {
            return "mimod_dungeon_" + pos.asLong();
        }

        /** Monstruos vivos de la oleada actual. */
        public List<MobEntity> alive(World world) {
            return world.getEntitiesByClass(MobEntity.class, new Box(pos).expand(48), e -> e.isAlive() && e.getCommandTags().contains(tag()));
        }

        static void tick(World world, BlockPos pos, BlockState state, CoreEntity core) {
            if (world.getTime() % 10 != 0 || !(world instanceof ServerWorld server)) return;
            double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
            if (core.wave == 0) {
                if (world.getClosestPlayer(x, y, z, 8, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR) != null) core.startWave(server, 1);
                return;
            }
            if (world.getClosestPlayer(x, y, z, 32, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR) == null) {
                core.alive(world).forEach(MobEntity::discard);
                core.wave = 0;
                core.markDirty();
            } else if (core.alive(world).isEmpty()) {
                if (core.wave < WAVES.size()) core.startWave(server, core.wave + 1);
                else core.finish(server);
            }
        }

        private void startWave(ServerWorld world, int number) {
            wave = number;
            markDirty();
            List<EntityType<? extends MobEntity>> types = WAVES.get(number - 1);
            for (int i = 0; i < types.size(); i++) {
                MobEntity mob = types.get(i).create(world);
                if (mob == null) continue;
                int[] spot = SPOTS[i % SPOTS.length];
                mob.refreshPositionAndAngles(pos.getX() + spot[0] + 0.5, pos.getY(), pos.getZ() + spot[1] + 0.5, world.random.nextFloat() * 360F, 0F);
                mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
                mob.setPersistent();
                mob.addCommandTag(tag());
                world.spawnEntity(mob);
            }
            world.playSound(null, pos, SoundEvents.EVENT_RAID_HORN.value(), SoundCategory.HOSTILE, 1.5F, 1F);
            tell(world, Text.translatable("dungeon.mimod.wave", number, WAVES.size()).formatted(Formatting.RED));
        }

        private void finish(ServerWorld world) {
            BlockPos at = pos;
            tell(world, Text.translatable("dungeon.mimod.cleared").formatted(Formatting.GOLD));
            world.setBlockState(at, Blocks.CHEST.getDefaultState());
            LootableInventory.setLootTable(world, world.random, at, LOOT);
            ExperienceOrbEntity.spawn(world, at.up().toCenterPos(), 60);
            world.playSound(null, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1F, 1F);
        }

        private void tell(ServerWorld world, Text text) {
            for (PlayerEntity player : world.getPlayers(p -> p.squaredDistanceTo(pos.toCenterPos()) < 32 * 32)) player.sendMessage(text, false);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            nbt.putInt("Wave", wave);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            wave = nbt.getInt("Wave");
        }
    }

    /** Apunta a la estructura del mod más cercana que aún no se haya buscado (cada uso busca una nueva). */
    public static class ExplorerCompass extends Item {
        public ExplorerCompass(Settings settings) {
            super(settings);
        }

        @Override
        public boolean hasGlint(ItemStack stack) {
            return true;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (world instanceof ServerWorld server) {
                user.getItemCooldownManager().set(this, 60);
                BlockPos found = server.locateStructure(EXPLORABLE, user.getBlockPos(), 64, true);
                if (found == null) {
                    user.sendMessage(Text.translatable("item.mimod.explorer_compass.none").formatted(Formatting.GRAY), true);
                } else {
                    stack.set(DataComponentTypes.LODESTONE_TRACKER, new LodestoneTrackerComponent(Optional.of(GlobalPos.create(world.getRegistryKey(), found)), false));
                    int distance = (int) Math.sqrt(found.getSquaredDistance(user.getBlockPos().withY(found.getY())));
                    user.sendMessage(Text.translatable("item.mimod.explorer_compass.found", distance).formatted(Formatting.AQUA), true);
                }
            }
            return TypedActionResult.success(stack, world.isClient);
        }
    }
}
