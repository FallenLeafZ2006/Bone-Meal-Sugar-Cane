package com.example.bonemealsugarcane;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class BoneMealSugarCaneMod implements ModInitializer {
    
    public static final String MOD_ID = "bonemealsugarcane";

    @Override
    public void onInitialize() {
        registerPlayerInteraction();
        registerDispenserBehavior();
    }

    private void registerPlayerInteraction() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!(world instanceof ServerLevel serverLevel)) {
                return InteractionResult.PASS;
            }

            if (hand != InteractionHand.MAIN_HAND) {
                return InteractionResult.PASS;
            }

            if (!player.getItemInHand(hand).is(Items.BONE_MEAL)) {
                return InteractionResult.PASS;
            }

            BlockPos clickedPos = hitResult.getBlockPos();
            BlockState clickedState = world.getBlockState(clickedPos);

            if (!clickedState.is(Blocks.SUGAR_CANE)) {
                return InteractionResult.PASS;
            }

            if (!tryGrowSugarCane(world, clickedPos)) {
                return InteractionResult.PASS;
            }

            if (!player.isCreative()) {
                player.getItemInHand(hand).shrink(1);
            }

            serverLevel.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                clickedPos.getX() + 0.5,
                clickedPos.getY() + 0.5,
                clickedPos.getZ() + 0.5,
                15,
                0.5, 0.5, 0.5,
                0.0
            );

            return InteractionResult.SUCCESS;
        });
    }

    private void registerDispenserBehavior() {
        DispenseItemBehavior originalBoneMealBehavior = DispenserBlock.DISPENSER_REGISTRY.get(Items.BONE_MEAL);

        DispenserBlock.registerBehavior(Items.BONE_MEAL, new DispenseItemBehavior() {
            @Override
            public ItemStack dispense(net.minecraft.core.dispenser.BlockSource source, ItemStack stack) {
                // Mojang Mappings: BlockSource is a record, use level()/state()/pos()
                Level level = source.level();
                BlockState state = source.state();
                BlockPos pos = source.pos();
                
                Direction direction = state.getValue(DispenserBlock.FACING);
                BlockPos targetPos = pos.relative(direction);
                BlockState targetState = level.getBlockState(targetPos);

                if (!targetState.is(Blocks.SUGAR_CANE)) {
                    if (originalBoneMealBehavior != null) {
                        return originalBoneMealBehavior.dispense(source, stack);
                    }
                    return stack;
                }

                if (!(level instanceof ServerLevel serverLevel)) {
                    return stack;
                }

                if (!tryGrowSugarCane(level, targetPos)) {
                    if (originalBoneMealBehavior != null) {
                        return originalBoneMealBehavior.dispense(source, stack);
                    }
                    return stack;
                }

                stack.shrink(1);

                serverLevel.sendParticles(
                    ParticleTypes.HAPPY_VILLAGER,
                    targetPos.getX() + 0.5,
                    targetPos.getY() + 0.5,
                    targetPos.getZ() + 0.5,
                    15,
                    0.5, 0.5, 0.5,
                    0.0
                );

                return stack;
            }
        });
    }

    private boolean tryGrowSugarCane(Level level, BlockPos clickedPos) {
        BlockPos topPos = clickedPos;
        while (level.getBlockState(topPos.above()).is(Blocks.SUGAR_CANE)) {
            topPos = topPos.above();
        }

        int height = topPos.getY() - clickedPos.getY() + 1;
        if (height >= 3) {
            return false;
        }

        BlockPos growPos = topPos.above();

        if (!level.isEmptyBlock(growPos)) {
            return false;
        }

        BlockState newSugarCaneState = Blocks.SUGAR_CANE.defaultBlockState();
        if (!newSugarCaneState.canSurvive(level, growPos)) {
            return false;
        }

        level.setBlock(growPos, newSugarCaneState, 3);
        return true;
    }
}
