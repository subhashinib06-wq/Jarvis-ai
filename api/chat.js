export default async function handler(req, res) {
  if (req.method !== "POST") {
    return res.status(405).json({
      reply: "POST only, Sir."
    });
  }

  const { message } = req.body || {};

  if (!message) {
    return res.status(400).json({
      reply: "Message missing, Sir."
    });
  }

  try {
    const response = await fetch(
      "https://jarvis-ai-brain.subhashini-b06.workers.dev",
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({ message })
      }
    );

    const data = await response.json();

    return res.status(response.status).json(data);

  } catch (error) {
    return res.status(500).json({
      reply: "JARVIS connection failed, Sir."
    });
  }
}
