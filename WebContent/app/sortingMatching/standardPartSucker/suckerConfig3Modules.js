angular.module('app').controller('suckerConfig3Ctrl', ['$scope','commonService','$timeout',function($scope,commonService,$timeout) {
		console.log("您已经进入了多抓多放的标准工件配磁页面")
		$scope.isShowCenterPointStep = false;
		$scope.isShowAngleStep = false;
		$scope.sucker = {};
		$scope.showPic = {};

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

		var slider = layui.slider;
		$scope.layuiSlider = function(){
			slider.render({
				elem:'#slide-sucker',
				value: $scope.sucker.screw, //初始值
				min: $scope.sucker.min_screw, //最小值
				max: $scope.sucker.max_screw, //最大值
				step: 1, //步长
				input: !$scope.sucker.isHasScrew, //输入框
				theme: '#cb0d0d', //主题色
				disabled:$scope.sucker.isHasScrew,
				change: function(vals){
					$scope.sucker.isChange =  true;
					$scope.sucker.screw = vals;
					$scope.getImageFromIICP(false);
					$scope.$apply();
				},
				setTips: function(value){ //自定义提示文本
					return value + 'mm';
				}
			});
			$scope.sucker.isChange =  $scope.sucker.screw != $scope.cur_standardPartSucker[0].screw_distance;
		}
		layui.use('slider', $scope.layuiSlider);

		$scope.drawingPic = function(){
			var image = new Image();
			image.src=$scope.sucker.image_path;
			image.onload=function(){
				//图片的大小
				$scope.showPic.imageHeight = image.height;
				$scope.showPic.imageWidth = image.width;
				//外层div的大小
				var photoW = $("#image_div_id").width();
				console.log("photoW",photoW);
				var photoH = $("#image_div_id").height();
				console.log("photoH",photoH);

				//计算图片的缩放比例
				var zoomValH=photoH/$scope.showPic.imageHeight;
				console.log("zoomValH",zoomValH);

				var zoomValW=photoW/$scope.showPic.imageWidth ;
				console.log("zoomValW",zoomValW);
				var zoomVal=zoomValH<zoomValW?zoomValH:zoomValW;
				console.log("zoomVal",zoomVal);
				var imageNewW = $scope.showPic.imageWidth*zoomVal;
				console.log("imageNewW",imageNewW);
				var imageNewH = $scope.showPic.imageHeight*zoomVal;
				console.log("imageNewH",imageNewH);

				//设置图片样式
				$("#imageId").css("left",(photoW-imageNewW)/2);
				$("#imageId").css("top",(photoH-imageNewH)/2);
				$("#imageId").css("width",imageNewW);
				$("#imageId").css("height",imageNewH);
				$scope.$apply();
			}
		}

		$scope.getImageFromIICP = function(isFirstLoad){
			if("" != $scope.sucker.station_no){
				var station_no = $scope.sucker.station_no.split("-")
				$scope.sucker.station_no=station_no[0]
			}
			var params = $scope.sucker.standard_part_id + "/" + $scope.sucker.station_no;
			if(!isFirstLoad){
				params += "/" + $scope.sucker.centreX +","+$scope.sucker.centreY +"," +$scope.sucker.suckerAngle + "," + $scope.sucker.screw +","+$scope.sucker.magnetic_grade+",0,0";
			}
			$scope.sucker.image_path = window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/51/"+params+"/suckerArea"+$scope.sub_sucker_sort_number;
			$scope.drawingPic();
		}
		$scope.initData = function(){
			$scope.sucker.centerPointStepValue = 10;
			$scope.sucker.angleStepValue = 10;

			$scope.sucker.station_no = $scope.cur_standardPartSucker[0].station_no;
			$scope.sucker.standard_part_id = $scope.cur_standardPartSucker[0].standard_part_id;
			$scope.sucker.sucker_id = $scope.cur_standardPartSucker[0].sucker_id;
			$scope.sucker.centreX=($scope.cur_standardPartSucker[0].grab_x*1).toFixed(2);
			$scope.sucker.centreY=($scope.cur_standardPartSucker[0].grab_y*1).toFixed(2);
			$scope.sucker.suckerAngle = $scope.cur_standardPartSucker[0].grab_rotation_angle;
			$scope.sucker.min_screw = $scope.cur_standardPartSucker[0].min_screw_length;
			$scope.sucker.max_screw = $scope.cur_standardPartSucker[0].max_screw_length;
			$scope.sucker.screw = $scope.cur_standardPartSucker[0].screw_distance;
			$scope.sucker.max_rotation = $scope.cur_standardPartSucker[0].max_rotation;
			$scope.sucker.min_rotation = $scope.cur_standardPartSucker[0].min_rotation;
			$scope.sucker.magnetic_grade = $scope.cur_standardPartSucker[0].magnetic_grade;
			$scope.sub_sucker_sort_number = $scope.cur_standardPartSucker[0].sub_sucker_sort_number;
			$scope.sucker.centrePoint = $scope.sucker.centreX + "," +$scope.sucker.centreY;
			$scope.sucker.isHasScrew = $scope.sucker.screw === -1;
			$scope.sucker.isChange = false;
			$scope.ts = $scope.cur_standardPartSucker[0].ts;
			$scope.getImageFromIICP(true);
		}
		$scope.initData();

		$scope.changeCenterPointStepValue = function(){
			$scope.isShowCenterPointStep = !$scope.isShowCenterPointStep;
		}
		$scope.changeAngleStepValue = function () {
			$scope.isShowAngleStep = !$scope.isShowAngleStep;
		}
		$scope.changeCentrePoint = function(){
			var split = $scope.sucker.centrePoint.split(',');
			if (split.length != 2){
				split = $scope.sucker.centrePoint.split('，');
				if (split.length != 2){
					commonService.showErrorMes("坐标格式输入错误")
					$scope.sucker.centrePoint = $scope.sucker.centreX + "," +$scope.sucker.centreY;
					return;
				}
			}
			$scope.sucker.centreX = (split[0]*1).toFixed(2);
			$scope.sucker.centreY = (split[1]*1).toFixed(2);
			$scope.sucker.centrePoint = $scope.sucker.centreX + "," +$scope.sucker.centreY;
			$scope.getImageFromIICP(false);
			$scope.sucker.isChange = true;

		}
		$scope.changeAngle = function(){
			$scope.sucker.isChange = true;
			//判断是否在允许角度内
			if($scope.sucker.suckerAngle > $scope.sucker.max_rotation || $scope.sucker.suckerAngle < $scope.sucker.min_rotation){
				$scope.sucker.suckerAngle = $scope.cur_standardPartSucker[0].grab_rotation_angle*1;
				commonService.showErrorMes("超出可旋转角度")
				return;
			}
			$scope.getImageFromIICP(false);
		}
		$scope.suckerMoving = function (type) {
			$scope.sucker.isChange = true;
			if(type == 'left'){
				$scope.sucker.centreX=($scope.sucker.centreX*1-$scope.sucker.centerPointStepValue*1).toFixed(2);
			}else if(type == 'up'){
				$scope.sucker.centreY=($scope.sucker.centreY*1-$scope.sucker.centerPointStepValue*1).toFixed(2);
			}else if(type == 'down'){
				$scope.sucker.centreY=($scope.sucker.centreY*1+$scope.sucker.centerPointStepValue*1).toFixed(2);
			}else if(type == 'right'){
				$scope.sucker.centreX=($scope.sucker.centreX*1+$scope.sucker.centerPointStepValue*1).toFixed(2);
			}else if(type == 'turn_left'){
				let number = $scope.sucker.suckerAngle*1 - $scope.sucker.angleStepValue*1;
				console.log("number".number);
				if ($scope.sucker.min_rotation<=number && number<=$scope.sucker.max_rotation){
					$scope.sucker.suckerAngle = number;
				}else {
					$scope.sucker.suckerAngle = 0;
					commonService.showErrorMes("端拾器旋转角度的范围只能在" +
						""+$scope.sucker.min_rotation+"~"+$scope.sucker.max_rotation+"之间")
				}

			}else if(type == 'turn_right'){
				let number = $scope.sucker.suckerAngle*1 + $scope.sucker.angleStepValue*1;
				console.log("number".number);
				if ($scope.sucker.min_rotation<=number && number<=$scope.sucker.max_rotation){
					$scope.sucker.suckerAngle = number;
				}else {
					$scope.sucker.suckerAngle = 0;
					commonService.showErrorMes("端拾器旋转角度的范围只能在" + ""+$scope.sucker.min_rotation+"~"+$scope.sucker.max_rotation+"之间")
				}
			}
			$scope.sucker.centrePoint = $scope.sucker.centreX + "," +$scope.sucker.centreY;
			$scope.getImageFromIICP(false);
		}

		$scope.resetButton = function(){
			$scope.initData();
			$scope.layuiSlider();
			$scope.customWheelVal=10;
			dragImg2.scale(3,$scope.customWheelVal,function(x){})
			$scope.sucker.isChange = false;
		}

		//关闭
		$scope.cancel = function () {
			$modalInstance.close('');
		};
	}])
