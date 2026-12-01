package com.grimfox.server;

interface IGrimfoxApplication {

    oneway void bindApplication(in Bundle data) = 1;
}