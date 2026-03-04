package com.tjpd.platform.system.domain;


import javax.persistence.Entity;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

import com.tjpd.platform.core.BusinessEntity;

//用户角色
@Entity
@Table(name = "pl_userRole")
public class UserRole extends BusinessEntity {
    @ManyToOne
    @JoinColumn(name = "pl_user", nullable = true)
    private User user;

    @ManyToOne
    @JoinColumn(name = "role", nullable = false)
    private Role role;

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
