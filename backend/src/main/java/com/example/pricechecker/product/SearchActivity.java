package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "search_activities")
public class SearchActivity {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "serp_api_call", nullable = false)
    private boolean serpApiCall;

    protected SearchActivity() {
    }

    public SearchActivity(boolean serpApiCall) {
        this.id = UUID.randomUUID().toString();
        this.recordedAt = Instant.now();
        this.serpApiCall = serpApiCall;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
