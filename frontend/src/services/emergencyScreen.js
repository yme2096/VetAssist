// Mirrors EmergencyDetector for immediate warnings when the API is slow or unavailable.
const rules = [
  {
    "key": "BREATHING",
    "en": "Breathing difficulty or abnormal breathing",
    "te": "శ్వాసలో ఇబ్బంది లేదా అసాధారణ శ్వాస",
    "terms": [
      "difficulty breathing",
      "breathing difficulty",
      "shortness of breath",
      "respiratory distress",
      "శ్వాస ఇబ్బంది",
      "శ్వాస తీసుకోవడం కష్టం",
      "ఊపిరి ఆడకపోవడం",
      "breathing trouble",
      "trouble breathing",
      "struggling to breathe",
      "struggles to breathe",
      "cannot breathe",
      "can't breathe",
      "unable to breathe",
      "gasping",
      "labored breathing",
      "laboured breathing",
      "mouth breathing",
      "శ్వాసలో ఇబ్బంది",
      "శ్వాస తీసుకోవడంలో ఇబ్బంది",
      "శ్వాస తీసుకోలేక",
      "ఊపిరి తీసుకోలేక",
      "ఊపిరి ఆడటం లేదు",
      "ఊపిరి ఆడడం లేదు",
      "ఊపిరి తీసుకోవడం కష్ట",
      "శ్వాస తీసుకోవడం కష్ట"
    ]
  },
  {
    "key": "STANDING",
    "en": "Unable to stand normally",
    "te": "సాధారణంగా నిలబడలేకపోవడం",
    "terms": [
      "inability to stand",
      "unable to stand",
      "cannot stand",
      "నిలబడలేక",
      "నిలబడలేకపో",
      "can't stand",
      "cannot get up",
      "can't get up",
      "లేవలేక",
      "నిలబడటం లేదు"
    ]
  },
  {
    "key": "COLLAPSE",
    "en": "Collapse or loss of consciousness",
    "te": "కుప్పకూలడం లేదా స్పృహ కోల్పోవడం",
    "terms": [
      "collapse",
      "collapsed",
      "unconscious",
      "unresponsive",
      "కుప్పకూల",
      "స్పృహ కోల్పో"
    ]
  },
  {
    "key": "BLEEDING",
    "en": "Severe or uncontrolled bleeding",
    "te": "తీవ్రమైన లేదా ఆగని రక్తస్రావం",
    "terms": [
      "severe bleeding",
      "uncontrolled bleeding",
      "తీవ్ర రక్తస్రావ",
      "ఆగని రక్తస్రావ"
    ]
  },
  {
    "key": "SEIZURE",
    "en": "Seizure or convulsion",
    "te": "మూర్ఛ లేదా ఫిట్స్",
    "terms": [
      "seizure",
      "convulsion",
      "fits",
      "మూర్ఛ",
      "ఫిట్స్"
    ]
  },
  {
    "key": "POISONING",
    "en": "Possible poisoning or toxin exposure",
    "te": "విషం లేదా హానికర పదార్థం తిన్న అనుమానం",
    "terms": [
      "poison",
      "toxin",
      "chemical ingestion",
      "విషం",
      "విష పదార్థ",
      "రసాయనం తాగ"
    ]
  },
  {
    "key": "BLOAT",
    "en": "Abdominal swelling or suspected bloat",
    "te": "పొట్ట ఉబ్బరం అనుమానం",
    "terms": [
      "severe abdominal swelling",
      "bloat",
      "distended abdomen",
      "తీవ్రమైన పొట్ట ఉబ్బర",
      "పొట్ట ఉబ్బర",
      "abdominal swelling",
      "swollen abdomen",
      "swollen belly",
      "swollen stomach",
      "distended belly",
      "distended stomach",
      "abdomen is swollen",
      "stomach is swollen",
      "belly is swollen",
      "left flank is swollen",
      "swollen left flank",
      "swelling of the left flank",
      "left side is swollen",
      "left side is bulging",
      "ruminal tympany",
      "పొట్ట ఉబ్బ",
      "కడుపు ఉబ్బ",
      "కడుపు బాగా ఉబ్బ",
      "పొట్ట బాగా ఉబ్బ",
      "పొట్ట బాగా వాచ",
      "కడుపు వాచ",
      "పొట్ట వాచ",
      "ఎడమ వైపు ఉబ్బ",
      "ఎడమవైపు ఉబ్బ"
    ]
  },
  {
    "key": "INJURY",
    "en": "Severe injury or trauma",
    "te": "తీవ్రమైన గాయం",
    "terms": [
      "severe injury",
      "major trauma",
      "serious injury",
      "తీవ్రమైన గాయం",
      "పెద్ద గాయం"
    ]
  },
  {
    "key": "WEAKNESS",
    "en": "Extreme weakness",
    "te": "తీవ్రమైన నీరసం",
    "terms": [
      "extreme weakness",
      "profound weakness",
      "తీవ్ర నీరసం",
      "చాలా నీరస"
    ]
  },
  {
    "key": "ABNORMAL_BEHAVIOR",
    "en": "Sudden abnormal behavior or severe distress",
    "te": "ఆకస్మిక అసాధారణ ప్రవర్తన లేదా తీవ్రమైన ఇబ్బంది",
    "terms": [
      "abnormal behavior",
      "sudden behavior change",
      "severe distress",
      "ఆకస్మిక అసాధారణ ప్రవర్తన"
    ]
  },
  {
    "key": "OUTBREAK",
    "en": "Similar severe signs in multiple animals",
    "te": "అనేక జంతువుల్లో ఒకే తీవ్రమైన లక్షణాలు",
    "terms": [
      "contagious outbreak",
      "several animals",
      "multiple animals",
      "many animals sick",
      "అనేక జంతువులు",
      "చాలా జంతువులకు"
    ]
  },
  {
    "key": "SUDDEN_DEATH",
    "en": "Sudden animal death reported",
    "te": "ఆకస్మిక జంతు మరణం నివేదించబడింది",
    "terms": [
      "sudden death",
      "died suddenly",
      "ఆకస్మిక మరణ",
      "అకస్మాత్తుగా చన"
    ]
  }
];

export function emergencyObservations(form, language = "en") {
  const observed = [...(form.symptoms || []), form.description || ""].join(" ").toLowerCase().replace(/’/g, "\x27").replace(/\s+/g, " ");
  return rules.filter(rule => (rule.key === "BREATHING" && form.breathingNormal === false) ||
    (rule.key === "STANDING" && form.standingNormally === false) ||
    (rule.key === "BLOAT" && /(పొట్ట|కడుపు).{0,50}(ఉబ్బ|వాచ|వాపు)/u.test(observed)) ||
    rule.terms.some(term => observed.includes(term.toLowerCase())))
    .map(rule => ({ key: rule.key, label: language === "te" ? rule.te : rule.en }));
}
