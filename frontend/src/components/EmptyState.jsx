import React from 'react';
import { Sparkles, Code2, Compass, MessageSquareQuote } from 'lucide-react';

const SUGGESTIONS = [
  {
    title: 'Explain Quantum Computing',
    desc: 'Break down complex concepts into simple analogies.',
    prompt: 'Explain the core principles of quantum computing in simple terms for a beginner.',
    icon: Compass,
    color: 'from-blue-500/20 to-cyan-500/10 text-cyan-400 border-cyan-800/40',
  },
  {
    title: 'Write a Spring Boot Controller',
    desc: 'Clean REST API with SSE streaming and validation.',
    prompt: 'Write a clean Spring Boot REST controller demonstrating Server-Sent Events (SSE) streaming with proper error handling.',
    icon: Code2,
    color: 'from-purple-500/20 to-indigo-500/10 text-indigo-400 border-indigo-800/40',
  },
  {
    title: 'Draft a Professional Email',
    desc: 'Communicate project updates and milestones clearly.',
    prompt: 'Draft a polished email to a client providing a project status update on backend migration and upcoming deliverables.',
    icon: MessageSquareQuote,
    color: 'from-amber-500/20 to-orange-500/10 text-amber-400 border-amber-800/40',
  },
  {
    title: 'Architectural Analysis',
    desc: 'Compare PostgreSQL vs MongoDB for modern chat apps.',
    prompt: 'Provide a structured comparison between PostgreSQL and MongoDB for building scalable real-time chat architectures.',
    icon: Sparkles,
    color: 'from-emerald-500/20 to-teal-500/10 text-emerald-400 border-emerald-800/40',
  },
];

export default function EmptyState({ onSelectPrompt }) {
  return (
    <div className="flex-1 flex flex-col items-center justify-center p-6 text-center max-w-2xl mx-auto">
      <div className="w-14 h-14 rounded-2xl bg-gradient-to-tr from-indigo-600 via-sky-600 to-cyan-400 flex items-center justify-center text-white mb-5 shadow-xl shadow-sky-500/20 animate-in fade-in zoom-in duration-300">
        <Sparkles size={28} />
      </div>

      <h2 className="text-2xl font-bold text-slate-100 tracking-tight sm:text-3xl mb-2">
        How can I assist you today?
      </h2>
      <p className="text-sm text-slate-400 max-w-md mb-8">
        Ask any question, analyze architecture, generate code, or explore creative ideas with real-time streaming AI.
      </p>

      {/* Suggested Prompts Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 w-full text-left">
        {SUGGESTIONS.map((item, idx) => {
          const Icon = item.icon;
          return (
            <button
              key={idx}
              type="button"
              onClick={() => onSelectPrompt(item.prompt)}
              className="group p-4 rounded-xl bg-slate-900/60 hover:bg-slate-800/80 border border-slate-800 hover:border-slate-700 transition-all duration-200 cursor-pointer shadow-sm hover:shadow-md text-left flex flex-col justify-between"
            >
              <div className="flex items-center gap-2.5 mb-2">
                <div
                  className={`w-7 h-7 rounded-lg bg-gradient-to-br ${item.color} border flex items-center justify-center`}
                >
                  <Icon size={14} />
                </div>
                <h4 className="text-xs font-semibold text-slate-200 group-hover:text-white transition-colors">
                  {item.title}
                </h4>
              </div>
              <p className="text-[11.5px] text-slate-400 line-clamp-2">
                {item.desc}
              </p>
            </button>
          );
        })}
      </div>
    </div>
  );
}
