package com.aveline.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "landmark_images")
public class LandmarkImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "landmark_id", nullable = false)
    private Landmark landmark;

    @Column(nullable = false, length = 512)
    private String url;

    @Column(name = "storage_path", length = 512)
    private String storagePath;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "is_cover", nullable = false)
    private Boolean cover = false;

    @Column(name = "alt_text", length = 256)
    private String altText;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Landmark getLandmark() { return landmark; }
    public void setLandmark(Landmark landmark) { this.landmark = landmark; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public Boolean getCover() { return cover; }
    public void setCover(Boolean cover) { this.cover = cover; }
    public String getAltText() { return altText; }
    public void setAltText(String altText) { this.altText = altText; }
}
