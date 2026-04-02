package com.polymer.feedingtrough.client;

import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;
import com.polymer.feedingtrough.network.TroughPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public class TroughConfigScreen extends Screen {
    private static final int BTN_W = 160;
    private static final int BTN_H = 20;
    private static final int ROW_SPACING = 38;

    private final BlockPos pos;
    private boolean enabled;
    private int rangeBlocks;
    private int cooldownSeconds;

    private TextWidget rangeValueWidget;
    private TextWidget cooldownValueWidget;

    public TroughConfigScreen(BlockPos pos, boolean enabled, int rangeBlocks, int cooldownSeconds) {
        super(Text.translatable("discount_feeding_trough.screen.config.title"));
        this.pos = pos;
        this.enabled = enabled;
        this.rangeBlocks = rangeBlocks;
        this.cooldownSeconds = cooldownSeconds;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = this.height / 2 - 80;

        this.addDrawableChild(ButtonWidget.builder(this.enabledLabel(), b -> {
            this.enabled = !this.enabled;
            b.setMessage(this.enabledLabel());
        }).dimensions(cx - BTN_W / 2, y, BTN_W, BTN_H).build());

        // --- Range row ---
        y += ROW_SPACING;

        TextWidget rangeLabelWidget = new TextWidget(
                BTN_W, 10,
                Text.translatable("discount_feeding_trough.screen.config.range_label"),
                this.textRenderer);
        rangeLabelWidget.setPosition(cx - BTN_W / 2, y - 12);
        this.addDrawableChild(rangeLabelWidget);

        this.rangeValueWidget = new TextWidget(
                BTN_W, BTN_H,
                this.rangeValueText(),
                this.textRenderer);
        this.rangeValueWidget.setPosition(cx - BTN_W / 2, y);
        this.addDrawableChild(this.rangeValueWidget);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            this.rangeBlocks = Math.max(FeedingTroughBlockEntity.MIN_DETECTION_RANGE, this.rangeBlocks - 1);
            this.rangeValueWidget.setMessage(this.rangeValueText());
        }).dimensions(cx - BTN_W / 2 - 24, y, BTN_H, BTN_H).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            this.rangeBlocks = Math.min(FeedingTroughBlockEntity.MAX_DETECTION_RANGE, this.rangeBlocks + 1);
            this.rangeValueWidget.setMessage(this.rangeValueText());
        }).dimensions(cx + BTN_W / 2 + 4, y, BTN_H, BTN_H).build());

        // --- Cooldown row ---
        y += ROW_SPACING;

        TextWidget cooldownLabelWidget = new TextWidget(
                BTN_W, 10,
                Text.translatable("discount_feeding_trough.screen.config.cooldown_label"),
                this.textRenderer);
        cooldownLabelWidget.setPosition(cx - BTN_W / 2, y - 12);
        this.addDrawableChild(cooldownLabelWidget);

        this.cooldownValueWidget = new TextWidget(
                BTN_W, BTN_H,
                this.cooldownValueText(),
                this.textRenderer);
        this.cooldownValueWidget.setPosition(cx - BTN_W / 2, y);
        this.addDrawableChild(this.cooldownValueWidget);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> {
            this.cooldownSeconds = Math.max(FeedingTroughBlockEntity.MIN_FEED_COOLDOWN_SECONDS, this.cooldownSeconds - 10);
            this.cooldownValueWidget.setMessage(this.cooldownValueText());
        }).dimensions(cx - BTN_W / 2 - 24, y, BTN_H, BTN_H).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> {
            this.cooldownSeconds = Math.min(FeedingTroughBlockEntity.MAX_FEED_COOLDOWN_SECONDS, this.cooldownSeconds + 10);
            this.cooldownValueWidget.setMessage(this.cooldownValueText());
        }).dimensions(cx + BTN_W / 2 + 4, y, BTN_H, BTN_H).build());

        // --- Apply / Cancel ---
        y += ROW_SPACING;
        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("discount_feeding_trough.screen.config.apply"), b -> {
                    ClientPlayNetworking.send(new TroughPayloads.ApplyTroughConfigPayload(
                            this.pos, this.enabled, this.rangeBlocks, this.cooldownSeconds));
                    this.close();
                }).dimensions(cx - BTN_W / 2 - 2, y, BTN_W / 2 - 2, BTN_H).build());
        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("gui.cancel"), b -> this.close()
        ).dimensions(cx + 4, y, BTN_W / 2 - 2, BTN_H).build());
    }

    private Text enabledLabel() {
        String key = this.enabled
                ? "discount_feeding_trough.screen.config.enabled_on"
                : "discount_feeding_trough.screen.config.enabled_off";
        return Text.translatable(key);
    }

    private Text rangeValueText() {
        return Text.translatable("discount_feeding_trough.screen.config.range_value", this.rangeBlocks);
    }

    private Text cooldownValueText() {
        return Text.translatable("discount_feeding_trough.screen.config.cooldown_value", this.cooldownSeconds);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
