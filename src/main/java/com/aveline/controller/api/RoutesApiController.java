package com.aveline.controller.api;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aveline.entity.User;
import com.aveline.entity.UserRoute;
import com.aveline.repository.UserRepository;
import com.aveline.repository.UserRouteRepository;
import com.aveline.service.AIService;
import com.aveline.service.LandmarkService;
import com.aveline.service.MapService;
import com.aveline.service.WeatherService;
import com.aveline.util.LocaleResolver;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpSession;

/**
 * 定制路线 API：一键生成行程（按天分配、路程、合理性）、CRUD 持久化。
 */
@RestController
@RequestMapping("/api/routes")
public class RoutesApiController {

    private final LandmarkService landmarkService;
    private final UserRouteRepository userRouteRepository;
    private final UserRepository userRepository;
    private final WeatherService weatherService;
    private final MapService mapService;
    private final AIService aiService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public RoutesApiController(LandmarkService landmarkService, 
                               UserRouteRepository userRouteRepository, 
                               UserRepository userRepository,
                               WeatherService weatherService,
                               MapService mapService,
                               AIService aiService) {
        this.landmarkService = landmarkService;
        this.userRouteRepository = userRouteRepository;
        this.userRepository = userRepository;
        this.weatherService = weatherService;
        this.mapService = mapService;
        this.aiService = aiService;
    }

    /**
     * 获取当前登录用户的所有路线列表
     */
    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Map<String, Object>>> list(HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401).build();
        }
        Long userId = Long.valueOf(userIdObj.toString());
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        
        List<UserRoute> routes = userRouteRepository.findByUserOrderByCreatedAtDesc(userOpt.get());
        List<Map<String, Object>> result = new ArrayList<>();
        for (UserRoute route : routes) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> data = objectMapper.readValue(route.getRouteJson(), Map.class);
                data.put("id", route.getId()); // 覆盖 JSON 中的 ID 为数据库 ID
                result.add(data);
            } catch (Exception e) {
                // 忽略解析失败的路线
            }
        }
        return ResponseEntity.ok(result);
    }

    /**
     * 获取指定 ID 的路线详情
     */
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401).build();
        }
        Long userId = Long.valueOf(userIdObj.toString());
        
        Optional<UserRoute> routeOpt = userRouteRepository.findById(id);
        if (routeOpt.isPresent()) {
            UserRoute route = routeOpt.get();
            if (route.getUser().getId().equals(userId)) {
                try {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = objectMapper.readValue(route.getRouteJson(), Map.class);
                    data.put("id", route.getId());
                    return ResponseEntity.ok(data);
                } catch (Exception e) {
                    return ResponseEntity.internalServerError().build();
                }
            } else {
                return ResponseEntity.status(403).build();
            }
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * 保存或更新路线
     */
    @PostMapping(value = "/save", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<Map<String, Object>> save(@RequestBody Map<String, Object> body, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401).build();
        }
        Long userId = Long.valueOf(userIdObj.toString());
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).build();
        }

        try {
            String name = (String) body.getOrDefault("name", "未命名路线");
            String startStr = (String) body.get("startDate");
            String endStr = (String) body.get("endDate");
            LocalDate start = startStr != null ? LocalDate.parse(startStr) : null;
            LocalDate end = endStr != null ? LocalDate.parse(endStr) : null;
            
            // 将整个 body 序列化为 JSON 存储
            String routeJson = objectMapper.writeValueAsString(body);
            
            UserRoute route;
            if (body.containsKey("id") && body.get("id") != null) {
                Long routeId = Long.valueOf(body.get("id").toString());
                Optional<UserRoute> existing = userRouteRepository.findById(routeId);
                if (existing.isPresent() && existing.get().getUser().getId().equals(userId)) {
                    route = existing.get();
                    route.setName(name);
                    route.setStartDate(start);
                    route.setEndDate(end);
                    route.setRouteJson(routeJson);
                } else {
                    route = new UserRoute(userOpt.get(), name, start, end, routeJson);
                }
            } else {
                route = new UserRoute(userOpt.get(), name, start, end, routeJson);
            }
            
            UserRoute saved = userRouteRepository.save(route);
            
            // 重新解析以返回带 ID 的数据
            @SuppressWarnings("unchecked")
            Map<String, Object> result = objectMapper.readValue(saved.getRouteJson(), Map.class);
            result.put("id", saved.getId());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除路线
     */
    @DeleteMapping(value = "/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id, HttpSession session) {
        Object userIdObj = session.getAttribute("userId");
        if (userIdObj == null) {
            return ResponseEntity.status(401).build();
        }
        Long userId = Long.valueOf(userIdObj.toString());
        Optional<UserRoute> routeOpt = userRouteRepository.findById(id);
        if (routeOpt.isPresent() && routeOpt.get().getUser().getId().equals(userId)) {
            userRouteRepository.delete(routeOpt.get());
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(403).build();
    }

    @PostMapping(value = "/generate", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> generate(@RequestBody Map<String, Object> body) {
        try {
            String startStr = (String) body.get("startDate");
            String endStr = (String) body.get("endDate");
            String locale = (String) body.get("locale");
            String loc = (locale != null && !locale.isBlank()) ? locale.trim().toLowerCase(Locale.ROOT) : "zh";
            List<String> landmarkIds = (List<String>) body.get("landmarkIds");

            if (landmarkIds == null || landmarkIds.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "landmarkIds cannot be empty"));
            }

            LocalDate start = (startStr != null && !startStr.isBlank()) ? LocalDate.parse(startStr) : LocalDate.now();
            LocalDate end = (endStr != null && !endStr.isBlank()) ? LocalDate.parse(endStr) : start;
            
            LocalDate today = LocalDate.now();
            if (start.isBefore(today)) {
                start = today;
            }
            if (end.isBefore(start)) end = start;

            long daysBetween = ChronoUnit.DAYS.between(start, end) + 1;
            if (daysBetween > 31) {
                return ResponseEntity.badRequest().body(Map.of("error", "Date range too long (max 31 days)"));
            }
            int daysCount = (int) daysBetween;

            List<List<String>> perDay = new ArrayList<>();
            for (int i = 0; i < daysCount; i++) {
                perDay.add(new ArrayList<>());
            }
            for (int i = 0; i < landmarkIds.size(); i++) {
                perDay.get(i % daysCount).add(landmarkIds.get(i));
            }

            List<Map<String, Object>> days = new ArrayList<>();
            boolean anyDayOver = false;
            StringBuilder aiPrompt = new StringBuilder("我正在规划一次红色旅游，请根据以下行程和天气信息给出建议：\n");

            for (int d = 0; d < daysCount; d++) {
                List<String> ids = perDay.get(d);
                if (ids.isEmpty()) continue;
                LocalDate date = start.plusDays(d);
                List<String> ordered = orderByDistance(ids);
                
                // 获取当天第一个地点的天气
                String firstLandmarkId = ordered.get(0);
                Map<String, Object> firstLandmarkDetail = landmarkService.getLandmarkDetail(firstLandmarkId);
                String region = "乌鲁木齐";
                String prefilledWeatherId = null;
                if (firstLandmarkDetail != null) {
                    Object regionObj = firstLandmarkDetail.get("region");
                    region = regionObj != null ? regionObj.toString() : "乌鲁木齐";
                    prefilledWeatherId = (String) firstLandmarkDetail.get("weatherLocationId");
                }
                
                String locationId = weatherService.getLocationId(region, prefilledWeatherId);
                List<Map<String, Object>> forecast = weatherService.getWeatherForecast(locationId, "7d");
                Map<String, Object> dayWeather = forecast.stream()
                        .filter(f -> date.toString().equals(f.get("fxDate")))
                        .findFirst()
                        .orElse(null);

                List<Map<String, Object>> stops = new ArrayList<>();
                int visitTotal = 0;
                for (int i = 0; i < ordered.size(); i++) {
                    String id = ordered.get(i);
                    int visitMin = getVisitMinutes(id);
                    visitTotal += visitMin;
                    Map<String, Object> stop = new HashMap<>();
                    stop.put("landmarkId", id);
                    stop.put("visitMinutes", visitMin);
                    stop.put("order", i);
                    stops.add(stop);
                }
                List<Map<String, Object>> segments = new ArrayList<>();
                int driveTotal = 0;
                for (int i = 0; i < ordered.size() - 1; i++) {
                    String fromId = ordered.get(i);
                    String toId = ordered.get(i + 1);
                    
                    // 尝试获取真实距离和时长
                    Map<String, Object> realSeg = null;
                    String fromCoord = getCoordinates(fromId);
                    String toCoord = getCoordinates(toId);
                    if (fromCoord != null && toCoord != null) {
                        realSeg = mapService.getDrivingRoute(fromCoord, toCoord);
                    }

                    if (realSeg != null) {
                        int dur = realSeg.get("driveMinutes") != null ? ((Number) realSeg.get("driveMinutes")).intValue() : 30;
                        driveTotal += dur;
                        Map<String, Object> segment = new HashMap<>();
                        segment.put("from", fromId);
                        segment.put("to", toId);
                        segment.put("distanceKm", realSeg.getOrDefault("distanceKm", 0));
                        segment.put("durationMinutes", dur);
                        segment.put("transport", "驾车");
                        segments.add(segment);
                    } else {
                        Map<String, Object> seg = landmarkService.getSegmentInfo(fromId, toId, loc);
                        int dur = (seg != null && seg.get("driveMinutes") instanceof Number) ? ((Number) seg.get("driveMinutes")).intValue() : 30;
                        driveTotal += dur;
                        Map<String, Object> segment = new HashMap<>();
                        segment.put("from", fromId);
                        segment.put("to", toId);
                        segment.put("distanceKm", seg != null ? seg.getOrDefault("distanceKm", 0) : 0);
                        segment.put("durationMinutes", dur);
                        segment.put("transport", seg != null ? seg.getOrDefault("transport", "自驾") : "自驾");
                        segments.add(segment);
                    }
                }
                int totalDayMinutes = visitTotal + driveTotal;
                if (totalDayMinutes > 600) anyDayOver = true;
                
                Map<String, Object> dayData = new HashMap<>();
                dayData.put("date", date.toString());
                dayData.put("stops", stops);
                dayData.put("segments", segments);
                if (dayWeather != null) {
                    Map<String, Object> weatherMap = new HashMap<>();
                    weatherMap.put("tempMax", dayWeather.get("tempMax"));
                    weatherMap.put("tempMin", dayWeather.get("tempMin"));
                    weatherMap.put("textDay", dayWeather.get("textDay"));
                    weatherMap.put("iconDay", dayWeather.get("iconDay"));
                    dayData.put("weather", weatherMap);
                }
                days.add(dayData);
                
                // 构建 AI Prompt
                aiPrompt.append(String.format("第%d天 (%s):\n", d + 1, date));
                for (int i = 0; i < ordered.size(); i++) {
                    String id = ordered.get(i);
                    aiPrompt.append("- 景点: ").append(getLandmarkTitle(id));
                    if (i < segments.size()) {
                        Map<String, Object> seg = segments.get(i);
                        aiPrompt.append(String.format(" (下一站距离: %.1f公里, 预计驾车耗时: %d分钟)", 
                            ((Number)seg.get("distanceKm")).doubleValue(), 
                            ((Number)seg.get("durationMinutes")).intValue()));
                    }
                    aiPrompt.append("\n");
                }
                if (dayWeather != null) {
                    aiPrompt.append(String.format("当天天气：%s，温度：%s/%s°C\n", 
                        dayWeather.get("textDay"), dayWeather.get("tempMin"), dayWeather.get("tempMax")));
                }
                aiPrompt.append("\n");
            }

            boolean reasonable = !anyDayOver;
            String suggestion = suggestionForLocale(anyDayOver, loc);
            
            // 调用 AI 生成建议
            String aiSuggestion = aiService.getTravelSuggestion(aiPrompt.toString());

            Map<String, Object> route = new HashMap<>();
            route.put("name", "生成的路线 " + start + " 至 " + end);
            route.put("startDate", start.toString());
            route.put("endDate", end.toString());
            route.put("days", days);
            route.put("reasonable", reasonable);
            route.put("suggestion", suggestion);
            route.put("aiSuggestion", aiSuggestion);
            route.put("landmarkIds", new ArrayList<>(landmarkIds));

            // 关键修复：确保在返回前没有任何无法序列化的对象，并捕获可能的序列化异常
            try {
                String jsonTest = objectMapper.writeValueAsString(route);
                System.out.println("Generate 接口逻辑完成，JSON 长度: " + jsonTest.length());
            } catch (Exception e) {
                System.err.println("JSON 序列化失败: " + e.getMessage());
                e.printStackTrace();
                return ResponseEntity.internalServerError().body(Map.of("error", "Serialization error: " + e.getMessage()));
            }

            return ResponseEntity.ok(route);
        } catch (Exception e) {
            System.err.println("Generate 接口执行异常: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.internalServerError().body(Map.of("error", "Internal error: " + e.getMessage()));
        }
    }

    private String getLandmarkTitle(String id) {
        Map<String, Object> detail = landmarkService.getLandmarkDetail(id);
        if (detail == null) return id;
        
        // 使用 LocaleResolver 统一处理多语言，增加健壮性
        Object titleObj = detail.get("title");
        if (titleObj == null) return id;
        
        // 尝试从多语言对象解析，默认使用 zh
        return LocaleResolver.textForLocale(titleObj, "zh");
    }

    private String getCoordinates(String landmarkId) {
        // 先从 detail 获取 coordinates（现在 DataMaintenanceUtils 已预填充）
        Map<String, Object> detail = landmarkService.getLandmarkDetail(landmarkId);
        if (detail != null && detail.get("coordinates") != null && !detail.get("coordinates").toString().isBlank()) {
            return detail.get("coordinates").toString();
        }
        // 如果没有预填充，尝试使用 POI 搜索（比地理编码更精准）
        String title = getLandmarkTitle(landmarkId);
        return mapService.searchPoi(title);
    }

    private static final Map<String, String> SUGGESTION_TIGHT_ZH = Map.of("zh", "部分单日行程较紧，建议减少景点或增加天数。", "en", "Some day trips are quite tight; consider fewer stops or more days.", "ug", "بەزى كۈنلۈك سەپەرلەر تېخىمۇ قىيىن؛ تەكلىپ قىلىنىدۇ: توقۇنۇش ئورۇنلىرىنى ئازايتىڭ ياكى كۈن سانىنى كۆپەيتىڭ.", "ru", "Некоторые однодневные маршруты довольно плотные; стоит сократить число пунктов или увеличить количество дней.");
    private static final Map<String, String> SUGGESTION_OK_ZH = Map.of("zh", "行程安排合理。", "en", "The itinerary is reasonable.", "ug", "سەپەر تەرتىپى مۇناسىۋەتلىك.", "ru", "Маршрут составлен рационально.");

    private String suggestionForLocale(boolean tight, String loc) {
        Map<String, String> map = tight ? SUGGESTION_TIGHT_ZH : SUGGESTION_OK_ZH;
        return map.getOrDefault(loc, map.get("zh"));
    }

    private List<String> orderByDistance(List<String> ids) {
        if (ids.size() <= 1) return new ArrayList<>(ids);
        List<String> result = new ArrayList<>();
        List<String> remaining = new ArrayList<>(ids);
        String current = remaining.remove(0);
        result.add(current);
        while (!remaining.isEmpty()) {
            String next = null;
            int minMin = Integer.MAX_VALUE;
            for (String id : remaining) {
                Map<String, Object> seg = landmarkService.getSegmentInfo(current, id);
                int dur = seg != null && seg.get("driveMinutes") instanceof Number
                    ? ((Number) seg.get("driveMinutes")).intValue() : 60;
                if (dur < minMin) {
                    minMin = dur;
                    next = id;
                }
            }
            if (next == null) next = remaining.get(0);
            remaining.remove(next);
            result.add(next);
            current = next;
        }
        return result;
    }

    private int getVisitMinutes(String landmarkId) {
        Map<String, Object> detail = landmarkService.getLandmarkDetail(landmarkId);
        if (detail != null && detail.get("visitDurationMinutes") instanceof Number) {
            return ((Number) detail.get("visitDurationMinutes")).intValue();
        }
        return 60;
    }
}
