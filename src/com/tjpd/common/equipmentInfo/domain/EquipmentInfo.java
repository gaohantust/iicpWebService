package com.tjpd.common.equipmentInfo.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "equipment_info")
@Entity
@org.hibernate.annotations.Table(appliesTo="equipment_info",comment="设备表")
public class EquipmentInfo extends BusinessEntity {

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="设备编码",order=1)
    private String equipment_code;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="设备名称",order=10)
    private String equipment_name;

    @Column(nullable = true)
    @ColumnExt(comment="设备状态",order=20)
    private Integer status;         //1.运行；2：待机；3：故障；4：关机

    @Column(nullable = true,length = 45)
    @ColumnExt(comment="公司编号",order=30)
    private String company_no;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="工厂编号",order=40)
    private String factory_no;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="资产编码",order=50)
    private String asset_no;

    @Column(nullable = true,length = 50)
    @ColumnExt(comment="系统型号",order=60)
    private String sys_model;

    @Column(nullable = true)
    @ColumnExt(comment="控制模式",order=70)
    private Integer control_mode;    //0：手动，1：自动

    @Column(nullable = true,length = 500)
    @ColumnExt(comment="故障信息",order=80)
    private String error_message;

    public String getEquipment_code() {
        return equipment_code;
    }

    public void setEquipment_code(String equipment_code) {
        this.equipment_code = equipment_code;
    }

    public String getEquipment_name() {
        return equipment_name;
    }

    public void setEquipment_name(String equipment_name) {
        this.equipment_name = equipment_name;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getCompany_no() {
        return company_no;
    }

    public void setCompany_no(String company_no) {
        this.company_no = company_no;
    }

    public String getFactory_no() {
        return factory_no;
    }

    public void setFactory_no(String factory_no) {
        this.factory_no = factory_no;
    }

    public String getAsset_no() {
        return asset_no;
    }

    public void setAsset_no(String asset_no) {
        this.asset_no = asset_no;
    }

    public String getSys_model() {
        return sys_model;
    }

    public void setSys_model(String sys_model) {
        this.sys_model = sys_model;
    }

    public Integer getControl_mode() {
        return control_mode;
    }

    public void setControl_mode(Integer control_mode) {
        this.control_mode = control_mode;
    }

    public String getError_message() {
        return error_message;
    }

    public void setError_message(String error_message) {
        this.error_message = error_message;
    }
}
