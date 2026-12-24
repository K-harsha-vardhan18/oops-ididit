package com.emergency.dispatch.sim;

import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Draws the main result as an SVG picture. It has its own light background, so it can be read on a light and
 * on a dark page. Every row is named and every value is written out, so nothing depends on colour.
 */
final class Chart {

    private static final int WIDTH = 860;
    private static final int LEFT = 160;       // where 0 minutes is
    private static final int RIGHT = 690;      // where the axis ends
    private static final int MEDIAN_COLUMN = 760;
    private static final int P90_COLUMN = 830;
    private static final int TOP = 130;
    private static final int ROW = 24;
    private static final int GROUP = 34 + ROW * Option.values().length;

    private static final String TEXT = "#191919";
    private static final String QUIET_TEXT = "#5c5c5c";
    private static final String GRID = "#e2e2e2";

    private final StringBuilder svg = new StringBuilder();
    private final int axisEnd;

    private Chart(int axisEnd) {
        this.axisEnd = axisEnd;
    }

    static String draw(Summary summary) {
        double longest = summary.options().values().stream()
                .flatMap(stats -> Stream.of(stats.firstHelper(), stats.contact(), stats.hospital()))
                .mapToDouble(Percentiles::p90).filter(Double::isFinite).max().orElse(10);
        return new Chart((int) Math.ceil(longest / 10) * 10).drawAll(summary);
    }

    private String drawAll(Summary summary) {
        int bottom = TOP + 3 * GROUP;
        int height = bottom + 118;
        line("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 %d %d\" width=\"%d\" height=\"%d\" role=\"img\""
                + " aria-labelledby=\"title desc\" font-family=\"Segoe UI, Helvetica, Arial, sans-serif\">",
                WIDTH, height, WIDTH, height);
        line("<title id=\"title\">Simulated minutes to first helper, paramedic contact and hospital</title>");
        line("<desc id=\"desc\">Median and 90th percentile for Wait, Meet, Direct and Ambulance alone. "
                + "The same numbers are in the table in summary.md.</desc>");
        line("<rect x=\"0.5\" y=\"0.5\" width=\"%d\" height=\"%d\" rx=\"8\" fill=\"#ffffff\" stroke=\"#c8c8c8\"/>",
                WIDTH - 1, height - 1);
        text(24, 34, 19, TEXT, "start", true, "Simulated: how long help takes after a crash");
        text(24, 57, 13, QUIET_TEXT, "start", false, String.format(Locale.ROOT,
                "%,d made-up crashes, %d volunteers in the area, %s.", summary.counted(),
                summary.scenario().volunteers(), summary.scenario().extraDelay() == 0 ? "no extra ambulance delay"
                        : summary.scenario().extraDelay() + " minutes extra ambulance delay"));
        text(24, 76, 13, QUIET_TEXT, "start", false, String.format(Locale.ROOT,
                "Meet was suggested in %,d of them (%s). In all others, Meet counts as Wait.", summary.suggested(),
                SimReport.percent(summary.suggested(), summary.counted())));
        legend();
        text(MEDIAN_COLUMN, 106, 12, QUIET_TEXT, "end", true, "Median");
        text(P90_COLUMN, 106, 12, QUIET_TEXT, "end", true, "90th pct.");
        axis(bottom);
        group(summary, 0, "Minutes to first helper at the crash", Summary.Stats::firstHelper);
        group(summary, 1, "Minutes to paramedic contact", Summary.Stats::contact);
        group(summary, 2, "Minutes to hospital", Summary.Stats::hospital);
        text((LEFT + RIGHT) / 2, bottom + 42, 13, TEXT, "middle", false, "Minutes after the crash was reported");
        text(24, bottom + 72, 12, QUIET_TEXT, "start", false,
                "Direct never meets a paramedic on the way, so its contact time is the arrival at hospital. "
                        + "Ambulance alone: no volunteer at all.");
        text(24, bottom + 92, 12, QUIET_TEXT, "start", false,
                "All speeds and delays are assumptions. Roads: © OpenStreetMap contributors, ODbL.");
        line("</svg>");
        return svg.toString();
    }

    private void legend() {
        line("<circle cx=\"%d\" cy=\"102\" r=\"5\" fill=\"%s\"/>", LEFT + 5, QUIET_TEXT);
        text(LEFT + 16, 106, 12, QUIET_TEXT, "start", false, "Median (half of the crashes are faster)");
        line("<rect x=\"%d\" y=\"97.5\" width=\"9\" height=\"9\" fill=\"#ffffff\" stroke=\"%s\" stroke-width=\"2\"/>",
                LEFT + 250, QUIET_TEXT);
        text(LEFT + 266, 106, 12, QUIET_TEXT, "start", false, "90th percentile (9 in 10 are faster)");
    }

    private void axis(int bottom) {
        for (int minute = 0; minute <= axisEnd; minute += 10) {
            for (int top = TOP; top < bottom; top += GROUP) { // not through the group titles
                line("<line x1=\"%s\" y1=\"%d\" x2=\"%s\" y2=\"%d\" stroke=\"%s\"/>",
                        x(minute), top + 18, x(minute), top + GROUP - 8, minute == 0 ? "#8a8a8a" : GRID);
            }
            text(x(minute), bottom + 18, 12, QUIET_TEXT, "middle", false, String.valueOf(minute));
        }
    }

    private void group(Summary summary, int index, String title, Function<Summary.Stats, Percentiles> measure) {
        int top = TOP + index * GROUP;
        text(24, top + 10, 13, TEXT, "start", true, title);
        int y = top + 30;
        for (Option option : Option.values()) {
            Percentiles value = measure.apply(summary.options().get(option));
            String colour = colour(option);
            text(LEFT - 14, y + 4, 13, TEXT, "end", false, option.label);
            line("<line x1=\"%s\" y1=\"%d\" x2=\"%s\" y2=\"%d\" stroke=\"%s\" stroke-width=\"2\"/>",
                    x(value.median()), y, x(value.p90()), y, colour);
            line("<circle cx=\"%s\" cy=\"%d\" r=\"5\" fill=\"%s\"/>", x(value.median()), y, colour);
            line("<rect x=\"%s\" y=\"%s\" width=\"9\" height=\"9\" fill=\"#ffffff\" stroke=\"%s\" stroke-width=\"2\"/>",
                    SimReport.number(position(value.p90()) - 4.5, 1), y - 4.5, colour);
            text(MEDIAN_COLUMN, y + 4, 13, TEXT, "end", false, SimReport.minutes(value.median()));
            text(P90_COLUMN, y + 4, 13, TEXT, "end", false, SimReport.minutes(value.p90()));
            y += ROW;
        }
    }

    private static String colour(Option option) {
        return switch (option) {
            case WAIT -> "#257de0";
            case MEET -> "#f47230";
            case DIRECT -> "#00b894";
            case AMBULANCE_ALONE -> "#8a8a8a";
        };
    }

    private double position(double minutes) {
        return LEFT + minutes / axisEnd * (RIGHT - LEFT);
    }

    private String x(double minutes) {
        return SimReport.number(position(minutes), 1);
    }

    private void text(Object x, int y, int size, String colour, String anchor, boolean bold, String words) {
        line("<text x=\"%s\" y=\"%d\" font-size=\"%d\" fill=\"%s\" text-anchor=\"%s\"%s>%s</text>",
                x, y, size, colour, anchor, bold ? " font-weight=\"600\"" : "", words);
    }

    private void line(String format, Object... values) {
        svg.append(String.format(Locale.ROOT, format, values)).append('\n');
    }
}
