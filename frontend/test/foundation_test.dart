import 'dart:async';
import 'dart:typed_data';

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:photoai_studio/app.dart';
import 'package:photoai_studio/core/config.dart';
import 'package:photoai_studio/core/providers.dart';
import 'package:photoai_studio/core/secure_auth_storage.dart';
import 'package:photoai_studio/features/workspace/workspace_api.dart';
import 'package:photoai_studio/features/auth/auth_repository.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

class TestAuth implements AuthRepository {
  final events = StreamController<Session?>.broadcast();
  Session? current;
  @override
  Session? get session => current;
  @override
  Stream<Session?> get sessions => events.stream;
  @override
  Future<String?> accessToken() async => 'unit-test-token';
  @override
  Future<void> login(String email, String password) async {
    current = Session(
      accessToken: 'unit-test-token',
      tokenType: 'bearer',
      user: User(
        id: 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        appMetadata: {},
        userMetadata: {},
        aud: 'authenticated',
        createdAt: '2026-01-01T00:00:00Z',
      ),
    );
    events.add(current);
  }

  @override
  Future<void> logout() async {
    current = null;
    events.add(null);
  }

  @override
  Future<void> register(String email, String password) async {}
  @override
  Future<void> verify(
    String email,
    String code, {
    required bool recovery,
  }) async {}
  @override
  Future<void> requestRecovery(String email) async {}
  @override
  Future<void> changePassword(String password) async {}
}

class RecordingAdapter implements HttpClientAdapter {
  int calls = 0;
  String? authorization;
  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? stream,
    Future<void>? cancelFuture,
  ) async {
    calls++;
    authorization = options.headers['Authorization'] as String?;
    return ResponseBody.fromString(
      '{}',
      200,
      headers: {
        'content-type': ['application/json'],
      },
    );
  }

  @override
  void close({bool force = false}) {}
}

const configured = AppConfig(
  supabaseUrl: 'https://project.example.invalid',
  publishableKey: 'example-public',
  apiBaseUrl: 'https://api.example.invalid/api/v1',
);

void main() {
  test('configuration permits only HTTPS or loopback development', () {
    expect(const AppConfig().configured, isFalse);
    expect(configured.configured, isTrue);
    expect(AppConfig.safeEndpoint('http://remote.example.invalid'), isFalse);
    expect(
      AppConfig.safeEndpoint('https://user:password@example.invalid'),
      isFalse,
    );
    expect(AppConfig.safeEndpoint('http://127.0.0.1:54321'), isTrue);
  });
  testWidgets('missing configuration is explicit', (tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [configProvider.overrideWithValue(const AppConfig())],
        child: const PhotoAiApp(),
      ),
    );
    expect(find.textContaining('Configure SUPABASE_URL'), findsOneWidget);
    expect(find.text('PhotoAI Studio'), findsOneWidget);
  });
  testWidgets('register/recovery navigation and validation', (tester) async {
    final auth = TestAuth();
    addTearDown(auth.events.close);
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          configProvider.overrideWithValue(configured),
          authRepositoryProvider.overrideWithValue(auth),
        ],
        child: const PhotoAiApp(),
      ),
    );
    await tester.tap(find.text('Entrar').last);
    await tester.pumpAndSettle();
    expect(find.text('Informe um e-mail válido.'), findsOneWidget);
    await tester.tap(find.text('Criar uma conta'));
    await tester.pumpAndSettle();
    expect(find.text('Criar conta'), findsAtLeastNWidgets(1));
    await tester.tap(find.text('Voltar para entrar'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Esqueci minha senha'));
    await tester.pumpAndSettle();
    expect(find.text('Recuperar senha'), findsOneWidget);
  });
  testWidgets('login reaches own profile and logout protects route', (
    tester,
  ) async {
    final auth = TestAuth();
    addTearDown(auth.events.close);
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          configProvider.overrideWithValue(configured),
          authRepositoryProvider.overrideWithValue(auth),
          accountProvider.overrideWith(
            (ref) async => (
              {'displayName': 'Alice', 'businessName': 'Studio'},
              {'theme': 'DARK', 'performanceProfile': 'ECONOMICAL'},
            ),
          ),
          dashboardProvider.overrideWith(
            (ref) async => {
              'projects': 0,
              'activeProjects': 0,
              'archivedProjects': 0,
              'unreadNotifications': 0,
              'recentProjects': <dynamic>[],
              'activities': <dynamic>[],
            },
          ),
        ],
        child: const PhotoAiApp(),
      ),
    );
    await tester.enterText(
      find.byType(TextFormField).at(0),
      'alice@example.invalid',
    );
    await tester.enterText(
      find.byType(TextFormField).at(1),
      'example-password-only',
    );
    await tester.tap(find.text('Entrar').last);
    await tester.pumpAndSettle();
    expect(find.text('Seu espaço de trabalho'), findsOneWidget);
    await tester.tap(find.byTooltip('Meu perfil'));
    await tester.pumpAndSettle();
    expect(find.text('Seu perfil'), findsOneWidget);
    await tester.tap(find.text('Sair'));
    await tester.pumpAndSettle();
    expect(find.text('Esqueci minha senha'), findsOneWidget);
  });
  test(
    'session and PKCE use secure storage and remove stored credentials',
    () async {
      FlutterSecureStorage.setMockInitialValues({});
      const storage = FlutterSecureStorage();
      const session = SecureAuthStorage(storage, 'test');
      final pkce = SecurePkceStorage(storage, 'test');
      await session.persistSession('test-session');
      await pkce.setItem(key: 'verifier', value: 'test-verifier');
      expect(await session.hasAccessToken(), isTrue);
      expect(await pkce.getItem(key: 'verifier'), 'test-verifier');
      await session.removePersistedSession();
      await pkce.removeItem(key: 'verifier');
      expect(await session.accessToken(), isNull);
      expect(await pkce.getItem(key: 'verifier'), isNull);
    },
  );
  test('Dio authenticates only the configured API origin', () async {
    final auth = TestAuth();
    addTearDown(auth.events.close);
    final container = ProviderContainer(
      overrides: [
        configProvider.overrideWithValue(configured),
        authRepositoryProvider.overrideWithValue(auth),
      ],
    );
    addTearDown(container.dispose);
    final dio = container.read(dioProvider);
    final adapter = RecordingAdapter();
    dio.httpClientAdapter = adapter;
    await dio.get('/photographers/me');
    expect(adapter.authorization, 'Bearer unit-test-token');
    await expectLater(
      dio.get('https://third-party.example.invalid/collect'),
      throwsA(isA<DioException>()),
    );
    expect(adapter.calls, 1);
  });
}
