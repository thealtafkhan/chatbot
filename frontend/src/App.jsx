import React, { useState, useEffect, useRef } from 'react';
import Sidebar from './components/Sidebar';
import MessageItem from './components/MessageItem';
import InputArea from './components/InputArea';
import EmptyState from './components/EmptyState';
import SettingsModal from './components/SettingsModal';
import {
  getConversations,
  getConversation,
  createConversation,
  deleteConversation,
  streamMessage,
  streamRegenerate,
} from './services/api';

export default function App() {
  const [conversations, setConversations] = useState([]);
  const [activeConversation, setActiveConversation] = useState(null);
  const [input, setInput] = useState('');
  const [selectedTone, setSelectedTone] = useState('PROFESSIONAL');
  const [isGenerating, setIsGenerating] = useState(false);
  const [sidebarOpen, setSidebarOpen] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const messagesEndRef = useRef(null);

  // Auto-scroll to bottom of conversation
  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [activeConversation?.messages, isGenerating]);

  // Load conversations on mount
  useEffect(() => {
    loadConversations();
  }, []);

  const loadConversations = async () => {
    try {
      const data = await getConversations();
      setConversations(data);
      if (data.length > 0 && !activeConversation) {
        // Load the most recently updated conversation
        selectConversation(data[0].id);
      } else if (data.length === 0) {
        // Create initial conversation
        handleNewChat();
      }
    } catch (err) {
      console.error('Error loading conversations', err);
      setErrorMessage(
        'Could not connect to backend server. Ensure Spring Boot is running on port 8080.'
      );
    }
  };

  const selectConversation = async (id) => {
    if (isGenerating) return; // Prevent switching while generating
    try {
      setErrorMessage('');
      const conv = await getConversation(id);
      setActiveConversation(conv);
    } catch (err) {
      console.error('Error selecting conversation', err);
      setErrorMessage(err.message || 'Failed to load conversation');
    }
  };

  const handleNewChat = async () => {
    if (isGenerating) return;
    try {
      setErrorMessage('');
      const newConv = await createConversation();
      setConversations((prev) => [newConv, ...prev]);
      setActiveConversation(newConv);
    } catch (err) {
      console.error('Error creating new conversation', err);
      setErrorMessage(err.message || 'Failed to start new chat');
    }
  };

  const handleDeleteConversation = async (id) => {
    if (isGenerating) return;
    try {
      await deleteConversation(id);
      const remaining = conversations.filter((c) => c.id !== id);
      setConversations(remaining);

      if (activeConversation?.id === id) {
        if (remaining.length > 0) {
          selectConversation(remaining[0].id);
        } else {
          handleNewChat();
        }
      }
    } catch (err) {
      console.error('Error deleting conversation', err);
      setErrorMessage(err.message || 'Failed to delete conversation');
    }
  };

  const handleSendMessage = async (promptToSend) => {
    const prompt = (promptToSend || input).trim();
    if (!prompt || isGenerating) return;

    let targetConv = activeConversation;
    if (!targetConv) {
      try {
        targetConv = await createConversation();
        setConversations((prev) => [targetConv, ...prev]);
        setActiveConversation(targetConv);
      } catch (err) {
        setErrorMessage(err.message || 'Failed to initialize conversation');
        return;
      }
    }

    setErrorMessage('');
    setInput('');
    setIsGenerating(true);

    const convId = targetConv.id;
    const isFirstPrompt = !targetConv.messages || targetConv.messages.length === 0 || targetConv.title === 'New Chat';
    const computedTitle = isFirstPrompt
      ? (prompt.length > 35 ? prompt.substring(0, 32) + '...' : prompt)
      : targetConv.title;

    // Immediately update title in sidebar & active conversation optimistically
    if (isFirstPrompt) {
      setConversations((prev) =>
        prev.map((c) => (c.id === convId ? { ...c, title: computedTitle, updatedAt: new Date().toISOString() } : c))
      );
      setActiveConversation((prev) => (prev ? { ...prev, title: computedTitle } : prev));
    }

    const userMsg = {
      id: 'temp-user-' + Date.now(),
      role: 'user',
      content: prompt,
      timestamp: new Date().toISOString(),
    };

    const assistantPlaceholder = {
      id: 'temp-assistant-' + Date.now(),
      role: 'assistant',
      content: '',
      timestamp: new Date().toISOString(),
      tone: selectedTone,
    };

    // Optimistically update conversation
    setActiveConversation((prev) => ({
      ...prev,
      messages: [...(prev?.messages || []), userMsg, assistantPlaceholder],
    }));

    let accumulatedText = '';

    await streamMessage(
      convId,
      prompt,
      selectedTone,
      (chunk) => {
        accumulatedText += chunk;
        setActiveConversation((prev) => {
          if (!prev) return prev;
          const updated = [...prev.messages];
          const lastIndex = updated.length - 1;
          if (lastIndex >= 0 && updated[lastIndex].role === 'assistant') {
            updated[lastIndex] = {
              ...updated[lastIndex],
              content: accumulatedText,
            };
          }
          return { ...prev, messages: updated };
        });
      },
      (completeData) => {
        setIsGenerating(false);
        // Replace temporary assistant message with completed entity
        setActiveConversation((prev) => {
          if (!prev) return prev;
          const updated = [...prev.messages];
          const lastIndex = updated.length - 1;
          if (lastIndex >= 0 && updated[lastIndex].role === 'assistant') {
            updated[lastIndex] = completeData;
          }
          return { ...prev, messages: updated };
        });

        // Refresh conversation history to sync titles & timestamps
        getConversations()
          .then((list) => setConversations(list))
          .catch((e) => console.error(e));
      },
      (error) => {
        setIsGenerating(false);
        console.error('Streaming error', error);
        setErrorMessage(error.message || 'Error occurred while streaming AI response.');

        // If no content was accumulated, remove the placeholder
        setActiveConversation((prev) => {
          if (!prev) return prev;
          const updated = [...prev.messages];
          const lastIndex = updated.length - 1;
          if (lastIndex >= 0 && updated[lastIndex].role === 'assistant' && !accumulatedText) {
            updated.pop();
          }
          return { ...prev, messages: updated };
        });

        // Even on error, sync conversation list so titles and messages are refreshed
        getConversations()
          .then((list) => setConversations(list))
          .catch((e) => console.error(e));
      }
    );
  };

  const handleRegenerate = async () => {
    if (!activeConversation || isGenerating) return;

    setErrorMessage('');
    setIsGenerating(true);

    const convId = activeConversation.id;
    let accumulatedText = '';

    // Clear the last assistant message content for progressive streaming
    setActiveConversation((prev) => {
      if (!prev) return prev;
      const updated = [...prev.messages];
      const lastIndex = updated.length - 1;
      if (lastIndex >= 0 && updated[lastIndex].role === 'assistant') {
        updated[lastIndex] = {
          ...updated[lastIndex],
          content: '',
        };
      }
      return { ...prev, messages: updated };
    });

    await streamRegenerate(
      convId,
      (chunk) => {
        accumulatedText += chunk;
        setActiveConversation((prev) => {
          if (!prev) return prev;
          const updated = [...prev.messages];
          const lastIndex = updated.length - 1;
          if (lastIndex >= 0 && updated[lastIndex].role === 'assistant') {
            updated[lastIndex] = {
              ...updated[lastIndex],
              content: accumulatedText,
            };
          }
          return { ...prev, messages: updated };
        });
      },
      (completeData) => {
        setIsGenerating(false);
        setActiveConversation((prev) => {
          if (!prev) return prev;
          const updated = [...prev.messages];
          const lastIndex = updated.length - 1;
          if (lastIndex >= 0 && updated[lastIndex].role === 'assistant') {
            updated[lastIndex] = completeData;
          }
          return { ...prev, messages: updated };
        });

        getConversations()
          .then((list) => setConversations(list))
          .catch((e) => console.error(e));
      },
      (error) => {
        setIsGenerating(false);
        console.error('Regenerate error', error);
        setErrorMessage(error.message || 'Error occurred while regenerating AI response.');
      }
    );
  };

  const messages = activeConversation?.messages || [];
  const isEmpty = messages.length === 0;

  return (
    <div className="flex h-screen w-screen bg-[#0d1117] text-slate-100 font-sans overflow-hidden">
      {/* Settings Modal */}
      <SettingsModal
        isOpen={isSettingsOpen}
        onClose={() => setIsSettingsOpen(false)}
        onKeySaved={() => {
          setErrorMessage('');
        }}
      />

      {/* Conversation Sidebar */}
      <Sidebar
        conversations={conversations}
        activeId={activeConversation?.id}
        onSelectConversation={selectConversation}
        onNewChat={handleNewChat}
        onDeleteConversation={handleDeleteConversation}
        isOpen={sidebarOpen}
        onToggleOpen={() => setSidebarOpen((prev) => !prev)}
        onOpenSettings={() => setIsSettingsOpen(true)}
      />

      {/* Main Chat Area */}
      <main className="flex-1 flex flex-col h-full min-w-0 bg-[#0d1117] relative">
        {/* Chat Messages or Welcome Screen */}
        <div className="flex-1 overflow-y-auto overflow-x-hidden flex flex-col">
          {isEmpty ? (
            <EmptyState onSelectPrompt={(prompt) => handleSendMessage(prompt)} />
          ) : (
            <div className="w-full max-w-4xl mx-auto py-6 flex-1 flex flex-col">
              {messages.map((msg, index) => {
                const isLatestAssistant =
                  index === messages.length - 1 && msg.role === 'assistant';
                return (
                  <MessageItem
                    key={msg.id || index}
                    message={msg}
                    isLatestAssistant={isLatestAssistant}
                    isStreaming={isGenerating && isLatestAssistant}
                    onRegenerate={handleRegenerate}
                    disableRegenerate={isGenerating}
                  />
                );
              })}
              <div ref={messagesEndRef} />
            </div>
          )}
        </div>

        {/* Bottom Input Area */}
        <InputArea
          input={input}
          setInput={setInput}
          onSend={() => handleSendMessage()}
          disabled={isGenerating}
          selectedTone={selectedTone}
          onSelectTone={setSelectedTone}
          errorMessage={errorMessage}
          onDismissError={() => setErrorMessage('')}
          onOpenSettings={() => setIsSettingsOpen(true)}
        />
      </main>
    </div>
  );
}
