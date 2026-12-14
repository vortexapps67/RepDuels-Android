"use client";

import { useEffect, useRef, useState } from "react";
import { Bot, Loader2, Send, Sparkles, X } from "lucide-react";
import { useAuth } from "@/components/AuthProvider";

interface Message {
  id: string;
  role: "user" | "assistant";
  content: string;
}

const QUICK_PROMPTS = [
  "How do I get 100% pushup form score?",
  "Build me a 7-day pushup plan",
  "Best camera angle for pose detection?",
  "How does 1v1 ELO ranking work?",
];

export function AiChatbot() {
  const { profile } = useAuth();
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState("");
  const [sending, setSending] = useState(false);
  const [messages, setMessages] = useState<Message[]>([
    {
      id: "welcome",
      role: "assistant",
      content:
        "I'm your REPDUELS AI Coach. Ask me about pushup form, camera setup, training splits, or ELO strategy.",
    },
  ]);

  const scrollRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (open && scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight;
    }
  }, [messages, open]);

  const sendMessage = async (text: string) => {
    const trimmed = text.trim();
    if (!trimmed || sending) return;

    const userMsg: Message = {
      id: `u-${Date.now()}`,
      role: "user",
      content: trimmed,
    };

    const nextHistory = [...messages, userMsg];
    setMessages(nextHistory);
    setInput("");
    setSending(true);

    try {
      const res = await fetch("/api/chat", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          message: trimmed,
          history: nextHistory.slice(-6).map((m) => ({
            role: m.role,
            content: m.content,
          })),
          userContext: profile
            ? {
                displayName: profile.displayName,
                elo: profile.elo,
                totalReps: profile.totalReps,
                wins: profile.wins,
                losses: profile.losses,
              }
            : undefined,
        }),
      });

      const data = await res.json();
      if (!res.ok) {
        throw new Error(data?.error || "Coach unavailable.");
      }

      setMessages((prev) => [
        ...prev,
        {
          id: `a-${Date.now()}`,
          role: "assistant",
          content: data.reply,
        },
      ]);
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          id: `e-${Date.now()}`,
          role: "assistant",
          content:
            err instanceof Error
              ? `Coach offline: ${err.message}`
              : "Could not reach AI Coach right now.",
        },
      ]);
    } finally {
      setSending(false);
    }
  };

  return (
    <>
      {/* Floating Toggle Button */}
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-label={open ? "Close AI Coach" : "Open AI Coach"}
        className="fixed bottom-20 right-6 z-50 flex h-11 items-center gap-2 rounded-full border border-[var(--stone-border)] bg-[var(--on-alabaster)] px-4 text-sm font-medium text-[var(--alabaster)] shadow-[0_8px_24px_rgba(20,20,19,0.16)] transition-transform hover:scale-[1.02] active:scale-[0.98] md:bottom-6 dark:border-[var(--espresso-border)] dark:bg-[var(--on-espresso)] dark:text-[var(--espresso)]"
      >
        {open ? (
          <X className="h-4 w-4" strokeWidth={1.75} />
        ) : (
          <Bot className="h-4 w-4" strokeWidth={1.75} />
        )}
        <span className="hidden sm:inline">{open ? "Close" : "AI Coach"}</span>
      </button>

      {/* Chat Drawer */}
      {open && (
        <aside
          aria-label="REPDUELS AI Coach"
          className="fixed bottom-36 right-5 z-50 flex h-[470px] w-[min(92vw,370px)] flex-col overflow-hidden rounded-2xl border border-[var(--stone-border)] bg-[var(--travertine)] shadow-[0_20px_50px_rgba(17,17,16,0.22)] md:bottom-22 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
        >
          {/* Header */}
          <div className="flex items-center justify-between border-b border-[var(--stone-border)] bg-[var(--alabaster)] px-4 py-3 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]">
            <div className="flex items-center gap-2">
              <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-[var(--primary)] text-[var(--on-primary)]">
                <Sparkles className="h-3.5 w-3.5" />
              </span>
              <div>
                <p className="font-display text-sm font-semibold">
                  RepDuels AI Coach
                </p>
                <p className="text-[11px] text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/65">
                  Nemotron 3.5 • Ready
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setOpen(false)}
              className="rounded-lg p-1 text-[var(--stone-muted)] hover:bg-[var(--stone-surface)] dark:text-[var(--on-espresso)]/70 dark:hover:bg-[var(--espresso-elevated)]"
              aria-label="Close chat"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          {/* Messages */}
          <div
            ref={scrollRef}
            className="flex-1 space-y-3 overflow-y-auto px-4 py-3 text-xs"
          >
            {messages.map((m) => (
              <div
                key={m.id}
                className={`flex ${
                  m.role === "user" ? "justify-end" : "justify-start"
                }`}
              >
                <div
                  className={`max-w-[85%] rounded-2xl px-3.5 py-2.5 leading-relaxed ${
                    m.role === "user"
                      ? "bg-[var(--primary)] text-[var(--on-primary)]"
                      : "border border-[var(--stone-border)] bg-[var(--alabaster)] text-[var(--on-alabaster)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)] dark:text-[var(--on-espresso)]"
                  }`}
                >
                  {m.content}
                </div>
              </div>
            ))}

            {sending && (
              <div className="flex items-center gap-2 text-xs text-[var(--stone-muted)] dark:text-[var(--on-espresso)]/60">
                <Loader2 className="h-3.5 w-3.5 animate-spin text-[var(--primary)]" />
                <span>Coach is thinking...</span>
              </div>
            )}
          </div>

          {/* Quick Prompts */}
          {messages.length <= 2 && (
            <div className="flex flex-wrap gap-1.5 border-t border-[var(--stone-border)]/60 px-3 py-2 dark:border-[var(--espresso-border)]/60">
              {QUICK_PROMPTS.map((q) => (
                <button
                  key={q}
                  type="button"
                  onClick={() => sendMessage(q)}
                  className="rounded-full border border-[var(--stone-border)] bg-[var(--alabaster)] px-2.5 py-1 text-[10px] font-semibold hover:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
                >
                  {q}
                </button>
              ))}
            </div>
          )}

          {/* Input */}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendMessage(input);
            }}
            className="flex items-center gap-2 border-t border-[var(--stone-border)] bg-[var(--alabaster)] p-2.5 dark:border-[var(--espresso-border)] dark:bg-[var(--espresso)]"
          >
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about form, reps, or duels..."
              className="flex-1 rounded-xl border border-[var(--stone-border)] bg-[var(--travertine)] px-3 py-2 text-xs outline-none focus:border-[var(--primary)] dark:border-[var(--espresso-border)] dark:bg-[var(--espresso-surface)]"
            />
            <button
              type="submit"
              disabled={!input.trim() || sending}
              aria-label="Send message"
              className="flex h-8 w-8 items-center justify-center rounded-xl bg-[var(--primary)] text-[var(--on-primary)] disabled:opacity-50"
            >
              <Send className="h-3.5 w-3.5" />
            </button>
          </form>
        </aside>
      )}
    </>
  );
}
