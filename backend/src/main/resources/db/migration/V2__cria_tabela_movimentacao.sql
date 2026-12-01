CREATE TABLE movimentacao (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao    VARCHAR(255)   NOT NULL,
    valor        NUMERIC(15, 2) NOT NULL CHECK (valor > 0),
    data         DATE           NOT NULL,
    tipo         VARCHAR(10)    NOT NULL CHECK (tipo IN ('RECEITA', 'DESPESA')),
    categoria_id BIGINT         NOT NULL,
    CONSTRAINT fk_movimentacao_categoria
        FOREIGN KEY (categoria_id) REFERENCES categoria (id) ON DELETE RESTRICT
);

CREATE INDEX idx_movimentacao_categoria_id ON movimentacao (categoria_id);
