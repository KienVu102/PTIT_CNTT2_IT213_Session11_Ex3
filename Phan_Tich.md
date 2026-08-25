# Phan tich ky thuat: SLF4J MDC va OpenTelemetry TraceId

## 1. Muc tieu

Khi mot request di qua ung dung Spring Boot, cac log o nhieu tang nhu Filter, Controller, Service can co cung mot ma dinh danh `trace_id`. Ma nay duoc lay tu OpenTelemetry bang:

```java
Span.current().getSpanContext().getTraceId()
```

Sau do dua vao SLF4J MDC:

```java
MDC.put("trace_id", traceId);
```

Logback doc gia tri nay qua pattern:

```text
[%X{trace_id:-NO_TRACE}]
```

Neu request dang co OpenTelemetry span hop le, moi dong log trong cung request se in cung `trace_id`, giup doi chieu log Spring Boot voi trace tren Langfuse/OpenTelemetry backend.

## 2. Co che ThreadLocal cua MDC

MDC la viet tat cua Mapped Diagnostic Context. Trong SLF4J/Logback, MDC luu mot map du lieu gan voi thread hien tai, thuong duoc cai dat dua tren `ThreadLocal`.

Vi du:

```java
MDC.put("trace_id", "abc123");
log.info("Xu ly giao dich");
```

Khi Logback format log, `%X{trace_id}` se lay gia tri `trace_id` trong MDC cua chinh thread dang ghi log. Dieu nay phu hop voi Spring Boot chay tren Tomcat, vi mot request HTTP thuong duoc xu ly tren mot worker thread.

## 3. Rui ro ro ri bo nho va sai lech log

Tomcat khong tao thread moi cho tung request. No su dung Thread Pool va tai su dung cac worker thread. Neu request A dat:

```java
MDC.put("trace_id", "trace-A");
```

nhung khong xoa MDC sau khi request ket thuc, thread do co the duoc dung lai de xu ly request B. Khi request B ghi log, log co the van mang `trace-A` mac du request B khong lien quan. Day la hien tuong nhiem cheo du lieu log.

Ngoai sai lech log, neu MDC chua cac gia tri lon hoac du lieu nhay cam va khong duoc xoa, du lieu co the ton tai lau hon vong doi request. Trong moi truong thread pool, dieu nay tao rui ro ro ri bo nho va ro ri thong tin.

Vi vay `TraceMdcFilter` bat buoc dung `try-finally`:

```java
try {
    filterChain.doFilter(request, response);
} finally {
    MDC.clear();
}
```

Khoi `finally` dam bao MDC duoc xoa ca khi Controller/Service nem exception.

## 4. Ma nguon da trien khai

File filter:

```text
src/main/java/com/example/session11_ex3/config/TraceMdcFilter.java
```

Filter ke thua `OncePerRequestFilter`, lay `traceId` tu `Span.current().getSpanContext()`, dua vao MDC voi key `trace_id`, sau do xoa bang `MDC.clear()` trong `finally`.

File cau hinh log:

```text
src/main/resources/logback-spring.xml
```

Pattern log:

```text
%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level [%X{trace_id:-NO_TRACE}] %logger{36} - %msg%n
```

## 5. Minh chung log console

Khi ung dung duoc chay va gui request:

```bash
curl -H "traceparent: 00-8f3c0b09d7e9416bb3d0cf1f6e53a22c-4bf92f3577b34da6-01" http://localhost:18083/transfers/demo
```

Ket qua response:

```text
Transfer processed
```

Console log thuc te trong cung request:

```text
2026-08-25 21:11:43.097 [http-nio-18083-exec-2] INFO  [8f3c0b09d7e9416bb3d0cf1f6e53a22c] c.e.s.config.TraceMdcFilter - Filter started request GET /transfers/demo
2026-08-25 21:11:43.097 [http-nio-18083-exec-2] INFO  [8f3c0b09d7e9416bb3d0cf1f6e53a22c] c.e.s.controller.TransferController - Controller received demo transfer request
2026-08-25 21:11:43.097 [http-nio-18083-exec-2] INFO  [8f3c0b09d7e9416bb3d0cf1f6e53a22c] c.e.s.service.TransferService - Service processing transfer validation
2026-08-25 21:11:43.097 [http-nio-18083-exec-2] INFO  [8f3c0b09d7e9416bb3d0cf1f6e53a22c] c.e.s.service.TransferService - Service completed transfer posting
2026-08-25 21:11:43.097 [http-nio-18083-exec-2] INFO  [8f3c0b09d7e9416bb3d0cf1f6e53a22c] c.e.s.controller.TransferController - Controller completed demo transfer request
2026-08-25 21:11:43.100 [http-nio-18083-exec-2] INFO  [8f3c0b09d7e9416bb3d0cf1f6e53a22c] c.e.s.config.TraceMdcFilter - Filter completed request with status 200
```

Tat ca dong log o Filter, Controller va Service deu co cung gia tri `trace_id`, nen DevOps co the copy `8f3c0b09d7e9416bb3d0cf1f6e53a22c` de tra cuu trace tuong ung tren Langfuse/OpenTelemetry dashboard.

Trong moi truong production co OpenTelemetry Java Agent hoac instrumentation day du, filter lay gia tri tu `Span.current()`. Trong lan chay local nay, request duoc gan header W3C `traceparent` de minh chung log correlation khi chua cau hinh agent/exporter.
