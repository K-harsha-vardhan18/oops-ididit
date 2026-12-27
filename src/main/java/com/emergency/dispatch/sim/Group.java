package com.emergency.dispatch.sim;

/** What happened after a crash. Every crash is in exactly one group. */
enum Group {
    MEET_SUGGESTED,
    /** Nobody accepted, or everyone who accepted would arrive after the ambulance. */
    NO_VOLUNTEER_COULD_HELP,
    /** A transporter would arrive before the ambulance, but the rule does not suggest Meet. */
    MEET_NO_BETTER,
    /** Only a helper or first aider would arrive before the ambulance. They may not drive the victim. */
    VOLUNTEER_MAY_NOT_DRIVE
}
