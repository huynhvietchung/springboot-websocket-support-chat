# Tìm hiểu Cơ chế Hoạt động của WebSocket

Tài liệu này tổng hợp kiến thức nền tảng về giao thức **WebSocket (RFC 6455)**, lý do ra đời, cơ chế bắt tay và truyền tải dữ liệu, cũng như cách **Spring Boot** kết hợp **STOMP** và **SockJS** để xây dựng ứng dụng chat hỗ trợ khách hàng theo thời gian thực.

---

## 1. Đặt vấn đề: Tại sao cần WebSocket?

Trong mô hình HTTP truyền thống (Request–Response):
- Client luôn là bên chủ động gửi yêu cầu (request), Server chỉ phản hồi (response) rồi đóng hoặc tái sử dụng kết nối cho request khác.
- Server **không thể tự ý đẩy dữ liệu** xuống Client khi có sự kiện mới (ví dụ: tin nhắn mới từ nhân viên hỗ trợ).

Để giả lập thời gian thực trên HTTP, trước đây lập trình viên dùng các kỹ thuật như:
1. **Short Polling:** Client gửi HTTP request liên tục mỗi vài giây (ví dụ `setInterval` 2 giây/lần). Nhược điểm: lãng phí băng thông, header HTTP lặp lại, độ trễ cao, tăng tải cho server.
2. **Long Polling:** Client gửi request, Server giữ kết nối mở cho đến khi có dữ liệu mới (hoặc timeout) rồi mới trả về, sau đó Client lại mở request mới. Nhược điểm: vẫn tốn chi phí tạo/đóng request và quản lý kết nối phức tạp.
3. **Server-Sent Events (SSE):** Kết nối một chiều từ Server → Client qua HTTP (`text/event-stream`). Phù hợp cho thông báo/tin tức, nhưng **không hỗ trợ giao tiếp hai chiều** (Client gửi lên vẫn phải dùng HTTP POST riêng).

**WebSocket** ra đời (chuẩn hóa bởi IETF trong **RFC 6455**) giải quyết triệt để vấn đề trên bằng một **kết nối TCP song công toàn phần (Full-Duplex)** duy nhất giữa Client và Server.

---

## 2. So sánh các kỹ thuật Real-time Web

| Tiêu chí | HTTP Short Polling | HTTP Long Polling | Server-Sent Events (SSE) | WebSocket |
| :--- | :--- | :--- | :--- | :--- |
| **Hướng truyền** | 1 chiều (Client kéo) | 1 chiều (giả lập đẩy) | 1 chiều (Server → Client) | **2 chiều (Full-Duplex)** |
| **Giao thức** | HTTP | HTTP | HTTP | HTTP Handshake → TCP WebSocket |
| **Overhead Header** | Rất cao (mỗi request) | Cao | Thấp sau khi kết nối | **Rất thấp (2–14 bytes/frame)** |
| **Độ trễ** | Cao (phụ thuộc chu kỳ poll) | Trung bình | Thấp | **Rất thấp (Real-time)** |
| **Phù hợp cho Chat** | Kém | Trung bình | Không tối ưu | **Tối ưu nhất** |

---

## 3. Cơ chế hoạt động chi tiết của WebSocket

Vòng đời của một kết nối WebSocket gồm 3 giai đoạn:

### Giai đoạn 1: Opening Handshake (Bắt tay nâng cấp từ HTTP)

Mọi kết nối WebSocket đều bắt đầu bằng một HTTP/1.1 `GET` request thông thường có kèm header `Upgrade`:

```http
GET /ws-support-raw HTTP/1.1
Host: localhost:8080
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
Sec-WebSocket-Version: 13
```

Nếu Server chấp nhận nâng cấp kết nối, Server trả về mã trạng thái **`101 Switching Protocols`**:

```http
HTTP/1.1 101 Switching Protocols
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Accept: s3pPLMBiTxaQ9kYGzzhZRbK+xOo=
```

> **Lưu ý:** Giá trị `Sec-WebSocket-Accept` được tạo bằng cách nối `Sec-WebSocket-Key` với chuỗi GUID chuẩn `258EAFA5-E914-47DA-95CA-C5AB0DC85B11`, băm SHA-1 rồi mã hóa Base64. Việc này giúp xác nhận cả hai phía đều hiểu giao thức WebSocket, tránh nhầm lẫn với proxy/cache HTTP thông thường.

### Giai đoạn 2: Truyền dữ liệu hai chiều (Data Framing)

Sau khi nhận `101 Switching Protocols`, giao thức HTTP kết thúc vai trò. Hai bên giao tiếp trực tiếp trên kết nối TCP đang mở bằng các **WebSocket Frame** nhỏ gọn:

- **FIN (1 bit):** Đánh dấu đây có phải frame cuối cùng của thông điệp không.
- **Opcode (4 bit):** Loại frame (`0x1` = Text UTF-8, `0x2` = Binary, `0x8` = Close, `0x9` = Ping, `0xA` = Pong).
- **Mask (1 bit) & Masking-Key (32 bit):** Client gửi lên Server bắt buộc phải mask payload để tránh tấn công cache poisoning ở proxy trung gian.
- **Payload Length & Data:** Độ dài và nội dung thực tế.

Cơ chế **Ping / Pong (`0x9` / `0xA`)** giúp kiểm tra kết nối còn sống (heartbeat) mà không tốn tài nguyên.

### Giai đoạn 3: Closing Handshake (Đóng kết nối)

Một bên gửi Control Frame có Opcode `0x8` (Close) kèm mã lý do (ví dụ `1000` - Normal Closure). Bên còn lại phản hồi frame Close tương ứng và đóng socket TCP.

---

## 4. STOMP Sub-protocol và SockJS trong Spring Boot

WebSocket thuần chỉ cung cấp kênh truyền byte/text thô, không định nghĩa cấu trúc "ai gửi cho ai" hay "phòng chat nào". Vì vậy Spring Boot thường kết hợp:

1. **STOMP (Simple Text Oriented Messaging Protocol):**
   - Là sub-protocol chạy bên trong WebSocket frame, định nghĩa các lệnh rõ ràng như `CONNECT`, `SUBSCRIBE`, `SEND`, `MESSAGE`, `DISCONNECT`.
   - Cho phép định tuyến theo mô hình **Publish / Subscribe**:
     - Client đăng ký nhận tin tại `/topic/session.{sessionId}` (`SUBSCRIBE`).
     - Client gửi tin nhắn lên `/app/chat.send/{sessionId}` (`SEND`).
     - Spring `MessageBroker` phân phối tin nhắn tới đúng các Client đang lắng nghe topic đó.

2. **SockJS Fallback:**
   - Một số mạng doanh nghiệp hoặc proxy cũ chặn kết nối WebSocket (`Upgrade: websocket`).
   - Khi cấu hình `.withSockJS()` trên endpoint `/ws-support`, thư viện SockJS sẽ tự động ưu tiên WebSocket, và nếu bị chặn sẽ tự chuyển sang các phương án dự phòng (XHR Streaming, Long Polling) mà không cần đổi code nghiệp vụ.

---

## 5. Vận dụng vào Hệ thống Chat Hỗ trợ Khách hàng

Trong đồ án này, cơ chế trên được áp dụng như sau:
- **Endpoint `/ws-support` (SockJS) & `/ws-support-raw` (Native WebSocket):** Điểm tiếp nhận bắt tay nâng cấp kết nối.
- **Hàng đợi Nhân viên (`/topic/support.queue`):** Khi khách hàng tạo phiên hỗ trợ qua `/app/chat.start`, hệ thống đẩy thông báo tới tất cả nhân viên CSKH đang mở Dashboard theo thời gian thực.
- **Phòng chat riêng cho từng phiên (`/topic/session.{sessionId}`):** Khách hàng và nhân viên phụ trách cùng subscribe vào topic này để trao đổi tin nhắn (`CHAT`), trạng thái đang nhập (`TYPING`), thông báo nhận phiên (`ASSIGN`) và đóng phiên (`CLOSE`).
- **Chatbot tự động & Chuyển tiếp Nhân viên (`SupportBotService`):** Khi phiên đang ở trạng thái `WAITING`, tin nhắn từ khách hàng được `TechZone Bot` phản hồi tự động ngay trên kênh WebSocket; khi nhân viên bấm "Tiếp nhận" (`ACTIVE`), hệ thống chuyển hoàn toàn sang trò chuyện trực tiếp với nhân viên CSKH.
- **Event Listener (`SessionConnectedEvent` / `SessionDisconnectEvent`):** Tự động phát hiện khi một bên rớt mạng đột ngột để thông báo cho bên còn lại.
