package lecture;

final class Task {
    private final String title;
    private boolean done;

    Task(String title) {
        this.title = title;
    }

    String title() {
        return title;
    }

    boolean isDone() {
        return done;
    }

    void finish() {
        done = true;
    }
}
