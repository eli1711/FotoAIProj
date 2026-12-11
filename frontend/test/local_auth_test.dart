import 'dart:math';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:photoai_studio/features/auth/auth_repository.dart';
import 'package:photoai_studio/features/workspace/workspace_api.dart';
import 'package:supabase_flutter/supabase_flutter.dart';

const runLocal = bool.fromEnvironment('RUN_LOCAL_AUTH');
const authUrl = String.fromEnvironment(
  'SUPABASE_URL',
  defaultValue: 'http://127.0.0.1:54321',
);
const apiUrl = String.fromEnvironment('API_BASE_URL');
const publicKey = String.fromEnvironment('SUPABASE_PUBLISHABLE_KEY');
const runId = String.fromEnvironment('SMOKE_RUN_ID', defaultValue: 'manual');
const mailUrl = 'http://127.0.0.1:54324';

// Test-only volatile PKCE storage. The application uses the OS secure store.
class TestPkceStorage extends GotrueAsyncStorage {
  final values = <String, String>{};
  @override
  Future<String?> getItem({required String key}) async => values[key];
  @override
  Future<void> setItem({required String key, required String value}) async {
    values[key] = value;
  }

  @override
  Future<void> removeItem({required String key}) async {
    values.remove(key);
  }
}

Future<String> emailCode(
  Dio mail,
  String email, {
  bool recovery = false,
}) async {
  for (var attempt = 0; attempt < 30; attempt++) {
    final response = await mail.get<Map<String, dynamic>>(
      '$mailUrl/api/v1/messages',
    );
    final messages = (response.data?['messages'] as List?) ?? [];
    for (final item in messages) {
      final recipients = item['To'] as List? ?? [];
      if (!recipients.any((recipient) => recipient['Address'] == email)) {
        continue;
      }
      if (recovery &&
          !item['Subject'].toString().toLowerCase().contains('recupera')) {
        continue;
      }
      final details = await mail.get<Map<String, dynamic>>(
        '$mailUrl/api/v1/message/${item['ID']}',
      );
      final text = '${details.data?['Text']} ${details.data?['HTML']}';
      final match = RegExp(r'\b\d{6}\b').firstMatch(text);
      if (match != null) return match.group(0)!;
    }
    await Future<void>.delayed(const Duration(milliseconds: 300));
  }
  throw StateError('Local confirmation e-mail not delivered');
}

void main() {
  test(
    'local Auth + API: signup, OTP, profiles A/B, refresh, recovery, logout',
    () async {
      expect(Uri.parse(authUrl).host, '127.0.0.1');
      expect(Uri.parse(apiUrl).host, '127.0.0.1');
      final suffix = Random.secure().nextInt(99999999);
      final emailA = 'phase1-$runId-a$suffix@example.invalid';
      final emailB = 'phase1-$runId-b$suffix@example.invalid';
      final password = 'Local-only-password-$suffix!';
      final clientA = SupabaseClient(
        authUrl,
        publicKey,
        authOptions: AuthClientOptions(
          autoRefreshToken: false,
          pkceAsyncStorage: TestPkceStorage(),
        ),
      );
      final clientB = SupabaseClient(
        authUrl,
        publicKey,
        authOptions: AuthClientOptions(
          autoRefreshToken: false,
          pkceAsyncStorage: TestPkceStorage(),
        ),
      );
      addTearDown(clientA.dispose);
      addTearDown(clientB.dispose);
      final a = SupabaseAuthRepository(clientA),
          b = SupabaseAuthRepository(clientB);
      final http = Dio();
      addTearDown(() => http.close(force: true));
      await a.register(emailA, password);
      expect(a.session, isNull);
      await a.verify(emailA, await emailCode(http, emailA), recovery: false);
      await b.register(emailB, password);
      await b.verify(emailB, await emailCode(http, emailB), recovery: false);
      expect(a.session?.user.id, isNot(b.session?.user.id));
      await a.login(emailA, password);
      final oldRefresh = a.session!.refreshToken!;
      await clientA.auth.refreshSession();
      expect(a.session, isNotNull);
      final headersA = Options(
        headers: {'Authorization': 'Bearer ${await a.accessToken()}'},
      );
      final headersB = Options(
        headers: {'Authorization': 'Bearer ${await b.accessToken()}'},
      );
      final pa = await http.get<Map<String, dynamic>>(
        '$apiUrl/photographers/me',
        options: headersA,
      );
      final pb = await http.get<Map<String, dynamic>>(
        '$apiUrl/photographers/me',
        options: headersB,
      );
      expect(pa.data!['id'], a.session!.user.id);
      expect(pb.data!['id'], b.session!.user.id);
      await http.patch(
        '$apiUrl/photographers/me',
        data: {'displayName': 'Smoke A', 'businessName': 'Local'},
        options: headersA,
      );
      final unchanged = await http.get<Map<String, dynamic>>(
        '$apiUrl/photographers/me',
        options: headersB,
      );
      expect(unchanged.data!['displayName'], '');
      await http.patch(
        '$apiUrl/settings',
        data: {'theme': 'LIGHT', 'performanceProfile': 'BALANCED'},
        options: headersA,
      );
      final sb = await http.get<Map<String, dynamic>>(
        '$apiUrl/settings',
        options: headersB,
      );
      expect(sb.data!['theme'], 'DARK');
      final projectHttp = Dio(
        BaseOptions(baseUrl: apiUrl, headers: headersA.headers),
      );
      addTearDown(() => projectHttp.close(force: true));
      final workspace = WorkspaceApi(projectHttp);
      final draft = <String, dynamic>{
        'name': 'Local smoke event',
        'category': 'Corridas',
        'description': 'Synthetic project',
      };
      final project = await workspace.create(draft);
      await expectLater(
        http.get('$apiUrl/projects/${project['id']}', options: headersB),
        throwsA(
          isA<DioException>().having(
            (e) => e.response?.statusCode,
            'status',
            404,
          ),
        ),
      );
      final edited = await workspace.update(project, {
        ...draft,
        'name': 'Updated smoke event',
      });
      await expectLater(
        workspace.update(project, draft),
        throwsA(
          isA<DioException>().having(
            (e) => e.response?.statusCode,
            'status',
            412,
          ),
        ),
      );
      final archived = await workspace.archive(edited, true);
      expect(archived['status'], 'ARCHIVED');
      final copy = await workspace.duplicate(archived);
      expect(copy['id'], isNot(project['id']));
      await workspace.delete(copy);
      expect(
        (await workspace.dashboard())['projects'],
        greaterThanOrEqualTo(1),
      );
      await expectLater(
        http.patch(
          '$apiUrl/photographers/me',
          data: {
            'displayName': 'Cross',
            'businessName': '',
            'id': b.session!.user.id,
          },
          options: headersA,
        ),
        throwsA(
          isA<DioException>().having(
            (e) => e.response?.statusCode,
            'status',
            400,
          ),
        ),
      );
      // Mailpit is a local capture sink. No e-mail leaves this machine.
      await Future<void>.delayed(const Duration(milliseconds: 1100));
      await a.requestRecovery(emailA);
      await a.verify(
        emailA,
        await emailCode(http, emailA, recovery: true),
        recovery: true,
      );
      await a.changePassword('$password-new');
      expect(a.session, isNull);
      await a.login(emailA, '$password-new');
      final revokedRefresh = a.session!.refreshToken!;
      await a.logout();
      await b.logout();
      expect(a.session, isNull);
      expect(b.session, isNull);
      await expectLater(
        clientA.auth.refreshSession(revokedRefresh),
        throwsA(isA<AuthException>()),
      );
      // This previous refresh also belongs to a globally revoked session.
      await expectLater(
        clientA.auth.refreshSession(oldRefresh),
        throwsA(isA<AuthException>()),
      );
    },
    skip: !runLocal
        ? 'Run scripts/smoke-local.mjs against the disposable local stack.'
        : false,
    timeout: const Timeout(Duration(minutes: 2)),
  );
}
