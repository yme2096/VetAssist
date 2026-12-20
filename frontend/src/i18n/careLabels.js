// Translate known UI values only. Preserve farmer text, references and veterinarian instructions.
const telugu = new Map(Object.entries({
  Cow:'ఆవు', Buffalo:'గేదె', Calf:'దూడ', Goat:'మేక', Sheep:'గొర్రె', Poultry:'కోళ్లు',
  Dog:'కుక్క', Other:'ఇతర', 'Other livestock':'ఇతర పశువు',
  Fever:'జ్వరం', Cough:'దగ్గు', 'Difficulty breathing':'శ్వాస తీసుకోవడంలో ఇబ్బంది',
  Diarrhea:'విరేచనాలు', Vomiting:'వాంతులు', 'Loss of appetite':'ఆకలి తగ్గడం', Weakness:'బలహీనత',
  'Excessive salivation':'అధిక లాలాజలం', Swelling:'వాపు', Wound:'గాయం', Limping:'కుంటడం',
  'Skin problems':'చర్మ సమస్యలు', 'Eye problems':'కంటి సమస్యలు', 'Nasal discharge':'ముక్కు స్రావం',
  'Reduced milk production':'పాల ఉత్పత్తి తగ్గడం', 'Abnormal behavior':'అసాధారణ ప్రవర్తన',
  LOW:'తక్కువ', MODERATE:'మధ్యస్థం', HIGH:'ఎక్కువ', EMERGENCY:'అత్యవసరం',
  URGENT:'వెంటనే సంప్రదించండి', RECOMMENDED:'సంప్రదించడం మంచిది', REVIEW:'పరిశీలన అవసరం',
  ONGOING:'కొనసాగుతోంది', AWAITING_VETERINARIAN:'పశువైద్యుడి స్పందన కోసం వేచి ఉన్నారు',
  RECOVERING:'కోలుకుంటోంది', RESOLVED:'పరిష్కరించబడింది', DETECTED:'గుర్తించబడింది',
  REQUESTED:'అభ్యర్థన పంపారు', ACCEPTED:'అంగీకరించారు', COMPLETED:'పూర్తయింది',
  CANCELLED:'రద్దయింది', REJECTED:'తిరస్కరించారు', DECLINED:'తిరస్కరించారు',
  VACCINATION:'టీకా', DEWORMING:'నులిపురుగుల నివారణ', FOLLOW_UP:'తదుపరి తనిఖీ',
  OTHER:'ఇతర', UNKNOWN:'తెలియదు', FEMALE:'ఆడ', MALE:'మగ'
}));

export function careLabel(value,language) {
  if (!value) return '';
  if (language === 'te' && telugu.has(value)) return telugu.get(value);
  return value.replaceAll('_',' ');
}

const durationLabels = new Map([
  ['LESS THAN 6 HOURS',['Less than 6 hours','6 గంటల కంటే తక్కువ']],
  ['SIX TO 24 HOURS',['6–24 hours','6–24 గంటలు']],
  ['ONE TO 3 DAYS',['1–3 days','1–3 రోజులు']],
  ['MORE THAN 3 DAYS',['More than 3 days','3 రోజుల కంటే ఎక్కువ']],
  ['UNKNOWN',['Not sure','తెలియదు']]
]);

// Older deterministic results contain literal duration enums even in Telugu.
export function observationLabel(value,language){
  const match=/^(?:Duration|వ్యవధి|లక్షణాల వ్యవధి): (.+)$/.exec(value);
  const labels=match&&durationLabels.get(match[1].replaceAll('_',' '));
  if (!labels) return value;
  return language==='te'?'లక్షణాల వ్యవధి: '+labels[1]:'Duration: '+labels[0];
}
