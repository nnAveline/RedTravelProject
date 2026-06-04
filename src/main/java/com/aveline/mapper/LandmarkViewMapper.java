package com.aveline.mapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.aveline.entity.Landmark;
import com.aveline.entity.LandmarkImage;
import com.aveline.entity.QuizQuestion;
import com.aveline.util.JsonDataHelper;

public final class LandmarkViewMapper {

    private LandmarkViewMapper() {}

    /** 列表项：保留 i18n 结构，供 LocaleResolver 解析 */
    public static Map<String, Object> toListItem(Landmark lm) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", lm.getId());
        out.put("folder", lm.getFolder());
        out.put("category", lm.getCategory());
        out.put("title", JsonDataHelper.parseMap(lm.getTitleJson()));
        out.put("location", JsonDataHelper.parseMap(lm.getLocationJson()));
        out.put("type", JsonDataHelper.parseMap(lm.getTypeJson()));
        out.put("level", JsonDataHelper.parseMap(lm.getLevelJson()));
        out.put("tags", JsonDataHelper.parseMap(lm.getTagsJson()));
        out.put("简介", JsonDataHelper.parseMap(lm.getIntroJson()));
        String cover = resolveCoverUrl(lm);
        if (cover != null) {
            out.put("coverImage", cover);
        }
        return out;
    }

    /** 详情：保留 i18n + 图片 + 侧栏字段 */
    public static Map<String, Object> toDetailMap(Landmark lm) {
        Map<String, Object> out = toListItem(lm);
        out.put("address", lm.getAddress());
        out.put("phone", lm.getPhone());
        out.put("openTime", lm.getOpenTime());
        out.put("coordinates", lm.getCoordinates());
        out.put("visitDurationMinutes", lm.getVisitDurationMinutes());
        out.put("transportation", lm.getTransportation());
        out.put("value", lm.getValueText());
        out.put("videoUrl", lm.getVideoUrl());

        String mainImage = resolveCoverUrl(lm);
        if (mainImage != null) {
            out.put("mainImage", mainImage);
        }

        List<Map<String, Object>> gallery = buildGallery(lm);
        if (!gallery.isEmpty()) {
            out.put("gallery", gallery);
        }
        return out;
    }

    /** 路线等内部调用：原始 Map，不解析 locale */
    public static Map<String, Object> toRawDetail(Landmark lm) {
        return toDetailMap(lm);
    }

    private static String resolveCoverUrl(Landmark lm) {
        if (lm.getImages() == null || lm.getImages().isEmpty()) {
            return null;
        }
        return lm.getImages().stream()
                .filter(img -> Boolean.TRUE.equals(img.getCover()))
                .findFirst()
                .or(() -> lm.getImages().stream().findFirst())
                .map(LandmarkImage::getUrl)
                .orElse(null);
    }

    private static List<Map<String, Object>> buildGallery(Landmark lm) {
        List<Map<String, Object>> gallery = new ArrayList<>();
        if (lm.getImages() == null) return gallery;
        for (LandmarkImage img : lm.getImages()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("src", img.getUrl());
            if (img.getAltText() != null) item.put("alt", img.getAltText());
            gallery.add(item);
        }
        return gallery;
    }

    public static Map<String, Object> toAdminMap(Landmark lm) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", lm.getId());
        out.put("folder", lm.getFolder());
        out.put("category", lm.getCategory());
        out.put("address", lm.getAddress());
        out.put("phone", lm.getPhone());
        out.put("openTime", lm.getOpenTime());
        out.put("coordinates", lm.getCoordinates());
        out.put("visitDurationMinutes", lm.getVisitDurationMinutes());
        out.put("transportation", lm.getTransportation());
        out.put("valueText", lm.getValueText());
        out.put("videoUrl", lm.getVideoUrl());
        out.put("sortOrder", lm.getSortOrder());
        out.put("enabled", lm.getEnabled());
        out.put("title", JsonDataHelper.parseMap(lm.getTitleJson()));
        out.put("location", JsonDataHelper.parseMap(lm.getLocationJson()));
        out.put("type", JsonDataHelper.parseMap(lm.getTypeJson()));
        out.put("level", JsonDataHelper.parseMap(lm.getLevelJson()));
        out.put("tags", JsonDataHelper.parseMap(lm.getTagsJson()));
        out.put("intro", JsonDataHelper.parseMap(lm.getIntroJson()));
        List<Map<String, Object>> images = new ArrayList<>();
        if (lm.getImages() != null) {
            for (LandmarkImage img : lm.getImages()) {
                Map<String, Object> im = new LinkedHashMap<>();
                im.put("id", img.getId());
                im.put("url", img.getUrl());
                im.put("sortOrder", img.getSortOrder());
                im.put("cover", img.getCover());
                im.put("altText", img.getAltText());
                images.add(im);
            }
        }
        out.put("images", images);
        return out;
    }

    public static Map<String, Object> quizToMap(QuizQuestion q) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", q.getId());
        out.put("type", q.getType());
        out.put("question", JsonDataHelper.parseMap(q.getQuestionJson()));
        out.put("options", JsonDataHelper.parseMap(q.getOptionsJson()));
        out.put("category", JsonDataHelper.parseMap(q.getCategoryJson()));
        out.put("explanation", JsonDataHelper.parseMap(q.getExplanationJson()));
        if (q.getCorrectIndex() != null) out.put("correctIndex", q.getCorrectIndex());
        if (q.getCorrectIndicesJson() != null) {
            out.put("correctIndices", JsonDataHelper.parseIntList(q.getCorrectIndicesJson()));
        }
        if (q.getCorrectTextJson() != null) {
            out.put("correctText", JsonDataHelper.parseMap(q.getCorrectTextJson()));
        }
        out.put("enabled", q.getEnabled());
        out.put("sortOrder", q.getSortOrder());
        return out;
    }

    public static void applyLandmarkFromMap(Landmark lm, Map<String, Object> body) {
        if (body.containsKey("folder")) lm.setFolder(str(body.get("folder")));
        if (body.containsKey("category")) lm.setCategory(str(body.get("category")));
        if (body.containsKey("address")) lm.setAddress(str(body.get("address")));
        if (body.containsKey("phone")) lm.setPhone(str(body.get("phone")));
        if (body.containsKey("openTime")) lm.setOpenTime(str(body.get("openTime")));
        if (body.containsKey("coordinates")) lm.setCoordinates(str(body.get("coordinates")));
        if (body.containsKey("transportation")) lm.setTransportation(str(body.get("transportation")));
        if (body.containsKey("valueText")) lm.setValueText(str(body.get("valueText")));
        if (body.containsKey("videoUrl")) lm.setVideoUrl(str(body.get("videoUrl")));
        if (body.containsKey("visitDurationMinutes") && body.get("visitDurationMinutes") instanceof Number n) {
            lm.setVisitDurationMinutes(n.intValue());
        }
        if (body.containsKey("sortOrder") && body.get("sortOrder") instanceof Number n) {
            lm.setSortOrder(n.intValue());
        }
        if (body.containsKey("enabled")) lm.setEnabled(Boolean.TRUE.equals(body.get("enabled")));
        if (body.containsKey("title")) lm.setTitleJson(JsonDataHelper.toJson(body.get("title")));
        if (body.containsKey("location")) lm.setLocationJson(JsonDataHelper.toJson(body.get("location")));
        if (body.containsKey("type")) lm.setTypeJson(JsonDataHelper.toJson(body.get("type")));
        if (body.containsKey("level")) lm.setLevelJson(JsonDataHelper.toJson(body.get("level")));
        if (body.containsKey("tags")) lm.setTagsJson(JsonDataHelper.toJson(body.get("tags")));
        if (body.containsKey("intro")) lm.setIntroJson(JsonDataHelper.toJson(body.get("intro")));
    }

    public static void applyQuizFromMap(QuizQuestion q, Map<String, Object> body) {
        if (body.containsKey("type")) q.setType(str(body.get("type")));
        if (body.containsKey("question")) q.setQuestionJson(JsonDataHelper.toJson(body.get("question")));
        if (body.containsKey("options")) q.setOptionsJson(JsonDataHelper.toJson(body.get("options")));
        if (body.containsKey("category")) q.setCategoryJson(JsonDataHelper.toJson(body.get("category")));
        if (body.containsKey("explanation")) q.setExplanationJson(JsonDataHelper.toJson(body.get("explanation")));
        if (body.containsKey("correctIndex") && body.get("correctIndex") instanceof Number n) {
            q.setCorrectIndex(n.intValue());
        }
        if (body.containsKey("correctIndices")) {
            q.setCorrectIndicesJson(JsonDataHelper.toJson(body.get("correctIndices")));
        }
        if (body.containsKey("correctText")) {
            q.setCorrectTextJson(JsonDataHelper.toJson(body.get("correctText")));
        }
        if (body.containsKey("sortOrder") && body.get("sortOrder") instanceof Number n) {
            q.setSortOrder(n.intValue());
        }
        if (body.containsKey("enabled")) q.setEnabled(Boolean.TRUE.equals(body.get("enabled")));
    }

    private static String str(Object v) {
        return v == null ? null : v.toString();
    }
}
