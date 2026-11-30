CREATE TABLE search_activities (
    id VARCHAR(36) NOT NULL,
    recorded_at TIMESTAMP(6) NOT NULL,
    serp_api_call BOOLEAN NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_search_activities_recorded_at (recorded_at),
    INDEX idx_search_activities_serp_api_call (serp_api_call)
);
