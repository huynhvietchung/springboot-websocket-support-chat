(() => {
    let stompClient = null;
    let sessionId = null;
    let customerName = '';
    let typingTimeout = null;
    let lastTypingSent = 0;

    const wsStatusEl = document.getElementById('ws-status');
    const startView = document.getElementById('start-view');
    const chatView = document.getElementById('chat-view');
    const startForm = document.getElementById('start-form');
    const customerNameInput = document.getElementById('customer-name');
    const topicSelect = document.getElementById('support-topic');

    const sessionIdLabel = document.getElementById('session-id-label');
    const chatTopicTitle = document.getElementById('chat-topic-title');
    const sessionStatusBadge = document.getElementById('session-status-badge');
    const messageList = document.getElementById('message-list');
    const typingIndicator = document.getElementById('typing-indicator');
    const messageForm = document.getElementById('message-form');
    const messageInput = document.getElementById('message-input');
    const sendBtn = document.getElementById('send-btn');
    const closeChatBtn = document.getElementById('close-chat-btn');

    const subscribedTopicEl = document.getElementById('subscribed-topic');
    const frameLogEl = document.getElementById('frame-log');
    const clearLogBtn = document.getElementById('clear-log-btn');

    function logFrame(direction, title, payload) {
        const empty = frameLogEl.querySelector('.log-empty');
        if (empty) empty.remove();

        const entry = document.createElement('div');
        entry.className = `log-entry ${direction}`;

        const head = document.createElement('div');
        head.className = 'log-entry-head';
        const time = new Date().toLocaleTimeString('vi-VN');
        head.textContent = `${title} • ${time}`;

        const body = document.createElement('div');
        body.className = 'log-entry-body';
        body.textContent = typeof payload === 'string' ? payload : JSON.stringify(payload);

        entry.appendChild(head);
        entry.appendChild(body);
        frameLogEl.appendChild(entry);
        frameLogEl.scrollTop = frameLogEl.scrollHeight;
    }

    function setWsStatus(connected) {
        wsStatusEl.textContent = connected ? 'Đã kết nối WebSocket' : 'Mất kết nối';
        wsStatusEl.className = `badge ${connected ? 'badge-online' : 'badge-offline'}`;
    }

    function setSessionStatus(status) {
        sessionStatusBadge.textContent = status;
        const map = {
            WAITING: 'badge-waiting',
            ACTIVE: 'badge-active',
            CLOSED: 'badge-closed'
        };
        sessionStatusBadge.className = `badge ${map[status] || 'badge-neutral'}`;

        const isClosed = status === 'CLOSED';
        messageInput.disabled = isClosed;
        sendBtn.disabled = isClosed;
        closeChatBtn.disabled = isClosed;
    }

    function appendMessage(msg) {
        if (msg.type === 'TYPING') {
            if (msg.senderRole !== 'CUSTOMER') {
                typingIndicator.textContent = `${msg.senderName || 'Nhân viên'} đang nhập...`;
                typingIndicator.classList.remove('hidden');
                clearTimeout(typingTimeout);
                typingTimeout = setTimeout(() => typingIndicator.classList.add('hidden'), 2000);
            }
            return;
        }

        typingIndicator.classList.add('hidden');

        if (msg.type === 'ASSIGN') {
            setSessionStatus('ACTIVE');
        } else if (msg.type === 'CLOSE') {
            setSessionStatus('CLOSED');
        }

        const row = document.createElement('div');
        if (msg.senderRole === 'SYSTEM') {
            row.className = 'msg-row system';
        } else if (msg.senderRole === 'CUSTOMER') {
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

        messageList.appendChild(row);
        messageList.scrollTop = messageList.scrollHeight;
    }

    function connectAndStart(name, topic) {
        sessionId = 'SUP-' + Math.random().toString(36).substring(2, 8).toUpperCase();
        customerName = name;

        const socket = new SockJS('/ws-support');
        stompClient = StompJs.Stomp.over(socket);
        stompClient.debug = () => {};

        logFrame('sys', 'HANDSHAKE', 'Đang kết nối SockJS -> /ws-support ...');

        stompClient.connect({}, () => {
            setWsStatus(true);
            logFrame('sys', 'CONNECTED', 'WebSocket STOMP đã kết nối thành công.');

            const topicDest = `/topic/session.${sessionId}`;
            subscribedTopicEl.textContent = topicDest;
            logFrame('out', `SUBSCRIBE ${topicDest}`, 'Đăng ký nhận tin nhắn phiên hỗ trợ');

            stompClient.subscribe(topicDest, (frame) => {
                const payload = JSON.parse(frame.body);
                logFrame('in', `MESSAGE ${topicDest}`, payload);
                appendMessage(payload);
            });

            const startPayload = { sessionId, customerName, topic };
            logFrame('out', 'SEND /app/chat.start', startPayload);
            stompClient.send('/app/chat.start', {}, JSON.stringify(startPayload));

            startView.classList.add('hidden');
            chatView.classList.remove('hidden');
            sessionIdLabel.textContent = sessionId;
            chatTopicTitle.textContent = topic;
            setSessionStatus('WAITING');
            messageInput.disabled = false;
            sendBtn.disabled = false;
            messageInput.focus();
        }, (err) => {
            setWsStatus(false);
            logFrame('sys', 'ERROR', String(err));
        });
    }

    startForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const name = customerNameInput.value.trim();
        const topic = topicSelect.value;
        if (!name) return;
        connectAndStart(name, topic);
    });

    messageForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const content = messageInput.value.trim();
        if (!content || !stompClient || !stompClient.connected) return;

        const payload = {
            sessionId,
            senderName: customerName,
            senderRole: 'CUSTOMER',
            content,
            type: 'CHAT'
        };
        const dest = `/app/chat.send/${sessionId}`;
        logFrame('out', `SEND ${dest}`, payload);
        stompClient.send(dest, {}, JSON.stringify(payload));
        messageInput.value = '';
    });

    messageInput.addEventListener('input', () => {
        const now = Date.now();
        if (now - lastTypingSent > 1200 && stompClient && stompClient.connected) {
            lastTypingSent = now;
            stompClient.send(`/app/chat.typing/${sessionId}`, {}, JSON.stringify({
                senderName: customerName,
                senderRole: 'CUSTOMER',
                type: 'TYPING'
            }));
        }
    });

    closeChatBtn.addEventListener('click', () => {
        if (!stompClient || !stompClient.connected) return;
        const payload = { senderName: customerName, senderRole: 'CUSTOMER', type: 'CLOSE' };
        logFrame('out', `SEND /app/chat.close/${sessionId}`, payload);
        stompClient.send(`/app/chat.close/${sessionId}`, {}, JSON.stringify(payload));
    });

    clearLogBtn.addEventListener('click', () => {
        frameLogEl.innerHTML = '<div class="log-empty">Đã xóa log.</div>';
    });
})();
