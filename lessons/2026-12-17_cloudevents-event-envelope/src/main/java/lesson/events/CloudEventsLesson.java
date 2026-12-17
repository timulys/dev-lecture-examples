package lesson.events;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CloudEventsLesson {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("demo")) {
            EventDemo.run();
            return;
        }
        SpringApplication.run(CloudEventsLesson.class, args);
    }
}
