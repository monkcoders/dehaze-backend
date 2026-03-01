package com.dehaze.scheduler;

import com.dehaze.model.Activity;
import com.dehaze.repository.ActivityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Recalculates dynamic ratings for all activities based on completion/skip ratios.
 * Uses a Bayesian-style smoothing to avoid extreme ratings from small sample sizes.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TaskRatingScheduler {

    // Bayesian prior: assume 2 completions and 2 skips as a baseline
    private static final double PRIOR_COMPLETIONS = 2.0;
    private static final double PRIOR_SKIPS = 2.0;

    private final ActivityRepository activityRepository;

    /**
     * Recalculate ratings at 30 minutes past every 6th hour (00:30, 06:30, 12:30, 18:30).
     */
    @Scheduled(cron = "0 30 */6 * * *")
    @Transactional
    public void recalculateRatings() {
        log.info("Starting task rating recalculation");

        List<Activity> activities = activityRepository.findAll().stream()
                .filter(a -> Boolean.TRUE.equals(a.getIsActive()))
                .toList();

        int updated = 0;
        for (Activity activity : activities) {
            double completions = activity.getTimesCompleted() + PRIOR_COMPLETIONS;
            double skips = activity.getTimesSkipped() + PRIOR_SKIPS;
            double total = completions + skips;

            double newRating = completions / total;

            // Apply consecutive skip penalty
            if (activity.getConsecutiveSkips() >= 2) {
                newRating *= 0.8; // 20% penalty for activities being consistently skipped
            }

            // Clamp to [0.05, 0.95]
            newRating = Math.max(0.05, Math.min(0.95, newRating));

            if (Math.abs(activity.getDynamicRating() - newRating) > 0.001) {
                activityRepository.updateRating(activity.getId(), newRating);
                updated++;
            }
        }

        log.info("Task rating recalculation complete: {} of {} activities updated", updated, activities.size());
    }
}
