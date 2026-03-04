/**
 * 提示框服务
 * BY:TONGLZ
 */
angular.module("serviceModule").factory('messageboxService', ['$rootScope', function($rootScope) {
	return {
		times:0,
		showMes: function(text) {
			var curTimes=new Date().getTime();
			if(curTimes-this.times<=3000){
				return;
			}
			new $.zui.Messager(text, {
				type: 'success',
				placement: 'center',
				icon: 'ok-sign',
				time: 3000
			}).show();
			this.times=new Date().getTime();
		},
		showWarnMes: function(text) {
			new $.zui.Messager(text, {
				type: 'warning',
				placement: 'center',
				icon: 'warning-sign',
				time: 0,
				close: false,
				actions: [{
					icon: 'check',
					text: '确认',
					action: function() {
						$rootScope.$apply(function() {
							$rootScope.confirm = false;
						});
					}
				}]
			}).show();
		},
		showErrorMes: function(text) {
			$rootScope.confirm = true;
			new $.zui.Messager(text, {
				type: 'danger',
				placement: 'center',
				//icon: 'remove',
				time: 0,
				close: false,
				actions: [{
					icon: 'check',
					text: '确认',
					action: function() {
						$rootScope.$apply(function() {
							$rootScope.confirm = false;
						});
					}
				}]
			}).show();
		},
		showConMes: function(mes, callback) {
			$rootScope.confirm = true;
			new $.zui.Messager(mes, {
				type: 'warning',
				placement: 'center',
				icon: 'exclamation-sign',
				time: 0,
				close: false,
				actions: [{
					icon: 'check',
					text: '确认',
					action: function() { // 点击该操作按钮的回调函数
						$rootScope.$apply(function() {
							$rootScope.confirm = false;
						});
						callback();
					}
				}, {
					icon: 'ban-circle',
					text: '取消',
					action: function() { // 点击该操作按钮的回调函数
						$rootScope.$apply(function() {
							$rootScope.confirm = false;
						});
					}
				}]
			}).show();
		},
		showConMesLeftRight: function(mes, callback) {
			$rootScope.confirm = true;
			new $.zui.Messager(mes, {
				type: 'success',
				placement: 'center',
				icon: 'mars',
				time: 0,
				close: false,
				actions: [{
					icon: 'hand-left',
					text: '左侧',
					action: function() { // 点击该操作按钮的回调函数
						$rootScope.$apply(function() {
							$rootScope.leftRight = 1;
							$rootScope.confirm = false;
						});
						callback();
					}
				}, {
					icon: 'hand-right',
					text: '右侧',
					action: function() { // 点击该操作按钮的回调函数
						$rootScope.$apply(function() {
							$rootScope.leftRight  = 2;
							$rootScope.confirm = false;
						});
						callback();
					}
				}, {
					icon: 'ban-circle',
					text: '取消',
					action: function() { // 点击该操作按钮的回调函数
						$rootScope.$apply(function() {
							$rootScope.confirm = false;
						});
					}
				}]
			}).show();
		},
		showAlertMes: function(type, text) {}
	};
}]);