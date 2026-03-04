angular.module("directiveModule")
	.directive("dTreegrid", ['$timeout', function($timeout) {
		return {
			restrict: 'A',
			link: function(scope, element, attr, ngModel) {
				var value = attr.dTreegrid;
				if(value) {
					scope.$watchCollection(value, function(newVal, oldVal) {
						$timeout(function() {
							
							element.treegrid({
								expanderExpandedClass: 'icon-folder-open',
								expanderCollapsedClass: 'icon-folder-close',
								'initialState': 'expanded'
								
							});
						}, 200);
					});
				}
				element.treegrid({
					expanderExpandedClass: 'icon-folder-open',
					expanderCollapsedClass: 'icon-folder-close',
					'initialState': 'collapsed'
				});

			}
		};
	}]);