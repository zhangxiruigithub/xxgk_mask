package com.samr.xxgk.config;

import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * @author zhang
 * @since 2026/5/18 09:19
 */
@Configuration
public class RestTemplateConfig {

//    @Bean
//    public RestTemplate restTemplate() {
//        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
//        factory.setConnectTimeout(30000);   // 连接超时30秒
//        factory.setReadTimeout(60000);      // 读取超时60秒
//        return new RestTemplate(factory);
//    }


    @Bean
    public RestTemplate restTemplate() {
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(200);
        connectionManager.setDefaultMaxPerRoute(50);

        CloseableHttpClient httpClient = HttpClientBuilder.create()
                .setConnectionManager(connectionManager)
                .build();

        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        factory.setConnectTimeout(30000);
        factory.setReadTimeout(120000);

        RestTemplate restTemplate = new RestTemplate(factory);
        List<Object> messageConverters = Collections.singletonList(restTemplate.getMessageConverters());
        if (messageConverters != null) {
            messageConverters.stream()
                    .filter(c -> c instanceof StringHttpMessageConverter)
                    .map(c -> (StringHttpMessageConverter) c)
                    .findFirst()
                    .ifPresent(c -> c.setDefaultCharset(StandardCharsets.UTF_8));
        }

        return restTemplate;
    }
}
