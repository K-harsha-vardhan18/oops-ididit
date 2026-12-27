package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.PartyRole;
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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Records that one party tapped "Got it" on a notice. */
@Entity
@Table(name = "notice_acks", uniqueConstraints = @UniqueConstraint(columnNames = {"notice_id", "party", "offer_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NoticeAck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "notice_id", nullable = false)
    private IncidentNotice notice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private PartyRole party;

    /** The volunteer's offer. 0 for the reporter and the ambulance, so that the unique rule covers them too. */
    @Column(name = "offer_id", nullable = false, updatable = false)
    private long offerId;

    @Column(nullable = false, updatable = false)
    private Instant acknowledgedAt;
}
