package com.tjpd.sortingMatching.standardpartattributes.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author hanyubao
 */
@Table(name = "standard_part_attributes")
@Entity
@org.hibernate.annotations.Table(appliesTo="standard_part_attributes",comment="标准工件属性表")
public class StandardPartAttributes extends BusinessEntity {

    @Column(nullable = true)
    @ColumnExt(comment="是否手动配置过端拾器 1：是，0否 默认值0",order=1)
    private int configured_sucker;

    @Column(nullable = true)
    @ColumnExt(comment="设置为无需自动分拣 1：是，0否 默认值0",order=10)
    private int noneed_sorting;

    @Column(nullable = true)
    @ColumnExt(comment="是否使用图纸角度解析工件 1：是，0否 默认值0",order=20)
    private int used_drawing_angle;

    @Column(nullable = true)
    @ColumnExt(comment="解析工件的偏移角度顺时针偏移角度 默认值0",order=30)
    private double offset_angle;

    public int getNoneed_sorting() {
        return noneed_sorting;
    }

    public void setNoneed_sorting(int noneed_sorting) {
        this.noneed_sorting = noneed_sorting;
    }

    public int getUsed_drawing_angle() {
        return used_drawing_angle;
    }

    public void setUsed_drawing_angle(int used_drawing_angle) {
        this.used_drawing_angle = used_drawing_angle;
    }

    public double getOffset_angle() {
        return offset_angle;
    }

    public void setOffset_angle(double offset_angle) {
        this.offset_angle = offset_angle;
    }

    public int getConfigured_sucker() {
        return configured_sucker;
    }

    public void setConfigured_sucker(int configured_sucker) {
        this.configured_sucker = configured_sucker;
    }
}
