package lecture;

import org.springframework.beans.factory.BeanNotOfRequiredTypeException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.SpringVersion;

import static lecture.ContextHierarchyLesson.*;

final class LessonChecks {
    private LessonChecks() {}

    static void run() {
        verifySharing();
        verifyShadowAndVisibility();
        verifyTypeMismatch();
        verifyFlat();
        verifyChildClose();
        System.out.println("JDK " + Runtime.version());
        System.out.println("Spring Framework " + SpringVersion.getVersion());
    }

    private static void verifySharing() {
        try (var parent = createParent();
             var city = createModule(parent);
             var island = createModule(parent)) {
            check("부모 공통 정책은 2일", policy(parent).days() == 2);
            check("도심과 섬은 부모 객체를 공유", policy(city) == policy(parent)
                    && policy(city) == policy(island));
        }
    }

    private static void verifyShadowAndVisibility() {
        try (var parent = createParent();
             var city = createModule(parent);
             var island = createIsland(parent)) {
            check("섬에 등록한 4일 정책을 먼저 선택", policy(island).days() == 4);
            check("부모 정책과 도심 정책은 같은 2일 객체",
                    policy(parent).days() == 2 && policy(parent) == policy(city));
            check("섬 정책과 부모 정책은 서로 다른 객체", policy(island) != policy(parent));
            check("섬 물류센터는 섬에서 조회", "섬 물류센터".equals(deskResult(island)));
            check("부모에서는 섬 전용 이름을 찾지 못함",
                    "NoSuchBeanDefinitionException".equals(deskResult(parent)));
            check("도심에서는 섬 전용 이름을 찾지 못함",
                    "NoSuchBeanDefinitionException".equals(deskResult(city)));
        }
        try (var isolated = new GenericApplicationContext()) {
            isolated.refresh();
            expect("독립 컨텍스트에서는 공통 정책을 찾지 못함",
                    NoSuchBeanDefinitionException.class, () -> policy(isolated));
        }
    }

    private static void verifyTypeMismatch() {
        try (var parent = createParent(); var module = createWrongTypeModule(parent)) {
            check("이름 조회는 자식의 문자열을 반환",
                    "배송 안내".equals(module.getBean("shippingPolicy")));
            expect("타입이 다르면 부모로 넘어가지 않음",
                    BeanNotOfRequiredTypeException.class, () -> policy(module));
            check("타입 오류 뒤에도 부모의 2일 정책 조회 가능", policy(parent).days() == 2);
        }
    }

    private static void verifyFlat() {
        try (var context = createFlat()) {
            check("한 컨텍스트에서도 서로 다른 이름으로 두 정책 선택",
                    context.getBean("cityPolicy", ShippingPolicy.class).days() == 2
                    && context.getBean("islandPolicy", ShippingPolicy.class).days() == 4);
        }
    }

    private static void verifyChildClose() {
        try (var parent = createParent(); var city = createModule(parent)) {
            try (var island = createIsland(parent)) {
                check("종료 전 섬 전용 물류센터 존재", "섬 물류센터".equals(deskResult(island)));
            }
            check("섬을 닫은 뒤에도 부모와 도심에서 공통 정책 조회",
                    parent.isActive() && city.isActive() && policy(city) == policy(parent));
        }
    }

    private static void check(String label, boolean condition) {
        if (!condition) {
            throw new AssertionError(label);
        }
        System.out.println("PASS " + label);
    }

    private static void expect(String label, Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException actual) {
            if (!type.isInstance(actual)) {
                throw new AssertionError(label, actual);
            }
            System.out.println("PASS " + label);
            return;
        }
        throw new AssertionError(label + ": 예외가 발생하지 않았습니다.");
    }
}
