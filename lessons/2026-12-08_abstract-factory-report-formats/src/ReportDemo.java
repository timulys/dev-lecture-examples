public final class ReportDemo {
    private static final String TITLE = "주간 주문";
    private static final String ITEM = "연필";
    private static final int ORDERS = 3;

    public static void main(String[] args) {
        if (args.length != 1) {
            throw new IllegalArgumentException("Use mixed, html, text, or title");
        }

        String output = switch (args[0]) {
            case "mixed" -> before(Format.HTML, Format.TEXT, TITLE, ITEM, ORDERS);
            case "html" -> compose(new HtmlReportFactory(), TITLE, ITEM, ORDERS);
            case "text" -> compose(new TextReportFactory(), TITLE, ITEM, ORDERS);
            case "title" -> headingFor(Format.TEXT).render(TITLE);
            default -> throw new IllegalArgumentException("Unknown demo: " + args[0]);
        };
        System.out.println(output);
    }

    enum Format {
        HTML, TEXT
    }

    static String before(
            Format headingFormat, Format tableFormat,
            String title, String item, int orders) {
        Heading heading = headingFor(headingFormat);
        OrderTable table = tableFor(tableFormat);
        return heading.render(title) + "\n" + table.render(item, orders);
    }

    static Heading headingFor(Format format) {
        return switch (format) {
            case HTML -> new HtmlHeading();
            case TEXT -> new TextHeading();
        };
    }

    static OrderTable tableFor(Format format) {
        return switch (format) {
            case HTML -> new HtmlOrderTable();
            case TEXT -> new TextOrderTable();
        };
    }

    interface Heading {
        String render(String title);
    }

    interface OrderTable {
        String render(String item, int orders);
    }

    interface ReportFactory {
        Heading createHeading();
        OrderTable createTable();
    }

    static final class HtmlReportFactory implements ReportFactory {
        public Heading createHeading() {
            return new HtmlHeading();
        }

        public OrderTable createTable() {
            return new HtmlOrderTable();
        }
    }

    static final class TextReportFactory implements ReportFactory {
        public Heading createHeading() {
            return new TextHeading();
        }

        public OrderTable createTable() {
            return new TextOrderTable();
        }
    }

    static String compose(
            ReportFactory factory, String title, String item, int orders) {
        Heading heading = factory.createHeading();
        OrderTable table = factory.createTable();
        return heading.render(title) + "\n" + table.render(item, orders);
    }

    static final class HtmlHeading implements Heading {
        public String render(String title) {
            return "<h1>" + escapeText(title) + "</h1>";
        }
    }

    static final class TextHeading implements Heading {
        public String render(String title) {
            return title;
        }
    }

    static final class HtmlOrderTable implements OrderTable {
        public String render(String item, int orders) {
            String label = escapeText(item);
            return String.join("\n",
                    "<table>",
                    "<tr><th>상품</th><th>주문 수</th></tr>",
                    "<tr><td>" + label + "</td><td>" + orders + "</td></tr>",
                    "</table>");
        }
    }

    static final class TextOrderTable implements OrderTable {
        public String render(String item, int orders) {
            return "상품 | 주문 수\n" + item + " | " + orders;
        }
    }

    private static String escapeText(String input) {
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
