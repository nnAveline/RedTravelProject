package com.aveline.util;

import java.io.File;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;

/**
 * 数据维护工具类
 * 用于批量处理地标数据的区域、拼音、经纬度及天气 ID 等字段，大幅减少人工处理负担。
 * 
 * 核心逻辑演进：
 * 1. 名称清洗：通过正则自动剔除长前缀（如“中华人民共和国”）和冗余后缀（如“纪念馆”）。
 * 2. 拼音化处理：利用 pinyin4j 将清洗后的地名转为拼音，提升和风天气 API 的匹配率。
 * 3. 坐标自动补全：集成高德 POI 搜索 API，为 97 个红色地标自动补全经纬度。
 * 4. 双重保险：若通过地名搜不到天气 ID，则利用已有的坐标进行“逆地理编码”反查真实的行政区划（如：县/区），
 *    确保所有偏远景点的天气预报均能精准定位。
 * 
 * 使用说明：
 * 直接运行 main 方法，它会扫描 src/main/resources/data/landmarks-detail.json 并自动补全缺失字段。
 */
public class DataMaintenanceUtils {

    private static final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    /**
     * 自动从地标标题中提取区域信息（如“中华人民共和国吉木乃口岸” -> “吉木乃”）
     */
    public static String extractRegion(String title) {
        if (title == null || title.isBlank()) return "乌鲁木齐";
        
        // 1. 去除常见长前缀
        String cleaned = title.replaceAll("^(中华人民共和国|新疆维吾尔自治区|新疆生产建设兵团|新疆|兵团|伊犁哈萨克自治州|克孜勒苏柯尔克孜自治州|博尔塔拉蒙古自治州|昌吉回族自治州|巴音郭楞蒙古自治州)", "");
        
        // 2. 去除常见冗余后缀（从长到短匹配，避免误删）
        cleaned = cleaned.replaceAll("(烈士陵园|进疆纪念馆|总支队纪念馆|纪念馆|博物馆|文博院|风景区|军博园|纪念园|展览馆|工业展馆|文化展馆|规划展示馆|展示馆|系列景区|钟鼓楼|口岸|景区|故居|故城|哨所|展馆|馆|园|楼|所)$", "");
        
        // 3. 提取行政单位前的核心地名：市、县、区、盟
        Pattern pattern = Pattern.compile("^(.*?)(市|县|区|盟)");
        Matcher matcher = pattern.matcher(cleaned);
        if (matcher.find()) {
            String core = matcher.group(1);
            if (!core.isBlank()) return core;
        }
        
        // 4. 如果没有行政单位，直接返回清理后的文字
        return cleaned.isBlank() ? "乌鲁木齐" : cleaned;
    }

    /**
     * 将中文转换为拼音（不带声调）
     */
    public static String toPinyin(String chinese) {
        if (chinese == null) return "";
        StringBuilder pinyin = new StringBuilder();
        HanyuPinyinOutputFormat format = new HanyuPinyinOutputFormat();
        format.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        format.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        
        for (char c : chinese.toCharArray()) {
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
        return pinyin.toString();
    }

    // 密钥统一从环境变量读取（与 application.yml 的 ${ENV:} 一致），未配置则本工具降级返回 null
    private static final String AMAP_KEY = System.getenv().getOrDefault("AMAP_API_KEY", "");
    private static final String QW_KEY = System.getenv().getOrDefault("QWEATHER_API_KEY", "");
    private static final String QW_HOST = System.getenv().getOrDefault("QWEATHER_HOST", "nc7fbyx55w.re.qweatherapi.com");

    /**
     * 通过高德地图逆地理编码获取城市信息
     */
    public static Map<String, String> fetchAddressFromCoords(String location) {
        if (location == null || location.isBlank()) return null;
        try {
            String url = "https://restapi.amap.com/v3/geocode/regeo?location=" + 
                         location + "&key=" + AMAP_KEY + "&radius=1000&extensions=base";
            
            Map<String, Object> response = mapper.readValue(new java.net.URL(url), Map.class);
            if (response != null && "1".equals(response.get("status"))) {
                Map<String, Object> regeocode = (Map<String, Object>) response.get("regeocode");
                if (regeocode != null) {
                    Map<String, Object> addressComponent = (Map<String, Object>) regeocode.get("addressComponent");
                    if (addressComponent != null) {
                        Map<String, String> result = new java.util.HashMap<>();
                        Object city = addressComponent.get("city");
                        Object district = addressComponent.get("district");
                        // 有些地方 city 为空（如直辖市），则使用 district
                        result.put("city", (city instanceof String && !((String) city).isEmpty()) ? (String) city : (String) district);
                        result.put("district", (String) district);
                        return result;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("逆地理编码失败: " + location);
        }
        return null;
    }

    /**
     * 调用和风天气 GeoAPI 获取 Location ID
     */
    public static String fetchWeatherId(String locationName) {
        if (locationName == null || locationName.isBlank()) return null;
        try {
            String cleaned = locationName.replaceAll("(市|县|地区|自治区|自治州|盟)$", "");
            String pinyin = toPinyin(cleaned);
            System.out.println("正在查询 Weather ID: " + locationName + " -> " + pinyin);
            
            // 尝试使用标准 GeoAPI 域名
            String weatherId = callGeoApi(pinyin, "geoapi.qweather.com");
            if (weatherId != null) return weatherId;
            
            // 尝试使用用户提供的 apiHost
            return callGeoApi(pinyin, QW_HOST);
        } catch (Exception e) {
            System.err.println("获取 Weather ID 异常: " + locationName + " " + e.getMessage());
        }
        return null;
    }

    private static String callGeoApi(String location, String host) {
        try {
            String urlStr = "https://" + host + "/geo/v2/city/lookup?location=" + 
                         java.net.URLEncoder.encode(location, "UTF-8");
            
            java.net.URL url = new java.net.URL(urlStr);
            java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("X-QW-Api-Key", QW_KEY);
            conn.setRequestProperty("Accept-Encoding", "gzip"); // 明确请求 gzip 以提高性能
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            
            int code = conn.getResponseCode();
            if (code == 200) {
                java.io.InputStream is = conn.getInputStream();
                String encoding = conn.getContentEncoding();
                if ("gzip".equalsIgnoreCase(encoding)) {
                    is = new java.util.zip.GZIPInputStream(is);
                }
                
                Map<String, Object> response = mapper.readValue(is, Map.class);
                if (response != null && "200".equals(response.get("code"))) {
                    java.util.List<Map<String, Object>> locations = (java.util.List<Map<String, Object>>) response.get("location");
                    if (locations != null && !locations.isEmpty()) {
                        return (String) locations.get(0).get("id");
                    }
                }
            } else {
                // 如果 404 或其他，尝试在 URL 中带 Key (有些节点支持 Header 有些支持参数)
                String urlWithKey = urlStr + "&key=" + QW_KEY;
                conn = (java.net.HttpURLConnection) new java.net.URL(urlWithKey).openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Accept-Encoding", "gzip");
                if (conn.getResponseCode() == 200) {
                    java.io.InputStream is = conn.getInputStream();
                    if ("gzip".equalsIgnoreCase(conn.getContentEncoding())) {
                        is = new java.util.zip.GZIPInputStream(is);
                    }
                    Map<String, Object> response = mapper.readValue(is, Map.class);
                    if (response != null && "200".equals(response.get("code"))) {
                        java.util.List<Map<String, Object>> locations = (java.util.List<Map<String, Object>>) response.get("location");
                        if (locations != null && !locations.isEmpty()) {
                            return (String) locations.get(0).get("id");
                        }
                    }
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    /**
     * 调用高德地图 POI 搜索 API 获取经纬度
     */
    public static String fetchCoordinates(String keywords) {
        if (keywords == null || keywords.isBlank()) return null;
        try {
            // 使用简易的 URL 拼接，避免引入过多依赖
            String url = "https://restapi.amap.com/v3/place/text?keywords=" + 
                         java.net.URLEncoder.encode(keywords, "UTF-8") + 
                         "&key=" + AMAP_KEY + "&offset=1&page=1";
            
            // 使用 ObjectMapper 读取远程 JSON
            Map<String, Object> response = mapper.readValue(new java.net.URL(url), Map.class);
            if (response != null && "1".equals(response.get("status"))) {
                java.util.List<Map<String, Object>> pois = (java.util.List<Map<String, Object>>) response.get("pois");
                if (pois != null && !pois.isEmpty()) {
                    return (String) pois.get(0).get("location");
                }
            }
        } catch (Exception e) {
            System.err.println("获取坐标失败: " + keywords);
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        // 使用示例：读取并处理 landmarks-detail.json
        File file = new File("src/main/resources/data/landmarks-detail.json");
        if (!file.exists()) {
            System.out.println("文件不存在: " + file.getAbsolutePath());
            return;
        }

        Map<String, Map<String, Object>> data = mapper.readValue(file, new TypeReference<>() {});
        
        for (Map.Entry<String, Map<String, Object>> entry : data.entrySet()) {
            Map<String, Object> site = entry.getValue();
            Object titleObj = site.get("title");
            String zhTitle = "";
            if (titleObj instanceof Map) {
                zhTitle = (String) ((Map<?, ?>) titleObj).get("zh");
            }
            
            // 1. 确保有 region 字段
            if (!site.containsKey("region") || site.get("region") == null) {
                String region = extractRegion(zhTitle);
                site.put("region", region);
                System.out.println("为 " + zhTitle + " 自动填充区域: " + region);
            }
            
            // 2. 自动生成 regionPinyin 方便天气查询
            String region = (String) site.get("region");
            site.put("regionPinyin", toPinyin(region));

            // 3. 自动获取并填充和风天气 Location ID
            if (!site.containsKey("weatherLocationId") || site.get("weatherLocationId") == null || site.get("weatherLocationId").toString().isBlank()) {
                String weatherId = fetchWeatherId(region);
                
                // 如果通过 region 找不到，尝试通过坐标反查真实的行政区划
                if (weatherId == null && site.containsKey("coordinates") && site.get("coordinates") != null) {
                    String coords = site.get("coordinates").toString();
                    Map<String, String> address = fetchAddressFromCoords(coords);
                    if (address != null) {
                        // 优先尝试区县，因为天气预报通常更精准
                        weatherId = fetchWeatherId(address.get("district"));
                        if (weatherId == null) {
                            weatherId = fetchWeatherId(address.get("city"));
                        }
                    }
                }

                if (weatherId != null) {
                    site.put("weatherLocationId", weatherId);
                    System.out.println("为 " + zhTitle + " (" + region + ") 自动填充 WeatherID: " + weatherId);
                }
            }

            // 4. 自动获取并填充经纬度坐标
            if (!site.containsKey("coordinates") || site.get("coordinates") == null || site.get("coordinates").toString().isBlank()) {
                String coords = fetchCoordinates(zhTitle);
                if (coords != null) {
                    site.put("coordinates", coords);
                    System.out.println("为 " + zhTitle + " 自动填充坐标: " + coords);
                }
            }
        }

        // 写回文件
        mapper.writeValue(file, data);
        System.out.println("数据处理完成！已更新 " + data.size() + " 个地标。");
    }
}
