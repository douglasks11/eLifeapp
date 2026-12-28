-- A foto do cliente passa a ser da conta (uma só, enviada por ele) e não da ficha de cada salão.
-- cliente.foto_key deixa de ser usada; fica por ora para a versão anterior da API ainda subir se for preciso voltar.
ALTER TABLE usuario ADD COLUMN foto_key VARCHAR(300);
