package com.polymer.feedingtrough.ui;

import com.polymer.feedingtrough.block.entity.FeedingTroughBlockEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class TroughCooldownOptions {
    private static final List<String> LABELS;

    static {
        List<String> list = new ArrayList<>();
        for (int s = FeedingTroughBlockEntity.MIN_FEED_COOLDOWN_SECONDS;
             s <= FeedingTroughBlockEntity.MAX_FEED_COOLDOWN_SECONDS;
             s += 20) {
            list.add(s + " s");
        }
        LABELS = Collections.unmodifiableList(list);
    }

    private TroughCooldownOptions() {
    }

    static List<String> labels() {
        return LABELS;
    }

    static int indexForSeconds(int seconds) {
        int step = 20;
        int min = FeedingTroughBlockEntity.MIN_FEED_COOLDOWN_SECONDS;
        int max = FeedingTroughBlockEntity.MAX_FEED_COOLDOWN_SECONDS;
        int idx = (seconds - min) / step;
        int maxIdx = (max - min) / step;
        return Math.min(maxIdx, Math.max(0, idx));
    }

    static int secondsFromIndex(int index) {
        int min = FeedingTroughBlockEntity.MIN_FEED_COOLDOWN_SECONDS;
        int max = FeedingTroughBlockEntity.MAX_FEED_COOLDOWN_SECONDS;
        int maxIdx = (max - min) / 20;
        int i = Math.min(maxIdx, Math.max(0, index));
        return min + i * 20;
    }
}
