# API documentation

Base URL: `http://localhost:8080/api`. JSON validation failures return HTTP 400. Access tokens are sent as `Authorization: Bearer <accessToken>`. Protected endpoints return 401 without a valid token and 403 when the authenticated role is not allowed. OpenAPI/Swagger is not configured.

## Authentication

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/auth/register/farmer` | Public | Create farmer account |
| POST | `/auth/register/veterinarian` | Public | Create unverified veterinarian account |
| POST | `/auth/login` | Public | Login; returns access token, refresh token, expiry, user summary |
| POST | `/auth/refresh` | Public, refresh token required | Revoke prior refresh token and rotate tokens |
| POST | `/auth/logout` | Public, refresh token required | Revoke refresh token |
| GET | `/auth/me` | Authenticated | Return current user summary |

Registration/login JSON fields: `fullName`, `email`, `password`, optional `phone`. Password length is 10–72 characters. Farmer and veterinarian accounts have separate registration paths. Admin accounts are provisioned on startup from `ADMIN_EMAIL` and `ADMIN_PASSWORD`, not through public registration.

Example:

```json
{"fullName":"Ravi Kumar","email":"ravi@example.test","password":"StrongFarmPass2026","phone":"9000000000"}
```

## Farmer data

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET, POST | `/animals` | FARMER | List/create owned animals |
| PUT, DELETE | `/animals/{id}` | FARMER, owner only | Update/remove owned animal |
| GET, PUT | `/farms` | FARMER, owner only | Read or create/update the signed-in farmer's farm profile |
| POST, GET | `/health-assessments` | FARMER | Create/list owned assessments |
| GET, DELETE | `/health-assessments/{id}` | FARMER, owner only | Read/remove owned assessment |

Example animal: `{"name":"Lakshmi","animalType":"Cow","breed":"Gir","age":4,"sex":"FEMALE","weight":380}`. Animal API responses use DTOs and do not return account data.

Example farm: `{"name":"Green Farm","village":"Anantapur","district":"Anantapur","state":"Andhra Pradesh","latitude":14.68,"longitude":77.60,"farmSizeAcres":3.5}`. `GET /farms` returns 404 until the farmer creates a profile.

### Assessment input and AI configuration

`POST /health-assessments` accepts the structured symptom fields above, plus optional `language` (`en` or `te`). `POST /health-assessments/with-image` accepts multipart `assessment` JSON and an optional signature-checked JPEG/PNG `image` up to 3 MB. Assessments and optional images are persisted with owner checks. Image bytes are forwarded only with `AI_VISION_ENABLED=true`; the default is false. If vision is disabled or emergency rules run, `result.imageAnalysisStatus` identifies that the image was not analyzed. Voice input is transcribed in supported browsers and submitted as text.

The OpenAI adapter is enabled only when `DEMO_MODE=false` and `AI_ENABLED=true`; set `OPENAI_API_KEY`, with optional `OPENAI_MODEL` and `OPENAI_BASE_URL`. It will not call the model without matching veterinarian-approved knowledge excerpts. Admins submit source records at `/admin/knowledge-sources`; active verified veterinarians review them at `/veterinarian/knowledge-sources/pending` and approve or reject using `/veterinarian/knowledge-sources/{id}/review`. Only approved sources are retrievable. Model output cannot control emergency status and is validated before use. Without a key or matching reviewed sources, the API returns an explicit unavailable/ungrounded status and safe fallback.

## Veterinary search

`GET /vets/verified` is public and lists practitioners whose uploaded credentials were approved by a VetAssist administrator. `GET /vets/nearby?lat=...&lng=...&radiusKm=...` filters active, verified practitioners with Google-geocoded clinic coordinates and returns straight-line distance plus a Google Maps directions link. Radius defaults to `MAPS_DEFAULT_RADIUS_KM` and is limited to 1–250 km. Geocoding happens after manual credential approval; if `MAPS_API_KEY` is absent or Google cannot resolve the address, that profile is omitted from nearby results. Opening hours, drive-time distance, and an embedded map are not integrated.

## Veterinarian verification and admin review

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET | `/veterinarian/verification` | VETERINARIAN | Read own verification status |
| POST multipart | `/veterinarian/credentials` | VETERINARIAN | Submit license, practice address, and PDF/JPEG/PNG credential (max 8 MB) |
| GET | `/admin/veterinarians` | ADMIN | List veterinarian accounts and review state |
| GET | `/admin/veterinarians/{id}/credential` | ADMIN | Download submitted credential |
| POST | `/admin/veterinarians/{id}/decision` | ADMIN | Approve or reject submitted credential; JSON `{ "approve": true, "note": "..." }` |

Admin review is a manual document review and does not query an official licensing authority.

## Consultations and persistent chat

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST, GET | `/consultations` | FARMER creates; participants list | Create/list farmer requests or assigned veterinarian consultations |
| GET | `/consultations/available` | VERIFIED VETERINARIAN | List open requests |
| POST | `/consultations/{id}/accept` | VERIFIED VETERINARIAN | Accept an open request |
| POST | `/consultations/{id}/complete` | Participant | Complete an accepted consultation |
| GET, POST | `/consultations/{id}/messages` | Participant | Read/send persistent chat messages (POST JSON `{ "body": "..." }`) |

Chat uses periodic HTTP polling in the current frontend; it is not WebSocket real time. Chat access is limited to consultation participants.

## Emergency escalation

An emergency assessment automatically creates an owner-scoped event with status `DETECTED` and `detectedAt`. The farmer can list their events with `GET /emergency-events`, then escalate one with `POST /emergency-events/{id}/escalate`. This creates an urgent consultation visible at the top of active verified veterinarians' `/consultations/available` queue. Event status advances through request, acceptance, and completion with timestamps; emergency screening and safe precautions run even if AI is unavailable. Use the separate nearby directory and phone links for immediate contact; response is not guaranteed by the application.

## Prescriptions and animal medical timeline

- `POST /consultations/{id}/prescriptions` — assigned verified veterinarian on an accepted linked-animal consultation only. Accepts notes and 1–20 medicine rows with dose instruction, route, frequency, duration, additional instructions, and milk/meat withdrawal days.
- `GET /consultations/{id}/prescriptions` — consultation participants.
- `GET /consultations/{id}/prescriptions/{prescriptionId}/pdf` — participant-only downloadable PDF.
- `GET /animals/{animalId}/medical-history` — owning farmer's assessment/prescription timeline.

## Preventive care and notifications

- `GET, POST /care-records` — farmer-owned vaccination, deworming, follow-up, and other care entries. POST requires an owned animal, title, type, and scheduled timestamp.
- `POST /care-records/{id}/complete` — owning farmer marks the item complete.
- `GET /notifications`, `POST /notifications/{id}/read` — current account's in-app reminder notifications. The hourly scheduler creates a notification once a reminder is within three days. There is no SMS/email adapter.

## Video calling

Audio/video calling is outside the current product scope. Call signaling endpoints and frontend controls are removed and return HTTP 404. The V11 migration remains unchanged for compatibility with databases where it has already been applied; those legacy tables are not used by the application.

## Admin operations

- `GET /admin/analytics` returns live aggregate counts.
- `GET /admin/users` lists farmer and veterinarian accounts; `PATCH /admin/users/{id}/active` suspends/reactivates non-admin accounts and records an audit event.
- `GET /admin/audit-log` returns the latest 100 recorded events (currently veterinarian approval/rejection and account activation/suspension).
- `GET /admin/knowledge-sources`, `POST /admin/knowledge-sources` manage pending veterinarian-reviewed RAG sources.

Authentication paths are limited to 30 requests per source IP per minute per API instance. This in-memory limit is not shared across replicas; use an API gateway or WAF in a deployed environment.
# Account verification and recovery

The public account endpoints are `POST /api/auth/verification/request`, `POST /api/auth/verify-email`, `POST /api/auth/password/forgot`, and `POST /api/auth/password/reset`. Forgot/reset-request responses are generic to avoid account enumeration. Reset accepts `{ "token": "…", "password": "10–72 characters" }`; verification accepts `{ "token": "…" }`. Registration returns a verification-required response instead of issuing a session when `REQUIRE_EMAIL_VERIFICATION=true`. Existing accounts remain verified by migration V13.

`POST /api/admin/knowledge-sources/document` accepts multipart fields `title`, optional `species`, `topicTags`, `sourceUrl`, and `file` (`.txt` or text PDF, max 5 MB). Uploads create pending knowledge sources; only verified veterinarians may approve them. Scanned PDF OCR is unsupported.

Admins can inspect `GET /api/admin/email-delivery`, retry dead-letter messages with `POST /api/admin/email-delivery/{id}/retry`, and inspect the latest 100 security events at `GET /api/admin/security-events`. Admin APIs require the ADMIN role. Email status `SENT` records SMTP acceptance, not proof of inbox delivery.
