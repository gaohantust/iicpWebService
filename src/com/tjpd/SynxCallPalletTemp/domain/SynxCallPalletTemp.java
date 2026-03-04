package com.tjpd.SynxCallPalletTemp.domain;

import com.tjpd.platform.core.BusinessEntity;
import com.tjpd.platform.util.jpa.annotation.ColumnExt;
import com.tjpd.platform.util.json.annotation.RefJsonWrite;

import javax.persistence.*;
import java.util.Date;

@Table(name = "synx_call_pallet_temp")
@Entity
@org.hibernate.annotations.Table(appliesTo="synx_call_pallet_temp",comment="呼叫托盘临时表")
public class SynxCallPalletTemp extends BusinessEntity {
    //主键	id	varchar(40)
    //托盘位置编号	pallet_position_no	varchar(40)
    //RFID最后时间	create_time	datetime
    //发送到地址	pending_url	varchar(255)
    //待发送内容	pending_content	varchar(4000)
    @Column(nullable = true,length = 40)
    @ColumnExt(comment="托盘位置编号",order=10)
    private String pallet_position_no;
    @Temporal(TemporalType.TIMESTAMP)
    @Column(nullable = true)
    @RefJsonWrite
    @ColumnExt(comment="RFID最后时间",order=20)
    private Date create_time;
    @Column(nullable = true,length = 255)
    @ColumnExt(comment="发送到地址",order=30)
    private String pending_url;
    @Column(nullable = true,length = 4000)
    @ColumnExt(comment="待发送内容",order=40)
    private String pending_content;




    public String getPallet_position_no() {
        return pallet_position_no;
    }

    public void setPallet_position_no(String pallet_position_no) {
        this.pallet_position_no = pallet_position_no;
    }

    public Date getCreate_time() {
        return create_time;
    }

    public void setCreate_time(Date create_time) {
        this.create_time = create_time;
    }

    public String getPending_url() {
        return pending_url;
    }

    public void setPending_url(String pending_url) {
        this.pending_url = pending_url;
    }

    public String getPending_content() {
        return pending_content;
    }

    public void setPending_content(String pending_content) {
        this.pending_content = pending_content;
    }
}
