import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:photoai_studio/app.dart';
import 'package:photoai_studio/core/secure_auth_storage.dart';

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();
  testWidgets(
    'native app starts and OS credential store round-trips a test session',
    (tester) async {
      await tester.pumpWidget(const ProviderScope(child: PhotoAiApp()));
      expect(find.textContaining('Configure SUPABASE_URL'), findsOneWidget);
      const storage = FlutterSecureStorage();
      final session = SecureAuthStorage(
        storage,
        'native-test-${DateTime.now().microsecondsSinceEpoch}',
      );
      try {
        await session.persistSession('synthetic-native-storage-test');
        expect(await session.hasAccessToken(), isTrue);
        expect(await session.accessToken(), 'synthetic-native-storage-test');
      } finally {
        await session.removePersistedSession();
      }
      expect(await session.accessToken(), isNull);
    },
  );
}
