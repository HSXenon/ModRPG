package com.mimod.world;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.mob.AbstractPiglinEntity;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.Optional;

/**
 * Los monstruos vanilla (y los mini) se vuelven más duros con los días del mundo: armaduras y armas
 * mejores, encantadas desde cierto punto, y más vida y daño. Se aplica una sola vez por criatura.
 */
public final class MobProgression {
    private MobProgression() {}

    /** Días a partir de los cuales sube el nivel (0 → 5). */
    public static final int[] THRESHOLDS = {5, 15, 30, 50, 80};
    private static final String TAG = "mimod_progressed";
    private static final Identifier MODIFIER = Identifier.of(DragonRealmMod.MOD_ID, "progression");

    private static final Item[][] HELMETS = {
            {Items.LEATHER_HELMET, Items.GOLDEN_HELMET}, {Items.CHAINMAIL_HELMET, Items.IRON_HELMET},
            {Items.IRON_HELMET, Items.DIAMOND_HELMET}, {Items.DIAMOND_HELMET}, {Items.DIAMOND_HELMET, Items.NETHERITE_HELMET}};
    private static final Item[][] CHESTS = {
            {Items.LEATHER_CHESTPLATE, Items.GOLDEN_CHESTPLATE}, {Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE},
            {Items.IRON_CHESTPLATE, Items.DIAMOND_CHESTPLATE}, {Items.DIAMOND_CHESTPLATE}, {Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE}};
    private static final Item[][] LEGS = {
            {Items.LEATHER_LEGGINGS, Items.GOLDEN_LEGGINGS}, {Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS},
            {Items.IRON_LEGGINGS, Items.DIAMOND_LEGGINGS}, {Items.DIAMOND_LEGGINGS}, {Items.DIAMOND_LEGGINGS, Items.NETHERITE_LEGGINGS}};
    private static final Item[][] BOOTS = {
            {Items.LEATHER_BOOTS, Items.GOLDEN_BOOTS}, {Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS},
            {Items.IRON_BOOTS, Items.DIAMOND_BOOTS}, {Items.DIAMOND_BOOTS}, {Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS}};
    private static final Item[][] WEAPONS = {
            {Items.STONE_SWORD, Items.STONE_AXE}, {Items.IRON_SWORD, Items.IRON_SHOVEL},
            {Items.IRON_SWORD, Items.IRON_AXE}, {Items.DIAMOND_SWORD, Items.DIAMOND_AXE}, {Items.DIAMOND_SWORD, Items.NETHERITE_SWORD}};

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof HostileEntity mob && applies(mob) && mob.addCommandTag(TAG)) {
                apply(mob, tier(world), world);
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> lastDay = -1);
        // Aviso en el chat cuando cambia el nivel de dificultad de los monstruos.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            long day = server.getOverworld().getTimeOfDay() / 24000L;
            if (day == lastDay) return;
            net.minecraft.text.Text message = lastDay < 0 ? null : announcement(lastDay, day);
            lastDay = day;
            if (message != null) server.getPlayerManager().broadcast(message, false);
        });
    }

    private static long lastDay = -1;

    /** Mensaje del chat al pasar del día {@code from} al {@code to}, o null si el nivel no cambia. */
    public static net.minecraft.text.Text announcement(long from, long to) {
        int before = tierForDay(from), after = tierForDay(to);
        if (before == after) return null;
        return net.minecraft.text.Text.translatable(after > before ? "progression.mimod.harder" : "progression.mimod.easier", after, THRESHOLDS.length)
                .formatted(after > before ? net.minecraft.util.Formatting.RED : net.minecraft.util.Formatting.GREEN);
    }

    /** Monstruos vanilla y los mini; sin jefes. */
    private static boolean applies(HostileEntity mob) {
        String ns = Registries.ENTITY_TYPE.getId(mob.getType()).getNamespace();
        boolean mini = Registries.ENTITY_TYPE.getId(mob.getType()).getPath().startsWith("mini_");
        return (ns.equals("minecraft") || mini)
                && !(mob instanceof WitherEntity || mob instanceof WardenEntity || mob instanceof ElderGuardianEntity);
    }

    /** Nivel según los días del mundo normal (cuenta igual en todas las dimensiones). */
    public static int tier(ServerWorld world) {
        return tierForDay(world.getServer().getOverworld().getTimeOfDay() / 24000L);
    }

    public static int tierForDay(long day) {
        int tier = 0;
        for (int threshold : THRESHOLDS) if (day >= threshold) tier++;
        return tier;
    }

    public static void apply(HostileEntity mob, int tier, ServerWorld world) {
        if (tier <= 0) return;
        Random random = mob.getRandom();
        // Todos: +10 % de vida y daño por nivel.
        var health = mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (health != null && health.getModifier(MODIFIER) == null) {
            health.addPersistentModifier(new EntityAttributeModifier(MODIFIER, 0.1 * tier, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            mob.setHealth(mob.getMaxHealth());
        }
        var damage = mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (damage != null && damage.getModifier(MODIFIER) == null) {
            damage.addPersistentModifier(new EntityAttributeModifier(MODIFIER, 0.1 * tier, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }

        boolean wearsArmor = mob instanceof ZombieEntity || mob instanceof AbstractSkeletonEntity || mob instanceof AbstractPiglinEntity;
        if (!wearsArmor || random.nextFloat() > Math.min(0.9f, 0.15f + 0.15f * tier)) return;
        float pieceChance = 0.4f + 0.1f * tier;
        int i = tier - 1;
        equip(mob, EquipmentSlot.HEAD, HELMETS[i], pieceChance, tier, world);
        equip(mob, EquipmentSlot.CHEST, CHESTS[i], pieceChance, tier, world);
        equip(mob, EquipmentSlot.LEGS, LEGS[i], pieceChance, tier, world);
        equip(mob, EquipmentSlot.FEET, BOOTS[i], pieceChance, tier, world);
        if (mob instanceof ZombieEntity && !(mob instanceof DrownedEntity)) {
            equip(mob, EquipmentSlot.MAINHAND, WEAPONS[i], 0.5f + 0.1f * tier, tier, world);
        } else if (mob instanceof AbstractSkeletonEntity && tier >= 3 && mob.getMainHandStack().isOf(Items.BOW)) {
            enchant(mob.getMainHandStack(), tier, random, world);
        }
    }

    private static void equip(HostileEntity mob, EquipmentSlot slot, Item[] options, float chance, int tier, ServerWorld world) {
        Random random = mob.getRandom();
        if (random.nextFloat() > chance) return;
        ItemStack stack = new ItemStack(options[random.nextInt(options.length)]);
        if (tier >= 3 && random.nextFloat() < 0.25f * (tier - 2)) stack = enchant(stack, tier, random, world);
        mob.equipStack(slot, stack);
        mob.setEquipmentDropChance(slot, 0.02f);
    }

    private static ItemStack enchant(ItemStack stack, int tier, Random random, ServerWorld world) {
        return net.minecraft.enchantment.EnchantmentHelper.enchant(random, stack, 5 + 5 * tier, world.getRegistryManager(), Optional.empty());
    }
}
