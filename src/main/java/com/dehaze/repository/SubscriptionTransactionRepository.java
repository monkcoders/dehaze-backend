package com.dehaze.repository;

import com.dehaze.model.SubscriptionTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionTransactionRepository extends JpaRepository<SubscriptionTransaction, UUID> {

    Optional<SubscriptionTransaction> findByTransactionId(String transactionId);

    @Query("SELECT st FROM SubscriptionTransaction st WHERE st.userId = :userId ORDER BY st.createdAt DESC LIMIT 1")
    Optional<SubscriptionTransaction> findLatestByUserId(@Param("userId") UUID userId);
}
