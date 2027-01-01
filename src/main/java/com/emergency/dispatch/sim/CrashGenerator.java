package com.emergency.dispatch.sim;

import com.emergency.dispatch.entity.enums.Tier;
import com.emergency.dispatch.routing.RoadEdge;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Makes every crash and volunteer in advance, from one random seed, so that all options and scenarios share them. */
final class CrashGenerator {

    private static final String LEFT_OUT_CLASS = "residential";

    private CrashGenerator() {
    }

    static RoadPoints crashRoads(List<RoadEdge> roads) {
        return new RoadPoints(roads.stream().filter(road -> !road.roadClass().equals(LEFT_OUT_CLASS)).toList());
    }

    static List<Crash> generate(SimSettings settings, List<RoadEdge> roads) {
        Random random = new Random(settings.seed());
        RoadPoints crashRoads = crashRoads(roads);
        RoadPoints allRoads = new RoadPoints(roads);
        List<Crash> crashes = new ArrayList<>();
        for (int number = 1; number <= settings.crashes(); number++) {
            RoadPoints.RoadPoint place = crashRoads.pick(random);
            List<SimVolunteer> volunteers = new ArrayList<>();
            for (int i = 0; i < settings.mostVolunteers(); i++) {
                volunteers.add(new SimVolunteer(allRoads.pick(random).place(), tier(settings, random.nextDouble()),
                        random.nextDouble() < settings.acceptChance()));
            }
            crashes.add(new Crash(number, place.place(), place.road().roadClass(), place.road().ref(),
                    List.copyOf(volunteers)));
        }
        return crashes;
    }

    private static Tier tier(SimSettings settings, double draw) {
        if (draw < settings.helperShare()) {
            return Tier.HELPER;
        }
        return draw < settings.helperShare() + settings.firstAiderShare() ? Tier.FIRST_AIDER : Tier.TRANSPORTER;
    }
}
