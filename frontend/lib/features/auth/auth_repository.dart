import 'package:supabase_flutter/supabase_flutter.dart';

abstract interface class AuthRepository {
  Session? get session;
  Stream<Session?> get sessions;
  Future<void> login(String email, String password);
  Future<void> register(String email, String password);
  Future<void> verify(String email, String code, {required bool recovery});
  Future<void> requestRecovery(String email);
  Future<void> changePassword(String password);
  Future<void> logout();
  Future<String?> accessToken();
}

class SupabaseAuthRepository implements AuthRepository {
  SupabaseAuthRepository(this.client);
  final SupabaseClient client;
  @override
  Session? get session => client.auth.currentSession;
  @override
  Stream<Session?> get sessions =>
      client.auth.onAuthStateChange.map((event) => event.session);
  @override
  Future<void> login(String email, String password) async {
    await client.auth.signInWithPassword(email: email, password: password);
  }

  @override
  Future<void> register(String email, String password) async {
    await client.auth.signUp(email: email, password: password);
  }

  @override
  Future<void> verify(
    String email,
    String code, {
    required bool recovery,
  }) async {
    await client.auth.verifyOTP(
      email: email,
      token: code,
      type: recovery ? OtpType.recovery : OtpType.signup,
    );
  }

  @override
  Future<void> requestRecovery(String email) =>
      client.auth.resetPasswordForEmail(email);
  @override
  Future<void> changePassword(String password) async {
    await client.auth.updateUser(UserAttributes(password: password));
    await logout();
  }

  @override
  Future<void> logout() async {
    // SDK revokes refresh tokens and removes the persisted local session.
    // If offline, propagate failure so the UI does not claim server revocation.
    await client.auth.signOut(scope: SignOutScope.global);
  }

  @override
  Future<String?> accessToken() async {
    final current = session;
    if (current == null) return null;
    if ((current.expiresAt ?? 0) <=
        DateTime.now().millisecondsSinceEpoch ~/ 1000 + 30) {
      return (await client.auth.refreshSession()).session?.accessToken;
    }
    return current.accessToken;
  }
}
