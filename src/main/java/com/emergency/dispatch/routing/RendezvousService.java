package com.emergency.dispatch.routing;

/**
 * Compares waiting for the ambulance with driving to meet it. Used by both the app and the simulator.
 * It only calculates times. It does not know the four answers and never gives an instruction.
 */
public interface RendezvousService {

    RendezvousResult compare(RendezvousInput input);
}
