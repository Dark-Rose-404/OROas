-- ============================================================
-- MySQL Database Schema (English naming)
-- Generated from UML Class Diagram
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- TABLE: users  (Naudotojas — base class)
-- ------------------------------------------------------------
CREATE TABLE users (
    id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    first_name          VARCHAR(100)    NOT NULL,
    last_name           VARCHAR(100)    NOT NULL,
    phone_number        VARCHAR(30),
    email               VARCHAR(255)    NOT NULL UNIQUE,
    password            VARCHAR(255)    NOT NULL,
    date_of_birth       DATE,
    gender              VARCHAR(20),
    registration_date   DATE            NOT NULL DEFAULT (CURRENT_DATE),
    user_type           ENUM('user','administrator','supervisor','participant','organizer') NOT NULL DEFAULT 'user'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: administrators  (Administratorius)
-- ------------------------------------------------------------
CREATE TABLE administrators (
    id              BIGINT UNSIGNED PRIMARY KEY,
    confirmed_by    BIGINT UNSIGNED,                        -- self-ref 0..1
    CONSTRAINT fk_admin_user         FOREIGN KEY (id)           REFERENCES users (id)           ON DELETE CASCADE,
    CONSTRAINT fk_admin_confirmed_by FOREIGN KEY (confirmed_by) REFERENCES administrators (id)  ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: supervisors  (Prižiūrėtojas)
-- ------------------------------------------------------------
CREATE TABLE supervisors (
    id BIGINT UNSIGNED PRIMARY KEY,
    CONSTRAINT fk_supervisor_user FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: participants  (Dalyvis)
-- ------------------------------------------------------------
CREATE TABLE participants (
    id      BIGINT UNSIGNED PRIMARY KEY,
    address VARCHAR(255),
    rating  DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT fk_participant_user FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: organizers  (Organizatorius)
-- ------------------------------------------------------------
CREATE TABLE organizers (
    id     BIGINT UNSIGNED PRIMARY KEY,
    rating DOUBLE NOT NULL DEFAULT 0,
    CONSTRAINT fk_organizer_user FOREIGN KEY (id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: requests  (Prašymas)
-- ------------------------------------------------------------
CREATE TABLE requests (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    status          ENUM('approved','pending','rejected') NOT NULL DEFAULT 'pending',
    submission_date DATE            NOT NULL DEFAULT (CURRENT_DATE),
    author_id       BIGINT UNSIGNED NOT NULL,   -- participant (author) 1
    organizer_id    BIGINT UNSIGNED NOT NULL,   -- organizer 1
    supervisor_id   BIGINT UNSIGNED,            -- supervisor 0..1
    CONSTRAINT fk_request_author     FOREIGN KEY (author_id)     REFERENCES participants (id) ON DELETE CASCADE,
    CONSTRAINT fk_request_organizer  FOREIGN KEY (organizer_id)  REFERENCES organizers (id),
    CONSTRAINT fk_request_supervisor FOREIGN KEY (supervisor_id) REFERENCES supervisors (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: applications (Organizer requests)
-- ------------------------------------------------------------
CREATE TABLE applications (
    id                BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT UNSIGNED NOT NULL,
    application_type  VARCHAR(50)     NOT NULL DEFAULT 'ORGANIZER_REQUEST',
    status            ENUM('approved','pending','rejected') NOT NULL DEFAULT 'pending',
    created_at        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_by_admin_id BIGINT UNSIGNED,
    CONSTRAINT fk_application_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_application_admin FOREIGN KEY (approved_by_admin_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: tasks  (Užduotis)
-- ------------------------------------------------------------
CREATE TABLE tasks (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    number          INT             NOT NULL,
    description     TEXT,
    category        ENUM('physical','logical','historical','mathematics','geography','creative') NOT NULL,
    difficulty      DOUBLE          NOT NULL DEFAULT 1.0,
    points          DOUBLE          NOT NULL DEFAULT 0,
    address         VARCHAR(255),
    coordinate_x    DOUBLE,
    coordinate_y    DOUBLE,
    sequence_number INT             NOT NULL,
    creator_id      BIGINT UNSIGNED NOT NULL,   -- organizer (creator)
    supervisor_id   BIGINT UNSIGNED,            -- supervisor 0..*
    CONSTRAINT fk_task_creator    FOREIGN KEY (creator_id)    REFERENCES organizers (id),
    CONSTRAINT fk_task_supervisor FOREIGN KEY (supervisor_id) REFERENCES supervisors (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: task_completions  (Užduoties atlikimas)
-- ------------------------------------------------------------
CREATE TABLE task_completions (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    completed       TINYINT(1)      NOT NULL DEFAULT 0,
    duration        DOUBLE,
    arrival_date    DATE,
    departure_date  DATE,
    task_id         BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_task_completion_task FOREIGN KEY (task_id) REFERENCES tasks (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: events  (Renginys)
-- ------------------------------------------------------------
CREATE TABLE events (
    id            BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(255),
    description   TEXT,
    start_date    DATE,
    end_date      DATE,
    start_address VARCHAR(255),
    start_coordinate_x    DOUBLE,
    start_coordinate_y    DOUBLE,
    end_address   VARCHAR(255),
    end_coordinate_x    DOUBLE,
    end_coordinate_y    DOUBLE,
    status        ENUM('not_started','started','finished','cancelled') NOT NULL DEFAULT 'not_started',
    thumbnail     VARCHAR(500),
    organizer_id  BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_event_organizer FOREIGN KEY (organizer_id) REFERENCES organizers (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: event_tasks  (Renginys sudarytas iš Užduotis — 1..*)
-- ------------------------------------------------------------
CREATE TABLE event_tasks (
    event_id BIGINT UNSIGNED NOT NULL,
    task_id  BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (event_id, task_id),
    CONSTRAINT fk_event_tasks_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE,
    CONSTRAINT fk_event_tasks_task  FOREIGN KEY (task_id)  REFERENCES tasks (id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: reviews  (Atsiliepimas)
-- ------------------------------------------------------------
CREATE TABLE reviews (
    id                       BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    title                    VARCHAR(255),
    detailed_text            TEXT,
    rating                   DOUBLE          NOT NULL DEFAULT 0,
    recipient_participant_id BIGINT UNSIGNED,   -- participant receiver 0..*
    recipient_organizer_id   BIGINT UNSIGNED,   -- organizer receiver 0..*
    author_id                BIGINT UNSIGNED,   -- participant author
    CONSTRAINT fk_review_recipient_participant FOREIGN KEY (recipient_participant_id) REFERENCES participants (id) ON DELETE SET NULL,
    CONSTRAINT fk_review_recipient_organizer   FOREIGN KEY (recipient_organizer_id)   REFERENCES organizers (id)   ON DELETE SET NULL,
    CONSTRAINT fk_review_author                FOREIGN KEY (author_id)                REFERENCES participants (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: groups  (Grupė)
-- ------------------------------------------------------------
CREATE TABLE `groups` (
    id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    group_number   INT             NOT NULL,
    final_result   DOUBLE          DEFAULT 0,
    created_date   DATE            NOT NULL DEFAULT (CURRENT_DATE),
    event_id       BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_group_event FOREIGN KEY (event_id) REFERENCES events (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: group_members  (Grupės narys)
-- ------------------------------------------------------------
CREATE TABLE group_members (
       id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
       role           ENUM('participant','leader') NOT NULL DEFAULT 'participant',
       group_id       BIGINT UNSIGNED NOT NULL,
       participant_id BIGINT UNSIGNED NOT NULL,
       CONSTRAINT fk_group_member_group       FOREIGN KEY (group_id)       REFERENCES `groups` (id)       ON DELETE CASCADE,
       CONSTRAINT fk_group_member_participant FOREIGN KEY (participant_id) REFERENCES participants (id)   ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: registrations  (Registracija)
-- ------------------------------------------------------------
CREATE TABLE registrations (
       id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
       date           DATE            NOT NULL DEFAULT (CURRENT_DATE),
       participant_id BIGINT UNSIGNED NOT NULL,
       event_id       BIGINT UNSIGNED NOT NULL,
       group_id       BIGINT UNSIGNED,
       CONSTRAINT fk_registration_participant FOREIGN KEY (participant_id) REFERENCES participants (id) ON DELETE CASCADE,
       CONSTRAINT fk_registration_event       FOREIGN KEY (event_id)       REFERENCES events (id)       ON DELETE CASCADE,
       CONSTRAINT fk_registration_group       FOREIGN KEY (group_id)       REFERENCES `groups` (id)     ON DELETE SET NULL,
       UNIQUE KEY uq_registration (participant_id, event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: free_days  (Day / Laisva diena)
-- ------------------------------------------------------------
CREATE TABLE free_days (
    id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    date           DATE            NOT NULL,
    participant_id BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_free_day_participant FOREIGN KEY (participant_id) REFERENCES participants (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: group_task_completions  (Grupė atlieka Užduoties atlikimas)
-- ------------------------------------------------------------
CREATE TABLE group_task_completions (
    group_id           BIGINT UNSIGNED NOT NULL,
    task_completion_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (group_id, task_completion_id),
    CONSTRAINT fk_gtc_group      FOREIGN KEY (group_id)           REFERENCES `groups` (id)           ON DELETE CASCADE,
    CONSTRAINT fk_gtc_completion FOREIGN KEY (task_completion_id) REFERENCES task_completions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- END OF SCHEMA
-- ============================================================


SET FOREIGN_KEY_CHECKS = 0;

-- Users
INSERT INTO users (id, first_name, last_name, email, password, user_type) VALUES
      (1, 'Jonas', 'Jonaitis', 'jonas@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'participant'),
      (2, 'Petras', 'Petraitis', 'petras@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'participant'),
      (3, 'Ona', 'Onaitė', 'ona@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'participant'),
      (4, 'Tomas', 'Tomaitis', 'tomas@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'participant'),
      (5, 'Laura', 'Lauraitė', 'laura@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'participant'),
      (6, 'Marius', 'Mariukas', 'marius@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'organizer'),
      (7, 'Domas', 'Domaitis', 'domas@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'supervisor'),
      (8, 'Lina', 'Linaite', 'lina@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'supervisor'),
      (9, 'Lukas', 'Lukaitis', 'lukas@test.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.', 'supervisor');

INSERT INTO supervisors (id) VALUES (7);
INSERT INTO supervisors (id) VALUES (8);
INSERT INTO supervisors (id) VALUES (9);

-- Participants
INSERT INTO participants (id, rating) VALUES (1, 4.5), (2, 3.0), (3, 5.0), (4, 2.5), (5, 4.0);

-- Organizers
INSERT INTO organizers (id, rating) VALUES (6, 4.8);

-- Events (mix of statuses to test all cases)
INSERT INTO events (id, name, description, start_date, end_date, status, organizer_id) VALUES
       (1, 'Pavasario orientacinis', 'Miesto orientacinis žygis', '2026-06-01', '2026-06-01', 'not_started', 6),
       (2, 'Vasaros iššūkis', 'Miško maršrutas', '2026-07-15', '2026-07-15', 'not_started', 6),
       (3, 'Baigtas renginys', 'Jau pasibaigęs', '2025-01-01', '2025-01-01', 'finished', 6);

-- Groups (for event 1)
INSERT INTO `groups` (id, group_number, final_result, created_date, event_id) VALUES
      (1, 1, 85.5, '2026-04-01', 1),
      (2, 2, 72.0, '2026-04-01', 2);

-- Group members
-- Group 1: Jonas (leader), Petras, Ona
INSERT INTO group_members (id, role, group_id, participant_id) VALUES
       (1, 'leader',      1, 1),
       (2, 'participant', 1, 2),
       (3, 'participant', 1, 3),
       (4, 'leader',      2, 4),
       (5, 'participant', 2, 5),
       (6, 'participant', 2, 1);



-- Registrations (participants registered to event 1)
INSERT INTO registrations (participant_id, event_id, group_id) VALUES
       (1, 1, 1),
       (2, 1, 1),
       (3, 1, 1),
       (4, 1, 2),
       (5, 1, 2);

-- Reviews (about Jonas from Petras and Ona)
INSERT INTO reviews (title, detailed_text, rating, recipient_participant_id, author_id) VALUES
    ('Puikus komandos draugas', 'Labai gerai dirbo komandoje.', 5, 1, 2),
    ('Greitas ir tikslus', 'Visada laiku atliko užduotis.', 4, 1, 3),
    ('Neblogas', 'Galėjo daugiau prisidėti.', 3, 2, 1);

-- Add to your INSERT section in schema.sql
INSERT INTO events (id, name, description, start_date, end_date, status, organizer_id) VALUES
    (4, 'Rudens žygis', 'Rudens orientacinis maršrutas', '2026-10-01', '2026-10-01', 'not_started', 6);

-- Register all participants for event 4 so they appear as candidates
INSERT INTO registrations (participant_id, event_id, group_id) VALUES
               (1, 4, NULL),
               (2, 4, NULL),
               (3, 4, NULL),
               (4, 4, NULL),
               (5, 4, NULL);

INSERT INTO tasks (id, number, description, category, difficulty, points, address, coordinate_x, coordinate_y, sequence_number, creator_id, supervisor_id) VALUES
(1, 1, 'Find the first checkpoint and solve a logic puzzle', 'logical', 1.5, 10, 'Vilnius Old Town', '54.6872', '25.2797', 1, 6, 8),
(2, 2, 'Answer geography question at landmark', 'geography', 2.0, 15, 'Gedimino pr.', '54.6892', '25.2798', 2, 6, 7),
(3, 3, 'Complete math challenge', 'mathematics', 3.0, 20, 'Vingis Park', '54.6820', '25.2215', 3, 6, 7),
(4, 4, 'Creative team photo task', 'creative', 1.0, 5, 'Cathedral Square', '54.6853', '25.2878', 4, 6, 7),
(5, 5, 'Physical checkpoint activity', 'physical', 2.5, 25, 'Bernardine Garden', '54.6828', '25.2923', 5, 6, NULL);


INSERT INTO eventdb.users (first_name, last_name, email, password, date_of_birth, gender,
                           registration_date, user_type)
VALUES ('Barbora', 'Radvilaitė', 'barbra@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2024-05-14', null, DEFAULT, 'organizer');

INSERT INTO eventdb.organizers (id, rating)
VALUES (10, 5);

INSERT INTO eventdb.events (id, name, description, start_date, end_date, start_address, end_address, status, thumbnail,
                            organizer_id)
VALUES (6,'Grupinis TWO', 'porose', '2026-05-24', '2026-05-24', null, null, 'not_started', null, 10);





INSERT INTO eventdb.users (first_name, last_name, phone_number, email, password, date_of_birth, gender,
                           registration_date, user_type)
VALUES ('Tomato', 'Soup', null, 'tomato@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2024-05-16', null, DEFAULT, 'supervisor'),
       ('Potato', 'Soup', null, 'potato@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2024-05-18', null, DEFAULT, 'supervisor');

INSERT INTO eventdb.supervisors (id)
VALUES (11),
       (12);





INSERT INTO eventdb.users (first_name, last_name, phone_number, email, password, date_of_birth, gender,
                           registration_date, user_type)
VALUES ('Person', '13', null, 'person13@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2010-05-12', null, DEFAULT, 'participant'),
       ('Person', '14', null, 'person14@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2010-05-12', null, DEFAULT, 'participant'),
       ('Person', '15', null, 'person15@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2010-05-12', null, DEFAULT, 'participant'),
       ('Person', '16', null, 'person16@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2010-05-12', null, DEFAULT, 'participant'),
       ('Person', '17', null, 'person17@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2010-05-12', null, DEFAULT, 'participant'),
       ('Person', '18', null, 'person18@yay.com', '$2a$10$I/bxuVRvolftftTgoSS4X.7Aw9WBjHPZWb5Ze4Tk0toYRgYdn.RW.',
        '2010-05-12', null, DEFAULT, 'participant');





INSERT INTO eventdb.tasks (number, description, category, difficulty, points, address, coordinate_x, coordinate_y,
                           sequence_number, creator_id, supervisor_id)
VALUES (1, 'pirma', 'logical', 2, 25, null, null, null, 1, 10, 11),
       (2, 'antra', 'logical', 2, 25, null, null, null, 2, 10, 12),
       (3, 'trecia', 'logical', 2, 25, null, null, null, 3, 10, null),
       (4, 'ketvirta', 'logical', 2, 25, null, null, null, 4, 10, null);

INSERT INTO eventdb.event_tasks (event_id, task_id)
VALUES (6, 6),
       (6, 7),
       (6, 8),
       (6, 9);


INSERT INTO eventdb.participants (id, address, rating)
VALUES (13, null, 5),
       (14, null, 4),
       (15, null, 3.5),
       (16, null, 1),
       (17, null, 3),
       (18, null, 2.5);


INSERT INTO eventdb.registrations (date, participant_id, event_id, group_id)
VALUES (DEFAULT, 13, 6, null),
       (DEFAULT, 14, 6, null),
       (DEFAULT, 15, 6, null),
       (DEFAULT, 16, 6, null),
       (DEFAULT, 17, 6, null),
       (DEFAULT, 18, 6, null);


INSERT INTO eventdb.reviews (title, detailed_text, rating, recipient_participant_id, recipient_organizer_id, author_id)
VALUES ('Good teammate', 'Good teammate', 5, 13, null, 14);









SET FOREIGN_KEY_CHECKS = 1;

