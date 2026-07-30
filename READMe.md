# Hệ thống Microservices: Order & Inventory

## 1. Sơ đồ kiến trúc

```
                         ┌─────────────────────┐
                         │   Eureka Server      │
                         │   (localhost:8761)   │
                         └──────────▲───────────┘
                    đăng ký/heartbeat│ tra cứu danh bạ
                    ┌───────────────┼───────────────────┐
                    │               │                   │
          ┌─────────▼───────┐       │        ┌──────────▼─────────┐
          │  Order Service  │       │        │  Inventory Service │
          │   (port 8081)   │◄──────┴───────►│    (port 8082)     │
          │    order_db     │  OpenFeign     │    inventory_db     │
          └─────────▲───────┘  (qua Service ID) └───────▲──────────┘
                    │                                    │
                    └───────────────┬────────────────────┘
                                     │
                     ┌───────────────▼────────────┐
        request      │        API Gateway         │
   Client ─────────► │        (port 8080)         │
                     │  /api/orders/**    -> lb://order-service
                     │  /api/inventory/** -> lb://inventory-service
                     │  Global Filter (log request)
                     └────────────────────────────┘
```

Luồng đặt hàng: Client -> API Gateway (8080) -> Order Service (8081) -> Feign gọi sang Inventory Service (8082) kiểm tra tồn kho -> trả kết quả về client.

## 2. Trả lời câu hỏi phân tích

**Câu 1: Service Discovery là gì? Vì sao Gateway không nên gọi thẳng IP/Port?**

Service Discovery là cơ chế mỗi service tự đăng ký thông tin (tên, IP, port) vào Eureka Server khi khởi động, và định kỳ gửi heartbeat để xác nhận còn hoạt động. Nơi cần gọi sang service khác chỉ cần biết tên service (Service ID), Eureka sẽ trả về địa chỉ instance đang chạy.

Gateway không nên hard-code IP/Port vì:
- IP/Port có thể đổi bất cứ lúc nào khi container restart hoặc deploy lại.
- Không hỗ trợ chạy nhiều instance song song để chia tải.
- Gateway phải sửa cấu hình mỗi khi hạ tầng thay đổi, gây khó bảo trì.
- Không tự loại được instance đã chết, dễ forward nhầm request tới địa chỉ không còn hoạt động.

**Câu 2: Nếu request tăng đột biến, làm sao scale Order Service mà không sửa Gateway?**

Do Gateway route theo tên logic `lb://order-service` chứ không phải địa chỉ cụ thể, việc scale gồm các bước:
1. Chạy thêm các instance mới của Order Service (cổng khác hoặc container khác), giữ nguyên `spring.application.name: order-service`.
2. Các instance mới tự đăng ký vào Eureka dưới cùng tên service.
3. Spring Cloud LoadBalancer ở Gateway tự nhận danh sách instance mới và phân phối request theo round-robin, không cần sửa route hay restart Gateway.
4. Trong môi trường thực tế có thể tự động hóa bằng Horizontal Pod Autoscaler (Kubernetes) hoặc scale replicas (Docker Swarm).

**Câu 3: So sánh OpenFeign (đồng bộ) và Kafka (bất đồng bộ)**

| Tiêu chí     | OpenFeign (đồng bộ)                                  | Kafka (bất đồng bộ) |
|--------------|------------------------------------------------------|---|
| Cơ chế       | Gọi HTTP trực tiếp, chờ response                     | Gửi event vào topic, không chờ |
| Độ trễ       | Thấp nếu bên nhận phản hồi nhanh                     | Có độ trễ qua broker |
| Độ phụ thuộc | Phải đảm bảo service còn lại đang mở                 | Lỏng, chỉ cần broker hoạt động |
| Chịu lỗi     | Service down thì lỗi ngay, cần Retry/Circuit Breaker | Service down tạm thời không mất dữ liệu, tự xử lý khi phục hồi |
| Độ phức tạp  | Đơn giản, dễ debug                                   | Cần hạ tầng Kafka, xử lý producer/consumer phức tạp hơn |
| Phù hợp      | Cần biết kết quả ngay trong request                  | Tác vụ không cần phản hồi tức thì (log, thông báo...) |

**Kết luận:** API `POST /api/orders` cần biết ngay tồn kho có đủ hay không để trả kết quả cho client, nên chọn OpenFeign (đồng bộ) là phù hợp. Kafka sẽ hữu ích hơn nếu mở rộng thêm các tác vụ nền không yêu cầu phản hồi tức thời (ví dụ event `OrderCreated` cho service thông báo, thống kê).