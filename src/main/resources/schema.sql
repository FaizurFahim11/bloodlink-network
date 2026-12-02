-- BloodLink Network schema (MySQL 8). Executed automatically on application start-up.
-- Hierarchy: network -> enterprise -> organization -> user_account

CREATE TABLE IF NOT EXISTS network (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    city        VARCHAR(100) NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS enterprise (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    network_id  INT NOT NULL,
    name        VARCHAR(120) NOT NULL UNIQUE,
    type        VARCHAR(30)  NOT NULL,
    address     VARCHAR(200),
    phone       VARCHAR(30),
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_enterprise_network FOREIGN KEY (network_id) REFERENCES network(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS organization (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    enterprise_id INT NOT NULL,
    name          VARCHAR(120) NOT NULL,
    type          VARCHAR(30)  NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_org_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS employee (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    first_name  VARCHAR(60) NOT NULL,
    last_name   VARCHAR(60) NOT NULL,
    email       VARCHAR(120),
    phone       VARCHAR(30)
);

CREATE TABLE IF NOT EXISTS user_account (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    salt            VARCHAR(60)  NOT NULL,
    role            VARCHAR(30)  NOT NULL,
    employee_id     INT NOT NULL,
    organization_id INT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    last_login      TIMESTAMP NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_employee FOREIGN KEY (employee_id) REFERENCES employee(id) ON DELETE CASCADE,
    CONSTRAINT fk_user_org FOREIGN KEY (organization_id) REFERENCES organization(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS patient (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    enterprise_id INT NOT NULL,
    mrn           VARCHAR(20) NOT NULL UNIQUE,
    first_name    VARCHAR(60) NOT NULL,
    last_name     VARCHAR(60) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender        VARCHAR(10) NOT NULL,
    blood_type    VARCHAR(10) NOT NULL,
    ward          VARCHAR(60),
    diagnosis     VARCHAR(200),
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_patient_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS donor (
    id                 INT AUTO_INCREMENT PRIMARY KEY,
    enterprise_id      INT NOT NULL,
    first_name         VARCHAR(60) NOT NULL,
    last_name          VARCHAR(60) NOT NULL,
    date_of_birth      DATE NOT NULL,
    gender             VARCHAR(10) NOT NULL,
    blood_type         VARCHAR(10) NOT NULL,
    phone              VARCHAR(30),
    email              VARCHAR(120),
    last_donation_date DATE NULL,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_donor_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS work_request (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    request_type    VARCHAR(40) NOT NULL,
    status          VARCHAR(20) NOT NULL,
    sender_id       INT NULL,
    receiver_id     INT NULL,
    from_org_id     INT NOT NULL,
    to_org_id       INT NOT NULL,
    parent_id       INT NULL,
    patient_id      INT NULL,
    blood_type      VARCHAR(10) NOT NULL,
    component       VARCHAR(20) NOT NULL,
    units_requested INT NOT NULL,
    urgency         VARCHAR(15) NOT NULL,
    message         VARCHAR(500),
    result          VARCHAR(500),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    resolved_at     TIMESTAMP NULL,
    CONSTRAINT fk_wr_sender   FOREIGN KEY (sender_id)   REFERENCES user_account(id) ON DELETE SET NULL,
    CONSTRAINT fk_wr_receiver FOREIGN KEY (receiver_id) REFERENCES user_account(id) ON DELETE SET NULL,
    CONSTRAINT fk_wr_from_org FOREIGN KEY (from_org_id) REFERENCES organization(id) ON DELETE CASCADE,
    CONSTRAINT fk_wr_to_org   FOREIGN KEY (to_org_id)   REFERENCES organization(id) ON DELETE CASCADE,
    CONSTRAINT fk_wr_parent   FOREIGN KEY (parent_id)   REFERENCES work_request(id) ON DELETE SET NULL,
    CONSTRAINT fk_wr_patient  FOREIGN KEY (patient_id)  REFERENCES patient(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS blood_unit (
    id                      INT AUTO_INCREMENT PRIMARY KEY,
    enterprise_id           INT NOT NULL,
    unit_code               VARCHAR(30) NOT NULL UNIQUE,
    donor_id                INT NULL,
    blood_type              VARCHAR(10) NOT NULL,
    component               VARCHAR(20) NOT NULL,
    volume_ml               INT NOT NULL,
    collected_on            DATE NOT NULL,
    expires_on              DATE NOT NULL,
    status                  VARCHAR(20) NOT NULL,
    reserved_for_request_id INT NULL,
    notes                   VARCHAR(250),
    created_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_unit_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprise(id) ON DELETE CASCADE,
    CONSTRAINT fk_unit_donor      FOREIGN KEY (donor_id) REFERENCES donor(id) ON DELETE SET NULL,
    CONSTRAINT fk_unit_request    FOREIGN KEY (reserved_for_request_id) REFERENCES work_request(id) ON DELETE SET NULL
)
