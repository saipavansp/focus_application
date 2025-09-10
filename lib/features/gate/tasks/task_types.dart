enum TaskType {
  mathQuiz,
  breathing60,
}

TaskType taskTypeFromString(String value) {
  switch (value) {
    case 'mathQuiz':
      return TaskType.mathQuiz;
    case 'breathing60':
      return TaskType.breathing60;
    default:
      return TaskType.mathQuiz;
  }
}

String taskTypeToString(TaskType type) {
  switch (type) {
    case TaskType.mathQuiz:
      return 'mathQuiz';
    case TaskType.breathing60:
      return 'breathing60';
  }
}
