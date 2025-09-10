import 'package:flutter/material.dart';
import '../../data/repos/settings_repo.dart';
import 'package:go_router/go_router.dart';

class ChallengesScreen extends StatelessWidget {
  const ChallengesScreen({Key? key}) : super(key: key);
  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Challenges')),
      body: FutureBuilder<List<String>>(
          future: SettingsRepo().loadGuardedApps(),
          builder: (context, snap) {
            final apps = snap.data ?? [];
            if (apps.isEmpty) {
              return const Center(child: Text('No guarded apps yet. Add one from Home (+).'));
            }
            return ListView(
              children: apps
                  .map((pkg) => ListTile(
                        title: Text(pkg),
                        subtitle: const Text('Guarded • Session starts when app is opened'),
                      ))
                  .toList(),
            );
          }),
    );
  }
}


