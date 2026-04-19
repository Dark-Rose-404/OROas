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
    coordinate_x    VARCHAR(100),
    coordinate_y    VARCHAR(100),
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
    name          VARCHAR(255)    NOT NULL,
    description   TEXT,
    start_date    DATE,
    end_date      DATE,
    start_address VARCHAR(255),
    end_address   VARCHAR(255),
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
    id       BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    role     ENUM('participant','leader') NOT NULL DEFAULT 'participant',
    group_id BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_group_member_group FOREIGN KEY (group_id) REFERENCES `groups` (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ------------------------------------------------------------
-- TABLE: registrations  (Registracija)
-- ------------------------------------------------------------
CREATE TABLE registrations (
    id             BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    date           DATE            NOT NULL DEFAULT (CURRENT_DATE),
    participant_id BIGINT UNSIGNED NOT NULL,
    group_id       BIGINT UNSIGNED NOT NULL,
    CONSTRAINT fk_registration_participant FOREIGN KEY (participant_id) REFERENCES participants (id) ON DELETE CASCADE,
    CONSTRAINT fk_registration_group       FOREIGN KEY (group_id)       REFERENCES `groups` (id)       ON DELETE CASCADE,
    UNIQUE KEY uq_registration (participant_id, group_id)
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
