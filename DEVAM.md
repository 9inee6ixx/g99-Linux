# g99-linux: kaldigimiz yer (17 Aralik 2026)

Kullanici Turkce konusuyor, GitHub'da yeni, PC'si yok, telefondan test ediyor. Kisa ve adim adim anlat.

## Hedef
Root'suz, dualboot'suz tek bir Android uygulamasi: ARM64 Linux oyunlarini proot/Wine olmadan, Mali-G57'den en iyi fps ile calistiran launcher.

## Cihaz
Redmi Note 14 4G (24117RN76O), Helio G99 Ultra, Mali-G57 MC2, 8 GB, Android 16, kernel 6.12.30, 4K page.

## Kanitlanan (test-4, gercek cihazda)
- glibc 2.39 statik ve dinamik calisiyor (thread dahil). ld.so nativeLibraryDir'den, libc.so.6 filesDir'den.
- Uygulama seccomp'u sadece set_robust_list (99) ve rseq (293) engelledi (bu testte). native/patch_syscalls.py bunlari -ENOSYS yapiyor. Robust mutex calismaz.
- bionic process icinden stok Vulkan acik: Vulkan 1.3.303, 148 extension.

## Derleme
Her push'ta .github/workflows/build.yml APK derler ve Releases'e test-N olarak koyar. app/test.p12 sadece test icin, herkese acik bir imza; gercek surumde kullanma.
Kod `test-1` dalinda.

## Siradaki (denenmedi)
2. glibc process'ten Mali'ye erisim. Aday: bionic tarafinda Vulkan server + glibc tarafinda Vulkan ICD (socket/shared memory), Winlator'in Vortek'ine benzer. Alternatif: libhybris. Once headless vkEnumeratePhysicalDevices, sonra AHardwareBuffer ile ekrana ucgen. IPC yuku olcul.
3. Ses, dokunmatik, gamepad, internet (glibc DNS/resolv.conf ve diger seccomp engelleri test edilmedi).
4. SuperTuxKart, Android surumuyle fps karsilastir (OpenGL icin Zink/gl4es gerekir).
5. Launcher arayuzu.

## Guncel sira (kullanici istedi: kolaydan zora)
1. Launcher arayuzu: ilk hali test-5'te (ekle/listele/calistir/sil, sadece konsol ciktisi). Cihazda henuz denenmedi.
2. Ses, dokunmatik, gamepad, internet.
3. GPU koprusu.
4. SuperTuxKart + fps testi.

## Plan degisti: hedef tam ARM64 Linux PC (masaustu + programlar + oyun)
1. Terminal + Linux dosya sistemi. Durum: test-7'de yamali statik busybox shell (pipe, pty yok; CI'da qemu ile denendi, cihazda henuz degil). Sirada: Debian rootfs, proot'suz yol cevirisi, pty.
2. Internet + paket kurma (apt).
3. XFCE masaustu, once CPU ile cizim.
4. Ses, klavye, mouse, gamepad.
5. Mali GPU koprusu.
6. Firefox + oyunlar, fps testi.
Windows .exe en sona, eklenti olarak.

## Son durum (17 Aralik 02:17)
- test-8: terminal GERCEK CIHAZDA CALISIYOR (uname -a ok, ls ok). Cozum: busybox FEATURE_SUID kapali (setuid/setgid SIGSYS veriyordu).
- Siradaki is: Debian arm64 rootfs'i uygulamaya koymak (proot'suz yol cevirisi + pty), sonra apt.
- Dikkat: Debian programlari da 99/293 ve setuid/setgid engellerine takilacak.

## Kullanici istegi: FEX/Box64 + PanVK gomulecek (ileride, GPU asamasinda)
- Elinde: PanVK-FristOneRR-v4.0.1.zip (adrenotools formatinda, libvulkan_panfrost.so, Mesa 27.0.0, minApi 28) ve Winlator icin libvulkan_wrapper.so (FristOneRR 3.1.0). Dosyalar repoda YOK, gerekince kullanicidan iste.
- libvulkan_wrapper.so BIONIC (libc.so, libadrenotools.so, xcb, libandroid-shmem istiyor): glibc process'e dogrudan yuklenemez. PanVK bionic taraftaki Vulkan server'da denenmeli, stok Mali surucusu yedek secenek.
- Dagitmadan once lisans/izin kontrolu (Mesa MIT, wrapper icin yazara bak).
- Box64/FEX: masaustu + GPU calistiktan sonra, x86 Linux, Steam ve .exe icin.
