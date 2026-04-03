import { useEffect, useMemo, useRef, useState } from "react";

const SUPPORT_EMAIL = "librario.dev@gmail.com";

function normalize(text) {
  return String(text || "").toLowerCase().replace(/\s+/g, " ").trim();
}

function containsAny(haystack, needles) {
  return needles.some((n) => haystack.includes(n));
}

function answerFor(input) {
  const q = normalize(input);
  if (!q) return null;

  if (containsAny(q, ["hi", "hello", "hey", "good morning", "good evening"])) {
    return "Hello. Ask me about login, OTP verification, membership, borrow requests, fines, reservations, or reports.";
  }

  if (containsAny(q, ["otp", "verify", "verification", "email verify"])) {
    return "Members must verify email with OTP after registration. Check your inbox and submit the OTP on the Register flow before logging in.";
  }

  if (containsAny(q, ["login", "sign in", "password"])) {
    return "Use Login for existing accounts. If you forgot your password, use Password Reset to receive a reset token by email.";
  }

  if (containsAny(q, ["membership", "plan", "buy plan", "purchase"])) {
    return "Members can browse books freely. Buy a membership plan only when borrowing starts, then wait for admin approval to activate access.";
  }

  if (containsAny(q, ["borrow", "request book", "issue"])) {
    return "Members request a book from the catalog. Admin or librarian approves the request, then the book is issued and you will be notified.";
  }

  if (containsAny(q, ["return", "renew", "damage", "damaged"])) {
    return "Returns can include an optional damage report. If damaged is reported, a demo payment is required before completing the return.";
  }

  if (containsAny(q, ["fine", "overdue", "penalty"])) {
    return "Overdue fines are calculated per day (configured as Rs. 20/day). You can clear overdues using the demo payment flow and track receipts in Payments.";
  }

  if (containsAny(q, ["reservation", "hold"])) {
    return "Reservations can be placed when a book is unavailable. Staff approves, then you get notified when it becomes ready for pickup within the pickup window.";
  }

  if (containsAny(q, ["report", "analytics"])) {
    return "Staff can view reports including summary, top borrowed books, and monthly trends with export.";
  }

  if (containsAny(q, ["contact", "support", "email"])) {
    return `You can contact support at ${SUPPORT_EMAIL}.`;
  }

  return null;
}

export default function ChatBotWidget() {
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState("");
  const [messages, setMessages] = useState(() => ([
    { role: "bot", text: "Hi. I can answer basic questions about Librario. What do you want to know?" }
  ]));
  const listRef = useRef(null);
  const inputRef = useRef(null);

  const quick = useMemo(() => ([
    "How OTP works?",
    "How to buy membership?",
    "How borrow approval works?",
    "How fines are calculated?"
  ]), []);

  useEffect(() => {
    if (!open) return;
    const id = setTimeout(() => inputRef.current?.focus(), 40);
    return () => clearTimeout(id);
  }, [open]);

  useEffect(() => {
    listRef.current?.scrollTo({ top: listRef.current.scrollHeight, behavior: "smooth" });
  }, [messages, open]);

  function push(role, text) {
    setMessages((current) => [...current, { role, text }]);
  }

  function handleAsk(text) {
    const question = String(text ?? input).trim();
    if (!question) return;
    push("user", question);
    setInput("");

    const answer = answerFor(question);
    if (answer) {
      push("bot", answer);
    } else {
      push("bot", `I am not sure about that. Please contact ${SUPPORT_EMAIL}.`);
    }
  }

  return (
    <div className="chatbot">
      {open && (
        <section className="chatbot-panel reveal-up">
          <header className="chatbot-header">
            <div>
              <strong>Library Assistant</strong>
              <span>Basic help</span>
            </div>
            <button className="secondary-button" type="button" onClick={() => setOpen(false)}>Close</button>
          </header>

          <div className="chatbot-quick">
            {quick.map((q) => (
              <button key={q} type="button" className="payment-chip" onClick={() => handleAsk(q)}>{q}</button>
            ))}
          </div>

          <div className="chatbot-list" ref={listRef}>
            {messages.map((m, idx) => (
              <div key={idx} className={`chatbot-msg ${m.role === "user" ? "chatbot-msg-user" : "chatbot-msg-bot"}`}>
                <div className="chatbot-bubble">{m.text}</div>
              </div>
            ))}
          </div>

          <form
            className="chatbot-input"
            onSubmit={(e) => {
              e.preventDefault();
              handleAsk();
            }}
          >
            <input
              ref={inputRef}
              value={input}
              placeholder="Ask a question..."
              onChange={(e) => setInput(e.target.value)}
            />
            <button type="submit">Send</button>
          </form>
        </section>
      )}

      <button
        type="button"
        className="chatbot-fab"
        onClick={() => setOpen((v) => !v)}
        aria-label="Open chatbot"
      >
        Help
      </button>
    </div>
  );
}

