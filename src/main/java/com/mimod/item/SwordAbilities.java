package com.mimod.item;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.Map;

/** Habilidad de clic derecho de cada espada (según su material). El enfriamiento baja con la rareza. */
public final class SwordAbilities {
    private SwordAbilities() {}

    public enum Ability {
        DASH(100), WHIRL(160), FRENZY(400), CROSS_CUT(200), INFERNO(240),
        VOID_STEP(160), WITHER_WAVE(240), DRAGON_BREATH(300), SONIC_BOOM(320);

        public final int baseCooldown;

        Ability(int baseCooldown) {
            this.baseCooldown = baseCooldown;
        }

        public Text title() {
            return Text.translatable("ability.mimod." + name().toLowerCase());
        }
    }

    private static final Map<ToolMaterial, Ability> BY_MATERIAL = Map.of(
            ToolMaterials.WOOD, Ability.DASH, ToolMaterials.STONE, Ability.DASH, ToolMaterials.IRON, Ability.WHIRL,
            ToolMaterials.GOLD, Ability.FRENZY, ToolMaterials.DIAMOND, Ability.CROSS_CUT, ToolMaterials.NETHERITE, Ability.INFERNO,
            ModToolMaterials.VOID, Ability.VOID_STEP, ModToolMaterials.WITHER, Ability.WITHER_WAVE,
            ModToolMaterials.DRAGON, Ability.DRAGON_BREATH, ModToolMaterials.WARDEN, Ability.SONIC_BOOM);

    public static Ability of(Item item) {
        return item instanceof SwordItem sword ? BY_MATERIAL.getOrDefault(sword.getMaterial(), Ability.DASH) : null;
    }

    public static int cooldownTicks(ItemStack stack) {
        Ability ability = of(stack.getItem());
        return ability == null ? 0 : Math.round(ability.baseCooldown * CraftRarity.of(stack).cooldownMultiplier);
    }

    static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (hand != Hand.MAIN_HAND || player.isSpectator() || of(stack.getItem()) == null || !CraftRarity.hasAbility(stack)) {
                return TypedActionResult.pass(stack);
            }
            if (player.getItemCooldownManager().isCoolingDown(stack.getItem())) return TypedActionResult.fail(stack);
            if (world instanceof ServerWorld server) activate(server, player, stack);
            return TypedActionResult.success(stack, world.isClient);
        });
    }

    /** Lanza la habilidad y pone el enfriamiento. Público para los tests. */
    public static void activate(ServerWorld world, PlayerEntity player, ItemStack stack) {
        Ability ability = of(stack.getItem());
        if (ability == null) return;
        float damage = (float) player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        Vec3d look = player.getRotationVec(1.0F);
        switch (ability) {
            case DASH -> {
                player.setVelocity(look.x * 1.6, 0.3, look.z * 1.6);
                player.velocityModified = true;
                effects(world, player, ParticleTypes.CLOUD, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
            }
            case WHIRL -> {
                for (LivingEntity e : targets(world, player, 3.5)) e.damage(world.getDamageSources().playerAttack(player), damage * 0.75F);
                effects(world, player, ParticleTypes.SWEEP_ATTACK, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
            }
            case FRENZY -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 160, 1));
                effects(world, player, ParticleTypes.WAX_ON, SoundEvents.ENTITY_PLAYER_LEVELUP);
            }
            case CROSS_CUT -> {
                for (LivingEntity e : targets(world, player, 5)) {
                    Vec3d to = e.getPos().subtract(player.getPos()).normalize();
                    if (to.dotProduct(look) < 0.5) continue;
                    e.damage(world.getDamageSources().playerAttack(player), damage);
                    e.takeKnockback(1.2, -look.x, -look.z);
                }
                effects(world, player, ParticleTypes.CRIT, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG);
            }
            case INFERNO -> {
                for (LivingEntity e : targets(world, player, 4)) {
                    e.setOnFireFor(5);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.5F);
                }
                effects(world, player, ParticleTypes.FLAME, SoundEvents.ITEM_FIRECHARGE_USE);
            }
            case VOID_STEP -> {
                Vec3d eye = player.getEyePos();
                var hit = world.raycast(new RaycastContext(eye, eye.add(look.multiply(8)), RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, player));
                Vec3d dest = hit.getType() == HitResult.Type.MISS ? hit.getPos() : hit.getPos().subtract(look.multiply(0.8));
                effects(world, player, ParticleTypes.PORTAL, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
                player.requestTeleport(dest.x, dest.y - player.getStandingEyeHeight() + 0.2, dest.z);
                player.fallDistance = 0;
                effects(world, player, ParticleTypes.REVERSE_PORTAL, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
            }
            case WITHER_WAVE -> {
                for (LivingEntity e : targets(world, player, 6)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1), player);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.5F);
                }
                effects(world, player, ParticleTypes.SMOKE, SoundEvents.ENTITY_WITHER_SHOOT);
            }
            case DRAGON_BREATH -> {
                for (int i = -2; i <= 2; i++) {
                    Vec3d dir = look.rotateY(i * 0.15F);
                    SmallFireballEntity ball = new SmallFireballEntity(world, player, dir);
                    ball.setPosition(player.getEyePos().add(dir));
                    world.spawnEntity(ball);
                }
                effects(world, player, ParticleTypes.DRAGON_BREATH, SoundEvents.ENTITY_ENDER_DRAGON_SHOOT);
            }
            case SONIC_BOOM -> {
                Vec3d start = player.getEyePos();
                for (int i = 1; i <= 15; i++) {
                    Vec3d p = start.add(look.multiply(i));
                    world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
                Box line = new Box(start, start.add(look.multiply(15))).expand(1.0);
                for (LivingEntity e : targets(world, player, 16)) {
                    if (!line.intersects(e.getBoundingBox())) continue;
                    Vec3d to = e.getBoundingBox().getCenter().subtract(start);
                    if (to.dotProduct(look) <= 0 || to.subtract(look.multiply(to.dotProduct(look))).length() > 1.5) continue;
                    e.damage(world.getDamageSources().sonicBoom(player), damage);
                }
                world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.0F, 1.0F);
            }
        }
        player.getItemCooldownManager().set(stack.getItem(), cooldownTicks(stack));
        player.sendMessage(ability.title().copy().formatted(Formatting.GOLD), true);
    }

    private static List<LivingEntity> targets(ServerWorld world, PlayerEntity player, double radius) {
        return world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(radius),
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity) && !e.isTeammate(player)
                        && !(e instanceof TameableEntity pet && pet.isOwner(player)) && e.squaredDistanceTo(player) <= radius * radius);
    }

    private static void effects(ServerWorld world, Entity player, ParticleEffect particle, SoundEvent sound) {
        world.spawnParticles(particle, player.getX(), player.getBodyY(0.5), player.getZ(), 20, 1.0, 0.5, 1.0, 0.05);
        world.playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 1.0F, 1.0F);
    }
}
