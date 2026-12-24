package com.emergency.dispatch.support;

import com.emergency.dispatch.routing.AmbulanceBase;
import com.emergency.dispatch.routing.CareOption;
import com.emergency.dispatch.routing.GeoPoint;
import com.emergency.dispatch.routing.Hospital;
import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.MeetingPoint;
import com.emergency.dispatch.routing.RendezvousResult;
import com.emergency.dispatch.routing.RendezvousService;
import com.emergency.dispatch.routing.RoadMap;
import com.emergency.dispatch.routing.Route;
import com.emergency.dispatch.routing.TravelTimeService;
import com.emergency.dispatch.util.HaversineUtil;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A small fake world, so these tests do not depend on the real map: driving 1 km (straight line) takes
 * 1 minute, there are two ambulance bases, and the clock moves only when a test moves it.
 */
@TestConfiguration
public class TestWorld {

    public static final GeoPoint CRASH = new GeoPoint(21.0, 84.4);
    /** About 22 km from the crash. With the 3-minute dispatch delay the ambulance needs about 25 minutes. */
    public static final AmbulanceBase NEAR_BASE = new AmbulanceBase("near", "Demo base near", new GeoPoint(21.2, 84.4));
    public static final AmbulanceBase FAR_BASE = new AmbulanceBase("far", "Demo base far", new GeoPoint(21.0, 84.8));
    public static final MeetingPoint MEETING_POINT =
            new MeetingPoint("node-7", new GeoPoint(21.1, 84.4), "Demo junction");

    /** Places with no road to anywhere. */
    public static final double NO_ROAD_LATITUDE = 22.0;

    /** Starting latitudes with a very bad road: 100 minutes extra, although the place is near. */
    public static final Set<Double> BAD_ROAD_LATITUDES = ConcurrentHashMap.newKeySet();

    /** Tests switch this to simulate a calculation without a meeting point. */
    public static volatile boolean meetingPointExists = true;

    @Bean
    @Primary
    public TestClock testClock() {
        return new TestClock();
    }

    @Bean
    @Primary
    public TravelTimeService fakeTravelTimes() {
        return (from, to, vehicle) -> {
            if (from.latitude() == NO_ROAD_LATITUDE || to.latitude() == NO_ROAD_LATITUDE) {
                return Optional.empty();
            }
            double km = HaversineUtil.distanceInKm(from.latitude(), from.longitude(), to.latitude(), to.longitude());
            double minutes = km + (BAD_ROAD_LATITUDES.contains(from.latitude()) ? 100 : 0);
            return Optional.of(new Route(minutes, km, List.of(from, to)));
        };
    }

    @Bean
    @Primary
    public MapDataService fakeMap() {
        return () -> new RoadMap(new GeoPoint(20.9, 84.1), new GeoPoint(21.25, 84.75), List.of(),
                List.of(new Hospital("h1", "Demo hospital", new GeoPoint(21.2, 84.4))),
                List.of(FAR_BASE, NEAR_BASE), "fake");
    }

    @Bean
    @Primary
    public RendezvousService fakeComparison() {
        return input -> {
            Hospital hospital = input.hospitals().getFirst();
            CareOption wait = new CareOption(25, 25, 50, hospital, null, List.of(), List.of());
            CareOption meet = new CareOption(5, 15, 40, hospital, MEETING_POINT, List.of(), List.of());
            return new RendezvousResult(wait, meetingPointExists ? meet : null, null, false, List.of());
        };
    }

    public static class TestClock extends Clock {

        public static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
        private volatile Instant now = START;

        public void reset() {
            now = START;
        }

        public void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
