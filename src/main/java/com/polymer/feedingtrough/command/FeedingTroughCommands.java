package com.polymer.feedingtrough.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.ui.TroughBedrockForm;
import com.polymer.feedingtrough.util.BedrockPlayerHelper;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.command.permission.Permission;
import net.minecraft.command.permission.PermissionLevel;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class FeedingTroughCommands {
    private FeedingTroughCommands() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(literal("feedingtrough")
                .requires(s -> s.getPermissions().hasPermission(new Permission.Level(PermissionLevel.GAMEMASTERS)))
                .then(literal("help").executes(ctx -> {
                    ctx.getSource().sendFeedback(() -> Text.translatable("command.discount_feeding_trough.help"), false);
                    return 1;
                }))
                .then(literal("ui")
                        .then(argument("pos", BlockPosArgumentType.blockPos())
                                .executes(ctx -> {
                                    if (!(ctx.getSource().getEntity() instanceof ServerPlayerEntity player)) {
                                        ctx.getSource().sendError(Text.translatable("command.discount_feeding_trough.ui.needs_player"));
                                        return 0;
                                    }
                                    BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                                    return openUi(ctx.getSource(), player, pos);
                                })))
                .then(literal("setrange")
                        .then(argument("pos", BlockPosArgumentType.blockPos())
                                .then(argument("blocks", IntegerArgumentType.integer(
                                        FeedingTroughBlockEntity.MIN_DETECTION_RANGE,
                                        FeedingTroughBlockEntity.MAX_DETECTION_RANGE))
                                        .executes(ctx -> {
                                            BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                                            int b = IntegerArgumentType.getInteger(ctx, "blocks");
                                            return setRange(ctx.getSource(), pos, b);
                                        }))))
                .then(literal("setcooldown")
                        .then(argument("pos", BlockPosArgumentType.blockPos())
                                .then(argument("seconds", IntegerArgumentType.integer(
                                        FeedingTroughBlockEntity.MIN_FEED_COOLDOWN_SECONDS,
                                        FeedingTroughBlockEntity.MAX_FEED_COOLDOWN_SECONDS))
                                        .executes(ctx -> {
                                            BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                                            int s = IntegerArgumentType.getInteger(ctx, "seconds");
                                            return setCooldown(ctx.getSource(), pos, s);
                                        }))))
                .then(literal("setenabled")
                        .then(argument("pos", BlockPosArgumentType.blockPos())
                                .then(argument("enabled", BoolArgumentType.bool())
                                        .executes(ctx -> {
                                            BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                                            boolean e = BoolArgumentType.getBool(ctx, "enabled");
                                            return setEnabled(ctx.getSource(), pos, e);
                                        }))))
                .then(literal("info")
                        .then(argument("pos", BlockPosArgumentType.blockPos())
                                .executes(ctx -> {
                                    BlockPos pos = BlockPosArgumentType.getBlockPos(ctx, "pos");
                                    return info(ctx.getSource(), pos);
                                }))));
    }

    private static int setRange(ServerCommandSource source, BlockPos pos, int blocks) {
        return modify(source, pos, trough -> {
            trough.setDetectionRange(blocks);
            source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.setrange.ok", blocks), true);
        });
    }

    private static int setCooldown(ServerCommandSource source, BlockPos pos, int seconds) {
        return modify(source, pos, trough -> {
            trough.setFeedCooldownSeconds(seconds);
            source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.setcooldown.ok", seconds), true);
        });
    }

    private static int setEnabled(ServerCommandSource source, BlockPos pos, boolean enabled) {
        return modify(source, pos, trough -> {
            trough.setTroughEnabled(enabled);
            source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.setenabled.ok", enabled), true);
        });
    }

    private static int info(ServerCommandSource source, BlockPos pos) {
        return modify(source, pos, trough -> {
            source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.info",
                    trough.isTroughEnabled(),
                    trough.getDetectionRange(),
                    trough.getFeedCooldownSeconds()), false);
        });
    }

    private static int openUi(ServerCommandSource source, ServerPlayerEntity player, BlockPos pos) {
        if (!(source.getWorld() instanceof ServerWorld world)) {
            source.sendError(Text.translatable("command.discount_feeding_trough.not_server_world"));
            return 0;
        }
        var be = world.getBlockEntity(pos);
        if (!(be instanceof FeedingTroughBlockEntity trough)) {
            source.sendError(Text.translatable("command.discount_feeding_trough.not_trough"));
            return 0;
        }
        if (BedrockPlayerHelper.isBedrockPlayer(player.getUuid())) {
            TroughBedrockForm.open(player, trough);
            source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.ui.opened"), true);
            return 1;
        }
        source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.info",
                trough.isTroughEnabled(),
                trough.getDetectionRange(),
                trough.getFeedCooldownSeconds()), false);
        source.sendFeedback(() -> Text.translatable("command.discount_feeding_trough.ui.java_hint"), false);
        return 1;
    }

    private static int modify(ServerCommandSource source, BlockPos pos, java.util.function.Consumer<FeedingTroughBlockEntity> action) {
        if (!(source.getWorld() instanceof ServerWorld world)) {
            source.sendError(Text.translatable("command.discount_feeding_trough.not_server_world"));
            return 0;
        }
        var be = world.getBlockEntity(pos);
        if (!(be instanceof FeedingTroughBlockEntity trough)) {
            source.sendError(Text.translatable("command.discount_feeding_trough.not_trough"));
            return 0;
        }
        action.accept(trough);
        return 1;
    }
}
