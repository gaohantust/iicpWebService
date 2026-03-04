package com.tjpd.support.util;

import com.alibaba.fastjson.JSONObject;
import com.tjpd.platform.util.StringUtils;
import com.tjpd.platform.util.SysConfig;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;
import org.apache.log4j.Logger;

import java.io.*;
import java.net.*;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @Description:FtpUtil
 * @author: yinzl
 * @date: 2020年5月9日
 */
public class DowloadFileUtil {
    private static Logger logger = Logger.getLogger(DowloadFileUtil.class);
    static String ftpHost = "";
    static String ftpUserName = "";
    static String ftpPassword = "";
    static int ftpPort = 21;
    static int anonymousLogin = 0; //默认不是匿名登录

    /**
     * ftp下载前，读取配置文件
     */
    private static void readProperty() {
        Properties properties = new Properties();
        /*InputStream inputStream = Object.class.getResourceAsStream("/sysConfig.properties");
        try {
            properties.load(inputStream);
        } catch (IOException e) {
            e.printStackTrace();
        }*/
        ftpHost = SysConfig.getString("ftpHost").toString();
        ftpUserName = SysConfig.getString("ftpUserName").toString();
        ftpPassword = SysConfig.getString("ftpPassword").toString();
        ftpPort = Integer.parseInt(SysConfig.getString("ftpPort").toString());
        anonymousLogin = Integer.parseInt(SysConfig.getString("anonymousLogin").toString());
    }

    /**
     * 获取FTPClient对象
     *
     * @param ftpHost     FTP主机服务器
     * @param ftpPassword FTP 登录密码
     * @param ftpUserName FTP登录用户名
     * @param ftpPort     FTP端口 默认为21
     * @return
     */
    public static FTPClient getFTPClient(String ftpHost, String ftpUserName,
                                         String ftpPassword, int ftpPort) {
        FTPClient ftpClient = new FTPClient();
        try {
            ftpClient = new FTPClient();
            ftpClient.connect(ftpHost, ftpPort);// 连接FTP服务器
            if (anonymousLogin == 1) {
                ftpClient.login("Anonymous", null);//登录（匿名用户登录）
            } else {
                ftpClient.login(ftpUserName, ftpPassword);// 登陆FTP服务器
            }
            if (!FTPReply.isPositiveCompletion(ftpClient.getReplyCode())) {
                logger.info("未连接到FTP，用户名或密码错误。");
                ftpClient.disconnect();
            } else {
                logger.info("FTP连接成功。");
            }
        } catch (SocketException e) {
            e.printStackTrace();
            logger.info("FTP的IP地址可能错误，请正确配置。");
        } catch (IOException e) {
            e.printStackTrace();
            logger.info("FTP的端口错误,请正确配置。");
        }
        return ftpClient;
    }

    /*
     * 从FTP服务器下载文件
     * @param ftpHost FTP IP地址
     * @param ftpUserName FTP 用户名
     * @param ftpPassword FTP用户名密码
     * @param ftpPort FTP端口
     * @param ftpPath FTP服务器中文件所在路径 格式： ftptest/aa
     * @param localPath 下载到本地的位置 格式：H:/download
     * @param fileName 文件名称
     */
    public static File downloadFtpFile(String ftpPath, String localPath,
                                       String fileName) {

        FTPClient ftpClient = null;
        File localFile = null;
        try {
            readProperty();
            ftpClient = getFTPClient(ftpHost, ftpUserName, ftpPassword, ftpPort);
            ftpClient.setControlEncoding("UTF-8"); // 中文支持
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
            ftpClient.enterLocalPassiveMode();
            ftpClient.changeWorkingDirectory(ftpPath);

            localFile = new File(localPath + File.separatorChar + fileName);
            // 校验文件夹目录是否存在，不存在就创建一个目录
            if (!localFile.getParentFile().exists()) {
                localFile.getParentFile().mkdirs();
            }
            OutputStream os = new FileOutputStream(localFile);
            //这里fileName 必须转换为 ISO-8859-1 编码，否则如果文件名为中文，下载的文件大小会为0字节
            ftpClient.retrieveFile(new String(fileName.getBytes("GB2312"), "ISO-8859-1"), os);
            os.close();
            ftpClient.logout();

        } catch (FileNotFoundException e) {
            logger.error("没有找到" + ftpPath + "文件");
            e.printStackTrace();
        } catch (SocketException e) {
            logger.error("连接FTP失败.");
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
            logger.error("文件读取错误。");
            e.printStackTrace();
        } finally {
            return localFile;
        }

    }

    /**
     * HTTP下载文件：根据指定URL将文件下载到指定目标位置
     *
     * @param downloadDir 文件将要保存的目录
     * @param urlPath     请求的路径
     * @return
     */
    public static File downloadFile(String urlPath, String downloadDir) {
        File file = null;
        try {
            String fileFullName = urlPath.substring(urlPath.lastIndexOf("/") + 1);
            //http://192.168.1.166/shared_images/test1.DXF
            //测试前准备：访问\\192.168.1.166\shared_images，然后保存用户名和密码。
//			if(isGB2312(fileFullName)) {
            urlPath = urlPath.replace(fileFullName, "");
            fileFullName = fileFullName.replace(" ", "aaaaaaaaaaaaaa");
            String name = URLEncoder.encode(fileFullName, "UTF-8");
            name = name.replace("aaaaaaaaaaaaaa", "");
            urlPath = urlPath + name;
//			}
//			urlPath = urlPath.replace("###", "");

            URL url = new URL(urlPath);
            URLConnection urlConnection = url.openConnection();
            HttpURLConnection httpURLConnection = (HttpURLConnection) urlConnection;
            //设置超时
            httpURLConnection.setConnectTimeout(1000 * 5);
            //设置请求方式，默认是GET
            httpURLConnection.setRequestMethod("GET");
            // 设置字符编码
            httpURLConnection.setRequestProperty("Charset", "UTF-8");
            // 打开到此 URL引用的资源的通信链接（如果尚未建立这样的连接）。
            httpURLConnection.connect();

            // 建立链接从请求中获取数据
            BufferedInputStream bin = new BufferedInputStream(httpURLConnection.getInputStream());
            // 指定文件名称(可以自定义)
            //String fileFullName = "aaa.zip";
            // 指定存放位置(可以自定义)
            String path = downloadDir + fileFullName;
            file = new File(path);
            // 校验文件夹目录是否存在，不存在就创建一个目录
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }

            OutputStream out = new FileOutputStream(file);
            int size = 0;
            long len = 0;
            byte[] buf = new byte[2048];
            while ((size = bin.read(buf)) != -1) {
                len += size;
                out.write(buf, 0, size);
            }
            // 关闭资源
            bin.close();
            out.close();
            System.out.println("文件下载成功,文件大小：" + len / 1024 + "kb");
        } catch (MalformedURLException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
            System.out.println("文件下载失败！");
        } finally {
            return file;
        }

    }


    public static Boolean isGB2312(String str) {
        Pattern p = Pattern.compile("[\u4e00-\u9fa5]");
        Matcher m = p.matcher(str);
        if (m.find()) {
            return true;
        }
        return false;
    }

    public static JSONObject isHttpFileExist(String filePath){
        JSONObject returnJson = new JSONObject();
        String msg = "filePath [ " + filePath + " ] File is exist";
        String isExist = "0";
        try{
            URL url = new URL(filePath);
            HttpURLConnection urlcon = (HttpURLConnection) url.openConnection();
            String message = urlcon.getHeaderField(0);
            if (StringUtils.isNotEmpty(message) && message.startsWith("HTTP/1.1 404")) {
                isExist = "1";
                msg = "filePath [ " + filePath + " ] File is not exist";
            }
        }catch (Exception e){
            isExist = "2";
            msg = "filePath [ " + filePath + " ] is error";
        }finally {
            returnJson.put("status",isExist);
            returnJson.put("msg",msg);
            return returnJson;
        }

    }

    public static JSONObject isFTPFileExist(String filePath, String user, String passward){
        JSONObject returnJson = new JSONObject();
        String msg = "filePath [ " + filePath + " ] File is exist";
        String isExist = "0";

        String ip;
        int port = -1;
        String filePathTemp = filePath.replace("ftp://", "");
        String ipAndPortStr = filePathTemp.substring(0, filePathTemp.indexOf("/"));

        if(ipAndPortStr.indexOf(":") > 0){
            String[] ipAndPortStrArray = ipAndPortStr.split(":");
            ip = ipAndPortStrArray[0];
            port = Integer.parseInt(ipAndPortStrArray[1]);
        }else{
            ip = ipAndPortStr;
        }
        FTPClient ftp = new FTPClient();

        // 连接ftp服务器
        try {
            if (port < 0) {
                ftp.connect(ip, 21);
            } else {
                ftp.connect(ip, port);
            }
        } catch (Exception e) {
            isExist = "4";
            msg = "filePath [ " + filePath + " ] ftp error";
            if(ftp != null){
                try {
                    ftp.disconnect();
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
            returnJson.put("status",isExist);
            returnJson.put("msg",msg);
            return returnJson;
        }

        // 登陆
        try {
            ftp.login(user, passward);
            // 检验登陆操作的返回码是否正确
            if(!FTPReply.isPositiveCompletion(ftp.getReplyCode())){
                ftp.disconnect();
                isExist = "3";
                msg = "filePath [ " + filePath + " ] ftp login username is [ " + user + " ] password is [ " + passward + " ] error";
                returnJson.put("status",isExist);
                returnJson.put("msg",msg);
                return returnJson;
            }
            // 设置文件类型为二进制，与ASCII有区别
            ftp.setFileType(FTP.BINARY_FILE_TYPE);
            // 设置编码格式
            ftp.setControlEncoding("UTF-8");
            // 提取绝对地址的目录以及文件名
        } catch (Exception e) {
            isExist = "5";
            msg = "filePath [ " + filePath + " ] ftp login error";
            if(ftp != null){
                try {
                    ftp.disconnect();
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
            returnJson.put("status",isExist);
            returnJson.put("msg",msg);
            return returnJson;
        }


        if(port < 0){
            filePath = filePath.replace("ftp://"+ip+"/", "");
        }else{
            filePath = filePath.replace("ftp://"+ip+":"+port+"/", "");
        }
        String dir = filePath.substring(0, filePath.lastIndexOf("/"));
        String file = filePath.substring(filePath.lastIndexOf("/")+1);
        // 进入文件所在目录，注意编码格式，以能够正确识别中文目录
        try {
            ftp.changeWorkingDirectory(new String(dir.getBytes("GB2312"),"ISO-8859-1"));
        } catch (IOException e) {
            isExist = "6";
//            msg = "filePath [ " + filePath + " ] changeWorkingDirectory error WorkingDirectory is [ " + dir + " ]";
            msg = dir;
            if(ftp != null){
                try {
                    ftp.disconnect();
                } catch (IOException ex) {
                    e.printStackTrace();
                }
            }
            returnJson.put("status",isExist);
            returnJson.put("msg",msg);
            return returnJson;
        }
        // 检验文件是否存在
        try {
            InputStream is = ftp.retrieveFileStream(new String(file.getBytes("GB2312"),"ISO-8859-1"));
            if(is == null || ftp.getReplyCode() == FTPReply.FILE_UNAVAILABLE){
                isExist = "1";
                msg = "filePath [ " + filePath + " ] File is not exist";
                returnJson.put("status",isExist);
                returnJson.put("msg",msg);
                return returnJson;
            }
            if(is != null){
                is.close();
                ftp.completePendingCommand();
            }
        } catch (IOException e) {
            isExist = "7";
            msg = "filePath [ " + filePath + " ] retrieveFileStream error file name is [ " + file + " ]";
            returnJson.put("status",isExist);
            returnJson.put("msg",msg);
            return returnJson;
        }
        returnJson.put("status",isExist);
        returnJson.put("msg",msg);
        return returnJson;

    }

    public static void main(String[] args) {
        //readProperty();
//        File file = downloadFtpFile("Test", "E:\\Download\\", "小&中&大-排版图1.dxf");
		
		
		/*String dxf_url = "ftp://10.28.0.12/upload/file/B4-8D-Y6/B4-8D-Y6.DXF";
		String networkType = dxf_url.substring(0, dxf_url.indexOf(":"));
		String ftpPath = dxf_url.substring(dxf_url.indexOf("/",dxf_url.indexOf("/")+2)+1);
		ftpPath = ftpPath.substring(0,ftpPath.lastIndexOf("/")+1);
		String ftpPath1 = ftpPath;*/
    }

}
