# ArchDroid (esqueleto)

App Android que roda um sistema Arch Linux (arm64) dentro do app, sem root,
usando **proot** sobre o próprio kernel Linux do Android.

## Por que essa abordagem

O WinDroid roda Windows substituindo o kernel do NT por um kernel em modo usuário.
Linux não precisa disso: o Android já é um kernel Linux, então o userland do Arch
arm64 usa as mesmas chamadas de sistema. O que falta é só montar o rootfs e
isolá-lo, e o proot faz isso via ptrace, sem root.

Alternativa mais fiel, mas bem mais pesada: uma VM (QEMU) com um kernel próprio.

## Estrutura

- `RootfsInstaller.kt`: baixa o rootfs oficial do Arch Linux ARM (aarch64) e extrai.
- `ProotSession.kt`: inicia `bash` dentro do rootfs com proot.
- `MainActivity.kt`: terminal simples (saída de texto + campo de comando).

## Antes de compilar

1. **Colocar o proot.** Um binário `libproot.so` arm64 em
   `app/src/main/jniLibs/arm64-v8a/libproot.so`. Ele pode vir de um pacote do Termux
   (o proot de lá é compilado para Android). Confira a origem e a licença antes de usar.
2. **Android SDK** instalado (compileSdk 34) e JDK 17.
3. Gerar o wrapper do Gradle se preferir (`gradle wrapper`) e rodar `./gradlew assembleDebug`.

## Status

- Código escrito, **não compilado nem testado** (o ambiente de geração não tem Android SDK).
- Não verificado ainda: se o `tar` do Android extrai o rootfs; se o proot funciona sem
  `PROOT_NO_SECCOMP`; se `/dev`, `/proc` e `/sys` podem ser montados; o desempenho.
- Sem terminal de verdade (pty), então programas de tela cheia não funcionam.
- Sem interface gráfica. Para isso seria preciso um servidor X ou Wayland, como o Termux:X11.

## Próximos passos

1. Prova de conceito: rodar `proot` com o rootfs no celular e ver se o `bash` abre.
2. Trocar a janela de texto por um emulador de terminal com pty.
3. Decidir a interface gráfica (X11 ou Wayland).
