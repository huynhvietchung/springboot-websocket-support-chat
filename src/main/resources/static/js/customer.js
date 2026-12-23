(() => {
    let stompClient = null;
    let sessionId = null;
    let customerName = '';
    let typingTimeout = null;
    let lastTypingSent = 0;

    let allProducts = [];
    let selectedCategory = 'ALL';
    let cart = [];

    // Storefront DOM
    const productGrid = document.getElementById('product-grid');
    const searchInput = document.getElementById('product-search');
    const categoryFilters = document.getElementById('category-filters');
    const cartBtn = document.getElementById('cart-btn');
    const cartCountEl = document.getElementById('cart-count');
    const cartDrawer = document.getElementById('cart-drawer');
    const closeCartBtn = document.getElementById('close-cart-btn');
    const cartItemsEl = document.getElementById('cart-items');
    const cartTotalEl = document.getElementById('cart-total');
    const checkoutBtn = document.getElementById('checkout-btn');
    const toastContainer = document.getElementById('toast-container');

    // Inspector DOM
    const toggleInspectorBtn = document.getElementById('toggle-inspector-btn');
    const inspectorDrawer = document.getElementById('inspector-drawer');
    const closeInspectorBtn = document.getElementById('close-inspector-btn');
    const wsStatusText = document.getElementById('ws-status-text');
    const subscribedTopicEl = document.getElementById('subscribed-topic');
    const frameLogEl = document.getElementById('frame-log');
    const clearLogBtn = document.getElementById('clear-log-btn');

    // Chat Widget DOM
    const chatLauncher = document.getElementById('chat-launcher');
    const heroChatBtn = document.getElementById('hero-chat-btn');
    const chatWidget = document.getElementById('chat-widget');
    const minimizeChatBtn = document.getElementById('minimize-chat-btn');
    const wsStatusEl = document.getElementById('ws-status');
    const startView = document.getElementById('start-view');
    const chatView = document.getElementById('chat-view');
    const startForm = document.getElementById('start-form');
    const customerNameInput = document.getElementById('customer-name');
    const topicInput = document.getElementById('support-topic');

    const sessionIdLabel = document.getElementById('session-id-label');
    const chatTopicTitle = document.getElementById('chat-topic-title');
    const sessionStatusBadge = document.getElementById('session-status-badge');
    const messageList = document.getElementById('message-list');
    const typingIndicator = document.getElementById('typing-indicator');
    const messageForm = document.getElementById('message-form');
    const messageInput = document.getElementById('message-input');
    const sendBtn = document.getElementById('send-btn');
    const closeChatBtn = document.getElementById('close-chat-btn');
    const quickRepliesEl = document.getElementById('quick-replies');

    function formatVnd(amount) {
        return amount.toLocaleString('vi-VN') + 'đ';
    }

    function showToast(text) {
        const toast = document.createElement('div');
        toast.className = 'toast';
        toast.textContent = text;
        toastContainer.appendChild(toast);
        setTimeout(() => toast.remove(), 2600);
    }

    function openChatWidget(prefillTopic) {
        chatWidget.classList.remove('hidden');
        chatLauncher.classList.add('hidden');
        if (prefillTopic && !sessionId) {
            topicInput.value = prefillTopic;
        }
        if (!sessionId) {
            customerNameInput.focus();
        } else {
            messageInput.focus();
        }
    }

    function minimizeChatWidget() {
        chatWidget.classList.add('hidden');
        chatLauncher.classList.remove('hidden');
    }

    // Storefront Products
    function renderProducts() {
        const q = searchInput.value.trim().toLowerCase();
        const filtered = allProducts.filter(p => {
            const matchCat = selectedCategory === 'ALL' || p.category === selectedCategory;
            const matchText = !q || p.name.toLowerCase().includes(q) || p.description.toLowerCase().includes(q);
            return matchCat && matchText;
        });

        if (filtered.length === 0) {
            productGrid.innerHTML = '<div class="log-empty">Không tìm thấy sản phẩm phù hợp.</div>';
            return;
        }

        productGrid.innerHTML = '';
        filtered.forEach(p => {
            const card = document.createElement('div');
            card.className = 'product-card';

            card.innerHTML = `
                <div>
                    <div class="product-thumb">
                        <span class="product-badge">${p.badge}</span>
                        <span class="product-sku">${p.icon}</span>
                    </div>
                    <div class="product-cat">${p.category}</div>
                    <h4 class="product-title">${p.name}</h4>
                    <p class="product-desc">${p.description}</p>
                </div>
                <div>
                    <div class="product-price">${formatVnd(p.price)}</div>
                    <div class="product-actions">
                        <button type="button" class="btn btn-primary btn-sm add-cart-btn">Thêm vào giỏ</button>
                        <button type="button" class="btn btn-outline btn-sm ask-product-btn">Hỏi tư vấn</button>
                    </div>
                </div>
            `;

            card.querySelector('.add-cart-btn').addEventListener('click', () => addToCart(p));
            card.querySelector('.ask-product-btn').addEventListener('click', () => {
                openChatWidget(`Tư vấn: ${p.name}`);
            });

            productGrid.appendChild(card);
        });
    }

    function addToCart(product) {
        const existing = cart.find(item => item.product.id === product.id);
        if (existing) {
            existing.qty += 1;
        } else {
            cart.push({ product, qty: 1 });
        }
        renderCart();
        showToast(`Đã thêm "${product.name}" vào giỏ hàng`);
    }

    function renderCart() {
        const totalQty = cart.reduce((sum, i) => sum + i.qty, 0);
        const totalPrice = cart.reduce((sum, i) => sum + i.product.price * i.qty, 0);
        cartCountEl.textContent = totalQty;
        cartTotalEl.textContent = formatVnd(totalPrice);

        if (cart.length === 0) {
            cartItemsEl.innerHTML = '<div class="log-empty">Giỏ hàng đang trống.</div>';
            return;
        }

        cartItemsEl.innerHTML = '';
        cart.forEach(item => {
            const row = document.createElement('div');
            row.className = 'cart-item';
            row.innerHTML = `
                <div class="cart-item-info">
                    <div><strong>${item.product.name}</strong></div>
                    <div class="cart-item-price">${formatVnd(item.product.price)} × ${item.qty}</div>
                </div>
                <button type="button" class="btn btn-ghost btn-sm">Xóa</button>
            `;
            row.querySelector('button').addEventListener('click', () => {
                cart = cart.filter(c => c.product.id !== item.product.id);
                renderCart();
            });
            cartItemsEl.appendChild(row);
        });
    }

    async function loadProducts() {
        try {
            const res = await fetch('/api/products');
            if (res.ok) {
                allProducts = await res.json();
                renderProducts();
            }
        } catch (err) {
            productGrid.innerHTML = '<div class="log-empty">Không thể tải danh sách sản phẩm.</div>';
        }
    }

    // WebSocket Inspector & Chat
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
        wsStatusEl.textContent = connected ? 'Online' : 'Offline';
        wsStatusEl.className = `badge ${connected ? 'badge-online' : 'badge-offline'}`;
        wsStatusText.textContent = connected ? 'Đã kết nối WebSocket' : 'Mất kết nối';
    }

    function setSessionStatus(status) {
        sessionStatusBadge.classList.remove('hidden');
        sessionStatusBadge.textContent = status;
        const map = { WAITING: 'badge-waiting', ACTIVE: 'badge-active', CLOSED: 'badge-closed' };
        sessionStatusBadge.className = `badge ${map[status] || 'badge-neutral'}`;

        const isClosed = status === 'CLOSED';
        messageInput.disabled = isClosed;
        sendBtn.disabled = isClosed;
        closeChatBtn.disabled = isClosed;
        quickRepliesEl.classList.toggle('hidden', isClosed);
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

    function sendChatText(text) {
        if (!text || !stompClient || !stompClient.connected) return;
        const payload = {
            sessionId,
            senderName: customerName,
            senderRole: 'CUSTOMER',
            content: text,
            type: 'CHAT'
        };
        const dest = `/app/chat.send/${sessionId}`;
        logFrame('out', `SEND ${dest}`, payload);
        stompClient.send(dest, {}, JSON.stringify(payload));
    }

    function connectAndStart(name, topic) {
        sessionId = 'TZ-' + Math.random().toString(36).substring(2, 8).toUpperCase();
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
            closeChatBtn.classList.remove('hidden');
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

    // Event Bindings
    searchInput.addEventListener('input', renderProducts);

    categoryFilters.addEventListener('click', (e) => {
        const btn = e.target.closest('.cat-pill');
        if (!btn) return;
        categoryFilters.querySelectorAll('.cat-pill').forEach(el => el.classList.remove('active'));
        btn.classList.add('active');
        selectedCategory = btn.dataset.cat;
        renderProducts();
    });

    cartBtn.addEventListener('click', () => {
        cartDrawer.classList.toggle('hidden');
        inspectorDrawer.classList.add('hidden');
    });
    closeCartBtn.addEventListener('click', () => cartDrawer.classList.add('hidden'));

    checkoutBtn.addEventListener('click', () => {
        if (cart.length === 0) {
            showToast('Giỏ hàng đang trống!');
            return;
        }
        const summary = cart.map(i => `${i.product.name} (x${i.qty})`).join(', ');
        cartDrawer.classList.add('hidden');
        openChatWidget(`Xác nhận đơn hàng: ${summary}`);
    });

    toggleInspectorBtn.addEventListener('click', () => {
        inspectorDrawer.classList.toggle('hidden');
        cartDrawer.classList.add('hidden');
    });
    closeInspectorBtn.addEventListener('click', () => inspectorDrawer.classList.add('hidden'));

    chatLauncher.addEventListener('click', () => openChatWidget());
    heroChatBtn.addEventListener('click', () => openChatWidget());
    minimizeChatBtn.addEventListener('click', minimizeChatWidget);

    startForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const name = customerNameInput.value.trim();
        const topic = topicInput.value.trim() || 'Hỗ trợ chung';
        if (!name) return;
        connectAndStart(name, topic);
    });

    messageForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const content = messageInput.value.trim();
        if (!content) return;
        sendChatText(content);
        messageInput.value = '';
    });

    quickRepliesEl.addEventListener('click', (e) => {
        const chip = e.target.closest('.quick-chip');
        if (!chip) return;
        sendChatText(chip.dataset.msg);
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

    loadProducts();
})();
