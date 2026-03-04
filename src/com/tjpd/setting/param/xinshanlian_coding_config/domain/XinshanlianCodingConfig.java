package com.tjpd.setting.param.xinshanlian_coding_config.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @author hanyubao
 */
@Table(name = "xinshanlian_coding_config")
@Entity
@org.hibernate.annotations.Table(appliesTo="xinshanlian_coding_config",comment="新闪联喷码模式配置表")
public class XinshanlianCodingConfig extends BusinessEntity {


    @Column(name = "code_min_length")
    @ColumnExt(comment="图形码明码长度下限",order=10)
    private Integer code_min_length;

    @Column(name = "code_max_length")
    @ColumnExt(comment="图形码明码长度上限",order=20)
    private Integer code_max_length;

    @Column(name = "mode",length = 6)
    @ColumnExt(comment="新闪联喷码模式",order=30)
    private String mode;

    public Integer getCode_min_length() {
        return code_min_length;
    }

    public void setCode_min_length(Integer code_min_length) {
        this.code_min_length = code_min_length;
    }

    public Integer getCode_max_length() {
        return code_max_length;
    }

    public void setCode_max_length(Integer code_max_length) {
        this.code_max_length = code_max_length;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
