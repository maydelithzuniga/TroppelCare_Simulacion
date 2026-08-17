package com.tuckersoft.tropelcare.entity;

import com.tuckersoft.tropelcare.enums.Severity;
import com.tuckersoft.tropelcare.enums.SignalStatus;
import com.tuckersoft.tropelcare.enums.SignalType;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tropel_signals")
public class TropelSignal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tropel_id", nullable = false)
    private Tropel tropel;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "guardian_id", nullable = false)
    private Guardian guardian;

    @Column(nullable = false, length = 80)
    private String senderTag;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rawContent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SignalType signalType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Column(nullable = false, length = 80)
    private String assignedUnit;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String recommendedAction;

    @Column(columnDefinition = "TEXT")
    private String personalityNote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SignalStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @OneToOne(mappedBy = "signal")
    private CareResponse careResponse;

    @OneToMany(mappedBy = "signal")
    private List<NotificationLog> notificationLogs = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Tropel getTropel() { return tropel; }
    public void setTropel(Tropel tropel) { this.tropel = tropel; }
    public Guardian getGuardian() { return guardian; }
    public void setGuardian(Guardian guardian) { this.guardian = guardian; }
    public String getSenderTag() { return senderTag; }
    public void setSenderTag(String senderTag) { this.senderTag = senderTag; }
    public String getRawContent() { return rawContent; }
    public void setRawContent(String rawContent) { this.rawContent = rawContent; }
    public SignalType getSignalType() { return signalType; }
    public void setSignalType(SignalType signalType) { this.signalType = signalType; }
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    public String getAssignedUnit() { return assignedUnit; }
    public void setAssignedUnit(String assignedUnit) { this.assignedUnit = assignedUnit; }
    public String getRecommendedAction() { return recommendedAction; }
    public void setRecommendedAction(String recommendedAction) { this.recommendedAction = recommendedAction; }
    public String getPersonalityNote() { return personalityNote; }
    public void setPersonalityNote(String personalityNote) { this.personalityNote = personalityNote; }
    public SignalStatus getStatus() { return status; }
    public void setStatus(SignalStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public CareResponse getCareResponse() { return careResponse; }
    public void setCareResponse(CareResponse careResponse) { this.careResponse = careResponse; }
    public List<NotificationLog> getNotificationLogs() { return notificationLogs; }
    public void setNotificationLogs(List<NotificationLog> notificationLogs) { this.notificationLogs = notificationLogs; }
}
