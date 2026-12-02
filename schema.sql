CREATE TABLE preference (
    preference_id    BIGSERIAL PRIMARY KEY,
    first_name       VARCHAR(100) NOT NULL,
    last_name        VARCHAR(100) NOT NULL,
    email            VARCHAR(200) NOT NULL,
    phone            VARCHAR(20)  NOT NULL,
    occupation_code  VARCHAR(3)   NOT NULL,
    preferred_stand  VARCHAR(5)   NOT NULL,
    reservation_time TIMESTAMP(3) NOT NULL,
    CONSTRAINT chk_occupation
        CHECK (occupation_code IN ('STU', 'EDU', 'MLT', 'OTH')),
    CONSTRAINT chk_stand
        CHECK (preferred_stand IN ('EAST', 'WEST', 'SOUTH', 'NORTH'))
);

CREATE UNIQUE INDEX uq_preference_name
    ON preference (lower(first_name), lower(last_name));

CREATE TABLE reward_assignment (
    preference_id BIGINT PRIMARY KEY,
    seat_number   VARCHAR(10) NOT NULL,
    CONSTRAINT fk_reward_preference
        FOREIGN KEY (preference_id)
        REFERENCES preference (preference_id)
        ON DELETE CASCADE
);
