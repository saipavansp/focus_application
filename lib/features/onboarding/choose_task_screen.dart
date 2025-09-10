import 'package:flutter/material.dart';
import '../../data/repos/settings_repo.dart';
import '../gate/tasks/task_types.dart';

class ChooseTaskScreen extends StatefulWidget {
  const ChooseTaskScreen({Key? key}) : super(key: key);

  @override
  State<ChooseTaskScreen> createState() => _ChooseTaskScreenState();
}

class _ChooseTaskScreenState extends State<ChooseTaskScreen> {
  TaskType _selected = TaskType.mathQuiz;
  final TextEditingController _minutes = TextEditingController(text: '15');

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Default Task & Unlock')),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Default Task'),
            DropdownButton<TaskType>(
              value: _selected,
              items: const [
                DropdownMenuItem(value: TaskType.mathQuiz, child: Text('Math Quiz')),
                DropdownMenuItem(value: TaskType.breathing60, child: Text('Breathing (60s)')),
              ],
              onChanged: (v) => setState(() => _selected = v ?? TaskType.mathQuiz),
            ),
            const SizedBox(height: 16),
            const Text('Unlock Minutes'),
            TextField(controller: _minutes, keyboardType: TextInputType.number),
            const Spacer(),
            ElevatedButton(
                onPressed: () async {
                  final s = await SettingsRepo().load();
                  final newS = s.copyWith(
                      defaultTask: taskTypeToString(_selected),
                      defaultUnlockMinutes: int.tryParse(_minutes.text) ?? s.defaultUnlockMinutes);
                  await SettingsRepo().save(newS);
                  if (context.mounted) Navigator.of(context).maybePop(true);
                },
                child: const Text('Save'))
          ],
        ),
      ),
    );
  }
}


