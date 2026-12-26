#!/usr/bin/env python3
"""Exercise both Spring servers and the Zipkin API against the packaged example."""

import json
from pathlib import Path
import re
import subprocess
import time
from urllib.error import HTTPError, URLError
from urllib.request import urlopen
from uuid import uuid4

JAR = Path("target/request-tracing.jar")
OUTPUT = Path("target/verification")


def get(port, path):
    try:
        response = urlopen(f"http://127.0.0.1:{port}{path}", timeout=4)
    except HTTPError as error:
        response = error
    with response:
        return response.code, response.headers, response.read().decode()


def ready(port, path):
    for _ in range(100):
        try:
            if get(port, path)[0] == 200:
                return
        except (OSError, URLError):
            pass
        time.sleep(0.2)
    raise RuntimeError(f"Startup failed on port {port}; inspect {OUTPUT}")


def log_line(path, message):
    return next(line for line in path.read_text().splitlines() if line.endswith(message))


def field(line, key):
    return re.search(rf"\b{key}=([^\s\]]+)", line).group(1)


def zipkin_trace(trace_id, filename, minimum=1):
    for _ in range(80):
        code, _, body = get(29411, f"/api/v2/trace/{trace_id}")
        if code == 200:
            spans = json.loads(body)
            if len(spans) >= minimum and any(span.get("kind") == "SERVER" for span in spans):
                (OUTPUT / filename).write_text(json.dumps(spans, indent=2) + "\n")
                return spans
        time.sleep(0.25)
    raise AssertionError(f"Zipkin trace {trace_id} did not arrive")


def endpoint(span):
    return span.get("localEndpoint", {}).get("serviceName"), span.get("kind")


def verify(order_log, stock_log):
    code, first, body = get(28931, "/orders/41")
    assert (code, body) == (200, "accepted")
    code, second, _ = get(28931, "/orders/42")
    assert code == 422
    first_id, second_id = first["X-Request-Id"], second["X-Request-Id"]
    assert first_id and second_id and first_id != second_id
    assert field(log_line(order_log, "order accepted=41"), "requestId") == first_id
    assert field(log_line(order_log, "delivery address missing for order=42"),
                 "requestId") == second_id
    print("PASS local: 41 -> HTTP 200, 42 -> HTTP 422; logs correlate with distinct response IDs")

    code, _, _ = get(28931, "/orders/43/stock?traced=false")
    assert code == 502
    plain_order = log_line(order_log, "stock returned status=503 for order=43")
    plain_stock = log_line(stock_log, "stock request=43 traceparentPresent=false")
    plain_order_trace = field(plain_order, "traceId")
    plain_stock_trace = field(plain_stock, "traceId")
    assert plain_order_trace != plain_stock_trace and "-" not in (plain_order_trace, plain_stock_trace)
    assert {endpoint(s) for s in zipkin_trace(plain_order_trace, "plain-orders.json")} == {("orders", "SERVER")}
    assert {endpoint(s) for s in zipkin_trace(plain_stock_trace, "plain-stock.json")} == {("stock", "SERVER")}
    print(f"PASS plain: no traceparent; separate Zipkin traces {plain_order_trace} and {plain_stock_trace}")

    code, response, _ = get(28931, "/orders/43/stock")
    assert code == 502
    traced_order = [line for line in order_log.read_text().splitlines()
                    if line.endswith("stock returned status=503 for order=43")][-1]
    traced_stock = log_line(stock_log, "stock request=43 traceparentPresent=true")
    trace_id = field(traced_order, "traceId")
    assert re.fullmatch("[0-9a-f]{32}", trace_id)
    assert trace_id == field(traced_stock, "traceId")
    assert field(traced_order, "spanId") != field(traced_stock, "spanId")
    assert field(traced_order, "requestId") == response["X-Request-Id"]
    assert field(traced_order, "requestId") != field(traced_stock, "requestId")
    recorded = zipkin_trace(trace_id, "traced.json", minimum=3)
    assert len(recorded) == 3
    spans = {endpoint(span): span for span in recorded}
    orders_server = spans["orders", "SERVER"]
    orders_client = spans["orders", "CLIENT"]
    stock_server = spans["stock", "SERVER"]
    assert len(spans) == 3
    assert orders_client["parentId"] == orders_server["id"]
    assert stock_server["parentId"] == orders_client["id"]
    assert orders_server["tags"]["status"] == "502"
    assert stock_server["tags"]["status"] == "503"
    code, _, body = get(28931, "/orders/44/stock")
    assert (code, body) == (200, "in stock")
    print(f"PASS traced: {trace_id}, orders SERVER -> orders CLIENT -> stock SERVER")
    print("PASS statuses: stock HTTP 503, orders HTTP 502, successful stock lookup HTTP 200")


def main():
    if not JAR.is_file():
        raise SystemExit("Run ./mvnw clean package first.")
    OUTPUT.mkdir(exist_ok=True)
    for port in (28931, 28932, 29411):
        try:
            get(port, "/")
        except (OSError, URLError):
            continue
        raise SystemExit(f"Port {port} is in use; stop the demo services before verification.")
    zipkin_name = "tracing-lesson-" + uuid4().hex[:12]
    subprocess.run(["docker", "run", "--rm", "-d", "--name", zipkin_name,
                    "-p", "127.0.0.1:29411:9411", "openzipkin/zipkin:3.5.1"],
                   check=True, stdout=subprocess.DEVNULL)
    processes = []
    try:
        ready(29411, "/api/v2/services")
        logs = [OUTPUT / "orders.log", OUTPUT / "stock.log"]
        for flags, log in zip(([], ["--spring.profiles.active=stock"]), logs):
            with log.open("w") as output:
                processes.append(subprocess.Popen(["java", "-jar", str(JAR), *flags],
                                                  stdout=output, stderr=subprocess.STDOUT))
        ready(28931, "/actuator/health")
        ready(28932, "/actuator/health")
        verify(*logs)
    finally:
        for process in processes:
            process.terminate()
            try:
                process.wait(timeout=12)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
        subprocess.run(["docker", "stop", zipkin_name], check=False, stdout=subprocess.DEVNULL)


if __name__ == "__main__":
    main()
