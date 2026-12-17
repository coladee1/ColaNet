[app]
title = ColaNet
package.name = colanet
package.domain = fr.coladee1
source.dir = .
source.include_exts = py,png,jpg,kv,atlas
version = 0.18.0
requirements = python3,kivy
orientation = portrait
fullscreen = 0
android.permissions = INTERNET,ACCESS_NETWORK_STATE,ACCESS_WIFI_STATE,CHANGE_WIFI_MULTICAST_STATE
android.api = 33
android.build_tools_version = 34.0.0
android.minapi = 24
android.archs = arm64-v8a, armeabi-v7a
android.allow_backup = True
p4a.branch = v2024.01.21

[buildozer]
log_level = 2
warn_on_root = 0
