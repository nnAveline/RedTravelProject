package com.aveline.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 高德地图 API 服务
 */
@Service
public class MapService {
    private static final Logger log = LoggerFactory.getLogger(MapService.class);

    @Value("${app.api.amap.key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    /** 高德 key 是否已配置（环境变量 AMAP_API_KEY），未配置时各方法优雅降级返回 null */
    private boolean keyConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * 地理编码：将地址转换为经纬度
     */
    public String getGeocode(String address) {
        if (address == null || address.isBlank()) return null;
        if (!keyConfigured()) return null;
        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://restapi.amap.com/v3/geocode/geo")
                    .queryParam("address", address)
                    .queryParam("key", apiKey)
                    .toUriString();

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null && "1".equals(response.get("status"))) {
                List<Map<String, Object>> geocodes = (List<Map<String, Object>>) response.get("geocodes");
                if (geocodes != null && !geocodes.isEmpty()) {
                    return (String) geocodes.get(0).get("location");
                }
            }
        } catch (Exception e) {
            log.error("地理编码失败: {}", address);
        }
        return null;
    }

    /**
     * POI 搜索：通过关键字（地标名称）搜索并获取经纬度
     * 对于地标名称，POI 搜索通常比地理编码更准确
     */
    public String searchPoi(String keywords) {
        if (keywords == null || keywords.isBlank()) return null;
        if (!keyConfigured()) return null;
        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://restapi.amap.com/v3/place/text")
                    .queryParam("keywords", keywords)
                    .queryParam("key", apiKey)
                    .queryParam("offset", 1)
                    .queryParam("page", 1)
                    .toUriString();

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null && "1".equals(response.get("status"))) {
                List<Map<String, Object>> pois = (List<Map<String, Object>>) response.get("pois");
                if (pois != null && !pois.isEmpty()) {
                    return (String) pois.get(0).get("location");
                }
            }
        } catch (Exception e) {
            log.error("POI 搜索失败: {}", keywords);
        }
        // 如果 POI 搜索失败，尝试回退到地理编码
        return getGeocode(keywords);
    }

    /**
     * 逆地理编码：通过经纬度坐标获取地址信息（如城市、区县）
     * @param location 经纬度 "lon,lat"
     * @return 包含城市和区县名的 Map
     */
    public Map<String, String> getRegeo(String location) {
        if (location == null || location.isBlank()) return null;
        if (!keyConfigured()) return null;
        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://restapi.amap.com/v3/geocode/regeo")
                    .queryParam("location", location)
                    .queryParam("key", apiKey)
                    .queryParam("radius", 1000)
                    .queryParam("extensions", "base")
                    .toUriString();

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null && "1".equals(response.get("status"))) {
                Map<String, Object> regeocode = (Map<String, Object>) response.get("regeocode");
                if (regeocode != null) {
                    Map<String, Object> addressComponent = (Map<String, Object>) regeocode.get("addressComponent");
                    if (addressComponent != null) {
                        Map<String, String> result = new HashMap<>();
                        result.put("city", addressComponent.get("city").toString());
                        result.put("district", addressComponent.get("district").toString());
                        result.put("province", addressComponent.get("province").toString());
                        return result;
                    }
                }
            }
        } catch (Exception e) {
            log.error("逆地理编码失败: {}", location);
        }
        return null;
    }

    /**
     * 驾车路径规划
     * @param origin 起点经纬度 "lon,lat"
     * @param destination 终点经纬度 "lon,lat"
     * @return 包含距离和时长的 Map
     */
    public Map<String, Object> getDrivingRoute(String origin, String destination) {
        if (!keyConfigured()) return null;
        try {
            String url = UriComponentsBuilder.fromHttpUrl("https://restapi.amap.com/v5/direction/driving")
                    .queryParam("origin", origin)
                    .queryParam("destination", destination)
                    .queryParam("key", apiKey)
                    .toUriString();

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);
            if (response != null && "1".equals(response.get("status"))) {
                Map<String, Object> route = (Map<String, Object>) response.get("route");
                if (route != null) {
                    List<Map<String, Object>> paths = (List<Map<String, Object>>) route.get("paths");
                    if (paths != null && !paths.isEmpty()) {
                        Map<String, Object> path = paths.get(0);
                        Map<String, Object> result = new HashMap<>();
                        
                        // distance 单位为米，转换为公里
                        Object distObj = path.get("distance");
                        if (distObj != null) {
                            double distanceMeter = Double.parseDouble(distObj.toString());
                            result.put("distanceKm", Math.round(distanceMeter / 100.0) / 10.0);
                        } else {
                            result.put("distanceKm", 0.0);
                        }
                        
                        // duration 单位为秒，转换为分钟
                        Object costObj = path.get("cost");
                        if (costObj instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> costMap = (Map<String, Object>) costObj;
                            Object durObj = costMap.get("duration");
                            if (durObj != null) {
                                result.put("driveMinutes", Integer.parseInt(durObj.toString()) / 60);
                            } else {
                                result.put("driveMinutes", 30);
                            }
                        } else if (costObj != null && !(costObj instanceof Map)) {
                            result.put("driveMinutes", Integer.parseInt(costObj.toString()) / 60);
                        } else {
                            result.put("driveMinutes", 30); // 默认 30 分钟
                        }
                        
                        return result;
                    }
                }
            }
        } catch (Exception e) {
            log.error("驾车路径规划失败: origin={}, destination={}", origin, destination, e);
        }
        return null;
    }
}
