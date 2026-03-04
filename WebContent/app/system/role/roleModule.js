angular.module('app')
	.controller('roleListCtrl', ['$scope', 'commonService', function($scope, commonService) {
		$scope.query = function() {
			var condition = $scope.queryCondition;
			var url = "role/query.do";
			commonService.post(url, condition).success(function(data, status, headers, config) {
				$scope.page = data;
			});
		};
		$scope.edit = function(id) {
			var url = 'app/system/role/edit.html';
			commonService.open(url, id, 'roleEditCtrl', '', $scope.query);
		};
		$scope.auth = function(id) {
			var url = 'app/system/auth/assAuth.html';
			commonService.open(url, id, 'assAuthCtrl', 'sm');
		};
		$scope.remove = function(id) {
			commonService.post("role/getRoleAuthority.do", id).success(function(data, status, headers, config) {
				if(data>0){
					commonService.showErrorMes("当前角色已分配权限，不能删除！");
					return;
				}else{
					commonService.post("role/getUserRole.do", id).success(function(data, status, headers, config) {
						if(data>0){
							commonService.showErrorMes("当前角色已被用户使用，不允许删除！");
							return;
						}else{
							commonService.showConMes("你确定删除吗？", function() {
								var url = "role/delete.do";
								commonService.post(url, id).success(function(data, status, headers, config) {
									$scope.query();
									commonService.showMes("删除成功！");
								});
							});
						}
					});
				}
			});	
		};
		$scope.query();
	}]).controller('roleEditCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		$scope.title="新增角色";
		if(data!=undefined){
			$scope.title="修改角色";
		}
		$scope.load = function(id) {
			var url = "role/get.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.role = data;
			});
		};
		$scope.save = function() {
			var url = "role/save.do";
			commonService.post(url, $scope.role).success(function(data, status, headers, config) {
				$modalInstance.close(data);
				commonService.showMes("保存成功");
			});
		};
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		if(data) {
			$scope.load(data);
		}
	}]).controller('assRoleCtrl', ['$scope', 'commonService', '$modalInstance', 'data', function($scope, commonService, $modalInstance, data) {
		$scope.load = function(id) {
			var url = "role/getByUser.do";
			commonService.post(url, id).success(function(data, status, headers, config) {
				$scope.roles = data.roles;
				$scope.userRole = data.userRole;
			});
		};
		if(data) {
			$scope.load(data);
		}
		$scope.cancel = function() {
			$modalInstance.dismiss('cancel');
		};
		$scope.isSel = function(id) {
			return commonService.isInArray($scope.userRole, id);
		};
		$scope.check = function(id) {
			if(commonService.isInArray($scope.userRole, id)) {
				commonService.removeArrayelement($scope.userRole, id);
			} else {
				$scope.userRole.push(id);
			}
		};
		$scope.save = function() {
			var json = {};
			json.userId = data;
			json.roles = $scope.userRole;
			var url = "role/saveUserRole.do";
			commonService.post(url, json).success(function(data, status, headers, config) {
				$modalInstance.dismiss('cancel');
				commonService.showMes("保存成功");
			});
		};
	}]);