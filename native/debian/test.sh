#!/usr/bin/env bash
# Run as a normal user on arm64, under the Android-like seccomp filter, with no chroot and no proot.
set -u
gcc -O2 native/debian/android_seccomp.c -o /tmp/sandbox
R=$(mktemp -d)/debian; mkdir $R; tar -xzf out/debian.tar.gz -C $R
chmod +x out/libdebld.so; LD=$PWD/out/libdebld.so
L=$R/usr/lib/aarch64-linux-gnu
fail=0
echo "---- diag: plain, no preload, no sandbox"
env -i $LD --library-path $L $R/usr/bin/bash -c 'echo plain'; echo "rc=$?"
echo "---- diag: preload, no sandbox"
env -i FAKECHROOT_BASE=$R $LD --library-path $L:$L/fakechroot --preload $L/fakechroot/libfakechroot.so $R/usr/bin/bash -c 'echo pre'; echo "rc=$?"
echo "---- diag: gdb"
sudo apt-get install -y -qq gdb >/dev/null 2>&1
gdb -batch -ex run -ex bt -ex 'info sharedlibrary' -ex 'x/6i $pc-8' --args $LD --library-path $L $R/usr/bin/bash -c 'echo gdb' 2>&1 | tail -40
t(){ echo "---- $1"
  env -i HOME=/root PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin \
    FAKECHROOT_BASE=$R FAKECHROOT_ELFLOADER=$LD FAKECHROOT_EXCLUDE_PATH=/proc:/sys:/dev \
    LD_LIBRARY_PATH=$L:$L/fakechroot LD_PRELOAD=$L/fakechroot/libfakechroot.so \
    /tmp/sandbox $LD $R/usr/bin/bash -c "$1"; rc=$?; echo "rc=$rc"; [ $rc = 0 ] || fail=1; }
t 'echo bash-ok'
t 'cat /etc/os-release'
t 'cat /etc/debian_version; ls /'
t 'mkdir /root/deneme && echo merhaba > /root/deneme/a && cat /root/deneme/a'
t 'ls /usr/bin | grep -c .'
t 'dpkg -l | tail -3'
t 'apt --version'
t 'printf "#!/bin/sh\necho script-ok\n" > /tmp/s && chmod +x /tmp/s && /tmp/s'
exit $fail
