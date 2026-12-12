package lesson.prefetch;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;
import com.rabbitmq.client.Delivery;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class PrefetchLesson {
    private static final int WORKER_PREFETCH = 1;

    private PrefetchLesson() {
    }

    public static void main(String[] args) throws Exception {
        String scenario = args.length == 0 ? "all" : args[0];
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("127.0.0.1");
        factory.setPort(Integer.parseInt(
                System.getenv().getOrDefault("RABBITMQ_LESSON_PORT", "5678")));
        factory.setUsername("lesson");
        factory.setPassword("lesson-local");
        factory.setAutomaticRecoveryEnabled(false);

        try (Connection connection = factory.newConnection()) {
            switch (scenario) {
                case "window" -> oneWorker(connection);
                case "workers" -> twoWorkers(connection, WORKER_PREFETCH);
                case "workers-2" -> twoWorkers(connection, 2);
                case "retry" -> redelivery(connection);
                case "modes" -> acknowledgementModes(connection);
                case "all" -> {
                    oneWorker(connection);
                    twoWorkers(connection, 1);
                    twoWorkers(connection, 2);
                    redelivery(connection);
                    acknowledgementModes(connection);
                    System.out.println("모든 실행 검증 통과");
                }
                default -> throw new IllegalArgumentException("알 수 없는 예제: " + scenario);
            }
        }
    }

    private static void oneWorker(Connection connection) throws Exception {
        try (Channel channel = connection.createChannel()) {
            String queue = newQueue(channel);
            publish(channel, queue, 1, 3);

            channel.basicQos(2);
            var inbox = subscribe(channel, queue, false);
            Delivery first = take(inbox);
            Delivery second = take(inbox);
            requireJobs(List.of(1, 2), List.of(first, second));
            requireReady(channel, queue, 1);
            System.out.println("프리페치 2 | 확인 전 배달: [1, 2] | 큐 대기: 1");

            ack(channel, first);
            Delivery third = take(inbox);
            requireJobs(List.of(3), List.of(third));
            requireReady(channel, queue, 0);
            System.out.println("1번 확인 뒤 | 새 배달: 3 | 확인 대기: [2, 3]");

            ack(channel, second);
            ack(channel, third);
        }
    }

    private static void twoWorkers(Connection connection, int prefetch) throws Exception {
        try (Channel channel = connection.createChannel()) {
            String queue = newQueue(channel);
            channel.basicQos(prefetch);
            var slowInbox = subscribe(channel, queue, false);
            publish(channel, queue, 1, 2);

            var slowJobs = new ArrayList<Delivery>();
            for (int i = 0; i < prefetch; i++) {
                slowJobs.add(take(slowInbox));
            }
            requireReady(channel, queue, 2 - prefetch);

            var fastInbox = subscribe(channel, queue, false);
            publish(channel, queue, 3, 4);
            var fastJobs = new ArrayList<Delivery>();
            for (int i = prefetch; i < 4; i++) {
                Delivery job = take(fastInbox);
                fastJobs.add(job);
                ack(channel, job);
            }

            var expectedSlow = prefetch == 1 ? List.of(1) : List.of(1, 2);
            var expectedFast = prefetch == 1 ? List.of(2, 3, 4) : List.of(3, 4);
            requireJobs(expectedSlow, slowJobs);
            requireJobs(expectedFast, fastJobs);
            requireReady(channel, queue, 0);
            System.out.printf("프리페치 %d | 느린 작업자 배정: %s | 빠른 작업자 완료: %s%n",
                    prefetch, jobNumbers(slowJobs), jobNumbers(fastJobs));

            for (Delivery job : slowJobs) {
                ack(channel, job);
            }
        }
    }

    private static void redelivery(Connection connection) throws Exception {
        try (Channel replacement = connection.createChannel()) {
            String queue = newQueue(replacement);
            publish(replacement, queue, 1, 1);

            try (Channel original = connection.createChannel()) {
                original.basicQos(1);
                Delivery pending = take(subscribe(original, queue, false));
                requireJobs(List.of(1), List.of(pending));
                if (pending.getEnvelope().isRedeliver()) {
                    throw new IllegalStateException("첫 배달은 재전달이 아닙니다.");
                }
            }

            replacement.basicQos(1);
            Delivery retried = take(subscribe(replacement, queue, false));
            requireJobs(List.of(1), List.of(retried));
            if (!retried.getEnvelope().isRedeliver()) {
                throw new IllegalStateException("채널 종료 뒤 재전달 표시가 필요합니다.");
            }
            ack(replacement, retried);
            System.out.println("채널 종료 뒤 | 새 소비자 배달: 1 | 재전달: true");
        }
    }

    private static void acknowledgementModes(Connection connection) throws Exception {
        try (Channel channel = connection.createChannel()) {
            String queue = newQueue(channel);
            publish(channel, queue, 1, 3);
            channel.basicQos(0);
            var manual = subscribe(channel, queue, false);
            var jobs = List.of(take(manual), take(manual), take(manual));
            requireJobs(List.of(1, 2, 3), jobs);
            System.out.println("프리페치 0, 수동 확인 | 확인 전 배달: [1, 2, 3]");
            for (Delivery job : jobs) {
                ack(channel, job);
            }
        }

        try (Channel channel = connection.createChannel()) {
            String queue = newQueue(channel);
            publish(channel, queue, 1, 3);
            channel.basicQos(1);
            var automatic = subscribe(channel, queue, true);
            requireJobs(List.of(1, 2, 3),
                    List.of(take(automatic), take(automatic), take(automatic)));
            System.out.println("프리페치 1, 자동 확인 | 앱의 확인 없이 배달: [1, 2, 3]");
        }
    }

    private static BlockingQueue<Delivery> subscribe(
            Channel channel, String queue, boolean autoAck) throws IOException {
        var inbox = new LinkedBlockingQueue<Delivery>();
        DeliverCallback receive = (tag, delivery) -> inbox.add(delivery);
        channel.basicConsume(queue, autoAck, receive, tag -> {});
        return inbox;
    }

    private static void ack(Channel channel, Delivery job) throws IOException {
        long tag = job.getEnvelope().getDeliveryTag();
        channel.basicAck(tag, false);
    }

    private static String newQueue(Channel channel) throws IOException {
        // 이 연결에서만 사용하는 임시 클래식 큐입니다.
        return channel.queueDeclare("", false, true, false,
                java.util.Map.of("x-queue-type", "classic")).getQueue();
    }

    private static void publish(Channel channel, String queue, int first, int last)
            throws Exception {
        channel.confirmSelect();
        for (int number = first; number <= last; number++) {
            byte[] body = Integer.toString(number).getBytes(StandardCharsets.UTF_8);
            channel.basicPublish("", queue, null, body);
        }
        channel.waitForConfirmsOrDie(5_000);
    }

    private static Delivery take(BlockingQueue<Delivery> inbox) throws InterruptedException {
        Delivery delivery = inbox.poll(5, TimeUnit.SECONDS);
        if (delivery == null) {
            throw new IllegalStateException("기대한 배달이 도착하지 않았습니다.");
        }
        return delivery;
    }

    private static void requireReady(Channel channel, String queue, int expected)
            throws IOException {
        int actual = channel.queueDeclarePassive(queue).getMessageCount();
        if (expected != actual) {
            throw new IllegalStateException("큐 대기 예상 " + expected + ", 실제 " + actual);
        }
    }

    private static List<Integer> jobNumbers(List<Delivery> deliveries) {
        return deliveries.stream()
                .map(job -> new String(job.getBody(), StandardCharsets.UTF_8))
                .map(Integer::parseInt)
                .toList();
    }

    private static void requireJobs(List<Integer> expected, List<Delivery> deliveries) {
        List<Integer> actual = jobNumbers(deliveries);
        if (!expected.equals(actual)) {
            throw new IllegalStateException("작업 번호 예상 " + expected + ", 실제 " + actual);
        }
    }
}
