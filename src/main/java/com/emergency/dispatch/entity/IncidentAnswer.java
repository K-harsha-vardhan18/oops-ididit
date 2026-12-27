package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.AnswerSource;
import com.emergency.dispatch.entity.enums.AnswerValue;
import com.emergency.dispatch.entity.enums.QuestionKey;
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

/** One tapped answer. Answers are never changed; a new tap adds a new row. */
@Entity
@Table(name = "incident_answers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private HelpRequest request;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private QuestionKey question;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer_value", nullable = false, updatable = false)
    private AnswerValue value;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private AnswerSource source;

    /** The volunteer's offer. Empty for the reporter. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offer_id", updatable = false)
    private Assignment offer;

    /** When the person tapped, by their device clock. For display only. */
    private Instant answeredAt;

    @Column(nullable = false, updatable = false)
    private Instant receivedAt;

    /** When the dispatcher console showed it. Empty means not seen yet. */
    private Instant seenAt;
}
