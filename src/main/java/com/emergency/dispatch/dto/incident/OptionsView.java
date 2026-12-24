package com.emergency.dispatch.dto.incident;

import com.emergency.dispatch.routing.RendezvousResult;

import java.util.List;

/** Wait, Meet and Direct times, plus the hard rules that currently disable Meet. */
public record OptionsView(RendezvousResult comparison, List<MeetBlocker> meetBlockers) {
}
