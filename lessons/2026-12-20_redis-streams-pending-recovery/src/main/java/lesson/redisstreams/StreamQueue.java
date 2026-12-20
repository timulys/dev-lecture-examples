package lesson.redisstreams;

import io.lettuce.core.Consumer;
import io.lettuce.core.Limit;
import io.lettuce.core.Range;
import io.lettuce.core.StreamMessage;
import io.lettuce.core.XAddArgs;
import io.lettuce.core.XAutoClaimArgs;
import io.lettuce.core.XReadArgs.StreamOffset;
import io.lettuce.core.api.sync.RedisCommands;
import io.lettuce.core.models.stream.PendingMessage;
import java.util.List;
import java.util.Map;

final class StreamQueue {
    static final String GROUP = "thumbnail-workers";
    private final String stream;

    StreamQueue(String mode) {
        stream = "lesson:thumbnail:" + mode;
    }

    String prepare(RedisCommands<String, String> redis) {
        String id = redis.xadd(stream, new XAddArgs().id("1-0"), Map.of("image", "sample.png"));
        redis.xgroupCreate(StreamOffset.from(stream, "0-0"), GROUP);
        return id;
    }

    List<StreamMessage<String, String>> readNew(RedisCommands<String, String> redis, String worker) {
        return redis.xreadgroup(Consumer.from(GROUP, worker), StreamOffset.lastConsumed(stream));
    }

    List<PendingMessage> pending(RedisCommands<String, String> redis) {
        return redis.xpending(stream, GROUP, Range.unbounded(), Limit.from(10));
    }

    List<StreamMessage<String, String>> claim(RedisCommands<String, String> redis, String worker,
                                              long minIdleMillis) {
        var args = new XAutoClaimArgs<String>()
            .consumer(Consumer.from(GROUP, worker))
            .minIdleTime(minIdleMillis)
            .startId("0-0")
            .count(10);
        return redis.xautoclaim(stream, args).getMessages();
    }

    long acknowledge(RedisCommands<String, String> redis, String id) {
        return redis.xack(stream, GROUP, id);
    }

    long length(RedisCommands<String, String> redis) {
        return redis.xlen(stream);
    }
}
