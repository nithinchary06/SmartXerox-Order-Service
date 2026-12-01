# SmartXerox Order Service API

Base URL: http://localhost:8084/api/v1/orders

- POST / — create order; shop/document/pricing validated server-side
- GET /{orderId} — order tracking using X-Order-Access-Token
- PATCH /{orderId}/payment — admin/service-key payment-state update
- PATCH /{orderId}/status — admin/service-key order-state update
- GET /shop/{shopId} — list shop orders; admin key required
- GET /health — public health endpoint
