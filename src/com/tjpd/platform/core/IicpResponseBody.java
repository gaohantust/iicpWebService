package com.tjpd.platform.core;

import com.alibaba.fastjson.annotation.JSONField;
import com.tjpd.platform.util.StringUtils;

import java.util.Map;

/**
 * @auther wMeng
 * @ClassName KsiicpResponseBody
 * @Description 通用接口响应
 * @date 2021/5/10 11:23
 * @Version 1.0
 */
public class IicpResponseBody {
    @JSONField(ordinal = 1)
    private String request_code;
    @JSONField(ordinal = 2)
    private String response_time;
    @JSONField(ordinal = 3)
    private String response_result;
    @JSONField(ordinal = 5)
    private String stationNo1;
    @JSONField(ordinal = 4)
    private Object response_data;
    @JSONField(ordinal = 5)
    private Double oddment_grab_x;
    @JSONField(ordinal = 6)
    private Double oddment_grab_y;
    @JSONField(ordinal = 7)
    private Map other;


    public IicpResponseBody(String request_code, String response_time, Integer response_result, String stationNo1, Object response_data) {
        this.request_code = request_code;
        this.response_time = response_time;
        this.response_result = response_result+"";
        this.stationNo1 = stationNo1;
        this.response_data = response_data;
        this.oddment_grab_x = oddment_grab_x;
        this.oddment_grab_x = oddment_grab_x;
    }

    public IicpResponseBody() {
    }

    public String getRequest_code() {
        return request_code;
    }

    public void setRequest_code(String request_code) {
        this.request_code = request_code;
    }

    public String getResponse_time() {
        return response_time;
    }

    public void setResponse_time(String response_time) {
        this.response_time = response_time;
    }

    public String getResponse_result() {
        return StringUtils.getStringValue(response_result);
    }

    public void setResponse_result(Integer response_result) {
        this.response_result = response_result+"";
    }

    public String getStationNo1() {
        return stationNo1;
    }

    public void setStationNo1(String stationNo1) {
        this.stationNo1 = stationNo1;
    }

    public Object getResponse_data() {
        return response_data;
    }

    public Map getOther() {
        return other;
    }

    public void setOther(Map other) {
        this.other = other;
    }

    public void setResponse_data(Object response_data) {
        this.response_data = response_data;
    }

    public Double getOddment_grab_x() {
        return oddment_grab_x;
    }

    public void setOddment_grab_x(Double oddment_grab_x) {
        this.oddment_grab_x = oddment_grab_x;
    }

    public Double getOddment_grab_y() {
        return oddment_grab_y;
    }

    public void setOddment_grab_y(Double oddment_grab_y) {
        this.oddment_grab_y = oddment_grab_y;
    }

    @Override
    public String toString() {
//        return "KsiicpResponseBody{" +
//                "request_code='" + request_code + '\'' +
//                ", response_time='" + response_time + '\'' +
//                ", response_result='" + response_result + '\'' +
//                ", response_data=" + response_data +
//                '}';
        return "{" +
                "request_code='" + request_code + '\'' +
                ", response_time='" + response_time + '\'' +
                ", response_result='" + response_result + '\'' +
                ", response_data=" + response_data +
                '}';
    }
    public String toString2() {
//        return "KsiicpResponseBody{" +
//                "request_code='" + request_code + '\'' +
//                ", response_time='" + response_time + '\'' +
//                ", response_result='" + response_result + '\'' +
//                ", response_data=" + response_data +
//                '}';
        return "{" +
                "\"request_code\":\"" + request_code + '\"' +
                ", \"response_time\":\"" + response_time + '\"' +
                ", \"response_result\":\"" + response_result + '\"' +
                ", \"response_data\":\"" + response_data +"\"}";
    }
}
