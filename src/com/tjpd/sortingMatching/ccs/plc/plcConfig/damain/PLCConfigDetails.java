package com.tjpd.sortingMatching.ccs.plc.plcConfig.damain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "plc_config_details")
@Entity
@org.hibernate.annotations.Table(appliesTo="plc_config_details",comment="PLC配置子表")
public class PLCConfigDetails extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="PLC配置主表id",order=1)
    private String config_main_id;

    @Column(nullable = true,length = 30)
    @ColumnExt(comment="服务类bean名称",order=5)
    private String bean_name;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="接口中文名称",order=10)
    private String interface_zh_name;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="接口英文名称",order=20)
    private String interface_en_name;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="属性中文名称",order=21)
    private String attribute_zh_name;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="属性英文名称",order=21)
    private String attribute_en_name;

    @Column(nullable = true,length = 200)
    @ColumnExt(comment="描述",order=30)
    private String description;

    @Column(nullable = true)
    @ColumnExt(comment="起始地址",order=40)
    private Integer origin_address;

    /*
    * 用于ModBus协议
    * */
    @Column(nullable = true)
    @ColumnExt(comment="寄存器数量",order=41)
    private Integer reg_numbers;

    /*
     * 1:双字节带符号整数，
     * 2：四字节带符号整数，
     * 3：八字节带符号整数，
     * 4：字符串
     * */
    @Column(nullable = true)
    @ColumnExt(comment="数据类型",order=42)
    private int data_type;

    @Column(nullable = true)
    @ColumnExt(comment="1接收,2 发送",order=50)
    private Integer interface_type;

    @Column(nullable = true)
    @ColumnExt(comment="0未启用，1已启用，默认值为1。",order=60)
    private int status = 1;

    public String getConfig_main_id() {
        return config_main_id;
    }

    public void setConfig_main_id(String config_main_id) {
        this.config_main_id = config_main_id;
    }

    public String getBean_name() {
        return bean_name;
    }

    public void setBean_name(String bean_name) {
        this.bean_name = bean_name;
    }

    public String getInterface_zh_name() {
        return interface_zh_name;
    }

    public void setInterface_zh_name(String interface_zh_name) {
        this.interface_zh_name = interface_zh_name;
    }

    public String getInterface_en_name() {
        return interface_en_name;
    }

    public void setInterface_en_name(String interface_en_name) {
        this.interface_en_name = interface_en_name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getOrigin_address() {
        return origin_address;
    }

    public void setOrigin_address(Integer origin_address) {
        this.origin_address = origin_address;
    }

    public Integer getReg_numbers() {
        return reg_numbers;
    }

    public void setReg_numbers(Integer reg_numbers) {
        this.reg_numbers = reg_numbers;
    }

    public int getData_type() {
        return data_type;
    }

    public void setData_type(int data_type) {
        this.data_type = data_type;
    }

    public Integer getInterface_type() {
        return interface_type;
    }

    public void setInterface_type(Integer interface_type) {
        this.interface_type = interface_type;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getAttribute_zh_name() {
        return attribute_zh_name;
    }

    public void setAttribute_zh_name(String attribute_zh_name) {
        this.attribute_zh_name = attribute_zh_name;
    }

    public String getAttribute_en_name() {
        return attribute_en_name;
    }

    public void setAttribute_en_name(String attribute_en_name) {
        this.attribute_en_name = attribute_en_name;
    }
}
