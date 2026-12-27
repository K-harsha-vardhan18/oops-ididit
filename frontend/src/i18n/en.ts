// All English text for the reporter, volunteer and ambulance pages.
// Owned by the lead. The question, hint, duty and "do not move" texts are fixed by
// section 6 of CONTRACT.md: do not reword them or add any medical advice.
export const en = {
  // Shared
  'app.name': 'Meet the Ambulance',
  'app.prototype': 'Prototype for a demo. Not a real emergency service. Volunteers and ambulances are made up.',
  'action.call112': 'Call 112',
  'action.gotIt': 'Got it',
  'action.tryAgain': 'Try again',
  'action.back': 'Back',
  'action.next': 'Next',
  'action.change': 'Change answer',
  'answer.yes': 'Yes',
  'answer.no': 'No',
  'answer.notSure': 'Not sure',
  'language.switch': 'हिन्दी',
  'status.sending': 'Sending…',
  'status.sent': 'Sent',
  'status.dispatcherReceived': 'Dispatcher received',
  'status.notSent': 'Not sent',
  'status.offline': 'No connection',
  'status.loading': 'Loading…',
  'error.generic': 'Something went wrong. Try again.',
  'error.linkNotFound': 'This link does not work. Call 112.',

  // Safety instructions (section 6)
  'safety.doNotMove': 'Do not move them. Wait for instructions.',
  'safety.contactLost': 'Do not move them. Call 112.',

  // The four questions (section 6)
  'question.reacts.title': 'Do they react?',
  'question.reacts.hint': 'Call loudly and tap the shoulder. Do not shake them.',
  'question.breathing.title': 'Are they breathing?',
  'question.breathing.hint': 'Look for the chest rising and falling.',
  'question.bleeding.title': 'Is there heavy bleeding?',
  'question.bleeding.hint': 'Blood flowing or pooling.',
  'question.trapped.title': 'Are they trapped?',
  'question.trapped.hint': 'Stuck in or under a vehicle.',
  'question.progress': 'Question {number} of 4',
  'question.allSent': 'All four answers given',

  // Reporter
  'accident.title': 'Report an accident',
  'accident.button': 'Accident',
  'accident.callFirst': 'Call 112 first if you can.',
  'location.title': 'Where is the accident?',
  'location.share': 'Share my location',
  'location.dropPin': 'Tap the map to mark the place',
  'location.confirm': 'Use this place',
  'location.failed': 'Could not get your location. Mark the place on the map.',
  'location.saved': 'Location sent',
  'location.change': 'Change place',
  'reporter.volunteer.waitingForLocation': 'Share the location so we can look for a volunteer.',
  'reporter.volunteer.searching': 'Looking for a volunteer nearby…',
  'reporter.volunteer.noneFound': 'No volunteer yet. Stay here and call 108 or 112.',
  'reporter.volunteer.onTheWay': 'A volunteer is on the way.',
  'reporter.volunteer.arrived': 'The volunteer has arrived.',
  'reporter.help.button': 'I can help',
  'reporter.help.explain': 'For registered volunteers only. Enter your registered phone number.',
  'reporter.help.phone': 'Phone number',
  'reporter.help.sent': 'If this number belongs to a verified volunteer, we have sent it a link.',
  'incident.closed': 'This incident is closed.',

  // Volunteer
  'offer.title': 'Someone needs help near you',
  'offer.minutes': 'About {minutes} minutes away',
  'offer.timeLeft': '{seconds} seconds left to answer',
  'offer.accept': 'Accept',
  'offer.reject': 'Reject',
  'offer.expired': 'This offer has expired.',
  'offer.taken': 'Someone else has taken this offer.',
  'offer.rejected': 'You rejected this offer.',
  'offer.cancelled': 'This offer was cancelled.',
  'offer.completed': 'Finished. Thank you.',
  'offer.yourDuties': 'What you do',
  'duty.HELPER': 'Call 108 or 112, warn traffic from a safe spot, stay with the victim.',
  'duty.FIRST_AIDER':
    'Call 108 or 112, warn traffic from a safe spot, stay with the victim. Bleeding control and CPR as trained.',
  'duty.TRANSPORTER':
    'Call 108 or 112, warn traffic from a safe spot, stay with the victim. Bleeding control and CPR only within your training. Drive to the meeting point only when the dispatcher sends Meet.',
  'tier.HELPER': 'Helper',
  'tier.FIRST_AIDER': 'First aider',
  'tier.TRANSPORTER': 'Transporter',
  'volunteer.goToCrash': 'Go to the accident',
  'volunteer.arrived': 'I have arrived',
  'volunteer.checkAnswers': 'Check the four answers',
  'volunteer.saidBefore': 'The marked answer was given before. Tap to confirm or change.',
  'volunteer.worse': 'Victim is worse',
  'volunteer.worseSent': 'The dispatcher has been told.',
  'volunteer.cancel': 'I cannot continue',
  'volunteer.cancelConfirm': 'Stop helping with this accident?',
  'volunteer.complete': 'Victim handed over',
  'volunteer.completeConfirm': 'Has the victim been handed over?',

  // Notices. messageKey from the server is one of these.
  'notice.stay': 'Do not move them. Wait for instructions.',
  'notice.meet': 'Drive the victim to the meeting point.',
  'notice.meet.other':
    'The other volunteer is driving the victim to the meeting point. You are not driving.',
  'notice.meet.reporter': 'The volunteer will drive the victim to meet the ambulance.',
  'notice.meet.ambulance': 'Go to the meeting point.',
  'notice.stay.ambulance': 'Go to the accident.',
  'notice.changed': 'Something has changed. Read this again.',
  'notice.locationChanged': 'The place of the accident has changed.',
  'notice.volunteerChanged':
    'The volunteer has changed. Do not move them. Wait for instructions.',
  'notice.cancelled': 'This incident was cancelled.',
  'notice.mustAcknowledge': 'Tap "Got it" so the dispatcher knows you have read this.',

  // Ambulance
  'ambulance.title': 'Ambulance',
  'ambulance.meetingPoint': 'Meeting point',
  'ambulance.accident': 'Accident',
  'ambulance.waitingForLocation': 'The place of the accident is not known yet.',
  'ambulance.mock': 'Mock: the ambulance position is made up.',

  // Poor network (step Q2)
  'offline.saved': 'Saved on this phone. It will be sent when the connection is back.',
  'offline.sendSms': 'Send by text message instead',
  'offline.smsDemo':
    'Demo only: {number} is a made-up number. Nobody receives this message automatically.',

  // Recordings (step Q2)
  'audio.play': 'Listen',
  'audio.stop': 'Stop the sound',
} as const

export type MessageKey = keyof typeof en
