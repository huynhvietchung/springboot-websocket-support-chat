# Hệ thống Chat Hỗ trợ Khách hàng với WebSocket & Spring Boot

Dự án nghiên cứu **cơ chế hoạt động của giao thức WebSocket (RFC 6455)** và vận dụng **Spring Boot + STOMP + SockJS** để xây dựng chức năng **Chat Hỗ trợ Khách hàng trực tuyến (Real-time Customer Support)**.

---

## 1. Mục tiêu đề tài

- Tìm hiểu nguyên lý hoạt động của WebSocket (HTTP `101 Switching Protocols` handshake, truyền dữ liệu Full-Duplex, Data Framing, Heartbeat Ping/Pong) và so sánh với Short Polling / Long Polling / SSE.
- Áp dụng **Spring WebSocket (`@EnableWebSocketMessageBroker`)** với **STOMP** và **SockJS** để xây dựng luồng chat 2 chiều giữa **Khách hàng** và **Nhân viên CSKH**.
- Tích hợp **WebSocket & STOMP Frame Inspector** ngay trên giao diện khách hàng để trực quan hóa quá trình bắt tay và trao đổi frame theo thời gian thực.

> Xem chi tiết báo cáo lý thuyết tại: [docs/WEBSOCKET_MECHANISM.md](docs/WEBSOCKET_MECHANISM.md)

---

## 2. Kiến trúc & Luồng hoạt động

```text
+------------------+         SockJS / WebSocket (/ws-support)         +----------------------+
|   Khách hàng     | <==============================================> |                      |
|  (index.html)    |   SEND /app/chat.start                           |    Spring Boot       |
+------------------+   SEND /app/chat.send/{sessionId}                |  Message Broker      |
                       SUB  /topic/session.{sessionId}                |                      |
                                                                      |  - /app -> Controller|
+------------------+   SUB  /topic/support.queue                      |  - /topic -> Broker  |
|  Nhân viên CSKH  |   SEND /app/chat.agent.join/{sessionId}          |                      |
|   (agent.html)   | <==============================================> |                      |
+------------------+   SUB  /topic/session.{sessionId}                +----------------------+
```

### Bảng các Destination STOMP

| Loại | Destination | Mô tả |
| :--- | :--- | :--- |
| **Endpoint** | `/ws-support` | Endpoint chính hỗ trợ SockJS fallback |
| **Endpoint** | `/ws-support-raw` | Endpoint WebSocket thuần (dùng cho client/test native) |
| **SEND** | `/app/chat.start` | Khách hàng khởi tạo phiên hỗ trợ mới |
| **SEND** | `/app/chat.agent.join/{sessionId}` | Nhân viên CSKH tiếp nhận phiên hỗ trợ |
| **SEND** | `/app/chat.send/{sessionId}` | Gửi tin nhắn trong phiên hỗ trợ |
| **SEND** | `/app/chat.typing/{sessionId}` | Gửi trạng thái đang nhập (`TYPING`) |
| **SEND** | `/app/chat.close/{sessionId}` | Đóng/kết thúc phiên hỗ trợ |
| **SUBSCRIBE** | `/topic/support.queue` | Hàng đợi cập nhật danh sách phiên cho Nhân viên CSKH |
| **SUBSCRIBE** | `/topic/session.{sessionId}` | Kênh nhận tin nhắn & sự kiện riêng của từng phiên |

### REST API hỗ trợ

- `GET /api/sessions` — Lấy danh sách các phiên hỗ trợ hiện có
- `GET /api/sessions/{sessionId}` — Xem chi tiết một phiên hỗ trợ
- `GET /api/sessions/{sessionId}/messages` — Tải lịch sử tin nhắn của phiên
- `POST /api/sessions` — Tạo phiên hỗ trợ qua REST
- `POST /api/sessions/{sessionId}/assign` — Phân công nhân viên tiếp nhận phiên
- `POST /api/sessions/{sessionId}/close` — Đóng phiên hỗ trợ

---

## 3. Công nghệ sử dụng

- **Backend:** Java 21, Spring Boot, Spring WebSocket (STOMP Message Broker), Spring Web MVC
- **Frontend:** HTML5, CSS3, Vanilla JavaScript, `sockjs-client`, `@stomp/stompjs`
- **Testing:** JUnit 5, Spring MockMvc, `WebSocketStompClient` Integration Test
- **Build tool:** Maven Wrapper (`mvnw.cmd` / `mvnw`)

---

## 4. Cấu trúc thư mục

```text
springboot-websocket-support-chat/
├── docs/
│   └── WEBSOCKET_MECHANISM.md          # Tài liệu tìm hiểu cơ chế WebSocket
├── src/
│   ├── main/
│   │   ├── java/com/student/support/
│   │   │   ├── config/WebSocketConfig.java
│   │   │   ├── controller/
│   │   │   │   ├── SupportChatController.java
│   │   │   │   └── SupportRestController.java
│   │   │   ├── dto/
│   │   │   ├── listener/WebSocketEventListener.java
│   │   │   ├── model/
│   │   │   └── service/SupportChatService.java
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/
│   │           ├── index.html          # Giao diện Khách hàng + STOMP Inspector
│   │           ├── agent.html          # Bảng điều khiển Nhân viên CSKH
│   │           ├── css/style.css
│   │           └── js/
│   │               ├── customer.js
│   │               └── agent.js
│   └── test/java/com/student/support/
│       ├── WebSocketIntegrationTest.java
│       ├── controller/SupportRestControllerTest.java
│       └── service/SupportChatServiceTest.java
├── pom.xml
└── README.md
```

---

## 5. Hướng dẫn cài đặt & chạy ứng dụng

### Yêu cầu môi trường
- **JDK 21** trở lên
- Kết nối Internet lần đầu để Maven Wrapper tải dependencies (hoặc dùng Maven đã cài sẵn)

### Chạy ứng dụng
Trên Windows (PowerShell / CMD):
```powershell
.\mvnw.cmd spring-boot:run
```
Trên macOS / Linux:
```bash
./mvnw spring-boot:run
```

Sau khi khởi động thành công, ứng dụng chạy tại `http://localhost:8080`.

### Chạy kiểm thử (Unit Test & WebSocket Integration Test)
```powershell
.\mvnw.cmd test
```

---

## 6. Hướng dẫn Demo chức năng Chat Hỗ trợ Khách hàng

1. Mở trình duyệt truy cập **`http://localhost:8080/`** (**TechZone Store** — trang bán sản phẩm tích hợp Widget Chatbot nổi ở góc phải).
2. Mở thêm một tab mới truy cập **`http://localhost:8080/agent.html`** (Trang **Nhân viên CSKH**).
3. Ở tab **TechZone Store**:
   - Có thể tìm kiếm, lọc sản phẩm, thêm vào giỏ hàng hoặc nhấn **"Hỏi tư vấn"** ngay trên thẻ sản phẩm để mở Widget Chatbot với tên sản phẩm được điền sẵn.
   - Nhập tên khách hàng và nhấn **"Bắt đầu trò chuyện"**.
   - Bấm nút **STOMP Inspector** trên thanh điều hướng nếu muốn quan sát trực tiếp các frame `HANDSHAKE` → `CONNECTED` → `SUBSCRIBE` → `SEND` → `MESSAGE`.
   - Thử các câu hỏi nhanh (*"Bảo hành thế nào?"*, *"Phí giao hàng?"*) để xem **TechZone Bot** phản hồi tự động qua WebSocket khi phiên đang ở trạng thái `WAITING`.
4. Ở tab **Nhân viên CSKH**: phiên mới sẽ tự động xuất hiện trong **Hàng đợi hỗ trợ** với trạng thái `WAITING`.
   - Nhấn vào phiên đó và bấm **"Tiếp nhận"** (trạng thái chuyển sang `ACTIVE`).
5. Nhắn tin qua lại giữa hai tab để kiểm chứng:
   - Tin nhắn hiển thị tức thì (real-time) hai chiều.
   - Hiệu ứng *"đang nhập..."* (`TYPING` indicator).
   - Nhấn **"Đóng phiên"** / **"Kết thúc"** để hoàn tất hỗ trợ.
