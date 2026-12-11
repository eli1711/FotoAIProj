import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import 'workspace_api.dart';
import 'workspace_shell.dart';

String activityLabel(String? action) => switch (action) {
  'project.created' => 'Projeto criado',
  'project.updated' => 'Projeto atualizado',
  'project.archived' => 'Projeto arquivado',
  'project.reactivated' => 'Projeto reativado',
  'project.duplicated' => 'Projeto duplicado',
  'project.deleted' => 'Projeto excluído',
  'profile.updated' => 'Perfil atualizado',
  'settings.updated' => 'Preferências atualizadas',
  'import.completed' => 'Importação concluída',
  'import.failed' => 'Importação com falhas',
  'photo.updated' => 'Foto organizada',
  _ => 'Atividade da conta',
};
String displayTimestamp(dynamic value) {
  final time = DateTime.tryParse(value?.toString() ?? '')?.toLocal();
  return time == null
      ? ''
      : '${time.day.toString().padLeft(2, '0')}/${time.month.toString().padLeft(2, '0')} ${time.hour.toString().padLeft(2, '0')}:${time.minute.toString().padLeft(2, '0')}';
}

class DashboardPage extends ConsumerWidget {
  const DashboardPage({super.key});
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final snapshot = ref.watch(dashboardProvider);
    return WorkspaceShell(
      title: 'Painel',
      selected: 0,
      actions: [
        IconButton(
          tooltip: 'Atualizar',
          onPressed: () => ref.invalidate(dashboardProvider),
          icon: const Icon(Icons.refresh),
        ),
      ],
      body: snapshot.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, s) => Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Text('Não foi possível carregar o painel.'),
              TextButton(
                onPressed: () => ref.invalidate(dashboardProvider),
                child: const Text('Tentar novamente'),
              ),
            ],
          ),
        ),
        data: (data) => RefreshIndicator(
          onRefresh: () async {
            ref.invalidate(dashboardProvider);
            await ref.read(dashboardProvider.future);
          },
          child: ListView(
            padding: const EdgeInsets.all(24),
            children: [
              Text(
                'Seu espaço de trabalho',
                style: Theme.of(context).textTheme.headlineMedium,
              ),
              const SizedBox(height: 8),
              const Text('Organize seus eventos e acompanhe o acervo.'),
              const SizedBox(height: 24),
              Wrap(
                spacing: 12,
                runSpacing: 12,
                children: [
                  _metric(context, 'Projetos', data['projects']),
                  _metric(context, 'Ativos', data['activeProjects']),
                  _metric(context, 'Arquivados', data['archivedProjects']),
                  _metric(
                    context,
                    'Notificações não lidas',
                    data['unreadNotifications'],
                  ),
                  _metric(
                    context,
                    'Fotos importadas',
                    data['photos']?['total'],
                  ),
                  _metric(context, 'Fotos editadas', data['photos']?['edited']),
                  _metric(
                    context,
                    'Aguardando processamento',
                    data['photos']?['PENDING'],
                  ),
                  _metric(
                    context,
                    'Em processamento',
                    data['photos']?['PROCESSING'],
                  ),
                  _metric(context, 'Concluídas', data['photos']?['COMPLETED']),
                  _metric(
                    context,
                    'Falhas de processamento',
                    data['photos']?['FAILED'],
                  ),
                  _metric(
                    context,
                    'Tempo médio',
                    data['averageProcessingSeconds'],
                  ),
                  _metric(
                    context,
                    'Consumo externo de IA',
                    data['externalAiUsage'],
                  ),
                  _metric(
                    context,
                    'Presets favoritos',
                    data['favoritePresets'],
                  ),
                ],
              ),
              const SizedBox(height: 28),
              Row(
                children: [
                  Expanded(
                    child: Text(
                      'Projetos recentes',
                      style: Theme.of(context).textTheme.titleLarge,
                    ),
                  ),
                  FilledButton.icon(
                    onPressed: () => context.go('/projects'),
                    icon: const Icon(Icons.folder_open),
                    label: const Text('Ver projetos'),
                  ),
                ],
              ),
              const SizedBox(height: 12),
              if ((data['recentProjects'] as List).isEmpty)
                const Padding(
                  padding: EdgeInsets.all(16),
                  child: Text('Crie seu primeiro projeto para começar.'),
                ),
              for (final p in data['recentProjects'] as List)
                Card(
                  child: ListTile(
                    leading: const Icon(Icons.folder_outlined),
                    title: Text(p['name'] as String),
                    subtitle: Text(p['category'] as String),
                    trailing: Text(
                      p['status'] == 'ACTIVE' ? 'Ativo' : 'Arquivado',
                    ),
                    onTap: () => context.go('/projects'),
                  ),
                ),
              const SizedBox(height: 28),
              Text(
                'Atividades recentes',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              if ((data['activities'] as List).isEmpty)
                const Padding(
                  padding: EdgeInsets.all(16),
                  child: Text('Nenhuma atividade registrada.'),
                ),
              for (final activity in data['activities'] as List)
                ListTile(
                  dense: true,
                  title: Text(activityLabel(activity['action'] as String?)),
                  subtitle: Text(
                    activity['details']?['name']?.toString() ?? '',
                  ),
                  trailing: Text(displayTimestamp(activity['createdAt'])),
                ),
            ],
          ),
        ),
      ),
    );
  }

  Widget _metric(BuildContext context, String label, dynamic value) => SizedBox(
    width: 220,
    child: Card(
      child: Padding(
        padding: const EdgeInsets.all(18),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(label, style: Theme.of(context).textTheme.bodyMedium),
            const SizedBox(height: 10),
            Text(
              value?.toString() ?? '—',
              style: Theme.of(context).textTheme.headlineMedium,
            ),
            if (value == null)
              const Text(
                'Sem dados disponíveis',
                style: TextStyle(fontSize: 11),
              ),
          ],
        ),
      ),
    ),
  );
}

class NotificationsPage extends ConsumerWidget {
  const NotificationsPage({super.key});
  @override
  Widget build(BuildContext context, WidgetRef ref) => WorkspaceShell(
    title: 'Notificações',
    selected: 0,
    body: ref
        .watch(notificationsProvider)
        .when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, s) => Center(
            child: TextButton(
              onPressed: () => ref.invalidate(notificationsProvider),
              child: const Text('Tentar carregar novamente'),
            ),
          ),
          data: (items) => items.isEmpty
              ? const Center(child: Text('Nenhuma notificação.'))
              : ListView.builder(
                  itemCount: items.length,
                  itemBuilder: (context, index) {
                    final n = items[index];
                    return ListTile(
                      leading: Icon(
                        n['read'] == true
                            ? Icons.notifications_none
                            : Icons.notifications_active_outlined,
                      ),
                      title: Text(activityLabel(n['type'] as String?)),
                      subtitle: Text(displayTimestamp(n['createdAt'])),
                      trailing: n['read'] == true
                          ? null
                          : TextButton(
                              onPressed: () async {
                                try {
                                  await ref
                                      .read(workspaceApiProvider)
                                      .markRead(n['id'] as String);
                                  ref.invalidate(notificationsProvider);
                                  ref.invalidate(dashboardProvider);
                                } catch (e) {
                                  if (context.mounted) {
                                    ScaffoldMessenger.of(context).showSnackBar(
                                      SnackBar(
                                        content: Text(workspaceError(e)),
                                      ),
                                    );
                                  }
                                }
                              },
                              child: const Text('Marcar como lida'),
                            ),
                    );
                  },
                ),
        ),
  );
}
