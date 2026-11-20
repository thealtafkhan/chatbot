import React, { useRef, useEffect } from 'react';
import { ArrowUp, Loader2, AlertCircle } from 'lucide-react';
import ToneSelector from './ToneSelector';

export default function InputArea({
  input,
  setInput,
  onSend,
  disabled,
  selectedTone,
  onSelectTone,
  errorMessage,
  onDismissError,
  onOpenSettings,
}) {
  const textareaRef = useRef(null);

  // Auto-resize textarea height
  useEffect(() => {
    if (textareaRef.current) {
      textareaRef.current.style.height = 'auto';
      textareaRef.current.style.height = `${Math.min(textareaRef.current.scrollHeight, 180)}px`;
    }
  }, [input]);

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      if (!disabled && input.trim()) {
        onSend();
      }
    }
  };

  const isApiKeyError = errorMessage && errorMessage.toLowerCase().includes('api key');

  return (
    <div className="w-full max-w-4xl mx-auto px-4 pb-4 pt-2">
      {/* Error banner if present */}
      {errorMessage && (
        <div className="mb-3 px-4 py-2.5 rounded-xl bg-rose-950/90 border border-rose-800 text-rose-200 text-xs flex flex-wrap items-center justify-between gap-2 shadow-lg animate-in fade-in slide-in-from-bottom-2">
          <div className="flex items-center gap-2 flex-1 min-w-0">
            <AlertCircle size={15} className="text-rose-400 flex-shrink-0" />
            <span className="font-medium break-words">{errorMessage}</span>
          </div>
          <div className="flex items-center gap-2 flex-shrink-0">
            {isApiKeyError && onOpenSettings && (
              <button
                type="button"
                onClick={onOpenSettings}
                className="px-2.5 py-1 rounded-lg bg-rose-800/80 hover:bg-rose-700 text-white font-semibold text-xs cursor-pointer shadow-sm transition-colors"
              >
                Configure Key
              </button>
            )}
            {onDismissError && (
              <button
                type="button"
                onClick={onDismissError}
                className="text-rose-400 hover:text-rose-200 text-xs font-semibold cursor-pointer underline ml-1"
              >
                Dismiss
              </button>
            )}
          </div>
        </div>
      )}

      {/* Main Container */}
      <div className="relative rounded-2xl bg-slate-900/90 border border-slate-700/80 shadow-2xl backdrop-blur-xl focus-within:border-sky-500/70 transition-all">
        {/* Text Area */}
        <textarea
          ref={textareaRef}
          value={input}
          onChange={(e) => setInput(e.target.value)}
          onKeyDown={handleKeyDown}
          disabled={disabled}
          rows={1}
          placeholder="Ask AI Assistant anything... (Press Enter to send, Shift+Enter for new line)"
          className="w-full bg-transparent text-slate-100 placeholder-slate-500 text-sm px-4 pt-3.5 pb-2 resize-none outline-none max-h-44 leading-relaxed font-sans disabled:opacity-50"
        />

        {/* Bottom controls: Tone Selector & Send Button */}
        <div className="flex items-center justify-between px-3 pb-2.5 pt-1 border-t border-slate-800/60">
          <ToneSelector
            selectedTone={selectedTone}
            onSelectTone={onSelectTone}
            disabled={disabled}
          />

          <button
            type="button"
            onClick={onSend}
            disabled={disabled || !input.trim()}
            title={disabled ? 'Generating response...' : 'Send message'}
            className={`w-9 h-9 rounded-xl flex items-center justify-center transition-all duration-200 cursor-pointer shadow-md ${
              disabled || !input.trim()
                ? 'bg-slate-800 text-slate-500 cursor-not-allowed opacity-50'
                : 'bg-gradient-to-tr from-sky-500 to-indigo-600 text-white hover:brightness-110 active:scale-95 shadow-sky-500/25'
            }`}
          >
            {disabled ? (
              <Loader2 size={17} className="animate-spin text-slate-400" />
            ) : (
              <ArrowUp size={18} strokeWidth={2.5} />
            )}
          </button>
        </div>
      </div>

      <div className="text-center mt-2">
        <span className="text-[11px] text-slate-500 font-medium">
          Quantiphi AI Assistant • Powered by OpenAI &amp; Spring Boot PostgreSQL
        </span>
      </div>
    </div>
  );
}
