angular.module('app')//标准工件配置特征点
.controller('standardPartFeaturesCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout','Upload', function($scope, commonService, $modalInstance, data,$timeout,Upload) {
    var store = window.sessionStorage;
    $scope.standardParts = data;//标准工件信息
    $scope.iicp_url = store.getItem("monitor_center_url");
    /**
     * 以下是特征点配置相关
     */
        //缩放系数
    var zoomVal = 1;
    //特征点的相关信息
    $scope.featureInfo={}
    //x偏移量
    var xOffset =0;
    //y偏移量
    var yOffset =0;
    var deleteBtn = null;
    $scope.isChange = false;
    //特征点大小
    $scope.featureSizeL = 30;
    $scope.featureSizeW = 30;
    var font_size = 25;
    //特征点的信息列表
    $scope.featurePointsArr=[];
    $scope.featurePointsData=[];
    //初始值
    window.zoomVal=1;
    //滑轮放大缩小初始值
    $scope.customWheelVal=10;

    $scope.obj={};
    var dragImg2 = null;

    $scope.defaultOffset=10;//图片留边距离
    $scope.rx2=0;//拖动的x距离
    $scope.ry2=0;//拖动的y距离

    $scope.getRealX = function(x,xOffset){
        var realX = (x - xOffset + $scope.featureSizeW*zoomVal*window.zoomVal/2)/window.zoomVal/zoomVal;
        return realX.toFixed(2);
    }
    $scope.getRealY = function(y,yOffset){
        var realY = (y - yOffset + $scope.featureSizeL*zoomVal*window.zoomVal/2)/window.zoomVal/zoomVal;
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
            console.log(data);
            if (data.code===0){
                $scope.partZoomFactor=data.data.partZoomFactor;
                console.log("$scope.partZoomFactor",$scope.partZoomFactor);
                $scope.featureSizeL = $scope.featureSizeL*$scope.partZoomFactor;
                $scope.featureSizeW = $scope.featureSizeW*$scope.partZoomFactor;
            }
        })
    }
    $scope.getStandardPartScale();

    //初始化图片信息
    $scope.initFeatureData = function(){
        var url = "standardPartFeatures/initStandardPartFeatureData.do";
        commonService.post(url,$scope.standardParts.id).success(function(data, status, headers, config) {
            $scope.featurePointsData =data;
            $scope.image_path=$scope.iicp_url+"/iicp/cloud/image/11/"+$scope.standardParts.part_model+"?"+Date.now();
            var image = new Image();
            image.src=$scope.image_path;
            image.onload=function(){
                //外层div的大小
                var photoW = $("#draggableBox2").width();
                var photoH = $("#draggableBox2").height();
                //计算图片的缩放比例
                var zoomValH=photoH/image.height;
                var zoomValW=photoW/image.width;
                zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;
                var imageNewW = image.width*zoomVal;
                var imageNewH = image.height*zoomVal;
                //设置图片样式
                $("#imageId2").css("left",(photoW-imageNewW)/2);
                $("#imageId2").css("top",(photoH-imageNewH)/2);
                $("#imageId2").css("width",imageNewW);
                $("#imageId2").css("height",imageNewH);
                xOffset=$scope.getOffsetX($scope.defaultOffset*zoomVal);
                yOffset=$scope.getOffsetY($scope.defaultOffset*zoomVal);
                $scope.font_size = font_size*zoomVal;
                $scope.featurePointsArr =[];
                if ($scope.featurePointsData){
                    for (var int = 0; int < $scope.featurePointsData.length; int++) {
                        let feature= $scope.featurePointsData[int];
                        let obj ={};
                        obj.id=feature.id;
                        obj.showId="featureButton"+int;
                        obj.featureId=feature.standard_part_id;
                        obj.buttonHeight=$scope.featureSizeL*zoomVal*window.zoomVal;
                        obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
                        obj.left_top_x_part = feature.left_top_x_part;
                        obj.left_top_x_part_image = feature.left_top_x_part*$scope.partZoomFactor;
                        obj.left_top_y_part = feature.left_top_y_part;
                        obj.left_top_y_part_image = feature.left_top_y_part*$scope.partZoomFactor;
                        obj.font_size = $scope.font_size*window.zoomVal
                        obj.top=yOffset+obj.left_top_y_part_image*zoomVal*window.zoomVal- obj.buttonHeight/2;
                        obj.left=xOffset+obj.left_top_x_part_image*zoomVal*window.zoomVal- obj.buttonWidth/2;
                        obj.coordinate = obj.left_top_x_part.toFixed(2)+'，'+obj.left_top_y_part.toFixed(2);
                        $scope.featurePointsArr.push(obj);
                    }
                }
                $scope.initDrag();
                $scope.initDraggableBox();
                $scope.initDelete();
                $scope.$apply();
            }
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
            for (let int = 0; int < $scope.featurePointsArr.length; int++) {
                let obj=$scope.featurePointsArr[int];
                obj.buttonHeight=$scope.featureSizeL*zoomVal*window.zoomVal;
                obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
                obj.font_size = $scope.font_size*window.zoomVal
                obj.top=yOffset+obj.left_top_y_part_image*zoomVal*window.zoomVal- obj.buttonHeight/2 + $scope.ry2;
                obj.left=xOffset+obj.left_top_x_part_image*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.rx2;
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
            for (let int = 0; int < $scope.featurePointsArr.length; int++) {
                let obj=$scope.featurePointsArr[int];//还得减去图片缩放,每次缩放都差10左右
                obj.buttonHeight=$scope.featureSizeL*zoomVal*window.zoomVal;
                obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
                obj.font_size = $scope.font_size*window.zoomVal
                obj.top=yOffset+obj.left_top_y_part_image*zoomVal*window.zoomVal- obj.buttonHeight/2 + $scope.ry2;
                obj.left=xOffset+obj.left_top_x_part_image*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.rx2;
            }
        })
    }

    /**
     * 特征点点击
     * @param id
     * @returns {boolean}
     */
    $scope.clickButton=function(id){
        for (var i=0;i<$scope.featurePointsArr.length;i++){
            let featurePointsArrElement = $scope.featurePointsArr[i];
            $('#'+featurePointsArrElement.showId).removeClass("greenButton");
            $('#'+featurePointsArrElement.showId).addClass("dddButton");
        }
        $('#'+id).removeClass("dddButton");
        $('#'+id).addClass("greenButton");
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
                    for(let int = 0 ; int<$scope.featurePointsArr.length; int++){
                        const id = $scope.featurePointsArr[int].showId;
                        if(id ===btnId){
                            const x = $scope.featurePointsArr[int].left + $scope.featureSizeW*zoomVal*window.zoomVal;
                            const y = $scope.featurePointsArr[int].top + $scope.featureSizeL*zoomVal*window.zoomVal;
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
        commonService.showConMes("确认删除该特征点吗？", function() {
            var featureId = '';
            for (let int = 0; int <  $scope.featurePointsArr.length; int++) {
                let feature= $scope.featurePointsArr[int];
                if (feature.showId === deleteBtn.toElement.id) {
                    $scope.featurePointsArr.splice(int, 1);
                    featureId = feature.id;
                    break;
                }
            }
            for (let int = 0; int <  $scope.featurePointsData.length; int++) {
                let feature= $scope.featurePointsData[int];
                if (feature.id === featureId) {
                    $scope.featurePointsData.splice(int, 1);
                    break;
                }
            }
            for (let int = 0; int <  $scope.featurePointsArr.length; int++) {
                let feature= $scope.featurePointsArr[int];
                feature.showId = "featureButton"+int;
            }
            $timeout(function(){
                $scope.initDelete();
            },50)
            $scope.isChange = true;
        })
    }

    /**
     * 添加新的特征点
     */
    $scope.addButton=function(){
        let  width=   $("#draggableBox2").width();
        let  height=   $("#draggableBox2").height();

        xOffset=$scope.getOffsetX($scope.defaultOffset);
        yOffset=$scope.getOffsetY($scope.defaultOffset);

        let obj = {};
        if ($scope.featurePointsArr.length==0){
            obj.id = $scope.standardParts.part_model+"=F1";
        }else{
            obj.id = $scope.standardParts.part_model+"=F"+($scope.featurePointsArr.length+1);
        }
        obj.showId = "featureButton"+($scope.featurePointsArr.length+1);
        obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
        obj.buttonHeight=$scope.featureSizeL*zoomVal*window.zoomVal;
        obj.top=height/2-obj.buttonHeight/2;
        obj.left=width/2-obj.buttonWidth/2;
        obj.font_size = $scope.font_size*window.zoomVal
        obj.left_top_y_part_image = $scope.getRealY(obj.top-$scope.ry2,yOffset);
        obj.left_top_y_part = obj.left_top_y_part_image/$scope.partZoomFactor;
        obj.left_top_x_part_image = $scope.getRealX(obj.left-$scope.rx2,xOffset);
        obj.left_top_x_part = obj.left_top_x_part_image/$scope.partZoomFactor;
        obj.coordinate = obj.left_top_x_part+'，'+obj.left_top_y_part;

        if ($scope.featurePointsArr.length==0){
            $scope.featurePointsArr.push(obj);
            $scope.featurePointsData = []
            $scope.featurePointsData.push(obj);
        }else{
            $scope.featurePointsData.push(obj);
            $scope.featurePointsArr.push(obj);
        }
        $scope.initDelete();
        $scope.isChange = true;
    }

    /**
     * 特征点恢复
     */
    $scope.resetButton = function(){
        $scope.customWheelVal=10;
        $scope.featurePointsArr =[];
        dragImg2.scale(3,$scope.customWheelVal,function(x){
        })
        $scope.initFeatureData();
        $scope.isChange = false;
        $scope.ry2 = 0;
        $scope.rx2 = 0;
    }

    /**
     * 特征点拖拽框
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
                for(var int = 0 ;int<$scope.featurePointsArr.length;int++){
                    let showId = $scope.featurePointsArr[int].showId;
                    if(showId ===e.element[0].id){
                        $scope.featurePointsArr[int].left=featureX;
                        $scope.featurePointsArr[int].top=featureY;
                        $scope.featurePointsArr[int].left_top_y_part_image = $scope.getRealY(featureY-$scope.ry2,yOffset);
                        $scope.featurePointsArr[int].left_top_y_part = $scope.featurePointsArr[int].left_top_y_part_image/$scope.partZoomFactor;
                        $scope.featurePointsArr[int].left_top_x_part_image = $scope.getRealX(featureX-$scope.rx2,xOffset);
                        $scope.featurePointsArr[int].left_top_x_part = $scope.featurePointsArr[int].left_top_x_part_image/$scope.partZoomFactor;
                        $scope.featurePointsArr[int].coordinate = $scope.featurePointsArr[int].left_top_x_part+'，'+$scope.featurePointsArr[int].left_top_y_part;
                    }
                }
                $scope.isChange = true;
            }
        });
    }
    /**
     * 图片的拖拽 已经 监听鼠标滑轮实现图片的放大缩小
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
        $scope.originZoomlVal = dragImg2.params.zoomVal;
        // 拖动
        dragImg2.drag(function(left,top,x,y){
            for (int = 0; int < $scope.featurePointsArr.length; int++) {
                let obj=$scope.featurePointsArr[int];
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

    $scope.saveStandardFeaturePoint = function(){
        var featureArray = [];
        for (let i = 0; i < $scope.featurePointsArr.length; i++) {
            var feature = {};
            feature.leftTopXPart = $scope.featurePointsArr[i].left_top_x_part*1;
            feature.leftTopYPart =$scope.featurePointsArr[i].left_top_y_part*1;

            featureArray.push(feature)
        }

        var url = $scope.iicp_url+"/iicp/drawing/saveStandardPartFeatures";
        var params = {};
        params.features = featureArray;
        params.standardPartId = $scope.standardParts.id
        commonService.post(url,params).success(function(data, status, headers, config) {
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

    /**
     * 坐标更改
     * @param featurePoint
     */
    $scope.changePoint =function(featurePoint){
        var coordinate = featurePoint.coordinate;
        var split = coordinate.split('，');
        if (split.length<=1){
            // commonService.showErrorMes("坐标格式输入错误")
        }else{
            var left_top_x_part = parseFloat(split[0]);
            var left_top_y_part = parseFloat(split[1]);
            xOffset=$scope.getOffsetX($scope.defaultOffset*zoomVal);
            yOffset=$scope.getOffsetY($scope.defaultOffset*zoomVal);
            for (let int = 0; int < $scope.featurePointsArr.length; int++) {
                let obj=$scope.featurePointsArr[int];
                if (obj.showId === featurePoint.showId) {
                    obj.left_top_x_part = left_top_x_part;
                    obj.left_top_y_part = left_top_y_part;

                    obj.top= yOffset+obj.left_top_y_part*zoomVal*window.zoomVal- obj.buttonHeight/2 + $scope.ry2;
                    obj.left=xOffset+obj.left_top_x_part*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.rx2;
                }
            }
            $scope.isChange = true;
        }
    }

    $scope.initFeatureData();

    //关闭
    $scope.cancel = function() {
        $modalInstance.close('');
    };


}]);