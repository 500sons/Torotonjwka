# Локальная проверка компиляции (без Android SDK)

Скрипты в этой папке позволяют проверить, что весь код `app/src/main/java`
компилируется, не устанавливая Android SDK / Gradle. Используется WASM-компилятор
Java (`@browserrun/java` → `teavm-javac`) и строгие заглушки Android/MediaPipe API.

## Первичная настройка

```bash
cd tools/verify
npm pack @browserrun/java@latest          # создаст browserrun-java-*.tgz
mkdir -p package && tar -xzf browserrun-java-*.tgz -C package --strip-components=1
echo '{"type":"module"}' > package/package.json
rm browserrun-java-*.tgz
```

## Запуск

```bash
node tools/verify/compile.mjs
# ожидаемый вывод: COMPILE: true errors: 0
```

`gen.py` пересоздаёт заглушки (`stubs/`) при необходимости:

```bash
python3 tools/verify/gen.py
```

Заглушки намеренно повторяют реальные сигнатуры Android SDK (например,
`Canvas.drawText`, 4-аргументный `GLES20.glBufferSubData`, `InputManager.getInputDevice`),
поэтому ошибки, найденные здесь, ловятся и в CI-сборке.

## Ограничения

* Проверяется только этап `compileDebugJavaWithJavac`; линковка ресурсов и R-класс
  не проверяются (ресурсы не используются — UI строится кодом).
* Шейдеры проверяются отдельно: `glslangValidator` по извлечённым из `Shaders.java` строкам.
