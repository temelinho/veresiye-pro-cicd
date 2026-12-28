-- Veresiye Pro veritabanı şeması (H2)
CREATE TABLE IF NOT EXISTS customer (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name    VARCHAR(100)  NOT NULL,
    phone        VARCHAR(11)   UNIQUE,
    email        VARCHAR(254),
    credit_limit DECIMAL(12,2) NOT NULL DEFAULT 0 CHECK (credit_limit >= 0),
    created_at   TIMESTAMP     NOT NULL
);

CREATE TABLE IF NOT EXISTS ledger_entry (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT        NOT NULL,
    entry_type  VARCHAR(10)   NOT NULL CHECK (entry_type IN ('DEBT', 'PAYMENT')),
    amount      DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    description VARCHAR(200),
    created_at  TIMESTAMP     NOT NULL,
    cancelled_at TIMESTAMP,
    CONSTRAINT fk_entry_customer FOREIGN KEY (customer_id) REFERENCES customer (id)
);

-- Tek dükkân olduğu için tabloda en fazla bir satır (id = 1) bulunur
CREATE TABLE IF NOT EXISTS shop_profile (
    id         INT          PRIMARY KEY CHECK (id = 1),
    shop_name  VARCHAR(100) NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    phone      VARCHAR(11),
    email      VARCHAR(254)
);

-- Dükkân sahibinin hatırlatma metni, en fazla bir satır (id = 1)
CREATE TABLE IF NOT EXISTS reminder_template (
    id      INT           PRIMARY KEY CHECK (id = 1),
    subject VARCHAR(150)  NOT NULL,
    body    VARCHAR(2000) NOT NULL
);

-- Gönderilmiş hatırlatmalar, müşteri silinince onunla birlikte silinir
CREATE TABLE IF NOT EXISTS reminder (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT        NOT NULL,
    email       VARCHAR(254)  NOT NULL,
    subject     VARCHAR(150)  NOT NULL,
    body        VARCHAR(2000) NOT NULL,
    sent_at     TIMESTAMP     NOT NULL,
    simulated   BOOLEAN       NOT NULL,
    CONSTRAINT fk_reminder_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE
);

-- Bu sütunlardan önce oluşturulmuş veritabanları için
ALTER TABLE customer ADD COLUMN IF NOT EXISTS email VARCHAR(254);
ALTER TABLE ledger_entry ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_entry_customer ON ledger_entry (customer_id);
