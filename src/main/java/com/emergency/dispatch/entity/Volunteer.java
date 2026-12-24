package com.emergency.dispatch.entity;

import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.entity.enums.VolunteerStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "volunteers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Volunteer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private VolunteerStatus status = VolunteerStatus.AVAILABLE;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "volunteer_specialities", joinColumns = @JoinColumn(name = "volunteer_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "speciality", nullable = false)
    @Builder.Default
    private Set<Speciality> specialities = new HashSet<>();

    /** Where the volunteer usually is. Made-up positions in the demo data. */
    private Double latitude;

    private Double longitude;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Tier tier = Tier.HELPER;

    /** Only verified volunteers get offers. Set by hand on the volunteers admin page. */
    @Column(nullable = false)
    private boolean verified;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Language language = Language.EN;

    /** What a person checked by hand before verifying. The app checks nothing itself. */
    @Column(nullable = false)
    private boolean phoneChecked;

    @Column(nullable = false)
    private boolean certificateChecked;

    @Column(nullable = false)
    private boolean licenceChecked;

    @Column(nullable = false)
    private boolean vehicleChecked;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hub_id", nullable = false)
    private Hub hub;

    @OneToMany(mappedBy = "volunteer")
    @Builder.Default
    private List<Assignment> assignments = new ArrayList<>();
}
