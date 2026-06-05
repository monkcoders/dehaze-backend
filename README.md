# Dehaze Backend

A Spring Boot 3.3 / Java 21 backend for the Dehaze mobile app.

Dehaze is a behavioral redirection system for smartphone addiction. Instead of blocking apps, the backend helps the client detect mindless usage patterns, suggest better activities, record interventions, track usage stats, award XP, manage streaks and badges, support friends, and handle subscription state.

This README is written as a KT document. It explains:

- what each feature does
- where it is implemented
- why the implementation was chosen
- what alternatives exist
- how to run, debug, and operate the backend locally

---

## 1) High-level architecture

```mermaid
flowchart LR
  A[Android app] -->|REST + JWT| B[Spring Boot backend]
  B --> C[(PostgreSQL 16)]
  B --> D[Flyway migrations]
  B --> E[pgvector]
  B --> F[Actuator / Swagger]
  B --> G[LLM providers]
  B --> H[Caffeine cache]
```

### Layering used in this backend

1. **Controller layer**
   - Exposes REST endpoints.
   - Validates request payloads.
   - Delegates all business logic to services.

2. **Service layer**
   - Contains business rules and transactions.
   - Handles ownership checks, XP award logic, streak updates, badge checks, and state transitions.

3. **Repository layer**
   - Contains Spring Data JPA queries.
   - Uses custom JPQL / native SQL where derived queries are not enough.

4. **Model layer**
   - JPA entities mapped to PostgreSQL tables.
   - Uses timestamps, arrays, JSONB, composite IDs, and vector fields.

5. **Security/config layer**
   - JWT auth, password hashing, CORS, rate limiting, caching, scheduling, and property binding.

### Why this architecture

- **Controller-service-repository separation** keeps the API thin and the business rules testable.
- **Stateless JWT auth** fits a mobile backend better than server sessions.
- **Flyway migrations** make schema changes predictable and reproducible.
- **PostgreSQL + pgvector** supports both relational data and semantic similarity search.
- **Service transactions** keep XP, streak, badge, and status transitions atomic.

---

## 2) Technology stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.5 |
| Web | Spring Web |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL 16 |
| Migrations | Flyway |
| Authentication | JWT (JJWT), BCrypt |
| Caching | Caffeine |
| Monitoring | Spring Actuator, Prometheus metrics |
| API docs | Springdoc OpenAPI |
| LLM integration | OpenAI / Ollama / Mock provider abstraction |
| Testing | Spring Boot test, JUnit 5, Mockito, Testcontainers |

See [pom.xml](pom.xml) for the full dependency list.

---

## 3) Runtime and configuration entry points

### Application bootstrap

- [src/main/java/com/dehaze/DehazeApplication.java](src/main/java/com/dehaze/DehazeApplication.java)

This class enables:

- `@SpringBootApplication`
- `@EnableJpaAuditing`
- `@EnableScheduling`
- `@EnableCaching`

### Configuration classes

- [src/main/java/com/dehaze/config/DehazeConfig.java](src/main/java/com/dehaze/config/DehazeConfig.java)
- [src/main/java/com/dehaze/config/JwtConfig.java](src/main/java/com/dehaze/config/JwtConfig.java)
- [src/main/java/com/dehaze/config/SecurityConfig.java](src/main/java/com/dehaze/config/SecurityConfig.java)
- [src/main/java/com/dehaze/config/CorsConfig.java](src/main/java/com/dehaze/config/CorsConfig.java)
- [src/main/java/com/dehaze/llm/LLMProviderFactory.java](src/main/java/com/dehaze/llm/LLMProviderFactory.java)
- [src/main/resources/application.yml](src/main/resources/application.yml)
- [src/main/resources/application-dev.yml](src/main/resources/application-dev.yml)

### Why property binding is used

The backend uses configuration classes instead of hard-coding values so the same code can run in dev, test, and production with different secrets, providers, and limits.

### Important config values

- JWT access token expiry: 15 minutes
- JWT refresh token expiry: 30 days
- trial duration: 10 days
- auth rate limit: 5 requests/minute per IP
- API rate limit: 100 requests/minute
- recommendation limit: 20 requests/minute

---

## 4) Logging and monitoring

### Logging

Logs are written to:

- `logs/dehaze-backend.log`

Configuration lives in:

- [src/main/resources/logback-spring.xml](src/main/resources/logback-spring.xml)

Log output includes:

- console logs for immediate developer feedback
- rolling file logs for local debugging and KT
- 10 MB log segments
- 7-day retention

### Why a rolling file appender is used

- **Console only** is easy for short runs but loses history when the terminal closes.
- **File logging** keeps a persistent trace for debugging login failures, security issues, and transaction problems.
- **Rolling logs** are better than a single huge file because they avoid uncontrolled disk growth.

### Monitoring endpoints

- `/actuator/health`
- `/actuator/info`
- `/actuator/metrics`
- `/actuator/prometheus`

Health details are exposed according to the active profile and security rules.

---

## 5) Security model

### Main files

- [src/main/java/com/dehaze/config/SecurityConfig.java](src/main/java/com/dehaze/config/SecurityConfig.java)
- [src/main/java/com/dehaze/security/JwtAuthenticationFilter.java](src/main/java/com/dehaze/security/JwtAuthenticationFilter.java)
- [src/main/java/com/dehaze/security/JwtTokenProvider.java](src/main/java/com/dehaze/security/JwtTokenProvider.java)
- [src/main/java/com/dehaze/security/UserDetailsServiceImpl.java](src/main/java/com/dehaze/security/UserDetailsServiceImpl.java)
- [src/main/java/com/dehaze/security/DehazeUserPrincipal.java](src/main/java/com/dehaze/security/DehazeUserPrincipal.java)
- [src/main/java/com/dehaze/security/RateLimitFilter.java](src/main/java/com/dehaze/security/RateLimitFilter.java)

### How auth works

1. User registers or logs in.
2. `AuthService` generates:
   - an **access token** for API authorization
   - a **refresh token** for reissuing access tokens
3. `JwtAuthenticationFilter` reads the `Authorization: Bearer ...` header.
4. If the token is an **access** token, it loads the user and puts authentication into the security context.
5. Controllers access the current user through `@AuthenticationPrincipal`.

### Why access + refresh tokens are used

#### Access token
- Short-lived.
- Sent on every request.
- Limits exposure if stolen.

#### Refresh token
- Long-lived.
- Used only when the access token expires.
- Lets the client re-authenticate without asking for the password again.

### Why this is better than a single long-lived token

A single long-lived token is simpler, but if it leaks the user stays exposed for a long time. Splitting access and refresh tokens reduces risk and makes token rotation possible.

### Refresh-token storage strategy

The backend stores only a SHA-256 hash of the refresh token in the database.

#### Why store a hash instead of the raw token

- If the DB leaks, raw tokens are not immediately usable.
- The server can still verify whether the presented token matches the stored hash.

### Rate limiting

`RateLimitFilter` currently limits auth endpoints by IP.

#### Why a simple in-memory bucket is used

- Very lightweight.
- Good for local dev and small deployments.
- No external dependency like Redis is needed.

#### Better alternative at scale

For distributed deployments, Redis-backed or gateway-based rate limiting is better because in-memory limits are node-local.

### Security rules

Public endpoints:

- `/api/auth/register`
- `/api/auth/login`
- `/api/auth/refresh`
- `/actuator/health`
- `/actuator/info`
- `/v3/api-docs/**`
- `/swagger-ui/**`
- `/swagger-ui.html`

All other API routes require authentication.

---

## 6) Feature map by domain

## 6.1 Authentication and onboarding

### Files

- [src/main/java/com/dehaze/controller/AuthController.java](src/main/java/com/dehaze/controller/AuthController.java)
- [src/main/java/com/dehaze/service/AuthService.java](src/main/java/com/dehaze/service/AuthService.java)
- [src/main/java/com/dehaze/dto/request/RegisterRequest.java](src/main/java/com/dehaze/dto/request/RegisterRequest.java)
- [src/main/java/com/dehaze/dto/request/LoginRequest.java](src/main/java/com/dehaze/dto/request/LoginRequest.java)
- [src/main/java/com/dehaze/dto/request/RefreshTokenRequest.java](src/main/java/com/dehaze/dto/request/RefreshTokenRequest.java)
- [src/main/java/com/dehaze/dto/request/OnboardingRequest.java](src/main/java/com/dehaze/dto/request/OnboardingRequest.java)
- [src/main/java/com/dehaze/dto/response/AuthResponse.java](src/main/java/com/dehaze/dto/response/AuthResponse.java)
- [src/main/java/com/dehaze/dto/response/UserResponse.java](src/main/java/com/dehaze/dto/response/UserResponse.java)
- [src/main/java/com/dehaze/repository/UserRepository.java](src/main/java/com/dehaze/repository/UserRepository.java)

### Endpoints

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `GET /api/auth/me`
- `PUT /api/auth/onboarding`

### What it does

- Creates a user account.
- Hashes the password with BCrypt.
- Issues access and refresh tokens.
- Saves the refresh-token hash for single-use refresh validation.
- Stores onboarding preferences:
  - scroll triggers
  - sleep window
  - office hours
  - monitored apps
  - country / city

### How it is implemented

- `AuthService.register()` checks for duplicate email and username.
- It persists the user with a trial subscription expiry.
- `AuthService.login()` verifies the password and then reuses the same token-building flow.
- `AuthService.refresh()` validates token type and hash, then rotates tokens.
- `AuthService.completeOnboarding()` updates the user profile and marks onboarding complete.

### Why this design

- **Single auth service** keeps register/login/refresh behavior consistent.
- **Refresh token hash** supports token rotation and reuse detection.
- **Read-only profile retrieval** is isolated from write operations.

### Better alternatives

- Using Spring Security’s default session login would be simpler for a web app, but it is worse for a mobile-first stateless API.
- Keeping refresh tokens only client-side would be easier, but it would not allow server-side revocation and reuse detection.

---

## 6.2 Activities

### Files

- [src/main/java/com/dehaze/controller/ActivityController.java](src/main/java/com/dehaze/controller/ActivityController.java)
- [src/main/java/com/dehaze/service/ActivityService.java](src/main/java/com/dehaze/service/ActivityService.java)
- [src/main/java/com/dehaze/repository/ActivityRepository.java](src/main/java/com/dehaze/repository/ActivityRepository.java)
- [src/main/java/com/dehaze/model/Activity.java](src/main/java/com/dehaze/model/Activity.java)
- [src/main/java/com/dehaze/dto/request/CreateActivityRequest.java](src/main/java/com/dehaze/dto/request/CreateActivityRequest.java)
- [src/main/java/com/dehaze/dto/request/UpdateActivityRequest.java](src/main/java/com/dehaze/dto/request/UpdateActivityRequest.java)
- [src/main/java/com/dehaze/dto/response/ActivityResponse.java](src/main/java/com/dehaze/dto/response/ActivityResponse.java)

### Endpoints

- `GET /api/activities`
- `GET /api/activities/{id}`
- `POST /api/activities`
- `PUT /api/activities/{id}`
- `DELETE /api/activities/{id}`

### What it does

The activity module lets a user maintain their personal redirection tasks, such as:

- reading
- walking
- stretching
- journaling
- any custom productive task

### How it is implemented

- Activities belong to a user via `userId`.
- The list endpoint returns active activities sorted by `dynamicRating`.
- Create/update validate duration ranges.
- Delete is a **soft delete** by setting `isActive = false`.
- Statistics such as `timesCompleted`, `timesSkipped`, `timesSuggested`, `consecutiveSkips`, and `dynamicRating` are tracked in the entity.

### Why soft delete is used

- It preserves history for analytics.
- It avoids losing data that may still be needed for recommendations or debugging.

### Better alternatives

- Hard delete is simpler, but it loses history and complicates analytics.
- A separate audit table would work too, but it adds more schema and code.

---

## 6.3 Interventions

### Files

- [src/main/java/com/dehaze/controller/InterventionController.java](src/main/java/com/dehaze/controller/InterventionController.java)
- [src/main/java/com/dehaze/service/InterventionService.java](src/main/java/com/dehaze/service/InterventionService.java)
- [src/main/java/com/dehaze/repository/InterventionRepository.java](src/main/java/com/dehaze/repository/InterventionRepository.java)
- [src/main/java/com/dehaze/model/Intervention.java](src/main/java/com/dehaze/model/Intervention.java)
- [src/main/java/com/dehaze/dto/request/CreateInterventionRequest.java](src/main/java/com/dehaze/dto/request/CreateInterventionRequest.java)
- [src/main/java/com/dehaze/dto/request/CompleteInterventionRequest.java](src/main/java/com/dehaze/dto/request/CompleteInterventionRequest.java)
- [src/main/java/com/dehaze/dto/response/InterventionResponse.java](src/main/java/com/dehaze/dto/response/InterventionResponse.java)
- [src/main/java/com/dehaze/dto/response/InterventionStatsResponse.java](src/main/java/com/dehaze/dto/response/InterventionStatsResponse.java)

### Endpoints

- `POST /api/interventions`
- `POST /api/interventions/{id}/complete`
- `POST /api/interventions/{id}/skip`
- `GET /api/interventions`
- `GET /api/interventions/stats`

### What it does

An intervention is created when the user is detected mindlessly scrolling or using a monitored app for too long. It becomes a redirect event that can be completed or skipped.

### How it is implemented

- `createIntervention()` stores the intervention and increments the linked activity’s suggestion counter.
- `completeIntervention()`:
  - checks ownership
  - checks status is still pending
  - marks it completed
  - records mood and productivity
  - awards XP
  - increments activity completion stats
  - updates streaks
  - checks badges
- `skipIntervention()` marks the intervention skipped and increments skip stats.

### XP logic

- base XP per intervention: 15
- bonus if productive: +5

### Why this design

- Intervention completion is one atomic workflow.
- XP, streak, and badge logic are handled together so the user state stays consistent.

### Better alternatives

- Updating XP and badges from multiple async jobs would scale, but it is worse for correctness because user progress can become temporarily inconsistent.
- Putting all of this in the controller would work, but it would mix HTTP with business logic and make testing harder.

---

## 6.4 Check-ins

### Files

- [src/main/java/com/dehaze/controller/CheckinController.java](src/main/java/com/dehaze/controller/CheckinController.java)
- [src/main/java/com/dehaze/service/CheckinService.java](src/main/java/com/dehaze/service/CheckinService.java)
- [src/main/java/com/dehaze/repository/CheckinRepository.java](src/main/java/com/dehaze/repository/CheckinRepository.java)
- [src/main/java/com/dehaze/model/Checkin.java](src/main/java/com/dehaze/model/Checkin.java)
- [src/main/java/com/dehaze/dto/request/CheckinReturnRequest.java](src/main/java/com/dehaze/dto/request/CheckinReturnRequest.java)
- [src/main/java/com/dehaze/dto/response/CheckinResponse.java](src/main/java/com/dehaze/dto/response/CheckinResponse.java)

### Endpoints

- `POST /api/checkins/away`
- `POST /api/checkins/return`
- `GET /api/checkins`
- `GET /api/checkins/{id}`

### What it does

Check-ins model a user stepping away from the phone and then returning after doing a productive action.

### How it is implemented

- `recordAway()` creates a pending away session, and blocks duplicate active away sessions.
- `recordReturn()` creates the return check-in with duration, activity done, mood, and optional community tip.
- Return check-ins award XP, update streaks, and check badges.
- List and detail methods are user-scoped.

### Why this design

- The away/return split makes the flow easy to explain to the mobile client.
- It also gives the backend a clean place to compute productivity and focus metrics.

### Better alternatives

- One single “session completed” call would be simpler, but it would not model the interruption and return behavior as clearly.

---

## 6.5 Usage statistics

### Files

- [src/main/java/com/dehaze/controller/UsageStatsController.java](src/main/java/com/dehaze/controller/UsageStatsController.java)
- [src/main/java/com/dehaze/service/UsageStatsService.java](src/main/java/com/dehaze/service/UsageStatsService.java)
- [src/main/java/com/dehaze/repository/UsageStatRepository.java](src/main/java/com/dehaze/repository/UsageStatRepository.java)
- [src/main/java/com/dehaze/model/UsageStat.java](src/main/java/com/dehaze/model/UsageStat.java)
- [src/main/java/com/dehaze/dto/request/SyncUsageStatsRequest.java](src/main/java/com/dehaze/dto/request/SyncUsageStatsRequest.java)
- [src/main/java/com/dehaze/dto/response/UsageStatsResponse.java](src/main/java/com/dehaze/dto/response/UsageStatsResponse.java)
- [src/main/java/com/dehaze/dto/response/UsageComparisonResponse.java](src/main/java/com/dehaze/dto/response/UsageComparisonResponse.java)

### Endpoints

- `POST /api/usage/sync`
- `GET /api/usage/today`
- `GET /api/usage/history`
- `GET /api/usage/comparison`

### What it does

This module stores daily device usage metrics coming from the Android app:

- screen time
- unlock count
- notification count
- pickup count
- social media minutes
- longest session
- hourly breakdown
- per-app usage map

### How it is implemented

- `syncStats()` upserts by user and date.
- JSON-like maps are stored as JSON strings in the entity.
- `getTodayStats()` returns a zero-filled object when no data exists yet.
- `getComparison()` compares today and recent averages.

### Why JSONB-like flexible storage is used

The usage breakdown is naturally semi-structured. Storing it as JSON is better than creating many tiny tables for app names and hourly buckets.

### Better alternatives

- Full normalization gives stronger relational integrity, but it is more complex and less flexible for device telemetry.
- Plain text storage would be easier, but querying and evolution would be worse.

---

## 6.6 Recommendations

### Files

- [src/main/java/com/dehaze/controller/RecommendationController.java](src/main/java/com/dehaze/controller/RecommendationController.java)
- [src/main/java/com/dehaze/service/RecommendationService.java](src/main/java/com/dehaze/service/RecommendationService.java)
- [src/main/java/com/dehaze/repository/ActivityRepository.java](src/main/java/com/dehaze/repository/ActivityRepository.java)
- [src/main/java/com/dehaze/llm/LLMProvider.java](src/main/java/com/dehaze/llm/LLMProvider.java)
- [src/main/java/com/dehaze/llm/MockLLMProvider.java](src/main/java/com/dehaze/llm/MockLLMProvider.java)
- [src/main/java/com/dehaze/llm/OpenAILLMProvider.java](src/main/java/com/dehaze/llm/OpenAILLMProvider.java)
- [src/main/java/com/dehaze/llm/OllamaLLMProvider.java](src/main/java/com/dehaze/llm/OllamaLLMProvider.java)
- [src/main/java/com/dehaze/llm/LLMProviderFactory.java](src/main/java/com/dehaze/llm/LLMProviderFactory.java)
- [src/main/java/com/dehaze/dto/response/RecommendationResponse.java](src/main/java/com/dehaze/dto/response/RecommendationResponse.java)

### Endpoints

- `GET /api/recommendations?limit=5`
- `GET /api/recommendations/llm`

### What it does

This module suggests the next best activity when the user needs a redirection.

### How it is implemented

The rule-based recommendation flow uses multiple signals:

- dynamic rating
- time-of-day match
- completion ratio
- recent suggestion penalty
- category diversity
- consecutive-skip filtering

The LLM recommendation flow:

- builds a prompt with current time, trigger context, and candidate activities
- calls the selected LLM provider
- falls back to the top-rated activity if the LLM fails

### Why this design

- A pure ML/LLM approach would be powerful but expensive and harder to debug.
- A purely rules-based approach is deterministic and cheap, but less flexible.
- Combining both gives a practical middle ground.

### Better alternatives

- If correctness and explainability are the top priority, the rule-based flow is better.
- If natural-language reasoning and adaptability are more important, the LLM flow is better.
- The current hybrid is a compromise that keeps the system useful in both local dev and production.

---

## 6.7 Gamification

### Files

- [src/main/java/com/dehaze/service/GamificationService.java](src/main/java/com/dehaze/service/GamificationService.java)
- [src/main/java/com/dehaze/controller/ProfileController.java](src/main/java/com/dehaze/controller/ProfileController.java)
- [src/main/java/com/dehaze/repository/BadgeRepository.java](src/main/java/com/dehaze/repository/BadgeRepository.java)
- [src/main/java/com/dehaze/repository/UserBadgeRepository.java](src/main/java/com/dehaze/repository/UserBadgeRepository.java)
- [src/main/java/com/dehaze/repository/LevelRepository.java](src/main/java/com/dehaze/repository/LevelRepository.java)
- [src/main/java/com/dehaze/model/Badge.java](src/main/java/com/dehaze/model/Badge.java)
- [src/main/java/com/dehaze/model/Level.java](src/main/java/com/dehaze/model/Level.java)
- [src/main/java/com/dehaze/model/UserBadge.java](src/main/java/com/dehaze/model/UserBadge.java)
- [src/main/java/com/dehaze/model/UserBadgeId.java](src/main/java/com/dehaze/model/UserBadgeId.java)
- [src/main/java/com/dehaze/dto/response/XpProfileResponse.java](src/main/java/com/dehaze/dto/response/XpProfileResponse.java)
- [src/main/java/com/dehaze/dto/response/BadgeResponse.java](src/main/java/com/dehaze/dto/response/BadgeResponse.java)
- [src/main/java/com/dehaze/dto/response/XpAwardResult.java](src/main/java/com/dehaze/dto/response/XpAwardResult.java)

### Endpoints

- `GET /api/profile/xp`
- `GET /api/profile/badges`

### What it does

Gamification tracks:

- XP
- level
- badge ownership
- current streak
- longest streak

### How it is implemented

- `awardXp()` increments XP and checks for level-up.
- `getXpProfile()` builds the user’s current level snapshot and next-level progress.
- `getAllBadgesForUser()` merges all badge definitions with the user’s earned badges.
- `checkAndAwardBadges()` evaluates several achievement conditions.
- `updateStreak()` advances or resets the streak based on the last active day.

### Why this design

- XP and badge logic are centralized so every feature awards progress the same way.
- Database-driven levels and badges let product teams tune progression without changing code.

### Better alternatives

- Hard-coded level thresholds in Java would be faster to read but much harder to change later.
- A separate gamification microservice would scale differently, but it would be overkill for this codebase.

---

## 6.8 Challenges

### Files

- [src/main/java/com/dehaze/controller/ChallengeController.java](src/main/java/com/dehaze/controller/ChallengeController.java)
- [src/main/java/com/dehaze/service/ChallengeService.java](src/main/java/com/dehaze/service/ChallengeService.java)
- [src/main/java/com/dehaze/repository/ChallengeRepository.java](src/main/java/com/dehaze/repository/ChallengeRepository.java)
- [src/main/java/com/dehaze/model/Challenge.java](src/main/java/com/dehaze/model/Challenge.java)
- [src/main/java/com/dehaze/dto/request/CreateFriendChallengeRequest.java](src/main/java/com/dehaze/dto/request/CreateFriendChallengeRequest.java)
- [src/main/java/com/dehaze/dto/response/ChallengeResponse.java](src/main/java/com/dehaze/dto/response/ChallengeResponse.java)
- [src/main/java/com/dehaze/scheduler/ChallengeScheduler.java](src/main/java/com/dehaze/scheduler/ChallengeScheduler.java)

### Endpoints

- `GET /api/challenges/daily`
- `GET /api/challenges/weekly`
- `GET /api/challenges/friends`
- `GET /api/challenges/history`
- `POST /api/challenges/friend`
- `POST /api/challenges/{id}/accept`
- `POST /api/challenges/{id}/complete`

### What it does

Challenges encourage repeated engagement through:

- daily challenges
- weekly challenges
- friend challenges

### Why this design

- Scheduled generation makes the experience repeatable and predictable.
- Friend challenges add a social incentive without requiring a complex social feed.

---

## 6.9 Leaderboard

### Files

- [src/main/java/com/dehaze/controller/LeaderboardController.java](src/main/java/com/dehaze/controller/LeaderboardController.java)
- [src/main/java/com/dehaze/service/LeaderboardService.java](src/main/java/com/dehaze/service/LeaderboardService.java)
- [src/main/java/com/dehaze/repository/LeaderboardScoreRepository.java](src/main/java/com/dehaze/repository/LeaderboardScoreRepository.java)
- [src/main/java/com/dehaze/model/LeaderboardScore.java](src/main/java/com/dehaze/model/LeaderboardScore.java)
- [src/main/java/com/dehaze/model/LeaderboardScoreId.java](src/main/java/com/dehaze/model/LeaderboardScoreId.java)
- [src/main/java/com/dehaze/scheduler/LeaderboardScheduler.java](src/main/java/com/dehaze/scheduler/LeaderboardScheduler.java)

### Endpoints

- `GET /api/leaderboard/global`
- `GET /api/leaderboard/friends`
- `GET /api/leaderboard/me`

### What it does

The leaderboard ranks users by weekly or monthly score and supports:

- global leaderboard
- friends-only leaderboard
- current user rank snapshot

### How it is implemented

- Weekly and monthly periods are derived from the current date.
- The score entity uses a composite ID: user + period type + period start.
- Ranking is calculated from repository queries.

### Why composite keys are used

A leaderboard record is naturally identified by the user and the time period. A composite key avoids a surrogate ID that adds no business value.

---

## 6.10 Friends and social graph

### Files

- [src/main/java/com/dehaze/controller/FriendController.java](src/main/java/com/dehaze/controller/FriendController.java)
- [src/main/java/com/dehaze/service/FriendService.java](src/main/java/com/dehaze/service/FriendService.java)
- [src/main/java/com/dehaze/repository/FriendshipRepository.java](src/main/java/com/dehaze/repository/FriendshipRepository.java)
- [src/main/java/com/dehaze/model/Friendship.java](src/main/java/com/dehaze/model/Friendship.java)
- [src/main/java/com/dehaze/dto/request/AddFriendRequest.java](src/main/java/com/dehaze/dto/request/AddFriendRequest.java)
- [src/main/java/com/dehaze/dto/response/FriendResponse.java](src/main/java/com/dehaze/dto/response/FriendResponse.java)

### Endpoints

- `POST /api/friends`
- `GET /api/friends`
- `DELETE /api/friends/{id}`

### What it does

- Adds a friend by username.
- Lists accepted friendships.
- Removes a friendship.

### How it is implemented

- Friendship lookup is bidirectional.
- Self-friendship is blocked.
- Duplicate friendships are blocked.
- The friend count is also used for badge checks.

### Why this design

- Username lookup is easy to use in client flows.
- Bidirectional lookup makes the API simpler for the client.

### Better alternatives

- Using friend request / accept / reject flows would be more realistic, but it adds more states and screens.
- The current approach is simpler for KT and for an MVP.

---

## 6.11 Subscriptions

### Files

- [src/main/java/com/dehaze/controller/SubscriptionController.java](src/main/java/com/dehaze/controller/SubscriptionController.java)
- [src/main/java/com/dehaze/service/SubscriptionService.java](src/main/java/com/dehaze/service/SubscriptionService.java)
- [src/main/java/com/dehaze/repository/SubscriptionTransactionRepository.java](src/main/java/com/dehaze/repository/SubscriptionTransactionRepository.java)
- [src/main/java/com/dehaze/repository/AdViewRepository.java](src/main/java/com/dehaze/repository/AdViewRepository.java)
- [src/main/java/com/dehaze/model/SubscriptionTransaction.java](src/main/java/com/dehaze/model/SubscriptionTransaction.java)
- [src/main/java/com/dehaze/model/AdView.java](src/main/java/com/dehaze/model/AdView.java)
- [src/main/java/com/dehaze/dto/response/SubscriptionStatusResponse.java](src/main/java/com/dehaze/dto/response/SubscriptionStatusResponse.java)

### Endpoints

- `GET /api/subscription/status`
- `POST /api/subscription/ad-view`
- `POST /api/subscription/verify`

### What it does

The subscription module supports:

- trial status
- premium subscription activation
- rewarded ad unlock tracking
- simple eligibility checks for giveaways

### How it is implemented

- The user starts in trial mode.
- `recordAdView()` logs a rewarded ad and can grant a 24-hour unlock.
- `verifyPurchase()` prevents duplicate transaction IDs, records the subscription transaction, and sets the user to premium.

### Why this design

- It keeps subscription state in the backend, not in the client.
- Transaction deduplication prevents replay or accidental double-activation.

### Better alternatives

- A real store verification provider would be better for production purchase validation.
- The current implementation is sufficient for local development and early integration.

---

## 6.12 Profile

### Files

- [src/main/java/com/dehaze/controller/ProfileController.java](src/main/java/com/dehaze/controller/ProfileController.java)
- [src/main/java/com/dehaze/service/GamificationService.java](src/main/java/com/dehaze/service/GamificationService.java)
- [src/main/java/com/dehaze/service/AuthService.java](src/main/java/com/dehaze/service/AuthService.java)

### Endpoints

- `GET /api/profile`
- `GET /api/profile/xp`
- `GET /api/profile/badges`

### What it does

This is the consolidated profile surface for the client.

### Why this design

- Keeps “my account” screens simple.
- Reuses existing services instead of duplicating query logic.

---

## 6.13 LLM providers

### Files

- [src/main/java/com/dehaze/llm/LLMProvider.java](src/main/java/com/dehaze/llm/LLMProvider.java)
- [src/main/java/com/dehaze/llm/MockLLMProvider.java](src/main/java/com/dehaze/llm/MockLLMProvider.java)
- [src/main/java/com/dehaze/llm/OpenAILLMProvider.java](src/main/java/com/dehaze/llm/OpenAILLMProvider.java)
- [src/main/java/com/dehaze/llm/OllamaLLMProvider.java](src/main/java/com/dehaze/llm/OllamaLLMProvider.java)
- [src/main/java/com/dehaze/llm/LLMProviderFactory.java](src/main/java/com/dehaze/llm/LLMProviderFactory.java)

### Why the abstraction exists

The backend can run with:

- `mock` for local development
- `openai` for hosted inference
- `ollama` for local/private inference

### Why this is better than hard-coding one provider

- You can develop without paying for a model.
- You can switch providers without changing business code.
- Tests can use the mock provider.

---

## 6.14 Scheduled jobs

### Files

- [src/main/java/com/dehaze/scheduler/ChallengeScheduler.java](src/main/java/com/dehaze/scheduler/ChallengeScheduler.java)
- [src/main/java/com/dehaze/scheduler/LeaderboardScheduler.java](src/main/java/com/dehaze/scheduler/LeaderboardScheduler.java)
- [src/main/java/com/dehaze/scheduler/EmbeddingScheduler.java](src/main/java/com/dehaze/scheduler/EmbeddingScheduler.java)
- [src/main/java/com/dehaze/scheduler/TaskRatingScheduler.java](src/main/java/com/dehaze/scheduler/TaskRatingScheduler.java)

### What they do

- generate scheduled challenges
- aggregate leaderboard scores
- update missing embeddings
- decay old activity ratings

### Why scheduling is used

These jobs are background maintenance tasks. They do not need to block the user request path.

---

## 6.15 Exception handling

### Files

- [src/main/java/com/dehaze/exception/GlobalExceptionHandler.java](src/main/java/com/dehaze/exception/GlobalExceptionHandler.java)
- [src/main/java/com/dehaze/exception/BadRequestException.java](src/main/java/com/dehaze/exception/BadRequestException.java)
- [src/main/java/com/dehaze/exception/ResourceNotFoundException.java](src/main/java/com/dehaze/exception/ResourceNotFoundException.java)
- [src/main/java/com/dehaze/exception/UnauthorizedException.java](src/main/java/com/dehaze/exception/UnauthorizedException.java)
- [src/main/java/com/dehaze/exception/DuplicateResourceException.java](src/main/java/com/dehaze/exception/DuplicateResourceException.java)
- [src/main/java/com/dehaze/dto/response/ErrorResponse.java](src/main/java/com/dehaze/dto/response/ErrorResponse.java)

### Why this matters

The backend uses domain exceptions so the client gets a predictable HTTP response shape instead of raw stack traces.

---

## 7) Database design

### Flyway migrations

- [src/main/resources/db/migration/V1__enable_extensions.sql](src/main/resources/db/migration/V1__enable_extensions.sql)
- [src/main/resources/db/migration/V2__initial_schema.sql](src/main/resources/db/migration/V2__initial_schema.sql)
- [src/main/resources/db/migration/V3__seed_data.sql](src/main/resources/db/migration/V3__seed_data.sql)

### Why Flyway is used instead of Hibernate auto-DDL

- schema is versioned
- migrations are repeatable and reviewable
- production rollout is safer
- changes are visible in Git

### Important schema characteristics

- PostgreSQL extensions enabled:
  - `uuid-ossp`
  - `vector`
- vector columns for semantic search
- JSONB-style fields for usage analytics
- array columns for preferences and app lists
- composite keys for leaderboard and user badges
- audit timestamps on entities

### Why PostgreSQL is a good fit here

- It handles relational data well.
- It supports JSON and array fields.
- It supports pgvector for semantic similarity.
- It keeps the whole backend stack simpler than mixing multiple datastores early on.

---

## 8) Build and run guide

## 8.1 Prerequisites

Install:

- Java 21
- Maven 3.6+
- Docker and Docker Compose

### Check versions

```bash
java -version
mvn -version
docker --version
docker compose version
```

## 8.2 Start PostgreSQL

From the repository root:

```bash
cd /home/abhishek/projects/random/dehaze
docker compose up -d postgres
```

This starts PostgreSQL on port `5432`.

### Default local DB settings

- database: `dehaze`
- user: `dehaze`
- password: `dehaze_dev_password`

## 8.3 Run the backend in dev mode

From `dehaze-backend/`:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Why the `dev` profile is used

The dev profile enables:

- local DB settings
- SQL logging
- easier debugging
- more verbose health info

### If you want explicit JVM debug port startup

```bash
mvn spring-boot:run \
  -Dspring-boot.run.profiles=dev \
  -Dspring-boot.run.jvmArguments="-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005"
```

## 8.4 Build the backend

```bash
mvn clean package
```

To skip tests during a quick build:

```bash
mvn clean package -DskipTests
```

## 8.5 Run tests

```bash
mvn test
```

## 8.6 Verify the backend

```bash
curl http://localhost:8080/actuator/health
```

Expected result should contain `UP`.

---

## 9) Debug guide in VS Code

## Option A: attach debugger to Maven run

### Step 1
Start the backend with JDWP enabled on port `5005`.

### Step 2
Create `.vscode/launch.json` in the backend workspace with:

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Attach to Dehaze Backend",
      "request": "attach",
      "hostName": "localhost",
      "port": 5005
    }
  ]
}
```

### Step 3
In VS Code:

1. open the Run and Debug panel
2. choose `Attach to Dehaze Backend`
3. press F5
4. set breakpoints in service or controller files
5. trigger the API call again

## Option B: debug directly from VS Code Java tooling

If the Java extension is installed, you can also use the built-in debugger to run or attach to the Spring Boot app.

### Why attach-debug is preferred here

- It works with the existing Maven run command.
- It avoids creating a second process tree.
- It is easy to reproduce for KT and production-like debugging.

---

## 10) Postman collection

The backend repository includes local API collections under:

- [postman/dehaze-local.postman_collection.json](postman/dehaze-local.postman_collection.json)
- [postman/dehaze-local.postman_environment.json](postman/dehaze-local.postman_environment.json)

Use these for quick manual API verification.

---

## 11) Key implementation rationale and trade-offs

### JWT instead of server sessions

**Chosen because:** stateless and mobile-friendly.

**Alternative:** server sessions.

**Why not sessions:** they require server-side session storage and are less convenient for distributed mobile APIs.

### Access token + refresh token instead of one long-lived token

**Chosen because:** better security and revocation flexibility.

**Alternative:** one long-lived token.

**Why not one token:** if leaked, it stays valid too long.

### PostgreSQL + Flyway instead of auto-created schema

**Chosen because:** controlled migrations and portable environments.

**Alternative:** Hibernate `ddl-auto=update`.

**Why not update:** it is convenient in dev, but unsafe and opaque for KT and production.

### JPQL/native queries instead of pure derived methods

**Chosen because:** business queries need aggregation, time windows, and vector search.

**Alternative:** only derived repository methods.

**Why not only derived queries:** they cannot express the full set of analytics and ranking logic cleanly.

### Service-layer transactions instead of controller logic

**Chosen because:** business rules stay testable and reusable.

**Alternative:** put logic in controllers.

**Why not controllers:** they become hard to maintain and harder to test.

### Caffeine instead of Redis

**Chosen because:** simpler local setup and no extra infrastructure.

**Alternative:** Redis.

**Why Redis might be better:** distributed cache and shared rate limits.

**Why Caffeine is better here:** lower operational cost for a single-node or dev setup.

### logback rolling file appender instead of console-only logs

**Chosen because:** KT and debugging need persistent logs.

**Alternative:** console-only logging.

**Why not console-only:** logs disappear when the terminal closes.

---

## 12) Common development flow

1. Start PostgreSQL.
2. Run the backend with the `dev` profile.
3. Open Swagger UI or Postman.
4. Register a user.
5. Log in and capture JWTs.
6. Call onboarding.
7. Create activities.
8. Trigger interventions and check-ins.
9. Observe XP, badges, and leaderboard changes.
10. Inspect `logs/dehaze-backend.log` if something fails.

---

## 13) Troubleshooting

### Backend starts but login fails

Check:

- user exists in the DB
- password matches BCrypt hash
- the DB is reachable
- refresh token hash updates are allowed in the active transaction

### Logs are missing

Check:

- you started the app from `dehaze-backend/`
- `logs/` exists or can be created
- the app has permission to write to that directory

### Actuator health is down

Check:

- PostgreSQL is running
- the datasource URL is correct
- Flyway migrations succeeded

### API returns 401

Check:

- you sent `Authorization: Bearer <access_token>`
- the token is not expired
- you are not sending the refresh token in place of the access token

---

## 14) Important file index

### Boot / config

- [src/main/java/com/dehaze/DehazeApplication.java](src/main/java/com/dehaze/DehazeApplication.java)
- [src/main/java/com/dehaze/config/SecurityConfig.java](src/main/java/com/dehaze/config/SecurityConfig.java)
- [src/main/java/com/dehaze/config/DehazeConfig.java](src/main/java/com/dehaze/config/DehazeConfig.java)
- [src/main/java/com/dehaze/config/JwtConfig.java](src/main/java/com/dehaze/config/JwtConfig.java)
- [src/main/java/com/dehaze/config/CorsConfig.java](src/main/java/com/dehaze/config/CorsConfig.java)
- [src/main/resources/application.yml](src/main/resources/application.yml)
- [src/main/resources/application-dev.yml](src/main/resources/application-dev.yml)
- [src/main/resources/logback-spring.xml](src/main/resources/logback-spring.xml)

### Auth / security

- [src/main/java/com/dehaze/service/AuthService.java](src/main/java/com/dehaze/service/AuthService.java)
- [src/main/java/com/dehaze/security/JwtTokenProvider.java](src/main/java/com/dehaze/security/JwtTokenProvider.java)
- [src/main/java/com/dehaze/security/JwtAuthenticationFilter.java](src/main/java/com/dehaze/security/JwtAuthenticationFilter.java)
- [src/main/java/com/dehaze/security/RateLimitFilter.java](src/main/java/com/dehaze/security/RateLimitFilter.java)

### Core features

- [src/main/java/com/dehaze/service/ActivityService.java](src/main/java/com/dehaze/service/ActivityService.java)
- [src/main/java/com/dehaze/service/InterventionService.java](src/main/java/com/dehaze/service/InterventionService.java)
- [src/main/java/com/dehaze/service/CheckinService.java](src/main/java/com/dehaze/service/CheckinService.java)
- [src/main/java/com/dehaze/service/UsageStatsService.java](src/main/java/com/dehaze/service/UsageStatsService.java)
- [src/main/java/com/dehaze/service/RecommendationService.java](src/main/java/com/dehaze/service/RecommendationService.java)
- [src/main/java/com/dehaze/service/GamificationService.java](src/main/java/com/dehaze/service/GamificationService.java)
- [src/main/java/com/dehaze/service/ChallengeService.java](src/main/java/com/dehaze/service/ChallengeService.java)
- [src/main/java/com/dehaze/service/LeaderboardService.java](src/main/java/com/dehaze/service/LeaderboardService.java)
- [src/main/java/com/dehaze/service/FriendService.java](src/main/java/com/dehaze/service/FriendService.java)
- [src/main/java/com/dehaze/service/SubscriptionService.java](src/main/java/com/dehaze/service/SubscriptionService.java)

### Web layer

- [src/main/java/com/dehaze/controller/AuthController.java](src/main/java/com/dehaze/controller/AuthController.java)
- [src/main/java/com/dehaze/controller/ActivityController.java](src/main/java/com/dehaze/controller/ActivityController.java)
- [src/main/java/com/dehaze/controller/InterventionController.java](src/main/java/com/dehaze/controller/InterventionController.java)
- [src/main/java/com/dehaze/controller/CheckinController.java](src/main/java/com/dehaze/controller/CheckinController.java)
- [src/main/java/com/dehaze/controller/UsageStatsController.java](src/main/java/com/dehaze/controller/UsageStatsController.java)
- [src/main/java/com/dehaze/controller/RecommendationController.java](src/main/java/com/dehaze/controller/RecommendationController.java)
- [src/main/java/com/dehaze/controller/ChallengeController.java](src/main/java/com/dehaze/controller/ChallengeController.java)
- [src/main/java/com/dehaze/controller/LeaderboardController.java](src/main/java/com/dehaze/controller/LeaderboardController.java)
- [src/main/java/com/dehaze/controller/ProfileController.java](src/main/java/com/dehaze/controller/ProfileController.java)
- [src/main/java/com/dehaze/controller/FriendController.java](src/main/java/com/dehaze/controller/FriendController.java)
- [src/main/java/com/dehaze/controller/SubscriptionController.java](src/main/java/com/dehaze/controller/SubscriptionController.java)

### Persistence

- [src/main/java/com/dehaze/repository/UserRepository.java](src/main/java/com/dehaze/repository/UserRepository.java)
- [src/main/java/com/dehaze/repository/ActivityRepository.java](src/main/java/com/dehaze/repository/ActivityRepository.java)
- [src/main/java/com/dehaze/repository/InterventionRepository.java](src/main/java/com/dehaze/repository/InterventionRepository.java)
- [src/main/java/com/dehaze/repository/CheckinRepository.java](src/main/java/com/dehaze/repository/CheckinRepository.java)
- [src/main/java/com/dehaze/repository/UsageStatRepository.java](src/main/java/com/dehaze/repository/UsageStatRepository.java)
- [src/main/java/com/dehaze/repository/FriendshipRepository.java](src/main/java/com/dehaze/repository/FriendshipRepository.java)
- [src/main/java/com/dehaze/repository/LeaderboardScoreRepository.java](src/main/java/com/dehaze/repository/LeaderboardScoreRepository.java)

---

## 15) Short KT summary

If someone needs the one-minute version:

- Dehaze backend is a stateless Spring Boot API for behavioral redirection.
- It stores users, activities, interventions, check-ins, usage stats, friendships, subscriptions, badges, and leaderboard scores in PostgreSQL.
- JWT access tokens authorize requests; refresh tokens are rotated and hashed server-side.
- XP, levels, badges, streaks, challenges, and recommendations are handled in the service layer.
- Recommendations use rules first and LLMs as a fallback.
- Flyway manages schema changes, and logs are written to `logs/dehaze-backend.log`.
- The dev run command is `mvn spring-boot:run -Dspring-boot.run.profiles=dev`.
- VS Code debugging is done by attaching to port `5005`.
