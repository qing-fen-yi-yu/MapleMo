package com.guilu.scanService;

import com.guilu.utils.CollUtils;
import com.guilu.utils.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Prometheus 扫描器
 */
@Slf4j
@Service
public class AlertPrometheusScanService {
    private final AlertNoticeService alertNoticeService;
    private final List<WebClient> webClients;


    private static final String RANGEQUERY = "api/v1/query_range";
    private static final String QUERY = "api/v1/query";
    public AlertPrometheusScanService(
            @Value("${monitor.metrics.prometheus.url:}") List<String> prometheusUrls,AlertNoticeService alertNoticeService) {
        this.alertNoticeService = alertNoticeService;
        // 对url进行过滤只保留校验通过的
        List<String> filterUrls =
                prometheusUrls == null ? CollUtils.emptyList() :
                        prometheusUrls.stream()
                                .filter(this::validURL)
                                .toList();
        this.webClients = filterUrls.stream()
                .map(this::buildWebClient)
                .collect(Collectors.toList());
    }

    /**
     * todo 扫描指标
     */
    public void scan() {
    }
    /**=================PROMETHEUS URL & WebClient=====================*/
    private boolean validURL(String url){
        if(StringUtils.isBlank(url)){
            return false;
        }
        url = url.contains("://") ? url : "http://" + url;
        return true;
    }
    private WebClient buildWebClient(String rawUri) {
        String withScheme = rawUri.contains("://") ? rawUri : "http://" + rawUri;
        URI uri;
        try {
            uri = URI.create(withScheme);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Invalid prometheus url: " + rawUri, e);
        }

        String scheme = uri.getScheme() == null ? "http" : uri.getScheme();
        String baseUrl = getBaseUrl(rawUri, uri, scheme);
        return WebClient.builder().baseUrl(baseUrl).build();
    }
    private String getBaseUrl(String rawUri, URI uri, String scheme) {
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new IllegalStateException("Prometheus url missing host: " + rawUri);
        }

        int port = uri.getPort() == -1 ? 9090 : uri.getPort();
        if (port < 1 || port > 65535) {
            throw new IllegalStateException("Invalid port in prometheus url: " + rawUri);
        }

        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        return scheme + "://" + host + ":" + port + path;
    }
}
