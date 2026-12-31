-- Made-up people, posts and encrypted chats for the test server. The member "egzon" has the PIN 246810.
BEGIN;
CREATE TABLE users (
id INTEGER PRIMARY KEY AUTOINCREMENT,
username        VARCHAR(30)  NOT NULL COLLATE NOCASE,
display_name    VARCHAR(60)  NOT NULL COLLATE NOCASE,
email           VARCHAR(190) NOT NULL COLLATE NOCASE,
bio             VARCHAR(280) NOT NULL DEFAULT '',
location        VARCHAR(80)  NOT NULL DEFAULT '',
website         VARCHAR(190) NOT NULL DEFAULT '',
avatar_path     VARCHAR(190) NULL,
is_private      INTEGER   NOT NULL DEFAULT 0,
discoverable    INTEGER   NOT NULL DEFAULT 1,
email_verified_at DATETIME   NULL,
last_seen_at    DATETIME     NULL,
created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP, role TEXT NOT NULL DEFAULT 'user', suspended_at DATETIME NULL,
UNIQUE (username),
UNIQUE (email)
);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (1, 'egzon', 'Egzon', 'egzon@example.test', 'Building EMChat in Skopje.', 'Skopje', 'https://emchat.social', NULL, 0, 1, '2026-10-28 23:20:47', '2026-12-30 11:20:49', '2026-10-28 23:20:47', 'admin', NULL);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (2, 'ana', 'Ana Dimitrova', 'ana@example.test', 'Cook. Sunday market, every Sunday. Menu ideas to @luka please', 'Ohrid', '', 'rest9.webp', 0, 1, '2026-10-28 23:20:47', '2026-12-30 11:20:49', '2026-10-28 23:20:47', 'user', NULL);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (3, 'luka', 'Luka Petrov', 'luka@example.test', 'Gym owner, early riser.', 'Bitola', '', 'gym6.webp', 0, 1, '2026-10-28 23:20:47', '2026-12-30 11:20:49', '2026-10-28 23:20:47', 'user', NULL);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (4, 'mira', 'Mira Koleva', 'mira@example.test', 'Interiors and too many plants', '', '', 'salon9.webp', 0, 1, '2026-10-28 23:20:47', NULL, '2026-10-28 23:20:47', 'user', NULL);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (5, 'stefan', 'Stefan Iliev', 'stefan@example.test', 'Trains, maps, long walks', '', '', NULL, 0, 1, '2026-10-28 23:20:47', NULL, '2026-10-28 23:20:47', 'user', NULL);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (6, 'elena', 'Elena Kostova', 'elena@example.test', '', 'Skopje', '', NULL, 1, 1, '2026-10-28 23:20:47', NULL, '2026-10-28 23:20:47', 'user', NULL);
INSERT INTO users (id, username, display_name, email, bio, location, website, avatar_path, is_private, discoverable, email_verified_at, last_seen_at, created_at, role, suspended_at) VALUES (7, 'daniel', 'Daniel Ristov', 'daniel@example.test', 'Table for two?', 'Tetovo', '', 'rest4.webp', 0, 1, '2026-10-28 23:20:47', '2026-12-30 11:20:49', '2026-10-28 23:20:47', 'user', NULL);
CREATE TABLE login_tokens (
id INTEGER PRIMARY KEY AUTOINCREMENT,
email        VARCHAR(190) NOT NULL COLLATE NOCASE,
token_hash   CHAR(64)     NOT NULL,
purpose      VARCHAR(20)  NOT NULL DEFAULT 'login',
expires_at   DATETIME     NOT NULL,
consumed_at  DATETIME     NULL,
created_ip   VARBINARY(16) NULL,
created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE posts (
id INTEGER PRIMARY KEY AUTOINCREMENT,
user_id      INTEGER NOT NULL,
body         VARCHAR(2000) NOT NULL DEFAULT '',
visibility   TEXT NOT NULL DEFAULT 'public',
reply_to_id  INTEGER NULL,
like_count   INTEGER NOT NULL DEFAULT 0,
reply_count  INTEGER NOT NULL DEFAULT 0,
created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
edited_at    DATETIME NULL,
deleted_at   DATETIME NULL
);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (1, 3, 'Older training note number 0', 'public', NULL, 0, 0, '2026-12-24 05:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (2, 3, 'Older training note number 1', 'public', NULL, 0, 0, '2026-12-24 06:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (3, 3, 'Older training note number 2', 'public', NULL, 0, 0, '2026-12-24 07:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (4, 3, 'Older training note number 3', 'public', NULL, 0, 0, '2026-12-24 08:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (5, 3, 'Older training note number 4', 'public', NULL, 0, 0, '2026-12-24 09:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (6, 3, 'Older training note number 5', 'public', NULL, 0, 0, '2026-12-24 10:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (7, 3, 'Older training note number 6', 'public', NULL, 0, 0, '2026-12-24 11:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (8, 3, 'Older training note number 7', 'public', NULL, 0, 0, '2026-12-24 12:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (9, 3, 'Older training note number 8', 'public', NULL, 0, 0, '2026-12-24 13:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (10, 3, 'Older training note number 9', 'public', NULL, 0, 0, '2026-12-24 14:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (11, 3, 'Older training note number 10', 'public', NULL, 0, 0, '2026-12-24 15:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (12, 3, 'Older training note number 11', 'public', NULL, 0, 0, '2026-12-24 16:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (13, 3, 'Older training note number 12', 'public', NULL, 0, 0, '2026-12-24 17:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (14, 3, 'Older training note number 13', 'public', NULL, 0, 0, '2026-12-24 18:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (15, 3, 'Older training note number 14', 'public', NULL, 0, 0, '2026-12-24 19:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (16, 3, 'Older training note number 15', 'public', NULL, 0, 0, '2026-12-24 20:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (17, 3, 'Older training note number 16', 'public', NULL, 0, 0, '2026-12-24 21:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (18, 3, 'Older training note number 17', 'public', NULL, 0, 0, '2026-12-24 22:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (19, 3, 'Older training note number 18', 'public', NULL, 0, 0, '2026-12-24 23:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (20, 3, 'Older training note number 19', 'public', NULL, 0, 0, '2026-12-25 00:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (21, 3, 'Older training note number 20', 'public', NULL, 0, 0, '2026-12-25 01:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (22, 3, 'Older training note number 21', 'public', NULL, 0, 0, '2026-12-25 02:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (23, 3, 'Older training note number 22', 'public', NULL, 0, 0, '2026-12-25 03:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (24, 3, 'Older training note number 23', 'public', NULL, 0, 0, '2026-12-25 04:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (25, 3, 'Older training note number 24', 'public', NULL, 0, 0, '2026-12-25 05:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (26, 3, 'Older training note number 25', 'public', NULL, 0, 0, '2026-12-25 06:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (27, 3, 'Older training note number 26', 'public', NULL, 0, 0, '2026-12-25 07:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (28, 3, 'Older training note number 27', 'public', NULL, 0, 0, '2026-12-25 08:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (29, 3, 'Older training note number 28', 'public', NULL, 0, 0, '2026-12-25 09:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (30, 3, 'Older training note number 29', 'public', NULL, 0, 0, '2026-12-25 10:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (31, 3, 'Older training note number 30', 'public', NULL, 0, 0, '2026-12-25 11:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (32, 3, 'Older training note number 31', 'public', NULL, 0, 0, '2026-12-25 12:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (33, 3, 'Older training note number 32', 'public', NULL, 0, 0, '2026-12-25 13:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (34, 3, 'Older training note number 33', 'public', NULL, 0, 0, '2026-12-25 14:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (35, 3, 'Older training note number 34', 'public', NULL, 0, 0, '2026-12-25 15:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (36, 3, 'Older training note number 35', 'public', NULL, 0, 0, '2026-12-25 16:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (37, 3, 'Older training note number 36', 'public', NULL, 0, 0, '2026-12-25 17:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (38, 3, 'Older training note number 37', 'public', NULL, 0, 0, '2026-12-25 18:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (39, 3, 'Older training note number 38', 'public', NULL, 0, 0, '2026-12-25 19:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (40, 3, 'Older training note number 39', 'public', NULL, 0, 0, '2026-12-25 20:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (41, 3, 'Older training note number 40', 'public', NULL, 0, 0, '2026-12-25 21:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (42, 3, 'Older training note number 41', 'public', NULL, 0, 0, '2026-12-25 22:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (43, 3, 'Older training note number 42', 'public', NULL, 0, 0, '2026-12-25 23:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (44, 3, 'Older training note number 43', 'public', NULL, 0, 0, '2026-12-26 00:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (45, 3, 'Older training note number 44', 'public', NULL, 0, 0, '2026-12-26 01:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (101, 2, 'Grandma''s recipe, finally nailed it. Took four tries and a lot of lemon.', 'public', NULL, 0, 1, '2026-12-30 11:08:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (102, 7, 'We open on Friday. First look inside, swipe through.', 'public', NULL, 0, 0, '2026-12-30 09:44:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (103, 3, 'Reminder that rest days count too.', 'public', NULL, 0, 0, '2026-12-30 08:10:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (104, 1, 'New look for EMChat is on its way. Tell @ana I''m still waiting for that cake. #emchat', 'public', NULL, 0, 0, '2026-12-30 05:40:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (105, 6, 'Only for followers', 'followers', NULL, 0, 0, '2026-12-30 04:40:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (106, 2, 'Second photo post', 'public', NULL, 0, 0, '2026-12-29 20:20:47', NULL, NULL);
INSERT INTO posts (id, user_id, body, visibility, reply_to_id, like_count, reply_count, created_at, edited_at, deleted_at) VALUES (107, 3, 'Save me a plate', 'public', 101, 0, 0, '2026-12-30 11:11:47', NULL, NULL);
CREATE TABLE post_media (
id INTEGER PRIMARY KEY AUTOINCREMENT,
post_id    INTEGER NOT NULL,
path       VARCHAR(190) NOT NULL,
width      INTEGER NOT NULL DEFAULT 0,
height     INTEGER NOT NULL DEFAULT 0,
alt        VARCHAR(280) NOT NULL DEFAULT '',
position   INTEGER NOT NULL DEFAULT 0
);
INSERT INTO post_media (id, post_id, path, width, height, alt, position) VALUES (1, 101, 'rest9.webp', 480, 480, '', 0);
INSERT INTO post_media (id, post_id, path, width, height, alt, position) VALUES (2, 102, 'rest4.webp', 480, 480, '', 0);
INSERT INTO post_media (id, post_id, path, width, height, alt, position) VALUES (3, 102, 'rest7.webp', 480, 480, '', 1);
INSERT INTO post_media (id, post_id, path, width, height, alt, position) VALUES (4, 102, 'rest8.webp', 480, 480, '', 2);
INSERT INTO post_media (id, post_id, path, width, height, alt, position) VALUES (5, 106, 'rest2.webp', 480, 480, '', 0);
CREATE TABLE follows (
follower_id  INTEGER NOT NULL,
followee_id  INTEGER NOT NULL,
status       TEXT NOT NULL DEFAULT 'accepted',
created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (follower_id, followee_id)
);
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (1, 2, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (1, 3, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (1, 7, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (2, 1, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (5, 1, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (1, 6, 'pending', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (2, 6, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (3, 2, 'accepted', '2026-12-30 11:20:47');
INSERT INTO follows (follower_id, followee_id, status, created_at) VALUES (4, 1, 'pending', '2026-12-30 11:20:47');
CREATE TABLE likes (
user_id    INTEGER NOT NULL,
post_id    INTEGER NOT NULL,
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (user_id, post_id)
);
CREATE TABLE comments (
id INTEGER PRIMARY KEY AUTOINCREMENT,
post_id    INTEGER NOT NULL,
user_id    INTEGER NOT NULL,
parent_id  INTEGER NULL,
body       VARCHAR(1000) NOT NULL,
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
deleted_at DATETIME NULL
);
CREATE TABLE blocks (
blocker_id INTEGER NOT NULL,
blocked_id INTEGER NOT NULL,
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (blocker_id, blocked_id)
);
CREATE TABLE mutes (
muter_id  INTEGER NOT NULL,
muted_id  INTEGER NOT NULL,
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (muter_id, muted_id)
);
CREATE TABLE notifications (
id INTEGER PRIMARY KEY AUTOINCREMENT,
user_id     INTEGER NOT NULL,
actor_id    INTEGER NOT NULL,
type        VARCHAR(20) NOT NULL,
subject_id  INTEGER NULL,
read_at     DATETIME NULL,
created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (1, 1, 2, 'like', 104, NULL, '2026-12-30 11:12:47');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (2, 1, 5, 'follow', NULL, NULL, '2026-12-30 10:25:47');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (3, 1, 4, 'follow_request', NULL, NULL, '2026-12-30 10:20:47');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (4, 1, 3, 'comment', 104, NULL, '2026-12-30 09:10:47');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (5, 1, 2, 'mention', 101, NULL, '2026-12-28 11:00:47');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (6, 1, 7, 'like', 104, NULL, '2026-12-15 21:20:47');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (7, 1, 2, 'message', 1, NULL, '2026-12-30 11:20:50');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (8, 2, 1, 'message', 1, NULL, '2026-12-30 11:20:50');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (9, 1, 3, 'message', 2, NULL, '2026-12-30 11:20:50');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (10, 1, 7, 'message', 3, NULL, '2026-12-30 11:20:50');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (11, 2, 1, 'message', 4, NULL, '2026-12-30 11:20:51');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (12, 1, 2, 'message', 4, NULL, '2026-12-30 11:20:51');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (13, 1, 3, 'message', 4, NULL, '2026-12-30 11:20:51');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (14, 2, 3, 'message', 4, NULL, '2026-12-30 11:20:51');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (15, 1, 7, 'message', 4, NULL, '2026-12-30 11:20:51');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (16, 2, 7, 'message', 4, NULL, '2026-12-30 11:20:51');
INSERT INTO notifications (id, user_id, actor_id, type, subject_id, read_at, created_at) VALUES (17, 3, 7, 'message', 4, NULL, '2026-12-30 11:20:51');
CREATE TABLE conversations (
id INTEGER PRIMARY KEY AUTOINCREMENT,
is_group   INTEGER NOT NULL DEFAULT 0,
title      VARCHAR(80) NOT NULL DEFAULT '',
photo_path VARCHAR(190) NULL,
created_by INTEGER NULL,
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
last_message_at DATETIME NULL
);
INSERT INTO conversations (id, is_group, title, photo_path, created_by, created_at, last_message_at) VALUES (1, 0, '', NULL, NULL, '2026-12-30 11:20:49', '2026-12-30 11:20:50');
INSERT INTO conversations (id, is_group, title, photo_path, created_by, created_at, last_message_at) VALUES (2, 0, '', NULL, NULL, '2026-12-30 11:20:50', '2026-12-30 11:20:50');
INSERT INTO conversations (id, is_group, title, photo_path, created_by, created_at, last_message_at) VALUES (3, 0, '', NULL, NULL, '2026-12-30 11:20:50', '2026-12-30 11:20:50');
INSERT INTO conversations (id, is_group, title, photo_path, created_by, created_at, last_message_at) VALUES (4, 1, 'Friday dinner', NULL, 1, '2026-12-30 11:20:51', '2026-12-30 11:20:51');
CREATE TABLE conversation_participants (
conversation_id INTEGER NOT NULL,
user_id         INTEGER NOT NULL,
role            TEXT NOT NULL DEFAULT 'member',
state           VARCHAR(12) NOT NULL DEFAULT 'active',
added_by        INTEGER NULL,
joined_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
last_read_at    DATETIME NULL,
cleared_at      DATETIME NULL,
PRIMARY KEY (conversation_id, user_id)
);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (1, 2, 'member', 'active', NULL, '2026-12-30 11:20:49', '2026-12-30 11:20:50', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (1, 1, 'member', 'active', NULL, '2026-12-30 11:20:49', '2026-12-30 11:20:50', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (2, 3, 'member', 'active', NULL, '2026-12-30 11:20:50', '2026-12-30 11:20:50', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (2, 1, 'member', 'active', NULL, '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (3, 7, 'member', 'active', NULL, '2026-12-30 11:20:50', '2026-12-30 11:20:51', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (3, 1, 'member', 'active', NULL, '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (4, 1, 'admin', 'active', 1, '2026-12-30 11:20:51', '2026-12-30 11:20:51', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (4, 2, 'member', 'active', 1, '2026-12-30 11:20:51', '2026-12-30 11:20:51', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (4, 3, 'member', 'active', 1, '2026-12-30 11:20:51', '2026-12-30 11:20:51', NULL);
INSERT INTO conversation_participants (conversation_id, user_id, role, state, added_by, joined_at, last_read_at, cleared_at) VALUES (4, 7, 'member', 'active', 1, '2026-12-30 11:20:51', '2026-12-30 11:20:51', NULL);
CREATE TABLE messages (
id INTEGER PRIMARY KEY AUTOINCREMENT,
conversation_id INTEGER NOT NULL,
sender_id       INTEGER NOT NULL,
kind            VARCHAR(16) NOT NULL DEFAULT 'text',
reply_to_id     INTEGER NULL,
body            VARCHAR(4000) NOT NULL DEFAULT '',
created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
edited_at       DATETIME NULL,
deleted_at      DATETIME NULL
);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (1, 1, 2, 'text', NULL, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiJobDhIM0VQRTFZeVlYQ3FWLkN1SmxxQXZ1ck9JcDVTRDhSR0ZnM2JqYk93MVYwQTdVMXk3OFl2MjBwY1AxdWZhZmxieXRYdjg2OGNzQjNoZVMiLCIyIjoiTm5BZ2FHV0x4MVRUOEJkVi5XZEhTMlNTOTBsNE9rRm02Y21uNG11UGdVU0VTQ2lqbDAwMG91Q0NrY1N1RnBrakpLV085NXk5elJSdzA1WWJtIn0sIml2IjoiTXRvWmltV2NfZTdUYjliVCIsImN0IjoiUng1MUlKNGZJVkd5TkFtdFltZWtiUm1tR0FvU24yR2NnM25FdDEzcHFHSEI2YkdCa1NjQTVjUUJxaFBjUVJwQ2lVd2lsNndqUEpJOFJfT3RPN0xwdW9fTHFvSSJ9', '2026-12-30 11:20:49', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (2, 1, 2, 'text', NULL, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiJwQlNpaVZzQ09qU185TEFRLmhzY3ZkTGxqRWhpaHlEa1NuWTlLbEhGa21NaGF3ei1HSkxGRWVaV3lkenRoZXc3ZTd2MWQyd2UzLVlkUUtqOGgiLCIyIjoib1dPZHlUcDVnYlFSQ0Y1Uy5Zc2pFZERqa1hST01GdDAwVGNrMkc3ZGlrTXRRd0I0MnZyRWpLR3V2Q0hVdkliQUdZbFZuZHhvaFR0WlJET2tjIn0sIml2IjoiSzQtamZuTXVoZXYyeDR1SiIsImN0IjoiRjgwa0ROYzNzUWZJTGZBY0lWczlOQkFRVzZYanRmTjBvX1B3d0VyelZuV0FSRzEwU3FRS19CeVdpT2xLdDliaWhrU0drNGQzM3gzajdzSDF1TFkifQ', '2026-12-30 11:20:49', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (3, 1, 1, 'text', NULL, 'e2e2:eyJzIjoxLCJ3Ijp7IjEiOiJ4RWNWZWRfVjRUSGthYnR2LklaSUI3S0c1clliMjB5OEZUWXZrNm1YaWZCTHRtbzI0YmFxMXlTZ0x2RWVmVzNaLS1RZFExNWhxNG5Rengxc2MiLCIyIjoib3NLMFVnS2J5MGFmZzlIei53TG85UXlzRWpPZTFUSmVIZnh2Q2NJTzRsZl9ZR2VlN1JnWnZ4THlDNG5sVFNLZ0xCNjVjZTBWeEZhQk5Fck5hIn0sIml2IjoiWHYwWUlkeU9zcWJ0WkFkUSIsImN0Ijoia0ZBMXIwOTZLNnU3dHpFT3FuS1NxVmktOElJQkJzVXlwREEwTDVyZkdYc2xxck1ad0RVSE81MFdRTkRGVzB4YjE5d1FSNGNlREEifQ', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (4, 1, 1, 'text', NULL, 'e2e2:eyJzIjoxLCJ3Ijp7IjEiOiJ1SFRmLXFBN3hVazRhQ0liLksyY0FCRzFKNXVpVkFScTdnX1lmbThNZHhXUTdsanc0WEEzUjlBTkxhUFZCcEM0VmFzelpjZU9Lbm5BamROdzkiLCIyIjoidmVaVVpEUUZhVXBwRGxjcC5zRTFoaEVOd19TdEp4bnFsU3JOcHZiOFhrOEhtUTFEWWw3UFBaM3NnUXYxVDEzNDhhWXRkYlhpZDQ5dTBKaENXIn0sIml2IjoiMTd2LVh3WDBpRjlZTUk1MiIsImN0IjoiSE05amhqbmNiYW1QeWZJdE5FQVJaY0lhamNZcVN4cVVBZ2hHMHNVeF9oZkk1aDZhbUFjNXlCZDkyLWZxd2lyRXh2SVdOZW9oY2U0OFVqdnlISWhTWks0Y0dNUmpoWDljRGcifQ', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (5, 1, 2, 'text', 4, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiJuMGxDVlZsVFlVN0pfS3ZQLjRGdmdjZ1d2TEZmamh4UXVuRmhuTUVGOXRtaWdueWRKd3lBSzJKYjF3eWt5MFVmTV82THFqREVCcjlNOWJPdWgiLCIyIjoiU2lVdUtzQUo3N2xicXN3OC5UbU1uTlpsUmotaXNoaGVYY0tkSC0xb2NEQ0t0R2FQVnM4bmlncmlHZmdSZHFrVkhmYjR4TU1qUmlQQUdsSWs2In0sIml2IjoiWTdSVkNyYm9KQURzanJqTyIsImN0IjoiMFFVWmdfODlfS0VfSDNDc1U1eDlIUGFISk5EY1U5N0xMTWZiakI0WTVqQWtLMHB1S3J1M0VGVFM1YkxtQUlJUW9pTGhodlB0ZUVMc3dCTlF0b04yM2hCRXRyU2VIUSJ9', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (6, 1, 2, 'text', NULL, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiJtcmxiMko2b1BTVFVBbW4wLi1CaTNrMlRkZGhjMmNFbTdHMDRzdFBjZHhybDd5Q2tJdEwtYzUzRWRyNERaWkhwQnRkTWdFQmNwUzNPV0tDR20iLCIyIjoiUGJ4U3E0SjhCN0U2MXNRUy4yNGpqYWNoS183SXZJNXVCUi0xR1FxanFmRV9BeUh4azhzdjlRTk91SENzdlVwbnR6RWZ5UFFxZU9KZzkweHhvIn0sIml2IjoiYjVmZHVOWGdrbEtGUEFySyIsImN0IjoiRnB1ZDU2NzlXWDVOSnRwMm1TSWM3YXdwaUFXTlJ3TTdsLVpMakw1OHBPWVBlTzNaU3VyZU1wVGw5cWQ1QXRiQjNmcHNSOTJ2dnc2YmRBNjZDRVE2S3dBdGVSZ2YzdDh3NVpla1NEUHFMVks2eGRoREd6Z2NjdGg4YjljLVdHUHhxTGJ0U1JLMTlkZGt4cFpscFJ5ekZYUThROVY5ZHNrcFdYWlJPR21lS0tLaFQwVzVNYmxCR3Vud09GdXdOeU5rbGh3M1ZlUTlDclVfa2E5b0VaTXdzSHdHZDhsX1pWVkJ5SkhjRVEifQ', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (7, 1, 2, 'text', NULL, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiJSNzY2cGR5ZFRTMmtidWYwLlpXd3cxbDB5V0I5LWRwSEhaMGR6RU9TcDBWaHczVi1xLVM2aE9tZmowRTM2N1BnRXdFZEpPZ0paaGRNYjlZd1oiLCIyIjoiaUxmRUZuLXppdUxPVlVxUS4wZlFRQnRhT3NCN0dwVS1UV0ppaHNnMGFEXy1QbzA4UEJiOF92MTlhVGlLNmR3M2ZrVUdndTJYRVFMUGI0Nk1nIn0sIml2IjoiS29KNHJ3dXBjRjR5d1VfcSIsImN0IjoidkttVW5kS0M3em1BMFVGYmVIS2pUdnZqMXY2LUpHcnF4M3A4OUdTYjJ1YmNjYVVRY0ZFemFZSmVEQ0VPakE3M1MyRkFYT2FBcTYySjdfeDdzVkpjTm5ieTJPaG1sRzQifQ', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (8, 1, 1, 'text', NULL, 'e2e2:eyJzIjoxLCJ3Ijp7IjEiOiJFSWV3LWFSbUZ6UjdyVE5PLlRDZ0ozNEZhOVBnb2Zsd3dWcTM2d2VQMFhCR0FTMlZ1ZGR3WnlLel8wWkhnYmpmRktHRGVfZkFVTVhGbWota0EiLCIyIjoiUXhweGtjdWxITVA1cVRrSi52NVR6cG1CdzZpU0phdjJZVUpzZzctYWd0dzV0TmkyVldEMGJMZEM5YV9KMkhSWGg0LUc3LWE0WmptbUwwdmdiIn0sIml2IjoiSVlCMnBhVGRxYlAzRmlfSiIsImN0Ijoib0NFWnd6ejNuMjRNd2ZrWkllQ0VIcnp4cDltYkt2cW9LZlFiZGpZTkJybUp1MHBZREpfVWVFOG1jYnpJckh4ajc1Vzl4LVEifQ', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (9, 1, 1, 'text', NULL, 'e2e2:eyJzIjoxLCJ3Ijp7IjEiOiJXV0ZqckRxSDUzeEFOcngzLlk5dHdKR3UwOFNKeVhHU2dZSmRqenppX3FyVm5tX01jVUpBNFUzZ08yR3lJUlRsN0IxUGQ1dG83VkhDZ0dFSUUiLCIyIjoiR0gtQkwwWHo3TTlDRUUwaC5aTlh6VFdXMUpCakJzV1lCbXVGczRNMzljNmpUa1NJS3E5blFmYTBKRnI3WkJhR2IxdVh0aVk2LWdjWDk0MUwzIn0sIml2IjoiTW1jUlFuZV9rcGZ1dkFFcSIsImN0Ijoic2NYZTUwclphZ3cxa3I4OTlhOElaVXdSUGVHNEJTYkRrTERhNEpodVNwcmRFdlVkeTNObkVJbyJ9', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (10, 1, 2, 'text', NULL, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiJvV0cwV010MzY4aW50WmwzLk5fTWtQN2FfdUhIQlJJNWdoTklOQmJLNzBsZkthM25tYWdZWVlOMVdHWWRVTnNCSy11QjBwam0zdFh0bFBvVi0iLCIyIjoibDdPSlNBYUt1TVRoQno0Qy5rRDRMbFpCbFo0allQTHlRY0FzX21uVDBKaEp3bDhScG85RlVhNGZWYzZibVFEaXJFbHE3a3FIUHlKd1NXSDd3In0sIml2IjoiUmlvX1d2M2x1R2otandmMCIsImN0IjoiSm1UeXBjWTZtYmpGV1FnN1MyWXoyVnpvWS05UkxvTHYtUVVIS3RyeFZIbDEyRGpZVmpjY0xzaUQyVktDTUc2YkRwV0tRMGM0NGZvIn0', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (11, 2, 3, 'text', NULL, 'e2e2:eyJzIjozLCJ3Ijp7IjEiOiI3Z3pZM2NvX3lkajVERjF2LktBNWVrSVFmUlR4YlR5MWlTYUlSR2p2eDBfT1hiSXNMeUVjRHdRUU5GR19pOVBnUHl6dXZiMDY0d0czYzlHY3AiLCIzIjoiRFhYVzNWQlM1OFg5UHlaNS5RWkpqbmZJUDlSal9OQ3hTYkNnUlFJcjFfMWlRYTlqWF9TNmtNb0loVFkxUGFyVW5WQ202NGxrOVVfWTI3QlViIn0sIml2Ijoibms4RjNyZ2tTV01hNDNBUiIsImN0IjoiLUl0ek1nd1A0RU5UR1Jfc3NtRzZqWDF0dGxiOFBReWNmQ0lla21vc1JJdTZXWUFqc3hRMDRNbnZXX2hkUk9TUWt1X25lMWE1am5rQktBZm5CZklJS0V4NDNhWElNbFVWX2U5Q3dWcXRsVjRZNW90Ujc2VUFtdyJ9', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (12, 3, 7, 'text', NULL, 'e2e2:eyJzIjo0LCJ3Ijp7IjEiOiIwUnB0RkJ3eV9OQV9BeXcwLmxCWEtQSWQ4VzVWNGJQdXhoY0pNMGpzTndXQXNLMk1GMGluV3loNHp6bHdtU3ROeUhIbmFCczFUeE5mTGxsN2ciLCI0Ijoiall6V0R3aXVfVzlJWktRVi5uQk1RWTk0d1NORFNGVHJTMGpnYUxTMmFKWFVGQTZLcFJvaGpnWHZIWU5WV3k4aDUtdkI2WV9DeVhNWjk3cVM0In0sIml2IjoiZVlucWFWb3hIa0VRN0N3SyIsImN0IjoiUTN4aGdQMkxrMk9oNXpjcllHLUhITmxVVWY0RldLcWRIVTRfR2p0RU10anhHbE9mdmM4U1llVHhiVDNnQ1JndnZJaE9yOWowQ3VGR0lzczBfWFVfVDFBRHoyV0Z2NUEifQ', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (13, 3, 7, 'text', NULL, 'e2e2:eyJzIjo0LCJ3Ijp7IjEiOiJIVlNxVHhBR1pPZi1qN05xLm50eFVHNnF0V0tSOWNhLTZzX1lLSEF2ZzJBcF9iS3dFVHJvX3lZWV9HTzhlMmliR3FZUGpESDNVeHJ5bkRSdFgiLCI0IjoiTnc3Y3ZudlRFbVlYZUtrWi5NTDNyNmpPYkpldHFocFR2bElkQ3NzZkhHZF9MODVQTmhZTU5FbXBoNGN4azhlbWZfVGhlVDBfbGl3R0JLWmNIIn0sIml2IjoiSXNSSFNWaGtNdlFZVDhDQiIsImN0IjoiZFRzeHRYNHNodF9GUDZ4aDlfR1BESW9ENk14UWc3OUxHUm5va01RNUFiME1JNE9HUzc4Y005MG1JWWpOeTQxd1FSeWhTVW5MeVZMbnNmSnZYZyJ9', '2026-12-30 11:20:50', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (14, 4, 1, 'system', NULL, 'created the group', '2026-12-30 11:20:51', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (15, 4, 1, 'text', NULL, 'e2e2:eyJzIjoxLCJ3Ijp7IjEiOiIySGVXY1BweFh0MmU2WndDLk8yb1hCSHQwaXI2dTFqMGNrR21zUFJneXdHSXE1M2xRU3d3ZHJoNkkyOEZEU280ZTV4dUFLbllUYk5LUmpWMUUiLCIyIjoiZUsxQmgwM05PbnNQek00by5JQmR3alc2SDBwQk8yMER0bHFXUHFBaC1saE1pU2MxanMxRGFYWnFTQ2RwR1cxekdNMFBBOWhJWnBuOGJnRHdmIiwiMyI6IldtMlN5cmJMczVhQlY0UmYub29YNzFJNm1RNUxtS2diTndsM1BFcVd2dWs5SjBGNHpvRHlVM0l2b3FyTWRzS2VJNTE1SlJmOW9KNjEzMDkyOSIsIjQiOiI4YU84aTk2OTd2dEF0cHhSLm1mVnhwRWx0VW5KcnkyUkNhZUs4VmtYX0dIRGY1c2JwdjNKRzFtOTFfNE5oLS00UnQxbk8zcVlEdUNYTWZJQTgifSwiaXYiOiJlMEtwTEJDNFMtTmV0SDY2IiwiY3QiOiJ5Vl9penZaVHVnemxWeHNMUTdUekFxVWdnUDJTRXZWZkVVX0pCWHVTR2lDTFVnTk9CZjFWTE84VVdJRkxZZ1JlTlNKYjBsTlhxaldFUDB2eUhoSDVDLVA1In0', '2026-12-30 11:20:51', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (16, 4, 2, 'text', NULL, 'e2e2:eyJzIjoyLCJ3Ijp7IjEiOiI0S1ExZW5qZjZuRlZXb0lRLndQMmp0ZjFzdkczdDB6QnlfbFpnQ0JwV2JRNFFMUDFZTm50MTN4S2Rxdi14MXczdi1sR2l0dVJEcjIzSWhyM2EiLCIyIjoiM2xvRzRUeHdiZGVXRmJVOC5NN3BLRjRqNzlPUi1nWkNaMk5nQ2E4R21vQXFYVU9ubGMyaGpscFpXb0tYQVRndU5mb2ZELWRvUmtrQ3AzMnBPIiwiMyI6IlBoSm10V2lRUHFxRkdkdHMuZHI1dF9RU3BtWm1fRG5MN3ExaXdlQlVaWm9YbUhta211Tkw3RGRtNlZhZm9QSXNzRU1HbkhOaHRKbTFDVi10WiIsIjQiOiJrZ3VGR1pMQ283blhSZ1pLLkdJSWp0V2FLN19kTWR2dGpHY0hWSHJadmdHR1RSVVAtbVdmVkZlSHp6ZGZhTWdfRlhQNmNlNTFxTlFpc3VOakYifSwiaXYiOiIxWmhLT1dHY1IyTzhTbGY3IiwiY3QiOiJIZGZoRWRxZU1vd3ZaZTBXemp0NnhsZWJnaFVCWWp3RjdiSTlFQ1JQZWktR2JfVXpWcE8tb3ZpZWgzeEFxOEt1YjdiRXhGVjMxT2pQIn0', '2026-12-30 11:20:51', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (17, 4, 3, 'text', NULL, 'e2e2:eyJzIjozLCJ3Ijp7IjEiOiJoWDlMUUQwRUV1VTRUZlhYLnkwTkdmZmFlbWF5RlA4MUhtWVdzY0ZWNHotYTUycmd4UW9sdml4TjdvZ3d5cHJFXy1hU0hqTXZGRFV2M1dQQ1MiLCIyIjoicElxUUhSUGFZd2pzSFE3Yi5DUVAwcGpQVzhhcHFOOVVpUEtaaThFU1ZqWU5mVERma3FPeEVLeFJybEM3T3k1VXFicnY5dUZSVGtTQjNHbUUzIiwiMyI6Ik9tSjgzMEpTNmNvUEFQeUouRFFYYzFlUzloR0lscFVJSXdCY21IYWtTZTZwWWRvaWJnc19QUXlMNE5aN1dtNWt3U1gtTmVyMUVZTlg3OEdiSiIsIjQiOiJxUjNzY3hjUU5TcURuNGVuLmIwYXloVVpHTl9rTW00RXdRRGNFTUJnVDFHUzZEeTMwaWFtTXByR1NCUW42M0NqdTJCSVV5OW41Yy0zZGJxc0IifSwiaXYiOiI3dXhQM2RsVWEwUXZWdDVlIiwiY3QiOiI3TDBudTdxMUoxMGtEeEJ0emVBaDRadEFzNnpNUGU3cVZ0ejlNUl9VLXJrVGV2cGJzazdwT2tncDY0WVcxaEIxNDdLR0g0cXRYQVdhMWdmdjVpSnBpSnBGUTFHN3llM0cifQ', '2026-12-30 11:20:51', NULL, NULL);
INSERT INTO messages (id, conversation_id, sender_id, kind, reply_to_id, body, created_at, edited_at, deleted_at) VALUES (18, 4, 7, 'text', NULL, 'e2e2:eyJzIjo0LCJ3Ijp7IjEiOiJnZ29CNmFpNVREYzYwVlJxLmhzOG9sZXkzckxHTGVaU2dSTGRXZ1NNeVVJN1ZVWGoxQVhMa2hRSkxuWEd2T3U4NlBQV05xbnlQc1JMZUhjeDYiLCIyIjoiOUd0b1p1X3N3M2ZTUjFUYS5SeFFaeVRZZ01pSXB3UHJXV2pzMTVfUzhIMExQSGwyQ1dqSFFXRVF4VkFFc2s5Qm5GWXhrSGNEVDdVOUR0Y3hMIiwiMyI6IlJ6QXR0aF9Ma2g2cHdUbEMuYy11WlZOR3NxZGVrQXFENk1tdnZBQ0VkaDFING5sS2tjZUVEOExsUG4wQURvd3l4MVJmRTIwTUUxZUdMU1hSTyIsIjQiOiJBaXZpN21XUGVuMVAwSndULkhxRW9KS0RoV2gyOEt5Y2pnNVptQl9VRy1QRHF5X2FqTGlMUm5nUzNSd2JDbUxfQVNmbzI0VUt2OTRBdjhBcGMifSwiaXYiOiI5TUlVZ05TTzFLTTJpQUdxIiwiY3QiOiJFOGREeEJGSHhZMXh0eExFOGtRVTJpbVhxV0g1NWp2RDN3SS1sOGVvOGswYUhUX2hacUN2STc1c0ZvZXpTSHRkSUFnZVNmbHJWelhSelBockJTRkJCMi1Ea21DUS1uaUZiZyJ9', '2026-12-30 11:20:51', NULL, NULL);
CREATE TABLE message_hides (
message_id INTEGER NOT NULL,
user_id    INTEGER NOT NULL,
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (message_id, user_id)
);
CREATE TABLE message_attachments (
id INTEGER PRIMARY KEY AUTOINCREMENT,
message_id  INTEGER NOT NULL,
kind        TEXT NOT NULL DEFAULT 'file',
path        VARCHAR(190) NOT NULL,
name        VARCHAR(190) NOT NULL DEFAULT '',
mime        VARCHAR(100) NOT NULL DEFAULT '',
size        INTEGER NOT NULL DEFAULT 0,
width       INTEGER NOT NULL DEFAULT 0,
height      INTEGER NOT NULL DEFAULT 0
);
INSERT INTO message_attachments (id, message_id, kind, path, name, mime, size, width, height) VALUES (1, 6, 'file', 'messages/2026/12/c26020bd4c421a3dd4970ed915452c9f.bin', 'encrypted', 'application/octet-stream', 36900, 0, 0);
CREATE TABLE reports (
id INTEGER PRIMARY KEY AUTOINCREMENT,
reporter_id   INTEGER NOT NULL,
subject_type  TEXT NOT NULL,
subject_id    INTEGER NOT NULL,
reason        VARCHAR(60) NOT NULL DEFAULT '',
note          VARCHAR(500) NOT NULL DEFAULT '',
handled_at    DATETIME NULL,
created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, evidence TEXT NULL,
UNIQUE (reporter_id, subject_type, subject_id)
);
CREATE TABLE rate_limits (
bucket     VARCHAR(120) NOT NULL,
hits       INTEGER NOT NULL DEFAULT 0,
window_end DATETIME NOT NULL,
PRIMARY KEY (bucket)
);
CREATE TABLE e2e_links (
id INTEGER PRIMARY KEY AUTOINCREMENT,
user_id        INTEGER NOT NULL,
requester_pub  VARCHAR(255) NOT NULL,
device         VARCHAR(80)  NOT NULL DEFAULT '',
status         VARCHAR(12)  NOT NULL DEFAULT 'pending',
approver_pub   VARCHAR(255) NULL,
payload        TEXT   NULL,
created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP 
);
CREATE TABLE app_tokens (
id INTEGER PRIMARY KEY AUTOINCREMENT,
user_id      INTEGER NOT NULL,
token_hash   CHAR(64)     NOT NULL,
device       VARCHAR(80)  NOT NULL DEFAULT '',
last_used_at DATETIME     NOT NULL,
created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
UNIQUE (token_hash)
);
INSERT INTO app_tokens (user_id, token_hash, device, last_used_at, created_at) VALUES (1, lower(hex(randomblob(32))), 'Samsung SM-S911B', datetime('now','-3 hours'), datetime('now','-9 days'));
CREATE TABLE e2e_keys (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, public_key TEXT NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP);
INSERT INTO e2e_keys (id, user_id, public_key, created_at) VALUES (1, 1, 'MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE4Uk78m04eToMWt7r7q86ctSELkwStU86P0GKhHoX+bZuoebAYIC8Ow6Zo8ayvBuklNBx/47+C0SXGHx30vl/dw==', '2026-12-30 11:20:49');
INSERT INTO e2e_keys (id, user_id, public_key, created_at) VALUES (2, 2, 'MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAElmHuODMr95Z3lxqmdj7NCBlXk713/dTbGOkRfPBM09joWBzCWD5Lnj9HTI0qw1GGpD08XlwhcjC2DlTPwrYjrA==', '2026-12-30 11:20:49');
INSERT INTO e2e_keys (id, user_id, public_key, created_at) VALUES (3, 3, 'MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAECmGUCAAbUKksZduMxcjZBm9douBYa3qFc2TDGh/LIBdent4poHHlAQjTWHoIYT9Pa3yEZI+Dvf3Jam4zItcogA==', '2026-12-30 11:20:49');
INSERT INTO e2e_keys (id, user_id, public_key, created_at) VALUES (4, 7, 'MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE1opLf5D2xqudQK9vTafaKJAL5uvoEHReKXyr7/Yyx0SmOG/Cu5TJQPtFaNLaIghFa/EHEddNyoi13Jr85ghn7g==', '2026-12-30 11:20:49');
CREATE TABLE e2e_backups (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, keyring TEXT NOT NULL, salt TEXT NOT NULL, iterations INTEGER NOT NULL, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP);
INSERT INTO e2e_backups (id, user_id, keyring, salt, iterations, updated_at) VALUES (1, 1, 'lrbi5XuUiMOOuNUN:QIfP-QwNIjo4YMbbwluYPAuqmtntVXitYgTgIyez8AsBlZ1Ii9RW8e4vE2XfprXYhMzEnhkPLGNk6U0dPrBaQPoybLU4zbprp7eA0d10CKor0PkfQIENhM-VbMk_2xwWvN4hcYlezoE0NJpUkxaascO8Y0mrpZ3hVLpvNl4lwiamRqexMldSurzdqtcDrFLJzG6ZZAQBmu9cSxYVr3igMtilwG9WUYJdgf8SSKrisj_aPaITsKV3T92H6RBSGanmeGnhVeY61A4i0KU5U111J7K3Fk-UdTAGLB5d-wT3WcOzn0Y0_IA1qtYOm5vES2CvQjTR6A4BOyalbE3HgeIfMq_JxjGRNDjvjmfBXBFMuU4Q_kFZVKbKGGkyszuc4p4csECZMSaSGA7veH28XodSEyAFJYSENtNIwsiqusoZfXTHMFdXn0jD73xAWBEBoEinEqc9Wg', 'H4fcTUFY--xIq0IUQnA6Ow', 600000, '2026-12-30 11:20:51');
COMMIT;
