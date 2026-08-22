package com.aveline.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;

/**
 * 和风天气 API 服务
 */
@Service
public class WeatherService {
    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    @Value("${app.api.qweather.key}")
    private String apiKey;

    @Value("${app.api.qweather.host}")
    private String apiHost;

    private final RestTemplate restTemplate;

    public WeatherService() {
        // 配置 RestTemplate 以支持自动解压 gzip
        CloseableHttpClient httpClient = HttpClients.custom()
                .build();
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        this.restTemplate = new RestTemplate(factory);
        // 错误处理器：和风 API 返回非 2xx 时把真实状态码/响应体打进日志，便于定位（如 key 失效、路径错误）
        this.restTemplate.setErrorHandler(new ResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) throws IOException {
                return HttpStatusCode.valueOf(response.getRawStatusCode()).isError();
            }

            @Override
            public void handleError(ClientHttpResponse response) throws IOException {
                HttpStatusCode status = HttpStatusCode.valueOf(response.getRawStatusCode());
                String body = StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
                log.error("和风天气 API 请求失败: HTTP {} {}, 响应体: {}", status, response.getStatusText(), body);
                if (status.is5xxServerError()) {
                    throw new HttpServerErrorException(status, response.getStatusText(),
                            response.getHeaders(), body.getBytes(StandardCharsets.UTF_8), null);
                }
                throw new HttpClientErrorException(status, response.getStatusText(),
                        response.getHeaders(), body.getBytes(StandardCharsets.UTF_8), null);
            }
        });
    }

    /**
     * 将中文转换为拼音并清理前缀/后缀（如“中华人民共和国吉木乃口岸” -> “jimunai”），以提高 API 匹配率
     */
    private String cleanAndConvertToPinyin(String cityName) {
        if (cityName == null || cityName.isBlank()) return null;
        
        // 1. 去除常见长前缀
        String cleaned = cityName.replaceAll("^(中华人民共和国|新疆维吾尔自治区|新疆生产建设兵团|新疆|兵团|伊犁哈萨克自治州|克孜勒苏柯尔克孜自治州|博尔塔拉蒙古自治州|昌吉回族自治州|巴音郭楞蒙古自治州)", "");
        
        // 2. 去除常见行政后缀
        cleaned = cleaned.replaceAll("(市|县|地区|自治区|自治州|盟)$", "");
        
        // 3. 去除冗余地标词汇（仅在处理全名时有效）
        cleaned = cleaned.replaceAll("(口岸|纪念馆|博物馆|烈士陵园|景区|园|馆)$", "");
        
        // 4. 转换为拼音
        StringBuilder pinyin = new StringBuilder();
        HanyuPinyinOutputFormat format = new HanyuPinyinOutputFormat();
        format.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        format.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        
        for (char c : cleaned.toCharArray()) {
            try {
                String[] pinyinArray = PinyinHelper.toHanyuPinyinStringArray(c, format);
                if (pinyinArray != null && pinyinArray.length > 0) {
                    pinyin.append(pinyinArray[0]);
                } else {
                    pinyin.append(c);
                }
            } catch (Exception e) {
                pinyin.append(c);
            }
        }
        String result = pinyin.toString().toLowerCase();
        log.debug("城市名处理: {} -> {} -> {}", cityName, cleaned, result);
        return result;
    }

    /**
     * 根据城市名称获取 Location ID
     * 优先尝试使用预填充的 ID，如果不存在则进行实时查询
     */
    public String getLocationId(String cityName, String prefilledId) {
        if (prefilledId != null && !prefilledId.isBlank()) {
            log.debug("使用预填充的 Weather ID: {}", prefilledId);
            return prefilledId;
        }
        return getLocationId(cityName);
    }

    /**
     * 根据城市名称获取 Location ID
     */
    public String getLocationId(String cityName) {
        if (cityName == null || cityName.isBlank()) return null;
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("和风天气 API key 未配置（环境变量 QWEATHER_API_KEY），天气功能已降级");
            return null;
        }

        // 尝试使用拼音进行搜索
        String locationQuery = cleanAndConvertToPinyin(cityName);

        try {
            // 注意：自定义域名（*.re.qweatherapi.com）的 geo 接口路径是 /geo/v2/city/lookup，不是 /v2/city/lookup
            return callGeoLookup(locationQuery, apiHost, "/geo/v2/city/lookup");
        } catch (Exception e) {
            log.warn("使用 apiHost 获取城市 ID 失败: {}, 正在尝试备用域名...", locationQuery);
            try {
                // 官方 geo 域名走标准路径 /v2/city/lookup
                return callGeoLookup(locationQuery, "geoapi.qweather.com", "/v2/city/lookup");
            } catch (Exception e2) {
                log.error("获取城市 Location ID 最终失败: {}", cityName);
            }
        }
        return null;
    }

    private String callGeoLookup(String location, String host, String geoPath) {
        String url = UriComponentsBuilder.fromHttpUrl("https://" + host + geoPath)
                .queryParam("location", location)
                .toUriString();

        HttpHeaders headers = new HttpHeaders();
        headers.set("X-QW-Api-Key", apiKey);
        HttpEntity<String> entity = new HttpEntity<>(headers);

        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
        Map<String, Object> body = response.getBody();
        
        if (body != null && "200".equals(body.get("code"))) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> locations = (List<Map<String, Object>>) body.get("location");
            if (locations != null && !locations.isEmpty()) {
                return (String) locations.get(0).get("id");
            }
        }
        return null;
    }

    /**
     * 获取未来天气预报
     * @param locationId 城市 ID 或经纬度
     * @param days 预报天数 (3d, 7d, 10d, 15d, 30d)
     */
    public List<Map<String, Object>> getWeatherForecast(String locationId, String days) {
        if (locationId == null) return Collections.emptyList();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("和风天气 API key 未配置（环境变量 QWEATHER_API_KEY），天气功能已降级");
            return Collections.emptyList();
        }
        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://" + apiHost + "/v7/weather/" + days)
                    .queryParam("location", locationId)
                    .toUriString();

            HttpHeaders headers = new HttpHeaders();
            headers.set("X-QW-Api-Key", apiKey);
            headers.set("Accept-Encoding", "gzip"); // 必须显式处理 gzip
            HttpEntity<String> entity = new HttpEntity<>(headers);

            // 使用 RestTemplate 时，底层通常会自动处理 gzip，但为了保险起见，我们可以使用 exchange 配合 ClientHttpRequestFactory
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
            Map<String, Object> body = response.getBody();
            
            if (body != null && "200".equals(body.get("code"))) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> daily = (List<Map<String, Object>>) body.get("daily");
                return daily;
            } else {
                log.warn("天气预报接口返回非200状态码: {}", body != null ? body.get("code") : "null");
            }
        } catch (Exception e) {
            log.error("获取天气预报失败: locationId={}, days={}, error={}", locationId, days, e.getMessage());
        }
        return Collections.emptyList();
    }
}
