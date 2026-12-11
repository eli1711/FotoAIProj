# PhotoAI Studio — cliente Flutter

Fase 1: conta, sessão segura, perfil e preferências. Não há editor ou biblioteca de imagens nesta fase.

SDK fixado em .fvmrc; dependências diretas exatas em pubspec.yaml e transitivas em pubspec.lock. Para configurar Supabase/API, executar o cliente e validar builds/testes, consulte o [guia da Fase 1](../docs/PHASE_1.md) e o [relatório](../docs/PHASE_1_REPORT.md).

Rotas e tema em lib/app.dart; configuração, HTTP e cofre em lib/core; Auth e conta em lib/features. test contém widgets e smoke de repositório contra o stack local; integration_test valida o cofre nativo. Implementação real usa Supabase Auth; fakes existem somente nos testes de unidade/widget.
