# SmartXerox Order Service API

Base URL: `http://localhost:8084/api/v1/orders`

## Create order
`POST /` — public; backend checks Shop availability, Document status, and obtains the price quote from Pricing Service.

Request:
```json
{
  "shopId": "00000000-0000-0000-0000-000000000001",
  "documentId": "00000000-0000-0000-0000-000000000002",
  "selectedPageCount": 6,
  "copies": 2,
  "paperSize": "A4",
  "sides": "DUPLEX",
  "color": false,
  "customerPhone": "+919876543210"
}
```

The service rejects closed shops, non-clean documents, invalid page selections, and inconsistent pricing quotes. It stores a quote snapshot and returns a one-time tracking access token.

## Tracking
`GET /{orderId}` — requires `X-Order-Access-Token` from the create-order response.

## Payment state (temporary service-level control)
`PATCH /{orderId}/payment` — requires `X-Order-Admin-Key`.

```json
{"status":"VERIFIED"}
```
Payment states: PENDING, VERIFIED, FAILED, REFUND_PENDING, REFUNDED. VERIFIED transitions an awaiting order to PAID. Refund completion is permitted only after the order is cancelled or failed.

## Order state
`PATCH /{orderId}/status` — requires `X-Order-Admin-Key`.

```json
{"status":"QUEUED"}
```
Lifecycle: AWAITING_PAYMENT → PAID → QUEUED → PRINTING → READY_FOR_PICKUP → COMPLETED. Cancellation/failure paths require refund initiation for paid orders.

## Internal order lookup
`GET /internal/{orderId}` — requires `X-Order-Admin-Key`; service-to-service only.

## Shop orders
`GET /shop/{shopId}` — requires admin key.

## Health
`GET /health` — public.

## Security
Order tracking tokens are randomly generated, returned only at order creation, and stored as SHA-256 hashes. Admin operations use a service-level key for the initial implementation; individual shopkeeper authentication and real payment gateway integration are future stages.
