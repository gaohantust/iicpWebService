angular.module("appConstant",[])
    .constant("CONSTANT",{'projectUrl':'/' + window.location.pathname.split('/')[1]});