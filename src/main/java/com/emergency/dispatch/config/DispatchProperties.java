package com.emergency.dispatch.config;

import com.emergency.dispatch.routing.CareTimings;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Settings under "dispatch" in application.yml.
 *
 * @param pin                PIN for the dispatcher console, from the DISPATCHER_PIN environment variable.
 *                           If blank, the app makes a random one at startup and prints it in the terminal
 * @param publicBaseUrl      address put in front of links in simulated messages
 * @param offerTimeout       how long a volunteer has to answer an offer
 * @param offerCheckInterval how often expired offers are looked for
 * @param ackTimeout         after this, an unacknowledged notice is flagged to the dispatcher
 * @param demoData           made-up data added at startup
 * @param timings            assumed delays, in minutes
 */
@ConfigurationProperties("dispatch")
public record DispatchProperties(@DefaultValue("") String pin,
                                 @DefaultValue("http://localhost:8080") String publicBaseUrl,
                                 @DefaultValue("30s") Duration offerTimeout,
                                 @DefaultValue("1s") Duration offerCheckInterval,
                                 @DefaultValue("30s") Duration ackTimeout,
                                 @DefaultValue DemoData demoData,
                                 @DefaultValue CareTimings timings) {

    public record DemoData(@DefaultValue("true") boolean enabled) {
    }
}
