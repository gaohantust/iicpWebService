package com.tjpd.platform.system.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

import com.tjpd.platform.core.TreeEntity;

@Entity
@Table(name = "pl_dictionary")
public class Dictionary extends TreeEntity<Dictionary> {

    @Column(nullable = true, length = 100)
    private String dic_describe;

    public String getDic_describe() {
        return dic_describe;
    }

    public void setDic_describe(String dic_describe) {
        this.dic_describe = dic_describe;
    }


}
