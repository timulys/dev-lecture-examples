package lesson.redisstreams;

import io.lettuce.core.RedisClient;
import io.lettuce.core.StreamMessage;
import io.lettuce.core.api.sync.RedisCommands;
import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

public final class RedisStreamsLesson {
    private static final String A = "worker-a";
    private static final String B = "worker-b";
    private static final long MIN_IDLE_MILLIS = 1_000;

    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !List.of("normal", "recover", "duplicate", "verify").contains(args[1])) {
            throw new IllegalArgumentException("Expected Redis URI and normal|recover|duplicate|verify");
        }
        RedisClient client = RedisClient.create(args[0]);
        try {
            List<String> modes = args[1].equals("verify")
                ? List.of("normal", "recover", "duplicate") : List.of(args[1]);
            for (String mode : modes) {
                run(client, mode);
            }
        } finally {
            client.shutdown();
        }
    }

    private static void run(RedisClient client, String mode) throws Exception {
        var queue = new StreamQueue(mode);
        Path output = Path.of("target", "demo-output", mode);
        var thumbnail = new Thumbnail(output);
        boolean normal = mode.equals("normal");
        boolean wroteBeforeExit = mode.equals("duplicate");

        System.out.printf("[%s]%n", mode);
        String id;
        byte[] firstFile = null;
        try (var connectionA = client.connect()) {
            var redisA = connectionA.sync();
            id = queue.prepare(redisA);
            require("1-0".equals(id), "fixture message ID");
            var first = only(queue.readNew(redisA, A), id);
            showPending(queue, redisA, id, A, 1);
            if (normal || wroteBeforeExit) {
                Path path = thumbnail.write(first);
                verifyImage(path);
                showWrite(A, path, thumbnail);
                firstFile = Files.readAllBytes(path);
            }
            if (normal) {
                finish(queue, redisA, id, A);
                require(thumbnail.writes() == 1, "normal write count");
                return;
            }
        }

        System.out.printf("%s disconnected before XACK%n", A);
        try (var connectionB = client.connect()) {
            var redisB = connectionB.sync();
            showPending(queue, redisB, id, A, 1);
            int newJobs = queue.readNew(redisB, B).size();
            require(newJobs == 0, "new read excludes already delivered work");
            System.out.printf("%s new read=%d%n", B, newJobs);
            int tooYoung = queue.claim(redisB, B, 60_000).size();
            require(tooYoung == 0, "entry should not pass a 60-second threshold");
            System.out.printf("%s claim at min-idle 60000ms=%d%n", B, tooYoung);

            awaitIdle(queue, redisB);
            var recovered = only(queue.claim(redisB, B, MIN_IDLE_MILLIS), id);
            System.out.printf("%s claim at min-idle 1000ms: id=%s%n", B, recovered.getId());
            showPending(queue, redisB, id, B, 2);

            Path path = thumbnail.write(recovered);
            verifyImage(path);
            showWrite(B, path, thumbnail);
            require(thumbnail.writes() == (wroteBeforeExit ? 2 : 1), "recovered write count");
            if (wroteBeforeExit) {
                require(Arrays.equals(firstFile, Files.readAllBytes(path)), "rewritten file bytes differ");
                try (var files = Files.list(output)) {
                    require(files.count() == 1, "deterministic filename should leave one file");
                }
                System.out.println("final files=1 same PNG bytes=true");
            }
            finish(queue, redisB, id, B);
        }
    }

    private static void showPending(StreamQueue queue, RedisCommands<String, String> redis,
                                    String id, String worker, int deliveries) {
        var rows = queue.pending(redis);
        require(rows.size() == 1, "one pending entry");
        var entry = rows.get(0);
        require(entry.getId().equals(id) && entry.getConsumer().equals(worker)
            && entry.getRedeliveryCount() == deliveries, "pending owner, ID and delivery count");
        System.out.printf("pending=%d id=%s owner=%s deliveries=%d%n",
            rows.size(), entry.getId(), entry.getConsumer(), entry.getRedeliveryCount());
    }

    private static void awaitIdle(StreamQueue queue, RedisCommands<String, String> redis)
        throws InterruptedException {
        long started = System.nanoTime();
        while (System.nanoTime() - started < TimeUnit.SECONDS.toNanos(8)) {
            var rows = queue.pending(redis);
            if (!rows.isEmpty() && rows.get(0).getMsSinceLastDelivery() > MIN_IDLE_MILLIS) {
                return;
            }
            Thread.sleep(25);
        }
        throw new IllegalStateException("Pending entry did not reach min-idle threshold");
    }

    private static void finish(StreamQueue queue, RedisCommands<String, String> redis,
                               String id, String worker) {
        long confirmed = queue.acknowledge(redis, id);
        require(confirmed == 1 && queue.pending(redis).isEmpty() && queue.length(redis) == 1,
            "XACK clears pending but keeps the stream entry");
        System.out.printf("%s ack=%d pending=0 stream=1%n", worker, confirmed);
    }

    private static StreamMessage<String, String> only(List<StreamMessage<String, String>> rows,
                                                       String id) {
        require(rows.size() == 1 && rows.get(0).getId().equals(id), "one message with original ID");
        return rows.get(0);
    }

    private static void verifyImage(Path path) throws Exception {
        var image = ImageIO.read(path.toFile());
        require(image != null && image.getWidth() == 2 && image.getHeight() == 2
            && image.getRGB(0, 0) == Color.BLUE.getRGB(), "blue 2x2 PNG required");
    }

    private static void showWrite(String worker, Path path, Thumbnail thumbnail) {
        System.out.printf("%s wrote %s total writes=%d%n", worker, path.getFileName(), thumbnail.writes());
    }

    private static void require(boolean condition, String expectation) {
        if (!condition) {
            throw new IllegalStateException(expectation);
        }
    }
}
