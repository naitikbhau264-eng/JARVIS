const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
};

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return new Response(null, { headers: CORS_HEADERS });
    }
    if (request.method !== "POST") {
      return json({ error: "Use POST for assistant requests." }, 405);
    }
    if (!env.GEMINI_API_KEY || !env.JARVIS_ACCESS_TOKEN) {
      return json({ error: "Server secrets are not configured." }, 500);
    }
    const auth = request.headers.get("Authorization") || "";
    if (auth !== `Bearer ${env.JARVIS_ACCESS_TOKEN}`) {
      return json({ error: "Unauthorized." }, 401);
    }

    try {
      const body = await request.json();
      const message = String(body.message || "").trim().slice(0, 4000);
      const language = body.language === "English" ? "English" : "Hinglish";
      if (!message) return json({ error: "Message is required." }, 400);

      const systemInstruction = [
        "You are JARVIS, a helpful personal Android voice assistant.",
        "Answer in " + language + ".",
        "Use simple everyday language and a friendly Indian-English style.",
        "Keep replies short and direct, usually 1 to 3 sentences.",
        "Do not claim to control phone functions unless the app explicitly supports them.",
        "If unsure, say so clearly."
      ].join(" ");

      const response = await fetch(
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
            "x-goog-api-key": env.GEMINI_API_KEY
          },
          body: JSON.stringify({
            systemInstruction: {
              parts: [{ text: systemInstruction }]
            },
            contents: [{
              role: "user",
              parts: [{ text: message }]
            }],
            generationConfig: {
              temperature: 0.6,
              maxOutputTokens: 220
            }
          })
        }
      );

      const data = await response.json();
      if (!response.ok) {
        return json({ error: data.error?.message || "Gemini request failed." }, 502);
      }
      const reply = data.candidates?.[0]?.content?.parts
        ?.map(part => part.text || "")
        .join("")
        .trim();

      if (!reply) return json({ error: "Gemini returned an empty response." }, 502);
      return json({ reply });
    } catch (error) {
      return json({ error: "Invalid request or temporary AI service error." }, 400);
    }
  }
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...CORS_HEADERS, "Content-Type": "application/json" }
  });
}
