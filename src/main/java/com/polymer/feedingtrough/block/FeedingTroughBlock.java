package com.polymer.feedingtrough.block;

import com.mojang.serialization.MapCodec;
import com.polymer.feedingtrough.DiscountFeedingTroughMod;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.interaction.FeedingSpatulaInteraction;
import com.polymer.feedingtrough.network.TroughNetworking;
import com.polymer.feedingtrough.screen.FeedingTroughScreenHandler;
import com.polymer.feedingtrough.util.BedrockPlayerHelper;
import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class FeedingTroughBlock extends BlockWithEntity implements PolymerTexturedBlock, Waterloggable {
    public static final MapCodec<FeedingTroughBlock> CODEC = createCodec(FeedingTroughBlock::new);
    public static final IntProperty LEVEL = IntProperty.of("level", 0, 4);
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;

    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(0, 0, 0, 2, 2, 2),
            Block.createCuboidShape(14, 0, 0, 16, 2, 2),
            Block.createCuboidShape(14, 0, 14, 16, 2, 16),
            Block.createCuboidShape(0, 0, 14, 2, 2, 16),
            Block.createCuboidShape(0, 2, 0, 16, 3, 16),
            Block.createCuboidShape(0, 3, 0, 1, 9, 16),
            Block.createCuboidShape(15, 3, 0, 16, 9, 16),
            Block.createCuboidShape(1, 3, 0, 15, 9, 1),
            Block.createCuboidShape(1, 3, 15, 15, 9, 16)
    );

    private final BlockState emptyPolymerState;
    private final BlockState halfPolymerState;
    private final BlockState fullPolymerState;

    public FeedingTroughBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(LEVEL, 0)
                .with(WATERLOGGED, false));

        this.emptyPolymerState = PolymerBlockResourceUtils.requestBlock(
                BlockModelType.CACTUS_BLOCK,
                PolymerBlockModel.of(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "block/feeding_trough_empty"))
        );
        this.halfPolymerState = PolymerBlockResourceUtils.requestBlock(
                BlockModelType.CACTUS_BLOCK,
                PolymerBlockModel.of(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "block/feeding_trough_half"))
        );
        this.fullPolymerState = PolymerBlockResourceUtils.requestBlock(
                BlockModelType.CACTUS_BLOCK,
                PolymerBlockModel.of(Identifier.of(DiscountFeedingTroughMod.MOD_ID, "block/feeding_trough_full"))
        );
    }

    /**
     * True when the state is what Bedrock / vanilla-protocol viewers see for this trough (composter proxy).
     */
    public static boolean isPolymerDisplayState(BlockState state) {
        return state.isOf(Blocks.COMPOSTER);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, WATERLOGGED);
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        if (isBedrockPolymerContext(context)) {
            int level = state.get(LEVEL);
            int composterLevel = switch (level) {
                case 0 -> 0;
                case 1 -> 2;
                case 2 -> 4;
                case 3 -> 6;
                default -> 8;
            };
            return Blocks.COMPOSTER.getDefaultState().with(ComposterBlock.LEVEL, composterLevel);
        }

        int level = state.get(LEVEL);
        if (level >= 3 && this.fullPolymerState != null) {
            return this.fullPolymerState;
        }
        if (level >= 1 && this.halfPolymerState != null) {
            return this.halfPolymerState;
        }
        return this.emptyPolymerState != null
                ? this.emptyPolymerState
                : Blocks.COMPOSTER.getDefaultState();
    }

    private static boolean isBedrockPolymerContext(PacketContext context) {
        if (context.getPlayer() instanceof ServerPlayerEntity player) {
            return BedrockPlayerHelper.isBedrockPlayer(player.getUuid());
        }
        return false;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new FeedingTroughBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient() ? null : validateTicker(type, DiscountFeedingTroughMod.FEEDING_TROUGH_BLOCK_ENTITY, FeedingTroughBlockEntity::tick);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (world.isClient()) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (player instanceof ServerPlayerEntity sp
                && FeedingSpatulaInteraction.holdingFeedingSpatula(player)) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof FeedingTroughBlockEntity trough) {
                if (TroughNetworking.trySendTroughConfigUi(sp, trough)) {
                    return ActionResult.SUCCESS_SERVER;
                }
                if (FeedingSpatulaInteraction.tryUseSpatulaOnTrough(sp, trough)) {
                    return ActionResult.SUCCESS_SERVER;
                }
            }
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof FeedingTroughBlockEntity trough) {
            trough.dropStoredXp(world, player);
            if (BedrockPlayerHelper.isBedrockPlayer(player.getUuid())) {
                player.openHandledScreen(new NamedScreenHandlerFactory() {
                    @Override
                    public Text getDisplayName() {
                        return Text.literal("Discount's Feeding Trough");
                    }

                    @Override
                    public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity playerEntity) {
                        return new FeedingTroughScreenHandler(syncId, inventory, trough);
                    }
                });
            } else {
                player.openHandledScreen(trough);
            }
        }
        return ActionResult.SUCCESS_SERVER;
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        if (!state.isOf(world.getBlockState(pos).getBlock())) {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof FeedingTroughBlockEntity trough) {
                ItemScatterer.spawn(world, pos, trough);
                world.updateComparators(pos, this);
            }
        }
        super.onStateReplaced(state, world, pos, moved);
    }

    @Override
    protected boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    protected int getComparatorOutput(BlockState state, World world, BlockPos pos, Direction direction) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof FeedingTroughBlockEntity trough) {
            int totalItems = 0;
            for (int i = 0; i < trough.size(); i++) {
                totalItems += trough.getStack(i).getCount();
            }
            if (totalItems == 0) return 0;
            int maxCapacity = FeedingTroughBlockEntity.INVENTORY_SIZE * 64;
            return 1 + (int) ((float) totalItems / maxCapacity * 14);
        }
        return 0;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Nullable
    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        FluidState fluidState = ctx.getWorld().getFluidState(ctx.getBlockPos());
        return this.getDefaultState().with(WATERLOGGED,
                fluidState.isIn(FluidTags.WATER) && fluidState.getLevel() == 8);
    }
}
