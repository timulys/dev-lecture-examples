public final class ReportDemoTest {
    public static void main(String[] args) {
        String title = "주간 주문";
        String item = "연필";
        int orders = 3;
        String mixed = "<h1>주간 주문</h1>\n상품 | 주문 수\n연필 | 3";
        String html = String.join("\n",
                "<h1>주간 주문</h1>",
                "<table>",
                "<tr><th>상품</th><th>주문 수</th></tr>",
                "<tr><td>연필</td><td>3</td></tr>",
                "</table>");
        String text = "주간 주문\n상품 | 주문 수\n연필 | 3";

        expect("형식 혼합", mixed, ReportDemo.before(
                ReportDemo.Format.HTML, ReportDemo.Format.TEXT, title, item, orders));
        expect("기존 방식에서도 형식을 맞춘 호출", html, ReportDemo.before(
                ReportDemo.Format.HTML, ReportDemo.Format.HTML, title, item, orders));
        expect("HTML 팩토리", html, ReportDemo.compose(
                new ReportDemo.HtmlReportFactory(), title, item, orders));
        expect("텍스트 팩토리", text, ReportDemo.compose(
                new ReportDemo.TextReportFactory(), title, item, orders));
        expect("제목만 만드는 함수", title,
                ReportDemo.headingFor(ReportDemo.Format.TEXT).render(title));

        String zero = "오늘 주문\n상품 | 주문 수\n노트 | 0";
        expect("다른 입력의 주문 수 보존", zero, ReportDemo.compose(
                new ReportDemo.TextReportFactory(), "오늘 주문", "노트", 0));
        expect("HTML 제목 텍스트 인코딩", "<h1>A &amp; B &lt; C</h1>",
                ReportDemo.headingFor(ReportDemo.Format.HTML).render("A & B < C"));

        ReportDemo.ReportFactory mixedFactory = new ReportDemo.ReportFactory() {
            public ReportDemo.Heading createHeading() {
                return new ReportDemo.HtmlHeading();
            }

            public ReportDemo.OrderTable createTable() {
                return new ReportDemo.TextOrderTable();
            }
        };
        expect("섞어 만든 팩토리도 인터페이스 조건을 충족함", mixed,
                ReportDemo.compose(mixedFactory, title, item, orders));
        System.out.println("8개 검증 통과");
    }

    private static void expect(String name, String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError(name + "\n기대 결과\n" + expected
                    + "\n실제 결과\n" + actual);
        }
        System.out.println("통과 · " + name);
    }
}
