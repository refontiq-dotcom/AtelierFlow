CREATE TABLE customers (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    neighborhood_address VARCHAR(255),
    notes TEXT,
    photo_url VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_customers_workshop_id ON customers(workshop_id);
CREATE INDEX idx_customers_name_phone ON customers(workshop_id, full_name, phone);

CREATE TABLE measurement_profiles (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    garment_type VARCHAR(80) NOT NULL,
    label VARCHAR(150) NOT NULL,
    taken_at DATE NOT NULL DEFAULT CURRENT_DATE,
    comments TEXT,
    photo_url VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_measurement_profiles_customer ON measurement_profiles(workshop_id, customer_id);

CREATE TABLE measurements (
    id UUID PRIMARY KEY,
    profile_id UUID NOT NULL REFERENCES measurement_profiles(id) ON DELETE CASCADE,
    name VARCHAR(100) NOT NULL,
    value_cm NUMERIC(7,2) NOT NULL,
    unit VARCHAR(16) NOT NULL DEFAULT 'cm',
    display_order INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_measurements_profile_id ON measurements(profile_id);

CREATE TABLE clothing_models (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    name VARCHAR(150) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description TEXT,
    fabric_type VARCHAR(120),
    making_instructions TEXT,
    indicative_price BIGINT,
    estimated_hours INT,
    photo_url VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_clothing_models_workshop_id ON clothing_models(workshop_id);

CREATE TABLE orders (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    order_number VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'NEW',
    agreed_price BIGINT NOT NULL DEFAULT 0,
    due_date DATE,
    special_instructions TEXT,
    assigned_to_user_id UUID REFERENCES users(id),
    reference_photo_url VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_orders_workshop_number UNIQUE (workshop_id, order_number)
);

CREATE INDEX idx_orders_workshop_status ON orders(workshop_id, status);
CREATE INDEX idx_orders_customer ON orders(workshop_id, customer_id);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    clothing_model_id UUID REFERENCES clothing_models(id),
    measurement_profile_id UUID REFERENCES measurement_profiles(id),
    garment_label VARCHAR(150) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    unit_price BIGINT NOT NULL DEFAULT 0,
    notes TEXT
);

CREATE INDEX idx_order_items_order_id ON order_items(order_id);

CREATE TABLE payments (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    amount BIGINT NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    custom_method_label VARCHAR(80),
    paid_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    recorded_by_user_id UUID REFERENCES users(id),
    notes VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payments_order_id ON payments(workshop_id, order_id);
