package com.tjpd.platform.system.domain;

import java.util.Date;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;
import javax.persistence.Transient;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.json.annotation.SelfJsonIngore;

@Entity
@Table(name = "pl_file")
public class DFile extends BusinessEntity {
    @Column(nullable = false, length = 300)
    private String name;
    @Column(nullable = false, length = 100)
    private String type;
    @Column(nullable = true)
    private long file_size;
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = false)
    private Date last_modified_date;
    @Column(nullable = false, length = 40)
    private String entity_id;
    @Column(nullable = false, length = 30)
    private String entity_key;
    @Column(nullable = false, length = 30)
    private String ext;
    @Column(nullable = true, length = 200)
    @SelfJsonIngore
    private String path;
    @Transient
    private Date lastModifiedDate;
    @Transient
    private String previewImage;
    @Transient
    private String orig_size;
    @Transient
    private String data;
    @Transient
    private String state;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getFile_size() {
        return file_size;
    }

    public void setFile_size(long file_size) {
        this.file_size = file_size;
    }

    public String getOrig_size() {
        return orig_size;
    }

    public void setOrig_size(String orig_size) {
        this.orig_size = orig_size;
    }

    public Date getLast_modified_date() {
        return last_modified_date;
    }

    public void setLast_modified_date(Date last_modified_date) {
        this.last_modified_date = last_modified_date;
    }

    public String getEntity_id() {
        return entity_id;
    }

    public void setEntity_id(String entity_id) {
        this.entity_id = entity_id;
    }

    public String getEntity_key() {
        return entity_key;
    }

    public void setEntity_key(String entity_key) {
        this.entity_key = entity_key;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Date getLastModifiedDate() {
        return lastModifiedDate;
    }

    public void setLastModifiedDate(Date lastModifiedDate) {
        this.lastModifiedDate = lastModifiedDate;
    }

    public String getPreviewImage() {
        return previewImage;
    }

    public void setPreviewImage(String previewImage) {
        this.previewImage = previewImage;
    }

    public String getExt() {
        return ext;
    }

    public void setExt(String ext) {
        this.ext = ext;
    }


}
