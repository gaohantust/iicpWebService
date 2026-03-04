package com.tjpd.platform.core;

import javax.persistence.Column;
import javax.persistence.MappedSuperclass;

import com.tjpd.platform.util.json.annotation.RefJsonWrite;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: ArchiveEntiy
 * @Description: TODO 档案实体基类
 * @date 2017-2-13 上午10:15:51
 */
@MappedSuperclass
public class ArchiveEntity extends BusinessEntity {
    @Column(nullable = true)
    @RefJsonWrite
    private String code;
    @Column(nullable = true)
    @RefJsonWrite
    private String name;
    /**
     * 是否有效
     */
    @Column(nullable = true)
    @org.hibernate.annotations.Type(type = "yes_no")
    private Boolean valid = true;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Boolean getValid() {
        return valid;
    }

    public void setValid(Boolean valid) {
        this.valid = valid;
    }

}
