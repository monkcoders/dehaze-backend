package com.dehaze.repository;

import com.dehaze.model.GlobalTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GlobalTaskRepository extends JpaRepository<GlobalTask, UUID> {

    @Query(value = "SELECT * FROM global_tasks WHERE task_embedding IS NOT NULL ORDER BY task_embedding <=> CAST(:queryVector AS vector) LIMIT :limit", nativeQuery = true)
    List<GlobalTask> findSimilarTasks(@Param("queryVector") String queryVector, @Param("limit") int limit);

    List<GlobalTask> findByCategory(String category);
}
