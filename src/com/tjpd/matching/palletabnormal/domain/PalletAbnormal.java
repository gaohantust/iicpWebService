package com.tjpd.matching.palletabnormal.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author hanyubao
 */
@Table(name = "pallet_abnormal")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_abnormal",comment="托盘异常处理方式配置表")//部分设计中叫“托盘异常信息维护表”
public class PalletAbnormal extends BusinessEntity {
    @Column(nullable = true)
    @ColumnExt(comment = "异常代码", order = 1)
    private Integer code; //1托盘行程受限、2来料托盘工件抓取受限、3来料托盘工件间距不符、4工件尺寸大于目标托盘、5机器人/桁架异常、9倒垛

    @Column(nullable = true, length = 100)
    @ColumnExt(comment = "异常描述", order = 10)
    private String desc;

    @Column(nullable = true)
    @ColumnExt(comment = "建议托盘目标区域", order = 20)
    private Integer target_place;//0无建议区域，1拉到人工区域 2拉到立库

    @Column(nullable = true, length = 100)
    @ColumnExt(comment = "建议托盘目标区域描述", order = 30)
    private String target_place_desc;

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }

    public Integer getTarget_place() {
        return target_place;
    }

    public void setTarget_place(Integer target_place) {
        this.target_place = target_place;
    }

    public String getTarget_place_desc() {
        return target_place_desc;
    }

    public void setTarget_place_desc(String target_place_desc) {
        this.target_place_desc = target_place_desc;
    }
}
