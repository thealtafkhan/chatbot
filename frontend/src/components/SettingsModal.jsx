import React, { useState, useEffect } from 'react';
import { X, Key, Check, AlertCircle, Sparkles, ExternalLink } from 'lucide-react';

export default function SettingsModal({ isOpen, onClose, onKeySaved }) {
  const [apiKey, setApiKey] = useState('');
  const [model, setModel] = useState('gpt-4o-mini');
  const [url, setUrl] = useState('https://api.openai.com/v1/chat/completions');
  const [isConfigured, setIsConfigured] = useState(false);
  const [maskedKey, setMaskedKey] = useState('');
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState(null);

  useEffect(() => {
    if (isOpen) {
      fetchConfigStatus();
    }
  }, [isOpen]);

  const fetchConfigStatus = async () => {
    try {
      const res = await fetch('/api/config/status');
      if (res.ok) {
        const data = await res.json();
        setIsConfigured(data.configured);
        setMaskedKey(data.maskedKey || '');
        if (data.model) setModel(data.model);
        if (data.url) setUrl(data.url);
      }
    } catch (err) {
      console.error('Failed to fetch config status', err);
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!apiKey.trim()) {
      setFeedback({ type: 'error', message: 'Please enter a valid API key.' });
      return;
    }

    setLoading(true);
    setFeedback(null);

    try {
      const res = await fetch('/api/config/api-key', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          apiKey: apiKey.trim(),
          model: model.trim(),
          url: url.trim(),
        }),
      });

      const data = await res.json();
      if (!res.ok) {
        throw new Error(data.error || 'Failed to save configuration');
      }

      setFeedback({ type: 'success', message: 'API key configured and saved!' });
      setIsConfigured(true);
      setMaskedKey(data.maskedKey);
      setApiKey('');
      if (onKeySaved) onKeySaved();

      setTimeout(() => {
        onClose();
      }, 1200);
    } catch (err) {
      setFeedback({ type: 'error', message: err.message });
    } finally {
      setLoading(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="w-full max-w-md rounded-2xl bg-[#0f141c] border border-slate-700/80 shadow-2xl p-6 text-slate-100">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 mb-4 border-b border-slate-800">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-sky-500 to-indigo-600 flex items-center justify-center text-white shadow-md shadow-sky-500/20">
              <Key size={16} />
            </div>
            <div>
              <h3 className="text-sm font-bold text-slate-100 leading-none">
                OpenAI API Key Configuration
              </h3>
              <span className="text-[11px] text-slate-400">
                Environment &amp; Model Settings
              </span>
            </div>
          </div>
          <button
            onClick={onClose}
            type="button"
            className="p-1 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
          >
            <X size={18} />
          </button>
        </div>

        {/* Current status */}
        <div className="mb-4 p-3 rounded-xl bg-slate-900/80 border border-slate-800/80 flex items-center justify-between text-xs">
          <span className="text-slate-400">Current Status:</span>
          {isConfigured ? (
            <span className="flex items-center gap-1.5 text-emerald-400 font-medium">
              <Check size={14} /> Configured ({maskedKey})
            </span>
          ) : (
            <span className="flex items-center gap-1.5 text-amber-400 font-medium">
              <AlertCircle size={14} /> Not Configured
            </span>
          )}
        </div>

        {/* Form */}
        <form onSubmit={handleSave} className="space-y-3.5">
          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1">
              OpenAI API Key <span className="text-rose-400">*</span>
            </label>
            <input
              type="password"
              value={apiKey}
              onChange={(e) => setApiKey(e.target.value)}
              placeholder="sk-proj-... or sk-..."
              className="w-full px-3.5 py-2.5 rounded-xl bg-slate-900 border border-slate-700 focus:border-sky-500 focus:ring-1 focus:ring-sky-500 outline-none text-xs text-slate-100 placeholder-slate-500 font-mono"
            />
            <p className="text-[11px] text-slate-500 mt-1">
              Your key is kept securely on the backend in environment variables and never leaked.
            </p>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1">
              Model Selection
            </label>
            <select
              value={model}
              onChange={(e) => setModel(e.target.value)}
              className="w-full px-3 py-2 rounded-xl bg-slate-900 border border-slate-700 text-xs text-slate-200 outline-none cursor-pointer"
            >
              <option value="gpt-4o-mini">gpt-4o-mini (Recommended - Fast &amp; Affordable)</option>
              <option value="gpt-4o">gpt-4o (Most capable multimodal)</option>
              <option value="gpt-3.5-turbo">gpt-3.5-turbo (Legacy fast)</option>
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-300 mb-1">
              API Base URL (Optional)
            </label>
            <input
              type="text"
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              placeholder="https://api.openai.com/v1/chat/completions"
              className="w-full px-3 py-2 rounded-xl bg-slate-900 border border-slate-700 text-xs text-slate-200 outline-none font-mono text-[11.5px]"
            />
          </div>

          {feedback && (
            <div
              className={`p-2.5 rounded-xl text-xs flex items-center gap-2 ${
                feedback.type === 'success'
                  ? 'bg-emerald-950/80 text-emerald-300 border border-emerald-800'
                  : 'bg-rose-950/80 text-rose-300 border border-rose-800'
              }`}
            >
              {feedback.type === 'success' ? (
                <Check size={14} className="text-emerald-400 flex-shrink-0" />
              ) : (
                <AlertCircle size={14} className="text-rose-400 flex-shrink-0" />
              )}
              <span>{feedback.message}</span>
            </div>
          )}

          {/* Action Buttons */}
          <div className="flex items-center justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="px-3.5 py-2 rounded-xl text-xs font-medium text-slate-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={loading || !apiKey.trim()}
              className="flex items-center gap-2 px-4 py-2 rounded-xl bg-gradient-to-r from-sky-500 to-indigo-600 hover:from-sky-400 hover:to-indigo-500 text-white font-medium text-xs shadow-md shadow-sky-500/20 active:scale-95 disabled:opacity-50 disabled:cursor-not-allowed cursor-pointer transition-all"
            >
              {loading ? 'Saving...' : 'Save & Connect'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
