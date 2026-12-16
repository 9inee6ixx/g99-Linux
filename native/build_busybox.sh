#!/usr/bin/env bash
# Static arm64 glibc busybox without FEATURE_SUID (Android's app seccomp kills setuid/setgid).
set -eu
out=$(realpath -m "$1")
M=https://deb.debian.org/debian
idx=$(mktemp)
curl -fsSL $M/dists/bookworm/main/source/Sources.xz | xzcat > $idx
f=$(grep -oE 'busybox_[^ ]+\.orig\.tar\.bz2' $idx | head -1)
w=$(mktemp -d)
curl -fsSL -o $w/src.tar.bz2 $M/pool/main/b/busybox/$f
mkdir $w/src && tar -xjf $w/src.tar.bz2 -C $w/src --strip-components=1
cd $w/src
X=aarch64-linux-gnu-
make defconfig >/dev/null
set_opt(){ sed -i -E "/^(# )?CONFIG_$1[= ]/d" .config; echo "$2" >> .config; }
set_opt STATIC CONFIG_STATIC=y
for o in FEATURE_SUID FEATURE_SUID_CONFIG FEATURE_SUID_CONFIG_QUIET TC; do set_opt $o "# CONFIG_$o is not set"; done
(yes "" || true) | make oldconfig >/dev/null
make -j$(nproc) CROSS_COMPILE=$X > $w/build.log 2>&1 || { tail -40 $w/build.log; exit 1; }
cp busybox "$out"
