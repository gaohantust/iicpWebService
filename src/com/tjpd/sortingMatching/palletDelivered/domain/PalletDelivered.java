package com.tjpd.sortingMatching.palletDelivered.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;

@Table(name = "pallet_delivered")
@Entity
@org.hibernate.annotations.Table(appliesTo="pallet_delivered",comment="托盘已呼叫")
public class PalletDelivered extends BusinessEntity {

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="拉回托盘位置编号",order=1)
    private String pallet_position_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="柔性托盘位置组",order=10)
    private String flexible_position_group;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘类型ID",order=20)
    private String pallet_type_id;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘编号",order=30)
    private String pallet_no;

    @Column(nullable = true,length = 40)
    @ColumnExt(comment="中控托盘编号",order=40)
    private String ccs_pallet_no;

    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public String getFlexible_position_group() {
        return flexible_position_group;
    }

    public void setFlexible_position_group(String flexible_position_group) {
        this.flexible_position_group = flexible_position_group;
    }

    public String getPallet_type_id() {
        return pallet_type_id;
    }

    public void setPallet_type_id(String pallet_type_id) {
        this.pallet_type_id = pallet_type_id;
    }

    public String getPallet_no() {
        return pallet_no;
    }

    public void setPallet_no(String pallet_no) {
        this.pallet_no = pallet_no;
    }

    public String getCcs_pallet_no() {
        return ccs_pallet_no;
    }

    public void setCcs_pallet_no(String ccs_pallet_no) {
        this.ccs_pallet_no = ccs_pallet_no;
    }
}
