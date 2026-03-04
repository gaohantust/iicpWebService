package com.tjpd.platform.core;

import com.alibaba.fastjson.annotation.JSONField;
import org.apache.poi.ss.formula.functions.T;
import org.apache.commons.lang3.StringUtils;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 接口请求体
 * @author PanFei
 * 2020-04-13 09:48:39
 */
public class IicpRequestBody {
    /**
     * 请求码，32位GUID
     */
    @JSONField(ordinal = 10)
    private String request_code;
    /**
     * 请求名称，接口的名称
     */
    @JSONField(ordinal = 20)
    private String request_name;
    /**
     * 请求时间戳，时间戳，格式为yyyy-MM-dd HH:mm:ss
     */
    @JSONField(ordinal = 30)
    private String request_time;

    @JSONField(ordinal = 35)
    private String interface_no;

    /**
     * 请求数据,可能是map也可能是数组
     */
    @JSONField(ordinal = 40)
    private Object request_data;

    @JSONField(ordinal = 50)
    private String stationNo1;
    /**
     * 工厂编号
     */
    @JSONField(ordinal = 60)
    private String factoryId;
    @JSONField(name = "RESEND_URL",ordinal = 70)
    private String  RESEND_URL;

    @JSONField(name = "CLEAR_URL",ordinal = 80)
    private String  CLEAR_URL;
    /**
     * 是否需要重发，0-需要重发，1-不需要重发
     */
    @JSONField(name = "resend_status",ordinal = 90)
    private int resend_status;



    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public IicpRequestBody() {
        super();
        this.resend_status = 0; // 默认需要重发
    }
    public IicpRequestBody(String request_code, String request_name, String request_time, String stationNo1, T request_data) {
        super();
        this.request_code = request_code;
        this.request_name = request_name;
        this.request_time = request_time;
        this.request_data = request_data;
        this.stationNo1 = stationNo1;
        this.resend_status = 0; // 默认需要重发
    }
    public IicpRequestBody(String request_code, String request_name, String request_time, String stationNo1,
                           T request_data,int resend_status) {
        super();
        this.request_code = request_code;
        this.request_name = request_name;
        this.request_time = request_time;
        this.request_data = request_data;
        this.stationNo1 = stationNo1;
        this.resend_status = resend_status;
    }

    public String getRequest_code() {
        return request_code;
    }
    public void setRequest_code(String request_code) {
        this.request_code = request_code;
    }
    public String getRequest_name() {
        return request_name;
    }
    public void setRequest_name(String request_name) {
        this.request_name = request_name;
    }
    public String getRequest_time() {
        if(StringUtils.isEmpty(request_time)){
            request_time = sdf.format(new Date());
        }
        return request_time;
    }
    public void setRequest_time(String request_time) {
        this.request_time = request_time;
    }
    public Object getRequest_data() {
        return request_data;
    }
    public void setRequest_data(Object request_data) {
        this.request_data = request_data;
    }

    public String getFactoryId() {
        return factoryId;
    }

    public void setFactoryId(String factoryId) {
        this.factoryId = factoryId;
    }

    public String getStationNo1() {
        return stationNo1;
    }

    public void setStationNo1(String stationNo1) {
        this.stationNo1 = stationNo1;
    }

    public String getInterface_no() {
        return interface_no;
    }

    public void setInterface_no(String interface_no) {
        this.interface_no = interface_no;
    }

    @JSONField(name = "RESEND_URL")
    public String getRESEND_URL() {
        return RESEND_URL;
    }
    @JSONField(name = "RESEND_URL")
    public void setRESEND_URL(String resend_url) {
        this.RESEND_URL = resend_url;
    }

    @JSONField(name = "CLEAR_URL")
    public String getCLEAR_URL() {
        return CLEAR_URL;
    }
    @JSONField(name = "CLEAR_URL")
    public void setCLEAR_URL(String CLEAR_URL) {
        this.CLEAR_URL = CLEAR_URL;
    }

    public int getResend_status() {
        return resend_status;
    }

    public void setResend_status(int resend_status) {
        this.resend_status = resend_status;
    }
}
