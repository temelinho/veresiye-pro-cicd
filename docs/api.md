# REST API

Kurallar [requirements.md](requirements.md) dosyasındadır; bu belge isteklerin ve yanıtların biçimini anlatır.

- `/health` dışındaki her istek HTTP Basic ile kullanıcı adı ve parola ister.
- Kullanıcının rolü isteğe yetmiyorsa `403` döner (`FORBIDDEN`).
- Gövdeler JSON nesnesidir ve UTF-8'dir.
- Tutarlar metin (`"1.250,50"`) veya sayı (`1250.5`) olarak gönderilir, yanıtta sayı olarak döner.

## Uç noktalar

| Metot | Yol | Gövde | Başarılı yanıt |
|---|---|---|---|
| GET | `/health` | - | `200` durum |
| GET | `/api/customers?q=metin` | - | `200` müşteri dizisi; `q` isteğe bağlı |
| POST | `/api/customers` | müşteri | `201` müşteri |
| GET | `/api/customers/{id}` | - | `200` müşteri |
| PUT | `/api/customers/{id}` | müşteri | `200` müşteri |
| DELETE | `/api/customers/{id}` | - | `204` gövdesiz |
| GET | `/api/customers/{id}/entries` | - | `200` hareket dizisi |
| POST | `/api/customers/{id}/entries` | hareket | `201` `{entry, balance}` |
| POST | `/api/customers/{id}/entries/{entryId}/cancel` | - | `200` `{entry, balance}` |
| GET | `/api/summary` | - | `200` `{totalReceivable, debtorCount, customerCount}` |
| GET | `/api/shop` | - | `200` dükkân; kaydedilmemişse alanlar `null` |
| PUT | `/api/shop` | dükkân | `200` dükkân |
| GET | `/api/reminder-template` | - | `200` `{subject, body}` |
| PUT | `/api/reminder-template` | `{subject, body}` | `200` `{subject, body}` |
| GET | `/api/customers/{id}/reminder-draft` | - | `200` `{to, subject, body}` |
| GET | `/api/customers/{id}/reminders` | - | `200` hatırlatma dizisi |
| POST | `/api/customers/{id}/reminders` | `{subject, body}` | `201` hatırlatma |
| GET | `/api/categories` | - | `200` kategori dizisi `{id, name}` |
| POST | `/api/categories` | `{name}` | `201` kategori |
| DELETE | `/api/categories/{id}` | - | `204` gövdesiz |
| GET | `/api/products?q=metin` | - | `200` ürün dizisi; `q` isteğe bağlı |
| POST | `/api/products` | ürün | `201` ürün |
| GET | `/api/products/{id}` | - | `200` ürün |
| PUT | `/api/products/{id}` | ürün | `200` ürün |
| GET | `/api/products/{id}/stock` | - | `200` stok hareketi dizisi |
| POST | `/api/products/{id}/stock` | stok | `201` ürün |
| GET | `/api/customers/{id}/sales` | - | `200` satış dizisi |
| POST | `/api/customers/{id}/sales` | satış | `201` satış |
| GET | `/api/sales/{id}` | - | `200` satış |
| GET | `/api/promises` | - | `200` açık ödeme sözleri |
| POST | `/api/promises/{id}/close` | `{status}`: `KEPT` veya `CANCELLED` | `200` ödeme sözü |
| GET | `/api/customers/{id}/promises` | - | `200` ödeme sözü dizisi |
| POST | `/api/customers/{id}/promises` | ödeme sözü | `201` ödeme sözü |
| GET | `/api/audit-log` | - | `200` en yeni 100 işlem |
| GET | `/api/login-log` | - | `200` en yeni 100 giriş denemesi |
| GET | `/api/me` | - | `200` giriş yapan kullanıcı ve `permissions` dizisi |
| GET | `/api/users` | - | `200` kullanıcı dizisi |
| POST | `/api/users` | yeni kullanıcı | `201` kullanıcı |
| PUT | `/api/users/{id}` | kullanıcı | `200` kullanıcı |

## İstek gövdeleri

| Gövde | Alanlar |
|---|---|
| müşteri | `fullName` (zorunlu), `phone`, `email`, `creditLimit` |
| hareket | `type` (`DEBT` veya `PAYMENT`, zorunlu), `amount` (zorunlu), `description` |
| dükkân | `shopName` (zorunlu), `ownerName` (zorunlu), `phone`, `email` |
| ürün | `name`, `categoryId`, `price`; hepsi zorunlu. Değiştirirken `active` (`true` veya `false`) da zorunlu |
| stok | `type` (`IN` giriş, `OUT` çıkış), `quantity`; ikisi de zorunlu |
| satış | `items`: `{productId, quantity}` dizisi, zorunlu |
| ödeme sözü | `dueDate` (`2027-01-15` biçiminde), `amount`; ikisi de zorunlu |
| yeni kullanıcı | `username`, `fullName`, `password`, `role` (`ADMIN`, `OWNER` veya `CASHIER`); hepsi zorunlu |
| kullanıcı | `fullName`, `role`, `active` (`true` veya `false`); hepsi zorunlu. `password` gönderilmezse değişmez |

## Yanıtlar

Müşteri:

```json
{"id": 1, "fullName": "Ayşe Yılmaz", "phone": "05321112233", "email": null, "creditLimit": 2000.00,
 "balance": 250.75, "remainingLimit": 1749.25, "createdAt": "2026-12-17T12:30:00"}
```

`remainingLimit`, limitsiz müşteride `null` döner.

Hareket (`cancelledAt`, iptal edilmemişse `null`):

```json
{"id": 5, "customerId": 1, "type": "DEBT", "amount": 450.75, "description": "Market",
 "createdAt": "2026-12-17T12:30:00", "cancelledAt": null}
```

Hatırlatma (`simulated`, gerçekte mail gönderilmediyse `true`):

```json
{"id": 2, "customerId": 1, "email": "ayse@example.com", "subject": "Borcunuz", "body": "Sayın Ayşe Yılmaz, ...",
 "sentAt": "2026-12-17T12:30:00", "simulated": true}
```

Ürün:

```json
{"id": 2, "name": "Süt 1 L", "category": {"id": 1, "name": "Gıda"}, "price": 42.50, "stock": 24, "active": true}
```

Satış (`cancelled`, borç hareketi iptal edildiyse `true`):

```json
{"id": 1, "customerId": 1, "entryId": 4, "soldBy": "kasa1", "createdAt": "2027-01-02T12:30:00", "cancelled": false,
 "total": 85.00, "items": [{"productId": 2, "productName": "Süt 1 L", "quantity": 2, "unitPrice": 42.50}]}
```

Stok hareketi (`type`: `IN`, `OUT`, `SALE` veya `SALE_CANCEL`; çıkışta `quantity` eksidir):

```json
{"id": 4, "type": "SALE", "quantity": -2, "createdAt": "2027-01-02T12:30:00"}
```

Ödeme sözü (`status`: `OPEN`, `KEPT` veya `CANCELLED`; `overdue`, açık sözün günü geçtiyse `true`):

```json
{"id": 1, "customerId": 1, "customerName": "Ayşe Yılmaz", "dueDate": "2027-01-15", "amount": 250.00,
 "status": "OPEN", "overdue": false, "createdAt": "2027-01-02T12:30:00"}
```

Kullanıcı:

```json
{"id": 2, "username": "kasa1", "fullName": "Veli Kaya", "role": "CASHIER", "active": true,
 "createdAt": "2027-01-02T12:30:00"}
```

İşlem kaydı (`action` gereken yetkidir; `detail` API isteklerinde `null` olur):

```json
{"id": 3, "username": "kasa1", "action": "ENTRY_ADD", "request": "POST /customers/entries customerId=2",
 "detail": "Veresiye yazıldı: 12,00 ₺", "createdAt": "2027-01-02T12:30:00"}
```

Giriş denemesi (`username`, kayıtlı bir kullanıcı adı değilse `null`; `api`, giriş sayfasındansa `false`):

```json
{"id": 5, "username": "kasa1", "api": false, "success": false, "createdAt": "2027-01-02T12:30:00"}
```

## Hatalar

```json
{"error": "VALIDATION_ERROR", "message": "Tutar sıfırdan büyük olmalı", "field": "amount"}
```

`field` yalnızca alan hatalarında bulunur.

| Durum | Kodlar |
|---|---|
| `400` | `VALIDATION_ERROR`, `INVALID_JSON`, `INVALID_ID` |
| `401` | `UNAUTHORIZED` |
| `403` | `CROSS_SITE_REQUEST`, `FORBIDDEN` |
| `404` | `NOT_FOUND` |
| `405` | `METHOD_NOT_ALLOWED`; izin verilenler `Allow` başlığındadır |
| `409` | İş kuralı ihlali: `DUPLICATE_PHONE`, `NO_DEBT`, `PAYMENT_EXCEEDS_DEBT`, `CREDIT_LIMIT_EXCEEDED`, `BALANCE_NOT_ZERO`, `ALREADY_CANCELLED`, `CANCEL_EXCEEDS_BALANCE`, `NO_EMAIL`, `ALREADY_SENT_TODAY`, `NO_SHOP_PROFILE`, `DUPLICATE_USERNAME`, `OWN_ACCOUNT`, `DUPLICATE_PRODUCT`, `DUPLICATE_CATEGORY`, `CATEGORY_NOT_EMPTY`, `INSUFFICIENT_STOCK`, `PRODUCT_INACTIVE`, `PROMISE_EXCEEDS_DEBT`, `OPEN_PROMISE_EXISTS`, `PROMISE_CLOSED` |
| `500` | `INTERNAL_ERROR`: beklenmeyen hata, her zaman uygulama hatasıdır |
| `502` | `MAIL_FAILED` |
