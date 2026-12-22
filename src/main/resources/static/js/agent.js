(() => {
    let stompClient = null;
    let sessionsMap = new Map();
    let activeSessionId = null;
    let activeSubscription = null;
    let typingTimeout = null;
    let lastTypingSent = 0;

    const agentNameInput = document.getElementById('agent-name');
    const wsStatusEl = document.getElementById('agent-ws-status');
    const queueCountEl = document.getElementById('queue-count');
    const sessionQueueEl = document.getElementById('session-queue');

    const emptyStateEl = document.getElementById('agent-empty-state');
    const chatViewEl = document.getElementById('agent-chat-view');
    const chatCustomerEl = document.getElementById('agent-chat-customer');
    const chatTopicEl = document.getElementById('agent-chat-topic');
    const chatSessionIdEl = document.getElementById('agent-chat-session-id');
    const sessionStatusEl = document.getElementById('agent-session-status');
    const claimBtn = document.getElementById('claim-session-btn');
    const closeBtn = document.getElementById('agent-close-btn');

    const messageListEl = document.getElementById('agent-message-list');
    const typingIndicatorEl = document.getElementById('agent-typing-indicator');
    const messageForm = document.getElementById('agent-message-form');
    const messageInput = document.getElementById('agent-message-input');
    const sendBtn = document.getElementById('agent-send-btn');

    function setWsStatus(connected) {
        wsStatusEl.textContent = connected ? 'Sẵn sàng (WebSocket)' : 'Mất kết nối';
        wsStatusEl.className = `badge ${connected ? 'badge-online' : 'badge-offline'}`;
    }

    function renderQueue() {
        const items = Array.from(sessionsMap.values())
            .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));

        queueCountEl.textContent = items.length;
        if (items.length === 0) {
            sessionQueueEl.innerHTML = '<div class="log-empty">Chưa có phiên hỗ trợ nào.</div>';
            return;
        }

        sessionQueueEl.innerHTML = '';
        items.forEach(s => {
            const div = document.createElement('div');
            div.className = `queue-item ${s.sessionId === activeSessionId ? 'selected' : ''}`;
            div.addEventListener('click', () => selectSession(s.sessionId));

            const top = document.createElement('div');
            top.className = 'queue-item-top';

            const name = document.createElement('span');
            name.className = 'queue-item-name';
            name.textContent = s.customerName;

            const badge = document.createElement('span');
            const badgeMap = { WAITING: 'badge-waiting', ACTIVE: 'badge-active', CLOSED: 'badge-closed' };
            badge.className = `badge ${badgeMap[s.status] || 'badge-neutral'}`;
            badge.textContent = s.status;

            top.appendChild(name);
            top.appendChild(badge);

            const topic = document.createElement('div');
            topic.className = 'queue-item-topic';
            topic.textContent = s.topic;

            const preview = document.createElement('div');
            preview.className = 'queue-item-preview';
            preview.textContent = s.lastMessage || 'Đang chờ...';

            div.appendChild(top);
            div.appendChild(topic);
            div.appendChild(preview);
            sessionQueueEl.appendChild(div);
        });
    }

    function updateActiveHeader(summary) {
        if (!summary) return;
        chatCustomerEl.textContent = summary.customerName;
        chatTopicEl.textContent = summary.topic;
        chatSessionIdEl.textContent = summary.sessionId;

        const badgeMap = { WAITING: 'badge-waiting', ACTIVE: 'badge-active', CLOSED: 'badge-closed' };
        sessionStatusEl.textContent = summary.status;
        sessionStatusEl.className = `badge ${badgeMap[summary.status] || 'badge-neutral'}`;

        claimBtn.classList.toggle('hidden', summary.status !== 'WAITING');
        closeBtn.classList.toggle('hidden', summary.status === 'CLOSED');

        const canChat = summary.status === 'ACTIVE';
        messageInput.disabled = !canChat;
        sendBtn.disabled = !canChat;
    }

    function appendMessage(msg) {
        if (msg.type === 'TYPING') {
            if (msg.senderRole === 'CUSTOMER') {
                typingIndicatorEl.textContent = `${msg.senderName || 'Khách hàng'} đang nhập...`;
                typingIndicatorEl.classList.remove('hidden');
                clearTimeout(typingTimeout);
                typingTimeout = setTimeout(() => typingIndicatorEl.classList.add('hidden'), 2000);
            }
            return;
        }

        typingIndicatorEl.classList.add('hidden');

        const row = document.createElement('div');
        if (msg.senderRole === 'SYSTEM') {
            row.className = 'msg-row system';
        } else if (msg.senderRole === 'AGENT') {
            row.className = 'msg-row self';
        } else {
            row.className = 'msg-row other';
        }

        if (msg.senderRole !== 'SYSTEM') {
            const meta = document.createElement('div');
            meta.className = 'msg-meta';
            const time = msg.timestamp ? new Date(msg.timestamp).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' }) : '';
            meta.textContent = `${msg.senderName} • ${time}`;
            row.appendChild(meta);
        }

        const bubble = document.createElement('div');
        bubble.className = 'msg-bubble';
        bubble.textContent = msg.content;
        row.appendChild(bubble);

        messageListEl.appendChild(row);
        messageListEl.scrollTop = messageListEl.scrollHeight;
    }

    async function selectSession(sessionId) {
        activeSessionId = sessionId;
        renderQueue();

        emptyStateEl.classList.add('hidden');
        chatViewEl.classList.remove('hidden');
        messageListEl.innerHTML = '';

        const summary = sessionsMap.get(sessionId);
        updateActiveHeader(summary);

        // Load existing message history via REST
        try {
            const res = await fetch(`/api/sessions/${sessionId}/messages`);
            if (res.ok) {
                const history = await res.json();
                history.forEach(appendMessage);
            }
        } catch (err) {
            console.error('Không thể tải lịch sử chat:', err);
        }

        // Subscribe to real-time updates for this session
        if (activeSubscription) {
            activeSubscription.unsubscribe();
        }
        if (stompClient && stompClient.connected) {
            activeSubscription = stompClient.subscribe(`/topic/session.${sessionId}`, (frame) => {
                const msg = JSON.parse(frame.body);
                appendMessage(msg);
            });
        }
    }

    async function loadInitialQueue() {
        try {
            const res = await fetch('/api/sessions');
            if (res.ok) {
                const list = await res.json();
                list.forEach(s => sessionsMap.set(s.sessionId, s));
                renderQueue();
            }
        } catch (err) {
            console.error('Lỗi tải danh sách phiên:', err);
        }
    }

    function connectWebSocket() {
        const socket = new SockJS('/ws-support');
        stompClient = StompJs.Stomp.over(socket);
        stompClient.debug = () => {};

        stompClient.connect({}, () => {
            setWsStatus(true);
            stompClient.subscribe('/topic/support.queue', (frame) => {
                const summary = JSON.parse(frame.body);
                sessionsMap.set(summary.sessionId, summary);
                renderQueue();
                if (summary.sessionId === activeSessionId) {
                    updateActiveHeader(summary);
                }
            });
        }, () => {
            setWsStatus(false);
        });
    }

    claimBtn.addEventListener('click', () => {
        if (!activeSessionId || !stompClient || !stompClient.connected) return;
        const agentName = agentNameInput.value.trim() || 'Nhân viên CSKH';
        stompClient.send(`/app/chat.agent.join/${activeSessionId}`, {}, JSON.stringify({ agentName }));
    });

    closeBtn.addEventListener('click', () => {
        if (!activeSessionId || !stompClient || !stompClient.connected) return;
        const agentName = agentNameInput.value.trim() || 'Nhân viên CSKH';
        stompClient.send(`/app/chat.close/${activeSessionId}`, {}, JSON.stringify({
            senderName: agentName,
            senderRole: 'AGENT',
            type: 'CLOSE'
        }));
    });

    messageForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const content = messageInput.value.trim();
        if (!content || !activeSessionId || !stompClient || !stompClient.connected) return;

        const agentName = agentNameInput.value.trim() || 'Nhân viên CSKH';
        stompClient.send(`/app/chat.send/${activeSessionId}`, {}, JSON.stringify({
            sessionId: activeSessionId,
            senderName: agentName,
            senderRole: 'AGENT',
            content,
            type: 'CHAT'
        }));
        messageInput.value = '';
    });

    messageInput.addEventListener('input', () => {
        const now = Date.now();
        if (now - lastTypingSent > 1200 && activeSessionId && stompClient && stompClient.connected) {
            lastTypingSent = now;
            const agentName = agentNameInput.value.trim() || 'Nhân viên CSKH';
            stompClient.send(`/app/chat.typing/${activeSessionId}`, {}, JSON.stringify({
                senderName: agentName,
                senderRole: 'AGENT',
                type: 'TYPING'
            }));
        }
    });

    loadInitialQueue();
    connectWebSocket();
})();
