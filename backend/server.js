import express from "express";
import cors from "cors";

const app = express();
app.use(cors());
app.use(express.json({ limit: "2mb" }));

const PORT = process.env.PORT || 3000;
const API_KEY = process.env.AI_API_KEY;
const AI_URL = process.env.AI_API_URL;
const AI_MODEL = process.env.AI_MODEL || "gpt-4.1-mini";

app.get("/health", (_req, res) => res.json({ ok: true, service: "DOC AI API" }));

app.post("/v1/analyze", async (req, res) => {
  try {
    const { text, task = "summary" } = req.body ?? {};
    if (!text || typeof text !== "string" || text.length > 60000) {
      return res.status(400).json({ error: "Передайте текст документа (до 60000 символов)." });
    }
    if (!API_KEY || !AI_URL) {
      return res.status(503).json({ error: "ИИ-сервис ещё не настроен на сервере." });
    }

    const prompts = {
      summary: "Сделай краткое и понятное резюме документа на русском языке.",
      key_points: "Выдели важные пункты, обязательства и возможные риски документа на русском языке.",
      dates_amounts: "Найди в документе даты, сроки, суммы денег, реквизиты платежей. Ничего не выдумывай.",
      explain: "Объясни содержание документа простым русским языком, сохраняя юридический смысл."
    };
    const instruction = prompts[task] || prompts.summary;

    const upstream = await fetch(AI_URL, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: AI_MODEL,
        messages: [
          { role: "system", content: "Ты аккуратный помощник по анализу документов. Не выдумывай факты. Указывай, если информации в документе нет. Не выдавай себя за юриста." },
          { role: "user", content: instruction + "\n\nТЕКСТ ДОКУМЕНТА:\n" + text }
        ],
        temperature: 0.2
      })
    });

    const data = await upstream.json();
    if (!upstream.ok) return res.status(502).json({ error: "Поставщик ИИ вернул ошибку.", details: data });
    res.json({ result: data.choices?.[0]?.message?.content ?? "Пустой ответ модели." });
  } catch (error) {
    res.status(500).json({ error: "Внутренняя ошибка сервера." });
  }
});

app.listen(PORT, () => console.log(`DOC AI API listening on ${PORT}`));
