"""Replace `svc #0` for set_robust_list (99) and rseq (293) with `mov x0, #-ENOSYS` in AArch64 ELF files."""
import struct, sys
NR = {0xd2800c68: 99, 0x52800c68: 99, 0xd28024a8: 293, 0x528024a8: 293}
SVC, ENOSYS = 0xd4000001, 0x928004a0
bad = False
for path in sys.argv[1:]:
    d = bytearray(open(path, 'rb').read())
    phoff = struct.unpack_from('<Q', d, 32)[0]
    phentsize, phnum = struct.unpack_from('<HH', d, 54)
    found = {99: 0, 293: 0}
    for i in range(phnum):
        t, flags, off, _, _, size = struct.unpack_from('<IIQQQQ', d, phoff + i * phentsize)
        if t != 1 or not flags & 1:
            continue
        for p in range(off, off + size - 3, 4):
            nr = NR.get(struct.unpack_from('<I', d, p)[0])
            if nr is None:
                continue
            for q in range(p + 4, min(p + 128, off + size - 3), 4):
                w = struct.unpack_from('<I', d, q)[0]
                if w in (SVC, ENOSYS):
                    if w == SVC:
                        struct.pack_into('<I', d, q, ENOSYS)
                        found[nr] += 1
                    break
            else:
                print(f'{path}: no svc after syscall {nr} at {p:#x}'); bad = True
    print(path, found)
    if not sum(found.values()):
        bad = True
    open(path, 'wb').write(d)
sys.exit(bad)
