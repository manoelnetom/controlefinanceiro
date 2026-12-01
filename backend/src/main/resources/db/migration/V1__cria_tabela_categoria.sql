CREATE TABLE categoria (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome             VARCHAR(100) NOT NULL,
    nome_normalizado VARCHAR(100) NOT NULL,
    tipo             VARCHAR(10)  NOT NULL CHECK (tipo IN ('RECEITA', 'DESPESA')),
    descricao        VARCHAR(255) NULL,
    CONSTRAINT uk_categoria_nome_normalizado_tipo UNIQUE (nome_normalizado, tipo)
);
