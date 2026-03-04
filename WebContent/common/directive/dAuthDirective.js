angular.module("directiveModule").directive("dAuth", ["$rootScope", 'removeElement', 'authService',
function($rootScope, removeElement, authService) {
    return {
        restrict: 'A',
        link: function(scope, element, attributes) {
            var authName = attributes.dAuth;
            var hasAuth = authService.isHasAuth(authName);
            //如果没有权限
            if (!hasAuth) {
                angular.forEach(element.children(),
                function(child) {
                    removeElement(child);
                });
                removeElement(element);
            }
        }
    }
}]).constant('removeElement',
function(element) {
    element && element.remove && element.remove();
});