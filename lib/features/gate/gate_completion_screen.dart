import 'package:flutter/material.dart';

class GateCompletionScreen extends StatelessWidget {
  final bool success;
  final int minutes;
  const GateCompletionScreen({Key? key, required this.success, required this.minutes}) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Gate Result')),
      body: Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(success ? Icons.check_circle : Icons.cancel,
                  color: success ? Colors.green : Colors.red, size: 96),
              const SizedBox(height: 16),
              Text(success ? 'Task completed' : 'Task failed',
                  style: Theme.of(context).textTheme.headlineSmall),
              const SizedBox(height: 8),
              if (success)
                Text('Unlocked for $minutes minute${minutes == 1 ? '' : 's'}',
                    style: Theme.of(context).textTheme.bodyLarge)
              else
                Text('Try again or pick a shorter session.',
                    style: Theme.of(context).textTheme.bodyLarge),
              const SizedBox(height: 24),
              ElevatedButton(
                  onPressed: () => Navigator.of(context).maybePop(true),
                  child: const Text('Continue'))
            ],
          ),
        ),
      ),
    );
  }
}


