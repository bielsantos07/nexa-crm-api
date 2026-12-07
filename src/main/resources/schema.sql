CREATE TABLE IF NOT EXISTS usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome TEXT NOT NULL,
    email TEXT NOT NULL COLLATE NOCASE UNIQUE,
    senha_hash TEXT NOT NULL,
    perfil TEXT NOT NULL CHECK (perfil IN ('ADMINISTRADOR', 'VENDEDOR'))
);

CREATE TABLE IF NOT EXISTS clientes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    nome TEXT NOT NULL,
    email TEXT NOT NULL,
    telefone TEXT NOT NULL,
    classificacao TEXT NOT NULL CHECK (classificacao IN ('FRIO', 'MORNO', 'QUENTE')),
    termos_busca TEXT NOT NULL,
    criado_em TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS oportunidades (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    titulo TEXT NOT NULL,
    descricao TEXT NOT NULL,
    cliente_id INTEGER NOT NULL REFERENCES clientes(id) ON DELETE RESTRICT,
    vendedor_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    valor_centavos INTEGER NOT NULL CHECK (valor_centavos BETWEEN 0 AND 10000000000),
    status TEXT NOT NULL CHECK (status IN ('NOVO', 'EM_CONTATO', 'QUALIFICADO', 'PROPOSTA', 'NEGOCIACAO', 'GANHO', 'PERDIDO')),
    data_prevista TEXT NOT NULL,
    criado_em TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_oportunidades_cliente ON oportunidades(cliente_id);
CREATE INDEX IF NOT EXISTS idx_oportunidades_vendedor ON oportunidades(vendedor_id);

CREATE TABLE IF NOT EXISTS retornos (
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    oportunidade_id INTEGER NOT NULL REFERENCES oportunidades(id) ON DELETE CASCADE,
    data TEXT NOT NULL,
    acao TEXT NOT NULL CHECK (length(acao) BETWEEN 1 AND 160),
    concluido_em TEXT,
    PRIMARY KEY (usuario_id, id)
);

CREATE INDEX IF NOT EXISTS idx_retornos_oportunidade ON retornos(oportunidade_id);

CREATE TABLE IF NOT EXISTS fotos (
    cliente_id INTEGER PRIMARY KEY REFERENCES clientes(id) ON DELETE CASCADE,
    tipo TEXT NOT NULL,
    conteudo BLOB NOT NULL CHECK (length(conteudo) BETWEEN 1 AND 5242880)
);

CREATE TABLE IF NOT EXISTS anexos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id INTEGER NOT NULL REFERENCES clientes(id) ON DELETE CASCADE,
    nome TEXT NOT NULL,
    tipo TEXT NOT NULL,
    tamanho INTEGER NOT NULL CHECK (tamanho BETWEEN 1 AND 10485760),
    criado_em TEXT NOT NULL,
    conteudo BLOB NOT NULL CHECK (length(conteudo) = tamanho)
);

CREATE INDEX IF NOT EXISTS idx_anexos_cliente ON anexos(cliente_id);
