package com.tjpd.setting.param.data_interface.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

/**
 * @Description 数据接口参数表
 */

@Table(name = "data_interfaces")
@Entity
@org.hibernate.annotations.Table(appliesTo="data_interfaces",comment="数据接口参数表")
public class DataInterfaceParam extends BusinessEntity {

    @Column(name = "interface_name",length = 30)
    @ColumnExt(comment="数据接口名称",order=1)
    private String interfaceName;

    @Column(name = "provider")
    @ColumnExt(comment="接口提供方 1:分拣系统，2：中控系统",order=2)
    private Integer provider;

    @Column(name = "group_no",length = 30)
    @ColumnExt(comment="分组编号 11:分拣系统与中控系统 21:分拣系统与视觉系统 31：分拣系统与小中控系统 41：分拣系统与PDA 51：小中控系统与PLC",order=3)
    private String groupNo;

    @Column(name = "sort_number")
    @ColumnExt(comment="顺序号",order=10)
    private int sortNumber;

    @Column(name = "dev_url",length = 500)
    @ColumnExt(comment="开发环境接口URL",order=20)
    private String devUrl;

    @Column(name = "prod_url",length = 500)
    @ColumnExt(comment="生产环境接口URL",order=30)
    private String prodUrl;

    @Column(name = "retry_duration")
    @ColumnExt(comment="重试周期 单位ms 为0表示发送失败后不重发",order=40)
    private int retryDuration;

    @Column(name = "retry_times")
    @ColumnExt(comment="重试次数 为0表示发送失败后不重发",order=50)
    private int retryTimes;

    @Column(name = "retry_failed_delete")
    @ColumnExt(comment="最后一次重试发送失败后是否删除",order=60)
    private int retryFailedDelete;

    @Column(name = "status")
    @ColumnExt(comment="0未启用，1已启用，默认值为1",order=70)
    private int status;

    @Column(name = "ext_dev_url",length = 500)
    @ColumnExt(comment="扩展开发环境接口URL",order=80)
    private String extDevUrl;

    @Column(name = "ext_prod_url",length = 500)
    @ColumnExt(comment="扩展生产环境接口URL",order=90)
    private String extProdUrl;

    public String getInterfaceName() {
        return interfaceName;
    }

    public void setInterfaceName(String interfaceName) {
        this.interfaceName = interfaceName;
    }

    public String getGroupNo() {
        return groupNo;
    }

    public void setGroupNo(String groupNo) {
        this.groupNo = groupNo;
    }

    public int getSortNumber() {
        return sortNumber;
    }

    public void setSortNumber(int sortNumber) {
        this.sortNumber = sortNumber;
    }

    public String getDevUrl() {
        return devUrl;
    }

    public void setDevUrl(String devUrl) {
        this.devUrl = devUrl;
    }

    public String getProdUrl() {
        return prodUrl;
    }

    public void setProdUrl(String prodUrl) {
        this.prodUrl = prodUrl;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getRetryDuration() {
        return retryDuration;
    }

    public void setRetryDuration(int retryDuration) {
        this.retryDuration = retryDuration;
    }

    public int getRetryTimes() {
        return retryTimes;
    }

    public void setRetryTimes(int retryTimes) {
        this.retryTimes = retryTimes;
    }

    public int getRetryFailedDelete() {
        return retryFailedDelete;
    }

    public void setRetryFailedDelete(int retryFailedDelete) {
        this.retryFailedDelete = retryFailedDelete;
    }

    public Integer getProvider() {
        return provider;
    }

    public void setProvider(Integer provider) {
        this.provider = provider;
    }

    public String getExtDevUrl() {
        return extDevUrl;
    }

    public void setExtDevUrl(String extDevUrl) {
        this.extDevUrl = extDevUrl;
    }

    public String getExtProdUrl() {
        return extProdUrl;
    }

    public void setExtProdUrl(String extProdUrl) {
        this.extProdUrl = extProdUrl;
    }
}
