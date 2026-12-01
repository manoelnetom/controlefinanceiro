-- Ordenação (data desc, id desc) e filtro por período da listagem de movimentações (002).
CREATE INDEX idx_movimentacao_data_id ON movimentacao (data DESC, id DESC);
