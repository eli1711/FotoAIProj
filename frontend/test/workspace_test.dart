import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:photoai_studio/app.dart';
import 'package:photoai_studio/core/providers.dart';
import 'package:photoai_studio/features/workspace/workspace_api.dart';

import 'foundation_test.dart' show TestAuth, configured;

class WorkspaceFixture extends WorkspaceApi {
  WorkspaceFixture() : super(Dio());
  final rows = <Map<String, dynamic>>[];
  Map<String, dynamic>? created;
  @override
  Future<Map<String, dynamic>> dashboard() async => {
    'projects': rows.length,
    'activeProjects': rows.length,
    'archivedProjects': 0,
    'unreadNotifications': 0,
    'recentProjects': rows,
    'activities': <dynamic>[],
  };
  @override
  Future<Map<String, dynamic>> projects({
    String status = 'ACTIVE',
    String? cursor,
  }) async => {'items': rows, 'nextCursor': null};
  @override
  Future<Map<String, dynamic>> create(Map<String, dynamic> draft) async {
    created = draft;
    final row = {
      ...draft,
      'id': 'aaaaaaaa-1111-4111-8111-aaaaaaaaaaaa',
      'revision': 0,
      'status': 'ACTIVE',
    };
    rows.add(row);
    return row;
  }
}

void main() {
  testWidgets('dashboard and project form use the workspace contract', (
    tester,
  ) async {
    final auth = TestAuth();
    await auth.login('fixture@example.invalid', 'test-only-password');
    final api = WorkspaceFixture();
    addTearDown(auth.events.close);
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          configProvider.overrideWithValue(configured),
          authRepositoryProvider.overrideWithValue(auth),
          workspaceApiProvider.overrideWithValue(api),
        ],
        child: const PhotoAiApp(),
      ),
    );
    await tester.pumpAndSettle();
    expect(find.text('Seu espaço de trabalho'), findsOneWidget);
    expect(find.text('Sem dados disponíveis'), findsWidgets);
    await tester.tap(find.text('Projetos').last);
    await tester.pumpAndSettle();
    expect(find.text('Nenhum projeto neste filtro.'), findsOneWidget);
    await tester.tap(find.byTooltip('Novo projeto'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Salvar projeto'));
    await tester.pumpAndSettle();
    expect(find.text('Informe um nome.'), findsOneWidget);
    await tester.enterText(
      find.byType(TextFormField).at(0),
      'Corrida de Natal',
    );
    await tester.enterText(
      find.byType(TextFormField).at(2),
      'Categoria personalizada',
    );
    await tester.tap(find.text('Salvar projeto'));
    await tester.pumpAndSettle();
    expect(api.created?['name'], 'Corrida de Natal');
    expect(api.created?['category'], 'Categoria personalizada');
    expect(api.created?['sourceRef'], isNull);
    expect(find.text('Corrida de Natal'), findsOneWidget);
  });
}
