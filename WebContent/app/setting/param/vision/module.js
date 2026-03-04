angular.module('app')
	.controller('visionParamsCtrl', ['$scope', 'commonService','$timeout', function($scope, commonService, $timeout) {
		var isAdd = true;
		$scope.query = function() {
			commonService.post("params/getVisionParams.do").success(function(data, status, headers, config) {
				$scope.datas = data;
			});
			commonService.post("params/getParams/vision.do").success(function(data, status, headers, config) {
				$scope.paperPages = data;
			});
		};
		//保存相机参数
		$scope.saveCamera = function(data) {
			if (data.steel_material){
				if (data.exposure_time && /^[1-9]\d*$/.test(data.exposure_time)) {
					commonService.showConMes("你确定要保存吗？", function() {
						commonService.post("params/saveVisionCameraParams.do", data).success(function(data) {
							if (data.code === 0) {
								commonService.showMes("保存成功");
								window.location.reload();
							} else {
								commonService.showErrorMes(data.mes);
							}
						});
					});
				} else {
					commonService.showErrorMes("曝光时间必须为正整数！");
				}
			}else {
				commonService.showErrorMes("钢板材质不能为空，请重新输入。");
			}
		};
		//保存视觉接口参数
		$scope.save = function() {
			commonService.post("params/saveVisionParam.do", $scope.paperPages).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$scope.query();
				$rootScope.refreshCenterDate();
			});
		};
		$scope.delete = function(data) {
			commonService.showConMes("你确定删除吗？", function() {
				if (data.id === ''){
					$scope.query();
					isAdd = true;
				}else {
					commonService.post("params/deleteVisionParams.do", data).success(function(data, status, headers, config) {
						commonService.showMes("删除成功");
						window.location.reload();
					});
				}
			})
		};
		// 新增一行数据的方法

		$scope.addCameraConfig = function() {
			if (isAdd){
				var newRow = {
					id:'',
					steel_material: '',
					exposure_time: ''
				};
				$scope.datas.push(newRow);
				isAdd=false;
			}else {
				commonService.showErrorMes("请先将未保存的数据保存或删除。")
			}
		};
		$scope.query();
	}]);
