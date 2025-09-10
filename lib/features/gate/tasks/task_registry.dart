import 'task_base.dart';
import 'math_quiz_task.dart';
import 'breathing_task.dart';
import 'task_types.dart';

class TaskRegistry {
  static Task defaultTask() => MathQuizTask();

  static Task byType(TaskType type) {
    switch (type) {
      case TaskType.mathQuiz:
        return MathQuizTask();
      case TaskType.breathing60:
        return BreathingTask();
    }
  }
}
