angular.module('app')
	.controller('quartzListCtrl', ['$scope', 'commonService', function($scope, commonService) {
		$scope.query = function() {
			var condition = $scope.queryCondition;
			var url = "quartz/query.do";
			commonService.post(url, condition).success(function(data, status, headers, config) {
				$scope.users = data;
			});
		};
		$scope.edit = function(id) {
			var url = 'app/system/quartz/edit.html';
			commonService.open(url, id, 'quartzEditCtrl', '', $scope.query);
		};
		$scope.remove = function(id,valid) {
//			if(valid=="Y"){
//				commonService.showErrorMes("当前任务为启用状态，请先禁用后删除！");
//				return;
//			}  
			commonService.showConMes("你确定删除吗？", function() {
				var url = "quartz/delete.do";
				commonService.post(url, id).success(function(data, status, headers, config) {
					$scope.query();
					commonService.showMes("删除成功！");
				});
			});
		};
		$scope.start = function(p) {
			var data = {};
			data.id = p.id;
			data.state = true;
			commonService.post("quartz/changeValidate.do", data).success(function(data, status, headers, config) {
				$scope.query();
			});
		};
		$scope.stop = function(p) {
			var data = {};
			data.id = p.id;
			data.state = false;
			commonService.post("quartz/changeValidate.do", data).success(function(data, status, headers, config) {
				$scope.query();
			});
		};
		$scope.query();
	}]).controller('quartzEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		$scope.title="新增定时任务";
		$scope.titlemark = 0;
		if(data!=undefined){
			$scope.title="修改定时任务";
			$scope.titlemark = 1;
		}
		$scope.load = function(id) {
			var url = "quartz/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.p = data;
			});
		};
		$scope.save = function() {
			var url = "quartz/save.do";
			commonService.post(url, $scope.p).success(function(data, status, headers, config) {
				$modalInstance.close(data);
				commonService.showMes("保存成功");
			});
		};
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		$scope.showInfo=function(){
			var url = 'app/system/quartz/info.html';
			commonService.open(url, null, 'quartzEditCtrl', '', angular.noop);
		}
		if(data) {
			$scope.load(data);
		}
	}]);