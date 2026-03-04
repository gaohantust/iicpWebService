 angular.module('app')
	.controller('interfaceParamsCtrl', ['$scope', 'commonService','$timeout', function($scope, commonService, $timeout) {
		$scope.dev = {};
		$scope.pro = {};
		$scope.production_environment = 1;
		$scope.query = function() {
			commonService.post("params/getInterfaceParams.do").success(function(data, status, headers, config) {
				$scope.datas = data.params;
				$scope.production_environment = data.production_environment;
				/*if(data.production_environment == 1){
					$scope.pro = {};
					$scope.dev = {"text-decoration": "line-through","color" : "red"};
				}else{
					$scope.pro = {"text-decoration": "line-through","color" : "red"};
					$scope.dev = {};
				}*/
				$timeout(function() {
					$scope.flag = $scope.datas[0].id; //当前选择的接口组ID
				},200);
			});
		};

		$scope.save = function(n) {
			commonService.post("params/saveInterfaceParams.do", $scope.datas[n].params).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				window.location.reload();
			});
		};

		$scope.updateStatus = function(d) {
			d.status = d.status==1?0:1;
			commonService.post("params/updateStatus.do", d).success(function(data, status, headers, config) {
				commonService.showMes("变更状态成功");
				$scope.query();
			});
		};

		$scope.query();
		$scope.remove = function(id,interfaceName) {
			commonService.showConMes("确定要删除【"+interfaceName+"】接口的重发记录吗？", function() {
				var url = "params/deleteByGroupId.do";
				commonService.post(url, id).success(function(data, status, headers, config) {
					$scope.query();
					commonService.showMes("删除成功！");
				});
			});
		}
	}]);