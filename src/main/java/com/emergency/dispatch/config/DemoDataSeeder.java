package com.emergency.dispatch.config;

import com.emergency.dispatch.entity.Hub;
import com.emergency.dispatch.entity.Volunteer;
import com.emergency.dispatch.entity.enums.Language;
import com.emergency.dispatch.entity.enums.Speciality;
import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.repository.HubRepository;
import com.emergency.dispatch.repository.VolunteerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Adds MADE-UP demo data to an empty database. No real people: names are "Demo ..." and the phone
 * numbers start with zeros so they cannot reach anyone. Positions are road junctions on the map, along NH55 near Rairakhol, Odisha.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "dispatch.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private final HubRepository hubRepository;
    private final VolunteerRepository volunteerRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (hubRepository.count() > 0) {
            return;
        }
        Hub handapa = hub("Demo hub Handapa", 20.951, 84.686);
        Hub rairakhol = hub("Demo hub Rairakhol", 21.074, 84.340);

        // At the crash place used in docs/DEMO.md, the first aider is the nearest volunteer and the first driver
        // is the nearest who can drive, so both are asked. The unverified driver is closer than both, to show
        // that they are never asked.
        volunteer("Demo Driver One", 1, handapa, 20.91821, 84.48887, Tier.TRANSPORTER, Language.EN, true);
        volunteer("Demo Driver Two", 2, rairakhol, 21.07386, 84.34026, Tier.TRANSPORTER, Language.HI, true);
        volunteer("Demo First Aider", 3, handapa, 20.90002, 84.49183, Tier.FIRST_AIDER, Language.EN, true);
        volunteer("Demo Helper", 4, handapa, 20.95103, 84.68658, Tier.HELPER, Language.HI, true);
        volunteer("Demo Unverified Driver", 5, handapa, 20.90240, 84.49109, Tier.TRANSPORTER, Language.EN, false);
    }

    private Hub hub(String name, double latitude, double longitude) {
        return hubRepository.save(Hub.builder().name(name).latitude(latitude).longitude(longitude).build());
    }

    private void volunteer(String name, int number, Hub hub, double latitude, double longitude,
                           Tier tier, Language language, boolean verified) {
        volunteerRepository.save(Volunteer.builder()
                .name(name)
                .phoneNumber("%010d".formatted(number))
                .hub(hub)
                .specialities(Set.of(Speciality.MEDICAL))
                .latitude(latitude)
                .longitude(longitude)
                .tier(tier)
                .language(language)
                .verified(verified)
                .phoneChecked(verified)
                .certificateChecked(verified && tier != Tier.HELPER)
                .licenceChecked(verified && tier == Tier.TRANSPORTER)
                .vehicleChecked(verified && tier == Tier.TRANSPORTER)
                .build());
    }
}
