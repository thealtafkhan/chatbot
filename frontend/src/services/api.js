/**
 * API Service for AI Chat Assistant
 * Communicates with Spring Boot backend endpoints and SSE streams.
 */

const API_BASE = '/api';

export async function getConversations() {
  const res = await fetch(`${API_BASE}/conversations`);
  if (!res.ok) {
    throw new Error(`Failed to load conversations: ${res.statusText}`);
  }
  return res.json();
}

export async function getConversation(id) {
  const res = await fetch(`${API_BASE}/conversations/${id}`);
  if (!res.ok) {
    throw new Error(`Failed to load conversation: ${res.statusText}`);
  }
  return res.json();
}

export async function createConversation() {
  const res = await fetch(`${API_BASE}/conversations`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
  });
  if (!res.ok) {
    throw new Error(`Failed to create conversation: ${res.statusText}`);
  }
  return res.json();
}

export async function deleteConversation(id) {
  const res = await fetch(`${API_BASE}/conversations/${id}`, {
    method: 'DELETE',
  });
  if (!res.ok && res.status !== 204) {
    throw new Error(`Failed to delete conversation: ${res.statusText}`);
  }
  return true;
}

/**
 * Parses Server-Sent Events (SSE) from a fetch response stream.
 */
async function consumeSseStream(response, onChunk, onComplete, onError) {
  if (!response.ok) {
    let errorMsg = `HTTP ${response.status}: ${response.statusText}`;
    try {
      const errJson = await response.json();
      if (errJson.message) errorMsg = errJson.message;
      else if (errJson.error) errorMsg = errJson.error;
    } catch {
      // response might not be JSON
    }
    onError(new Error(errorMsg));
    return;
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';
  let currentEvent = 'message';

  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split('\n');
      buffer = lines.pop(); // keep remainder

      for (let line of lines) {
        line = line.trim();
        if (!line) {
          currentEvent = 'message';
          continue;
        }

        if (line.startsWith('event:')) {
          currentEvent = line.replace('event:', '').trim();
        } else if (line.startsWith('data:')) {
          const dataStr = line.replace(/^data:\s?/, '');
          
          if (currentEvent === 'chunk') {
            onChunk(dataStr);
          } else if (currentEvent === 'complete') {
            try {
              const parsed = JSON.parse(dataStr);
              onComplete(parsed);
            } catch {
              onComplete({ content: dataStr });
            }
          } else if (currentEvent === 'error') {
            try {
              const errObj = JSON.parse(dataStr);
              onError(new Error(errObj.error || 'Streaming error encountered'));
            } catch {
              onError(new Error(dataStr));
            }
          } else {
            // Default message event
            onChunk(dataStr);
          }
        }
      }
    }
  } catch (err) {
    onError(err);
  }
}

/**
 * Stream user prompt and receive progressive AI response chunks
 */
export async function streamMessage(conversationId, prompt, tone, onChunk, onComplete, onError) {
  try {
    const res = await fetch(`${API_BASE}/conversations/${conversationId}/messages/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Accept': 'text/event-stream',
      },
      body: JSON.stringify({ prompt, tone }),
    });

    await consumeSseStream(res, onChunk, onComplete, onError);
  } catch (err) {
    onError(err);
  }
}

/**
 * Stream response regeneration for the latest assistant message
 */
export async function streamRegenerate(conversationId, onChunk, onComplete, onError) {
  try {
    const res = await fetch(`${API_BASE}/conversations/${conversationId}/messages/regenerate`, {
      method: 'POST',
      headers: {
        'Accept': 'text/event-stream',
      },
    });

    await consumeSseStream(res, onChunk, onComplete, onError);
  } catch (err) {
    onError(err);
  }
}
