package lesson.spark;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.spark.sql.Dataset;
import org.apache.spark.sql.Row;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.sql.types.DataTypes;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.apache.spark.sql.functions.input_file_name;
import static org.apache.spark.sql.functions.spark_partition_id;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderReportTest {

    private static SparkSession spark;

    @BeforeAll
    static void startSpark() {
        spark = OrderReport.localSession();
    }

    @AfterAll
    static void stopSpark() {
        spark.stop();
    }

    @Test
    void readAndFilterShippingRows() {
        Dataset<Row> orders = OrderReport.readOrders(spark);
        assertEquals(2, orders.rdd().getNumPartitions());
        Map<Integer, List<String>> filesByPartition = orders
            .select(spark_partition_id(), input_file_name())
            .collectAsList().stream()
            .collect(Collectors.groupingBy(row -> row.getInt(0),
                Collectors.mapping(row -> row.getString(1), Collectors.toList())));
        assertEquals(2, filesByPartition.size());
        List<String> fileNames = filesByPartition.values().stream()
            .map(files -> {
                assertEquals(3, files.size());
                assertEquals(1, files.stream().distinct().count());
                String file = files.get(0);
                return file.substring(file.lastIndexOf('/') + 1);
            })
            .sorted()
            .toList();
        assertEquals(List.of("warehouse-a.csv", "warehouse-b.csv"), fileNames);
        assertEquals(DataTypes.IntegerType, orders.schema().apply("units").dataType());

        Dataset<Row> shipped = OrderReport.selectOrders(orders, "SHIPPED");
        assertEquals(List.of("region", "units"), Arrays.asList(shipped.columns()));
        assertFalse(shipped.queryExecution().executedPlan().toString().contains("Exchange"));
        assertEquals(List.of("east=2", "east=5", "west=1", "west=4"),
            shipped.collectAsList().stream()
                .map(row -> row.getString(0) + "=" + row.getInt(1))
                .sorted()
                .toList());
    }

    @Test
    void combinePartialSumsForTheSameRegion() {
        Dataset<Row> totals = totalsFor("SHIPPED");
        String plan = totals.queryExecution().executedPlan().toString();
        assertTrue(plan.contains("partial_sum"), plan);
        assertTrue(plan.contains("Exchange hashpartitioning(region#"), plan);
        assertEquals(DataTypes.LongType, totals.schema().apply("total_units").dataType());
        assertEquals(Map.of("east", 7L, "west", 5L), asTotals(totals));
    }

    @Test
    void changingTheStatusChangesTheRowsThatContribute() {
        assertEquals(Map.of("east", 9L, "west", 7L), asTotals(totalsFor("CANCELLED")));
        assertEquals(Map.of(), asTotals(totalsFor("UNKNOWN")));
    }

    @Test
    void planningDoesNotSubmitAJobForThisQuery() throws Exception {
        var context = spark.sparkContext();
        context.setJobGroup("plan-and-action", "Observe planning and execution", false);
        try {
            Dataset<Row> totals = totalsFor("SHIPPED");
            totals.explain();
            context.listenerBus().waitUntilEmpty(10_000);
            assertEquals(0, context.statusTracker().getJobIdsForGroup("plan-and-action").length);

            assertEquals(Map.of("east", 7L, "west", 5L), asTotals(totals));
            context.listenerBus().waitUntilEmpty(10_000);
            assertTrue(context.statusTracker().getJobIdsForGroup("plan-and-action").length > 0);
        } finally {
            context.clearJobGroup();
        }
    }

    private static Dataset<Row> totalsFor(String status) {
        return OrderReport.totalByRegion(
            OrderReport.selectOrders(OrderReport.readOrders(spark), status));
    }

    private static Map<String, Long> asTotals(Dataset<Row> totals) {
        return totals.collectAsList().stream().collect(
            Collectors.toMap(row -> row.getString(0), row -> row.getLong(1)));
    }
}
