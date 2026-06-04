package com.aveline.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "landmarks")
public class Landmark {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 256)
    private String folder;

    @Column(length = 64)
    private String category;

    @Column(length = 512)
    private String address;

    @Column(length = 64)
    private String phone;

    @Column(name = "open_time", length = 256)
    private String openTime;

    @Column(length = 64)
    private String coordinates;

    @Column(name = "visit_duration_minutes")
    private Integer visitDurationMinutes = 60;

    @Column(length = 512)
    private String transportation;

    @Column(name = "value_text", columnDefinition = "TEXT")
    private String valueText;

    @Column(name = "video_url", length = 512)
    private String videoUrl;

    @Column(name = "title_json", columnDefinition = "JSON")
    private String titleJson;

    @Column(name = "location_json", columnDefinition = "JSON")
    private String locationJson;

    @Column(name = "type_json", columnDefinition = "JSON")
    private String typeJson;

    @Column(name = "level_json", columnDefinition = "JSON")
    private String levelJson;

    @Column(name = "tags_json", columnDefinition = "JSON")
    private String tagsJson;

    @Column(name = "intro_json", columnDefinition = "JSON")
    private String introJson;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private Boolean enabled = true;

    @OneToMany(mappedBy = "landmark", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC, id ASC")
    private List<LandmarkImage> images = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getFolder() { return folder; }
    public void setFolder(String folder) { this.folder = folder; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getOpenTime() { return openTime; }
    public void setOpenTime(String openTime) { this.openTime = openTime; }
    public String getCoordinates() { return coordinates; }
    public void setCoordinates(String coordinates) { this.coordinates = coordinates; }
    public Integer getVisitDurationMinutes() { return visitDurationMinutes; }
    public void setVisitDurationMinutes(Integer visitDurationMinutes) { this.visitDurationMinutes = visitDurationMinutes; }
    public String getTransportation() { return transportation; }
    public void setTransportation(String transportation) { this.transportation = transportation; }
    public String getValueText() { return valueText; }
    public void setValueText(String valueText) { this.valueText = valueText; }
    public String getVideoUrl() { return videoUrl; }
    public void setVideoUrl(String videoUrl) { this.videoUrl = videoUrl; }
    public String getTitleJson() { return titleJson; }
    public void setTitleJson(String titleJson) { this.titleJson = titleJson; }
    public String getLocationJson() { return locationJson; }
    public void setLocationJson(String locationJson) { this.locationJson = locationJson; }
    public String getTypeJson() { return typeJson; }
    public void setTypeJson(String typeJson) { this.typeJson = typeJson; }
    public String getLevelJson() { return levelJson; }
    public void setLevelJson(String levelJson) { this.levelJson = levelJson; }
    public String getTagsJson() { return tagsJson; }
    public void setTagsJson(String tagsJson) { this.tagsJson = tagsJson; }
    public String getIntroJson() { return introJson; }
    public void setIntroJson(String introJson) { this.introJson = introJson; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public List<LandmarkImage> getImages() { return images; }
    public void setImages(List<LandmarkImage> images) { this.images = images; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
