package com.tjpd.platform.util;

import com.tjpd.iicp.log.LogService;
import com.tjpd.sortingMatching.vision.template.TemplateService;
import org.apache.log4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @Description:FileUtil
 * @author: hexj
 * @date: 2020年2月14日
 */
public class FileUtil {
    private static final Logger logger = Logger.getLogger(FileUtil.class);
    protected final static org.slf4j.Logger log = LoggerFactory.getLogger(TemplateService.class);
    private static final LogService logService = new LogService();

    /**
     * 获取文件创建时间
     *
     * @param filePath
     * @return
     */
    public static String getFileCreateTime(String filePath) {
        String strTime = null;
        try {
            Process p = Runtime.getRuntime().exec("cmd /C dir " + filePath + "/tc");
            InputStream is = p.getInputStream();
            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.endsWith(".json") || line.endsWith(".bmp")) {
                    strTime = line.substring(0, 17);
                    break;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (!"".equals(strTime) && strTime != null) strTime = strTime.replaceAll("/", "-") + ":00";
//        System.out.println("strTime====="+strTime);
        return strTime;
    }

    /**
     * 不考虑多线程优化，单线程文件复制最快的方法是(文件越大该方法越有优势，一般比常用方法快30+%):
     *
     * @param source
     * @param target
     * @author hexj
     * @date 2020年2月27日
     */
    public static void nioTransferCopy(File source, File target) {
        FileChannel in = null;
        FileChannel out = null;
        FileInputStream inStream = null;
        FileOutputStream outStream = null;
        try {
            inStream = new FileInputStream(source);
            outStream = new FileOutputStream(target);
            in = inStream.getChannel();
            out = outStream.getChannel();
            in.transferTo(0, in.size(), out);
        } catch (IOException e) {
            log.error(logService.formatMap("文件" + target.getPath() + "拷贝失败", "XTJK", "", null));
        } finally {
            try {
                inStream.close();
                in.close();
                outStream.close();
                out.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 如果需要监测复制进度，可以用第二快的方法(留意buffer的大小，对速度有很大影响)
     *
     * @param source
     * @param target
     * @author hexj
     * @date 2020年2月27日
     */
    public static void nioBufferCopy(File source, File target) {
        FileChannel in = null;
        FileChannel out = null;
        FileInputStream inStream = null;
        FileOutputStream outStream = null;
        try {
            inStream = new FileInputStream(source);
            outStream = new FileOutputStream(target);
            in = inStream.getChannel();
            out = outStream.getChannel();
            ByteBuffer buffer = ByteBuffer.allocate(4096);
            while (in.read(buffer) != -1) {
                buffer.flip();
                out.write(buffer);
                buffer.clear();
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                inStream.close();
                in.close();
                outStream.close();
                out.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void downloadFromUrl(URL url, String localFilename) throws IOException {
        InputStream is = null;
        FileOutputStream fos = null;
        try {
            // connect
            URLConnection urlConn = url.openConnection();
            // get connection inputstream
            is = urlConn.getInputStream();
            // open outputstream to local file
            fos = new FileOutputStream(localFilename);
            // declare 4KB buffer
            byte[] buffer = new byte[4096];
            int len;
            // while we have availble data, continue downloading and storing to local file
            while ((len = is.read(buffer)) > 0) {
                fos.write(buffer, 0, len);
            }
        } finally {
            try {
                if (is != null) {
                    is.close();
                }
            } finally {
                if (fos != null) {
                    fos.close();
                }
            }
        }
    }

    /**
     * 常用buuffer拷贝
     *
     * @param source
     * @param target
     * @author hexj
     * @date 2020年2月27日
     */
    public static boolean customBufferBufferedStreamCopy(File source, File target) {
        boolean mark = true;
        InputStream fis = null;
        OutputStream fos = null;
        try {
            fis = new BufferedInputStream(new FileInputStream(source));
            File file = target.getParentFile();
            file.mkdirs();
            fos = new BufferedOutputStream(new FileOutputStream(target));
            byte[] buf = new byte[4096];
            int i;
            while ((i = fis.read(buf)) != -1) {
                fos.write(buf, 0, i);
            }
        } catch (Exception e) {
            e.printStackTrace();
            mark = false;
        } finally {
            try {
                if (fis != null) {
                    fis.close();
                }
                if (fos != null) {
                    fos.close();
                }
            } catch (IOException e) {
                mark = false;
                e.printStackTrace();
            }
        }
        return mark;
    }

    /**
     * 通过http路径复制图片到本地共享文件夹
     *
     * @param urlString         图片的http路径
     * @param rightFilePathTemp 目标文件夹
     * @param part_model        生成的文件名称
     */
    public static void download(String urlString, String rightFilePathTemp, String part_model,
                                String imagePattern, String logStationNo, Map<String, Object> keyFieldsMap) {
        try {
            // 构造URL
            URL url = new URL(urlString);
            // 打开连接
            URLConnection con = url.openConnection();
            // 输入流
            InputStream is = con.getInputStream();
            // 1K的数据缓冲
            byte[] bs = new byte[2048];
            // 读取到的数据长度
            int len;
            // 输出的文件流
            String filename = rightFilePathTemp + part_model + imagePattern;  //下载路径及下载图片名称
            File file = new File(filename);
            FileOutputStream os = new FileOutputStream(file, true);
            // 开始读取
            while ((len = is.read(bs)) != -1) {
                os.write(bs, 0, len);
            }
            // 完毕，关闭所有链接
            os.close();
            is.close();
        } catch (Exception e) {
            e.printStackTrace();
            log.error(logService.formatMap("图片" + part_model + imagePattern + "拷贝失败", logStationNo, "", keyFieldsMap));
        }
    }

    /**
     * 对文件进行复制的方法，只需调用Files.walkFileTree()方法实现，不需要递归调用
     * @param sourceDirectory 源文件
     * @param destinationDirectory 目标文件
     * @throws IOException IO异常
     */
    public static void fileCopy(File sourceDirectory, File destinationDirectory) throws IOException {
//        sourceDirectory = sourceDirectory.getAbsoluteFile();
//        destinationDirectory = destinationDirectory.getAbsoluteFile();
//        try {
//            copyFolder(sourceDirectory, destinationDirectory);
//            System.out.println("复制完成！");
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//        Files.walk(sourceDirectory.toPath())
//                .forEach(source -> {
//                    Path destination = destinationDirectory.toPath().resolve(sourceDirectory.toPath().relativize(source));
//                    try {
//                        if (Files.isDirectory(source)) {
//                            if (!Files.exists(destination)) {
//                                Files.createDirectory(destination);
//                            }
//                        } else {
//                            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
//                        }
//                    } catch (IOException e) {
//                        e.printStackTrace();
//                    }
//                });
//        System.out.println("复制完成！");


        try {
            // 检查源目录是否存在
            if (!sourceDirectory.exists() || !sourceDirectory.isDirectory()) {
                System.out.println("源目录不存在。");
                return;
            }

            // 创建目标目录
            if (!destinationDirectory.exists()) {
                destinationDirectory.mkdirs();
            }

            // 递归复制文件
            recursiveCopyFiles(sourceDirectory.toPath(), destinationDirectory.toPath());
        } catch (IOException e) {
            // 处理异常
            System.out.println("操作失败：" + e.getMessage());
        }

    }
    public static void copyFolder(File sourceFolder, File destinationFolder) throws IOException {
        // 如果源文件夹是文件而不是目录，则跳过复制
        if (!sourceFolder.isDirectory()) {
            return;
        }

        // 如果目标文件夹不存在，则创建它
        if (!destinationFolder.exists()) {
            destinationFolder.mkdirs();
        }

        // 枚举源文件夹中的所有子文件夹和文件，并进行复制
        for (File file : Objects.requireNonNull(sourceFolder.listFiles())) {
            if (file.isDirectory()) {
                // 递归处理子目录
                copyFolder(file, new File(destinationFolder, file.getName()));
            } else {
                // 复制文件
                Path sourceFilePath = file.toPath();
                Path destinationFilePath = new File(destinationFolder, file.getName()).toPath();
                Files.copy(sourceFilePath, destinationFilePath, StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
    private static void recursiveCopyFiles(Path source, Path destination) throws IOException {
        if (Files.isDirectory(source)) {
            if (!Files.exists(destination)) {
                Files.createDirectories(destination);
            }

            // 遍历源目录中的文件和子目录
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(source)) {
                for (Path entry : stream) {
                    Path destPath = destination.resolve(entry.getFileName());
                    recursiveCopyFiles(entry, destPath);
                }
            } catch (IOException e) {
                // 处理异常
                System.out.println("操作失败：" + e.getMessage());
            }
        } else {
            // 检查目标文件是否已存在
            if (Files.exists(destination)) {
                // 如果目标文件已存在，则覆盖现有的文件
                Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("文件已存在重新覆盖该文件" + destination.toAbsolutePath()+"");
            } else {
                // 如果目标文件不存在，则直接复制文件
                Files.copy(source, destination);
                System.out.println("已复制文件：" + destination.toAbsolutePath());
            }
        }
    }

    public static void deleteDirectory(File dir) throws Exception {
        File[] files = dir.listFiles();

        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file); // 递归删除子目录
                } else {
                    file.delete();
                    //Files.deleteIfExists(file.toPath()); // 删除文件
                }
            }
        }

        Files.deleteIfExists(dir.toPath()); // 删除目录本身
    }
    /**
     * 对文件进行删除的方法，只需调用Files.walkFileTree()方法实现，不需要递归调用
     * @param src 源文件
     * @throws IOException IO异常
     */
    public static void fileDelete(File src) throws IOException {
        //调用Files.walkFileTree()方法进行文件的遍历
        Files.walkFileTree(src.toPath(), new SimpleFileVisitor<Path>(){
            //访问文件目录里面之前调用的方法，即访问文件目录时调用的方法
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                System.out.println("delete dir:" + dir);
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }

            //访问普通文件时调用的方法
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                System.out.println("delete file:" + file);
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }
        });
    }
    /**
     * 通过http路径复制图片到本地共享文件夹
     *
     * @param urlString         图片的http路径
     * @param rightFilePathTemp 目标文件夹
     */
    public static void download(String urlString, String rightFilePathTemp) {
        try {
            // 构造URL
            URL url = new URL(urlString);
            // 打开连接
            URLConnection con = url.openConnection();
            // 输入流
            InputStream is = con.getInputStream();
            // 1K的数据缓冲
            byte[] bs = new byte[2048];
            // 读取到的数据长度
            int len;
            // 输出的文件流
            String filename = rightFilePathTemp + ".bmp";  //下载路径及下载图片名称
            File file = new File(filename);
            FileOutputStream os = new FileOutputStream(file, true);
            // 开始读取
            while ((len = is.read(bs)) != -1) {
                os.write(bs, 0, len);
            }
            // 完毕，关闭所有链接
            os.close();
            is.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public static void copyFile(String srcPath,String desPath) throws IOException {
        File srcFile= new File(srcPath);
        File desFile = new File(desPath);
        customBufferBufferedStreamCopy(srcFile,desFile);
    }


    /**
     * 复制整个文件夹内容
     *
     * @param oldPath String 原文件路径 如：c:/fqf
     * @param newPath String 复制后路径 如：f:/fqf/ff
     * @return boolean
     */
    public void copyFolder(String oldPath, String newPath) {
        try {
            (new File(newPath)).mkdirs(); //如果文件夹不存在 则建立新文件夹
            File a = new File(oldPath);
            String[] file = a.list();
            File temp = null;
            for (int i = 0; i < file.length; i++) {
                if (oldPath.endsWith(File.separator)) {
                    temp = new File(oldPath + file[i]);
                } else {
                    temp = new File(oldPath + File.separator + file[i]);
                }
                if (temp.isFile()) {
                    FileInputStream input = new FileInputStream(temp);
                    FileOutputStream output = new FileOutputStream(newPath + "/" + (temp.getName()).toString());
                    byte[] b = new byte[1024 * 5];
                    int len;
                    while ((len = input.read(b)) != -1) {
                        output.write(b, 0, len);
                    }
                    output.flush();
                    output.close();
                    input.close();
                }
                if (temp.isDirectory()) {//如果是子文件夹
                    copyFolder(oldPath + "/" + file[i], newPath + "/" + file[i]);
                }
            }
        } catch (Exception e) {
            logger.error("复制整个文件夹内容操作出错");
        }
    }

    /**
     * 保存日志文件路径
     *
     * @param path
     * @param content
     * @author hexj
     * @date 2021年1月15日
     */
    public static void writeFile(String path, String content,String logStationNo,Map<String,Object> keyFieldsMap) {
        File writefile;
        try {
            writefile = new File(path);
            // 如果文本文件不存在则创建它
            if (!writefile.exists()) {
                writefile.createNewFile();
                writefile = new File(path); // 重新实例化
            }
            FileOutputStream fw = new FileOutputStream(writefile, false);
            Writer out = new OutputStreamWriter(fw, "utf-8");
            out.write(content);
            String newline = System.getProperty("line.separator");
            //写入换行  
            out.write(newline);
            out.close();
            fw.flush();
            fw.close();
        } catch (Exception ex) {
            ex.printStackTrace();
            log.error(logService.formatMap("向视觉写入模板文件文件：" + path  + "写入失败", logStationNo, content, keyFieldsMap));

        }
    }
    public static void writeFile(String path, String content) {
//        File writefile;
//        try {
//            writefile = new File(path);
//            // 如果文本文件不存在则创建它
//            if (!writefile.exists()) {
//                writefile.createNewFile();
//                writefile = new File(path); // 重新实例化
//            }
//            FileOutputStream fw = new FileOutputStream(writefile,true);
//            Writer out = new OutputStreamWriter(fw, "utf-8");
//            out.write(content);
//            String newline = System.getProperty("line.separator");
//            //写入换行
//            out.write(newline);
//            out.close();
//            fw.flush();
//            fw.close();
//        } catch (Exception ex) {
//            System.out.println(ex.getMessage());
//        }
    }
    /**
     * 判断文件服务器下文件是否存在
     *
     * @param fileUrl
     * @return
     */
    public static boolean checkRemoteFile(String fileUrl) {
        boolean flag = true;
        try {
            URL serverUrl = new URL(fileUrl);
            HttpURLConnection urlCon = (HttpURLConnection) serverUrl.openConnection();
            String message = urlCon.getHeaderField(0);
            if (message != null && !"".equals(message)) {
                if (message.startsWith("HTTP/1.1 404")) {
                    flag = false;
                }
            } else {
                flag = false;
            }
        } catch (IOException e) {
            flag = false;
        }
        return flag;
    }
    /**
     * 获取指定目录下 指定 类型的文件
     * @param type 文件后缀 后缀可以 用逗号分割
     * @param path 路径
     * @return
     */
    public static List<File> getFiles(String type, String path){
        List<File> fileList = new ArrayList<>();
        File file = new File(path);
        // 如果这个路径是文件夹
        if (file.isDirectory()) {
            // 获取路径下的所有文件
            File[] files = file.listFiles();
            if (files!=null){
                for (File fileTemp : files) {
                    String fileTempName = fileTemp.getName();

                    String[] split = type.split(",");
                    for (String fileNameType : split) {
                        String fileType = fileTempName.substring(fileTempName.lastIndexOf(".") + 1);
                        if (fileNameType.endsWith(fileType)) {
                            fileList.add(fileTemp);
                        }
                    }
                }
            }
        }
        return fileList;
    }

    public static void main(String[] args) {
//        File file1 = new File("E:/vision/1/货厢零件汇总整理-V1.dwg");
//        File file2 = new File("E:/vision/2/货厢零件汇总整理-V1222.dwg");
//        long l = System.currentTimeMillis();
//		nioTransferCopy(file1,file2);//耗时：45ms
//		nioBufferCopy(file1,file2);//116ms
//        customBufferBufferedStreamCopy(file1, file2);//32
//        long ll = System.currentTimeMillis();
//        System.out.println("复制完成！！！耗时：" + (ll - l) + "ms");
        //System.out.println(checkRemoteFile("http://192.168.1.190/casings/1109456.dxf"));
        String filePath = "D:\\website\\drawings\\parts\\80312525\\80312525.bmp";
        String str = "\\\\192.168.1.213\\shareFiles\\";

        File file = new File(filePath);
        File strF= new File(str);
        Path path = file.toPath();
        try {
            copyFile(filePath, str);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}
