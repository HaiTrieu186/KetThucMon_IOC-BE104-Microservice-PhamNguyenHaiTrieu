# Bài kiểm tra Microservices - Order & Inventory

## Kiến trúc hệ thống

```
                    Eureka Server (8761)
                    /          |          \
            đăng ký/     tra danh bạ    đăng ký/
            heartbeat        |         heartbeat
                /             |             \
      Order Service      API Gateway    Inventory Service
      (8081, order_db)   (8080)         (8082, inventory_db)
            \                                  /
             \-------- OpenFeign gọi qua --------/
                      Service ID (order-service,
                        inventory-service)
```

Client gọi vào Gateway (8080) -> Gateway route theo path (/api/orders/** và /api/inventory/**) sang 2 service -> khi tạo order thì Order Service gọi Feign sang Inventory Service để check tồn kho trước -> trả kết quả về client.

Gateway có 1 Global Filter để log lại Time, Method, URI của mỗi request đi qua.

## Câu 1: Service Discovery là gì, sao Gateway không nên gọi thẳng IP:Port

Service Discovery đơn giản là mỗi service tự đăng ký vào Eureka lúc start (tên, ip, port), rồi cứ tầm 30s gửi heartbeat để báo còn sống. Muốn gọi service khác thì chỉ cần biết tên (service-id) là Eureka trả về địa chỉ đang chạy, không cần biết IP thật.

Nếu Gateway ghi cứng IP thì:
- Container restart là đổi IP, config cũ hỏng ngay.
- Chạy nhiều bản (instance) của 1 service thì không biết ghi IP nào, còn dùng tên service qua Eureka thì tự load balance được hết.
- Hạ tầng đổi là phải sửa code Gateway, bất tiện.
- Instance chết mà Gateway không biết, cứ forward request vào chỗ chết -> lỗi cho client.

## Câu 2: Traffic tăng đột biến thì scale Order Service sao mà không sửa Gateway

Gateway đang route bằng tên service (lb://order-service) chứ không phải IP nên không cần đụng gì tới Gateway hết:

1. Start thêm vài bản Order Service ở port khác (8083, 8084,...), giữ nguyên application name là order-service.
2. Mấy bản mới tự đăng ký vào Eureka, gộp chung danh sách với bản cũ.
3. Load balancer ở Gateway tự thấy danh sách mới và chia request cho tất cả các bản đang chạy, không cần sửa config hay restart Gateway.

Nói chung cứ chạy thêm instance, đặt tên service giống nhau là Gateway tự nhận và chia tải, không phải đụng gì tới cấu hình cũ.

## Câu 3: OpenFeign (đồng bộ) vs Kafka (bất đồng bộ)

| Tiêu chí | OpenFeign (đồng bộ) | Kafka (bất đồng bộ) |
|---|---|---|
| Cách hoạt động | Order gọi thẳng HTTP sang Inventory, chờ trả lời mới đi tiếp | Order bắn event vào Kafka rồi thôi, không chờ, Inventory tự nghe rồi xử lý sau |
| Tốc độ | Nhanh, có kết quả ngay trong request | Có độ trễ vì phải qua trung gian |
| Phụ thuộc nhau | Chặt, Inventory phải đang chạy thì Order mới gọi được | Lỏng hơn, Order không cần biết Inventory có sống hay không |
| Lỗi khi service down | Inventory down là Order lỗi/timeout luôn | Inventory down tạm thì event vẫn còn trong hàng đợi, lúc sống lại xử lý tiếp, không mất |
| Độ khó khi làm | Đơn giản, giống gọi API bình thường | Phức tạp hơn, phải setup thêm hàng đợi, code 2 chiều gửi-nhận |

Bài này lúc tạo order cần biết ngay tồn kho đủ hay không để trả lời client luôn trong 1 lần gọi, nên dùng Feign hợp lý hơn. Kafka sẽ hợp hơn cho mấy việc không cần trả lời ngay kiểu gửi thông báo, ghi log sau khi order tạo xong.