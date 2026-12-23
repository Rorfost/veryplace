package com.veryplace.common.internal.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

/**
 * Refuses JSON that is too large, before we read all of it. Tomcat limits only forms, not JSON.
 *
 * <p>File uploads do not pass here. They need their own limit.
 */
@RestControllerAdvice
class RequestSizeLimit extends RequestBodyAdviceAdapter {

    private static final int MAX_BYTES = 1024 * 1024;

    @Override
    public boolean supports(
            MethodParameter parameter, Type type, Class<? extends HttpMessageConverter<?>> converterType) {

        return true;
    }

    @Override
    public HttpInputMessage beforeBodyRead(
            HttpInputMessage request,
            MethodParameter parameter,
            Type type,
            Class<? extends HttpMessageConverter<?>> converterType)
            throws IOException {

        // Counts the real bytes. The Content-Length header can be missing.
        byte[] body = request.getBody().readNBytes(MAX_BYTES + 1);

        if (body.length > MAX_BYTES) {
            throw new RequestTooLargeException();
        }

        return new CheckedRequest(body, request.getHeaders());
    }

    private record CheckedRequest(byte[] content, HttpHeaders headers) implements HttpInputMessage {

        @Override
        public InputStream getBody() {
            return new ByteArrayInputStream(content);
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }
    }
}
