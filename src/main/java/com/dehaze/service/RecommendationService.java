package com.dehaze.service;

import com.dehaze.dto.response.RecommendationResponse;
import com.dehaze.exception.ResourceNotFoundException;
import com.dehaze.llm.LLMProvider;
import com.dehaze.model.Activity;
import com.dehaze.model.User;
import com.dehaze.repository.ActivityRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationService {

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final LLMProvider llmProvider;

    /**
     * Get personalized activity recommendations for a user.
     * Uses a multi-signal approach: dynamic rating, time-of-day preference,
     * consecutive skips filter, and category diversity.
     */
    @Transactional(readOnly = true)
    public List<RecommendationResponse> getRecommendations(UUID userId, int limit) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Get candidate activities (skip those with 3+ consecutive skips)
        List<Activity> candidates = activityRepository.findRecommendationCandidates(userId);

        if (candidates.isEmpty()) {
            log.info("No recommendation candidates for user {}", userId);
            return Collections.emptyList();
        }

        // Score each candidate
        String currentTimeSlot = getCurrentTimeSlot();
        List<ScoredActivity> scored = candidates.stream()
                .map(a -> scoreActivity(a, currentTimeSlot, user))
                .sorted(Comparator.comparingDouble(ScoredActivity::score).reversed())
                .collect(Collectors.toList());

        // Enforce category diversity: no more than 2 from same category in top results
        List<ScoredActivity> diversified = diversifyByCategory(scored, limit);

        return diversified.stream()
                .map(sa -> RecommendationResponse.builder()
                        .activityId(sa.activity().getId())
                        .taskName(sa.activity().getName())
                        .taskCategory(sa.activity().getCategory())
                        .icon(sa.activity().getIcon())
                        .estimatedDurationMin(sa.activity().getDurationMin())
                        .estimatedDurationMax(sa.activity().getDurationMax())
                        .confidence(sa.score())
                        .reasoning(generateReasoning(sa.activity(), currentTimeSlot))
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * Get an LLM-powered recommendation with reasoning.
     */
    @Transactional(readOnly = true)
    public RecommendationResponse getLLMRecommendation(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Activity> candidates = activityRepository.findRecommendationCandidates(userId);
        if (candidates.isEmpty()) {
            return RecommendationResponse.builder()
                    .taskName("Take a walk")
                    .taskCategory("physical")
                    .reasoning("No activities configured yet. A walk is always a great default!")
                    .confidence(0.5)
                    .build();
        }

        // Build context for LLM
        String systemPrompt = """
                You are a wellness coach helping someone break phone addiction.
                Recommend ONE activity from the user's list. Be concise and encouraging.
                Respond in JSON: {"activityIndex": <0-based index>, "reasoning": "<1-2 sentences>"}
                """;

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Time: ").append(LocalTime.now()).append("\n");
        userPrompt.append("Triggers: ").append(Arrays.toString(user.getScrollTriggers())).append("\n");
        userPrompt.append("Activities:\n");
        for (int i = 0; i < Math.min(candidates.size(), 10); i++) {
            Activity a = candidates.get(i);
            userPrompt.append(i).append(". ").append(a.getName())
                    .append(" (").append(a.getCategory()).append(", rating: ")
                    .append(String.format("%.2f", a.getDynamicRating())).append(")\n");
        }

        try {
            String response = llmProvider.complete(systemPrompt, userPrompt.toString());
            // Parse the response (simplified — in production, use proper JSON parsing with fallback)
            Activity recommended = candidates.get(0); // Default fallback
            String reasoning = response;

            return RecommendationResponse.builder()
                    .activityId(recommended.getId())
                    .taskName(recommended.getName())
                    .taskCategory(recommended.getCategory())
                    .icon(recommended.getIcon())
                    .estimatedDurationMin(recommended.getDurationMin())
                    .estimatedDurationMax(recommended.getDurationMax())
                    .reasoning(reasoning)
                    .confidence(0.8)
                    .build();
        } catch (Exception e) {
            log.warn("LLM recommendation failed, falling back to rating-based", e);
            Activity top = candidates.get(0);
            return RecommendationResponse.builder()
                    .activityId(top.getId())
                    .taskName(top.getName())
                    .taskCategory(top.getCategory())
                    .icon(top.getIcon())
                    .estimatedDurationMin(top.getDurationMin())
                    .estimatedDurationMax(top.getDurationMax())
                    .reasoning("This is your highest-rated activity!")
                    .confidence(top.getDynamicRating())
                    .build();
        }
    }

    // ── Scoring ──────────────────────────────────────────────

    private record ScoredActivity(Activity activity, double score) {}

    private ScoredActivity scoreActivity(Activity activity, String currentTimeSlot, User user) {
        double score = 0.0;

        // Base score from dynamic rating (0-1 range, weight 40%)
        score += activity.getDynamicRating() * 0.4;

        // Time-of-day match (weight 25%)
        if (activity.getPreferredTimeSlots() != null) {
            for (String slot : activity.getPreferredTimeSlots()) {
                if (slot.equalsIgnoreCase(currentTimeSlot)) {
                    score += 0.25;
                    break;
                }
            }
        }

        // Completion ratio as positive signal (weight 20%)
        int total = activity.getTimesCompleted() + activity.getTimesSkipped();
        if (total > 0) {
            double completionRate = (double) activity.getTimesCompleted() / total;
            score += completionRate * 0.2;
        } else {
            score += 0.1; // Slight bonus for untried activities
        }

        // Recency: penalize recently suggested (weight 15%)
        if (activity.getTimesSuggested() > 0) {
            double suggestionPenalty = Math.min(0.15, activity.getTimesSuggested() * 0.01);
            score += 0.15 - suggestionPenalty;
        } else {
            score += 0.15;
        }

        return new ScoredActivity(activity, Math.min(1.0, score));
    }

    private List<ScoredActivity> diversifyByCategory(List<ScoredActivity> sorted, int limit) {
        List<ScoredActivity> result = new ArrayList<>();
        Map<String, Integer> categoryCounts = new HashMap<>();

        for (ScoredActivity sa : sorted) {
            if (result.size() >= limit) break;

            String cat = sa.activity().getCategory();
            int count = categoryCounts.getOrDefault(cat, 0);
            if (count < 2) {
                result.add(sa);
                categoryCounts.put(cat, count + 1);
            }
        }

        // Fill remaining from skipped if needed
        if (result.size() < limit) {
            for (ScoredActivity sa : sorted) {
                if (result.size() >= limit) break;
                if (!result.contains(sa)) {
                    result.add(sa);
                }
            }
        }

        return result;
    }

    private String getCurrentTimeSlot() {
        int hour = LocalTime.now().getHour();
        if (hour < 6) return "night";
        if (hour < 12) return "morning";
        if (hour < 17) return "afternoon";
        if (hour < 21) return "evening";
        return "night";
    }

    private String generateReasoning(Activity activity, String timeSlot) {
        if (activity.getDynamicRating() > 0.7) {
            return "This is one of your favorite activities!";
        }
        if (activity.getPreferredTimeSlots() != null) {
            for (String slot : activity.getPreferredTimeSlots()) {
                if (slot.equalsIgnoreCase(timeSlot)) {
                    return "Perfect for this time of day.";
                }
            }
        }
        if (activity.getTimesCompleted() == 0) {
            return "Give this a try — it's new!";
        }
        return "A great option based on your patterns.";
    }
}
