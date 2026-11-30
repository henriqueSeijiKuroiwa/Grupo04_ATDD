-- Dados de exemplo (PostgreSQL).
-- Idempotente: roda a cada inicialização (spring.sql.init.mode=always) sem duplicar
-- linhas nem reiniciar as sequências, então o `docker compose up` funciona de novo
-- com o volume do Postgres já populado.

-- ==========================================
-- 1. Cursos
-- ==========================================
INSERT INTO tb_curso (id, titulo, descricao, plano_requerido) VALUES
    (1, 'Java Spring Boot Avançado', 'Arquitetura modular, testes e REST APIs com Java.', 'PREMIUM'),
    (2, 'Vue.js 3 com Vite', 'Criação de SPAs modernas usando Composition API.', 'BASICO'),
    (3, 'CI/CD com Jenkins e Docker', 'Pipelines automatizados e orquestração de containers.', 'PREMIUM'),
    (4, 'Game Design e Mecânicas de Tempo', 'Desenvolvimento de jogos inspirados em clássicos de culinária e NES.', 'BASICO'),
    (5, 'Eletrônica e Sistemas Embarcados', 'Prototipagem de circuitos e computadores de 8-bits.', 'PREMIUM')
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('tb_curso', 'id'), (SELECT MAX(id) FROM tb_curso));

-- ==========================================
-- 2. Alunos (colaboradores) — cenários de teste
-- ==========================================
-- 1: sem plano (testa o botão de assinar) | 2: quase Premium | 3: Premium com saldo
INSERT INTO tb_aluno (id, nome, plano, cursos_concluidos, creditos_cursos, moedas, voucher_ativo, pontos_ranking) VALUES
    (1, 'João Silva', 'NENHUM', 0, 0, 0, false, 0),
    (2, 'Maria Souza', 'BASICO', 11, 0, 0, false, 0),
    (3, 'Henrique', 'PREMIUM', 15, 1, 5, true, 0)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('tb_aluno', 'id'), (SELECT MAX(id) FROM tb_aluno));

-- ==========================================
-- 3. Matrículas iniciais
-- ==========================================
-- 1: aluno 2 cursando Spring Boot (pronta para ser finalizada) | 2: aluno 1 cursando Vue.js
INSERT INTO tb_matricula (id, aluno_id, curso_id, status, nota_final) VALUES
    (1, 2, 1, 'EM_ANDAMENTO', null),
    (2, 1, 2, 'EM_ANDAMENTO', null)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('tb_matricula', 'id'), (SELECT MAX(id) FROM tb_matricula));
