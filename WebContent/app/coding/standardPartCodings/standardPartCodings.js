angular.module('app')//标准工件配置打码位置
.controller('standardPartCodingsCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout','Upload', function($scope, commonService, $modalInstance, data,$timeout,Upload) {
    var store = window.sessionStorage;
    $scope.standardParts = data;//标准工件信息
    $scope.iicp_url = store.getItem("monitor_center_url");
    /**
     * 以下是特征点配置相关
     */
        //缩放系数
    var zoomVal = 1;
    //特征点的相关信息
    $scope.codingInfo={}
    //x偏移量
    var xOffset =0;
    //y偏移量
    var yOffset =0;
    var deleteBtn = null;
    $scope.isChange = false;
    //打码位置的长宽
    $scope.featureSizeL=200;
    $scope.featureSizeW=200;
    //打码位置 id
    $scope.dragId = '';
    //特征点的信息列表
    $scope.codingPointsArr=[];
    $scope.codingPointsData=[];
    //特征点初始索引
    $scope.maxIndex=1;
    //初始值
    window.zoomVal=1;
    //滑轮放大缩小初始值
    $scope.customWheelVal=10;
    //最大旋转角度与最小旋转角度
    $scope.rotation_angle_min=0;
    $scope.rotation_angle_max=360;
    //旋转角度默认初始值
    $scope.angle_step=10;

    $scope.defaultOffset=10;//图片留边距离
    $scope.rx2=0;//拖动的x距离
    $scope.ry2=0;//拖动的y距离

    $scope.obj={};//中心点的x，中心点y，图片的长和高，标准工件id
    var dragImg2 = null;
    $scope.getRealX = function(x,xOffset){
        var realX = (x - xOffset + $scope.featureSizeL*zoomVal*window.zoomVal/2)/window.zoomVal/zoomVal;
        return realX.toFixed(2);
    }
    $scope.getRealY = function(y,yOffset){
        var realY = (y - yOffset + $scope.featureSizeW*zoomVal*window.zoomVal/2)/window.zoomVal/zoomVal;
        return realY.toFixed(2);
    }
    $scope.getOffsetX = function(margin){
        var photoW = $("#draggableBox2").width();
        var imageWidth = $("#imageId2").width();
        var realImageWidth = imageWidth-2*margin;
        xOffset=(photoW-realImageWidth*window.zoomVal)/2;
        return xOffset;
    }
    $scope.getOffsetY = function(margin){
        var photoH = $("#draggableBox2").height();
        var imageHeight = $("#imageId2").height();
        var realImageHeight = imageHeight-2*margin;
        yOffset=(photoH-realImageHeight*window.zoomVal)/2;
        return yOffset
    }
    $scope.partZoomFactor = 1;
    //获取标准工件缩放洗漱
    $scope.getStandardPartScale = function(){
        var url=$scope.iicp_url+"/iicp/cloud/systemParams";
        commonService.post(url).success(function(data, status, headers, config) {
            if (data.code===0){
                $scope.partZoomFactor=data.data.partZoomFactor;
            }
        })
    }
    $scope.getStandardPartScale();

    //初始化图片信息
    $scope.initFeatureData = function(){
        var url = "standardPartCodings/initStandardPartCodingData.do";
        commonService.post(url,$scope.standardParts.id).success(function(data, status, headers, config) {
            $scope.codingPointsData =data;
            $scope.image_path=$scope.iicp_url+"/iicp/cloud/image/11/"+$scope.standardParts.part_model+"?"+Date.now();
            var image = new Image();
            image.src=$scope.image_path;
            image.onload=function(){
                //图片的大小
                $scope.codingInfo.imageHeight = image.height;
                $scope.codingInfo.imageWidth = image.width;
                //外层div的大小
                var photoW = $("#draggableBox2").width();
                var photoH = $("#draggableBox2").height();
                //计算图片的缩放比例
                var zoomValH=photoH/$scope.codingInfo.imageHeight;
                var zoomValW=photoW/$scope.codingInfo.imageWidth ;
                zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;
                var imageNewW = $scope.codingInfo.imageWidth*zoomVal;
                var imageNewH = $scope.codingInfo.imageHeight*zoomVal;
                //设置图片样式
                $("#imageId2").css("left",(photoW-imageNewW)/2);
                $("#imageId2").css("top",(photoH-imageNewH)/2);
                $("#imageId2").css("width",imageNewW);
                $("#imageId2").css("height",imageNewH);
                xOffset=$scope.getOffsetX($scope.defaultOffset*zoomVal);
                yOffset=$scope.getOffsetY($scope.defaultOffset*zoomVal);
                $scope.codingPointsArr =[];
                if ($scope.codingPointsData){
                    for (var int = 0; int < $scope.codingPointsData.length; int++) {
                        let feature= $scope.codingPointsData[int];
                        let obj ={};
                        $scope.featureSizeL = feature.length*$scope.partZoomFactor;
                        $scope.featureSizeW =feature.width*$scope.partZoomFactor;
                        $scope.dragId=feature.id
                        obj.id=feature.id;
                        obj.showId=feature.standard_part_id+int;
                        obj.angle_step=$scope.angle_step;
                        obj.featureId=feature.standard_part_id;
                        obj.buttonHeight=$scope.featureSizeW*zoomVal*window.zoomVal;
                        obj.buttonWidth=$scope.featureSizeL*zoomVal*window.zoomVal;
                        obj.rotation_angle=feature.rotation_angle;
                        obj.code_y_part = feature.code_y_part;
                        obj.code_y_part_image = feature.code_y_part*$scope.partZoomFactor;
                        obj.code_x_part = feature.code_x_part;
                        obj.code_x_part_image = feature.code_x_part*$scope.partZoomFactor;
                        obj.top=yOffset+obj.code_y_part_image*zoomVal*window.zoomVal- obj.buttonHeight/2;
                        obj.left=xOffset+obj.code_x_part_image*zoomVal*window.zoomVal- obj.buttonWidth/2;
                        obj.coordinate = obj.code_x_part.toFixed(2)+'，'+obj.code_y_part.toFixed(2);
                        $scope.codingPointsArr.push(obj);
                    }
                }
                $scope.initDrag();
                $scope.initDraggableBox();
                $scope.initDelete();
                $scope.$apply();
            }
            $scope.isChange = false;
        });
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
            xOffset=$scope.getOffsetX($scope.defaultOffset*zoomVal);
            yOffset=$scope.getOffsetY($scope.defaultOffset*zoomVal);
            for (let int = 0; int < $scope.codingPointsArr.length; int++) {
                let obj=$scope.codingPointsArr[int];
                obj.buttonHeight=$scope.featureSizeW*zoomVal*window.zoomVal;
                obj.buttonWidth=$scope.featureSizeL*zoomVal*window.zoomVal;
                obj.top=yOffset+obj.code_y_part_image*zoomVal*window.zoomVal- obj.buttonHeight/2 + $scope.ry2;
                obj.left=xOffset+obj.code_x_part_image*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.rx2;
            }
        })
    }

    // 放大
    $scope.bigZoom=function() {
        if($scope.customWheelVal===''||isNaN(parseFloat($scope.customWheelVal))){
            commonService.showErrorMes("放大未成功，每次调整值请填写正确");
            return ;
        }
        dragImg2.scale(1,$scope.customWheelVal,function(x){
            xOffset=$scope.getOffsetX($scope.defaultOffset*zoomVal);
            yOffset=$scope.getOffsetY($scope.defaultOffset*zoomVal);
            for (let int = 0; int < $scope.codingPointsArr.length; int++) {
                let obj=$scope.codingPointsArr[int];//还得减去图片缩放,每次缩放都差10左右
                obj.buttonHeight=$scope.featureSizeW*zoomVal*window.zoomVal;
                obj.buttonWidth=$scope.featureSizeL*zoomVal*window.zoomVal;
                obj.top=yOffset+obj.code_y_part_image*zoomVal*window.zoomVal- obj.buttonHeight/2 + $scope.ry2;
                obj.left=xOffset+obj.code_x_part_image*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.rx2;
            }
        })
    }

    /**
     * 特征点点击
     * @param id
     * @returns {boolean}
     */
    $scope.clickButton=function(id){
        $scope.dragId=id;
        for (var i=0;i<$scope.codingPointsArr.length;i++){
            let featurePointsArrElement = $scope.codingPointsArr[i];
            $('#'+featurePointsArrElement.showId).removeClass("greenButton");
            $('#'+featurePointsArrElement.showId).addClass("dddButton");
        }
        $('#'+$scope.dragId).removeClass("dddButton");
        $('#'+$scope.dragId).addClass("greenButton");
        return false;
    }

    /**
     * 右键显示删除按钮
     */
    $scope.initDelete = function(){
        $timeout(function(){
            //此处是针对图片，如果这个元素上鼠标右键，将浏览器默认右键事件给拦截了
            $("#draggableBox2").bind("contextmenu",function(e){
                return false;
            });
            $("#btn").bind("contextmenu", function () {
                return false;
            })
            $(".btn-draggable").mousedown(function (e) {
                if (e.which === 3){
                    let btnId = $(this)[0].attributes.id.nodeValue;
                    for(let int = 0 ; int<$scope.codingPointsArr.length; int++){
                        const id = $scope.codingPointsArr[int].showId;
                        if(id ===btnId){
                            const x = $scope.codingPointsArr[int].left + $scope.featureSizeW*zoomVal*window.zoomVal*$scope.partZoomFactor;
                            const y = $scope.codingPointsArr[int].top + $scope.featureSizeL*zoomVal*window.zoomVal*$scope.partZoomFactor;
                            //对我们设定的菜单元素位置移动到当前鼠标右键点击的位置，并且显示出来
                            $("#btn").css({ 'top': y + 'px', 'left': x + 'px', 'display': 'block', 'position': 'absolute' });
                        }
                    }
                    deleteBtn=e;
                }
            })
        },100)
    }
    $scope.initDelete();

    /**
     * 特征点删除
     */
    $scope.deleteBut =function(){
        commonService.showConMes("是否确认删除？", function() {
            var featureId = '';
            for (let int = 0; int <  $scope.codingPointsArr.length; int++) {
                let feature= $scope.codingPointsArr[int];
                if (feature.showId === deleteBtn.toElement.id) {
                    $scope.codingPointsArr.splice(int, 1);
                    featureId = feature.featureId;
                    break;
                }
            }
            for (let int = 0; int <  $scope.codingPointsData.length; int++) {
                let feature= $scope.codingPointsData[int];
                if (feature.id === featureId) {
                    $scope.codingPointsData.splice(int, 1);
                    break;
                }
            }
            for (let int = 0; int <  $scope.codingPointsArr.length; int++) {
                let feature= $scope.codingPointsArr[int];
                feature.showId = $scope.standardParts.part_model+int;
            }
            $timeout(function(){
                $scope.initDelete();
            },50)
            $scope.isChange = true;
        })

    }

    /**
     * 添加新的打码位置
     */
    $scope.addButton=function(){
        let  width=   $("#draggableBox2").width();
        let  height=   $("#draggableBox2").height();

        xOffset=$scope.getOffsetX($scope.defaultOffset);
        yOffset=$scope.getOffsetY($scope.defaultOffset);
        $scope.maxIndex=$scope.maxIndex+1;
        let obj = {};
        if ($scope.codingPointsArr.length==0){
            obj.id = $scope.standardParts.part_model+"=C1";
        }else{
            obj.id = $scope.standardParts.part_model+"=C"+$scope.codingPointsArr.length;
        }
        obj.showId = $scope.standardParts.part_model+$scope.codingPointsArr.length;
        obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
        obj.buttonHeight=$scope.featureSizeL*zoomVal*window.zoomVal;
        obj.top=height/2-obj.buttonHeight/2;
        obj.left=width/2-obj.buttonWidth/2;
        obj.code_y_part_image = $scope.getRealY(obj.top,yOffset);
        obj.code_y_part = obj.code_y_part_image/$scope.partZoomFactor
        obj.code_x_part_image = $scope.getRealX(obj.left,xOffset);
        obj.code_x_part = obj.code_x_part_image/$scope.partZoomFactor;
        obj.coordinate = obj.code_x_part+'，'+obj.code_y_part;
        obj.rotation_angle=0;
        obj.angle_step=$scope.angle_step;

        if ($scope.codingPointsArr.length==0){
            $scope.codingPointsArr.push(obj);
            $scope.codingPointsData = []
            $scope.codingPointsData.push(obj);
        }else{
            $scope.codingPointsData.push(obj);
            $scope.codingPointsArr.push(obj);
        }
        $scope.initDelete();
        $scope.isChange = true;
    }

    /**
     * 特征点恢复
     */
    $scope.resetButton = function(){
        $scope.codingPointsArr =[];
        dragImg2.scale(3,$scope.customWheelVal,function(x){
        })
        $scope.initFeatureData();
        $scope.rx2 = 0;
        $scope.ry2 = 0;
        $scope.isChange = false;
    }

    /**
     * 打码位置拖拽框
     */
    $scope.initDraggableBox=function(){
        var maxleft = $("#draggableBox2").width()-$scope.featureSizeL*zoomVal*window.zoomVal;
        var maxTop = $("#draggableBox2").height()-$scope.featureSizeW*zoomVal*window.zoomVal;
        $('#draggableBox2').draggable({
            container: '#draggableBox2',
            selector: '.btn-draggable', // 可拖动元素选择器
            mouseButton:'left',
            before: function(e) {},
            drag: function(e) {
                if(e.pos.top<0){
                    e.element.css("top","0px");
                }
                if(e.pos.top>maxTop){
                    e.element.css("top",maxTop+"px");
                }
                if(e.pos.left<0){
                    e.element.css("left","0px");
                }
                if(e.pos.left>maxleft){
                    e.element.css("left",maxleft+"px");
                }
            },
            finish: function(e) {
                let  width=   $("#draggableBox2").width();
                let  height=   $("#draggableBox2").height();
                var maxleft = width-$scope.featureSizeL*zoomVal*window.zoomVal;
                var maxTop = height-$scope.featureSizeW*zoomVal*window.zoomVal;
                //打码位置相对于右上角坐标为
                var featureX = e.pos.left;
                var featureY = e.pos.top;
                //中心点x轴的范围
                if(featureX<0){
                    featureX=0;
                }
                if(featureX>maxleft){
                    featureX=maxleft;
                }
                if(featureY<0){
                    featureY=0;
                }
                if(featureY>maxTop){
                    featureY=maxTop;
                }
                xOffset=$scope.getOffsetX($scope.defaultOffset*zoomVal);
                yOffset=$scope.getOffsetY($scope.defaultOffset*zoomVal);
                for(var int = 0 ;int<$scope.codingPointsArr.length;int++){
                    let showId = $scope.codingPointsArr[int].showId;
                    if(showId ===e.element[0].id){
                        $scope.codingPointsArr[int].left=featureX;
                        $scope.codingPointsArr[int].top=featureY;
                        $scope.codingPointsArr[int].code_y_part_image = $scope.getRealY(featureY-$scope.ry2,yOffset);
                        $scope.codingPointsArr[int].code_y_part = $scope.codingPointsArr[int].code_y_part_image/$scope.partZoomFactor;
                        $scope.codingPointsArr[int].code_x_part_image = $scope.getRealX(featureX-$scope.rx2,xOffset);
                        $scope.codingPointsArr[int].code_x_part = $scope.codingPointsArr[int].code_x_part_image/$scope.partZoomFactor;
                        $scope.codingPointsArr[int].coordinate = $scope.codingPointsArr[int].code_x_part+'，'+$scope.codingPointsArr[int].code_y_part;
                    }
                }
                $scope.isChange = true;
            }
        });
    }
    /**
     * 图片的拖拽
     */
    $scope.initDrag = function(){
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
        var drag2 = $(".drag-img")
        dragImg2 = new DragScale(drag2, drag2,option,'imageId2', $("#draggableBox2").width(), $("#draggableBox2").height());
        // 拖动
        dragImg2.drag(function(left,top,x,y){
            for (int = 0; int < $scope.codingPointsData.length; int++) {
                let obj=$scope.codingPointsArr[int];
                obj.top=obj.top+y-window.oldy;
                obj.left=obj.left+x-window.oldx;
            }
            $scope.rx2=$scope.rx2+x-window.oldx;
            $scope.ry2=$scope.ry2+y-window.oldy;
            window.oldy=y;
            window.oldx=x;
        })

        // 获取图片节点
        var photoShow = document.getElementById("draggableBox2");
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

    $scope.saveStandardCodingPoint = function(){
        var url = $scope.iicp_url+"/iicp/drawing/saveStandardPartCodings";

        var codings = [];
        //标准工件id
        for (let i = 0; i < $scope.codingPointsArr.length; i++) {
            var dataMap = {};
            //基于标准工件左上角的打码位置中心点X坐标毫米值
            dataMap.codeXPart = $scope.codingPointsArr[i].code_x_part*1;
            //基于标准工件左上角的打码位置中心点Y坐标毫米值
            dataMap.codeYPart =$scope.codingPointsArr[i].code_y_part*1;
            //打码角度，顺时针角度为正数，逆时针角度为负数，与工件长边平行为0°。
            dataMap.rotationAngle = $scope.codingPointsArr[i].rotation_angle*1;
            //打码框长度 单位mm
            dataMap.length = $scope.featureSizeL*1/$scope.partZoomFactor;
            //打码框宽度 单位mm
            dataMap.width = $scope.featureSizeW*1/$scope.partZoomFactor;
            codings.push(dataMap)
        }
        var dataMaps = {
            codings: codings,
            standardPartId: $scope.standardParts.id
        };
        commonService.post(url,dataMaps).success(function(data, status, headers, config) {
            var code = data.code;
            var msg = data.message;
            if(code == 0){
                commonService.showMes(msg);
            }else{
                commonService.showErrorMes(msg);
            }
            $scope.cancel();
        });
    }
    //旋转角度
    $scope.turn=function(type,angle_step,index){
        $scope.angle_step = angle_step;
        var re=/^\+?[0-9][0-9]*$/;
        if(!re.test($scope.angle_step)){
            commonService.showErrorMes("请输入"+$scope.rotation_angle_min+"至"+$scope.rotation_angle_max+"的数字！");
            return;
        }
        $scope.angle_step=Number($scope.angle_step)
        if ($scope.angle_step>$scope.rotation_angle_max||$scope.angle_step<$scope.rotation_angle_min){
            commonService.showErrorMes("请输入"+$scope.rotation_angle_min+"至"+$scope.rotation_angle_max+"的数字！");
            return;
        }
        if (type ==1) {
            if ($scope.codingPointsArr[index-1].rotation_angle + Number($scope.angle_step) > $scope.rotation_angle_max) {
                commonService.showErrorMes("旋转角度不能超过"+$scope.rotation_angle_max+"°");
                return;
            }
            $scope.codingPointsArr[index-1].rotation_angle = $scope.codingPointsArr[index-1].rotation_angle + $scope.angle_step;
            $scope.isChange = true;
        }else if (type ==2) {
            if ($scope.codingPointsArr[index-1].rotation_angle - $scope.angle_step <$scope.rotation_angle_min) {
                commonService.showErrorMes("旋转角度不能小于"+$scope.rotation_angle_min+"°");
                return;
            }
            $scope.codingPointsArr[index-1].rotation_angle = $scope.codingPointsArr[index-1].rotation_angle - $scope.angle_step;
            $scope.isChange = true;
        }else {
        }
    }

    $scope.initFeatureData();

    //显示或隐藏步进值
    $scope.showStepValue ="";
    $scope.showStep = function (inputId) {
        var element=$('#'+inputId);
        if(element.is(':hidden')){
            //如果 element 是隐藏的则显示 element 元素，否则隐藏
            element.show();　// 用的是 JQuery 提供的语法
        }else{
            element.hide(); // 用的是 JQuery 提供的语法
        }
    }

    //关闭
    $scope.cancel = function() {
        $modalInstance.close('');
    };


}]);