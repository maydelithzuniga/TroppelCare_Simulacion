package com.tuckersoft.tropelcare.entity;

import com.tuckersoft.tropelcare.enums.ResponseCode;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "care_responses")
public class CareResponse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "signal_id", nullable = false, unique = true)
    private TropelSignal signal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60)
    private ResponseCode responseCode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Instant createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public TropelSignal getSignal() { return signal; }
    public void setSignal(TropelSignal signal) { this.signal = signal; }
    public ResponseCode getResponseCode() { return responseCode; }
    public void setResponseCode(ResponseCode responseCode) { this.responseCode = responseCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
