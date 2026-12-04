package com.mimod.test;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.ModEntities;
import com.mimod.entity.VoidBisonEntity;
import com.mimod.entity.CrystalHareEntity;
import com.mimod.item.ModItems;
import com.mimod.portal.ModPortals;
import com.mimod.portal.PortalLink;
import com.mimod.realm.RealmState;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;

import java.util.List;
import java.util.UUID;
import java.util.Set;

public class ModGameTests implements FabricGameTest {

    // ------------------------------------------------------------------ portales

    /** Construye un marco vertical (eje X) de 4 x 5 con interior 2 x 3; devuelve la posición relativa del bloque inferior. */
    private static BlockPos buildFrame(TestContext ctx, Block frame) {
        for (int x = 0; x <= 3; x++) {
            for (int y = 1; y <= 5; y++) {
                boolean interior = x >= 1 && x <= 2 && y >= 2 && y <= 4;
                ctx.setBlockState(new BlockPos(x, y, 1), interior ? Blocks.AIR : frame);
            }
        }
        return new BlockPos(1, 1, 1);
    }

    private static void assertInteriorIs(TestContext ctx, Block block) {
        for (int x = 1; x <= 2; x++) for (int y = 2; y <= 4; y++) ctx.expectBlock(block, new BlockPos(x, y, 1));
    }

    private static void ignite(TestContext ctx, PortalLink link, BlockPos relFrame, boolean expected) {
        boolean lit = link.tryIgnite(ctx.getWorld(), ctx.getAbsolutePos(relFrame), Direction.UP);
        ctx.assertTrue(lit == expected, "tryIgnite devolvió " + lit + ", se esperaba " + expected);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void voidPortalLightsWithCryingObsidianFrame(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, true);
        assertInteriorIs(ctx, ModBlocks.VOID_PORTAL);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonPortalLightsWithEndStoneFrame(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, Blocks.END_STONE);
        ignite(ctx, ModPortals.DRAGON_REALM, bottom, true);
        assertInteriorIs(ctx, ModBlocks.DRAGON_PORTAL);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void portalDoesNotLightWithWrongFrameOrGap(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.DRAGON_REALM, bottom, false); // marco de otro portal
        ctx.setBlockState(new BlockPos(3, 3, 1), Blocks.AIR); // hueco en el marco
        ignite(ctx, ModPortals.VOID_LANDS, bottom, false);
        assertInteriorIs(ctx, Blocks.AIR);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void portalCollapsesWhenFrameBreaks(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, true);
        ctx.setBlockState(new BlockPos(0, 3, 1), Blocks.AIR);
        ctx.runAtTick(2, () -> {
            assertInteriorIs(ctx, Blocks.AIR);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void portalTeleportsEntityToVoidLandsHub(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, true);
        PigEntity pig = ctx.spawnEntity(EntityType.PIG, new BlockPos(1, 2, 1));
        ServerWorld voidLands = ctx.getWorld().getServer().getWorld(DragonRealmMod.VOID_LANDS);
        ctx.assertTrue(voidLands != null, "No existe la dimensión mimod:void_lands");
        ctx.addInstantFinalTask(() -> {
            ctx.assertTrue(pig.isRemoved(), "El cerdo sigue en el overworld");
            RealmState state = RealmState.get(ctx.getWorld().getServer());
            int y = state.getHubY(DragonRealmMod.VOID_LANDS);
            ctx.assertTrue(voidLands.getBlockState(new BlockPos(0, y, 4)).isOf(ModBlocks.VOID_PORTAL), "Falta el portal de vuelta en el hub");
            ctx.assertTrue(voidLands.getBlockState(new BlockPos(0, y - 1, 0)).isOf(ModBlocks.VOID_STONE_BRICKS), "Falta el suelo del hub");
            List<PigEntity> arrived = voidLands.getEntitiesByType(EntityType.PIG, new Box(new BlockPos(0, y, 0)).expand(4), p -> true);
            ctx.assertTrue(!arrived.isEmpty(), "El cerdo no llegó al hub de las Tierras del Vacío");
        });
    }

    // ------------------------------------------------------------------ dimensión

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void voidLandsHasThreeBiomesAndOwnBlocks(TestContext ctx) {
        ServerWorld world = ctx.getWorld().getServer().getWorld(DragonRealmMod.VOID_LANDS);
        ctx.assertTrue(world != null, "No existe la dimensión mimod:void_lands");

        Set<String> expected = Set.of("mimod:void_forest", "mimod:ashen_wastes", "mimod:crystal_fields");
        Set<String> actual = new java.util.HashSet<>();
        world.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes()
                .forEach(b -> actual.add(b.getKey().orElseThrow().getValue().toString()));
        ctx.assertTrue(actual.equals(expected), "Biomas: " + actual);

        for (String id : expected) {
            RegistryKey<Biome> key = RegistryKey.of(RegistryKeys.BIOME, Identifier.of(id));
            var found = world.locateBiome(b -> b.matchesKey(key), BlockPos.ORIGIN, 4000, 32, 64);
            ctx.assertTrue(found != null, "No se encuentra el bioma " + id + " en 4000 bloques");
        }

        // La superficie de un chunk generado solo usa bloques del mod (o aire/roca madre).
        world.getChunk(0, 0);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int top = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                Identifier id = Registries.BLOCK.getId(world.getBlockState(new BlockPos(x, top, z)).getBlock());
                ctx.assertTrue(id.getNamespace().equals("mimod") || Set.of("bedrock", "chest", "ladder", "spawner").contains(id.getPath()),
                        "Bloque vanilla en la superficie: " + id + " en " + x + "," + top + "," + z);
            }
        }
        ctx.complete();
    }

    // ------------------------------------------------------------------ criaturas

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void allModCreaturesSpawnAndSurvive(TestContext ctx) {
        List<EntityType<? extends MobEntity>> types = List.of(ModEntities.DRAGON_KNIGHT, ModEntities.VOID_SORCERER,
                ModEntities.VOID_WYVERN, ModEntities.VOID_TITAN, ModEntities.VOID_WATCHER, ModEntities.ABYSSAL_DRAGON,
                ModEntities.VOID_CROSSBOWMAN, ModEntities.CRYSTAL_STALKER, ModEntities.LOST_MINER, ModEntities.MINE_WEAVER,
                ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME, ModEntities.VOID_BISON, ModEntities.ASH_FOWL, ModEntities.CRYSTAL_HARE);
        List<MobEntity> mobs = types.stream().map(t -> (MobEntity) ctx.spawnMob(t, new BlockPos(2, 2, 2))).toList();
        ctx.runAtTick(60, () -> {
            for (MobEntity mob : mobs) ctx.assertTrue(mob.isAlive(), mob.getType() + " murió o desapareció");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void faunaBreedsItsOwnSpecies(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        VoidBisonEntity bison = ModEntities.VOID_BISON.create(world);
        CrystalHareEntity hare = ModEntities.CRYSTAL_HARE.create(world);
        ctx.assertTrue(bison.createChild(world, bison) instanceof VoidBisonEntity, "La cría de bisonte no es un bisonte");
        ctx.assertTrue(hare.createChild(world, hare) instanceof CrystalHareEntity, "La cría de liebre no es una liebre");
        ctx.assertTrue(ModEntities.ASH_FOWL.create(world).createChild(world, null).getType() == ModEntities.ASH_FOWL, "La cría de ave no es un ave");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void killingActiveBossAdvancesProgression(TestContext ctx) {
        var server = ctx.getWorld().getServer();
        ServerWorld world = server.getWorld(DragonRealmMod.VOID_LANDS);
        RealmState state = RealmState.get(server);
        int stageBefore = state.getStage();
        state.setStage(RealmState.STAGE_KNIGHT);

        var knight = ModEntities.DRAGON_KNIGHT.create(world);
        world.setChunkForced(0, 0, true); // para que el caballero haga su animación de muerte
        knight.refreshPositionAndAngles(0.5, world.getTopY(Heightmap.Type.MOTION_BLOCKING, 0, 0) + 1, 0.5, 0, 0);
        world.spawnEntity(knight);
        state.setActiveBoss(knight.getUuid(), world.getTime());
        knight.kill();

        // En un mundo nuevo el chunk tarda en estar listo para procesar entidades: se reintenta cada tick.
        ctx.addInstantFinalTask(() -> {
            ctx.assertTrue(state.getStage() == RealmState.STAGE_SORCERER, "Etapa tras matar al caballero: " + state.getStage());
            ctx.assertTrue(state.getActiveBoss() == null, "El jefe sigue marcado como activo");
            state.setStage(stageBefore);
            world.setChunkForced(0, 0, false);
        });
    }

    // ------------------------------------------------------------------ equipo

    private static float healthLost(TestContext ctx, boolean voidArmor, EntityType<? extends LivingEntity> attackerType) {
        ZombieEntity target = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        if (voidArmor) {
            target.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.VOID_HELMET));
            target.equipStack(EquipmentSlot.CHEST, new ItemStack(ModItems.VOID_CHESTPLATE));
            target.equipStack(EquipmentSlot.LEGS, new ItemStack(ModItems.VOID_LEGGINGS));
            target.equipStack(EquipmentSlot.FEET, new ItemStack(ModItems.VOID_BOOTS));
        }
        LivingEntity attacker = (LivingEntity) attackerType.create(ctx.getWorld());
        float before = target.getHealth();
        target.damage(ctx.getWorld().getDamageSources().mobAttack(attacker), 10.0F);
        return before - target.getHealth();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void voidArmorReducesOnlyModEnemyDamage(TestContext ctx) {
        float fromKnight = healthLost(ctx, true, ModEntities.DRAGON_KNIGHT);
        float fromZombie = healthLost(ctx, true, EntityType.ZOMBIE);
        float knightNoArmor = healthLost(ctx, false, ModEntities.DRAGON_KNIGHT);
        float zombieNoArmor = healthLost(ctx, false, EntityType.ZOMBIE);
        ctx.assertTrue(Math.abs(fromKnight - fromZombie * 0.6F) < 0.01F,
                "Con armadura: caballero " + fromKnight + " vs zombi " + fromZombie + " (esperado 60 %)");
        ctx.assertTrue(Math.abs(knightNoArmor - zombieNoArmor) < 0.01F, "Sin armadura el daño debe ser igual");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void voidGearSitsBetweenDiamondAndNetherite(TestContext ctx) {
        ctx.assertTrue(attack(ModItems.VOID_SWORD) > attack(net.minecraft.item.Items.DIAMOND_SWORD)
                && attack(ModItems.VOID_SWORD) < attack(net.minecraft.item.Items.NETHERITE_SWORD), "Daño de la espada del vacío");
        ctx.assertTrue(attack(ModItems.WITHER_SWORD) == 7.0, "Daño de la espada del Wither: " + attack(ModItems.WITHER_SWORD));
        ctx.assertTrue(attack(ModItems.DRAGON_SWORD) == 9.0, "Daño de la espada del dragón: " + attack(ModItems.DRAGON_SWORD));
        int voidDurability = new ItemStack(ModItems.VOID_CHESTPLATE).getMaxDamage();
        ctx.assertTrue(voidDurability > new ItemStack(net.minecraft.item.Items.DIAMOND_CHESTPLATE).getMaxDamage()
                && voidDurability < new ItemStack(net.minecraft.item.Items.NETHERITE_CHESTPLATE).getMaxDamage(), "Durabilidad de la pechera");
        ctx.complete();
    }

    private static float hitWith(TestContext ctx, EntityType<? extends LivingEntity> targetType, Item weapon) {
        LivingEntity target = ctx.spawnEntity(targetType, new BlockPos(1, 2, 1));
        ZombieEntity attacker = EntityType.ZOMBIE.create(ctx.getWorld());
        attacker.equipStack(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        float before = target.getHealth();
        target.damage(ctx.getWorld().getDamageSources().mobAttack(attacker), 10.0F);
        return before - target.getHealth();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonSwordHitsRealmEnemiesHarder(TestContext ctx) {
        float knight = hitWith(ctx, ModEntities.DRAGON_KNIGHT, ModItems.DRAGON_SWORD);
        float knightPlain = hitWith(ctx, ModEntities.DRAGON_KNIGHT, ModItems.WITHER_SWORD);
        float zombie = hitWith(ctx, EntityType.ZOMBIE, ModItems.DRAGON_SWORD);
        float zombiePlain = hitWith(ctx, EntityType.ZOMBIE, ModItems.WITHER_SWORD);
        ctx.assertTrue(knightPlain > 0 && Math.abs(knight - knightPlain * 1.3F) < 0.01F,
                "Caballero: " + knight + " vs " + knightPlain + " (esperado +30 %)");
        ctx.assertTrue(Math.abs(zombie - zombiePlain) < 0.01F, "Sin bonus contra mobs normales: " + zombie + " vs " + zombiePlain);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void enderDragonDropsOneHeart(TestContext ctx) {
        var dragon = ctx.spawnEntity(EntityType.ENDER_DRAGON, new BlockPos(1, 2, 1));
        dragon.remove(net.minecraft.entity.Entity.RemovalReason.KILLED);
        int hearts = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                        new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(16), e -> e.getStack().isOf(ModItems.DRAGON_HEART))
                .stream().mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(hearts == 1, "Corazones soltados: " + hearts);
        ctx.complete();
    }

    /**
     * Jugador de prueba en supervivencia, encima de (1, y, 1) mirando hacia abajo. El de vanilla
     * (createMockCreativeServerPlayerInWorld) siempre dice ser creativo. Hay que quitarlo con {@link #removePlayer}.
     */
    private static ServerPlayerEntity survivalPlayer(TestContext ctx, double y) {
        ServerWorld world = ctx.getWorld();
        var data = ConnectedClientData.createDefault(new GameProfile(UUID.randomUUID(), "test-survival-player"), false);
        ServerPlayerEntity player = new ServerPlayerEntity(world.getServer(), world, data.gameProfile(), data.syncedOptions());
        ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        world.getServer().getPlayerManager().onPlayerConnect(connection, player, data);
        player.changeGameMode(GameMode.SURVIVAL);
        Vec3d pos = ctx.getAbsolute(new Vec3d(1.5, y, 1.5));
        player.teleport(world, pos.x, pos.y, pos.z, 0, 90);
        return player;
    }

    private static void removePlayer(TestContext ctx, ServerPlayerEntity player) {
        ctx.getWorld().getServer().getPlayerManager().remove(player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hammerBreaks3x3UnlessSneaking(TestContext ctx) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
            ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        }
        ctx.setBlockState(new BlockPos(0, 1, 0), Blocks.DIRT);  // no es de pico: no se rompe
        var player = survivalPlayer(ctx, 3.0);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(ModItems.HAMMERS.get(2))); // hierro
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 1, 1)));
        int broken = 0;
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) if (ctx.getBlockState(new BlockPos(x, 1, z)).isAir()) broken++;
        ctx.assertTrue(broken == 8 && ctx.getBlockState(new BlockPos(0, 1, 0)).isOf(Blocks.DIRT), "Bloques rotos con el mazo: " + broken);
        ctx.assertTrue(player.getMainHandStack().getDamage() == 8, "Desgaste del mazo: " + player.getMainHandStack().getDamage());

        player.setSneaking(true);
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 0, 1)));
        ctx.assertTrue(ctx.getBlockState(new BlockPos(1, 0, 1)).isAir() && ctx.getBlockState(new BlockPos(0, 0, 1)).isOf(Blocks.STONE),
                "Agachado solo debe romper 1 bloque");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hammersExistForEveryMaterial(TestContext ctx) {
        ctx.assertTrue(ModItems.HAMMERS.size() == 9, "Mazos: " + ModItems.HAMMERS.size());
        var recipes = ctx.getWorld().getRecipeManager();
        for (Item hammer : ModItems.HAMMERS) {
            ctx.assertTrue(recipes.get(Registries.ITEM.getId(hammer)).isPresent(), "Falta la receta de " + hammer);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void watcherGazeAppliesFatigueAndSlowness(TestContext ctx) {
        var watcher = ctx.spawnMob(ModEntities.VOID_WATCHER, new BlockPos(1, 2, 4));
        var player = survivalPlayer(ctx, 2.0);
        player.setPitch(0);
        ctx.addInstantFinalTask(() -> {
            var fatigue = player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.MINING_FATIGUE);
            var slowness = player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS);
            ctx.assertTrue(fatigue != null && fatigue.getDuration() > 20 * 25 && fatigue.getAmplifier() == 0, "Fatiga minera: " + fatigue);
            ctx.assertTrue(slowness != null && slowness.getDuration() <= 20 * 10 && slowness.getAmplifier() == 0, "Lentitud I: " + slowness);
            ctx.assertTrue(watcher.isAlive(), "El vigía murió");
            removePlayer(ctx, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crossbowmenNeverDropTheirCrossbow(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        int enchanted = 0, total = 40;
        for (int i = 0; i < total; i++) {
            var type = i % 2 == 0 ? ModEntities.VOID_CROSSBOWMAN : ModEntities.CRYSTAL_STALKER;
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), net.minecraft.entity.SpawnReason.NATURAL, null);
            ItemStack weapon = mob.getMainHandStack();
            ctx.assertTrue(weapon.isOf(net.minecraft.item.Items.CROSSBOW), type + " sin ballesta: " + weapon);
            if (weapon.hasEnchantments()) enchanted++;
            mob.kill();
        }
        ctx.assertTrue(enchanted > 2 && enchanted < 30, "Ballestas encantadas: " + enchanted + "/" + total);
        ItemStack stalkerArrow = ModEntities.CRYSTAL_STALKER.create(world).getProjectileType(new ItemStack(net.minecraft.item.Items.CROSSBOW));
        ctx.assertTrue(stalkerArrow.isOf(net.minecraft.item.Items.TIPPED_ARROW), "El acechador debe disparar flechas de veneno: " + stalkerArrow);
        ctx.runAtTick(2, () -> {
            var drops = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> e.getStack().isOf(net.minecraft.item.Items.CROSSBOW));
            ctx.assertTrue(drops.isEmpty(), "Soltaron " + drops.size() + " ballestas");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineMobsOnlySpawnInsideMineshafts(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
        for (var type : List.of(ModEntities.LOST_MINER, ModEntities.MINE_WEAVER, ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME)) {
            ctx.assertTrue(!net.minecraft.entity.SpawnRestriction.canSpawn(type, world, net.minecraft.entity.SpawnReason.NATURAL, pos, world.random),
                    type + " puede aparecer fuera de una mina");
            ctx.assertTrue(world.getBiome(pos).value().getSpawnSettings().getSpawnEntries(net.minecraft.entity.SpawnGroup.MONSTER)
                    .getEntries().stream().anyMatch(e -> e.type == type), type + " no está en los biomas del mundo normal");
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenDropsExactlyOneIngot(TestContext ctx) {
        for (int i = 0; i < 20; i++) {
            int ingots = loot(ctx, EntityType.WARDEN).stream().filter(s -> s.isOf(ModItems.WARDEN_INGOT)).mapToInt(ItemStack::getCount).sum();
            ctx.assertTrue(ingots == 1, "Lingotes del Warden: " + ingots);
        }
        ctx.assertTrue(attack(ModItems.WARDEN_SWORD) == 10.0, "Daño de la espada del Warden: " + attack(ModItems.WARDEN_SWORD));
        var recipes = ctx.getWorld().getRecipeManager();
        for (String piece : List.of("helmet", "chestplate", "leggings", "boots", "sword")) {
            ctx.assertTrue(recipes.get(Identifier.of(DragonRealmMod.MOD_ID, "warden_" + piece)).isPresent(), "Falta la receta warden_" + piece);
        }
        ctx.complete();
    }

    /**
     * El servidor de pruebas crea el mundo con las estructuras desactivadas, así que no se puede usar /locate:
     * se comprueba que cada estructura tiene plantilla, colocación en las Tierras del Vacío y que en su
     * chunk de inicio de la región (0, 0) se genera con los biomas reales.
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void structuresGenerateInVoidLands(TestContext ctx) {
        ServerWorld voidLands = ctx.getWorld().getServer().getWorld(DragonRealmMod.VOID_LANDS);
        var structures = voidLands.getRegistryManager().get(RegistryKeys.STRUCTURE);
        var chunkManager = voidLands.getChunkManager();
        var generator = chunkManager.getChunkGenerator();
        var calculator = chunkManager.getStructurePlacementCalculator();
        for (String name : List.of("void_ruins", "void_watchtower")) {
            Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
            ctx.assertTrue(voidLands.getStructureTemplateManager().getTemplate(id).isPresent(), "Falta la plantilla " + id);
            var entry = structures.getEntry(RegistryKey.of(RegistryKeys.STRUCTURE, id)).orElseThrow();
            var placements = calculator.getPlacements(entry);
            ctx.assertTrue(placements.size() == 1, "Sin colocación en las Tierras del Vacío: " + id);
            var placement = (net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement) placements.get(0);
            var startChunk = placement.getStartChunk(calculator.getStructureSeed(), 0, 0);
            ctx.assertTrue(placement.shouldGenerate(calculator, startChunk.x, startChunk.z), "La región (0, 0) no tiene inicio de " + id);
            var start = entry.value().createStructureStart(voidLands.getRegistryManager(), generator, generator.getBiomeSource(),
                    chunkManager.getNoiseConfig(), voidLands.getStructureTemplateManager(), voidLands.getSeed(), startChunk, 0,
                    voidLands, b -> entry.value().getValidBiomes().contains(b));
            ctx.assertTrue(start.hasChildren(), id + " no se genera en " + startChunk);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chestArmorIsRarerTheBetterItIs(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        var table = world.getServer().getReloadableRegistries().getLootTable(
                RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/void_ruins")));
        var params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, net.minecraft.util.math.Vec3d.ZERO).build(LootContextTypes.CHEST);
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (int i = 0; i < 3000; i++) {
            for (ItemStack stack : table.generateLoot(params)) {
                String path = Registries.ITEM.getId(stack.getItem()).getPath();
                if (stack.getItem() instanceof net.minecraft.item.ArmorItem) counts.merge(path.substring(0, path.indexOf('_')), 1, Integer::sum);
            }
        }
        List<String> order = List.of("leather", "chainmail", "iron", "golden", "diamond", "void", "netherite");
        for (int i = 1; i < order.size(); i++) {
            ctx.assertTrue(counts.getOrDefault(order.get(i - 1), 0) > counts.getOrDefault(order.get(i), 0), "Rareza de armaduras: " + counts);
        }
        ctx.assertTrue(counts.getOrDefault("netherite", 0) > 0, "Nunca sale netherita: " + counts);
        ctx.complete();
    }

    private static double attack(Item item) {
        // Daño base del jugador (1) + modificadores de daño de ataque del objeto.
        return 1.0 + item.getComponents().getOrDefault(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS,
                        net.minecraft.component.type.AttributeModifiersComponent.DEFAULT).modifiers().stream()
                .filter(e -> e.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE))
                .mapToDouble(e -> e.modifier().value()).sum();
    }

    private static List<ItemStack> loot(TestContext ctx, EntityType<?> type) {
        ServerWorld world = ctx.getWorld();
        var entity = type.create(world);
        entity.refreshPositionAndAngles(ctx.getAbsolutePos(BlockPos.ORIGIN), 0, 0);
        DamageSource source = world.getDamageSources().generic();
        var params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.THIS_ENTITY, entity)
                .add(LootContextParameters.ORIGIN, entity.getPos())
                .add(LootContextParameters.DAMAGE_SOURCE, source)
                .build(LootContextTypes.ENTITY);
        return world.getServer().getReloadableRegistries().getLootTable(type.getLootTableId()).generateLoot(params);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bossesDropTheirMaterials(TestContext ctx) {
        ctx.assertTrue(loot(ctx, EntityType.WITHER).stream().anyMatch(s -> s.isOf(ModItems.WITHER_ESSENCE)), "El Wither no suelta esencia");
        ctx.assertTrue(loot(ctx, ModEntities.VOID_SORCERER).stream().anyMatch(s -> s.isOf(ModItems.VOID_SHARD)), "El hechicero no suelta fragmentos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void recipesAreLoaded(TestContext ctx) {
        var recipes = ctx.getWorld().getRecipeManager();
        for (String name : List.of("void_sword", "void_axe", "void_pickaxe", "void_helmet", "void_chestplate",
                "void_leggings", "void_boots", "wither_sword", "void_planks", "void_stone_bricks", "dragon_sword", "draconic_obsidian")) {
            ctx.assertTrue(recipes.get(Identifier.of(DragonRealmMod.MOD_ID, name)).isPresent(), "Falta la receta " + name);
        }
        var frame = recipes.get(Identifier.of(DragonRealmMod.MOD_ID, "draconic_obsidian")).orElseThrow().value()
                .getResult(ctx.getWorld().getRegistryManager());
        ctx.assertTrue(frame.isOf(ModBlocks.DRACONIC_OBSIDIAN.asItem()) && frame.getCount() == 5, "El corazón debe dar 5 bloques: " + frame);
        ctx.complete();
    }
}
