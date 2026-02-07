# Banking Transfer Service - API Documentation

## Base URL
```
http://localhost:8080/banking-transfer-service/rest/api/v1
```

---

## Endpoints

### 1. Health Check

Check service availability and status.

**Endpoint:** `GET /transfers/health`

**Response:**
```json
{
  "status": "UP",
  "service": "Fund Transfer Service",
  "timestamp": "Tue Feb 03 10:30:45 UTC 2024"
}
```

**Status Code:** `200 OK`

---

### 2. Initiate Fund Transfer

Create a new fund transfer between accounts.

**Endpoint:** `POST /transfers`

**Request Headers:**
```
Content-Type: application/json
```

**Request Body:**
```json
{
  "fromAccountNumber": "ACC1001",
  "toAccountNumber": "ACC1002",
  "amount": 1000.00,
  "currency": "USD",
  "transferType": "INTERNAL",
  "description": "Payment for services",
  "initiatedBy": "john.doe"
}
```

**Request Fields:**

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| fromAccountNumber | String | Yes | Source account number (max 20 chars) |
| toAccountNumber | String | Yes | Destination account number (max 20 chars) |
| amount | Decimal | Yes | Transfer amount (> 0) |
| currency | String | Yes | Currency code (3 chars, e.g., USD) |
| transferType | Enum | Yes | INTERNAL, DOMESTIC, INTERNATIONAL, WIRE |
| description | String | No | Transfer description (max 500 chars) |
| initiatedBy | String | Yes | Username who initiated transfer (max 100 chars) |

**Response:**
```json
{
  "transferId": 1,
  "referenceNumber": "TXN1706912345ABC123DE",
  "fromAccountNumber": "ACC1001",
  "toAccountNumber": "ACC1002",
  "amount": 1000.00,
  "currency": "USD",
  "transferType": "INTERNAL",
  "status": "COMPLETED",
  "description": "Payment for services",
  "initiatedBy": "john.doe",
  "createdAt": "2024-02-03T10:30:45.123Z",
  "completedAt": "2024-02-03T10:30:45.567Z",
  "failureReason": null
}
```

**Status Codes:**
- `201 Created` - Transfer successful
- `400 Bad Request` - Invalid request or insufficient funds
- `404 Not Found` - Account not found
- `500 Internal Server Error` - Server error

**Transfer Statuses:**
- `PENDING` - Transfer initiated but not processed
- `IN_PROGRESS` - Transfer being processed
- `COMPLETED` - Transfer successful
- `FAILED` - Transfer failed
- `REVERSED` - Transfer reversed

---

### 3. Get Transfer by Reference Number

Retrieve transfer details using reference number.

**Endpoint:** `GET /transfers/{referenceNumber}`

**Path Parameters:**

| Parameter | Type | Description |
|-----------|------|-------------|
| referenceNumber | String | Unique transfer reference number |

**Example:**
```
GET /transfers/TXN1706912345ABC123DE
```

**Response:**
```json
{
  "transferId": 1,
  "referenceNumber": "TXN1706912345ABC123DE",
  "fromAccountNumber": "ACC1001",
  "toAccountNumber": "ACC1002",
  "amount": 1000.00,
  "currency": "USD",
  "transferType": "INTERNAL",
  "status": "COMPLETED",
  "description": "Payment for services",
  "initiatedBy": "john.doe",
  "createdAt": "2024-02-03T10:30:45.123Z",
  "completedAt": "2024-02-03T10:30:45.567Z",
  "failureReason": null
}
```

**Status Codes:**
- `200 OK` - Transfer found
- `404 Not Found` - Transfer not found
- `500 Internal Server Error` - Server error

---

### 4. Get Transfer History

Retrieve transfer history for an account.

**Endpoint:** `GET /transfers/history/{accountNumber}`

**Path Parameters:**

| Parameter | Type | Description |
|-----------|------|-------------|
| accountNumber | String | Account number |

**Query Parameters:**

| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| limit | Integer | 10 | Maximum number of transfers to return |

**Example:**
```
GET /transfers/history/ACC1001?limit=20
```

**Response:**
```json
{
  "accountNumber": "ACC1001",
  "count": 3,
  "transfers": [
    {
      "transferId": 3,
      "referenceNumber": "TXN1706912347XYZ789GH",
      "fromAccountNumber": "ACC1001",
      "toAccountNumber": "ACC1003",
      "amount": 250.00,
      "currency": "USD",
      "transferType": "INTERNAL",
      "status": "COMPLETED",
      "description": "Utility payment",
      "initiatedBy": "john.doe",
      "createdAt": "2024-02-03T14:15:30.000Z",
      "completedAt": "2024-02-03T14:15:30.234Z",
      "failureReason": null
    },
    {
      "transferId": 1,
      "referenceNumber": "TXN1706912345ABC123DE",
      "fromAccountNumber": "ACC1001",
      "toAccountNumber": "ACC1002",
      "amount": 1000.00,
      "currency": "USD",
      "transferType": "INTERNAL",
      "status": "COMPLETED",
      "description": "Payment for services",
      "initiatedBy": "john.doe",
      "createdAt": "2024-02-03T10:30:45.123Z",
      "completedAt": "2024-02-03T10:30:45.567Z",
      "failureReason": null
    }
  ]
}
```

**Status Codes:**
- `200 OK` - Success
- `500 Internal Server Error` - Server error

---

### 5. Get Pending Transfers

Retrieve all pending transfers across all accounts.

**Endpoint:** `GET /transfers/pending`

**Response:**
```json
{
  "count": 2,
  "transfers": [
    {
      "transferId": 5,
      "referenceNumber": "TXN1706912350DEF456IJ",
      "fromAccountNumber": "ACC1004",
      "toAccountNumber": "ACC1005",
      "amount": 500.00,
      "currency": "USD",
      "transferType": "DOMESTIC",
      "status": "PENDING",
      "description": "Scheduled payment",
      "initiatedBy": "alice.williams",
      "createdAt": "2024-02-03T16:00:00.000Z",
      "completedAt": null,
      "failureReason": null
    }
  ]
}
```

**Status Codes:**
- `200 OK` - Success
- `500 Internal Server Error` - Server error

---

## Error Responses

All endpoints return error responses in the following format:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Insufficient funds in account ACC1001. Available: 500.00, Required: 1000.00",
  "timestamp": "2024-02-03T10:30:45.123Z"
}
```

**Common Error Messages:**

| Error | Status | Description |
|-------|--------|-------------|
| Account not found | 404 | Source or destination account doesn't exist |
| Insufficient funds | 400 | Source account has insufficient balance |
| Invalid amount | 400 | Transfer amount is zero or negative |
| Same account transfer | 400 | Attempting to transfer to the same account |
| Account not active | 400 | Account status is not ACTIVE |
| Transfer not found | 404 | Transfer reference number doesn't exist |
| Internal server error | 500 | Unexpected server error |

---

## Data Models

### TransferRequest

```typescript
{
  fromAccountNumber: string,    // Required, 1-20 chars
  toAccountNumber: string,      // Required, 1-20 chars
  amount: decimal,              // Required, > 0
  currency: string,             // Required, exactly 3 chars
  transferType: TransferType,   // Required, enum
  description: string,          // Optional, max 500 chars
  initiatedBy: string           // Required, 1-100 chars
}
```

### TransferResponse

```typescript
{
  transferId: long,
  referenceNumber: string,
  fromAccountNumber: string,
  toAccountNumber: string,
  amount: decimal,
  currency: string,
  transferType: TransferType,
  status: TransferStatus,
  description: string,
  initiatedBy: string,
  createdAt: datetime,
  completedAt: datetime,
  failureReason: string
}
```

### Enumerations

**TransferType:**
- `INTERNAL` - Within same bank
- `DOMESTIC` - To different bank in same country
- `INTERNATIONAL` - Cross-border transfer
- `WIRE` - Wire transfer

**TransferStatus:**
- `PENDING` - Transfer initiated
- `IN_PROGRESS` - Being processed
- `COMPLETED` - Successfully completed
- `FAILED` - Failed
- `REVERSED` - Reversed

**AccountType:**
- `SAVINGS`
- `CHECKING`
- `BUSINESS`
- `MONEY_MARKET`

**AccountStatus:**
- `ACTIVE`
- `INACTIVE`
- `FROZEN`
- `CLOSED`

---

## Async Notifications (JMS)

After a successful transfer, the system sends asynchronous notifications via JMS queue:

**Queue Name:** `TransferNotificationQueue`  
**JNDI:** `java:/jms/queue/TransferNotificationQueue`

**Notification Types:**
- `EMAIL` - Email notification
- `SMS` - SMS notification
- `PUSH` - Push notification

**Notification Message:**
```json
{
  "referenceNumber": "TXN1706912345ABC123DE",
  "fromAccountNumber": "ACC1001",
  "toAccountNumber": "ACC1002",
  "amount": 1000.00,
  "currency": "USD",
  "status": "COMPLETED",
  "customerEmail": "john.doe@bank.com",
  "customerPhone": "+1234567890",
  "timestamp": "2024-02-03T10:30:45.567Z",
  "notificationType": "EMAIL"
}
```

---

## Rate Limiting

Currently no rate limiting is implemented. For production:
- Recommended: 100 requests/minute per IP
- Implement using Spring AOP or API Gateway

---

## Authentication

Currently no authentication is required. For production:
- Implement OAuth 2.0 / JWT
- Use Spring Security
- Add role-based access control

---

## Best Practices

1. **Idempotency**: Use reference number to check for duplicate transfers
2. **Validation**: Validate all inputs on client side before sending
3. **Error Handling**: Always check status codes and handle errors gracefully
4. **Retries**: Implement exponential backoff for failed requests
5. **Logging**: Log all transfer operations with reference numbers
6. **Monitoring**: Monitor transfer success/failure rates

---

## Sample cURL Commands

**Initiate Transfer:**
```bash
curl -X POST http://localhost:8080/banking-transfer-service/rest/api/v1/transfers \
  -H "Content-Type: application/json" \
  -d '{
    "fromAccountNumber": "ACC1001",
    "toAccountNumber": "ACC1002",
    "amount": 500.00,
    "currency": "USD",
    "transferType": "INTERNAL",
    "description": "Test transfer",
    "initiatedBy": "admin"
  }'
```

**Get Transfer:**
```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/TXN1706912345ABC123DE
```

**Get History:**
```bash
curl http://localhost:8080/banking-transfer-service/rest/api/v1/transfers/history/ACC1001?limit=10
```

---

For Postman collection, import: `Banking-Transfer-Service-API.postman_collection.json`
