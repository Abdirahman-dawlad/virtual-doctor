CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    first_name    VARCHAR(100) NOT NULL,
    last_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(190) NOT NULL,
    password      VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    gdpr_consent  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE patient_profiles (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    user_id       BIGINT        NOT NULL,
    date_of_birth DATE          NULL,
    phone         VARCHAR(40)   NULL,
    allergies     VARCHAR(1000) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_patient_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_patient_profiles_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB;

CREATE TABLE specialties (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_specialties_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE doctors (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    user_id             BIGINT        NOT NULL,
    specialty_id        BIGINT        NOT NULL,
    license_number      VARCHAR(60)   NOT NULL,
    bio                 VARCHAR(2000) NULL,
    years_of_experience INT           NOT NULL DEFAULT 0,
    consultation_fee    DECIMAL(10,2) NOT NULL,
    approved            BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT uk_doctors_user UNIQUE (user_id),
    CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_doctors_specialty FOREIGN KEY (specialty_id) REFERENCES specialties (id)
) ENGINE = InnoDB;

CREATE TABLE availability_slots (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    doctor_id   BIGINT      NOT NULL,
    day_of_week VARCHAR(12) NOT NULL,
    start_time  TIME        NOT NULL,
    end_time    TIME        NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_availability_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE = InnoDB;

CREATE TABLE appointments (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    patient_id   BIGINT        NOT NULL,
    doctor_id    BIGINT        NOT NULL,
    start_time   DATETIME(6)   NOT NULL,
    end_time     DATETIME(6)   NOT NULL,
    status       VARCHAR(20)   NOT NULL,
    reason       VARCHAR(1000) NULL,
    active_start DATETIME(6)   NULL,
    created_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    -- active_start is NULL for cancelled/rejected appointments, so their slot can be booked again.
    -- MySQL allows many NULLs in a unique index, but only one row per (doctor, active_start).
    CONSTRAINT uk_doctor_active_start UNIQUE (doctor_id, active_start),
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES users (id),
    CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE = InnoDB;
CREATE INDEX idx_appointments_patient ON appointments (patient_id, start_time);
CREATE INDEX idx_appointments_status ON appointments (status);

CREATE TABLE payments (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT        NOT NULL,
    amount         DECIMAL(10,2) NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    method         VARCHAR(30)   NOT NULL,
    reference      VARCHAR(60)   NOT NULL,
    paid_at        DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_payments_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_payments_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE = InnoDB;

CREATE TABLE consultations (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT        NOT NULL,
    notes          VARCHAR(4000) NOT NULL,
    diagnosis      VARCHAR(2000) NOT NULL,
    created_at     DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_consultations_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_consultations_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE = InnoDB;

CREATE TABLE prescriptions (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    consultation_id BIGINT        NOT NULL,
    instructions    VARCHAR(1000) NULL,
    issued_at       DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_prescriptions_consultation FOREIGN KEY (consultation_id) REFERENCES consultations (id)
) ENGINE = InnoDB;

CREATE TABLE prescription_items (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    prescription_id BIGINT       NOT NULL,
    medication      VARCHAR(150) NOT NULL,
    dosage          VARCHAR(100) NOT NULL,
    frequency       VARCHAR(100) NOT NULL,
    duration_days   INT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_items_prescription FOREIGN KEY (prescription_id) REFERENCES prescriptions (id)
) ENGINE = InnoDB;
