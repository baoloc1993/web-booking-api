package com.example.booking.v2;

import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.core.StandardHost;
import org.apache.catalina.valves.ErrorReportValve;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.Writer;

// Vòng 19 (AC-82c) — id lạ trên đường dẫn (%00, ..%2f, %zz…) bị CHÍNH Tomcat từ chối (400) trước khi tới Spring, nên
// GlobalExceptionHandler không bao giờ thấy và người gọi nhận trang HTML của Tomcat. Thay ErrorReportValve của host bằng bản
// chỉ đổi cách trả cho /api/v2/**: JSON {"message": ...} cùng khuôn ApiError. Mọi đường dẫn khác (v1, actuator, tĩnh) giữ nguyên
// trang lỗi mặc định của Tomcat — không đổi hành vi v1.
@Configuration
public class V2TomcatConfig {

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> v2LoiTomcatJson() {
        return factory -> factory.addContextCustomizers(
                ctx -> {
                    if (ctx.getParent() instanceof StandardHost host) host.setErrorReportValveClass(V2ErrorReportValve.class.getName());
                });
    }

    public static class V2ErrorReportValve extends ErrorReportValve {
        @Override
        protected void report(Request request, Response response, Throwable throwable) {
            var uri = request.getRequestURI();
            int status = response.getStatus();
            if (uri == null || !uri.startsWith("/api/v2/") || status < 400 || response.isCommitted()) {
                super.report(request, response, throwable);
                return;
            }
            var msg = switch (status) {
                case 404 -> "Không tìm thấy";
                case 400 -> "Đường dẫn không hợp lệ";
                default -> "Yêu cầu không xử lý được";
            };
            try {
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                Writer w = response.getReporter();
                if (w != null) {
                    w.write("{\"message\":\"" + msg + "\"}");
                    response.finishResponse();
                }
            } catch (IOException | IllegalStateException e) {
                // không ghi được thì thôi — khách đã ngắt
            }
        }
    }
}
