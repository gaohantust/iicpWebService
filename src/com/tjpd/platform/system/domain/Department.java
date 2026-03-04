package com.tjpd.platform.system.domain;

import com.tjpd.platform.core.TreeEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Entity
@Table(name = "pl_department")
public class Department extends TreeEntity<Department> {
    /**
     * 类型 string ,int,double
     */
    @Column(nullable = true)
    private String type;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
