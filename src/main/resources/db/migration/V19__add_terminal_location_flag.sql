ALTER TABLE location
    ADD COLUMN is_terminal BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX uq_location_single_terminal
    ON location ((is_terminal))
    WHERE is_terminal = TRUE;
