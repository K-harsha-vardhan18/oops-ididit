import type { MessageKey } from './en'

// UNVERIFIED Hindi. No fluent speaker on the team has checked it yet.
// Same keys and same meaning as en.ts. The build fails if a key is missing.
// The question, hint, duty and "do not move" texts follow section 6 of CONTRACT.md:
// add no medical advice here. The dispatcher is called "कंट्रोल रूम" (control room).
export const hi: Record<MessageKey, string> = {
  // Shared
  'app.name': 'एम्बुलेंस से मिलें',
  'app.prototype': 'यह सिर्फ़ डेमो का नमूना है। यह असली इमरजेंसी सेवा नहीं है। वॉलंटियर और एम्बुलेंस बनावटी हैं।',
  'action.call112': '112 पर कॉल करें',
  'action.gotIt': 'समझ लिया',
  'action.tryAgain': 'फिर कोशिश करें',
  'action.back': 'पीछे',
  'action.next': 'आगे',
  'action.change': 'जवाब बदलें',
  'answer.yes': 'हाँ',
  'answer.no': 'नहीं',
  'answer.notSure': 'पक्का नहीं पता',
  'language.switch': 'English',
  'status.sending': 'भेज रहे हैं…',
  'status.sent': 'भेज दिया',
  'status.dispatcherReceived': 'कंट्रोल रूम को मिल गया',
  'status.notSent': 'नहीं भेजा गया',
  'status.offline': 'नेटवर्क नहीं है',
  'status.loading': 'खुल रहा है…',
  'error.generic': 'कुछ गड़बड़ हुई। फिर कोशिश करें।',
  'error.linkNotFound': 'यह लिंक काम नहीं करता। 112 पर कॉल करें।',

  // Safety instructions (section 6)
  'safety.doNotMove': 'उन्हें अपनी जगह से न हिलाएँ। निर्देश का इंतज़ार करें।',
  'safety.contactLost': 'उन्हें अपनी जगह से न हिलाएँ। 112 पर कॉल करें।',

  // The four questions (section 6)
  'question.reacts.title': 'क्या वे कोई प्रतिक्रिया देते हैं?',
  'question.reacts.hint': 'ज़ोर से आवाज़ दें और कंधा थपथपाएँ। उन्हें झकझोरें नहीं।',
  'question.breathing.title': 'क्या उनकी साँस चल रही है?',
  'question.breathing.hint': 'देखें कि छाती ऊपर-नीचे हो रही है या नहीं।',
  'question.bleeding.title': 'क्या बहुत ज़्यादा खून बह रहा है?',
  'question.bleeding.hint': 'खून बह रहा है या इकट्ठा हो रहा है।',
  'question.trapped.title': 'क्या वे फँसे हुए हैं?',
  'question.trapped.hint': 'गाड़ी के अंदर या नीचे फँसे हैं।',
  'question.progress': '4 में से सवाल {number}',
  'question.allSent': 'चारों जवाब दे दिए गए',

  // Reporter
  'accident.title': 'हादसे की जानकारी दें',
  'accident.button': 'हादसा',
  'accident.callFirst': 'हो सके तो पहले 112 पर कॉल करें।',
  'location.title': 'हादसा कहाँ हुआ है?',
  'location.share': 'मेरी लोकेशन भेजें',
  'location.dropPin': 'जगह दिखाने के लिए नक्शे पर दबाएँ',
  'location.confirm': 'यही जगह चुनें',
  'location.failed': 'आपकी लोकेशन नहीं मिली। नक्शे पर जगह दिखाएँ।',
  'location.saved': 'लोकेशन भेज दी',
  'location.change': 'जगह बदलें',
  'reporter.volunteer.waitingForLocation': 'लोकेशन भेजें, ताकि हम वॉलंटियर ढूँढ सकें।',
  'reporter.volunteer.searching': 'पास में वॉलंटियर ढूँढ रहे हैं…',
  'reporter.volunteer.noneFound':
    'अभी कोई वॉलंटियर नहीं मिला। यहीं रुकें और 108 या 112 पर कॉल करें।',
  'reporter.volunteer.onTheWay': 'एक वॉलंटियर रास्ते में हैं।',
  'reporter.volunteer.arrived': 'वॉलंटियर पहुँच गए हैं।',
  'reporter.help.button': 'मैं मदद के लिए तैयार हूँ',
  'reporter.help.explain':
    'सिर्फ़ रजिस्टर्ड वॉलंटियर के लिए। अपना रजिस्टर्ड फ़ोन नंबर डालें।',
  'reporter.help.phone': 'फ़ोन नंबर',
  'reporter.help.sent':
    'अगर यह नंबर किसी सत्यापित वॉलंटियर का है, तो हमने उस पर लिंक भेज दिया है।',
  'incident.closed': 'यह मामला बंद हो चुका है।',

  // Volunteer
  'offer.title': 'आपके आस-पास किसी को मदद चाहिए',
  'offer.minutes': 'करीब {minutes} मिनट दूर',
  'offer.timeLeft': 'जवाब देने के लिए {seconds} सेकंड बाकी',
  'offer.accept': 'स्वीकार करें',
  'offer.reject': 'मना करें',
  'offer.expired': 'इस अनुरोध का समय खत्म हो गया है।',
  'offer.taken': 'यह अनुरोध किसी और ने ले लिया है।',
  'offer.rejected': 'आपने इस अनुरोध को मना कर दिया।',
  'offer.cancelled': 'यह अनुरोध रद्द कर दिया गया।',
  'offer.completed': 'काम पूरा हुआ। धन्यवाद।',
  'offer.yourDuties': 'आपको क्या करना है',
  'duty.HELPER':
    '108 या 112 पर कॉल करें, सुरक्षित जगह से आने-जाने वाली गाड़ियों को सावधान करें, घायल के साथ रहें।',
  'duty.FIRST_AIDER':
    '108 या 112 पर कॉल करें, सुरक्षित जगह से आने-जाने वाली गाड़ियों को सावधान करें, घायल के साथ रहें। खून रोकना और CPR अपनी ट्रेनिंग के अनुसार करें।',
  'duty.TRANSPORTER':
    '108 या 112 पर कॉल करें, सुरक्षित जगह से आने-जाने वाली गाड़ियों को सावधान करें, घायल के साथ रहें। खून रोकना और CPR सिर्फ़ अपनी ट्रेनिंग की सीमा में करें। मिलने की जगह तक गाड़ी तभी ले जाएँ, जब कंट्रोल रूम मिलने का निर्देश भेजे।',
  'tier.HELPER': 'मददगार',
  'tier.FIRST_AIDER': 'फ़र्स्ट एड मददगार',
  'tier.TRANSPORTER': 'गाड़ी वाले मददगार',
  'volunteer.goToCrash': 'हादसे की जगह पर जाएँ',
  'volunteer.arrived': 'मैं मौके पर हूँ',
  'volunteer.checkAnswers': 'चारों जवाब जाँचें',
  'volunteer.saidBefore': 'जिस जवाब पर निशान है, वह पहले दिया गया था। सही हो तो उसी पर दबाएँ, नहीं तो बदलें।',
  'volunteer.worse': 'घायल की हालत बिगड़ गई है',
  'volunteer.worseSent': 'कंट्रोल रूम को बता दिया गया है।',
  'volunteer.cancel': 'मुझसे आगे नहीं हो पाएगा',
  'volunteer.cancelConfirm': 'क्या आप इस हादसे में मदद करना बंद करना चाहते हैं?',
  'volunteer.complete': 'घायल को सौंप दिया',
  'volunteer.completeConfirm': 'क्या घायल को सौंप दिया गया है?',

  // Notices. messageKey from the server is one of these.
  'notice.stay': 'उन्हें अपनी जगह से न हिलाएँ। निर्देश का इंतज़ार करें।',
  'notice.meet': 'घायल को गाड़ी में लेकर मिलने की जगह तक जाएँ।',
  // UNVERIFIED like the rest. Important for safety: check this one first.
  'notice.meet.other':
    'दूसरे वॉलंटियर घायल को गाड़ी से मिलने की जगह तक ले जा रहे हैं। आप गाड़ी नहीं चला रहे हैं।',
  'notice.meet.reporter': 'वॉलंटियर घायल को गाड़ी से ले जाकर एम्बुलेंस से मिलेंगे।',
  'notice.meet.ambulance': 'मिलने की जगह पर जाएँ।',
  'notice.stay.ambulance': 'हादसे की जगह पर जाएँ।',
  'notice.changed': 'कुछ बदल गया है। इसे फिर से पढ़ें।',
  'notice.locationChanged': 'हादसे की जगह बदल गई है।',
  'notice.volunteerChanged':
    'वॉलंटियर बदल गए हैं। उन्हें अपनी जगह से न हिलाएँ। निर्देश का इंतज़ार करें।',
  'notice.cancelled': 'यह मामला रद्द कर दिया गया है।',
  'notice.mustAcknowledge':
    '"समझ लिया" दबाएँ, ताकि कंट्रोल रूम को पता चले कि आपने इसे पढ़ लिया है।',

  // Ambulance
  'ambulance.title': 'एम्बुलेंस',
  'ambulance.meetingPoint': 'मिलने की जगह',
  'ambulance.accident': 'हादसा',
  'ambulance.waitingForLocation': 'हादसे की जगह अभी पता नहीं है।',
  'ambulance.mock': 'नकली (डेमो): एम्बुलेंस की जगह बनावटी है।',

  // Poor network (step Q2)
  'offline.saved': 'इस फ़ोन में सेव है। नेटवर्क आने पर भेज दिया जाएगा।',
  'offline.sendSms': 'इसकी जगह SMS से भेजें',
  'offline.smsDemo':
    'सिर्फ़ डेमो: {number} एक बनावटी नंबर है। यह मैसेज अपने-आप किसी को नहीं मिलता।',

  // Recordings (step Q2)
  'audio.play': 'सुनें',
  'audio.stop': 'आवाज़ बंद करें',
}
