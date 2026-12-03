# User guide

1. Start the API and frontend using the local instructions in [README.md](README.md), or start the Docker Compose stack.
2. Open the app and use **Animals** to add, edit, or remove an animal record.
3. Use **Health check** to record symptoms and observations. Emergency signs receive immediate escalation language.
4. Review the result and saved entries under **Health Records**. Guidance is informational and does not replace a veterinarian.
5. **Nearby veterinarians** can use browser location or manually entered latitude/longitude. Only active, credential-reviewed veterinarians who opt in to share their clinic phone and address appear. Distances are straight-line estimates; call to confirm availability before traveling.

Veterinarians can manage clinic name, phone, address, coordinates, and public contact-sharing consent from **Clinic profile** in the navigation. Clearing consent immediately removes public contact details from discovery results.

The current app has no accounts, so all records share one local dataset. Do not enter identifying or sensitive real-world information.

## Assessment photos

A photo is optional. Emergency rule screening does not send images to AI. Image forwarding to the configured provider is disabled unless the operator explicitly sets `AI_VISION_ENABLED=true` after verifying the exact model supports vision and reviewing provider privacy terms. When image analysis is unavailable, results state that the photo was not analyzed. Do not delay veterinary care or rely on a photo/model result as a diagnosis.
