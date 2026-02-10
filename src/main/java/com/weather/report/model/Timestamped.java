package com.weather.report.model;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/**
 * Base class carrying audit metadata (creator/updater and timestamps).
 */
@MappedSuperclass
public class Timestamped {
  @Column(name = "created_by")
  private String createdBy;
  @Column(name = "created_at")
  private LocalDateTime createdAt;
  @Column(name = "modified_by")
  private String modifiedBy;
  @Column(name = "modified_at")
  private LocalDateTime modifiedAt;

  public void setCreatedBy(String createdBy) {
    this.createdBy = createdBy;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public void setModifiedBy(String modifiedBy) {
    this.modifiedBy = modifiedBy;
  }

  public void setModifiedAt(LocalDateTime modifiedAt) {
    this.modifiedAt = modifiedAt;
  }

  public String getCreatedBy() {
    return createdBy;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public String getModifiedBy() {
    return modifiedBy;
  }

  public LocalDateTime getModifiedAt() {
    return modifiedAt;
  }

}
