CREATE TABLE client (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    code          VARCHAR(20)  NOT NULL,
    name          VARCHAR(120) NOT NULL,
    billing_email VARCHAR(190) NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_client PRIMARY KEY (id),
    CONSTRAINT uk_client_code UNIQUE (code)
);

CREATE TABLE app_user (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    email         VARCHAR(190) NOT NULL,
    password_hash VARCHAR(200) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    client_id     BIGINT       NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_app_user PRIMARY KEY (id),
    CONSTRAINT uk_app_user_email UNIQUE (email),
    CONSTRAINT fk_app_user_client FOREIGN KEY (client_id) REFERENCES client (id),
    CONSTRAINT ck_app_user_role CHECK (role IN ('CLIENT', 'ENGINEER', 'MANAGER', 'ADMIN')),
    INDEX ix_app_user_role (role, active)
);

CREATE TABLE business_calendar (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    name      VARCHAR(120) NOT NULL,
    time_zone VARCHAR(60)  NOT NULL,
    CONSTRAINT pk_business_calendar PRIMARY KEY (id),
    CONSTRAINT uk_business_calendar_name UNIQUE (name)
);

CREATE TABLE calendar_hours (
    calendar_id   BIGINT      NOT NULL,
    day_of_week   VARCHAR(10) NOT NULL,
    opens_minute  INT         NOT NULL,
    closes_minute INT         NOT NULL,
    CONSTRAINT pk_calendar_hours PRIMARY KEY (calendar_id, day_of_week, opens_minute),
    CONSTRAINT fk_calendar_hours_calendar FOREIGN KEY (calendar_id) REFERENCES business_calendar (id),
    CONSTRAINT ck_calendar_hours_range CHECK (opens_minute >= 0 AND closes_minute <= 1440 AND opens_minute < closes_minute)
);

CREATE TABLE calendar_holiday (
    calendar_id  BIGINT NOT NULL,
    holiday_date DATE   NOT NULL,
    CONSTRAINT pk_calendar_holiday PRIMARY KEY (calendar_id, holiday_date),
    CONSTRAINT fk_calendar_holiday_calendar FOREIGN KEY (calendar_id) REFERENCES business_calendar (id)
);

CREATE TABLE contract (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    client_id   BIGINT         NOT NULL,
    calendar_id BIGINT         NOT NULL,
    name        VARCHAR(120)   NOT NULL,
    starts_on   DATE           NOT NULL,
    ends_on     DATE           NOT NULL,
    hourly_rate DECIMAL(10, 2) NOT NULL,
    CONSTRAINT pk_contract PRIMARY KEY (id),
    CONSTRAINT fk_contract_client FOREIGN KEY (client_id) REFERENCES client (id),
    CONSTRAINT fk_contract_calendar FOREIGN KEY (calendar_id) REFERENCES business_calendar (id),
    CONSTRAINT ck_contract_dates CHECK (ends_on >= starts_on),
    CONSTRAINT ck_contract_rate CHECK (hourly_rate > 0),
    INDEX ix_contract_client_dates (client_id, starts_on, ends_on)
);

CREATE TABLE sla_policy (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    contract_id        BIGINT      NOT NULL,
    priority           VARCHAR(10) NOT NULL,
    response_minutes   INT         NOT NULL,
    resolution_minutes INT         NOT NULL,
    CONSTRAINT pk_sla_policy PRIMARY KEY (id),
    CONSTRAINT uk_sla_policy_priority UNIQUE (contract_id, priority),
    CONSTRAINT fk_sla_policy_contract FOREIGN KEY (contract_id) REFERENCES contract (id),
    CONSTRAINT ck_sla_policy_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_sla_policy_minutes CHECK (response_minutes > 0 AND resolution_minutes >= response_minutes)
);

CREATE TABLE skill (
    id   BIGINT      NOT NULL AUTO_INCREMENT,
    name VARCHAR(80) NOT NULL,
    CONSTRAINT pk_skill PRIMARY KEY (id),
    CONSTRAINT uk_skill_name UNIQUE (name)
);

CREATE TABLE engineer_skill (
    id       BIGINT NOT NULL AUTO_INCREMENT,
    user_id  BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    level    INT    NOT NULL,
    CONSTRAINT pk_engineer_skill PRIMARY KEY (id),
    CONSTRAINT uk_engineer_skill UNIQUE (user_id, skill_id),
    CONSTRAINT fk_engineer_skill_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_engineer_skill_skill FOREIGN KEY (skill_id) REFERENCES skill (id),
    CONSTRAINT ck_engineer_skill_level CHECK (level BETWEEN 1 AND 5)
);

CREATE TABLE ticket_category (
    id       BIGINT      NOT NULL AUTO_INCREMENT,
    name     VARCHAR(80) NOT NULL,
    skill_id BIGINT      NULL,
    CONSTRAINT pk_ticket_category PRIMARY KEY (id),
    CONSTRAINT uk_ticket_category_name UNIQUE (name),
    CONSTRAINT fk_ticket_category_skill FOREIGN KEY (skill_id) REFERENCES skill (id)
);

CREATE TABLE ticket (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    client_id          BIGINT        NOT NULL,
    contract_id        BIGINT        NOT NULL,
    category_id        BIGINT        NOT NULL,
    requester_id       BIGINT        NOT NULL,
    assignee_id        BIGINT        NULL,
    title              VARCHAR(160)  NOT NULL,
    description        VARCHAR(4000) NOT NULL,
    priority           VARCHAR(10)   NOT NULL,
    status             VARCHAR(20)   NOT NULL,
    created_at         DATETIME(6)   NOT NULL,
    response_due_at    DATETIME(6)   NOT NULL,
    resolution_due_at  DATETIME(6)   NOT NULL,
    first_responded_at DATETIME(6)   NULL,
    paused_at          DATETIME(6)   NULL,
    resolved_at        DATETIME(6)   NULL,
    closed_at          DATETIME(6)   NULL,
    version            BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_ticket PRIMARY KEY (id),
    CONSTRAINT fk_ticket_client FOREIGN KEY (client_id) REFERENCES client (id),
    CONSTRAINT fk_ticket_contract FOREIGN KEY (contract_id) REFERENCES contract (id),
    CONSTRAINT fk_ticket_category FOREIGN KEY (category_id) REFERENCES ticket_category (id),
    CONSTRAINT fk_ticket_requester FOREIGN KEY (requester_id) REFERENCES app_user (id),
    CONSTRAINT fk_ticket_assignee FOREIGN KEY (assignee_id) REFERENCES app_user (id),
    CONSTRAINT ck_ticket_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT ck_ticket_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'WAITING_CLIENT', 'RESOLVED', 'CLOSED')),
    INDEX ix_ticket_client_created (client_id, created_at),
    INDEX ix_ticket_status_due (status, resolution_due_at),
    INDEX ix_ticket_assignee_status (assignee_id, status),
    INDEX ix_ticket_created (created_at),
    INDEX ix_ticket_resolved (resolved_at)
);

CREATE TABLE ticket_comment (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    ticket_id  BIGINT        NOT NULL,
    author_id  BIGINT        NOT NULL,
    body       VARCHAR(4000) NOT NULL,
    internal   BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at DATETIME(6)   NOT NULL,
    CONSTRAINT pk_ticket_comment PRIMARY KEY (id),
    CONSTRAINT fk_ticket_comment_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id),
    CONSTRAINT fk_ticket_comment_author FOREIGN KEY (author_id) REFERENCES app_user (id),
    INDEX ix_ticket_comment_ticket (ticket_id, created_at)
);

CREATE TABLE ticket_event (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    ticket_id  BIGINT       NOT NULL,
    actor_id   BIGINT       NOT NULL,
    event_type VARCHAR(20)  NOT NULL,
    detail     VARCHAR(300) NOT NULL,
    created_at DATETIME(6)  NOT NULL,
    CONSTRAINT pk_ticket_event PRIMARY KEY (id),
    CONSTRAINT fk_ticket_event_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id),
    CONSTRAINT fk_ticket_event_actor FOREIGN KEY (actor_id) REFERENCES app_user (id),
    CONSTRAINT ck_ticket_event_type CHECK (event_type IN ('CREATED', 'ASSIGNED', 'STATUS_CHANGED')),
    INDEX ix_ticket_event_ticket (ticket_id, created_at)
);

CREATE TABLE escalation (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    ticket_id  BIGINT      NOT NULL,
    kind       VARCHAR(30) NOT NULL,
    due_at     DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_escalation PRIMARY KEY (id),
    CONSTRAINT uk_escalation UNIQUE (ticket_id, kind, due_at),
    CONSTRAINT fk_escalation_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id),
    CONSTRAINT ck_escalation_kind CHECK (kind IN
        ('RESPONSE_WARNING', 'RESPONSE_BREACH', 'RESOLUTION_WARNING', 'RESOLUTION_BREACH'))
);

CREATE TABLE project (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    client_id   BIGINT       NOT NULL,
    contract_id BIGINT       NOT NULL,
    manager_id  BIGINT       NOT NULL,
    name        VARCHAR(120) NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    starts_on   DATE         NOT NULL,
    ends_on     DATE         NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_project PRIMARY KEY (id),
    CONSTRAINT fk_project_client FOREIGN KEY (client_id) REFERENCES client (id),
    CONSTRAINT fk_project_contract FOREIGN KEY (contract_id) REFERENCES contract (id),
    CONSTRAINT fk_project_manager FOREIGN KEY (manager_id) REFERENCES app_user (id),
    CONSTRAINT ck_project_status CHECK (status IN ('PLANNED', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_project_dates CHECK (ends_on >= starts_on)
);

CREATE TABLE project_member (
    project_id BIGINT NOT NULL,
    user_id    BIGINT NOT NULL,
    CONSTRAINT pk_project_member PRIMARY KEY (project_id, user_id),
    CONSTRAINT fk_project_member_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_project_member_user FOREIGN KEY (user_id) REFERENCES app_user (id)
);

CREATE TABLE milestone (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    project_id   BIGINT       NOT NULL,
    name         VARCHAR(120) NOT NULL,
    due_on       DATE         NOT NULL,
    completed_on DATE         NULL,
    CONSTRAINT pk_milestone PRIMARY KEY (id),
    CONSTRAINT fk_milestone_project FOREIGN KEY (project_id) REFERENCES project (id)
);

CREATE TABLE time_entry (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    ticket_id       BIGINT       NULL,
    project_id      BIGINT       NULL,
    work_date       DATE         NOT NULL,
    minutes         INT          NOT NULL,
    billable        BOOLEAN      NOT NULL,
    note            VARCHAR(500) NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    reviewed_by     BIGINT       NULL,
    reviewed_at     DATETIME(6)  NULL,
    rejected_reason VARCHAR(300) NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_time_entry PRIMARY KEY (id),
    CONSTRAINT fk_time_entry_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_time_entry_ticket FOREIGN KEY (ticket_id) REFERENCES ticket (id),
    CONSTRAINT fk_time_entry_project FOREIGN KEY (project_id) REFERENCES project (id),
    CONSTRAINT fk_time_entry_reviewer FOREIGN KEY (reviewed_by) REFERENCES app_user (id),
    CONSTRAINT ck_time_entry_target CHECK ((ticket_id IS NULL) <> (project_id IS NULL)),
    CONSTRAINT ck_time_entry_minutes CHECK (minutes BETWEEN 1 AND 1440),
    CONSTRAINT ck_time_entry_status CHECK (status IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED')),
    INDEX ix_time_entry_user_date (user_id, work_date),
    INDEX ix_time_entry_status_date (status, work_date)
);

CREATE TABLE invoice (
    id           BIGINT         NOT NULL AUTO_INCREMENT,
    invoice_no   VARCHAR(40)    NOT NULL,
    client_id    BIGINT         NOT NULL,
    period_start DATE           NOT NULL,
    period_end   DATE           NOT NULL,
    status       VARCHAR(20)    NOT NULL,
    subtotal     DECIMAL(12, 2) NOT NULL,
    tax_rate     DECIMAL(5, 2)  NOT NULL,
    tax_amount   DECIMAL(12, 2) NOT NULL,
    total        DECIMAL(12, 2) NOT NULL,
    created_at   DATETIME(6)    NOT NULL,
    version      BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_invoice PRIMARY KEY (id),
    CONSTRAINT uk_invoice_no UNIQUE (invoice_no),
    CONSTRAINT fk_invoice_client FOREIGN KEY (client_id) REFERENCES client (id),
    CONSTRAINT ck_invoice_status CHECK (status IN ('DRAFT', 'ISSUED', 'PAID', 'VOID')),
    CONSTRAINT ck_invoice_period CHECK (period_end >= period_start),
    CONSTRAINT ck_invoice_total CHECK (total = subtotal + tax_amount),
    INDEX ix_invoice_client_status (client_id, status)
);

CREATE TABLE invoice_line (
    id            BIGINT         NOT NULL AUTO_INCREMENT,
    invoice_id    BIGINT         NOT NULL,
    time_entry_id BIGINT         NULL,
    description   VARCHAR(400)   NOT NULL,
    minutes       INT            NOT NULL,
    hourly_rate   DECIMAL(10, 2) NOT NULL,
    amount        DECIMAL(12, 2) NOT NULL,
    CONSTRAINT pk_invoice_line PRIMARY KEY (id),
    CONSTRAINT uk_invoice_line_time_entry UNIQUE (time_entry_id),
    CONSTRAINT fk_invoice_line_invoice FOREIGN KEY (invoice_id) REFERENCES invoice (id),
    CONSTRAINT fk_invoice_line_time_entry FOREIGN KEY (time_entry_id) REFERENCES time_entry (id),
    CONSTRAINT ck_invoice_line_minutes CHECK (minutes > 0)
);

CREATE TABLE outbox_message (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    recipient       VARCHAR(190)  NOT NULL,
    subject         VARCHAR(200)  NOT NULL,
    body            VARCHAR(2000) NOT NULL,
    status          VARCHAR(10)   NOT NULL,
    attempts        INT           NOT NULL DEFAULT 0,
    next_attempt_at DATETIME(6)   NOT NULL,
    created_at      DATETIME(6)   NOT NULL,
    CONSTRAINT pk_outbox_message PRIMARY KEY (id),
    CONSTRAINT ck_outbox_message_status CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    INDEX ix_outbox_message_pending (status, next_attempt_at)
);
