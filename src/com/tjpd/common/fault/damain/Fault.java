package com.tjpd.common.fault.damain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "fault")
@Entity
@org.hibernate.annotations.Table(appliesTo="fault",comment="故障表")
public class Fault extends BusinessEntity {
    @Column(nullable = true)
    @ColumnExt(comment="故障等级",order=1)
    private Integer fault_priority;//1：低，2：中，3高

    @Column(nullable = true,length = 45)
    @ColumnExt(comment="异常类型",order=10)
    private String fault_type;

    @Column(nullable = true,length = 500)
    @ColumnExt(comment="故障信息",order=20)
    private String fault_message;

    public Integer getFault_priority() {
        return fault_priority;
    }

    public void setFault_priority(Integer fault_priority) {
        this.fault_priority = fault_priority;
    }

    public String getFault_type() {
        return fault_type;
    }

    public void setFault_type(String fault_type) {
        this.fault_type = fault_type;
    }

    public String getFault_message() {
        return fault_message;
    }

    public void setFault_message(String fault_message) {
        this.fault_message = fault_message;
    }
}
