# Como gerar o APK no seu celular

Este projeto Android já está pronto com:
- Relógio conectado ao **relógio real do celular** (`System.currentTimeMillis()`), contando fome, humor, energia, bagunça, dia/noite e idade **mesmo com o app fechado** (salvo via `Preferences DataStore` ao pausar e recalculado ao abrir).
- **Evolução desativada** (`GameState.EVOLUTION_ENABLED = false`), mantendo apenas a **Draculaura**.
- Sistema completo de **moedas**, **6 corações de fome**, **Lanche Simples grátis**, **Loja de Refeições e Doces**, **Memória 3x3**, **Corrida dos Buracos** e carcaça quadrada estilo Digimon.
- Todos os PNGs enviados na aba **Sprites** já foram empacotados em `app/src/main/res/drawable-nodpi/`.

## Opção 1 — Android Studio (mais simples no PC)
1. Extraia este `.zip` e abra a pasta no **Android Studio**.
2. Aguarde o Gradle sincronizar.
3. No menu superior: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Envie o arquivo `app/build/outputs/apk/debug/app-debug.apk` para o celular e instale.

## Opção 2 — GitHub Actions (sem instalar Android Studio)
1. Extraia este `.zip` no seu PC (ou celular).
2. Crie um repositório **público** (ou privado) no GitHub e suba os arquivos que estão **dentro** da pasta extraída (`app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, etc. devem ficar direto na raiz do repositório).
3. Atenção: ao subir pelo navegador, o GitHub às vezes ignora pastas ocultas que começam com ponto (`.github`). Se a pasta `.github/workflows/build-apk.yml` não aparecer no repositório:
   - Clique em **Add file > Create new file**.
   - Digite o nome: `.github/workflows/build-apk.yml`
   - Cole o conteúdo do arquivo `build-apk.yml` deste projeto e clique em **Commit changes**.
4. Abra a aba **Actions** do repositório, clique no workflow **Gerar APK Draculaura V-Pet** (e em **Run workflow** se não iniciar sozinho).
5. Quando ficar verde, clique na execução, role até **Artifacts** e baixe **DraculauraVPet-debug-apk** (dentro do zip vem o `app-debug.apk` pronto para instalar no celular).
