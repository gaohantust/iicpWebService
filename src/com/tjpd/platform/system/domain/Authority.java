package com.tjpd.platform.system.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

import com.tjpd.platform.core.TreeEntity;

@Entity
@Table(name = "pl_authority")
public class Authority extends TreeEntity<Authority> {
    @Column(nullable = false, length = 30)
    private String type;
    @Column(nullable = true, length = 30)
    private String route;
    @Column(nullable = true, length = 200)
    private String url;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }


    public String getRoute() {
        return route;
    }

    public void setRoute(String route) {
        this.route = route;
    }

}
