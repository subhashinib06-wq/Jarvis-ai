export default async function handler(req, res) {
  if (req.method !== "POST") {
    return res.status(405).json({ reply: "POST only, Sir." });
  }

  const { message } = req.body || {};

  if (!message) {
    return res.status(400).json({ reply: "Message missing, Sir." });
  }

  return res.status(200).json({
    reply: "JARVIS received your message, Sir: " + message
  });
}
