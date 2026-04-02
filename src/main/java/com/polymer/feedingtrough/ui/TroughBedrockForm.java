package com.polymer.feedingtrough.ui;

import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.cumulus.response.CustomFormResponse;
import org.geysermc.floodgate.api.FloodgateApi;

public final class TroughBedrockForm {
    private TroughBedrockForm() {
    }

    public static void open(ServerPlayerEntity player, FeedingTroughBlockEntity trough) {
        FloodgateApi floodgate = FloodgateApi.getInstance();
        if (floodgate == null) {
            return;
        }

        int cooldownIndex = TroughCooldownOptions.indexForSeconds(trough.getFeedCooldownSeconds());

        floodgate.sendForm(player.getUuid(), CustomForm.builder()
                .title("Discount's Feeding Trough")
                .toggle("Trough enabled", trough.isTroughEnabled())
                .slider("Detection range (blocks)", 3f, 16f, 1f, trough.getDetectionRange())
                .stepSlider("Feed cooldown per animal", TroughCooldownOptions.labels(), cooldownIndex)
                .validResultHandler(response -> applyAsync(player, trough, response))
                .closedOrInvalidResultHandler(() -> {}));
    }

    private static void applyAsync(ServerPlayerEntity player, FeedingTroughBlockEntity trough, CustomFormResponse response) {
        World tw = trough.getWorld();
        if (!(tw instanceof ServerWorld sw)) {
            return;
        }
        MinecraftServer server = sw.getServer();
        server.execute(() -> apply(player, trough, response));
    }

    private static void apply(ServerPlayerEntity player, FeedingTroughBlockEntity trough, CustomFormResponse response) {
        World pw = player.getEntityWorld();
        if (pw != trough.getWorld()) {
            return;
        }
        if (pw.getBlockEntity(trough.getPos()) != trough) {
            return;
        }
        if (player.squaredDistanceTo(
                trough.getPos().getX() + 0.5,
                trough.getPos().getY() + 0.5,
                trough.getPos().getZ() + 0.5) > 64) {
            return;
        }

        try {
            response.reset();
            boolean enabled = response.asToggle();
            float rangeF = response.asSlider();
            int cooldownIdx = response.asStepSlider();

            int range = Math.round(rangeF);
            trough.setTroughEnabled(enabled);
            trough.setDetectionRange(range);
            trough.setFeedCooldownSeconds(TroughCooldownOptions.secondsFromIndex(cooldownIdx));
        } catch (RuntimeException ignored) {
        }
    }
}
