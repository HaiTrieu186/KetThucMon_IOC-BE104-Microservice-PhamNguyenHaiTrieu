# Hệ thống Microservices: Order & Inventory

## 1. Sơ đồ kiến trúc

```
                         ┌─────────────────────┐
                         │   Eureka Server      │
                         │   (localhost:8761)   │
                         └──────────▲───────────┘
                       đăng ký /    │   \ tra cứu
                    heartbeat       │    \ danh bạ service
                    ┌───────────────┼─────┴────────────────┐
                    │               │                      │
          ┌─────────▼───────┐       │            ┌─────────▼──────────┐
          │   Order Service │       │            │  Inventory Service │
          │   (port 8081)   │       │            │    (port 8082)     │
          │   order_db      │       │            │    inventory_db    │
          └─────────▲───────┘       │            └─────────▲──────────┘
                    │               │                      │
                    │    OpenFeign  │ (gọi qua Service ID) │
                    │               │                      │
                    └───────────────┘◄─────────────────────┘

                     ┌────────────────────────────┐
        request      │        API Gateway         │
   Client ─────────► │        (port 8080)         │
                     │  - Route /api/orders/**    │──► lb://order-service
                     │  - Route /api/inventory/** │──► lb://inventory-service
                     │  - Global Filter (log)     │
                     └───────────┬────────────────┘
                                 │ tra Eureka lấy IP:Port thật
                                 ▼
                         (forward tới service)
```

**Luồng đặt hàng:**
`Client → API Gateway (8080) → Order Service (8081) → [OpenFeign] → Inventory Service (8082) → trả kết quả ngược lại`

---

## Trả lời câu hỏi phân tích

### Câu 1: Giải thích cơ chế "Service Discovery". Tại sao Gateway không nên gọi trực tiếp địa chỉ IP/Port của Service?

**Service Discovery** là cơ chế cho phép các service tự động "đăng ký" (register) thông tin của mình (tên service, IP, port, trạng thái health) vào một registry trung tâm — ở đây là **Eureka Server** — ngay khi khởi động, và định kỳ gửi heartbeat để xác nhận vẫn còn sống. Khi một service (hoặc Gateway) cần gọi sang service khác, nó không cần biết địa chỉ cụ thể; nó chỉ cần hỏi Eureka bằng **tên logic của service** (Service ID, ví dụ `order-service`), Eureka sẽ trả về danh sách các instance đang UP để gọi tới.

**Lý do Gateway không nên hard-code IP/Port:**

1. **IP/Port có thể thay đổi liên tục.** Trong môi trường container/cloud (Docker, Kubernetes), mỗi lần container restart, deploy lại, hoặc scale, service có thể được cấp một IP mới hoàn toàn. Nếu Gateway cấu hình cứng IP, chỉ cần 1 lần restart là toàn bộ route bị gãy.
2. **Không hỗ trợ chạy nhiều instance (scale ngang).** Nếu có 3 instance của `order-service` chạy song song ở 3 IP khác nhau, Gateway không thể "hard-code" cùng lúc 3 địa chỉ và tự chia tải hợp lý — trong khi cơ chế `lb://order-service` (load balancer + Eureka) tự động biết có bao nhiêu instance và phân phối request đều cho chúng.
3. **Tách rời (decoupling) cấu hình khỏi hạ tầng vật lý.** Gateway chỉ cần quan tâm "tên nghiệp vụ" của service, còn việc service đó nằm ở đâu, có bao nhiêu bản sao là trách nhiệm của tầng hạ tầng/Eureka. Điều này giúp source code Gateway không bao giờ phải sửa khi hạ tầng thay đổi.
4. **Tự động loại bỏ instance chết (health check).** Nếu một instance của `order-service` bị crash mà không kịp cập nhật, Eureka sẽ tự động loại nó ra khỏi danh sách sau vài chu kỳ heartbeat bị miss, tránh việc Gateway forward request tới một địa chỉ đã chết.

### Câu 2: Nếu số lượng request tăng đột biến, làm gì để mở rộng (Scale) Order Service mà không thay đổi cấu hình Gateway?

Nhờ có Service Discovery, việc scale **hoàn toàn không cần đụng vào cấu hình của Gateway**, vì Gateway đang route theo `uri: lb://order-service` (tên logic) chứ không phải địa chỉ cụ thể. Cách scale:

1. **Chạy thêm nhiều instance của `order-service`** trên các cổng khác nhau (hoặc trên các máy/container khác), ví dụ start thêm bản sao ở port 8083, 8084... Mỗi instance khi khởi động sẽ tự động đăng ký vào Eureka dưới cùng một `spring.application.name: order-service`.
2. Eureka sẽ tự cập nhật danh sách gồm nhiều instance cùng tên `order-service`.
3. `Spring Cloud LoadBalancer` (RoundRobinLoadBalancer) ở phía Gateway sẽ **tự động lấy danh sách instance mới này** và luân phiên (round-robin) phân phối request cho tất cả các instance đang UP — không cần sửa route, không cần restart Gateway, không cần biết IP mới.
4. Trong môi trường thực tế (Docker/Kubernetes), việc này còn có thể tự động hoá bằng **Horizontal Pod Autoscaler / Docker Swarm replicas** dựa theo CPU/số request, việc scale diễn ra hoàn toàn tự động mà không ai phải can thiệp thủ công.

→ Đây chính là điểm mạnh cốt lõi của kiến trúc microservices kết hợp Service Discovery: **scale ngang (horizontal scaling) trong suốt (transparent)** với tầng Gateway.

### Câu 3: So sánh ưu/nhược điểm giao tiếp OpenFeign (đồng bộ) so với Kafka (bất đồng bộ)

| Tiêu chí | OpenFeign (Đồng bộ - Sync) | Kafka (Bất đồng bộ - Async) |
|---|---|---|
| **Cơ chế** | Order Service gọi trực tiếp HTTP API của Inventory Service và **chờ (block)** cho tới khi có response | Order Service gửi 1 event vào topic Kafka, không chờ; Inventory Service tự lắng nghe, xử lý rồi publish event phản hồi |
| **Độ trễ (latency)** | Thấp hơn nếu Inventory Service phản hồi nhanh, vì kết quả có ngay trong cùng 1 request/response | Có độ trễ nhất định do phải đi qua broker, và Order Service phải xử lý theo kiểu "chờ event trả về" (phức tạp hơn để lấy kết quả ngay) |
| **Tính liên kết (coupling)** | Coupling chặt hơn: Order Service phải biết Inventory Service đang tồn tại và phải UP tại thời điểm gọi | Coupling lỏng: Order Service không cần biết Inventory Service có đang chạy hay không, chỉ cần Kafka broker hoạt động |
| **Khả năng chịu lỗi (resilience)** | Nếu Inventory Service down → Feign gọi lỗi (timeout/503) ngay lập tức, ảnh hưởng trực tiếp tới luồng đặt hàng, cần cơ chế Retry/Circuit Breaker (Resilience4j) đi kèm | Nếu Inventory Service down tạm thời, event vẫn nằm trong Kafka topic, khi Inventory Service sống lại sẽ tự xử lý tiếp — không mất dữ liệu, hệ thống "tự phục hồi" tốt hơn |
| **Độ phức tạp triển khai** | Đơn giản, dễ code, dễ debug (giống gọi REST API bình thường) | Phức tạp hơn: cần thêm hạ tầng Kafka broker, xử lý producer/consumer, đảm bảo thứ tự message, xử lý idempotency, khó debug/trace hơn |
| **Phù hợp với nghiệp vụ nào** | Phù hợp khi cần biết **kết quả ngay lập tức** để quyết định bước tiếp theo trong cùng 1 request (ví dụ: phải biết tồn kho đủ hay không để trả response cho client ngay) | Phù hợp với các tác vụ **không cần phản hồi ngay**, có thể xử lý nền (ví dụ: gửi email xác nhận, trừ kho không cần client chờ, ghi log, thống kê) |
| **Khả năng mở rộng khi traffic lớn** | Mỗi request tạo 1 kết nối đồng bộ, khi traffic tăng cao dễ gây nghẽn (nhiều thread chờ) | Kafka có khả năng buffer, xử lý bất đồng bộ với throughput rất cao, chịu tải tốt hơn khi traffic tăng đột biến |

**Kết luận cho bài toán này:** Vì nghiệp vụ đặt hàng (`POST /api/orders`) cần biết ngay tồn kho có đủ hay không để quyết định tạo đơn thành công hay từ chối trong cùng 1 response trả về client, **OpenFeign (đồng bộ)** là lựa chọn phù hợp và đơn giản hơn cho bài toán kiểm tra tồn kho tức thời. **Kafka** sẽ phù hợp hơn nếu mở rộng thêm các luồng không cần phản hồi ngay lập tức, ví dụ: sau khi đơn hàng được tạo thành công, bắn event `OrderCreated` để các service khác (thông báo, thống kê, log) xử lý bất đồng bộ mà không làm chậm luồng chính.