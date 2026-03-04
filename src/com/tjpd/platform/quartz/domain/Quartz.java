package com.tjpd.platform.quartz.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

import com.tjpd.platform.core.ArchiveEntity;

@Entity
@Table(name = "pl_quartz")
public class Quartz extends ArchiveEntity {
    /**
     * 执行频次
     */
    @Column(nullable = false, length = 100)
    private String freq;
    /**
     * 目标
     */
    @Column(nullable = false, length = 200)
    private String target;
    /**
     * 备注
     */
    @Column(nullable = true, length = 200)
    private String remark;
    /**
     * 1 ：需要立即执行，精确到毫秒级别
     */
    @Column(nullable = true, length = 100)
    private String type;


    public String getFreq() {
        return freq;
    }

    public void setFreq(String freq) {
        this.freq = freq;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }


}
