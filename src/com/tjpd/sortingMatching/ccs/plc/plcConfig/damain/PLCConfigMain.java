package com.tjpd.sortingMatching.ccs.plc.plcConfig.damain;


import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "plc_config_main")
@Entity
@org.hibernate.annotations.Table(appliesTo = "plc_config_main", comment = "PLC配置主表")
public class PLCConfigMain extends BusinessEntity {

    @Column(nullable = true, length = 80)
    @ColumnExt(comment = "名称", order = 1)
    private String plc_name;

    @Column(nullable = true)
    @ColumnExt(comment = "类型(1:S7,2:Keepserver,3:ModbusTCP,4:Ads)", order = 10)
    private Integer plc_type;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "IP地址(连接PLC地址)", order = 20)
    private String plc_ip;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "端口", order = 21)
    private String plc_post;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "区块", order = 30)
    private String s7_block;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "机架", order = 40)
    private String rack;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "插槽", order = 50)
    private String sockets;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "连接超时时间", order = 60)
    private String timeout;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "Kepserver账号", order = 61)
    private String kep_username;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "Kepserver密码", order = 62)
    private String kep_password;

    @Column(nullable = true, length = 40)
    @ColumnExt(comment = "Kepserver注册ID", order = 63)
    private String kep_clsid;
    /*
    * 0未启用，1已启用，默认值为1。
    * */
    @Column(nullable = true,columnDefinition = "int default 1")
    @ColumnExt(comment = "状态", order = 70)
    private Integer status;

    public String getPlc_name() {
        return plc_name;
    }

    public void setPlc_name(String plc_name) {
        this.plc_name = plc_name;
    }

    public Integer getPlc_type() {
        return plc_type;
    }

    public void setPlc_type(Integer plc_type) {
        this.plc_type = plc_type;
    }

    public String getPlc_ip() {
        return plc_ip;
    }

    public void setPlc_ip(String plc_ip) {
        this.plc_ip = plc_ip;
    }

    public String getS7_block() {
        return s7_block;
    }

    public void setS7_block(String s7_block) {
        this.s7_block = s7_block;
    }

    public String getPlc_post() {
        return plc_post;
    }

    public void setPlc_post(String plc_post) {
        this.plc_post = plc_post;
    }

    public String getRack() {
        return rack;
    }

    public void setRack(String rack) {
        this.rack = rack;
    }

    public String getSockets() {
        return sockets;
    }

    public void setSockets(String sockets) {
        this.sockets = sockets;
    }

    public String getTimeout() {
        return timeout;
    }

    public void setTimeout(String timeout) {
        this.timeout = timeout;
    }

    public String getKep_username() {
        return kep_username;
    }

    public void setKep_username(String kep_username) {
        this.kep_username = kep_username;
    }

    public String getKep_password() {
        return kep_password;
    }

    public void setKep_password(String kep_password) {
        this.kep_password = kep_password;
    }

    public String getKep_clsid() {
        return kep_clsid;
    }

    public void setKep_clsid(String kep_clsid) {
        this.kep_clsid = kep_clsid;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }
}
