 angular.module('app')
	.controller('codeParamsCtrl', ['$scope', 'commonService','$rootScope', function($scope, commonService, $rootScope) {

		//配置哪些项只有“打码处理方式”在配置成3：为钢板工件配置打码位置 4：为标准工件配置打码位置两项时才显示
		$scope.temp = ['code_position_spacing','code_start_position','code_priority_direction','code_min_angle','code_max_angle'];

		$scope.query = function() {
			commonService.post("params/getParams/code.do").success(function(data, status, headers, config) {
				$scope.paperPages = data;
			});
		};

		$scope.save = function() {
			commonService.post("params/saveCodeParam.do", $scope.paperPages).success(function(data, status, headers, config) {
				commonService.showMes("保存成功");
				$scope.query();
				$rootScope.refreshCenterDate();
			});
		};
		$scope.query();

	}]);