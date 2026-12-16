/* Runs argv[1..] under ptrace. A syscall blocked by seccomp (SIGSYS) is logged and made to return -ENOSYS. */
#include <stdio.h>
#include <errno.h>
#include <signal.h>
#include <unistd.h>
#include <elf.h>
#include <sys/ptrace.h>
#include <sys/wait.h>
#include <sys/uio.h>
#include <sys/user.h>
int main(int argc, char **argv){
    if (argc < 2) return 2;
    pid_t c = fork();
    if (c == 0) {
        if (ptrace(PTRACE_TRACEME, 0, 0, 0)) { perror("traceme"); _exit(126); }
        raise(SIGSTOP);
        execv(argv[1], argv + 1);
        perror("execv"); _exit(127);
    }
    int st;
    waitpid(c, &st, 0);
    if (!WIFSTOPPED(st)) { puts("ptrace baslamadi"); return 3; }
    ptrace(PTRACE_SETOPTIONS, c, 0, (void*)(long)(PTRACE_O_TRACECLONE|PTRACE_O_TRACEFORK|PTRACE_O_TRACEVFORK|PTRACE_O_TRACEEXEC|PTRACE_O_EXITKILL));
    ptrace(PTRACE_CONT, c, 0, 0);
    int code = 1;
    for (;;) {
        pid_t p = waitpid(-1, &st, __WALL);
        if (p < 0) break;
        if (WIFEXITED(st)) { if (p == c) code = WEXITSTATUS(st); continue; }
        if (WIFSIGNALED(st)) { if (p == c) { code = 128 + WTERMSIG(st); printf("sinyal %d ile bitti\n", WTERMSIG(st)); } continue; }
        int sig = WSTOPSIG(st);
        if ((st >> 16) || sig == SIGSTOP || sig == SIGTRAP) sig = 0;
        else if (sig == SIGSYS) {
            siginfo_t si; struct user_pt_regs r; struct iovec io = {&r, sizeof r};
            ptrace(PTRACE_GETSIGINFO, p, 0, &si);
            printf("engellenen syscall: %d\n", si.si_syscall); fflush(stdout);
            if (!ptrace(PTRACE_GETREGSET, p, (void*)NT_PRSTATUS, &io)) {
                r.regs[0] = -ENOSYS;
                if (!ptrace(PTRACE_SETREGSET, p, (void*)NT_PRSTATUS, &io)) sig = 0;
            }
        }
        ptrace(PTRACE_CONT, p, 0, (void*)(long)sig);
    }
    return code;
}
