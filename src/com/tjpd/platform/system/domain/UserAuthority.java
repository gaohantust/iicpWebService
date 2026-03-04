package com.tjpd.platform.system.domain;


import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import com.tjpd.platform.core.BusinessEntity;

@Entity
@Table(name = "pl_userAuthority")
public class UserAuthority extends BusinessEntity {
    @ManyToOne
    @JoinColumn(name = "pl_user", nullable = false)
    private User user;

    @ManyToOne
    @JoinColumn(name = "authority", nullable = false)
    private Authority authority;
    // 来源类别:role,通过角色赋的权限
    // auth:通过选择权限进行赋值
    @Column(nullable = false, length = 4)
    private String from_type;
    // roleID
    @Column(nullable = true, length = 32)
    private String from_role_id;

    public String getFrom_type() {
        return from_type;
    }

    public void setFrom_type(String from_type) {
        this.from_type = from_type;
    }

    public String getFrom_role_id() {
        return from_role_id;
    }

    public void setFrom_role_id(String from_role_id) {
        this.from_role_id = from_role_id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Authority getAuthority() {
        return authority;
    }

    public void setAuthority(Authority authority) {
        this.authority = authority;
    }

}
