package com.tjpd.platform.util;

import java.text.ParseException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class DateUtils {

    /**
     * 获取前几天日期
     *
     * @param day
     * @return
     */
    public static String getDayStrBeforeDate(int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, -day);
        Date date = calendar.getTime();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = sdf.format(date);
        return time;
    }

    public static Date getDayBeforeDate(int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, -day);
        return calendar.getTime();
    }

    /**
     * 获取几月之前的日期
     *
     * @param month
     * @return
     * @author hexj
     * @date 2020年6月3日
     */
    public static String getMonthBeforeDate(int month) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.MONTH, -month);
        Date m = c.getTime();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = format.format(m);
        return time;
    }

    /**
     * 获取几年之前的日期
     *
     * @param year
     * @return
     * @author hexj
     * @date 2020年6月3日
     */
    public static String getYearBeforeDate(int year) {
        Calendar c = Calendar.getInstance();
        c.setTime(new Date());
        c.add(Calendar.YEAR, -year);
        Date y = c.getTime();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = format.format(y);
        return time;
    }

    /**
     * 获取当前时间
     *
     * @return
     * @author hexj
     * @date 2021年1月15日
     */
    public static String getCurrentYYYYMMDDHHMMSS() {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        Date currTime = new Date();
        String thisTime = new String(formatter.format(currTime));
        return thisTime;
    }
    public static String getCurrentYYYYMMDDHHMMSS(Date date) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));

        String thisTime = new String(formatter.format(date));
        return thisTime;
    }
    /**
     * 获取当前时间（无横线yyyyMMddHHmmss）
     * @author hexj
     * @date 2021年7月27日
     * @return
     */
    public static String getCurrentYYYYMMDDHHMMSSNew(Date date){
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));
//        Date currTime = new Date();
        String thisTime = new String(formatter.format(date));
        return thisTime;
    }
    public static String getCurrentYYYYMMDDHHMMSSNew(){
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        Date currTime = new Date();
        String thisTime = new String(formatter.format(currTime));
        return thisTime;
    }

    /**
     * 获取当前时间（无横线yyyyMMddHHmmssSSS）
     * @author hexj
     * @date 2021年9月11日
     * @return
     */
    public static String getCurrentYYYYMMDDHHMMSSSSS(){
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        Date currTime = new Date();
        String thisTime = new String(formatter.format(currTime));
        return thisTime;
    }
    public static String getCurrentHHMMSSSSS(){
        SimpleDateFormat formatter = new SimpleDateFormat("HHmmssSSS", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));
        Date currTime = new Date();
        String thisTime = new String(formatter.format(currTime));
        return thisTime;
    }

    public static String getCurrentYYYYMMDDHHMMSSSSS(Date date){
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmssSSS", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("GMT+8"));
//        Date currTime = new Date();
        String thisTime = new String(formatter.format(date));
        return thisTime;
    }

    /**
     * 获取当前日期的年月
     * @return
     */
    public static String getNowDateYearAndMonth(){
        Calendar calendar = Calendar.getInstance();
        // 获取当前月
        int month = calendar.get(Calendar.MONTH) + 1;
        // 获取当前日
        int day = calendar.get(Calendar.DATE);
        String yearMonth = (month<10?"0"+month:month+"")+(day<10?"0"+day:day+"");
        return yearMonth;
    }

    /**
     * 获取当前日期属于第几周的周几
     * @return
     */
    public static String getNowDateWeek(Date date){
        Calendar calendar = Calendar.getInstance();
//        calendar.setTime(new Date());
        calendar.setTime(date);
        //设置星期一为一周开始的第一天
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        //设置在一年中第一个星期所需最少天数
        calendar.setMinimalDaysInFirstWeek(4);
        //获得当前日期属于今年的第几周
        int weekOfYear = calendar.get(Calendar.WEEK_OF_YEAR);
        int day = (calendar.get(Calendar.DAY_OF_WEEK))-1;
        if (weekOfYear==1) {
            day=7;
            weekOfYear=weekOfYear-1;
        } else {
            day = day;
        }
        String week = "";
        if (weekOfYear<10){
            week = "0"+weekOfYear;
        }else{
            week = weekOfYear+"";
        }
        String weekStr =  week+day;
        return weekStr;
    }
    /**
     * 获取当前日期属于第几周的周几
     * @return
     */
    public static String getNowDateWeek(){
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(new Date());
        //设置星期一为一周开始的第一天
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        //设置在一年中第一个星期所需最少天数
        calendar.setMinimalDaysInFirstWeek(4);
        //获得当前日期属于今年的第几周
        int weekOfYear = calendar.get(Calendar.WEEK_OF_YEAR);
        int day = (calendar.get(Calendar.DAY_OF_WEEK))-1;
        if (weekOfYear==1) {
            day=7;
            weekOfYear=weekOfYear-1;
        } else {
            day = day;
        }
        String week = "";
        if (weekOfYear<10){
            week = "0"+weekOfYear;
        }else{
            week = weekOfYear+"";
        }
        String weekStr =  week+day;
        return weekStr;
    }

    /**
     * 获取当前yyyy-MM-dd HH:mm:ss的日期
     * @author zp
     */
    public static String getDate(){
        String dateStr = getDate("yyyy-MM-dd HH:mm:ss");
        return dateStr;
    }

    /**
     * 获取当前yyyy-MM-dd HH:mm:ss的日期
     * @author zp
     */
    public static String getDate3(){
        String dateStr = getDate("yyyy-MM-dd");
        return dateStr;
    }

    /**
     * 获取当前日期
     * @param formatStr 格式 例：yyyy-MM-dd HH:mm:ss
     * @author zp
     */
    public static String getDate(String formatStr){
        SimpleDateFormat sdf = new SimpleDateFormat(formatStr);
        String dateStr = sdf.format(new Date());
        return dateStr;
    }


    /**
     * 格式化字符串类型日期
     * @param dateStr 字符串类型日期
     * @author zp
     */
    public static String formatDate(String dateStr){

        return formatDate(dateStr,"yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 格式化字符串类型日期
     * @param dateStr 字符串类型日期
     * @param formatStr 格式 例：yyyy-MM-dd HH:mm:ss
     * @author zp
     */
    public static String formatDate(String dateStr,String formatStr){

        SimpleDateFormat sdf = new SimpleDateFormat(formatStr);
        Date date;
        try {
            date=sdf.parse(dateStr);
        } catch (ParseException e) {
            e.printStackTrace();
            return getDate(formatStr);
        }

        return sdf.format(date);
    }
    /**
     * 格式化字符串类型日期
     * @param dateStr 字符串类型日期
     * @author zp
     */
    public static Date formatDateStr(String dateStr) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        ParsePosition pos = new ParsePosition(0);
        Date parse = sdf.parse(dateStr,pos);
        return parse;
    }
    /**
     * 获取当前yyyy-MM-dd HH:mm:ss的日期精确到毫秒
     * @author sgs
     */
    public static String getDate2(){
        String dateStr = getDate("yyyy-MM-dd HH:mm:ss:SSS");
        return dateStr;
    }

}
