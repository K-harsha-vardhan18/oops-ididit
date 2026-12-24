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
        Hub jujomura = hub("Demo hub Jujomura", 21.235, 84.129);
        Hub handapa = hub("Demo hub Handapa", 20.951, 84.686);

        // The first driver is close to the crash place used in docs/DEMO.md. The unverified one is even
        // closer, to show that they are never asked.
        volunteer("Demo Driver One", 1, jujomura, 21.16379, 84.10808, Tier.TRANSPORTER, Language.EN, true);
        volunteer("Demo Driver Two", 2, handapa, 20.95635, 84.47185, Tier.TRANSPORTER, Language.HI, true);
        volunteer("Demo First Aider", 3, jujomura, 21.23022, 84.12932, Tier.FIRST_AIDER, Language.EN, true);
        volunteer("Demo Helper", 4, jujomura, 21.11239, 84.21285, Tier.HELPER, Language.HI, true);
        volunteer("Demo Unverified Driver", 5, jujomura, 21.16663, 84.10676, Tier.TRANSPORTER, Language.EN, false);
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
