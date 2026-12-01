package lecture;

import org.springframework.beans.factory.BeanNotOfRequiredTypeException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.context.support.GenericApplicationContext;

public final class ContextHierarchyLesson {
    record ShippingPolicy(int days) {}

    // slide:parent:start
    static GenericApplicationContext createParent() {
        var parent = new GenericApplicationContext();
        parent.registerBean("shippingPolicy", ShippingPolicy.class,
                () -> new ShippingPolicy(2));
        parent.refresh();
        return parent;
    }
    // slide:parent:end

    // slide:child:start
    static GenericApplicationContext createModule(GenericApplicationContext parent) {
        var module = new GenericApplicationContext(parent);
        module.refresh();
        return module;
    }
    // slide:child:end

    // slide:island:start
    static GenericApplicationContext createIsland(GenericApplicationContext parent) {
        var island = new GenericApplicationContext(parent);
        island.registerBean("shippingPolicy", ShippingPolicy.class,
                () -> new ShippingPolicy(4));
        island.registerBean("pickupDesk", String.class, () -> "섬 물류센터");
        island.refresh();
        return island;
    }
    // slide:island:end

    static ShippingPolicy policy(GenericApplicationContext context) {
        return context.getBean("shippingPolicy", ShippingPolicy.class);
    }

    static void showShared() {
        try (var parent = createParent();
             var city = createModule(parent);
             var island = createModule(parent)) {
            // slide:share:start
            var cityPolicy = city.getBean("shippingPolicy", ShippingPolicy.class);
            var islandPolicy = island.getBean("shippingPolicy", ShippingPolicy.class);
            System.out.println("도심=" + cityPolicy.days() + "일");
            System.out.println("섬=" + islandPolicy.days() + "일");
            System.out.println("같은 객체=" + (cityPolicy == islandPolicy));
            // slide:share:end
        }
    }

    static void showShadow() {
        try (var parent = createParent();
             var city = createModule(parent);
             var island = createIsland(parent)) {
            // slide:shadow:start
            var parentPolicy = parent.getBean("shippingPolicy", ShippingPolicy.class);
            var cityPolicy = city.getBean("shippingPolicy", ShippingPolicy.class);
            var islandPolicy = island.getBean("shippingPolicy", ShippingPolicy.class);
            System.out.println("부모=" + parentPolicy.days() + "일");
            System.out.println("도심=" + cityPolicy.days() + "일");
            System.out.println("섬=" + islandPolicy.days() + "일");
            System.out.println("부모와 도심은 같은 객체=" + (parentPolicy == cityPolicy));
            // slide:shadow:end
        }
    }

    // slide:desk:start
    static String deskResult(GenericApplicationContext context) {
        try {
            return context.getBean("pickupDesk", String.class);
        } catch (NoSuchBeanDefinitionException missing) {
            return missing.getClass().getSimpleName();
        }
    }
    // slide:desk:end

    static void showDesk() {
        try (var parent = createParent();
             var city = createModule(parent);
             var island = createIsland(parent)) {
            System.out.println("섬=" + deskResult(island));
            System.out.println("부모=" + deskResult(parent));
            System.out.println("도심=" + deskResult(city));
        }
    }

    static GenericApplicationContext createWrongTypeModule(GenericApplicationContext parent) {
        var module = new GenericApplicationContext(parent);
        module.registerBean("shippingPolicy", String.class, () -> "배송 안내");
        module.refresh();
        return module;
    }

    static void showTypeMismatch() {
        try (var parent = createParent(); var module = createWrongTypeModule(parent)) {
            // slide:type:start
            System.out.println("이름만 조회=" + module.getBean("shippingPolicy"));
            try {
                module.getBean("shippingPolicy", ShippingPolicy.class);
            } catch (BeanNotOfRequiredTypeException mismatch) {
                System.out.println(mismatch.getClass().getSimpleName());
            }
            System.out.println("부모=" + policy(parent).days() + "일");
            // slide:type:end
        }
    }

    static GenericApplicationContext createFlat() {
        var context = new GenericApplicationContext();
        // slide:flat:start
        context.registerBean("cityPolicy", ShippingPolicy.class, () -> new ShippingPolicy(2));
        context.registerBean("islandPolicy", ShippingPolicy.class, () -> new ShippingPolicy(4));
        context.refresh();
        // slide:flat:end
        return context;
    }

    static void showFlat() {
        try (var context = createFlat()) {
            System.out.println("도심=" + context.getBean("cityPolicy", ShippingPolicy.class).days() + "일");
            System.out.println("섬=" + context.getBean("islandPolicy", ShippingPolicy.class).days() + "일");
        }
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("실행할 예제 이름을 지정해 주세요.");
        }
        switch (args[0]) {
            case "share" -> showShared();
            case "shadow" -> showShadow();
            case "desk" -> showDesk();
            case "type" -> showTypeMismatch();
            case "flat" -> showFlat();
            case "test" -> LessonChecks.run();
            default -> throw new IllegalArgumentException("등록되지 않은 예제입니다.");
        }
    }
}
