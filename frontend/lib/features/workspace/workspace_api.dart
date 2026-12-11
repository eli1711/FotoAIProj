import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/providers.dart';

class WorkspaceApi {
  WorkspaceApi(this.dio);
  final Dio dio;
  Future<Map<String, dynamic>> dashboard() async =>
      (await dio.get<Map<String, dynamic>>('/dashboard')).data!;
  Future<Map<String, dynamic>> projects({
    String status = 'ACTIVE',
    String? cursor,
  }) async => (await dio.get<Map<String, dynamic>>(
    '/projects',
    queryParameters: {'status': status, 'limit': 30, 'cursor': ?cursor},
  )).data!;
  Future<Map<String, dynamic>> create(Map<String, dynamic> draft) async =>
      (await dio.post<Map<String, dynamic>>('/projects', data: draft)).data!;
  Future<Map<String, dynamic>> update(
    Map<String, dynamic> project,
    Map<String, dynamic> draft,
  ) async => (await dio.patch<Map<String, dynamic>>(
    '/projects/${project['id']}',
    data: draft,
    options: _version(project),
  )).data!;
  Options _version(Map<String, dynamic> p) =>
      Options(headers: {'If-Match': '"${p['revision']}"'});
  Future<Map<String, dynamic>> archive(
    Map<String, dynamic> p,
    bool archived,
  ) async => (await dio.post<Map<String, dynamic>>(
    '/projects/${p['id']}/archive',
    data: {'archived': archived},
    options: _version(p),
  )).data!;
  Future<Map<String, dynamic>> duplicate(Map<String, dynamic> p) async =>
      (await dio.post<Map<String, dynamic>>(
        '/projects/${p['id']}/duplicate',
        data: {'name': '${p['name']} — cópia'},
        options: _version(p),
      )).data!;
  Future<void> delete(Map<String, dynamic> p) async {
    await dio.delete('/projects/${p['id']}', options: _version(p));
  }

  Future<List<Map<String, dynamic>>> notifications() async =>
      ((await dio.get<List<dynamic>>(
        '/notifications',
      )).data!).cast<Map<String, dynamic>>();
  Future<void> markRead(String id) async {
    await dio.patch('/notifications/$id', data: {'read': true});
  }
}

final workspaceApiProvider = Provider<WorkspaceApi>(
  (ref) => WorkspaceApi(ref.watch(dioProvider)),
);
final dashboardProvider = FutureProvider<Map<String, dynamic>>((ref) {
  ref.watch(sessionProvider);
  return ref.watch(workspaceApiProvider).dashboard();
});
final notificationsProvider = FutureProvider<List<Map<String, dynamic>>>((ref) {
  ref.watch(sessionProvider);
  return ref.watch(workspaceApiProvider).notifications();
});
String workspaceError(Object error) =>
    error is DioException && error.response?.statusCode == 412
    ? 'O projeto foi alterado em outro lugar. Atualize a lista e tente novamente.'
    : 'Não foi possível concluir. Verifique os dados, a sessão e a conexão.';
