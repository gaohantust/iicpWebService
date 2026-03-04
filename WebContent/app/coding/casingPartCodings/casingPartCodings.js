angular.module('app')
.controller('casingPartCodingsCtrl', ['$scope', 'commonService', '$modalInstance', 'data','$timeout','Upload', function($scope, commonService, $modalInstance, data,$timeout,Upload) {
    var store = window.sessionStorage;
    $scope.casingPart = data;
    console.log("$scope.casingPart",$scope.casingPart)
    $scope.iicp_url = store.getItem("monitor_center_url");
    $scope.casingPart_image_url = '/iicp/cloud/image/21/'
    $scope.casingPart = data;//套料图工件信息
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
    //特征点大小
    $scope.featureSizeW=50;
    $scope.featureSizeL=50;
    //特征点 id
    $scope.dragId = '';
    //特征点的信息列表
    $scope.featurePointsArr=[];
    $scope.featurePointsData=[];
    //特征点初始索引
    $scope.maxIndex=1;
    //初始值
    window.zoomVal=1;
    //滑轮放大缩小初始值
    $scope.customWheelVal=10;
    //var dragImg2
    var dragImg2 = null;


    $scope.margin=10;//图片留边距离
    $scope.rx2=0;//拖动的x距离
    $scope.ry2=0;//拖动的y距离

    $scope.getRealX = function(x,xOffset){

        var realX = (x - xOffset + $scope.featureSizeL*zoomVal*window.zoomVal/2)/window.zoomVal/zoomVal;
        return realX;
    }
    $scope.getRealY = function(y,yOffset){
        var realY = (y - yOffset + $scope.featureSizeW*zoomVal*window.zoomVal/2)/window.zoomVal/zoomVal;
        return realY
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
    $scope.changePointFixed = function(number,fixed){
        var roundedNumber = number.toFixed(fixed);
        var roundedNumberAsNumber = parseFloat(roundedNumber)
        return roundedNumberAsNumber;
    }

    //初始化图片信息
    $scope.initFeatureData = function(flag){
        $scope.image_path=$scope.iicp_url+$scope.casingPart_image_url+$scope.casingPart.casing_model+'/'+$scope.casingPart.sort_number+'/'+$scope.casingPart.part_model;
        var url = "casingPartCodings/initCasingPartCodingData.do";
        commonService.post(url,$scope.casingPart.id).success(function(data, status, headers, config) {
            $scope.featurePointsData =data;
            console.log("$scope.codePointsData",data);
            // $scope.image_path="http://192.168.1.2:9999/iicp/cloud/image/21/J201224HG704A05-v2/3/STC250E5-1-1-1";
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
                xOffset=$scope.getOffsetX($scope.margin*zoomVal);
                yOffset=$scope.getOffsetY($scope.margin*zoomVal);
                console.log("xOffset",xOffset);
                console.log("yOffset",yOffset);

                $scope.rx2=0;
                $scope.ry2=0;
                console.log("$scope.rx2",$scope.rx2);
                console.log("$scope.ry2",$scope.ry2);
                $scope.featurePointsArr =[];

                if ($scope.featurePointsData){
                    for (var int = 0; int < $scope.featurePointsData.length; int++) {
                        let feature= $scope.featurePointsData[int];
                        let obj ={};
                        obj.id="button_"+int;
                        obj.featureId=feature.id;
                        obj.rotation_angle=feature.rotation_angle;
                        $scope.featureSizeW = feature.width;
                        $scope.featureSizeL = feature.length;
                        obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
                        obj.buttonLength=$scope.featureSizeL*zoomVal*window.zoomVal;
                        obj.top=$scope.ry2+yOffset+(feature.code_y_part*zoomVal*window.zoomVal)-$scope.featureSizeW*zoomVal*window.zoomVal/2;
                        obj.left=$scope.rx2+xOffset+(feature.code_x_part*zoomVal*window.zoomVal)-$scope.featureSizeL*zoomVal*window.zoomVal/2;
                        obj.code_y_steel = $scope.changePointFixed(feature.code_y_steel,2);
                        obj.code_y_part = $scope.changePointFixed(feature.code_y_part,2)
                        obj.code_x_steel = $scope.changePointFixed(feature.code_x_steel,2);
                        obj.code_x_part= $scope.changePointFixed(feature.code_x_part,2);
                        console.log("feature",feature);
                        console.log("zoomVal",zoomVal);
                        console.log("window.zoomVal",window.zoomVal);
                        console.log("obj.buttonHeight",$scope.featureSizeW*zoomVal*window.zoomVal);
                        console.log("obj.buttonWidth",$scope.featureSizeL*zoomVal*window.zoomVal);
                        $scope.featurePointsArr.push(obj);
                    }
                }
                $scope.showPoint();

                if (1 ===flag){

                    $scope.initDrag();
                }
                $scope.initDraggableBox();
                $scope.initDelete();
                $scope.$apply();
                console.log("featurePointsArr",$scope.featurePointsArr);

            }
        });
    }

    /**
     * 特征点点击
     * @param id
     * @returns {boolean}
     */
    $scope.clickButton=function(id){
        $scope.dragId=id;
        for (var i=0;i<$scope.featurePointsArr.length;i++){
            let featurePointsArrElement = $scope.featurePointsArr[i];
            $('#'+featurePointsArrElement.id).removeClass("greenButton");
            $('#'+featurePointsArrElement.id).addClass("dddButton");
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
                    for(let int = 0 ; int<$scope.featurePointsArr.length; int++){
                        const id = $scope.featurePointsArr[int].id;
                        if(id ===btnId){
                            const x = $scope.featurePointsArr[int].left + $scope.featureSizeL;
                            const y = $scope.featurePointsArr[int].top + $scope.featureSizeW;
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
                if (feature.id === deleteBtn.toElement.id) {
                    $scope.featurePointsArr.splice(int, 1);
                    featureId = feature.featureId;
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
                feature.id = "button_"+int;
            }
            $("#saveBtn").removeClass("disabled");
            $timeout(function(){
                $scope.initDelete();
            },50)
        })

    }

    /**
     * 特征点选中改变颜色
     */
    $scope.changeColor=function(){
        if ($scope.dragId !=="" ){
            for (var i=0;i<$scope.featurePointsArr.length;i++){
                $("#"+i).removeClass("greenButton");
                $("#"+i).addClass("dddButton");
            }
            $scope.dragId="";
        }
    }
    /**
     * 添加新的特征点
     */
    $scope.addButton=function(){
        let  width=   $("#draggableBox2").width();
        let  height=   $("#draggableBox2").height();

        xOffset=$scope.getOffsetX($scope.margin);
        yOffset=$scope.getOffsetY($scope.margin);

        $scope.maxIndex=$scope.maxIndex+1;
        let obj = {};
        obj.id="button_"+$scope.featurePointsArr.length;
        obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
        obj.buttonLength=$scope.featureSizeL*zoomVal*window.zoomVal;
        obj.top=height/2-obj.buttonWidth/2;
        obj.left=width/2-obj.buttonWidth/2;
        obj.code_y_part = $scope.changePointFixed($scope.getRealY(obj.top-$scope.ry2,yOffset),2);
        obj.code_x_part = $scope.changePointFixed($scope.getRealX(obj.left-$scope.rx2,xOffset),2);
        obj.code_x_steel=$scope.changePointFixed(obj.code_x_part*1+$scope.casingPart.left_top_x*1,2);
        obj.code_y_steel=$scope.changePointFixed(obj.code_y_part*1+$scope.casingPart.left_top_y*1,2);
        obj.rotation_angle=0;
        $scope.featurePointsArr.push(obj);
        $scope.showPoint();
        $("#saveBtn").removeClass("disabled");
        $scope.initDelete();
    }
    /**
     * 特征点恢复
     */
    $scope.resetButton = function(){

        $scope.featurePointsArr =[];
        $scope.customWheelVal=10;
        dragImg2.scale(3,$scope.customWheelVal,function(x){
        })
        $scope.initFeatureData(0);
        $("#saveBtn").addClass("disabled");
    }


    /**
     * 特征点拖拽框
     */
    $scope.initDraggableBox=function(){
        var maxleft = $("#draggableBox2").width()-$scope.featureSizeL;
        var maxTop = $("#draggableBox2").height()-$scope.featureSizeW;
        $('#draggableBox2').draggable({
            container: '#draggableBox2',
            selector: '.btn-draggable', // 可拖动元素选择器
            mouseButton:'left',
            before: function(e) {
                //$dragLog.prepend(count++ + ': ' + '[开始] 拖动...\n');
            },
            drag: function(e) {
                if(e.pos.top<0){
                    kuai=e;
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
                xOffset=$scope.getOffsetX($scope.margin*zoomVal);
                yOffset=$scope.getOffsetY($scope.margin*zoomVal);
                for(var int = 0 ;int<$scope.featurePointsArr.length;int++){
                    let showId = $scope.featurePointsArr[int].id;
                    if(showId ===e.element[0].id){
                        $scope.featurePointsArr[int].left=featureX;
                        $scope.featurePointsArr[int].top=featureY;
                    }
                }

                $scope.showPoint();
                $("#saveBtn").removeClass("disabled");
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
            let int;
            $scope.rx2=$scope.rx2+x-window.oldx;
            $scope.ry2=$scope.ry2+y-window.oldy;
            for (int = 0; int < $scope.featurePointsArr.length; int++) {
                let obj=$scope.featurePointsArr[int];
                obj.top=obj.top+y-window.oldy;
                obj.left=obj.left+x-window.oldx;
            }
            $scope.showPoint();

            window.oldx=x;
            window.oldy=y;
            for (var i=0;i<$scope.featurePointsArr.length;i++){
                let featurePointsArrElement = $scope.featurePointsArr[i];
                $('#'+featurePointsArrElement.id).removeClass("greenButton");
                $('#'+featurePointsArrElement.id).addClass("dddButton");
            }
            // $("#saveBtn").removeClass("disabled");
            $scope.dragId="";
        })
        // 放大
        $scope.bigZoom=function() {
            if($scope.customWheelVal===''||isNaN(parseFloat($scope.customWheelVal))){
                commonService.showErrorMes("放大未成功，每次调整值请填写正确");
                return ;
            }
            dragImg2.scale(1,$scope.customWheelVal,function(x){
                xOffset=$scope.getOffsetX($scope.margin*zoomVal);
                yOffset=$scope.getOffsetY($scope.margin*zoomVal);
                for (let int = 0; int < $scope.featurePointsArr.length; int++) {
                    let obj=$scope.featurePointsArr[int];//还得减去图片缩放,每次缩放都差10左右
                    obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
                    obj.buttonLength=$scope.featureSizeL*zoomVal*window.zoomVal;

                    obj.top=yOffset+obj.code_y_part*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.ry2;
                    obj.left=xOffset+obj.code_x_part*zoomVal*window.zoomVal- obj.buttonLength/2 + $scope.rx2;
                }
                $scope.showPoint();
            })
            for (let i=0;i<$scope.featurePointsArr.length;i++){
                $("#button_"+i).removeClass("greenButton");
                $("#button_"+i).addClass("dddButton");
            }
            $scope.dragId="";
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
                xOffset=$scope.getOffsetX($scope.margin*zoomVal);
                yOffset=$scope.getOffsetY($scope.margin*zoomVal);
                for (let int = 0; int < $scope.featurePointsArr.length; int++) {
                    let obj=$scope.featurePointsArr[int];
                    obj.buttonWidth=$scope.featureSizeW*zoomVal*window.zoomVal;
                    obj.buttonLength=$scope.featureSizeL*zoomVal*window.zoomVal;
                    obj.top=yOffset+obj.code_y_part*zoomVal*window.zoomVal- obj.buttonWidth/2 + $scope.ry2;
                    obj.left=xOffset+obj.code_x_part*zoomVal*window.zoomVal- obj.buttonLength/2 + $scope.rx2;
                }
                $scope.showPoint();

            })
            for (let i=0;i<$scope.featurePointsArr.length;i++){
                $("#button_"+i).removeClass("greenButton");
                $("#button_"+i).addClass("dddButton");
            }
            $scope.dragId="";
        }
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

    $scope.saveFeaturePoint = function(){
        var url = $scope.iicp_url+"/iicp/drawing/saveCasingPartCodings";
        var features = [];
        for (let int = 0; int < $scope.featurePointsArr.length; int++) {
            let feature= $scope.featurePointsArr[int];
            let obj ={};
            console.log("feature",feature);
            obj.codeXPart = feature.code_x_part*1;
            obj.codeYPart= feature.code_y_part*1;
            obj.rotationAngle= feature.rotation_angle*1;
            for (var k = 0; k < $scope.featurePointsData.length; k++) {
                let featuredata= $scope.featurePointsData[k];
                if(featuredata.id==feature.id){
                    obj.length= featuredata.length*1;
                    obj.width= featuredata.width*1;
                    break;
                }
                obj.length= featuredata.length*1;
                obj.width= featuredata.width*1;
            }
            features.push(obj)
        };
        const dataMap = {
            "casingPartId": $scope.casingPart.id,
            "codings": features
        };
        console.log("打码点保存请求url",url);
        console.log("打码点保存请求Data",dataMap);
        commonService.post(url,dataMap).success(function(data, status, headers, config) {
            console.log("打码点保存返回Data",data);
            if (data.code==0){
                commonService.showMes(data.message)
                $scope.resetButton()
            }else {
                commonService.showErrorMes(data.message)
                $scope.resetButton()
            }

        });

    }



    /**
     * 坐标更改
     * @param featurePoint
     */
    $scope.changePoint =function(featurePoint){
        var coordinate = featurePoint.coordinate;
        var split = coordinate.split('，');
        $scope.showPoint();
        if (split.length<=1){
            // commonService.showErrorMes("坐标格式输入错误")
        }else{
            for (var int = 0; int <  $scope.featurePointsArr.length; int++) {
                let feature= $scope.featurePointsArr[int];
                if (feature.id === featurePoint.id) {
                    let oldCoordinate= $scope.featurePointsArr[int].coordinate;
                    let newCoordinate = parseFloat(split[0])+'，'+parseFloat(split[1]);

                    console.log("oldCoordinate",oldCoordinate)
                    console.log("newCoordinate",newCoordinate)
                    console.log("oldCoordinate==newCoordinate",oldCoordinate==newCoordinate)
                    if (oldCoordinate!=newCoordinate){
                        $scope.featurePointsArr[int].coordinate = newCoordinate;
                        $("#saveBtn").removeClass("disabled");
                        $scope.showImagePoint(int)
                    }
                    break;
                }
            }
        }



    }

    $scope.initFeatureData(1);
    /**
     * 坐标显示
     */
    $scope.showPoint = function(){
        for(let int = 0 ; int<$scope.featurePointsArr.length; int++){
            xOffset=$scope.getOffsetX($scope.margin*zoomVal);
            yOffset=$scope.getOffsetY($scope.margin*zoomVal);
            let featurePoint = $scope.featurePointsArr[int];

            console.log("featurePoint.left",featurePoint.left);
            console.log("featurePoint.top",featurePoint.top);
            console.log("xOffset",xOffset);
            console.log("yOffset",yOffset);
            let code_x_part_new = $scope.getRealX(featurePoint.left-$scope.rx2,xOffset)
            let code_y_part_new =  $scope.getRealY(featurePoint.top-$scope.ry2,yOffset)
            console.log("code_x_part_new",code_x_part_new);
            console.log("code_y_part_new",code_y_part_new);
            let leftTopXPart = featurePoint.code_x_part;
            let leftTopYPart = featurePoint.code_y_part;
            console.log("leftTopXPart",leftTopXPart);
            console.log("leftTopYPart",leftTopYPart);
            let leftTopXSteel= featurePoint.code_x_steel;
            let leftTopYSteel = featurePoint.code_y_steel;
            console.log("leftTopXSteel",leftTopXSteel);
            console.log("leftTopYSteel",leftTopYSteel);
            let offsetX = leftTopXPart-code_x_part_new;
            let offsetY = leftTopYPart-code_y_part_new;
            console.log("offsetX",offsetX);
            console.log("offsetY",offsetY);
            $scope.featurePointsArr[int].code_y_steel = $scope.changePointFixed((leftTopYSteel-offsetY),2)
            $scope.featurePointsArr[int].code_y_part = $scope.changePointFixed(code_y_part_new,2);
            $scope.featurePointsArr[int].code_x_steel = $scope.changePointFixed((leftTopXSteel-offsetX),2);
            $scope.featurePointsArr[int].code_x_part= $scope.changePointFixed(code_x_part_new,2);
            $scope.featurePointsArr[int].coordinate = $scope.featurePointsArr[int].code_x_steel.toFixed(2)+'，'+$scope.featurePointsArr[int].code_y_steel.toFixed(2);
        }
    }
    /**
     * 图片特征点显示
     */
    $scope.showImagePoint = function(int){
        let featurePoint = $scope.featurePointsArr[int];
        let coordinate = featurePoint.coordinate;
        let split = coordinate.split('，');
        let leftTopXSteel = parseFloat(split[0]);
        $scope.featurePointsArr[int].code_x_steel = leftTopXSteel;
        let leftTopYSteel = parseFloat(split[1]);
        $scope.featurePointsArr[int].code_y_steel = leftTopYSteel;
        console.log("$scope.featurePointsArr[int].code_y_steel",$scope.featurePointsArr[int].code_y_steel);
        console.log("$scope.featurePointsArr[int].code_x_steel",$scope.featurePointsArr[int].code_x_steel);
        let leftTopPartYNew = leftTopYSteel-$scope.casingPart.left_top_y;
        $scope.featurePointsArr[int].code_y_part = leftTopPartYNew;
        let leftTopPartXNew = leftTopXSteel-$scope.casingPart.left_top_x;
        $scope.featurePointsArr[int].code_x_part = leftTopPartXNew;
        console.log("leftTopPartYNew",leftTopPartYNew);
        console.log("leftTopPartXNew",leftTopPartXNew);
        xOffset=$scope.getOffsetX($scope.margin*zoomVal);
        yOffset=$scope.getOffsetY($scope.margin*zoomVal);
        $scope.featurePointsArr[int].left= (leftTopPartXNew*window.zoomVal*zoomVal)-($scope.featureSizeL*zoomVal*window.zoomVal/2)+ xOffset+$scope.rx2;
        console.log("leftTopPartYNew",leftTopPartYNew);
        $scope.featurePointsArr[int].top= (leftTopPartYNew*window.zoomVal*zoomVal)-($scope.featureSizeW*zoomVal*window.zoomVal/2)+ yOffset+$scope.ry2;
        console.log("leftTopPartXNew",leftTopPartXNew);

        $scope.showPoint();
    }

    //关闭
    $scope.cancel = function() {
        $modalInstance.close('');
    };

}]);