package com.tjpd.platform.system.domain;

import com.tjpd.platform.core.ArchiveEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import com.tjpd.platform.util.json.annotation.SelfJsonIngore;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.Transient;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

@Table(name = "pl_user")
@Entity
public class User extends ArchiveEntity implements Serializable {
    /**
     *
     */
    private static final long serialVersionUID = 1L;
    @Column(nullable = false, length = 100)
    @NotNull(message = "密码不允许为空")
    @SelfJsonIngore
    private String password;

    @Column(nullable = true, length = 50)
    private String email;

    @Column(name = "sex", nullable = true, length = 30)
    @ColumnExt(comment = "性别", order = 10)
    private String sex;

    @Column(name = "is_not_verify", nullable = true, length = 30)
    @ColumnExt(comment = "是否支持免登录 是：1 否：0", order = 15)
    private String isNotVerify;

    public String getIsNotVerify() {
        return isNotVerify;
    }

    public void setIsNotVerify(String isNotVerify) {
        this.isNotVerify = isNotVerify;
    }

    @Transient
    private String photo;


    public String getPhoto() {
        return photo;
    }

    public void setPhoto(String photo) {
        this.photo = photo;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSex() {
        return sex;
    }

    public void setSex(String sex) {
        this.sex = sex;
    }


}
