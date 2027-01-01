package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.InstructionType;
import com.emergency.dispatch.entity.enums.NoticeKind;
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

/**
 * Something everyone on an incident must be told and must acknowledge.
 * Only the newest notice counts. Its instruction is the current one.
 */
@Entity
@Table(name = "incident_notices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentNotice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private HelpRequest request;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private NoticeKind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private InstructionType instruction;

    /** Key in the frontend text files, for example notice.stay. */
    @Column(nullable = false, updatable = false)
    private String messageKey;

    /** Meeting point. Set only when the instruction is MEET. */
    private String meetingNodeId;

    private Double meetingLatitude;

    private Double meetingLongitude;

    private String meetingLabel;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}
