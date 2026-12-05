package lecture;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

public final class ListViewTest {
    public static void main(String[] args) {
        ranges();
        replacements();
        clearView();
        originalStructuralChange();
        independentList();
        sharedElements();
        savedValues();
        System.out.println("범위, 양방향 교체, 구간 삭제, 예외, 복사와 상태 보관 검증 통과");
    }

    private static void ranges() {
        List<String> tasks = ListViewLesson.titles();
        require(tasks.subList(1, 4).equals(List.of("검토", "제작", "검수")), "가운데 구간");
        require(tasks.subList(2, 2).isEmpty(), "시작과 끝이 같으면 빈 뷰");
        require(tasks.subList(4, 5).equals(List.of("발송")), "끝 위치에 목록 크기 허용");
        require(tasks.subList(5, 5).isEmpty(), "마지막 경계에서 빈 뷰 허용");
        expectFailure(IndexOutOfBoundsException.class, () -> tasks.subList(-1, 2));
        expectFailure(IndexOutOfBoundsException.class, () -> tasks.subList(0, 6));
        expectFailure(IllegalArgumentException.class, () -> tasks.subList(4, 1));
        require(tasks.equals(ListViewLesson.titles()), "잘못된 구간을 요청해도 원본 유지");
    }

    private static void replacements() {
        List<String> tasks = ListViewLesson.titles();
        List<String> middle = tasks.subList(1, 4);
        middle.set(0, "우선 검토");
        require(tasks.equals(List.of("접수", "우선 검토", "제작", "검수", "발송")), "뷰에서 교체");
        tasks.set(3, "최종 검수");
        require(middle.equals(List.of("우선 검토", "제작", "최종 검수")), "원본에서 교체");
    }

    private static void clearView() {
        List<String> tasks = ListViewLesson.titles();
        List<String> middle = tasks.subList(1, 4);
        middle.clear();
        require(tasks.equals(List.of("접수", "발송")), "선택한 구간만 원본에서 삭제");
        require(middle.isEmpty(), "삭제에 사용한 뷰는 빈 상태");
    }

    private static void originalStructuralChange() {
        List<String> tasks = ListViewLesson.titles();
        List<String> middle = tasks.subList(1, 4);
        tasks.add("보관");
        expectFailure(ConcurrentModificationException.class, middle::size);
        require(tasks.equals(List.of("접수", "검토", "제작", "검수", "발송", "보관")), "추가한 상태 유지");
        require(tasks.subList(1, 4).equals(List.of("검토", "제작", "검수")), "새 뷰로 범위 재선택");
    }

    private static void independentList() {
        List<String> tasks = ListViewLesson.titles();
        List<String> saved = new ArrayList<>(tasks.subList(1, 4));
        tasks.add("보관");
        saved.set(0, "보류 검토");
        require(tasks.equals(List.of("접수", "검토", "제작", "검수", "발송", "보관")), "복사본 교체와 원본 독립");
        require(saved.equals(List.of("보류 검토", "제작", "검수")), "원본 추가와 복사본 독립");
    }

    private static void sharedElements() {
        List<Task> tasks = ListViewLesson.sampleTasks();
        List<Task> saved = new ArrayList<>(tasks.subList(1, 4));
        require(tasks != saved && tasks.get(1) == saved.get(0), "리스트는 다르고 첫 원소 객체는 공유");
        saved.get(0).finish();
        require(tasks.get(1).isDone() && saved.get(0).isDone(), "공유 객체의 상태");
        require(!tasks.get(2).isDone(), "다른 원소의 상태는 유지");
    }

    private static void savedValues() {
        List<Task> tasks = ListViewLesson.sampleTasks();
        List<TaskState> states = ListViewLesson.snapshotOf(tasks.subList(1, 4));
        tasks.get(1).finish();
        require(tasks.get(1).isDone(), "현재 검토 작업 완료");
        require(states.equals(List.of(
                new TaskState("검토", false), new TaskState("제작", false), new TaskState("검수", false)
        )), "저장한 세 원소의 상태와 순서 유지");
    }

    private static void expectFailure(Class<? extends RuntimeException> type, Runnable call) {
        try {
            call.run();
        } catch (RuntimeException failure) {
            require(failure.getClass() == type, "예상과 다른 예외: " + failure);
            return;
        }
        throw new AssertionError("예외가 발생하지 않았습니다: " + type.getSimpleName());
    }

    private static void require(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
