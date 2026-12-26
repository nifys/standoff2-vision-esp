# Standoff 2 Vision ESP (Non-Root)

External ESP через MediaProjection + YOLOv8n (TFLite).

## Сборка через GitHub Actions
1. Push в `main`
2. Actions → Build APK
3. Скачать `app-debug.apk` из артефактов

## Использование
1. Установить APK
2. Открыть → "Включить ESP"
3. Разрешить overlay + захват экрана
4. Приложение само запустит Standoff 2
5. Поверх игры — боксы на игроках

## Ограничения
- Задержка 150–400 мс (CPU-инференс)
- FPS 10–20
- Требует Android 8.0+
- Только ARM64/ARMv7
