angular.module('app')
.controller('casingPartConfigureSuckerCtrl1', ['$scope', 'commonService','$timeout', function($scope, commonService,$timeout) {

    const store = window.sessionStorage;
    $scope.iicp_url = store.getItem("monitor_center_url");
    $scope.casingPart_image_url = '/iicp/cloud/image/52/'
    console.log("$scope.casingPartSuckerInfo",$scope.casingPartSuckerInfo);
    console.log("$scope.casingPartSuckerInfo1",$scope.casingPartSuckerInfo1);
    console.log("$scope.casingPart ",$scope.casingPart);
    $scope.casingPartSuckerInfo.coordinate = $scope.casingPartSuckerInfo.grab_x_steel+'，'+$scope.casingPartSuckerInfo.grab_y_steel;
    $scope.casingPartSuckerInfo1.coordinate = $scope.casingPartSuckerInfo1.grab_x_steel+'，'+$scope.casingPartSuckerInfo1.grab_y_steel;
    // const casingPartSuckerInfoOrigin = $scope.casingPartSuckerInfo;
    // const casingPartSuckerInfoOrigin1 = $scope.casingPartSuckerInfo1;

    var casingPartSuckerInfoOrigin = {};
    $.extend(true,casingPartSuckerInfoOrigin,$scope.casingPartSuckerInfo)

    var casingPartSuckerInfoOrigin1 = {};
    $.extend(true,casingPartSuckerInfoOrigin1,$scope.casingPartSuckerInfo1)
    //中心点步长设置
    $scope.isShowCenterPointStep = false;//默认不显示
    $scope.isShowCenterPointStep1 = false;//默认不显示
    $scope.centerPointStepValue = 1 //默认步长
    $scope.centerPointStepValue1 = 1 //默认步长
    //角度步长设置
    $scope.isShowAngleStep = false;//默认不显示
    $scope.isShowAngleStep1 = false;//默认不显示
    $scope.angleStepValue = 1 //默认步长
    $scope.angleStepValue1 = 1 //默认步长
    //是否禁用 确定按钮
    $scope.suckerIsChange = false;
    /**
     * 拖动条
     */
    var imagPath = $scope.iicp_url+$scope.casingPart_image_url+$scope.casingPart.casing_model+'/'+$scope.casingPart.sort_number+'/'+$scope.casingPartSuckerInfo.station_no;

    var slider = layui.slider;
    $scope.suckerSlider1 = function(){
        slider.render({
            elem:'#slide-sucker1'
            ,value: $scope.casingPartSuckerInfo.screw_distance //初始值
            ,min: $scope.casingPartSuckerInfo.min_screw_length //最小值
            ,max: $scope.casingPartSuckerInfo.max_screw_length //最大值
            ,step: 1 //步长
            ,input: true //输入框
            ,theme: '#cb0d0d' //主题色
            ,disabled: $scope.casingPartSuckerInfo.screw_distance ===-1 //禁用滑块
            ,setTips: function(value){ //自定义提示文本
                return value + 'mm';
            }
            ,change: function(value){
                console.log("value",value);
                $scope.suckerIsChange = true;
                $scope.casingPartSuckerInfo.screw_distance =value;
                $scope.image_path = imagPath+'/'
                    +$scope.casingPartSuckerInfo.grab_x_steel+
                    ","+$scope.casingPartSuckerInfo.grab_y_steel+
                    ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
                    ","+$scope.casingPartSuckerInfo.screw_distance+
                    ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
                    '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
                    ","+$scope.casingPartSuckerInfo1.grab_y_steel+
                    ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
                    ","+$scope.casingPartSuckerInfo1.screw_distance+
                    ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'
                console.log("$scope.image_path",$scope.image_path)
                $scope.$apply();
            }
        });
    }
    layui.use('slider',$scope.suckerSlider1);
    $scope.suckerSlider2 = function(){
        slider.render({
            elem:'#slide-sucker2'
            ,value: $scope.casingPartSuckerInfo1.screw_distance //初始值
            ,min: $scope.casingPartSuckerInfo1.min_screw_length //最小值
            ,max: $scope.casingPartSuckerInfo1.max_screw_length //最大值
            ,step: 1 //步长
            ,input: true //输入框
            ,theme: '#cb0d0d' //主题色
            ,disabled: $scope.casingPartSuckerInfo1.screw_distance ===-1 //禁用滑块
            ,setTips: function(value){ //自定义提示文本
                return value + 'mm';
            }
            ,change: function(value){
                console.log("value",value);
                $scope.suckerIsChange = true;
                $scope.casingPartSuckerInfo1.screw_distance =value;
                $scope.image_path = imagPath+'/'
                    +$scope.casingPartSuckerInfo.grab_x_steel+
                    ","+$scope.casingPartSuckerInfo.grab_y_steel+
                    ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
                    ","+$scope.casingPartSuckerInfo.screw_distance+
                    ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
                    '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
                    ","+$scope.casingPartSuckerInfo1.grab_y_steel+
                    ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
                    ","+$scope.casingPartSuckerInfo1.screw_distance+
                    ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'
                console.log("$scope.image_path",$scope.image_path)
                $scope.$apply();
            }
        });
    }
    layui.use('slider',$scope.suckerSlider2);
    let dragImg2;
    $scope.showPic={};

    $scope.drawingPic = function(){
        var image = new Image();
        // $scope.image_path = image.src="http://192.168.1.2:9999/iicp/cloud/image/21/J201224HG704A05-v2/1/SYM5403JW-3-1-1C-2-18";
        //TODO 这里需要调用接口获取返回的新的图片信息
        $scope.image_path = image.src=imagPath+'/'
            +$scope.casingPartSuckerInfo.grab_x_steel+
            ","+$scope.casingPartSuckerInfo.grab_y_steel+
            ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo.screw_distance+
            ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
            '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
            ","+$scope.casingPartSuckerInfo1.grab_y_steel+
            ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo1.screw_distance+
            ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'
        console.log("$scope.image_path",$scope.image_path)
        image.onload=function(){

            //图片的大小
            $scope.showPic.imageHeight = image.height;
            $scope.showPic.imageWidth = image.width;
            //外层div的大小
            var photoW = $("#image_div_id").width();
            var photoH = $("#image_div_id").height();
            //计算图片的缩放比例
            var zoomValH=photoH/$scope.showPic.imageHeight;
            var zoomValW=photoW/$scope.showPic.imageWidth ;
            var zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;

            var imageNewW = $scope.showPic.imageWidth*zoomVal;
            var imageNewH = $scope.showPic.imageHeight*zoomVal;
            //设置图片样式
            $("#imageId").css("left",(photoW-imageNewW)/2);
            $("#imageId").css("top",(photoH-imageNewH)/2);
            $("#imageId").css("width",imageNewW);
            $("#imageId").css("height",imageNewH);
            $scope.$apply();

        }
    }
    $scope.drawingPic();

    /**
     * 图片的拖拽 已经 监听鼠标滑轮实现图片的放大缩小
     */
    $scope.customWheelVal=10;
    $scope.initWheel = function(){
        var drag2 = $(".drag-img")
        var option ={
            zoomVal: 1, // 初始缩放比例
            minZoomVal: 0.5, // 最小缩放比例
            left: 0, // 初始左边距
            top: 0, // 初始上边距
            currentX: 0, // 鼠标X坐标
            currentY: 0, // 鼠标Y坐标
            moveVal: 50, // 上下左右移动距离
            wheelVal: 100, // 放大缩小的值
            flag: false
        }
        dragImg2 = new DragScale(drag2, drag2,option,'imageId', $("#draggableBox2").width(), $("#draggableBox2").height());
        $scope.originZoomlVal = dragImg2.params.zoomVal;


        // 拖动
        dragImg2.drag(function(left,top,x,y){
        })
        // 放大
        $scope.bigZoom=function() {
            if($scope.customWheelVal===''||isNaN(parseFloat($scope.customWheelVal))){
                commonService.showErrorMes("放大未成功，每次调整值请填写正确");
                return ;
            }
            dragImg2.scale(1,$scope.customWheelVal,function(x){
            })
        }
        // 缩小
        $scope.smallZoom=function() {
            if($scope.customWheelVal===''||isNaN(parseFloat($scope.customWheelVal))){
                commonService.showErrorMes("缩小未成功，每次调整值请填写正确");
                return ;
            }
            dragImg2.scale(2,$scope.customWheelVal,function(x){
                if(x===0.2){
                    return;
                }
            })
        }
        // 获取图片节点
        var photoShow = document.getElementById("image_div_id");
        // 为图片添加指定事件 element.addEventListener("DOM event对象"，function函数，可选布尔值);
        if(photoShow.addEventListener){ // mousewheel、DOMMouseScroll、onmousewheel  滚轮事件
            // 适用于 IE9, Chrome, Safari, Opera 浏览器
            photoShow.addEventListener("mousewheel", MouseWheelHandler, false);
            // 适用于 Firefox 浏览器
            photoShow.addEventListener("DOMMouseScroll", MouseWheelHandler, false);

        }
        function MouseWheelHandler(e) {
            $("#btn").css({ 'display': 'none', 'position': 'absolute' });
            var e = window.event || e;　　// 这里是为了实现浏览器兼容，实际完整的写法如下：
            if(e.wheelDelta) {
                if(e.wheelDelta > 0) {     //当鼠标滚轮向上滚动时
                    $scope.bigZoom();
                }
                if(e.wheelDelta < 0) {     //当鼠标滚轮向下滚动时
                    $scope.smallZoom();
                }
            } else if(e.detail) {
                if(e.detail < 0) {   //当鼠标滚轮向上滚动时
                    $scope.bigZoom();
                }
                if(e.detail > 0) {   //当鼠标滚轮向下滚动时
                    $scope.smallZoom();
                }
            }
            $scope.$apply();
            return false;
        }
    }
    $timeout(function(){
        $scope.initWheel();
    },200);

    //方向按钮调整配磁的中心点
    $scope.suckerMoving = function(mark,leftOrRight){
        if (leftOrRight==0){
            if (0===mark){
                console.log("casingPartSuckerInfo.put_x old",$scope.casingPartSuckerInfo.put_x);
                console.log("casingPartSuckerInfo.grab_x_steel old",$scope.casingPartSuckerInfo.grab_x_steel);
                $scope.casingPartSuckerInfo.put_x = ($scope.casingPartSuckerInfo.put_x*1 -$scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.grab_x_steel = ($scope.casingPartSuckerInfo.grab_x_steel*1 -$scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.put_x = ($scope.casingPartSuckerInfo.put_x*1).toFixed(2);
                $scope.casingPartSuckerInfo.grab_x_steel = ($scope.casingPartSuckerInfo.grab_x_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo.put_x new",$scope.casingPartSuckerInfo.put_x);
                console.log("casingPartSuckerInfo.grab_x_steel new",$scope.casingPartSuckerInfo.grab_x_steel);

                //中心点坐标左移 步
                console.log("调整标记",mark)

            }
            if (1===mark){
                //中心点坐标上移移
                console.log("casingPartSuckerInfo.put_y old",$scope.casingPartSuckerInfo.put_y);
                console.log("casingPartSuckerInfo.grab_y_steel old",$scope.casingPartSuckerInfo.grab_y_steel);
                $scope.casingPartSuckerInfo.put_y = ($scope.casingPartSuckerInfo.put_y*1 -$scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.grab_y_steel = ($scope.casingPartSuckerInfo.grab_y_steel*1 -$scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.put_y = ($scope.casingPartSuckerInfo.put_y*1).toFixed(2);
                $scope.casingPartSuckerInfo.grab_y_steel = ($scope.casingPartSuckerInfo.grab_y_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo.put_y new",$scope.casingPartSuckerInfo.put_y);
                console.log("casingPartSuckerInfo.grab_y_steel new",$scope.casingPartSuckerInfo.grab_y_steel);
                console.log("调整标记",mark)

            }
            if (2===mark){
                //中心点坐标下移
                console.log("casingPartSuckerInfo.put_y old",$scope.casingPartSuckerInfo.put_y);
                console.log("casingPartSuckerInfo.grab_y_steel old",$scope.casingPartSuckerInfo.grab_y_steel);
                $scope.casingPartSuckerInfo.put_y = ($scope.casingPartSuckerInfo.put_y*1 +$scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.grab_y_steel = ($scope.casingPartSuckerInfo.grab_y_steel*1 +$scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.put_y = ( $scope.casingPartSuckerInfo.put_y*1).toFixed(2);
                $scope.casingPartSuckerInfo.grab_y_steel = ( $scope.casingPartSuckerInfo.grab_y_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo.put_y new",$scope.casingPartSuckerInfo.put_y);
                console.log("调整标记",mark)

            }
            if (3===mark){
                //中心点坐标右
                console.log("casingPartSuckerInfo.put_x old",$scope.casingPartSuckerInfo.put_x);
                console.log("casingPartSuckerInfo.grab_x_steel old",$scope.casingPartSuckerInfo.grab_x_steel);
                $scope.casingPartSuckerInfo.put_x = ($scope.casingPartSuckerInfo.put_x*1 + $scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.grab_x_steel = ($scope.casingPartSuckerInfo.grab_x_steel*1 + $scope.centerPointStepValue*1);
                $scope.casingPartSuckerInfo.put_x = ($scope.casingPartSuckerInfo.put_x*1).toFixed(2);
                $scope.casingPartSuckerInfo.grab_x_steel = ($scope.casingPartSuckerInfo.grab_x_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo.put_x new",$scope.casingPartSuckerInfo.put_x);
                console.log("casingPartSuckerInfo.grab_x_steel new",$scope.casingPartSuckerInfo.grab_x_steel);
                console.log("调整标记",mark)

            }
            //TODO 中心点坐标不知道是否需要有范围限制

            if (4===mark){
                //端拾器旋转角度 左旋转
                console.log("casingPartSuckerInfo.grab_rotation_angle old",$scope.casingPartSuckerInfo.grab_rotation_angle);
                let number = $scope.casingPartSuckerInfo.grab_rotation_angle*1 - $scope.angleStepValue*1;
                if ($scope.casingPartSuckerInfo.min_rotation<number && number<$scope.casingPartSuckerInfo.max_rotation){
                    $scope.casingPartSuckerInfo.grab_rotation_angle = number;
                }else {
                    commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                        ""+$scope.casingPartSuckerInfo.min_rotation+"~"+$scope.casingPartSuckerInfo.max_rotation+"之间")
                }

                console.log("casingPartSuckerInfo.grab_rotation_angle new",$scope.casingPartSuckerInfo.grab_rotation_angle);
                console.log("调整标记",mark)

            }
            if (5===mark){
                //端拾器旋转角度 右旋转
                console.log("casingPartSuckerInfo.grab_rotation_angle old",$scope.casingPartSuckerInfo.grab_rotation_angle);
                let number = $scope.casingPartSuckerInfo.grab_rotation_angle*1 + $scope.angleStepValue*1;

                if ($scope.casingPartSuckerInfo.min_rotation<=number && number<=$scope.casingPartSuckerInfo.max_rotation){
                    $scope.casingPartSuckerInfo.grab_rotation_angle = number;
                }else {
                    commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                        ""+$scope.casingPartSuckerInfo.min_rotation+"~"+$scope.casingPartSuckerInfo.max_rotation+"之间")
                }
                console.log("casingPartSuckerInfo.grab_rotation_angle new",$scope.casingPartSuckerInfo.grab_rotation_angle);
                console.log("调整标记",mark)

            }
            $scope.casingPartSuckerInfo.coordinate = $scope.casingPartSuckerInfo.grab_x_steel+'，'+$scope.casingPartSuckerInfo.grab_y_steel;

            console.log("suckerMoving",$scope.casingPartSuckerInfo);
        }
        if (leftOrRight==1){
            if (0===mark){
                console.log("casingPartSuckerInfo1.put_x old",$scope.casingPartSuckerInfo1.put_x);
                console.log("casingPartSuckerInfo1.grab_x_steel old",$scope.casingPartSuckerInfo1.grab_x_steel);
                $scope.casingPartSuckerInfo1.put_x = ($scope.casingPartSuckerInfo1.put_x*1 - $scope.centerPointStepValue1*1);
                $scope.casingPartSuckerInfo1.grab_x_steel = ($scope.casingPartSuckerInfo1.grab_x_steel*1 - $scope.centerPointStepValue1*1);
                $scope.casingPartSuckerInfo1.put_x = ($scope.casingPartSuckerInfo1.put_x*1).toFixed(2);
                $scope.casingPartSuckerInfo1.grab_x_steel = ($scope.casingPartSuckerInfo1.grab_x_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo.put_x new",$scope.casingPartSuckerInfo1.put_x);
                console.log("casingPartSuckerInfo.grab_x_steel new",$scope.casingPartSuckerInfo1.grab_x_steel);

                //中心点坐标左移 步
                console.log("调整标记",mark)

            }
            if (1===mark){
                //中心点坐标上移移
                console.log("casingPartSuckerInfo1.put_y old",$scope.casingPartSuckerInfo1.put_y);
                console.log("casingPartSuckerInfo1.grab_y_steel old",$scope.casingPartSuckerInfo1.put_y);
                $scope.casingPartSuckerInfo1.put_y = ($scope.casingPartSuckerInfo1.put_y*1 - $scope.centerPointStepValue1*1);
                $scope.casingPartSuckerInfo1.grab_y_steel = ($scope.casingPartSuckerInfo1.grab_y_steel*1 - $scope.centerPointStepValue1*1);
                $scope.casingPartSuckerInfo1.put_y = ($scope.casingPartSuckerInfo1.put_y*1).toFixed(2);
                $scope.casingPartSuckerInfo1.grab_y_steel = ($scope.casingPartSuckerInfo1.grab_y_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo1.put_y new",$scope.casingPartSuckerInfo1.put_y);
                console.log("casingPartSuckerInfo1.grab_y_steel new",$scope.casingPartSuckerInfo1.grab_y_steel);
                console.log("调整标记",mark)

            }
            if (2===mark){
                //中心点坐标下移
                console.log("casingPartSuckerInfo1.put_y old",$scope.casingPartSuckerInfo1.put_y);
                console.log("casingPartSuckerInfo1.grab_y_steel old",$scope.casingPartSuckerInfo1.grab_y_steel);
                $scope.casingPartSuckerInfo1.put_y = ($scope.casingPartSuckerInfo1.put_y*1 +$scope.centerPointStepValue1*1)
                $scope.casingPartSuckerInfo1.grab_y_steel = ($scope.casingPartSuckerInfo1.grab_y_steel*1 +$scope.centerPointStepValue1*1)
                $scope.casingPartSuckerInfo1.put_y = ($scope.casingPartSuckerInfo1.put_y*1).toFixed(2);
                $scope.casingPartSuckerInfo1.grab_y_steel = ($scope.casingPartSuckerInfo1.grab_y_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo1.put_y new",$scope.casingPartSuckerInfo1.put_y);
                console.log("casingPartSuckerInfo1.grab_y_steel new",$scope.casingPartSuckerInfo1.grab_y_steel);
                console.log("调整标记",mark)

            }
            if (3===mark){
                //中心点坐标右
                console.log("casingPartSuckerInfo1.put_x old",$scope.casingPartSuckerInfo1.put_x);
                console.log("casingPartSuckerInfo1.grab_x_steel old",$scope.casingPartSuckerInfo1.grab_x_steel);
                $scope.casingPartSuckerInfo1.put_x = ($scope.casingPartSuckerInfo1.put_x*1 + $scope.centerPointStepValue1*1)
                $scope.casingPartSuckerInfo1.grab_x_steel = ($scope.casingPartSuckerInfo1.grab_x_steel*1 + $scope.centerPointStepValue1*1)
                $scope.casingPartSuckerInfo1.put_x = ($scope.casingPartSuckerInfo1.put_x*1).toFixed(2);
                $scope.casingPartSuckerInfo1.grab_x_steel = ($scope.casingPartSuckerInfo1.grab_x_steel*1).toFixed(2);
                console.log("casingPartSuckerInfo1.put_x new",$scope.casingPartSuckerInfo1.put_x);
                console.log("casingPartSuckerInfo1.grab_x_steel new",$scope.casingPartSuckerInfo1.grab_x_steel);
                console.log("调整标记",mark)

            }
            //TODO 中心点坐标不知道是否需要有范围限制

            if (4===mark){
                //端拾器旋转角度 左旋转
                console.log("casingPartSuckerInfo1.grab_rotation_angle old",$scope.casingPartSuckerInfo1.grab_rotation_angle);
                let number = $scope.casingPartSuckerInfo1.grab_rotation_angle*1 - $scope.angleStepValue1*1;
                if ($scope.casingPartSuckerInfo1.min_rotation<number && number<$scope.casingPartSuckerInfo1.max_rotation){
                    $scope.casingPartSuckerInfo1.grab_rotation_angle = number;
                }else {
                    if ($scope.casingPartSuckerInfo1.min_rotation<number){
                        $scope.casingPartSuckerInfo.grab_rotation_angle = $scope.casingPartSuckerInfo1.min_rotation;
                    }
                    if (number<$scope.casingPartSuckerInfo1.max_rotation){
                        $scope.casingPartSuckerInfo.grab_rotation_angle = $scope.casingPartSuckerInfo.max_rotation;
                    }

                    commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                        ""+$scope.casingPartSuckerInfo1.min_rotation+"~"+$scope.casingPartSuckerInfo1.max_rotation+"之间")

                }

                console.log("casingPartSuckerInfo1.grab_rotation_angle new",$scope.casingPartSuckerInfo1.grab_rotation_angle);
                console.log("调整标记",mark)

            }
            if (5===mark){
                //端拾器旋转角度 右旋转
                console.log("casingPartSuckerInfo1.grab_rotation_angle old",$scope.casingPartSuckerInfo1.grab_rotation_angle);
                let number = $scope.casingPartSuckerInfo1.grab_rotation_angle*1 + $scope.angleStepValue1*1;

                if ($scope.casingPartSuckerInfo1.min_rotation<=number && number<=$scope.casingPartSuckerInfo1.max_rotation){
                    $scope.casingPartSuckerInfo1.grab_rotation_angle = number;
                }else {
                    commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                        ""+$scope.casingPartSuckerInfo1.min_rotation+"~"+$scope.casingPartSuckerInfo1.max_rotation+"之间")
                }
                console.log("casingPartSuckerInfo1.grab_rotation_angle new",$scope.casingPartSuckerInfo1.grab_rotation_angle);
                console.log("调整标记",mark)

            }
            $scope.casingPartSuckerInfo1.coordinate = $scope.casingPartSuckerInfo1.put_x+'，'+$scope.casingPartSuckerInfo1.put_y;
            console.log("suckerMoving1",$scope.casingPartSuckerInfo1);

            // $scope.$apply();
        }
        $scope.suckerIsChange = true;
        //TODO 这里需要调用接口获取返回的新的图片信息
        //根据调整参数获取单抓套料图工件需要配置端拾器图片的服务URL格式为：
        //http://localhost:9999/iicp/cloud/image/52/
        // [套料图型号]/[工件顺序号]/[工位编号]/[端拾器1基于钢板左上角的抓取点x坐标],[端拾器1基于钢板左上角的抓取点y坐标],
        // [端拾器1顺时针旋转角度],[端拾器1丝杠理论长度],[端拾器1吸力挡位],[端拾器1吸盘片1顺时针旋转角度],[端拾器1吸盘片2顺时针旋转角度]
        // /[端拾器2基于钢板左上角的抓取点x坐标],[端拾器2基于钢板左上角的抓取点y坐标],[端拾器2顺时针旋转角度],
        // [端拾器2丝杠理论长度],[端拾器2吸力挡位],[端拾器2吸盘片1顺时针旋转角度],[端拾器2吸盘片2顺时针旋转角度]
        $scope.image_path = imagPath+'/'
            +$scope.casingPartSuckerInfo.grab_x_steel+
            ","+$scope.casingPartSuckerInfo.grab_y_steel+
            ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo.screw_distance+
            ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
            '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
            ","+$scope.casingPartSuckerInfo1.grab_y_steel+
            ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo1.screw_distance+
            ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'

        console.log("$scope.image_path",$scope.image_path)
    }

    //中心点步长值更改
    $scope.changeCenterPointStepValue =function(flag,leftOrRight){
        if (0===leftOrRight){
            $scope.isShowCenterPointStep = !flag;
            console.log("$scope.isShowCenterPointStep ",$scope.isShowCenterPointStep );
        }
        if (1===leftOrRight){
            $scope.isShowCenterPointStep1 = !flag;
            console.log("$scope.isShowCenterPointStep1 ",$scope.isShowCenterPointStep1 );
        }
        $scope.suckerIsChange = true;

    }
    //旋转角度步长值更改
    $scope.changeAngleStepValue =function(flag,leftOrRight){
        if (0===leftOrRight){
            $scope.isShowAngleStep = !flag;
            console.log("$scope.isShowAngleStep ",$scope.isShowAngleStep );
        }
        if (1===leftOrRight){
            $scope.isShowAngleStep1 = !flag;
            console.log("$scope.isShowAngleStep1 ",$scope.isShowAngleStep1 );
        }
        $scope.suckerIsChange = true;
    }
    //角度值发生变化
    $scope.changeGrabRotationAngle=function () {
        //TODO 这里需要调用接口获取返回的新的图片信息

        console.log("changeGrabRotationAngle",$scope.casingPartSuckerInfo);
        console.log("changeGrabRotationAngle1",$scope.casingPartSuckerInfo1);
        if ($scope.casingPartSuckerInfo.min_rotation>$scope.casingPartSuckerInfo.grab_rotation_angle){
            $scope.casingPartSuckerInfo.grab_rotation_angle = $scope.casingPartSuckerInfo.min_rotation;
            commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                ""+$scope.casingPartSuckerInfo.min_rotation+"~"+$scope.casingPartSuckerInfo.max_rotation+"之间")
            return ;
        }
        if ($scope.casingPartSuckerInfo.grab_rotation_angle>$scope.casingPartSuckerInfo.max_rotation){
            $scope.casingPartSuckerInfo.grab_rotation_angle = $scope.casingPartSuckerInfo.max_rotation;
            commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                ""+$scope.casingPartSuckerInfo.min_rotation+"~"+$scope.casingPartSuckerInfo.max_rotation+"之间")
            return ;
        }
        if ($scope.casingPartSuckerInfo1.min_rotation>$scope.casingPartSuckerInfo1.grab_rotation_angle){
            $scope.casingPartSuckerInfo1.grab_rotation_angle = $scope.casingPartSuckerInfo1.min_rotation;
            commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                ""+$scope.casingPartSuckerInfo1.min_rotation+"~"+$scope.casingPartSuckerInfo1.max_rotation+"之间")
            return ;
        }
        if ($scope.casingPartSuckerInfo1.grab_rotation_angle>$scope.casingPartSuckerInfo1.max_rotation){
            $scope.casingPartSuckerInfo1.grab_rotation_angle = $scope.casingPartSuckerInfo1.max_rotation;
            commonService.showErrorMes("端拾器旋转角度的范围只能在" +
                ""+$scope.casingPartSuckerInfo1.min_rotation+"~"+$scope.casingPartSuckerInfo1.max_rotation+"之间")
            return ;
        }
        $scope.image_path = imagPath+'/'
            +$scope.casingPartSuckerInfo.grab_x_steel+
            ","+$scope.casingPartSuckerInfo.grab_y_steel+
            ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo.screw_distance+
            ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
            '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
            ","+$scope.casingPartSuckerInfo1.grab_y_steel+
            ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo1.screw_distance+
            ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'

        console.log("$scope.image_path",$scope.image_path)
        $scope.suckerIsChange = true;
    }
    //中心点值发生变化
    $scope.changeSuckerCenterPoint=function (coordinate,leftOrRight) {
        console.log("suckerInfo",coordinate)
        var split = coordinate.split('，');
        var x_offset = 0;
        var x_offset1 = 0;
        var y_offset = 0;
        var y_offset1 = 0;
        if (0===leftOrRight){
            if (split.length<=1){
                commonService.showErrorMes("坐标格式输入错误")
            }else{
                x_offset = $scope.casingPartSuckerInfo.grab_x_steel -split[0]*1;
                y_offset = $scope.casingPartSuckerInfo.grab_y_steel -split[1]*1;
                $scope.casingPartSuckerInfo.grab_x_steel = split[0];
                $scope.casingPartSuckerInfo.grab_y_steel = split[1];

            }
            $scope.casingPartSuckerInfo.put_x = $scope.casingPartSuckerInfo.put_x+x_offset;
            $scope.casingPartSuckerInfo.put_y = $scope.casingPartSuckerInfo.put_y+y_offset;
            //TODO 这里需要调用接口获取返回的新的图片信息
            $scope.casingPartSuckerInfo.coordinate = $scope.casingPartSuckerInfo.grab_x_steel+'，'+$scope.casingPartSuckerInfo.grab_y_steel;
            console.log("changeSuckerCenterPoint",$scope.casingPartSuckerInfo);
        }

        if(1===leftOrRight){
            if (split.length<=1){
                commonService.showErrorMes("坐标格式输入错误")
            }else{
                x_offset1 = $scope.casingPartSuckerInfo1.grab_x_steel -split[0]*1;
                y_offset1 = $scope.casingPartSuckerInfo1.grab_y_steel -split[1]*1;
                $scope.casingPartSuckerInfo1.grab_x_steel = split[0];
                $scope.casingPartSuckerInfo1.grab_y_steel = split[1];


            }
            $scope.casingPartSuckerInfo1.put_x = $scope.casingPartSuckerInfo.put_x+x_offset1;
            $scope.casingPartSuckerInfo1.put_y = $scope.casingPartSuckerInfo.put_y+y_offset1;
            //TODO 这里需要调用接口获取返回的新的图片信息
            $scope.casingPartSuckerInfo1.coordinate = $scope.casingPartSuckerInfo1.grab_x_steel+'，'+$scope.casingPartSuckerInfo1.grab_y_steel;
            console.log("changeSuckerCenterPoint1",$scope.casingPartSuckerInfo1);
        }
        $scope.suckerIsChange = true;
        $scope.image_path = imagPath+'/'
            +$scope.casingPartSuckerInfo.grab_x_steel+
            ","+$scope.casingPartSuckerInfo.grab_y_steel+
            ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo.screw_distance+
            ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
            '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
            ","+$scope.casingPartSuckerInfo1.grab_y_steel+
            ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo1.screw_distance+
            ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'

        console.log("$scope.image_path",$scope.image_path)
    }

    //重置按钮
    $scope.resetSuckerInfo = function () {
        console.log("casingPartSuckerInfoOrigin",casingPartSuckerInfoOrigin);
        console.log("casingPartSuckerInfoOrigin1",casingPartSuckerInfoOrigin1);
        console.log("$scope.casingPartSuckerInfo",$scope.casingPartSuckerInfo);
        console.log("$scope.casingPartSuckerInfo1",$scope.casingPartSuckerInfo1);
        //磁吸信息恢复
        $.extend(true,$scope.casingPartSuckerInfo,casingPartSuckerInfoOrigin)
        $.extend(true,$scope.casingPartSuckerInfo1,casingPartSuckerInfoOrigin1)
        //图片恢复
        $scope.customWheelVal=10;
        dragImg2.scale(3,$scope.customWheelVal,function(x){
        })
        $scope.suckerSlider2();
        $scope.suckerSlider1();
        $scope.suckerIsChange = false;
        $scope.image_path = imagPath+'/'
            +$scope.casingPartSuckerInfo.grab_x_steel+
            ","+$scope.casingPartSuckerInfo.grab_y_steel+
            ","+$scope.casingPartSuckerInfo.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo.screw_distance+
            ","+$scope.casingPartSuckerInfo.magnetic_grade+',0,0'+
            '/'+$scope.casingPartSuckerInfo1.grab_x_steel+
            ","+$scope.casingPartSuckerInfo1.grab_y_steel+
            ","+$scope.casingPartSuckerInfo1.grab_rotation_angle+
            ","+$scope.casingPartSuckerInfo1.screw_distance+
            ","+$scope.casingPartSuckerInfo1.magnetic_grade+',0,0'

        console.log("$scope.image_path",$scope.image_path)

    }
    //确定保存按钮 TODO 等接口完成后添加

    $scope.saveSuckerInfo = function () {
        var url = $scope.iicp_url+"/iicp/drawing/saveCasingPartSuckers";
        var requestData = {
            "casingModel": $scope.casingPart.casing_model,
            "partSortNumber": $scope.casingPart.sort_number,
            "stationNo": $scope.casingPartSuckerInfo.station_no,
            "suckers": [
                {
                    "grabX":$scope.casingPartSuckerInfo.grab_x_steel*1,
                    "grabY": $scope.casingPartSuckerInfo.grab_y_steel*1,
                    "grabAngle":$scope.casingPartSuckerInfo.grab_rotation_angle*1,
                    "screwDistance":$scope.casingPartSuckerInfo.screw_distance*1,
                    "grade":$scope.casingPartSuckerInfo.magnetic_grade*1,
                    "grabAngleSlice1":0.0,
                    "grabAngleSlice2":0.0
                },
                {
                    "grabX":$scope.casingPartSuckerInfo1.grab_x_steel*1,
                    "grabY": $scope.casingPartSuckerInfo1.grab_y_steel*1,
                    "grabAngle":$scope.casingPartSuckerInfo1.grab_rotation_angle*1,
                    "screwDistance":$scope.casingPartSuckerInfo1.screw_distance*1,
                    "grade":$scope.casingPartSuckerInfo1.magnetic_grade*1,
                    "grabAngleSlice1":0.0,
                    "grabAngleSlice2":0.0
                }
            ]
        }
        console.log("套料图工件磁吸配置保存请求参数",requestData);
        console.log("套料图工件磁吸配置保存请求URL",url);
        commonService.post(url,requestData).success(function(data, status, headers, config) {
            console.log("套料图工件磁吸配置保存返回参数",data);
            if (data.code===0){
                $scope.suckerIsChange = false;
                $.extend(true,casingPartSuckerInfoOrigin,$scope.casingPartSuckerInfo)
                $.extend(true,casingPartSuckerInfoOrigin1,$scope.casingPartSuckerInfo1)
                commonService.showMes(data.message);
            }else {
                commonService.showErrorMes(data.message);
            }
        });
    }

}]);