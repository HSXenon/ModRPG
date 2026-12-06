package com.mimod.item;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;

/** Mazo: mina como un pico, pero rompe un área de 3x3 en el plano de la cara golpeada (agachado: solo 1 bloque). */
public class HammerItem extends MiningToolItem {
    private static boolean breakingArea = false;
    private static Direction hitFace = Direction.UP;

    public HammerItem(ToolMaterial material, Settings settings) {
        super(material, BlockTags.PICKAXE_MINEABLE, settings.attributeModifiers(createAttributeModifiers(material, 5.0F, -3.2F)));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.hammer").formatted(Formatting.GRAY));
        super.appendTooltip(stack, context, tooltip, type);
    }

    public static void registerAreaMining() {
        // La cara golpeada se mira antes de romper (después el rayo atravesaría el hueco).
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!breakingArea && areaTool(player.getMainHandStack())) {
                HitResult hit = player.raycast(player.getBlockInteractionRange() + 1, 0, false);
                hitFace = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                        ? blockHit.getSide() : Direction.getEntityFacingOrder(player)[0];
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (breakingArea || player.isSneaking() || !(player instanceof ServerPlayerEntity serverPlayer)) return;
            if (!areaTool(player.getMainHandStack())) return;
            breakingArea = true;
            try {
                for (BlockPos target : area(pos, hitFace.getAxis())) {
                    if (!target.equals(pos) && canAreaBreak(world, serverPlayer, target, state)) {
                        serverPlayer.interactionManager.tryBreakBlock(target.toImmutable());
                    }
                }
            } finally {
                breakingArea = false;
            }
        });
    }

    /** Mazos y herramientas de gema que rompen 3x3 (pico de resonita y palas). */
    private static boolean areaTool(ItemStack stack) {
        return stack.getItem() instanceof HammerItem || GemTools.isAreaTool(stack);
    }

    /** Los 9 bloques del plano perpendicular al eje de la cara golpeada. */
    public static Iterable<BlockPos> area(BlockPos center, Direction.Axis axis) {
        return switch (axis) {
            case X -> BlockPos.iterate(center.add(0, -1, -1), center.add(0, 1, 1));
            case Y -> BlockPos.iterate(center.add(-1, 0, -1), center.add(1, 0, 1));
            case Z -> BlockPos.iterate(center.add(-1, -1, 0), center.add(1, 1, 0));
        };
    }

    /** Solo bloques que el mazo mina bien y que no sean mucho más duros que el del centro (evita romper obsidiana con piedra). */
    private static boolean canAreaBreak(World world, ServerPlayerEntity player, BlockPos pos, BlockState center) {
        ItemStack stack = player.getMainHandStack();
        if (!areaTool(stack)) return false; // se rompió a mitad
        BlockState state = world.getBlockState(pos);
        float hardness = state.getHardness(world, pos);
        return !state.isAir() && hardness >= 0 && stack.isSuitableFor(state)
                && hardness <= center.getHardness(world, pos) * 2 + 1;
    }
}
