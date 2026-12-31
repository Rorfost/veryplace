package com.veryplace.ownership;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.http.HttpMethod;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** One address of our API, such as "GET /api/v1/notes/{noteId}", and the Java method that answers it. */
record ApiAddress(HttpMethod method, String path, HandlerMethod handler) {

    /** Reads the addresses from the running app, so nobody has to keep a list of them. */
    static List<ApiAddress> allFrom(RequestMappingHandlerMapping mapping) {
        return mapping.getHandlerMethods().entrySet().stream()
                .flatMap(entry -> entry.getKey().getPatternValues().stream()
                        .flatMap(path -> methodsOf(entry.getKey()).stream()
                                .map(method -> new ApiAddress(method.asHttpMethod(), path, entry.getValue()))))
                .toList();
    }

    // An address without a method answers all of them.
    private static Collection<RequestMethod> methodsOf(RequestMappingInfo mapping) {
        var methods = mapping.getMethodsCondition().getMethods();

        return methods.isEmpty() ? Arrays.asList(RequestMethod.values()) : methods;
    }

    boolean isRead() {
        return method.equals(HttpMethod.GET);
    }

    /** True for an upload. */
    boolean takesAFile() {
        return Stream.of(handler.getMethodParameters())
                .anyMatch(parameter -> parameter.getParameterType().equals(MultipartFile.class));
    }

    /**
     * True for "/notes/{noteId}" and for everything below it, such as "/notes/{noteId}/restore". An address with one more
     * ID belongs to an item of its own.
     */
    boolean isPartOf(PrivateItem item) {
        return path.equals(item.address())
                || path.startsWith(item.address() + "/")
                        && !path.substring(item.address().length()).contains("{");
    }

    @Override
    public String toString() {
        return method + " " + path;
    }
}
