package com.emergency.dispatch.sim;

import com.emergency.dispatch.routing.CareTimings;
import com.emergency.dispatch.routing.MapDataService;
import com.emergency.dispatch.routing.OsmMapData;
import com.emergency.dispatch.routing.RendezvousService;
import com.emergency.dispatch.routing.RoutingConfig;
import com.emergency.dispatch.routing.TravelSpeeds;
import com.emergency.dispatch.routing.TravelTimeService;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.ApplicationContext;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tests the main claim on made-up crashes. Starts only the map and the calculation, without web server or
 * database, and writes the result to results/. How to run it is in results/README.md.
 */
public final class Simulator {

    private static final double SLOWER = 0.8;

    private Simulator() {
    }

    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args.length > 0 ? args[0] : "results");
        try (var context = new SpringApplicationBuilder(RoutingConfig.class)
                .web(WebApplicationType.NONE).bannerMode(Banner.Mode.OFF).logStartupInfo(false).run()) {
            Map<String, String> files = files(simulate(context, SimSettings.FIXED));
            Files.createDirectories(folder);
            for (Map.Entry<String, String> file : files.entrySet()) {
                Files.writeString(folder.resolve(file.getKey()), file.getValue()); // UTF-8
                System.out.println("Wrote " + folder.resolve(file.getKey()));
            }
        }
    }

    static Map<String, String> files(SimReport report) {
        Map<String, String> files = new TreeMap<>();
        files.put("main.csv", CsvFiles.crashes(report.mainCrashes()));
        files.put("summary.csv", CsvFiles.summary(report));
        files.put("summary.md", SummaryPage.write(report));
        files.put("chart.svg", Chart.draw(report.main()));
        return files;
    }

    static SimReport simulate(ApplicationContext context, SimSettings settings) {
        Binder binder = Binder.get(context.getEnvironment());
        CareTimings timings = binder.bind("dispatch.timings", CareTimings.class).get();
        double offerMinutes = binder.bind("dispatch.offer-timeout", Duration.class).get().toMillis() / 60000.0;
        OsmMapData data = context.getBean(OsmMapData.class);
        TravelSpeeds speeds = context.getBean(TravelSpeeds.class);
        List<Crash> crashes = CrashGenerator.generate(settings, data.edges());

        List<Scenario> scenarios = new ArrayList<>();
        for (int volunteers : settings.volunteerCounts()) {
            for (int extraDelay : settings.extraDelays()) {
                scenarios.add(new Scenario(volunteers, extraDelay));
            }
        }
        Scenario main = new Scenario(settings.mainVolunteers(), settings.mainExtraDelay());
        SimMap appMap = new SimMap(context.getBean(TravelTimeService.class), context.getBean(RendezvousService.class),
                context.getBean(MapDataService.class).roadMap());
        List<List<CrashResult>> results = new CrashSimulator(appMap, timings, offerMinutes).run(crashes, scenarios);
        List<Summary> summaries = new ArrayList<>();
        for (int i = 0; i < scenarios.size(); i++) {
            Scenario scenario = scenarios.get(i);
            String name = scenario.equals(main) ? "main"
                    : "volunteers-" + scenario.volunteers() + "-delay-" + scenario.extraDelay();
            summaries.add(Summary.of(name, "none", scenario, results.get(i), timings.minContactGain()));
        }

        Nh55Crossings.Result crossings = Nh55Crossings.addTo(data);
        Summary crossingCheck = check("check-nh55", "NH55 can be crossed at every junction",
                SimMap.of(crossings.data(), speeds), timings, offerMinutes, crashes, main);
        Summary speedCheck = check("check-speeds", "all speeds 20% lower",
                SimMap.of(data, slower(speeds)), timings, offerMinutes, crashes, main);

        int mainIndex = scenarios.indexOf(main);
        return new SimReport(settings, timings, offerMinutes, speeds,
                CrashGenerator.crashRoads(data.edges()).totalKm(), new RoadPoints(data.edges()).totalKm(),
                crossings.added(), results.get(mainIndex), summaries.get(mainIndex), summaries,
                List.of(crossingCheck, speedCheck));
    }

    private static Summary check(String name, String change, SimMap map, CareTimings timings, double offerMinutes,
                                 List<Crash> crashes, Scenario main) {
        List<CrashResult> results = new CrashSimulator(map, timings, offerMinutes)
                .run(crashes, List.of(main)).getFirst();
        return Summary.of(name, change, main, results, timings.minContactGain());
    }

    /** Every speed 20% lower, for both vehicles, on and off the road. */
    static TravelSpeeds slower(TravelSpeeds speeds) {
        Map<String, Double> slower = new TreeMap<>();
        speeds.speeds().forEach((roadClass, kmh) -> slower.put(roadClass, kmh * SLOWER));
        return new TravelSpeeds(slower, speeds.vehicleFactor(), speeds.offRoadSpeed() * SLOWER,
                speeds.maxOffRoadKm());
    }
}
