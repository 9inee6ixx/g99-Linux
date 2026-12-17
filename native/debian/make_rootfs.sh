#!/usr/bin/env bash
# Run as root on an arm64 Ubuntu runner. Produces out/debian.tar.gz and out/libdebld.so
set -euxo pipefail
apt-get update -qq && apt-get install -y -qq debootstrap debian-archive-keyring >/dev/null
R=$(mktemp -d)/rootfs
debootstrap --variant=minbase --include=libfakechroot bookworm $R http://deb.debian.org/debian >/dev/null
rm -rf $R/var/cache/apt/archives/*.deb $R/var/lib/apt/lists/* $R/usr/share/doc/* $R/usr/share/man/* $R/dev/*
L=$R/usr/lib/aarch64-linux-gnu
python3 -I native/patch_syscalls.py $L/ld-linux-aarch64.so.1 $L/libc.so.6
# absolute symlinks would point outside the app; make them relative
python3 -I - $R <<'PY'
import os, sys
r = sys.argv[1]
for d, ds, fs in os.walk(r):
    for n in ds + fs:
        p = os.path.join(d, n)
        if os.path.islink(p) and os.readlink(p).startswith('/'):
            t = os.path.relpath(r + os.readlink(p), d)
            os.remove(p); os.symlink(t, p)
PY
find $R \( -type b -o -type c -o -type p -o -type s \) -delete
chmod -R u+rwX $R
find $R -type f -perm /6000 -exec chmod ug-s {} +
mkdir -p out
cp -L $L/ld-linux-aarch64.so.1 out/libdebld.so
tar --hard-dereference --owner=0 --group=0 -C $R -czf out/debian.tar.gz .
chmod -R a+rX out
ls -la out
