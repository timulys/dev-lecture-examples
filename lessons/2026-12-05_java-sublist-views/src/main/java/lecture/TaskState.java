package lecture;

record TaskState(String title, boolean done) {
    static TaskState from(Task task) {
        return new TaskState(task.title(), task.isDone());
    }
}
