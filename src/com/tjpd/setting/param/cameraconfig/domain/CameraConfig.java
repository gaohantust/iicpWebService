package com.tjpd.setting.param.cameraconfig.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * @author hanyubao
 */
@Table(name = "camera_config")
@Entity
@org.hibernate.annotations.Table(appliesTo="camera_config",comment="视觉相机参数表")
public class CameraConfig  extends BusinessEntity {
    @Column(name = "steel_material",length = 40)
    @ColumnExt(comment="钢板材质",order=1)
    private String steel_material;

    @Column(name = "exposure_time")
    @ColumnExt(comment="曝光时间",order=20)//曝光时间（微秒） 如果非空或大于0，则视觉使用此参数
    private Integer exposure_time;

    public String getSteel_material() {
        return steel_material;
    }

    public void setSteel_material(String steel_material) {
        this.steel_material = steel_material;
    }

    public Integer getExposure_time() {
        return exposure_time;
    }

    public void setExposure_time(Integer exposure_time) {
        this.exposure_time = exposure_time;
    }
}
