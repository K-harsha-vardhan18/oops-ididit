package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.IncidentSource;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.RequestStatus;
import com.emergency.dispatch.entity.enums.SearchType;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Urgency;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HelpRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Speciality requestType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Urgency urgency;

    /** Empty until the reporter shares a location or the dispatcher drops a pin. */
    private Double latitude;

    private Double longitude;

    /** Nearest hub, for information only. Empty until the location is known. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hub_id")
    private Hub hub;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private RequestStatus status = RequestStatus.CREATED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** Opens the reporter page for this incident only. */
    @Column(nullable = false, unique = true, updatable = false)
    private String reporterToken;

    /** Opens the ambulance page for this incident only. */
    @Column(nullable = false, unique = true, updatable = false)
    private String ambulanceToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private IncidentSource source = IncidentSource.WEB;

    /** Made-up number in this prototype. Shown to the dispatcher only. */
    private String reporterPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Language reporterLanguage = Language.EN;

    /** Made-up ambulance base serving this incident. See MapDataService. */
    private String ambulanceBaseId;

    /** Start of the current round of asking again, for each search. Empty in the first round. */
    private Instant nearestRoundSince;

    private Instant driverRoundSince;

    /** Since when nobody has accepted although everyone was asked. Empty again once someone accepts. */
    private Instant noVolunteerSince;

    private Instant victimWorseAt;

    private Instant victimWorseSeenAt;

    private Instant closedAt;

    private String cancelReason;

    @Version
    private Long version;

    @OneToMany(mappedBy = "request")
    @Builder.Default
    private List<Assignment> assignments = new ArrayList<>();

    public Instant roundSince(SearchType search) {
        return search == SearchType.NEAREST ? nearestRoundSince : driverRoundSince;
    }

    public void startRound(SearchType search, Instant now) {
        if (search == SearchType.NEAREST) {
            nearestRoundSince = now;
        } else {
            driverRoundSince = now;
        }
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (reporterToken == null) {
            reporterToken = Tokens.newToken();
        }
        if (ambulanceToken == null) {
            ambulanceToken = Tokens.newToken();
        }
    }
}
