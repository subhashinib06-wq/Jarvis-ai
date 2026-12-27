export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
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

    try {
      const { message } = await request.json();

      if (!message) {
        return Response.json(
          { reply: "Message missing, Sir." },
          { status: 400, headers: cors }
        );
      }

      const result = await env.AI.run(
        "@cf/meta/llama-4-scout-17b-16e-instruct",
        {
          messages: [
            {
              role: "system",
              content: "You are JARVIS. Address the user as Sir. Reply briefly in Telugu or English, matching the user's language."
            },
            { role: "user", content: message }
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
