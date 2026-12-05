package lecture;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

public final class ListViewLesson {
    private ListViewLesson() {
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("실행할 예제 이름을 하나 적어 주세요.");
        }
        switch (args[0]) {
            case "preview" -> preview();
            case "range" -> range();
            case "replace" -> replace();
            case "clear" -> clear();
            case "invalidate" -> invalidate();
            case "copy" -> copy();
            case "elements" -> elements();
            case "snapshot" -> snapshot();
            default -> throw new IllegalArgumentException("알 수 없는 예제: " + args[0]);
        }
    }

    private static void preview() {
        List<String> tasks = titles();
        List<String> middle = tasks.subList(1, 4);
        middle.set(0, "우선 검토");
        System.out.println("부분 목록의 첫 작업: " + middle.get(0));
        System.out.println("원본 목록의 두 번째 작업: " + tasks.get(1));
    }

    private static void range() {
        List<String> tasks = titles();
        System.out.println("가운데 세 건: " + tasks.subList(1, 4));
        System.out.println("시작과 끝이 같은 범위: " + tasks.subList(2, 2));
        System.out.println("마지막 한 건: " + tasks.subList(4, 5));
    }

    private static void replace() {
        List<String> tasks = titles();
        List<String> middle = tasks.subList(1, 4);

        middle.set(0, "우선 검토");
        System.out.println("부분 목록에서 교체한 뒤 원본: " + tasks);

        tasks.set(3, "최종 검수");
        System.out.println("원본에서 교체한 뒤 부분 목록: " + middle);
    }

    private static void clear() {
        List<String> tasks = titles();
        List<String> middle = tasks.subList(1, 4);

        middle.clear();
        System.out.println("가운데 세 건을 지운 뒤 원본: " + tasks);
        System.out.println("삭제에 사용한 부분 목록: " + middle);
    }

    private static void invalidate() {
        List<String> tasks = titles();
        List<String> middle = tasks.subList(1, 4);

        tasks.add("보관");
        try {
            System.out.println("이전 부분 목록 크기: " + middle.size());
        } catch (ConcurrentModificationException ex) {
            System.out.println("이전 부분 목록 읽기: " + ex.getClass().getSimpleName());
        }
        System.out.println("원본에서 새로 고른 범위: " + tasks.subList(1, 4));
    }

    private static void copy() {
        List<String> tasks = titles();

        List<String> saved = new ArrayList<>(tasks.subList(1, 4));
        tasks.add("보관");
        saved.set(0, "보류 검토");

        System.out.println("원본 목록: " + tasks);
        System.out.println("따로 보관한 목록: " + saved);
    }

    private static void elements() {
        List<Task> tasks = sampleTasks();
        List<Task> saved = new ArrayList<>(tasks.subList(1, 4));

        saved.get(0).finish();
        System.out.println("원본의 검토 완료 상태: " + tasks.get(1).isDone());
        System.out.println("복사 목록의 검토 완료 상태: " + saved.get(0).isDone());
        System.out.println("같은 검토 객체인가: " + (tasks.get(1) == saved.get(0)));
    }

    private static void snapshot() {
        List<Task> tasks = sampleTasks();

        List<TaskState> savedStates = snapshotOf(tasks.subList(1, 4));
        tasks.get(1).finish();
        System.out.println("현재 검토 완료 상태: " + tasks.get(1).isDone());
        System.out.println("보관한 검토 완료 상태: " + savedStates.get(0).done());
    }

    static List<TaskState> snapshotOf(List<Task> tasks) {
        List<TaskState> states = new ArrayList<>();
        for (Task task : tasks) {
            states.add(TaskState.from(task));
        }
        return states;
    }

    static List<String> titles() {
        return new ArrayList<>(List.of("접수", "검토", "제작", "검수", "발송"));
    }

    static List<Task> sampleTasks() {
        List<Task> tasks = new ArrayList<>();
        for (String title : titles()) {
            tasks.add(new Task(title));
        }
        return tasks;
    }
}
