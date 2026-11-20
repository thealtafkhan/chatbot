import React from 'react';
import { Briefcase, Smile, Zap } from 'lucide-react';

const TONES = [
  {
    id: 'PROFESSIONAL',
    label: 'Professional',
    icon: Briefcase,
    description: 'Formal, structured, and polished',
    badgeColor: 'text-blue-400 bg-blue-950/60 border-blue-800/80',
    activeClass: 'bg-blue-600 text-white shadow-md shadow-blue-500/20',
  },
  {
    id: 'CASUAL',
    label: 'Casual',
    icon: Smile,
    description: 'Friendly, warm, and natural',
    badgeColor: 'text-amber-400 bg-amber-950/60 border-amber-800/80',
    activeClass: 'bg-amber-600 text-white shadow-md shadow-amber-500/20',
  },
  {
    id: 'CONCISE',
    label: 'Concise',
    icon: Zap,
    description: 'Direct, brief, and to the point',
    badgeColor: 'text-emerald-400 bg-emerald-950/60 border-emerald-800/80',
    activeClass: 'bg-emerald-600 text-white shadow-md shadow-emerald-500/20',
  },
];

export default function ToneSelector({ selectedTone, onSelectTone, disabled }) {
  return (
    <div className="flex items-center gap-1.5 p-1 bg-slate-900/90 backdrop-blur-md rounded-xl border border-slate-800/90 shadow-inner">
      <span className="text-[11px] font-semibold text-slate-400 uppercase tracking-wider px-2 hidden sm:inline">
        Tone:
      </span>
      {TONES.map((tone) => {
        const Icon = tone.icon;
        const isActive = selectedTone === tone.id;
        return (
          <button
            key={tone.id}
            type="button"
            disabled={disabled}
            onClick={() => onSelectTone(tone.id)}
            title={tone.description}
            className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium transition-all duration-200 cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed ${
              isActive
                ? tone.activeClass
                : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/60'
            }`}
          >
            <Icon size={14} className={isActive ? 'animate-pulse' : ''} />
            <span>{tone.label}</span>
          </button>
        );
      })}
    </div>
  );
}

export { TONES };
