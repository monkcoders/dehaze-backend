package com.dehaze.scheduler;

import com.dehaze.llm.LLMProvider;
import com.dehaze.model.Activity;
import com.dehaze.model.GlobalTask;
import com.dehaze.model.User;
import com.dehaze.repository.ActivityRepository;
import com.dehaze.repository.GlobalTaskRepository;
import com.dehaze.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * Periodically generates embeddings for activities, users, and global tasks
 * that don't yet have them.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmbeddingScheduler {

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final GlobalTaskRepository globalTaskRepository;
    private final LLMProvider llmProvider;

    /**
     * Update embeddings every 4 hours for entities missing them.
     */
    @Scheduled(cron = "0 0 */4 * * *")
    @Transactional
    public void updateMissingEmbeddings() {
        log.info("Starting embedding update job");

        updateActivityEmbeddings();
        updateUserProfileEmbeddings();
        updateGlobalTaskEmbeddings();

        log.info("Embedding update job complete");
    }

    private void updateActivityEmbeddings() {
        List<Activity> activities = activityRepository.findAll().stream()
                .filter(a -> a.getTaskEmbedding() == null && Boolean.TRUE.equals(a.getIsActive()))
                .toList();

        if (activities.isEmpty()) return;

        log.info("Generating embeddings for {} activities", activities.size());
        for (Activity activity : activities) {
            try {
                String text = buildActivityText(activity);
                float[] embedding = llmProvider.embed(text);
                activity.setTaskEmbedding(embedding);
                activityRepository.save(activity);
            } catch (Exception e) {
                log.error("Failed to generate embedding for activity: {}", activity.getId(), e);
            }
        }
    }

    private void updateUserProfileEmbeddings() {
        List<User> users = userRepository.findAll().stream()
                .filter(u -> u.getProfileEmbedding() == null && Boolean.TRUE.equals(u.getOnboardingComplete()))
                .toList();

        if (users.isEmpty()) return;

        log.info("Generating profile embeddings for {} users", users.size());
        for (User user : users) {
            try {
                String text = buildUserProfileText(user);
                float[] embedding = llmProvider.embed(text);
                user.setProfileEmbedding(embedding);
                userRepository.save(user);
            } catch (Exception e) {
                log.error("Failed to generate embedding for user: {}", user.getId(), e);
            }
        }
    }

    private void updateGlobalTaskEmbeddings() {
        List<GlobalTask> tasks = globalTaskRepository.findAll().stream()
                .filter(t -> t.getTaskEmbedding() == null)
                .toList();

        if (tasks.isEmpty()) return;

        log.info("Generating embeddings for {} global tasks", tasks.size());
        for (GlobalTask task : tasks) {
            try {
                String text = task.getName() + " " + task.getCategory();
                float[] embedding = llmProvider.embed(text);
                task.setTaskEmbedding(embedding);
                globalTaskRepository.save(task);
            } catch (Exception e) {
                log.error("Failed to generate embedding for global task: {}", task.getId(), e);
            }
        }
    }

    private String buildActivityText(Activity activity) {
        StringBuilder sb = new StringBuilder();
        sb.append(activity.getName()).append(" ");
        sb.append(activity.getCategory()).append(" ");
        if (activity.getPreferredTimeSlots() != null) {
            sb.append(String.join(" ", activity.getPreferredTimeSlots()));
        }
        return sb.toString().trim();
    }

    private String buildUserProfileText(User user) {
        StringBuilder sb = new StringBuilder();
        if (user.getScrollTriggers() != null) {
            sb.append("triggers: ").append(Arrays.toString(user.getScrollTriggers())).append(" ");
        }
        if (user.getCountry() != null) {
            sb.append("location: ").append(user.getCountry()).append(" ");
        }
        sb.append("level: ").append(user.getLevel()).append(" ");
        sb.append("xp: ").append(user.getXp());
        return sb.toString().trim();
    }
}
