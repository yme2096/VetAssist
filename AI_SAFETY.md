# AI and animal health safety

## Behavior and limits

Emergency intake is handled by the deterministic rule screen and a short, bilingual emergency response. It skips knowledge retrieval and does not invoke either OpenAI or Ollama; the event is persisted/escalated immediately after assessment save. A failed or stalled provider therefore cannot delay the emergency result.

The emergency results page may request an optional follow-up after it has rendered the warning. That request cannot change the saved `EMERGENCY` risk, block escalation, or replace the immediate warning. It reports `AI_NOT_CONFIGURED` when demo mode is on or AI is disabled, and it does not treat the demo adapter response as live inference. A live provider is called only when explicitly enabled and at least one approved, species-matched knowledge excerpt is retrieved. Possible concerns are omitted unless a future reviewed-source feature can support them; generated text is presented as an explanation, never a diagnosis.

Emergency-specific precautions are extracted only from content approved by a veterinarian and only from a clearly marked section titled `Veterinarian-reviewed precautions:`, `Emergency precautions:`, or `Precautions approved by veterinarian:` followed by bullet items. Medicine, dosage, and treatment-like instructions are filtered out. Sources without this explicit section produce no precaution list. Add approved guidance in English or Telugu with the relevant species and symptom topic tags; the UI omits empty sections.

### Local Ollama provider

Ollama is optional and selected only on the Spring Boot server using `AI_PROVIDER=ollama`, with `AI_ENABLED=true` and `DEMO_MODE=false`. It shares the reviewed-source gate and response validation with the existing OpenAI adapter. Provider errors, timeouts, missing sources, unsupported image input, or invalid responses return an explicit unavailable result; they do not create an AI diagnosis. Emergency detection/escalation executes independently and preserves emergency severity when Ollama fails. The configured model cannot prescribe medicines or set doses/withdrawal periods. `qwen2.5:3b` has not received clinical validation and has not been live-tested here. Do not enable real case use based on adapter tests alone.

- Emergency detection runs in backend rules before the AI service. The model cannot choose or reduce risk level or veterinarian urgency.
- With `DEMO_MODE=true`, the app returns clearly labeled rule-based sample guidance. With demo mode off and AI disabled or unavailable, it reports the provider state and retains emergency screening.
- Embedding requests also remain disabled in demo mode and whenever `AI_ENABLED=false`, even if an OpenAI key is present. In that configuration, retrieval uses approved-source lexical matching and does not send farmer observations to an embeddings provider.
- The OpenAI adapter returns only an observation summary and follow-up questions. It is instructed not to diagnose, recommend medicines, treatment, doses, prognosis, or triage. Unexpected fields and output containing common medicine/dose/diagnosis terms are rejected to a deterministic safe response.
- Other action and warning sections use fixed safety text. They do not come from model output.
- Only knowledge excerpts approved by an active, verified veterinarian can be retrieved. Admin-submitted content remains pending until reviewed. No medical sources are seeded; the RAG feature returns no AI summary for a topic until matching sources have been reviewed and approved.
- Optional JPEG/PNG images up to 3 MB are signature-checked and persisted with the assessment. Image bytes are not sent to any provider unless `AI_VISION_ENABLED=true` explicitly opts in for the configured model. This setting defaults to false because model names alone do not prove vision capability. Emergency screening never calls AI and marks attached images as not analyzed. Unsupported models return an explicit image-not-analyzed result. The stored image is not exposed by the assessment read API.
- English and Telugu response generation is supported. Voice entry uses browser speech recognition when available and places recognized text in the observation field.

This is still an informational support tool, not a diagnostic or treatment system. Keyword-based emergency screening can miss emergencies, and model output can still be incomplete or wrong despite validation. Contact a qualified veterinarian for care; do not delay urgent care while waiting for the application.

## Enabling the provider

Set `DEMO_MODE=false`, `AI_ENABLED=true`, `OPENAI_API_KEY`, and optionally `OPENAI_MODEL` and `OPENAI_BASE_URL`. The adapter uses OpenAI Chat Completions with JSON output. Image bytes are forwarded only when `AI_VISION_ENABLED=true`; the default is false, and operators must verify the exact configured model supports vision. Emergency requests never reach a model. It is tested with a mocked HTTP provider; no live provider key was available in this environment. Admins must submit source excerpts and a verified veterinarian must approve matching content before RAG summaries are returned.

Never commit API keys, copy medical content without permission, or treat a passing software test as clinical validation. Provider policies, data handling, and operational suitability must be reviewed before use with real records.
# Reviewed knowledge ingestion

Administrators can submit authorized plain text or text-based PDF/TXT documents up to 5 MB. The backend extracts text, limits indexed content to 20,000 characters, splits it into chunks and keeps it pending until a verified veterinarian approves it. Scanned PDFs are not OCR processed. When an OpenAI API key is configured, chunk embeddings use the configurable `EMBEDDING_MODEL` (default `text-embedding-3-small`) and semantic cosine ranking; failures or missing credentials fall back to lexical matching. Only approved sources are eligible. No live embedding provider or clinical retrieval-quality assessment has been completed.

### Conversational education
The observation chat can provide limited, source-linked general education for
cattle feeding changes, heat exposure, abnormal milk or udder signs, calf
diarrhea and coughing. These statements are implemented in
`ConversationEducation` and are **not veterinarian-approved treatment
protocols**. English and Telugu text is separate from the reviewed clinical
recommendation registry. Groq selects eligible explanation and question IDs;
the backend validates every ID and renders fixed, source-linked text. Previously
delivered explanations are not repeated automatically on ordinary updates.
With no consent, no matching explanation, provider failure or rate limits, the
application uses an honest local response. Emergency screening and published
clinical precautions continue to be independent of this feature. Drug names,
doses, definitive diagnoses and personalized treatments are not generated.
