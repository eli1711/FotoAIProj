import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/providers.dart';

class WorkspaceShell extends ConsumerWidget {
  const WorkspaceShell({
    required this.title,
    required this.selected,
    required this.body,
    this.actions = const [],
    super.key,
  });
  final String title;
  final int selected;
  final Widget body;
  final List<Widget> actions;
  void _navigate(BuildContext context, int index) =>
      context.go(index == 0 ? '/dashboard' : '/projects');
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final wide = MediaQuery.sizeOf(context).width >= 850;
    return Scaffold(
      appBar: AppBar(
        title: Text('${ref.watch(configProvider).name} · $title'),
        actions: [
          ...actions,
          IconButton(
            tooltip: 'Notificações',
            onPressed: () => context.go('/notifications'),
            icon: const Icon(Icons.notifications_outlined),
          ),
          IconButton(
            tooltip: 'Meu perfil',
            onPressed: () => context.go('/profile'),
            icon: const Icon(Icons.account_circle_outlined),
          ),
        ],
      ),
      body: Row(
        children: [
          if (wide) ...[
            NavigationRail(
              selectedIndex: selected,
              onDestinationSelected: (i) => _navigate(context, i),
              labelType: NavigationRailLabelType.all,
              destinations: const [
                NavigationRailDestination(
                  icon: Icon(Icons.dashboard_outlined),
                  label: Text('Painel'),
                ),
                NavigationRailDestination(
                  icon: Icon(Icons.folder_outlined),
                  label: Text('Projetos'),
                ),
              ],
            ),
            const VerticalDivider(width: 1),
          ],
          Expanded(child: body),
        ],
      ),
      bottomNavigationBar: wide
          ? null
          : NavigationBar(
              selectedIndex: selected,
              onDestinationSelected: (i) => _navigate(context, i),
              destinations: const [
                NavigationDestination(
                  icon: Icon(Icons.dashboard_outlined),
                  label: 'Painel',
                ),
                NavigationDestination(
                  icon: Icon(Icons.folder_outlined),
                  label: 'Projetos',
                ),
              ],
            ),
    );
  }
}
