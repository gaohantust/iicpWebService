/**
 * 拖拽指令
 * AT:2019.02.11
 * BY:LZ.T
 */
angular.module("directiveModule").directive('dDraggable', ['$document', function($document) {
    return function(scope, element, attr) {
        var startX = 0, startY = 0, x = 0, y = 0,pointX=0,pointY=0;
        //element= angular.element(document.getElementsByClassName("modal-dialog")); 
        //element= angular.element(document.getElementsByClassName("panel-heading"));
        var hearder=element.find(".panel-heading");
        if(!hearder){
        	return;
        }
        hearder.css({
            cursor: 'move'
        });

        hearder.on('mousedown', function(event) {
//            event.preventDefault();
//            startX = event.pageX - x;
//            startY = event.pageY - y;
//            $document.on('mousemove', mousemove);
//            $document.on('mouseup', mouseup);
        	
        	event.preventDefault();
        	// button 标签不能拖拽，否则会出“并发错误”
            var elemCancel = $(event.target).closest("button");
            // 如果拖拽的是排除元素，函数返回
            if (elemCancel.length) {
              return true;
            }
            pointX = event.pageX;	//鼠标点击点的X坐标
            pointY = event.pageY;	//鼠标点击点的Y坐标
            startX = element.offset().left;	//面板起始的X坐标
            startY = element.offset().top;	//面板起始的Y坐标
            $document.on('mousemove', mousemove);
            $document.on('mouseup', mouseup);
        });

        function mousemove(event) {
//            y = event.pageY - startY;
//            x = event.pageX - startX;
//            element.css({
//            top: y + 'px',
//            left:  x + 'px'
//            });
        	x = startX + ( event.pageX - pointX );	//起始X坐标加鼠标移动距离
        	y = startY + ( event.pageY - pointY );	//起始Y坐标加鼠标移动距离
            element.offset({
                top: y ,
                left:  x 
            });
        }

        function mouseup() {
            $document.off('mousemove', mousemove);
            $document.off('mouseup', mouseup);
        }
        };
}]);