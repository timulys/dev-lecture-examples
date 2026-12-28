package lesson.urlencoding;

import java.util.Arrays;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class UrlEncodingApplication {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("demo")) {
            UrlEncodingDemo.main(Arrays.copyOfRange(args, 1, args.length));
            return;
        }
        SpringApplication.run(UrlEncodingApplication.class, args);
    }
}
