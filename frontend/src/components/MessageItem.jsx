import React, { useState } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { Bot, User, Copy, Check, RefreshCw, Sparkles } from 'lucide-react';
import CodeBlock from './CodeBlock';
import { TONES } from './ToneSelector';

export default function MessageItem({
  message,
  isLatestAssistant,
  isStreaming,
  onRegenerate,
  disableRegenerate,
}) {
  const [copied, setCopied] = useState(false);
  const isAssistant = message.role === 'assistant';

  const toneMeta = TONES.find((t) => t.id === message.tone) || TONES[0];

  const handleCopyMessage = async () => {
    try {
      await navigator.clipboard.writeText(message.content);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch (err) {
      console.error('Failed to copy message content', err);
    }
  };

  const formattedTime = message.timestamp
    ? new Date(message.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
    : '';

  return (
    <div
      className={`group flex gap-4 w-full px-4 py-4 transition-colors ${
        isAssistant
          ? 'bg-slate-900/40 border-y border-slate-800/40'
          : 'bg-transparent'
      }`}
    >
      {/* Avatar */}
      <div className="flex-shrink-0 pt-0.5">
        {isAssistant ? (
          <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-indigo-600 via-sky-600 to-cyan-400 flex items-center justify-center text-white shadow-md shadow-indigo-500/20">
            <Bot size={18} />
          </div>
        ) : (
          <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-purple-600 to-pink-500 flex items-center justify-center text-white shadow-md shadow-purple-500/20">
            <User size={18} />
          </div>
        )}
      </div>

      {/* Message Content Container */}
      <div className="flex-1 min-w-0">
        <div className="flex items-center gap-2 mb-1.5">
          <span className="text-xs font-semibold text-slate-300">
            {isAssistant ? 'AI Assistant' : 'You'}
          </span>
          {formattedTime && (
            <span className="text-[11px] text-slate-500">{formattedTime}</span>
          )}
          {isAssistant && message.tone && (
            <span
              className={`text-[10px] font-semibold px-2 py-0.5 rounded-full border ${toneMeta.badgeColor}`}
            >
              {toneMeta.label}
            </span>
          )}
        </div>

        {/* Bubble / Content */}
        <div className="text-slate-200 text-[14.5px] leading-relaxed break-words font-normal">
          {isAssistant ? (
            <div className="prose prose-invert max-w-none prose-p:my-2 prose-pre:my-2 prose-headings:text-slate-100 prose-a:text-sky-400 prose-ul:my-2 prose-ol:my-2 prose-li:my-0.5">
              <ReactMarkdown
                remarkPlugins={[remarkGfm]}
                components={{
                  code({ node, inline, className, children, ...props }) {
                    const match = /language-(\w+)/.exec(className || '');
                    const codeString = String(children).replace(/\n$/, '');

                    if (!inline && (match || codeString.includes('\n'))) {
                      return (
                        <CodeBlock
                          language={match ? match[1] : ''}
                          value={codeString}
                        />
                      );
                    }

                    return (
                      <code
                        className="px-1.5 py-0.5 rounded-md bg-slate-800 text-sky-300 font-mono text-[13px] border border-slate-700/50"
                        {...props}
                      >
                        {children}
                      </code>
                    );
                  },
                }}
              >
                {message.content}
              </ReactMarkdown>
              {isStreaming && isLatestAssistant && (
                <span className="streaming-dot inline-block" />
              )}
            </div>
          ) : (
            <div className="whitespace-pre-wrap text-slate-100 bg-slate-800/80 p-3.5 rounded-2xl rounded-tl-sm border border-slate-700/60 inline-block max-w-2xl shadow-sm">
              {message.content}
            </div>
          )}
        </div>

        {/* AI Action Buttons: Copy & Regenerate */}
        {isAssistant && !isStreaming && (
          <div className="flex items-center gap-2 mt-3 pt-1 border-t border-slate-800/60 text-xs">
            {/* Copy Response Button */}
            <button
              onClick={handleCopyMessage}
              type="button"
              className="flex items-center gap-1.5 px-2.5 py-1 rounded-md text-slate-400 hover:text-slate-200 hover:bg-slate-800/80 transition-colors cursor-pointer"
              title="Copy complete response to clipboard"
            >
              {copied ? (
                <>
                  <Check size={13} className="text-emerald-400" />
                  <span className="text-emerald-400 font-medium">Copied successfully</span>
                </>
              ) : (
                <>
                  <Copy size={13} />
                  <span>Copy</span>
                </>
              )}
            </button>

            {/* Regenerate Response Button */}
            {isLatestAssistant && onRegenerate && (
              <button
                onClick={onRegenerate}
                type="button"
                disabled={disableRegenerate}
                className="flex items-center gap-1.5 px-2.5 py-1 rounded-md text-slate-400 hover:text-slate-200 hover:bg-slate-800/80 transition-colors cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed"
                title="Regenerate this response with previous prompt"
              >
                <RefreshCw size={13} className={disableRegenerate ? 'animate-spin' : ''} />
                <span>Regenerate</span>
              </button>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
