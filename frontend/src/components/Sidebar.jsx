import React from 'react';
import {
  MessageSquare,
  Plus,
  Trash2,
  ChevronLeft,
  ChevronRight,
  Bot,
  Clock,
  Sparkles,
  Settings,
} from 'lucide-react';

export default function Sidebar({
  conversations,
  activeId,
  onSelectConversation,
  onNewChat,
  onDeleteConversation,
  isOpen,
  onToggleOpen,
  onOpenSettings,
}) {
  const formatTime = (isoString) => {
    if (!isoString) return '';
    try {
      const date = new Date(isoString);
      const now = new Date();
      const diffMs = now - date;
      const diffMins = Math.floor(diffMs / (1000 * 60));
      const diffHours = Math.floor(diffMins / 60);
      const diffDays = Math.floor(diffHours / 24);

      if (diffMins < 1) return 'Just now';
      if (diffMins < 60) return `${diffMins}m ago`;
      if (diffHours < 24) return `${diffHours}h ago`;
      if (diffDays === 1) return 'Yesterday';
      if (diffDays < 7) return `${diffDays}d ago`;
      return date.toLocaleDateString([], { month: 'short', day: 'numeric' });
    } catch {
      return '';
    }
  };

  return (
    <aside
      className={`h-full bg-[#0a0d14] border-r border-slate-800/80 flex flex-col transition-all duration-300 ease-in-out relative z-30 flex-shrink-0 ${
        isOpen ? 'w-72' : 'w-16'
      }`}
    >
      {/* Sidebar Header */}
      <div className="p-3.5 border-b border-slate-800/80 flex items-center justify-between">
        {isOpen ? (
          <div className="flex items-center gap-2.5 overflow-hidden">
            <div className="w-8 h-8 rounded-xl bg-gradient-to-tr from-indigo-600 via-sky-600 to-cyan-400 flex items-center justify-center text-white flex-shrink-0 shadow-md shadow-sky-500/20">
              <Bot size={18} />
            </div>
            <div className="truncate">
              <h1 className="text-sm font-bold text-slate-100 tracking-tight leading-none">
                AI Assistant
              </h1>
              <span className="text-[10px] font-medium text-sky-400">
                Quantiphi Assessment
              </span>
            </div>
          </div>
        ) : (
          <div className="w-8 h-8 mx-auto rounded-xl bg-gradient-to-tr from-indigo-600 via-sky-600 to-cyan-400 flex items-center justify-center text-white shadow-md shadow-sky-500/20">
            <Bot size={18} />
          </div>
        )}

        <button
          onClick={onToggleOpen}
          type="button"
          title={isOpen ? 'Collapse sidebar' : 'Expand sidebar'}
          className="p-1.5 rounded-lg text-slate-400 hover:text-slate-200 hover:bg-slate-800/80 transition-colors cursor-pointer"
        >
          {isOpen ? <ChevronLeft size={16} /> : <ChevronRight size={16} />}
        </button>
      </div>

      {/* New Chat Button */}
      <div className="p-3">
        <button
          onClick={onNewChat}
          type="button"
          title="Start fresh conversation"
          className={`w-full flex items-center justify-center gap-2 py-2.5 rounded-xl bg-gradient-to-r from-sky-600 to-indigo-600 hover:from-sky-500 hover:to-indigo-500 text-white font-medium text-xs transition-all duration-200 shadow-md shadow-sky-600/20 active:scale-95 cursor-pointer ${
            !isOpen ? 'px-0' : 'px-4'
          }`}
        >
          <Plus size={16} strokeWidth={2.5} />
          {isOpen && <span>New Chat</span>}
        </button>
      </div>

      {/* Conversations List */}
      <div className="flex-1 overflow-y-auto px-2 py-1 space-y-1">
        {isOpen && (
          <div className="px-2 py-1 text-[11px] font-semibold text-slate-500 uppercase tracking-wider">
            Recent Conversations
          </div>
        )}

        {conversations.length === 0 ? (
          isOpen && (
            <div className="px-4 py-8 text-center text-xs text-slate-500">
              No previous chats yet. Click "New Chat" to begin!
            </div>
          )
        ) : (
          conversations.map((conv) => {
            const isActive = conv.id === activeId;
            return (
              <div
                key={conv.id}
                onClick={() => onSelectConversation(conv.id)}
                title={conv.title}
                className={`group relative flex items-center gap-2.5 p-2.5 rounded-xl cursor-pointer transition-all duration-150 ${
                  isActive
                    ? 'bg-slate-800/90 text-white border border-slate-700/80 shadow-sm'
                    : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900/80'
                }`}
              >
                <MessageSquare
                  size={16}
                  className={`flex-shrink-0 ${
                    isActive ? 'text-sky-400' : 'text-slate-500'
                  }`}
                />

                {isOpen && (
                  <div className="flex-1 min-w-0 pr-6">
                    <p className="text-xs font-medium truncate leading-tight">
                      {conv.title || 'Untitled Chat'}
                    </p>
                    <div className="flex items-center gap-1 mt-1 text-[10px] text-slate-500">
                      <Clock size={10} />
                      <span>{formatTime(conv.updatedAt || conv.createdAt)}</span>
                    </div>
                  </div>
                )}

                {/* Delete Button */}
                {isOpen && (
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      onDeleteConversation(conv.id);
                    }}
                    title="Delete conversation"
                    className="absolute right-2 opacity-0 group-hover:opacity-100 p-1.5 rounded-md text-slate-500 hover:text-rose-400 hover:bg-rose-950/40 transition-all cursor-pointer"
                  >
                    <Trash2 size={13} />
                  </button>
                )}
              </div>
            );
          })
        )}
      </div>

      {/* Footer Info */}
      <div className="p-3 border-t border-slate-800/80 text-[11px] text-slate-500 flex items-center justify-between">
        {isOpen ? (
          <>
            <div className="flex items-center gap-1.5">
              <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse" />
              <span>PostgreSQL Active</span>
            </div>
            <button
              type="button"
              onClick={onOpenSettings}
              title="Open API Key Settings"
              className="flex items-center gap-1 p-1 rounded-md text-slate-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
            >
              <Settings size={13} />
              <span>Settings</span>
            </button>
          </>
        ) : (
          <button
            type="button"
            onClick={onOpenSettings}
            title="Open API Key Settings"
            className="mx-auto p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
          >
            <Settings size={16} />
          </button>
        )}
      </div>
    </aside>
  );
}
