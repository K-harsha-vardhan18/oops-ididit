package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.AssignmentStatus;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.util.Tokens;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private HelpRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "volunteer_id", nullable = false)
    private Volunteer volunteer;

    @Column(nullable = false, updatable = false)
    private Instant assignedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AssignmentStatus status = AssignmentStatus.ASSIGNED;

    /** Opens the volunteer page for this offer only. */
    @Column(nullable = false, unique = true, updatable = false)
    private String token;

    /** After this moment the offer can no longer be accepted. */
    private Instant expiresAt;

    private Instant acceptedAt;

    private Instant arrivedAt;

    private Instant closedAt;

    /** True if the volunteer asked to help with "I can help" instead of being chosen. */
    @Column(nullable = false)
    private boolean selfRequested;

    /** The searches this offer counts for: one, or both if the same person was next in both. */
    @Column(nullable = false)
    @Builder.Default
    private boolean forNearest = true;

    /** Once accepted, this volunteer is the driver. */
    @Column(nullable = false)
    private boolean forDriver;

    @Version
    private Long version;

    public boolean isFor(SearchType search) {
        return search == SearchType.NEAREST ? forNearest : forDriver;
    }

    /**
     * True for the volunteer who is helping, and for the one who was helping when the incident was
     * cancelled: they may already be moving the victim, so they must read and acknowledge that.
     * Both were then closed at the same moment. A volunteer who cancelled earlier does not count.
     */
    public boolean getsNotices() {
        return status == AssignmentStatus.ACCEPTED
                || status == AssignmentStatus.CANCELLED && acceptedAt != null
                && request.getStatus() == RequestStatus.CANCELLED && closedAt.equals(request.getClosedAt());
    }

    @PrePersist
    void onCreate() {
        if (assignedAt == null) {
            assignedAt = Instant.now();
        }
        if (token == null) {
            token = Tokens.newToken();
        }
    }
}
