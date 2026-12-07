package com.guilu.serverClient.Web;

import com.guilu.Constants.ClientConstant;
import com.guilu.annotation.DynamicThreadPool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Ob 端请求调度器。
 * 响应体按调用方期望的类型反序列化，不能一律当成 Boolean，否则对象/列表响应全部会失败。
 */
@Slf4j
@RequiredArgsConstructor
public class WebDispatchClient {

    private static final Pattern INSTANCE_CONFIG =
            Pattern.compile("^[\\w.-]+@[\\d.]+:\\d{1,5}$");

    private final WebClient webClient;
    private final Semaphore semaphore;
    private final String prefix;

    @DynamicThreadPool("webDispatchExecutor")
    private final ExecutorService dispatchPool = Executors.newFixedThreadPool(10);

    public List<CompletableFuture<WebClientResultInfo>> postDispatch(List<ServiceInstance> instances,
                                                                     Object config, String header,
                                                                     String uri) {
        return postDispatch(instances, config, header, uri,
                ParameterizedTypeReference.forType(Boolean.class), Map.of());
    }

    public <T> List<CompletableFuture<WebClientResultInfo>> postDispatch(List<ServiceInstance> instances,
                                                                         Object config, String header,
                                                                         String uri,
                                                                         ParameterizedTypeReference<T> respType) {
        return postDispatch(instances, config, header, uri, respType, Map.of());
    }

    public <T> List<CompletableFuture<WebClientResultInfo>> postDispatch(List<ServiceInstance> instances,
                                                                         Object config, String header,
                                                                         String uri,
                                                                         ParameterizedTypeReference<T> respType,
                                                                         Map<String, String> extraHeaders) {
        log.trace("调度请求, instances={} header={}, uri={}", instances, header, uri);
        if (instances == null || instances.isEmpty()) {
            return List.of();
        }
        if (header == null || header.isBlank()) {
            throw new IllegalArgumentException("POINT_HEADER_REQUEST 不能为空");
        }
        Map<String, String> headers = extraHeaders == null ? Map.of() : Map.copyOf(extraHeaders);
        return instances.stream()
                .map(inst -> CompletableFuture.supplyAsync(
                        () -> postDispatch(inst, config, header, uri, respType, headers), dispatchPool))
                .toList();
    }

    public WebClientResultInfo postDispatch(ServiceInstance instance, Object config,
                                            String header, String uri) {
        return postDispatch(instance, config, header, uri,
                ParameterizedTypeReference.forType(Boolean.class), Map.of());
    }

    public <T> WebClientResultInfo postDispatch(ServiceInstance instance, Object config,
                                                String header, String uri,
                                                ParameterizedTypeReference<T> respType) {
        return postDispatch(instance, config, header, uri, respType, Map.of());
    }

    public <T> WebClientResultInfo postDispatch(ServiceInstance instance, Object config,
                                                String header, String uri,
                                                ParameterizedTypeReference<T> respType,
                                                Map<String, String> extraHeaders) {
        Consumer<HttpHeaders> headersConsumer = h -> {
            h.set(ClientConstant.POINT_HEADER_REQUEST, header);
            if (extraHeaders != null) {
                extraHeaders.forEach(h::set);
            }
        };
        try {
            semaphore.acquire();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return new WebClientResultInfo(false, null, "interrupted");
        }
        try {
            WebClient.RequestBodySpec request = webClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("http")
                            .host(instance.getHost())
                            .port(instance.getPort())
                            .path(uri)
                            .build())
                    .headers(headersConsumer);
            WebClient.RequestHeadersSpec<?> requestSpec =
                    config == null ? request : request.bodyValue(config);
            T body = requestSpec.retrieve()
                    .bodyToMono(respType)
                    .timeout(Duration.ofSeconds(5))
                    .block();
            // 只有 Boolean 响应才把 false 当作失败；对象/列表响应拿到即成功
            boolean success = isBoolean(respType) ? Boolean.TRUE.equals(body) : true;
            return success
                    ? new WebClientResultInfo(true, body, null)
                    : new WebClientResultInfo(false, body, "updater rejected");
        } catch (Exception e) {
            log.error("调度失败, instance={}, uri={}, config={}",
                    instance.getHost() + ":" + instance.getPort(), uri, config, e);
            return new WebClientResultInfo(false, config, e.getMessage());
        } finally {
            semaphore.release();
        }
    }

    private static boolean isBoolean(ParameterizedTypeReference<?> respType) {
        return respType != null && Boolean.class.equals(respType.getType());
    }

    public boolean validResult(List<CompletableFuture<WebClientResultInfo>> completableFutureList) {
        boolean res = true;
        try {
            for (CompletableFuture<WebClientResultInfo> future : completableFutureList) {
                res &= validResult(future.get());
            }
        } catch (ExecutionException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        return res;
    }

    public boolean validResult(WebClientResultInfo webClientResultInfo) {
        if (!webClientResultInfo.isSuccess()) {
            log.error("请求操作失败{}result:{}", webClientResultInfo.getErrorMsg(), webClientResultInfo.getResult());
            return false;
        }
        return true;
    }

    /**
     * null / 空串表示全部实例；非空时必须为 service@ip:port。
     */
    public boolean validInstanceConfig(String instanceConfig) {
        return instanceConfig == null || instanceConfig.isBlank()
                || INSTANCE_CONFIG.matcher(instanceConfig).matches();
    }
    /**
     * 统一拼接 context-path 与接口路径，避免 prefix 末尾/路径开头斜杠缺失。
     */
    public String path(String suffix) {
        return getPath(suffix, prefix);
    }

    public String getPath(String suffix, String prefix) {
        String base = prefix == null ? "" : prefix.trim();
        if (!base.isEmpty() && !base.startsWith("/")) {
            base = "/" + base;
        }
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String tail = suffix == null ? "" : suffix;
        if (!tail.startsWith("/")) {
            tail = "/" + tail;
        }
        return base + tail;
    }
}
