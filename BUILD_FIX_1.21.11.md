# Исправление сборки для Minecraft 1.21.11

Версия проекта: 1.0.1

Исправлено:

- `Screen.mouseClicked(double, double, int)` заменён на `Screen.mouseClicked(Click, boolean)`;
- `Screen.keyPressed(int, int, int)` заменён на `Screen.keyPressed(KeyInput)`;
- `Screen.charTyped(char, int)` заменён на `Screen.charTyped(CharInput)`;
- обработка клика по чату переведена на `DrawnTextConsumer.ClickHandler`;
- удалён отсутствующий `ChatHud.getTextStyleAt(double, double)`;
- удалён устаревший HUD-инжект `render(DrawContext, float)`;
- основной HUD-инжект использует `render(DrawContext, RenderTickCounter)`.

Повторная сборка в GitHub Actions запускается обычным push в ветку `main` или `master`.
