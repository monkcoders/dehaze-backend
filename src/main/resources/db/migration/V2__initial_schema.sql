-- V2: Core schema — all tables, indexes, and constraints

-- ===================== USERS =====================
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    scroll_triggers TEXT[] DEFAULT '{}',
    sleep_start TIME DEFAULT '23:00',
    sleep_end TIME DEFAULT '07:00',
    office_start TIME,
    office_end TIME,
    office_days INT[] DEFAULT '{}',
    monitored_apps TEXT[] DEFAULT '{com.instagram.android,com.google.android.youtube,com.twitter.android,com.zhiliaoapp.musically,com.reddit.frontpage,com.snapchat.android,com.facebook.katana}',
    onboarding_complete BOOLEAN DEFAULT FALSE,
    subscription_status VARCHAR(20) DEFAULT 'trial',
    trial_start_date TIMESTAMP,
    subscription_expiry TIMESTAMP,
    xp INTEGER DEFAULT 0,
    level INTEGER DEFAULT 1,
    current_streak INTEGER DEFAULT 0,
    longest_streak INTEGER DEFAULT 0,
    last_active_date DATE,
    profile_embedding vector(1536),
    country VARCHAR(100),
    city VARCHAR(100),
    fcm_token TEXT,
    refresh_token_hash VARCHAR(255),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- ===================== ACTIVITIES =====================
CREATE TABLE activities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL,
    duration_min INTEGER DEFAULT 5,
    duration_max INTEGER DEFAULT 30,
    icon VARCHAR(10),
    times_completed INTEGER DEFAULT 0,
    times_suggested INTEGER DEFAULT 0,
    times_skipped INTEGER DEFAULT 0,
    consecutive_skips INTEGER DEFAULT 0,
    dynamic_rating DOUBLE PRECISION DEFAULT 0.5,
    preferred_time_slots TEXT[] DEFAULT '{}',
    task_embedding vector(1536),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- ===================== GLOBAL TASKS =====================
CREATE TABLE global_tasks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    category VARCHAR(50) NOT NULL,
    avg_completion_rate DOUBLE PRECISION DEFAULT 0,
    total_users INTEGER DEFAULT 0,
    task_embedding vector(1536),
    created_at TIMESTAMP DEFAULT NOW()
);

-- ===================== INTERVENTIONS =====================
CREATE TABLE interventions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    activity_id UUID REFERENCES activities(id) ON DELETE SET NULL,
    scroll_trigger VARCHAR(50),
    trigger_type VARCHAR(20) DEFAULT 'manual',
    trigger_app VARCHAR(255),
    scroll_duration_minutes INTEGER,
    status VARCHAR(20) DEFAULT 'pending',
    was_productive BOOLEAN,
    mood VARCHAR(20),
    xp_earned INTEGER DEFAULT 0,
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW()
);

-- ===================== CHECKINS =====================
CREATE TABLE checkins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL,
    duration_minutes INTEGER,
    activity_done TEXT,
    was_productive BOOLEAN,
    mood VARCHAR(20),
    matched_activity_id UUID REFERENCES activities(id),
    away_session_id UUID,
    community_tip TEXT,
    xp_earned INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT NOW()
);

-- ===================== USAGE STATS =====================
CREATE TABLE usage_stats (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    date DATE NOT NULL,
    total_screen_time_minutes INTEGER DEFAULT 0,
    unlock_count INTEGER DEFAULT 0,
    notification_count INTEGER DEFAULT 0,
    pickup_count INTEGER DEFAULT 0,
    social_media_minutes INTEGER DEFAULT 0,
    longest_session_minutes INTEGER DEFAULT 0,
    hourly_breakdown JSONB DEFAULT '{}',
    app_usage JSONB DEFAULT '{}',
    synced BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE(user_id, date)
);

-- ===================== BADGES =====================
CREATE TABLE badges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    icon VARCHAR(10),
    xp_reward INTEGER DEFAULT 50
);

-- ===================== USER BADGES =====================
CREATE TABLE user_badges (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    badge_id UUID NOT NULL REFERENCES badges(id),
    earned_at TIMESTAMP DEFAULT NOW(),
    PRIMARY KEY (user_id, badge_id)
);

-- ===================== CHALLENGES =====================
CREATE TABLE challenges (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    type VARCHAR(20) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    target_metric VARCHAR(50),
    target_value INTEGER,
    xp_reward INTEGER,
    created_by UUID REFERENCES users(id),
    assigned_to UUID REFERENCES users(id),
    opponent_id UUID REFERENCES users(id),
    status VARCHAR(20) DEFAULT 'active',
    starts_at TIMESTAMP,
    expires_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW()
);

-- ===================== FRIENDSHIPS =====================
CREATE TABLE friendships (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    friend_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(20) DEFAULT 'accepted',
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE(user_id, friend_id)
);

-- ===================== SUBSCRIPTION TRANSACTIONS =====================
CREATE TABLE subscription_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    provider VARCHAR(20) NOT NULL,
    transaction_id VARCHAR(255),
    amount_paise INTEGER,
    currency VARCHAR(10) DEFAULT 'INR',
    status VARCHAR(20),
    period_start TIMESTAMP,
    period_end TIMESTAMP,
    receipt_data TEXT,
    created_at TIMESTAMP DEFAULT NOW()
);

-- ===================== AD VIEWS =====================
CREATE TABLE ad_views (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    ad_type VARCHAR(20),
    ad_category VARCHAR(50),
    viewed_at TIMESTAMP DEFAULT NOW(),
    unlock_expires_at TIMESTAMP
);

-- ===================== LEADERBOARD SCORES =====================
CREATE TABLE leaderboard_scores (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    username VARCHAR(50),
    weekly_score INTEGER DEFAULT 0,
    monthly_score INTEGER DEFAULT 0,
    level INTEGER DEFAULT 1,
    streak INTEGER DEFAULT 0,
    badge_count INTEGER DEFAULT 0,
    period_start DATE NOT NULL,
    period_type VARCHAR(10) NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW(),
    PRIMARY KEY (user_id, period_start, period_type)
);

-- ===================== LEVELS =====================
CREATE TABLE levels (
    level INTEGER PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    min_xp INTEGER NOT NULL
);

-- ===================== INDEXES =====================
CREATE INDEX idx_interventions_user_date ON interventions(user_id, created_at DESC);
CREATE INDEX idx_interventions_status ON interventions(user_id, status);
CREATE INDEX idx_checkins_user_date ON checkins(user_id, created_at DESC);
CREATE INDEX idx_checkins_type ON checkins(user_id, type);
CREATE INDEX idx_activities_user ON activities(user_id, is_active);
CREATE INDEX idx_activities_rating ON activities(user_id, dynamic_rating DESC);
CREATE INDEX idx_usage_stats_user_date ON usage_stats(user_id, date DESC);
CREATE INDEX idx_challenges_user ON challenges(assigned_to, status);
CREATE INDEX idx_challenges_opponent ON challenges(opponent_id, status);
CREATE INDEX idx_leaderboard_weekly ON leaderboard_scores(period_type, period_start, weekly_score DESC);
CREATE INDEX idx_leaderboard_monthly ON leaderboard_scores(period_type, period_start, monthly_score DESC);
CREATE INDEX idx_friendships_user ON friendships(user_id, status);
CREATE INDEX idx_friendships_friend ON friendships(friend_id, status);
CREATE INDEX idx_ad_views_user ON ad_views(user_id, unlock_expires_at DESC);
CREATE INDEX idx_subscription_tx_user ON subscription_transactions(user_id, created_at DESC);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_username ON users(username);

-- pgvector HNSW indexes (work on empty tables, better recall than IVFFlat)
CREATE INDEX idx_activities_embedding ON activities USING hnsw (task_embedding vector_cosine_ops);
CREATE INDEX idx_global_tasks_embedding ON global_tasks USING hnsw (task_embedding vector_cosine_ops);
CREATE INDEX idx_users_embedding ON users USING hnsw (profile_embedding vector_cosine_ops);
