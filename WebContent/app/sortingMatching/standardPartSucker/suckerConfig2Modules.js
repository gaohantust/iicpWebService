angular.module('app')
	.controller('suckerConfig2Ctrl', ['$scope','commonService','$timeout',function($scope,commonService,$timeout) {
		$scope.isShowCenter1PointStep = false;
		$scope.isShowCenter2PointStep = false;
		$scope.isShowAngle1Step = false;
		$scope.isShowAngle2Step = false;
		$scope.isChange = false;
		$scope.sucker1 = {};
		$scope.sucker2 = {};
		$scope.showPic = {};

		/**
		 * 拖动条
		 * @type {string}
		 */
		var slider = layui.slider;
		$scope.layuiSlider1 = function(){
			slider.render({
				elem:'#slide-sucker1',
				value: $scope.sucker1.screw, //初始值
				min: $scope.sucker1.min_screw, //最小值
				max: $scope.sucker1.max_screw, //最大值
				step: 1, //步长
				input: !$scope.sucker1.isHasScrew, //输入框
				theme: '#cb0d0d', //主题色
				disabled: $scope.sucker1.screw_distance ===-1, //禁用滑块,
				change: function(vals){
					$scope.sucker.isChange =  true;
					$scope.sucker1.screw = vals;
					$scope.getImageFromIICP(false);
					$scope.$apply();
				},
				setTips: function(value){ //自定义提示文本
					return value + 'mm';
				}
			});
			$scope.sucker1.isChange =  $scope.sucker1.screw != $scope.cur_standardPartSucker.screw_distance;
		}
		$scope.layuiSlider2 = function(){
			slider.render({
				elem:'#slide-sucker2',
				value: $scope.sucker2.screw, //初始值
				min: $scope.sucker2.min_screw, //最小值
				max: $scope.sucker2.max_screw, //最大值
				step: 1, //步长
				input: !$scope.sucker2.isHasScrew, //输入框
				theme: '#cb0d0d', //主题色
				disabled: $scope.sucker2.screw_distance ===-1, //禁用滑块,
				change: function(vals){
					$scope.sucker.isChange =  true;
					$scope.sucker2.screw = vals;
					$scope.getImageFromIICP(false);
					$scope.$apply();
				},
				setTips: function(value){ //自定义提示文本
					return value + 'mm';
				}
			});
			$scope.sucker2.isChange =  $scope.sucker2.screw != $scope.cur_standardPartSucker.screw_distance;
		}

		layui.use('slider', $scope.layuiSlider1);
		layui.use('slider', $scope.layuiSlider2);

		/**
		 * 图片的拖拽 已经 监听鼠标滑轮实现图片的放大缩小
		 */
		$scope.customWheelVal=10;
		$scope.initWheel = function(){
			console.log("333333333333333333333")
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

		$scope.getImageFromIICP = function(isFirstLoad){
			var params1 = $scope.sucker1.standard_part_id + "/" + $scope.sucker1.station_no ;
			if(!isFirstLoad) {
				params1 +=  "/" +$scope.sucker1.centreX + "," + $scope.sucker1.centreY + "," + $scope.sucker1.suckerAngle + "," + $scope.sucker1.screw + "," + $scope.sucker1.magnetic_grade + ",0,0/"
				+ $scope.sucker2.centreX + "," + $scope.sucker2.centreY + "," + $scope.sucker2.suckerAngle + "," + $scope.sucker2.screw + "," + $scope.sucker2.magnetic_grade + ",0,0"
			}
			$scope.image_path = window.sessionStorage.getItem("monitor_center_url")+"/iicp/cloud/image/51/"+params1+"?"+$scope.ts;
			$scope.drawingPic($scope.image_path);
		}

		$scope.drawingPic = function(image_path){
			var image = new Image();
			image.src=image_path;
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

		$scope.initData = function(){
			$scope.sucker1.centerPointStepValue = 10;
			$scope.sucker1.angleStepValue = 10;
			$scope.sucker1.station_no = $scope.cur_standardPartSucker[0].station_no;
			$scope.sucker1.standard_part_id = $scope.cur_standardPartSucker[0].standard_part_id;
			$scope.sucker1.sucker_id = $scope.cur_standardPartSucker[0].sucker_id;
			$scope.sucker1.centreX=($scope.cur_standardPartSucker[0].grab_x*1).toFixed(2);
			$scope.sucker1.centreY=($scope.cur_standardPartSucker[0].grab_y*1).toFixed(2);
			$scope.sucker1.centrePoint = $scope.sucker1.centreX + "," +$scope.sucker1.centreY;
			$scope.sucker1.grab_rotation_angle = $scope.cur_standardPartSucker[0].grab_rotation_angle;
			$scope.sucker1.screw_distance = $scope.cur_standardPartSucker[0].screw_distance;
			$scope.sucker1.magnetic_grade = $scope.cur_standardPartSucker[0].magnetic_grade;
			$scope.sucker1.suckerAngle = $scope.cur_standardPartSucker[0].grab_rotation_angle;

			$scope.sucker1.min_screw = $scope.cur_standardPartSucker[0].min_screw_length;
			$scope.sucker1.max_screw = $scope.cur_standardPartSucker[0].max_screw_length;
			$scope.sucker1.screw = $scope.cur_standardPartSucker[0].screw_distance;
			$scope.sucker1.max_rotation = $scope.cur_standardPartSucker[0].max_rotation;
			$scope.sucker1.min_rotation = $scope.cur_standardPartSucker[0].min_rotation;
			$scope.sucker1.magnetic_grade = $scope.cur_standardPartSucker[0].magnetic_grade;

			$scope.sucker2.centerPointStepValue = 10
			$scope.sucker2.angleStepValue = 10;
			$scope.sucker2.station_no = $scope.cur_standardPartSucker[1].station_no;
			$scope.sucker2.centreX=($scope.cur_standardPartSucker[1].grab_x*1).toFixed(2);
			$scope.sucker2.centreY=($scope.cur_standardPartSucker[1].grab_y*1).toFixed(2);
			$scope.sucker2.centrePoint = $scope.sucker2.centreX + "," +$scope.sucker2.centreY;
			$scope.sucker2.grab_rotation_angle = $scope.cur_standardPartSucker[1].grab_rotation_angle;
			$scope.sucker2.screw_distance = $scope.cur_standardPartSucker[1].screw_distance;
			$scope.sucker2.magnetic_grade = $scope.cur_standardPartSucker[1].magnetic_grade;
			$scope.sucker2.min_screw = $scope.cur_standardPartSucker[1].min_screw_length;
			$scope.sucker2.max_screw = $scope.cur_standardPartSucker[1].max_screw_length;
			$scope.sucker2.screw = $scope.cur_standardPartSucker[1].screw_distance;
			$scope.sucker2.max_rotation = $scope.cur_standardPartSucker[1].max_rotation;
			$scope.sucker2.min_rotation = $scope.cur_standardPartSucker[1].min_rotation;
			$scope.sucker2.magnetic_grade = $scope.cur_standardPartSucker[1].magnetic_grade;
			$scope.sucker2.suckerAngle = $scope.cur_standardPartSucker[1].grab_rotation_angle;
			$scope.ts = $scope.cur_standardPartSucker[1].ts;
			$scope.isChange = false;
			$scope.getImageFromIICP(true);
		}
		$scope.initData();

		$scope.changeCenterPoint1StepValue = function(){
			$scope.isShowCenterPoint1Step = !$scope.isShowCenterPoint1Step;
			console.log("$scope.isShowCenterPoint1Step",$scope.isShowCenterPoint1Step)
		}
		$scope.changeCenterPoint2StepValue = function(){
			$scope.isShowCenterPoint2Step = !$scope.isShowCenterPoint2Step;
		}
		$scope.changeCenterAngle1StepValue = function(){
			$scope.isShowAngle1Step = !$scope.isShowAngle1Step;
			console.log("$scope.isShowAngle1Step",$scope.isShowAngle1Step)
		}
		$scope.changeCenterAngle2StepValue = function(){
			$scope.isShowAngle2Step = !$scope.isShowAngle2Step;
		}

		$scope.changeCentrePoint = function(sucker){
			console.log("sucker",sucker);
			if(sucker == 1){
				var split = $scope.sucker1.centrePoint.split(',');
				if (split.length != 2){
					split = $scope.sucker1.centrePoint.split('，');
					if (split.length != 2){
						commonService.showErrorMes("坐标格式输入错误")
						$scope.sucker1.centrePoint = $scope.sucker1.centreX + "," +$scope.sucker1.centreY;
						return;
					}
				}
				$scope.sucker1.centreX = (split[0]*1).toFixed(2);
				$scope.sucker1.centreY = (split[1]*1).toFixed(2);
				$scope.sucker1.centrePoint = $scope.sucker1.centreX + "," +$scope.sucker1.centreY;
			}else if(sucker == 2){
				var split = $scope.sucker2.centrePoint.split(',');
				if (split.length != 2){
					split = $scope.sucker2.centrePoint.split('，');
					if (split.length != 2){
						commonService.showErrorMes("坐标格式输入错误")
						$scope.sucker2.centrePoint = $scope.sucker2.centreX + "," +$scope.sucker2.centreY;
						return;
					}
				}
				$scope.sucker2.centreX = (split[0]*1).toFixed(2);
				$scope.sucker2.centreY = (split[1]*1).toFixed(2);
				$scope.sucker2.centrePoint = $scope.sucker2.centreX + "," +$scope.sucker2.centreY;
			}

			$scope.getImageFromIICP(false);
			$scope.sucker.isChange = true;
		}

		$scope.suckerMoving = function (type) {
			$scope.sucker.isChange = true;
			if(type == 'left1'){
				$scope.sucker1.centreX=($scope.sucker1.centreX*1-$scope.sucker1.centerPointStepValue*1).toFixed(2);
			}else if(type == 'up1'){
				$scope.sucker1.centreY=($scope.sucker1.centreY*1-$scope.sucker1.centerPointStepValue*1).toFixed(2);
			}else if(type == 'down1'){
				$scope.sucker1.centreY=($scope.sucker1.centreY*1+$scope.sucker1.centerPointStepValue*1).toFixed(2);
			}else if(type == 'right1'){
				$scope.sucker1.centreX=($scope.sucker1.centreX*1+$scope.sucker1.centerPointStepValue*1).toFixed(2);
			}else if(type == 'left2'){
				$scope.sucker2.centreX=($scope.sucker2.centreX*1-$scope.sucker2.centerPointStepValue*1).toFixed(2);
			}else if(type == 'up2'){
				$scope.sucker2.centreY=($scope.sucker2.centreY*1-$scope.sucker2.centerPointStepValue*1).toFixed(2);
			}else if(type == 'down2'){
				$scope.sucker2.centreY=($scope.sucker2.centreY*1+$scope.sucker2.centerPointStepValue*1).toFixed(2);
			}else if(type == 'right2'){
				$scope.sucker2.centreX=($scope.sucker2.centreX*1+$scope.sucker2.centerPointStepValue*1).toFixed(2);
			}else if(type == 'turn_left1'){
				// $scope.sucker1.suckerAngle=$scope.sucker1.suckerAngle*1-$scope.sucker1.angleStepValue*1;
				// if($scope.sucker1.suckerAngle >= $scope.sucker1.max_rotation || $scope.sucker1.suckerAngle <= $scope.sucker.min_rotation){
				// 	$scope.sucker1.suckerAngle = $scope.sucker1.suckerAngle*1+$scope.sucker1.angleStepValue*1;
				// 	commonService.showErrorMes("超出可旋转角度")
				// 	return;
				// }

				let number = $scope.sucker1.suckerAngle*1 - $scope.sucker1.angleStepValue*1;
				if ($scope.sucker1.min_rotation<=number && number<=$scope.sucker1.max_rotation){
					$scope.sucker1.suckerAngle = number;
				}else {
					commonService.showErrorMes("端拾器旋转角度的范围只能在" +
						""+$scope.sucker1.min_rotation+"~"+$scope.sucker1.max_rotation+"之间")
				}


			}else if(type == 'turn_right1'){
				// $scope.sucker1.suckerAngle=$scope.sucker1.suckerAngle*1+$scope.sucker1.angleStepValue*1;
				// if($scope.sucker1.suckerAngle >= $scope.sucker1.max_rotation || $scope.sucker1.suckerAngle <= $scope.sucker1.min_rotation){
				// 	$scope.sucker1.suckerAngle = $scope.sucker1.suckerAngle*1-$scope.sucker1.angleStepValue*1;
				// 	commonService.showErrorMes("超出可旋转角度")
				// 	return;
				// }

				let number = $scope.sucker1.suckerAngle*1 + $scope.sucker1.angleStepValue*1;
				if ($scope.sucker1.min_rotation<=number && number<=$scope.sucker1.max_rotation){
					$scope.sucker1.suckerAngle = number;
				}else {
					commonService.showErrorMes("端拾器旋转角度的范围只能在" +
						""+$scope.sucker1.min_rotation+"~"+$scope.sucker1.max_rotation+"之间")
				}
			}else if(type == 'turn_left2'){

				let number = $scope.sucker2.suckerAngle*1 - $scope.sucker2.angleStepValue*1;
				if ($scope.sucker2.min_rotation<=number && number<=$scope.sucker2.max_rotation){
					$scope.sucker2.suckerAngle = number;
				}else {
					commonService.showErrorMes("端拾器旋转角度的范围只能在" +
						""+$scope.sucker2.min_rotation+"~"+$scope.sucker2.max_rotation+"之间")
				}

				// $scope.sucker2.suckerAngle=$scope.sucker2.suckerAngle*1-$scope.sucker2.angleStepValue*1;
				// if($scope.sucker2.suckerAngle > $scope.sucker2.max_rotation || $scope.sucker2.suckerAngle < $scope.sucker2.min_rotation){
				// 	$scope.sucker2.suckerAngle = $scope.sucker2.suckerAngle*1+$scope.sucker2.angleStepValue*1;
				// 	commonService.showErrorMes("超出可旋转角度")
				// 	return;
				// }
			}else if(type == 'turn_right2'){

				let number = $scope.sucker2.suckerAngle*1 + $scope.sucker2.angleStepValue*1;
				if ($scope.sucker2.min_rotation<=number && number<=$scope.sucker2.max_rotation){
					$scope.sucker2.suckerAngle = number;
				}else {
					commonService.showErrorMes("端拾器旋转角度的范围只能在" +
						""+$scope.sucker2.min_rotation+"~"+$scope.sucker2.max_rotation+"之间")
				}

				// $scope.sucker2.suckerAngle=$scope.sucker2.suckerAngle*1+$scope.sucker2.angleStepValue*1;
				// if($scope.sucker2.suckerAngle >= $scope.sucker2.max_rotation || $scope.sucker2.suckerAngle <= $scope.sucker2.min_rotation){
				// 	$scope.sucker2.suckerAngle = $scope.sucker2.suckerAngle*1-$scope.sucker2.angleStepValue*1;
				// 	commonService.showErrorMes("超出可旋转角度")
				// 	return;
				// }
			}
			$scope.sucker1.centrePoint = $scope.sucker1.centreX + "," +$scope.sucker1.centreY;
			$scope.sucker2.centrePoint = $scope.sucker2.centreX + "," +$scope.sucker2.centreY;
			$scope.getImageFromIICP(false);
			$scope.sucker.isChange = true;

		}

		$scope.resetButton = function(){
			$scope.initData();
			$scope.layuiSlider2();
			$scope.customWheelVal=10;
			dragImg2.scale(3,$scope.customWheelVal,function(x){})
			$scope.sucker.isChange = false;
		}


		// $scope.saveSucker = function () {
		// 	var suckerArray = [];
		// 	var sucker1 = {};
		// 	sucker1.grabX = $scope.sucker1.centreX*1;
		// 	sucker1.grabY = $scope.sucker1.centreY*1;
		// 	sucker1.grabAngle = $scope.sucker1.grab_rotation_angle*1;
		// 	sucker1.screwDistance = $scope.sucker1.screw_distance*1;
		// 	sucker1.grade = $scope.sucker1.magnetic_grade*1;
		// 	sucker1.grabAngleSlice1 = 0;
		// 	sucker1.grabAngleSlice2 = 0;
		// 	suckerArray.push(sucker1);
		// 	var sucker2 = {};
		// 	sucker2.grabX = $scope.sucker2.centreX*1;
		// 	sucker2.grabY = $scope.sucker2.centreY*1;
		// 	sucker2.grabAngle = $scope.sucker2.grab_rotation_angle*1;
		// 	sucker2.screwDistance = $scope.sucker2.screw_distance*1;
		// 	sucker2.grade = $scope.sucker2.magnetic_grade*1;
		// 	sucker2.grabAngleSlice1 = 0;
		// 	sucker2.grabAngleSlice2 = 0;
		// 	suckerArray.push(sucker2);
		// 	var param = {};
		// 	param.partModel = $scope.sucker1.standard_part_id;
		// 	param.stationNo =  $scope.sucker.station_no;
		// 	param.suckers = suckerArray;
		// 	var url = window.sessionStorage.getItem("monitor_center_url")+"/iicp/drawing/saveStandardPartSuckers";
		// 	commonService.post(url, param).success(function (data, status, headers, config) {
		// 		var code = data.code;
		// 		var msg = data.message;
		// 		if(code == 0){
		// 			$scope.saveCurrentSucker();
		// 			commonService.showMes(msg);
		// 		}else{
		// 			commonService.showErrorMes(msg);
		// 		}
		// 	});
		// }

		$scope.changeAngle1 = function(){
			$scope.sucker.isChange = true;
			console.log("$scope.sucker1.suckerAngle",$scope.sucker1.suckerAngle);
			//判断是否在允许角度内
			if($scope.sucker1.suckerAngle > $scope.sucker1.max_rotation || $scope.sucker1.suckerAngle < $scope.sucker1.min_rotation){
				$scope.sucker1.suckerAngle = $scope.cur_standardPartSucker.grab_rotation_angle;
				commonService.showErrorMes("超出可旋转角度")
				return;
			}

			$scope.getImageFromIICP(false);
		}
		$scope.changeAngle2 = function(){
			$scope.sucker.isChange = true;
			console.log("$scope.sucker2.suckerAngle",$scope.sucker2.suckerAngle);
			//判断是否在允许角度内
			if($scope.sucker2.suckerAngle > $scope.sucker2.max_rotation || $scope.sucker2.suckerAngle < $scope.sucker2.min_rotation){
				$scope.sucker2.suckerAngle = $scope.cur_standardPartSucker.grab_rotation_angle*1;
				commonService.showErrorMes("超出可旋转角度")
				return;
			}

			$scope.getImageFromIICP(false);
		}
		// $scope.saveCurrentSucker = function () {
		// 	$scope.cur_standardPartSucker.grab_x = $scope.sucker1.centreX*1;
		// 	$scope.cur_standardPartSucker.grab_y = $scope.sucker1.centreY*1;
		// 	$scope.cur_standardPartSucker.grab_rotation_angle = $scope.sucker1.suckerAngle*1;
		// 	$scope.cur_standardPartSucker.screw_distance = $scope.sucker1.screw*1;
		// 	$scope.cur_standardPartSucker.magnetic_grade = $scope.sucker1.magnetic_grade*1;
		//
		// 	$scope.cur_standardPartSucker.grab_x = $scope.sucker2.centreX*1;
		// 	$scope.cur_standardPartSucker.grab_y = $scope.sucker2.centreY*1;
		// 	$scope.cur_standardPartSucker.grab_rotation_angle = $scope.sucker2.suckerAngle*1;
		// 	$scope.cur_standardPartSucker.screw_distance = $scope.sucker2.screw*1;
		// 	$scope.cur_standardPartSucker.magnetic_grade = $scope.sucker2.magnetic_grade*1;
		// }

		$scope.saveSucker = function () {




			$scope.cur_standardPartSucker[0].grab_x = $scope.sucker1.centreX*1;
			$scope.cur_standardPartSucker[0].grab_y = $scope.sucker1.centreY*1;
			$scope.cur_standardPartSucker[0].grab_rotation_angle = $scope.sucker1.suckerAngle;
			$scope.cur_standardPartSucker[0].screw_distance = $scope.sucker1.screw*1;
			$scope.cur_standardPartSucker[0].magnetic_grade = $scope.sucker1.magnetic_grade;

			$scope.cur_standardPartSucker[1].grab_x = $scope.sucker2.centreX*1;
			$scope.cur_standardPartSucker[1].grab_y = $scope.sucker2.centreY*1;
			$scope.cur_standardPartSucker[1].grab_rotation_angle = $scope.sucker2.suckerAngle;
			$scope.cur_standardPartSucker[1].screw_distance = $scope.sucker2.screw*1;
			$scope.cur_standardPartSucker[1].magnetic_grade = $scope.sucker2.magnetic_grade;
			//{
			//     "partModel": "STC250E5-1-2-2",
			//     "stationNo": "A21000",
			//     "suckers": [
			//         {
			// "grabX": 1500.52,
			// "grabY": 71.3,
			// "grabAngle":0.0,
			// "screwDistance":0.0,
			// "grade":0,
			// "grabAngleSlice1":0.0,
			// "grabAngleSlice2":0.0 },
			//         {
			// "grabX": 6002.08,
			// "grabY": 231.3,
			// "grabAngle":0.0,
			// "screwDistance":0.0,
			// "grade":0,
			// "grabAngleSlice1":0.0,
			// "grabAngleSlice2":0.0 }
			//     ]
			// }


			var url = window.sessionStorage.getItem("monitor_center_url")+"/iicp/drawing/saveStandardPartSuckers";
			var requestData = {
				"partModel": $scope.standardPart.part_model,
				"stationNo": $scope.sucker1.station_no,
				"suckers": [
					{
						"grabX":$scope.sucker1.centreX*1,
						"grabY": $scope.sucker1.centreY*1,
						"grabAngle":$scope.sucker1.suckerAngle*1,
						"screwDistance":$scope.sucker1.screw*1,
						"grade":$scope.sucker1.magnetic_grade,
						"grabAngleSlice1":0.0,
						"grabAngleSlice2":0.0
					},
					{
						"grabX":$scope.sucker2.centreX*1,
						"grabY": $scope.sucker2.centreY*1,
						"grabAngle":$scope.sucker2.suckerAngle*1,
						"screwDistance":$scope.sucker2.screw*1,
						"grade":$scope.sucker2.magnetic_grade,
						"grabAngleSlice1":0.0,
						"grabAngleSlice2":0.0
					}
				]
			}
			console.log("标准工件磁吸配置保存请求参数",requestData);
			console.log("标准工件磁吸配置保存请求URL",url);
			commonService.post(url,requestData).success(function(data, status, headers, config) {
				console.log("标准工件磁吸配置保存返回参数",data);
				if (data.code===0){
					$scope.sucker.isChange = false;
					commonService.showMes(data.message);
					$scope.saveStandardPart()
				}else {
					commonService.showErrorMes(data.message);
				}
			});
		}
		$scope.saveStandardPart = function () {//将已配置标准工件端拾器标记保存到“标准工件属性表（STANDARD_PART_ATTRIBUTES）
			var url = "standardPartAttributes/saveStandardPart.do";
			console.log("$scope.sucker....",$scope.sucker)
			var params = {
				standard_part_id:$scope.sucker.sucker_info[0].standard_part_id
			}
			commonService.post(url,params).success(function(data, status, headers, config) {
			});
		}

	}])
