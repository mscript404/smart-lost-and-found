DROP DATABASE IF EXISTS lostfound;
CREATE DATABASE lostfound CHARACTER SET utf8mb4;
USE lostfound;

CREATE TABLE users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE categories (
    category_id    INT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(60) NOT NULL UNIQUE,
    description    VARCHAR(255),
    priority       ENUM('HIGH','MEDIUM','LOW') NOT NULL,
    retention_days INT NOT NULL
);

CREATE TABLE item_reports (
    report_id               INT AUTO_INCREMENT PRIMARY KEY,
    report_type             ENUM('LOST','FOUND') NOT NULL,
    user_id                 INT NOT NULL,
    category_id             INT NOT NULL,
    title                   VARCHAR(120) NOT NULL,
    description             TEXT,
    color                   VARCHAR(40),
    brand                   VARCHAR(60),
    distinguishing_features TEXT,
    location_description    VARCHAR(255),
    event_date              DATE NOT NULL,
    photo_path              VARCHAR(255),
    status                  ENUM('OPEN','CLAIMED','RETURNED','RESOLVED','EXPIRED','CLOSED')
                            NOT NULL DEFAULT 'OPEN',
    verification_question   VARCHAR(255),
    verification_answer     VARCHAR(255),
    expiry_warned           TINYINT(1) NOT NULL DEFAULT 0,
    created_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)     REFERENCES users(user_id),
    FOREIGN KEY (category_id) REFERENCES categories(category_id),
    INDEX idx_type_status (report_type, status),
    INDEX idx_category (category_id),
    INDEX idx_event_date (event_date)
);

CREATE TABLE claims (
    claim_id              INT AUTO_INCREMENT PRIMARY KEY,
    found_report_id       INT NOT NULL,
    claimant_id           INT NOT NULL,
    lost_report_id        INT NULL,
    verification_question VARCHAR(255) NOT NULL,
    verification_answer   VARCHAR(255) NOT NULL,
    ownership_explanation TEXT NOT NULL,
    identifying_details   TEXT,
    status                ENUM('PENDING','UNDER_REVIEW','APPROVED','REJECTED','RETURNED',
                               'WITHDRAWN','ESCALATED','EXPIRED') NOT NULL DEFAULT 'PENDING',
    reviewer_id           INT NULL,
    decision_reason       VARCHAR(500),
    decision_date         TIMESTAMP NULL,
    auto_rejected         TINYINT(1) NOT NULL DEFAULT 0,
    appeal_reason         VARCHAR(500),
    appeal_date           TIMESTAMP NULL,
    escalation_reason     ENUM('AUTO_REJECTED') NULL,
    no_show_count         INT NOT NULL DEFAULT 0,
    reminder_sent         TINYINT(1) NOT NULL DEFAULT 0,
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (found_report_id) REFERENCES item_reports(report_id),
    FOREIGN KEY (claimant_id)     REFERENCES users(user_id),
    FOREIGN KEY (lost_report_id)  REFERENCES item_reports(report_id),
    FOREIGN KEY (reviewer_id)     REFERENCES users(user_id),
    INDEX idx_claim_status (status)
);

CREATE TABLE claim_history (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    claim_id   INT NOT NULL,
    changed_by INT NULL,
    old_status VARCHAR(20) NULL,
    new_status VARCHAR(20) NOT NULL,
    reason     VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (claim_id)   REFERENCES claims(claim_id),
    FOREIGN KEY (changed_by) REFERENCES users(user_id)
);

CREATE TABLE pickup_slots (
    slot_id    INT AUTO_INCREMENT PRIMARY KEY,
    claim_id   INT NOT NULL,
    slot_start DATETIME NOT NULL,
    status     ENUM('AVAILABLE','BOOKED','COMPLETED','NO_SHOW','CANCELLED')
               NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (claim_id) REFERENCES claims(claim_id),
    UNIQUE KEY uq_slot (claim_id, slot_start)
);

CREATE TABLE match_results (
    match_id        INT AUTO_INCREMENT PRIMARY KEY,
    lost_report_id  INT NOT NULL,
    found_report_id INT NOT NULL,
    score           DECIMAL(5,4) NOT NULL,
    breakdown_json  TEXT,
    user_decision   ENUM('NONE','NOT_A_MATCH') NOT NULL DEFAULT 'NONE',
    computed_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_pair (lost_report_id, found_report_id),
    FOREIGN KEY (lost_report_id)  REFERENCES item_reports(report_id) ON DELETE CASCADE,
    FOREIGN KEY (found_report_id) REFERENCES item_reports(report_id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    notification_id   INT AUTO_INCREMENT PRIMARY KEY,
    user_id           INT NOT NULL,
    type              ENUM('POSSIBLE_MATCH','CLAIM_UPDATE','REPORT_UPDATE') NOT NULL,
    message           VARCHAR(300) NOT NULL,
    related_report_id INT NULL,
    related_claim_id  INT NULL,
    is_read           TINYINT(1) NOT NULL DEFAULT 0,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)           REFERENCES users(user_id) ON DELETE CASCADE,
    FOREIGN KEY (related_report_id) REFERENCES item_reports(report_id) ON DELETE SET NULL,
    FOREIGN KEY (related_claim_id)  REFERENCES claims(claim_id) ON DELETE SET NULL,
    INDEX idx_user_unread (user_id, is_read)
);

CREATE TABLE activity_log (
    activity_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL,
    report_id   INT NULL,
    claim_id    INT NULL,
    action      VARCHAR(60) NOT NULL,
    details     VARCHAR(500),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id)   REFERENCES users(user_id),
    FOREIGN KEY (report_id) REFERENCES item_reports(report_id) ON DELETE SET NULL,
    FOREIGN KEY (claim_id)  REFERENCES claims(claim_id) ON DELETE SET NULL,
    INDEX idx_activity_user (user_id, created_at)
);

INSERT INTO categories (name, description, priority, retention_days) VALUES
('Everyday Essentials', 'Keys, phones, wallets and cards, bags', 'HIGH', 90),
('Documents', 'Receipts, paperwork, passports', 'HIGH', 90),
('Electronics', 'Chargers, cameras, earbuds, laptops, USB', 'MEDIUM', 60),
('Clothes', 'Hats, gloves, scarves, jackets, ties', 'MEDIUM', 60),
('Small and Portable Items', 'Bottles, glasses, small jewelry, umbrellas, pens', 'LOW', 30);