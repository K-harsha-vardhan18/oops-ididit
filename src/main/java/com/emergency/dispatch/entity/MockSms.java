package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.PartyRole;
import com.emergency.dispatch.entity.enums.SmsDirection;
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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** MOCK: a simulated text message. Nothing is ever sent to a phone. */
@Entity
@Table(name = "mock_sms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MockSms {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private HelpRequest request;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private SmsDirection direction;

    /** Who the message is to (outbound) or from (inbound). */
    @Enumerated(EnumType.STRING)
    private PartyRole party;

    /** Made-up number. */
    private String phoneNumber;

    @Column(nullable = false, length = 1000, updatable = false)
    private String body;

    /** Page the message links to, for example /v/abc. */
    private String linkPath;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
