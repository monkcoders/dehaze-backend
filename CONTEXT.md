# DEHAZE BACKEND — Development Context for LLM

> **Last Updated:** 2026-03-01
> **Stack:** Java 21, Spring Boot 3.3.5, PostgreSQL 16 + pgvector
> **Build Status:** BUILD SUCCESS — 63 tests, 0 failures

---

## 1. PROJECT INFO

| Field | Value |
|-------|-------|
| Group ID | `com.dehaze` |
| Artifact ID | `dehaze-backend` |
| Version | `1.0.0` |
| Java Version | 21 |
| Spring Boot | 3.3.5 |
| Build Tool | Maven (wrapper included: `./mvnw`) |
| Package Structure | `com.dehaze.*` |
| Entry Point | `com.dehaze.DehazeApplication` |
| Port | 8080 |
| Context Path | `/` |

---

## 2. DEPENDENCY VERSIONS

| Dependency | Version | Purpose |
|-----------|---------|---------|
| spring-boot-starter-web | 3.3.5 | REST API |
| spring-boot-starter-data-jpa | 3.3.5 | JPA/Hibernate |
| spring-boot-starter-security | 3.3.5 | Authentication |
| spring-boot-starter-validation | 3.3.5 | Input validation |
| spring-boot-starter-cache | 3.3.5 | Caffeine caching |
| spring-boot-starter-actuator | 3.3.5 | Health/metrics |
| postgresql | runtime | JDBC driver |
| pgvector | 0.1.6 | Vector type for JPA |
| flyway-core + flyway-database-postgresql | auto | Schema migrations |
| jjwt-api / jjwt-impl / jjwt-jackson | 0.12.6 | JWT tokens |
| bucket4j-core | 8.10.1 | Rate limiting |
| springdoc-openapi-starter-webmvc-ui | 2.6.0 | API docs |
| caffeine | auto | Cache provider |
| testcontainers | 1.20.4 | Integration tests |
| mockito / junit5 | auto | Unit tests |

---

## 3. SOURCE FILE INVENTORY (107 Java files + 10 test files)

### Config (5 files)
| File | Purpose |
|------|---------|
| `CorsConfig.java` | CorsFilter bean — allows all origins (dev), exposed headers: Authorization, Content-Type |
| `DehazeConfig.java` | `@ConfigurationProperties("dehaze")` — binds all `dehaze.*` yaml keys to typed config |
| `JwtConfig.java` | JWT secret, access/refresh token expiry bindings |
| `LLMConfig.java` | LLM provider, API key, model, embedding config |
| `SecurityConfig.java` | SecurityFilterChain — permits auth endpoints, requires JWT for everything else |

### Controllers (11 files)
| Controller | Base Path | Endpoints |
|-----------|-----------|-----------|
| `AuthController` | `/api/auth` | POST register, POST login, POST refresh, GET me, PUT onboarding |
| `ActivityController` | `/api/activities` | GET list, GET {id}, POST create, PUT {id}, DELETE {id} |
| `InterventionController` | `/api/interventions` | POST create, POST {id}/complete, POST {id}/skip, GET list, GET stats |
| `CheckinController` | `/api/checkins` | POST away, POST return, GET list, GET {id} |
| `UsageStatsController` | `/api/usage` | POST sync, GET today, GET history, GET comparison |
| `RecommendationController` | `/api/recommendations` | GET (rule-based), GET llm |
| `LeaderboardController` | `/api/leaderboard` | GET global, GET friends, GET me |
| `ChallengeController` | `/api/challenges` | GET daily, GET weekly, GET friends, GET history, POST friend, POST {id}/accept, POST {id}/complete |
| `ProfileController` | `/api/profile` | GET (full), GET xp, GET badges |
| `FriendController` | `/api/friends` | POST add, GET list, DELETE {id} |
| `SubscriptionController` | `/api/subscription` | GET status, POST ad-view, POST verify |

### DTOs (27 files)
**Request DTOs (12):** LoginRequest, RegisterRequest, RefreshTokenRequest, OnboardingRequest, CreateActivityRequest, UpdateActivityRequest, CreateInterventionRequest, CompleteInterventionRequest, CheckinReturnRequest, SyncUsageStatsRequest, CreateFriendChallengeRequest, AddFriendRequest

**Response DTOs (15):** AuthResponse, UserResponse, ActivityResponse, InterventionResponse, InterventionStatsResponse, CheckinResponse, UsageStatsResponse, UsageComparisonResponse, RecommendationResponse, LeaderboardEntryResponse, MyRankResponse, ChallengeResponse, FriendResponse, BadgeResponse, SubscriptionStatusResponse, XpProfileResponse, XpAwardResult, ErrorResponse

### Entities (14 files)
| Entity | Table | Key Fields |
|--------|-------|------------|
| `User` | users | UUID id, username, email, passwordHash, xp, level, currentStreak, subscriptionStatus, profileEmbedding |
| `Activity` | activities | UUID id, userId, name, category, dynamicRating, taskEmbedding, timesCompleted/Suggested/Skipped |
| `GlobalTask` | global_tasks | UUID id, name, category, avgCompletionRate, taskEmbedding |
| `Intervention` | interventions | UUID id, userId, activityId, triggerType, status, xpEarned |
| `Checkin` | checkins | UUID id, userId, type ("away"/"return"), durationMinutes, mood, wasProductive |
| `UsageStat` | usage_stats | UUID id, userId, date, totalScreenTimeMinutes, unlockCount, socialMediaMinutes, appUsage (JSONB) |
| `Badge` | badges | UUID id, code, name, icon, xpReward |
| `UserBadge` | user_badges | Composite(userId, badgeId), earnedAt |
| `UserBadgeId` | — | Embeddable composite key |
| `Challenge` | challenges | UUID id, type, title, targetMetric, targetValue, xpReward, status |
| `Friendship` | friendships | UUID id, userId, friendId, status |
| `SubscriptionTransaction` | subscription_transactions | UUID id, userId, provider, transactionId, amountPaise |
| `AdView` | ad_views | UUID id, userId, adType, adCategory, unlockExpiresAt |
| `LeaderboardScore` | leaderboard_scores | Composite(userId, periodStart, periodType), weeklyScore, monthlyScore |
| `LeaderboardScoreId` | — | Embeddable composite key |
| `Level` | levels | Integer level (PK), name, minXp |

### Repositories (14 files)
All extend `JpaRepository`. Key custom queries:
- `UserRepository`: findByEmail, findByUsername, existsByEmail/Username
- `ActivityRepository`: findByUserIdAndIsActive, findByUserIdOrderByDynamicRatingDesc
- `InterventionRepository`: findByUserIdOrderByCreatedAtDesc, countByUserIdAndStatus
- `CheckinRepository`: findByUserIdOrderByCreatedAtDesc, findTopByUserIdAndType
- `UsageStatRepository`: findByUserIdAndDate, findByUserIdOrderByDateDesc
- `ChallengeRepository`: findByAssignedToAndStatus, findByAssignedToAndType
- `FriendshipRepository`: findByUserIdAndStatus, existsByUserIdAndFriendId
- `LeaderboardScoreRepository`: findByPeriodTypeAndPeriodStartOrderByWeeklyScoreDesc
- `BadgeRepository`: findByCode
- `UserBadgeRepository`: findByUserId, existsByUserIdAndBadgeId
- `AdViewRepository`: findTopByUserIdOrderByUnlockExpiresAtDesc

### Services (11 files)
| Service | Key Methods | Notes |
|---------|------------|-------|
| `AuthService` | register, login, refreshToken, getCurrentUser, completeOnboarding | Bcrypt passwords, JWT generation |
| `ActivityService` | getActivities, createActivity, updateActivity, deleteActivity | User-scoped, soft delete |
| `InterventionService` | createIntervention, completeIntervention, skipIntervention, getStats | Awards XP on complete, tracks consecutive skips |
| `CheckinService` | recordAway, recordReturn, getCheckins | Calculates duration, awards XP |
| `UsageStatsService` | syncStats, getTodayStats, getHistory, getComparison | Upserts by user+date, 7-day avg comparison |
| `RecommendationService` | getRecommendation, getLLMRecommendation | Weighted random by dynamic_rating, time-slot filtering, LLM fallback |
| `GamificationService` | awardXP, checkBadges, updateStreak | Central XP logic, level-up detection, 13 badge checks |
| `LeaderboardService` | getGlobalLeaderboard, getFriendsLeaderboard, getMyRank | Paginated, period-based |
| `ChallengeService` | getDailyChallenges, getWeeklyChallenge, createFriendChallenge, completeChallenge | Auto-generated daily, friend challenge flow |
| `FriendService` | addFriend, getFriends, removeFriend | Bidirectional friendship |
| `SubscriptionService` | getStatus, recordAdView, verifyPurchase | Trial (10d), ad-unlock (4h), premium verification |

### Schedulers (4 files)
| Scheduler | Cron | Purpose |
|-----------|------|---------|
| `ChallengeScheduler` | `0 0 0 * * *` (midnight) | Generate daily/weekly challenges for all users |
| `LeaderboardScheduler` | `0 0 1 * * *` (1 AM) | Aggregate weekly/monthly scores |
| `EmbeddingScheduler` | `0 0 3 * * *` (3 AM) | Generate embeddings for activities missing them |
| `TaskRatingScheduler` | `0 0 4 * * *` (4 AM) | Decay dynamic ratings for stale activities |

### Security (5 files)
| File | Purpose |
|------|---------|
| `JwtTokenProvider` | Generate access/refresh tokens, validate, extract userId |
| `JwtAuthenticationFilter` | OncePerRequestFilter — extract JWT from Authorization header |
| `RateLimitFilter` | Bucket4j per-IP rate limiting (configurable per endpoint pattern) |
| `DehazeUserPrincipal` | Implements UserDetails, wraps User entity |
| `UserDetailsServiceImpl` | loadUserByUsername for Spring Security |

### LLM (5 files)
| File | Purpose |
|------|---------|
| `LLMProvider` | Interface: `generateRecommendation(userContext)`, `generateEmbedding(text)` |
| `LLMProviderFactory` | Creates provider based on `dehaze.llm.provider` config |
| `MockLLMProvider` | Default: returns random activity from user's list, zero-vector embeddings |
| `OpenAILLMProvider` | GPT-4o-mini for recommendations, text-embedding-3-small for embeddings |
| `OllamaLLMProvider` | Local Ollama LLM integration |

### Exceptions (5 files)
- `BadRequestException` → 400
- `UnauthorizedException` → 401
- `ResourceNotFoundException` → 404
- `DuplicateResourceException` → 409
- `GlobalExceptionHandler` → `@RestControllerAdvice` mapping all to `ErrorResponse`

---

## 4. TEST INVENTORY (10 test files, 63 tests)

| Test Class | Tests | Covers |
|-----------|-------|--------|
| `AuthServiceTest` | ~8 | Register, login, refresh, validation |
| `AuthControllerTest` | 3 | Register/login endpoint integration |
| `ActivityServiceTest` | ~8 | CRUD, user isolation |
| `ActivityControllerTest` | 5 | REST endpoint integration |
| `CheckinServiceTest` | ~8 | Away/return flow, XP |
| `InterventionServiceTest` | ~8 | Create/complete/skip, stats |
| `GamificationServiceTest` | ~10 | XP awards, level-up, badges, streaks |
| `RecommendationServiceTest` | ~5 | Rule-based, LLM, empty state |
| `UsageStatsServiceTest` | ~8 | Sync, history, comparison |
| `TestAuthPrincipalResolver` | — | Test utility for mocking auth |

---

## 5. DATABASE MIGRATIONS

### V1__enable_extensions.sql
```sql
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS vector;
```

### V2__initial_schema.sql
- 13 tables (see Entity inventory above)
- 20+ indexes including 3 HNSW vector indexes
- Foreign key constraints with CASCADE delete on user references
- UNIQUE constraints on (user_id, date) for usage_stats, (user_id, friend_id) for friendships

### V3__seed_data.sql
- 13 badge definitions (first_flame, week_warrior, month_master, deep_focus, sniper, early_bird, night_owl, century_club, iron_will, phone_free_day, social_dehazer, crown, generous)
- 20 level definitions (Newcomer 0XP → Transcendent 25000XP)

---

## 6. CONFIGURATION

### application.yml keys
```yaml
server.port: 8080
spring.datasource.url: jdbc:postgresql://localhost:5432/dehaze
spring.jpa.hibernate.ddl-auto: validate  # Flyway manages schema
spring.flyway.enabled: true
spring.cache.type: caffeine
dehaze.jwt.secret: ${DEHAZE_JWT_SECRET}
dehaze.jwt.access-token-expiry-ms: 900000       # 15 min
dehaze.jwt.refresh-token-expiry-ms: 2592000000  # 30 days
dehaze.llm.provider: ${DEHAZE_LLM_PROVIDER:mock}
dehaze.rate-limit.auth-requests-per-minute: 5
dehaze.rate-limit.api-requests-per-minute: 100
dehaze.trial.duration-days: 10
dehaze.giveaway.percentile-threshold: 95
```

### Profiles
- `application.yml` — defaults (localhost postgres)
- `application-dev.yml` — dev overrides
- `application-prod.yml` — production overrides

---

## 7. KEY PATTERNS & CONVENTIONS

1. **Auth principal:** `@AuthenticationPrincipal DehazeUserPrincipal principal` → `principal.getId()` for user UUID
2. **Response wrapping:** Controllers return `ResponseEntity<T>` with explicit status codes
3. **Pagination:** `@RequestParam page, size` → passed to repository methods, returned as custom paged responses
4. **XP award flow:** Service calls `gamificationService.awardXP(userId, amount, reason)` → updates user.xp, checks level-up, checks badges, updates streak
5. **Error pattern:** Services throw typed exceptions → `GlobalExceptionHandler` catches and returns `ErrorResponse`
6. **Vector fields:** Stored as `float[]` in Java, mapped to `vector(1536)` in Postgres via pgvector
7. **JSONB fields:** `appUsage` and `hourlyBreakdown` in `UsageStat` stored as JSONB, mapped with `@Type(JsonBinaryType.class)`
8. **Unique constraints:** Usage stats upserted by (user_id, date), friendships unique by (user_id, friend_id)

---

## 8. HOW TO RUN

```bash
# Start PostgreSQL
docker compose up -d postgres

# Run backend 
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Run tests
./mvnw test

# Build Docker image
docker build -t dehaze-backend .

# Full stack
docker compose up -d
```

---

## 9. POTENTIAL IMPROVEMENTS

1. Add `@Valid` annotations to all request DTOs in controllers for input validation
2. Add integration tests with Testcontainers (PostgreSQL)
3. Configure SpringDoc OpenAPI for interactive API docs (`/swagger-ui.html`)
4. Add database connection pool monitoring via Actuator
5. Implement proper embedding generation (switch from mock to OpenAI)
6. Add Redis for distributed rate limiting in multi-instance deployments
7. Add audit logging for security-sensitive operations
8. Add database migration for adding `productive_minutes` to usage_stats table
9. Consider event-driven architecture with Spring Events for XP awards
10. Add health check endpoint for LLM provider connectivity
