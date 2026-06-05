@echo off
title SKINFLOW Pro Launcher

:: Запускаем наш бэкенд-сервер скрыто в фоновом режиме
start /B node server.js > NUL 2>&1

:: Ждем 2 секунды, чтобы сервер успел проснуться
timeout /t 2 /nobreak > NUL

:: Открываем наш сайт как самостоятельное приложение ПК (без браузерных рамок)
:: Используем Microsoft Edge, так как он встроен во все Windows 10/11
start /WAIT msedge.exe --app="http://localhost:3000"

:: Как только пользователь нажмет крестик и закроет окно приложения, убиваем сервер
taskkill /f /im node.exe > NUL 2>&1
exit