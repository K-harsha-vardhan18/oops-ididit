package com.emergency.dispatch.dto.incident;

/** Returned when an incident is raised from the web page. */
public record IncidentLink(String token, String path) {
}
