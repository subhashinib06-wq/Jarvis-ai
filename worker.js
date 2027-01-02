export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "https://subhashinib06-wq.github.io",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }

    if (request.method !== "POST") {
      return new Response("JARVIS backend ready, Sir.", {
        headers: cors
      });
    }

    if (request.headers.get("Origin") !== cors["Access-Control-Allow-Origin"]) {
      return Response.json(
        { reply: "Access denied, Sir." },
        { status: 403, headers: cors }
      );
    }

    try {
      const { message, history, facts } = await request.json();

      if (typeof message !== "string" || !message || message.length > 2000) {
        return Response.json(
          { reply: "Message missing or too long, Sir." },
          { status: 400, headers: cors }
        );
      }

      const pastMessages = (Array.isArray(history) ? history : [])
        .filter(item => item &&
          (item.role === "user" || item.role === "assistant") &&
          typeof item.content === "string")
        .slice(-10)
        .map(item => ({ role: item.role, content: item.content.slice(0, 500) }));

      const savedFacts = (Array.isArray(facts) ? facts : [])
        .filter(fact => typeof fact === "string")
        .slice(-30)
        .map(fact => "- " + fact.slice(0, 200))
        .join("\n");

      const result = await env.AI.run(
        "@cf/meta/llama-4-scout-17b-16e-instruct",
        {
          messages: [
            {
              role: "system",
              content: "You are JARVIS. Always address the user as Sir. Reply in the same language and writing style as the user's message: if the user writes Telugu using English letters, reply in Romanized Telugu; if the user writes Telugu script, reply in Telugu script; if the user writes English, reply in English. Keep replies brief and natural." +
                (savedFacts
                  ? "\nThings the user asked you to remember:\n" + savedFacts
                  : "")
            },
            ...pastMessages,
            {
              role: "user",
              content: message
            }
          ]
        }
      );

      return Response.json(
        { reply: result.response || "No response, Sir." },
        { headers: cors }
      );

    } catch (error) {
      return Response.json(
        { reply: "JARVIS error: " + error.message },
        { status: 500, headers: cors }
      );
    }
  }
};
