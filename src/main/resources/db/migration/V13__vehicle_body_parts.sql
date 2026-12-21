-- Painted / replaced state of each body panel. A listing has either no rows (not specified) or one row per panel;
-- the application enforces the complete set.
CREATE TABLE vehicle_body_parts (
    listing_id      bigint      NOT NULL CONSTRAINT fk_vehicle_body_parts_vehicle
        REFERENCES vehicle_details (listing_id) ON DELETE CASCADE,
    part            varchar(20) NOT NULL CHECK (part IN ('FRONT_BUMPER', 'HOOD', 'ROOF', 'TRUNK_LID', 'REAR_BUMPER',
        'LEFT_FRONT_FENDER', 'LEFT_FRONT_DOOR', 'LEFT_REAR_DOOR', 'LEFT_REAR_FENDER',
        'RIGHT_FRONT_FENDER', 'RIGHT_FRONT_DOOR', 'RIGHT_REAR_DOOR', 'RIGHT_REAR_FENDER')),
    part_condition  varchar(20) NOT NULL CHECK (part_condition IN ('ORIGINAL', 'LOCALLY_PAINTED', 'PAINTED', 'REPLACED')),
    PRIMARY KEY (listing_id, part)
);
