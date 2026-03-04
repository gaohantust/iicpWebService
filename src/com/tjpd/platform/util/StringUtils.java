package com.tjpd.platform.util;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashMap;
import java.util.Map;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.tjpd.platform.core.IicpResponseBody;
import com.tjpd.setting.station.domain.Station;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import sun.misc.BASE64Encoder;

/**
 * @author LZ.T
 * @version V2.0
 * @ClassName: StringUtils
 * @Description: TODO 调用Getter方法. 支持多级，如：对象名.对象名.方法
 * @date 2016-11-27 上午12:23:20
 */
public class StringUtils {

    public static boolean isEmpty(String str) {
        if (str == null)
            return true;
        if (str.trim().equals(""))
            return true;
        return false;
    }

    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }

    public static boolean isInteger(String s) {
        boolean rtn = validByRegex("^[-+]{0,1}\\d*$", s);
        return rtn;
    }

    public static boolean isEmail(String s) {
        boolean rtn = validByRegex(
                "(\\w+([-+.]\\w+)*@\\w+([-.]\\w+)*\\.\\w+([-.]\\w+)*)*", s);
        return rtn;
    }

    public static boolean isMobile(String s) {
        boolean rtn = validByRegex(
                "^(((13[0-9]{1})|(15[0-9]{1})|(17[0-9]{1})|(18[0-9]{1}))+\\d{8})$",
                s);
        return rtn;
    }

    public static boolean isPhone(String s) {
        boolean rtn = validByRegex(
                "(0[0-9]{2,3}\\-)?([2-9][0-9]{6,7})+(\\-[0-9]{1,4})?", s);
        return rtn;
    }

    public static boolean isZip(String s) {
        boolean rtn = validByRegex("^[0-9]{6}$", s);
        return rtn;
    }

    public static boolean isQq(String s) {
        boolean rtn = validByRegex("^[1-9]\\d{4,9}$", s);
        return rtn;
    }

    public static boolean isIp(String s) {
        boolean rtn = validByRegex(
                "^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$",
                s);
        return rtn;
    }

    public static boolean isChinese(String s) {
        boolean rtn = validByRegex("^[一-龥]+$", s);
        return rtn;
    }

    public static boolean isChrNum(String s) {
        boolean rtn = validByRegex("^([a-zA-Z0-9]+)$", s);
        return rtn;
    }

    public static boolean isUrl(String url) {
        return validByRegex(
                "(http://|https://)?([\\w-]+\\.)+[\\w-]+(/[\\w- ./?%&=]*)?",
                url);
    }

    /*
     * public static Boolean isJson(String json) { if (isEmpty(json)) return
     * Boolean.valueOf(false); try { JSONObject.fromObject(json); return
     * Boolean.valueOf(true); } catch (JSONException e) { try {
     * JSONArray.fromObject(json); return Boolean.valueOf(true); } catch
     * (JSONException ex) { } } return Boolean.valueOf(false); }
     */

    public static boolean validByRegex(String regex, String input) {
        Pattern p = Pattern.compile(regex, 2);
        Matcher regexMatcher = p.matcher(input);
        return regexMatcher.find();
    }

    public static synchronized String encryptMd5(String inputStr) {
        try {
            // 确定计算方法
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            BASE64Encoder base64en = new BASE64Encoder();
            // 加密后的字符串
            String newstr = base64en.encode(md5.digest(inputStr.getBytes("utf-8")));
            return newstr;
        } catch (Exception e) {
        }
        return null;
    }

    public static void main(String[] args) {
        double num = 3.141592653589793238;
        int places = 0; // 保留两位小数
        String result = roundAndConvertToString(num, places);
        System.out.println(result); //
    }

    public static String hangeToBig(double value) {
        char[] hunit = {'拾', '佰', '仟'};
        char[] vunit = {'万', '亿'};
        char[] digit = {38646, '壹', 36144, '叁', 32902, '伍', 38470, '柒', '捌',
                '玖'};
        String zheng = "整";
        String jiao = "角";
        String fen = "分";
        char yuan = '圆';
        long midVal = (long) (value * 100.0D);
        String valStr = String.valueOf(midVal);

        String head = valStr.substring(0, valStr.length() - 2);
        int len = head.length();
        if (len > 12) {
            return "值过大";
        }
        String rail = valStr.substring(valStr.length() - 2);

        String prefix = "";
        String suffix = "";

        if (rail.equals("00"))
            suffix = zheng;
        else {
            suffix = digit[(rail.charAt(0) - '0')] + jiao
                    + digit[(rail.charAt(1) - '0')] + fen;
        }

        char[] chDig = head.toCharArray();
        char zero = '0';
        byte zeroSerNum = 0;
        for (int i = 0; i < chDig.length; i++) {
            int idx = (chDig.length - i - 1) % 4;
            int vidx = (chDig.length - i - 1) / 4;
            if (chDig[i] == '0') {
                zeroSerNum = (byte) (zeroSerNum + 1);
                if (zero == '0') {
                    zero = digit[0];
                } else if ((idx == 0) && (vidx > 0) && (zeroSerNum < 4)) {
                    prefix = prefix + vunit[(vidx - 1)];
                    zero = '0';
                }
            } else {
                zeroSerNum = 0;
                if (zero != '0') {
                    prefix = prefix + zero;
                    zero = '0';
                }
                prefix = prefix + digit[(chDig[i] - '0')];
                if (idx > 0)
                    prefix = prefix + hunit[(idx - 1)];
                if ((idx == 0) && (vidx > 0)) {
                    prefix = prefix + vunit[(vidx - 1)];
                }
            }
        }
        if (prefix.length() > 0)
            prefix = prefix + yuan;
        return prefix + suffix;
    }

    public static String jsonUnescape(String str) {
        return str.replace("&quot;", "\"").replace("&nuot;", "\n");
    }

    public static String htmlEntityToString(String dataStr) {
        dataStr = dataStr.replace("&apos;", "'").replace("&quot;", "\"")
                .replace("&gt;", ">").replace("&lt;", "<")
                .replace("&amp;", "&");

        int start = 0;
        int end = 0;
        StringBuffer buffer = new StringBuffer();

        while (start > -1) {
            int system = 10;
            if (start == 0) {
                int t = dataStr.indexOf("&#");
                if (start != t) {
                    start = t;
                }
                if (start > 0) {
                    buffer.append(dataStr.substring(0, start));
                }
            }
            end = dataStr.indexOf(";", start + 2);
            String charStr = "";
            if (end != -1) {
                charStr = dataStr.substring(start + 2, end);

                char s = charStr.charAt(0);
                if ((s == 'x') || (s == 'X')) {
                    system = 16;
                    charStr = charStr.substring(1);
                }
            }
            try {
                if (isNotEmpty(charStr)) {
                    char letter = (char) Integer.parseInt(charStr, system);
                    buffer.append(new Character(letter).toString());
                }

            } catch (NumberFormatException localNumberFormatException) {
            }

            start = dataStr.indexOf("&#", end);
            if (start - end > 1) {
                buffer.append(dataStr.substring(end + 1, start));
            }

            if (start == -1) {
                int length = dataStr.length();
                if (end + 1 != length) {
                    buffer.append(dataStr.substring(end + 1, length));
                }
            }
        }
        return buffer.toString();
    }

    public static String stringToHtmlEntity(String str) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);

            switch (c) {
                case '\n':
                    sb.append(c);
                    break;
                case '<':
                    sb.append("&lt;");
                    break;
                case '>':
                    sb.append("&gt;");
                    break;
                case '&':
                    sb.append("&amp;");
                    break;
                case '\'':
                    sb.append("&apos;");
                    break;
                case '"':
                    sb.append("&quot;");
                    break;
                default:
                    if ((c < ' ') || (c > '~')) {
                        sb.append("&#x");
                        sb.append(Integer.toString(c, 16));
                        sb.append(';');
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    public static String encodingString(String str, String from, String to) {
        String result = str;
        try {
            result = new String(str.getBytes(from), to);
        } catch (Exception e) {
            result = str;
        }
        return result;
    }

    public static String comdify(String value) {
        DecimalFormat df = null;
        if (value.indexOf(".") > 0) {
            int i = value.length() - value.indexOf(".") - 1;
            switch (i) {
                case 0:
                    df = new DecimalFormat("###,##0");
                    break;
                case 1:
                    df = new DecimalFormat("###,##0.0");
                    break;
                case 2:
                    df = new DecimalFormat("###,##0.00");
                    break;
                case 3:
                    df = new DecimalFormat("###,##0.000");
                    break;
                case 4:
                    df = new DecimalFormat("###,##0.0000");
                    break;
                default:
                    df = new DecimalFormat("###,##0.00000");
                    break;
            }
        } else {
            df = new DecimalFormat("###,##0");
        }
        double number = 0.0D;
        try {
            number = Double.parseDouble(value);
        } catch (Exception e) {
            number = 0.0D;
        }
        return df.format(number);
    }

    public static String convertScriptLine(String arg, Boolean flag) {
        if (isEmpty(arg))
            return arg;
        String origStr = "\n";
        String targStr = "/n";
        if (!flag.booleanValue()) {
            origStr = "/n";
            targStr = "\n";
        }
        String[] args = arg.split(origStr);
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < args.length; i++) {
            sb.append(args[i]);
            if (args.length != i + 1)
                sb.append(targStr);
        }
        return sb.toString();
    }

    public static String parseText(String arg) {
        if (isEmpty(arg))
            return arg;
        String[] args = arg.split("\n");
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < args.length; i++) {
            sb.append(args[i]);
            if (args.length != i + 1)
                sb.append("</br>");
        }
        return sb.toString();
    }

    @SuppressWarnings("unused")
    private static boolean isViable(int i) {
        if ((i == 0) || (i == 13) || ((i >= 9) && (i <= 10))
                || ((i >= 11) && (i <= 12)) || ((i >= 28) && (i <= 126))
                || ((i >= 19968) && (i <= 40869))) {
            return true;
        }
        return false;
    }

    public static String replaceAll(String toReplace, String replace,
                                    String replaceBy) {
        replaceBy = replaceBy.replaceAll("\\$", "\\\\\\$");
        return toReplace.replaceAll(replace, replaceBy);
    }

    public static String stringFormat2Json(String json) {
        StringBuilder sb = new StringBuilder();
        int size = json.length();
        for (int i = 0; i < size; i++) {
            char c = json.charAt(i);
            switch (c) {
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\013':
                default:
                    sb.append(c);
            }
        }

        return sb.toString();
    }

    /*
     * public static String removeHTMLTag(String htmlStr) { if
     * (isEmpty(htmlStr)) return ""; htmlStr = Jsoup.clean(htmlStr,
     * Whitelist.none()); htmlStr = htmlEntityToString(htmlStr); return
     * htmlStr.trim(); }
     */

    public static boolean contain(String str, String searchStr) {
        return contain(str, searchStr, ",", true);
    }

    public static boolean contain(String str, String searchStr,
                                  String argumentSeparator, boolean isIgnoreCase) {
        if (isEmpty(str))
            return false;
        if (isEmpty(argumentSeparator))
            argumentSeparator = ",";
        String[] aryStr = str.split(argumentSeparator);
        return contain(aryStr, searchStr, isIgnoreCase);
    }

    public static boolean contain(String[] aryStr, String searchStr,
                                  boolean isIgnoreCase) {
        if (aryStr == null || aryStr.length == 0)
            return false;
        String[] arrayOfString = aryStr;
        int j = aryStr.length;
        for (int i = 0; i < j; i++) {
            String str = arrayOfString[i];
            if (isIgnoreCase) {
                if (str.equalsIgnoreCase(searchStr))
                    return true;
            } else if (str.equals(searchStr)) {
                return true;
            }
        }

        return false;
    }

    public static int getCount(String str, int type) {
        int len = str.length();
        int chineseCount = 0;
        int letterCount = 0;
        int blankCount = 0;
        int numCount = 0;
        int otherCount = 0;
        for (int i = 0; i < len; i++) {
            char tem = str.charAt(i);
            Character.UnicodeBlock ub = Character.UnicodeBlock.of(tem);
            if (((tem > 'A') && (tem < 'Z')) || ((tem > 'a') && (tem < 'z')))
                letterCount++;
            else if (tem == ' ')
                blankCount++;
            else if ((tem > '0') && (tem < '9'))
                numCount++;
            else if ((ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS)
                    || (ub == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS)
                    || (ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A)
                    || (ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B)
                    || (ub == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION)
                    || (ub == Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS)
                    || (ub == Character.UnicodeBlock.GENERAL_PUNCTUATION))
                chineseCount++;
            else {
                otherCount++;
            }
        }
        switch (type) {
            case -1:
                return chineseCount;
            case 0:
                return letterCount;
            case 1:
                return blankCount;
            case 2:
                return numCount;
            case 3:
                return otherCount;
        }
        return otherCount;
    }

    public static int getTotalSize(String str) {
        int chineseCount = getCount(str, -1);
        int letterCount = getCount(str, 0);
        int blankCount = getCount(str, 1);
        int numCount = getCount(str, 2);
        int otherCount = getCount(str, 3);
        return chineseCount + (letterCount + numCount) / 3 + blankCount / 4
                + otherCount * 3 / 4;
    }

    public static String full0(int length, String num) {
        for (int i = num.length(); i < length; i++)
            num = "0" + num;
        return num;
    }

    /**
     * 小驼峰命名转下划线
     */
    public static String toUnderScoreCase(String str) {
        if (str == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        // 前置字符是否大写
        boolean preCharIsUpperCase = true;
        // 当前字符是否大写
        boolean curreCharIsUpperCase = true;
        // 下一字符是否大写
        boolean nexteCharIsUpperCase = true;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (i > 0) {
                preCharIsUpperCase = Character.isUpperCase(str.charAt(i - 1));
            } else {
                preCharIsUpperCase = false;
            }
            curreCharIsUpperCase = Character.isUpperCase(c);
            if (i < (str.length() - 1)) {
                nexteCharIsUpperCase = Character.isUpperCase(str.charAt(i + 1));
            }
            if (preCharIsUpperCase && curreCharIsUpperCase && !nexteCharIsUpperCase) {
                sb.append("_");
            } else if ((i != 0 && !preCharIsUpperCase) && curreCharIsUpperCase) {
                sb.append("_");
            }
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    public static String getStringValue(Object object) {
        if (object == null || object.toString().trim().toLowerCase().equals("null"))
            return null;
        if (object.toString().trim().equals(""))
            return "";
        return object.toString();
    }

    public static Double getDoubleValue(Object object) {
        if (object == null || object.toString().trim().equals("") || object.toString().trim().toLowerCase().equals("null"))
            return 0.0;
        return Double.valueOf(object.toString());
    }

    public static Double getDoubleValue2(Object object) {
        if (object == null || object.toString().trim().equals("") || object.toString().trim().toLowerCase().equals("null"))
            return null;
        return Double.valueOf(object.toString());
    }

    public static Integer getIntegerValue(Object object) {
        if (object == null || object.toString().trim().equals("") || object.toString().trim().toLowerCase().equals("null"))
            return 0;
        return Integer.valueOf(object.toString());
    }

    public static boolean isIntegerValue(Object object) {
        if (object == null || object.toString().trim().equals("") || object.toString().trim().toLowerCase().equals("null"))
            return false;
        try {
            Integer.valueOf(object.toString());
        }catch (Exception e){
            return false;
        }
        return true;
    }

    public static Boolean getBooleanValue(Object object) {
        if (object == null || object.toString().trim().equals("") || object.toString().trim().toLowerCase().equals("null"))
            return false;
        return Boolean.valueOf(object.toString());
    }
    public static String getLogMessage(int planCategoryFlag) {
        Map<Integer,String> map = new HashMap<Integer, String>();
        map.put(1,"向同工件型号托盘规划已有位置（同型号、未满垛）");
        map.put(2,"向同工件型号托盘规划新位置（同型号、已满垛）");
        map.put(3,"向同工件流向托盘规划新位置（无同型号工件）");
        map.put(4,"向工件型号不存在的非空托盘规划新位置（无同型号工件，不限工件流向）");
        map.put(5,"向空托盘规划新位置");
        map.put(6,"向混码托盘规划新位置");
        return map.get(planCategoryFlag);
    }

    public static JSONObject getPermissionsError() {
        JSONObject permissions_error = new JSONObject();
        permissions_error.put("iicpDrawing", false);
        permissions_error.put("iicpSorting", false);
        permissions_error.put("iicpCoding", false);
        permissions_error.put("iicpMatching", false);
        permissions_error.put("iicpCcs", false);
        permissions_error.put("sorting", false);
        permissions_error.put("coding", false);
        permissions_error.put("matching", false);
        permissions_error.put("ccs", false);
        permissions_error.put("sortingWorkstation", false);
        return permissions_error;
    }

    /*
     *获取"yyyy-MM-dd HH:mm:ss"格式的时间
     * */
    public static String getDateTimeString() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return sdf.format(new Date());
    }


    public static String getNotNullValue(Object str) {
        if (str == null || "null".equals(str.toString())) {
            return "";
        }
        return str.toString();
    }


/*    public static String getExceptionInfo(Exception e,int maxLines) {
      *//*  StringBuffer returnExceptionStr = new StringBuffer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        e.printStackTrace(new PrintStream(baos));
        String[] exception = baos.toString().split("\r\n");
        int exceptionLength = exception.length;
        maxLines = exceptionLength>maxLines?maxLines:exceptionLength;
        for (int i = 0; i < maxLines; i++) {
            returnExceptionStr.append(exception[i]);
        }
        return returnExceptionStr.toString();*//*

        StackTraceElement stackTraceElement= e.getStackTrace()[0];
        String msg = e.toString()+" at "+stackTraceElement.getClassName()+"."+stackTraceElement.getMethodName()+":"+stackTraceElement.getLineNumber();
        return msg;
    }*/


   /* public static String getExceptionInfo2(Exception e,int maxLines) {
        StringBuffer returnExceptionStr = new StringBuffer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        e.printStackTrace(new PrintStream(baos));
        String[] exception = baos.toString().split("\r\n");
        int exceptionLength = exception.length;
        maxLines = exceptionLength>maxLines?maxLines:exceptionLength;
        for (int i = 0; i < maxLines; i++) {
            returnExceptionStr.append(exception[i]);
        }
        return returnExceptionStr.toString();
    }*/

    /**
     * 打印保存信息,默认打印四行
     * @param e
     * @return
     */
    public static String getExceptionInfo(Exception e) {
        StringBuffer returnExceptionStr = new StringBuffer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        e.printStackTrace(new PrintStream(baos));
        String[] exception = baos.toString().split("\r\n");
        int exceptionLength = exception.length;
        int num = 0;
        for (int i = 0; i < exceptionLength && num< 4; i++) {
            if(i == 0 || exception[i].trim().indexOf("com.tjpd")!=-1){
                returnExceptionStr.append(exception[i]);
                num++;
            }
        }
        return "分拣系统内部错误:" + returnExceptionStr.toString();
    }

    /**
     * 获取请求ID
     *
     * @param station     工位实体（可能是二级也可能是三级，机器人码盘有一拖二的情况）
     * @param task_no     任务编号或虚拟托盘编号（机器人码盘时为空）
     * @param sort_number 工件序号（机器人码盘时为空）
     * @param task_number 请求工件唯一号
     * @return
     */
    public static String getRequestId(Station station, String task_no, Integer sort_number, String task_number) {
        String requestId = "";
        if (station == null) {
            return requestId;
        }
        if (station.getStationTypeL1() == Global.stationType_1401 || station.getStationTypeL1() == Global.stationType_1502) {
            if (task_number == null || task_number.equals("")) {
                SimpleDateFormat sdfsss = new SimpleDateFormat("yyyyMMddHHmmssSSS");
                long time = System.currentTimeMillis();
                requestId = sdfsss.format(new Date(time)) + "_" + station.getStationNo();
            } else {
                requestId = task_number + "_" + station.getStationNo();
            }
        } else {
            requestId = task_no + "_" + sort_number;
        }
        return requestId;
    }

    /**
     * 判断字符串是否是数字
     * @param str
     * @return
     */
    public static boolean isNumeric(String str){
        for (int i = 0; i < str.length(); i++){
            System.out.println(str.charAt(i));
            if (!Character.isDigit(str.charAt(i))){
                return false;
            }
        }
        return true;
    }
    /**
     * 在固定长度的数组加上其他内容
     * @param length
     * @param init
     * @return
     */
    public static List<Integer> getArrayList(int length, Integer init[]){
        List<Integer> list=new ArrayList<Integer>();
        for(int j = 0;j<init.length;j++){
            list.add(init[j]);
        }
        for(int i=0;i<length-init.length;i++){
            list.add(0);
        }
        return list;
    }

    /**
     * List<Integer>转Integer[]
     * @param list
     * @return
     */
    public static Integer[] toIntArray(List<Integer> list){
        Integer[] ret = new Integer[list.size()];
        for(int i = 0;i < ret.length;i++)
            ret[i] = list.get(i);
        return ret;
    }
    public static String roundAndConvertToString(double number, int decimalPlaces) {
        if (decimalPlaces <= 0){
            DecimalFormat df = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.getDefault()));
            df.setRoundingMode(RoundingMode.HALF_UP);
            return df.format(Math.round(number));
        }else {
            StringBuilder formatBuilder = new StringBuilder("#.");
            for (int i = 0; i < decimalPlaces; i++) {
                formatBuilder.append('#');
            }

            DecimalFormat df = new DecimalFormat(formatBuilder.toString(), DecimalFormatSymbols.getInstance(Locale.getDefault()));
            df.setRoundingMode(RoundingMode.HALF_UP);
            return df.format(number);
        }
    }

    public static String parseToSqlUse(String ids) {
        String str = "";
        if(isEmpty(ids))
            return str;
        else {
            String idArray[] = ids.split(",");
            for(String id:idArray){
                str += "'" + id + "',";
            }
            return str.substring(0,str.length()-1);
        }
    }

    public static String parseToSqlUse(List<String> idList) {
        String str = "";
        if(idList == null || idList.size() == 0)
            return str;
        else {
            for(String id:idList){
                str += "'" + id + "',";
            }
            return str.substring(0,str.length()-1);
        }
    }

    /**
     * 返回指定格式的日期字符串
     * @param pattern 日期格式
     * @param day 0今天 -1昨天 ……
     * @return
     */
    public static String getDateStr(String pattern,int day) {
        if(StringUtils.isEmpty(pattern)){
            pattern = "yyyy-MM-dd HH:mm:ss SSS";
        }
        Calendar calendar = Calendar.getInstance();
        if(day != 0)
            calendar.add(Calendar.DAY_OF_YEAR, -1);
        SimpleDateFormat dateFormat = new SimpleDateFormat(pattern);
        return dateFormat.format(calendar.getTime());
    }

    public static IicpResponseBody getIicpResponseBody(String request_code,String stationNo1){
        IicpResponseBody srb = new IicpResponseBody();
        srb.setRequest_code(request_code);
        srb.setResponse_time(getDateStr("yyyy-MM-dd HH:mm:ss",0));
        srb.setStationNo1(stationNo1);
        srb.setResponse_result(1);
        srb.setResponse_data("服务器请求错误");
        return srb;
    }

    public static String getModelStr(String str,boolean isStr){
        //将中文和英文的单引号、双引号都去掉，将中文逗号替换成英文逗号
        str = str.replace("'","");
        str = str.replace("‘","");
        str = str.replace("“","");
        str = str.replace("\"","");
        str = str.replace("，",",");

        String[] strArray = str.split(",");
        StringBuffer sb = new StringBuffer();
        if(strArray.length > 0){
            for(int i=0;i<strArray.length;i++){
                String value = strArray[i].trim();
                if(isNotEmpty(value)){
                    if(!isStr){
                        //如果不是字符串，转换成int，如果转换失败，不考虑该项拼接
                        try {
                            int valueInt = getIntegerValue(value);
                            value = valueInt+"";
                        }catch (Exception e){
                            value = "";
                        }
                    }
                    //如果所有的无用符号都去掉，并且如果是int类型，int转换成功后拼接字符串
                    if(isNotEmpty(value)){
                        if(isStr) sb.append("'");//字符串类型的才需要拼接单引号
                        sb.append(value);
                        if(isStr) sb.append("'");//字符串类型的才需要拼接单引号
                        sb.append(",");
                    }
                }
            }
        }
        String result = sb.toString();
        if(result.endsWith(",")){
            //将字符串最后的逗号去掉
            result = result.substring(0,result.length()-1);
        }
        return result;
    }

    public static String getLogErrorKey(IicpResponseBody iicpResponseBody,String portUrl){
        if("404".equals(iicpResponseBody.getResponse_result())){
            return "HTTP连接不通，connect timed out，请求网址为"+portUrl+"。请按以下步骤排查：（1）中控主机是否已开机（2）中控系统是否可以访问（3）分拣系统与中控系统间网络信号是否稳定";
        }else{
            return (String) iicpResponseBody.getResponse_data();
        }
    }

    public static String replaceBetween(String original, int startIndex, int endIndex, String replacement) {
        if (startIndex < 0 || endIndex > original.length() || startIndex > endIndex) {
            throw new IllegalArgumentException("索引范围不合法");
        }
        return original.substring(0, startIndex) + replacement + original.substring(endIndex);
    }
    /**
     * 将map对象转成实体
     * @param map
     * @param clazz
     * @return
     * @param <T>
     * @throws Exception
     */
    public static <T> T mapToEntity(Map<String, Object> map, Class<T> clazz) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        if (map == null) {
            return null;
        }
        T obj = null;
        try {
            // 使用newInstance来创建对象
            obj = clazz.newInstance();
            // 获取类中的所有字段
            Field[] fields = obj.getClass().getDeclaredFields();
            for (Field field : fields) {
                int mod = field.getModifiers();
                // 判断是拥有某个修饰符
                if (Modifier.isStatic(mod) || Modifier.isFinal(mod)) {
                    continue;
                }
                // 当字段使用private修饰时，需要加上
                field.setAccessible(true);
                // 获取参数类型名字
                String filedTypeName = field.getType().getName();
                // 判断是否为时间类型，使用equalsIgnoreCase比较字符串，不区分大小写
                // 给obj的属性赋值
                if (filedTypeName.equalsIgnoreCase("java.util.date")) {
                    String datetimestamp = (String) map.get(field.getName());
                    if (datetimestamp.equalsIgnoreCase("null")) {
                        field.set(obj, null);
                    } else {
                        field.set(obj, sdf.parse(datetimestamp));
                    }
                } else {
                    field.set(obj, map.get(field.getName()));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return obj;
    }

    /**
     * 判断a到b是否与c到d有交集，如果有交集返回true,否则返回false
     * @param a
     * @param b
     * @param c
     * @param d
     * @return
     */
    public static boolean isRangeWithinRange(double a, double b, double c, double d) {
        double start = Math.max(a, c);
        double end = Math.min(b, d);
        return start <= end; // 如果交集非空，则返回true
    }

    public static JSONObject deepCopy(JSONObject original) {
        if (original == null) return null;
        String jsonString = JSON.toJSONString(
                original,
                SerializerFeature.DisableCircularReferenceDetect // 禁用循环引用检测
        );
        return JSON.parseObject(jsonString);
    }

    /**
     * 查找数组对象元素的索引
     * @param array
     * @param target
     * @return
     */
    public static int findIndex(String[] array, String target) {
        if (array == null || target == null) {
            return -1;
        }
        for (int i = 0; i < array.length; i++) {
            if (target.equals(array[i])) {
                return i;
            }
        }
        return -1;
    }


    /**
     * 返回第一个出现的 open 与 close 之间的子串，找不到时返回 null。
     */
    public static String substringBetween(String str, String open, String close) {
        if (str == null || open == null || close == null) return null;
        int start = str.indexOf(open);
        if (start == -1) return null;
        start += open.length();
        int end = str.indexOf(close, start);
        if (end == -1) return null;
        return str.substring(start, end);
    }

    //实体转map
    public static Map<String, Object> convertToMap(Object obj) {
        Map<String, Object> map = new HashMap<>();

        if (obj == null) {
            return map;
        }

        Class<?> clazz = obj.getClass();
        Field[] fields = clazz.getDeclaredFields();

        for (Field field : fields) {
            try {
                field.setAccessible(true);
                Object value = field.get(obj);
                map.put(field.getName(), value);
            } catch (IllegalAccessException e) {
                e.printStackTrace();
            }
        }

        return map;
    }

    /**
     * 安全转换Object为Long对象
     */
    public static Long toLongObject(Object obj) {
        return toLongObject(obj, null);
    }
    /**
     * 安全转换Object为Long对象，可指定默认值
     */
    public static Long toLongObject(Object obj, Long defaultValue) {
        if (obj == null) {
            return defaultValue;
        }

        if (obj instanceof Long) {
            return (Long) obj;
        } else if (obj instanceof Number) {
            return ((Number) obj).longValue();
        } else if (obj instanceof String) {
            String str = ((String) obj).trim();
            if (str.isEmpty()) {
                return defaultValue;
            }
            try {
                return Long.valueOf(str);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        } else if (obj instanceof Boolean) {
            return (Boolean) obj ? 1L : 0L;
        } else {
            try {
                return Long.valueOf(obj.toString().trim());
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
    }
}