package com.tjpd.setting.param.system.domain;

import com.alibaba.fastjson.JSONArray;
import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.system.domain.Dictionary;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @Description 系统参数
 */

@Table(name = "params")
@Entity
@org.hibernate.annotations.Table(appliesTo="params",comment="参数配置表")
public class Params extends BusinessEntity {

    @Column(name = "param_key",length = 40)
    @ColumnExt(comment="编码",order=1)
    private String paramKey;

    @Column(name = "param_name",length = 40)
    @ColumnExt(comment="参数名称",order=10)
    private String paramName;

    @Column(name = "param_value",length = 200)
    @ColumnExt(comment="参数值",order=20)
    private String paramValue;

    @Column(name = "description",length = 100)
    @ColumnExt(comment="描述",order=30)
    private String description;

    @Column(name = "param_group",length = 100)
    @ColumnExt(comment="参数组",order=40)
    private String group;

    @Column(name = "display_control")
    @ColumnExt(comment="显示控件 1:文本框，2：数字框，3：下拉框，4：单选，5：复选，6：上传控件",order=41)
    private Integer displayControl;

    @Column(name = "required")
    @ColumnExt(comment="是否必填 1：是，0否（默认值）",order=42)
    private Integer required;

    @Column(name = "dict_code",length = 30)
    @ColumnExt(comment="字典编号",order=43)
    private String dictCode;

    @Column(name = "list_sql",length = 4000)
    @ColumnExt(comment="列表sql 返回code、name两项属性",order=44)
    private String listSql;

    @Transient
    private List<Param> listData;

    public  List<Param> getListData() {
        return listData;
    }

    public void setListData( List<Param> listData) {
        this.listData = listData;
    }

    public Integer getDisplayControl() {
        return displayControl;
    }

    public void setDisplayControl(Integer displayControl) {
        this.displayControl = displayControl;
    }

    public Integer getRequired() {
        return required;
    }

    public void setRequired(Integer required) {
        this.required = required;
    }

    public String getDictCode() {
        return dictCode;
    }

    public void setDictCode(String dictCode) {
        this.dictCode = dictCode;
    }

    public String getListSql() {
        return listSql;
    }

    public void setListSql(String listSql) {
        this.listSql = listSql;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getParamKey() {
        return paramKey;
    }

    public void setParamKey(String paramKey) {
        this.paramKey = paramKey;
    }

    public String getParamName() {
        return paramName;
    }

    public void setParamName(String paramName) {
        this.paramName = paramName;
    }

    public String getParamValue() {
        return paramValue;
    }

    public void setParamValue(String paramValue) {
        this.paramValue = paramValue;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
