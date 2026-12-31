package lesson.spark;

import java.io.IOException;
import java.util.List;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;

import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.sum;

public final class OrderReport {

    private OrderReport() {
    }

    public static void main(String[] args) throws IOException {
        String mode = args.length == 0 ? "summary" : args[0];
        if (!List.of("plan", "preview", "summary", "cancelled").contains(mode)) {
            throw new IllegalArgumentException("Expected plan, preview, summary or cancelled");
        }

        try (SparkSession spark = localSession()) {
            Dataset<Row> orders = readOrders(spark);
            String status = mode.equals("cancelled") ? "CANCELLED" : "SHIPPED";
            Dataset<Row> selected = selectOrders(orders, status);

            if (mode.equals("preview")) {
                selected.explain();
                selected.collectAsList().stream()
                    .map(row -> row.getString(0) + "=" + row.getInt(1))
                    .sorted()
                    .forEach(System.out::println);
                return;
            }

            Dataset<Row> totals = totalByRegion(selected);
            totals.explain();
            if (mode.equals("plan")) {
                System.out.println("PLAN_ONLY");
                return;
            }

            List<Row> results = totals.collectAsList();
            results.stream()
                .map(row -> row.getString(0) + "=" + row.getLong(1))
                .sorted()
                .forEach(System.out::println);
        }
    }

    static SparkSession localSession() {
        return SparkSession.builder()
            .appName("spark-order-summary")
            .master("local[2]")
            .config("spark.driver.host", "127.0.0.1")
            .config("spark.driver.bindAddress", "127.0.0.1")
            .config("spark.ui.enabled", "false")
            .config("spark.sql.adaptive.enabled", "false")
            .config("spark.sql.shuffle.partitions", "2")
            .config("spark.sql.files.maxPartitionBytes", "1048576")
            .config("spark.sql.files.openCostInBytes", "1048576")
            .getOrCreate();
    }

    static Dataset<Row> readOrders(SparkSession spark) {
        return spark.read()
            .option("header", "true")
            .schema("order_id INT, region STRING, status STRING, units INT")
            .csv("src/main/resources/orders");
    }

    static Dataset<Row> selectOrders(Dataset<Row> orders, String status) {
        return orders.filter(col("status").equalTo(status))
            .select("region", "units");
    }

    static Dataset<Row> totalByRegion(Dataset<Row> selected) {
        return selected.groupBy("region")
            .agg(sum("units").alias("total_units"));
    }
}
