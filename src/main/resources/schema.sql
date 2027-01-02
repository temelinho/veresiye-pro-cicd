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

-- Roller ve yetkileri (FR-20)
CREATE TABLE IF NOT EXISTS role (
    code       VARCHAR(20) PRIMARY KEY,
    name       VARCHAR(50) NOT NULL,
    sort_order INT         NOT NULL
);

CREATE TABLE IF NOT EXISTS role_permission (
    role_code  VARCHAR(20) NOT NULL,
    permission VARCHAR(30) NOT NULL,
    PRIMARY KEY (role_code, permission),
    CONSTRAINT fk_permission_role FOREIGN KEY (role_code) REFERENCES role (code)
);

CREATE TABLE IF NOT EXISTS app_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(200) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role_code     VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL,
    created_at    TIMESTAMP    NOT NULL,
    CONSTRAINT fk_user_role FOREIGN KEY (role_code) REFERENCES role (code)
);

MERGE INTO role (code, name, sort_order) KEY (code) VALUES
    ('ADMIN', 'Yönetici', 1), ('OWNER', 'Esnaf', 2), ('CASHIER', 'Kasiyer', 3);

MERGE INTO role_permission (role_code, permission) KEY (role_code, permission) VALUES
    ('ADMIN', 'CUSTOMER_EDIT'), ('ADMIN', 'CUSTOMER_DELETE'), ('ADMIN', 'ENTRY_ADD'), ('ADMIN', 'ENTRY_CANCEL'),
    ('ADMIN', 'REMINDER_SEND'), ('ADMIN', 'SHOP_EDIT'), ('ADMIN', 'USER_MANAGE'),
    ('ADMIN', 'AUDIT_VIEW'), ('ADMIN', 'PRODUCT_EDIT'), ('OWNER', 'PRODUCT_EDIT'),
    ('OWNER', 'CUSTOMER_EDIT'), ('OWNER', 'CUSTOMER_DELETE'), ('OWNER', 'ENTRY_ADD'), ('OWNER', 'ENTRY_CANCEL'),
    ('OWNER', 'REMINDER_SEND'), ('OWNER', 'SHOP_EDIT'),
    ('CASHIER', 'ENTRY_ADD');

-- Ürünler ve kategorileri (FR-21)
CREATE TABLE IF NOT EXISTS category (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS product (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)  NOT NULL UNIQUE,
    category_id BIGINT        NOT NULL,
    price       DECIMAL(12,2) NOT NULL CHECK (price > 0),
    active      BOOLEAN       NOT NULL,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id)
);

-- Ürün seçilerek yapılan veresiye satışlar (FR-22), borç hareketi silinince onunla birlikte silinir
CREATE TABLE IF NOT EXISTS sale (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT    NOT NULL,
    entry_id    BIGINT    NOT NULL UNIQUE,
    user_id     BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL,
    CONSTRAINT fk_sale_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_entry FOREIGN KEY (entry_id) REFERENCES ledger_entry (id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_user FOREIGN KEY (user_id) REFERENCES app_user (id)
);

-- unit_price satış anındaki fiyattır
CREATE TABLE IF NOT EXISTS sale_item (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    sale_id    BIGINT        NOT NULL,
    product_id BIGINT        NOT NULL,
    quantity   INT           NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(12,2) NOT NULL CHECK (unit_price > 0),
    CONSTRAINT fk_item_sale FOREIGN KEY (sale_id) REFERENCES sale (id) ON DELETE CASCADE,
    CONSTRAINT fk_item_product FOREIGN KEY (product_id) REFERENCES product (id)
);

-- Stok bu hareketlerin toplamıdır, satış silinse de hareket kalır
CREATE TABLE IF NOT EXISTS stock_movement (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id    BIGINT      NOT NULL,
    sale_id       BIGINT,
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('IN', 'OUT', 'SALE', 'SALE_CANCEL')),
    quantity      INT         NOT NULL CHECK (quantity <> 0),
    created_at    TIMESTAMP   NOT NULL,
    CONSTRAINT fk_movement_product FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT fk_movement_sale FOREIGN KEY (sale_id) REFERENCES sale (id) ON DELETE SET NULL
);

-- Ödeme sözleri (FR-23), müşteri silinince onunla birlikte silinir
CREATE TABLE IF NOT EXISTS payment_promise (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT        NOT NULL,
    due_date    DATE          NOT NULL,
    amount      DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    status      VARCHAR(10)   NOT NULL CHECK (status IN ('OPEN', 'KEPT', 'CANCELLED')),
    created_at  TIMESTAMP     NOT NULL,
    CONSTRAINT fk_promise_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE
);

-- Başarılı değişiklikler ve giriş denemeleri (FR-24)
CREATE TABLE IF NOT EXISTS audit_log (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(100) NOT NULL,
    action     VARCHAR(30)  NOT NULL,
    request    VARCHAR(300) NOT NULL,
    detail     VARCHAR(300),
    created_at TIMESTAMP    NOT NULL
);

-- username, kayıtlı bir kullanıcı adı yazılmadıysa boştur
CREATE TABLE IF NOT EXISTS login_log (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(100),
    api        BOOLEAN   NOT NULL,
    success    BOOLEAN   NOT NULL,
    created_at TIMESTAMP NOT NULL
);

-- Bu sütunlardan önce oluşturulmuş veritabanları için
ALTER TABLE customer ADD COLUMN IF NOT EXISTS email VARCHAR(254);
ALTER TABLE ledger_entry ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_entry_customer ON ledger_entry (customer_id);
