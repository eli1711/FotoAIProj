# Spec Delta

## Purpose

Permitir localizar, organizar e comparar milhares de fotografias sem carregar simultaneamente os originais em resolução integral.

## ADDED Requirements

### Requirement: RF-LIB-001 Navegação e seleção
A biblioteca SHALL oferecer grade, visualização individual, miniaturas, seleção múltipla, zoom e indicação de fotos editadas e rejeitadas. Seleção de todo um projeto MUST incluir itens fora da página visível com escopo informado. Fase 2.

#### Scenario: Selecionar projeto paginado
- **GIVEN** mil fotos com apenas uma página carregada
- **WHEN** o fotógrafo selecionar todas as fotos do projeto
- **THEN** o total completo e o escopo serão apresentados sem decodificar todos os originais

### Requirement: RF-LIB-002 Organização
O fotógrafo SHALL definir estrelas, favoritos, etiquetas e rejeição sem excluir arquivos; filtrar por câmera, ISO, data e status e ordenar por nome ou data. Fase 2.

#### Scenario: Filtragem combinada
- **WHEN** o fotógrafo combinar câmera, intervalo ISO e etiqueta e ordenar por data
- **THEN** somente fotos correspondentes aparecerão, com ordenação estável entre páginas e indicação de filtros ativos

### Requirement: RF-LIB-003 Carregamento progressivo
A biblioteca SHALL paginar registros, priorizar miniaturas visíveis e limitar caches. Indisponibilidade de um original MUST produzir indicação de arquivo desconectado com possibilidade de relocalização. Fase 2.

#### Scenario: Disco removido
- **WHEN** o disco de origem for desconectado
- **THEN** a biblioteca continuará usando metadados e miniaturas disponíveis e solicitará relocalização antes de processamento integral

