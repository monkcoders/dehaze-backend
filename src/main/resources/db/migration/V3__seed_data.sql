-- V3: Seed badge definitions
INSERT INTO badges (id, code, name, description, icon, xp_reward) VALUES
    (gen_random_uuid(), 'first_flame',     'First Flame',     'Complete your first Dehaze moment',                    '🔥', 50),
    (gen_random_uuid(), 'week_warrior',    'Week Warrior',    'Maintain a 7-day streak',                              '📅', 50),
    (gen_random_uuid(), 'month_master',    'Month Master',    'Maintain a 30-day streak',                             '🗓️', 50),
    (gen_random_uuid(), 'deep_focus',      'Deep Focus',      'Complete a single focus session over 2 hours',         '⏱️', 50),
    (gen_random_uuid(), 'sniper',          'Sniper',          'Complete 10 Dehaze moments without a single skip',     '🎯', 50),
    (gen_random_uuid(), 'early_bird',      'Early Bird',      'Complete a Dehaze moment before 7 AM',                 '🌅', 50),
    (gen_random_uuid(), 'night_owl',       'Night Owl',       'Complete a Dehaze moment after 10 PM',                 '🦉', 50),
    (gen_random_uuid(), 'century_club',    'Century Club',    'Reach 100 total Dehaze completions',                   '💯', 50),
    (gen_random_uuid(), 'iron_will',       'Iron Will',       'Complete 5 Dehaze moments in a single day',            '🏋️', 50),
    (gen_random_uuid(), 'phone_free_day',  'Phone Free Day',  'Total screen time under 1 hour (excluding calls)',     '📵', 50),
    (gen_random_uuid(), 'social_dehazer',  'Social Dehazer',  'Add 5 friends',                                        '🤝', 50),
    (gen_random_uuid(), 'crown',           'Crown',           'Reach #1 on global leaderboard for a week',            '👑', 50),
    (gen_random_uuid(), 'generous',        'Generous',        'Share 10 task tips with the community',                '🎁', 50);

-- V3: Seed level definitions (all 20 levels, interpolated between named milestones)
INSERT INTO levels (level, name, min_xp) VALUES
    (1,  'Newcomer',       0),
    (2,  'Aware',          100),
    (3,  'Dehazer',        300),
    (4,  'Focused',        600),
    (5,  'In Control',     1000),
    (6,  'Refocused',      1500),
    (7,  'Flow Master',    2000),
    (8,  'Disciplined',    3000),
    (9,  'Ascending',      4000),
    (10, 'Mind Architect', 5000),
    (11, 'Persistent',     6500),
    (12, 'Committed',      8000),
    (13, 'Unwavering',     9500),
    (14, 'Resolute',       11000),
    (15, 'Dehaze Legend',  12000),
    (16, 'Ascended',       14000),
    (17, 'Enlightened',    16500),
    (18, 'Mastered',       19000),
    (19, 'Transcending',   22000),
    (20, 'Transcendent',   25000);
